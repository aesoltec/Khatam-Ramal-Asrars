package com.aesoltec.khatamraml.data.db

import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Full-text search table (FTS4 for universal API 24-37 SQLite compatibility)
 * indexing translated manuscript pages from `app/src/main/assets/courses/`.
 */
@Fts4
@Entity(tableName = "manuscript_fts")
data class ManuscriptFtsEntity(
    val manuscriptId: String,
    val documentTitle: String,
    val pdfPage: Int,
    val printedPage: String,
    val frenchTitle: String,
    val arabicTitle: String,
    val bodyText: String,
    val normalizedBody: String
)

/**
 * Durable record of saved Raml / Oracle readings.
 */
@Entity(
    tableName = "saved_readings",
    indices = [Index(value = ["timestampMs"])]
)
data class SavedReadingEntity(
    @PrimaryKey val id: String,
    val timestampMs: Long,
    val titleFr: String,
    val titleAr: String,
    val question: String,
    val houseIdsCsv: String,
    val overriddenCsv: String,
    val interpretationText: String,
    val readingType: String = "RAML", // RAML, ORACLE, DUEL
    val taskinId: String = "",
    val updatedAtMs: Long = timestampMs,
    val isDeleted: Boolean = false
)

/**
 * Empirical Duel / Confrontation calibration log for tracking real outcomes
 * and computing reliability statistics per Taskin and classical rule.
 */
@Entity(
    tableName = "duel_calibrations",
    indices = [Index(value = ["timestampMs"]), Index(value = ["taskinId"])]
)
data class DuelCalibrationEntity(
    @PrimaryKey val id: String,
    val timestampMs: Long,
    val taskinId: String,
    val taskinName: String,
    val camp1Name: String,
    val camp2Name: String,
    val predictedWinner: String, // CAMP1, CAMP2, DRAW
    val actualOutcome: String,   // CAMP1, CAMP2, DRAW
    val certaintyPct: Int,
    val ruleDirectWinner: String,
    val ruleArmiesWinner: String,
    val ruleMod9Winner: String,
    val ruleM3M9Winner: String,
    val houseIdsCsv: String,
    val notes: String = ""
)

/**
 * Persistent daily Tasbih / Zikr counter log (used for 7-day streaks and widget).
 */
@Entity(tableName = "tasbih_logs")
data class TasbihLogEntity(
    @PrimaryKey val dateKey: String, // yyyy-MM-dd
    val dayLabelFr: String,
    val verseTarget: Int = 100,
    val verseCount: Int = 0,
    val nameTarget: Int = 100,
    val nameCount: Int = 0,
    val secretTarget: Int = 100,
    val secretCount: Int = 0,
    val totalCount: Int = 0,
    val updatedAtMs: Long = System.currentTimeMillis()
)

/**
 * User highlights and personal study annotations attached to manuscript pages.
 */
@Entity(
    tableName = "course_annotations",
    indices = [Index(value = ["manuscriptId", "pdfPage"])]
)
data class CourseAnnotationEntity(
    @PrimaryKey val id: String,
    val manuscriptId: String,
    val pdfPage: Int,
    val printedPage: String,
    val highlightText: String,
    val noteText: String,
    val colorTag: String = "GOLD",
    val createdAtMs: Long = System.currentTimeMillis()
)

/**
 * Bookmarks for manuscript pages, figures, Taskins, or worked themes.
 */
@Entity(
    tableName = "bookmarks",
    indices = [Index(value = ["itemType", "itemKey"], unique = true)]
)
data class BookmarkEntity(
    @PrimaryKey val id: String,
    val itemType: String, // PAGE, FIGURE, TASKIN, THEME
    val itemKey: String,
    val titleFr: String,
    val subtitle: String,
    val manuscriptId: String = "",
    val pdfPage: Int = 1,
    val createdAtMs: Long = System.currentTimeMillis()
)

/**
 * Spaced-repetition flashcard progress (SM-2 lightweight scheduler).
 */
@Entity(tableName = "flashcards")
data class FlashcardEntity(
    @PrimaryKey val id: String,
    val category: String, // FIGURE, HOUSE, DAMIR, TASKIN
    val prompt: String,
    val answer: String,
    val sourceRef: String,
    val easeFactor: Float = 2.5f,
    val intervalDays: Int = 0,
    val repetitions: Int = 0,
    val nextReviewMs: Long = 0L,
    val lastReviewedMs: Long = 0L
)
