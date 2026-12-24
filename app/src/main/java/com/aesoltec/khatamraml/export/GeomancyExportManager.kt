package com.aesoltec.khatamraml.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.aesoltec.khatamraml.data.LocalRamlStore
import com.aesoltec.khatamraml.data.SavedRamlReading
import com.aesoltec.khatamraml.geomancy.DamirConsultationReport
import com.aesoltec.khatamraml.geomancy.GeomancyEngine
import com.aesoltec.khatamraml.geomancy.GeomanticFigure
import com.aesoltec.khatamraml.geomancy.NotationModel
import com.aesoltec.khatamraml.geomancy.NotationModelResolver
import com.aesoltec.khatamraml.geomancy.books.al_qawl.AlQawlBookData
import com.aesoltec.khatamraml.geomancy.books.bulugh.BulughBookData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class ExportFormat(
    val mimeType: String,
    val extension: String,
    val labelFr: String,
    val descriptionFr: String
) {
    PDF(
        mimeType = "application/pdf",
        extension = "pdf",
        labelFr = "Document PDF (.pdf)",
        descriptionFr = "Mise en page A4 avec bouclier des 16 figures et sections structurées"
    ),
    TEXT(
        mimeType = "text/plain",
        extension = "txt",
        labelFr = "Fichier Texte (.txt)",
        descriptionFr = "Texte brut UTF-8 lisible partout, facile à archiver ou partager"
    )
}

sealed class ExportPayload {
    data class SingleReading(val reading: SavedRamlReading) : ExportPayload()
    data class ReadingHistory(val readings: List<SavedRamlReading>) : ExportPayload()
    data class DamirReport(
        val titleFr: String,
        val subtitleFr: String = "",
        val report: DamirConsultationReport
    ) : ExportPayload()
}

object GeomancyExportManager {

    private const val PAGE_WIDTH_PT = 595
    private const val PAGE_HEIGHT_PT = 842
    private const val MARGIN_X = 36f
    private const val MARGIN_TOP = 36f
    private const val MARGIN_BOTTOM = 42f
    private const val CONTENT_WIDTH = PAGE_WIDTH_PT - (MARGIN_X * 2f)

    private const val COLOR_CRIMSON = 0xFF7E1528.toInt()
    private const val COLOR_GOLD = 0xFFD4AF37.toInt()
    private const val COLOR_OCHRE = 0xFFA67C52.toInt()
    private const val COLOR_DARK_TEXT = 0xFF1F1A17.toInt()
    private const val COLOR_MUTED_TEXT = 0xFF5D534D.toInt()
    private const val COLOR_CREAM_BG = 0xFFFBF7F1.toInt()
    private const val COLOR_LIGHT_CARD = 0xFFF4EDE2.toInt()
    private const val COLOR_BORDER = 0xFFD9CBB8.toInt()

    fun defaultExportFileName(
        payload: ExportPayload,
        format: ExportFormat,
        timestampMs: Long = System.currentTimeMillis()
    ): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date(timestampMs))
        val prefix = when (payload) {
            is ExportPayload.SingleReading -> "khatam-raml-tirage"
            is ExportPayload.ReadingHistory -> "khatam-raml-historique"
            is ExportPayload.DamirReport -> "khatam-raml-damir"
        }
        return "$prefix-$stamp.${format.extension}"
    }

    suspend fun writePayloadToUri(
        context: Context,
        uri: Uri,
        payload: ExportPayload,
        format: ExportFormat,
        model: NotationModel = NotationModel.SAHEL,
        alQawlData: AlQawlBookData? = null,
        bulughData: BulughBookData? = null,
        exportedAtMs: Long = System.currentTimeMillis()
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val stream = context.contentResolver.openOutputStream(uri)
                ?: throw IllegalStateException("Impossible d'ouvrir le fichier de destination.")
            stream.use { out ->
                writePayloadToStream(
                    output = out,
                    payload = payload,
                    format = format,
                    model = model,
                    alQawlData = alQawlData,
                    bulughData = bulughData,
                    exportedAtMs = exportedAtMs
                )
            }
        }
    }

    fun writePayloadToStream(
        output: OutputStream,
        payload: ExportPayload,
        format: ExportFormat,
        model: NotationModel = NotationModel.SAHEL,
        alQawlData: AlQawlBookData? = null,
        bulughData: BulughBookData? = null,
        exportedAtMs: Long = System.currentTimeMillis()
    ) {
        when (format) {
            ExportFormat.TEXT -> {
                val text = when (payload) {
                    is ExportPayload.SingleReading ->
                        formatReadingAsText(payload.reading, model, alQawlData, bulughData)
                    is ExportPayload.ReadingHistory ->
                        formatHistoryAsText(payload.readings, model, alQawlData, bulughData, exportedAtMs)
                    is ExportPayload.DamirReport ->
                        formatDamirReportAsText(
                            titleFr = payload.titleFr,
                            subtitleFr = payload.subtitleFr,
                            report = payload.report,
                            model = model,
                            alQawlData = alQawlData,
                            bulughData = bulughData,
                            exportedAtMs = exportedAtMs
                        )
                }
                output.write(text.toByteArray(Charsets.UTF_8))
                output.flush()
            }

            ExportFormat.PDF -> {
                when (payload) {
                    is ExportPayload.SingleReading ->
                        writeReadingPdfToStream(output, payload.reading, model, alQawlData, bulughData)
                    is ExportPayload.ReadingHistory ->
                        writeHistoryPdfToStream(output, payload.readings, model, alQawlData, bulughData, exportedAtMs)
                    is ExportPayload.DamirReport ->
                        writeDamirReportPdfToStream(
                            output = output,
                            titleFr = payload.titleFr,
                            subtitleFr = payload.subtitleFr,
                            report = payload.report,
                            model = model,
                            alQawlData = alQawlData,
                            bulughData = bulughData,
                            exportedAtMs = exportedAtMs
                        )
                }
            }
        }
    }

    fun formatReadingAsText(
        reading: SavedRamlReading,
        model: NotationModel = NotationModel.SAHEL,
        alQawlData: AlQawlBookData? = null,
        bulughData: BulughBookData? = null
    ): String = buildString {
        val title = reading.titleFr.ifBlank { "Tirage Ilm al-Raml" }
        val houses = reading.houseIds.map { GeomancyEngine.figureById(it) }

        appendLine("============================================================")
        appendLine("KHATAM & RAML — CONSULTATION GÉOMANTIQUE")
        appendLine("============================================================")
        appendLine("Titre     : $title${if (reading.titleAr.isNotBlank()) " (${reading.titleAr})" else ""}")
        appendLine("Date      : ${LocalRamlStore.formatTimestampFr(reading.timestampMs)}")
        appendLine("Référent  : ${model.labelFr} (${model.labelAr})")
        if (reading.question.isNotBlank()) {
            appendLine("Question  : ${reading.question}")
        }
        if (reading.overriddenIndices.isNotEmpty()) {
            appendLine("Mode Étude: Maisons modifiées = ${reading.overriddenIndices.sorted().joinToString(", ") { "M${it + 1}" }}")
        }
        appendLine()

        if (houses.size >= 16) {
            appendLine("--- LES 16 MAISONS DU BOUCLIER (TAKHT) ---")
            appendTierLines(this, "Mères (M1–M4)", 0..3, houses, model, alQawlData, bulughData)
            appendTierLines(this, "Filles (M5–M8)", 4..7, houses, model, alQawlData, bulughData)
            appendTierLines(this, "Nièces (M9–M12)", 8..11, houses, model, alQawlData, bulughData)
            appendTierLines(this, "Témoins, Juge & Conclave (M13–M16)", 12..15, houses, model, alQawlData, bulughData)
        }

        if (reading.interpretationText.isNotBlank()) {
            appendLine()
            appendLine("--- INTERPRÉTATION ---")
            appendLine(reading.interpretationText.trim())
        }
    }.trim()

    fun formatHistoryAsText(
        readings: List<SavedRamlReading>,
        model: NotationModel = NotationModel.SAHEL,
        alQawlData: AlQawlBookData? = null,
        bulughData: BulughBookData? = null,
        exportedAtMs: Long = System.currentTimeMillis()
    ): String = buildString {
        appendLine("============================================================")
        appendLine("KHATAM & RAML — HISTORIQUE DES CONSULTATIONS")
        appendLine("============================================================")
        appendLine("Exporté le : ${LocalRamlStore.formatTimestampFr(exportedAtMs)}")
        appendLine("Référent   : ${model.labelFr} (${model.labelAr})")
        appendLine("Total      : ${readings.size} tirage(s)")
        appendLine()

        if (readings.isEmpty()) {
            appendLine("Aucun tirage enregistré.")
        } else {
            readings.forEachIndexed { index, reading ->
                appendLine("------------------------------------------------------------")
                appendLine("CONSULTATION #${index + 1}")
                appendLine(formatReadingAsText(reading, model, alQawlData, bulughData))
                appendLine()
            }
        }
    }.trim()

    fun formatDamirReportAsText(
        titleFr: String,
        subtitleFr: String = "",
        report: DamirConsultationReport,
        model: NotationModel = NotationModel.SAHEL,
        alQawlData: AlQawlBookData? = null,
        bulughData: BulughBookData? = null,
        exportedAtMs: Long = System.currentTimeMillis()
    ): String = buildString {
        val houses = report.houses
        appendLine("============================================================")
        appendLine("KHATAM & RAML — RAPPORT D’ANALYSE DU ḌAMĪR (الضمير)")
        appendLine("============================================================")
        appendLine("Thème      : ${titleFr.ifBlank { "Consultation du Ḍamīr" }}")
        if (subtitleFr.isNotBlank()) {
            appendLine("Origine    : $subtitleFr")
        }
        appendLine("Exporté le : ${LocalRamlStore.formatTimestampFr(exportedAtMs)}")
        appendLine("Référent   : ${model.labelFr} (${model.labelAr})")
        appendLine()

        appendLine("--- LES 16 MAISONS DU TAKHT ---")
        appendTierLines(this, "Mères (M1–M4)", 0..3, houses, model, alQawlData, bulughData)
        appendTierLines(this, "Filles (M5–M8)", 4..7, houses, model, alQawlData, bulughData)
        appendTierLines(this, "Nièces (M9–M12)", 8..11, houses, model, alQawlData, bulughData)
        appendTierLines(this, "Témoins, Juge & Conclave (M13–M16)", 12..15, houses, model, alQawlData, bulughData)
        appendLine()

        appendLine("--- CONVERGENCE DES TRADITIONS ---")
        if (report.convergenceRanking.isEmpty()) {
            appendLine("Aucun foyer dominant calculé.")
        } else {
            report.convergenceRanking.forEachIndexed { idx, cand ->
                val resolved = NotationModelResolver.resolveFigure(cand.figure, model, alQawlData, bulughData)
                appendLine(
                    "${idx + 1}. M${cand.houseNumber} (${cand.houseMeta.nameFr} / ${cand.aliKaitinaLabel}) — " +
                        "${resolved.primaryName} [${cand.figure.binaryCode}] · Score ${cand.score} pts"
                )
                cand.reasonsFr.forEach { reason ->
                    appendLine("   • $reason")
                }
            }
        }
        appendLine()

        appendLine("--- 1. TRADITION OUEST-AFRICAINE (SAHEL / KASSIBO) ---")
        val s = report.sahel
        appendLine(s.summaryFr)
        appendLine("Ancre principale : M${s.primaryAnchorHouse} (${GeomancyEngine.housesMeta[s.primaryAnchorHouse - 1].nameFr})")
        if (s.m1EchoHouses.isNotEmpty()) {
            appendLine("Échos de M1 (Ni so) : ${s.m1EchoHouses.joinToString(", ") { "M$it" }}")
        }
        if (s.restMatches.isNotEmpty()) {
            appendLine(
                "Figures au repos (Kassibo p. 13) : " +
                    s.restMatches.joinToString(" ; ") { "M${it.houseNumber} (${it.kassiboSignName})" }
            )
        }
        if (s.repeatedGroups.isNotEmpty()) {
            appendLine(
                "Répétitions : " + s.repeatedGroups.joinToString(" ; ") { grp ->
                    val res = NotationModelResolver.resolveFigure(grp.figure, model, alQawlData, bulughData)
                    "${res.primaryName} (${grp.houses.joinToString(", ") { "M$it" }})"
                }
            )
        }
        appendLine()

        appendLine("--- 2. VOIE DU POINT (SAYR AL-NUQṬA — BULŪGH & ‘AMALĪ) ---")
        val w = report.wayOfPoint
        appendLine(w.summaryFr)
        if (!w.isBlockedAlJamaa) {
            appendLine("Rang actif : ${w.activeElementNameFr ?: "-"}")
            appendLine("Remontée   : ${w.ascentPathHouses.joinToString(" -> ") { "M$it" }}")
            w.landedBaseHouse?.let { h ->
                val figName = w.landedBaseFigure?.let {
                    NotationModelResolver.resolveFigure(it, model, alQawlData, bulughData).primaryName
                } ?: ""
                appendLine("Base M1–M8 : M$h ($figName)")
            }
            if (w.isLandedAtRestInTaskin) {
                appendLine("Repos      : ${w.matchedTaskinNames.joinToString(", ")}")
            } else if (w.combinedFigure != null) {
                val combName = NotationModelResolver.resolveFigure(w.combinedFigure, model, alQawlData, bulughData).primaryName
                appendLine("Combinaison: $combName [${w.combinedFigure.binaryCode}]")
            }
            w.resolvedDamirHouse?.let { h ->
                appendLine("Ḍamīr Voie : M$h (${GeomancyEngine.housesMeta[h - 1].nameFr})")
            }
        }
        appendLine()

        appendLine("--- 3. MÉTHODES ARITHMÉTIQUES & COMBINATOIRES ---")
        val a = report.arithmetic
        appendLine("• Somme M1–M4  : ${a.mothersTotalDots} pts -> M${a.mothersMod12House} (${GeomancyEngine.housesMeta[a.mothersMod12House - 1].nameFr})")
        appendLine("• Somme M1–M15 : ${a.shieldTotalDotsM1To15} pts -> M${a.shieldMod12House} (${GeomancyEngine.housesMeta[a.shieldMod12House - 1].nameFr})")
        appendLine("• M1 + M4      : ${NotationModelResolver.resolveFigure(a.m1PlusM4Figure, model, alQawlData, bulughData).primaryName} (${formatHouseList(a.m1PlusM4HousesInShield)})")
        appendLine("• M1 + M8      : ${NotationModelResolver.resolveFigure(a.m1PlusM8Figure, model, alQawlData, bulughData).primaryName} (${formatHouseList(a.m1PlusM8HousesInShield)})")
        appendLine("• Awtād        : ${NotationModelResolver.resolveFigure(a.awtadFigure, model, alQawlData, bulughData).primaryName} (${formatHouseList(a.awtadHousesInShield)})")
        appendLine(
            "• Tirchī Ḍamīr : ${NotationModelResolver.resolveFigure(a.tirchiAux1, model, alQawlData, bulughData).primaryName} + " +
                "${NotationModelResolver.resolveFigure(a.tirchiAux2, model, alQawlData, bulughData).primaryName} = " +
                "${NotationModelResolver.resolveFigure(a.tirchiFigure, model, alQawlData, bulughData).primaryName} (${formatHouseList(a.tirchiHousesInShield)})"
        )
        if (a.falkJudgeEchoHouse != null && a.falkTargetHouse != null) {
            appendLine("• Al-Falk p.360: Écho M15 en M${a.falkJudgeEchoHouse} (distance ${a.falkCountDistance}) -> M${a.falkTargetHouse}")
        }
    }.trim()

    fun writeReadingPdfToStream(
        output: OutputStream,
        reading: SavedRamlReading,
        model: NotationModel = NotationModel.SAHEL,
        alQawlData: AlQawlBookData? = null,
        bulughData: BulughBookData? = null
    ) {
        val wroteNative = runCatching {
            val doc = PdfDocument()
            try {
                val writer = PaginatedPdfWriter(doc, headerSubtitle = "Consultation géomantique")
                drawReadingBlock(writer, reading, model, alQawlData, bulughData, sectionIndex = null)
                writer.finish()
                doc.writeTo(output)
                output.flush()
            } finally {
                runCatching { doc.close() }
            }
        }.isSuccess
        if (!wroteNative) {
            writeFallbackPdfToStream(output, formatReadingAsText(reading, model, alQawlData, bulughData))
        }
    }

    fun writeHistoryPdfToStream(
        output: OutputStream,
        readings: List<SavedRamlReading>,
        model: NotationModel = NotationModel.SAHEL,
        alQawlData: AlQawlBookData? = null,
        bulughData: BulughBookData? = null,
        exportedAtMs: Long = System.currentTimeMillis()
    ) {
        val wroteNative = runCatching {
            val doc = PdfDocument()
            try {
                val writer = PaginatedPdfWriter(
                    doc = doc,
                    headerSubtitle = "Historique des consultations (${readings.size})"
                )
                writer.drawTitleBanner(
                    title = "Journal des consultations ‘Ilm al-Raml",
                    metaLines = listOf(
                        "Exporté le ${LocalRamlStore.formatTimestampFr(exportedAtMs)}",
                        "Modèle de notation : ${model.labelFr} (${model.labelAr}) • ${readings.size} tirage(s)"
                    )
                )
                if (readings.isEmpty()) {
                    writer.drawParagraph("Aucun tirage enregistré sur cet appareil.")
                } else {
                    readings.forEachIndexed { idx, reading ->
                        if (idx > 0) {
                            writer.drawDivider()
                        }
                        drawReadingBlock(writer, reading, model, alQawlData, bulughData, sectionIndex = idx + 1)
                    }
                }
                writer.finish()
                doc.writeTo(output)
                output.flush()
            } finally {
                runCatching { doc.close() }
            }
        }.isSuccess
        if (!wroteNative) {
            writeFallbackPdfToStream(output, formatHistoryAsText(readings, model, alQawlData, bulughData, exportedAtMs))
        }
    }

    fun writeDamirReportPdfToStream(
        output: OutputStream,
        titleFr: String,
        subtitleFr: String = "",
        report: DamirConsultationReport,
        model: NotationModel = NotationModel.SAHEL,
        alQawlData: AlQawlBookData? = null,
        bulughData: BulughBookData? = null,
        exportedAtMs: Long = System.currentTimeMillis()
    ) {
        val wroteNative = runCatching {
            val doc = PdfDocument()
            try {
                val writer = PaginatedPdfWriter(doc, headerSubtitle = "Rapport d’analyse du Ḍamīr")
                val meta = buildList {
                    if (subtitleFr.isNotBlank()) add(subtitleFr)
                    add("Exporté le ${LocalRamlStore.formatTimestampFr(exportedAtMs)}")
                    add("Modèle de notation : ${model.labelFr} (${model.labelAr})")
                }
                writer.drawTitleBanner(
                    title = titleFr.ifBlank { "Détermination du Ḍamīr (الضمير)" },
                    metaLines = meta
                )

                writer.drawSectionHeader("Bouclier des 16 Maisons (Takht)")
                writer.drawShieldGrid(report.houses, model, alQawlData, bulughData)

                writer.drawSectionHeader("Convergence des traditions")
                if (report.convergenceRanking.isEmpty()) {
                    writer.drawParagraph("Aucun foyer dominant calculé.")
                } else {
                    report.convergenceRanking.take(6).forEachIndexed { idx, cand ->
                        val res = NotationModelResolver.resolveFigure(cand.figure, model, alQawlData, bulughData)
                        writer.drawHighlightLine(
                            "${idx + 1}. M${cand.houseNumber} (${cand.houseMeta.nameFr} / ${cand.aliKaitinaLabel}) — " +
                                "${res.primaryName} [${cand.figure.binaryCode}] · ${cand.score} pts"
                        )
                        cand.reasonsFr.forEach { reason ->
                            writer.drawBullet(reason)
                        }
                    }
                }

                writer.drawSectionHeader("1. Tradition Ouest-Africaine (Sahel / Kassibo)")
                val s = report.sahel
                writer.drawParagraph(s.summaryFr)
                writer.drawBullet("Ancre principale : M${s.primaryAnchorHouse} (${GeomancyEngine.housesMeta[s.primaryAnchorHouse - 1].nameFr})")
                if (s.m1EchoHouses.isNotEmpty()) {
                    writer.drawBullet("Échos de M1 (Ni so) : ${s.m1EchoHouses.joinToString(", ") { "M$it" }}")
                }
                if (s.restMatches.isNotEmpty()) {
                    writer.drawBullet("Figures au repos : ${s.restMatches.joinToString(" ; ") { "M${it.houseNumber} (${it.kassiboSignName})" }}")
                }
                if (s.repeatedGroups.isNotEmpty()) {
                    writer.drawBullet(
                        "Répétitions : " + s.repeatedGroups.joinToString(" ; ") { grp ->
                            val res = NotationModelResolver.resolveFigure(grp.figure, model, alQawlData, bulughData)
                            "${res.primaryName} (${grp.houses.joinToString(", ") { "M$it" }})"
                        }
                    )
                }

                writer.drawSectionHeader("2. Voie du Point (Sayr al-Nuqṭa — Bulūgh & ‘Amalī)")
                val w = report.wayOfPoint
                writer.drawParagraph(w.summaryFr)
                if (!w.isBlockedAlJamaa) {
                    writer.drawBullet("Chemin : ${w.ascentPathHouses.joinToString(" → ") { "M$it" }} (${w.activeElementNameFr ?: "-"})")
                    w.resolvedDamirHouse?.let { h ->
                        writer.drawBullet("Ḍamīr déterminé : M$h (${GeomancyEngine.housesMeta[h - 1].nameFr})")
                    }
                }

                writer.drawSectionHeader("3. Méthodes arithmétiques & combinatoires")
                val a = report.arithmetic
                writer.drawBullet("Somme M1–M4 = ${a.mothersTotalDots} pts → M${a.mothersMod12House} (${GeomancyEngine.housesMeta[a.mothersMod12House - 1].nameFr})")
                writer.drawBullet("Somme M1–M15 = ${a.shieldTotalDotsM1To15} pts → M${a.shieldMod12House} (${GeomancyEngine.housesMeta[a.shieldMod12House - 1].nameFr})")
                writer.drawBullet("M1 + M4 = ${NotationModelResolver.resolveFigure(a.m1PlusM4Figure, model, alQawlData, bulughData).primaryName} (${formatHouseList(a.m1PlusM4HousesInShield)})")
                writer.drawBullet("M1 + M8 = ${NotationModelResolver.resolveFigure(a.m1PlusM8Figure, model, alQawlData, bulughData).primaryName} (${formatHouseList(a.m1PlusM8HousesInShield)})")
                writer.drawBullet("Awtād (M1+M4+M7+M10) = ${NotationModelResolver.resolveFigure(a.awtadFigure, model, alQawlData, bulughData).primaryName} (${formatHouseList(a.awtadHousesInShield)})")
                writer.drawBullet(
                    "Tirchī Ḍamīr : ${NotationModelResolver.resolveFigure(a.tirchiAux1, model, alQawlData, bulughData).primaryName} + " +
                        "${NotationModelResolver.resolveFigure(a.tirchiAux2, model, alQawlData, bulughData).primaryName} = " +
                        "${NotationModelResolver.resolveFigure(a.tirchiFigure, model, alQawlData, bulughData).primaryName} (${formatHouseList(a.tirchiHousesInShield)})"
                )
                if (a.falkJudgeEchoHouse != null && a.falkTargetHouse != null) {
                    writer.drawBullet("Al-Falk p. 360 : M15 en M${a.falkJudgeEchoHouse} (pas ${a.falkCountDistance}) → M${a.falkTargetHouse}")
                }

                writer.finish()
                doc.writeTo(output)
                output.flush()
            } finally {
                runCatching { doc.close() }
            }
        }.isSuccess
        if (!wroteNative) {
            writeFallbackPdfToStream(
                output,
                formatDamirReportAsText(titleFr, subtitleFr, report, model, alQawlData, bulughData, exportedAtMs)
            )
        }
    }

    private fun writeFallbackPdfToStream(output: OutputStream, rawText: String) {
        val wrappedLines = rawText
            .replace("\r", "")
            .split("\n")
            .flatMap { line ->
                val clean = toPdfSafeLatin(line)
                if (clean.length <= 90) listOf(clean) else clean.chunked(90)
            }
            .ifEmpty { listOf("Khatam & Raml") }

        val linesPerPage = 52
        val pageChunks = wrappedLines.chunked(linesPerPage)

        // Build valid PDF 1.4 objects:
        // 1: Catalog, 2: Pages, 3: Font (Helvetica), then pairs of (Page, ContentStream)
        val objects = mutableListOf<String>()
        val pageObjIds = pageChunks.indices.map { 4 + it * 2 }
        objects += "<< /Type /Catalog /Pages 2 0 R >>"
        objects += "<< /Type /Pages /Kids [${pageObjIds.joinToString(" ") { "$it 0 R" }}] /Count ${pageChunks.size} >>"
        objects += "<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>"

        pageChunks.forEachIndexed { idx, lines ->
            val pageObjId = 4 + idx * 2
            val contentObjId = pageObjId + 1
            objects += "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $PAGE_WIDTH_PT $PAGE_HEIGHT_PT] " +
                "/Resources << /Font << /F1 3 0 R >> >> /Contents $contentObjId 0 R >>"

            val streamBody = buildString {
                appendLine("BT")
                appendLine("/F1 10 Tf")
                appendLine("36 800 Td")
                appendLine("14 TL")
                lines.forEachIndexed { lineIdx, line ->
                    val escaped = line
                        .replace("\\", "\\\\")
                        .replace("(", "\\(")
                        .replace(")", "\\)")
                    if (lineIdx == 0) {
                        appendLine("($escaped) Tj")
                    } else {
                        appendLine("T* ($escaped) Tj")
                    }
                }
                append("ET")
            }
            val streamBytes = streamBody.toByteArray(Charsets.ISO_8859_1)
            objects += "<< /Length ${streamBytes.size} >>\nstream\n$streamBody\nendstream"
        }

        val pdfText = buildString {
            append("%PDF-1.4\n")
            val offsets = mutableListOf<Int>()
            objects.forEachIndexed { idx, body ->
                offsets += length
                append("${idx + 1} 0 obj\n")
                append(body)
                append("\nendobj\n")
            }
            val xrefOffset = length
            append("xref\n0 ${objects.size + 1}\n")
            append("0000000000 65535 f \n")
            offsets.forEach { off ->
                append(String.format(Locale.US, "%010d 00000 n \n", off))
            }
            append("trailer\n<< /Size ${objects.size + 1} /Root 1 0 R >>\n")
            append("startxref\n$xrefOffset\n%%EOF\n")
        }
        output.write(pdfText.toByteArray(Charsets.ISO_8859_1))
        output.flush()
    }

    private fun toPdfSafeLatin(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '—', '–' -> sb.append('-')
                '•' -> sb.append('*')
                '→' -> sb.append("->")
                '«', '»' -> sb.append('"')
                '’', '‘' -> sb.append('\'')
                'Ḍ', 'ḍ' -> sb.append(if (ch == 'Ḍ') 'D' else 'd')
                'Ī', 'ī' -> sb.append(if (ch == 'Ī') 'I' else 'i')
                'Ā', 'ā' -> sb.append(if (ch == 'Ā') 'A' else 'a')
                'Ū', 'ū' -> sb.append(if (ch == 'Ū') 'U' else 'u')
                'Ṣ', 'ṣ' -> sb.append(if (ch == 'Ṣ') 'S' else 's')
                'Ṭ', 'ṭ' -> sb.append(if (ch == 'Ṭ') 'T' else 't')
                'Ḥ', 'ḥ' -> sb.append(if (ch == 'Ḥ') 'H' else 'h')
                in '\u0020'..'\u00FF' -> sb.append(ch)
                else -> Unit
            }
        }
        return sb.toString()
    }

    private fun drawReadingBlock(
        writer: PaginatedPdfWriter,
        reading: SavedRamlReading,
        model: NotationModel,
        alQawlData: AlQawlBookData?,
        bulughData: BulughBookData?,
        sectionIndex: Int?
    ) {
        val houses = reading.houseIds.map { GeomancyEngine.figureById(it) }
        val baseTitle = reading.titleFr.ifBlank { "Tirage Ilm al-Raml" }
        val title = if (sectionIndex != null) "#$sectionIndex — $baseTitle" else baseTitle
        val meta = buildList {
            add("Date : ${LocalRamlStore.formatTimestampFr(reading.timestampMs)}")
            add("Modèle : ${model.labelFr} (${model.labelAr})")
            if (reading.overriddenIndices.isNotEmpty()) {
                add("Mode Étude : ${reading.overriddenIndices.sorted().joinToString(", ") { "M${it + 1}" }}")
            }
        }
        writer.drawTitleBanner(title = title, metaLines = meta)

        if (reading.question.isNotBlank()) {
            writer.drawHighlightLine("Question : « ${reading.question.trim()} »")
        }

        if (houses.size >= 16) {
            writer.drawSectionHeader("Les 16 Maisons du Bouclier")
            writer.drawShieldGrid(houses, model, alQawlData, bulughData)
        }

        if (reading.interpretationText.isNotBlank()) {
            writer.drawSectionHeader("Interprétation")
            reading.interpretationText.trim().split("\n").forEach { rawLine ->
                val line = rawLine.trim()
                if (line.isEmpty()) {
                    writer.addVerticalSpace(6f)
                } else {
                    writer.drawParagraph(line)
                }
            }
        }
    }

    private fun appendTierLines(
        sb: StringBuilder,
        tierTitle: String,
        range: IntRange,
        houses: List<GeomanticFigure>,
        model: NotationModel,
        alQawlData: AlQawlBookData?,
        bulughData: BulughBookData?
    ) {
        sb.appendLine("[$tierTitle]")
        for (idx in range) {
            val fig = houses.getOrNull(idx) ?: continue
            val meta = GeomancyEngine.housesMeta[idx]
            val resolved = NotationModelResolver.resolveFigure(fig, model, alQawlData, bulughData)
            val elemLabel = resolved.element.element?.labelFr ?: fig.element.labelFr
            sb.appendLine(
                "  M${meta.number} (${meta.nameFr}) : ${resolved.primaryName} / ${resolved.secondaryName} " +
                    "[${fig.binaryCode} · $elemLabel · ${fig.dotCount} pts]"
            )
        }
    }

    private fun formatHouseList(houses: List<Int>): String =
        if (houses.isEmpty()) "absente du Takht" else houses.joinToString(", ") { "M$it" }

    private class PaginatedPdfWriter(
        private val doc: PdfDocument,
        private val headerSubtitle: String
    ) {
        private var pageNumber = 0
        private var currentPage: PdfDocument.Page? = null
        private var canvas: Canvas? = null
        private var cursorY = MARGIN_TOP

        private val bgPaint = Paint().apply { color = COLOR_CREAM_BG }
        private val bannerPaint = Paint().apply { color = COLOR_CRIMSON }
        private val goldPaint = Paint().apply {
            color = COLOR_GOLD
            strokeWidth = 1.6f
        }
        private val cardPaint = Paint().apply { color = COLOR_LIGHT_CARD }
        private val borderPaint = Paint().apply {
            color = COLOR_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_CRIMSON }
        private val headerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CRIMSON
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED_TEXT
            textSize = 8.5f
        }
        private val bannerTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val bannerMetaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF7E7CE.toInt()
            textSize = 9.5f
        }
        private val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CRIMSON
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val highlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_DARK_TEXT
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_DARK_TEXT
            textSize = 9.8f
        }
        private val cellTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CRIMSON
            textSize = 8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val cellNamePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_DARK_TEXT
            textSize = 7.6f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val cellSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED_TEXT
            textSize = 6.8f
        }

        init {
            startNewPage()
        }

        private fun startNewPage() {
            currentPage?.let {
                drawFooter()
                doc.finishPage(it)
            }
            pageNumber += 1
            val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH_PT, PAGE_HEIGHT_PT, pageNumber).create()
            val page = doc.startPage(info)
            currentPage = page
            val c = page.canvas
            canvas = c

            c.drawRect(0f, 0f, PAGE_WIDTH_PT.toFloat(), PAGE_HEIGHT_PT.toFloat(), bgPaint)
            c.drawText("KHATAM & RAML — علم الرمل", MARGIN_X, MARGIN_TOP, headerTitlePaint)
            val subWidth = footerPaint.measureText(headerSubtitle)
            c.drawText(headerSubtitle, PAGE_WIDTH_PT - MARGIN_X - subWidth, MARGIN_TOP, footerPaint)
            c.drawLine(MARGIN_X, MARGIN_TOP + 6f, PAGE_WIDTH_PT - MARGIN_X, MARGIN_TOP + 6f, goldPaint)
            cursorY = MARGIN_TOP + 22f
        }

        private fun drawFooter() {
            val c = canvas ?: return
            val y = PAGE_HEIGHT_PT - 18f
            c.drawLine(MARGIN_X, y - 10f, PAGE_WIDTH_PT - MARGIN_X, y - 10f, borderPaint)
            c.drawText("Khatam & Raml • Archive hors-ligne", MARGIN_X, y, footerPaint)
            val label = "Page $pageNumber"
            c.drawText(label, PAGE_WIDTH_PT - MARGIN_X - footerPaint.measureText(label), y, footerPaint)
        }

        private fun ensureSpace(heightNeeded: Float) {
            if (cursorY + heightNeeded > PAGE_HEIGHT_PT - MARGIN_BOTTOM) {
                startNewPage()
            }
        }

        fun addVerticalSpace(pt: Float) {
            cursorY += pt
        }

        fun drawDivider() {
            ensureSpace(16f)
            cursorY += 4f
            canvas?.drawLine(MARGIN_X, cursorY, PAGE_WIDTH_PT - MARGIN_X, cursorY, goldPaint)
            cursorY += 12f
        }

        fun drawTitleBanner(title: String, metaLines: List<String>) {
            val wrappedTitle = wrapText(title, bannerTitlePaint, CONTENT_WIDTH - 20f)
            val wrappedMeta = metaLines.flatMap { wrapText(it, bannerMetaPaint, CONTENT_WIDTH - 20f) }
            val bannerHeight = 18f + (wrappedTitle.size * 17f) + (wrappedMeta.size * 13f) + 6f
            ensureSpace(bannerHeight + 8f)

            val c = canvas ?: return
            val rect = RectF(MARGIN_X, cursorY, PAGE_WIDTH_PT - MARGIN_X, cursorY + bannerHeight)
            c.drawRoundRect(rect, 8f, 8f, bannerPaint)

            var y = cursorY + 20f
            wrappedTitle.forEach { line ->
                c.drawText(line, MARGIN_X + 10f, y, bannerTitlePaint)
                y += 17f
            }
            y += 2f
            wrappedMeta.forEach { line ->
                c.drawText(line, MARGIN_X + 10f, y, bannerMetaPaint)
                y += 13f
            }
            cursorY += bannerHeight + 10f
        }

        fun drawSectionHeader(title: String) {
            ensureSpace(28f)
            cursorY += 4f
            val c = canvas ?: return
            c.drawText(title, MARGIN_X, cursorY + 11f, sectionPaint)
            c.drawLine(MARGIN_X, cursorY + 15f, PAGE_WIDTH_PT - MARGIN_X, cursorY + 15f, borderPaint)
            cursorY += 24f
        }

        fun drawHighlightLine(text: String) {
            val lines = wrapText(text, highlightPaint, CONTENT_WIDTH)
            lines.forEach { line ->
                ensureSpace(15f)
                canvas?.drawText(line, MARGIN_X, cursorY + 10f, highlightPaint)
                cursorY += 14f
            }
            cursorY += 2f
        }

        fun drawParagraph(text: String) {
            val lines = wrapText(text, bodyPaint, CONTENT_WIDTH)
            lines.forEach { line ->
                ensureSpace(14f)
                canvas?.drawText(line, MARGIN_X, cursorY + 10f, bodyPaint)
                cursorY += 13.5f
            }
            cursorY += 2f
        }

        fun drawBullet(text: String) {
            val lines = wrapText("• $text", bodyPaint, CONTENT_WIDTH - 8f)
            lines.forEachIndexed { idx, line ->
                ensureSpace(14f)
                val x = if (idx == 0) MARGIN_X + 4f else MARGIN_X + 12f
                canvas?.drawText(line, x, cursorY + 10f, bodyPaint)
                cursorY += 13.5f
            }
        }

        fun drawShieldGrid(
            houses: List<GeomanticFigure>,
            model: NotationModel,
            alQawlData: AlQawlBookData?,
            bulughData: BulughBookData?
        ) {
            if (houses.size < 16) return
            val cols = 4
            val gap = 6f
            val cellWidth = (CONTENT_WIDTH - gap * (cols - 1)) / cols
            val cellHeight = 56f

            // 4 rows of 4 houses: M1-4, M5-8, M9-12, M13-16
            for (row in 0 until 4) {
                ensureSpace(cellHeight + gap)
                val c = canvas ?: return
                val rowTop = cursorY
                for (col in 0 until cols) {
                    val houseIdx = row * 4 + col
                    val fig = houses[houseIdx]
                    val meta = GeomancyEngine.housesMeta[houseIdx]
                    val res = NotationModelResolver.resolveFigure(fig, model, alQawlData, bulughData)
                    val left = MARGIN_X + col * (cellWidth + gap)
                    val rect = RectF(left, rowTop, left + cellWidth, rowTop + cellHeight)
                    c.drawRoundRect(rect, 6f, 6f, cardPaint)
                    c.drawRoundRect(rect, 6f, 6f, borderPaint)

                    // Draw miniature glyph on the right inside cell
                    drawMiniGlyph(c, fig.rows, left + cellWidth - 22f, rowTop + 10f)

                    c.drawText("M${meta.number}", left + 6f, rowTop + 12f, cellTitlePaint)
                    val nameText = truncateToWidth(res.primaryName, cellNamePaint, cellWidth - 32f)
                    c.drawText(nameText, left + 6f, rowTop + 25f, cellNamePaint)

                    val houseLabel = truncateToWidth(meta.nameFr, cellSubPaint, cellWidth - 32f)
                    c.drawText(houseLabel, left + 6f, rowTop + 36f, cellSubPaint)

                    val elemLabel = res.element.element?.labelFr ?: fig.element.labelFr
                    val codeText = truncateToWidth("${fig.binaryCode} · $elemLabel", cellSubPaint, cellWidth - 12f)
                    c.drawText(codeText, left + 6f, rowTop + 48f, cellSubPaint)
                }
                cursorY += cellHeight + gap
            }
            cursorY += 4f
        }

        private fun drawMiniGlyph(c: Canvas, rows: List<Boolean>, centerX: Float, topY: Float) {
            val rowSpacing = 8f
            val dotRadius = 2.1f
            rows.take(4).forEachIndexed { rIdx, isTwoDots ->
                val y = topY + rIdx * rowSpacing
                if (isTwoDots) {
                    c.drawCircle(centerX - 4.2f, y, dotRadius, dotPaint)
                    c.drawCircle(centerX + 4.2f, y, dotRadius, dotPaint)
                } else {
                    c.drawCircle(centerX, y, dotRadius, dotPaint)
                }
            }
        }

        private fun truncateToWidth(text: String, paint: Paint, maxWidth: Float): String {
            if (paint.measureText(text) <= maxWidth) return text
            val ellipsis = "…"
            val count = paint.breakText(text, true, (maxWidth - paint.measureText(ellipsis)).coerceAtLeast(8f), null)
            return text.take(count.coerceAtLeast(1)) + ellipsis
        }

        private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
            val clean = text.replace("\r", "")
            if (clean.isEmpty()) return listOf("")
            val result = mutableListOf<String>()
            clean.split("\n").forEach { paragraph ->
                if (paragraph.isEmpty()) {
                    result.add("")
                    return@forEach
                }
                var remaining = paragraph
                while (remaining.isNotEmpty()) {
                    val count = paint.breakText(remaining, true, maxWidth, null).coerceAtLeast(1)
                    if (count >= remaining.length) {
                        result.add(remaining)
                        break
                    }
                    val slice = remaining.substring(0, count)
                    val lastSpace = slice.lastIndexOf(' ')
                    val splitAt = if (lastSpace > 0) lastSpace else count
                    result.add(remaining.substring(0, splitAt).trimEnd())
                    remaining = remaining.substring(splitAt).trimStart()
                }
            }
            return result
        }

        fun finish() {
            currentPage?.let {
                drawFooter()
                doc.finishPage(it)
            }
            currentPage = null
            canvas = null
        }
    }
}
