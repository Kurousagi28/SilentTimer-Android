package com.proyek.silenttimer.receiver

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.proyek.silenttimer.domain.TimerPresets
import com.proyek.silenttimer.system.SilentTimerController

class TimerActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val controller = SilentTimerController(context)

        when (action) {
            ACTION_RESTORE_AUDIO -> controller.onAlarmExpired()
            ACTION_EXTEND_15_MIN -> controller.extendTimer(TimerPresets.EXTEND_15_MIN_MILLIS)
            ACTION_CANCEL_NOW -> controller.cancelAndRestore(showRestoredNotification = false)
            Intent.ACTION_BOOT_COMPLETED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
            -> controller.reconcileState()
        }
    }

    companion object {
        const val ACTION_RESTORE_AUDIO = "com.proyek.silenttimer.action.RESTORE_AUDIO"
        const val ACTION_EXTEND_15_MIN = "com.proyek.silenttimer.action.EXTEND_15_MIN"
        const val ACTION_CANCEL_NOW = "com.proyek.silenttimer.action.CANCEL_NOW"
    }
}
