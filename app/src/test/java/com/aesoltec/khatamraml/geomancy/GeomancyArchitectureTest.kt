package com.aesoltec.khatamraml.geomancy

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.aesoltec.khatamraml.data.LocalRamlStore
import com.aesoltec.khatamraml.data.ManuscriptCatalog
import com.aesoltec.khatamraml.data.ManuscriptId
import com.aesoltec.khatamraml.data.PageVisual
import com.aesoltec.khatamraml.geomancy.books.al_fulk.GeomancyDataAlFulk
import com.aesoltec.khatamraml.geomancy.books.al_qawl.GeomancyDataAlQawl
import com.aesoltec.khatamraml.geomancy.books.bulugh.BulughBookData
import com.aesoltec.khatamraml.geomancy.books.bulugh.GeomancyDataBulugh
import com.aesoltec.khatamraml.geomancy.books.madaan.GeomancyDataMadaan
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

    @Test
    fun `al qawl parses verified p5 table overrides fallback and flags id3 anomaly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val rawJson = context.assets.open(GeomancyDataAlQawl.ASSET_PATH)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }

        val root = JSONObject(rawJson)
        assertEquals(58, root.getJSONArray("pages").length())

        GeomancyDataAlQawl.clearCacheForTesting()
        val data = GeomancyDataAlQawl.load(context)
        val table = data.defaultElementTable
        assertNotNull(table)
        assertEquals(5, table?.pdfPage)
        assertEquals(VerificationStatus.VERIFIED, table?.verificationStatus)

        assertEquals(GeomanticElement.FEU, GeomancyDataAlQawl.resolveElement(15, data).element)
        assertEquals(DataProvenance.BOOK_EXPLICIT, GeomancyDataAlQawl.resolveElement(15, data).provenance)
        assertEquals(GeomanticElement.TERRE, GeomancyDataAlQawl.resolveElement(12, data).element)
        assertEquals(GeomanticElement.AIR, GeomancyDataAlQawl.resolveElement(16, data).element)
        assertEquals(GeomanticElement.EAU, GeomancyDataAlQawl.resolveElement(14, data).element)
        assertEquals(GeomanticElement.EAU, GeomancyDataAlQawl.resolveElement(6, data).element)

        val id3 = GeomancyDataAlQawl.resolveElement(3, data)
        assertEquals(GeomanticElement.AIR, id3.element)
        assertEquals(VerificationStatus.VERIFIED, id3.status)
        assertTrue(id3.note.contains("عتبة داخلة"))
        assertTrue(id3.note.contains("2111"))
        assertTrue(id3.note.contains("Variante traditionnelle"))

        val diffs = GeomancyDataAlQawl.elementDifferencesFromUniversal(data)
        assertTrue(diffs.isNotEmpty())
        assertTrue(diffs.any { it.figureId == 16 && it.universalElement == null })
        assertTrue(diffs.all { it.bookElement != it.universalElement })

        assertEquals("شرق (Est)", GeomancyDataAlQawl.directionForElement(GeomanticElement.FEU, data))
        assertEquals("جنوب (Sud)", GeomancyDataAlQawl.directionForElement(GeomanticElement.TERRE, data))
        assertEquals("غرب (Ouest)", GeomancyDataAlQawl.directionForElement(GeomanticElement.AIR, data))
        assertEquals("شمال (Nord)", GeomancyDataAlQawl.directionForElement(GeomanticElement.EAU, data))
    }

    @Test
    fun `madaan and al fulk remain unverified and delegate to fallback`() {
        assertEquals(VerificationStatus.UNVERIFIED, GeomancyDataMadaan.verificationStatus)
        assertEquals(VerificationStatus.UNVERIFIED, GeomancyDataAlFulk.verificationStatus)

        assertEquals(DataProvenance.UNIVERSAL_FALLBACK, GeomancyDataMadaan.resolveElement(1).provenance)
        assertEquals(DataProvenance.UNKNOWN, GeomancyDataMadaan.resolveElement(16).provenance)

        assertEquals(DataProvenance.UNIVERSAL_FALLBACK, GeomancyDataAlFulk.resolveElement(1).provenance)
        assertEquals(DataProvenance.UNKNOWN, GeomancyDataAlFulk.resolveElement(16).provenance)
    }

    @Test
    fun `worked themes falk_p29 falk_p34_nature and bulugh_marid match computed shields`() {
        val themes = GeomancyEngine.workedManuscriptThemes.associateBy { it.id }

        val falkP29 = themes["falk_p29"]
        assertNotNull(falkP29)
        falkP29?.let { theme ->
            assertEquals(16, theme.houses[6].id)  // M7 = Qabd Dakhil
            assertEquals(1, theme.houses[13].id)  // M14 = Al-Jawdala
            assertEquals(9, theme.houses[14].id)  // M15 = Nusra Kharija
            assertEquals(7, theme.houses[15].id)  // M16 = Humra
            assertTrue(theme.interpretationBullets.any { it.contains("Qabd Dakhil (16)") })
            assertTrue(theme.interpretationBullets.any { it.contains("Al-Jawdala, 1") })
        }

        val falkNature = themes["falk_p34_nature"]
        assertNotNull(falkNature)
        falkNature?.let { theme ->
            val uniqueIds = theme.houses.map { it.id }.toSet()
            assertEquals(15, uniqueIds.size)
            assertFalse(uniqueIds.contains(15))
            assertEquals(theme.houses[11].id, theme.houses[15].id) // M16 == M12
            assertEquals(4, theme.houses[15].id) // Al-Bayad
            assertTrue(theme.interpretationBullets.any { it.contains("Al-Jamā‘a (ID 15") })
        }

        val tabiaTaskin = GeomancyEngine.allTaskins.firstOrNull { it.id == "tabia" }
        assertNotNull(tabiaTaskin)
        tabiaTaskin?.let { taskin ->
            assertEquals(16, taskin.figureIds.toSet().size)
            assertEquals(15, taskin.figureIds.last())
            assertTrue(taskin.ruleSummaryFr.contains("somme des 15 maisons"))
        }

        val bulughMarid = themes["bulugh_marid"]
        assertNotNull(bulughMarid)
        bulughMarid?.let { theme ->
            assertEquals(listOf(1, 2, 2, 7), theme.houses.take(4).map { it.id })
            assertEquals(10, theme.houses[5].id)  // M6 = Al-'Aqla
            assertEquals(10, theme.houses[12].id) // M13 = Al-'Aqla
            assertEquals(13, theme.houses[13].id) // M14 = Tariq
            assertEquals(11, theme.houses[14].id) // M15 = Al-Ijtima'
            assertEquals(5, theme.houses[15].id)  // M16 = Naqi al-Khad
            assertTrue(theme.interpretationBullets.any { it.contains("Taskīn Abdaḥ") })
            assertTrue(theme.interpretationBullets.any { it.contains("Naqī al-Khadd (ID 5)") })
            assertFalse(theme.interpretationBullets.any { it.contains("Note d'audit") })
        }
    }

    @Test
    fun `unverified pages across cleaned manuscripts return null visual instead of modulo spotlight`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val unverifiedSamplePages = mapOf(
            ManuscriptId.MADAAN to listOf(1, 50, 99),
            ManuscriptId.FALK to listOf(1, 100, 400),
            ManuscriptId.KITAB_196 to listOf(1, 40, 150),
            ManuscriptId.QAWL_JAMI to listOf(1, 10, 50),
            ManuscriptId.AIDE_GEOMANCIE to listOf(1, 9, 44),
            ManuscriptId.AMALI_RAML to listOf(1, 25, 110),
            ManuscriptId.KHULASAT_RAML to listOf(1, 15, 55),
            ManuscriptId.MANBA_USUL to listOf(1, 50, 160),
            ManuscriptId.HEBERT to listOf(1, 50, 90)
        )

        for ((manuscript, pages) in unverifiedSamplePages) {
            for (pageNum in pages) {
                val page = ManuscriptCatalog.buildPage(context, manuscript, pageNum)
                assertNull(
                    "Expected null visual for unverified $manuscript p.$pageNum, got ${page.visual}",
                    page.visual
                )
            }
        }
    }

    @Test
    fun `notation model resolver and store persist sahel al qawl and traditional taskin`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = LocalRamlStore(context)
        assertEquals(NotationModel.SAHEL, NotationModel.fromKey(null))
        assertEquals(NotationModel.SAHEL, NotationModel.fromKey("unknown"))

        for (model in NotationModel.entries) {
            store.saveNotationModel(model)
            assertEquals(model, store.loadNotationModel())
        }
        store.saveNotationModel(NotationModel.SAHEL)

        val alQawlData = GeomancyDataAlQawl.load(context)
        val bulughData = GeomancyDataBulugh.load(context)
        val fig3 = GeomancyEngine.figureById(3)
        val fig16 = GeomancyEngine.figureById(16)

        // Sahel: canonical West African names + universal fallback (ID 16 unconfirmed)
        val sahel3 = NotationModelResolver.resolveFigure(fig3, NotationModel.SAHEL, alQawlData, bulughData)
        assertEquals(fig3.canonicalName.ifBlank { fig3.tradName }, sahel3.primaryName)
        val sahel16 = NotationModelResolver.resolveFigure(fig16, NotationModel.SAHEL, alQawlData, bulughData)
        assertNull(sahel16.element.element)
        assertEquals(DataProvenance.UNKNOWN, sahel16.element.provenance)

        // Al-Qawl: verified p. 5 printed Arabic name (ID 3 = عتبة داخلة) + directions + ID 16 AIR
        val alQawl3 = NotationModelResolver.resolveFigure(fig3, NotationModel.AL_QAWL, alQawlData, bulughData)
        assertTrue(alQawl3.primaryName.contains("عتبة داخلة"))
        assertEquals(GeomanticElement.AIR, alQawl3.element.element)
        assertNotNull(alQawl3.directionLabel)
        val alQawl16 = NotationModelResolver.resolveFigure(fig16, NotationModel.AL_QAWL, alQawlData, bulughData)
        assertEquals(GeomanticElement.AIR, alQawl16.element.element)

        // Traditional Taskīn: classical FR/AR names + verified Bulūgh Bāb 5 elements (ID 16 = TERRE)
        val trad3 = NotationModelResolver.resolveFigure(fig3, NotationModel.TRADITIONAL_TASKIN, alQawlData, bulughData)
        assertEquals(fig3.nameFr, trad3.primaryName)
        assertEquals(fig3.nameAr, trad3.secondaryName)
        val trad16 = NotationModelResolver.resolveFigure(fig16, NotationModel.TRADITIONAL_TASKIN, alQawlData, bulughData)
        assertEquals(GeomanticElement.TERRE, trad16.element.element)
    }

    @Test
    fun `aide geomancie course has 45 authentic pages and exact figure spotlight order`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val raw = context.assets.open("courses/aide_geomancie.json").bufferedReader().use { it.readText() }
        val pages = JSONObject(raw).getJSONArray("pages")
        assertEquals(45, pages.length())

        for (i in 0 until pages.length()) {
            val obj = pages.getJSONObject(i)
            val pageNum = obj.getInt("pdfPage")
            assertEquals(i + 1, pageNum)
            val tr = obj.getString("translation")
            assertTrue(tr.isNotBlank())
            assertFalse(tr.contains("prochaine étape de numérisation", ignoreCase = true))
            assertFalse(tr.contains("traduction française intégrale", ignoreCase = true))
        }

        val expectedOrder = listOf(13, 16, 4, 7, 10, 3, 6, 12, 15, 14, 5, 1, 11, 2, 8, 9)
        for (offset in expectedOrder.indices) {
            val page = ManuscriptCatalog.buildPage(context, ManuscriptId.AIDE_GEOMANCIE, 10 + offset)
            val visual = page.visual as? PageVisual.FigureSpotlight
            assertNotNull("Expected FigureSpotlight on AIDE_GEOMANCIE p.${10 + offset}", visual)
            assertEquals(expectedOrder[offset], visual?.figures?.firstOrNull()?.id)
        }
    }

    @Test
    fun `amali raml course has 125 authentic pages, continuous toc, and safe null visuals`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val raw = context.assets.open("courses/amali_raml.json").bufferedReader().use { it.readText() }
        val pages = JSONObject(raw).getJSONArray("pages")
        assertEquals(125, pages.length())

        for (i in 0 until pages.length()) {
            val obj = pages.getJSONObject(i)
            val pageNum = obj.getInt("pdfPage")
            assertEquals(i + 1, pageNum)
            val tr = obj.getString("translation")
            assertTrue("Empty translation on page $pageNum", tr.isNotBlank())
            assertFalse(tr.contains("prochaine étape de numérisation", ignoreCase = true))
            assertFalse(tr.contains("traduction française intégrale", ignoreCase = true))
            assertFalse(tr.contains("Note de vérification", ignoreCase = true))
        }

        val sections = ManuscriptCatalog.tocByManuscript[ManuscriptId.AMALI_RAML].orEmpty()
        assertEquals(8, sections.size)
        assertEquals(1, sections.first().startPage)
        assertEquals(125, sections.last().endPage)
        val coveredPages = sections.flatMap { (it.startPage..it.endPage).toList() }
        assertEquals((1..125).toList(), coveredPages)

        val p1 = ManuscriptCatalog.buildPage(context, ManuscriptId.AMALI_RAML, 1)
        val p4 = ManuscriptCatalog.buildPage(context, ManuscriptId.AMALI_RAML, 4)
        val p125 = ManuscriptCatalog.buildPage(context, ManuscriptId.AMALI_RAML, 125)
        assertTrue(p1.bodyText.contains("‘Amalī Kitāb-i Raml"))
        assertTrue(p4.bodyText.contains("Taskīn Mujannī"))
        assertTrue(p125.bodyText.contains("321"))

        for (p in listOf(1, 20, 40, 60, 80, 125)) {
            assertNull(
                "Expected null visual for AMALI_RAML p.$p until anomalies are arbitrated",
                ManuscriptCatalog.buildPage(context, ManuscriptId.AMALI_RAML, p).visual
            )
        }
    }
}
