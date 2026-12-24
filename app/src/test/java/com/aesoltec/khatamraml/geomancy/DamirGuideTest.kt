package com.aesoltec.khatamraml.geomancy

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import com.aesoltec.khatamraml.AppRootContent
import com.aesoltec.khatamraml.data.ManuscriptId
import com.aesoltec.khatamraml.ui.AiViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DamirGuideTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `way of point traces open row deterministically and detects falk p360 count`() {
        // Al-Falk p. 360: [14, 5, 9, 16] -> M3 = M15 (ID 9, Nusra Kharija 1122 -> Fire open!)
        val falkShield = GeometryEngine.buildShieldFromMothers(
            GeometryEngine.figureById(14),
            GeometryEngine.figureById(5),
            GeometryEngine.figureById(9),
            GeometryEngine.figureById(16)
        )
        val report = DamirEngine.analyze(falkShield)
        val way = report.wayOfPoint

        assertFalse(way.isBlockedAlJamaa)
        assertEquals(0, way.activeRowIndex) // Fire open priority
        assertEquals(4, way.ascentPathHouses.size)
        assertEquals(15, way.ascentPathHouses.first())
        assertTrue(way.ascentPathHouses.last() in 1..8)

        // Every house on the ascent path MUST have an open dot (rows[0] == false)
        for (h in way.ascentPathHouses) {
            assertFalse("House M$h must have open Fire point", falkShield[h - 1].rows[0])
        }
        assertNotNull(way.resolvedDamirHouse)

        // Al-Falk p. 360 exact arithmetic: M3 == M15 -> distance 13 -> target M12
        assertEquals(3, report.arithmetic.falkJudgeEchoHouse)
        assertEquals(13, report.arithmetic.falkCountDistance)
        assertEquals(12, report.arithmetic.falkTargetHouse)
    }

    @Test
    fun `al jamaa closed m15 and al ijtima m15 are handled accurately`() {
        // Mothers [9, 10, 11, 12] yield M15 = Al-Jama'a (ID 15, 2222)
        val closedShield = GeometryEngine.buildShieldFromMothers(
            GeometryEngine.figureById(9),
            GeometryEngine.figureById(10),
            GeometryEngine.figureById(11),
            GeometryEngine.figureById(12)
        )
        assertEquals(15, closedShield[14].id)
        val closedReport = DamirEngine.analyze(closedShield)
        assertTrue(closedReport.wayOfPoint.isBlockedAlJamaa)
        assertNull(closedReport.wayOfPoint.resolvedDamirHouse)
        assertEquals(2, closedReport.tutorialStepsByTradition[DamirTradition.SAYR_AL_NUQTA]?.size)

        // Bulugh p. 58: [1, 2, 2, 7] yields M15 = Al-Ijtima' (ID 11, 2112)
        val maridShield = GeometryEngine.buildShieldFromMothers(
            GeometryEngine.figureById(1),
            GeometryEngine.figureById(2),
            GeometryEngine.figureById(2),
            GeometryEngine.figureById(7)
        )
        assertEquals(11, maridShield[14].id)
        val maridReport = DamirEngine.analyze(maridShield)
        assertFalse(maridReport.wayOfPoint.isBlockedAlJamaa)
        assertTrue(maridReport.wayOfPoint.isWeakAlIjtima)
        assertEquals(1, maridReport.wayOfPoint.activeRowIndex) // Air open in Al-Ijtima'
    }

    @Test
    fun `sahel rest matches and tirchi damir formula compute accurately`() {
        // Mothers [1, 2, 3, 4] match Kassibo Plate 13 positions 1, 2, 3, 4 directly
        val shield = GeometryEngine.buildShieldFromMothers(
            GeometryEngine.figureById(1),
            GeometryEngine.figureById(2),
            GeometryEngine.figureById(3),
            GeometryEngine.figureById(4)
        )
        val report = DamirEngine.analyze(shield)
        val matchedHouses = report.sahel.restMatches.map { it.houseNumber }
        assertTrue(matchedHouses.containsAll(listOf(1, 2, 3, 4)))

        val arith = report.arithmetic
        assertTrue(arith.mothersMod12House in 1..12)
        assertTrue(arith.shieldMod12House in 1..12)

        val expectedAux1 = GeometryEngine.findFigureByRows(
            listOf(shield[0].rows[0], shield[1].rows[1], shield[2].rows[2], shield[3].rows[3])
        )
        val expectedAux2 = GeometryEngine.findFigureByRows(
            listOf(shield[4].rows[3], shield[5].rows[2], shield[6].rows[1], shield[7].rows[0])
        )
        assertEquals(expectedAux1.id, arith.tirchiAux1.id)
        assertEquals(expectedAux2.id, arith.tirchiAux2.id)
        assertEquals(GeometryEngine.combineFigures(expectedAux1, expectedAux2).id, arith.tirchiFigure.id)
        assertTrue(report.convergenceRanking.isNotEmpty())
    }

    @Test
    fun `ui_navigationAndInteractiveDamirGuideWorkEndToEnd`() {
        val vm = AiViewModel()
        composeRule.setContent {
            AppRootContent(viewModel = vm)
        }
        composeRule.waitForIdle()

        // Navigate to Plus tab -> Guide & Tutoriel du Damir
        composeRule.onNodeWithTag("nav_dest_more").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("more_item_damir_guide").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Tutorial step card and Next/Prev navigation work
        composeRule.onNodeWithTag("damir_guide_list")
            .performScrollToNode(hasTestTag("damir_step_card"))
        composeRule.onNodeWithTag("damir_step_card").assertIsDisplayed()
        composeRule.onNodeWithTag("damir_step_next_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("damir_step_prev_btn").performClick()
        composeRule.waitForIdle()

        // Switch tradition to Way of the Point and select closed Al-Jama'a preset
        composeRule.onNodeWithTag("damir_guide_list")
            .performScrollToNode(hasTestTag("damir_tradition_sayr_al_nuqta"))
        composeRule.onNodeWithTag("damir_tradition_sayr_al_nuqta").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("damir_guide_list")
            .performScrollToNode(hasTestTag("damir_mode_analyzer"))
        composeRule.onNodeWithTag("damir_mode_analyzer").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("damir_guide_list")
            .performScrollToNode(hasTestTag("damir_convergence_card"))
        composeRule.onNodeWithTag("damir_convergence_card").assertIsDisplayed()

        // Back button returns cleanly to More menu
        composeRule.onNodeWithTag("more_sub_back_btn").performClick()
        composeRule.waitForIdle()
        assertTrue(composeRule.onAllNodesWithTag("more_item_damir_guide").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun `ui_ramlDamirCalculatorStepByStepMothersAndWitnessesApplyToCast`() {
        val vm = AiViewModel()
        composeRule.setContent {
            AppRootContent(viewModel = vm)
        }
        composeRule.waitForIdle()

        // Go to Raml Consultation tab
        composeRule.onNodeWithTag("nav_dest_raml").performClick()
        composeRule.waitForIdle()

        // Step 1: Select M1 = figure 14, M2 = figure 5
        composeRule.onNodeWithTag("raml_damir_calculator_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("damir_calc_mother_slot_1").performScrollTo().performClick()
        composeRule.onNodeWithTag("damir_calc_pick_fig_14").performScrollTo().performClick()
        composeRule.onNodeWithTag("damir_calc_mother_slot_2").performScrollTo().performClick()
        composeRule.onNodeWithTag("damir_calc_pick_fig_5").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Step 2: Advance to Witnesses and override M13 to figure 9
        composeRule.onNodeWithTag("damir_calc_next_to_witnesses_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("damir_calc_witness_slot_13").performScrollTo().performClick()
        composeRule.onNodeWithTag("damir_calc_witness_pick_fig_9").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("damir_calc_judge_preview").performScrollTo().assertIsDisplayed()

        // Step 3: Compute Damir & Apply to active cast
        composeRule.onNodeWithTag("damir_calc_next_to_result_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("damir_calc_result_summary").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("damir_calc_apply_shield_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        val appliedHouses = vm.activeShieldTheme.value.houses
        assertEquals(14, appliedHouses[0].id)
        assertEquals(5, appliedHouses[1].id)
        assertEquals(9, appliedHouses[12].id)
        assertEquals(
            GeometryEngine.combineFigures(appliedHouses[12], appliedHouses[13]).id,
            appliedHouses[14].id
        )
    }

    @Test
    fun `ui_settingsNotationModelUpdatesCoursesDynamically`() {
        val vm = AiViewModel()
        composeRule.setContent {
            AppRootContent(viewModel = vm)
        }
        composeRule.waitForIdle()

        // Open Settings via Plus tab
        composeRule.onNodeWithTag("nav_dest_more").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("more_menu_list")
            .performScrollToNode(hasTestTag("more_item_settings"))
        composeRule.onNodeWithTag("more_item_settings").performClick()
        composeRule.waitForIdle()

        // Switch NotationModel to Al-Qawl in Settings
        composeRule.onNodeWithTag("settings_notation_model_al_qawl")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()
        assertEquals(NotationModel.AL_QAWL, vm.notationModel.value)

        // Return to More menu so the bottom navigation bar is visible, then switch to Courses
        composeRule.onNodeWithTag("more_sub_back_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("nav_dest_cours").performClick()
        composeRule.runOnIdle {
            vm.courseNavState.jumpToPage(ManuscriptId.AIDE_GEOMANCIE, 10, restoreSavedScroll = false)
        }
        composeRule.waitForIdle()

        // Reader header reflects Al-Qawl immediately
        composeRule.onNodeWithTag("reader_active_notation_model_badge")
            .assertIsDisplayed()
            .assertTextContains("Al-Qawl", substring = true)

        // Switch to Traditional Taskin directly from reader prefs sheet
        composeRule.onNodeWithTag("reader_prefs_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("reader_notation_model_traditional_taskin")
            .performScrollTo()
            .performClick()
        composeRule.waitForIdle()

        assertEquals(NotationModel.TRADITIONAL_TASKIN, vm.notationModel.value)
        composeRule.onNodeWithTag("reader_active_notation_model_badge")
            .assertTextContains("Taskīn", substring = true)
    }
}
