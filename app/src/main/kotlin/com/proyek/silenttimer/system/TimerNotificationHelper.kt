package com.proyek.silenttimer.system

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.proyek.silenttimer.MainActivity
import com.proyek.silenttimer.R
import com.proyek.silenttimer.domain.DurationCalculator
import com.proyek.silenttimer.domain.TimerState
import com.proyek.silenttimer.receiver.TimerActionReceiver

class TimerNotificationHelper(context: Context) {

    private val appContext = context.applicationContext
    private val notificationManager =
        appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    fun ensureChannels() {
        val activeChannel = NotificationChannel(
            CHANNEL_ACTIVE_ID,
            appContext.getString(R.string.channel_active_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = appContext.getString(R.string.channel_active_desc)
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }

        val restoredChannel = NotificationChannel(
            CHANNEL_RESTORED_ID,
            appContext.getString(R.string.channel_restored_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = appContext.getString(R.string.channel_restored_desc)
        }

        notificationManager.createNotificationChannel(activeChannel)
        notificationManager.createNotificationChannel(restoredChannel)
    }

    fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showActiveCountdown(state: TimerState) {
        if (!hasNotificationPermission()) return
        ensureChannels()

        val openAppIntent = PendingIntent.getActivity(
            appContext,
            REQ_OPEN_APP,
            Intent(appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val extendIntent = PendingIntent.getBroadcast(
            appContext,
            REQ_EXTEND,
            Intent(appContext, TimerActionReceiver::class.java).apply {
                action = TimerActionReceiver.ACTION_EXTEND_15_MIN
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val cancelIntent = PendingIntent.getBroadcast(
            appContext,
            REQ_CANCEL,
            Intent(appContext, TimerActionReceiver::class.java).apply {
                action = TimerActionReceiver.ACTION_CANCEL_NOW
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val endClockText = DurationCalculator.formatClockTime(state.endTimeMillis)

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ACTIVE_ID)
            .setSmallIcon(R.drawable.ic_silent_timer)
            .setContentTitle("${state.silenceMode.label} aktif")
            .setContentText("Suara kembali normal pukul $endClockText")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setWhen(state.endTimeMillis)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openAppIntent)
            .addAction(0, "+15 Menit", extendIntent)
            .addAction(0, "Nyalakan Suara", cancelIntent)
            .build()

        notificationManager.notify(NOTIF_ACTIVE_ID, notification)
    }

    fun cancelActiveCountdown() {
        notificationManager.cancel(NOTIF_ACTIVE_ID)
    }

    fun showRestoredNotice(profileLabel: String) {
        if (!hasNotificationPermission()) return
        ensureChannels()

        val openAppIntent = PendingIntent.getActivity(
            appContext,
            REQ_OPEN_APP,
            Intent(appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(appContext, CHANNEL_RESTORED_ID)
            .setSmallIcon(R.drawable.ic_silent_timer)
            .setContentTitle("Suara HP sudah kembali")
            .setContentText("Profil suara dikembalikan ke $profileLabel.")
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .build()

        notificationManager.notify(NOTIF_RESTORED_ID, notification)
    }

    companion object {
        const val CHANNEL_ACTIVE_ID = "silent_timer_active"
        const val CHANNEL_RESTORED_ID = "silent_timer_restored"
        private const val NOTIF_ACTIVE_ID = 1001
        private const val NOTIF_RESTORED_ID = 1002
        private const val REQ_OPEN_APP = 2001
        private const val REQ_EXTEND = 2002
        private const val REQ_CANCEL = 2003
    }
}
