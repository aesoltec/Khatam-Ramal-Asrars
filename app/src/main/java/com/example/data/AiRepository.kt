package com.example.data

import android.util.Log
import com.example.geomancy.GeomancyEngine
import com.example.geomancy.GeomanticElement
import com.example.geomancy.GeomanticFigure
import com.example.geomancy.OracleConsultationResult
import com.example.khatam.KhatamOrder
import com.example.khatam.KhatamSquareResult
import com.example.khatam.parseKhatamSquareJson
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "AiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class AiRepository {
    private val khatamSquareSchema = Schema.obj(
        properties = mapOf(
            "titleFr" to Schema.string(description = "Titre poétique en français du Khatam / Wafq"),
            "titleAr" to Schema.string(description = "Titre traditionnel en arabe"),
            "divineNameAr" to Schema.string(description = "Nom Divin (al-Asmā’ al-Ḥusnā) approprié en arabe avec vocalisation"),
            "divineNameTranslit" to Schema.string(description = "Translittération du Nom Divin (ex: Ya Fattāḥu)"),
            "fawatihLetterAr" to Schema.string(description = "Une lettre des 7 Fawātiḥ parmi ف ج ش ث ظ خ ز"),
            "abjadTotal" to Schema.integer(description = "Valeur numérique totale Abjad Kabīr calculée pour ce sceau"),
            "magicConstant" to Schema.integer(description = "Constante magique exacte (somme de chaque ligne, colonne et diagonale)"),
            "gridSize" to Schema.integer(description = "Ordre N du carré magique (3, 4 ou 5)"),
            "cells" to Schema.array(
                items = Schema.integer(),
                description = "Tableau plat ligne par ligne (row-major) de exactement N*N entiers positifs formant un carré magique parfait"
            ),
            "sacredVerseAr" to Schema.string(description = "Verset coranique court (ex: de la Fatiha ou autre verset authentique) en arabe"),
            "sacredVerseFr" to Schema.string(description = "Traduction française fidèle du verset"),
            "recommendedDay" to Schema.string(description = "Jour de la semaine recommandé"),
            "recommendedTime" to Schema.string(description = "Moment/heure spirituelle recommandée (ex: après Fajr ou avant le coucher)"),
            "recommendedZikrCount" to Schema.integer(description = "Nombre traditionnel de récitations (ex: 100, 313, 489 ou valeur Abjad)"),
            "incenseNote" to Schema.string(description = "Conseil d'encens / fumigation traditionnelle (ex: lubān, oud, bois d'aloès)"),
            "ritualInstructions" to Schema.string(description = "Instructions traditionnelles claires d'écriture et de pratique (feuille blanche, lavage ou port)"),
            "spiritualCommentary" to Schema.string(description = "Explication spirituelle et numérique en français de l'harmonie de ce carré")
        )
    )

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )
    }

    private fun createKhatamJsonModel(modelName: String, level: ThinkingLevel): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = khatamSquareSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )
    }

    private val primaryModel by lazy {
        createModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val primaryKhatamModel by lazy {
        createKhatamJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackKhatamModel by lazy {
        createKhatamJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T = runWithFallback(primaryModel, fallbackModel, block)

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateText(prompt: String): String {
        return runWithFallback { model ->
            val response = model.generateContent(prompt)
            response.text ?: throw IllegalStateException("Model returned empty response")
        }
    }

    fun streamText(prompt: String): Flow<String> = flow {
        val fullText = runWithFallback { model ->
            val sb = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    emit(sb.toString())
                }
            }
            sb.toString()
        }
        if (fullText.isEmpty()) {
            throw IllegalStateException("Model returned empty response stream")
        }
    }

    suspend fun generateKhatamSquare(
        intent: String,
        sacredName: String,
        order: KhatamOrder,
        dayLabel: String,
        fawatihLetter: String,
        userAbjadHint: Int
    ): KhatamSquareResult {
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

        val prompt = """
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
        """.trimIndent()

        val jsonString = runWithFallback(
            primary = primaryKhatamModel,
            fallback = fallbackKhatamModel
        ) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Le modèle Gemini a retourné un carré vide.")
        }

        return parseKhatamSquareJson(jsonString, intent = intent)
    }

    fun streamRamalInterpretation(
        question: String,
        houses: List<GeomanticFigure>,
        isCustomOverride: Boolean
    ): Flow<String> {
        val effectiveQuestion = question.trim().ifBlank {
            "Lecture générale complète de ce tirage : situation du consultant, forces en présence, issue et conseil spirituel."
        }
        val formatHouse: (Int) -> String = { idx ->
            val fig = houses[idx]
            val meta = GeomancyEngine.housesMeta[idx]
            "M${meta.number} (${meta.nameFr} / ${meta.nameAr}) : ${fig.nameAr} — ${fig.nameFr} (${fig.tradName}), " +
                "Élément=${fig.element.labelFr}, Qualité=${fig.quality.labelFr}, Mouvement=${fig.movement.labelFr}, " +
                "Points=${fig.dotCount}, Astre=${fig.planetFr}, Signe=${fig.zodiacFr}"
        }
        val counts = GeomanticElement.entries.associateWith { elem ->
            houses.count { it.element == elem }
        }
        val overrideNote = if (isCustomOverride) {
            "Note méthodologique : L'utilisateur a ajusté manuellement certaines Filles ou Nièces en mode Étude ; les Témoins (M13–M14), le Juge (M15) et le Conclave (M16) ont été recalculés à partir des rangs présents."
        } else {
            "Note méthodologique : Tirage canonique complet dérivé des 4 Mères (M1–M4) selon les règles classiques d'Ilm al-Ramal."
        }
        val recurring = houses.groupingBy { it.id }
            .eachCount()
            .filterValues { it >= 2 }
            .entries
            .sortedByDescending { it.value }
            .joinToString(", ") { (id, count) ->
                val f = GeomancyEngine.figureById(id)
                val positions = houses.indices.filter { houses[it].id == id }.joinToString("+") { "M${it + 1}" }
                "${f.nameFr} (${f.nameAr}) ×$count [$positions]"
            }.ifBlank { "Aucune répétition majeure" }

        val mothersBlock = (0..3).joinToString("\n") { "- ${formatHouse(it)}" }
        val daughtersBlock = (4..7).joinToString("\n") { "- ${formatHouse(it)}" }
        val nephewsBlock = (8..11).joinToString("\n") { "- ${formatHouse(it)}" }
        val courtBlock = (12..15).joinToString("\n") { "- ${formatHouse(it)}" }

        val prompt = """
            Tu es un maître érudit et respectueux en Ilm al-Ramal (علم الرمل) et Khatam Souleyman (خاتم سليمان), s'appuyant fidèlement sur les traités classiques : Madaan ul Ramal, Al-Falk Al-Mashhoun, Bulugh al-Amal et Kitāb fī ‘Ilm al-Ramal.
            Réponds en français limpide, structuré et profond, sans utiliser de suites ASCII de points/tirets. Utilise uniquement les noms arabes et français des figures.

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

            Structure attendue :
            1. Lecture des 4 Mères (M1–M4) : état du consultant, ressources, entourage et fondement.
            2. Dynamique des Filles (M5–M8) et des Nièces (M9–M12) : évolution, obstacles, projets, alliances et passages (passations).
            3. Sentence des Témoins (M13–M14), du Juge M15 (parité ${if (houses[14].dotCount % 2 == 0) "paire conforme" else "impaire — avertissement d'étude"}) et du Conclave M16 (M15+M1).
            4. Équilibre élémentaire & synthèse claire répondant directement à la question.
            5. Recommandation spirituelle sobre (Zikr, nom divin ou verset de la Fātiḥa harmonisé avec la figure dominante).
        """.trimIndent()
        return streamText(prompt)
    }

    suspend fun consultRamalAndKhatam(question: String): String {
        val prompt = """
            Tu es un maître érudit en Ilm al-Ramal (علم الرمل) et Khatam Souleyman (خاتم سليمان) d'après les traités classiques (Madaan ul Ramal, Al-Falk Al-Mashhoun, Bulugh al-Amal, Khatam Souleyman AS).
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
        model: com.example.geomancy.NotationModel
    ): Flow<String> {
        val houses = oracleResult.houses
        val taskin = oracleResult.selectedTaskin
        val formatHouse: (Int) -> String = { idx ->
            val fig = houses[idx]
            val meta = GeomancyEngine.housesMeta[idx]
            "M${meta.number} (${meta.nameFr} / ${meta.nameAr}) : ${fig.nameFr} (${fig.nameAr}) [${fig.binaryCode}, ${fig.element.labelFr}, ${fig.quality.labelFr}, ${fig.movement.labelFr}]"
        }
        val restList = if (oracleResult.restMatchesInTaskin.isEmpty()) {
            "Aucune figure assise chez elle dans ce Taskīn"
        } else {
            oracleResult.restMatchesInTaskin.joinToString(", ") { "M${it.houseNumber} (${it.figure.nameFr})" }
        }
        val speakerLine = if (consultantName.isNotBlank()) "Nom du consultant : $consultantName." else "Le consultant est venu s'asseoir devant toi sans donner son nom."
        val intentionLine = if (silentIntention.isNotBlank()) "Question ou note mentionnée : \"$silentIntention\"." else "Le consultant garde sa question secrète : révèle-lui son Ḍamīr."

        val prompt = """
            Tu es un grand Maître géomancien (Mu‘allim al-Raml / Karamoko) expérimenté dans les traités classiques (Bulūgh al-Amal, Al-Falk Al-Mashhoun, ‘Amalī Kitāb-i Raml, Madaan ul Ramal) et la tradition ouest-africaine (Kassibo / Ali Kaïtina).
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

            Structure ta parole orale de Maître Géomancien en 5 temps fluides :
            1. Ce que je vois sur toi dès l'instant où tu t'assois (lecture vivante de M1 ${houses[0].nameFr}, caractère, souci présent, où repose ton esprit en M${oracleResult.consultantHeartHouseInTaskin}).
            2. Révélation de ton Ḍamīr (dévoile avec assurance la maison M${oracleResult.primaryDamir.houseNumber} et l'enjeu secret qui t'occupe).
            3. Ce que dit particulièrement le ${taskin.nameFr} (interprétation des demeures au repos ou de la règle propre à ce Taskīn).
            4. Le verdict de la Cour (Témoins M13–M14, Juge M15 ${houses[14].nameFr} et Conclave M16 ${houses[15].nameFr}).
            5. Prescriptions du Maître : attitude concrète à adopter, écueil à éviter, et un Zikr ou Nom Divin discret adapté à l'élément manquant.
        """.trimIndent()
        return streamText(prompt)
    }
}
