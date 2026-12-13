package com.example.game.model

import com.squareup.moshi.JsonClass

enum class Faction(
    val displayName: String,
    val shortTag: String,
    val craving: Flavor,
    val maxTension: Int,
    val traitTitle: String,
    val traitSummary: String,
    val rivalrySummary: String
) {
    NEON_VIPERS(
        displayName = "Neon Vipers",
        shortTag = "VIPERS",
        craving = Flavor.SPICY,
        maxTension = 3,
        traitTitle = "Impatient",
        traitSummary = "Max Tension is 3 instead of 4.",
        rivalrySummary = "Hates Iron Dogs"
    ),
    IRON_DOGS(
        displayName = "Iron Dogs",
        shortTag = "DOGS",
        craving = Flavor.SAVORY,
        maxTension = 4,
        traitTitle = "Heavy Tippers",
        traitSummary = "+$10 bonus cash on 3-card Masterwork bowls.",
        rivalrySummary = "Hates Neon Vipers"
    ),
    GHOST_CARTEL(
        displayName = "Ghost Cartel",
        shortTag = "GHOST",
        craving = Flavor.UMAMI,
        maxTension = 4,
        traitTitle = "Whisperers",
        traitSummary = "+1 bonus Gossip if served while Calm (Tension <= 1).",
        rivalrySummary = "Neutral while calm; hates ALL neighbors at Max Tension"
    )
}

enum class Flavor(val label: String) {
    SPICY("Spicy"),
    SAVORY("Savory"),
    UMAMI("Umami"),
    WILDCARD("Wild"),
    COOLING("Cool"),
    TRUCE("Truce"),
    PLAIN("Plain")
}

enum class PatronModifier(val label: String, val detail: String) {
    NONE("Regular", "Standard syndicate regular."),
    ENFORCER("Enforcer", "Adds +1 extra Tension to adjacent rivals each Patron Turn."),
    BROKER("Broker", "Doubles Gossip generated when seated next to another gang."),
    COURIER("Courier", "Leaves after 2 turns if unserved (-$15 rep fine)."),
    ROWDY("Rowdy", "Interacts diagonally as well as orthogonally.")
}

enum class VenueTier(
    val tierNumber: Int,
    val title: String,
    val rows: Int,
    val cols: Int,
    val shiftTurns: Int
) {
    ALLEYWAY_CART(1, "Alleyway Cart", 2, 2, 6),
    SUBWAY_NOODLE_BAR(2, "Subway Noodle Bar", 2, 3, 7),
    NEON_PENTHOUSE(3, "Neon Penthouse", 2, 4, 8);

    val boothCount: Int get() = rows * cols

    fun nextTier(): VenueTier? = when (this) {
        ALLEYWAY_CART -> SUBWAY_NOODLE_BAR
        SUBWAY_NOODLE_BAR -> NEON_PENTHOUSE
        NEON_PENTHOUSE -> null
    }
}

enum class UpgradeId(
    val title: String,
    val cost: Int,
    val category: String,
    val summary: String
) {
    THIRD_WOK_SLOT(
        title = "3rd Wok Slot",
        cost = 55,
        category = "Kitchen",
        summary = "Unlocks 3-card Masterwork Dish combos (+1 Gossip & $45)."
    ),
    HOLDING_TRAY(
        title = "Prep Holding Tray",
        cost = 45,
        category = "Kitchen",
        summary = "Buffer 1 cooked bowl between turns."
    ),
    STEEL_TABLES(
        title = "Reinforced Steel Tables",
        cost = 60,
        category = "Furniture",
        summary = "Tables survive 2 Brawls before breaking (+1 Max Durability)."
    ),
    SOUNDPROOF_BOOTHS(
        title = "Soundproof Booths",
        cost = 75,
        category = "Furniture",
        summary = "Blocks adjacency Tension bleed & Brawl splash."
    ),
    NEON_CURB_SIGN(
        title = "Neon Curb Sign",
        cost = 65,
        category = "Furniture",
        summary = "+15% patron tips & higher Broker spawn chance."
    )
}

enum class GameMode {
    CAMPAIGN,
    DAILY_RUSH
}

enum class GamePhase {
    NIGHT_SHIFT,
    SHIFT_SUMMARY,
    AFTER_HOURS
}

enum class ActionStepKind(val badge: String) {
    SERVE_AND_DEPART("STEP 1 · SERVE & DEPART"),
    GENERATE_GOSSIP("STEP 2 · SYNDICATE GOSSIP"),
    TENSION_TICK("STEP 3 · TENSION TICK"),
    BRAWL_CHECK("STEP 4 · BRAWL CHECK"),
    CLOCK_AND_SPAWN("STEP 5 · CLOCK & ARRIVALS")
}

enum class HapticCue {
    LIGHT_TICK,
    CRISP_THUD,
    DOUBLE_PULSE_RUMBLE,
    HEAVY_BUZZ
}

@JsonClass(generateAdapter = true)
data class CardInstance(
    val instanceId: Int,
    val templateId: String,
    val name: String,
    val flavor: Flavor,
    val tier: Int = 1,
    val bonusCash: Int = 0,
    val description: String = "",
    val isStarter: Boolean = true,
    val isTemporary: Boolean = false
)

@JsonClass(generateAdapter = true)
data class Patron(
    val id: Int,
    val faction: Faction,
    val modifier: PatronModifier = PatronModifier.NONE,
    val tension: Int = 0,
    val maxTension: Int = faction.maxTension,
    val turnsInBooth: Int = 0,
    val servedThisTurn: Boolean = false,
    val servedCalmly: Boolean = false,
    val orderFulfilled: Boolean = false,
    val pendingCashPayout: Int = 0,
    val pendingBonusGossip: Int = 0,
    val isBossLieutenant: Boolean = false,
    val bossBowlsServed: Int = 0,
    val bossTurnsRemaining: Int = 0,
    val codename: String = ""
)

@JsonClass(generateAdapter = true)
data class Booth(
    val index: Int,
    val row: Int,
    val col: Int,
    val occupant: Patron? = null,
    val durability: Int = 1,
    val maxDurability: Int = 1,
    val isDuctTaped: Boolean = false,
    val isUnlocked: Boolean = true,
    val truceTurnsRemaining: Int = 0,
    val lastEventTag: String? = null
)

@JsonClass(generateAdapter = true)
data class CookedBowl(
    val cards: List<CardInstance>,
    val isPlainNoodles: Boolean = false,
    val tierName: String,
    val baseCash: Int,
    val tensionReduction: Int,
    val bonusGossip: Int = 0
)

@JsonClass(generateAdapter = true)
data class GossipCard(
    val id: Int,
    val faction: Faction,
    val label: String,
    val valueCash: Int
)

@JsonClass(generateAdapter = true)
data class DistrictContract(
    val id: String,
    val districtName: String,
    val targetFaction: Faction,
    val buyerFaction: Faction,
    val payoutCash: Int,
    val flavorNote: String
)

@JsonClass(generateAdapter = true)
data class ShiftSummary(
    val dayNumber: Int,
    val venueTier: VenueTier,
    val mode: GameMode,
    val cashEarned: Int,
    val gossipGenerated: Int,
    val brawls: Int,
    val endedByBrawl: Boolean,
    val bossCleared: Boolean,
    val unlockedNextVenue: VenueTier?,
    val dailyScore: Int,
    val durationSeconds: Long,
    val plainNoodlesUsed: Int,
    val turnsTaken: Int,
    val cleanupPenalty: Int,
    val queuePenaltyPercent: Int
)

@JsonClass(generateAdapter = true)
data class GameSnapshot(
    val mode: GameMode,
    val dailyDateSeed: String? = null,
    val rngSeed: Long,
    val rngCallCount: Long = 0L,
    val dayNumber: Int = 1,
    val venueTier: VenueTier = VenueTier.ALLEYWAY_CART,
    val phase: GamePhase = GamePhase.NIGHT_SHIFT,
    val turnIndex: Int = 1,
    val maxTurns: Int = 6,
    val isBossShift: Boolean = false,
    val isTutorialDay1: Boolean = false,
    val shiftStartEpochMs: Long = 0L,
    val cash: Int = 25,
    val shiftCashEarned: Int = 0,
    val shiftGossipGenerated: Int = 0,
    val shiftBrawls: Int = 0,
    val queueOverflowCount: Int = 0,
    val factionHeat: Map<Faction, Int> = emptyMap(),
    val marketDiscountFactions: Set<Faction> = emptySet(),
    val gossipInventory: List<GossipCard> = emptyList(),
    val ownedUpgrades: Set<UpgradeId> = emptySet(),
    val masterDeck: List<CardInstance> = emptyList(),
    val drawPile: List<CardInstance> = emptyList(),
    val hand: List<CardInstance> = emptyList(),
    val discardPile: List<CardInstance> = emptyList(),
    val wokCards: List<CardInstance> = emptyList(),
    val holdingTrayBowl: CookedBowl? = null,
    val doorQueue: List<Patron> = emptyList(),
    val booths: List<Booth> = emptyList(),
    val nextEntityId: Int = 100,
    val plainNoodlesUsedCount: Int = 0,
    val turnsTakenInShift: Int = 0,
    val seatedCountThisTurn: Int = 0,
    val servedThisTurnCount: Int = 0,
    val bossInspectionCleared: Boolean = false,
    val districtContracts: List<DistrictContract> = emptyList(),
    val shopOfferTemplateIds: List<String> = emptyList(),
    val lastShiftSummary: ShiftSummary? = null,
    val lastBannerMessage: String? = null
) {
    val maxWokSlots: Int
        get() = if (ownedUpgrades.contains(UpgradeId.THIRD_WOK_SLOT)) 3 else 2

    val hasHoldingTray: Boolean
        get() = ownedUpgrades.contains(UpgradeId.HOLDING_TRAY)

    val tipMultiplierPercent: Int
        get() {
            val signBonus = if (ownedUpgrades.contains(UpgradeId.NEON_CURB_SIGN)) 15 else 0
            val overflowPenalty = queueOverflowCount * 10
            return (100 + signBonus - overflowPenalty).coerceAtLeast(50)
        }
}

data class PlacementPreview(
    val boothIndex: Int,
    val rivalNeighborIndices: List<Int>,
    val gossipNeighborIndices: List<Int>
)

data class ActionResolutionEvent(
    val step: ActionStepKind,
    val headline: String,
    val detail: String,
    val affectedBoothIndices: List<Int> = emptyList(),
    val hapticCue: HapticCue? = null,
    val isBrawl: Boolean = false
)

data class StepResult(
    val snapshot: GameSnapshot,
    val event: ActionResolutionEvent
)
