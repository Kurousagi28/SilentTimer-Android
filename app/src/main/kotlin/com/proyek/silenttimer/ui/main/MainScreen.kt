package com.proyek.silenttimer.ui.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.proyek.silenttimer.domain.DurationCalculator
import com.proyek.silenttimer.domain.PresetDuration
import com.proyek.silenttimer.domain.SilenceMode
import com.proyek.silenttimer.domain.SystemAudioProfile
import com.proyek.silenttimer.domain.TimerPresets
import com.proyek.silenttimer.domain.TimerState
import com.proyek.silenttimer.ui.theme.BannerAmberBgDark
import com.proyek.silenttimer.ui.theme.BannerAmberBgLight
import com.proyek.silenttimer.ui.theme.StatusNormalGreen
import com.proyek.silenttimer.ui.theme.StatusNormalGreenDark
import com.proyek.silenttimer.ui.theme.StatusVibrateAmber
import com.proyek.silenttimer.ui.theme.StatusVibrateAmberDark
import java.time.LocalTime

data class SilentTimerUiState(
    val timerState: TimerState = TimerState(),
    val selectedMode: SilenceMode = SilenceMode.VIBRATE,
    val systemAudioProfile: SystemAudioProfile = SystemAudioProfile.NORMAL,
    val nowMillis: Long = System.currentTimeMillis(),
    val hasDndPermission: Boolean = false,
    val hasNotificationPermission: Boolean = true,
    val restoreTargetLabel: String = "Suara Normal",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SilentTimerScreen(
    uiState: SilentTimerUiState,
    snackbarHostState: SnackbarHostState,
    onSelectMode: (SilenceMode) -> Unit,
    onStartPreset: (PresetDuration) -> Unit,
    onStartUntilClock: (hour: Int, minute: Int) -> Unit,
    onExtend15Min: () -> Unit,
    onCancelAndRestore: () -> Unit,
    onOpenDndSettings: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
) {
    var showTimePicker by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            HeaderSection(audioProfile = uiState.systemAudioProfile)

            if (uiState.selectedMode == SilenceMode.DND_SILENT && !uiState.hasDndPermission) {
                PermissionCard(
                    title = "Izin Akses Jangan Ganggu Diperlukan",
                    description = "Aktifkan satu kali agar SilentTimer bisa masuk mode Senyap Total dan mengembalikan suara otomatis.",
                    actionLabel = "Buka Pengaturan",
                    icon = Icons.Rounded.Settings,
                    onActionClick = onOpenDndSettings,
                )
            } else if (!uiState.hasNotificationPermission) {
                PermissionCard(
                    title = "Aktifkan Notifikasi Hitung Mundur",
                    description = "Supaya sisa waktu dan tombol +15 menit tetap terlihat di panel notifikasi saat aplikasi ditutup.",
                    actionLabel = "Izinkan",
                    icon = Icons.Rounded.NotificationsActive,
                    onActionClick = onRequestNotificationPermission,
                )
            }

            HeroStatusCard(uiState = uiState)

            ModeSelectorSection(
                selectedMode = uiState.selectedMode,
                isTimerActive = uiState.timerState.isActive,
                onSelectMode = onSelectMode,
            )

            AnimatedContent(
                targetState = uiState.timerState.isActive,
                label = "controls_transition",
            ) { isActive ->
                if (isActive) {
                    ActiveActionControls(
                        onExtend15Min = onExtend15Min,
                        onCancelAndRestore = onCancelAndRestore,
                    )
                } else {
                    IdleDurationControls(
                        presets = TimerPresets.defaults,
                        onStartPreset = onStartPreset,
                        onOpenTimePicker = { showTimePicker = true },
                    )
                }
            }

            QuickTileTipCard()

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showTimePicker) {
        EndTimePickerDialog(
            onDismiss = { showTimePicker = false },
            onConfirm = { hour, minute ->
                showTimePicker = false
                onStartUntilClock(hour, minute)
            },
        )
    }
}

@Composable
private fun HeaderSection(audioProfile: SystemAudioProfile) {
    val isDark = isSystemInDarkTheme()
    val (statusColor, statusIcon) = when (audioProfile) {
        SystemAudioProfile.NORMAL ->
            (if (isDark) StatusNormalGreenDark else StatusNormalGreen) to Icons.AutoMirrored.Rounded.VolumeUp
        SystemAudioProfile.VIBRATE ->
            (if (isDark) StatusVibrateAmberDark else StatusVibrateAmber) to Icons.Rounded.Vibration
        SystemAudioProfile.SILENT_DND ->
            MaterialTheme.colorScheme.primary to Icons.Rounded.DoNotDisturbOn
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Text(
                text = "SilentTimer",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Senyap sementara, kembali otomatis",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Surface(
            shape = CircleShape,
            color = statusColor.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.28f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = audioProfile.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = statusColor,
                )
            }
        }
    }
}

@Composable
private fun PermissionCard(
    title: String,
    description: String,
    actionLabel: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onActionClick: () -> Unit,
) {
    val isDark = isSystemInDarkTheme()
    val bgColor = if (isDark) BannerAmberBgDark else BannerAmberBgLight
    val accentColor = if (isDark) StatusVibrateAmberDark else StatusVibrateAmber

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = bgColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FilledTonalButton(
                onClick = onActionClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = accentColor.copy(alpha = 0.18f),
                    contentColor = accentColor,
                ),
            ) {
                Text(text = actionLabel)
            }
        }
    }
}

@Composable
private fun HeroStatusCard(uiState: SilentTimerUiState) {
    val timer = uiState.timerState
    val remaining = if (timer.isActive) {
        DurationCalculator.remainingMillis(timer.endTimeMillis, uiState.nowMillis)
    } else {
        0L
    }
    val targetProgress = if (timer.isActive) {
        DurationCalculator.progressFraction(remaining, timer.totalDurationMillis)
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 450),
        label = "countdown_ring",
    )

    val ringTrackColor = MaterialTheme.colorScheme.surfaceVariant
    val ringProgressColor = MaterialTheme.colorScheme.primary

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (timer.isActive) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(220.dp),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 14.dp.toPx()
                        drawArc(
                            color = ringTrackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = ringProgressColor,
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = timer.silenceMode.shortLabel.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = DurationCalculator.formatCountdown(remaining),
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Selesai ${DurationCalculator.formatClockTime(timer.endTimeMillis)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                ) {
                    Text(
                        text = "Otomatis kembali ke ${uiState.restoreTargetLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (uiState.selectedMode == SilenceMode.VIBRATE) {
                            Icons.Rounded.Vibration
                        } else {
                            Icons.Rounded.NotificationsOff
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(38.dp),
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Senyapkan HP Tanpa Lupa",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = uiState.selectedMode.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun ModeSelectorSection(
    selectedMode: SilenceMode,
    isTimerActive: Boolean,
    onSelectMode: (SilenceMode) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = if (isTimerActive) "Mode Aktif (ketuk untuk ganti)" else "Pilih Mode Senyap",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                SilenceMode.entries.forEach { mode ->
                    val isSelected = mode == selectedMode
                    val bgColor = if (isSelected) {
                        MaterialTheme.colorScheme.surface
                    } else {
                        Color.Transparent
                    }
                    val contentColor = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectMode(mode) },
                        shape = RoundedCornerShape(12.dp),
                        color = bgColor,
                        shadowElevation = if (isSelected) 1.dp else 0.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = if (mode == SilenceMode.VIBRATE) {
                                    Icons.Rounded.Vibration
                                } else {
                                    Icons.Rounded.DoNotDisturbOn
                                },
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = contentColor,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IdleDurationControls(
    presets: List<PresetDuration>,
    onStartPreset: (PresetDuration) -> Unit,
    onOpenTimePicker: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Mulai Cepat",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        val rows = presets.chunked(2)
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                pair.forEach { preset ->
                    PresetDurationTile(
                        preset = preset,
                        modifier = Modifier.weight(1f),
                        onClick = { onStartPreset(preset) },
                    )
                }
            }
        }

        OutlinedButton(
            onClick = onOpenTimePicker,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Pilih Jam Selesai Sendiri",
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun PresetDurationTile(
    preset: PresetDuration,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier
            .height(74.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = preset.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Ketuk mulai",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun ActiveActionControls(
    onExtend15Min: () -> Unit,
    onCancelAndRestore: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = onCancelAndRestore,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp),
            contentPadding = PaddingValues(horizontal = 20.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Kembalikan Suara Sekarang",
                style = MaterialTheme.typography.labelLarge,
            )
        }

        FilledTonalButton(
            onClick = onExtend15Min,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Perpanjang +15 Menit",
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
private fun QuickTileTipCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
    ) {
        Text(
            text = "Tips: Kamu juga bisa menambahkan tombol SilentTimer di Panel Cepat (Quick Settings) bagian atas HP untuk menyalakan mode senyap 1 jam tanpa membuka aplikasi.",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EndTimePickerDialog(
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit,
) {
    val defaultTime = remember { LocalTime.now().plusHours(1) }
    val pickerState = rememberTimePickerState(
        initialHour = defaultTime.hour,
        initialMinute = defaultTime.minute,
        is24Hour = true,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Suara kembali pukul berapa?",
                style = MaterialTheme.typography.titleMedium,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TimePicker(state = pickerState)
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(pickerState.hour, pickerState.minute) },
                shape = RoundedCornerShape(12.dp),
            ) {
                Text("Mulai Senyap")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        },
    )
}
