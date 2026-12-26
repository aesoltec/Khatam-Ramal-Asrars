package com.aesoltec.khatamraml.data

import kotlinx.coroutines.flow.Flow

/**
 * Single conversation message passed into multi-turn AI chat sessions.
 * [role] is either `"user"` or `"model"`.
 */
data class ChatTurn(
    val role: String,
    val text: String
)

/**
 * Provider-agnostic contract for generative AI operations used across the app.
 *
 * Implementations encapsulate SDK-specific details (model selection, timeouts,
 * retry/fallback policies, structured JSON schemas) so [AiRepository] and UI
 * layers remain decoupled from Firebase AI Logic and easy to unit test.
 */
interface AiService {
    /** Generates a complete text response for [prompt]. */
    suspend fun generateText(prompt: String): String

    /** Streams cumulative text snapshots for [prompt] as tokens arrive. */
    fun streamText(prompt: String): Flow<String>

    /**
     * Streams cumulative text snapshots for a multi-turn conversation using
     * [systemInstruction], prior [history], and the latest [userMessage].
     * Defaults to flattening into [streamText] so simple fakes remain valid.
     */
    fun streamChat(
        systemInstruction: String,
        history: List<ChatTurn>,
        userMessage: String
    ): Flow<String> {
        val transcript = if (history.isEmpty()) {
            ""
        } else {
            history.joinToString("\n") { turn ->
                val label = if (turn.role == "user") "Consultant" else "Maître"
                "$label : ${turn.text}"
            } + "\n\n"
        }
        return streamText("$systemInstruction\n\n${transcript}Consultant : $userMessage")
    }

    /** Generates a structured JSON string conforming to the Khatam magic-square schema. */
    suspend fun generateKhatamJson(prompt: String): String

    /**
     * Parses a photo of a geomantic drawing (sand/paper) into 4 Mother figure IDs (1..16)
     * plus an optional confidence/reading note via multimodal Gemini Vision.
     */
    suspend fun recognizeCastFromImage(imageBytes: ByteArray, mimeType: String = "image/jpeg"): CastVisionResult {
        throw UnsupportedOperationException("La reconnaissance photo nécessite Gemini Vision en ligne.")
    }
}

/**
 * Result returned by Gemini Vision when reading a hand-drawn geomantic cast.
 */
data class CastVisionResult(
    val motherIds: List<Int>, // Exactly 4 figure IDs (1..16)
    val confidenceNote: String,
    val detectedDetails: String
)
