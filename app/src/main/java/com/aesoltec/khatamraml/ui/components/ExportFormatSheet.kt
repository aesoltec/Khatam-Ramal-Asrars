package com.aesoltec.khatamraml.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aesoltec.khatamraml.export.ExportFormat
import com.aesoltec.khatamraml.export.ExportPayload
import com.aesoltec.khatamraml.export.GeomancyExportManager
import com.aesoltec.khatamraml.geomancy.LocalAlQawlBookData
import com.aesoltec.khatamraml.geomancy.LocalBulughBookData
import com.aesoltec.khatamraml.geomancy.LocalNotationModel
import com.aesoltec.khatamraml.ui.theme.SahelCrimson
import com.aesoltec.khatamraml.ui.theme.SahelSandOchre
import kotlinx.coroutines.launch

@Stable
class GeomancyExportController internal constructor(
    private val onRequest: (ExportPayload) -> Unit
) {
    fun requestExport(payload: ExportPayload) {
        onRequest(payload)
    }
}

@Composable
fun rememberGeomancyExporter(
    snackbarHostState: SnackbarHostState
): GeomancyExportController {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val model = LocalNotationModel.current
    val alQawlData = LocalAlQawlBookData.current
    val bulughData = LocalBulughBookData.current

    var dialogPayload by remember { mutableStateOf<ExportPayload?>(null) }
    var activeExportRequest by remember { mutableStateOf<Pair<ExportPayload, ExportFormat>?>(null) }

    fun handlePickedUri(uri: Uri?, request: Pair<ExportPayload, ExportFormat>?) {
        activeExportRequest = null
        if (uri == null || request == null) return
        val (payload, format) = request
        coroutineScope.launch {
            val result = GeomancyExportManager.writePayloadToUri(
                context = context,
                uri = uri,
                payload = payload,
                format = format,
                model = model,
                alQawlData = alQawlData,
                bulughData = bulughData
            )
            val msg = if (result.isSuccess) {
                if (format == ExportFormat.PDF) {
                    "Document PDF enregistré avec succès"
                } else {
                    "Fichier texte (.txt) enregistré avec succès"
                }
            } else {
                "Échec de l’export : ${result.exceptionOrNull()?.localizedMessage ?: "erreur inconnue"}"
            }
            snackbarHostState.showSnackbar(msg)
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ExportFormat.PDF.mimeType)
    ) { uri ->
        handlePickedUri(uri, activeExportRequest)
    }

    val txtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(ExportFormat.TEXT.mimeType)
    ) { uri ->
        handlePickedUri(uri, activeExportRequest)
    }

    val controller = remember {
        GeomancyExportController(onRequest = { payload ->
            dialogPayload = payload
        })
    }

    dialogPayload?.let { payload ->
        ExportFormatDialog(
            payload = payload,
            onDismiss = { dialogPayload = null },
            onSelectFormat = { format ->
                dialogPayload = null
                activeExportRequest = payload to format
                val suggestedName = GeomancyExportManager.defaultExportFileName(payload, format)
                when (format) {
                    ExportFormat.PDF -> pdfLauncher.launch(suggestedName)
                    ExportFormat.TEXT -> txtLauncher.launch(suggestedName)
                }
            }
        )
    }

    return controller
}

@Composable
fun ExportFormatDialog(
    payload: ExportPayload,
    onDismiss: () -> Unit,
    onSelectFormat: (ExportFormat) -> Unit
) {
    val subtitleText = when (payload) {
        is ExportPayload.SingleReading ->
            "Tirage « ${payload.reading.titleFr.ifBlank { "Ilm al-Raml" }} »"
        is ExportPayload.ReadingHistory ->
            "Historique complet (${payload.readings.size} consultation${if (payload.readings.size > 1) "s" else ""})"
        is ExportPayload.DamirReport ->
            "Rapport du Ḍamīr : ${payload.titleFr}"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("export_format_dialog"),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Exporter les données",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExportFormatOptionCard(
                    format = ExportFormat.PDF,
                    icon = Icons.Default.PictureAsPdf,
                    tag = "export_format_pdf_btn",
                    onClick = { onSelectFormat(ExportFormat.PDF) }
                )
                ExportFormatOptionCard(
                    format = ExportFormat.TEXT,
                    icon = Icons.Default.Description,
                    tag = "export_format_txt_btn",
                    onClick = { onSelectFormat(ExportFormat.TEXT) }
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("export_format_cancel_btn")
            ) {
                Text("Annuler")
            }
        }
    )
}

@Composable
private fun ExportFormatOptionCard(
    format: ExportFormat,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, SahelSandOchre.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = SahelCrimson,
                modifier = Modifier.size(24.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = format.labelFr,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = format.descriptionFr,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
