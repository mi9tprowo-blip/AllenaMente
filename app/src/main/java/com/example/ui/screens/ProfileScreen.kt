package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.AppTheme
import com.example.data.model.MascotType
import com.example.data.model.UserProfile
import com.example.engine.FocusSoundscape
import com.example.engine.ReminderHelper
import com.example.engine.SoundSynthEngine
import com.example.ui.components.GroupedListItem
import com.example.ui.components.ListGroup
import com.example.ui.components.ListIcon
import com.example.ui.components.SectionHeader
import com.example.ui.components.SubScreenScaffold
import com.example.ui.components.rememberPolygonShape
import com.example.ui.theme.GenerationalPreset
import com.example.ui.theme.ThemeMode

private enum class ProfilePage(val title: String) {
    APPEARANCE("Aspetto"),
    SOUND("Suoni e vibrazione"),
    TRAINING("Allenamento e promemoria"),
    PRIVACY("Privacy e dati")
}

/**
 * Profilo e impostazioni as a full screen with categories. It replaces a single bottom sheet that
 * mixed the account, 12 badges, 4 palettes, 7 mascots, presets, 5 toggles, reminder times, GDPR
 * tools and account deletion in one scroll. Badges now live in Progressi.
 */
@Composable
fun ProfileScreen(
    profile: UserProfile,
    userEmail: String?,
    isCloudSynced: Boolean,
    themeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    useDynamicColor: Boolean,
    onToggleDynamicColor: (Boolean) -> Unit,
    generationalPreset: GenerationalPreset,
    onSelectGenerationalPreset: (GenerationalPreset) -> Unit,
    selectedSoundscape: FocusSoundscape,
    onSelectSoundscape: (FocusSoundscape) -> Unit,
    onBack: () -> Unit,
    onSelectTheme: (AppTheme) -> Unit,
    onSelectMascot: (MascotType) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    hapticsEnabled: Boolean,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleZenMode: (Boolean) -> Unit,
    onToggleReminder: (Boolean) -> Unit,
    onSelectReminderTime: (hour: Int, minute: Int) -> Unit,
    analyticsEnabled: Boolean,
    onToggleAnalytics: (Boolean) -> Unit,
    onOpenTutorial: () -> Unit,
    onOpenFeedback: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    onExportGdprJson: () -> Unit,
    onImportOfflineJson: (String) -> Unit = {},
    onConfirmFullReset: () -> Unit,
    onSignOut: () -> Unit
) {
    var pageName by rememberSaveable { mutableStateOf<String?>(null) }
    val page = pageName?.let { ProfilePage.valueOf(it) }
    BackHandler { if (page != null) pageName = null else onBack() }
    val motion = MaterialTheme.motionScheme

    AnimatedContent(
        targetState = page,
        transitionSpec = {
            val forward = targetState != null
            (fadeIn(motion.defaultEffectsSpec()) + slideInHorizontally(motion.defaultSpatialSpec()) { if (forward) it / 6 else -it / 6 })
                .togetherWith(fadeOut(motion.fastEffectsSpec()) + slideOutHorizontally(motion.defaultSpatialSpec()) { if (forward) -it / 6 else it / 6 })
        },
        label = "profile_pages",
        // Full-screen destination outside the main Scaffold: it must handle system bars itself.
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .safeDrawingPadding()
    ) { current ->
        when (current) {
            null -> SubScreenScaffold(title = "Profilo", onBack = onBack) {
                item { AccountCard(profile, userEmail, isCloudSynced, onSignOut) }
                item { SectionHeader("Preferenze") }
                item {
                    val rows = listOf(
                        Triple(ProfilePage.APPEARANCE, Icons.Rounded.Palette, "${themeMode.labelIt} · ${profile.themeEnum().labelIt}"),
                        Triple(ProfilePage.SOUND, Icons.AutoMirrored.Rounded.VolumeUp, if (profile.soundEnabled) "Audio attivo" else "Audio disattivato"),
                        Triple(
                            ProfilePage.TRAINING,
                            Icons.Rounded.FitnessCenter,
                            if (profile.reminderEnabled) "Promemoria alle %02d:%02d".format(profile.reminderHour, profile.reminderMinute) else "Nessun promemoria"
                        )
                    )
                    ListGroup {
                        rows.forEachIndexed { i, (p, icon, sub) ->
                            GroupedListItem(
                                index = i, count = rows.size, headline = p.title, supporting = sub,
                                leading = { ListIcon(icon) }, showChevron = true, onClick = { pageName = p.name },
                                modifier = Modifier.testTag("profile_row_${p.name.lowercase()}")
                            )
                        }
                    }
                }
                item { SectionHeader("Aiuto") }
                item {
                    ListGroup {
                        GroupedListItem(
                            index = 0, count = 2, headline = "Guida rapida", supporting = "Come funziona AllenaMente",
                            leading = { ListIcon(Icons.AutoMirrored.Rounded.HelpOutline) }, onClick = onOpenTutorial,
                            modifier = Modifier.testTag("settings_tutorial_button")
                        )
                        GroupedListItem(
                            index = 1, count = 2, headline = "Invia un feedback", supporting = "Segnala un problema o un'idea",
                            leading = { ListIcon(Icons.Rounded.Feedback) }, onClick = onOpenFeedback
                        )
                    }
                }
                item { SectionHeader("Privacy") }
                item {
                    ListGroup {
                        GroupedListItem(
                            index = 0, count = 1, headline = ProfilePage.PRIVACY.title,
                            supporting = "Statistiche, esportazione, cancellazione",
                            leading = { ListIcon(Icons.Rounded.Shield) }, showChevron = true,
                            onClick = { pageName = ProfilePage.PRIVACY.name }
                        )
                    }
                }
            }

            ProfilePage.APPEARANCE -> SubScreenScaffold(title = current.title, onBack = { pageName = null }) {
                item { SectionHeader("Tema") }
                item {
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().testTag("settings_theme_mode_selector")) {
                        ThemeMode.entries.forEachIndexed { i, mode ->
                            SegmentedButton(
                                selected = themeMode == mode,
                                onClick = { onSelectThemeMode(mode) },
                                shape = SegmentedButtonDefaults.itemShape(i, ThemeMode.entries.size),
                                modifier = Modifier.testTag("theme_mode_${mode.name}")
                            ) { Text(mode.labelIt) }
                        }
                    }
                }
                item { SectionHeader("Stile") }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    item {
                        ListGroup {
                            ToggleRow(
                                index = 0,
                                count = 1,
                                icon = Icons.Rounded.Palette,
                                title = androidx.compose.ui.res.stringResource(com.example.R.string.dynamic_color_title),
                                subtitle = androidx.compose.ui.res.stringResource(com.example.R.string.dynamic_color_subtitle),
                                checked = useDynamicColor,
                                onCheckedChange = onToggleDynamicColor,
                                tag = "settings_dynamic_color_toggle"
                            )
                        }
                    }
                }
                item {
                    val themes = AppTheme.entries
                    ListGroup {
                        themes.forEachIndexed { i, theme ->
                            val selected = !useDynamicColor && profile.themeEnum() == theme
                            GroupedListItem(
                                index = i, count = themes.size, headline = theme.labelIt, supporting = theme.subtitleIt,
                                containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                                trailing = {
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = selected,
                                        enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) + androidx.compose.animation.scaleIn(MaterialTheme.motionScheme.fastSpatialSpec()),
                                        exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) + androidx.compose.animation.scaleOut(MaterialTheme.motionScheme.fastSpatialSpec())
                                    ) {
                                        Icon(Icons.Rounded.Check, contentDescription = "Selezionato")
                                    }
                                },
                                onClick = { onSelectTheme(theme) },
                                modifier = Modifier.testTag("theme_option_${theme.name}")
                            )
                        }
                    }
                }
                item { SectionHeader("Leggibilità") }
                item {
                    ChipRow {
                        GenerationalPreset.entries.forEach { preset ->
                            FilterChip(
                                selected = generationalPreset == preset,
                                onClick = { onSelectGenerationalPreset(preset) },
                                label = { Text(preset.labelIt) },
                                modifier = Modifier.testTag("preset_chip_${preset.name}")
                            )
                        }
                    }
                }
                item { Hint(generationalPreset.subtitleIt) }
            }

            ProfilePage.SOUND -> SubScreenScaffold(title = current.title, onBack = { pageName = null }) {
                item {
                    ListGroup {
                        ToggleRow(0, 2, Icons.AutoMirrored.Rounded.VolumeUp, "Suoni", "Effetti durante i giochi", profile.soundEnabled, onToggleSound)
                        ToggleRow(1, 2, Icons.Rounded.Vibration, "Vibrazione", "Leggero impulso su risposte e traguardi", hapticsEnabled, onToggleHaptics, "settings_haptics_toggle")
                    }
                }
                if (profile.soundEnabled) {
                    item { SectionHeader("Sottofondo durante il gioco") }
                    item {
                        ChipRow {
                            FocusSoundscape.entries.forEach { s ->
                                FilterChip(selected = selectedSoundscape == s, onClick = { onSelectSoundscape(s) }, label = { Text(s.labelIt) })
                            }
                        }
                    }
                    item { SectionHeader("Mascotte e suono di vittoria") }
                    item {
                        val isCurrentlyDark = com.example.ui.theme.LocalStyleTokens.current.isDark
                        ChipRow {
                            MascotType.entries.forEach { m ->
                                FilterChip(
                                    selected = profile.mascotEnum() == m,
                                    onClick = {
                                        onSelectMascot(m)
                                        SoundSynthEngine.playMascotSignature(m, profile.soundEnabled, isCurrentlyDark)
                                    },
                                    label = { Text(m.labelIt) }
                                )
                            }
                        }
                    }
                }
            }

            ProfilePage.TRAINING -> SubScreenScaffold(title = current.title, onBack = { pageName = null }) {
                item {
                    val context = LocalContext.current
                    val autoAdvance by com.example.engine.TrainingPreferencesStore.autoAdvance.collectAsStateWithLifecycle()
                    ListGroup {
                        ToggleRow(
                            0, 2, Icons.Rounded.SelfImprovement,
                            androidx.compose.ui.res.stringResource(com.example.R.string.profile_zen_title),
                            androidx.compose.ui.res.stringResource(com.example.R.string.profile_zen_subtitle),
                            profile.zenFlowMode, onToggleZenMode
                        )
                        ToggleRow(
                            1, 2, Icons.Rounded.Schedule,
                            androidx.compose.ui.res.stringResource(com.example.R.string.auto_advance_title),
                            androidx.compose.ui.res.stringResource(com.example.R.string.auto_advance_subtitle),
                            autoAdvance,
                            onCheckedChange = { enabled ->
                                com.example.engine.TrainingPreferencesStore.setAutoAdvance(context, enabled)
                            },
                            tag = "settings_auto_advance_toggle"
                        )
                    }
                }
                item { ReminderSection(profile, onToggleReminder, onSelectReminderTime) }
                item { WeeklySummaryScheduleSection(profile) }
            }

            ProfilePage.PRIVACY -> SubScreenScaffold(title = current.title, onBack = { pageName = null }) {
                item {
                    ListGroup {
                        ToggleRow(
                            0, 1, Icons.Rounded.QueryStats,
                            androidx.compose.ui.res.stringResource(com.example.R.string.profile_analytics_title),
                            androidx.compose.ui.res.stringResource(com.example.R.string.profile_analytics_subtitle),
                            analyticsEnabled, onToggleAnalytics, "settings_analytics_toggle"
                        )
                    }
                }
                item {
                    val context = LocalContext.current
                    val importLauncher = rememberLauncherForActivityResult(
                        ActivityResultContracts.OpenDocument()
                    ) { uri ->
                        if (uri != null) {
                            val raw = runCatching {
                                context.contentResolver.openInputStream(uri)?.use { stream ->
                                    stream.bufferedReader(Charsets.UTF_8).readText()
                                }
                            }.getOrNull()
                            onImportOfflineJson(raw.orEmpty())
                        }
                    }
                    val itemCount = if (!isCloudSynced) 3 else 2
                    ListGroup {
                        GroupedListItem(
                            index = 0, count = itemCount, headline = "Informativa privacy", leading = { ListIcon(Icons.Rounded.Policy) },
                            showChevron = true, onClick = onOpenPrivacyPolicy, modifier = Modifier.testTag("settings_privacy_policy_button")
                        )
                        GroupedListItem(
                            index = 1, count = itemCount,
                            headline = androidx.compose.ui.res.stringResource(com.example.R.string.profile_export_data),
                            supporting = androidx.compose.ui.res.stringResource(com.example.R.string.profile_export_subtitle),
                            leading = { ListIcon(Icons.Rounded.Download) }, onClick = onExportGdprJson,
                            modifier = Modifier.testTag("gdpr_export_button")
                        )
                        if (!isCloudSynced) {
                            GroupedListItem(
                                index = 2, count = itemCount,
                                headline = androidx.compose.ui.res.stringResource(com.example.R.string.offline_import_title),
                                supporting = androidx.compose.ui.res.stringResource(com.example.R.string.offline_import_subtitle),
                                leading = { ListIcon(Icons.Rounded.Download) },
                                onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                                modifier = Modifier.testTag("offline_import_backup_button")
                            )
                        }
                    }
                }
                item { DeleteAccountRow(onConfirmFullReset) }
            }
        }
    }
}

@Composable
private fun AccountCard(profile: UserProfile, userEmail: String?, isCloudSynced: Boolean, onSignOut: () -> Unit) {
    val isDark = com.example.ui.theme.LocalStyleTokens.current.isDark
    Surface(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(com.example.ui.theme.BentoTokens.HeroCornerRadius),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = androidx.compose.foundation.BorderStroke(
            com.example.ui.theme.BentoTokens.TileBorderWidth,
            MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.35f else 0.25f)
        ),
        modifier = Modifier.fillMaxWidth().testTag("profile_summary_card")
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(Modifier.size(64.dp).clip(rememberPolygonShape(MaterialShapes.Cookie9Sided)), contentAlignment = Alignment.Center) {
                    Surface(color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxSize()) {}
                    Text(
                        profile.displayName.trim().firstOrNull()?.uppercase() ?: "?",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            profile.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            shape = androidx.compose.foundation.shape.CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = if (isDark) 0.55f else 0.85f)
                        ) {
                            Text(
                                text = if (isCloudSynced) "Cloud" else "Offline",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = if (isCloudSynced) userEmail ?: "Account Google" else "Progressi salvati solo su questo telefono",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                    )
                }
            }
            if (isCloudSynced) {
                TextButton(onClick = onSignOut, modifier = Modifier.testTag("settings_sign_out_button")) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Esci dall'account")
                }
            } else {
                // Offline mode used to show a permanent banner on every tab; the way back to Google
                // sign-in now lives here.
                Button(
                    onClick = onSignOut,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth().testTag("provisional_mode_exit_button")
                ) {
                    Text("Accedi con Google per salvare nel cloud")
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    index: Int,
    count: Int,
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String? = null
) {
    GroupedListItem(
        index = index, count = count, headline = title, supporting = subtitle,
        leading = { ListIcon(icon) },
        trailing = { Switch(checked = checked, onCheckedChange = null, modifier = if (tag != null) Modifier.testTag(tag) else Modifier) },
        onClick = { onCheckedChange(!checked) },
        modifier = Modifier.semantics {
            role = androidx.compose.ui.semantics.Role.Switch
            stateDescription = if (checked) "Attivo" else "Disattivo"
        }
    )
}

@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { content() }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp))
}

@Composable
private fun ReminderSection(
    profile: UserProfile,
    onToggleReminder: (Boolean) -> Unit,
    onSelectReminderTime: (Int, Int) -> Unit
) {
    val context = LocalContext.current
    var permissionDenied by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }

    fun enable() {
        permissionDenied = false
        onToggleReminder(true)
        ReminderHelper.syncUserContext(context, profile.displayName, profile.currentStreak)
        ReminderHelper.scheduleDailyReminder(context, profile.reminderHour, profile.reminderMinute)
        ReminderHelper.showReminderConfirmation(context, profile.reminderHour, profile.reminderMinute)
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) enable() else {
            permissionDenied = true
            onToggleReminder(false)
            ReminderHelper.cancelDailyReminder(context)
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(com.example.ui.theme.BentoTokens.GridSpacing),
        modifier = Modifier.animateContentSize(MaterialTheme.motionScheme.fastSpatialSpec())
    ) {
        ListGroup {
            ToggleRow(
                0, 1, Icons.Rounded.NotificationsActive, "Promemoria giornaliero",
                "Non arriva se hai già giocato quel giorno", profile.reminderEnabled,
                onCheckedChange = { want ->
                    when {
                        !want -> {
                            permissionDenied = false
                            onToggleReminder(false)
                            ReminderHelper.cancelDailyReminder(context)
                        }
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED ->
                            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        else -> enable()
                    }
                },
                tag = "settings_reminder_toggle"
            )
        }
        if (permissionDenied) {
            Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(com.example.ui.theme.BentoTokens.TileCornerRadius),
                color = MaterialTheme.colorScheme.errorContainer,
                border = androidx.compose.foundation.BorderStroke(
                    com.example.ui.theme.BentoTokens.TileBorderWidth,
                    MaterialTheme.colorScheme.error.copy(alpha = 0.35f)
                ),
                modifier = Modifier.fillMaxWidth().testTag("reminder_permission_denied_banner")
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Le notifiche sono bloccate per AllenaMente.", color = MaterialTheme.colorScheme.onErrorContainer)
                    TextButton(onClick = { ReminderHelper.openSystemNotificationSettings(context) }, modifier = Modifier.testTag("open_notification_settings_button")) {
                        Text("Apri impostazioni notifiche")
                    }
                }
            }
        }
        if (profile.reminderEnabled) {
            SectionHeader("Orario")
            val isPreset = ReminderHelper.PRESET_TIMES.any { (h, m) -> profile.reminderHour == h && profile.reminderMinute == m }
            ChipRow {
                ReminderHelper.PRESET_TIMES.forEach { (h, m) ->
                    FilterChip(
                        selected = profile.reminderHour == h && profile.reminderMinute == m,
                        onClick = { onSelectReminderTime(h, m); ReminderHelper.scheduleDailyReminder(context, h, m) },
                        label = { Text("%02d:%02d".format(h, m)) },
                        modifier = Modifier.testTag("reminder_time_${h}_$m")
                    )
                }
                FilterChip(
                    selected = !isPreset,
                    onClick = { showPicker = true },
                    leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    label = { Text(if (isPreset) "Altro" else "%02d:%02d".format(profile.reminderHour, profile.reminderMinute)) },
                    modifier = Modifier.testTag("reminder_custom_time_chip")
                )
            }
        }
    }

    if (showPicker) {
        val state = rememberTimePickerState(profile.reminderHour.coerceIn(0, 23), profile.reminderMinute.coerceIn(0, 59), is24Hour = true)
        AlertDialog(
            onDismissRequest = { showPicker = false },
            shape = androidx.compose.foundation.shape.RoundedCornerShape(com.example.ui.theme.BentoTokens.HeroCornerRadius),
            modifier = Modifier.testTag("reminder_custom_time_dialog"),
            title = { Text("Orario del promemoria") },
            text = { TimePicker(state = state) },
            confirmButton = {
                Button(onClick = {
                    showPicker = false
                    onSelectReminderTime(state.hour, state.minute)
                    ReminderHelper.scheduleDailyReminder(context, state.hour, state.minute)
                }, shapes = ButtonDefaults.shapes(), modifier = Modifier.testTag("reminder_custom_time_confirm")) { Text("Salva") }
            },
            dismissButton = { TextButton(onClick = { showPicker = false }) { Text("Annulla") } }
        )
    }
}

@Composable
private fun WeeklySummaryScheduleSection(profile: UserProfile) {
    val context = LocalContext.current
    val weeklyDay by com.example.engine.TrainingPreferencesStore.weeklyDay.collectAsStateWithLifecycle()
    val weeklyHour by com.example.engine.TrainingPreferencesStore.weeklyHour.collectAsStateWithLifecycle()
    val weeklyMinute by com.example.engine.TrainingPreferencesStore.weeklyMinute.collectAsStateWithLifecycle()

    val dayLabels = mapOf(
        java.util.Calendar.FRIDAY to androidx.compose.ui.res.stringResource(com.example.R.string.weekly_day_fri),
        java.util.Calendar.SATURDAY to androidx.compose.ui.res.stringResource(com.example.R.string.weekly_day_sat),
        java.util.Calendar.SUNDAY to androidx.compose.ui.res.stringResource(com.example.R.string.weekly_day_sun),
        java.util.Calendar.MONDAY to androidx.compose.ui.res.stringResource(com.example.R.string.weekly_day_mon)
    )

    Column(
        verticalArrangement = Arrangement.spacedBy(com.example.ui.theme.BentoTokens.GridSpacing)
    ) {
        SectionHeader(androidx.compose.ui.res.stringResource(com.example.R.string.weekly_schedule_title))
        Hint(androidx.compose.ui.res.stringResource(com.example.R.string.weekly_schedule_subtitle))
        ChipRow {
            com.example.engine.TrainingPreferencesStore.WEEKLY_DAY_OPTIONS.forEach { day ->
                val label = dayLabels[day] ?: ""
                FilterChip(
                    selected = weeklyDay == day,
                    onClick = {
                        com.example.engine.TrainingPreferencesStore.setWeeklySchedule(context, day, weeklyHour, weeklyMinute)
                        if (profile.reminderEnabled) {
                            ReminderHelper.scheduleWeeklySummary(
                                context,
                                androidx.work.ExistingPeriodicWorkPolicy.UPDATE,
                                day,
                                weeklyHour,
                                weeklyMinute
                            )
                        }
                    },
                    label = { Text(label) },
                    modifier = Modifier.testTag("weekly_day_chip_$day")
                )
            }
        }
        ChipRow {
            com.example.engine.TrainingPreferencesStore.WEEKLY_TIME_PRESETS.forEach { (h, m) ->
                FilterChip(
                    selected = weeklyHour == h && weeklyMinute == m,
                    onClick = {
                        com.example.engine.TrainingPreferencesStore.setWeeklySchedule(context, weeklyDay, h, m)
                        if (profile.reminderEnabled) {
                            ReminderHelper.scheduleWeeklySummary(
                                context,
                                androidx.work.ExistingPeriodicWorkPolicy.UPDATE,
                                weeklyDay,
                                h,
                                m
                            )
                        }
                    },
                    label = { Text("%02d:%02d".format(h, m)) },
                    modifier = Modifier.testTag("weekly_time_chip_${h}_$m")
                )
            }
        }
    }
}

@Composable
private fun DeleteAccountRow(onConfirmFullReset: () -> Unit) {
    var step by remember { mutableIntStateOf(0) }
    ListGroup {
        GroupedListItem(
            index = 0, count = 1, headline = "Elimina tutti i dati",
            supporting = "Cancella profilo, livelli e partite. Non si può annullare.",
            leading = { ListIcon(Icons.Rounded.DeleteForever, tint = MaterialTheme.colorScheme.error) },
            onClick = { step = 1 },
            modifier = Modifier.testTag("gdpr_delete_button")
        )
    }
    if (step > 0) {
        AlertDialog(
            onDismissRequest = { step = 0 },
            shape = androidx.compose.foundation.shape.RoundedCornerShape(com.example.ui.theme.BentoTokens.HeroCornerRadius),
            icon = { Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text(if (step == 1) "Eliminare tutti i dati?" else "Confermi l'eliminazione?") },
            text = {
                Text(
                    if (step == 1) "Verranno cancellati profilo, livelli sbloccati, serie e tutte le partite salvate."
                    else "È definitivo: i dati non potranno essere recuperati e verrai disconnesso."
                )
            },
            confirmButton = {
                if (step == 1) {
                    TextButton(onClick = { step = 2 }) { Text("Continua", color = MaterialTheme.colorScheme.error) }
                } else {
                    Button(
                        onClick = { step = 0; onConfirmFullReset() },
                        shapes = ButtonDefaults.shapes(),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error, contentColor = MaterialTheme.colorScheme.onError)
                    ) { Text("Elimina tutto") }
                }
            },
            dismissButton = { TextButton(onClick = { step = 0 }) { Text("Annulla") } }
        )
    }
}
