package com.dominiqueherbrigpersonalteam.lademonitor.data.repo

import com.dominiqueherbrigpersonalteam.lademonitor.data.model.ChargingSession
import java.time.Instant
import java.time.ZoneId

/**
 * Tools -> "Wann du laedst": Ladebeginne je Wochentag und Stunde - Gegenstueck zu
 * `LocalChargingHeatmap.swift`, Regeln in beiden Apps gleich halten.
 *
 * Rein lokal gerechnet, also auch im Local-Only-Modus; der Server ist nicht beteiligt. Gezaehlt
 * wird der BEGINN eines Vorgangs in Ortszeit. Importe ohne Uhrzeit (Spritmonitor setzt 00:00)
 * werden nicht gezaehlt, sondern als [Result.withoutTime] ausgewiesen - sonst staende ein
 * Grossteil der alten Ladungen in der Mitternachtsspalte.
 */
object LocalChargingHeatmap {
    data class Result(
        /** 7 x 24, Zeile 0 = Montag, Spalte = Stunde des Ladebeginns. */
        val counts: List<List<Int>>,
        val total: Int,
        val withoutTime: Int
    ) {
        val maxCount: Int get() = counts.maxOf { row -> row.maxOrNull() ?: 0 }
    }

    data class Slot(val weekday: Int, val hour: Int, val count: Int)

    fun compute(
        sessions: List<ChargingSession>,
        vehicleId: String?,
        chargingType: String?,
        sinceMillis: Long?,
        zone: ZoneId = ZoneId.systemDefault()
    ): Result {
        val counts = Array(7) { IntArray(24) }
        var total = 0
        var withoutTime = 0
        for (s in sessions) {
            if (vehicleId != null && s.vehicleId != vehicleId) continue
            if (chargingType != null && !chargingType.equals(s.chargingType, ignoreCase = true)) continue
            if (sinceMillis != null && s.startTime < sinceMillis) continue
            val local = Instant.ofEpochMilli(s.startTime).atZone(zone)
            if (s.source == "import" && local.hour == 0 && local.minute == 0 && local.second == 0) {
                withoutTime++
                continue
            }
            // DayOfWeek.value: Montag = 1 ... Sonntag = 7
            counts[local.dayOfWeek.value - 1][local.hour]++
            total++
        }
        return Result(counts.map { it.toList() }, total, withoutTime)
    }

    /** Die haeufigsten Zellen, bei Gleichstand frueher in der Woche zuerst. */
    fun topSlots(result: Result, limit: Int = 3): List<Slot> =
        (0 until 7).flatMap { day ->
            (0 until 24).mapNotNull { hour ->
                result.counts[day][hour].takeIf { it > 0 }?.let { Slot(day, hour, it) }
            }
        }
            .sortedWith(compareByDescending<Slot> { it.count }.thenBy { it.weekday }.thenBy { it.hour })
            .take(limit)
}
