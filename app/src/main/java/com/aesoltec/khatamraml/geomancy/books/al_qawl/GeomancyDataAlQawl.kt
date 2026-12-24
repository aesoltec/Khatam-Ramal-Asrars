package com.aesoltec.khatamraml.geomancy.books.al_qawl

import android.content.Context
import com.aesoltec.khatamraml.geomancy.DataProvenance
import com.aesoltec.khatamraml.geomancy.ElementClassification
import com.aesoltec.khatamraml.geomancy.GeomancyData
import com.aesoltec.khatamraml.geomancy.GeomanticElement
import com.aesoltec.khatamraml.geomancy.GeomanticFigure
import com.aesoltec.khatamraml.geomancy.GeometryEngine
import com.aesoltec.khatamraml.geomancy.PendingVerification
import com.aesoltec.khatamraml.geomancy.VerificationStatus
import org.json.JSONArray
import org.json.JSONObject

data class AlQawlFigureLetterNote(
    val figureId: Int,
    val printedLettersAr: String,
    val printedNameAr: String,
    val patternCode: String,
    val note: String = ""
)

data class AlQawlElementTable(
    val id: String,
    val chapterFr: String,
    val pdfPage: Int,
    val printedPage: String,
    val verificationStatus: VerificationStatus,
    val directions: Map<GeomanticElement, String>,
    val groups: Map<GeomanticElement, List<Int>>,
    val printedEntries: List<AlQawlFigureLetterNote>,
    val note: String = ""
) {
    val byFigureId: Map<Int, ElementClassification> = buildMap {
        val ref = "Al-Qawl al-Jāmi‘ — $chapterFr (PDF p. $pdfPage / imp. p. $printedPage)"
        val entryById = printedEntries.associateBy { it.figureId }
        for ((element, ids) in groups) {
            for (id in ids) {
                val entry = entryById[id]
                val entryNote = buildString {
                    if (note.isNotEmpty()) append(note)
                    if (entry?.note?.isNotEmpty() == true) {
                        if (isNotEmpty()) append(" ")
                        append(entry.note)
                    }
                }
                put(
                    id,
                    ElementClassification(
                        figureId = id,
                        element = element,
                        provenance = DataProvenance.BOOK_EXPLICIT,
                        status = verificationStatus,
                        sourceRef = ref,
                        note = entryNote
                    )
                )
            }
        }
    }
}

data class AlQawlElementDifference(
    val figureId: Int,
    val printedNameAr: String,
    val patternCode: String,
    val bookElement: GeomanticElement,
    val universalElement: GeomanticElement?,
    val universalProvenance: DataProvenance
)

data class AlQawlBookData(
    val manuscriptId: String,
    val titleFr: String,
    val titleAr: String,
    val author: String,
    val totalPages: Int,
    val elementTables: List<AlQawlElementTable>,
    val pendingVerifications: List<PendingVerification>
) {
    val defaultElementTable: AlQawlElementTable?
        get() = elementTables.firstOrNull { it.verificationStatus == VerificationStatus.VERIFIED }
            ?: elementTables.firstOrNull()
}

/**
 * Couche spécifique à l'ouvrage Al-Qawl al-Jāmi‘ fī ‘Ilm al-Raml (Cheikh Mohammed Sās).
 * Charge les classifications vérifiées depuis `assets/courses/qawl_jami.json` (notamment
 * le tableau synoptique PDF p. 5) et réutilise [GeometryEngine] pour toute opération géométrique.
 */
object GeomancyDataAlQawl {

    const val ASSET_PATH: String = "courses/qawl_jami.json"
    const val ID3_VARIANT_NOTE: String =
        "Variante traditionnelle d'appellation : le tracé imprimé est 2111 (ID 3, Rāyat al-Faraḥ / Malidou dans le référentiel universel), désigné ici « زث عتبة داخلة » (‘Ataba Dākhila)."

    @Volatile
    private var cachedData: AlQawlBookData? = null

    fun load(context: Context): AlQawlBookData {
        cachedData?.let { return it }
        synchronized(this) {
            cachedData?.let { return it }
            val raw = context.applicationContext.assets
                .open(ASSET_PATH)
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
            val parsed = parseFromJson(raw)
            cachedData = parsed
            return parsed
        }
    }

    /** Parse pur JVM (testable sans Android Context) de `qawl_jami.json`. */
    fun parseFromJson(rawJson: String): AlQawlBookData {
        val root = JSONObject(rawJson)
        val meta = root.optJSONObject("bookMeta")
        val elementTables = parseElementTables(root.optJSONArray("elementClassifications"))
        val pending = parsePendingVerifications(root.optJSONArray("pendingVerifications"))
        return AlQawlBookData(
            manuscriptId = root.optString("manuscriptId", "QAWL_JAMI"),
            titleFr = root.optString("titleFr", "Al-Qawl al-Jami' fi 'Ilm al-Raml"),
            titleAr = root.optString("titleAr", "القول الجامع في علم الرمل"),
            author = meta?.optString("author", "Cheikh Mohammed Sās") ?: "Cheikh Mohammed Sās",
            totalPages = root.optInt("totalPages", 58),
            elementTables = elementTables,
            pendingVerifications = pending
        )
    }

    /**
     * Résout l'élément d'une figure selon le tableau vérifié d'Al-Qawl al-Jāmi‘ (PDF p. 5).
     * Ordre de priorité strict : BOOK_EXPLICIT > UNIVERSAL_FALLBACK > UNKNOWN.
     */
    fun resolveElement(
        figureId: Int,
        data: AlQawlBookData? = cachedData,
        tableId: String? = null
    ): ElementClassification {
        val table = if (tableId != null) {
            data?.elementTables?.firstOrNull { it.id == tableId }
        } else {
            data?.defaultElementTable
        }
        return GeomancyData.resolveElement(
            figureId = figureId,
            bookClassification = table?.byFigureId?.get(figureId)
        )
    }

    fun directionForElement(
        element: GeomanticElement,
        data: AlQawlBookData? = cachedData
    ): String? = data?.defaultElementTable?.directions?.get(element)

    /**
     * Retourne les figures dont l'élément dans Al-Qawl al-Jāmi‘ (PDF p. 5) diffère
     * du référentiel universel (ou est inconnu dans celui-ci, ex. ID 16).
     */
    fun elementDifferencesFromUniversal(
        data: AlQawlBookData? = cachedData,
        tableId: String? = null
    ): List<AlQawlElementDifference> {
        val table = if (tableId != null) {
            data?.elementTables?.firstOrNull { it.id == tableId }
        } else {
            data?.defaultElementTable
        } ?: return emptyList()
        val entryById = table.printedEntries.associateBy { it.figureId }
        return buildList {
            for ((bookElement, ids) in table.groups) {
                for (id in ids) {
                    val universal = GeomancyData.resolveElement(id, bookClassification = null)
                    if (universal.element != bookElement) {
                        val entry = entryById[id]
                        val fig = GeometryEngine.figureById(id)
                        add(
                            AlQawlElementDifference(
                                figureId = id,
                                printedNameAr = entry?.printedNameAr ?: fig.nameAr,
                                patternCode = entry?.patternCode ?: fig.binaryCode,
                                bookElement = bookElement,
                                universalElement = universal.element,
                                universalProvenance = universal.provenance
                            )
                        )
                    }
                }
            }
        }.sortedBy { it.figureId }
    }

    fun figureById(id: Int): GeomanticFigure = GeometryEngine.figureById(id)

    fun oppositeFigure(fig: GeomanticFigure): GeomanticFigure = GeometryEngine.oppositeFigure(fig)

    fun clearCacheForTesting() {
        cachedData = null
    }

    private fun parseElementTables(array: JSONArray?): List<AlQawlElementTable> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val status = parseStatus(obj.optString("verificationStatus"))
                val groupsObj = obj.optJSONObject("groups") ?: JSONObject()
                val groups = buildMap<GeomanticElement, List<Int>> {
                    val keys = groupsObj.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val elem = GeomanticElement.fromKeyOrNull(key) ?: continue
                        val arr = groupsObj.optJSONArray(key) ?: continue
                        put(elem, List(arr.length()) { idx -> arr.optInt(idx) }.filter { it in 1..16 })
                    }
                }
                val dirsObj = obj.optJSONObject("directions") ?: JSONObject()
                val directions = buildMap<GeomanticElement, String> {
                    val keys = dirsObj.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val elem = GeomanticElement.fromKeyOrNull(key) ?: continue
                        put(elem, dirsObj.optString(key))
                    }
                }
                val entriesArr = obj.optJSONArray("printedEntries") ?: JSONArray()
                val printedEntries = buildList {
                    for (j in 0 until entriesArr.length()) {
                        val e = entriesArr.optJSONObject(j) ?: continue
                        add(
                            AlQawlFigureLetterNote(
                                figureId = e.optInt("figureId"),
                                printedLettersAr = e.optString("printedLettersAr"),
                                printedNameAr = e.optString("printedNameAr"),
                                patternCode = e.optString("patternCode"),
                                note = e.optString("note")
                            )
                        )
                    }
                }
                add(
                    AlQawlElementTable(
                        id = obj.optString("id"),
                        chapterFr = obj.optString("chapterFr"),
                        pdfPage = obj.optInt("pdfPage"),
                        printedPage = obj.optString("printedPage"),
                        verificationStatus = status,
                        directions = directions,
                        groups = groups,
                        printedEntries = printedEntries,
                        note = obj.optString("note")
                    )
                )
            }
        }
    }

    private fun parsePendingVerifications(array: JSONArray?): List<PendingVerification> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val pdfArr = obj.optJSONArray("pdfPages") ?: JSONArray()
                val prArr = obj.optJSONArray("printedPages") ?: JSONArray()
                add(
                    PendingVerification(
                        id = obj.optString("id"),
                        description = obj.optString("description"),
                        pdfPages = List(pdfArr.length()) { idx -> pdfArr.optInt(idx) },
                        printedPages = List(prArr.length()) { idx -> prArr.optString(idx) }
                    )
                )
            }
        }
    }

    private fun parseStatus(raw: String): VerificationStatus = when (raw.trim().uppercase()) {
        "VERIFIED" -> VerificationStatus.VERIFIED
        "PRINTING_ANOMALY" -> VerificationStatus.PRINTING_ANOMALY
        "UNVERIFIED" -> VerificationStatus.UNVERIFIED
        else -> VerificationStatus.PROVISIONAL
    }
}
