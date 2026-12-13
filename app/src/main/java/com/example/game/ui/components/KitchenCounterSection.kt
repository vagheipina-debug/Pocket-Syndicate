package com.example.game.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RamenDining
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.TakeoutDining
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.game.engine.ShiftRulesEngine
import com.example.game.model.CardInstance
import com.example.game.model.Flavor
import com.example.game.model.GameSnapshot
import com.example.game.ui.GameUiState
import com.example.game.ui.TooltipInfo
import com.example.ui.theme.CalmMint
import com.example.ui.theme.ChalkWhite
import com.example.ui.theme.CounterSteel
import com.example.ui.theme.DogAmber
import com.example.ui.theme.ElevatedPanel
import com.example.ui.theme.GossipGold
import com.example.ui.theme.HairlineNeonRim
import com.example.ui.theme.MidnightObsidian
import com.example.ui.theme.MutedSteel
import com.example.ui.theme.RainWetSlate
import com.example.ui.theme.ViperCyan
import com.example.ui.theme.ViperMagenta
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KitchenCounterSection(
    snapshot: GameSnapshot,
    uiState: GameUiState,
    onCardFlickOrTap: (Int) -> Unit,
    onWokCardRemove: (Int) -> Unit,
    onTogglePlainNoodles: () -> Unit,
    onHoldingTrayClick: () -> Unit,
    onEndTurn: () -> Unit,
    onShowTooltip: (TooltipInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeBowl = remember(snapshot.wokCards) { ShiftRulesEngine.evaluateBowl(snapshot.wokCards) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(RainWetSlate.copy(alpha = 0.94f), RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .padding(top = 10.dp)
            .navigationBarsPadding()
            // Bottom gesture navigation clearance (keeps draggable card edges clear of Android nav bar)
            .padding(bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Row 1: Wok Station + Holding Tray + Permanent Plain Noodles Reserve
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Wok Slots Panel
            Surface(
                color = CounterSteel,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(
                    width = if (snapshot.wokCards.isNotEmpty()) 1.5.dp else 1.dp,
                    color = if (snapshot.wokCards.isNotEmpty()) DogAmber else HairlineNeonRim
                ),
                modifier = Modifier
                    .weight(1.7f)
                    .height(66.dp)
                    .testTag("wok_station")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = activeBowl?.let { "${it.tierName.uppercase()} · $${it.baseCash}" } ?: "WOK (${snapshot.wokCards.size}/${snapshot.maxWokSlots})",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (activeBowl != null) GossipGold else MutedSteel,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (activeBowl != null) {
                            Text(
                                text = "TAP BOOTH",
                                style = MaterialTheme.typography.labelSmall,
                                color = CalmMint
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (slot in 0 until 3) {
                            val unlocked = slot < snapshot.maxWokSlots
                            val card = snapshot.wokCards.getOrNull(slot)
                            WokSlotChip(
                                unlocked = unlocked,
                                card = card,
                                onClick = { card?.let { onWokCardRemove(it.instanceId) } },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .testTag("wok_slot_$slot")
                            )
                        }
                    }
                }
            }

            // Holding Tray (Unlockable)
            Surface(
                color = if (uiState.armedHoldingTray) ViperCyan.copy(alpha = 0.22f) else CounterSteel,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    1.dp,
                    when {
                        !snapshot.hasHoldingTray -> HairlineNeonRim.copy(alpha = 0.45f)
                        uiState.armedHoldingTray -> ViperCyan
                        snapshot.holdingTrayBowl != null -> CalmMint
                        else -> HairlineNeonRim
                    }
                ),
                modifier = Modifier
                    .width(62.dp)
                    .height(66.dp)
                    .combinedClickable(
                        enabled = !uiState.isResolvingQueue && snapshot.hasHoldingTray,
                        onClick = onHoldingTrayClick,
                        onLongClick = {
                            onShowTooltip(
                                TooltipInfo(
                                    title = "Prep Holding Tray",
                                    subtitle = if (snapshot.hasHoldingTray) "Unlocked" else "Locked · After-Hours Shop ($45)",
                                    body = "Tap while Wok has ingredients to buffer 1 cooked bowl for the next turn. Tap again to arm and serve."
                                )
                            )
                        }
                    )
                    .testTag("holding_tray_slot")
            ) {
                Column(
                    modifier = Modifier.padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (snapshot.hasHoldingTray) Icons.Filled.TakeoutDining else Icons.Filled.Lock,
                        contentDescription = "Holding tray",
                        tint = when {
                            !snapshot.hasHoldingTray -> MutedSteel.copy(alpha = 0.45f)
                            snapshot.holdingTrayBowl != null -> CalmMint
                            else -> MutedSteel
                        },
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = when {
                            !snapshot.hasHoldingTray -> "TRAY"
                            snapshot.holdingTrayBowl != null -> "$${snapshot.holdingTrayBowl.baseCash}"
                            else -> "HOLD"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (snapshot.holdingTrayBowl != null) CalmMint else MutedSteel
                    )
                }
            }

            // Permanent Reserve: 0-cost Plain Noodles (Zero Dead-Hand Soft-Locks)
            Surface(
                color = if (uiState.armedPlainNoodles) GossipGold.copy(alpha = 0.22f) else CounterSteel,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    width = if (uiState.armedPlainNoodles) 1.6.dp else 1.dp,
                    color = if (uiState.armedPlainNoodles) GossipGold else HairlineNeonRim
                ),
                modifier = Modifier
                    .width(72.dp)
                    .height(66.dp)
                    .combinedClickable(
                        enabled = !uiState.isResolvingQueue,
                        onClick = onTogglePlainNoodles,
                        onLongClick = {
                            onShowTooltip(
                                TooltipInfo(
                                    title = "Plain Noodles (Permanent Reserve)",
                                    subtitle = "Always Available · 0 Cost",
                                    body = "Reduces patron Tension by 1 and earns $5. Keeps you from ever being soft-locked by a dead hand."
                                )
                            )
                        }
                    )
                    .testTag("plain_noodles_reserve")
            ) {
                Column(
                    modifier = Modifier.padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.RamenDining,
                        contentDescription = "Plain noodles reserve",
                        tint = if (uiState.armedPlainNoodles) GossipGold else ChalkWhite,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "PLAIN",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (uiState.armedPlainNoodles) GossipGold else ChalkWhite
                    )
                    Text(
                        text = "-1🔥 $5",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSteel
                    )
                }
            }
        }

        // Row 2: Curved Hand Fan (20dp horizontal edge padding for Android back-swipe clearance!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(104.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            if (snapshot.hand.isEmpty()) {
                Text(
                    text = "Hand empty — tap Plain Noodles or End Turn to draw 5 cards.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSteel,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.Bottom
                ) {
                    val count = snapshot.hand.size
                    val mid = (count - 1) / 2f
                    snapshot.hand.forEachIndexed { idx, card ->
                        val offsetFromMid = idx - mid
                        val angle = offsetFromMid * 3.2f
                        val verticalArcDp = (abs(offsetFromMid) * 5f).dp
                        val isSelected = uiState.selectedDirectCardId == card.instanceId

                        IngredientHandCard(
                            card = card,
                            selected = isSelected,
                            enabled = !uiState.isResolvingQueue,
                            rotationDeg = angle,
                            onFlickOrTap = { onCardFlickOrTap(card.instanceId) },
                            onLongPress = {
                                onShowTooltip(
                                    TooltipInfo(
                                        title = card.name,
                                        subtitle = "Tier ${card.tier} · ${card.flavor.label}${if (card.bonusCash > 0) " · +$${card.bonusCash} bonus" else ""}",
                                        body = card.description
                                    )
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .padding(top = verticalArcDp)
                                .testTag("hand_card_${card.instanceId}")
                        )
                    }
                }
            }
        }

        // Row 3: Deck Counts + END TURN Primary Action (>= 48dp touch target)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MidnightObsidian.copy(alpha = 0.7f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, HairlineNeonRim),
                modifier = Modifier.height(48.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("DECK ${snapshot.drawPile.size}", style = MaterialTheme.typography.labelSmall, color = ViperCyan)
                    Text("·", style = MaterialTheme.typography.labelSmall, color = HairlineNeonRim)
                    Text("DISC ${snapshot.discardPile.size}", style = MaterialTheme.typography.labelSmall, color = MutedSteel)
                }
            }

            Button(
                onClick = onEndTurn,
                enabled = !uiState.isResolvingQueue,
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
                    .testTag("end_turn_button")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (uiState.isResolvingQueue) "RESOLVING..." else "END TURN (${snapshot.turnIndex}/${snapshot.maxTurns})",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun WokSlotChip(
    unlocked: Boolean,
    card: CardInstance?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        enabled = unlocked && card != null,
        color = when {
            !unlocked -> MidnightObsidian.copy(alpha = 0.5f)
            card != null -> flavorColor(card.flavor).copy(alpha = 0.22f)
            else -> ElevatedPanel
        },
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(
            1.dp,
            when {
                !unlocked -> HairlineNeonRim.copy(alpha = 0.35f)
                card != null -> flavorColor(card.flavor)
                else -> HairlineNeonRim
            }
        ),
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
            when {
                !unlocked -> Icon(Icons.Filled.Lock, contentDescription = "Locked wok slot", tint = MutedSteel.copy(alpha = 0.45f), modifier = Modifier.size(14.dp))
                card != null -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Icon(flavorIcon(card.flavor), contentDescription = card.flavor.label, tint = flavorColor(card.flavor), modifier = Modifier.size(14.dp))
                    Text(
                        text = card.flavor.label.take(3).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = ChalkWhite,
                        maxLines = 1
                    )
                }
                else -> Icon(Icons.Filled.Restaurant, contentDescription = "Empty wok slot", tint = MutedSteel.copy(alpha = 0.5f), modifier = Modifier.size(14.dp))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun IngredientHandCard(
    card: CardInstance,
    selected: Boolean,
    enabled: Boolean,
    rotationDeg: Float,
    onFlickOrTap: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = flavorColor(card.flavor)
    var dragOffsetY by remember(card.instanceId) { mutableFloatStateOf(0f) }

    Surface(
        color = if (selected) accent.copy(alpha = 0.28f) else CounterSteel,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (selected || dragOffsetY < -18f) 1.8.dp else 1.dp,
            color = if (selected || dragOffsetY < -18f) accent else accent.copy(alpha = 0.55f)
        ),
        modifier = modifier
            .height(92.dp)
            .offset { IntOffset(0, dragOffsetY.roundToInt().coerceIn(-42, 8)) }
            .rotate(rotationDeg)
            .clip(RoundedCornerShape(12.dp))
            .pointerInput(card.instanceId, enabled) {
                if (!enabled) return@pointerInput
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (dragOffsetY < -32f) {
                            onFlickOrTap()
                        }
                        dragOffsetY = 0f
                    },
                    onDragCancel = { dragOffsetY = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        dragOffsetY = (dragOffsetY + dragAmount).coerceIn(-64f, 12f)
                    }
                )
            }
            .combinedClickable(
                enabled = enabled,
                onClick = onFlickOrTap,
                onLongClick = onLongPress
            )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = flavorIcon(card.flavor),
                    contentDescription = card.flavor.label,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
                if (card.tier > 1) {
                    Text(
                        text = "T${card.tier}",
                        style = MaterialTheme.typography.labelSmall,
                        color = GossipGold
                    )
                }
            }

            Text(
                text = card.name,
                style = MaterialTheme.typography.labelSmall,
                color = ChalkWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            val footer = when {
                card.flavor == Flavor.COOLING -> "-1🔥 DIRECT"
                card.flavor == Flavor.TRUCE -> "FREEZE 2T"
                card.flavor == Flavor.WILDCARD -> "ANY FLAVOR"
                card.bonusCash > 0 -> "+$${card.bonusCash}"
                else -> card.flavor.label.uppercase()
            }
            Text(
                text = footer,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1
            )
        }
    }
}
