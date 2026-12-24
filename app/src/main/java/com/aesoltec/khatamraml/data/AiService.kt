package com.aesoltec.khatamraml.data

import kotlinx.coroutines.flow.Flow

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

    /** Generates a structured JSON string conforming to the Khatam magic-square schema. */
    suspend fun generateKhatamJson(prompt: String): String
}
