package com.aesoltec.khatamraml.data

import com.aesoltec.khatamraml.geomancy.GeomancyEngine
import com.aesoltec.khatamraml.khatam.KhatamOrder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Unit tests for [AiRepository] using a fake [AiService] implementation.
 * Verifies prompt construction, streaming delegation, structured JSON parsing,
 * and defensive error handling on empty responses.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiRepositoryTest {

    private class FakeAiService(
        var textResponse: String = "Réponse simulée",
        var streamChunks: List<String> = listOf("Part 1 ", "Part 1 Part 2"),
        var khatamJsonResponse: String = ""
    ) : AiService {
        var lastPrompt: String? = null

        override suspend fun generateText(prompt: String): String {
            lastPrompt = prompt
            return textResponse
        }

        override fun streamText(prompt: String): Flow<String> {
            lastPrompt = prompt
            return flowOf(*streamChunks.toTypedArray())
        }

        override suspend fun generateKhatamJson(prompt: String): String {
            lastPrompt = prompt
            return khatamJsonResponse
        }
    }

    @Test
    fun `generateKhatamSquare builds strict prompt and parses returned JSON`() = runTest {
        val validJson = """
            {
              "titleFr": "Wafq d'Ouverture",
              "titleAr": "وفق الفتح",
              "divineNameAr": "يا فتاح",
              "divineNameTranslit": "Ya Fattāḥu",
              "fawatihLetterAr": "ف",
              "abjadTotal": 489,
              "magicConstant": 18,
              "gridSize": 3,
              "cells": [5, 10, 3, 4, 6, 8, 9, 2, 7]
            }
        """.trimIndent()
        val fake = FakeAiService(khatamJsonResponse = validJson)
        val repo = AiRepository(aiService = fake)

        val result = repo.generateKhatamSquare(
            intent = "Ouverture et clarté",
            sacredName = "Fattah",
            order = KhatamOrder.MUTHALLATH,
            dayLabel = "Dimanche",
            fawatihLetter = "ف",
            userAbjadHint = 489
        )

        val prompt = fake.lastPrompt.orEmpty()
        assertTrue(prompt.contains("Ouverture et clarté"))
        assertTrue(prompt.contains("3 × 3"))
        assertTrue(prompt.contains("489"))
        assertEquals("Wafq d'Ouverture", result.titleFr)
        assertTrue(result.verification.isPerfect)
    }

    @Test(expected = IllegalStateException::class)
    fun `generateKhatamSquare throws on blank JSON response`() = runTest {
        val fake = FakeAiService(khatamJsonResponse = "   ")
        val repo = AiRepository(aiService = fake)

        repo.generateKhatamSquare(
            intent = "Protection",
            sacredName = "",
            order = KhatamOrder.MURABBA,
            dayLabel = "Lundi",
            fawatihLetter = "ج",
            userAbjadHint = 0
        )
    }

    @Test
    fun `streamRamlInterpretation embeds all 16 houses and streams chunks`() = runTest {
        val fake = FakeAiService(streamChunks = listOf("Lecture ", "Lecture complète"))
        val repo = AiRepository(aiService = fake)
        val houses = GeomancyEngine.buildShieldFromMothers(
            GeomancyEngine.figureById(1),
            GeomancyEngine.figureById(2),
            GeomancyEngine.figureById(3),
            GeomancyEngine.figureById(4)
        )

        val emitted = repo.streamRamlInterpretation(
            question = "Issue du voyage",
            houses = houses,
            isCustomOverride = false
        ).toList()

        assertEquals(listOf("Lecture ", "Lecture complète"), emitted)
        val prompt = fake.lastPrompt.orEmpty()
        assertTrue(prompt.contains("Ilm al-Raml"))
        assertTrue(prompt.contains("Issue du voyage"))
        assertTrue(prompt.contains("M1 ("))
        assertTrue(prompt.contains("M16 ("))
        assertTrue(prompt.contains("Tirage canonique complet"))
    }

    @Test
    fun `buildRamlInterpretationPrompt notes study mode override when true`() {
        val repo = AiRepository(aiService = FakeAiService())
        val houses = GeomancyEngine.buildShieldFromMothers(
            GeomancyEngine.figureById(1),
            GeomancyEngine.figureById(2),
            GeomancyEngine.figureById(3),
            GeomancyEngine.figureById(4)
        )

        val prompt = repo.buildRamlInterpretationPrompt("", houses, isCustomOverride = true)
        assertTrue(prompt.contains("mode Étude"))
        assertTrue(prompt.contains("Lecture générale complète"))
    }
}
