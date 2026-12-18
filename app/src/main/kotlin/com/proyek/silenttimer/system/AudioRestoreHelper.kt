package com.proyek.silenttimer.system

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import com.proyek.silenttimer.domain.PreviousAudioState
import com.proyek.silenttimer.domain.SilenceMode
import com.proyek.silenttimer.domain.SystemAudioProfile

sealed class AudioApplyResult {
    data object Success : AudioApplyResult()
    data object NeedsDndPermission : AudioApplyResult()
    data class Error(val message: String) : AudioApplyResult()
}

class AudioRestoreHelper(context: Context) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val notificationManager =
        appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    fun hasDndPolicyAccess(): Boolean {
        return notificationManager.isNotificationPolicyAccessGranted
    }

    fun getCurrentAudioProfile(): SystemAudioProfile {
        val filter = notificationManager.currentInterruptionFilter
        if (filter != NotificationManager.INTERRUPTION_FILTER_ALL &&
            filter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        ) {
            return SystemAudioProfile.SILENT_DND
        }
        return when (audioManager.ringerMode) {
            AudioManager.RINGER_MODE_NORMAL -> SystemAudioProfile.NORMAL
            AudioManager.RINGER_MODE_VIBRATE -> SystemAudioProfile.VIBRATE
            else -> SystemAudioProfile.SILENT_DND
        }
    }

    fun captureCurrentAudioState(): PreviousAudioState {
        return PreviousAudioState(
            ringerMode = audioManager.ringerMode,
            interruptionFilter = notificationManager.currentInterruptionFilter,
        )
    }

    fun applySilence(mode: SilenceMode): AudioApplyResult {
        return when (mode) {
            SilenceMode.VIBRATE -> applyVibrateMode()
            SilenceMode.DND_SILENT -> applyDndSilentMode()
        }
    }

    private fun applyVibrateMode(): AudioApplyResult {
        return try {
            val currentFilter = notificationManager.currentInterruptionFilter
            val isInDnd = currentFilter != NotificationManager.INTERRUPTION_FILTER_ALL &&
                currentFilter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
            if (isInDnd) {
                if (!hasDndPolicyAccess()) {
                    return AudioApplyResult.NeedsDndPermission
                }
                notificationManager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
            }
            audioManager.ringerMode = AudioManager.RINGER_MODE_VIBRATE
            AudioApplyResult.Success
        } catch (_: SecurityException) {
            AudioApplyResult.NeedsDndPermission
        } catch (e: Exception) {
            AudioApplyResult.Error(e.message ?: "Gagal mengaktifkan mode getar.")
        }
    }

    private fun applyDndSilentMode(): AudioApplyResult {
        if (!hasDndPolicyAccess()) {
            return AudioApplyResult.NeedsDndPermission
        }
        return try {
            // Alarms-only keeps morning/important alarms safe while silencing calls & notifications.
            notificationManager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS)
            runCatching {
                audioManager.ringerMode = AudioManager.RINGER_MODE_SILENT
            }
            AudioApplyResult.Success
        } catch (_: SecurityException) {
            AudioApplyResult.NeedsDndPermission
        } catch (e: Exception) {
            AudioApplyResult.Error(e.message ?: "Gagal mengaktifkan mode senyap total.")
        }
    }

    fun restoreAudioState(previous: PreviousAudioState?): SystemAudioProfile {
        val targetFilter = when {
            previous == null -> NotificationManager.INTERRUPTION_FILTER_ALL
            previous.interruptionFilter == NotificationManager.INTERRUPTION_FILTER_UNKNOWN ->
                NotificationManager.INTERRUPTION_FILTER_ALL
            else -> previous.interruptionFilter
        }

        // If user started while phone was already silent/DND, restore to NORMAL so sound comes back cleanly.
        val targetRinger = when {
            previous == null -> AudioManager.RINGER_MODE_NORMAL
            previous.ringerMode == AudioManager.RINGER_MODE_SILENT -> AudioManager.RINGER_MODE_NORMAL
            else -> previous.ringerMode
        }

        val effectiveFilter = if (targetRinger == AudioManager.RINGER_MODE_NORMAL) {
            NotificationManager.INTERRUPTION_FILTER_ALL
        } else {
            targetFilter
        }

        if (hasDndPolicyAccess()) {
            runCatching {
                notificationManager.setInterruptionFilter(effectiveFilter)
            }
        }

        runCatching {
            audioManager.ringerMode = targetRinger
        }

        return getCurrentAudioProfile()
    }

    fun describeRestoreTarget(previous: PreviousAudioState?): String {
        return when (previous?.ringerMode) {
            AudioManager.RINGER_MODE_VIBRATE -> "Mode Getar"
            else -> "Suara Normal"
        }
    }
}
