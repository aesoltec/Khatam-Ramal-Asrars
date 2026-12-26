package com.aesoltec.khatamraml.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.aesoltec.khatamraml.geomancy.GeomancyEngine
import com.aesoltec.khatamraml.geomancy.GeomanticFigure
import com.aesoltec.khatamraml.geomancy.WestAfricanFigureNames
import com.aesoltec.khatamraml.khatam.KhatamSquareResult
import java.io.File
import java.io.FileOutputStream

/**
 * Generates high-resolution illustrated PNG and printable PDF exports for:
 * - Full 16-house geomantic casts arranged in canonical **8 / 4 / 2 / 2** layout
 * - Perfect Khatam / Wafq magic squares (3x3 through 7x7)
 */
object ShieldVisualExporter {

    private fun exportDir(context: Context): File =
        File(context.cacheDir, "exports").apply { mkdirs() }

    private fun drawFigureGlyph(canvas: Canvas, fig: GeomanticFigure, cx: Float, topY: Float, dotR: Float, paint: Paint) {
        val stepY = dotR * 2.9f
        val spreadX = dotR * 1.9f
        fig.rows.forEachIndexed { rIdx, isTwo ->
            val y = topY + rIdx * stepY
            if (isTwo) {
                canvas.drawCircle(cx - spreadX, y, dotR, paint)
                canvas.drawCircle(cx + spreadX, y, dotR, paint)
            } else {
                canvas.drawCircle(cx, y, dotR, paint)
            }
        }
    }

    /**
     * Renders a crisp 1200×1400 illustrated PNG of a cast in **8/4/2/2** order.
     */
    fun renderShieldBitmap(
        titleFr: String,
        subtitleFr: String,
        houses: List<GeomanticFigure>,
        footerLines: List<String> = emptyList()
    ): Bitmap {
        val w = 1200
        val h = 1480
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#FAF6EE"))

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B08D57")
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        c.drawRoundRect(RectF(28f, 28f, w - 28f, h - 28f), 28f, 28f, borderPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D3B32")
            textSize = 40f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5C4A33")
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D3B32")
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#4E4337")
            textSize = 15f
            textAlign = Paint.Align.CENTER
        }
        val cardFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D4C2A3")
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }

        c.drawText(titleFr.take(54), w / 2f, 96f, titlePaint)
        c.drawText(subtitleFr.take(80), w / 2f, 136f, subPaint)

        // Draw canonical 8 / 4 / 2 / 2 rows right-to-left (M1 on far right)
        val rowsSpec = listOf(
            (7 downTo 0).toList() to "Mères & Filles (M8 ← M1)",
            (11 downTo 8).toList() to "Nièces (M12 ← M9)",
            listOf(13, 12) to "Témoins (M14 • M13)",
            listOf(15, 14) to "Conclave (M16) & Juge (M15)"
        )
        var yTop = 190f
        val rowHeight = 225f
        rowsSpec.forEach { (indices, rowCaption) ->
            c.drawText(rowCaption, w / 2f, yTop - 12f, smallPaint)
            val cols = indices.size
            val usableW = w - 120f
            val gap = 14f
            val cellW = (usableW - gap * (cols - 1)) / cols
            indices.forEachIndexed { colPos, houseIdx ->
                val fig = houses.getOrNull(houseIdx) ?: GeomancyEngine.allFigures.first()
                val left = 60f + colPos * (cellW + gap)
                val rect = RectF(left, yTop, left + cellW, yTop + rowHeight - 40f)
                c.drawRoundRect(rect, 16f, 16f, cardFill)
                c.drawRoundRect(rect, 16f, 16f, cardStroke)
                val cx = rect.centerX()
                c.drawText("M${houseIdx + 1}", cx, rect.top + 26f, labelPaint)
                dotPaint.color = (fig.element.colorHex or 0xFF000000L).toInt()
                drawFigureGlyph(c, fig, cx, rect.top + 52f, 7f, dotPaint)
                val waName = WestAfricanFigureNames.nameForId(fig.id)
                c.drawText(waName.take(12), cx, rect.bottom - 30f, labelPaint)
                c.drawText(fig.binaryCode, cx, rect.bottom - 10f, smallPaint)
            }
            yTop += rowHeight
        }

        // Footer summary lines
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2E2A25")
            textSize = 21f
            textAlign = Paint.Align.LEFT
        }
        var fy = yTop + 40f
        footerLines.take(8).forEach { line ->
            c.drawText(line.take(96), 72f, fy, footerPaint)
            fy += 34f
        }
        c.drawText("Khatam & Raml Asrars — Disposition canonique 8 / 4 / 2 / 2", w / 2f, h - 54f, subPaint)
        return bmp
    }

    /**
     * Renders a printable PNG of a Khatam / Wafq magic square (3x3 through 7x7).
     */
    fun renderKhatamBitmap(square: KhatamSquareResult): Bitmap {
        val w = 1080
        val h = 1320
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#FAF6EE"))

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#B08D57")
            style = Paint.Style.STROKE
            strokeWidth = 6f
        }
        c.drawRoundRect(RectF(28f, 28f, w - 28f, h - 28f), 28f, 28f, borderPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D3B32")
            textSize = 38f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5C4A33")
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        c.drawText(square.titleFr.take(46), w / 2f, 100f, titlePaint)
        c.drawText("${square.divineNameAr} (${square.divineNameTranslit}) • Constante : ${square.magicConstant}", w / 2f, 145f, subPaint)

        val n = square.gridSize.coerceAtLeast(3)
        val gridPx = 760f
        val left = (w - gridPx) / 2f
        val top = 210f
        val cellPx = gridPx / n
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D3B32")
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1D3B32")
            textSize = (cellPx * 0.34f).coerceIn(22f, 54f)
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        c.drawRect(left, top, left + gridPx, top + gridPx, linePaint)
        for (i in 1 until n) {
            c.drawLine(left + i * cellPx, top, left + i * cellPx, top + gridPx, linePaint)
            c.drawLine(left, top + i * cellPx, left + gridPx, top + i * cellPx, linePaint)
        }
        for (r in 0 until n) {
            for (col in 0 until n) {
                val valStr = square.valueAt(r, col).toString()
                val cx = left + col * cellPx + cellPx / 2f
                val cy = top + r * cellPx + cellPx / 2f - (numPaint.descent() + numPaint.ascent()) / 2f
                c.drawText(valStr, cx, cy, numPaint)
            }
        }

        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2E2A25")
            textSize = 22f
            textAlign = Paint.Align.CENTER
        }
        c.drawText(square.sacredVerseAr.take(64), w / 2f, top + gridPx + 70f, titlePaint.apply { textSize = 30f })
        c.drawText("« ${square.sacredVerseFr.take(72)} »", w / 2f, top + gridPx + 112f, bodyPaint)
        c.drawText("Jour : ${square.recommendedDay} • Zikr : ${square.recommendedZikrCount}×", w / 2f, top + gridPx + 162f, subPaint)
        c.drawText("Encens : ${square.incenseNote.take(70)}", w / 2f, top + gridPx + 202f, bodyPaint)
        c.drawText("Khatam & Raml Asrars", w / 2f, h - 56f, subPaint)
        return bmp
    }

    fun sharePng(context: Context, bitmap: Bitmap, filenamePrefix: String, chooserTitle: String) {
        val file = File(exportDir(context), "${filenamePrefix}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        shareFile(context, file, "image/png", chooserTitle)
    }

    fun sharePdf(context: Context, bitmap: Bitmap, filenamePrefix: String, chooserTitle: String) {
        val pdf = PdfDocument()
        val info = PdfDocument.PageInfo.Builder(bitmap.width, bitmap.height, 1).create()
        val page = pdf.startPage(info)
        page.canvas.drawBitmap(bitmap, 0f, 0f, null)
        pdf.finishPage(page)
        val file = File(exportDir(context), "${filenamePrefix}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { out -> pdf.writeTo(out) }
        pdf.close()
        shareFile(context, file, "application/pdf", chooserTitle)
    }

    private fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
