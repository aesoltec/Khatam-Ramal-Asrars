package com.aesoltec.khatamraml.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aesoltec.khatamraml.data.db.TasbihLogEntity
import com.aesoltec.khatamraml.khatam.PlanetaryCityPreset
import com.aesoltec.khatamraml.khatam.PlanetaryHoursCalculator

/**
 * Live astronomical Planetary Hours indicator card using curated cities (no GPS permission required).
 */
@Composable
fun PlanetaryHoursCard(
    modifier: Modifier = Modifier
) {
    var selectedCity by remember { mutableStateOf(PlanetaryHoursCalculator.cityPresets.first()) }
    var showCityMenu by remember { mutableStateOf(false) }
    var showAllHours by remember { mutableStateOf(false) }
    val schedule = remember(selectedCity) { PlanetaryHoursCalculator.compute(selectedCity) }
    val cur = schedule.currentHour

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("planetary_hours_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (cur.isDayHour) Icons.Default.WbSunny else Icons.Default.NightsStay,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Heure planétaire actuelle",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${cur.planetFr} (${cur.planetAr}) • ${if (cur.isDayHour) "Jour" else "Nuit"} ${cur.hourIndex}/12 (${cur.startFormatted}–${cur.endFormatted})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Box {
                    TextButton(
                        onClick = { showCityMenu = true },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text(selectedCity.name, fontWeight = FontWeight.SemiBold)
                    }
                    DropdownMenu(
                        expanded = showCityMenu,
                        onDismissRequest = { showCityMenu = false }
                    ) {
                        PlanetaryHoursCalculator.cityPresets.forEach { city ->
                            DropdownMenuItem(
                                text = { Text("${city.name} (${city.region})") },
                                onClick = {
                                    selectedCity = city
                                    showCityMenu = false
                                }
                            )
                        }
                    }
                }
            }

            Text(
                text = "Maître du jour : ${schedule.dayRulerFr} • Lever ${PlanetaryHoursCalculator.formatMinutes(schedule.sunriseMinutes)} • Coucher ${PlanetaryHoursCalculator.formatMinutes(schedule.sunsetMinutes)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "Fawātiḥ résonnant : ${cur.fawatihDaySpec.fawatihLetter} • ${cur.fawatihDaySpec.divineNameFr} (${cur.fawatihDaySpec.divineNameAr})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )

            TextButton(
                onClick = { showAllHours = !showAllHours },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(if (showAllHours) "Masquer les 24 heures" else "Voir les 24 heures du jour")
            }

            if (showAllHours) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    schedule.hours.forEach { h ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (h.isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(
                                if (h.isCurrent) 1.5.dp else 1.dp,
                                if (h.isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    "${if (h.isDayHour) "J" else "N"}${h.hourIndex}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(h.planetFr, style = MaterialTheme.typography.labelMedium)
                                Text(
                                    h.startFormatted,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Persistent 7-day Tasbīḥ / Zikr tracker with soft haptic feedback and completion streak.
 */
@Composable
fun PersistentTasbihTrackerCard(
    todayLog: TasbihLogEntity?,
    recentLogs: List<TasbihLogEntity>,
    dayLabelFr: String,
    verseLabel: String,
    nameLabel: String,
    secretLabel: String,
    onIncrement: (slot: String, delta: Int) -> Unit,
    onResetToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val vCount = todayLog?.verseCount ?: 0
    val nCount = todayLog?.nameCount ?: 0
    val sCount = todayLog?.secretCount ?: 0
    val activeDays = recentLogs.count { it.totalCount > 0 }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("persistent_tasbih_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tasbīḥ persistant — $dayLabelFr",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Total aujourd'hui : ${vCount + nCount + sCount} • Régularité 7j : ${activeDays.coerceAtMost(7)}/7 jours",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onResetToday) {
                    Icon(Icons.Default.Refresh, contentDescription = "Réinitialiser le compteur du jour")
                }
            }

            // 7-day dots bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                val padded = recentLogs.take(7).reversed()
                val blanks = (7 - padded.size).coerceAtLeast(0)
                repeat(blanks) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    )
                }
                padded.forEach { log ->
                    val completed = log.totalCount >= 100
                    val partial = log.totalCount > 0
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    completed -> MaterialTheme.colorScheme.primary
                                    partial -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }
                            )
                    )
                }
            }

            TasbihRow(label = verseLabel, count = vCount, target = 100) { delta ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onIncrement("VERSE", delta)
            }
            TasbihRow(label = nameLabel, count = nCount, target = 100) { delta ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onIncrement("NAME", delta)
            }
            TasbihRow(label = secretLabel, count = sCount, target = 100) { delta ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onIncrement("SECRET", delta)
            }
        }
    }
}

@Composable
private fun TasbihRow(
    label: String,
    count: Int,
    target: Int,
    onAdd: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$count / $target",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (count >= target) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LinearProgressIndicator(
                progress = { (count.toFloat() / target.toFloat()).coerceIn(0f, 1f) },
                modifier = Modifier
                    .weight(1f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
            FilledTonalButton(
                onClick = { onAdd(1) },
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Text("1")
            }
            FilledTonalButton(
                onClick = { onAdd(10) },
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text("+10")
            }
        }
    }
}
