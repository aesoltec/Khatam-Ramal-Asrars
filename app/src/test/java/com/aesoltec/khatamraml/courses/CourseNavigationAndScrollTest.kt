package com.aesoltec.khatamraml.courses

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.aesoltec.khatamraml.AppRootContent
import com.aesoltec.khatamraml.data.AppThemeMode
import com.aesoltec.khatamraml.data.CoursePageKey
import com.aesoltec.khatamraml.data.CourseProgressSnapshot
import com.aesoltec.khatamraml.data.CourseProgressStore
import com.aesoltec.khatamraml.data.ManuscriptId
import com.aesoltec.khatamraml.data.ManuscriptPageContent
import com.aesoltec.khatamraml.data.PageScrollPosition
import com.aesoltec.khatamraml.data.TocSection
import com.aesoltec.khatamraml.geomancy.GeomancyEngine
import com.aesoltec.khatamraml.ui.AiViewModel
import com.aesoltec.khatamraml.ui.courses.CourseDestination
import com.aesoltec.khatamraml.ui.courses.CourseNavigationState
import com.aesoltec.khatamraml.ui.courses.CourseReaderView
import com.aesoltec.khatamraml.ui.courses.ScrollIntent
import com.aesoltec.khatamraml.ui.screens.ManuscriptCourseScreen
import com.aesoltec.khatamraml.ui.theme.MyApplicationTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CourseNavigationAndScrollTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun makeLongPage(manuscript: ManuscriptId, page: Int): ManuscriptPageContent {
        val body = (1..24).joinToString("\n\n") { idx ->
            "Paragraphe $idx de la page $page (${manuscript.titleFr}). " +
                "Ce texte détaillé permet de vérifier avec précision la sauvegarde et la restauration " +
                "de la position de défilement dans le lecteur mobile sur téléphone."
        }
        return ManuscriptPageContent(
            pageNumber = page,
            manuscript = manuscript,
            section = TocSection(1, manuscript.totalPages, "قسم اختبار", "Chapitre test"),
            arabicTitle = "صفحة $page",
            frenchTitle = "Page $page — ${manuscript.titleFr}",
            originalReference = "${manuscript.titleFr} • p. $page",
            bodyText = body,
            visual = null
        )
    }

    @Test
    fun state_nextStartsTop_evenIfTargetHasSavedPosition_andPreviousRestoresExactOffset() {
        val state = CourseNavigationState()
        state.openBookReader(ManuscriptId.BULUGH, page = 10, restoreSavedScroll = false)

        // Move from 10 (at index 4, offset 180) to 11
        val pos10 = PageScrollPosition(4, 180)
        assertTrue(state.goNext(leavingScroll = pos10))
        assertEquals(CourseDestination.Reader(ManuscriptId.BULUGH, 11), state.destination)
        assertEquals(pos10, state.savedScrollFor(CoursePageKey(ManuscriptId.BULUGH, 10)))
        assertEquals(ScrollIntent.TOP, state.pendingScrollRequest?.intent)
        assertEquals(PageScrollPosition.TOP, state.pendingScrollRequest?.position)

        // Scroll page 11 to (2, 95), press Previous -> page 10 restores (4, 180)
        val pos11 = PageScrollPosition(2, 95)
        assertTrue(state.goPrevious(leavingScroll = pos11))
        assertEquals(CourseDestination.Reader(ManuscriptId.BULUGH, 10), state.destination)
        assertEquals(pos11, state.savedScrollFor(CoursePageKey(ManuscriptId.BULUGH, 11)))
        assertEquals(ScrollIntent.RESTORE_SAVED, state.pendingScrollRequest?.intent)
        assertEquals(pos10, state.pendingScrollRequest?.position)

        // Press Next again from page 10 -> page 11 MUST STILL open at TOP (0, 0), NOT (2, 95)!
        assertTrue(state.goNext(leavingScroll = PageScrollPosition(4, 210)))
        assertEquals(CourseDestination.Reader(ManuscriptId.BULUGH, 11), state.destination)
        assertEquals(ScrollIntent.TOP, state.pendingScrollRequest?.intent)
        assertEquals(PageScrollPosition.TOP, state.pendingScrollRequest?.position)
        assertEquals(PageScrollPosition(4, 210), state.savedScrollFor(CoursePageKey(ManuscriptId.BULUGH, 10)))
    }

    @Test
    fun state_unseenPageStartsAtTop_andBookSwitchingIsolatesPositions() {
        val state = CourseNavigationState()
        state.openBookReader(ManuscriptId.BULUGH, page = 10, restoreSavedScroll = true)
        assertEquals(PageScrollPosition.TOP, state.pendingScrollRequest?.position)

        val bulughPos = PageScrollPosition(5, 140)
        val madaanPos = PageScrollPosition(3, 60)

        // Save BULUGH:10 and switch to MADAAN:10
        state.openBookReader(
            manuscript = ManuscriptId.MADAAN,
            page = 10,
            restoreSavedScroll = true,
            leavingScroll = CoursePageKey(ManuscriptId.BULUGH, 10) to bulughPos
        )
        assertEquals(PageScrollPosition.TOP, state.pendingScrollRequest?.position)

        // Save MADAAN:10 and jump back to BULUGH:10
        state.jumpToPage(
            manuscript = ManuscriptId.BULUGH,
            targetPage = 10,
            restoreSavedScroll = true,
            leavingScroll = CoursePageKey(ManuscriptId.MADAAN, 10) to madaanPos
        )
        assertEquals(bulughPos, state.pendingScrollRequest?.position)
        assertEquals(madaanPos, state.savedScrollFor(CoursePageKey(ManuscriptId.MADAAN, 10)))
        assertNull(state.savedScrollFor(CoursePageKey(ManuscriptId.FALK, 1)))
    }

    @Test
    fun state_boundsAndStoreRoundTripPersistScrollAndProgress() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val store = CourseProgressStore(context)

        val snapshot = CourseProgressSnapshot(
            lastManuscript = ManuscriptId.QAWL_JAMI,
            lastPageByManuscript = mapOf(
                ManuscriptId.QAWL_JAMI to 12,
                ManuscriptId.BULUGH to 10
            ),
            completedPagesByManuscript = mapOf(
                ManuscriptId.BULUGH to setOf(1, 2, 10),
                ManuscriptId.QAWL_JAMI to setOf(5)
            ),
            savedScrollPositions = mapOf(
                CoursePageKey(ManuscriptId.BULUGH, 10) to PageScrollPosition(3, 128),
                CoursePageKey(ManuscriptId.QAWL_JAMI, 12) to PageScrollPosition(1, 44)
            ),
            readerFontScale = 1.15f
        )

        store.save(snapshot)
        val loaded = store.load()

        assertEquals(ManuscriptId.QAWL_JAMI, loaded.lastManuscript)
        assertEquals(12, loaded.lastPageByManuscript[ManuscriptId.QAWL_JAMI])
        assertEquals(setOf(1, 2, 10), loaded.completedPagesByManuscript[ManuscriptId.BULUGH])
        assertEquals(
            PageScrollPosition(3, 128),
            loaded.savedScrollPositions[CoursePageKey(ManuscriptId.BULUGH, 10)]
        )
        assertEquals(1.15f, loaded.readerFontScale, 0.001f)

        // Check bounds at page 1 and last page
        val state = CourseNavigationState(loaded)
        state.openBookReader(ManuscriptId.KHATAM, page = 1)
        assertFalse(state.goPrevious(PageScrollPosition(1, 10)))
        state.openBookReader(ManuscriptId.KHATAM, page = ManuscriptId.KHATAM.totalPages)
        assertFalse(state.goNext(PageScrollPosition(2, 20)))
    }

    @Test
    fun ui_bottomNavigationAndMoreSubMenusWorkCleanly() {
        val vm = AiViewModel()
        composeRule.setContent {
            AppRootContent(viewModel = vm)
        }
        composeRule.waitForIdle()

        // Default destination is Cours (Library visible)
        composeRule.onNodeWithTag("nav_dest_cours").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_dest_raml").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_dest_takht").assertIsDisplayed()
        composeRule.onNodeWithTag("nav_dest_more").assertIsDisplayed()
        composeRule.onNodeWithTag("course_resume_btn").assertIsDisplayed()

        // Open Plus hub and navigate into Khatam, then back
        composeRule.onNodeWithTag("nav_dest_more").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("more_item_khatam").assertIsDisplayed()
        composeRule.onNodeWithTag("more_item_chat").assertIsDisplayed()

        composeRule.onNodeWithTag("more_item_khatam").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("more_sub_back_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Scroll to Settings row in LazyColumn, enter Settings, and return
        composeRule.onNodeWithTag("more_menu_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("more_item_settings"))
        composeRule.onNodeWithTag("more_item_settings").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("more_sub_back_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("more_menu_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("more_item_khatam"))
        composeRule.onNodeWithTag("more_item_khatam").assertIsDisplayed()
    }

    @Test
    fun ui_librarySearch_collapsibleToc_andJumpToBulughPage10() {
        val vm = AiViewModel()
        composeRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                ManuscriptCourseScreen(viewModel = vm)
            }
        }
        composeRule.waitForIdle()

        // Filter library by search query and scroll to the Bulugh card
        composeRule.onNodeWithTag("course_search_input").performTextInput("Bulugh")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("course_library_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("course_book_card_BULUGH"))
        composeRule.onNodeWithTag("course_book_toc_btn_BULUGH").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Chapter containing page 10 starts at page 6 in BULUGH TOC
        composeRule.onNodeWithTag("course_toc_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("toc_chapter_toggle_6"))
        composeRule.onNodeWithTag("toc_chapter_toggle_6").performClick()
        composeRule.waitForIdle()

        // Scroll to and jump to page 10
        composeRule.onNodeWithTag("course_toc_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("toc_page_item_10"))
        composeRule.onNodeWithTag("toc_page_item_10").performClick()
        composeRule.waitForIdle()

        // Verify reader opened page 10 and no provenance/warning card is shown
        composeRule.onNodeWithText("p. 10 / 98").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("bulugh_provenance_card").fetchSemanticsNodes().size)
    }

    @Test
    fun ui_realLazyListState_nextOpensTop_previousRestoresExactPosition_andUsesDistinctStates() {
        val navState = CourseNavigationState().apply {
            openBookReader(ManuscriptId.BULUGH, page = 10, restoreSavedScroll = false)
        }
        val stateByKey = mutableMapOf<CoursePageKey, LazyListState>()

        composeRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                val dest = navState.destination as CourseDestination.Reader
                val content = remember(dest.manuscript, dest.pdfPage) {
                    makeLongPage(dest.manuscript, dest.pdfPage)
                }
                CourseReaderView(
                    manuscript = dest.manuscript,
                    pdfPage = dest.pdfPage,
                    pageContent = content,
                    navState = navState,
                    themeMode = AppThemeMode.LIGHT,
                    notationMode = 2,
                    figureResolver = { GeomancyEngine.figureById(it) },
                    provenanceContent = null,
                    visualContent = null,
                    onSetThemeMode = {},
                    onBackToLibrary = { navState.openLibrary(CoursePageKey(dest.manuscript, dest.pdfPage) to it) },
                    onOpenToc = { navState.openToc(dest.manuscript, CoursePageKey(dest.manuscript, dest.pdfPage) to it) },
                    onGoPrevious = { navState.goPrevious(it) },
                    onGoNext = { navState.goNext(it) },
                    onJumpToPage = { page, scroll ->
                        navState.jumpToPage(dest.manuscript, page, true, CoursePageKey(dest.manuscript, dest.pdfPage) to scroll)
                    },
                    onToggleCompleted = { navState.togglePageCompleted(dest.manuscript, dest.pdfPage) },
                    onPersistProgress = {},
                    onListStateCreated = { key, st -> stateByKey[key] = st }
                )
            }
        }
        composeRule.waitForIdle()

        val key10 = CoursePageKey(ManuscriptId.BULUGH, 10)
        val key11 = CoursePageKey(ManuscriptId.BULUGH, 11)
        val state10First = stateByKey[key10]
        assertNotNull(state10First)

        // Scroll page 10 to a mid-page non-zero index & offset
        composeRule.runOnIdle {
            runBlocking {
                state10First!!.scrollToItem(5, 110)
            }
        }
        composeRule.waitForIdle()
        val left10Index = state10First!!.firstVisibleItemIndex
        val left10Offset = state10First.firstVisibleItemScrollOffset
        assertTrue("Expected page 10 to be scrolled down", left10Index > 0 || left10Offset > 0)

        // Press Suivant -> page 11 must use a DIFFERENT LazyListState and start at (0, 0)
        composeRule.onNodeWithTag("next_page_btn").performClick()
        composeRule.waitForIdle()
        val state11First = stateByKey[key11]
        assertNotNull(state11First)
        assertNotSame("Page 11 must NOT reuse page 10 LazyListState", state10First, state11First)
        assertEquals(0, state11First!!.firstVisibleItemIndex)
        assertEquals(0, state11First.firstVisibleItemScrollOffset)

        // Scroll page 11 to a different position, then press Précédent
        composeRule.runOnIdle {
            runBlocking {
                state11First.scrollToItem(3, 70)
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("prev_page_btn").performClick()
        composeRule.waitForIdle()
        val state10Restored = stateByKey[key10]
        assertNotNull(state10Restored)
        assertEquals("Page 10 must restore exact saved index", left10Index, state10Restored!!.firstVisibleItemIndex)
        assertEquals("Page 10 must restore exact saved offset", left10Offset, state10Restored.firstVisibleItemScrollOffset)

        // Press Suivant again -> page 11 must start at TOP (0, 0) even though (3, 70) was saved
        composeRule.onNodeWithTag("next_page_btn").performClick()
        composeRule.waitForIdle()
        val state11Again = stateByKey[key11]
        assertNotNull(state11Again)
        assertEquals(0, state11Again!!.firstVisibleItemIndex)
        assertEquals(0, state11Again.firstVisibleItemScrollOffset)
        assertTrue(composeRule.onAllNodesWithTag("course_reader_list").fetchSemanticsNodes().isNotEmpty())
    }
}
