package com.aesoltec.khatamraml.geomancy

import com.aesoltec.khatamraml.data.CourseReferencesCatalog
import com.aesoltec.khatamraml.data.ReferenceCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WestAfricanNamesAndReferencesTest {

    @Test
    fun localizeCourseText_replacesArabicAndTransliteratedFigureNames_inSahelMode() {
        val sample = "En M1 figure [fig:1] (الجودلة / Al-Jawdala), puis الأحيان et راية الفرح, enfin قبض خارج."
        val localized = WestAfricanFigureNames.localizeCourseText(sample, NotationModel.SAHEL)

        assertTrue("Expected [fig:1] preserved", localized.contains("[fig:1]"))
        assertTrue("Expected Sedjou", localized.contains("Sedjou"))
        assertTrue("Expected Adama", localized.contains("Adama"))
        assertTrue("Expected Malidou", localized.contains("Malidou"))
        assertTrue("Expected Inzan", localized.contains("Inzan"))
        assertFalse("Arabic figure name should be replaced", localized.contains("الجودلة"))
        assertFalse("Arabic figure name should be replaced", localized.contains("الأحيان"))
        assertFalse("Arabic figure name should be replaced", localized.contains("راية الفرح"))
        assertFalse("Arabic figure name should be replaced", localized.contains("قبض خارج"))
    }

    @Test
    fun localizeCourseText_keepsOriginalText_inTraditionalAndAlQawlModes() {
        val sample = "Al-Jawdala (الجودلة) et Al-Bayad (البياض)."
        assertEquals(sample, WestAfricanFigureNames.localizeCourseText(sample, NotationModel.TRADITIONAL_TASKIN))
        assertEquals(sample, WestAfricanFigureNames.localizeCourseText(sample, NotationModel.AL_QAWL))
    }

    @Test
    fun localizeCourseText_cleansDuplicatedParentheticals() {
        val sample = "Adama (الأحيان) et Inzan (Qabd Kharij)."
        val localized = WestAfricanFigureNames.localizeCourseText(sample, NotationModel.SAHEL)
        assertEquals("Adama et Inzan.", localized)
    }

    @Test
    fun curatedReferencesCatalog_containsValidPagesAndSixteenHouseEntries() {
        val entries = CourseReferencesCatalog.curatedEntries()
        assertTrue(entries.any { it.category == ReferenceCategory.TASKIN })
        assertTrue(entries.any { it.category == ReferenceCategory.THEME })
        assertTrue(entries.any { it.category == ReferenceCategory.SCHEMA })
        assertTrue(entries.any { it.category == ReferenceCategory.TABLE })

        entries.forEach { entry ->
            assertTrue(
                "Invalid pdfPage ${entry.pdfPage} for ${entry.id} (${entry.manuscriptId})",
                entry.pdfPage in 1..entry.manuscriptId.totalPages
            )
            if (entry.figureIds != null) {
                assertEquals(
                    "16 houses expected for ${entry.id}",
                    16,
                    entry.figureIds.size
                )
            }
        }
        assertEquals(9, entries.count { it.category == ReferenceCategory.TASKIN })
        assertEquals(8, entries.count { it.category == ReferenceCategory.THEME })
    }

    @Test
    fun oracleCompareAcrossAllTaskins_returnsNineValidRows() {
        val mothers = listOf(
            GeomancyEngine.figureById(2),
            GeomancyEngine.figureById(5),
            GeomancyEngine.figureById(9),
            GeomancyEngine.figureById(6)
        )
        val rows = OracleConsultationEngine.compareAcrossAllTaskins(mothers, model = NotationModel.SAHEL)
        assertEquals(9, rows.size)
        rows.forEach { row ->
            assertTrue("heartHouse out of bounds", row.heartHouse in 1..16)
            assertTrue("topDamirHouse out of bounds", row.topDamirHouse in 1..16)
            assertTrue("camp1RelativeSeat out of bounds", row.camp1RelativeSeat in 1..16)
            assertTrue("camp2RelativeSeat out of bounds", row.camp2RelativeSeat in 1..16)
            assertTrue("topDamirName should be non-blank", row.topDamirName.isNotBlank())
        }
    }

    @Test
    fun confirmedWestAfricanNames_matchBinaryCodes_forIds5_9_10() {
        val byCode = GeomancyEngine.allFigures.associateBy { it.binaryCode }

        assertEquals("Tontigui", byCode["1211"]?.canonicalName)
        assertEquals("Tontigui", byCode["1211"]?.tradName)

        assertEquals("Kalalaw", byCode["1122"]?.canonicalName)
        assertEquals("Kalalaw", byCode["1122"]?.tradName)

        assertEquals("Solomana", byCode["1221"]?.canonicalName)
        assertEquals("Solomana", byCode["1221"]?.tradName)
    }
}
