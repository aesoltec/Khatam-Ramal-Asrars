package com.aesoltec.khatamraml.data.db

import android.content.Context
import com.aesoltec.khatamraml.data.CourseKnowledgeIndex
import com.aesoltec.khatamraml.data.LocalRamlStore
import com.aesoltec.khatamraml.data.ManuscriptId
import com.aesoltec.khatamraml.data.SavedRamlReading
import com.aesoltec.khatamraml.geomancy.NotationModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * Aggregated Duel empirical reliability statistics computed from real recorded outcomes.
 */
data class DuelRuleStat(
    val label: String,
    val correct: Int,
    val total: Int
) {
    val accuracyPct: Int get() = if (total == 0) 0 else (correct * 100) / total
}

data class DuelCalibrationSummary(
    val totalRecorded: Int,
    val consensusAccuracy: DuelRuleStat,
    val directAccuracy: DuelRuleStat,
    val armiesAccuracy: DuelRuleStat,
    val mod9Accuracy: DuelRuleStat,
    val m3m9Accuracy: DuelRuleStat,
    val byTaskin: List<DuelRuleStat>
)

/**
 * Unified Room-backed local persistence repository with idempotent migration
 * from legacy SharedPreferences readings and FTS4 manuscript indexing.
 */
class LocalDataRepository(private val context: Context) {
    private val appContext = context.applicationContext
    private val db = AppDatabase.getInstance(appContext)
    private val dao = db.dao()

    val savedReadingsFlow: Flow<List<SavedRamlReading>> = dao.observeSavedReadings().map { list ->
        list.map { it.toDomain() }
    }

    val savedReadingEntitiesFlow: Flow<List<SavedReadingEntity>> = dao.observeSavedReadings()
    val duelCalibrationsFlow: Flow<List<DuelCalibrationEntity>> = dao.observeDuelCalibrations()
    val recentTasbihLogsFlow: Flow<List<TasbihLogEntity>> = dao.observeRecentTasbihLogs()
    val allAnnotationsFlow: Flow<List<CourseAnnotationEntity>> = dao.observeAllAnnotations()
    val bookmarksFlow: Flow<List<BookmarkEntity>> = dao.observeBookmarks()
    val flashcardsFlow: Flow<List<FlashcardEntity>> = dao.observeFlashcards()

    fun annotationsForPage(manuscriptId: ManuscriptId, pdfPage: Int): Flow<List<CourseAnnotationEntity>> =
        dao.observeAnnotationsForPage(manuscriptId.name, pdfPage)

    suspend fun bootstrap(legacyStore: LocalRamlStore, notationModel: NotationModel) = withContext(Dispatchers.IO) {
        // 1. One-way non-destructive migration from legacy SharedPreferences
        val existingCount = dao.getSavedReadings().size
        val legacyReadings = legacyStore.loadReadings()
        if (existingCount == 0 && legacyReadings.isNotEmpty()) {
            dao.upsertSavedReadings(legacyReadings.map { it.toEntity() })
        }

        // 2. Seed default spaced-repetition flashcards if empty
        if (dao.countFlashcards() == 0) {
            dao.insertFlashcardsIfAbsent(FlashcardSeeds.defaultDeck(notationModel))
        }

        // 3. Seed FTS4 manuscript table if empty (or after adding Manba' Usul p. 170)
        val ftsCount = dao.countManuscriptFtsEntries()
        if (ftsCount == 0) {
            rebuildFtsIndex()
        }
    }

    suspend fun rebuildFtsIndex() = withContext(Dispatchers.IO) {
        val assetMap = listOf(
            ManuscriptId.KHATAM to "courses/khatam.json",
            ManuscriptId.BULUGH to "courses/bulugh.json",
            ManuscriptId.MADAAN to "courses/madaan.json",
            ManuscriptId.KITAB_196 to "courses/kitab.json",
            ManuscriptId.FALK to "courses/falk.json",
            ManuscriptId.HEBERT to "courses/hebert.json",
            ManuscriptId.KASSIBO to "courses/kassibo.json",
            ManuscriptId.QAWL_JAMI to "courses/qawl_jami.json",
            ManuscriptId.AIDE_GEOMANCIE to "courses/aide_geomancie.json",
            ManuscriptId.AMALI_RAML to "courses/amali_raml.json",
            ManuscriptId.MANBA_USUL to "courses/manba_usul.json"
        )
        val entries = ArrayList<ManuscriptFtsEntity>(900)
        for ((id, path) in assetMap) {
            val raw = runCatching {
                appContext.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
            }.getOrNull() ?: continue
            val root = runCatching { JSONObject(raw) }.getOrNull() ?: continue
            val titleFr = root.optString("titleFr", id.titleFr)
            val pages = root.optJSONArray("pages") ?: continue
            for (i in 0 until pages.length()) {
                val obj = pages.optJSONObject(i) ?: continue
                val text = obj.optString("translation", "").trim()
                if (text.isBlank()) continue
                val fTitle = obj.optString("frenchTitle", "")
                val aTitle = obj.optString("arabicTitle", "")
                val norm = CourseKnowledgeIndex.normalizeText("$titleFr $fTitle $aTitle $text")
                entries.add(
                    ManuscriptFtsEntity(
                        manuscriptId = id.name,
                        documentTitle = titleFr,
                        pdfPage = obj.optInt("pdfPage", i + 1),
                        printedPage = obj.optString("printedPage", ""),
                        frenchTitle = fTitle,
                        arabicTitle = aTitle,
                        bodyText = text,
                        normalizedBody = norm
                    )
                )
            }
        }
        if (entries.isNotEmpty()) {
            dao.clearManuscriptFts()
            dao.insertManuscriptFtsEntries(entries)
        }
    }

    suspend fun searchFts(query: String, limit: Int = 35): List<ManuscriptFtsEntity> = withContext(Dispatchers.IO) {
        val tokens = CourseKnowledgeIndex.tokenize(CourseKnowledgeIndex.normalizeText(query))
            .filter { it.length >= 2 }
            .take(6)
        if (tokens.isEmpty()) return@withContext emptyList()
        val ftsExpr = tokens.joinToString(" AND ") { "${it.replace("\"", "")}*" }
        runCatching { dao.searchManuscriptFts(ftsExpr, limit) }.getOrDefault(emptyList())
    }

    // --- Saved Readings ---
    suspend fun saveReading(reading: SavedRamlReading, type: String = "RAML", taskinId: String = "") {
        dao.upsertSavedReading(reading.toEntity(type, taskinId))
    }

    suspend fun deleteReading(id: String) = dao.softDeleteReading(id)
    suspend fun clearAllReadings() = dao.softDeleteAllReadings()
    suspend fun getSavedReadingsSnapshot(): List<SavedRamlReading> = dao.getSavedReadings().map { it.toDomain() }

    // --- Duel Calibration ---
    suspend fun recordDuelCalibration(entry: DuelCalibrationEntity) {
        dao.upsertDuelCalibration(entry)
    }

    suspend fun deleteDuelCalibration(id: String) = dao.deleteDuelCalibration(id)

    // --- Tasbih Logs ---
    suspend fun incrementTasbih(
        slot: String, // "VERSE", "NAME", "SECRET"
        delta: Int,
        dayLabelFr: String,
        dateKey: String = todayDateKey()
    ): TasbihLogEntity = withContext(Dispatchers.IO) {
        val existing = dao.getTasbihLog(dateKey) ?: TasbihLogEntity(
            dateKey = dateKey,
            dayLabelFr = dayLabelFr
        )
        val updated = when (slot) {
            "VERSE" -> existing.copy(verseCount = (existing.verseCount + delta).coerceAtLeast(0))
            "NAME" -> existing.copy(nameCount = (existing.nameCount + delta).coerceAtLeast(0))
            else -> existing.copy(secretCount = (existing.secretCount + delta).coerceAtLeast(0))
        }.let {
            it.copy(
                totalCount = it.verseCount + it.nameCount + it.secretCount,
                updatedAtMs = System.currentTimeMillis()
            )
        }
        dao.upsertTasbihLog(updated)
        updated
    }

    suspend fun resetTodayTasbih(dayLabelFr: String, dateKey: String = todayDateKey()): TasbihLogEntity {
        val reset = TasbihLogEntity(dateKey = dateKey, dayLabelFr = dayLabelFr)
        dao.upsertTasbihLog(reset)
        return reset
    }

    // --- Annotations ---
    suspend fun addAnnotation(
        manuscriptId: ManuscriptId,
        pdfPage: Int,
        printedPage: String,
        highlightText: String,
        noteText: String,
        colorTag: String = "GOLD"
    ) {
        dao.upsertAnnotation(
            CourseAnnotationEntity(
                id = "ann_${UUID.randomUUID()}",
                manuscriptId = manuscriptId.name,
                pdfPage = pdfPage,
                printedPage = printedPage,
                highlightText = highlightText.trim(),
                noteText = noteText.trim(),
                colorTag = colorTag
            )
        )
    }

    suspend fun deleteAnnotation(id: String) = dao.deleteAnnotation(id)

    // --- Bookmarks ---
    suspend fun toggleBookmark(
        itemType: String,
        itemKey: String,
        titleFr: String,
        subtitle: String,
        manuscriptId: String = "",
        pdfPage: Int = 1,
        currentlyBookmarked: Boolean
    ) {
        if (currentlyBookmarked) {
            dao.deleteBookmarkByKey(itemType, itemKey)
        } else {
            dao.upsertBookmark(
                BookmarkEntity(
                    id = "bm_${itemType}_$itemKey",
                    itemType = itemType,
                    itemKey = itemKey,
                    titleFr = titleFr,
                    subtitle = subtitle,
                    manuscriptId = manuscriptId,
                    pdfPage = pdfPage
                )
            )
        }
    }

    suspend fun deleteBookmarkById(id: String) = dao.deleteBookmarkById(id)

    // --- Flashcards ---
    suspend fun reviewFlashcard(card: FlashcardEntity, quality: Int) {
        dao.upsertFlashcard(FlashcardSeeds.applyReview(card, quality))
    }

    // --- Cloud Sync Snapshots & Merges ---
    suspend fun getAllReadingsForSync(): List<SavedReadingEntity> = withContext(Dispatchers.IO) {
        dao.getAllSavedReadingsIncludingDeleted()
    }

    suspend fun getAllDuelCalibrationsForSync(): List<DuelCalibrationEntity> = withContext(Dispatchers.IO) {
        dao.getDuelCalibrations()
    }

    suspend fun getAllTasbihLogsForSync(): List<TasbihLogEntity> = withContext(Dispatchers.IO) {
        dao.getAllTasbihLogs()
    }

    suspend fun getAllAnnotationsForSync(): List<CourseAnnotationEntity> = withContext(Dispatchers.IO) {
        dao.getAllAnnotations()
    }

    suspend fun getAllBookmarksForSync(): List<BookmarkEntity> = withContext(Dispatchers.IO) {
        dao.getAllBookmarks()
    }

    suspend fun mergeReadingsFromCloud(items: List<SavedReadingEntity>) = withContext(Dispatchers.IO) {
        if (items.isNotEmpty()) dao.upsertSavedReadings(items)
    }

    suspend fun mergeDuelCalibrationsFromCloud(items: List<DuelCalibrationEntity>) = withContext(Dispatchers.IO) {
        if (items.isNotEmpty()) dao.upsertDuelCalibrations(items)
    }

    suspend fun mergeTasbihLogsFromCloud(items: List<TasbihLogEntity>) = withContext(Dispatchers.IO) {
        if (items.isNotEmpty()) dao.upsertTasbihLogs(items)
    }

    suspend fun mergeAnnotationsFromCloud(items: List<CourseAnnotationEntity>) = withContext(Dispatchers.IO) {
        if (items.isNotEmpty()) dao.upsertAnnotations(items)
    }

    suspend fun mergeBookmarksFromCloud(items: List<BookmarkEntity>) = withContext(Dispatchers.IO) {
        if (items.isNotEmpty()) dao.upsertBookmarks(items)
    }

    companion object {
        fun todayDateKey(): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        fun computeDuelSummary(entries: List<DuelCalibrationEntity>): DuelCalibrationSummary {
            val total = entries.size
            fun statFor(label: String, selector: (DuelCalibrationEntity) -> String) = DuelRuleStat(
                label = label,
                correct = entries.count { selector(it) == it.actualOutcome },
                total = total
            )
            val byTaskin = entries.groupBy { it.taskinName }
                .map { (name, list) ->
                    DuelRuleStat(
                        label = name,
                        correct = list.count { it.predictedWinner == it.actualOutcome },
                        total = list.size
                    )
                }
                .sortedByDescending { it.total }
            return DuelCalibrationSummary(
                totalRecorded = total,
                consensusAccuracy = statFor("Consensus") { it.predictedWinner },
                directAccuracy = statFor("Combat direct") { it.ruleDirectWinner },
                armiesAccuracy = statFor("Armées") { it.ruleArmiesWinner },
                mod9Accuracy = statFor("Modulo 9") { it.ruleMod9Winner },
                m3m9Accuracy = statFor("M3 × M9") { it.ruleM3M9Winner },
                byTaskin = byTaskin
            )
        }

        fun SavedReadingEntity.toDomain(): SavedRamlReading = SavedRamlReading(
            id = id,
            timestampMs = timestampMs,
            titleFr = titleFr,
            titleAr = titleAr,
            question = question,
            houseIds = houseIdsCsv.split(",").mapNotNull { it.trim().toIntOrNull() },
            overriddenIndices = overriddenCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet(),
            interpretationText = interpretationText
        )

        fun SavedRamlReading.toEntity(type: String = "RAML", taskinId: String = ""): SavedReadingEntity =
            SavedReadingEntity(
                id = id,
                timestampMs = timestampMs,
                titleFr = titleFr,
                titleAr = titleAr,
                question = question,
                houseIdsCsv = houseIds.joinToString(","),
                overriddenCsv = overriddenIndices.sorted().joinToString(","),
                interpretationText = interpretationText,
                readingType = type,
                taskinId = taskinId,
                updatedAtMs = System.currentTimeMillis(),
                isDeleted = false
            )
    }
}
