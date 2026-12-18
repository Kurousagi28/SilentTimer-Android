package com.proyek.silenttimer.data

import android.content.Context
import android.content.SharedPreferences
import com.proyek.silenttimer.domain.PreviousAudioState
import com.proyek.silenttimer.domain.SilenceMode
import com.proyek.silenttimer.domain.TimerState

class TimerStateStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadState(): TimerState {
        val isActive = prefs.getBoolean(KEY_IS_ACTIVE, false)
        val startTime = prefs.getLong(KEY_START_TIME, 0L)
        val endTime = prefs.getLong(KEY_END_TIME, 0L)
        val totalDuration = prefs.getLong(KEY_TOTAL_DURATION, 0L)
        val modeName = prefs.getString(KEY_SILENCE_MODE, SilenceMode.VIBRATE.name)
        val mode = runCatching { SilenceMode.valueOf(modeName ?: SilenceMode.VIBRATE.name) }
            .getOrDefault(SilenceMode.VIBRATE)

        val previousAudio = if (prefs.getBoolean(KEY_HAS_PREV_AUDIO, false)) {
            PreviousAudioState(
                ringerMode = prefs.getInt(KEY_PREV_RINGER, 2),
                interruptionFilter = prefs.getInt(KEY_PREV_FILTER, 1),
            )
        } else {
            null
        }

        return TimerState(
            isActive = isActive,
            startTimeMillis = startTime,
            endTimeMillis = endTime,
            totalDurationMillis = totalDuration,
            silenceMode = mode,
            previousAudioState = previousAudio,
        )
    }

    fun saveState(state: TimerState) {
        prefs.edit().apply {
            putBoolean(KEY_IS_ACTIVE, state.isActive)
            putLong(KEY_START_TIME, state.startTimeMillis)
            putLong(KEY_END_TIME, state.endTimeMillis)
            putLong(KEY_TOTAL_DURATION, state.totalDurationMillis)
            putString(KEY_SILENCE_MODE, state.silenceMode.name)
            if (state.previousAudioState != null) {
                putBoolean(KEY_HAS_PREV_AUDIO, true)
                putInt(KEY_PREV_RINGER, state.previousAudioState.ringerMode)
                putInt(KEY_PREV_FILTER, state.previousAudioState.interruptionFilter)
            } else {
                putBoolean(KEY_HAS_PREV_AUDIO, false)
                remove(KEY_PREV_RINGER)
                remove(KEY_PREV_FILTER)
            }
            apply()
        }
    }

    fun clearActiveState() {
        prefs.edit().apply {
            putBoolean(KEY_IS_ACTIVE, false)
            putLong(KEY_START_TIME, 0L)
            putLong(KEY_END_TIME, 0L)
            putLong(KEY_TOTAL_DURATION, 0L)
            putBoolean(KEY_HAS_PREV_AUDIO, false)
            remove(KEY_PREV_RINGER)
            remove(KEY_PREV_FILTER)
            apply()
        }
    }

    fun getPreferredMode(): SilenceMode {
        val raw = prefs.getString(KEY_PREFERRED_MODE, SilenceMode.VIBRATE.name)
        return runCatching { SilenceMode.valueOf(raw ?: SilenceMode.VIBRATE.name) }
            .getOrDefault(SilenceMode.VIBRATE)
    }

    fun setPreferredMode(mode: SilenceMode) {
        prefs.edit().putString(KEY_PREFERRED_MODE, mode.name).apply()
    }

    fun registerListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun unregisterListener(listener: SharedPreferences.OnSharedPreferenceChangeListener) {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    companion object {
        private const val PREFS_NAME = "silent_timer_prefs"
        private const val KEY_IS_ACTIVE = "is_active"
        private const val KEY_START_TIME = "start_time_ms"
        private const val KEY_END_TIME = "end_time_ms"
        private const val KEY_TOTAL_DURATION = "total_duration_ms"
        private const val KEY_SILENCE_MODE = "silence_mode"
        private const val KEY_HAS_PREV_AUDIO = "has_prev_audio"
        private const val KEY_PREV_RINGER = "prev_ringer_mode"
        private const val KEY_PREV_FILTER = "prev_interruption_filter"
        private const val KEY_PREFERRED_MODE = "preferred_mode"
    }
}
