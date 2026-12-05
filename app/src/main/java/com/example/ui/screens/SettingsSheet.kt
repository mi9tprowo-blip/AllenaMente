package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import com.example.R
import com.example.data.model.AppTheme
import com.example.data.model.MascotType
import com.example.data.model.UserProfile
import com.example.engine.AchievementBadge
import com.example.engine.FocusSoundscape
import com.example.engine.ReminderHelper
import com.example.engine.SoundSynthEngine
import com.example.ui.components.ProfileBadgesSection
import com.example.ui.theme.GenerationalPreset
import com.example.ui.theme.ThemeMode

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsBottomSheet(
    profile: UserProfile,
    userEmail: String?,
    badges: List<AchievementBadge> = emptyList(),
    isCloudSynced: Boolean = true,
    themeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    generationalPreset: GenerationalPreset,
    onSelectGenerationalPreset: (GenerationalPreset) -> Unit,
    selectedSoundscape: FocusSoundscape,
    onSelectSoundscape: (FocusSoundscape) -> Unit,
    onDismiss: () -> Unit,
    onSelectTheme: (AppTheme) -> Unit,
    onSelectMascot: (MascotType) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    hapticsEnabled: Boolean = true,
    onToggleHaptics: (Boolean) -> Unit = {},
    onToggleZenMode: (Boolean) -> Unit,
    onToggleReminder: (Boolean) -> Unit,
    onSelectReminderTime: (hour: Int, minute: Int) -> Unit = { _, _ -> },
    analyticsEnabled: Boolean = true,
    onToggleAnalytics: (Boolean) -> Unit = {},
    onOpenTutorial: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onExportGdprJson: () -> Unit,
    onConfirmFullReset: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var deleteConfirmStep by remember { mutableIntStateOf(0) } // 0=none, 1=step1, 2=step2 final
    var showCustomTimePicker by remember { mutableStateOf(false) }
    var notificationPermissionDenied by remember { mutableStateOf(false) }
    var testNotificationFeedback by remember { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            notificationPermissionDenied = false
            onToggleReminder(true)
            ReminderHelper.syncUserContext(context, profile.displayName, profile.currentStreak)
            ReminderHelper.scheduleDailyReminder(context, profile.reminderHour, profile.reminderMinute)
            ReminderHelper.showReminderConfirmation(context, profile.reminderHour, profile.reminderMinute)
        } else {
            notificationPermissionDenied = true
            onToggleReminder(false)
            ReminderHelper.cancelDailyReminder(context)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Profilo & Impostazioni",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Google Account Cloud Sync & Profile Summary Card
            val unlockedBadgeCount = remember(badges) { badges.count { it.unlocked } }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_summary_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(38.dp), tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text(profile.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(
                                    text = userEmail ?: "Account Google connesso (Sync Cloud attivo)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        TextButton(
                            onClick = onSignOut,
                            modifier = Modifier.testTag("settings_sign_out_button")
                        ) {
                            Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Esci")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProfileMiniStatChip(
                            label = "Serie",
                            value = "${profile.currentStreak} gg",
                            modifier = Modifier.weight(1f)
                        )
                        ProfileMiniStatChip(
                            label = "Velocità",
                            value = "${profile.speedIndex} pt",
                            modifier = Modifier.weight(1f)
                        )
                        ProfileMiniStatChip(
                            label = "Badge",
                            value = "$unlockedBadgeCount/${badges.size}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Visual Badge System stored in Firestore
            if (badges.isNotEmpty()) {
                ProfileBadgesSection(
                    badges = badges,
                    isCloudSynced = isCloudSynced
                )
            }

            HorizontalDivider()

            // Global Light / Dark / System Mode Manager
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Modalità Tema Globale", style = MaterialTheme.typography.titleMedium)
            }

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_theme_mode_selector")
            ) {
                ThemeMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = themeMode == mode,
                        onClick = { onSelectThemeMode(mode) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = ThemeMode.entries.size),
                        modifier = Modifier.testTag("theme_mode_${mode.name}")
                    ) {
                        Text(mode.labelIt)
                    }
                }
            }

            HorizontalDivider()

            // 4 Visual Themes (each adapts cleanly to Light & Dark)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Palette Visiva (4 Stili)", style = MaterialTheme.typography.titleMedium)
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppTheme.entries.forEach { theme ->
                    val selected = profile.themeEnum() == theme
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            if (selected) 2.dp else 1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = selected,
                                role = Role.RadioButton,
                                onClick = { onSelectTheme(theme) }
                            )
                            .testTag("theme_option_${theme.name}")
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(
                                text = theme.labelIt,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = theme.subtitleIt,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            // 7 Mascots + Live Sound Preview
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Mascotte & Firma Sonora (7 Profili)", style = MaterialTheme.typography.titleMedium)
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MascotType.entries.forEach { mascot ->
                    FilterChip(
                        selected = profile.mascotEnum() == mascot,
                        onClick = {
                            onSelectMascot(mascot)
                            SoundSynthEngine.playMascotSignature(
                                mascot = mascot,
                                enabled = profile.soundEnabled,
                                nightCalm = profile.themeEnum() == AppTheme.OBSIDIAN_DARK
                            )
                        },
                        label = { Text("${mascot.labelIt} • ${mascot.soundLabelIt}") }
                    )
                }
            }

            // Idea #8: Generational Profile Preset (Students, Workers, Over-65 Senior)
            HorizontalDivider()
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AccessibilityNew, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Profilo Generazionale & Leggibilità", style = MaterialTheme.typography.titleMedium)
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GenerationalPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = generationalPreset == preset,
                        onClick = { onSelectGenerationalPreset(preset) },
                        label = { Text(preset.labelIt) },
                        modifier = Modifier.testTag("preset_chip_${preset.name}")
                    )
                }
            }
            Text(
                text = generationalPreset.subtitleIt,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider()

            // Audio, Focus Soundscape, Flusso Zen & Reminder Toggles
            SettingsToggleRow(
                icon = Icons.Rounded.VolumeUp,
                title = "Audio Sintetizzato",
                subtitle = if (themeMode == ThemeMode.DARK || profile.themeEnum() == AppTheme.OBSIDIAN_DARK) {
                    "Filtro Night Calm (-3dB) attivo"
                } else {
                    "Sintesi PCM nativa a zero asset"
                },
                checked = profile.soundEnabled,
                onCheckedChange = onToggleSound
            )

            if (profile.soundEnabled) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Text("Paesaggio Sonoro Focus (Offline)", style = MaterialTheme.typography.titleSmall)
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FocusSoundscape.entries.forEach { scape ->
                        FilterChip(
                            selected = selectedSoundscape == scape,
                            onClick = { onSelectSoundscape(scape) },
                            label = { Text(scape.labelIt) }
                        )
                    }
                }
            }

            SettingsToggleRow(
                icon = Icons.Rounded.Vibration,
                title = "Feedback Tattile (Vibrazione)",
                subtitle = "Impulsi leggeri su risposte corrette, errori e traguardi",
                checked = hapticsEnabled,
                onCheckedChange = onToggleHaptics,
                switchTag = "settings_haptics_toggle"
            )

            SettingsToggleRow(
                icon = Icons.Rounded.SelfImprovement,
                title = "Flusso Zen (Senza Timer)",
                subtitle = "Rimuove la pressione temporale su puzzle spaziali e logici",
                checked = profile.zenFlowMode,
                onCheckedChange = onToggleZenMode
            )

            SettingsToggleRow(
                icon = Icons.Rounded.NotificationsActive,
                title = "Promemoria Quotidiano (WorkManager)",
                subtitle = "Notifica automatica alle %02d:%02d • salta se hai già giocato oggi".format(profile.reminderHour, profile.reminderMinute),
                checked = profile.reminderEnabled,
                onCheckedChange = { wantEnable ->
                    testNotificationFeedback = null
                    if (!wantEnable) {
                        notificationPermissionDenied = false
                        onToggleReminder(false)
                        ReminderHelper.cancelDailyReminder(context)
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val hasPerm = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPerm) {
                            notificationPermissionDenied = false
                            onToggleReminder(true)
                            ReminderHelper.syncUserContext(context, profile.displayName, profile.currentStreak)
                            ReminderHelper.scheduleDailyReminder(context, profile.reminderHour, profile.reminderMinute)
                            ReminderHelper.showReminderConfirmation(context, profile.reminderHour, profile.reminderMinute)
                        } else {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    } else {
                        notificationPermissionDenied = false
                        onToggleReminder(true)
                        ReminderHelper.syncUserContext(context, profile.displayName, profile.currentStreak)
                        ReminderHelper.scheduleDailyReminder(context, profile.reminderHour, profile.reminderMinute)
                        ReminderHelper.showReminderConfirmation(context, profile.reminderHour, profile.reminderMinute)
                    }
                },
                switchTag = "settings_reminder_toggle"
            )

            if (notificationPermissionDenied) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reminder_permission_denied_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Permesso notifiche negato. Abilitalo dalle impostazioni di Android per ricevere i promemoria quotidiani.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        OutlinedButton(
                            onClick = { ReminderHelper.openSystemNotificationSettings(context) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_notification_settings_button")
                        ) {
                            Text("Apri Impostazioni Notifiche")
                        }
                    }
                }
            }

            if (profile.reminderEnabled) {
                val isPresetSelected = ReminderHelper.PRESET_TIMES.any { (h, m) ->
                    profile.reminderHour == h && profile.reminderMinute == m
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReminderHelper.PRESET_TIMES.forEach { (h, m) ->
                        val isSelected = profile.reminderHour == h && profile.reminderMinute == m
                        val label = "%02d:%02d".format(h, m)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                onSelectReminderTime(h, m)
                                ReminderHelper.scheduleDailyReminder(context, h, m)
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag("reminder_time_${h}_$m")
                        )
                    }
                    FilterChip(
                        selected = !isPresetSelected,
                        onClick = { showCustomTimePicker = true },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = {
                            Text(
                                if (!isPresetSelected) {
                                    "Orario: %02d:%02d".format(profile.reminderHour, profile.reminderMinute)
                                } else {
                                    "Altro orario"
                                }
                            )
                        },
                        modifier = Modifier.testTag("reminder_custom_time_chip")
                    )
                }

                OutlinedButton(
                    onClick = {
                        val sent = ReminderHelper.showTestDailyNotification(
                            context = context,
                            displayName = profile.displayName,
                            currentStreak = profile.currentStreak
                        )
                        testNotificationFeedback = if (sent) {
                            "Notifica di prova inviata!"
                        } else {
                            "Abilita il permesso notifiche nelle impostazioni di sistema."
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("reminder_test_notification_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Invia Notifica di Prova")
                }

                if (testNotificationFeedback != null) {
                    Text(
                        text = testNotificationFeedback!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            HorizontalDivider()

            // GDPR & Play Store Compliance Controls
            Text("Guida, Privacy & GDPR", style = MaterialTheme.typography.titleMedium)

            SettingsToggleRow(
                icon = Icons.Rounded.QueryStats,
                title = stringResource(R.string.analytics_toggle_title),
                subtitle = stringResource(R.string.analytics_toggle_subtitle),
                checked = analyticsEnabled,
                onCheckedChange = onToggleAnalytics,
                switchTag = "settings_analytics_toggle"
            )

            OutlinedButton(
                onClick = onOpenTutorial,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_tutorial_button")
            ) {
                Icon(Icons.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Guida Rapida AllenaMente (4 Capitoli)")
            }

            OutlinedButton(
                onClick = onOpenPrivacyPolicy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_privacy_policy_button")
            ) {
                Icon(Icons.Rounded.Policy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.privacy_link_button))
            }

            OutlinedButton(
                onClick = onExportGdprJson,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("gdpr_export_button")
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Esporta Tutti i Dati (JSON GDPR)")
            }

            Button(
                onClick = { deleteConfirmStep = 1 },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("gdpr_delete_button")
            ) {
                Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Elimina Dati & Reset Account (2 Step)")
            }

            Spacer(Modifier.height(22.dp))
        }
    }

    // 2-Step GDPR Reset Confirmation Dialogs
    if (deleteConfirmStep == 1) {
        AlertDialog(
            onDismissRequest = { deleteConfirmStep = 0 },
            title = { Text("Eliminare tutti i dati? (Step 1/2)") },
            text = {
                Text("Questa operazione cancellerà il profilo, i livelli sbloccati, lo streak e tutte le sessioni salvate nel cloud Firestore.")
            },
            confirmButton = {
                TextButton(onClick = { deleteConfirmStep = 2 }) {
                    Text("Continua", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmStep = 0 }) { Text("Annulla") }
            }
        )
    } else if (deleteConfirmStep == 2) {
        AlertDialog(
            onDismissRequest = { deleteConfirmStep = 0 },
            title = { Text("Conferma Definitiva (Step 2/2)") },
            text = {
                Text("Azione irreversibile. Confermi l'eliminazione integrale dei tuoi dati e la disconnessione?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        deleteConfirmStep = 0
                        onConfirmFullReset()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Elimina Tutto")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmStep = 0 }) { Text("Annulla") }
            }
        )
    }

    if (showCustomTimePicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = profile.reminderHour.coerceIn(0, 23),
            initialMinute = profile.reminderMinute.coerceIn(0, 59),
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showCustomTimePicker = false },
            modifier = Modifier.testTag("reminder_custom_time_dialog"),
            title = { Text("Scegli Orario Promemoria") },
            text = {
                TimePicker(state = timePickerState)
            },
            confirmButton = {
                Button(
                    onClick = {
                        val h = timePickerState.hour
                        val m = timePickerState.minute
                        showCustomTimePicker = false
                        onSelectReminderTime(h, m)
                        ReminderHelper.scheduleDailyReminder(context, h, m)
                    },
                    modifier = Modifier.testTag("reminder_custom_time_confirm")
                ) {
                    Text("Salva Orario")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomTimePicker = false }) {
                    Text("Annulla")
                }
            }
        )
    }
}

@Composable
private fun SettingsToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            modifier = if (switchTag != null) Modifier.testTag(switchTag) else Modifier
        )
    }
}

@Composable
private fun ProfileMiniStatChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
