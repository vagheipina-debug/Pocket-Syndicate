package com.example.game.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.data.AppPreferencesEntity
import com.example.game.data.DailyScoreEntity
import com.example.game.data.GameRepository
import com.example.game.data.PocketSyndicateDatabase
import com.example.game.data.SaveSlotEntity
import com.example.game.data.TelemetryAggregate
import com.example.game.engine.DailySeedUtil
import com.example.game.engine.ShiftRulesEngine
import com.example.game.model.ActionResolutionEvent
import com.example.game.model.Faction
import com.example.game.model.GameMode
import com.example.game.model.GamePhase
import com.example.game.model.GameSnapshot
import com.example.game.model.HapticCue
import com.example.game.model.UpgradeId
import com.example.game.ui.haptics.HapticEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppScreen {
    HUB,
    GAME,
    DAILY_BOARD,
    DOSSIER
}

data class TooltipInfo(
    val title: String,
    val subtitle: String,
    val body: String,
    val accentFaction: Faction? = null
)

private data class SessionState(
    val screen: AppScreen = AppScreen.HUB,
    val snapshot: GameSnapshot? = null,
    val isResolvingQueue: Boolean = false,
    val activeEvent: ActionResolutionEvent? = null,
    val selectedDoorPatronId: Int? = null,
    val hoveredBoothIndex: Int? = null,
    val selectedDirectCardId: Int? = null,
    val armedPlainNoodles: Boolean = false,
    val armedHoldingTray: Boolean = false,
    val tooltip: TooltipInfo? = null,
    val showPauseSheet: Boolean = false,
    val afterHoursTab: Int = 0
)

data class GameUiState(
    val screen: AppScreen = AppScreen.HUB,
    val snapshot: GameSnapshot? = null,
    val isResolvingQueue: Boolean = false,
    val activeEvent: ActionResolutionEvent? = null,
    val selectedDoorPatronId: Int? = null,
    val hoveredBoothIndex: Int? = null,
    val selectedDirectCardId: Int? = null,
    val armedPlainNoodles: Boolean = false,
    val armedHoldingTray: Boolean = false,
    val tooltip: TooltipInfo? = null,
    val showPauseSheet: Boolean = false,
    val afterHoursTab: Int = 0,
    val todayDateSeed: String = DailySeedUtil.todayDateString(),
    val campaignSlot: SaveSlotEntity? = null,
    val dailySlot: SaveSlotEntity? = null,
    val todayDailyScores: List<DailyScoreEntity> = emptyList(),
    val allTimeDailyScores: List<DailyScoreEntity> = emptyList(),
    val telemetry: TelemetryAggregate = TelemetryAggregate(),
    val preferences: AppPreferencesEntity = AppPreferencesEntity()
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val db = PocketSyndicateDatabase.getInstance(application)
    private val repository = GameRepository(db)
    private val haptics = HapticEngine(application)
    private val todaySeed = DailySeedUtil.todayDateString()

    private val session = MutableStateFlow(SessionState())

    private val persistenceFlow = combine(
        repository.campaignSlotFlow,
        repository.dailySlotFlow,
        repository.observeTodayDailyScores(todaySeed),
        repository.topDailyScoresFlow,
        repository.telemetryAggregateFlow
    ) { campaign, daily, todayScores, allScores, telemetry ->
        PersistenceBundle(campaign, daily, todayScores, allScores, telemetry)
    }

    val uiState: StateFlow<GameUiState> = combine(
        session,
        persistenceFlow,
        repository.preferencesFlow
    ) { s, p, prefs ->
        GameUiState(
            screen = s.screen,
            snapshot = s.snapshot,
            isResolvingQueue = s.isResolvingQueue,
            activeEvent = s.activeEvent,
            selectedDoorPatronId = s.selectedDoorPatronId,
            hoveredBoothIndex = s.hoveredBoothIndex,
            selectedDirectCardId = s.selectedDirectCardId,
            armedPlainNoodles = s.armedPlainNoodles,
            armedHoldingTray = s.armedHoldingTray,
            tooltip = s.tooltip,
            showPauseSheet = s.showPauseSheet,
            afterHoursTab = s.afterHoursTab,
            todayDateSeed = todaySeed,
            campaignSlot = p.campaign,
            dailySlot = p.daily,
            todayDailyScores = p.todayScores,
            allTimeDailyScores = p.allScores,
            telemetry = p.telemetry,
            preferences = prefs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GameUiState(todayDateSeed = todaySeed)
    )

    private data class PersistenceBundle(
        val campaign: SaveSlotEntity?,
        val daily: SaveSlotEntity?,
        val todayScores: List<DailyScoreEntity>,
        val allScores: List<DailyScoreEntity>,
        val telemetry: TelemetryAggregate
    )

    private fun fireHaptic(cue: HapticCue) {
        haptics.trigger(cue, uiState.value.preferences.hapticsEnabled)
    }

    fun navigateTo(screen: AppScreen) {
        session.update { it.copy(screen = screen, showPauseSheet = false, tooltip = null) }
    }

    fun navigateBackToHub() {
        saveActiveSnapshotSync()
        session.update {
            it.copy(
                screen = AppScreen.HUB,
                showPauseSheet = false,
                tooltip = null,
                selectedDoorPatronId = null,
                selectedDirectCardId = null,
                hoveredBoothIndex = null,
                armedPlainNoodles = false,
                armedHoldingTray = false
            )
        }
    }

    fun startNewCampaign() {
        val fresh = ShiftRulesEngine.createNewCampaign()
        session.update {
            SessionState(
                screen = AppScreen.GAME,
                snapshot = fresh
            )
        }
        persistSnapshotAsync(fresh)
    }

    fun resumeCampaign() {
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                repository.loadSnapshot(GameRepository.SLOT_CAMPAIGN)
            }
            val snap = loaded ?: ShiftRulesEngine.createNewCampaign()
            session.update {
                SessionState(
                    screen = AppScreen.GAME,
                    snapshot = snap
                )
            }
            if (loaded == null) persistSnapshotAsync(snap)
        }
    }

    fun startOrResumeDailyRush(forceNew: Boolean = false) {
        viewModelScope.launch {
            val loaded = if (!forceNew) {
                withContext(Dispatchers.IO) { repository.loadSnapshot(GameRepository.SLOT_DAILY) }
            } else null

            val snap = if (loaded != null && loaded.dailyDateSeed == todaySeed && loaded.phase == GamePhase.NIGHT_SHIFT) {
                loaded
            } else {
                ShiftRulesEngine.createDailyRush(todaySeed)
            }
            session.update {
                SessionState(
                    screen = AppScreen.GAME,
                    snapshot = snap
                )
            }
            persistSnapshotAsync(snap)
        }
    }

    fun selectDoorPatron(patronId: Int?) {
        if (session.value.isResolvingQueue) return
        session.update {
            it.copy(
                selectedDoorPatronId = if (it.selectedDoorPatronId == patronId) null else patronId,
                selectedDirectCardId = null,
                armedPlainNoodles = false,
                armedHoldingTray = false,
                hoveredBoothIndex = null
            )
        }
        if (patronId != null) fireHaptic(HapticCue.LIGHT_TICK)
    }

    fun updateHoveredBooth(boothIndex: Int?) {
        if (session.value.hoveredBoothIndex != boothIndex) {
            session.update { it.copy(hoveredBoothIndex = boothIndex) }
        }
    }

    fun seatPatronAtBooth(patronId: Int, boothIndex: Int) {
        val current = session.value.snapshot ?: return
        if (session.value.isResolvingQueue) return
        val updated = ShiftRulesEngine.seatPatron(current, patronId, boothIndex)
        val changed = updated.doorQueue.size < current.doorQueue.size
        session.update {
            it.copy(
                snapshot = updated,
                selectedDoorPatronId = null,
                hoveredBoothIndex = null
            )
        }
        if (changed) {
            fireHaptic(HapticCue.CRISP_THUD)
            persistSnapshotAsync(updated)
        }
    }

    fun onCardTappedOrFlicked(cardInstanceId: Int) {
        val current = session.value.snapshot ?: return
        if (session.value.isResolvingQueue) return
        val card = current.hand.find { it.instanceId == cardInstanceId } ?: return

        if (card.flavor.name == "COOLING" || card.flavor.name == "TRUCE") {
            session.update {
                it.copy(
                    selectedDirectCardId = if (it.selectedDirectCardId == cardInstanceId) null else cardInstanceId,
                    selectedDoorPatronId = null,
                    armedPlainNoodles = false,
                    armedHoldingTray = false
                )
            }
            fireHaptic(HapticCue.LIGHT_TICK)
            return
        }

        val updated = ShiftRulesEngine.addCardToWok(current, cardInstanceId)
        if (updated.wokCards.size > current.wokCards.size) {
            fireHaptic(HapticCue.LIGHT_TICK)
            session.update {
                it.copy(
                    snapshot = updated,
                    selectedDoorPatronId = null,
                    selectedDirectCardId = null,
                    armedPlainNoodles = false,
                    armedHoldingTray = false
                )
            }
            persistSnapshotAsync(updated)
        } else {
            session.update { it.copy(snapshot = updated) }
        }
    }

    fun removeCardFromWok(cardInstanceId: Int) {
        val current = session.value.snapshot ?: return
        if (session.value.isResolvingQueue) return
        val updated = ShiftRulesEngine.removeCardFromWok(current, cardInstanceId)
        session.update { it.copy(snapshot = updated) }
        fireHaptic(HapticCue.LIGHT_TICK)
    }

    fun togglePlainNoodlesArmed() {
        if (session.value.isResolvingQueue) return
        session.update {
            it.copy(
                armedPlainNoodles = !it.armedPlainNoodles,
                armedHoldingTray = false,
                selectedDoorPatronId = null,
                selectedDirectCardId = null
            )
        }
        fireHaptic(HapticCue.LIGHT_TICK)
    }

    fun toggleHoldingTrayAction() {
        val current = session.value.snapshot ?: return
        if (session.value.isResolvingQueue || !current.hasHoldingTray) return

        if (current.holdingTrayBowl == null && current.wokCards.isNotEmpty()) {
            val updated = ShiftRulesEngine.storeWokInHoldingTray(current)
            session.update { it.copy(snapshot = updated) }
            fireHaptic(HapticCue.LIGHT_TICK)
            persistSnapshotAsync(updated)
        } else if (current.holdingTrayBowl != null) {
            session.update {
                it.copy(
                    armedHoldingTray = !it.armedHoldingTray,
                    armedPlainNoodles = false,
                    selectedDoorPatronId = null,
                    selectedDirectCardId = null
                )
            }
            fireHaptic(HapticCue.LIGHT_TICK)
        }
    }

    fun onBoothClicked(boothIndex: Int) {
        val s = session.value
        val current = s.snapshot ?: return
        if (s.isResolvingQueue) return
        val booth = current.booths.getOrNull(boothIndex) ?: return

        // Priority 1: Seat selected door patron into empty booth
        if (s.selectedDoorPatronId != null && booth.isUnlocked && booth.occupant == null) {
            seatPatronAtBooth(s.selectedDoorPatronId, boothIndex)
            return
        }

        // Priority 2: Direct Cooling/Truce card onto occupied booth
        if (s.selectedDirectCardId != null && booth.occupant != null) {
            val updated = ShiftRulesEngine.playDirectCardOnBooth(current, s.selectedDirectCardId, boothIndex)
            session.update { it.copy(snapshot = updated, selectedDirectCardId = null) }
            fireHaptic(HapticCue.CRISP_THUD)
            persistSnapshotAsync(updated)
            return
        }

        // Priority 3: Serve Plain Noodles reserve
        if (s.armedPlainNoodles && booth.occupant != null) {
            serveToBooth(boothIndex, fromTray = false, plainNoodles = true)
            return
        }

        // Priority 4: Serve Holding Tray bowl
        if (s.armedHoldingTray && booth.occupant != null && current.holdingTrayBowl != null) {
            serveToBooth(boothIndex, fromTray = true, plainNoodles = false)
            return
        }

        // Priority 5: Serve Wok bowl directly
        if (current.wokCards.isNotEmpty() && booth.occupant != null) {
            serveToBooth(boothIndex, fromTray = false, plainNoodles = false)
        }
    }

    fun serveToBooth(boothIndex: Int, fromTray: Boolean, plainNoodles: Boolean) {
        val current = session.value.snapshot ?: return
        if (session.value.isResolvingQueue) return
        val updated = ShiftRulesEngine.serveBowlToBooth(
            snapshot = current,
            boothIndex = boothIndex,
            fromHoldingTray = fromTray,
            usePlainNoodles = plainNoodles
        )
        session.update {
            it.copy(
                snapshot = updated,
                armedPlainNoodles = false,
                armedHoldingTray = false,
                hoveredBoothIndex = null
            )
        }
        fireHaptic(HapticCue.CRISP_THUD)
        persistSnapshotAsync(updated)
    }

    /**
     * Strict single-threaded sequential Patron Action Queue (Steps 1 -> 5).
     * Locks input and persists a full Room snapshot after EVERY step!
     */
    fun endPlayerTurn() {
        val startSnap = session.value.snapshot ?: return
        if (session.value.isResolvingQueue || startSnap.phase != GamePhase.NIGHT_SHIFT) return

        viewModelScope.launch {
            session.update {
                it.copy(
                    isResolvingQueue = true,
                    selectedDoorPatronId = null,
                    selectedDirectCardId = null,
                    hoveredBoothIndex = null,
                    armedPlainNoodles = false,
                    armedHoldingTray = false
                )
            }

            val preDepartBooths = startSnap.booths
            val stepDelay = if (uiState.value.preferences.lowVfxBatterySaver) 220L else 380L

            // Step 1: Serve & Depart
            val r1 = ShiftRulesEngine.resolveStep1ServeAndDepart(startSnap)
            applyStepAndSave(r1.snapshot, r1.event)
            delay(stepDelay)

            // Step 2: Generate Gossip
            val r2 = ShiftRulesEngine.resolveStep2GenerateGossip(r1.snapshot, preDepartBooths)
            applyStepAndSave(r2.snapshot, r2.event)
            delay(stepDelay)

            // Step 3: Tension Tick
            val r3 = ShiftRulesEngine.resolveStep3TensionTick(r2.snapshot)
            applyStepAndSave(r3.snapshot, r3.event)
            delay(stepDelay)

            // Step 4: Brawl Check
            val r4 = ShiftRulesEngine.resolveStep4BrawlCheck(r3.snapshot)
            applyStepAndSave(r4.snapshot, r4.event)

            var finalSnap = r4.snapshot
            if (r4.event.isBrawl) {
                delay(650L)
            } else {
                delay(stepDelay)
                // Step 5: Clock & Spawn
                val r5 = ShiftRulesEngine.resolveStep5ClockAndSpawn(r4.snapshot)
                applyStepAndSave(r5.snapshot, r5.event)
                finalSnap = r5.snapshot
                delay(260L)
            }

            // Record completed shift telemetry or Daily Rush leaderboard entry
            if (finalSnap.phase == GamePhase.SHIFT_SUMMARY) {
                finalSnap.lastShiftSummary?.let { summary ->
                    withContext(Dispatchers.IO) {
                        repository.recordCompletedShift(summary, finalSnap.dailyDateSeed)
                        if (finalSnap.mode == GameMode.DAILY_RUSH) {
                            repository.clearSlot(GameRepository.SLOT_DAILY)
                        }
                    }
                }
            }

            session.update {
                it.copy(
                    isResolvingQueue = false,
                    activeEvent = null
                )
            }
        }
    }

    private suspend fun applyStepAndSave(snapshot: GameSnapshot, event: ActionResolutionEvent) {
        session.update {
            it.copy(
                snapshot = snapshot,
                activeEvent = event
            )
        }
        event.hapticCue?.let { fireHaptic(it) }
        withContext(Dispatchers.IO + NonCancellable) {
            repository.saveSnapshot(snapshot)
        }
    }

    fun proceedFromSummaryToAfterHours() {
        val current = session.value.snapshot ?: return
        if (current.mode == GameMode.DAILY_RUSH) {
            navigateTo(AppScreen.DAILY_BOARD)
            return
        }
        val afterHours = ShiftRulesEngine.enterAfterHours(current)
        session.update { it.copy(snapshot = afterHours, afterHoursTab = 0) }
        persistSnapshotAsync(afterHours)
    }

    fun setAfterHoursTab(tab: Int) {
        session.update { it.copy(afterHoursTab = tab) }
    }

    fun sellGossip(contractId: String) {
        val current = session.value.snapshot ?: return
        val updated = ShiftRulesEngine.sellGossip(current, contractId)
        session.update { it.copy(snapshot = updated) }
        fireHaptic(HapticCue.CRISP_THUD)
        persistSnapshotAsync(updated)
    }

    fun leakGossip(faction: Faction) {
        val current = session.value.snapshot ?: return
        val updated = ShiftRulesEngine.leakGossip(current, faction)
        session.update { it.copy(snapshot = updated) }
        fireHaptic(HapticCue.LIGHT_TICK)
        persistSnapshotAsync(updated)
    }

    fun holdLeverageForTruce() {
        val current = session.value.snapshot ?: return
        val updated = ShiftRulesEngine.holdLeverageForTruce(current)
        session.update { it.copy(snapshot = updated) }
        fireHaptic(HapticCue.CRISP_THUD)
        persistSnapshotAsync(updated)
    }

    fun buyUpgrade(upgradeId: UpgradeId) {
        val current = session.value.snapshot ?: return
        val updated = ShiftRulesEngine.buyUpgrade(current, upgradeId)
        session.update { it.copy(snapshot = updated) }
        fireHaptic(HapticCue.CRISP_THUD)
        persistSnapshotAsync(updated)
    }

    fun buyIngredientCard(templateId: String) {
        val current = session.value.snapshot ?: return
        val updated = ShiftRulesEngine.buyIngredientCard(current, templateId)
        session.update { it.copy(snapshot = updated) }
        fireHaptic(HapticCue.LIGHT_TICK)
        persistSnapshotAsync(updated)
    }

    fun thinDeckCard(cardInstanceId: Int) {
        val current = session.value.snapshot ?: return
        val updated = ShiftRulesEngine.thinDeckCard(current, cardInstanceId)
        session.update { it.copy(snapshot = updated) }
        fireHaptic(HapticCue.LIGHT_TICK)
        persistSnapshotAsync(updated)
    }

    fun launchNextNightShift() {
        val current = session.value.snapshot ?: return
        val next = ShiftRulesEngine.startNextNightShift(current)
        session.update {
            it.copy(
                snapshot = next,
                selectedDoorPatronId = null,
                selectedDirectCardId = null,
                hoveredBoothIndex = null,
                armedPlainNoodles = false,
                armedHoldingTray = false
            )
        }
        fireHaptic(HapticCue.CRISP_THUD)
        persistSnapshotAsync(next)
    }

    fun showTooltip(info: TooltipInfo?) {
        session.update { it.copy(tooltip = info) }
        if (info != null) fireHaptic(HapticCue.LIGHT_TICK)
    }

    fun togglePauseSheet(visible: Boolean) {
        session.update { it.copy(showPauseSheet = visible) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setHapticsEnabled(enabled)
        }
    }

    fun setLowVfxBatterySaver(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setLowVfxBatterySaver(enabled)
        }
    }

    /**
     * Lifecycle Auto-Save Hook called from MainActivity.onPause() and onStop().
     */
    fun saveActiveSnapshotSync() {
        val snap = session.value.snapshot ?: return
        viewModelScope.launch(Dispatchers.IO + NonCancellable) {
            repository.saveSnapshot(snap)
        }
    }

    private fun persistSnapshotAsync(snapshot: GameSnapshot) {
        viewModelScope.launch(Dispatchers.IO + NonCancellable) {
            repository.saveSnapshot(snapshot)
        }
    }
}
