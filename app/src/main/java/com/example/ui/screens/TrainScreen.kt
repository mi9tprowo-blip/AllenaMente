package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CognitivePillar
import com.example.data.model.GAMES_CATALOG
import com.example.data.model.GameDefinition
import com.example.data.model.TrainingSession
import com.example.data.model.UserProfile
import com.example.engine.GuidedProgramProgress
import com.example.engine.GuidedProgramType
import com.example.ui.components.GameMiniTrendSparkline
import com.example.ui.components.GroupedListItem
import com.example.ui.components.ListGroup
import com.example.ui.components.MainTabScaffold
import com.example.ui.components.PillarShapeIcon
import com.example.ui.components.ProfileAvatarButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatTile
import com.example.ui.components.pillarColor
import com.example.ui.components.pillarIcon

/**
 * "Allenati": the game library. Before, the catalog opened with three large promo cards (14-day
 * program, tournament, favourites routine) above the search, then split games into "Extra Bonus" and
 * "Core Suite". Now: search + filters first, special modes as one compact row, games grouped by
 * pillar. Detail and launch options live in a bottom sheet.
 */
@Composable
fun TrainScreen(
    profile: UserProfile,
    sessions: List<TrainingSession>,
    favoriteGameIds: List<String>,
    programProgress: GuidedProgramProgress,
    onSelectProgram: (GuidedProgramType) -> Unit,
    onLaunchProgramDay: (GuidedProgramProgress) -> Unit,
    onToggleFavorite: (gameId: String) -> Unit,
    onLaunchFavoriteCircuit: (gameIds: List<String>) -> Unit,
    onOpenWeeklyTournament: () -> Unit,
    onLaunchMicroSpark: () -> Unit,
    onLaunchGame: (gameId: String, level: Int, zenMode: Boolean) -> Unit,
    onLaunchPractice: (gameId: String, level: Int) -> Unit,
    onShareDuelChallenge: (gameId: String, level: Int) -> Unit,
    onOpenProfile: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var pillarFilter by rememberSaveable { mutableStateOf<CognitivePillar?>(null) }
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    var detailGameId by rememberSaveable { mutableStateOf<String?>(null) }
    var showPrograms by rememberSaveable { mutableStateOf(false) }
    val favorites = remember(favoriteGameIds) { favoriteGameIds.toSet() }

    val filtered = remember(query, pillarFilter, favoritesOnly, favorites) {
        val q = query.trim().lowercase()
        GAMES_CATALOG.filter { g ->
            (!favoritesOnly || g.id in favorites) &&
                (pillarFilter == null || g.pillar == pillarFilter) &&
                (q.isEmpty() || g.titleIt.lowercase().contains(q) || g.shortDescIt.lowercase().contains(q) ||
                    g.pillar.titleIt.lowercase().contains(q))
        }
    }
    val groupedGames = remember(filtered) { filtered.groupBy { it.pillar } }
    val browsing = query.isBlank() && pillarFilter == null && !favoritesOnly

    MainTabScaffold(
        title = "Allenati",
        subtitle = "${GAMES_CATALOG.size} giochi · 4 pilastri",
        actions = { ProfileAvatarButton(profile.displayName, onOpenProfile) }
    ) {
        item(key = "search") {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Cerca un gioco") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, contentDescription = "Cancella ricerca") }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedBorderColor = Color.Transparent
                ),
                modifier = Modifier.fillMaxWidth().testTag("catalog_search_input")
            )
        }

        item(key = "filters") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = favoritesOnly,
                        onClick = { favoritesOnly = !favoritesOnly },
                        leadingIcon = {
                            Icon(
                                if (favoritesOnly) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = null,
                                modifier = Modifier.size(FilterChipDefaults.IconSize)
                            )
                        },
                        label = { Text("Preferiti") },
                        modifier = Modifier.testTag("filter_favorites_chip")
                    )
                }
                items(CognitivePillar.entries) { p ->
                    FilterChip(
                        selected = pillarFilter == p,
                        onClick = { pillarFilter = if (pillarFilter == p) null else p },
                        leadingIcon = {
                            Icon(pillarIcon(p), contentDescription = null, tint = pillarColor(p), modifier = Modifier.size(FilterChipDefaults.IconSize))
                        },
                        label = { Text(p.titleIt) }
                    )
                }
            }
        }

        if (browsing) {
            item(key = "modes") {
                val pillars = com.example.ui.theme.LocalPillarColors.current
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(com.example.ui.theme.BentoTokens.GridSpacing)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(com.example.ui.theme.BentoTokens.GridSpacing)
                    ) {
                        ModeCard(
                            icon = Icons.Rounded.CalendarMonth,
                            accent = MaterialTheme.colorScheme.primary,
                            title = "Percorso",
                            subtitle = if (programProgress.isFinished) "Completato" else "Giorno ${programProgress.currentDayNumber}/14",
                            badge = if (programProgress.isFinished) "Fatto" else "14 gg",
                            watermark = androidx.compose.material3.MaterialShapes.Cookie4Sided,
                            onClick = { showPrograms = true },
                            modifier = Modifier.weight(1f).testTag("guided_program_card")
                        )
                        ModeCard(
                            icon = Icons.Rounded.EmojiEvents,
                            accent = pillars.logic,
                            title = "Torneo",
                            subtitle = "Sfida settimanale",
                            badge = "Live",
                            watermark = androidx.compose.material3.MaterialShapes.SoftBurst,
                            onClick = onOpenWeeklyTournament,
                            modifier = Modifier.weight(1f).testTag("catalog_weekly_tournament_card")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(com.example.ui.theme.BentoTokens.GridSpacing)
                    ) {
                        ModeCard(
                            icon = Icons.Rounded.Bolt,
                            accent = pillars.reflex,
                            title = "Sfida lampo",
                            subtitle = "Un gioco rapido",
                            badge = "60 s",
                            watermark = androidx.compose.material3.MaterialShapes.Sunny,
                            onClick = onLaunchMicroSpark,
                            modifier = Modifier.weight(1f)
                        )
                        if (favoriteGameIds.isNotEmpty()) {
                            ModeCard(
                                icon = Icons.Rounded.Star,
                                accent = pillars.empathy,
                                title = "Preferiti",
                                subtitle = "${favoriteGameIds.size} giochi in fila",
                                badge = "Pronto",
                                watermark = androidx.compose.material3.MaterialShapes.Heart,
                                onClick = { onLaunchFavoriteCircuit(favoriteGameIds) },
                                modifier = Modifier.weight(1f).testTag("favorites_routine_banner")
                            )
                        } else {
                            ModeCard(
                                icon = Icons.Rounded.StarBorder,
                                accent = pillars.memory,
                                title = "Preferiti",
                                subtitle = "Tocca ★ sui giochi",
                                badge = "0",
                                watermark = androidx.compose.material3.MaterialShapes.Clover4Leaf,
                                onClick = { favoritesOnly = true },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item(key = "empty") {
                Text(
                    text = if (favoritesOnly && favorites.isEmpty()) {
                        "Non hai ancora preferiti. Apri un gioco e tocca la stella."
                    } else {
                        "Nessun gioco corrisponde alla ricerca."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp, horizontal = 4.dp)
                )
            }
        }

        groupedGames.forEach { (pillar, games) ->
            item(key = "h_${pillar.name}") { SectionHeader("${pillar.titleIt} · ${games.size}") }
            item(key = "g_${pillar.name}") {
                ListGroup {
                    games.forEachIndexed { i, game ->
                        GroupedListItem(
                            index = i,
                            count = games.size,
                            headline = game.titleIt,
                            supporting = game.shortDescIt,
                            leading = { PillarShapeIcon(game.pillar) },
                            trailing = {
                                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Surface(
                                        shape = CircleShape,
                                        color = pillarColor(game.pillar).copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            "Liv. ${profile.unlockedLevelFor(game.id)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = pillarColor(game.pillar),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    if (game.id in favorites) {
                                        Icon(Icons.Rounded.Star, contentDescription = "Preferito", tint = pillarColor(game.pillar), modifier = Modifier.size(16.dp))
                                    }
                                }
                            },
                            onClick = { detailGameId = game.id },
                            modifier = Modifier.testTag("game_card_${game.id}")
                        )
                    }
                }
            }
        }
    }

    detailGameId?.let { id ->
        val game = GAMES_CATALOG.firstOrNull { it.id == id }
        if (game != null) {
            GameDetailSheet(
                game = game,
                profile = profile,
                sessions = sessions,
                isFavorite = id in favorites,
                onToggleFavorite = { onToggleFavorite(id) },
                onDismiss = { detailGameId = null },
                onPlay = { lv, zen -> detailGameId = null; onLaunchGame(id, lv, zen) },
                onPractice = { lv -> detailGameId = null; onLaunchPractice(id, lv) },
                onChallenge = { lv -> detailGameId = null; onShareDuelChallenge(id, lv) }
            )
        }
    }

    if (showPrograms) {
        ProgramSheet(
            progress = programProgress,
            onSelect = onSelectProgram,
            onStart = { showPrograms = false; onLaunchProgramDay(programProgress) },
            onDismiss = { showPrograms = false }
        )
    }
}

@Composable
private fun ModeCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    badge: String,
    watermark: androidx.graphics.shapes.RoundedPolygon,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = com.example.ui.theme.LocalStyleTokens.current.isDark
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val reduceMotion = com.example.ui.theme.LocalReduceMotion.current
    val scale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) com.example.ui.theme.BentoTokens.TilePressScale else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "mode_bento_scale"
    )
    Surface(
        shape = androidx.compose.foundation.shape.RoundedCornerShape(com.example.ui.theme.BentoTokens.TileCornerRadius),
        color = com.example.ui.theme.BentoTokens.tileFill(accent, isDark),
        border = androidx.compose.foundation.BorderStroke(
            com.example.ui.theme.BentoTokens.TileBorderWidth,
            com.example.ui.theme.BentoTokens.tileBorder(accent, active = false)
        ),
        modifier = modifier
            .height(122.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(),
                    onClick = onClick
                )
        ) {
            val shape = com.example.ui.components.rememberPolygonShape(watermark)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(84.dp)
                    .graphicsLayer {
                        translationX = 18.dp.toPx()
                        translationY = (-16).dp.toPx()
                    }
                    .background(com.example.ui.theme.BentoTokens.watermarkFill(accent, isDark), shape = shape)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(shape = CircleShape, color = accent, modifier = Modifier.size(34.dp)) {
                        Icon(
                            icon,
                            contentDescription = null,
                            tint = com.example.ui.components.onAccent(accent),
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = if (isDark) 0.55f else 0.85f)
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(Modifier.height(18.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun GameDetailSheet(
    game: GameDefinition,
    profile: UserProfile,
    sessions: List<TrainingSession>,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onDismiss: () -> Unit,
    onPlay: (level: Int, zen: Boolean) -> Unit,
    onPractice: (level: Int) -> Unit,
    onChallenge: (level: Int) -> Unit
) {
    val accent = pillarColor(game.pillar)
    val unlocked = profile.unlockedLevelFor(game.id)
    var level by remember(game.id, unlocked) { mutableIntStateOf(unlocked) }
    var zen by remember(game.id) { mutableStateOf(profile.zenFlowMode && game.supportsZenMode) }
    val history = remember(sessions, game.id) { sessions.filter { it.gameId == game.id } }
    val best = history.maxOfOrNull { it.score }
    val avgAcc = if (history.isEmpty()) null else history.map { it.accuracyPercent }.average().toInt()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberBottomSheetState(initialValue = SheetValue.Hidden)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                PillarShapeIcon(game.pillar, size = 64.dp, filled = true)
                Column(Modifier.weight(1f)) {
                    Text(game.pillar.titleIt, style = MaterialTheme.typography.labelLarge, color = accent)
                    Text(game.titleIt, style = MaterialTheme.typography.headlineSmallEmphasized, color = MaterialTheme.colorScheme.onSurface)
                }
                IconButton(onClick = onToggleFavorite, modifier = Modifier.testTag("sheet_favorite_toggle")) {
                    Icon(
                        if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = if (isFavorite) "Rimuovi dai preferiti" else "Aggiungi ai preferiti",
                        tint = if (isFavorite) accent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(game.microTutorialIt, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile(best?.let { "$it" } ?: "—", "Record", Modifier.weight(1f), accent)
                StatTile(avgAcc?.let { "$it%" } ?: "—", "Precisione", Modifier.weight(1f), accent)
                StatTile("${history.size}", "Partite", Modifier.weight(1f), accent)
            }
            if (history.size >= 2) {
                GameMiniTrendSparkline(scores = history.take(8).reversed().map { it.score }, accent = accent)
            }

            // Level stepper (replaces a 100-step slider that was hard to hit precisely).
            Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Livello $level", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Sbloccati fino al $unlocked",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledIconButton(onClick = { level = (level - 1).coerceAtLeast(1) }, enabled = level > 1) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Livello precedente")
                    }
                    Spacer(Modifier.width(8.dp))
                    FilledIconButton(onClick = { level = (level + 1).coerceAtMost(unlocked) }, enabled = level < unlocked) {
                        Icon(Icons.Rounded.Add, contentDescription = "Livello successivo")
                    }
                }
            }

            if (game.supportsZenMode) {
                Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.SelfImprovement, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(Modifier.weight(1f)) {
                            Text("Senza timer", style = MaterialTheme.typography.titleMedium)
                            Text("Gioca con calma, senza tempo", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = zen, onCheckedChange = { zen = it })
                    }
                }
            }

            Button(
                onClick = { onPlay(level, zen) },
                shapes = ButtonDefaults.shapes(),
                contentPadding = ButtonDefaults.MediumContentPadding,
                modifier = Modifier.fillMaxWidth().height(ButtonDefaults.MediumContainerHeight).testTag("launch_selected_game_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(ButtonDefaults.MediumIconSize))
                Spacer(Modifier.width(ButtonDefaults.MediumIconSpacing))
                Text("Gioca", style = MaterialTheme.typography.titleMedium)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton(onClick = { onPractice(level) }, modifier = Modifier.testTag("launch_practice_game_button")) {
                    Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Prova senza punteggio")
                }
                TextButton(onClick = { onChallenge(level) }) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sfida un amico")
                }
            }
        }
    }
}

@Composable
private fun ProgramSheet(
    progress: GuidedProgramProgress,
    onSelect: (GuidedProgramType) -> Unit,
    onStart: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Percorso di 14 giorni", style = MaterialTheme.typography.headlineSmallEmphasized)
            Text(
                "Un gioco al giorno scelto per un obiettivo. Puoi cambiare percorso quando vuoi.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            ListGroup {
                val all = GuidedProgramType.entries
                all.forEachIndexed { i, p ->
                    val selected = progress.program == p
                    GroupedListItem(
                        index = i,
                        count = all.size,
                        headline = p.titleIt,
                        supporting = p.subtitleIt,
                        containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        trailing = {
                            if (selected) Icon(Icons.Rounded.Check, contentDescription = "Selezionato", tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        },
                        onClick = { onSelect(p) }
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Giorno ${progress.currentDayNumber} di 14 · ${progress.program.gameTitleForDay(progress.currentDayNumber)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium
                )
                LinearWavyProgressIndicator(progress = { progress.completedDays / 14f }, modifier = Modifier.fillMaxWidth())
            }
            Button(
                onClick = onStart,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth().height(ButtonDefaults.MediumContainerHeight).testTag("launch_guided_program_button")
            ) {
                Text(if (progress.isFinished) "Ripeti l'ultimo giorno" else "Gioca il giorno ${progress.currentDayNumber}", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
