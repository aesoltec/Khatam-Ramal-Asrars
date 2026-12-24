package com.aesoltec.khatamraml.data

import android.content.Context
import org.json.JSONObject
import java.io.FileNotFoundException
import java.util.concurrent.ConcurrentHashMap

data class CoursePageEntry(
    val pdfPage: Int,
    val printedPage: String,
    val arabicTitle: String,
    val frenchTitle: String,
    val translation: String
)

data class CoursePageMeta(
    val pdfPage: Int,
    val printedPage: String,
    val arabicTitle: String,
    val frenchTitle: String
)

object CourseAssetRepository {
    private val cache = ConcurrentHashMap<ManuscriptId, Map<Int, CoursePageEntry>>()

    private fun assetPathFor(manuscript: ManuscriptId): String = when (manuscript) {
        ManuscriptId.KHATAM -> "courses/khatam.json"
        ManuscriptId.BULUGH -> "courses/bulugh.json"
        ManuscriptId.MADAAN -> "courses/madaan.json"
        ManuscriptId.KITAB_196 -> "courses/kitab.json"
        ManuscriptId.FALK -> "courses/falk.json"
        ManuscriptId.HEBERT -> "courses/hebert.json"
        ManuscriptId.KASSIBO -> "courses/kassibo.json"
        ManuscriptId.QAWL_JAMI -> "courses/qawl_jami.json"
        ManuscriptId.AIDE_GEOMANCIE -> "courses/aide_geomancie.json"
        ManuscriptId.AMALI_RAML -> "courses/amali_raml.json"
        ManuscriptId.KHULASAT_RAML -> "courses/khulasat_raml.json"
        ManuscriptId.MANBA_USUL -> "courses/manba_usul.json"
    }

    fun getPage(context: Context, manuscript: ManuscriptId, pageNum: Int): CoursePageEntry? {
        val pages = cache.getOrPut(manuscript) {
            loadManuscriptPages(context.applicationContext, manuscript)
        }
        return pages[pageNum]
    }

    fun getAllPagesMeta(context: Context, manuscript: ManuscriptId): Map<Int, CoursePageMeta> {
        val pages = cache.getOrPut(manuscript) {
            loadManuscriptPages(context.applicationContext, manuscript)
        }
        return pages.mapValues { (_, entry) ->
            CoursePageMeta(
                pdfPage = entry.pdfPage,
                printedPage = entry.printedPage,
                arabicTitle = entry.arabicTitle,
                frenchTitle = entry.frenchTitle
            )
        }
    }

    private fun loadManuscriptPages(context: Context, manuscript: ManuscriptId): Map<Int, CoursePageEntry> {
        val path = assetPathFor(manuscript)
        val raw = try {
            context.assets.open(path).bufferedReader(Charsets.UTF_8).use { it.readText() }
        } catch (_: FileNotFoundException) {
            return emptyMap()
        } catch (_: Exception) {
            return emptyMap()
        }

        return try {
            val root = JSONObject(raw)
            val arr = root.getJSONArray("pages")
            buildMap(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val pdfPage = obj.getInt("pdfPage")
                    put(
                        pdfPage,
                        CoursePageEntry(
                            pdfPage = pdfPage,
                            printedPage = obj.optString("printedPage", ""),
                            arabicTitle = obj.optString("arabicTitle", ""),
                            frenchTitle = obj.optString("frenchTitle", ""),
                            translation = obj.optString("translation", "")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }
}
