package com.dominiqueherbrigpersonalteam.lademonitor.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.dominiqueherbrigpersonalteam.lademonitor.R
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.ChargingLocation
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.ChargingSession
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.DataQualityCheck
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.DataQualityFinding
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.DataQualityMergeEntry
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.DataQualityReport
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.DataQualitySessionSummary
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.Provider
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.Vehicle
import com.dominiqueherbrigpersonalteam.lademonitor.data.remote.ApiClient
import com.dominiqueherbrigpersonalteam.lademonitor.data.repo.AppRepository
import com.dominiqueherbrigpersonalteam.lademonitor.data.repo.SyncService
import com.dominiqueherbrigpersonalteam.lademonitor.data.settings.AppMode
import com.dominiqueherbrigpersonalteam.lademonitor.data.settings.AppSettings
import com.dominiqueherbrigpersonalteam.lademonitor.data.settings.ServerCapabilities
import com.dominiqueherbrigpersonalteam.lademonitor.data.settings.ServerFeature
import com.dominiqueherbrigpersonalteam.lademonitor.ui.common.Fmt
import com.dominiqueherbrigpersonalteam.lademonitor.ui.common.FullScreenModal
import com.dominiqueherbrigpersonalteam.lademonitor.ui.common.SectionCard
import com.dominiqueherbrigpersonalteam.lademonitor.ui.sessions.SessionDetailScreen
import com.dominiqueherbrigpersonalteam.lademonitor.ui.theme.Green
import com.dominiqueherbrigpersonalteam.lademonitor.ui.theme.Orange
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.coroutines.launch

private const val COLLAPSED_LIMIT = 5

/** Zeiten kommen als naive Ortszeit "YYYY-MM-DDTHH:MM" (bzw. mit Sekunden). */
private fun dqDate(raw: String?): String {
    if (raw.isNullOrBlank()) return "–"
    return try {
        val local = if (raw.length >= 16 && raw.contains('T')) {
            LocalDateTime.parse(raw.take(16))
        } else {
            LocalDate.parse(raw.take(10)).atStartOfDay()
        }
        Fmt.dateTimeShort(local.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
    } catch (e: Exception) {
        raw
    }
}

private fun dqNum(value: Double?, digits: Int): String =
    if (value == null) "–" else Fmt.n("%.${digits}f", value)

private fun dqKm(value: Double?): String =
    if (value == null) "–" else Fmt.km(Math.round(value).toInt())

private data class OpenSession(
    val session: ChargingSession,
    val vehicles: List<Vehicle>,
    val providers: List<Provider>,
    val locations: List<ChargingLocation>
)

/**
 * Tool "Datenqualität" - Gegenstueck zu `DataQualityView.swift` und der Web-Seite `/data-quality`.
 * Nur im Server-Modus und ab Server 0.59.0: die Pruefungen rechnet allein der Server
 * (`data_quality.py`). Reparaturen gehen direkt an den Server; danach wird synchronisiert, damit
 * ein geloeschter oder wiederhergestellter Vorgang auch lokal ankommt.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataQualityScreen(navController: NavController) {
    val scope = rememberCoroutineScope()
    val isServerMode = AppSettings.appMode.value == AppMode.SERVER
    val locked = isServerMode && !ServerCapabilities.supports(ServerFeature.DATA_QUALITY)
    val unavailableMessage = stringResource(R.string.dq_unavailable)

    var report by remember { mutableStateOf<DataQualityReport?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var working by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(setOf<String>()) }
    var pendingMerge by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingUndo by remember { mutableStateOf<DataQualityMergeEntry?>(null) }
    var pendingDiscard by remember { mutableStateOf<DataQualityFinding?>(null) }
    var openSession by remember { mutableStateOf<OpenSession?>(null) }
    var reloadKey by remember { mutableStateOf(0) }

    LaunchedEffect(reloadKey) {
        if (!isServerMode || locked) { loading = false; return@LaunchedEffect }
        try {
            report = ApiClient.fetchDataQuality()
            error = null
        } catch (e: Exception) {
            error = e.message ?: unavailableMessage
        }
        loading = false
    }

    /** Reparatur ausfuehren, neu laden, synchronisieren. */
    fun repair(action: suspend () -> Unit) {
        scope.launch {
            working = true
            try {
                action()
            } catch (e: Exception) {
                actionError = e.message ?: unavailableMessage
            }
            reloadKey++
            runCatching { SyncService.syncNow() }
            working = false
        }
    }

    /** Wie "Bearbeiten" im Web: oeffnet den Vorgang aus dem lokalen Spiegel. */
    fun open(sessionId: String) {
        scope.launch {
            runCatching {
                val sessions = AppRepository.fetchSessions()
                val session = sessions.firstOrNull { it.id == sessionId } ?: return@runCatching
                openSession = OpenSession(
                    session, AppRepository.fetchVehicles(), AppRepository.fetchProviders(),
                    AppRepository.fetchLocations()
                )
            }
        }
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.tools_data_quality_title)) },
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
            val current = report
            when {
                !isServerMode -> Muted(stringResource(R.string.dq_server_only))
                locked -> Muted(stringResource(R.string.server_feature_requires, ServerFeature.DATA_QUALITY.minimumServerVersion))
                loading && current == null -> Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                error != null && current == null -> Muted(error ?: "")
                current != null -> {
                    SummaryCard(current)
                    current.checks.forEach { check ->
                        CheckCard(
                            check = check,
                            showAll = check.check in expanded,
                            enabled = !working,
                            onShowAll = { expanded = expanded + check.check },
                            onReview = { repair { ApiClient.markDataQualityReviewed(check.check) } },
                            onUnreview = { repair { ApiClient.unmarkDataQualityReviewed(check.check) } },
                            onOpen = { open(it) },
                            onKeep = { keep, drop -> pendingMerge = keep to drop },
                            onDiscard = { pendingDiscard = it }
                        )
                    }
                    if (current.merges.isNotEmpty()) {
                        MergesCard(current.merges, enabled = !working) { pendingUndo = it }
                    }
                }
            }
        }
    }

    pendingMerge?.let { (keep, drop) ->
        ConfirmDialog(
            title = stringResource(R.string.dq_confirm_merge_title),
            text = stringResource(R.string.dq_confirm_merge),
            confirm = stringResource(R.string.dq_merge),
            onDismiss = { pendingMerge = null }
        ) {
            pendingMerge = null
            repair { ApiClient.mergeDuplicateSessions(keep, drop) }
        }
    }
    pendingUndo?.let { merge ->
        ConfirmDialog(
            title = stringResource(R.string.dq_confirm_undo_title),
            text = stringResource(R.string.dq_confirm_undo),
            confirm = stringResource(R.string.dq_undo),
            onDismiss = { pendingUndo = null }
        ) {
            pendingUndo = null
            repair { ApiClient.undoDataQualityMerge(merge.id) }
        }
    }
    pendingDiscard?.let { finding ->
        ConfirmDialog(
            title = stringResource(R.string.dq_confirm_discard_title),
            text = stringResource(R.string.dq_confirm_discard),
            confirm = stringResource(R.string.dq_discard),
            onDismiss = { pendingDiscard = null }
        ) {
            pendingDiscard = null
            val source = finding.source
            val vehicleId = finding.vehicleId
            if (source != null && vehicleId != null) repair { ApiClient.discardOpenSession(source, vehicleId) }
        }
    }
    actionError?.let { message ->
        AlertDialog(
            onDismissRequest = { actionError = null },
            confirmButton = { TextButton(onClick = { actionError = null }) { Text(stringResource(R.string.action_ok)) } },
            text = { Text(message) }
        )
    }
    openSession?.let { o ->
        FullScreenModal(onDismiss = { openSession = null }) {
            SessionDetailScreen(
                session = o.session, vehicles = o.vehicles, providers = o.providers, locations = o.locations,
                onDismiss = { openSession = null },
                onChanged = { openSession = null; reloadKey++ }
            )
        }
    }
}

@Composable
private fun Muted(text: String) {
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun ConfirmDialog(title: String, text: String, confirm: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } }
    )
}

@Composable
private fun Badge(text: String, color: androidx.compose.ui.graphics.Color) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .background(color.copy(alpha = 0.2f), RoundedCornerShape(50))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

@Composable
private fun SummaryCard(report: DataQualityReport) {
    SectionCard {
        if (report.importantCount == 0 && report.infoCount == 0) {
            Text(stringResource(R.string.dq_summary_clean), color = Green, fontWeight = FontWeight.SemiBold)
        } else {
            Text(
                stringResource(R.string.dq_summary, report.importantCount, report.infoCount),
                color = if (report.importantCount > 0) Orange else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.padding(top = 4.dp))
        Text(
            stringResource(R.string.dq_description),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun checkTitle(check: String): String = when (check) {
    "consumption_missing" -> stringResource(R.string.dq_check_consumption_missing)
    "implausible" -> stringResource(R.string.dq_check_implausible)
    "duplicates" -> stringResource(R.string.dq_check_duplicates)
    "stuck_open" -> stringResource(R.string.dq_check_stuck_open)
    "master_data" -> stringResource(R.string.dq_check_master_data)
    else -> check
}

@Composable
private fun checkExplanation(check: String): String = when (check) {
    "consumption_missing" -> stringResource(R.string.dq_check_consumption_missing_desc)
    "implausible" -> stringResource(R.string.dq_check_implausible_desc)
    "duplicates" -> stringResource(R.string.dq_check_duplicates_desc)
    "stuck_open" -> stringResource(R.string.dq_check_stuck_open_desc)
    "master_data" -> stringResource(R.string.dq_check_master_data_desc)
    else -> ""
}

@Composable
private fun sourceLabel(source: String?): String = when (source) {
    "myskoda" -> "MyŠkoda"
    "vwda" -> stringResource(R.string.dq_source_vwda)
    "renault" -> "Renault"
    "ha" -> "Home Assistant"
    else -> source ?: "?"
}

/** Der Satz zum Fund, wie `quality.reason.*` in der Web-Oberflaeche. */
@Composable
private fun findingText(f: DataQualityFinding): String {
    val v = f.vehicle ?: "?"
    val date = dqDate(f.startTime)
    return when (f.reason) {
        "no_odometer" -> stringResource(R.string.dq_reason_no_odometer, v, date)
        "odometer_not_ascending" -> stringResource(
            R.string.dq_reason_odometer_not_ascending, v, date, dqKm(f.odometerKm), dqKm(f.previousOdometerKm)
        )
        "no_energy" -> stringResource(R.string.dq_reason_no_energy, v, date)
        "soc_reversed" -> stringResource(R.string.dq_reason_soc_reversed, v, date, dqNum(f.socStart, 0), dqNum(f.socEnd, 0))
        "consumption_low" -> stringResource(R.string.dq_reason_consumption_low, v, date, dqNum(f.consumption, 1))
        "consumption_high" -> stringResource(R.string.dq_reason_consumption_high, v, date, dqNum(f.consumption, 1))
        "price_high" -> stringResource(R.string.dq_reason_price_high, v, date, dqNum(f.pricePerKwh, 2))
        "overlap" -> stringResource(R.string.dq_reason_overlap, v)
        "open_too_long" -> stringResource(R.string.dq_reason_open_too_long, v, sourceLabel(f.source), date, dqDate(f.lastCapturedAt))
        "open_source_disabled" -> stringResource(R.string.dq_reason_open_source_disabled, v, sourceLabel(f.source), date)
        "ha_report_stale" -> stringResource(R.string.dq_reason_ha_report_stale, v, date, dqDate(f.lastCapturedAt))
        "no_capacity" -> stringResource(R.string.dq_reason_no_capacity, v)
        "no_provider" -> stringResource(R.string.dq_reason_no_provider, v, date)
        else -> "$v: ${f.reason}"
    }
}

@Composable
private fun CheckCard(
    check: DataQualityCheck,
    showAll: Boolean,
    enabled: Boolean,
    onShowAll: () -> Unit,
    onReview: () -> Unit,
    onUnreview: () -> Unit,
    onOpen: (String) -> Unit,
    onKeep: (String, String) -> Unit,
    onDiscard: (DataQualityFinding) -> Unit
) {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(checkTitle(check.check), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            if (check.count > 0) {
                Badge(
                    stringResource(if (check.isImportant) R.string.dq_severity_important else R.string.dq_severity_info),
                    if (check.isImportant) Orange else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(8.dp))
                Text("${check.count}", fontWeight = FontWeight.SemiBold)
            }
        }
        Text(
            checkExplanation(check.check),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
        )
        if (check.findings.isEmpty()) {
            Muted(stringResource(R.string.dq_no_findings))
        }
        val visible = if (showAll) check.findings else check.findings.take(COLLAPSED_LIMIT)
        visible.forEachIndexed { index, finding ->
            if (index > 0) HorizontalDivider(Modifier.padding(vertical = 6.dp))
            if (check.check == "duplicates") {
                DuplicateRow(finding, enabled, onOpen, onKeep)
            } else {
                FindingRow(finding, enabled, onOpen, onDiscard)
            }
        }
        if (!showAll && check.findings.size > COLLAPSED_LIMIT) {
            TextButton(onClick = onShowAll) {
                Text(stringResource(R.string.dq_show_more, check.findings.size - COLLAPSED_LIMIT))
            }
        }
        if (check.reviewedCount > 0) {
            Text(
                stringResource(R.string.dq_reviewed_count, check.reviewedCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
            if (check.count > 0) {
                TextButton(onClick = onReview, enabled = enabled) { Text(stringResource(R.string.dq_mark_reviewed)) }
            }
            if (check.reviewedCount > 0) {
                TextButton(onClick = onUnreview, enabled = enabled) { Text(stringResource(R.string.dq_unmark_reviewed)) }
            }
        }
    }
}

@Composable
private fun FindingRow(
    finding: DataQualityFinding,
    enabled: Boolean,
    onOpen: (String) -> Unit,
    onDiscard: (DataQualityFinding) -> Unit
) {
    val sessionId = finding.sessionId
    when {
        sessionId != null -> Row(
            Modifier.fillMaxWidth().clickable(enabled = enabled) { onOpen(sessionId) }.padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(findingText(finding), modifier = Modifier.weight(1f))
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                stringResource(R.string.action_edit),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        finding.isDiscardable -> Column {
            Text(findingText(finding))
            OutlinedButton(onClick = { onDiscard(finding) }, enabled = enabled, modifier = Modifier.padding(top = 4.dp)) {
                Text(stringResource(R.string.dq_discard), color = MaterialTheme.colorScheme.error)
            }
        }
        else -> Text(findingText(finding))
    }
}

@Composable
private fun DuplicateRow(
    finding: DataQualityFinding,
    enabled: Boolean,
    onOpen: (String) -> Unit,
    onKeep: (String, String) -> Unit
) {
    val sessions = finding.sessions ?: emptyList()
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(findingText(finding), fontWeight = FontWeight.SemiBold)
        sessions.forEach { session ->
            val other = sessions.firstOrNull { it.id != session.id }
            val suggested = session.id == finding.suggestedKeepId
            Column(Modifier.padding(start = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(dqDate(session.startTime))
                    if (suggested) {
                        Spacer(Modifier.width(6.dp))
                        Badge(stringResource(R.string.dq_suggested), Green)
                    }
                }
                Text(
                    summaryLine(session),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (other != null) {
                        OutlinedButton(onClick = { onKeep(session.id, other.id) }, enabled = enabled) {
                            Text(stringResource(R.string.dq_keep_this))
                        }
                    }
                    TextButton(onClick = { onOpen(session.id) }, enabled = enabled) {
                        Text(stringResource(R.string.action_edit))
                    }
                }
            }
        }
    }
}

@Composable
private fun summaryLine(s: DataQualitySessionSummary): String {
    val parts = mutableListOf<String>()
    if (s.socStart != null || s.socEnd != null) parts += "${dqNum(s.socStart, 0)} → ${dqNum(s.socEnd, 0)} %"
    s.energyKwh?.let {
        parts += dqNum(it, 1) + " kWh" + if (s.energyIsEstimated == true) " " + stringResource(R.string.dq_estimated) else ""
    }
    s.odometerKm?.let { parts += dqKm(it) }
    s.priceTotal?.let { parts += dqNum(it, 2) + " €" }
    when (s.source) {
        "manual" -> parts += stringResource(R.string.dq_session_source_manual)
        "automatic" -> parts += stringResource(R.string.dq_session_source_automatic)
        "import" -> parts += stringResource(R.string.dq_session_source_import)
    }
    if (s.needsReview == true) parts += stringResource(R.string.dq_needs_review)
    return parts.joinToString(" · ")
}

@Composable
private fun MergesCard(merges: List<DataQualityMergeEntry>, enabled: Boolean, onUndo: (DataQualityMergeEntry) -> Unit) {
    SectionCard {
        Text(stringResource(R.string.dq_merges_heading), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(R.string.dq_merges_description),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
        )
        merges.forEach { merge ->
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(
                    stringResource(R.string.dq_merge_line, dqDate(merge.createdAt), dqDate(merge.droppedStartTime)),
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { onUndo(merge) }, enabled = enabled) { Text(stringResource(R.string.dq_undo)) }
            }
        }
    }
}
