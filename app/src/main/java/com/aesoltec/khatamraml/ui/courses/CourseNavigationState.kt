package com.aesoltec.khatamraml.ui.courses

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.aesoltec.khatamraml.data.CoursePageKey
import com.aesoltec.khatamraml.data.CourseProgressSnapshot
import com.aesoltec.khatamraml.data.ManuscriptId
import com.aesoltec.khatamraml.data.PageScrollPosition

sealed interface CourseDestination {
    data object Library : CourseDestination
    data class Toc(val manuscript: ManuscriptId) : CourseDestination
    data class Reader(val manuscript: ManuscriptId, val pdfPage: Int) : CourseDestination
}

enum class ScrollIntent {
    TOP,
    RESTORE_SAVED
}

data class CourseScrollRequest(
    val pageKey: CoursePageKey,
    val position: PageScrollPosition,
    val intent: ScrollIntent,
    val token: Long
)

@Stable
class CourseNavigationState(
    initialSnapshot: CourseProgressSnapshot = CourseProgressSnapshot(),
    initialDestination: CourseDestination = CourseDestination.Library
) {
    private var nextToken by mutableLongStateOf(1L)

    var destination by mutableStateOf(initialDestination)
        private set

    var lastManuscript by mutableStateOf(initialSnapshot.lastManuscript)
        private set

    var readerFontScale by mutableFloatStateOf(initialSnapshot.readerFontScale.coerceIn(0.85f, 1.3f))
        private set

    var pendingScrollRequest by mutableStateOf<CourseScrollRequest?>(null)
        private set

    private val lastPageMap = mutableStateMapOf<ManuscriptId, Int>().apply {
        ManuscriptId.entries.forEach { ms ->
            put(ms, (initialSnapshot.lastPageByManuscript[ms] ?: 1).coerceIn(1, ms.totalPages))
        }
    }

    private val completedPagesMap = mutableStateMapOf<ManuscriptId, Set<Int>>().apply {
        initialSnapshot.completedPagesByManuscript.forEach { (ms, pages) ->
            put(ms, pages.filter { it in 1..ms.totalPages }.toSet())
        }
    }

    private val savedScrollMap = mutableStateMapOf<CoursePageKey, PageScrollPosition>().apply {
        putAll(initialSnapshot.savedScrollPositions)
    }

    fun lastPageFor(manuscript: ManuscriptId): Int =
        (lastPageMap[manuscript] ?: 1).coerceIn(1, manuscript.totalPages)

    fun completedPagesFor(manuscript: ManuscriptId): Set<Int> =
        completedPagesMap[manuscript].orEmpty()

    fun savedScrollFor(key: CoursePageKey): PageScrollPosition? =
        savedScrollMap[key]

    fun hasProgress(manuscript: ManuscriptId): Boolean =
        lastPageFor(manuscript) > 1 || completedPagesFor(manuscript).isNotEmpty()

    fun progressFraction(manuscript: ManuscriptId): Float {
        if (manuscript.totalPages <= 0) return 0f
        val readCount = completedPagesFor(manuscript).size
        return (readCount.toFloat() / manuscript.totalPages.toFloat()).coerceIn(0f, 1f)
    }

    fun isBookCompleted(manuscript: ManuscriptId): Boolean =
        completedPagesFor(manuscript).size >= manuscript.totalPages

    fun hasAnyReadingActivity(): Boolean =
        ManuscriptId.entries.any { hasProgress(it) } || savedScrollMap.isNotEmpty()

    fun restoreFromSnapshot(snapshot: CourseProgressSnapshot) {
        lastManuscript = snapshot.lastManuscript
        readerFontScale = snapshot.readerFontScale.coerceIn(0.85f, 1.3f)
        ManuscriptId.entries.forEach { ms ->
            lastPageMap[ms] = (snapshot.lastPageByManuscript[ms] ?: 1).coerceIn(1, ms.totalPages)
        }
        completedPagesMap.clear()
        snapshot.completedPagesByManuscript.forEach { (ms, pages) ->
            completedPagesMap[ms] = pages.filter { it in 1..ms.totalPages }.toSet()
        }
        savedScrollMap.clear()
        savedScrollMap.putAll(snapshot.savedScrollPositions)
    }

    fun toSnapshot(): CourseProgressSnapshot = CourseProgressSnapshot(
        lastManuscript = lastManuscript,
        lastPageByManuscript = lastPageMap.toMap(),
        completedPagesByManuscript = completedPagesMap.toMap(),
        savedScrollPositions = savedScrollMap.toMap(),
        readerFontScale = readerFontScale
    )

    fun saveScrollSnapshot(key: CoursePageKey, position: PageScrollPosition) {
        savedScrollMap[key] = PageScrollPosition(
            firstVisibleItemIndex = position.firstVisibleItemIndex.coerceAtLeast(0),
            firstVisibleItemScrollOffset = position.firstVisibleItemScrollOffset.coerceAtLeast(0)
        )
    }

    fun consumeScrollRequest(token: Long) {
        if (pendingScrollRequest?.token == token) {
            pendingScrollRequest = null
        }
    }

    fun openLibrary(leavingScroll: Pair<CoursePageKey, PageScrollPosition>? = null) {
        saveIfPresent(leavingScroll)
        pendingScrollRequest = null
        destination = CourseDestination.Library
    }

    fun openToc(
        manuscript: ManuscriptId,
        leavingScroll: Pair<CoursePageKey, PageScrollPosition>? = null
    ) {
        saveIfPresent(leavingScroll)
        lastManuscript = manuscript
        pendingScrollRequest = null
        destination = CourseDestination.Toc(manuscript)
    }

    fun openBookReader(
        manuscript: ManuscriptId,
        page: Int = lastPageFor(manuscript),
        restoreSavedScroll: Boolean = true,
        leavingScroll: Pair<CoursePageKey, PageScrollPosition>? = null
    ) {
        saveIfPresent(leavingScroll)
        navigateToReaderPage(
            manuscript = manuscript,
            targetPage = page,
            intent = if (restoreSavedScroll) ScrollIntent.RESTORE_SAVED else ScrollIntent.TOP
        )
    }

    fun resumeLastRead(
        manuscript: ManuscriptId = lastManuscript,
        leavingScroll: Pair<CoursePageKey, PageScrollPosition>? = null
    ) {
        openBookReader(
            manuscript = manuscript,
            page = lastPageFor(manuscript),
            restoreSavedScroll = true,
            leavingScroll = leavingScroll
        )
    }

    fun jumpToPage(
        manuscript: ManuscriptId,
        targetPage: Int,
        restoreSavedScroll: Boolean = true,
        leavingScroll: Pair<CoursePageKey, PageScrollPosition>? = null
    ) {
        saveIfPresent(leavingScroll)
        navigateToReaderPage(
            manuscript = manuscript,
            targetPage = targetPage,
            intent = if (restoreSavedScroll) ScrollIntent.RESTORE_SAVED else ScrollIntent.TOP
        )
    }

    /**
     * Pressing Suivant ALWAYS starts the next page at the top (0, 0),
     * after persisting the leaving page's exact scroll position.
     */
    fun goNext(leavingScroll: PageScrollPosition? = null): Boolean {
        val current = destination as? CourseDestination.Reader ?: return false
        if (current.pdfPage >= current.manuscript.totalPages) return false
        if (leavingScroll != null) {
            saveScrollSnapshot(CoursePageKey(current.manuscript, current.pdfPage), leavingScroll)
        }
        navigateToReaderPage(
            manuscript = current.manuscript,
            targetPage = current.pdfPage + 1,
            intent = ScrollIntent.TOP
        )
        return true
    }

    /**
     * Pressing Précédent ALWAYS saves the leaving page's scroll position and restores
     * the previous page at the exact scroll position where the reader left it (or top if unseen).
     */
    fun goPrevious(leavingScroll: PageScrollPosition? = null): Boolean {
        val current = destination as? CourseDestination.Reader ?: return false
        if (current.pdfPage <= 1) return false
        if (leavingScroll != null) {
            saveScrollSnapshot(CoursePageKey(current.manuscript, current.pdfPage), leavingScroll)
        }
        navigateToReaderPage(
            manuscript = current.manuscript,
            targetPage = current.pdfPage - 1,
            intent = ScrollIntent.RESTORE_SAVED
        )
        return true
    }

    fun togglePageCompleted(manuscript: ManuscriptId, pdfPage: Int) {
        val clamped = pdfPage.coerceIn(1, manuscript.totalPages)
        val current = completedPagesMap[manuscript].orEmpty()
        val updated = if (clamped in current) current - clamped else current + clamped
        completedPagesMap[manuscript] = updated
    }

    fun setFontScale(scale: Float) {
        readerFontScale = scale.coerceIn(0.85f, 1.3f)
    }

    private fun saveIfPresent(leavingScroll: Pair<CoursePageKey, PageScrollPosition>?) {
        if (leavingScroll != null) {
            saveScrollSnapshot(leavingScroll.first, leavingScroll.second)
        }
    }

    private fun navigateToReaderPage(
        manuscript: ManuscriptId,
        targetPage: Int,
        intent: ScrollIntent
    ) {
        val clamped = targetPage.coerceIn(1, manuscript.totalPages)
        val key = CoursePageKey(manuscript, clamped)
        val targetPosition = when (intent) {
            ScrollIntent.TOP -> PageScrollPosition.TOP
            ScrollIntent.RESTORE_SAVED -> savedScrollMap[key] ?: PageScrollPosition.TOP
        }
        lastManuscript = manuscript
        lastPageMap[manuscript] = clamped
        pendingScrollRequest = CourseScrollRequest(
            pageKey = key,
            position = targetPosition,
            intent = intent,
            token = nextToken++
        )
        destination = CourseDestination.Reader(manuscript, clamped)
    }
}
