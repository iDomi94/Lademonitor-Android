package com.dominiqueherbrigpersonalteam.lademonitor.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * Datenqualitaet aus `GET /api/data-quality` (Server ab 0.59.0). Nur im Server-Modus: die
 * Pruefungen rechnet allein der Server (`data_quality.py`), die App zeigt die Funde nur an und
 * loest die Reparaturen dort aus. Die Antwort traegt keine fertigen Saetze, sondern `reason` plus
 * Werte - der Text entsteht in `DataQualityScreen`. Gegenstueck zu `DataQualityModels.swift`.
 */
@JsonClass(generateAdapter = true)
data class DataQualityReport(
    val checks: List<DataQualityCheck> = emptyList(),
    @Json(name = "important_count") val importantCount: Int = 0,
    @Json(name = "info_count") val infoCount: Int = 0,
    val merges: List<DataQualityMergeEntry> = emptyList()
)

@JsonClass(generateAdapter = true)
data class DataQualityCheck(
    /** consumption_missing, implausible, duplicates, stuck_open, master_data */
    val check: String,
    /** "important" oder "info" */
    val severity: String,
    val count: Int = 0,
    @Json(name = "reviewed_count") val reviewedCount: Int = 0,
    val findings: List<DataQualityFinding> = emptyList()
) {
    val isImportant: Boolean get() = severity == "important"
}

@JsonClass(generateAdapter = true)
data class DataQualityFinding(
    val key: String,
    val reason: String,
    @Json(name = "session_id") val sessionId: String? = null,
    @Json(name = "vehicle_id") val vehicleId: String? = null,
    val vehicle: String? = null,
    @Json(name = "start_time") val startTime: String? = null,
    @Json(name = "odometer_km") val odometerKm: Double? = null,
    @Json(name = "previous_odometer_km") val previousOdometerKm: Double? = null,
    @Json(name = "soc_start") val socStart: Double? = null,
    @Json(name = "soc_end") val socEnd: Double? = null,
    val consumption: Double? = null,
    @Json(name = "price_per_kwh") val pricePerKwh: Double? = null,
    /** Quelle eines haengenden Vorgangs: myskoda, vwda, renault, ha */
    val source: String? = null,
    @Json(name = "last_captured_at") val lastCapturedAt: String? = null,
    /** Nur bei Dubletten: beide Vorgaenge. */
    val sessions: List<DataQualitySessionSummary>? = null,
    @Json(name = "suggested_keep_id") val suggestedKeepId: String? = null
) {
    /** Haengender Vorgang einer Quelle, der sich verwerfen laesst. */
    val isDiscardable: Boolean
        get() = reason in setOf("open_too_long", "open_source_disabled", "ha_report_stale") &&
            source != null && vehicleId != null
}

@JsonClass(generateAdapter = true)
data class DataQualitySessionSummary(
    val id: String,
    @Json(name = "start_time") val startTime: String? = null,
    @Json(name = "end_time") val endTime: String? = null,
    @Json(name = "soc_start") val socStart: Double? = null,
    @Json(name = "soc_end") val socEnd: Double? = null,
    @Json(name = "energy_kwh") val energyKwh: Double? = null,
    @Json(name = "energy_is_estimated") val energyIsEstimated: Boolean? = null,
    @Json(name = "odometer_km") val odometerKm: Double? = null,
    @Json(name = "price_total") val priceTotal: Double? = null,
    /** manual, automatic, import */
    val source: String? = null,
    @Json(name = "needs_review") val needsReview: Boolean? = null
)

@JsonClass(generateAdapter = true)
data class DataQualityMergeEntry(
    val id: String,
    @Json(name = "created_at") val createdAt: String? = null,
    @Json(name = "kept_id") val keptId: String,
    @Json(name = "dropped_start_time") val droppedStartTime: String? = null,
    @Json(name = "dropped_energy_kwh") val droppedEnergyKwh: Double? = null
)
