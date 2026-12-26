package com.aesoltec.khatamraml.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "FirebaseAiService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

/**
 * [AiService] implementation backed by Firebase AI Logic (Gemini models).
 *
 * Uses a primary model with automatic fallback to a lightweight model on
 * timeouts and transient server errors, while failing fast on configuration
 * or App Check errors.
 */
class FirebaseAiService : AiService {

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

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createKhatamJsonModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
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

    private val primaryModel by lazy { createModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackModel by lazy { createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }
    private val primaryKhatamModel by lazy { createKhatamJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW) }
    private val fallbackKhatamModel by lazy { createKhatamJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL) }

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
        primary: GenerativeModel = primaryModel,
        fallback: GenerativeModel = fallbackModel,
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

    override suspend fun generateText(prompt: String): String =
        runWithFallback { model ->
            val response = model.generateContent(prompt)
            response.text ?: throw IllegalStateException("Model returned empty response")
        }

    override fun streamText(prompt: String): Flow<String> = flow {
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

    override fun streamChat(
        systemInstruction: String,
        history: List<ChatTurn>,
        userMessage: String
    ): Flow<String> = flow {
        val sysContent = content { text(systemInstruction) }
        val primaryChatModel = Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            systemInstruction = sysContent,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
        val fallbackChatModel = Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            systemInstruction = sysContent,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
        val sdkHistory = history.map { turn ->
            content(role = turn.role) { text(turn.text) }
        }
        val fullText = runWithFallback(
            primary = primaryChatModel,
            fallback = fallbackChatModel
        ) { model ->
            val chat = model.startChat(history = sdkHistory)
            val sb = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    sb.append(delta)
                    emit(sb.toString())
                }
            }
            sb.toString()
        }
        if (fullText.isEmpty()) {
            throw IllegalStateException("Model returned empty chat response stream")
        }
    }

    override suspend fun generateKhatamJson(prompt: String): String =
        runWithFallback(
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

    override suspend fun recognizeCastFromImage(imageBytes: ByteArray, mimeType: String): CastVisionResult {
        val bitmap = android.graphics.BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
            ?: throw IllegalArgumentException("Impossible de décoder cette image.")
        val visionSchema = Schema.obj(
            properties = mapOf(
                "motherCodes" to Schema.array(
                    items = Schema.string(),
                    description = "Exactement 4 codes binaires de haut en bas (ex: 1211, 2212, 1122, 1221) pour les 4 Mères M1, M2, M3, M4 de droite à gauche."
                ),
                "confidenceNote" to Schema.string(description = "Estimation claire de la fiabilité de lecture en français"),
                "detectedDetails" to Schema.string(description = "Détails observés sur le sable ou le papier (alignements, traits, incertitudes)")
            )
        )
        val prompt = """
            Analyse cette photo d'un tirage géomantique (‘Ilm al-Raml) tracé sur le sable ou le papier.
            Identifie les 4 figures Mères (M1, M2, M3, M4) en lisant de DROITE à GAUCHE sur la rangée supérieure.
            Pour chaque figure, renvoie son code binaire à 4 chiffres de HAUT en BAS :
            - '1' pour un point unique (• / impair)
            - '2' pour deux points (•• / trait — / pair)
            Indique également ton niveau de confiance et signale toute zone ambiguë afin que l'utilisateur puisse corriger avant validation.
        """.trimIndent()
        val visionPrimary = Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = visionSchema
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
        val visionFallback = Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = visionSchema
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
        val jsonText = runWithFallback(primary = visionPrimary, fallback = visionFallback) { model ->
            val resp = model.generateContent(
                content {
                    image(bitmap)
                    text(prompt)
                }
            )
            resp.text ?: throw IllegalStateException("Aucune figure détectée par Gemini Vision.")
        }
        val obj = org.json.JSONObject(jsonText)
        val arr = obj.optJSONArray("motherCodes")
        val ids = buildList {
            if (arr != null) {
                for (i in 0 until minOf(arr.length(), 4)) {
                    val code = arr.optString(i).trim()
                    val matched = com.aesoltec.khatamraml.geomancy.GeomancyEngine.allFigures
                        .firstOrNull { it.binaryCode == code }
                    add(matched?.id ?: 13)
                }
            }
        }
        require(ids.size == 4) { "Gemini Vision n'a pas pu isoler les 4 figures Mères (codes détectés : ${ids.size})." }
        return CastVisionResult(
            motherIds = ids,
            confidenceNote = obj.optString("confidenceNote", "Vérifiez chaque figure avant de valider le tirage."),
            detectedDetails = obj.optString("detectedDetails", "")
        )
    }
}
