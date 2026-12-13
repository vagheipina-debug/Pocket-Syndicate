package com.example.game.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.game.engine.CardCatalog
import com.example.game.engine.ShiftRulesEngine
import com.example.game.model.Faction
import com.example.game.model.GameMode
import com.example.game.model.GameSnapshot
import com.example.game.model.UpgradeId
import com.example.game.ui.components.FactionEmblemCanvas
import com.example.game.ui.components.RainNoirBackground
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

@Composable
fun ShiftSummaryScreen(
    snapshot: GameSnapshot,
    lowVfx: Boolean,
    onContinue: () -> Unit,
    onBackToHub: () -> Unit
) {
    val summary = snapshot.lastShiftSummary ?: return

    Box(modifier = Modifier.fillMaxSize()) {
        RainNoirBackground(lowVfx = lowVfx)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (summary.endedByBrawl) "SHIFT SHUT DOWN — BAR BRAWL" else "NIGHT SHIFT COMPLETE",
                style = MaterialTheme.typography.headlineMedium,
                color = if (summary.endedByBrawl) BrawlCrimson else CalmMint
            )
            Text(
                text = if (summary.mode == GameMode.DAILY_RUSH) {
                    "Lunch Rush Daily Seed · ${snapshot.dailyDateSeed}"
                } else {
                    "Day ${summary.dayNumber} · ${summary.venueTier.title}"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSteel
            )

            if (summary.unlockedNextVenue != null) {
                Surface(
                    color = GossipGold.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, GossipGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "INSPECTION PASSED! Unlocked Venue Tier ${summary.unlockedNextVenue.tierNumber}: ${summary.unlockedNextVenue.title}!",
                        style = MaterialTheme.typography.titleSmall,
                        color = GossipGold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (summary.mode == GameMode.DAILY_RUSH) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CounterSteel),
                    border = BorderStroke(1.5.dp, ViperMagenta),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("LUNCH RUSH FINAL SCORE", style = MaterialTheme.typography.labelMedium, color = ViperMagenta)
                        Text("${summary.dailyScore}", style = MaterialTheme.typography.displaySmall, color = GossipGold)
                        Text(
                            text = "(${summary.cashEarned} × 10) + (${summary.gossipGenerated} × 150) − (${summary.brawls} × 500)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSteel
                        )
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = RainWetSlate),
                border = BorderStroke(1.dp, HairlineNeonRim),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SummaryMetricRow("Cash Earned", "+$${summary.cashEarned}", CalmMint)
                    SummaryMetricRow("Gossip Harvested", "+${summary.gossipGenerated} Intel", GossipGold)
                    SummaryMetricRow("Shift Duration", "${summary.durationSeconds}s", ChalkWhite)
                    if (summary.cleanupPenalty > 0) {
                        SummaryMetricRow("Brawl Cleanup Penalty", "-$${summary.cleanupPenalty}", BrawlCrimson)
                    }
                    if (summary.queuePenaltyPercent > 0) {
                        SummaryMetricRow("Door Overflow Tip Penalty", "-${summary.queuePenaltyPercent}%", DogAmber)
                    }
                    if (summary.endedByBrawl) {
                        Text(
                            text = "Broken booths will auto-repair with free duct tape (1 HP) before the next shift.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSteel
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            Button(
                onClick = onContinue,
                colors = ButtonDefaults.buttonColors(containerColor = ViperCyan, contentColor = MidnightObsidian),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("summary_continue_button")
            ) {
                Text(
                    text = if (summary.mode == GameMode.DAILY_RUSH) "VIEW LUNCH RUSH BOARD" else "ENTER AFTER-HOURS",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            OutlinedButton(
                onClick = onBackToHub,
                border = BorderStroke(1.dp, HairlineNeonRim),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(48.dp)
            ) {
                Text("RETURN TO HUB", style = MaterialTheme.typography.labelLarge, color = MutedSteel)
            }
        }
    }
}

@Composable
private fun SummaryMetricRow(label: String, value: String, valueColor: androidx.compose.ui.graphics.Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MutedSteel)
        Text(value, style = MaterialTheme.typography.titleSmall, color = valueColor)
    }
}

@Composable
fun AfterHoursScreen(
    snapshot: GameSnapshot,
    selectedTab: Int,
    lowVfx: Boolean,
    onSelectTab: (Int) -> Unit,
    onSellGossip: (String) -> Unit,
    onLeakGossip: (Faction) -> Unit,
    onHoldLeverage: () -> Unit,
    onBuyUpgrade: (UpgradeId) -> Unit,
    onBuyIngredient: (String) -> Unit,
    onThinCard: (Int) -> Unit,
    onStartNextShift: () -> Unit,
    onBackToHub: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        RainNoirBackground(lowVfx = lowVfx)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top After-Hours Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("AFTER-HOURS · DAY ${snapshot.dayNumber}", style = MaterialTheme.typography.headlineSmall, color = GossipGold)
                    Text("${snapshot.venueTier.title} · Next: Day ${snapshot.dayNumber + 1}${if ((snapshot.dayNumber + 1) % 5 == 0) " (BOSS!)" else ""}", style = MaterialTheme.typography.labelSmall, color = MutedSteel)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.AttachMoney, contentDescription = null, tint = CalmMint, modifier = Modifier.size(16.dp))
                        Text("${snapshot.cash}", style = MaterialTheme.typography.titleMedium, color = CalmMint)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Forum, contentDescription = null, tint = GossipGold, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("${snapshot.gossipInventory.size}", style = MaterialTheme.typography.titleMedium, color = GossipGold)
                    }
                }
            }

            // Status Banner
            snapshot.lastBannerMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = ViperCyan,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                )
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = RainWetSlate,
                contentColor = ViperCyan,
                indicator = { positions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(positions[selectedTab]),
                        color = ViperCyan
                    )
                }
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { onSelectTab(0) },
                    text = { Text("BLACKMAIL BOARD (${snapshot.gossipInventory.size})", style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.testTag("tab_blackmail")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { onSelectTab(1) },
                    text = { Text("SHOP & DECK", style = MaterialTheme.typography.labelLarge) },
                    modifier = Modifier.testTag("tab_shop")
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (selectedTab == 0) {
                    BlackmailBoardTab(
                        snapshot = snapshot,
                        onSellGossip = onSellGossip,
                        onLeakGossip = onLeakGossip,
                        onHoldLeverage = onHoldLeverage
                    )
                } else {
                    ShopAndDeckTab(
                        snapshot = snapshot,
                        onBuyUpgrade = onBuyUpgrade,
                        onBuyIngredient = onBuyIngredient,
                        onThinCard = onThinCard
                    )
                }
                Spacer(Modifier.height(8.dp))
            }

            // Sticky Bottom Launch Bar
            Surface(
                color = RainWetSlate,
                border = BorderStroke(1.dp, HairlineNeonRim),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onBackToHub,
                        border = BorderStroke(1.dp, HairlineNeonRim),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(50.dp)
                    ) {
                        Text("HUB", style = MaterialTheme.typography.labelLarge, color = MutedSteel)
                    }
                    Button(
                        onClick = onStartNextShift,
                        colors = ButtonDefaults.buttonColors(containerColor = ViperCyan, contentColor = MidnightObsidian),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("launch_next_shift_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("START DAY ${snapshot.dayNumber + 1} SHIFT", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun BlackmailBoardTab(
    snapshot: GameSnapshot,
    onSellGossip: (String) -> Unit,
    onLeakGossip: (Faction) -> Unit,
    onHoldLeverage: () -> Unit
) {
    // Hold Leverage (Burn 2 Gossip -> Truce Card)
    Card(
        colors = CardDefaults.cardColors(containerColor = CounterSteel),
        border = BorderStroke(1.dp, TruceBlue.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Handshake, contentDescription = null, tint = TruceBlue, modifier = Modifier.size(18.dp))
                    Text("HOLD LEVERAGE · TRUCE CARD", style = MaterialTheme.typography.titleSmall, color = TruceBlue)
                }
                Text("Burn 2 Gossip to add a 0-cost Truce Card (freezes rivalry for 2 turns).", style = MaterialTheme.typography.bodySmall, color = MutedSteel)
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onHoldLeverage,
                enabled = snapshot.gossipInventory.size >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = TruceBlue, contentColor = MidnightObsidian),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(44.dp).testTag("hold_leverage_button")
            ) {
                Text("2 INTEL", style = MaterialTheme.typography.labelMedium)
            }
        }
    }

    // Leak Gossip (Market Manipulation - 50% off Tier 2/3)
    Text("LEAK INTEL (CRASH INGREDIENT PRICES -50%)", style = MaterialTheme.typography.labelLarge, color = ViperCyan)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Faction.entries.forEach { faction ->
            val alreadyLeaked = snapshot.marketDiscountFactions.contains(faction)
            val canLeak = snapshot.gossipInventory.isNotEmpty() && !alreadyLeaked
            Surface(
                color = if (alreadyLeaked) CalmMint.copy(alpha = 0.16f) else RainWetSlate,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (alreadyLeaked) CalmMint else factionPrimaryColor(faction).copy(alpha = 0.5f)),
                modifier = Modifier.weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FactionEmblemCanvas(faction = faction, size = 24.dp)
                    Text(faction.shortTag, style = MaterialTheme.typography.labelSmall, color = ChalkWhite)
                    OutlinedButton(
                        onClick = { onLeakGossip(faction) },
                        enabled = canLeak,
                        border = BorderStroke(1.dp, if (canLeak) ViperCyan else HairlineNeonRim),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().height(36.dp)
                    ) {
                        Text(if (alreadyLeaked) "-50% ON" else "LEAK 1", style = MaterialTheme.typography.labelSmall, color = if (alreadyLeaked) CalmMint else ChalkWhite)
                    }
                }
            }
        }
    }

    // Sell Gossip across 4 Districts
    Text("SELL GOSSIP (DISTRICT CONTRACTS)", style = MaterialTheme.typography.labelLarge, color = GossipGold)
    snapshot.districtContracts.forEach { contract ->
        val hasGossip = snapshot.gossipInventory.isNotEmpty()
        val heatNow = snapshot.factionHeat[contract.targetFaction] ?: 0
        Card(
            colors = CardDefaults.cardColors(containerColor = RainWetSlate),
            border = BorderStroke(1.dp, factionPrimaryColor(contract.targetFaction).copy(alpha = 0.45f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(contract.districtName.uppercase(), style = MaterialTheme.typography.titleSmall, color = ChalkWhite)
                    Text(contract.flavorNote, style = MaterialTheme.typography.bodySmall, color = MutedSteel)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = DogAmber, modifier = Modifier.size(13.dp))
                        Text(
                            text = "${contract.targetFaction.shortTag} Heat +1 (now $heatNow)",
                            style = MaterialTheme.typography.labelSmall,
                            color = DogAmber
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onSellGossip(contract.id) },
                    enabled = hasGossip,
                    colors = ButtonDefaults.buttonColors(containerColor = GossipGold, contentColor = MidnightObsidian),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(44.dp).testTag("sell_contract_${contract.id}")
                ) {
                    Text("+$${contract.payoutCash}", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun ShopAndDeckTab(
    snapshot: GameSnapshot,
    onBuyUpgrade: (UpgradeId) -> Unit,
    onBuyIngredient: (String) -> Unit,
    onThinCard: (Int) -> Unit
) {
    Text("KITCHEN & FURNITURE UPGRADES", style = MaterialTheme.typography.labelLarge, color = ViperCyan)
    UpgradeId.entries.forEach { upg ->
        val owned = snapshot.ownedUpgrades.contains(upg)
        val canAfford = snapshot.cash >= upg.cost && !owned
        Card(
            colors = CardDefaults.cardColors(containerColor = if (owned) CounterSteel else RainWetSlate),
            border = BorderStroke(1.dp, if (owned) CalmMint else HairlineNeonRim),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("${upg.title} · ${upg.category}", style = MaterialTheme.typography.titleSmall, color = if (owned) CalmMint else ChalkWhite)
                    Text(upg.summary, style = MaterialTheme.typography.bodySmall, color = MutedSteel)
                }
                Spacer(Modifier.width(8.dp))
                if (owned) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = "Owned", tint = CalmMint, modifier = Modifier.size(26.dp))
                } else {
                    Button(
                        onClick = { onBuyUpgrade(upg) },
                        enabled = canAfford,
                        colors = ButtonDefaults.buttonColors(containerColor = ViperCyan, contentColor = MidnightObsidian),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(44.dp).testTag("buy_upgrade_${upg.name}")
                    ) {
                        Text("$${upg.cost}", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }

    Text("RARE TIER-2 / TIER-3 INGREDIENTS", style = MaterialTheme.typography.labelLarge, color = GossipGold)
    if (snapshot.shopOfferTemplateIds.isEmpty()) {
        Text("All street market offers bought out for tonight.", style = MaterialTheme.typography.bodySmall, color = MutedSteel)
    } else {
        snapshot.shopOfferTemplateIds.forEach { tplId ->
            val tpl = CardCatalog.templates[tplId] ?: return@forEach
            val price = ShiftRulesEngine.effectiveIngredientPrice(snapshot, tpl)
            val isDiscounted = price < tpl.shopPrice
            Card(
                colors = CardDefaults.cardColors(containerColor = RainWetSlate),
                border = BorderStroke(1.dp, flavorColor(tpl.flavor).copy(alpha = 0.55f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(flavorIcon(tpl.flavor), contentDescription = tpl.flavor.label, tint = flavorColor(tpl.flavor), modifier = Modifier.size(24.dp))
                        Column {
                            Text("${tpl.name} (T${tpl.tier})", style = MaterialTheme.typography.titleSmall, color = ChalkWhite)
                            Text(tpl.description, style = MaterialTheme.typography.bodySmall, color = MutedSteel)
                            if (isDiscounted) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Icon(Icons.Filled.LocalOffer, contentDescription = null, tint = CalmMint, modifier = Modifier.size(12.dp))
                                    Text("LEAKED -50% OFF!", style = MaterialTheme.typography.labelSmall, color = CalmMint)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onBuyIngredient(tplId) },
                        enabled = snapshot.cash >= price,
                        colors = ButtonDefaults.buttonColors(containerColor = GossipGold, contentColor = MidnightObsidian),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(44.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            if (isDiscounted) {
                                Text(
                                    text = "$${tpl.shopPrice}",
                                    style = MaterialTheme.typography.labelSmall,
                                    textDecoration = TextDecoration.LineThrough,
                                    color = MidnightObsidian.copy(alpha = 0.65f)
                                )
                            }
                            Text("$$price", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }

    Text("DECK THINNING (REMOVE CARD · $${ShiftRulesEngine.DECK_THIN_COST})", style = MaterialTheme.typography.labelLarge, color = ViperMagenta)
    Text(
        text = "Current Deck: ${snapshot.masterDeck.size} cards (min 6). Remove weak starter cards to draw combos reliably.",
        style = MaterialTheme.typography.bodySmall,
        color = MutedSteel
    )
    snapshot.masterDeck.take(8).forEach { card ->
        Card(
            colors = CardDefaults.cardColors(containerColor = CounterSteel),
            border = BorderStroke(1.dp, HairlineNeonRim),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(flavorIcon(card.flavor), contentDescription = card.flavor.label, tint = flavorColor(card.flavor), modifier = Modifier.size(18.dp))
                    Text("${card.name} (${card.flavor.label})", style = MaterialTheme.typography.bodyMedium, color = ChalkWhite)
                }
                OutlinedButton(
                    onClick = { onThinCard(card.instanceId) },
                    enabled = snapshot.cash >= ShiftRulesEngine.DECK_THIN_COST && snapshot.masterDeck.size > 6,
                    border = BorderStroke(1.dp, ViperMagenta.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.height(38.dp)
                ) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove card", tint = ViperMagenta, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("$${ShiftRulesEngine.DECK_THIN_COST}", style = MaterialTheme.typography.labelSmall, color = ChalkWhite)
                }
            }
        }
    }
}
