package com.proyek.silenttimer

import android.Manifest
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.proyek.silenttimer.domain.DurationCalculator
import com.proyek.silenttimer.domain.SilenceMode
import com.proyek.silenttimer.domain.TimerPresets
import com.proyek.silenttimer.system.AudioApplyResult
import com.proyek.silenttimer.system.SilentTimerController
import com.proyek.silenttimer.ui.main.SilentTimerScreen
import com.proyek.silenttimer.ui.main.SilentTimerUiState
import com.proyek.silenttimer.ui.theme.SilentTimerTheme
import java.time.ZonedDateTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var controller: SilentTimerController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        controller = SilentTimerController(this)
        controller.notificationHelper.ensureChannels()
        controller.reconcileState()

        setContent {
            SilentTimerTheme {
                val snackbarHostState = remember { SnackbarHostState() }
                val coroutineScope = rememberCoroutineScope()
                val lifecycleOwner = LocalLifecycleOwner.current

                var timerState by remember { mutableStateOf(controller.store.loadState()) }
                var selectedMode by remember {
                    mutableStateOf(
                        if (timerState.isActive) {
                            timerState.silenceMode
                        } else {
                            controller.store.getPreferredMode()
                        },
                    )
                }
                var audioProfile by remember {
                    mutableStateOf(controller.audioHelper.getCurrentAudioProfile())
                }
                var hasDndAccess by remember {
                    mutableStateOf(controller.audioHelper.hasDndPolicyAccess())
                }
                var hasNotifPermission by remember {
                    mutableStateOf(controller.notificationHelper.hasNotificationPermission())
                }
                var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

                fun refreshAll() {
                    controller.reconcileState()
                    val loaded = controller.store.loadState()
                    timerState = loaded
                    if (loaded.isActive) {
                        selectedMode = loaded.silenceMode
                    }
                    audioProfile = controller.audioHelper.getCurrentAudioProfile()
                    hasDndAccess = controller.audioHelper.hasDndPolicyAccess()
                    hasNotifPermission = controller.notificationHelper.hasNotificationPermission()
                    nowMillis = System.currentTimeMillis()
                }

                val notifPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission(),
                ) { granted ->
                    hasNotifPermission = granted
                    if (granted && timerState.isActive) {
                        controller.notificationHelper.showActiveCountdown(timerState)
                    }
                }

                // Refresh when returning from Android Settings or background
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            refreshAll()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)

                    val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
                        val loaded = controller.store.loadState()
                        timerState = loaded
                        if (loaded.isActive) {
                            selectedMode = loaded.silenceMode
                        }
                        audioProfile = controller.audioHelper.getCurrentAudioProfile()
                        nowMillis = System.currentTimeMillis()
                    }
                    controller.store.registerListener(prefListener)

                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                        controller.store.unregisterListener(prefListener)
                    }
                }

                // Live 1-second UI ticker while countdown is active
                LaunchedEffect(timerState.isActive, timerState.endTimeMillis) {
                    while (timerState.isActive) {
                        nowMillis = System.currentTimeMillis()
                        if (nowMillis >= timerState.endTimeMillis) {
                            controller.onAlarmExpired()
                            refreshAll()
                            break
                        }
                        delay(500L)
                    }
                }

                fun handleStartResult(result: AudioApplyResult, endTimeMillis: Long, mode: SilenceMode) {
                    when (result) {
                        AudioApplyResult.Success -> {
                            refreshAll()
                            val endClock = DurationCalculator.formatClockTime(endTimeMillis)
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("${mode.label} aktif sampai pukul $endClock")
                            }
                        }
                        AudioApplyResult.NeedsDndPermission -> {
                            hasDndAccess = false
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Izinkan Akses Jangan Ganggu terlebih dahulu.")
                            }
                            openDndPolicySettings()
                        }
                        is AudioApplyResult.Error -> {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(result.message)
                            }
                        }
                    }
                }

                val uiState = SilentTimerUiState(
                    timerState = timerState,
                    selectedMode = selectedMode,
                    systemAudioProfile = audioProfile,
                    nowMillis = nowMillis,
                    hasDndPermission = hasDndAccess,
                    hasNotificationPermission = hasNotifPermission,
                    restoreTargetLabel = controller.audioHelper.describeRestoreTarget(
                        timerState.previousAudioState,
                    ),
                )

                SilentTimerScreen(
                    uiState = uiState,
                    snackbarHostState = snackbarHostState,
                    onSelectMode = { mode ->
                        selectedMode = mode
                        controller.store.setPreferredMode(mode)
                        if (timerState.isActive && timerState.silenceMode != mode) {
                            val result = controller.startTimerUntil(
                                endTimeMillis = timerState.endTimeMillis,
                                mode = mode,
                            )
                            handleStartResult(result, timerState.endTimeMillis, mode)
                        }
                    },
                    onStartPreset = { preset ->
                        val now = System.currentTimeMillis()
                        val end = DurationCalculator.computeTargetEndTimeMillis(now, preset.millis)
                        val result = controller.startTimerUntil(
                            endTimeMillis = end,
                            mode = selectedMode,
                            nowMillis = now,
                        )
                        handleStartResult(result, end, selectedMode)
                    },
                    onStartUntilClock = { hour, minute ->
                        val now = ZonedDateTime.now()
                        val end = DurationCalculator.computeEndTimeForClockTime(now, hour, minute)
                        val result = controller.startTimerUntil(
                            endTimeMillis = end,
                            mode = selectedMode,
                            nowMillis = now.toInstant().toEpochMilli(),
                        )
                        handleStartResult(result, end, selectedMode)
                    },
                    onExtend15Min = {
                        if (controller.extendTimer(TimerPresets.EXTEND_15_MIN_MILLIS)) {
                            refreshAll()
                            val endClock = DurationCalculator.formatClockTime(timerState.endTimeMillis)
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar("Diperpanjang +15 menit (selesai $endClock)")
                            }
                        }
                    },
                    onCancelAndRestore = {
                        controller.cancelAndRestore(showRestoredNotification = false)
                        refreshAll()
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Suara HP dikembalikan ke ${audioProfile.label}")
                        }
                    },
                    onOpenDndSettings = { openDndPolicySettings() },
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                )
            }
        }
    }

    private fun openDndPolicySettings() {
        runCatching {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        }
    }
}
