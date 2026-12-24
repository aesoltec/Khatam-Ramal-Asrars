package com.aesoltec.khatamraml.geomancy

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.aesoltec.khatamraml.AppRootContent
import com.aesoltec.khatamraml.data.LocalRamlStore
import com.aesoltec.khatamraml.ui.AiViewModel
import com.aesoltec.khatamraml.ui.MainDestination
import com.aesoltec.khatamraml.ui.OracleConsultationMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OracleConsultationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `oracle engine provides all 9 taskins and varies reading and rest logic by taskin`() {
        val taskins = OracleConsultationEngine.allOracleTaskins
        assertEquals(9, taskins.size)
        assertTrue(taskins.any { it.id == "sahel_kassibo" })
        GeomancyEngine.allTaskins.forEach { t ->
            assertTrue("Missing Taskin ${t.id}", taskins.any { it.id == t.id })
        }

        // Fixed 4 Mothers matching Sahel rest seats on M1..M4
        val sahelTaskin = OracleConsultationEngine.taskinById("sahel_kassibo")
        val mothers = listOf(
            GeomancyEngine.figureById(sahelTaskin.figureIds[0]),
            GeomancyEngine.figureById(sahelTaskin.figureIds[1]),
            GeomancyEngine.figureById(sahelTaskin.figureIds[2]),
            GeomancyEngine.figureById(sahelTaskin.figureIds[3])
        )

        val sahelRes = OracleConsultationEngine.analyze(
            mothers = mothers,
            taskin = sahelTaskin,
            consultantName = "Amadou"
        )
        val abdahRes = OracleConsultationEngine.analyze(
            mothers = mothers,
            taskin = OracleConsultationEngine.taskinById("abdah"),
            consultantName = "Amadou"
        )
        val bazdahRes = OracleConsultationEngine.analyze(
            mothers = mothers,
            taskin = OracleConsultationEngine.taskinById("bazdah"),
            consultantName = "Amadou"
        )
        val addadRes = OracleConsultationEngine.analyze(
            mothers = mothers,
            taskin = OracleConsultationEngine.taskinById("addad"),
            consultantName = "Amadou"
        )

        // Canonical derivation check for Daughters (M5..M8), Nephews (M9..M12), Witnesses, Judge, Conclave
        assertEquals(16, sahelRes.houses.size)
        val expectedShield = GeomancyEngine.buildShieldFromMothers(mothers[0], mothers[1], mothers[2], mothers[3])
        assertEquals(expectedShield.map { it.id }, sahelRes.houses.map { it.id })
        assertEquals(expectedShield.map { it.id }, abdahRes.houses.map { it.id })

        // Rest matches in Sahel MUST include M1..M4 because we chose M1..M4 at rest in sahel_kassibo
        assertTrue(sahelRes.restMatchesInTaskin.size >= 4)
        assertEquals(1, sahelRes.consultantHeartHouseInTaskin)

        // Different Taskins produce distinct Taskin-specific metrics, heart seats, and readings
        assertNotEquals(sahelRes.taskinSpecificMetricLabelFr, bazdahRes.taskinSpecificMetricLabelFr)
        assertNotEquals(abdahRes.taskinSpecificMetricLabelFr, addadRes.taskinSpecificMetricLabelFr)
        assertNotEquals(sahelRes.pronouncement.taskinReadingFr, abdahRes.pronouncement.taskinReadingFr)
        assertTrue(sahelRes.pronouncement.masterGreetingFr.contains("Amadou"))
        assertTrue(sahelRes.pronouncement.damirRevelationFr.isNotBlank())
        assertTrue(sahelRes.pronouncement.courtVerdictFr.isNotBlank())
        assertTrue(sahelRes.pronouncement.masterAdviceFr.isNotBlank())

        val shared = bazdahRes.formatFullVerdictForShare(NotationModel.SAHEL)
        assertTrue(shared.contains("ORACLE ‘ILM AL-RAML"))
        assertTrue(shared.contains("Taskīn retenu"))
        assertTrue(shared.contains("Ḍamīr révélé"))
    }

    @Test
    fun `ui_oracleSpaceSelectTaskinMothersRevealDamirSaveAndExport`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = LocalRamlStore(context)
        store.clearAllReadings()

        val vm = AiViewModel().apply { initStorage(context) }
        composeRule.setContent {
            AppRootContent(viewModel = vm)
        }
        composeRule.waitForIdle()

        // 1. Open Oracle directly from primary navigation bar
        composeRule.onNodeWithTag("nav_dest_oracle").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(MainDestination.ORACLE, vm.currentDestination.value)
        composeRule.onNodeWithTag("oracle_header_card").assertIsDisplayed()

        // 2. Enter consultant name
        composeRule.onNodeWithTag("oracle_screen_list")
            .performScrollToNode(hasTestTag("oracle_name_input"))
        composeRule.onNodeWithTag("oracle_name_input").performTextInput("Moussa")
        composeRule.waitForIdle()

        // 3. Switch Taskin to Bazdah and verify VM state changes
        composeRule.onNodeWithTag("oracle_screen_list")
            .performScrollToNode(hasTestTag("oracle_taskin_section"))
        composeRule.onNodeWithTag("oracle_taskin_bazdah").performClick()
        composeRule.waitForIdle()
        assertEquals("bazdah", vm.oracleTaskinId.value)

        // 4. Pick figures for Mothers M1 and M2 among the 16 figures
        composeRule.onNodeWithTag("oracle_screen_list")
            .performScrollToNode(hasTestTag("oracle_mothers_section"))
        composeRule.onNodeWithTag("oracle_mother_slot_1").performScrollTo().performClick()
        composeRule.onNodeWithTag("oracle_pick_fig_5").performScrollTo().performClick()
        composeRule.waitForIdle()
        // Active slot auto-advances to M2, pick figure 14
        composeRule.onNodeWithTag("oracle_pick_fig_14").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(5, vm.oracleMothers.value[0].id)
        assertEquals(14, vm.oracleMothers.value[1].id)
        composeRule.onNodeWithTag("oracle_derived_preview").performScrollTo().assertIsDisplayed()

        // 5. Reveal Damir & Master Verdict
        composeRule.onNodeWithTag("oracle_reveal_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("oracle_screen_list")
            .performScrollToNode(hasTestTag("oracle_shield_card"))
        composeRule.onNodeWithTag("oracle_shield_card").assertIsDisplayed()

        composeRule.onNodeWithTag("oracle_screen_list")
            .performScrollToNode(hasTestTag("oracle_damir_revelation_card"))
        composeRule.onNodeWithTag("oracle_damir_revelation_card").assertIsDisplayed()

        composeRule.onNodeWithTag("oracle_screen_list")
            .performScrollToNode(hasTestTag("oracle_master_verdict_card"))
        composeRule.onNodeWithTag("oracle_master_verdict_card").assertIsDisplayed()

        // 6. Save Oracle consultation to local history
        composeRule.onNodeWithTag("oracle_save_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        val savedReadings = store.loadReadings()
        assertFalse(savedReadings.isEmpty())
        assertTrue(savedReadings.first().titleFr.contains("Oracle"))

        // 7. Open Export dialog (PDF / TXT) from Oracle verdict card
        composeRule.onNodeWithTag("oracle_export_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("export_format_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("export_format_cancel_btn").performClick()
        composeRule.waitForIdle()

        // 8. Also verify More menu item navigates back into Oracle
        composeRule.onNodeWithTag("nav_dest_more").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("more_menu_list")
            .performScrollToNode(hasTestTag("more_item_oracle"))
        composeRule.onNodeWithTag("more_item_oracle").performClick()
        composeRule.waitForIdle()
        assertEquals(MainDestination.ORACLE, vm.currentDestination.value)
    }

    @Test
    fun `oracle duel mode compares camps with 4 classical methods and strict pdf citations`() {
        val taskin = OracleConsultationEngine.sahelKassiboTaskin
        val mothers = listOf(
            GeomancyEngine.figureById(1), // Djanfa Almamy
            GeomancyEngine.figureById(2), // Adama
            GeomancyEngine.figureById(7), // Lomara
            GeomancyEngine.figureById(8)  // Mangouchi
        )

        val res = OracleConsultationEngine.analyze(
            mothers = mothers,
            taskin = taskin,
            consultantName = "Club Étoile (M1)",
            camp2Name = "Club Espoir (M7)",
            silentIntention = "Victoire dans la finale de football"
        )

        assertNotNull(res.duelAnalysis)
        val duel = res.duelAnalysis!!
        assertEquals("Club Étoile (M1)", duel.camp1Name)
        assertEquals("Club Espoir (M7)", duel.camp2Name)

        // 1. Direct combat (M1 vs M7)
        assertEquals(res.houses[0].id, duel.directCombat.camp1Figure.id)
        assertEquals(res.houses[6].id, duel.directCombat.camp2Figure.id)
        assertTrue(duel.directCombat.camp1PowerScore > 0)
        assertTrue(duel.directCombat.camp2PowerScore > 0)
        assertTrue(duel.directCombat.explanationFr.contains("M1"))
        assertTrue(duel.directCombat.explanationFr.contains("M7"))
        assertTrue(duel.directCombat.explanationFr.contains("Al-Fulk, imp. 152–153"))

        // 2. Armies comparison (odd vs even houses)
        assertEquals(8, duel.armiesComparison.oddHousesFigures.size)
        assertEquals(8, duel.armiesComparison.evenHousesFigures.size)
        assertTrue(duel.armiesComparison.camp1FasteCount in 0..8)
        assertTrue(duel.armiesComparison.camp2FasteCount in 0..8)
        assertTrue(duel.armiesComparison.explanationFr.contains("Al-Fulk, imp. 156"))

        // 3. Modulo 9 remainder (Al-Ghalib wa-l-Maghlub)
        assertTrue(duel.moduloNineRule.camp1Remainder in 1..9)
        assertTrue(duel.moduloNineRule.camp2Remainder in 1..9)
        assertTrue(duel.moduloNineRule.poeticVersesFr.contains("le plus petit surpasse"))
        assertTrue(duel.moduloNineRule.ruleAppliedFr.isNotBlank())
        assertTrue(duel.moduloNineRule.explanationFr.contains("Al-Fulk, imp. 154–156"))
        assertTrue(duel.moduloNineRule.explanationFr.contains("Bulūgh, imp. 96"))

        // 4. Tactical synthesis
        assertNotNull(duel.tacticalSynthesis.terrainHouse4)
        assertNotNull(duel.tacticalSynthesis.arbiterHouse10)
        assertNotNull(duel.tacticalSynthesis.allianceHouse11)
        assertTrue(duel.tacticalSynthesis.allianceBeneficiary.isNotBlank())
        assertTrue(duel.tacticalSynthesis.explanationFr.contains("Terrain / Stade"))
        assertTrue(duel.tacticalSynthesis.explanationFr.contains("Arbitrage"))
        assertTrue(duel.tacticalSynthesis.explanationFr.contains("Al-Fulk, imp. 161"))

        // 5. Consensus, documentary limits, and share text
        assertTrue(duel.consensusScoreCamp1 + duel.consensusScoreCamp2 in 0..4)
        assertTrue(duel.certaintyPercentage in 50..100)
        assertTrue(duel.masterVerdictFr.contains("Club Étoile"))
        assertTrue(duel.regionalVariantNote.contains("[VARIANTE RÉGIONALE]"))
        assertTrue(duel.regionalVariantNote.contains("imp. 164"))
        assertTrue(duel.documentaryLimitsNote.contains("Non couvert par la base documentaire"))
        assertTrue(duel.documentaryLimitsNote.contains("[À VÉRIFIER]"))

        val sharedReport = res.formatFullVerdictForShare(NotationModel.SAHEL)
        assertTrue(sharedReport.contains("PRONOSTIC MATCH & DEUX ÉQUIPES — AL-GHĀLIB WA-L-MAGHLŪB"))
        assertTrue(sharedReport.contains("Équipe 1 (M1 / Domicile)  : Club Étoile (M1)"))
        assertTrue(sharedReport.contains("Équipe 2 (M7 / Extérieur) : Club Espoir (M7)"))
        assertTrue(sharedReport.contains("Al-Fulk, imp. 152–153 / PDF pp. 154–155"))
        assertTrue(sharedReport.contains("Kitāb, imp. 58–59 / PDF pp. 61–62"))
        assertTrue(sharedReport.contains("Al-Fulk, imp. 154–156 & 164"))
        assertTrue(sharedReport.contains("Al-Fulk, imp. 154, 157–158 & 161"))
    }

    @Test
    fun `oracle duel regional variant changes relative seats across taskins`() {
        val mothers = listOf(
            GeomancyEngine.figureById(1),
            GeomancyEngine.figureById(2),
            GeomancyEngine.figureById(3),
            GeomancyEngine.figureById(4)
        )
        val sahelDuel = OracleConsultationEngine.analyze(
            mothers = mothers,
            taskin = OracleConsultationEngine.taskinById("sahel_kassibo"),
            consultantName = "AS Bamako",
            camp2Name = "FC Dakar"
        ).duelAnalysis!!
        val abdahDuel = OracleConsultationEngine.analyze(
            mothers = mothers,
            taskin = OracleConsultationEngine.taskinById("abdah"),
            consultantName = "AS Bamako",
            camp2Name = "FC Dakar"
        ).duelAnalysis!!

        assertTrue(
            sahelDuel.directCombat.camp1RelativeHouse != abdahDuel.directCombat.camp1RelativeHouse ||
                sahelDuel.directCombat.camp2RelativeHouse != abdahDuel.directCombat.camp2RelativeHouse
        )
        assertTrue(sahelDuel.regionalVariantNote.contains("Sahel"))
        assertTrue(abdahDuel.regionalVariantNote.contains("Abdaḥ") || abdahDuel.regionalVariantNote.contains("Abdah"))
    }

    @Test
    fun `oracle duel flags out of docs extra time and penalties and respects peaceful team names`() {
        val mothers = listOf(
            GeomancyEngine.figureById(5),
            GeomancyEngine.figureById(6),
            GeomancyEngine.figureById(9),
            GeomancyEngine.figureById(10)
        )
        val duel = OracleConsultationEngine.analyze(
            mothers = mothers,
            taskin = OracleConsultationEngine.sahelKassiboTaskin,
            consultantName = "FC Parme",
            camp2Name = "AS Rome",
            silentIntention = "Score exact, prolongations et tirs au but"
        ).duelAnalysis!!

        // "Parme" must NOT falsely trigger the "arme" guardrail
        assertEquals(null, duel.peacefulRedirectionNote)
        assertTrue(duel.documentaryLimitsNote.contains("Non couvert par la base documentaire"))
        assertTrue(duel.documentaryLimitsNote.contains("prolongations"))
        assertTrue(duel.documentaryLimitsNote.contains("tirs au but"))
        assertTrue(duel.documentaryLimitsNote.contains("scores exacts"))
    }

    @Test
    fun `oracle ethical guardrail intercepts violent intention and redirects to peaceful sports competition`() {
        val taskin = OracleConsultationEngine.sahelKassiboTaskin
        val mothers = listOf(
            GeomancyEngine.figureById(1),
            GeomancyEngine.figureById(2),
            GeomancyEngine.figureById(3),
            GeomancyEngine.figureById(4)
        )

        val res = OracleConsultationEngine.analyze(
            mothers = mothers,
            taskin = taskin,
            consultantName = "Armée du Nord",
            camp2Name = "Troupes ennemies",
            silentIntention = "Bataille et guerre armée"
        )

        assertNotNull(res.duelAnalysis)
        val duel = res.duelAnalysis!!
        assertNotNull(duel.peacefulRedirectionNote)
        val note = duel.peacefulRedirectionNote!!
        assertTrue(note.contains("[ADAPTATION ÉTHIQUE ET PACIFIQUE]"))
        assertTrue(note.contains("match de football"))

        val shared = res.formatFullVerdictForShare(NotationModel.SAHEL)
        assertTrue(shared.contains("[ADAPTATION ÉTHIQUE ET PACIFIQUE]"))
    }

    @Test
    fun `ui_oracleDuelSwitchModeEnterTwoCampsAndDisplayDuelVerdictCard`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = LocalRamlStore(context)
        store.clearAllReadings()

        val vm = AiViewModel().apply { initStorage(context) }
        composeRule.setContent {
            AppRootContent(viewModel = vm)
        }
        composeRule.waitForIdle()

        // Open Oracle
        composeRule.onNodeWithTag("nav_dest_oracle").performClick()
        composeRule.waitForIdle()

        // Switch to Duel mode
        composeRule.onNodeWithTag("oracle_screen_list")
            .performScrollToNode(hasTestTag("oracle_mode_duel"))
        composeRule.onNodeWithTag("oracle_mode_duel").performClick()
        composeRule.waitForIdle()
        assertEquals(OracleConsultationMode.DUEL, vm.oracleConsultationMode.value)

        // Fill Camp 1 and Camp 2
        composeRule.onNodeWithTag("oracle_camp1_input").performTextInput("Équipe A")
        composeRule.onNodeWithTag("oracle_camp2_input").performTextInput("Équipe B")
        composeRule.waitForIdle()

        // Reveal Duel outcome
        composeRule.onNodeWithTag("oracle_screen_list")
            .performScrollToNode(hasTestTag("oracle_reveal_btn"))
        composeRule.onNodeWithTag("oracle_reveal_btn").performClick()
        composeRule.waitForIdle()

        // Verify Oracle Duel Verdict Card is displayed
        composeRule.onNodeWithTag("oracle_screen_list")
            .performScrollToNode(hasTestTag("oracle_duel_verdict_card"))
        composeRule.onNodeWithTag("oracle_duel_verdict_card").assertIsDisplayed()

        // Save duel reading to local history
        composeRule.onNodeWithTag("oracle_screen_list")
            .performScrollToNode(hasTestTag("oracle_duel_save_btn"))
        composeRule.onNodeWithTag("oracle_duel_save_btn").performClick()
        composeRule.waitForIdle()

        val saved = store.loadReadings()
        assertFalse(saved.isEmpty())
        assertTrue(saved.first().titleFr.contains("Duel"))

        // Export dialog opens from duel card
        composeRule.onNodeWithTag("oracle_screen_list")
            .performScrollToNode(hasTestTag("oracle_duel_export_btn"))
        composeRule.onNodeWithTag("oracle_duel_export_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("export_format_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("export_format_cancel_btn").performClick()
        composeRule.waitForIdle()
    }
}
