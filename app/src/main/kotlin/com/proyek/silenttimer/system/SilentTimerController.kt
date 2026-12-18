package com.proyek.silenttimer.system

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.TileService
import com.proyek.silenttimer.data.TimerStateStore
import com.proyek.silenttimer.domain.DurationCalculator
import com.proyek.silenttimer.domain.SilenceMode
import com.proyek.silenttimer.domain.TimerPresets
import com.proyek.silenttimer.domain.TimerState
import com.proyek.silenttimer.receiver.TimerActionReceiver
import com.proyek.silenttimer.tile.SilentQuickTileService

class SilentTimerController(context: Context) {

    private val appContext = context.applicationContext
    val store = TimerStateStore(appContext)
    val audioHelper = AudioRestoreHelper(appContext)
    val notificationHelper = TimerNotificationHelper(appContext)
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun startTimer(durationMillis: Long, mode: SilenceMode): AudioApplyResult {
        val now = System.currentTimeMillis()
        val endTime = DurationCalculator.computeTargetEndTimeMillis(now, durationMillis)
        return startTimerUntil(endTimeMillis = endTime, mode = mode, nowMillis = now)
    }

    fun startTimerUntil(
        endTimeMillis: Long,
        mode: SilenceMode,
        nowMillis: Long = System.currentTimeMillis(),
    ): AudioApplyResult {
        val duration = (endTimeMillis - nowMillis).coerceAtLeast(60_000L)
        val existing = store.loadState()
        val previousAudio = if (existing.isActive && existing.previousAudioState != null) {
            existing.previousAudioState
        } else {
            audioHelper.captureCurrentAudioState()
        }

        val applyResult = audioHelper.applySilence(mode)
        if (applyResult != AudioApplyResult.Success) {
            return applyResult
        }

        val newState = TimerState(
            isActive = true,
            startTimeMillis = nowMillis,
            endTimeMillis = nowMillis + duration,
            totalDurationMillis = duration,
            silenceMode = mode,
            previousAudioState = previousAudio,
        )

        store.saveState(newState)
        store.setPreferredMode(mode)
        scheduleRestoreAlarm(newState.endTimeMillis)
        notificationHelper.showActiveCountdown(newState)
        requestQuickTileUpdate()
        return AudioApplyResult.Success
    }

    fun extendTimer(extraMillis: Long = TimerPresets.EXTEND_15_MIN_MILLIS): Boolean {
        val current = store.loadState()
        if (!current.isActive) return false

        val now = System.currentTimeMillis()
        val newEnd = DurationCalculator.extendEndTimeMillis(
            currentEndMillis = current.endTimeMillis,
            nowMillis = now,
            extraMillis = extraMillis,
        )
        val newTotal = (newEnd - current.startTimeMillis).coerceAtLeast(newEnd - now)
        val updated = current.copy(
            endTimeMillis = newEnd,
            totalDurationMillis = newTotal,
        )

        store.saveState(updated)
        scheduleRestoreAlarm(updated.endTimeMillis)
        notificationHelper.showActiveCountdown(updated)
        requestQuickTileUpdate()
        return true
    }

    fun cancelAndRestore(showRestoredNotification: Boolean = false) {
        val current = store.loadState()
        cancelRestoreAlarm()
        notificationHelper.cancelActiveCountdown()
        val restoredProfile = audioHelper.restoreAudioState(current.previousAudioState)
        store.clearActiveState()
        if (showRestoredNotification) {
            notificationHelper.showRestoredNotice(restoredProfile.label)
        }
        requestQuickTileUpdate()
    }

    fun onAlarmExpired() {
        val current = store.loadState()
        if (!current.isActive) return
        cancelAndRestore(showRestoredNotification = true)
    }

    fun reconcileState() {
        val current = store.loadState()
        if (!current.isActive) return

        val now = System.currentTimeMillis()
        if (now >= current.endTimeMillis) {
            onAlarmExpired()
        } else {
            scheduleRestoreAlarm(current.endTimeMillis)
            notificationHelper.showActiveCountdown(current)
            requestQuickTileUpdate()
        }
    }

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    private fun scheduleRestoreAlarm(triggerAtMillis: Long) {
        val pendingIntent = buildRestorePendingIntent()
        alarmManager.cancel(pendingIntent)

        val exactAllowed = canScheduleExactAlarms()
        if (exactAllowed) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
                return
            } catch (_: SecurityException) {
                // Fallback below if exact alarm permission was revoked mid-flight.
            }
        }

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent,
        )
    }

    private fun cancelRestoreAlarm() {
        alarmManager.cancel(buildRestorePendingIntent())
    }

    private fun buildRestorePendingIntent(): PendingIntent {
        val intent = Intent(appContext, TimerActionReceiver::class.java).apply {
            action = TimerActionReceiver.ACTION_RESTORE_AUDIO
        }
        return PendingIntent.getBroadcast(
            appContext,
            REQ_ALARM_RESTORE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun requestQuickTileUpdate() {
        runCatching {
            TileService.requestListeningState(
                appContext,
                ComponentName(appContext, SilentQuickTileService::class.java),
            )
        }
    }

    companion object {
        private const val REQ_ALARM_RESTORE = 3001
    }
}
