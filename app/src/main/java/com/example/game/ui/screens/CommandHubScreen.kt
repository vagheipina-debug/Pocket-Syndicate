package com.example.game.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.Faction
import com.example.game.model.PatronModifier
import com.example.game.ui.AppScreen
import com.example.game.ui.GameUiState
import com.example.game.ui.components.FactionEmblemCanvas
import com.example.game.ui.components.RainNoirBackground
import com.example.game.ui.components.factionPrimaryColor
import com.example.ui.theme.BrawlCrimson
import com.example.ui.theme.CalmMint
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.CounterSteel
import com.example.ui.theme.DogAmber
import com.example.ui.theme.GossipGold
import com.example.ui.theme.HairlineNeonRim
import com.example.ui.theme.MidnightObsidian
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.RainWetSlate
import com.example.ui.theme.ViperCyan
import com.example.ui.theme.ViperMagenta

@Composable
fun CommandHubScreen(
    state: GameUiState,
    onResumeCampaign: () -> Unit,
    onStartNewCampaign: () -> Unit,
    onStartDailyRush: () -> Unit,
    onOpenDailyBoard: () -> Unit,
    onOpenDossier: () -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleLowVfx: (Boolean) -> Unit
) {
    val hasCampaign = state.campaignSlot != null
    val dailyUnlocked = state.preferences.dailyModeUnlocked || state.preferences.highestDayReached >= 2

    Box(modifier = Modifier.fillMaxSize()) {
        RainNoirBackground(lowVfx = state.preferences.lowVfxBatterySaver)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Atmospheric Hero Banner Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(206.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(RainWetSlate)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_alley_hero_1797151561439),
                    contentDescription = stringResource(R.string.cd_alley_backdrop),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MidnightObsidian.copy(alpha = 0.25f),
                                    MidnightObsidian.copy(alpha = 0.65f),
                                    MidnightObsidian.copy(alpha = 0.94f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.hub_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = ViperCyan
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.app_name).uppercase(),
                        style = MaterialTheme.typography.displaySmall,
                        color = ChalkWhite
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Faction.entries.forEach { faction ->
                            FactionEmblemCanvas(faction = faction, size = 24.dp)
                        }
                        Text(
                            text = "Offline Local Save · Portrait Tactics",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSteel
                        )
                    }
                }
            }

            // Story Campaign Panel
            Card(
                colors = CardDefaults.cardColors(containerColor = RainWetSlate.copy(alpha = 0.92f)),
                border = BorderStroke(1.dp, ViperCyan.copy(alpha = 0.45f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "STORY CAMPAIGN",
                            style = MaterialTheme.typography.titleMedium,
                            color = ViperCyan
                        )
                        if (state.campaignSlot != null) {
                            Surface(
                                color = CounterSteel,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "DAY ${state.campaignSlot.dayNumber} · $${state.campaignSlot.cash}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GossipGold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = if (state.campaignSlot != null) {
                            "Active venue: ${state.campaignSlot.venueTitle}. Auto-saved after every Action Queue step."
                        } else {
                            "Start in the Alleyway Cart with an interactive 3-turn Day 1 opening shift—zero modal pop-ups."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSteel
                    )

                    Button(
                        onClick = if (hasCampaign) onResumeCampaign else onStartNewCampaign,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ViperCyan,
                            contentColor = MidnightObsidian
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("campaign_primary_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (hasCampaign) stringResource(R.string.action_continue_campaign)
                            else stringResource(R.string.action_start_campaign),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    if (hasCampaign) {
                        OutlinedButton(
                            onClick = onStartNewCampaign,
                            border = BorderStroke(1.dp, HairlineNeonRim),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("campaign_new_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, tint = MutedSteel, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("RESET & START DAY 1", style = MaterialTheme.typography.labelLarge, color = MutedSteel)
                        }
                    }
                }
            }

            // Lunch Rush Daily Seed Mode Panel
            Card(
                colors = CardDefaults.cardColors(containerColor = RainWetSlate.copy(alpha = 0.92f)),
                border = BorderStroke(1.dp, if (dailyUnlocked) ViperMagenta.copy(alpha = 0.5f) else HairlineNeonRim),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "LUNCH RUSH · DAILY SEED",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (dailyUnlocked) ViperMagenta else MutedSteel
                        )
                        Text(
                            text = state.todayDateSeed,
                            style = MaterialTheme.typography.labelSmall,
                            color = GossipGold
                        )
                    }

                    val bestToday = state.todayDailyScores.firstOrNull()?.score
                    Text(
                        text = if (dailyUnlocked) {
                            if (bestToday != null) {
                                "Deterministic daily deck & patron queue. Today's Personal Best: $bestToday pts."
                            } else {
                                "5-minute standalone arcade shift. Exact daily seed without touching Campaign progress."
                            }
                        } else {
                            "Unlocks after completing Day 2 in Story Campaign (Progress: Day ${state.preferences.highestDayReached}/2)."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSteel
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onStartDailyRush,
                            enabled = dailyUnlocked,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ViperMagenta,
                                contentColor = ChalkWhite,
                                disabledContainerColor = CounterSteel,
                                disabledContentColor = MutedSteel
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("daily_rush_play_button")
                        ) {
                            Icon(
                                imageVector = if (dailyUnlocked) Icons.Filled.Bolt else Icons.Filled.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (dailyUnlocked) "PLAY RUSH" else "LOCKED",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        OutlinedButton(
                            onClick = onOpenDailyBoard,
                            border = BorderStroke(1.dp, ViperMagenta.copy(alpha = 0.45f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("daily_board_button")
                        ) {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = GossipGold, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("SCORES", style = MaterialTheme.typography.labelLarge, color = ChalkWhite)
                        }
                    }
                }
            }

            // Dossier + Quick Settings Row
            Card(
                colors = CardDefaults.cardColors(containerColor = CounterSteel.copy(alpha = 0.85f)),
                border = BorderStroke(1.dp, HairlineNeonRim),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Vibration, contentDescription = null, tint = ViperCyan, modifier = Modifier.size(20.dp))
                            Text("Tactile Haptics", style = MaterialTheme.typography.bodyMedium, color = ChalkWhite)
                        }
                        Switch(
                            checked = state.preferences.hapticsEnabled,
                            onCheckedChange = onToggleHaptics,
                            colors = SwitchDefaults.colors(checkedThumbColor = MidnightObsidian, checkedTrackColor = ViperCyan),
                            modifier = Modifier.testTag("toggle_haptics")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = CalmMint, modifier = Modifier.size(20.dp))
                            Text("Battery Saver (Low VFX)", style = MaterialTheme.typography.bodyMedium, color = ChalkWhite)
                        }
                        Switch(
                            checked = state.preferences.lowVfxBatterySaver,
                            onCheckedChange = onToggleLowVfx,
                            colors = SwitchDefaults.colors(checkedThumbColor = MidnightObsidian, checkedTrackColor = CalmMint),
                            modifier = Modifier.testTag("toggle_low_vfx")
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenDossier,
                        border = BorderStroke(1.dp, GossipGold.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("open_dossier_button")
                    ) {
                        Icon(Icons.Filled.MenuBook, contentDescription = null, tint = GossipGold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_dossier), style = MaterialTheme.typography.labelLarge, color = GossipGold)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
fun DailyLeaderboardScreen(
    state: GameUiState,
    onBack: () -> Unit,
    onPlayToday: () -> Unit
) {
    val dailyUnlocked = state.preferences.dailyModeUnlocked || state.preferences.highestDayReached >= 2

    Box(modifier = Modifier.fillMaxSize()) {
        RainNoirBackground(lowVfx = state.preferences.lowVfxBatterySaver)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("daily_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to hub", tint = ChalkWhite)
                }
                Column {
                    Text("LUNCH RUSH BOARD", style = MaterialTheme.typography.headlineSmall, color = ViperMagenta)
                    Text("Personal Offline Scores · Seed ${state.todayDateSeed}", style = MaterialTheme.typography.labelSmall, color = MutedSteel)
                }
            }

            Spacer(Modifier.height(10.dp))

            Surface(
                color = CounterSteel,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, HairlineNeonRim),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Formula: (Cash × 10) + (Gossip × 150) − (Brawls × 500)",
                    style = MaterialTheme.typography.labelSmall,
                    color = GossipGold,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Spacer(Modifier.height(12.dp))

            if (state.allTimeDailyScores.isEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = RainWetSlate),
                    border = BorderStroke(1.dp, HairlineNeonRim),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = GossipGold, modifier = Modifier.size(36.dp))
                        Text("No Lunch Rush Runs Yet", style = MaterialTheme.typography.titleMedium, color = ChalkWhite)
                        Text(
                            text = if (dailyUnlocked) "Launch today's deterministic seed to post your first personal benchmark."
                            else "Finish Day 2 of Story Campaign to unlock Lunch Rush.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSteel
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    itemsIndexed(state.allTimeDailyScores) { idx, entry ->
                        val isToday = entry.dateSeed == state.todayDateSeed
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isToday) CounterSteel else RainWetSlate
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (idx == 0) GossipGold else HairlineNeonRim
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "#${idx + 1} · ${entry.dateSeed}${if (isToday) " (TODAY)" else ""}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (idx == 0) GossipGold else ViperCyan
                                    )
                                    Text(
                                        text = "Cash $${entry.cashEarned} · Gossip ${entry.gossipGenerated} · Brawls ${entry.brawls}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSteel
                                    )
                                }
                                Text(
                                    text = "${entry.score}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = if (entry.score >= 0) CalmMint else BrawlCrimson
                                )
                            }
                        }
                    }
                }
            }

            if (dailyUnlocked) {
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onPlayToday,
                    colors = ButtonDefaults.buttonColors(containerColor = ViperMagenta, contentColor = ChalkWhite),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .height(50.dp)
                ) {
                    Text("RUN TODAY'S SEED", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun SyndicateDossierScreen(
    state: GameUiState,
    onBack: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        RainNoirBackground(lowVfx = state.preferences.lowVfxBatterySaver)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("dossier_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to hub", tint = ChalkWhite)
                }
                Text("SYNDICATE DOSSIER & TELEMETRY", style = MaterialTheme.typography.headlineSmall, color = GossipGold)
            }

            // Local Balancing Telemetry Card
            Card(
                colors = CardDefaults.cardColors(containerColor = CounterSteel),
                border = BorderStroke(1.dp, ViperCyan.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("LOCAL SESSION TELEMETRY", style = MaterialTheme.typography.labelLarge, color = ViperCyan)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TelemetryStat("Days Logged", "${state.telemetry.completedDays}")
                        TelemetryStat("Avg Duration", "${state.telemetry.avgDurationSeconds}s")
                        TelemetryStat("Brawl Rate", "${state.telemetry.brawlRatePercent}%")
                        TelemetryStat("Plain Noodles", "${state.telemetry.plainNoodlesRatePercent}%")
                    }
                }
            }

            // Factions Reference
            Text("SYNDICATE FACTIONS", style = MaterialTheme.typography.titleMedium, color = ChalkWhite)
            Faction.entries.forEach { faction ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = RainWetSlate),
                    border = BorderStroke(1.dp, factionPrimaryColor(faction).copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FactionEmblemCanvas(faction = faction, size = 38.dp)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                "${faction.displayName} · Craves ${faction.craving.label}",
                                style = MaterialTheme.typography.titleSmall,
                                color = factionPrimaryColor(faction)
                            )
                            Text("${faction.traitTitle}: ${faction.traitSummary}", style = MaterialTheme.typography.bodySmall, color = ChalkWhite)
                            Text("Rivalry: ${faction.rivalrySummary}", style = MaterialTheme.typography.bodySmall, color = MutedSteel)
                        }
                    }
                }
            }

            // Special Modifiers Reference
            Text("DAY 3+ PATRON ARCHETYPES", style = MaterialTheme.typography.titleMedium, color = ChalkWhite)
            Card(
                colors = CardDefaults.cardColors(containerColor = RainWetSlate),
                border = BorderStroke(1.dp, HairlineNeonRim),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PatronModifier.entries.filter { it != PatronModifier.NONE }.forEach { mod ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(mod.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = DogAmber, modifier = Modifier.width(80.dp))
                            Text(mod.detail, style = MaterialTheme.typography.bodySmall, color = MutedSteel)
                        }
                    }
                }
            }

            // Cooking Matrix
            Text("WOK COOKING MATRIX", style = MaterialTheme.typography.titleMedium, color = ChalkWhite)
            Card(
                colors = CardDefaults.cardColors(containerColor = RainWetSlate),
                border = BorderStroke(1.dp, HairlineNeonRim),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("• 1 Card (Snack): -1 Tension | $10", style = MaterialTheme.typography.bodySmall, color = ChalkWhite)
                    Text("• 2 Cards (Signature Bowl): -2 Tension | $25 (+$10 if both match)", style = MaterialTheme.typography.bodySmall, color = ViperCyan)
                    Text("• 3 Cards (Masterwork Dish): Resets Tension to 0 | $45 | +1 Gossip", style = MaterialTheme.typography.bodySmall, color = GossipGold)
                    Text("• Reserve (Plain Noodles): Always available | -1 Tension | $5", style = MaterialTheme.typography.bodySmall, color = MutedSteel)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun TelemetryStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = ChalkWhite)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSteel)
    }
}
