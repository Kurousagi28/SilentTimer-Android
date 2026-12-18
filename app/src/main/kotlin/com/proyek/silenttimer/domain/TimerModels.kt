package com.proyek.silenttimer.domain

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil

enum class SilenceMode(
    val label: String,
    val shortLabel: String,
    val description: String,
) {
    VIBRATE(
        label = "Mode Getar",
        shortLabel = "Getar",
        description = "Tanpa suara dering, tetap bergetar. Langsung jalan tanpa izin khusus.",
    ),
    DND_SILENT(
        label = "Senyap Total",
        shortLabel = "Senyap (DND)",
        description = "Hening penuh tanpa getar & dering. Alarm pagi tetap aman berbunyi.",
    ),
}

enum class SystemAudioProfile(val label: String) {
    NORMAL("Suara Normal"),
    VIBRATE("Mode Getar"),
    SILENT_DND("Senyap / DND"),
}

data class PreviousAudioState(
    val ringerMode: Int,
    val interruptionFilter: Int,
)

data class TimerState(
    val isActive: Boolean = false,
    val startTimeMillis: Long = 0L,
    val endTimeMillis: Long = 0L,
    val totalDurationMillis: Long = 0L,
    val silenceMode: SilenceMode = SilenceMode.VIBRATE,
    val previousAudioState: PreviousAudioState? = null,
)

data class PresetDuration(
    val label: String,
    val minutes: Int,
) {
    val millis: Long get() = minutes * 60_000L
}

object TimerPresets {
    val defaults = listOf(
        PresetDuration("15 Menit", 15),
        PresetDuration("30 Menit", 30),
        PresetDuration("1 Jam", 60),
        PresetDuration("2 Jam", 120),
    )

    const val EXTEND_15_MIN_MILLIS = 15 * 60_000L
    const val QUICK_TILE_DEFAULT_MILLIS = 60 * 60_000L
}

object DurationCalculator {
    private val clockFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())

    fun computeTargetEndTimeMillis(nowMillis: Long, durationMillis: Long): Long {
        require(durationMillis > 0L) { "Duration must be positive" }
        return nowMillis + durationMillis
    }

    fun computeEndTimeForClockTime(
        now: ZonedDateTime,
        targetHour: Int,
        targetMinute: Int,
    ): Long {
        require(targetHour in 0..23) { "Hour must be in 0..23" }
        require(targetMinute in 0..59) { "Minute must be in 0..59" }

        var target = now
            .withHour(targetHour)
            .withMinute(targetMinute)
            .withSecond(0)
            .withNano(0)

        if (!target.isAfter(now)) {
            target = target.plusDays(1)
        }
        return target.toInstant().toEpochMilli()
    }

    fun extendEndTimeMillis(
        currentEndMillis: Long,
        nowMillis: Long,
        extraMillis: Long,
    ): Long {
        require(extraMillis > 0L) { "Extension must be positive" }
        return maxOf(currentEndMillis, nowMillis) + extraMillis
    }

    fun remainingMillis(endTimeMillis: Long, nowMillis: Long): Long {
        return (endTimeMillis - nowMillis).coerceAtLeast(0L)
    }

    fun progressFraction(remainingMillis: Long, totalDurationMillis: Long): Float {
        if (totalDurationMillis <= 0L) return 0f
        return (remainingMillis.toFloat() / totalDurationMillis.toFloat()).coerceIn(0f, 1f)
    }

    fun formatCountdown(remainingMillis: Long): String {
        val totalSeconds = ceil(remainingMillis.coerceAtLeast(0L) / 1000.0).toLong()
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0L) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatClockTime(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        return Instant.ofEpochMilli(epochMillis).atZone(zoneId).format(clockFormatter)
    }
}
