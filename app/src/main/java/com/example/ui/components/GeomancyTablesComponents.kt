package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.geomancy.*

@Composable
fun TaskinsTabContent(
    notationMode: Int,
    onLoadTaskinIntoShield: (TaskinDefinition) -> Unit
) {
    var selectedTaskinId by remember { mutableStateOf(GeomancyEngine.allTaskins.first().id) }
    val selectedTaskin = remember(selectedTaskinId) {
        GeomancyEngine.allTaskins.firstOrNull { it.id == selectedTaskinId } ?: GeomancyEngine.allTaskins.first()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(GeomancyEngine.allTaskins) { taskin ->
                    val isSel = taskin.id == selectedTaskin.id
                    FilterChip(
                        selected = isSel,
                        onClick = { selectedTaskinId = taskin.id },
                        label = {
                            Text(
                                text = taskin.nameFr.substringBefore(" ("),
                                maxLines = 1,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("taskin_chip_${taskin.id}")
                    )
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = selectedTaskin.nameAr,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = selectedTaskin.nameFr,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = selectedTaskin.sourceRef,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = selectedTaskin.ruleSummaryFr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = { onLoadTaskinIntoShield(selectedTaskin) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("load_taskin_shield_btn"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Charger ce Taskīn dans le Bouclier")
                    }
                }
            }
        }

        // Authentic RTL 16-slot grid: Row 1 (8..1), Row 2 (16..9) — 4 chunks of 4 for readable phone cards
        val rtlOrder = listOf(
            listOf(8, 7, 6, 5),
            listOf(4, 3, 2, 1),
            listOf(16, 15, 14, 13),
            listOf(12, 11, 10, 9)
        )

        item {
            Text(
                text = "Tableau des 16 Maisons (sens Droite → Gauche des manuscrits)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }

        items(rtlOrder) { houseNums ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                houseNums.forEach { houseNum ->
                    val figId = selectedTaskin.figureIds[houseNum - 1]
                    val fig = GeomancyEngine.figureById(figId)
                    val houseMeta = GeomancyEngine.housesMeta[houseNum - 1]
                    val elemColor = Color(fig.element.colorHex)
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = elemColor.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, elemColor.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = "M$houseNum",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = elemColor
                            )
                            Text(
                                text = houseMeta.tierLabelFr,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            GeomanticFigureGlyph(
                                rows = fig.rows,
                                notationMode = notationMode,
                                dotRadiusDp = 2.6.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                            )
                            Text(
                                text = fig.nameAr,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = fig.tradName,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NisabAndAbjadTabContent(
    activeShield: GeomanticShieldTheme,
    notationMode: Int
) {
    var selectedFigureId by remember { mutableIntStateOf(activeShield.houses.firstOrNull()?.id ?: 2) }
    val selectedFig = remember(selectedFigureId) { GeomancyEngine.figureById(selectedFigureId) }

    var letterAIdx by remember { mutableIntStateOf(0) } // Alif = 1
    var letterBIdx by remember { mutableIntStateOf(12) } // Mim = 40

    val nazar = remember(selectedFig) { GeomancyEngine.nazar(selectedFig) }
    val nutq = remember(selectedFig) { GeomancyEngine.nutq(selectedFig) }
    val ittisal = remember(selectedFig) { GeomancyEngine.ittisal(selectedFig) }
    val infisal = remember(selectedFig) { GeomancyEngine.infisal(selectedFig) }
    val shahid = remember(selectedFig) { GeomancyEngine.shahid(selectedFig) }
    val opposite = remember(selectedFig) { GeomancyEngine.oppositeFigure(selectedFig) }
    val shieldM13 = activeShield.houses.getOrElse(12) { selectedFig }
    val shieldM15 = activeShield.houses.getOrElse(14) { selectedFig }
    val secret = remember(selectedFig, shieldM15) { GeomancyEngine.combineFigures(selectedFig, shieldM15) }

    val nisabColumns = remember(selectedFig, activeShield) {
        listOf(
            Triple("طالب (Demandeur)", "Figure X", selectedFig),
            Triple("مطلوب (Opposé)", "Inversion ~X", opposite),
            Triple("نظر (Regard)", "X + الأحيان", nazar),
            Triple("نطق (Parole)", "X + حمرة", nutq),
            Triple("إتصال (Union)", "X + البياض", ittisal),
            Triple("إنفصال (Séparation)", "X + انكيس", infisal),
            Triple("شاهد (Témoin)", "X + قبض خارج", shahid),
            Triple("دليل (Guide M13)", "Du Takht actif", shieldM13),
            Triple("سر (Secret)", "X + Juge M15", secret),
            Triple("مستولي (Dominant)", "Juge M15 actif", shieldM15)
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        // Section 1: Nisab 10-column matrix row (Bulugh p. 93 / Al-Falk p. 40)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Table des Rapports — جدول النسب الكبرى (Bulugh p. 93)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Choisis une figure de départ (طالب) pour calculer instantanément ses 10 colonnes de rapport selon Bulugh al-Amal (p. 93) et Al-Falk (p. 40) :",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(GeomancyEngine.allFigures) { fig ->
                            val isSel = fig.id == selectedFig.id
                            FilterChip(
                                selected = isSel,
                                onClick = { selectedFigureId = fig.id },
                                label = {
                                    Text(
                                        text = "${fig.id}. ${fig.nameFr}",
                                        maxLines = 1,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }

                    // 2-column grid of the 10 Nisab columns
                    nisabColumns.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { (colTitle, formula, resultFig) ->
                                val colColor = Color(resultFig.element.colorHex)
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    color = colColor.copy(alpha = 0.08f),
                                    border = BorderStroke(1.dp, colColor.copy(alpha = 0.35f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        GeomanticFigureGlyph(
                                            rows = resultFig.rows,
                                            notationMode = notationMode,
                                            dotRadiusDp = 2.4.dp,
                                            modifier = Modifier.size(28.dp, 36.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = colTitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = colColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${resultFig.nameAr} (${resultFig.tradName})",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = formula,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 2: Abjad 28 Letters & Numerical Reduction Calculator
        item {
            val lA = GeomancyEngine.abjadLetters[letterAIdx]
            val lB = GeomancyEngine.abjadLetters[letterBIdx]
            val sum = lA.value + lB.value
            val mod16 = ((sum - 1) % 16) + 1
            val hurufTaskin = GeomancyEngine.allTaskins.first { it.id == "huruf" }
            val resultFig = GeomancyEngine.figureById(hurufTaskin.figureIds[mod16 - 1])

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.Calculate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Calculateur Abjad & Taskīn al-Ḥurūf (28 Lettres)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "Additionne deux lettres de l'Abjad (1–1000), puis réduis par 16 pour extraire la figure correspondante :",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text("Lettre 1 :", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(GeomancyEngine.abjadLetters.indices.toList()) { idx ->
                            val l = GeomancyEngine.abjadLetters[idx]
                            FilterChip(
                                selected = idx == letterAIdx,
                                onClick = { letterAIdx = idx },
                                label = { Text("${l.letter} (${l.value})", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }

                    Text("Lettre 2 :", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        items(GeomancyEngine.abjadLetters.indices.toList()) { idx ->
                            val l = GeomancyEngine.abjadLetters[idx]
                            FilterChip(
                                selected = idx == letterBIdx,
                                onClick = { letterBIdx = idx },
                                label = { Text("${l.letter} (${l.value})", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            GeomanticFigureGlyph(
                                rows = resultFig.rows,
                                notationMode = notationMode,
                                dotRadiusDp = 3.2.dp,
                                modifier = Modifier.size(40.dp, 46.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${lA.letter} (${lA.value}) + ${lB.letter} (${lB.value}) = $sum → Rang $mod16 / 16",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${resultFig.nameAr} — ${resultFig.nameFr} (${resultFig.tradName})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                    Text(
                        text = "Correspondance complète des 28 lettres (Bulugh p. 49) :",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )

                    GeomancyEngine.abjadLetters.chunked(4).forEach { rowLetters ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowLetters.forEach { ab ->
                                val f = GeomancyEngine.figureById(ab.figureId)
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "${ab.letter} • ${ab.value}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = f.nameFr,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 3: Bazdah Triangular Numbers (Bulugh p. 50 / Al-Falk p. 50)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Nombres Triangulaires de Durée (Bazdaḥ 1–136)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Série de Bulugh al-Amal (p. 50) pour l'estimation des délais (jours, mois ou années selon l'élément et la maison) :",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    GeomancyEngine.allFigures.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            pair.forEach { fig ->
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(fig.element.colorHex).copy(alpha = 0.08f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${fig.id}. ${fig.nameAr}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = fig.nameFr,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = "${fig.bazdahValue}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(fig.element.colorHex)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FigurePlateDetailDialog(
    figure: GeomanticFigure,
    notationMode: Int,
    onDismiss: () -> Unit
) {
    val elemColor = Color(figure.element.colorHex)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "${figure.id}. ${figure.nameAr} — ${figure.nameFr}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = elemColor
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = elemColor.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, elemColor.copy(alpha = 0.4f))
                    ) {
                        GeomanticFigureGlyph(
                            rows = figure.rows,
                            notationMode = notationMode,
                            dotRadiusDp = 4.dp,
                            modifier = Modifier
                                .size(64.dp, 68.dp)
                                .padding(8.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Nom traditionnel : ${figure.tradName}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text("Lettres : ${figure.lettersAr} • Bazdaḥ : ${figure.bazdahValue}", style = MaterialTheme.typography.bodySmall)
                        Text("Points : ${figure.dotCount} (${figure.binaryCode})", style = MaterialTheme.typography.bodySmall)
                    }
                }
                HorizontalDivider()
                Text("Élément : ${figure.element.labelFr} (${figure.element.labelAr})", style = MaterialTheme.typography.bodySmall)
                Text("Planète : ${figure.planetFr} (${figure.planetAr})", style = MaterialTheme.typography.bodySmall)
                Text("Signe zodiacal : ${figure.zodiacFr} (${figure.zodiacAr})", style = MaterialTheme.typography.bodySmall)
                Text("Qualité : ${figure.quality.labelFr} (${figure.quality.labelAr})", style = MaterialTheme.typography.bodySmall)
                Text("Mouvement : ${figure.movement.labelFr} (${figure.movement.labelAr})", style = MaterialTheme.typography.bodySmall)
                Text("Genre : ${if (figure.isMasculine) "Masculin (ذكر)" else "Féminin (أنثى)"}", style = MaterialTheme.typography.bodySmall)
                Text("Membre du corps : ${figure.bodyPartFr} (${figure.bodyPartAr})", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text("Fermer")
            }
        }
    )
}
