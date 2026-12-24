package com.aesoltec.khatamraml.khatam

import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Unit tests covering [MagicSquareVerifier], [AbjadCalculator], and
 * [parseKhatamSquareJson] (uses Robolectric because org.json runs on Android).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KhatamParserAndVerifierTest {

    @Test
    fun `verify validates canonical 3x3 4x4 and 5x5 magic squares`() {
        val loShu = listOf(4, 9, 2, 3, 5, 7, 8, 1, 6)
        val res3 = MagicSquareVerifier.verify(size = 3, cells = loShu, expectedConstant = 15)
        assertTrue(res3.isPerfect)
        assertTrue(res3.hasDistinctCells)
        assertEquals(listOf(15, 15, 15), res3.rowSums)
        assertEquals(listOf(15, 15, 15), res3.colSums)
        assertEquals(15, res3.mainDiagSum)
        assertEquals(15, res3.antiDiagSum)

        val murabba = listOf(16, 3, 2, 13, 5, 10, 11, 8, 9, 6, 7, 12, 4, 15, 14, 1)
        val res4 = MagicSquareVerifier.verify(size = 4, cells = murabba, expectedConstant = 34)
        assertTrue(res4.isPerfect)
        assertTrue(res4.hasDistinctCells)

        val mukhammas = listOf(
            17, 24, 1, 8, 15,
            23, 5, 7, 14, 16,
            4, 6, 13, 20, 22,
            10, 12, 19, 21, 3,
            11, 18, 25, 2, 9
        )
        val res5 = MagicSquareVerifier.verify(size = 5, cells = mukhammas, expectedConstant = 65)
        assertTrue(res5.isPerfect)
        assertTrue(res5.hasDistinctCells)
    }

    @Test
    fun `shifting every cell by k adds N times k to the magic constant`() {
        val base = listOf(4, 9, 2, 3, 5, 7, 8, 1, 6)
        val k = 10
        val shifted = base.map { it + k }
        val expected = 15 + 3 * k
        val verification = MagicSquareVerifier.verify(size = 3, cells = shifted, expectedConstant = expected)
        assertTrue(verification.isPerfect)
        assertTrue(verification.hasDistinctCells)
    }

    @Test
    fun `verify detects broken sums duplicate cells and invalid dimensions`() {
        val broken = listOf(5, 9, 2, 3, 5, 7, 8, 1, 6)
        val resBroken = MagicSquareVerifier.verify(size = 3, cells = broken, expectedConstant = 15)
        assertFalse(resBroken.isPerfect)
        assertFalse(resBroken.hasDistinctCells)

        val resInvalidSize = MagicSquareVerifier.verify(size = 0, cells = emptyList(), expectedConstant = 15)
        assertFalse(resInvalidSize.isPerfect)

        val resWrongCount = MagicSquareVerifier.verify(size = 3, cells = listOf(1, 2, 3), expectedConstant = 15)
        assertFalse(resWrongCount.isPerfect)
    }

    @Test
    fun `toArabicIndic converts ASCII digits while keeping separators`() {
        assertEquals("١٢ | ٠٩", MagicSquareVerifier.toArabicIndic("12 | 09"))
    }

    @Test
    fun `AbjadCalculator computes Arabic and Latin values accurately`() {
        // الله = 1 + 30 + 30 + 5 = 66
        assertEquals(66, AbjadCalculator.compute("الله"))
        // محمد = 40 + 8 + 40 + 4 = 92
        assertEquals(92, AbjadCalculator.compute("محمد"))
        // Whitespace and unknown punctuation are ignored
        assertEquals(66, AbjadCalculator.compute("  الله ! "))
        // Empty input yields zero
        assertEquals(0, AbjadCalculator.compute("   "))
        // Latin approximation: "ab" = 1 + 2 = 3
        assertEquals(3, AbjadCalculator.compute("AB"))
    }

    @Test
    fun `parseKhatamSquareJson parses valid 3x3 payload and computes verification`() {
        val json = """
            {
              "titleFr": "Sceau de Paix",
              "titleAr": "خاتم السلام",
              "divineNameAr": "يا سلام",
              "divineNameTranslit": "Ya Salāmu",
              "fawatihLetterAr": "ف",
              "abjadTotal": 131,
              "magicConstant": 15,
              "gridSize": 3,
              "cells": [4, 9, 2, 3, 5, 7, 8, 1, 6],
              "sacredVerseAr": "سلام قولا من رب رحيم",
              "sacredVerseFr": "Paix, parole venant d'un Seigneur Miséricordieux",
              "recommendedDay": "Dimanche",
              "recommendedTime": "Après Fajr",
              "recommendedZikrCount": 131,
              "incenseNote": "Lubān",
              "ritualInstructions": "Écrire sur papier blanc",
              "spiritualCommentary": "Harmonie parfaite base 15"
            }
        """.trimIndent()

        val result = parseKhatamSquareJson(json, intent = "Sérénité")
        assertEquals("Sceau de Paix", result.titleFr)
        assertEquals("Sérénité", result.intent)
        assertEquals(3, result.gridSize)
        assertEquals(15, result.magicConstant)
        assertEquals(9, result.valueAt(0, 1))
        assertTrue(result.verification.isPerfect)
        assertTrue(result.toShareableText(useArabicNumerals = false).contains("Sceau de Paix"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `parseKhatamSquareJson rejects mismatched cell count`() {
        val json = """{"gridSize": 3, "cells": [1, 2, 3, 4]}"""
        parseKhatamSquareJson(json, intent = "Test")
    }

    @Test(expected = JSONException::class)
    fun `parseKhatamSquareJson rejects malformed JSON`() {
        parseKhatamSquareJson("{not valid json", intent = "Test")
    }
}
