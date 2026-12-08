package com.dominiqueherbrigpersonalteam.lademonitor.ui.dashboard

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dominiqueherbrigpersonalteam.lademonitor.R
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.ChargeCurvePoint
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.ChargingCurveProfile
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.ChargingCurveSeries
import com.dominiqueherbrigpersonalteam.lademonitor.data.model.SessionChargeCurve
import com.dominiqueherbrigpersonalteam.lademonitor.ui.common.Fmt
import com.dominiqueherbrigpersonalteam.lademonitor.ui.common.SectionCard
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

/* Ladekurve (Server ab 0.60.0) - Gegenstueck zu `ChargeCurveViews.swift` und `static/curve.js`.
 * Farben wie dort: Leistung blau, Akkustand gruen, Mittel je 5 % bernsteinfarben. */
val CurvePowerColor = TempPointColor
val CurveSocColor = TempBucketColor
val CurveTrendColor = TempTrendColor

private const val UI_PREFS = "lademonitor_ui"
private const val KEY_CURVE_MODE = "chargeCurveMode"

/** Runde Obergrenze fuer die kW-Achse (1, 2, 2,5, 5 x 10^n) - wie `niceMax` im Web. */
private fun niceCeiling(value: Double): Double {
    if (value <= 0) return 1.0
    val magnitude = 10.0.pow(floor(log10(value)))
    for (factor in listOf(1.0, 2.0, 2.5, 5.0, 10.0)) {
        if (value <= factor * magnitude) return factor * magnitude
    }
    return 10 * magnitude
}

private fun DrawScope.polyline(points: List<Offset>, color: Color, width: Float, dashed: Boolean = false) {
    if (points.size < 2) return
    val path = Path().apply {
        moveTo(points[0].x, points[0].y)
        points.drop(1).forEach { lineTo(it.x, it.y) }
    }
    drawPath(
        path, color,
        style = Stroke(
            width = width,
            pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(14f, 10f)) else null
        )
    )
}

@Composable
private fun CurveAxisLabel(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text, style = MaterialTheme.typography.labelSmall, color = color)
}

/** Linke kW-Achse mit drei Beschriftungen. */
@Composable
private fun KwAxis(maxKw: Double) {
    Column(
        modifier = Modifier.width(40.dp).fillMaxHeight(),
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        CurveAxisLabel(Fmt.n("%.0f kW", maxKw), CurvePowerColor)
        CurveAxisLabel(Fmt.n("%.0f", maxKw / 2), CurvePowerColor)
        CurveAxisLabel("0", CurvePowerColor)
    }
}

/**
 * Abschnitt "Ladekurve" in der Detailansicht eines Vorgangs, umschaltbar zwischen "Über die
 * Zeit" und "Über den Akkustand". Die Wahl gilt fuer alle Vorgaenge und bleibt gemerkt.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChargeCurveCard(curve: SessionChargeCurve) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(UI_PREFS, Context.MODE_PRIVATE) }
    var socMode by remember { mutableStateOf(prefs.getString(KEY_CURVE_MODE, "time") == "soc") }
    val sourceLabel = when (curve.source) {
        "home_assistant" -> "Home Assistant"
        "myskoda" -> "MyŠkoda"
        "vwda" -> stringResource(R.string.curve_source_vwda)
        "renault" -> "Renault"
        else -> curve.source
    }

    SectionCard {
        Text(
            stringResource(R.string.curve_title),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf(false to R.string.curve_mode_time, true to R.string.curve_mode_soc)
                .forEachIndexed { index, (soc, label) ->
                    SegmentedButton(
                        selected = socMode == soc,
                        onClick = {
                            socMode = soc
                            prefs.edit().putString(KEY_CURVE_MODE, if (soc) "soc" else "time").apply()
                        },
                        shape = SegmentedButtonDefaults.itemShape(index, 2)
                    ) { Text(stringResource(label)) }
                }
        }
        Spacer(Modifier.height(12.dp))
        if (socMode) {
            val rows = curve.powerBySoc()
            if (rows.size < 2) {
                Text(
                    stringResource(R.string.curve_soc_too_few),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                SocChart(rows)
            }
        } else {
            TimeChart(curve.points)
        }
        Spacer(Modifier.height(8.dp))
        val parts = buildList {
            curve.maxPowerKw?.let { add(stringResource(R.string.curve_peak, Fmt.n("%.1f", it))) }
            curve.avgPowerKw?.let { add(stringResource(R.string.curve_avg, Fmt.n("%.1f", it))) }
            add(stringResource(R.string.curve_points, curve.pointCount, sourceLabel))
        }
        Text(
            parts.joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        // Poller melden nur alle paar Minuten - eine DC-Ladung hat dann eine Handvoll Punkte.
        if (curve.pointCount < 15) {
            Text(
                stringResource(R.string.curve_sparse),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

/** Leistung (links, kW) und Akkustand (rechts, %, gestrichelt) ueber die Minuten seit Beginn. */
@Composable
private fun TimeChart(points: List<ChargeCurvePoint>) {
    if (points.isEmpty()) return
    val maxT = (points.maxOf { it.minutes }).coerceAtLeast(1.0)
    val maxKw = niceCeiling((points.mapNotNull { it.powerKw }.maxOrNull() ?: 0.0).coerceAtLeast(0.1))
    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)

    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().height(200.dp)) {
            KwAxis(maxKw)
            Canvas(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 6.dp)) {
                fun px(t: Double) = (t / maxT * size.width).toFloat()
                fun pyKw(v: Double) = (size.height - v / maxKw * size.height).toFloat()
                fun pySoc(v: Double) = (size.height - v / 100 * size.height).toFloat()
                for (i in 0..4) {
                    val y = size.height * i / 4
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                }
                val soc = points.mapNotNull { p -> p.soc?.let { Offset(px(p.minutes), pySoc(it)) } }
                val kw = points.mapNotNull { p -> p.powerKw?.let { Offset(px(p.minutes), pyKw(it)) } }
                polyline(soc, CurveSocColor, 4f, dashed = true)
                polyline(kw, CurvePowerColor, 5f)
                if (points.size <= 120) {
                    kw.forEach { drawCircle(CurvePowerColor, radius = 5f, center = it) }
                }
            }
            Column(
                modifier = Modifier.width(36.dp).fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                CurveAxisLabel("100 %", CurveSocColor)
                CurveAxisLabel("50", CurveSocColor)
                CurveAxisLabel("0", CurveSocColor)
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(start = 46.dp, end = 42.dp, top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            CurveAxisLabel("0")
            CurveAxisLabel(stringResource(R.string.curve_minutes))
            CurveAxisLabel(Fmt.n("%.0f", maxT))
        }
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            ChartLegendDot(CurvePowerColor, stringResource(R.string.curve_power))
            ChartLegendDot(CurveSocColor, stringResource(R.string.curve_soc))
        }
    }
}

/**
 * Leistung je ganzem Prozent Akkustand eines Vorgangs. Die Achse laeuft nur ueber den geladenen
 * Bereich, auf 10 % gerundet - wie im Web.
 */
@Composable
private fun SocChart(rows: List<Pair<Int, Double>>) {
    val lo = ((rows.first().first / 10) * 10).coerceAtLeast(0).toDouble()
    val hi = (ceil(rows.last().first / 10.0) * 10).coerceIn(lo + 10, 100.0)
    val maxKw = niceCeiling(rows.maxOf { it.second }.coerceAtLeast(0.1))
    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)

    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().height(200.dp)) {
            KwAxis(maxKw)
            Canvas(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 6.dp)) {
                fun px(soc: Double) = ((soc - lo) / (hi - lo) * size.width).toFloat()
                fun py(v: Double) = (size.height - v / maxKw * size.height).toFloat()
                for (i in 0..4) {
                    val y = size.height * i / 4
                    drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
                }
                val line = rows.map { Offset(px(it.first.toDouble()), py(it.second)) }
                polyline(line, CurvePowerColor, 5f)
                if (rows.size <= 120) line.forEach { drawCircle(CurvePowerColor, radius = 5f, center = it) }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(start = 46.dp, end = 6.dp, top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            CurveAxisLabel(Fmt.n("%.0f %%", lo))
            CurveAxisLabel(stringResource(R.string.curve_soc))
            CurveAxisLabel(Fmt.n("%.0f %%", hi))
        }
    }
}

/**
 * Dashboard: Leistung ueber dem Akkustand aus allen Ladungen mit Ladekurve, DC und AC getrennt.
 * Punktwolke (je Ladung und Prozent) mit dem Mittel je 5 % als Trendlinie - wie das Web.
 * [unavailableHint] statt Auswertung, wenn der Server aelter als 0.60.0 ist.
 */
@Composable
fun ChargingCurveProfileSection(profile: ChargingCurveProfile?, unavailableHint: String?) {
    Column {
        Text(
            stringResource(R.string.curve_profile_heading),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        SectionCard {
            when {
                unavailableHint != null -> Text(
                    unavailableHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                profile != null -> {
                    if (profile.dc.sessions > 0) ProfileSeries("DC", profile.dc, profile.minSessionsPerStep)
                    if (profile.dc.sessions > 0 && profile.ac.sessions > 0) Spacer(Modifier.height(16.dp))
                    if (profile.ac.sessions > 0) ProfileSeries("AC", profile.ac, profile.minSessionsPerStep)
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        ChartLegendDot(CurvePowerColor.copy(alpha = 0.6f), stringResource(R.string.curve_profile_legend_cloud))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(width = 14.dp, height = 3.dp)
                                    .clip(RoundedCornerShape(2.dp)).background(CurveTrendColor)
                            )
                            Spacer(Modifier.width(5.dp))
                            CurveAxisLabel(stringResource(R.string.curve_profile_legend_trend, profile.stepPercent))
                        }
                    }
                    Text(
                        stringResource(R.string.curve_profile_help),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileSeries(type: String, series: ChargingCurveSeries, minSessions: Int) {
    val cloud = series.cloud
    val maxKw = niceCeiling(
        ((cloud.map { it.second } + series.steps.map { it.avgPowerKw }).maxOrNull() ?: 0.0).coerceAtLeast(0.1)
    )
    // Je dichter die Wolke, desto blasser der einzelne Punkt.
    val alpha = when {
        cloud.size > 1500 -> 0.25f
        cloud.size > 400 -> 0.4f
        else -> 0.6f
    }
    val gridColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.curve_profile_type_heading, type, series.sessions),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        series.maxPowerKw?.let {
            CurveAxisLabel(stringResource(R.string.curve_peak, Fmt.n("%.1f", it)))
        }
    }
    Spacer(Modifier.height(6.dp))
    Row(Modifier.fillMaxWidth().height(180.dp)) {
        KwAxis(maxKw)
        Canvas(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 6.dp)) {
            fun px(soc: Double) = (soc / 100 * size.width).toFloat()
            fun py(v: Double) = (size.height - v / maxKw * size.height).toFloat()
            for (i in 0..4) {
                val y = size.height * i / 4
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            }
            cloud.forEach { (soc, kw) ->
                drawCircle(CurvePowerColor.copy(alpha = alpha), radius = 4f, center = Offset(px(soc), py(kw)))
            }
            val trend = series.steps.map { Offset(px(it.midSoc), py(it.avgPowerKw)) }
            polyline(trend, CurveTrendColor, 6f)
            trend.forEach { drawCircle(CurveTrendColor, radius = 6f, center = it) }
        }
    }
    Row(
        Modifier.fillMaxWidth().padding(start = 46.dp, end = 6.dp, top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        CurveAxisLabel("0 %")
        CurveAxisLabel("50 %")
        CurveAxisLabel("100 %")
    }
    if (series.steps.isEmpty()) {
        Text(
            stringResource(R.string.curve_profile_learning, minSessions),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
