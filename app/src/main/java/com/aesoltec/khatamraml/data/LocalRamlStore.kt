package com.aesoltec.khatamraml.data

import android.content.Context
import android.content.SharedPreferences
import com.aesoltec.khatamraml.geomancy.GeomancyEngine
import com.aesoltec.khatamraml.geomancy.GeomanticFigure
import com.aesoltec.khatamraml.geomancy.NotationModel
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class AppThemeMode(val storageKey: String, val labelFr: String) {
    SYSTEM("system", "Système"),
    LIGHT("light", "Clair"),
    DARK("dark", "Sombre");

    companion object {
        fun fromKey(key: String?): AppThemeMode =
            entries.firstOrNull { it.storageKey == key } ?: SYSTEM
    }
}

data class SavedRamlReading(
    val id: String,
    val timestampMs: Long,
    val titleFr: String,
    val titleAr: String,
    val question: String,
    val houseIds: List<Int>,
    val overriddenIndices: Set<Int>,
    val interpretationText: String
)

private const val PREFS_NAME = "khatam_raml_prefs"
private const val KEY_THEME_MODE = "theme_mode"
private const val KEY_DEFAULT_NOTATION = "default_notation_mode"
private const val KEY_NOTATION_MODEL = "notation_model"
private const val KEY_AI_ENGINE_MODE = "ai_engine_mode"
private const val KEY_SAVED_READINGS = "saved_raml_readings"
private const val MAX_SAVED_READINGS = 60

class LocalRamlStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadThemeMode(): AppThemeMode =
        AppThemeMode.fromKey(prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.storageKey))

    fun saveThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.storageKey).apply()
    }

    fun loadDefaultNotationMode(): Int =
        prefs.getInt(KEY_DEFAULT_NOTATION, 2).coerceIn(0, 2)

    fun saveDefaultNotationMode(mode: Int) {
        prefs.edit().putInt(KEY_DEFAULT_NOTATION, mode.coerceIn(0, 2)).apply()
    }

    fun loadNotationModel(): NotationModel =
        NotationModel.fromKey(prefs.getString(KEY_NOTATION_MODEL, NotationModel.SAHEL.storageKey))

    fun saveNotationModel(model: NotationModel) {
        prefs.edit().putString(KEY_NOTATION_MODEL, model.storageKey).apply()
    }

    fun loadAiEngineMode(): AiEngineMode =
        AiEngineMode.fromKey(prefs.getString(KEY_AI_ENGINE_MODE, AiEngineMode.AUTO.storageKey))

    fun saveAiEngineMode(mode: AiEngineMode) {
        prefs.edit().putString(KEY_AI_ENGINE_MODE, mode.storageKey).apply()
    }

    fun loadReadings(): List<SavedRamlReading> {
        val raw = prefs.getString(KEY_SAVED_READINGS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val housesArr = obj.optJSONArray("houseIds") ?: continue
                    val houseIds = List(housesArr.length()) { idx -> housesArr.optInt(idx, 1) }
                    if (houseIds.size < 16) continue
                    val overridesArr = obj.optJSONArray("overriddenIndices")
                    val overrides = buildSet {
                        if (overridesArr != null) {
                            for (j in 0 until overridesArr.length()) {
                                add(overridesArr.optInt(j))
                            }
                        }
                    }
                    add(
                        SavedRamlReading(
                            id = obj.optString("id"),
                            timestampMs = obj.optLong("timestampMs"),
                            titleFr = obj.optString("titleFr"),
                            titleAr = obj.optString("titleAr"),
                            question = obj.optString("question"),
                            houseIds = houseIds,
                            overriddenIndices = overrides,
                            interpretationText = obj.optString("interpretationText")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persistReadings(readings: List<SavedRamlReading>) {
        val arr = JSONArray()
        readings.take(MAX_SAVED_READINGS).forEach { item ->
            val obj = JSONObject().apply {
                put("id", item.id)
                put("timestampMs", item.timestampMs)
                put("titleFr", item.titleFr)
                put("titleAr", item.titleAr)
                put("question", item.question)
                put("houseIds", JSONArray(item.houseIds))
                put("overriddenIndices", JSONArray(item.overriddenIndices.sorted()))
                put("interpretationText", item.interpretationText)
            }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_SAVED_READINGS, arr.toString()).apply()
    }

    fun saveReading(reading: SavedRamlReading): List<SavedRamlReading> {
        val current = loadReadings().filterNot { it.id == reading.id }
        val updated = (listOf(reading) + current).take(MAX_SAVED_READINGS)
        persistReadings(updated)
        return updated
    }

    fun deleteReading(id: String): List<SavedRamlReading> {
        val updated = loadReadings().filterNot { it.id == id }
        persistReadings(updated)
        return updated
    }

    fun clearAllReadings(): List<SavedRamlReading> {
        prefs.edit().remove(KEY_SAVED_READINGS).apply()
        return emptyList()
    }

    companion object {
        fun formatTimestampFr(timestampMs: Long): String {
            val fmt = SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.FRENCH)
            return fmt.format(Date(timestampMs))
        }

        fun formatCastSummaryForShare(
            titleFr: String,
            titleAr: String,
            question: String,
            houses: List<GeomanticFigure>,
            overriddenIndices: Set<Int>,
            interpretationText: String
        ): String = buildString {
            appendLine("Khatam & Raml — $titleFr ($titleAr)")
            if (question.isNotBlank()) {
                appendLine("Question : $question")
            }
            if (overriddenIndices.isNotEmpty()) {
                appendLine("Mode Étude — Maisons modifiées : ${overriddenIndices.sorted().joinToString(", ") { "M${it + 1}" }}")
            }
            if (houses.size >= 16) {
                appendLine()
                appendLine("• Mères (M1–M4) : " + (0..3).joinToString(" | ") { "M${it + 1} ${houses[it].nameFr} (${houses[it].nameAr})" })
                appendLine("• Filles (M5–M8) : " + (4..7).joinToString(" | ") { "M${it + 1} ${houses[it].nameFr} (${houses[it].nameAr})" })
                appendLine("• Nièces (M9–M12) : " + (8..11).joinToString(" | ") { "M${it + 1} ${houses[it].nameFr} (${houses[it].nameAr})" })
                appendLine("• Témoins : M13 ${houses[12].nameFr} | M14 ${houses[13].nameFr}")
                appendLine("• Juge (M15) : ${houses[14].nameFr} (${houses[14].nameAr}) — ${houses[14].dotCount} pts")
                appendLine("• Conclave (M16) : ${houses[15].nameFr} (${houses[15].nameAr})")
            }
            if (interpretationText.isNotBlank()) {
                appendLine()
                appendLine("Interprétation :")
                appendLine(interpretationText)
            }
        }.trim()

        fun formatCastContextForChat(
            titleFr: String,
            houses: List<GeomanticFigure>,
            overriddenIndices: Set<Int>
        ): String {
            if (houses.size < 16) return ""
            val lineFor: (Int) -> String = { idx ->
                val f = houses[idx]
                val m = GeomancyEngine.housesMeta[idx]
                "M${m.number} (${m.nameFr}): ${f.nameAr} / ${f.nameFr} [${f.element.labelFr}, ${f.quality.labelFr}, ${f.dotCount} pts]"
            }
            return buildString {
                appendLine("[Contexte du tirage Raml actif — $titleFr]")
                if (overriddenIndices.isNotEmpty()) {
                    appendLine("Mode Étude : maisons modifiées = ${overriddenIndices.sorted().joinToString(", ") { "M${it + 1}" }}")
                }
                appendLine("Mères : " + (0..3).joinToString(" ; ", transform = lineFor))
                appendLine("Filles : " + (4..7).joinToString(" ; ", transform = lineFor))
                appendLine("Nièces : " + (8..11).joinToString(" ; ", transform = lineFor))
                appendLine("Témoins : " + lineFor(12) + " ; " + lineFor(13))
                appendLine("Juge : " + lineFor(14))
                appendLine("Conclave : " + lineFor(15))
            }.trim()
        }
    }
}
