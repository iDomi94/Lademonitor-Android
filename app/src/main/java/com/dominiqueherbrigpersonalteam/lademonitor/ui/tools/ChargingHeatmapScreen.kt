package com.dominiqueherbrigpersonalteam.lademonitor.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.dominiqueherbrigpersonalteam.lademonitor.R
import com.dominiqueherbrigpersonalteam.lademonitor.data.repo.AppRepository
import com.dominiqueherbrigpersonalteam.lademonitor.data.repo.LocalChargingHeatmap
import com.dominiqueherbrigpersonalteam.lademonitor.data.repo.ReviewBasis
import com.dominiqueherbrigpersonalteam.lademonitor.data.settings.AppSettings
import com.dominiqueherbrigpersonalteam.lademonitor.ui.common.SectionCard
import java.time.DayOfWeek
import java.time.ZonedDateTime
import java.time.format.TextStyle
import java.util.Locale

private fun weekdayName(index: Int, style: TextStyle): String =
    DayOfWeek.of(index + 1).getDisplayName(style, Locale.getDefault())

/**
 * "Wann du laedst" - Gegenstueck zu `ChargingHeatmapView.swift`: ein Raster aus Wochentag x
 * Stunde, je Feld die Zahl der Ladebeginne. Rechnet lokal ([LocalChargingHeatmap]) aus denselben
 * Daten wie der Rueckblick, also auch im Local-Only-Modus.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChargingHeatmapScreen(navController: NavController) {
    val serverAddressRequiredMessage = stringResource(R.string.error_server_address_required)
    var basis by remember { mutableStateOf<ReviewBasis?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var lastYearOnly by rememberSaveable { mutableStateOf(true) }
    var chargingType by rememberSaveable { mutableStateOf<String?>(null) }
    var vehicleId by rememberSaveable { mutableStateOf<String?>(null) }
    var vehicleMenu by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!AppSettings.isReadyForDataAccess) { loadError = serverAddressRequiredMessage; return@LaunchedEffect }
        try {
            basis = AppRepository.reviewBasis()
            loadError = null
        } catch (e: Exception) {
            loadError = e.localizedMessage
        }
    }

    val vehicles = basis?.vehicles.orEmpty().let { all -> all.filter { it.isActive } + all.filter { !it.isActive } }
    val selectedVehicleId = vehicleId?.takeIf { id -> vehicles.any { it.id == id } }

    val result = remember(basis, lastYearOnly, chargingType, selectedVehicleId) {
        val b = basis ?: return@remember null
        val since = if (lastYearOnly) ZonedDateTime.now().minusMonths(12).toInstant().toEpochMilli() else null
        LocalChargingHeatmap.compute(b.sessions, selectedVehicleId, chargingType, since)
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.tools_heatmap_title)) },
            navigationIcon = {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                }
            }
        )
    }) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            loadError?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }

            SectionCard {
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf(true to R.string.heatmap_span_year, false to R.string.heatmap_span_all)
                        .forEachIndexed { index, (value, label) ->
                            SegmentedButton(
                                selected = lastYearOnly == value,
                                onClick = { lastYearOnly = value },
                                shape = SegmentedButtonDefaults.itemShape(index, 2)
                            ) { Text(stringResource(label)) }
                        }
                }
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    val options = listOf<Pair<String?, String>>(
                        null to stringResource(R.string.heatmap_type_all), "AC" to "AC", "DC" to "DC"
                    )
                    options.forEachIndexed { index, (value, label) ->
                        SegmentedButton(
                            selected = chargingType == value,
                            onClick = { chargingType = value },
                            shape = SegmentedButtonDefaults.itemShape(index, options.size)
                        ) { Text(label) }
                    }
                }
                if (vehicles.size > 1) {
                    Box(Modifier.padding(top = 8.dp)) {
                        OutlinedButton(onClick = { vehicleMenu = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(vehicles.firstOrNull { it.id == selectedVehicleId }?.name ?: stringResource(R.string.review_all_vehicles))
                        }
                        DropdownMenu(expanded = vehicleMenu, onDismissRequest = { vehicleMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.review_all_vehicles)) },
                                onClick = { vehicleMenu = false; vehicleId = null }
                            )
                            vehicles.forEach { v ->
                                DropdownMenuItem(text = { Text(v.name) }, onClick = { vehicleMenu = false; vehicleId = v.id })
                            }
                        }
                    }
                }
            }

            val r = result
            if (r != null && r.total == 0) {
                Text(stringResource(R.string.heatmap_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else if (r != null) {
                SectionCard {
                    Text(stringResource(R.string.heatmap_header), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.size(12.dp))
                    HeatmapGrid(r)
                    Spacer(Modifier.size(12.dp))
                    Text(
                        stringResource(R.string.heatmap_footer, r.total),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (r.withoutTime > 0) {
                        Text(
                            stringResource(R.string.heatmap_without_time, r.withoutTime),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
                val slots = LocalChargingHeatmap.topSlots(r)
                if (slots.isNotEmpty()) {
                    SectionCard {
                        Text(stringResource(R.string.heatmap_top), style = MaterialTheme.typography.titleMedium)
                        slots.forEach { slot ->
                            Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                                Text(
                                    weekdayName(slot.weekday, TextStyle.FULL) + ", " + hourRange(slot.hour),
                                    Modifier.weight(1f)
                                )
                                Text(
                                    stringResource(R.string.heatmap_times, slot.count),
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

@Composable
private fun hourRange(hour: Int): String = stringResource(R.string.heatmap_hour_range, hour, (hour + 1) % 24)

/**
 * 7 Zeilen (Montag zuerst) x 24 Stunden, eine Farbe in Abstufungen, leere Felder grau - so liest
 * sich "nie" anders als "selten". Fuer TalkBack ist jede Zeile ein Element, das die Stunden mit
 * Ladebeginn vorliest.
 */
@Composable
private fun HeatmapGrid(r: LocalChargingHeatmap.Result) {
    val accent = MaterialTheme.colorScheme.primary
    val empty = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f)
    val maxCount = maxOf(r.maxCount, 1)
    val labelWidth = 28.dp
    val gap = 1.5.dp
    val noneText = stringResource(R.string.heatmap_none)
    val hourTexts = (0 until 24).map { hourRange(it) }

    fun cellColor(count: Int): Color =
        if (count == 0) empty else accent.copy(alpha = 0.25f + 0.75f * count / maxCount)

    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
        for (row in 0 until 7) {
            val description = (0 until 24)
                .filter { r.counts[row][it] > 0 }
                .joinToString(", ") { "${hourTexts[it]}: ${r.counts[row][it]}" }
                .ifEmpty { noneText }
            val rowLabel = weekdayName(row, TextStyle.FULL) + ": " + description
            Row(
                Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = rowLabel },
                horizontalArrangement = Arrangement.spacedBy(gap),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    weekdayName(row, TextStyle.SHORT),
                    Modifier.width(labelWidth),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                for (hour in 0 until 24) {
                    Box(
                        Modifier.weight(1f).aspectRatio(1f)
                            .clip(RoundedCornerShape(2.dp))
                            .background(cellColor(r.counts[row][hour]))
                    )
                }
            }
        }
        // Achse: 0, 6, 12, 18 Uhr an ihrer Spalte.
        Row(
            Modifier.fillMaxWidth().clearAndSetSemantics { },
            horizontalArrangement = Arrangement.spacedBy(gap)
        ) {
            Spacer(Modifier.width(labelWidth))
            for (hour in 0 until 24) {
                Box(Modifier.weight(1f)) {
                    if (hour % 6 == 0) {
                        Text(
                            hour.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        Row(
            Modifier.padding(top = 6.dp).semantics { },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(stringResource(R.string.heatmap_rarely), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                listOf(0.25f, 0.5f, 0.75f, 1f).forEach { alpha ->
                    Box(Modifier.size(12.dp).clip(RoundedCornerShape(2.dp)).background(accent.copy(alpha = alpha)))
                }
            }
            Text(stringResource(R.string.heatmap_often, r.maxCount), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
