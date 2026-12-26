package com.aesoltec.khatamraml.data

import android.content.Context
import com.aesoltec.khatamraml.geomancy.GeomancyEngine
import com.aesoltec.khatamraml.geomancy.OracleConsultationEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

enum class ReferenceCategory(val labelFr: String, val badgeFr: String) {
    TASKIN("Taskīns", "Taskīn"),
    THEME("Thèmes", "Thème"),
    SCHEMA("Schémas", "Schéma"),
    TABLE("Tableaux", "Tableau")
}

data class CourseReferenceEntry(
    val id: String,
    val title: String,
    val category: ReferenceCategory,
    val manuscriptId: ManuscriptId,
    val documentName: String,
    val printedPage: String,
    val pdfPage: Int,
    val summary: String,
    val figureIds: List<Int>? = null, // 16 figure IDs for 8/4/2/2 preview & comparison
    val subLabels: List<String>? = null,
    val isTaskinSequence: Boolean = false,
    val taskinId: String? = null,
    val sourceOriginTag: String = "Manuscrit"
) {
    val hasSixteenHouses: Boolean get() = figureIds != null && figureIds.size == 16
    val pageLabel: String
        get() = buildString {
            if (printedPage.isNotBlank()) {
                append("p. $printedPage imp. · ")
            }
            append("PDF p. $pdfPage")
        }
}

object CourseReferencesCatalog {

    private val TASKIN_OR_TAKHT_REGEX = Regex("""\[(taskin|takht):([^\]|]+)\|([^\]]+)\]""", RegexOption.IGNORE_CASE)
    private val NATURES_REGEX = Regex("""\[natures(?::([^\]]+))?\]""", RegexOption.IGNORE_CASE)
    private val TEMOINS_REGEX = Regex("""\[temoins(?::([^\]]+))?\]""", RegexOption.IGNORE_CASE)
    private val MD_TABLE_LINE_REGEX = Regex("""^\|.*\|.*\|$""", RegexOption.MULTILINE)
    private val MD_HEADING_REGEX = Regex("""^(?:#{1,3}\s+|═══\s*)(.+?)(?:\s*═══)?$""")

    private val assetFilesByManuscript: List<Pair<ManuscriptId, String>> = listOf(
        ManuscriptId.BULUGH to "courses/bulugh.json",
        ManuscriptId.FALK to "courses/falk.json",
        ManuscriptId.KITAB_196 to "courses/kitab.json",
        ManuscriptId.MADAAN to "courses/madaan.json",
        ManuscriptId.KASSIBO to "courses/kassibo.json",
        ManuscriptId.QAWL_JAMI to "courses/qawl_jami.json",
        ManuscriptId.HEBERT to "courses/hebert.json",
        ManuscriptId.AMALI_RAML to "courses/amali_raml.json",
        ManuscriptId.AIDE_GEOMANCIE to "courses/aide_geomancie.json",
        ManuscriptId.KHATAM to "courses/khatam.json"
    )

    fun curatedEntries(): List<CourseReferenceEntry> {
        val list = mutableListOf<CourseReferenceEntry>()

        // 1. All 9 Taskīns used by Oracle & Takht
        val taskinSources: Map<String, Triple<ManuscriptId, String, Int>> = mapOf(
            "sahel_kassibo" to Triple(ManuscriptId.KASSIBO, "552", 13),
            "zinati_sakan" to Triple(ManuscriptId.MADAAN, "38", 41),
            "bazdah" to Triple(ManuscriptId.FALK, "47", 49),
            "daira" to Triple(ManuscriptId.FALK, "49", 51),
            "abdah" to Triple(ManuscriptId.BULUGH, "57", 58),
            "tabia" to Triple(ManuscriptId.FALK, "56", 58),
            "ayqagh" to Triple(ManuscriptId.FALK, "53", 55),
            "huruf" to Triple(ManuscriptId.BULUGH, "49", 50),
            "addad" to Triple(ManuscriptId.FALK, "51", 53)
        )
        OracleConsultationEngine.allOracleTaskins.forEach { t ->
            val src = taskinSources[t.id] ?: Triple(ManuscriptId.BULUGH, "57", 58)
            list.add(
                CourseReferenceEntry(
                    id = "curated_taskin_${t.id}",
                    title = t.nameFr,
                    category = ReferenceCategory.TASKIN,
                    manuscriptId = src.first,
                    documentName = src.first.titleFr,
                    printedPage = src.second,
                    pdfPage = src.third,
                    summary = "${t.ruleSummaryFr}\nSources : ${t.sourceRef}",
                    figureIds = t.figureIds.takeIf { it.size == 16 },
                    isTaskinSequence = true,
                    taskinId = t.id,
                    sourceOriginTag = "Référentiel Oracle"
                )
            )
        }

        // 2. All 8 worked manuscript themes
        val themeSources: Map<String, Triple<ManuscriptId, String, Int>> = mapOf(
            "zinati_repos" to Triple(ManuscriptId.MADAAN, "38", 41),
            "falk_p29" to Triple(ManuscriptId.FALK, "29", 31),
            "falk_p34_nature" to Triple(ManuscriptId.FALK, "34", 36),
            "bulugh_bab1" to Triple(ManuscriptId.BULUGH, "5–7", 6),
            "madaan_p101" to Triple(ManuscriptId.MADAAN, "101", 104),
            "falk_p295" to Triple(ManuscriptId.FALK, "295", 297),
            "falk_p360" to Triple(ManuscriptId.FALK, "360", 362),
            "bulugh_marid" to Triple(ManuscriptId.BULUGH, "57–59", 58)
        )
        GeomancyEngine.workedManuscriptThemes.forEach { theme ->
            val src = themeSources[theme.id] ?: Triple(ManuscriptId.FALK, "29", 31)
            list.add(
                CourseReferenceEntry(
                    id = "curated_theme_${theme.id}",
                    title = theme.titleFr,
                    category = ReferenceCategory.THEME,
                    manuscriptId = src.first,
                    documentName = src.first.titleFr,
                    printedPage = src.second,
                    pdfPage = src.third,
                    summary = "${theme.descriptionFr}\nSources : ${theme.sourceRef}",
                    figureIds = theme.houses.map { it.id }.takeIf { it.size == 16 },
                    isTaskinSequence = false,
                    sourceOriginTag = "Thème étudié"
                )
            )
        }

        // 3. Key verified schemas & plates from ManuscriptCatalogData
        list.addAll(
            listOf(
                CourseReferenceEntry(
                    id = "plate_kassibo_13",
                    title = "Planche des 16 figures au repos (8 / 4 / 2 / 2)",
                    category = ReferenceCategory.SCHEMA,
                    manuscriptId = ManuscriptId.KASSIBO,
                    documentName = ManuscriptId.KASSIBO.titleFr,
                    printedPage = "552",
                    pdfPage = 13,
                    summary = "Disposition ouest-africaine fidèle des 16 figures au repos (droite → gauche).",
                    figureIds = OracleConsultationEngine.sahelKassiboTaskin.figureIds,
                    isTaskinSequence = true,
                    taskinId = "sahel_kassibo",
                    sourceOriginTag = "Planche vérifiée"
                ),
                CourseReferenceEntry(
                    id = "plate_bulugh_damir",
                    title = "Extraction du Ḍamīr — 7 méthodes (Bāb 10)",
                    category = ReferenceCategory.SCHEMA,
                    manuscriptId = ManuscriptId.BULUGH,
                    documentName = ManuscriptId.BULUGH.titleFr,
                    printedPage = "13–16",
                    pdfPage = 14,
                    summary = "Schéma récapitulatif des sept voies d'extraction de l'intention cachée.",
                    sourceOriginTag = "Schéma du cours"
                ),
                CourseReferenceEntry(
                    id = "plate_bulugh_letters_copyist",
                    title = "Grille des 28 lettres — version du copiste (Bāb 11)",
                    category = ReferenceCategory.TABLE,
                    manuscriptId = ManuscriptId.BULUGH,
                    documentName = ManuscriptId.BULUGH.titleFr,
                    printedPage = "17",
                    pdfPage = 18,
                    summary = "Attribution des 28 lettres arabes aux 16 figures (lecture 8 / 4 / 2 / 2 droite → gauche).",
                    figureIds = listOf(2, 8, 7, 4, 9, 12, 3, 6, 5, 16, 14, 15, 10, 11, 13, 1),
                    subLabels = listOf("ا ف", "ب ص", "ج ق", "د ر", "هـ ش", "و ت", "ز ث", "ح خ", "ي ض", "ك ظ", "ل غ", "م", "ن", "س", "ع", "ط ذ"),
                    isTaskinSequence = true,
                    sourceOriginTag = "Grille vérifiée"
                ),
                CourseReferenceEntry(
                    id = "plate_bulugh_letters_author",
                    title = "Taskīn des 28 lettres — version de l'auteur (Bāb 11)",
                    category = ReferenceCategory.TABLE,
                    manuscriptId = ManuscriptId.BULUGH,
                    documentName = ManuscriptId.BULUGH.titleFr,
                    printedPage = "18",
                    pdfPage = 19,
                    summary = "Ordre officiel de l'auteur répartissant les 28 lettres sur les 16 sièges (8 / 4 / 2 / 2).",
                    figureIds = listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16),
                    subLabels = listOf("ط ذ", "ا ف", "ز ث", "د ر", "ي ض", "ح خ", "ج ق", "ب ص", "هـ ش", "ن", "س", "و ت", "ع", "ل غ", "م", "ك ظ"),
                    isTaskinSequence = true,
                    sourceOriginTag = "Grille vérifiée"
                ),
                CourseReferenceEntry(
                    id = "plate_bulugh_addad",
                    title = "Les 8 paires d'opposés (Al-Aḍdād, Bāb 15–16)",
                    category = ReferenceCategory.SCHEMA,
                    manuscriptId = ManuscriptId.BULUGH,
                    documentName = ManuscriptId.BULUGH.titleFr,
                    printedPage = "23–26",
                    pdfPage = 24,
                    summary = "Tableau des inversions point-trait entre paires de figures contraires.",
                    sourceOriginTag = "Schéma du cours"
                ),
                CourseReferenceEntry(
                    id = "plate_bulugh_bazdah",
                    title = "Nombres triangulaires Bazdaḥ (1–136)",
                    category = ReferenceCategory.TABLE,
                    manuscriptId = ManuscriptId.BULUGH,
                    documentName = ManuscriptId.BULUGH.titleFr,
                    printedPage = "50",
                    pdfPage = 51,
                    summary = "Table des délais et multiples (1, 3, 6, 10 … 136) pour l'estimation temporelle.",
                    sourceOriginTag = "Tableau vérifié"
                ),
                CourseReferenceEntry(
                    id = "plate_bulugh_muthallath",
                    title = "Khātam Muthallath 3×3 du Ḍamīr",
                    category = ReferenceCategory.SCHEMA,
                    manuscriptId = ManuscriptId.BULUGH,
                    documentName = ManuscriptId.BULUGH.titleFr,
                    printedPage = "52–53",
                    pdfPage = 53,
                    summary = "Carré magique triangulaire associé au calcul du Ḍamīr.",
                    sourceOriginTag = "Schéma du cours"
                ),
                CourseReferenceEntry(
                    id = "plate_kassibo_p9",
                    title = "Tableau I — Comparatif d'Ez Zenati",
                    category = ReferenceCategory.TABLE,
                    manuscriptId = ManuscriptId.KASSIBO,
                    documentName = ManuscriptId.KASSIBO.titleFr,
                    printedPage = "548",
                    pdfPage = 9,
                    summary = "Comparaison des 16 tracés à quatre niveaux selon Ez Zenati.",
                    sourceOriginTag = "Tableau vérifié"
                ),
                CourseReferenceEntry(
                    id = "plate_kassibo_p10",
                    title = "Tableaux II & III — Noms des signes & Ali Kaïtina",
                    category = ReferenceCategory.TABLE,
                    manuscriptId = ManuscriptId.KASSIBO,
                    documentName = ManuscriptId.KASSIBO.titleFr,
                    printedPage = "549",
                    pdfPage = 10,
                    summary = "Correspondances entre noms latins, ouest-africains et significations des 16 maisons.",
                    sourceOriginTag = "Tableau vérifié"
                ),
                CourseReferenceEntry(
                    id = "plate_alqawl_p5",
                    title = "Tableau synoptique vérifié (Éléments, directions, lettres)",
                    category = ReferenceCategory.TABLE,
                    manuscriptId = ManuscriptId.QAWL_JAMI,
                    documentName = ManuscriptId.QAWL_JAMI.titleFr,
                    printedPage = "5",
                    pdfPage = 5,
                    summary = "Référentiel élémentaire imprimé du traité de Cheikh Mohammed Sās.",
                    sourceOriginTag = "Tableau vérifié"
                ),
                CourseReferenceEntry(
                    id = "plate_bulugh_nisab",
                    title = "Table des Rapports — Nisab (16 × 10)",
                    category = ReferenceCategory.TABLE,
                    manuscriptId = ManuscriptId.BULUGH,
                    documentName = ManuscriptId.BULUGH.titleFr,
                    printedPage = "93",
                    pdfPage = 94,
                    summary = "Matrice des 10 colonnes (Demandeur, Opposé, Regard, Parole, Union, Séparation, Témoin…).",
                    sourceOriginTag = "Tableau vérifié"
                ),
                CourseReferenceEntry(
                    id = "plate_falk_duel",
                    title = "Règles de Duel & Matchs (Al-Ghālib wa-l-Maghlūb)",
                    category = ReferenceCategory.SCHEMA,
                    manuscriptId = ManuscriptId.FALK,
                    documentName = ManuscriptId.FALK.titleFr,
                    printedPage = "152–161",
                    pdfPage = 154,
                    summary = "Duel M1 vs M7, rangs impairs/pairs, reste par 9, M3×M9 et synthèse tactique.",
                    sourceOriginTag = "Règle documentée"
                ),
                CourseReferenceEntry(
                    id = "plate_aide_p41",
                    title = "Passation M1 = M7 & équilibre du duel (§6-3-1 e)",
                    category = ReferenceCategory.SCHEMA,
                    manuscriptId = ManuscriptId.AIDE_GEOMANCIE,
                    documentName = ManuscriptId.AIDE_GEOMANCIE.titleFr,
                    printedPage = "41",
                    pdfPage = 41,
                    summary = "Cas de passation directe entre M1 et M7 et interprétation de l'équilibre.",
                    sourceOriginTag = "Règle documentée"
                )
            )
        )

        return list
    }

    suspend fun loadFullCatalog(context: Context): List<CourseReferenceEntry> = withContext(Dispatchers.IO) {
        val all = curatedEntries().toMutableList()
        val seenKeys = mutableSetOf<String>()
        all.forEach { seenKeys.add("${it.manuscriptId.name}_${it.pdfPage}_${it.title.lowercase().take(24)}") }

        for ((msId, assetPath) in assetFilesByManuscript) {
            val raw = runCatching {
                context.assets.open(assetPath).bufferedReader(Charsets.UTF_8).use { it.readText() }
            }.getOrNull() ?: continue

            val root = runCatching { JSONObject(raw) }.getOrNull() ?: continue
            val pages = root.optJSONArray("pages") ?: continue

            for (i in 0 until pages.length()) {
                val p = pages.optJSONObject(i) ?: continue
                val pdfPage = p.optInt("pdfPage", i + 1)
                val printedPage = p.optString("printedPage", "").trim()
                val frenchTitle = p.optString("frenchTitle", "").trim()
                val translation = p.optString("translation", "")
                if (translation.isBlank()) continue

                // 1. Embedded [taskin:...] / [takht:...] blocks
                TASKIN_OR_TAKHT_REGEX.findAll(translation).forEach { m ->
                    val kind = m.groupValues[1].lowercase()
                    val isTaskin = kind == "taskin"
                    val title = m.groupValues[2].trim()
                    val payload = m.groupValues[3].trim()
                    val parsedIds = parseSixteenFigureIds(payload)
                    val parsedLabels = parseSixteenSubLabels(payload)
                    val dedupKey = "${msId.name}_${pdfPage}_${title.lowercase().take(24)}"
                    if (seenKeys.add(dedupKey)) {
                        all.add(
                            CourseReferenceEntry(
                                id = "json_${kind}_${msId.name}_${pdfPage}_${all.size}",
                                title = title,
                                category = if (isTaskin) ReferenceCategory.TASKIN else ReferenceCategory.THEME,
                                manuscriptId = msId,
                                documentName = msId.titleFr,
                                printedPage = printedPage,
                                pdfPage = pdfPage,
                                summary = frenchTitle.ifBlank {
                                    if (isTaskin) "Suite Taskīn extraite du cours (${msId.shortLabel})"
                                    else "Thème Takht extrait du cours (${msId.shortLabel})"
                                },
                                figureIds = parsedIds,
                                subLabels = parsedLabels,
                                isTaskinSequence = isTaskin,
                                sourceOriginTag = "Extrait du cours"
                            )
                        )
                    }
                }

                // 2. Embedded [natures:...] blocks
                NATURES_REGEX.findAll(translation).forEach { m ->
                    val payload = m.groupValues[1].trim()
                    val title = payload.split("|").firstOrNull { !it.contains("=") }?.trim()
                        ?.takeIf { it.isNotEmpty() } ?: "Les Quatre Natures"
                    val dedupKey = "${msId.name}_${pdfPage}_${title.lowercase().take(24)}"
                    if (seenKeys.add(dedupKey)) {
                        all.add(
                            CourseReferenceEntry(
                                id = "json_natures_${msId.name}_${pdfPage}_${all.size}",
                                title = title,
                                category = ReferenceCategory.SCHEMA,
                                manuscriptId = msId,
                                documentName = msId.titleFr,
                                printedPage = printedPage,
                                pdfPage = pdfPage,
                                summary = frenchTitle.ifBlank { "Classement élémentaire extrait du cours" },
                                sourceOriginTag = "Extrait du cours"
                            )
                        )
                    }
                }

                // 3. Embedded [temoins:...] blocks
                TEMOINS_REGEX.findAll(translation).forEach { m ->
                    val payload = m.groupValues[1].trim()
                    val title = payload.split("|").firstOrNull()?.trim()
                        ?.takeIf { it.isNotEmpty() } ?: "Les Témoins & le Juge (M15)"
                    val note = payload.split("|").getOrNull(1)?.trim().orEmpty()
                    val dedupKey = "${msId.name}_${pdfPage}_${title.lowercase().take(24)}"
                    if (seenKeys.add(dedupKey)) {
                        all.add(
                            CourseReferenceEntry(
                                id = "json_temoins_${msId.name}_${pdfPage}_${all.size}",
                                title = title,
                                category = ReferenceCategory.SCHEMA,
                                manuscriptId = msId,
                                documentName = msId.titleFr,
                                printedPage = printedPage,
                                pdfPage = pdfPage,
                                summary = note.ifBlank { frenchTitle.ifBlank { "Schéma des Témoins et du Juge" } },
                                sourceOriginTag = "Extrait du cours"
                            )
                        )
                    }
                }

                // 4. Markdown tables on page
                if (MD_TABLE_LINE_REGEX.containsMatchIn(translation)) {
                    val heading = translation.lines()
                        .map { it.trim() }
                        .firstOrNull { MD_HEADING_REGEX.matches(it) }
                        ?.let { MD_HEADING_REGEX.matchEntire(it)?.groupValues?.get(1)?.trim() }
                    val tableTitle = heading ?: frenchTitle.ifBlank { "Tableau (${msId.shortLabel}, p. $pdfPage)" }
                    val dedupKey = "${msId.name}_${pdfPage}_table"
                    if (seenKeys.add(dedupKey)) {
                        val rowCount = MD_TABLE_LINE_REGEX.findAll(translation).count()
                        all.add(
                            CourseReferenceEntry(
                                id = "json_table_${msId.name}_${pdfPage}",
                                title = if (tableTitle.contains("tableau", true) || tableTitle.contains("table", true)) {
                                    tableTitle
                                } else {
                                    "Tableau : $tableTitle"
                                },
                                category = ReferenceCategory.TABLE,
                                manuscriptId = msId,
                                documentName = msId.titleFr,
                                printedPage = printedPage,
                                pdfPage = pdfPage,
                                summary = "Tableau extrait du cours ($rowCount lignes de données).",
                                sourceOriginTag = "Tableau du cours"
                            )
                        )
                    }
                }
            }
        }

        all
    }

    private fun parseSixteenFigureIds(payload: String): List<Int>? {
        val rawSlots = payload.split(";").let { if (it.size == 16) it else payload.split(",") }
        if (rawSlots.size != 16) return null
        val ids = mutableListOf<Int>()
        for (slot in rawSlots) {
            val left = slot.split("=", limit = 2)[0].trim()
            val id = left.toIntOrNull()
            if (id != null && id in 1..16) {
                ids.add(id)
            } else {
                return null
            }
        }
        return ids
    }

    private fun parseSixteenSubLabels(payload: String): List<String>? {
        val rawSlots = payload.split(";").let { if (it.size == 16) it else payload.split(",") }
        if (rawSlots.size != 16) return null
        val labels = mutableListOf<String>()
        var hasAny = false
        for (slot in rawSlots) {
            val right = slot.split("=", limit = 2).getOrNull(1)?.trim().orEmpty()
            if (right.isNotEmpty()) hasAny = true
            labels.add(right)
        }
        return if (hasAny) labels else null
    }
}
