package com.aesoltec.khatamraml.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface KhatamRamlDao {

    // --- FTS4 Manuscript Search ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertManuscriptFtsEntries(entries: List<ManuscriptFtsEntity>)

    @Query("SELECT COUNT(*) FROM manuscript_fts")
    suspend fun countManuscriptFtsEntries(): Int

    @Query("DELETE FROM manuscript_fts")
    suspend fun clearManuscriptFts()

    @Query(
        """
        SELECT manuscriptId, documentTitle, pdfPage, printedPage, frenchTitle, arabicTitle, bodyText, normalizedBody
        FROM manuscript_fts
        WHERE manuscript_fts MATCH :ftsQuery
        LIMIT :limit
        """
    )
    suspend fun searchManuscriptFts(ftsQuery: String, limit: Int = 40): List<ManuscriptFtsEntity>

    // --- Saved Readings ---
    @Query("SELECT * FROM saved_readings WHERE isDeleted = 0 ORDER BY timestampMs DESC LIMIT 120")
    fun observeSavedReadings(): Flow<List<SavedReadingEntity>>

    @Query("SELECT * FROM saved_readings WHERE isDeleted = 0 ORDER BY timestampMs DESC LIMIT 120")
    suspend fun getSavedReadings(): List<SavedReadingEntity>

    @Query("SELECT * FROM saved_readings ORDER BY timestampMs DESC LIMIT 200")
    suspend fun getAllSavedReadingsIncludingDeleted(): List<SavedReadingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedReading(reading: SavedReadingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSavedReadings(readings: List<SavedReadingEntity>)

    @Query("UPDATE saved_readings SET isDeleted = 1, updatedAtMs = :now WHERE id = :id")
    suspend fun softDeleteReading(id: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE saved_readings SET isDeleted = 1, updatedAtMs = :now")
    suspend fun softDeleteAllReadings(now: Long = System.currentTimeMillis())

    // --- Duel Calibration ---
    @Query("SELECT * FROM duel_calibrations ORDER BY timestampMs DESC")
    fun observeDuelCalibrations(): Flow<List<DuelCalibrationEntity>>

    @Query("SELECT * FROM duel_calibrations ORDER BY timestampMs DESC LIMIT 200")
    suspend fun getDuelCalibrations(): List<DuelCalibrationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDuelCalibration(entry: DuelCalibrationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDuelCalibrations(entries: List<DuelCalibrationEntity>)

    @Query("DELETE FROM duel_calibrations WHERE id = :id")
    suspend fun deleteDuelCalibration(id: String)

    // --- Tasbih / Zikr Logs ---
    @Query("SELECT * FROM tasbih_logs ORDER BY dateKey DESC LIMIT 14")
    fun observeRecentTasbihLogs(): Flow<List<TasbihLogEntity>>

    @Query("SELECT * FROM tasbih_logs ORDER BY dateKey DESC LIMIT 60")
    suspend fun getAllTasbihLogs(): List<TasbihLogEntity>

    @Query("SELECT * FROM tasbih_logs WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getTasbihLog(dateKey: String): TasbihLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTasbihLog(log: TasbihLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTasbihLogs(logs: List<TasbihLogEntity>)

    // --- Course Annotations ---
    @Query("SELECT * FROM course_annotations WHERE manuscriptId = :manuscriptId AND pdfPage = :pdfPage ORDER BY createdAtMs DESC")
    fun observeAnnotationsForPage(manuscriptId: String, pdfPage: Int): Flow<List<CourseAnnotationEntity>>

    @Query("SELECT * FROM course_annotations ORDER BY createdAtMs DESC")
    fun observeAllAnnotations(): Flow<List<CourseAnnotationEntity>>

    @Query("SELECT * FROM course_annotations ORDER BY createdAtMs DESC LIMIT 200")
    suspend fun getAllAnnotations(): List<CourseAnnotationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnnotation(annotation: CourseAnnotationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnnotations(annotations: List<CourseAnnotationEntity>)

    @Query("DELETE FROM course_annotations WHERE id = :id")
    suspend fun deleteAnnotation(id: String)

    // --- Bookmarks ---
    @Query("SELECT * FROM bookmarks ORDER BY createdAtMs DESC")
    fun observeBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks ORDER BY createdAtMs DESC LIMIT 200")
    suspend fun getAllBookmarks(): List<BookmarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmark(bookmark: BookmarkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBookmarks(bookmarks: List<BookmarkEntity>)

    @Query("DELETE FROM bookmarks WHERE itemType = :itemType AND itemKey = :itemKey")
    suspend fun deleteBookmarkByKey(itemType: String, itemKey: String)

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmarkById(id: String)

    // --- Flashcards ---
    @Query("SELECT * FROM flashcards ORDER BY nextReviewMs ASC, id ASC")
    fun observeFlashcards(): Flow<List<FlashcardEntity>>

    @Query("SELECT COUNT(*) FROM flashcards")
    suspend fun countFlashcards(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFlashcardsIfAbsent(cards: List<FlashcardEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFlashcard(card: FlashcardEntity)
}
