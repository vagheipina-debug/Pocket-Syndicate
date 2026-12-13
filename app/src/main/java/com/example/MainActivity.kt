package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.model.GamePhase
import com.example.game.ui.AppScreen
import com.example.game.ui.GameUiState
import com.example.game.ui.GameViewModel
import com.example.game.ui.TooltipInfo
import com.example.game.ui.components.FactionEmblemCanvas
import com.example.game.ui.components.factionPrimaryColor
import com.example.game.ui.screens.AfterHoursScreen
import com.example.game.ui.screens.CommandHubScreen
import com.example.game.ui.screens.DailyLeaderboardScreen
import com.example.game.ui.screens.NightShiftScreen
import com.example.game.ui.screens.ShiftSummaryScreen
import com.example.game.ui.screens.SyndicateDossierScreen
import com.example.ui.theme.CalmMint
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.CounterSteel
import com.example.ui.theme.GossipGold
import com.example.ui.theme.HairlineNeonRim
import com.example.ui.theme.MidnightObsidian
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.PocketSyndicateTheme
import com.example.ui.theme.RainWetSlate
import com.example.ui.theme.ViperCyan

class MainActivity : ComponentActivity() {
    private val gameViewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PocketSyndicateTheme {
                val uiState by gameViewModel.uiState.collectAsStateWithLifecycle()
                PocketSyndicateAppRoot(
                    state = uiState,
                    viewModel = gameViewModel
                )
            }
        }
    }

    override fun onPause() {
        super.onPause()
        gameViewModel.saveActiveSnapshotSync()
    }

    override fun onStop() {
        super.onStop()
        gameViewModel.saveActiveSnapshotSync()
    }
}

@Composable
fun PocketSyndicateAppRoot(
    state: GameUiState,
    viewModel: GameViewModel
) {
    // Handle system Back button safely on all secondary screens
    BackHandler(enabled = state.screen != AppScreen.HUB || state.tooltip != null || state.showPauseSheet) {
        when {
            state.tooltip != null -> viewModel.showTooltip(null)
            state.showPauseSheet -> viewModel.togglePauseSheet(false)
            state.screen == AppScreen.GAME -> viewModel.togglePauseSheet(true)
            else -> viewModel.navigateBackToHub()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(MidnightObsidian)) {
        when (state.screen) {
            AppScreen.HUB -> CommandHubScreen(
                state = state,
                onResumeCampaign = { viewModel.resumeCampaign() },
                onStartNewCampaign = { viewModel.startNewCampaign() },
                onStartDailyRush = { viewModel.startOrResumeDailyRush() },
                onOpenDailyBoard = { viewModel.navigateTo(AppScreen.DAILY_BOARD) },
                onOpenDossier = { viewModel.navigateTo(AppScreen.DOSSIER) },
                onToggleHaptics = { viewModel.setHapticsEnabled(it) },
                onToggleLowVfx = { viewModel.setLowVfxBatterySaver(it) }
            )

            AppScreen.DAILY_BOARD -> DailyLeaderboardScreen(
                state = state,
                onBack = { viewModel.navigateBackToHub() },
                onPlayToday = { viewModel.startOrResumeDailyRush(forceNew = true) }
            )

            AppScreen.DOSSIER -> SyndicateDossierScreen(
                state = state,
                onBack = { viewModel.navigateBackToHub() }
            )

            AppScreen.GAME -> {
                val snap = state.snapshot
                if (snap == null) {
                    CommandHubScreen(
                        state = state,
                        onResumeCampaign = { viewModel.resumeCampaign() },
                        onStartNewCampaign = { viewModel.startNewCampaign() },
                        onStartDailyRush = { viewModel.startOrResumeDailyRush() },
                        onOpenDailyBoard = { viewModel.navigateTo(AppScreen.DAILY_BOARD) },
                        onOpenDossier = { viewModel.navigateTo(AppScreen.DOSSIER) },
                        onToggleHaptics = { viewModel.setHapticsEnabled(it) },
                        onToggleLowVfx = { viewModel.setLowVfxBatterySaver(it) }
                    )
                } else {
                    when (snap.phase) {
                        GamePhase.NIGHT_SHIFT -> NightShiftScreen(
                            snapshot = snap,
                            uiState = state,
                            onSelectDoorPatron = { viewModel.selectDoorPatron(it) },
                            onHoverBooth = { viewModel.updateHoveredBooth(it) },
                            onSeatPatron = { pId, bIdx -> viewModel.seatPatronAtBooth(pId, bIdx) },
                            onBoothClick = { viewModel.onBoothClicked(it) },
                            onCardFlickOrTap = { viewModel.onCardTappedOrFlicked(it) },
                            onWokCardRemove = { viewModel.removeCardFromWok(it) },
                            onTogglePlainNoodles = { viewModel.togglePlainNoodlesArmed() },
                            onHoldingTrayClick = { viewModel.toggleHoldingTrayAction() },
                            onEndTurn = { viewModel.endPlayerTurn() },
                            onOpenPause = { viewModel.togglePauseSheet(true) },
                            onShowTooltip = { viewModel.showTooltip(it) }
                        )

                        GamePhase.SHIFT_SUMMARY -> ShiftSummaryScreen(
                            snapshot = snap,
                            lowVfx = state.preferences.lowVfxBatterySaver,
                            onContinue = { viewModel.proceedFromSummaryToAfterHours() },
                            onBackToHub = { viewModel.navigateBackToHub() }
                        )

                        GamePhase.AFTER_HOURS -> AfterHoursScreen(
                            snapshot = snap,
                            selectedTab = state.afterHoursTab,
                            lowVfx = state.preferences.lowVfxBatterySaver,
                            onSelectTab = { viewModel.setAfterHoursTab(it) },
                            onSellGossip = { viewModel.sellGossip(it) },
                            onLeakGossip = { viewModel.leakGossip(it) },
                            onHoldLeverage = { viewModel.holdLeverageForTruce() },
                            onBuyUpgrade = { viewModel.buyUpgrade(it) },
                            onBuyIngredient = { viewModel.buyIngredientCard(it) },
                            onThinCard = { viewModel.thinDeckCard(it) },
                            onStartNextShift = { viewModel.launchNextNightShift() },
                            onBackToHub = { viewModel.navigateBackToHub() }
                        )
                    }
                }
            }
        }

        // Tap-and-hold deep stats tooltip overlay
        state.tooltip?.let { info ->
            TooltipOverlay(
                info = info,
                onDismiss = { viewModel.showTooltip(null) }
            )
        }

        // Pause & Settings Overlay
        if (state.showPauseSheet) {
            PauseOverlay(
                state = state,
                onResume = { viewModel.togglePauseSheet(false) },
                onToggleHaptics = { viewModel.setHapticsEnabled(it) },
                onToggleLowVfx = { viewModel.setLowVfxBatterySaver(it) },
                onSaveAndExit = { viewModel.navigateBackToHub() }
            )
        }
    }
}

@Composable
private fun TooltipOverlay(
    info: TooltipInfo,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightObsidian.copy(alpha = 0.72f))
            .clickable(onClick = onDismiss)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = RainWetSlate),
            border = BorderStroke(
                1.5.dp,
                info.accentFaction?.let { factionPrimaryColor(it) } ?: ViperCyan
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    info.accentFaction?.let { FactionEmblemCanvas(faction = it, size = 32.dp) }
                    Column {
                        Text(info.title, style = MaterialTheme.typography.titleMedium, color = ChalkWhite)
                        Text(info.subtitle, style = MaterialTheme.typography.labelSmall, color = GossipGold)
                    }
                }
                Text(info.body, style = MaterialTheme.typography.bodyMedium, color = MutedSteel)
                Text("Tap anywhere to close", style = MaterialTheme.typography.labelSmall, color = ViperCyan)
            }
        }
    }
}

@Composable
private fun PauseOverlay(
    state: GameUiState,
    onResume: () -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleLowVfx: (Boolean) -> Unit,
    onSaveAndExit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightObsidian.copy(alpha = 0.80f))
            .clickable(onClick = onResume)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = RainWetSlate),
            border = BorderStroke(1.5.dp, ViperCyan),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
                .testTag("pause_dialog")
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("SHIFT PAUSED", style = MaterialTheme.typography.headlineSmall, color = ViperCyan)
                Text(
                    text = "Your exact turn, deck, RNG seed, and booth state are auto-saved locally.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSteel
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tactile Haptics", style = MaterialTheme.typography.bodyMedium, color = ChalkWhite)
                    Switch(
                        checked = state.preferences.hapticsEnabled,
                        onCheckedChange = onToggleHaptics,
                        colors = SwitchDefaults.colors(checkedThumbColor = MidnightObsidian, checkedTrackColor = ViperCyan)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Battery Saver (Low VFX)", style = MaterialTheme.typography.bodyMedium, color = ChalkWhite)
                    Switch(
                        checked = state.preferences.lowVfxBatterySaver,
                        onCheckedChange = onToggleLowVfx,
                        colors = SwitchDefaults.colors(checkedThumbColor = MidnightObsidian, checkedTrackColor = CalmMint)
                    )
                }

                Spacer(Modifier.height(4.dp))

                Button(
                    onClick = onResume,
                    colors = ButtonDefaults.buttonColors(containerColor = ViperCyan, contentColor = MidnightObsidian),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("resume_shift_button")
                ) {
                    Text("RESUME SHIFT", style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = onSaveAndExit,
                    border = BorderStroke(1.dp, HairlineNeonRim),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_exit_hub_button")
                ) {
                    Text("SAVE & RETURN TO HUB", style = MaterialTheme.typography.labelLarge, color = ChalkWhite)
                }
            }
        }
    }
}
