package com.aesoltec.khatamraml.data

import android.content.Context
import com.aesoltec.khatamraml.geomancy.GeomancyEngine
import com.aesoltec.khatamraml.geomancy.NotationModel
import com.aesoltec.khatamraml.geomancy.WestAfricanFigureNames
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.FileNotFoundException
import java.text.Normalizer
import kotlin.math.ln

/**
 * Clickable citation pointing directly to a page inside a manuscript JSON.
 */
data class KnowledgeCitation(
    val manuscriptId: ManuscriptId,
    val documentTitle: String,
    val printedPage: String,
    val pdfPage: Int,
    val frenchTitle: String
) {
    val shortBadge: String
        get() = buildString {
            append(manuscriptId.shortLabel.substringBefore(" ("))
            append(" · ")
            if (printedPage.isNotBlank() && printedPage != pdfPage.toString()) {
                append("p. $printedPage (PDF $pdfPage)")
            } else {
                append("p. $pdfPage")
            }
        }
}

/**
 * Retrieved manuscript excerpt returned by [CourseKnowledgeIndex].
 */
data class KnowledgeExcerpt(
    val citation: KnowledgeCitation,
    val snippet: String,
    val score: Double
)

/**
 * Live readiness summary of the embedded on-device manuscript corpus.
 */
data class CorpusIndexStats(
    val manuscriptCount: Int = 0,
    val pageCount: Int = 0,
    val chunkCount: Int = 0,
    val isLoaded: Boolean = false
)

/**
 * Raw manuscript document input used by both asset loading and pure JVM unit tests.
 */
data class RawCourseDocument(
    val manuscriptId: ManuscriptId,
    val titleFr: String,
    val pages: List<CoursePageEntry>
)

private data class IndexedChunk(
    val citation: KnowledgeCitation,
    val rawText: String,
    val titleNormalized: String,
    val bodyNormalized: String,
    val termFreq: Map<String, Int>,
    val docLength: Int
)

/**
 * Embedded offline RAG & retrieval index built directly from the 10 translated
 * JSON manuscripts bundled under `app/src/main/assets/courses/`.
 *
 * Uses accent-insensitive French/Arabic tokenization, West African / classical /
 * binary geomantic alias expansion, and weighted BM25 scoring to retrieve exact,
 * cited passages in milliseconds with zero network connectivity.
 */
class CourseKnowledgeIndex {

    @Volatile
    private var chunks: List<IndexedChunk> = emptyList()

    @Volatile
    private var idfMap: Map<String, Double> = emptyMap()

    @Volatile
    private var avgDocLength: Double = 1.0

    @Volatile
    var stats: CorpusIndexStats = CorpusIndexStats()
        private set

    private val loadLock = Any()

    /**
     * Loads and indexes all available manuscript JSONs from Android assets.
     * Safe to call multiple times; subsequent calls return immediately.
     */
    suspend fun ensureLoaded(context: Context): CorpusIndexStats = withContext(Dispatchers.IO) {
        if (stats.isLoaded) return@withContext stats
        val appContext = context.applicationContext
        val docs = mutableListOf<RawCourseDocument>()
        for (entry in INDEXABLE_MANUSCRIPTS) {
            val loaded = readAssetDocument(appContext, entry.first, entry.second)
            if (loaded != null && loaded.pages.isNotEmpty()) {
                docs.add(loaded)
            }
        }
        synchronized(loadLock) {
            if (!stats.isLoaded) {
                buildIndexLocked(docs)
            }
        }
        stats
    }

    /**
     * Builds the index directly from in-memory documents (useful for unit tests).
     */
    fun loadDocuments(documents: List<RawCourseDocument>): CorpusIndexStats {
        synchronized(loadLock) {
            buildIndexLocked(documents)
        }
        return stats
    }

    private fun readAssetDocument(
        context: Context,
        manuscriptId: ManuscriptId,
        assetPath: String
    ): RawCourseDocument? {
        val raw = try {
            context.assets.open(assetPath).bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (_: FileNotFoundException) {
            return null
        } catch (_: Exception) {
            return null
        }
        return try {
            val root = JSONObject(raw)
            val titleFr = root.optString("titleFr", manuscriptId.titleFr)
            val arr = root.getJSONArray("pages")
            val pages = ArrayList<CoursePageEntry>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val translation = obj.optString("translation", "").trim()
                if (translation.isBlank()) continue
                pages.add(
                    CoursePageEntry(
                        pdfPage = obj.optInt("pdfPage", i + 1),
                        printedPage = obj.optString("printedPage", ""),
                        arabicTitle = obj.optString("arabicTitle", ""),
                        frenchTitle = obj.optString("frenchTitle", ""),
                        translation = translation
                    )
                )
            }
            RawCourseDocument(manuscriptId = manuscriptId, titleFr = titleFr, pages = pages)
        } catch (_: Exception) {
            null
        }
    }

    private fun buildIndexLocked(documents: List<RawCourseDocument>) {
        val builtChunks = ArrayList<IndexedChunk>(documents.sumOf { it.pages.size * 2 })
        val dfCounter = HashMap<String, Int>(8192)
        var totalPages = 0
        var totalLength = 0L

        for (doc in documents) {
            totalPages += doc.pages.size
            for (page in doc.pages) {
                val citation = KnowledgeCitation(
                    manuscriptId = doc.manuscriptId,
                    documentTitle = doc.titleFr,
                    printedPage = page.printedPage,
                    pdfPage = page.pdfPage,
                    frenchTitle = page.frenchTitle.ifBlank { doc.titleFr }
                )
                val segments = splitIntoChunks(page.translation)
                val titleNorm = normalizeText("${page.frenchTitle} ${page.arabicTitle} ${doc.titleFr}")
                val titleTokens = tokenize(titleNorm)
                for (segment in segments) {
                    val bodyNorm = normalizeText(segment)
                    val tokens = tokenize(bodyNorm)
                    if (tokens.isEmpty()) continue
                    val tf = HashMap<String, Int>(tokens.size)
                    for (t in tokens) {
                        tf[t] = (tf[t] ?: 0) + 1
                    }
                    // Give title words extra weight in the term frequency table
                    for (t in titleTokens) {
                        tf[t] = (tf[t] ?: 0) + 2
                    }
                    for (uniqueTerm in tf.keys) {
                        dfCounter[uniqueTerm] = (dfCounter[uniqueTerm] ?: 0) + 1
                    }
                    totalLength += tokens.size
                    builtChunks.add(
                        IndexedChunk(
                            citation = citation,
                            rawText = segment,
                            titleNormalized = titleNorm,
                            bodyNormalized = bodyNorm,
                            termFreq = tf,
                            docLength = tokens.size
                        )
                    )
                }
            }
        }

        val n = builtChunks.size.coerceAtLeast(1)
        val computedIdf = HashMap<String, Double>(dfCounter.size)
        for ((term, df) in dfCounter) {
            computedIdf[term] = ln(1.0 + (n - df + 0.5) / (df + 0.5))
        }

        chunks = builtChunks
        idfMap = computedIdf
        avgDocLength = (totalLength.toDouble() / n).coerceAtLeast(1.0)
        stats = CorpusIndexStats(
            manuscriptCount = documents.size,
            pageCount = totalPages,
            chunkCount = builtChunks.size,
            isLoaded = true
        )
    }

    /**
     * Searches the indexed corpus and returns up to [topK] highest-scoring passages,
     * deduplicated per `(manuscriptId, pdfPage)` so diverse manuscripts are represented.
     */
    fun search(
        query: String,
        topK: Int = 5,
        preferredManuscripts: Set<ManuscriptId> = emptySet(),
        notationModel: NotationModel = NotationModel.SAHEL
    ): List<KnowledgeExcerpt> {
        val currentChunks = chunks
        if (currentChunks.isEmpty() || query.isBlank()) return emptyList()

        val expanded = expandQueryTerms(query)
        if (expanded.isEmpty()) return emptyList()

        val k1 = 1.5
        val b = 0.75
        val avgDl = avgDocLength
        val idf = idfMap

        val scored = ArrayList<Pair<IndexedChunk, Double>>(64)
        for (chunk in currentChunks) {
            var score = 0.0
            var matchedTerms = 0
            for ((term, weight) in expanded) {
                val freq = chunk.termFreq[term] ?: continue
                matchedTerms++
                val termIdf = idf[term] ?: 0.5
                val denom = freq + k1 * (1.0 - b + b * (chunk.docLength / avgDl))
                val bm25 = termIdf * ((freq * (k1 + 1.0)) / denom)
                score += bm25 * weight
                if (term in chunk.titleNormalized) {
                    score += 0.65 * weight
                }
            }
            if (matchedTerms == 0) continue

            // Reward breadth of matched query concepts
            score *= (1.0 + (matchedTerms - 1).coerceAtMost(5) * 0.14)

            if (chunk.citation.manuscriptId in preferredManuscripts) {
                score *= 1.25
            }

            scored.add(chunk to score)
        }

        if (scored.isEmpty()) return emptyList()
        scored.sortByDescending { it.second }

        val picked = ArrayList<KnowledgeExcerpt>(topK)
        val seenPages = HashSet<Pair<ManuscriptId, Int>>()
        val perBookCount = HashMap<ManuscriptId, Int>()

        for ((chunk, score) in scored) {
            val pageKey = chunk.citation.manuscriptId to chunk.citation.pdfPage
            if (pageKey in seenPages) continue
            val bookCount = perBookCount[chunk.citation.manuscriptId] ?: 0
            if (bookCount >= 2 && topK >= 4) continue

            seenPages.add(pageKey)
            perBookCount[chunk.citation.manuscriptId] = bookCount + 1

            val excerptText = buildSnippet(chunk.rawText, expanded.keys, notationModel)
            picked.add(
                KnowledgeExcerpt(
                    citation = chunk.citation,
                    snippet = excerptText,
                    score = score
                )
            )
            if (picked.size >= topK) break
        }
        return picked
    }

    /**
     * Formats retrieved excerpts into a compact prompt grounding block for Gemini RAG.
     */
    fun formatForGeminiPrompt(excerpts: List<KnowledgeExcerpt>): String {
        if (excerpts.isEmpty()) return ""
        return buildString {
            appendLine("[EXTRAITS AUTHENTIQUES DES MANUSCRITS DE LA BIBLIOTHÈQUE]")
            excerpts.forEachIndexed { idx, ex ->
                appendLine(
                    "${idx + 1}) Source : ${ex.citation.documentTitle} — " +
                        "${if (ex.citation.printedPage.isNotBlank()) "p. ${ex.citation.printedPage} imp. / " else ""}PDF p. ${ex.citation.pdfPage} " +
                        "(${ex.citation.frenchTitle})"
                )
                appendLine("   Extrait : ${ex.snippet}")
            }
            appendLine("Cite explicitement les titres et pages de ces manuscrits lorsque tu t'appuies sur eux.")
        }.trim()
    }

    private fun buildSnippet(
        rawText: String,
        terms: Set<String>,
        notationModel: NotationModel,
        maxChars: Int = 340
    ): String {
        val cleaned = rawText
            .replace(Regex("""\[(?:fig:\d+|taskin:[^\]]+|takht:[^\]]+)\]"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
        val localized = WestAfricanFigureNames.localizeCourseText(cleaned, notationModel)
        if (localized.length <= maxChars) return localized

        val norm = normalizeText(localized)
        var bestPos = 0
        for (term in terms) {
            if (term.length < 3) continue
            val idx = norm.indexOf(term)
            if (idx >= 0) {
                bestPos = (idx - 65).coerceAtLeast(0)
                break
            }
        }
        val endPos = (bestPos + maxChars).coerceAtMost(localized.length)
        val slice = localized.substring(bestPos, endPos).trim()
        val prefix = if (bestPos > 0) "…" else ""
        val suffix = if (endPos < localized.length) "…" else ""
        return "$prefix$slice$suffix"
    }

    companion object {
        val shared: CourseKnowledgeIndex by lazy { CourseKnowledgeIndex() }

        private val INDEXABLE_MANUSCRIPTS: List<Pair<ManuscriptId, String>> = listOf(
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

        private val STOP_WORDS = setOf(
            "le", "la", "les", "de", "du", "des", "un", "une", "et", "ou", "en", "dans",
            "par", "pour", "sur", "avec", "sans", "sous", "entre", "vers", "chez", "est",
            "sont", "etre", "avoir", "que", "qui", "quoi", "dont", "ou", "ce", "cet",
            "cette", "ces", "mon", "ton", "son", "ma", "ta", "sa", "mes", "tes", "ses",
            "notre", "votre", "leur", "nous", "vous", "ils", "elles", "il", "elle", "on",
            "plus", "moins", "tres", "bien", "mal", "tout", "tous", "toute", "toutes",
            "comme", "mais", "donc", "car", "ni", "ne", "pas", "aux", "au", "se", "si",
            "lui", "eux", "moi", "toi", "comment", "pourquoi", "quand", "quel", "quelle",
            "quels", "quelles", "peux", "pouvez", "explique", "expliquer", "parle", "dis",
            "fait", "faire", "donne", "donner", "savoir", "veut", "veux", "peut", "faut"
        )

        private val FIGURE_SEARCH_ALIASES: Map<Int, List<String>> = mapOf(
            1 to listOf("jawdala", "joudala", "djoudala", "kawsaj", "sedjou", "sediou", "garib", "puella", "2212"),
            2 to listOf("ihyan", "ahyan", "lahyan", "adama", "laetitia", "1222"),
            3 to listOf("raya", "farah", "utba", "dakhila", "malidjou", "caput", "draconis", "2111"),
            4 to listOf("bayad", "bayadh", "bayaro", "albus", "2212", "2221"),
            5 to listOf("naqi", "khadd", "tontigui", "amissio", "1211"),
            6 to listOf("utba", "kharija", "ataba", "garib", "ibrahim", "loussine", "cauda", "1112"),
            7 to listOf("humra", "lomara", "rubeus", "2122"),
            8 to listOf("ankis", "inkis", "mankus", "moussa", "tristitia", "2221"),
            9 to listOf("nusra", "nasra", "kharija", "kalalaw", "fortuna", "minor", "1122"),
            10 to listOf("uqla", "okla", "solomana", "carcer", "1221"),
            11 to listOf("ijtima", "idjtima", "ali", "nouh", "conjunctio", "2112"),
            12 to listOf("nusra", "dakhila", "noussira", "ousmane", "fortuna", "major", "2211"),
            13 to listOf("tariq", "tarik", "inzan", "via", "1111"),
            14 to listOf("qabd", "kharij", "mangouchi", "puer", "1212"),
            15 to listOf("jamaa", "djamaa", "massaman", "populus", "2222"),
            16 to listOf("qabd", "dakhil", "alou", "acquisitio", "2121")
        )

        private val DOMAIN_SYNONYMS: List<Set<String>> = listOf(
            setOf("khatam", "khatim", "wafq", "awfaq", "sceau", "salomon", "souleyman", "carre", "magique", "buduh"),
            setOf("fawatih", "fatiha", "ummul", "sourate", "zikr", "dhikr", "wird", "tasbih"),
            setOf("damir", "cache", "cachee", "pensee", "secret", "intention", "khabia"),
            setOf("taskin", "cercle", "repos", "zinati", "bazdah", "abdah", "tabia", "jawdala"),
            setOf("duel", "match", "equipe", "ghalib", "maghlub", "khusuma", "proces", "litige", "dispute", "vainqueur"),
            setOf("voyage", "depart", "route", "absent", "safar", "chemin"),
            setOf("mariage", "epouse", "union", "nikah", "femme", "alliance"),
            setOf("maladie", "sante", "guerison", "malade", "marad", "remede"),
            setOf("commerce", "rizq", "argent", "fortune", "gain", "richesse", "tijara"),
            setOf("vol", "voleur", "sariq", "perdu", "objet", "restitution"),
            setOf("abjad", "huruf", "lettre", "lettres", "nombre", "calcul", "bazdah"),
            setOf("temoin", "temoins", "juge", "conclave", "aqiba", "mizan", "shahid"),
            setOf("element", "feu", "air", "eau", "terre", "nature", "tabia", "balance"),
            setOf("encens", "fumigation", "luban", "oud", "lavage", "talisman", "bague")
        )

        internal fun normalizeText(input: String): String {
            val nfd = Normalizer.normalize(input, Normalizer.Form.NFD)
            val sb = StringBuilder(nfd.length)
            for (ch in nfd) {
                val type = Character.getType(ch)
                if (type == Character.NON_SPACING_MARK.toInt()) continue
                when (ch) {
                    '‘', '’', '`', 'ʿ', 'ʾ' -> sb.append('\'')
                    '–', '—', '•', '·', '«', '»', '(', ')', '[', ']', '{', '}', ',', ';', ':', '.', '!', '?', '/', '\\', '"', '*', '#' -> sb.append(' ')
                    else -> sb.append(ch.lowercaseChar())
                }
            }
            return sb.toString()
        }

        internal fun tokenize(normalized: String): List<String> {
            if (normalized.isBlank()) return emptyList()
            val out = ArrayList<String>()
            var start = -1
            for (i in normalized.indices) {
                val ch = normalized[i]
                val isTokenChar = ch.isLetterOrDigit() || ch == '_'
                if (isTokenChar && start < 0) {
                    start = i
                } else if (!isTokenChar && start >= 0) {
                    val tok = normalized.substring(start, i)
                    if ((tok.length >= 2 && tok !in STOP_WORDS) || tok.matches(Regex("""m\d{1,2}"""))) {
                        out.add(tok)
                    }
                    start = -1
                }
            }
            if (start >= 0) {
                val tok = normalized.substring(start)
                if ((tok.length >= 2 && tok !in STOP_WORDS) || tok.matches(Regex("""m\d{1,2}"""))) {
                    out.add(tok)
                }
            }
            return out
        }

        internal fun expandQueryTerms(query: String): Map<String, Double> {
            val norm = normalizeText(query)
            val baseTokens = tokenize(norm)
            val weights = HashMap<String, Double>(baseTokens.size * 3)

            for (tok in baseTokens) {
                weights[tok] = maxOf(weights[tok] ?: 0.0, 1.0)
            }

            // Expand binary figure codes & West African / Arabic names via GeomancyData
            for (fig in GeomancyEngine.allFigures) {
                val aliases = buildSet {
                    add(fig.binaryCode)
                    addAll(tokenize(normalizeText(fig.canonicalName)))
                    addAll(tokenize(normalizeText(fig.tradName)))
                    addAll(tokenize(normalizeText(fig.nameFr)))
                    addAll(tokenize(normalizeText(fig.nameAr)))
                    fig.aliases.forEach { addAll(tokenize(normalizeText(it))) }
                    FIGURE_SEARCH_ALIASES[fig.id]?.forEach { add(it) }
                }
                val hit = baseTokens.any { it in aliases } || norm.contains(fig.binaryCode)
                if (hit) {
                    for (alias in aliases) {
                        if (alias.length >= 3 || alias.all { it.isDigit() }) {
                            weights[alias] = maxOf(weights[alias] ?: 0.0, 0.85)
                        }
                    }
                }
            }

            // Expand domain concept synonyms
            for (group in DOMAIN_SYNONYMS) {
                if (baseTokens.any { it in group }) {
                    for (syn in group) {
                        weights[syn] = maxOf(weights[syn] ?: 0.0, 0.55)
                    }
                }
            }
            return weights
        }

        private fun splitIntoChunks(text: String, maxChunkChars: Int = 900): List<String> {
            val paragraphs = text.split(Regex("""\n{2,}"""))
                .map { it.trim() }
                .filter { it.length >= 25 }
            if (paragraphs.isEmpty()) return listOf(text.trim()).filter { it.isNotEmpty() }

            val chunks = ArrayList<String>()
            val current = StringBuilder()
            for (p in paragraphs) {
                if (current.isNotEmpty() && current.length + p.length + 2 > maxChunkChars) {
                    chunks.add(current.toString().trim())
                    current.clear()
                }
                if (p.length > maxChunkChars) {
                    if (current.isNotEmpty()) {
                        chunks.add(current.toString().trim())
                        current.clear()
                    }
                    var offset = 0
                    while (offset < p.length) {
                        val end = (offset + maxChunkChars).coerceAtMost(p.length)
                        chunks.add(p.substring(offset, end).trim())
                        offset += (maxChunkChars - 120).coerceAtLeast(300)
                    }
                } else {
                    if (current.isNotEmpty()) current.append("\n\n")
                    current.append(p)
                }
            }
            if (current.isNotEmpty()) chunks.add(current.toString().trim())
            return chunks
        }
    }
}
