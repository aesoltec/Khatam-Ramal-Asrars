package com.aesoltec.khatamraml.geomancy

/**
 * Display-time mapper from Arabic / classical French transliterations to canonical
 * West African figure names (Sahel / Mandingue tradition), keeping original JSON
 * course manuscripts completely untouched on disk.
 *
 * NOTE: Canonical names mirror [GeomancyData.allFigures] (`canonicalName.ifBlank { tradName }`)
 * so courses, boards, Oracle, and Takht stay aligned under [NotationModel.SAHEL].
 * Confirmed mappings: ID 5 (1211, Naqī al-Khadd) = Tontigui, ID 9 (1122, Nuṣra Khārija) = Kalalaw,
 * and ID 10 (1221, ‘Uqla) = Solomana.
 */
object WestAfricanFigureNames {

    fun nameForId(id: Int): String {
        val fig = GeomancyEngine.figureById(id)
        return fig.canonicalName.ifBlank { fig.tradName }
    }

    private data class NameRule(val regex: Regex, val figureId: Int)

    // Ordered strictly from longest / most specific compound forms to single tokens
    // so compound Arabic names are never partially consumed.
    private val rules: List<NameRule> by lazy {
        val raw = listOf(
            // 1. Compound Arabic script names
            """العتبة\s+الخارجة|عتبة\s+خارجة""" to 6,
            """العتبة\s+الداخلة|عتبة\s+داخلة""" to 3,
            """النصرة\s+الخارجة|نصرة\s+خارجة""" to 9,
            """النصرة\s+الداخلة|نصرة\s+داخلة""" to 12,
            """القبض\s+الخارج|قبض\s+خارج""" to 14,
            """القبض\s+الداخل|قبض\s+داخل""" to 16,
            """راية\s+الفرح""" to 3,
            """نقي\s+الخد""" to 5,

            // 2. Single Arabic script names
            """الجودلة|جودلة|الكوسج|كوسج""" to 1,
            """الأحيان|أحيان|اللحيان|لحيان""" to 2,
            """البياض|بياض""" to 4,
            """الحمرة|حمرة""" to 7,
            """الأنكيس|أنكيس|انكيس|المنكوس|منكوس""" to 8,
            """العقلة|عقلة""" to 10,
            """الاجتماع|اجتماع""" to 11,
            """الطريق|طريق""" to 13,
            """الجماعة|جماعة""" to 15,

            // 3. Compound French / academic transliterations
            """(?:al[- ]?)?[‘'’]?(?:utba|ataba)\s+(?:al[- ]?)?(?:kh[aā]rija|kharija)""" to 6,
            """(?:al[- ]?)?[‘'’]?(?:utba|ataba)\s+(?:al[- ]?)?(?:d[aā]khila|dakhila)""" to 3,
            """(?:al[- ]?)?nu[sṣ]ra\s+(?:al[- ]?)?(?:kh[aā]rija|kharija)|(?:al[- ]?)?na[sṣ]ra\s+(?:al[- ]?)?kh[aā]rija""" to 9,
            """(?:al[- ]?)?nu[sṣ]ra\s+(?:al[- ]?)?(?:d[aā]khila|dakhila)|(?:al[- ]?)?na[sṣ]ra\s+(?:al[- ]?)?d[aā]khila""" to 12,
            """(?:al[- ]?)?qab[dḍ]\s+(?:al[- ]?)?(?:kh[aā]rij|kharij)""" to 14,
            """(?:al[- ]?)?qab[dḍ]\s+(?:al[- ]?)?(?:d[aā]khil|dakhil)""" to 16,
            """r[aā]ya(?:t)?\s+al[- ]?fara[hḥ]""" to 3,
            """naq[iī]\s+al[- ]?khadd?""" to 5,

            // 4. Single French / academic transliterations (word-bounded so normal prose stays intact)
            """\b(?:al[- ]?)?(?:jawdala|j[uū]dala|djoudala|kawsaj)\b""" to 1,
            """\b(?:al[- ]?)?(?:i[hḥ]y[aā]n|a[hḥ]y[aā]n|la[hḥ]y[aā]n)\b""" to 2,
            """\b(?:al[- ]?)?bay[aā][dḍ]\b""" to 4,
            """\b(?:al[- ]?)?(?:[hḥ]umra)\b""" to 7,
            """\b(?:al[- ]?)?(?:ank[iīî]s|ink[iīî]s|ankish|inkish|mank[uū]s)\b""" to 8,
            """\b(?:al[- ]?)?[‘'’]?uqla\b""" to 10,
            """\b(?:al[- ]?)?ijtim[aā][‘'’]?\b""" to 11,
            """\b(?:al[- ]?)?[tṭ]ar[iīî]q\b""" to 13,
            """\b(?:al[- ]?)?(?:jam[aā][‘'’]?a|djam[aā][‘'’]?a)\b""" to 15
        )
        raw.map { (pattern, id) ->
            val rx = if (pattern.any { it in '\u0600'..'\u06FF' }) {
                Regex(pattern)
            } else {
                Regex(pattern, setOf(RegexOption.IGNORE_CASE))
            }
            NameRule(rx, id)
        }
    }

    /**
     * Replaces Arabic and classical transliterated figure names with West African canonical names
     * when [model] is [NotationModel.SAHEL]. Preserves `[fig:N]`, `[taskin:...]`, `[takht:...]`,
     * and binary vectors `[1,2,1,2]` completely untouched.
     */
    fun localizeCourseText(text: String, model: NotationModel): String {
        if (model != NotationModel.SAHEL || text.isEmpty()) return text
        var result = text
        for (rule in rules) {
            val replacement = nameForId(rule.figureId)
            result = rule.regex.replace(result, replacement)
        }
        // Clean duplicated parentheticals created when source text wrote e.g. "Adama (الأحيان)" -> "Adama (Adama)"
        result = result.replace(Regex("""\b([A-ZÉÈÊ][A-Za-zÀ-ÿ'’\-]{2,})\s*\(\s*\1\s*\)"""), "$1")
        return result
    }

    /**
     * Formats a figure title using the active notation model, preferring West African names
     * (without Arabic script) when [model] is [NotationModel.SAHEL].
     */
    fun formatTitle(figure: GeomanticFigure, model: NotationModel): String = when (model) {
        NotationModel.SAHEL -> {
            val wa = figure.canonicalName.ifBlank { figure.tradName }
            val alias = figure.aliases.firstOrNull { !it.equals(wa, ignoreCase = true) }
            if (alias != null) "$wa ($alias)" else wa
        }
        NotationModel.AL_QAWL -> "${figure.nameAr} • ${figure.nameFr}"
        NotationModel.TRADITIONAL_TASKIN -> "${figure.nameFr} • ${figure.nameAr}"
    }
}
