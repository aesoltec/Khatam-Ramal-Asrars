package com.aesoltec.khatamraml.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

data class CoursePageKey(
    val manuscript: ManuscriptId,
    val pdfPage: Int
) {
    val storageKey: String
        get() = "${manuscript.name}:$pdfPage"

    companion object {
        fun fromStorageKey(raw: String): CoursePageKey? {
            val parts = raw.split(":")
            if (parts.size != 2) return null
            val ms = ManuscriptId.entries.firstOrNull { it.name == parts[0] } ?: return null
            val page = parts[1].toIntOrNull()?.takeIf { it in 1..ms.totalPages } ?: return null
            return CoursePageKey(ms, page)
        }
    }
}

data class PageScrollPosition(
    val firstVisibleItemIndex: Int = 0,
    val firstVisibleItemScrollOffset: Int = 0
) {
    companion object {
        val TOP = PageScrollPosition(0, 0)
    }
}

data class CourseProgressSnapshot(
    val lastManuscript: ManuscriptId = ManuscriptId.BULUGH,
    val lastPageByManuscript: Map<ManuscriptId, Int> = emptyMap(),
    val completedPagesByManuscript: Map<ManuscriptId, Set<Int>> = emptyMap(),
    val savedScrollPositions: Map<CoursePageKey, PageScrollPosition> = emptyMap(),
    val readerFontScale: Float = 1.0f
)

private const val COURSE_PREFS_NAME = "khatam_raml_prefs"
private const val KEY_LAST_MANUSCRIPT = "course_last_manuscript"
private const val KEY_LAST_PAGES = "course_last_pages_by_manuscript"
private const val KEY_COMPLETED_PAGES = "course_completed_pages_by_manuscript"
private const val KEY_SCROLL_POSITIONS = "course_saved_scroll_positions"
private const val KEY_READER_FONT_SCALE = "course_reader_font_scale"

class CourseProgressStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(COURSE_PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): CourseProgressSnapshot {
        val lastMsName = prefs.getString(KEY_LAST_MANUSCRIPT, ManuscriptId.BULUGH.name)
        val lastManuscript = ManuscriptId.entries.firstOrNull { it.name == lastMsName }
            ?: ManuscriptId.BULUGH

        val lastPageMap = decodeLastPages(prefs.getString(KEY_LAST_PAGES, null))
        val completedMap = decodeCompletedPages(prefs.getString(KEY_COMPLETED_PAGES, null))
        val scrollMap = decodeScrollPositions(prefs.getString(KEY_SCROLL_POSITIONS, null))
        val fontScale = prefs.getFloat(KEY_READER_FONT_SCALE, 1.0f).coerceIn(0.85f, 1.3f)

        return CourseProgressSnapshot(
            lastManuscript = lastManuscript,
            lastPageByManuscript = lastPageMap,
            completedPagesByManuscript = completedMap,
            savedScrollPositions = scrollMap,
            readerFontScale = fontScale
        )
    }

    fun save(snapshot: CourseProgressSnapshot) {
        prefs.edit()
            .putString(KEY_LAST_MANUSCRIPT, snapshot.lastManuscript.name)
            .putString(KEY_LAST_PAGES, encodeLastPages(snapshot.lastPageByManuscript))
            .putString(KEY_COMPLETED_PAGES, encodeCompletedPages(snapshot.completedPagesByManuscript))
            .putString(KEY_SCROLL_POSITIONS, encodeScrollPositions(snapshot.savedScrollPositions))
            .putFloat(KEY_READER_FONT_SCALE, snapshot.readerFontScale.coerceIn(0.85f, 1.3f))
            .apply()
    }

    companion object {
        fun encodeLastPages(map: Map<ManuscriptId, Int>): String {
            val obj = JSONObject()
            map.forEach { (ms, page) -> obj.put(ms.name, page.coerceIn(1, ms.totalPages)) }
            return obj.toString()
        }

        fun decodeLastPages(raw: String?): Map<ManuscriptId, Int> {
            if (raw.isNullOrBlank()) return emptyMap()
            return runCatching {
                val obj = JSONObject(raw)
                buildMap {
                    obj.keys().forEach { key ->
                        val ms = ManuscriptId.entries.firstOrNull { it.name == key } ?: return@forEach
                        put(ms, obj.optInt(key, 1).coerceIn(1, ms.totalPages))
                    }
                }
            }.getOrDefault(emptyMap())
        }

        fun encodeCompletedPages(map: Map<ManuscriptId, Set<Int>>): String {
            val obj = JSONObject()
            map.forEach { (ms, pages) ->
                if (pages.isNotEmpty()) {
                    obj.put(ms.name, JSONArray(pages.sorted()))
                }
            }
            return obj.toString()
        }

        fun decodeCompletedPages(raw: String?): Map<ManuscriptId, Set<Int>> {
            if (raw.isNullOrBlank()) return emptyMap()
            return runCatching {
                val obj = JSONObject(raw)
                buildMap {
                    obj.keys().forEach { key ->
                        val ms = ManuscriptId.entries.firstOrNull { it.name == key } ?: return@forEach
                        val arr = obj.optJSONArray(key) ?: return@forEach
                        val set = buildSet {
                            for (i in 0 until arr.length()) {
                                val p = arr.optInt(i, -1)
                                if (p in 1..ms.totalPages) add(p)
                            }
                        }
                        if (set.isNotEmpty()) put(ms, set)
                    }
                }
            }.getOrDefault(emptyMap())
        }

        fun encodeScrollPositions(map: Map<CoursePageKey, PageScrollPosition>): String {
            val obj = JSONObject()
            map.forEach { (key, pos) ->
                val item = JSONObject()
                    .put("i", pos.firstVisibleItemIndex.coerceAtLeast(0))
                    .put("o", pos.firstVisibleItemScrollOffset.coerceAtLeast(0))
                obj.put(key.storageKey, item)
            }
            return obj.toString()
        }

        fun decodeScrollPositions(raw: String?): Map<CoursePageKey, PageScrollPosition> {
            if (raw.isNullOrBlank()) return emptyMap()
            return runCatching {
                val obj = JSONObject(raw)
                buildMap {
                    obj.keys().forEach { keyRaw ->
                        val pageKey = CoursePageKey.fromStorageKey(keyRaw) ?: return@forEach
                        val item = obj.optJSONObject(keyRaw) ?: return@forEach
                        put(
                            pageKey,
                            PageScrollPosition(
                                firstVisibleItemIndex = item.optInt("i", 0).coerceAtLeast(0),
                                firstVisibleItemScrollOffset = item.optInt("o", 0).coerceAtLeast(0)
                            )
                        )
                    }
                }
            }.getOrDefault(emptyMap())
        }
    }
}
