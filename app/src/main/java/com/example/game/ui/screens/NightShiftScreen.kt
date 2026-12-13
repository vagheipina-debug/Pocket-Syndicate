package com.example.game.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.engine.ShiftRulesEngine
import com.example.game.model.Booth
import com.example.game.model.GameMode
import com.example.game.model.GameSnapshot
import com.example.game.model.Patron
import com.example.game.model.PatronModifier
import com.example.game.ui.GameUiState
import com.example.game.ui.TooltipInfo
import com.example.game.ui.components.FactionEmblemCanvas
import com.example.game.ui.components.KitchenCounterSection
import com.example.game.ui.components.RainNoirBackground
import com.example.game.ui.components.TensionFlameRow
import com.example.game.ui.components.factionPrimaryColor
import com.example.game.ui.components.flavorColor
import com.example.game.ui.components.flavorIcon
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
import com.example.ui.theme.TruceBlue
import com.example.ui.theme.ViperCyan
import com.example.ui.theme.ViperMagenta
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun NightShiftScreen(
    snapshot: GameSnapshot,
    uiState: GameUiState,
    onSelectDoorPatron: (Int?) -> Unit,
    onHoverBooth: (Int?) -> Unit,
    onSeatPatron: (Int, Int) -> Unit,
    onBoothClick: (Int) -> Unit,
    onCardFlickOrTap: (Int) -> Unit,
    onWokCardRemove: (Int) -> Unit,
    onTogglePlainNoodles: () -> Unit,
    onHoldingTrayClick: () -> Unit,
    onEndTurn: () -> Unit,
    onOpenPause: () -> Unit,
    onShowTooltip: (TooltipInfo) -> Unit
) {
    val density = LocalDensity.current
    val snapRadiusPx = with(density) { 64.dp.toPx() }

    // Track Booth bounding rects in root coordinates for 64dp magnetic snap + Canvas preview lines
    val boothBoundsMap = remember { mutableStateMapOf<Int, Rect>() }
    var gridOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var draggingPatron by remember { mutableStateOf<Patron?>(null) }
    var dragFingerInRoot by remember { mutableStateOf(Offset.Zero) }

    // Determine active patron for Pre-Drop Seating Preview lines
    val activePreviewPatron = draggingPatron
        ?: uiState.selectedDoorPatronId?.let { id -> snapshot.doorQueue.find { it.id == id } }

    // If dragging, preview hovered booth; if tap-selected, preview first empty booth or hovered booth
    val previewBoothIdx = when {
        draggingPatron != null -> uiState.hoveredBoothIndex
        activePreviewPatron != null -> uiState.hoveredBoothIndex
            ?: snapshot.booths.firstOrNull { it.isUnlocked && it.occupant == null }?.index
        else -> null
    }

    val placementPreview = remember(snapshot, previewBoothIdx, activePreviewPatron) {
        if (previewBoothIdx != null && activePreviewPatron != null) {
            ShiftRulesEngine.previewPlacement(snapshot, previewBoothIdx, activePreviewPatron)
        } else null
    }

    fun findNearestEmptyBooth(rootPoint: Offset): Int? {
        var bestIdx: Int? = null
        var bestDist = Float.MAX_VALUE
        for (booth in snapshot.booths) {
            if (!booth.isUnlocked || booth.occupant != null) continue
            val rect = boothBoundsMap[booth.index] ?: continue
            val center = rect.center
            val d = hypot(rootPoint.x - center.x, rootPoint.y - center.y)
            val inside = rect.contains(rootPoint)
            if ((inside || d <= snapRadiusPx) && d < bestDist) {
                bestDist = d
                bestIdx = booth.index
            }
        }
        return bestIdx
    }

    Box(modifier = Modifier.fillMaxSize()) {
        RainNoirBackground(lowVfx = uiState.preferences.lowVfxBatterySaver)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // TOP 10%: Safe Area + Compact HUD
            TopShiftHud(
                snapshot = snapshot,
                onOpenPause = onOpenPause
            )

            // Action Queue Step Ticker OR Guided Day 1 Onboarding Hint Banner
            ShiftStatusStrip(
                snapshot = snapshot,
                uiState = uiState
            )

            // MIDDLE 40%: Door Queue + Noodle Shop Booth Grid + Pre-Drop Preview Lines
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Door Queue Row (max 3 waiting)
                DoorQueueStrip(
                    snapshot = snapshot,
                    selectedPatronId = uiState.selectedDoorPatronId,
                    enabled = !uiState.isResolvingQueue,
                    onTapPatron = { patron -> onSelectDoorPatron(patron.id) },
                    onLongPressPatron = { patron ->
                        onShowTooltip(
                            TooltipInfo(
                                title = "${patron.codename} (${patron.faction.displayName})",
                                subtitle = "Craves ${patron.faction.craving.label} · Max Tension ${patron.maxTension} · ${patron.modifier.label}",
                                body = "${patron.faction.traitTitle}: ${patron.faction.traitSummary}\nRivalry: ${patron.faction.rivalrySummary}\n${patron.modifier.detail}",
                                accentFaction = patron.faction
                            )
                        )
                    },
                    onDragStart = { patron, startRoot ->
                        draggingPatron = patron
                        dragFingerInRoot = startRoot
                        onSelectDoorPatron(patron.id)
                    },
                    onDragMove = { rootPos ->
                        dragFingerInRoot = rootPos
                        onHoverBooth(findNearestEmptyBooth(rootPos))
                    },
                    onDragEnd = { patron ->
                        val dropIdx = findNearestEmptyBooth(dragFingerInRoot)
                        draggingPatron = null
                        onHoverBooth(null)
                        if (dropIdx != null) {
                            onSeatPatron(patron.id, dropIdx)
                        }
                    },
                    onDragCancel = {
                        draggingPatron = null
                        onHoverBooth(null)
                    }
                )

                // Spatial Booth Grid with Pre-Drop Canvas Overlay
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .onGloballyPositioned { coords ->
                            gridOriginInRoot = coords.boundsInRoot().topLeft
                        }
                ) {
                    val rows = snapshot.venueTier.rows
                    val cols = snapshot.venueTier.cols

                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (r in 0 until rows) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                for (c in 0 until cols) {
                                    val idx = r * cols + c
                                    val booth = snapshot.booths.getOrNull(idx)
                                    if (booth != null) {
                                        val isAffected = uiState.activeEvent?.affectedBoothIndices?.contains(idx) == true
                                        val isHovered = previewBoothIdx == idx
                                        val canReceiveBowl = booth.occupant != null && (
                                            snapshot.wokCards.isNotEmpty() ||
                                                uiState.armedPlainNoodles ||
                                                uiState.armedHoldingTray ||
                                                uiState.selectedDirectCardId != null
                                            )
                                        val canSeatHere = booth.isUnlocked && booth.occupant == null && activePreviewPatron != null

                                        BoothTile(
                                            booth = booth,
                                            isHovered = isHovered,
                                            isAffectedByEvent = isAffected,
                                            isBrawlEvent = uiState.activeEvent?.isBrawl == true && isAffected,
                                            canSeatHere = canSeatHere,
                                            canReceiveBowl = canReceiveBowl,
                                            onClick = { onBoothClick(idx) },
                                            onLongPress = {
                                                val occ = booth.occupant
                                                if (occ != null) {
                                                    onShowTooltip(
                                                        TooltipInfo(
                                                            title = "Booth #${idx + 1} · ${occ.codename}",
                                                            subtitle = "${occ.faction.displayName} · Craves ${occ.faction.craving.label} · Tension ${occ.tension}/${occ.maxTension}",
                                                            body = buildString {
                                                                append("${occ.faction.traitTitle}: ${occ.faction.traitSummary}\n")
                                                                append("Rivalry: ${occ.faction.rivalrySummary}\n")
                                                                if (occ.modifier != PatronModifier.NONE) {
                                                                    append("Archetype (${occ.modifier.label}): ${occ.modifier.detail}\n")
                                                                }
                                                                if (occ.isBossLieutenant) {
                                                                    append("BOSS INSPECTION: Serve ${2 - occ.bossBowlsServed} more Signature/Masterwork bowl(s) in ${occ.bossTurnsRemaining} turns.\n")
                                                                }
                                                                append("Table Durability: ${booth.durability}/${booth.maxDurability}")
                                                                if (booth.isDuctTaped) append(" (Duct-Taped)")
                                                            },
                                                            accentFaction = occ.faction
                                                        )
                                                    )
                                                } else {
                                                    onShowTooltip(
                                                        TooltipInfo(
                                                            title = "Booth #${idx + 1}",
                                                            subtitle = if (booth.isUnlocked) "Empty · Durability ${booth.durability}/${booth.maxDurability}" else "Locked during Day 1 Tutorial",
                                                            body = "Orthogonal neighbors share a wall for Rivalry Tension and Gossip Generation."
                                                        )
                                                    )
                                                }
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxSize()
                                                .onGloballyPositioned { coords ->
                                                    boothBoundsMap[idx] = coords.boundsInRoot()
                                                }
                                                .testTag("booth_tile_$idx")
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Pre-Drop Seating Preview Overlay: Dashed RED skull lines to Rivals, Solid GOLD lines to Gossip neighbors
                    if (placementPreview != null) {
                        val targetRect = boothBoundsMap[placementPreview.boothIndex]
                        if (targetRect != null) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val start = targetRect.center - gridOriginInRoot
                                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)

                                for (gIdx in placementPreview.gossipNeighborIndices) {
                                    val nRect = boothBoundsMap[gIdx] ?: continue
                                    val end = nRect.center - gridOriginInRoot
                                    drawLine(
                                        color = GossipGold,
                                        start = start,
                                        end = end,
                                        strokeWidth = 5.5f,
                                        cap = StrokeCap.Round
                                    )
                                    drawCircle(
                                        color = GossipGold,
                                        radius = 8f,
                                        center = Offset((start.x + end.x) / 2f, (start.y + end.y) / 2f)
                                    )
                                }

                                for (rIdx in placementPreview.rivalNeighborIndices) {
                                    val nRect = boothBoundsMap[rIdx] ?: continue
                                    val end = nRect.center - gridOriginInRoot
                                    drawLine(
                                        color = BrawlCrimson,
                                        start = start,
                                        end = end,
                                        strokeWidth = 6.5f,
                                        pathEffect = dashEffect,
                                        cap = StrokeCap.Round
                                    )
                                    val mid = Offset((start.x + end.x) / 2f, (start.y + end.y) / 2f)
                                    drawCircle(color = MidnightObsidian, radius = 12f, center = mid)
                                    drawCircle(color = BrawlCrimson, radius = 8f, center = mid)
                                }
                            }
                        }
                    }
                }
            }

            // BOTTOM 40% + 10% GESTURE CLEARANCE: Wok, Holding Tray, Plain Noodles, Curved Hand Fan
            KitchenCounterSection(
                snapshot = snapshot,
                uiState = uiState,
                onCardFlickOrTap = onCardFlickOrTap,
                onWokCardRemove = onWokCardRemove,
                onTogglePlainNoodles = onTogglePlainNoodles,
                onHoldingTrayClick = onHoldingTrayClick,
                onEndTurn = onEndTurn,
                onShowTooltip = onShowTooltip
            )
        }

        // Floating dragged patron ghost badge following finger
        val ghostPatron = draggingPatron
        if (ghostPatron != null) {
            Surface(
                color = CounterSteel.copy(alpha = 0.96f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(2.dp, factionPrimaryColor(ghostPatron.faction)),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (dragFingerInRoot.x - 105f).roundToInt(),
                            (dragFingerInRoot.y - 125f).roundToInt()
                        )
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FactionEmblemCanvas(faction = ghostPatron.faction, size = 24.dp)
                    Text(ghostPatron.codename, style = MaterialTheme.typography.labelLarge, color = ChalkWhite)
                }
            }
        }
    }
}

@Composable
private fun TopShiftHud(
    snapshot: GameSnapshot,
    onOpenPause: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            val tag = when {
                snapshot.mode == GameMode.DAILY_RUSH -> "LUNCH RUSH · ${snapshot.dailyDateSeed}"
                snapshot.isBossShift -> "DAY ${snapshot.dayNumber} · BOSS INSPECTION"
                snapshot.isTutorialDay1 -> "DAY 1 · GUIDED SHIFT"
                else -> "DAY ${snapshot.dayNumber} · ${snapshot.venueTier.title.uppercase()}"
            }
            Text(
                text = tag,
                style = MaterialTheme.typography.labelSmall,
                color = if (snapshot.isBossShift) GossipGold else ViperCyan
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                HudPill(Icons.Filled.Schedule, "T${snapshot.turnIndex}/${snapshot.maxTurns}", ViperCyan)
                HudPill(Icons.Filled.AttachMoney, "${snapshot.cash}", CalmMint)
                HudPill(Icons.Filled.Forum, "${snapshot.gossipInventory.size}", GossipGold)
                if (snapshot.tipMultiplierPercent != 100) {
                    Text(
                        text = "${snapshot.tipMultiplierPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (snapshot.tipMultiplierPercent > 100) CalmMint else BrawlCrimson
                    )
                }
            }
        }

        IconButton(
            onClick = onOpenPause,
            modifier = Modifier
                .size(48.dp)
                .testTag("pause_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Pause,
                contentDescription = stringResource(R.string.cd_pause_menu),
                tint = ChalkWhite
            )
        }
    }
}

@Composable
private fun HudPill(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = ChalkWhite)
    }
}

@Composable
private fun ShiftStatusStrip(
    snapshot: GameSnapshot,
    uiState: GameUiState
) {
    val activeEvent = uiState.activeEvent
    val tutorialStepText = if (snapshot.isTutorialDay1 && activeEvent == null) {
        val anySeated = snapshot.booths.any { it.occupant != null }
        val anyServed = snapshot.servedThisTurnCount > 0
        when {
            !anySeated -> "GUIDE 1/4: Drag or tap a patron from the Door Queue into an open booth."
            snapshot.wokCards.isEmpty() && !anyServed -> "GUIDE 2/4: Flick up or tap 1–2 matching ingredient cards into the Wok."
            snapshot.wokCards.isNotEmpty() -> "GUIDE 3/4: Tap the seated patron's booth to serve your steaming bowl!"
            else -> "GUIDE 4/4: Nice serve! Tap END TURN to collect cash & watch Tension tick."
        }
    } else null

    val bannerBg = when {
        activeEvent?.isBrawl == true -> BrawlCrimson.copy(alpha = 0.25f)
        activeEvent != null -> ViperMagenta.copy(alpha = 0.20f)
        tutorialStepText != null -> ViperCyan.copy(alpha = 0.16f)
        else -> CounterSteel.copy(alpha = 0.72f)
    }
    val borderColor = when {
        activeEvent?.isBrawl == true -> BrawlCrimson
        activeEvent != null -> ViperMagenta
        tutorialStepText != null -> ViperCyan
        else -> HairlineNeonRim
    }

    Surface(
        color = bannerBg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .testTag("shift_status_banner")
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            if (activeEvent != null) {
                Text(
                    text = "${activeEvent.step.badge} — ${activeEvent.headline}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (activeEvent.isBrawl) BrawlCrimson else GossipGold
                )
                Text(
                    text = activeEvent.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = ChalkWhite,
                    maxLines = 2
                )
            } else {
                Text(
                    text = tutorialStepText ?: snapshot.lastBannerMessage ?: "Seat patrons, cook in the Wok, then Serve.",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (tutorialStepText != null) ViperCyan else ChalkWhite,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DoorQueueStrip(
    snapshot: GameSnapshot,
    selectedPatronId: Int?,
    enabled: Boolean,
    onTapPatron: (Patron) -> Unit,
    onLongPressPatron: (Patron) -> Unit,
    onDragStart: (Patron, Offset) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: (Patron) -> Unit,
    onDragCancel: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.width(66.dp)) {
            Text(
                text = "DOOR ${snapshot.doorQueue.size}/3",
                style = MaterialTheme.typography.labelSmall,
                color = if (snapshot.doorQueue.size >= 3) BrawlCrimson else MutedSteel
            )
            Text(
                text = "SEAT ${snapshot.seatedCountThisTurn}/2",
                style = MaterialTheme.typography.labelSmall,
                color = ViperCyan
            )
        }

        if (snapshot.doorQueue.isEmpty()) {
            Surface(
                color = MidnightObsidian.copy(alpha = 0.55f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, HairlineNeonRim.copy(alpha = 0.5f)),
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("No patrons waiting at the door.", style = MaterialTheme.typography.bodySmall, color = MutedSteel)
                }
            }
        } else {
            snapshot.doorQueue.forEach { patron ->
                val isSelected = selectedPatronId == patron.id
                val accent = factionPrimaryColor(patron.faction)
                var chipTopLeftInRoot by remember(patron.id) { mutableStateOf(Offset.Zero) }
                var currentDragRoot by remember(patron.id) { mutableStateOf(Offset.Zero) }

                Surface(
                    color = if (isSelected) accent.copy(alpha = 0.24f) else CounterSteel,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        width = if (isSelected) 1.8.dp else 1.dp,
                        color = if (isSelected) accent else accent.copy(alpha = 0.55f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .onGloballyPositioned { coords ->
                            chipTopLeftInRoot = coords.boundsInRoot().topLeft
                        }
                        .pointerInput(patron.id, enabled) {
                            if (!enabled) return@pointerInput
                            detectDragGestures(
                                onDragStart = { localOffset ->
                                    currentDragRoot = chipTopLeftInRoot + localOffset
                                    onDragStart(patron, currentDragRoot)
                                },
                                onDrag = { _, dragAmount ->
                                    currentDragRoot += dragAmount
                                    onDragMove(currentDragRoot)
                                },
                                onDragEnd = { onDragEnd(patron) },
                                onDragCancel = { onDragCancel() }
                            )
                        }
                        .combinedClickable(
                            enabled = enabled,
                            onClick = { onTapPatron(patron) },
                            onLongClick = { onLongPressPatron(patron) }
                        )
                        .testTag("door_patron_${patron.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        FactionEmblemCanvas(faction = patron.faction, size = 26.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = patron.codename,
                                style = MaterialTheme.typography.labelSmall,
                                color = ChalkWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Icon(
                                    imageVector = flavorIcon(patron.faction.craving),
                                    contentDescription = patron.faction.craving.label,
                                    tint = flavorColor(patron.faction.craving),
                                    modifier = Modifier.size(12.dp)
                                )
                                if (patron.modifier != PatronModifier.NONE) {
                                    Text(
                                        text = patron.modifier.label.take(3).uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DogAmber
                                    )
                                } else {
                                    Text(
                                        text = "🔥${patron.tension}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedSteel
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BoothTile(
    booth: Booth,
    isHovered: Boolean,
    isAffectedByEvent: Boolean,
    isBrawlEvent: Boolean,
    canSeatHere: Boolean,
    canReceiveBowl: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val occupant = booth.occupant
    val isCritical = occupant != null && occupant.tension >= occupant.maxTension - 1

    val borderColor = when {
        !booth.isUnlocked -> HairlineNeonRim.copy(alpha = 0.25f)
        isBrawlEvent -> BrawlCrimson
        isHovered -> GossipGold
        canReceiveBowl -> CalmMint
        canSeatHere -> ViperCyan
        isCritical -> BrawlCrimson.copy(alpha = 0.85f)
        occupant != null -> factionPrimaryColor(occupant.faction).copy(alpha = 0.7f)
        else -> HairlineNeonRim
    }

    val containerColor = when {
        !booth.isUnlocked -> MidnightObsidian.copy(alpha = 0.35f)
        isBrawlEvent -> BrawlCrimson.copy(alpha = 0.28f)
        isHovered -> GossipGold.copy(alpha = 0.16f)
        isAffectedByEvent -> ViperCyan.copy(alpha = 0.16f)
        occupant != null -> CounterSteel.copy(alpha = 0.94f)
        else -> RainWetSlate.copy(alpha = 0.78f)
    }

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(if (isHovered || canReceiveBowl || isBrawlEvent) 2.dp else 1.dp, borderColor),
        modifier = modifier.combinedClickable(
            enabled = booth.isUnlocked,
            onClick = onClick,
            onLongClick = onLongPress
        )
    ) {
        if (!booth.isUnlocked) {
            Box(contentAlignment = Alignment.Center) {
                Text("CLOSED", style = MaterialTheme.typography.labelSmall, color = MutedSteel.copy(alpha = 0.4f))
            }
        } else if (occupant == null) {
            Box(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                Text(
                    text = "#${booth.index + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSteel.copy(alpha = 0.6f),
                    modifier = Modifier.align(Alignment.TopStart)
                )
                if (booth.isDuctTaped) {
                    Icon(
                        imageVector = Icons.Filled.Build,
                        contentDescription = "Duct taped table",
                        tint = DogAmber,
                        modifier = Modifier.size(14.dp).align(Alignment.TopEnd)
                    )
                }
                Text(
                    text = if (canSeatHere) "SEAT HERE" else "OPEN BOOTH",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (canSeatHere) ViperCyan else MutedSteel.copy(alpha = 0.6f),
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top row: Emblem + Name + Craving Icon + Truce/Boss badges
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        FactionEmblemCanvas(
                            faction = occupant.faction,
                            size = 26.dp,
                            isBoss = occupant.isBossLieutenant
                        )
                        Column {
                            Text(
                                text = occupant.codename,
                                style = MaterialTheme.typography.labelMedium,
                                color = ChalkWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (occupant.isBossLieutenant) {
                                Text(
                                    text = "BOSS ${occupant.bossBowlsServed}/2 · ${occupant.bossTurnsRemaining}T",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GossipGold
                                )
                            } else if (occupant.modifier != PatronModifier.NONE) {
                                Text(
                                    text = occupant.modifier.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DogAmber
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (booth.truceTurnsRemaining > 0) {
                            Icon(Icons.Filled.Shield, contentDescription = "Truce active", tint = TruceBlue, modifier = Modifier.size(14.dp))
                        }
                        Icon(
                            imageVector = flavorIcon(occupant.faction.craving),
                            contentDescription = occupant.faction.craving.label,
                            tint = flavorColor(occupant.faction.craving),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Event Tag or Served Indicator
                AnimatedVisibility(visible = booth.lastEventTag != null || occupant.servedThisTurn) {
                    Text(
                        text = booth.lastEventTag ?: "SERVED · READY",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (occupant.servedThisTurn) CalmMint else GossipGold,
                        maxLines = 1
                    )
                }

                // Bottom row: Tension Flames + Durability / Critical warning
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TensionFlameRow(tension = occupant.tension, maxTension = occupant.maxTension)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        if (isCritical) {
                            Icon(Icons.Filled.Warning, contentDescription = "Critical tension", tint = BrawlCrimson, modifier = Modifier.size(13.dp))
                        }
                        if (booth.maxDurability > 1) {
                            Text("HP ${booth.durability}", style = MaterialTheme.typography.labelSmall, color = MutedSteel)
                        }
                    }
                }
            }
        }
    }
}
