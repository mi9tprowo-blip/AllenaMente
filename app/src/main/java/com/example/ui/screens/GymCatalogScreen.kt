package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.LinearProgressIndicator
import com.example.data.model.CognitivePillar
import com.example.data.model.GAMES_CATALOG
import com.example.data.model.GameDefinition
import com.example.data.model.TrainingSession
import com.example.data.model.UserProfile
import com.example.engine.GuidedProgramProgress
import com.example.engine.GuidedProgramType
import androidx.compose.ui.graphics.Brush
import com.example.ui.components.AmbientAuraBackdrop
import com.example.ui.components.GameMiniTrendSparkline
import com.example.ui.components.ShimmerPrimaryButton
import com.example.ui.components.tactilePressScale
import com.example.ui.theme.LocalAdaptiveLayout
import com.example.ui.theme.LocalPillarColors
import com.example.ui.theme.LocalStyleTokens
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GymCatalogScreen(
    profile: UserProfile,
    sessions: List<TrainingSession>,
    favoriteGameIds: List<String>,
    programProgress: GuidedProgramProgress,
    onSelectProgram: (GuidedProgramType) -> Unit,
    onLaunchProgramDay: (GuidedProgramProgress) -> Unit,
    onToggleFavorite: (gameId: String) -> Unit,
    onLaunchFavoriteCircuit: (gameIds: List<String>) -> Unit,
    onOpenWeeklyTournament: () -> Unit,
    onLaunchGame: (gameId: String, level: Int, zenMode: Boolean) -> Unit,
    onLaunchPractice: (gameId: String, level: Int) -> Unit,
    onShareDuelChallenge: (gameId: String, level: Int) -> Unit
) {
    val pillars = LocalPillarColors.current
    val style = LocalStyleTokens.current
    val adaptive = LocalAdaptiveLayout.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedPillar by remember { mutableStateOf<CognitivePillar?>(null) }
    var showOnlyFavorites by remember { mutableStateOf(false) }
    var selectedGameForSheet by remember { mutableStateOf<GameDefinition?>(null) }
    val favoritesSet = remember(favoriteGameIds) { favoriteGameIds.toSet() }

    val filteredGames = remember(searchQuery, selectedPillar, showOnlyFavorites, favoritesSet) {
        GAMES_CATALOG.filter { game ->
            val matchesFav = !showOnlyFavorites || game.id in favoritesSet
            val matchesPillar = selectedPillar == null || game.pillar == selectedPillar
            val q = searchQuery.trim().lowercase()
            val matchesSearch = q.isEmpty() ||
                game.titleIt.lowercase().contains(q) ||
                game.shortDescIt.lowercase().contains(q) ||
                game.neuroTag.lowercase().contains(q)
            matchesFav && matchesPillar && matchesSearch
        }
    }

    val coreGames = remember(filteredGames) { filteredGames.filter { !it.bonusPremium } }
    val bonusGames = remember(filteredGames) { filteredGames.filter { it.bonusPremium } }
    val activeTabletGame = remember(selectedGameForSheet, filteredGames) {
        selectedGameForSheet ?: filteredGames.firstOrNull() ?: GAMES_CATALOG.first()
    }
    val gridColumns = adaptive.catalogColumns

    fun pillarColor(p: CognitivePillar): Color = when (p) {
        CognitivePillar.LOGIC -> pillars.logic
        CognitivePillar.MEMORY -> pillars.memory
        CognitivePillar.REFLEX -> pillars.reflex
        CognitivePillar.EMPATHY -> pillars.empathy
    }

    val catalogListPane: @Composable (Modifier) -> Unit = { listMod ->
    LazyColumn(
        modifier = listMod,
        contentPadding = PaddingValues(
            horizontal = if (adaptive.isTabletOrFoldable) 20.dp else 18.dp,
            vertical = 14.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Palestra Cognitiva",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${GAMES_CATALOG.size} giochi procedurali • 100 livelli ciascuno (${GAMES_CATALOG.size * 100} configurazioni)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Idea #8: 14-day Thematic Guided Programs Card (Studenti, Lavoratori, Over-65)
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(style.cardBorderWidth, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("guided_program_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Percorso 14 Giorni", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "Giorno ${programProgress.currentDayNumber}/14",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(GuidedProgramType.entries) { prog ->
                            FilterChip(
                                selected = programProgress.program == prog,
                                onClick = { onSelectProgram(prog) },
                                label = { Text(prog.titleIt, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Text(
                        text = "${programProgress.program.audienceIt} — ${programProgress.program.subtitleIt}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    LinearProgressIndicator(
                        progress = { programProgress.completedDays / 14f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                    )

                    Button(
                        onClick = { onLaunchProgramDay(programProgress) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("launch_guided_program_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (programProgress.isFinished) {
                                "Percorso completato! Ripeti oggi"
                            } else {
                                "Giorno ${programProgress.currentDayNumber}: ${programProgress.program.gameTitleForDay(programProgress.currentDayNumber)}"
                            }
                        )
                    }
                }
            }
        }

        // Idea #4: Weekly Fair-Seed Tournament Banner
        item {
            Card(
                onClick = onOpenWeeklyTournament,
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)),
                border = BorderStroke(style.cardBorderWidth, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("catalog_weekly_tournament_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = pillars.logic, modifier = Modifier.size(28.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Torneo Settimanale Fair-Seed & Gruppi",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Stesso identico schema per tutti • Sfida amici e famiglia senza pay-to-win",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Apri Torneo Fair-Seed", tint = MaterialTheme.colorScheme.onSecondaryContainer)
                }
            }
        }

        // Feature #5: Custom Favorite Routine Launcher Banner (when >= 1 favorite saved)
        if (favoriteGameIds.isNotEmpty()) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                    border = BorderStroke(style.cardBorderWidth, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("favorites_routine_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = pillars.logic, modifier = Modifier.size(26.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "La tua Routine Preferiti (${favoriteGameIds.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Gioca i tuoi esercizi preferiti in sequenza personalizzata",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Button(
                            onClick = { onLaunchFavoriteCircuit(favoriteGameIds) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("launch_favorites_routine_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Avvia")
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Cerca gioco o area cognitiva…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Pulisci ricerca")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("catalog_search_input")
            )
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedPillar == null && !showOnlyFavorites,
                        onClick = {
                            selectedPillar = null
                            showOnlyFavorites = false
                        },
                        label = { Text("Tutti (${GAMES_CATALOG.size})") }
                    )
                }
                item {
                    FilterChip(
                        selected = showOnlyFavorites,
                        onClick = { showOnlyFavorites = !showOnlyFavorites },
                        leadingIcon = {
                            Icon(
                                imageVector = if (showOnlyFavorites) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text("Preferiti (${favoriteGameIds.size})") },
                        modifier = Modifier.testTag("filter_favorites_chip")
                    )
                }
                items(CognitivePillar.entries) { pillar ->
                    FilterChip(
                        selected = selectedPillar == pillar,
                        onClick = { selectedPillar = if (selectedPillar == pillar) null else pillar },
                        label = { Text(pillar.titleIt) }
                    )
                }
            }
        }

        // Extra Bonus • Anteprima Premium section
        if (bonusGames.isNotEmpty()) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Icon(
                        Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Extra Bonus & Vita Quotidiana",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            items(bonusGames, key = { "bonus_${it.id}" }) { game ->
                val accent = pillarColor(game.pillar)
                val unlocked = profile.unlockedLevelFor(game.id)
                GameCatalogCard(
                    game = game,
                    unlockedLevel = unlocked,
                    accent = accent,
                    borderWidth = if (adaptive.useTwoPaneLayout && activeTabletGame.id == game.id) 2.dp else style.cardBorderWidth,
                    isBonusSpotlight = true,
                    isFavorite = game.id in favoritesSet,
                    onToggleFavorite = { onToggleFavorite(game.id) },
                    onClick = { selectedGameForSheet = game }
                )
            }
        }

        if (coreGames.isNotEmpty()) {
            item {
                Text(
                    text = "Core Suite (${coreGames.size} Esercizi)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            items(coreGames.chunked(gridColumns), key = { row -> row.joinToString("_") { it.id } }) { chunk ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    chunk.forEach { game ->
                        val isSelectedOnTablet = adaptive.useTwoPaneLayout && activeTabletGame.id == game.id
                        GameCatalogCard(
                            game = game,
                            unlockedLevel = profile.unlockedLevelFor(game.id),
                            accent = pillarColor(game.pillar),
                            borderWidth = if (isSelectedOnTablet) 2.dp else style.cardBorderWidth,
                            isBonusSpotlight = isSelectedOnTablet,
                            isFavorite = game.id in favoritesSet,
                            onToggleFavorite = { onToggleFavorite(game.id) },
                            onClick = { selectedGameForSheet = game },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(gridColumns - chunk.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientAuraBackdrop()
        if (adaptive.useTwoPaneLayout) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("catalog_tablet_list_detail"),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                catalogListPane(Modifier.weight(1.4f).fillMaxHeight())
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(style.cardBorderWidth, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (style.cardBorderWidth > 1.dp) 0.dp else 3.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(top = 14.dp, end = 20.dp, bottom = 14.dp)
                        .testTag("tablet_game_detail_pane")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 16.dp)
                    ) {
                        GamePreLaunchDetailContent(
                            game = activeTabletGame,
                            profile = profile,
                            sessions = sessions,
                            accent = pillarColor(activeTabletGame.pillar),
                            favoriteAccent = pillars.logic,
                            isFav = activeTabletGame.id in favoritesSet,
                            onToggleFavorite = { onToggleFavorite(activeTabletGame.id) },
                            onLaunchGame = { lv, zen -> onLaunchGame(activeTabletGame.id, lv, zen) },
                            onLaunchPractice = { lv -> onLaunchPractice(activeTabletGame.id, lv) },
                            onShareDuelChallenge = { lv -> onShareDuelChallenge(activeTabletGame.id, lv) }
                        )
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                catalogListPane(
                    Modifier
                        .fillMaxWidth()
                        .widthIn(max = 860.dp)
                        .fillMaxHeight()
                )
            }
        }
    }

    if (!adaptive.useTwoPaneLayout) {
        // Feature #2: Rich Pre-Game Detail Sheet on phones & Medium screens
        val game = selectedGameForSheet
        if (game != null) {
            ModalBottomSheet(onDismissRequest = { selectedGameForSheet = null }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 10.dp)
                ) {
                    GamePreLaunchDetailContent(
                        game = game,
                        profile = profile,
                        sessions = sessions,
                        accent = pillarColor(game.pillar),
                        favoriteAccent = pillars.logic,
                        isFav = game.id in favoritesSet,
                        onToggleFavorite = { onToggleFavorite(game.id) },
                        onLaunchGame = { lv, zen ->
                            selectedGameForSheet = null
                            onLaunchGame(game.id, lv, zen)
                        },
                        onLaunchPractice = { lv ->
                            selectedGameForSheet = null
                            onLaunchPractice(game.id, lv)
                        },
                        onShareDuelChallenge = { lv ->
                            selectedGameForSheet = null
                            onShareDuelChallenge(game.id, lv)
                        }
                    )
                    Spacer(Modifier.height(14.dp))
                }
            }
        }
    }
}

@Composable
private fun GamePreLaunchDetailContent(
    game: GameDefinition,
    profile: UserProfile,
    sessions: List<TrainingSession>,
    accent: Color,
    favoriteAccent: Color,
    isFav: Boolean,
    onToggleFavorite: () -> Unit,
    onLaunchGame: (level: Int, zenMode: Boolean) -> Unit,
    onLaunchPractice: (level: Int) -> Unit,
    onShareDuelChallenge: (level: Int) -> Unit
) {
    val unlocked = profile.unlockedLevelFor(game.id)
    var chosenLevel by remember(game.id, unlocked) { mutableFloatStateOf(unlocked.toFloat()) }
    var localZen by remember(game.id, profile.zenFlowMode) { mutableStateOf(profile.zenFlowMode && game.supportsZenMode) }
    val gameHistory = remember(sessions, game.id) {
        sessions.filter { it.gameId == game.id }
    }
    val personalBest = remember(gameHistory) { gameHistory.maxOfOrNull { it.score } ?: 0 }
    val avgAcc = remember(gameHistory) {
        if (gameHistory.isEmpty()) 0 else gameHistory.map { it.accuracyPercent }.average().toInt()
    }
    val recentScoresAsc = remember(gameHistory) {
        gameHistory.take(8).reversed().map { it.score }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = accent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "${game.pillar.titleIt.uppercase()} • ${game.neuroTag}",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("sheet_favorite_toggle")
                    ) {
                        Icon(
                            imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = if (isFav) "Rimuovi dai preferiti" else "Aggiungi ai preferiti",
                            tint = if (isFav) favoriteAccent else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = game.titleIt,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = game.microTutorialIt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                // Per-Game Personal Stats + Mini Trend Chart
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PreGameStatPill("Record", if (personalBest > 0) "$personalBest pt" else "—", accent, Modifier.weight(1f))
                    PreGameStatPill("Media Acc.", if (gameHistory.isNotEmpty()) "$avgAcc%" else "—", accent, Modifier.weight(1f))
                    PreGameStatPill("Partite", "${gameHistory.size}", accent, Modifier.weight(1f))
                }

                if (recentScoresAsc.size >= 2) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "Trend ultime ${recentScoresAsc.size} partite",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            GameMiniTrendSparkline(scores = recentScoresAsc, accent = accent)
                        }
                    }
                }

                // Level slider (1..100, highlights unlocked progression)
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Livello Procedurale",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Lv. ${chosenLevel.roundToInt()} / 100 (sbloccato: $unlocked)",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent
                        )
                    }
                    Slider(
                        value = chosenLevel,
                        onValueChange = { chosenLevel = it },
                        valueRange = 1f..maxOf(unlocked, 5).coerceAtMost(100).toFloat(),
                        steps = (maxOf(unlocked, 5).coerceAtMost(100) - 2).coerceAtLeast(0)
                    )
                }

                if (game.supportsZenMode) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.SelfImprovement, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Column {
                                    Text("Flusso Zen (Senza Timer)", style = MaterialTheme.typography.titleSmall)
                                    Text("Gioca senza pressione temporale", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Switch(checked = localZen, onCheckedChange = { localZen = it })
                        }
                    }
                }

                ShimmerPrimaryButton(
                    onClick = { onLaunchGame(chosenLevel.roundToInt(), localZen) },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("launch_selected_game_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Avvia Allenamento", style = MaterialTheme.typography.labelLarge)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onLaunchPractice(chosenLevel.roundToInt()) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("launch_practice_game_button")
                    ) {
                        Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Prova Pratica", maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = { onShareDuelChallenge(chosenLevel.roundToInt()) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sfida 1v1", maxLines = 1)
                    }
                }
            }
}

@Composable
private fun PreGameStatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun GameCatalogCard(
    game: GameDefinition,
    unlockedLevel: Int,
    accent: Color,
    borderWidth: androidx.compose.ui.unit.Dp,
    isBonusSpotlight: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    Card(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            borderWidth,
            if (isBonusSpotlight) accent.copy(alpha = 0.58f) else MaterialTheme.colorScheme.outlineVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (borderWidth > 1.dp) 0.dp else 2.dp),
        modifier = modifier
            .tactilePressScale(interactionSource, pressedScale = 0.965f)
            .testTag("game_card_${game.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            accent.copy(alpha = if (isBonusSpotlight) 0.13f else 0.05f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .background(accent.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = game.pillar.shortIt,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Lv.$unlockedLevel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("favorite_toggle_${game.id}")
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = if (isFavorite) "Rimuovi ${game.titleIt} dai preferiti" else "Aggiungi ${game.titleIt} ai preferiti",
                            tint = if (isFavorite) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Text(
                text = game.titleIt,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = game.shortDescIt,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (game.supportsZenMode) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Rounded.SelfImprovement,
                        contentDescription = "Supporta Flusso Zen",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Flusso Zen",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
