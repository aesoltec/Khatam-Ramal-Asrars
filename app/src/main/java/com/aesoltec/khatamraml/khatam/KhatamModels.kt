package com.aesoltec.khatamraml.khatam

import org.json.JSONObject

enum class KhatamOrder(
    val size: Int,
    val labelFr: String,
    val labelAr: String,
    val subtitle: String,
    val baseSum: Int
) {
    MUTHALLATH(3, "3×3", "المثلث", "Sceau de Saturne / Base 15", 15),
    MURABBA(4, "4×4", "المربع", "Sceau de Jupiter / Base 34", 34),
    MUKHAMMAS(5, "5×5", "المخمس", "Sceau de Mars / Base 65", 65),
    MUSADDAS(6, "6×6", "المسدس", "Sceau du Soleil / Base 111", 111),
    MUSABBA(7, "7×7", "المسبع", "Sceau de Vénus / Base 175", 175)
}

data class FawatihDaySpec(
    val dayFr: String,
    val dayAr: String,
    val fawatihLetter: String,
    val letterName: String,
    val divineNameAr: String,
    val divineNameFr: String,
    val planetFr: String,
    val angelFr: String
)

val khatamWeekSpecs = listOf(
    FawatihDaySpec("Dimanche", "الأحد", "ف", "Fā’", "يا فرد", "Ya Fardu", "Soleil", "Rūqiyā’īl"),
    FawatihDaySpec("Lundi", "الإثنين", "ج", "Jīm", "يا جبار", "Ya Jabbāru", "Lune", "Jibrā’īl"),
    FawatihDaySpec("Mardi", "الثلاثاء", "ش", "Shīn", "يا شكور", "Ya Shakūru", "Mars", "Samsamā’īl"),
    FawatihDaySpec("Mercredi", "الأربعاء", "ث", "Thā’", "يا ثابت", "Ya Thābitu", "Mercure", "Mīkā’īl"),
    FawatihDaySpec("Jeudi", "الخميس", "ظ", "Ẓā’", "يا ظهير", "Ya Ẓahīru", "Jupiter", "Ṣarfiyā’īl"),
    FawatihDaySpec("Vendredi", "الجمعة", "خ", "Khā’", "يا خبير", "Ya Khabīru", "Vénus", "‘Anyā’īl"),
    FawatihDaySpec("Samedi", "السبت", "ز", "Zāy", "يا زكي", "Ya Zakiyyu", "Saturne", "Kasfiyā’īl")
)

data class KhatamSquareResult(
    val titleFr: String,
    val titleAr: String,
    val intent: String,
    val divineNameAr: String,
    val divineNameTranslit: String,
    val fawatihLetterAr: String,
    val abjadTotal: Int,
    val magicConstant: Int,
    val gridSize: Int,
    val cells: List<Int>,
    val sacredVerseAr: String,
    val sacredVerseFr: String,
    val recommendedDay: String,
    val recommendedTime: String,
    val recommendedZikrCount: Int,
    val incenseNote: String,
    val ritualInstructions: String,
    val spiritualCommentary: String
) {
    val verification: MagicSquareVerification by lazy {
        MagicSquareVerifier.verify(gridSize, cells, magicConstant)
    }

    fun valueAt(row: Int, col: Int): Int = cells.getOrElse(row * gridSize + col) { 0 }

    fun toShareableText(useArabicNumerals: Boolean): String = buildString {
        appendLine("✦ $titleFr ($titleAr)")
        appendLine("Intention : $intent")
        appendLine("Nom Divin : $divineNameAr ($divineNameTranslit) • Lettre : $fawatihLetterAr")
        appendLine("Abjad : $abjadTotal • Constante magique : $magicConstant")
        appendLine()
        for (r in 0 until gridSize) {
            val rowStr = (0 until gridSize).joinToString(" | ") { c ->
                val raw = valueAt(r, c).toString().padStart(3, ' ')
                if (useArabicNumerals) MagicSquareVerifier.toArabicIndic(raw) else raw
            }
            appendLine("[ $rowStr ]")
        }
        appendLine()
        appendLine("Verset : $sacredVerseAr")
        appendLine("« $sacredVerseFr »")
        appendLine("Jour : $recommendedDay • Moment : $recommendedTime • Zikr : ${recommendedZikrCount}×")
        appendLine("Encens : $incenseNote")
        appendLine()
        appendLine("Instructions : $ritualInstructions")
        appendLine()
        appendLine("Commentaire : $spiritualCommentary")
    }
}

data class MagicSquareVerification(
    val rowSums: List<Int>,
    val colSums: List<Int>,
    val mainDiagSum: Int,
    val antiDiagSum: Int,
    val expectedConstant: Int,
    val isPerfect: Boolean,
    val hasDistinctCells: Boolean
)

object MagicSquareVerifier {
    fun verify(size: Int, cells: List<Int>, expectedConstant: Int): MagicSquareVerification {
        if (size <= 0 || cells.size != size * size) {
            return MagicSquareVerification(emptyList(), emptyList(), 0, 0, expectedConstant, false, false)
        }
        val rowSums = (0 until size).map { r ->
            (0 until size).sumOf { c -> cells[r * size + c] }
        }
        val colSums = (0 until size).map { c ->
            (0 until size).sumOf { r -> cells[r * size + c] }
        }
        val mainDiagSum = (0 until size).sumOf { i -> cells[i * size + i] }
        val antiDiagSum = (0 until size).sumOf { i -> cells[i * size + (size - 1 - i)] }
        val allMatch = rowSums.all { it == expectedConstant } &&
            colSums.all { it == expectedConstant } &&
            mainDiagSum == expectedConstant &&
            antiDiagSum == expectedConstant
        val hasDistinct = cells.distinct().size == cells.size

        return MagicSquareVerification(
            rowSums = rowSums,
            colSums = colSums,
            mainDiagSum = mainDiagSum,
            antiDiagSum = antiDiagSum,
            expectedConstant = expectedConstant,
            isPerfect = allMatch,
            hasDistinctCells = hasDistinct
        )
    }

    fun toArabicIndic(input: String): String {
        val map = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        return buildString(input.length) {
            for (ch in input) {
                if (ch in '0'..'9') append(map[ch - '0']) else append(ch)
            }
        }
    }
}

object AbjadCalculator {
    private val abjadArabicMap = mapOf(
        'ا' to 1, 'أ' to 1, 'إ' to 1, 'آ' to 1, 'ء' to 1, 'ؤ' to 6, 'ئ' to 10, 'ى' to 10,
        'ب' to 2, 'ج' to 3, 'د' to 4, 'ه' to 5, 'ة' to 5, 'و' to 6, 'ز' to 7,
        'ح' to 8, 'ط' to 9, 'ي' to 10, 'ك' to 20, 'ل' to 30, 'م' to 40, 'ن' to 50,
        'س' to 60, 'ع' to 70, 'ف' to 80, 'ص' to 90, 'ق' to 100, 'ر' to 200,
        'ش' to 300, 'ت' to 400, 'ث' to 500, 'خ' to 600, 'ذ' to 700, 'ض' to 800,
        'ظ' to 900, 'غ' to 1000
    )

    private val latinApproxMap = mapOf(
        'a' to 1, 'b' to 2, 'c' to 60, 'd' to 4, 'e' to 5, 'f' to 80, 'g' to 3,
        'h' to 5, 'i' to 10, 'j' to 3, 'k' to 20, 'l' to 30, 'm' to 40, 'n' to 50,
        'o' to 6, 'p' to 80, 'q' to 100, 'r' to 200, 's' to 60, 't' to 400,
        'u' to 6, 'v' to 6, 'w' to 6, 'x' to 600, 'y' to 10, 'z' to 7
    )

    fun compute(text: String): Int {
        var total = 0
        for (ch in text.trim()) {
            val arVal = abjadArabicMap[ch]
            if (arVal != null) {
                total += arVal
            } else {
                val lower = ch.lowercaseChar()
                total += latinApproxMap[lower] ?: 0
            }
        }
        return total
    }
}

sealed interface KhatamUiState {
    data object Idle : KhatamUiState
    data object Loading : KhatamUiState
    data class Success(val result: KhatamSquareResult) : KhatamUiState
    data class Error(val message: String) : KhatamUiState
}

fun parseKhatamSquareJson(jsonString: String, intent: String): KhatamSquareResult {
    val json = JSONObject(jsonString)
    val gridSize = json.optInt("gridSize", 3).coerceIn(3, 7)
    val cellsJson = json.getJSONArray("cells")
    val cells = (0 until cellsJson.length()).map { cellsJson.getInt(it) }
    val requiredCount = gridSize * gridSize
    require(cells.size == requiredCount) {
        "Le carré retourné contient ${cells.size} cases au lieu de $requiredCount."
    }

    return KhatamSquareResult(
        titleFr = json.optString("titleFr", "Khatam Souleyman"),
        titleAr = json.optString("titleAr", "خاتم سليمان"),
        intent = intent,
        divineNameAr = json.optString("divineNameAr", ""),
        divineNameTranslit = json.optString("divineNameTranslit", ""),
        fawatihLetterAr = json.optString("fawatihLetterAr", "ف"),
        abjadTotal = json.optInt("abjadTotal", 0),
        magicConstant = json.optInt("magicConstant", 0),
        gridSize = gridSize,
        cells = cells,
        sacredVerseAr = json.optString("sacredVerseAr", ""),
        sacredVerseFr = json.optString("sacredVerseFr", ""),
        recommendedDay = json.optString("recommendedDay", ""),
        recommendedTime = json.optString("recommendedTime", ""),
        recommendedZikrCount = json.optInt("recommendedZikrCount", 100),
        incenseNote = json.optString("incenseNote", ""),
        ritualInstructions = json.optString("ritualInstructions", ""),
        spiritualCommentary = json.optString("spiritualCommentary", "")
    )
}
