package com.example.geomancy

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.geomancy.books.bulugh.BulughBookData
import com.example.geomancy.books.bulugh.GeomancyDataBulugh
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GeomancyArchitectureTest {

    @Test
    fun `universal figures have 16 unique ids and 4-digit binary codes`() {
        val figures = GeomancyData.allFigures
        assertEquals(16, figures.size)
        assertEquals((1..16).toSet(), figures.map { it.id }.toSet())

        val codes = figures.map { it.binaryCode }.toSet()
        assertEquals(16, codes.size)
        for (fig in figures) {
            assertEquals(4, fig.rows.size)
            assertTrue("Invalid binaryCode ${fig.binaryCode}", fig.binaryCode.matches(Regex("[12]{4}")))
            assertEquals(fig.id, GeometryEngine.findFigureByCode(fig.binaryCode)?.id)
        }
        assertNull(GeometryEngine.findFigureByCode("1234"))
        assertNull(GeometryEngine.findFigureByCode("111"))
    }

    @Test
    fun `universal fallback covers ids 1 to 15 and marks id 16 unknown`() {
        for (id in 1..15) {
            val res = GeomancyData.resolveElement(id, bookClassification = null)
            assertEquals("Expected UNIVERSAL_FALLBACK for ID $id", DataProvenance.UNIVERSAL_FALLBACK, res.provenance)
            assertEquals("Expected PROVISIONAL for ID $id", VerificationStatus.PROVISIONAL, res.status)
            assertNotNull("Expected non-null fallback element for ID $id", res.element)
        }

        val id16 = GeomancyData.resolveElement(16, bookClassification = null)
        assertEquals(DataProvenance.UNKNOWN, id16.provenance)
        assertEquals(VerificationStatus.UNVERIFIED, id16.status)
        assertNull(id16.element)

        assertEquals(
            setOf(5, 6, 9, 10, 14, 15, 16),
            GeomancyData.fallbackDiscrepancies.map { it.figureId }.toSet()
        )
    }

    @Test
    fun `geometry engine combines opposes and builds valid shields`() {
        val jawdala = GeometryEngine.figureById(1)
        val ihyan = GeometryEngine.figureById(2)
        val ankis = GeometryEngine.figureById(8)
        val uqla = GeometryEngine.figureById(10)
        val jamaa = GeometryEngine.figureById(15)
        val qabdDakhil = GeometryEngine.figureById(16)

        assertEquals(jamaa.id, GeometryEngine.combineFigures(ihyan, ihyan).id)
        assertEquals(uqla.id, GeometryEngine.combineFigures(ihyan, ankis).id)
        assertEquals(qabdDakhil.id, GeometryEngine.combineFigures(jawdala, ihyan).id)

        for (fig in GeomancyData.allFigures) {
            val opp = GeometryEngine.oppositeFigure(fig)
            assertEquals(fig.rows.map { !it }, opp.rows)
            assertEquals(fig.id, GeometryEngine.oppositeFigure(opp).id)
        }

        val shield = GeometryEngine.buildShieldFromMothers(
            GeometryEngine.figureById(2),
            GeometryEngine.figureById(5),
            GeometryEngine.figureById(9),
            GeometryEngine.figureById(6)
        )
        assertEquals(16, shield.size)
        val judge = shield[14]
        assertEquals("Judge M15 must always have an even dot count", 0, judge.dotCount % 2)
        assertEquals(GeometryEngine.combineFigures(judge, shield[0]).id, shield[15].id)

        // Verify parity holds across a second set of mothers
        val natureShield = GeometryEngine.buildShieldFromMothers(
            GeometryEngine.figureById(7),
            GeometryEngine.figureById(2),
            GeometryEngine.figureById(6),
            GeometryEngine.figureById(5)
        )
        assertEquals(
            listOf(7, 2, 6, 5, 3, 14, 12, 8, 9, 16, 1, 4, 10, 13, 11),
            natureShield.take(15).map { it.id }
        )
        assertEquals((1..16).toSet() - 15, natureShield.take(15).map { it.id }.toSet())
        assertEquals(0, natureShield[14].dotCount % 2)
        assertEquals(4, natureShield[15].id)

        assertEquals(GeometryEngine.combineFigures(jawdala, ihyan).id, GeometryEngine.nazar(jawdala).id)
        assertEquals(GeometryEngine.combineFigures(jawdala, GeometryEngine.figureById(7)).id, GeometryEngine.nutq(jawdala).id)
        assertEquals(GeometryEngine.combineFigures(jawdala, GeometryEngine.figureById(4)).id, GeometryEngine.ittisal(jawdala).id)
        assertEquals(GeometryEngine.combineFigures(jawdala, ankis).id, GeometryEngine.infisal(jawdala).id)
        assertEquals(GeometryEngine.combineFigures(jawdala, GeometryEngine.figureById(14)).id, GeometryEngine.shahid(jawdala).id)
    }

    @Test
    fun `bulugh json parses 98 pages verified bab5 table and taskin statuses`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val rawJson = context.assets.open(GeomancyDataBulugh.ASSET_PATH)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }

        val root = JSONObject(rawJson)
        assertEquals(98, root.getJSONArray("pages").length())

        val bookData = GeomancyDataBulugh.parseFromJson(rawJson)
        assertEquals(98, bookData.totalPages)
        assertEquals("BULUGH", bookData.manuscriptId)

        val bab5 = bookData.elementTables.firstOrNull { it.id == "bulugh_bab5_elements" }
        assertNotNull(bab5)
        assertEquals(VerificationStatus.VERIFIED, bab5!!.verificationStatus)
        assertEquals(10, bab5.pdfPage)
        assertEquals("9", bab5.printedPage)
        assertEquals(listOf(2, 9, 1, 14), bab5.groups[GeomanticElement.FEU])
        assertEquals(listOf(7, 3, 6, 11), bab5.groups[GeomanticElement.AIR])
        assertEquals(listOf(4, 13, 5, 12), bab5.groups[GeomanticElement.EAU])
        assertEquals(listOf(8, 10, 16, 15), bab5.groups[GeomanticElement.TERRE])
        assertEquals((1..16).toSet(), bab5.groups.values.flatten().toSet())

        // Verified Taskīn Abdaḥ
        val abdah = bookData.taskinById("bulugh_abdah")
        assertNotNull(abdah)
        assertEquals(VerificationStatus.VERIFIED, abdah!!.verificationStatus)
        assertEquals(
            listOf(2, 7, 9, 4, 14, 11, 6, 8, 10, 16, 1, 12, 5, 3, 13, 15),
            abdah.figureIds
        )
        assertEquals((1..16).toSet(), abdah.figureIds.toSet())
        assertTrue(bookData.verifiedTaskins.any { it.id == "bulugh_abdah" })

        // Verified Taskīn al-Taskīn (Bāb 9, p. 12 imp. / PDF p. 13)
        val bab9 = bookData.taskinById("bulugh_bab9_taskin")
        assertNotNull(bab9)
        assertEquals(VerificationStatus.VERIFIED, bab9!!.verificationStatus)
        assertEquals(
            listOf(2, 16, 14, 15, 1, 10, 8, 7, 4, 9, 12, 6, 13, 3, 11, 5),
            bab9.figureIds
        )
        assertEquals((1..16).toSet(), bab9.figureIds.toSet())
        assertTrue(bookData.verifiedTaskins.any { it.id == "bulugh_bab9_taskin" })

        // Printing anomaly: Bāb 8 has only 12 printed glyphs (missing 6, 7, 8, 10)
        val bab8 = bookData.taskinById("bulugh_bab8_portraits")
        assertNotNull(bab8)
        assertEquals(VerificationStatus.PRINTING_ANOMALY, bab8!!.verificationStatus)
        assertTrue(bab8.figureIds.isEmpty())
        assertEquals(
            listOf(16, 9, 4, 13, 1, 14, 15, 11, 3, 2, 12, 5),
            bab8.printedFigureIds
        )
        assertFalse(bookData.verifiedTaskins.any { it.id == "bulugh_bab8_portraits" })

        // Printing anomalies excluded from verifiedTaskins (pp. 56–57 imp.)
        val anomalyTaskinIds = listOf(
            "bulugh_daira_bazdah",
            "bulugh_p56_zinati",
            "bulugh_p56_ayqagh",
            "bulugh_p56_mizaj",
            "bulugh_kawakib_p57"
        )
        for (id in anomalyTaskinIds) {
            val taskin = bookData.taskinById(id)
            assertNotNull("Missing taskin $id", taskin)
            assertEquals("Expected PRINTING_ANOMALY for $id", VerificationStatus.PRINTING_ANOMALY, taskin!!.verificationStatus)
            assertTrue("Expected empty figureIds for $id", taskin.figureIds.isEmpty())
            assertFalse("Anomaly $id must not appear in verifiedTaskins", bookData.verifiedTaskins.any { it.id == id })
        }
        val daira = bookData.taskinById("bulugh_daira_bazdah")!!
        assertEquals(16, daira.printedFigureIds.size)
        assertEquals(4, daira.printedFigureIds.last())
        assertEquals(
            listOf(12, 1, 15, 11, 4, 13, 10, 6),
            bookData.taskinById("bulugh_kawakib_p57")!!.printedFigureIds
        )

        // Letter mappings verification statuses & printed copyist sequence
        val jawdalaAuthor = bookData.letterMappings.firstOrNull { it.id == "bulugh_jawdala_author" }
        assertNotNull(jawdalaAuthor)
        assertEquals(VerificationStatus.VERIFIED, jawdalaAuthor!!.verificationStatus)
        val p49Table = bookData.letterMappings.firstOrNull { it.id == "bulugh_p49_table" }
        assertNotNull(p49Table)
        assertEquals(VerificationStatus.VERIFIED, p49Table!!.verificationStatus)
        val copyist = bookData.letterMappings.firstOrNull { it.id == "bulugh_huruf_copyist" }
        assertNotNull(copyist)
        assertEquals(VerificationStatus.PRINTING_ANOMALY, copyist!!.verificationStatus)
        assertEquals(
            listOf(2, 8, 7, 4, 9, 12, 3, 6, 1, 5, 16, 14, 15, 10, 11, 13),
            copyist.entries.map { it.figureId }
        )

        // All documented pending verifications remain tracked
        val pendingIds = bookData.pendingVerifications.map { it.id }.toSet()
        assertTrue(pendingIds.contains("bulugh_bab6_directions"))
        assertTrue(pendingIds.contains("bulugh_bab8_missing_4"))
        assertTrue(pendingIds.contains("bulugh_daira_pos16"))
        assertTrue(pendingIds.contains("bulugh_p56_p57_anomalies"))
        assertTrue(pendingIds.contains("bulugh_bazdah_strip_source"))
        assertTrue(pendingIds.contains("bulugh_ousmana_zounana"))
    }

    @Test
    fun `bulugh explicit elements override universal fallback while empty book falls back`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val bookData = GeomancyDataBulugh.load(context)

        // ID 9: Bulūgh explicit FEU overrides universal fallback TERRE
        val id9 = GeomancyDataBulugh.resolveElement(9, bookData)
        assertEquals(GeomanticElement.FEU, id9.element)
        assertEquals(DataProvenance.BOOK_EXPLICIT, id9.provenance)
        assertEquals(VerificationStatus.VERIFIED, id9.status)

        // ID 14: Bulūgh explicit FEU overrides universal fallback EAU
        val id14 = GeomancyDataBulugh.resolveElement(14, bookData)
        assertEquals(GeomanticElement.FEU, id14.element)
        assertEquals(DataProvenance.BOOK_EXPLICIT, id14.provenance)
        assertEquals(GeomanticElement.FEU, GeomancyDataBulugh.resolveFigure(14, bookData).element)

        // ID 16: Bulūgh explicit TERRE overrides universal UNKNOWN
        val id16 = GeomancyDataBulugh.resolveElement(16, bookData)
        assertEquals(GeomanticElement.TERRE, id16.element)
        assertEquals(DataProvenance.BOOK_EXPLICIT, id16.provenance)
        assertEquals(GeomanticElement.TERRE, GeomancyDataBulugh.resolveFigure(16, bookData).element)

        // Empty book falls back to universal reference or UNKNOWN
        val emptyBook = BulughBookData(
            manuscriptId = "EMPTY",
            titleFr = "Empty",
            titleAr = "",
            author = "",
            edition = "",
            totalPages = 0,
            elementTables = emptyList(),
            taskins = emptyList(),
            letterMappings = emptyList(),
            pendingVerifications = emptyList()
        )
        val fallback14 = GeomancyDataBulugh.resolveElement(14, emptyBook)
        assertEquals(GeomanticElement.EAU, fallback14.element)
        assertEquals(DataProvenance.UNIVERSAL_FALLBACK, fallback14.provenance)

        val unknown16 = GeomancyDataBulugh.resolveElement(16, emptyBook)
        assertNull(unknown16.element)
        assertEquals(DataProvenance.UNKNOWN, unknown16.provenance)
    }
}
