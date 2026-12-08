package com.dominiqueherbrigpersonalteam.lademonitor.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import kotlin.math.roundToInt

/**
 * Ladekurve eines Vorgangs aus `GET /api/sessions/{id}/curve` (Server ab 0.60.0). Nur im
 * Server-Modus: die Punkte kommen aus Home Assistant oder den automatischen Abrufen des Servers
 * und liegen nicht im lokalen Spiegel. Gegenstueck zu `ChargeCurveModels.swift`.
 */
@JsonClass(generateAdapter = true)
data class SessionChargeCurve(
    @Json(name = "session_id") val sessionId: String,
    /** "home_assistant", "myskoda", "vwda", "renault" */
    val source: String,
    @Json(name = "charging_type") val chargingType: String? = null,
    @Json(name = "point_count") val pointCount: Int = 0,
    @Json(name = "max_power_kw") val maxPowerKw: Double? = null,
    @Json(name = "avg_power_kw") val avgPowerKw: Double? = null,
    val points: List<ChargeCurvePoint> = emptyList()
) {
    /**
     * Leistung je ganzem Prozent Akkustand (Mittel aller Punkte mit diesem Stand) - dieselbe
     * Rechnung wie `socChart` im Web. Sonst ergaebe ein ueber mehrere Abrufe stehender Akkustand
     * senkrechte Stufen.
     */
    fun powerBySoc(): List<Pair<Int, Double>> =
        points.mapNotNull { p ->
            val kw = p.powerKw ?: return@mapNotNull null
            val soc = p.soc ?: return@mapNotNull null
            soc.roundToInt() to kw
        }
            .groupBy({ it.first }, { it.second })
            .toSortedMap()
            .map { (soc, values) -> soc to values.average() }
}

@JsonClass(generateAdapter = true)
data class ChargeCurvePoint(
    /** Minuten seit dem ersten Punkt. */
    val minutes: Double,
    @Json(name = "power_kw") val powerKw: Double? = null,
    val soc: Double? = null
)

/**
 * Antwort von `GET /api/stats/charging-curve` (Server ab 0.60.0): Leistung ueber dem Akkustand
 * aus allen Ladekurven, AC und DC getrennt. Die Mittel je 5 % rechnet allein der Server.
 */
@JsonClass(generateAdapter = true)
data class ChargingCurveProfile(
    @Json(name = "step_percent") val stepPercent: Int = 5,
    @Json(name = "min_sessions_per_step") val minSessionsPerStep: Int = 2,
    val ac: ChargingCurveSeries,
    val dc: ChargingCurveSeries
) {
    val isEmpty: Boolean get() = ac.sessions == 0 && dc.sessions == 0
}

@JsonClass(generateAdapter = true)
data class ChargingCurveSeries(
    val sessions: Int = 0,
    /** Je Ladung und ganzem Prozent ein Punkt `[Akkustand, kW]`. */
    val points: List<List<Double>> = emptyList(),
    @Json(name = "max_power_kw") val maxPowerKw: Double? = null,
    val steps: List<ChargingCurveStep> = emptyList()
) {
    val cloud: List<Pair<Double, Double>>
        get() = points.mapNotNull { if (it.size >= 2) it[0] to it[1] else null }
}

@JsonClass(generateAdapter = true)
data class ChargingCurveStep(
    @Json(name = "soc_from") val socFrom: Int,
    @Json(name = "soc_to") val socTo: Int,
    @Json(name = "avg_power_kw") val avgPowerKw: Double,
    val sessions: Int
) {
    val midSoc: Double get() = (socFrom + socTo) / 2.0
}
