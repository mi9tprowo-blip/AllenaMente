package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.UserProfile
import com.example.engine.DuelLinkCodec
import com.example.engine.WeeklyTournamentEngine
import com.example.engine.WeeklyTournamentSpec
import com.example.ui.theme.LocalPillarColors

/**
 * Idea #4: Weekly Fair-Seed Tournament & Friends/Family Group Challenge Sheet.
 * Everyone solves the exact same Mulberry32 puzzle seed (zero pay-to-win) and can compare
 * transparent score slips with friends or family groups.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeeklyTournamentSheet(
    profile: UserProfile,
    onLaunchTournamentGame: (WeeklyTournamentSpec) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val pillars = LocalPillarColors.current
    val weekKey = remember { WeeklyTournamentEngine.currentWeekKey() }
    var groupCodeInput by remember { mutableStateOf(WeeklyTournamentEngine.getCustomGroupCode(context)) }
    var activeGroupCode by remember { mutableStateOf(groupCodeInput) }
    val spec = remember(weekKey, activeGroupCode) {
        WeeklyTournamentEngine.specForWeek(weekKey, activeGroupCode.ifBlank { null })
    }
    var entries by remember(spec) { mutableStateOf(WeeklyTournamentEngine.loadLeaderboard(context, spec)) }
    var slipInput by remember { mutableStateOf("") }
    var importFeedback by remember { mutableStateOf<String?>(null) }

    val myBest = entries.firstOrNull { it.isCurrentUser }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = pillars.logic, modifier = Modifier.size(28.dp))
                Column {
                    Text(
                        text = "Torneo Fair-Seed • ${spec.weekKey}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Stesso identico schema per tutti • Zero pay-to-win",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Active Challenge Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "${spec.game.titleIt} • Livello ${spec.level}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Codice Gruppo: ${spec.groupCode}  •  Seed #${spec.seed}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Button(
                        onClick = {
                            onDismiss()
                            onLaunchTournamentGame(spec)
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("tournament_play_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (myBest == null) "Gioca Sfida della Settimana" else "Migliora il tuo record (${myBest.score} pt)")
                    }
                }
            }

            // Group Friends / Family Code Switcher
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Gruppo Amici / Famiglia", style = MaterialTheme.typography.titleMedium)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = groupCodeInput,
                    onValueChange = { groupCodeInput = it.uppercase().take(12) },
                    label = { Text("Codice gruppo (es. FAMIGLIA)") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("tournament_group_code_input")
                )
                OutlinedButton(
                    onClick = {
                        WeeklyTournamentEngine.setCustomGroupCode(context, groupCodeInput)
                        activeGroupCode = WeeklyTournamentEngine.getCustomGroupCode(context)
                        importFeedback = if (activeGroupCode.isBlank()) {
                            "Torneo Globale Fair-Seed attivo."
                        } else {
                            "Gruppo privato \"$activeGroupCode\" attivato!"
                        }
                    },
                    modifier = Modifier.height(54.dp)
                ) {
                    Text("Applica")
                }
            }

            // Share Slip + Invite
            OutlinedButton(
                onClick = {
                    val score = myBest?.score ?: 0
                    val acc = myBest?.accuracy ?: 0
                    val rt = myBest?.reactionMs ?: 800
                    val slip = WeeklyTournamentEngine.buildScoreSlip(spec, profile.displayName, score, acc, rt)
                    val link = DuelLinkCodec.buildDuelUri(spec.game.id, spec.level, spec.seed, profile.displayName, score, rt, acc)
                    val text = "Torneo Fair-Seed AllenaMente (${spec.weekKey})!\n" +
                        "Gioco: ${spec.game.titleIt} Lv.${spec.level} • Codice Gruppo: ${spec.groupCode}\n" +
                        (if (myBest != null) "Il mio punteggio: $score pt ($acc% • ${rt}ms)\nIncolla questa riga nel Torneo:\n$slip\n" else "") +
                        "Apri sfida: $link"
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                    context.startActivity(Intent.createChooser(send, "Condividi Torneo Fair-Seed"))
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("tournament_share_button")
            ) {
                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Invita Amici / Condividi Risultato")
            }

            HorizontalDivider()

            // Transparent Local/Group Leaderboard
            Text(
                text = "Classifica Trasparente (${entries.size})",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (entries.isEmpty()) {
                Text(
                    text = "Gioca la sfida di questa settimana o incolla il codice risultato di un amico per iniziare la classifica del gruppo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                entries.forEachIndexed { idx, e ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (e.isCurrentUser) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#${idx + 1}  ${e.playerName}${if (e.isCurrentUser) " (Tu)" else ""}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (e.isCurrentUser) FontWeight.Bold else FontWeight.Medium
                            )
                            Text(
                                text = "${e.score} pt • ${e.accuracy}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Paste Friend's Score Slip
            OutlinedTextField(
                value = slipInput,
                onValueChange = { slipInput = it },
                label = { Text("Incolla codice AM-TORNEO|... di un amico") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = {
                        val parsed = WeeklyTournamentEngine.parseScoreSlip(slipInput, spec.weekKey)
                        if (parsed != null) {
                            entries = WeeklyTournamentEngine.upsertEntry(context, spec, parsed)
                            slipInput = ""
                            importFeedback = "Aggiunto ${parsed.playerName} (${parsed.score} pt) alla classifica!"
                        } else {
                            importFeedback = "Codice non valido per la settimana ${spec.weekKey}."
                        }
                    },
                    enabled = slipInput.isNotBlank()
                ) {
                    Text("Aggiungi alla classifica")
                }
            }

            if (importFeedback != null) {
                Text(
                    text = importFeedback!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(Modifier.height(18.dp))
        }
    }
}
