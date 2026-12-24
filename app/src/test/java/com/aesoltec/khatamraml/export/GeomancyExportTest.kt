package com.aesoltec.khatamraml.export

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.aesoltec.khatamraml.AppRootContent
import com.aesoltec.khatamraml.data.LocalRamlStore
import com.aesoltec.khatamraml.data.SavedRamlReading
import com.aesoltec.khatamraml.geomancy.DamirEngine
import com.aesoltec.khatamraml.geomancy.GeomancyEngine
import com.aesoltec.khatamraml.geomancy.NotationModel
import com.aesoltec.khatamraml.ui.AiViewModel
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GeomancyExportTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleShield() = GeomancyEngine.buildShieldFromMothers(
        GeomancyEngine.figureById(14),
        GeomancyEngine.figureById(5),
        GeomancyEngine.figureById(9),
        GeomancyEngine.figureById(16)
    )

    private fun sampleReading(id: String = "r1"): SavedRamlReading {
        val shield = sampleShield()
        return SavedRamlReading(
            id = id,
            timestampMs = 1_766_570_000_000L,
            titleFr = "Tirage de voyage (Al-Falk)",
            titleAr = "رمل السفر",
            question = "Ce déplacement sera-t-il fructueux ?",
            houseIds = shield.map { it.id },
            overriddenIndices = setOf(12),
            interpretationText = "Les Témoins annoncent une ouverture nette suivie d'un dénouement favorable en M15."
        )
    }

    @Test
    fun `text export formats single reading history and damir report with active notation model`() {
        val reading = sampleReading()
        val singleSahel = GeomancyExportManager.formatReadingAsText(reading, NotationModel.SAHEL)
        assertTrue(singleSahel.contains("KHATAM & RAML"))
        assertTrue(singleSahel.contains("Tirage de voyage (Al-Falk)"))
        assertTrue(singleSahel.contains("Ce déplacement sera-t-il fructueux ?"))
        assertTrue(singleSahel.contains("M1 ("))
        assertTrue(singleSahel.contains("M15 ("))
        assertTrue(singleSahel.contains("Mode Étude"))
        assertTrue(singleSahel.contains("Sahel"))

        val singleTaskin = GeomancyExportManager.formatReadingAsText(reading, NotationModel.TRADITIONAL_TASKIN)
        assertTrue(singleTaskin.contains("Taskīn traditionnel"))

        val historyText = GeomancyExportManager.formatHistoryAsText(
            readings = listOf(reading, sampleReading("r2")),
            model = NotationModel.AL_QAWL
        )
        assertTrue(historyText.contains("Total      : 2 tirage(s)"))
        assertTrue(historyText.contains("CONSULTATION #1"))
        assertTrue(historyText.contains("CONSULTATION #2"))
        assertTrue(historyText.contains("Al-Qawl al-Jāmi‘"))

        val report = DamirEngine.analyze(sampleShield())
        val damirText = GeomancyExportManager.formatDamirReportAsText(
            titleFr = "Al-Falk p. 360",
            subtitleFr = "Test complet",
            report = report,
            model = NotationModel.SAHEL
        )
        assertTrue(damirText.contains("RAPPORT D’ANALYSE DU ḌAMĪR"))
        assertTrue(damirText.contains("CONVERGENCE DES TRADITIONS"))
        assertTrue(damirText.contains("TRADITION OUEST-AFRICAINE (SAHEL / KASSIBO)"))
        assertTrue(damirText.contains("VOIE DU POINT (SAYR AL-NUQṬA"))
        assertTrue(damirText.contains("MÉTHODES ARITHMÉTIQUES & COMBINATOIRES"))
        assertTrue(damirText.contains("Al-Falk p.360"))
    }

    @Test
    fun `pdf export produces valid non empty pdf documents for history single reading and damir report`() {
        val reading = sampleReading()
        val report = DamirEngine.analyze(sampleShield())

        val singleOut = ByteArrayOutputStream()
        GeomancyExportManager.writeReadingPdfToStream(singleOut, reading, NotationModel.SAHEL)
        val singleBytes = singleOut.toByteArray()
        assertTrue("Single reading PDF should not be empty", singleBytes.size > 500)
        assertTrue(String(singleBytes, 0, 5, Charsets.US_ASCII).startsWith("%PDF-"))

        val historyOut = ByteArrayOutputStream()
        GeomancyExportManager.writeHistoryPdfToStream(
            output = historyOut,
            readings = listOf(reading, sampleReading("r2"), sampleReading("r3")),
            model = NotationModel.TRADITIONAL_TASKIN
        )
        val historyBytes = historyOut.toByteArray()
        assertTrue("History PDF should not be empty", historyBytes.size > 800)
        assertTrue(String(historyBytes, 0, 5, Charsets.US_ASCII).startsWith("%PDF-"))

        val damirOut = ByteArrayOutputStream()
        GeomancyExportManager.writeDamirReportPdfToStream(
            output = damirOut,
            titleFr = "Al-Falk p. 360",
            subtitleFr = "Analyse complète",
            report = report,
            model = NotationModel.SAHEL
        )
        val damirBytes = damirOut.toByteArray()
        assertTrue("Damir PDF should not be empty", damirBytes.size > 600)
        assertTrue(String(damirBytes, 0, 5, Charsets.US_ASCII).startsWith("%PDF-"))

        val defaultPdfName = GeomancyExportManager.defaultExportFileName(
            ExportPayload.DamirReport("Al-Falk", "", report),
            ExportFormat.PDF
        )
        val defaultTxtName = GeomancyExportManager.defaultExportFileName(
            ExportPayload.ReadingHistory(listOf(reading)),
            ExportFormat.TEXT
        )
        assertTrue(defaultPdfName.endsWith(".pdf"))
        assertTrue(defaultTxtName.endsWith(".txt"))
    }

    @Test
    fun `ui_exportFormatDialogOpensFromHistorySettingsDamirGuideAndDamirCalculator`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = LocalRamlStore(context)
        store.clearAllReadings()
        val seeded = sampleReading("seeded_export_1")
        store.saveReading(seeded)
        assertFalse(store.loadReadings().isEmpty())

        val vm = AiViewModel().apply { initStorage(context) }
        composeRule.setContent {
            AppRootContent(viewModel = vm)
        }
        composeRule.waitForIdle()

        // 1. Export from Raml History Sheet (All + Item)
        composeRule.onNodeWithTag("nav_dest_raml").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("raml_history_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("history_export_all_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("export_format_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("export_format_pdf_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("export_format_txt_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("export_format_cancel_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("history_export_item_${seeded.id}").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("export_format_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("export_format_cancel_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("history_close_btn").performClick()
        composeRule.waitForIdle()

        // 2. Export from Step 3 of RamlDamirCalculatorCard
        composeRule.onNodeWithTag("damir_calc_next_to_witnesses_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("damir_calc_next_to_result_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("damir_calc_export_btn").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("export_format_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("export_format_cancel_btn").performClick()
        composeRule.waitForIdle()

        // 3. Export from Settings Screen
        composeRule.onNodeWithTag("nav_dest_more").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("more_menu_list")
            .performScrollToNode(hasTestTag("more_item_settings"))
        composeRule.onNodeWithTag("more_item_settings").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("settings_export_history_btn").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("export_format_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("export_format_cancel_btn").performClick()
        composeRule.waitForIdle()

        // 4. Export from Damir Guide Screen
        composeRule.onNodeWithTag("more_sub_back_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("more_menu_list")
            .performScrollToNode(hasTestTag("more_item_damir_guide"))
        composeRule.onNodeWithTag("more_item_damir_guide").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("damir_guide_export_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("export_format_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("export_format_cancel_btn").performClick()
        composeRule.waitForIdle()

        assertNotNull(store.loadReadings().firstOrNull { it.id == seeded.id })
    }
}
