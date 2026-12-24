package com.aesoltec.khatamraml.geomancy.books.bulugh

import android.content.Context
import com.aesoltec.khatamraml.geomancy.BookTaskinSpec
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

data class BulughLetterEntry(
    val figureId: Int,
    val lettersAr: String
)

data class BulughLetterMapping(
    val id: String,
    val labelFr: String,
    val sourceRef: String,
    val verificationStatus: VerificationStatus,
    val entries: List<BulughLetterEntry>
)

data class BulughElementTable(
    val id: String,
    val chapterFr: String,
    val pdfPage: Int,
    val printedPage: String,
    val verificationStatus: VerificationStatus,
    val groups: Map<GeomanticElement, List<Int>>,
    val note: String = ""
) {
    val byFigureId: Map<Int, ElementClassification> = buildMap {
        val ref = "Bulūgh al-Amal — $chapterFr (PDF p. $pdfPage / imp. p. $printedPage)"
        for ((element, ids) in groups) {
            for (id in ids) {
                put(
                    id,
                    ElementClassification(
                        figureId = id,
                        element = element,
                        provenance = DataProvenance.BOOK_EXPLICIT,
                        status = verificationStatus,
                        sourceRef = ref,
                        note = note
                    )
                )
            }
        }
    }
}

data class BulughBookData(
    val manuscriptId: String,
    val titleFr: String,
    val titleAr: String,
    val author: String,
    val edition: String,
    val totalPages: Int,
    val elementTables: List<BulughElementTable>,
    val taskins: List<BookTaskinSpec>,
    val letterMappings: List<BulughLetterMapping>,
    val pendingVerifications: List<PendingVerification>
) {
    val defaultElementTable: BulughElementTable?
        get() = elementTables.firstOrNull { it.verificationStatus == VerificationStatus.VERIFIED }
            ?: elementTables.firstOrNull()

    /**
     * Retourne uniquement les Tasaqīn vérifiés (ne jamais activer automatiquement une variante ambiguë).
     */
    val verifiedTaskins: List<BookTaskinSpec>
        get() = taskins.filter { it.verificationStatus == VerificationStatus.VERIFIED }

    fun taskinById(id: String): BookTaskinSpec? = taskins.firstOrNull { it.id == id }
}

/**
 * Couche spécifique à l'ouvrage Bulūgh al-Amal (Al-Ṭūkhī, Beyrouth 1991).
 * Charge les données propres au livre depuis `assets/courses/bulugh.json`,
 * réutilise [GeometryEngine] pour toute opération géométrique et [GeomancyData]
 * comme valeur de secours uniquement lorsque le livre ne précise rien.
 */
object GeomancyDataBulugh {

    const val ASSET_PATH: String = "courses/bulugh.json"

    @Volatile
    private var cachedData: BulughBookData? = null

    fun load(context: Context): BulughBookData {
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

    /**
     * Parse pur JVM (testable sans Android Context) du fichier `bulugh.json`.
     */
    fun parseFromJson(rawJson: String): BulughBookData {
        val root = JSONObject(rawJson)
        val meta = root.optJSONObject("bookMeta")

        val elementTables = parseElementTables(root.optJSONArray("elementClassifications"))
        val taskins = parseTaskins(root.optJSONArray("taskins"))
        val letterMappings = parseLetterMappings(root.optJSONArray("letterMappings"))
        val pending = parsePendingVerifications(root.optJSONArray("pendingVerifications"))

        return BulughBookData(
            manuscriptId = root.optString("manuscriptId", "BULUGH"),
            titleFr = root.optString("titleFr", "Bulugh al-Amal"),
            titleAr = meta?.optString("titleAr", "بلوغ الأمل في علم الرمل").orEmpty(),
            author = meta?.optString("author", "‘Abd al-Fattāḥ al-Sayyid al-Ṭūkhī").orEmpty(),
            edition = meta?.optString("edition", "Al-Maktaba al-Thaqāfiyya — Beyrouth, 1411 H / 1991").orEmpty(),
            totalPages = root.optInt("totalPages", 98),
            elementTables = elementTables,
            taskins = taskins,
            letterMappings = letterMappings,
            pendingVerifications = pending
        )
    }

    /**
     * Résout la nature élémentaire d'une figure pour Bulūgh al-Amal en respectant strictement la priorité :
     * 1. Classification explicitement attestée dans Bulūgh al-Amal (ex. Bāb 5 PDF p. 10 / imp. p. 9).
     * 2. Classification universelle de secours [GeomancyData.universalFallbackElements].
     * 3. Donnée inconnue si aucune correspondance n'existe.
     */
    fun resolveElement(
        figureId: Int,
        bookData: BulughBookData,
        tableId: String? = null
    ): ElementClassification {
        val table = if (tableId != null) {
            bookData.elementTables.firstOrNull { it.id == tableId }
        } else {
            bookData.defaultElementTable
        }
        val explicit = table?.byFigureId?.get(figureId)
        return GeomancyData.resolveElement(figureId, explicit)
    }

    /**
     * Retourne la figure universelle adaptée à la classification élémentaire de Bulūgh.
     * Si Bulūgh précise explicitement l'élément, celui-ci remplace la valeur héritée.
     */
    fun resolveFigure(
        figureId: Int,
        bookData: BulughBookData,
        tableId: String? = null
    ): GeomanticFigure {
        val base = GeometryEngine.figureById(figureId)
        val classification = resolveElement(figureId, bookData, tableId)
        return if (classification.element != null) {
            base.copy(element = classification.element)
        } else {
            base
        }
    }

    /**
     * Délégation directe au moteur géométrique universel (aucune duplication de code).
     */
    fun buildShieldFromMothers(
        m1: GeomanticFigure,
        m2: GeomanticFigure,
        m3: GeomanticFigure,
        m4: GeomanticFigure
    ): List<GeomanticFigure> = GeometryEngine.buildShieldFromMothers(m1, m2, m3, m4)

    private fun parseElementTables(array: JSONArray?): List<BulughElementTable> {
        if (array == null) return emptyList()
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val groupsObj = obj.optJSONObject("groups") ?: continue
                val groups = buildMap<GeomanticElement, List<Int>> {
                    val keys = groupsObj.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val elem = GeomanticElement.fromKeyOrNull(key) ?: continue
                        put(elem, groupsObj.getJSONArray(key).toIntList())
                    }
                }
                add(
                    BulughElementTable(
                        id = obj.getString("id"),
                        chapterFr = obj.optString("chapterFr", ""),
                        pdfPage = obj.optInt("pdfPage", 0),
                        printedPage = obj.optString("printedPage", ""),
                        verificationStatus = parseStatus(obj.optString("verificationStatus")),
                        groups = groups,
                        note = obj.optString("note", "")
                    )
                )
            }
        }
    }

    private fun parseTaskins(array: JSONArray?): List<BookTaskinSpec> {
        if (array == null) return emptyList()
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val figureIds = obj.optJSONArray("figureIds")?.toIntList().orEmpty()
                val printedIds = obj.optJSONArray("printedFigureIds")?.toIntList() ?: figureIds
                add(
                    BookTaskinSpec(
                        id = obj.getString("id"),
                        nameAr = obj.optString("nameAr", ""),
                        nameFr = obj.optString("nameFr", ""),
                        figureIds = figureIds,
                        printedFigureIds = printedIds,
                        constructionRule = obj.optString("constructionRule", ""),
                        usageRule = obj.optString("usageRule", ""),
                        pdfPages = obj.optJSONArray("pdfPages")?.toIntList().orEmpty(),
                        printedPages = obj.optJSONArray("printedPages")?.toStringList().orEmpty(),
                        verificationStatus = parseStatus(obj.optString("verificationStatus")),
                        notes = obj.optString("notes", "")
                    )
                )
            }
        }
    }

    private fun parseLetterMappings(array: JSONArray?): List<BulughLetterMapping> {
        if (array == null) return emptyList()
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val entriesArr = obj.optJSONArray("entries") ?: JSONArray()
                val entries = buildList(entriesArr.length()) {
                    for (j in 0 until entriesArr.length()) {
                        val e = entriesArr.getJSONObject(j)
                        add(
                            BulughLetterEntry(
                                figureId = e.getInt("figureId"),
                                lettersAr = e.optString("lettersAr", "")
                            )
                        )
                    }
                }
                add(
                    BulughLetterMapping(
                        id = obj.getString("id"),
                        labelFr = obj.optString("labelFr", ""),
                        sourceRef = obj.optString("sourceRef", ""),
                        verificationStatus = parseStatus(obj.optString("verificationStatus")),
                        entries = entries
                    )
                )
            }
        }
    }

    private fun parsePendingVerifications(array: JSONArray?): List<PendingVerification> {
        if (array == null) return emptyList()
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    PendingVerification(
                        id = obj.getString("id"),
                        description = obj.optString("description", ""),
                        pdfPages = obj.optJSONArray("pdfPages")?.toIntList().orEmpty(),
                        printedPages = obj.optJSONArray("printedPages")?.toStringList().orEmpty()
                    )
                )
            }
        }
    }

    private fun parseStatus(raw: String): VerificationStatus = when (raw.trim().uppercase()) {
        "VERIFIED" -> VerificationStatus.VERIFIED
        "PROVISIONAL" -> VerificationStatus.PROVISIONAL
        "PRINTING_ANOMALY" -> VerificationStatus.PRINTING_ANOMALY
        else -> VerificationStatus.UNVERIFIED
    }

    private fun JSONArray.toIntList(): List<Int> = List(length()) { getInt(it) }
    private fun JSONArray.toStringList(): List<String> = List(length()) { optString(it, "") }
}
