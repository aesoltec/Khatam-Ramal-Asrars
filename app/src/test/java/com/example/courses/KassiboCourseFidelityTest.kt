package com.example.courses

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ManuscriptCatalog
import com.example.data.ManuscriptId
import com.example.data.PageVisual
import com.example.geomancy.GeomancyData
import com.example.geomancy.GeomancyEngine
import com.example.geomancy.GeomanticElement
import com.example.geomancy.books.kassibo.KassiboPlateData
import com.example.geomancy.books.kassibo.KassiboPlateFigureEntry
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KassiboCourseFidelityTest {

    @Test
    fun `canonical names and aliases follow decided Liste A`() {
        val byCode = GeomancyData.allFigures.associateBy { it.binaryCode }

        assertEquals("Sedjou", byCode["1121"]?.canonicalName)
        assertTrue(byCode["1121"]?.aliases?.contains("Djanfa Almami") == true)
        assertEquals("Adama", byCode["1222"]?.canonicalName)
        assertEquals("Malidou", byCode["2111"]?.canonicalName)
        assertEquals("Bayaro", byCode["2212"]?.canonicalName)
        assertEquals("Taliki", byCode["1111"]?.canonicalName)
        assertEquals("Inzan", byCode["1212"]?.canonicalName)
        assertEquals("Lomara", byCode["2122"]?.canonicalName)
        assertEquals("Mangouchi", byCode["2221"]?.canonicalName)
        assertEquals("Kalalaw", byCode["1122"]?.canonicalName)
        assertEquals("Solomana", byCode["1221"]?.canonicalName)
        assertEquals("Badra", byCode["2112"]?.canonicalName)
        assertTrue(byCode["2112"]?.aliases?.contains("Saw Badra") == true)
        assertEquals("Nouhkoro", byCode["2211"]?.canonicalName)
        assertEquals("Lawsana", byCode["1112"]?.canonicalName)
        assertEquals("Tontigui", byCode["1211"]?.canonicalName)
        assertEquals("Ousmana", byCode["2121"]?.canonicalName)
        assertTrue(byCode["2121"]?.aliases?.contains("Zounana") == true)
        assertEquals("Siké", byCode["2222"]?.canonicalName)
        assertTrue(byCode["2222"]?.aliases?.containsAll(listOf("Sigué", "Moussa")) == true)
    }

    @Test
    fun `plate 13 preserves source order printed names 4-level patterns and separate internal ids`() {
        val entries = KassiboPlateData.plate13Figures
        assertEquals(16, entries.size)
        assertEquals((1..16).toList(), entries.map { it.sourceNumber })

        val expectedNames = listOf(
            "Janfa almamy", "Adama", "Maleju", "Albayada",
            "Tariki", "N’gansa", "Lumara", "Mankusi",
            "Kalalaw", "Mansa Solomani", "Badara", "Nunkoro",
            "Lusiné", "Tontigi", "Mori Sumana", "Jamati Moussa"
        )
        assertEquals(expectedNames, entries.map { it.sourceName })

        val expectedPatterns = listOf(
            "1121", "1222", "2111", "2212",
            "1111", "1212", "2122", "2221",
            "1122", "1221", "2112", "2211",
            "1112", "1211", "2121", "2222"
        )
        assertEquals(expectedPatterns, entries.map { it.verifiedFourLevelPattern })

        // Every entry keeps a 4-level pattern and its verified internal ID matches that exact binary pattern
        entries.forEach { entry ->
            assertEquals(4, entry.verifiedFourLevelPattern.length)
            assertTrue(entry.verifiedFourLevelPattern.matches(Regex("[12]{4}")))
            val resolved = KassiboPlateData.resolveVerifiedFigure(entry)
            assertNotNull("Missing verified figure for M${entry.sourceNumber}", resolved)
            assertEquals(entry.verifiedFourLevelPattern, resolved!!.binaryCode)
        }

        // Source M# and internal ID are explicitly separate (e.g. M5->13, M6->14, M13->6, M14->5, M15->16, M16->15)
        val byM = entries.associateBy { it.sourceNumber }
        assertEquals(13, byM[5]?.verifiedFigureId)
        assertEquals(14, byM[6]?.verifiedFigureId)
        assertEquals(6, byM[13]?.verifiedFigureId)
        assertEquals(5, byM[14]?.verifiedFigureId)
        assertEquals(16, byM[15]?.verifiedFigureId)
        assertEquals(15, byM[16]?.verifiedFigureId)

        // M12 Nunkoro preserves full 2211 pattern AND documents the 2-2-1 printing omission on p. 13
        val m12 = byM[12]!!
        assertEquals("Nunkoro", m12.sourceName)
        assertEquals("Nouhkoro", m12.canonicalName)
        assertEquals("2211", m12.verifiedFourLevelPattern)
        assertEquals(12, m12.verifiedFigureId)
        val anomalyNote = m12.printingAnomalyNote
        assertNotNull(anomalyNote)
        anomalyNote ?: return
        assertTrue(anomalyNote.contains("2-2-1"))
        assertTrue(anomalyNote.contains("2211"))
        assertTrue(anomalyNote.contains("XII"))
    }

    @Test
    fun `resolveVerifiedFigure returns null with no silent fallback`() {
        val unverified = KassiboPlateFigureEntry(
            sourceNumber = 99,
            sourceName = "Inconnue",
            canonicalName = "Inconnue",
            verifiedFourLevelPattern = "1111",
            verifiedFigureId = null,
            element = null,
            orientation = null,
            elementSourceRef = "",
            sourcePageRef = "test"
        )
        assertNull(KassiboPlateData.resolveVerifiedFigure(unverified))
        assertNull(KassiboPlateData.resolveVerifiedFigureById(null))
        assertEquals(12, GeomancyEngine.figureById(12).id)
    }

    @Test
    fun `ali kaitina elements and orientations preserve source text including m15 and m16`() {
        val byM = KassiboPlateData.plate13Figures.associateBy { it.sourceNumber }

        // Feu : M1, M2, M9 orientales ; M16 occidentale
        listOf(1, 2, 9).forEach { m ->
            assertEquals(GeomanticElement.FEU, byM[m]?.element)
            assertEquals("orientale", byM[m]?.orientation)
        }
        assertEquals(GeomanticElement.FEU, byM[16]?.element)
        assertEquals("occidentale", byM[16]?.orientation)

        // Air : M3, M7, M11 occidentales ; M15 orientale
        listOf(3, 7, 11).forEach { m ->
            assertEquals(GeomanticElement.AIR, byM[m]?.element)
            assertEquals("occidentale", byM[m]?.orientation)
        }
        assertEquals(GeomanticElement.AIR, byM[15]?.element)
        assertEquals("orientale", byM[15]?.orientation)

        // Eau : M4, M5, M6, M13 méridionales
        listOf(4, 5, 6, 13).forEach { m ->
            assertEquals(GeomanticElement.EAU, byM[m]?.element)
            assertEquals("méridionale", byM[m]?.orientation)
        }

        // Terre : M8, M10, M12, M14 septentrionales
        listOf(8, 10, 12, 14).forEach { m ->
            assertEquals(GeomanticElement.TERRE, byM[m]?.element)
            assertEquals("septentrionale", byM[m]?.orientation)
        }
    }

    @Test
    fun `tables pp 9 10 and plate 13 remain separate in data catalog and json`() {
        assertEquals(16, KassiboPlateData.ezZenatiTableP9.size)
        assertEquals(16, KassiboPlateData.page10ComparisonRows.size)
        assertEquals("2211", KassiboPlateData.ezZenatiTableP9[11].fourLevelPattern)
        assertEquals("vent et est", KassiboPlateData.ezZenatiTableP9[2].elementAndOrientation)

        val p10Row15 = KassiboPlateData.page10ComparisonRows[14]
        assertEquals("Mori Zumana", p10Row15.aliKaitinaCol2Name)
        assertEquals("Mori Soumana", p10Row15.aliKaitinaCol3Name)
        assertEquals("Ousmane", p10Row15.bamananLabouretName)
        assertEquals("Ansoumane", p10Row15.sissokoKhassoName)

        val context = ApplicationProvider.getApplicationContext<Context>()
        val page9 = ManuscriptCatalog.buildPage(context, ManuscriptId.KASSIBO, 9)
        val page10 = ManuscriptCatalog.buildPage(context, ManuscriptId.KASSIBO, 10)
        val page13 = ManuscriptCatalog.buildPage(context, ManuscriptId.KASSIBO, 13)
        val page24 = ManuscriptCatalog.buildPage(context, ManuscriptId.KASSIBO, 24)

        assertTrue(page9.visual is PageVisual.KassiboEzZenatiTable)
        assertTrue(page10.visual is PageVisual.KassiboComparativeTablesP10)
        assertTrue(page13.visual is PageVisual.FiguresPlate)
        assertNull(page24.visual)

        // Verify kassibo.json holds 57 pages and populated pp. 9, 10, 13
        val raw = context.assets.open("courses/kassibo.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        val json = JSONObject(raw)
        assertEquals(57, json.getJSONArray("pages").length())
        val p9Json = json.getJSONArray("pages").getJSONObject(8).getString("translation")
        val p10Json = json.getJSONArray("pages").getJSONObject(9).getString("translation")
        val p13Json = json.getJSONArray("pages").getJSONObject(12).getString("translation")
        assertTrue(p9Json.contains("Nacrat ed dakhel"))
        assertTrue(p10Json.contains("TABLEAU D’ALI KAÏTINA"))
        assertTrue(p13Json.contains("2-2-1"))
        assertTrue(p13Json.contains("Lusiné"))
    }
}
