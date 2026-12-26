package com.aesoltec.khatamraml.data

import com.aesoltec.khatamraml.geomancy.GeomancyEngine
import com.aesoltec.khatamraml.geomancy.GeomanticElement
import com.aesoltec.khatamraml.geomancy.GeomanticFigure
import com.aesoltec.khatamraml.geomancy.NotationModel
import com.aesoltec.khatamraml.geomancy.OracleConsultationResult
import com.aesoltec.khatamraml.geomancy.WestAfricanFigureNames
import com.aesoltec.khatamraml.khatam.FawatihDaySpec
import com.aesoltec.khatamraml.khatam.KhatamOrder
import com.aesoltec.khatamraml.khatam.KhatamSquareResult
import com.aesoltec.khatamraml.khatam.khatamWeekSpecs
import com.aesoltec.khatamraml.khatam.parseKhatamSquareJson
import com.google.firebase.ai.type.RequestTimeoutException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * User-selectable AI routing mode balancing Firebase AI Logic (Gemini online)
 * with the embedded offline 10-manuscript reasoning engine.
 */
enum class AiEngineMode(val storageKey: String, val shortLabel: String, val descriptionFr: String) {
    AUTO("auto", "Auto", "Gemini IA en ligne + manuscrits, bascule hors-ligne si pas de réseau"),
    CLOUD_GEMINI("cloud", "Gemini IA", "Firebase AI Logic (Gemini en ligne appuyé par les manuscrits)"),
    OFFLINE_CORPUS("offline", "Hors-ligne", "Moteur embarqué 100 % hors-ligne basé sur les 10 manuscrits");

    companion object {
        fun fromKey(key: String?): AiEngineMode =
            entries.firstOrNull { it.storageKey == key } ?: AUTO
    }
}

/**
 * Attribution badge showing which engine produced a response.
 */
enum class ResponseSource(val badgeLabelFr: String) {
    GEMINI_ONLINE("Gemini IA · Manuscrits"),
    OFFLINE_CORPUS("IA embarquée · Hors-ligne")
}

/**
 * Streamed AI payload carrying cumulative text, engine attribution, and clickable citations.
 */
data class AiStreamPayload(
    val text: String,
    val source: ResponseSource,
    val citations: List<KnowledgeCitation> = emptyList()
)

/**
 * Result wrapper for Khatam magic-square generation carrying engine attribution & citations.
 */
data class KhatamGenerationOutcome(
    val result: KhatamSquareResult,
    val source: ResponseSource,
    val citations: List<KnowledgeCitation> = emptyList()
)

/**
 * Domain repository orchestrating:
 * 1. Online **Firebase AI Logic (Gemini)** augmented with RAG passages from the 10 manuscripts.
 * 2. Embedded **100 % offline divination engine** ([OfflineDivinationEngine]) grounded in [CourseKnowledgeIndex].
 *
 * Security & honesty rule: HTTP 400 / 401 / 403 and App Check attestation errors are NEVER
 * masked as offline fallbacks; only genuine network/connectivity/timeout errors trigger
 * automatic fallback in [AiEngineMode.AUTO].
 */
class AiRepository(
    private val aiService: AiService = FirebaseAiService(),
    private val knowledgeIndex: CourseKnowledgeIndex = CourseKnowledgeIndex.shared
) {
    suspend fun generateText(prompt: String): String = aiService.generateText(prompt)

    fun streamText(prompt: String): Flow<String> = aiService.streamText(prompt)

    suspend fun recognizeCastFromImage(imageBytes: ByteArray, mimeType: String = "image/jpeg"): CastVisionResult =
        aiService.recognizeCastFromImage(imageBytes, mimeType)

    private fun displayFigureName(figure: GeomanticFigure, model: NotationModel): String = when (model) {
        NotationModel.SAHEL -> "${WestAfricanFigureNames.nameForId(figure.id)} [${figure.binaryCode}]"
        NotationModel.AL_QAWL -> "${figure.nameAr} — ${figure.nameFr}"
        NotationModel.TRADITIONAL_TASKIN -> "${figure.nameFr} (${figure.nameAr})"
    }

    /**
     * Returns true ONLY for genuine offline/connectivity/timeout errors.
     * Strictly returns false for [CancellationException], HTTP 400/401/403, and App Check failures.
     */
    internal fun isOfflineNetworkFailure(throwable: Throwable): Boolean {
        if (throwable is TimeoutCancellationException || throwable is RequestTimeoutException) return true
        if (throwable is CancellationException) return false
        var current: Throwable? = throwable
        while (current != null) {
            if (current is UnknownHostException ||
                current is ConnectException ||
                current is SocketTimeoutException ||
                current is NoRouteToHostException ||
                current is IOException
            ) {
                return true
            }
            val msg = current.message.orEmpty().lowercase()
            if ("app check" in msg || Regex("\\b(?:400|401|403)\\b").containsMatchIn(msg)) {
                return false
            }
            if ("unable to resolve host" in msg ||
                "failed to connect" in msg ||
                "network is unreachable" in msg ||
                "no internet" in msg ||
                "offline" in msg ||
                "connection reset" in msg ||
                "timed out" in msg
            ) {
                return true
            }
            current = current.cause
        }
        return false
    }

    /**
     * Streams a multi-turn spiritual companion answer with RAG manuscript grounding
     * and seamless offline fallback according to [engineMode].
     */
    fun streamChatWithMode(
        systemInstruction: String,
        history: List<ChatTurn>,
        userMessage: String,
        persona: String,
        activeHouses: List<GeomanticFigure>?,
        notationModel: NotationModel,
        engineMode: AiEngineMode
    ): Flow<AiStreamPayload> {
        val castHint = if (!activeHouses.isNullOrEmpty() && activeHouses.size >= 16) {
            " ${displayFigureName(activeHouses[0], notationModel)} ${displayFigureName(activeHouses[14], notationModel)}"
        } else ""
        val excerpts = knowledgeIndex.search(
            query = "$userMessage$castHint",
            topK = 4,
            notationModel = notationModel
        )
        val citations = excerpts.map { it.citation }

        if (engineMode == AiEngineMode.OFFLINE_CORPUS) {
            return flow {
                val offline = OfflineDivinationEngine.answerSpiritualQuestion(
                    question = userMessage,
                    persona = persona,
                    activeHouses = activeHouses,
                    notationModel = notationModel,
                    index = knowledgeIndex
                )
                emit(AiStreamPayload(offline.text, ResponseSource.OFFLINE_CORPUS, offline.citations))
            }
        }

        val ragBlock = knowledgeIndex.formatForGeminiPrompt(excerpts)
        val groundedSystem = if (ragBlock.isNotBlank()) {
            "$systemInstruction\n\n$ragBlock"
        } else {
            systemInstruction
        }

        return aiService.streamChat(
            systemInstruction = groundedSystem,
            history = history,
            userMessage = userMessage
        ).map { chunk ->
            AiStreamPayload(text = chunk, source = ResponseSource.GEMINI_ONLINE, citations = citations)
        }.catch { err ->
            if (engineMode == AiEngineMode.AUTO && isOfflineNetworkFailure(err)) {
                val offline = OfflineDivinationEngine.answerSpiritualQuestion(
                    question = userMessage,
                    persona = persona,
                    activeHouses = activeHouses,
                    notationModel = notationModel,
                    index = knowledgeIndex
                )
                emit(AiStreamPayload(offline.text, ResponseSource.OFFLINE_CORPUS, offline.citations))
            } else {
                throw err
            }
        }
    }

    internal fun buildKhatamPrompt(
        intent: String,
        sacredName: String,
        order: KhatamOrder,
        dayLabel: String,
        fawatihLetter: String,
        userAbjadHint: Int
    ): String {
        val n = order.size
        val baseHint = when (n) {
            3 -> "Carré de base 3×3 (Lo Shu / Budūḥ, constante 15) : [4,9,2, 3,5,7, 8,1,6]. Pour tout décalage entier positif k >= 0, ajoute k à chaque case : la nouvelle constante magique est exactement 15 + 3*k."
            4 -> "Carré de base 4×4 (Murabba‘ traditionnel, constante 34) : [16,3,2,13, 5,10,11,8, 9,6,7,12, 4,15,14,1]. Pour tout décalage entier positif k >= 0, ajoute k à chaque case : la nouvelle constante magique est exactement 34 + 4*k."
            else -> "Carré de base 5×5 (Mukhammas siamois, constante 65) : [17,24,1,8,15, 23,5,7,14,16, 4,6,13,20,22, 10,12,19,21,3, 11,18,25,2,9]. Pour tout décalage entier positif k >= 0, ajoute k à chaque case : la nouvelle constante magique est exactement 65 + 5*k."
        }

        val shiftNote = if (userAbjadHint > order.baseSum) {
            val k = ((userAbjadHint - order.baseSum) / n).coerceAtLeast(1)
            "Indice Abjad calculé depuis le nom/mot fourni : $userAbjadHint. Utilise un décalage k = $k (ou un entier positif proche et harmonieux) afin que le carré soit personnalisé pour ce consultant et que magicConstant = ${order.baseSum} + $n*k."
        } else {
            "Choisis un Nom Divin authentique adapté à l'intention, calcule sa valeur Abjad Kabīr, et choisis un entier k >= 1 (ex: k tel que la constante magique soit exactement ${order.baseSum} + $n*k et cohérente avec le Nom Divin ou l'intention)."
        }

        val excerpts = knowledgeIndex.search(
            query = "khatam fawatih $dayLabel $intent ${order.labelFr}",
            topK = 2,
            preferredManuscripts = setOf(ManuscriptId.KHATAM, ManuscriptId.KITAB_196)
        )
        val ragSection = knowledgeIndex.formatForGeminiPrompt(excerpts)

        return """
            Tu es un maître érudit et respectueux en Khatam Souleyman (خاتم سليمان / Sceau de Salomon), science des lettres (Ilm al-Ḥurūf), Awfāq (الأوفاق) et Zikr de la sourate Al-Fātiḥa.
            Réponds en français clair, noble et spirituel, avec les titres/noms sacrés en arabe authentique.

            Demande du consultant :
            - Intention spirituelle : "$intent"
            - Nom / mot sacré optionnel : "${sacredName.ifBlank { "(aucun fourni — choisir le Nom Divin idéal)" }}"
            - Ordre du carré magique demandé : $n × $n (gridSize = $n, exactement ${n * n} cases)
            - Jour choisi : $dayLabel (lettre Fawātiḥ associée : $fawatihLetter)

            RÈGLE MATHÉMATIQUE STRICTE (OBLIGATOIRE) :
            $baseHint
            $shiftNote
            Vérifie mentalement avant de répondre :
            1) cells contient exactement ${n * n} entiers positifs tous distincts.
            2) Chaque ligne, chaque colonne et les deux diagonales principales ont EXACTEMENT la somme magicConstant.
            3) N'arrondis pas magicConstant et ne modifie aucune case arbitrairement : applique simplement base[i] + k pour tout i de 0 à ${n * n - 1}.
            ${if (ragSection.isNotBlank()) "\n$ragSection" else ""}
        """.trimIndent()
    }

    suspend fun generateKhatamSquare(
        intent: String,
        sacredName: String,
        order: KhatamOrder,
        dayLabel: String,
        fawatihLetter: String,
        userAbjadHint: Int
    ): KhatamSquareResult {
        val prompt = buildKhatamPrompt(
            intent = intent,
            sacredName = sacredName,
            order = order,
            dayLabel = dayLabel,
            fawatihLetter = fawatihLetter,
            userAbjadHint = userAbjadHint
        )
        val jsonString = aiService.generateKhatamJson(prompt)
        if (jsonString.isBlank()) {
            throw IllegalStateException("Le modèle Gemini a retourné un carré vide.")
        }
        return parseKhatamSquareJson(jsonString, intent = intent)
    }

    suspend fun generateKhatamSquareWithMode(
        intent: String,
        sacredName: String,
        order: KhatamOrder,
        daySpec: FawatihDaySpec,
        userAbjadHint: Int,
        engineMode: AiEngineMode
    ): KhatamGenerationOutcome {
        val excerpts = knowledgeIndex.search(
            query = "khatam fawatih ${daySpec.dayFr} $intent ${order.labelFr}",
            topK = 3,
            preferredManuscripts = setOf(ManuscriptId.KHATAM, ManuscriptId.KITAB_196, ManuscriptId.BULUGH)
        )
        val citations = excerpts.map { it.citation }

        if (engineMode == AiEngineMode.OFFLINE_CORPUS) {
            val (offlineResult, offlineCitations) = OfflineDivinationEngine.generateOfflineKhatamSquare(
                intent = intent,
                sacredName = sacredName,
                order = order,
                daySpec = daySpec,
                userAbjadHint = userAbjadHint,
                index = knowledgeIndex
            )
            return KhatamGenerationOutcome(offlineResult, ResponseSource.OFFLINE_CORPUS, offlineCitations)
        }

        return try {
            val result = generateKhatamSquare(
                intent = intent,
                sacredName = sacredName,
                order = order,
                dayLabel = "${daySpec.dayFr} (${daySpec.dayAr})",
                fawatihLetter = daySpec.fawatihLetter,
                userAbjadHint = userAbjadHint
            )
            KhatamGenerationOutcome(result, ResponseSource.GEMINI_ONLINE, citations)
        } catch (err: Exception) {
            if (engineMode == AiEngineMode.AUTO && isOfflineNetworkFailure(err)) {
                val (offlineResult, offlineCitations) = OfflineDivinationEngine.generateOfflineKhatamSquare(
                    intent = intent,
                    sacredName = sacredName,
                    order = order,
                    daySpec = daySpec,
                    userAbjadHint = userAbjadHint,
                    index = knowledgeIndex
                )
                KhatamGenerationOutcome(offlineResult, ResponseSource.OFFLINE_CORPUS, offlineCitations)
            } else {
                throw err
            }
        }
    }

    internal fun buildRamlInterpretationPrompt(
        question: String,
        houses: List<GeomanticFigure>,
        isCustomOverride: Boolean,
        notationModel: NotationModel = NotationModel.SAHEL
    ): String {
        val effectiveQuestion = question.trim().ifBlank {
            "Lecture générale complète de ce tirage : situation du consultant, forces en présence, issue et conseil spirituel."
        }
        val formatHouse: (Int) -> String = { idx ->
            val fig = houses[idx]
            val meta = GeomancyEngine.housesMeta[idx]
            "M${meta.number} (${meta.nameFr} / ${meta.nameAr}) : ${displayFigureName(fig, notationModel)}, " +
                "Élément=${fig.element.labelFr}, Qualité=${fig.quality.labelFr}, Mouvement=${fig.movement.labelFr}, " +
                "Points=${fig.dotCount}, Astre=${fig.planetFr}, Signe=${fig.zodiacFr}"
        }
        val counts = GeomanticElement.entries.associateWith { elem ->
            houses.count { it.element == elem }
        }
        val overrideNote = if (isCustomOverride) {
            "Note méthodologique : L'utilisateur a ajusté manuellement certaines Filles ou Nièces en mode Étude ; les Témoins (M13–M14), le Juge (M15) et le Conclave (M16) ont été recalculés à partir des rangs présents."
        } else {
            "Note méthodologique : Tirage canonique complet dérivé des 4 Mères (M1–M4) selon les règles classiques d'Ilm al-Raml."
        }
        val recurring = houses.groupingBy { it.id }
            .eachCount()
            .filterValues { it >= 2 }
            .entries
            .sortedByDescending { it.value }
            .joinToString(", ") { (id, count) ->
                val f = GeomancyEngine.figureById(id)
                val positions = houses.indices.filter { houses[it].id == id }.joinToString("+") { "M${it + 1}" }
                "${displayFigureName(f, notationModel)} ×$count [$positions]"
            }.ifBlank { "Aucune répétition majeure" }

        val excerpts = knowledgeIndex.search(
            query = "$effectiveQuestion ${displayFigureName(houses[0], notationModel)} ${displayFigureName(houses[14], notationModel)}",
            topK = 3,
            preferredManuscripts = setOf(ManuscriptId.BULUGH, ManuscriptId.FALK, ManuscriptId.MADAAN, ManuscriptId.QAWL_JAMI),
            notationModel = notationModel
        )
        val ragSection = knowledgeIndex.formatForGeminiPrompt(excerpts)

        val mothersBlock = (0..3).joinToString("\n") { "- ${formatHouse(it)}" }
        val daughtersBlock = (4..7).joinToString("\n") { "- ${formatHouse(it)}" }
        val nephewsBlock = (8..11).joinToString("\n") { "- ${formatHouse(it)}" }
        val courtBlock = (12..15).joinToString("\n") { "- ${formatHouse(it)}" }

        val namingRule = if (notationModel == NotationModel.SAHEL) {
            "Emploie en priorité les noms ouest-africains des figures (Sedjou, Adama, Malidjou, Bayaro, Tontigui, Garib, Lomara, Moussa, Kalalaw, Solomana, Ali, Noussira, Inzan, Mangouchi, Massaman, Alou)."
        } else {
            "Utilise uniquement les noms arabes et français des figures."
        }

        return """
            Tu es un maître érudit et respectueux en Ilm al-Raml (علم الرمل) et Khatam Souleyman (خاتم سليمان), s'appuyant fidèlement sur les traités classiques : Madaan ul Raml, Al-Falk Al-Mashhoun, Bulugh al-Amal, Al-Qawl al-Jami‘ et Kitāb fī ‘Ilm al-Raml.
            Réponds en français limpide, structuré et profond, sans utiliser de suites ASCII de points/tirets. $namingRule

            Question / intention du consultant :
            "$effectiveQuestion"

            $overrideNote

            Équilibre élémentaire du Takht (sur 16 maisons) :
            - Feu (نار) : ${counts[GeomanticElement.FEU] ?: 0}
            - Air (هواء) : ${counts[GeomanticElement.AIR] ?: 0}
            - Eau (ماء) : ${counts[GeomanticElement.EAU] ?: 0}
            - Terre (تراب) : ${counts[GeomanticElement.TERRE] ?: 0}
            Passations / répétitions notables : $recurring

            1) Les 4 Mères (الأمهات — M1 à M4) :
            $mothersBlock

            2) Les 4 Filles (البنات — M5 à M8) :
            $daughtersBlock

            3) Les 4 Nièces (الأحفاد — M9 à M12) :
            $nephewsBlock

            4) Les Témoins, le Juge et le Conclave (الشاهدان والميزان والعاقبة — M13 à M16) :
            $courtBlock
            ${if (ragSection.isNotBlank()) "\n$ragSection" else ""}

            Structure attendue :
            1. Lecture des 4 Mères (M1–M4) : état du consultant, ressources, entourage et fondement.
            2. Dynamique des Filles (M5–M8) et des Nièces (M9–M12) : évolution, obstacles, projets, alliances et passages (passations).
            3. Sentence des Témoins (M13–M14), du Juge M15 (parité ${if (houses[14].dotCount % 2 == 0) "paire conforme" else "impaire — avertissement d'étude"}) et du Conclave M16 (M15+M1).
            4. Équilibre élémentaire & synthèse claire répondant directement à la question.
            5. Recommandation spirituelle sobre (Zikr, nom divin ou verset de la Fātiḥa harmonisé avec la figure dominante).
        """.trimIndent()
    }

    fun streamRamlInterpretation(
        question: String,
        houses: List<GeomanticFigure>,
        isCustomOverride: Boolean
    ): Flow<String> {
        val prompt = buildRamlInterpretationPrompt(question, houses, isCustomOverride)
        return streamText(prompt)
    }

    fun streamRamlInterpretationWithMode(
        question: String,
        houses: List<GeomanticFigure>,
        isCustomOverride: Boolean,
        notationModel: NotationModel,
        engineMode: AiEngineMode
    ): Flow<AiStreamPayload> {
        if (engineMode == AiEngineMode.OFFLINE_CORPUS) {
            return flow {
                val offline = OfflineDivinationEngine.interpretRamlCast(
                    question = question,
                    houses = houses,
                    isCustomOverride = isCustomOverride,
                    notationModel = notationModel,
                    index = knowledgeIndex
                )
                emit(AiStreamPayload(offline.text, ResponseSource.OFFLINE_CORPUS, offline.citations))
            }
        }

        val excerpts = knowledgeIndex.search(
            query = "$question ${displayFigureName(houses[0], notationModel)} ${displayFigureName(houses[14], notationModel)}",
            topK = 3,
            preferredManuscripts = setOf(ManuscriptId.BULUGH, ManuscriptId.FALK, ManuscriptId.MADAAN, ManuscriptId.QAWL_JAMI),
            notationModel = notationModel
        )
        val citations = excerpts.map { it.citation }
        val prompt = buildRamlInterpretationPrompt(question, houses, isCustomOverride, notationModel)

        return streamText(prompt)
            .map { partial ->
                AiStreamPayload(text = partial, source = ResponseSource.GEMINI_ONLINE, citations = citations)
            }
            .catch { err ->
                if (engineMode == AiEngineMode.AUTO && isOfflineNetworkFailure(err)) {
                    val offline = OfflineDivinationEngine.interpretRamlCast(
                        question = question,
                        houses = houses,
                        isCustomOverride = isCustomOverride,
                        notationModel = notationModel,
                        index = knowledgeIndex
                    )
                    emit(AiStreamPayload(offline.text, ResponseSource.OFFLINE_CORPUS, offline.citations))
                } else {
                    throw err
                }
            }
    }

    suspend fun consultRamlAndKhatam(question: String): String {
        val prompt = """
            Tu es un maître érudit en Ilm al-Raml (علم الرمل) et Khatam Souleyman (خاتم سليمان) d'après les traités classiques (Madaan ul Raml, Al-Falk Al-Mashhoun, Bulugh al-Amal, Khatam Souleyman AS).
            Question du consultant :
            "$question"

            Rédige une réponse sage, respectueuse et structurée en français expliquant :
            1. Les Maisons géomantiques concernées (parmi M1 à M16).
            2. Les figures indicatrices clés (avec leurs noms arabes et français) et leur équilibre élémentaire.
            3. La recommandation de Khatam / Zikr / verset de la Fātiḥa associée pour l'ouverture et la sérénité.
        """.trimIndent()
        return generateText(prompt)
    }

    fun streamOracleMasterConsultation(
        oracleResult: OracleConsultationResult,
        consultantName: String,
        silentIntention: String,
        model: NotationModel
    ): Flow<String> = streamOracleMasterConsultationWithMode(
        oracleResult = oracleResult,
        consultantName = consultantName,
        silentIntention = silentIntention,
        model = model,
        engineMode = AiEngineMode.CLOUD_GEMINI
    ).map { it.text }

    fun streamOracleMasterConsultationWithMode(
        oracleResult: OracleConsultationResult,
        consultantName: String,
        silentIntention: String,
        model: NotationModel,
        engineMode: AiEngineMode
    ): Flow<AiStreamPayload> {
        if (engineMode == AiEngineMode.OFFLINE_CORPUS) {
            return flow {
                val offline = OfflineDivinationEngine.consultOracleMaster(
                    oracleResult = oracleResult,
                    consultantName = consultantName,
                    silentIntention = silentIntention,
                    notationModel = model,
                    index = knowledgeIndex
                )
                emit(AiStreamPayload(offline.text, ResponseSource.OFFLINE_CORPUS, offline.citations))
            }
        }

        val houses = oracleResult.houses
        val taskin = oracleResult.selectedTaskin
        val formatHouse: (Int) -> String = { idx ->
            val fig = houses[idx]
            val meta = GeomancyEngine.housesMeta[idx]
            "M${meta.number} (${meta.nameFr} / ${meta.nameAr}) : ${displayFigureName(fig, model)} [${fig.element.labelFr}, ${fig.quality.labelFr}, ${fig.movement.labelFr}]"
        }
        val restList = if (oracleResult.restMatchesInTaskin.isEmpty()) {
            "Aucune figure assise chez elle dans ce Taskīn"
        } else {
            oracleResult.restMatchesInTaskin.joinToString(", ") { "M${it.houseNumber} (${displayFigureName(it.figure, model)})" }
        }
        val speakerLine = if (consultantName.isNotBlank()) "Nom du consultant : $consultantName." else "Le consultant est venu s'asseoir devant toi sans donner son nom."
        val intentionLine = if (silentIntention.isNotBlank()) "Question ou note mentionnée : \"$silentIntention\"." else "Le consultant garde sa question secrète : révèle-lui son Ḍamīr."

        val excerpts = knowledgeIndex.search(
            query = "${taskin.nameFr} ${oracleResult.primaryDamir.houseMeta.nameFr} ${displayFigureName(houses[0], model)} $silentIntention",
            topK = 3,
            preferredManuscripts = setOf(ManuscriptId.BULUGH, ManuscriptId.FALK, ManuscriptId.KASSIBO, ManuscriptId.MADAAN),
            notationModel = model
        )
        val citations = excerpts.map { it.citation }
        val ragSection = knowledgeIndex.formatForGeminiPrompt(excerpts)

        val prompt = """
            Tu es un grand Maître géomancien (Mu‘allim al-Raml / Karamoko) expérimenté dans les traités classiques (Bulūgh al-Amal, Al-Falk Al-Mashhoun, ‘Amalī Kitāb-i Raml, Madaan ul Raml) et la tradition ouest-africaine (Kassibo / Ali Kaïtina).
            Parle directement au consultant à la deuxième personne (« tu » / « mon fils/ma fille » ou son nom s'il est donné), d'une voix sage, pénétrante, posée et authentique — comme une vraie consultation en tête-à-tête devant le sable sacré. Pas de listes robotiques ni d'ASCII.

            Contexte exact du tirage et du Taskīn choisi :
            - Référentiel de notation actif : ${model.labelFr} (${model.labelAr})
            - Taskīn retenu pour cette consultation : ${taskin.nameFr} (${taskin.nameAr}) — ${taskin.ruleSummaryFr}
            - $speakerLine
            - $intentionLine
            - Figures au repos dans ce Taskīn : $restList
            - Siège naturel de M1 (où se porte le cœur du consultant dans ce Taskīn) : M${oracleResult.consultantHeartHouseInTaskin}
            - Indice spécifique du Taskīn : ${oracleResult.taskinSpecificMetricLabelFr}
            - Ḍamīr révélé par convergence : M${oracleResult.primaryDamir.houseNumber} (${oracleResult.primaryDamir.houseMeta.nameFr} / ${oracleResult.primaryDamir.aliKaitinaLabel}) avec ${oracleResult.primaryDamir.resolvedName} (${oracleResult.primaryDamir.reasonsFr.joinToString(" ; ")})

            Les 16 Maisons calculées depuis les 4 Mères (M1–M4) :
            - Mères : ${(0..3).joinToString(" | ", transform = formatHouse)}
            - Filles : ${(4..7).joinToString(" | ", transform = formatHouse)}
            - Nièces : ${(8..11).joinToString(" | ", transform = formatHouse)}
            - Témoins, Juge & Conclave : ${(12..15).joinToString(" | ", transform = formatHouse)}
            ${if (ragSection.isNotBlank()) "\n$ragSection" else ""}

            Structure ta parole orale de Maître Géomancien en 5 temps fluides :
            1. Ce que je vois sur toi dès l'instant où tu t'assois (lecture vivante de M1 ${displayFigureName(houses[0], model)}, caractère, souci présent, où repose ton esprit en M${oracleResult.consultantHeartHouseInTaskin}).
            2. Révélation de ton Ḍamīr (dévoile avec assurance la maison M${oracleResult.primaryDamir.houseNumber} et l'enjeu secret qui t'occupe).
            3. Ce que dit particulièrement le ${taskin.nameFr} (interprétation des demeures au repos ou de la règle propre à ce Taskīn).
            4. Le verdict de la Cour (Témoins M13–M14, Juge M15 ${displayFigureName(houses[14], model)} et Conclave M16 ${displayFigureName(houses[15], model)}).
            5. Prescriptions du Maître : attitude concrète à adopter, écueil à éviter, et un Zikr ou Nom Divin discret adapté à l'élément manquant.
        """.trimIndent()

        return streamText(prompt)
            .map { partial ->
                AiStreamPayload(text = partial, source = ResponseSource.GEMINI_ONLINE, citations = citations)
            }
            .catch { err ->
                if (engineMode == AiEngineMode.AUTO && isOfflineNetworkFailure(err)) {
                    val offline = OfflineDivinationEngine.consultOracleMaster(
                        oracleResult = oracleResult,
                        consultantName = consultantName,
                        silentIntention = silentIntention,
                        notationModel = model,
                        index = knowledgeIndex
                    )
                    emit(AiStreamPayload(offline.text, ResponseSource.OFFLINE_CORPUS, offline.citations))
                } else {
                    throw err
                }
            }
    }
}
