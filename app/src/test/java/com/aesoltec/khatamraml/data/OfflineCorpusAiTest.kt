package com.aesoltec.khatamraml.data

import com.aesoltec.khatamraml.geomancy.GeomancyEngine
import com.aesoltec.khatamraml.geomancy.NotationModel
import com.aesoltec.khatamraml.geomancy.OracleConsultationEngine
import com.aesoltec.khatamraml.khatam.KhatamOrder
import com.aesoltec.khatamraml.khatam.khatamWeekSpecs
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.UnknownHostException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OfflineCorpusAiTest {

    private fun buildSampleIndex(): CourseKnowledgeIndex {
        val index = CourseKnowledgeIndex()
        index.loadDocuments(
            listOf(
                RawCourseDocument(
                    manuscriptId = ManuscriptId.KHATAM,
                    titleFr = "Khatam Souleyman AS",
                    pages = listOf(
                        CoursePageEntry(
                            pdfPage = 2,
                            printedPage = "2",
                            arabicTitle = "الطرق الثلاث",
                            frenchTitle = "Les 3 Pratiques et Zikr des 7 jours",
                            translation = "Pour le Khatam Souleyman et les carrés magiques (Awfāq), écrire sur feuille blanche sans lignes avec la lettre Fawātiḥ du jour et réciter Ya Fardu 100 fois."
                        ),
                        CoursePageEntry(
                            pdfPage = 4,
                            printedPage = "4",
                            arabicTitle = "البخور",
                            frenchTitle = "Encens et fumigation",
                            translation = "Utiliser le lubān (oliban) ou bois d'aloès pour encenser le sceau de Salomon (Budūḥ 3×3)."
                        )
                    )
                ),
                RawCourseDocument(
                    manuscriptId = ManuscriptId.BULUGH,
                    titleFr = "Bulugh al-Amal",
                    pages = listOf(
                        CoursePageEntry(
                            pdfPage = 14,
                            printedPage = "13",
                            arabicTitle = "استخراج الضمير",
                            frenchTitle = "Extraction du Ḍamīr",
                            translation = "La méthode du Ḍamīr croise la maison du consultant M1, les Témoins M13 et M14 et les figures au repos dans le Taskīn."
                        ),
                        CoursePageEntry(
                            pdfPage = 75,
                            printedPage = "74",
                            arabicTitle = "نقي الخد",
                            frenchTitle = "Naqī al-Khadd (1211) en M1",
                            translation = "Lorsque Naqī al-Khadd (نقي الخد, 1211) paraît en Maison 1, il indique finesse d'esprit, désir d'accord et sensibilité émotionnelle."
                        )
                    )
                ),
                RawCourseDocument(
                    manuscriptId = ManuscriptId.KASSIBO,
                    titleFr = "La géomancie ouest-africaine",
                    pages = listOf(
                        CoursePageEntry(
                            pdfPage = 10,
                            printedPage = "549",
                            arabicTitle = "أسماء الأشكال",
                            frenchTitle = "Noms ouest-africains des figures",
                            translation = "Chez Ali Kaïtina, Nuṣra Khārija (1122) correspond à Kalalaw et ‘Uqla (1221) correspond à Solomana dans la divination du Sahel."
                        )
                    )
                )
            )
        )
        return index
    }

    private class RecordingAiService(
        var failure: Throwable? = null,
        var chunks: List<String> = listOf("Réponse Gemini ")
    ) : AiService {
        var calls = 0
        var lastSystem: String? = null
        var lastHistorySize = 0

        override suspend fun generateText(prompt: String): String {
            calls++
            failure?.let { throw it }
            return chunks.joinToString("")
        }

        override fun streamText(prompt: String): Flow<String> {
            calls++
            val f = failure
            return if (f != null) flow { throw f } else flowOf(*chunks.toTypedArray())
        }

        override fun streamChat(
            systemInstruction: String,
            history: List<ChatTurn>,
            userMessage: String
        ): Flow<String> {
            calls++
            lastSystem = systemInstruction
            lastHistorySize = history.size
            val f = failure
            return if (f != null) flow { throw f } else flowOf(*chunks.toTypedArray())
        }

        override suspend fun generateKhatamJson(prompt: String): String {
            calls++
            failure?.let { throw it }
            return "{}"
        }
    }

    @Test
    fun `search resolves West African alias Tontigui to 1211 manuscript passage`() {
        val index = buildSampleIndex()
        val hits = index.search(query = "Que signifie Tontigui en M1 ?", topK = 3, notationModel = NotationModel.SAHEL)
        assertTrue("Expected hits for Tontigui", hits.isNotEmpty())
        val top = hits.first()
        assertEquals(ManuscriptId.BULUGH, top.citation.manuscriptId)
        assertEquals(75, top.citation.pdfPage)
        assertEquals("13", buildSampleIndex().search("damir", topK = 1).first().citation.printedPage)
        // Snippet should be localized to West African naming in SAHEL mode
        assertTrue("Expected Tontigui in localized snippet: ${top.snippet}", top.snippet.contains("Tontigui"))
    }

    @Test
    fun `offline engine generates complete Khatam magic squares for 3x3 4x4 and 5x5`() {
        val index = buildSampleIndex()
        val day = khatamWeekSpecs[0]
        for (order in KhatamOrder.entries) {
            val (result, citations) = OfflineDivinationEngine.generateOfflineKhatamSquare(
                intent = "Protection et ouverture",
                sacredName = "Fattah",
                order = order,
                daySpec = day,
                userAbjadHint = 489,
                index = index
            )
            assertEquals(order.size, result.gridSize)
            assertTrue("Expected perfect magic square for $order", result.verification.isPerfect)
            assertTrue("Expected distinct cells for $order", result.verification.hasDistinctCells)
            assertTrue("Expected citations from khatam.json", citations.isNotEmpty())
        }
    }

    @Test
    fun `offline Raml and Oracle readings include figures court and citations`() {
        val index = buildSampleIndex()
        val mothers = listOf(
            GeomancyEngine.figureById(5),  // Tontigui 1211
            GeomancyEngine.figureById(9),  // Kalalaw 1122
            GeomancyEngine.figureById(10), // Solomana 1221
            GeomancyEngine.figureById(1)   // Sedjou
        )
        val houses = GeomancyEngine.buildShieldFromMothers(mothers[0], mothers[1], mothers[2], mothers[3])
        val ramlResp = OfflineDivinationEngine.interpretRamlCast(
            question = "Comment extraire le damir sur Tontigui ?",
            houses = houses,
            isCustomOverride = false,
            notationModel = NotationModel.SAHEL,
            index = index
        )
        assertTrue(ramlResp.text.contains("Tontigui"))
        assertTrue(ramlResp.text.contains("Juge M15"))
        assertTrue(ramlResp.text.contains("Conclave M16"))
        assertTrue(ramlResp.citations.isNotEmpty())

        val oracleResult = OracleConsultationEngine.analyze(
            mothers = mothers,
            taskin = OracleConsultationEngine.allOracleTaskins.first(),
            consultantName = "Moussa",
            silentIntention = "",
            camp2Name = "",
            model = NotationModel.SAHEL
        )
        val oracleResp = OfflineDivinationEngine.consultOracleMaster(
            oracleResult = oracleResult,
            consultantName = "Moussa",
            silentIntention = "",
            notationModel = NotationModel.SAHEL,
            index = index
        )
        assertTrue(oracleResp.text.contains("Moussa"))
        assertTrue(oracleResp.text.contains("Ḍamīr"))
        assertTrue(oracleResp.citations.isNotEmpty())
    }

    @Test
    fun `repository skips network in OFFLINE_CORPUS mode and grounds Gemini with RAG in AUTO mode`() = runTest {
        val index = buildSampleIndex()
        val fake = RecordingAiService(chunks = listOf("Gemini avec manuscrits"))
        val repo = AiRepository(aiService = fake, knowledgeIndex = index)

        val offlineOut = repo.streamChatWithMode(
            systemInstruction = "Tu es Maître Raml.",
            history = emptyList(),
            userMessage = "Règles du Khatam Souleyman",
            persona = "Savant Khatam",
            activeHouses = null,
            notationModel = NotationModel.SAHEL,
            engineMode = AiEngineMode.OFFLINE_CORPUS
        ).toList()

        assertEquals(0, fake.calls)
        assertEquals(ResponseSource.OFFLINE_CORPUS, offlineOut.first().source)
        assertTrue(offlineOut.first().citations.any { it.manuscriptId == ManuscriptId.KHATAM })

        val onlineOut = repo.streamChatWithMode(
            systemInstruction = "Tu es Maître Raml.",
            history = listOf(ChatTurn("user", "Bonjour"), ChatTurn("model", "Salam")),
            userMessage = "Parle de Kalalaw et Solomana",
            persona = "Maître Raml",
            activeHouses = null,
            notationModel = NotationModel.SAHEL,
            engineMode = AiEngineMode.AUTO
        ).toList()

        assertEquals(1, fake.calls)
        assertEquals(2, fake.lastHistorySize)
        assertTrue(fake.lastSystem.orEmpty().contains("EXTRAITS AUTHENTIQUES"))
        assertEquals(ResponseSource.GEMINI_ONLINE, onlineOut.first().source)
        assertTrue(onlineOut.first().citations.any { it.manuscriptId == ManuscriptId.KASSIBO })
    }

    @Test
    fun `AUTO mode falls back on UnknownHostException but never masks HTTP 403 App Check`() = runTest {
        val index = buildSampleIndex()
        val offlineFake = RecordingAiService(failure = UnknownHostException("Unable to resolve host"))
        val offlineRepo = AiRepository(aiService = offlineFake, knowledgeIndex = index)

        val fallback = offlineRepo.streamChatWithMode(
            systemInstruction = "Sys",
            history = emptyList(),
            userMessage = "Règles du Khatam",
            persona = "Savant Khatam",
            activeHouses = null,
            notationModel = NotationModel.SAHEL,
            engineMode = AiEngineMode.AUTO
        ).toList()

        assertEquals(ResponseSource.OFFLINE_CORPUS, fallback.first().source)
        assertTrue(fallback.first().text.contains("hors-ligne", ignoreCase = true))

        assertFalse(offlineRepo.isOfflineNetworkFailure(IllegalStateException("HTTP 403: App Check token invalid")))
        assertFalse(offlineRepo.isOfflineNetworkFailure(IllegalStateException("HTTP 400: Invalid API key")))
        assertTrue(offlineRepo.isOfflineNetworkFailure(UnknownHostException("offline")))

        val authFailFake = RecordingAiService(failure = IllegalStateException("HTTP 403: App Check token invalid"))
        val authFailRepo = AiRepository(aiService = authFailFake, knowledgeIndex = index)
        var caught: Throwable? = null
        try {
            authFailRepo.streamChatWithMode(
                systemInstruction = "Sys",
                history = emptyList(),
                userMessage = "Règles du Khatam",
                persona = "Savant Khatam",
                activeHouses = null,
                notationModel = NotationModel.SAHEL,
                engineMode = AiEngineMode.AUTO
            ).toList()
        } catch (t: Throwable) {
            caught = t
        }
        assertTrue("HTTP 403 App Check must NOT be silently swallowed!", caught is IllegalStateException)
    }
}
