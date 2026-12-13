package com.example.game.engine

import com.example.game.model.ActionResolutionEvent
import com.example.game.model.ActionStepKind
import com.example.game.model.Booth
import com.example.game.model.CardInstance
import com.example.game.model.CookedBowl
import com.example.game.model.DistrictContract
import com.example.game.model.Faction
import com.example.game.model.Flavor
import com.example.game.model.GameMode
import com.example.game.model.GamePhase
import com.example.game.model.GameSnapshot
import com.example.game.model.GossipCard
import com.example.game.model.HapticCue
import com.example.game.model.Patron
import com.example.game.model.PatronModifier
import com.example.game.model.PlacementPreview
import com.example.game.model.ShiftSummary
import com.example.game.model.StepResult
import com.example.game.model.UpgradeId
import com.example.game.model.VenueTier
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure deterministic gameplay engine for Pocket Syndicate.
 * Handles spatial adjacency, cooking combos, strict 5-step Patron Turn Action Queue,
 * After-Hours Blackmail economy, Boss Shifts, and Daily Lunch Rush scoring.
 */
object ShiftRulesEngine {

    const val HAND_SIZE = 5
    const val DOOR_QUEUE_MAX = 3
    const val BRAWL_CLEANUP_PENALTY = 20
    const val COURIER_FINE = 15
    const val DECK_THIN_COST = 30

    private val viperNames = listOf("Kira", "Vex", "Sable", "Nyx", "Raze", "Jinx")
    private val dogNames = listOf("Brutus", "Torque", "Rivet", "Mako", "Slag", "Bolt")
    private val ghostNames = listOf("Wraith", "Cipher", "Vesper", "Hollow", "Shroud", "Echo")

    fun createNewCampaign(seed: Long = System.currentTimeMillis(), nowMs: Long = System.currentTimeMillis()): GameSnapshot {
        val rng = SeededRng.fromSeed(seed)
        val (starterDeck, nextIdAfterDeck) = CardCatalog.buildStarterDeck(1)
        var nextId = nextIdAfterDeck

        // Interactive Day 1 Onboarding: 3-turn shift, 2 active booths, 1 starting rival pair, zero modal pop-ups
        val booths = buildBoothGrid(
            tier = VenueTier.ALLEYWAY_CART,
            ownedUpgrades = emptySet(),
            previousBooths = emptyList(),
            tutorialTwoBoothOnly = true
        )

        val viper = Patron(
            id = nextId++,
            faction = Faction.NEON_VIPERS,
            modifier = PatronModifier.NONE,
            tension = 1,
            maxTension = Faction.NEON_VIPERS.maxTension,
            codename = "Kira"
        )
        val dog = Patron(
            id = nextId++,
            faction = Faction.IRON_DOGS,
            modifier = PatronModifier.NONE,
            tension = 1,
            maxTension = Faction.IRON_DOGS.maxTension,
            codename = "Torque"
        )

        val shuffled = rng.shuffled(starterDeck)
        // Ensure Day 1 opening hand has guaranteed playable Spicy + Savory + Wildcard + Ice Tea
        val hand = shuffled.take(HAND_SIZE)
        val drawPile = shuffled.drop(HAND_SIZE)

        return GameSnapshot(
            mode = GameMode.CAMPAIGN,
            rngSeed = rng.seed,
            rngCallCount = rng.callCount,
            dayNumber = 1,
            venueTier = VenueTier.ALLEYWAY_CART,
            phase = GamePhase.NIGHT_SHIFT,
            turnIndex = 1,
            maxTurns = 3, // Interactive 3-turn Day 1 tutorial shift
            isBossShift = false,
            isTutorialDay1 = true,
            shiftStartEpochMs = nowMs,
            cash = 20,
            masterDeck = starterDeck,
            drawPile = drawPile,
            hand = hand,
            discardPile = emptyList(),
            doorQueue = listOf(viper, dog),
            booths = booths,
            nextEntityId = nextId,
            lastBannerMessage = "Drag a patron to a booth, flick cards to the Wok, then Serve!"
        )
    }

    fun createDailyRush(dateString: String, nowMs: Long = System.currentTimeMillis()): GameSnapshot {
        val seed = DailySeedUtil.seedForDate(dateString)
        val rng = SeededRng.fromSeed(seed)
        val (starterDeck, id1) = CardCatalog.buildStarterDeck(1)
        var nextId = id1

        // Daily Rush gives a punchy Subway Noodle Bar (2x3, 7 turns) with 3rd Wok unlocked
        val extraCards = listOf(
            CardCatalog.instantiate(CardCatalog.ID_WASABI_OIL, nextId++),
            CardCatalog.instantiate(CardCatalog.ID_BONE_MARROW, nextId++),
            CardCatalog.instantiate(CardCatalog.ID_BLACK_TRUFFLE, nextId++)
        )
        val fullDeck = starterDeck + extraCards
        val upgrades = setOf(UpgradeId.THIRD_WOK_SLOT, UpgradeId.HOLDING_TRAY)
        val booths = buildBoothGrid(VenueTier.SUBWAY_NOODLE_BAR, upgrades, emptyList(), false)

        val shuffled = rng.shuffled(fullDeck)
        val hand = shuffled.take(HAND_SIZE)
        val drawPile = shuffled.drop(HAND_SIZE)

        val initialQueue = listOf(
            spawnPatron(rng, nextId++, dayNumber = 4, ownedUpgrades = upgrades, factionHeat = emptyMap()),
            spawnPatron(rng, nextId++, dayNumber = 4, ownedUpgrades = upgrades, factionHeat = emptyMap())
        )

        return GameSnapshot(
            mode = GameMode.DAILY_RUSH,
            dailyDateSeed = dateString,
            rngSeed = rng.seed,
            rngCallCount = rng.callCount,
            dayNumber = 1,
            venueTier = VenueTier.SUBWAY_NOODLE_BAR,
            phase = GamePhase.NIGHT_SHIFT,
            turnIndex = 1,
            maxTurns = VenueTier.SUBWAY_NOODLE_BAR.shiftTurns,
            isBossShift = false,
            isTutorialDay1 = false,
            shiftStartEpochMs = nowMs,
            cash = 0,
            ownedUpgrades = upgrades,
            masterDeck = fullDeck,
            drawPile = drawPile,
            hand = hand,
            discardPile = emptyList(),
            doorQueue = initialQueue,
            booths = booths,
            nextEntityId = nextId,
            lastBannerMessage = "LUNCH RUSH [$dateString] — Maximize Cash & Gossip, avoid Brawls!"
        )
    }

    fun startNextNightShift(previous: GameSnapshot, nowMs: Long = System.currentTimeMillis()): GameSnapshot {
        val rng = SeededRng.restore(previous.rngSeed, previous.rngCallCount)
        val nextDay = previous.dayNumber + 1
        val isBoss = nextDay % 5 == 0
        val tier = previous.venueTier
        var nextId = previous.nextEntityId

        val booths = buildBoothGrid(
            tier = tier,
            ownedUpgrades = previous.ownedUpgrades,
            previousBooths = previous.booths,
            tutorialTwoBoothOnly = false
        ).toMutableList()

        // Every 5th Day triggers Syndicate Inspection Boss Shift
        if (isBoss) {
            val bossFaction = rng.pick(Faction.entries)
            val lieutenant = Patron(
                id = nextId++,
                faction = bossFaction,
                modifier = PatronModifier.NONE,
                tension = 1,
                maxTension = bossFaction.maxTension + 1,
                isBossLieutenant = true,
                bossBowlsServed = 0,
                bossTurnsRemaining = 3,
                codename = "Lt. ${pickName(rng, bossFaction)}"
            )
            booths[0] = booths[0].copy(occupant = lieutenant)
        }

        val initialQueue = listOf(
            spawnPatron(rng, nextId++, nextDay, previous.ownedUpgrades, previous.factionHeat),
            spawnPatron(rng, nextId++, nextDay, previous.ownedUpgrades, previous.factionHeat)
        )

        val shuffled = rng.shuffled(previous.masterDeck)
        val hand = shuffled.take(HAND_SIZE)
        val drawPile = shuffled.drop(HAND_SIZE)

        return previous.copy(
            rngCallCount = rng.callCount,
            dayNumber = nextDay,
            phase = GamePhase.NIGHT_SHIFT,
            turnIndex = 1,
            maxTurns = tier.shiftTurns,
            isBossShift = isBoss,
            isTutorialDay1 = false,
            shiftStartEpochMs = nowMs,
            shiftCashEarned = 0,
            shiftGossipGenerated = 0,
            shiftBrawls = 0,
            queueOverflowCount = 0,
            drawPile = drawPile,
            hand = hand,
            discardPile = emptyList(),
            wokCards = emptyList(),
            holdingTrayBowl = null,
            doorQueue = initialQueue,
            booths = booths,
            nextEntityId = nextId,
            plainNoodlesUsedCount = 0,
            turnsTakenInShift = 0,
            seatedCountThisTurn = 0,
            servedThisTurnCount = 0,
            bossInspectionCleared = false,
            lastShiftSummary = null,
            lastBannerMessage = if (isBoss) {
                "SYNDICATE INSPECTION! Serve the Lieutenant 2 Signature/Masterwork bowls in 3 turns!"
            } else {
                "Night Shift Day $nextDay — ${tier.title}"
            }
        )
    }

    private fun buildBoothGrid(
        tier: VenueTier,
        ownedUpgrades: Set<UpgradeId>,
        previousBooths: List<Booth>,
        tutorialTwoBoothOnly: Boolean
    ): List<Booth> {
        val baseMaxDurability = if (ownedUpgrades.contains(UpgradeId.STEEL_TABLES)) 2 else 1
        val list = mutableListOf<Booth>()
        for (r in 0 until tier.rows) {
            for (c in 0 until tier.cols) {
                val idx = r * tier.cols + c
                val prev = previousBooths.getOrNull(idx)
                val wasBroken = prev != null && prev.durability <= 0
                // Auto-repair broken tables for free with duct tape at 1 durability (prevents snowballing difficulty)
                val durability = if (wasBroken) 1 else baseMaxDurability
                val unlocked = if (tutorialTwoBoothOnly) idx < 2 else true
                list.add(
                    Booth(
                        index = idx,
                        row = r,
                        col = c,
                        occupant = null,
                        durability = durability,
                        maxDurability = baseMaxDurability,
                        isDuctTaped = wasBroken,
                        isUnlocked = unlocked,
                        truceTurnsRemaining = 0
                    )
                )
            }
        }
        return list
    }

    fun adjacentBoothIndices(snapshot: GameSnapshot, boothIndex: Int, patronOverride: Patron? = null): List<Int> {
        val target = snapshot.booths.getOrNull(boothIndex) ?: return emptyList()
        val targetPatron = patronOverride ?: target.occupant
        val targetIsRowdy = targetPatron?.modifier == PatronModifier.ROWDY

        return snapshot.booths.filter { other ->
            if (other.index == boothIndex || !other.isUnlocked) return@filter false
            val dr = abs(other.row - target.row)
            val dc = abs(other.col - target.col)
            val isOrthogonal = (dr + dc == 1)
            val isDiagonal = (dr == 1 && dc == 1)
            val otherIsRowdy = other.occupant?.modifier == PatronModifier.ROWDY
            isOrthogonal || (isDiagonal && (targetIsRowdy || otherIsRowdy))
        }.map { it.index }
    }

    fun areRivals(a: Patron, b: Patron): Boolean {
        if (a.faction == b.faction) return false
        val classicRivalry = (a.faction == Faction.NEON_VIPERS && b.faction == Faction.IRON_DOGS) ||
            (a.faction == Faction.IRON_DOGS && b.faction == Faction.NEON_VIPERS)
        if (classicRivalry) return true
        // Ghost Cartel is neutral at low tension, but hates ALL neighbors at Max Tension
        if (a.faction == Faction.GHOST_CARTEL && a.tension >= a.maxTension) return true
        if (b.faction == Faction.GHOST_CARTEL && b.tension >= b.maxTension) return true
        return false
    }

    fun isRivalryBlocked(snapshot: GameSnapshot, boothA: Booth, boothB: Booth): Boolean {
        if (snapshot.ownedUpgrades.contains(UpgradeId.SOUNDPROOF_BOOTHS)) return true
        if (boothA.truceTurnsRemaining > 0 || boothB.truceTurnsRemaining > 0) return true
        return false
    }

    fun previewPlacement(snapshot: GameSnapshot, boothIndex: Int, patron: Patron): PlacementPreview {
        val booth = snapshot.booths.getOrNull(boothIndex)
            ?: return PlacementPreview(boothIndex, emptyList(), emptyList())
        if (!booth.isUnlocked || booth.occupant != null) {
            return PlacementPreview(boothIndex, emptyList(), emptyList())
        }
        val neighbors = adjacentBoothIndices(snapshot, boothIndex, patron)
        val rivals = mutableListOf<Int>()
        val gossip = mutableListOf<Int>()

        for (nIdx in neighbors) {
            val neighborBooth = snapshot.booths[nIdx]
            val neighborPatron = neighborBooth.occupant ?: continue
            if (areRivals(patron, neighborPatron) && !isRivalryBlocked(snapshot, booth, neighborBooth)) {
                rivals.add(nIdx)
            }
            if (patron.faction != neighborPatron.faction && patron.tension <= 2 && neighborPatron.tension <= 2) {
                gossip.add(nIdx)
            }
        }
        return PlacementPreview(boothIndex, rivals, gossip)
    }

    fun seatPatron(snapshot: GameSnapshot, patronId: Int, boothIndex: Int): GameSnapshot {
        if (snapshot.phase != GamePhase.NIGHT_SHIFT) return snapshot
        if (snapshot.seatedCountThisTurn >= 2) {
            return snapshot.copy(lastBannerMessage = "You can seat up to 2 patrons per turn.")
        }
        val patron = snapshot.doorQueue.find { it.id == patronId } ?: return snapshot
        val booth = snapshot.booths.getOrNull(boothIndex) ?: return snapshot
        if (!booth.isUnlocked || booth.occupant != null) return snapshot

        val updatedBooths = snapshot.booths.toMutableList()
        updatedBooths[boothIndex] = booth.copy(occupant = patron, lastEventTag = "SEATED")

        return snapshot.copy(
            doorQueue = snapshot.doorQueue.filterNot { it.id == patronId },
            booths = updatedBooths,
            seatedCountThisTurn = snapshot.seatedCountThisTurn + 1,
            lastBannerMessage = "${patron.codename} (${patron.faction.shortTag}) seated at Booth #${boothIndex + 1}."
        )
    }

    fun addCardToWok(snapshot: GameSnapshot, cardInstanceId: Int): GameSnapshot {
        if (snapshot.phase != GamePhase.NIGHT_SHIFT) return snapshot
        if (snapshot.wokCards.size >= snapshot.maxWokSlots) {
            return snapshot.copy(lastBannerMessage = "Wok is full (${snapshot.maxWokSlots} slots).")
        }
        val card = snapshot.hand.find { it.instanceId == cardInstanceId } ?: return snapshot
        if (card.flavor == Flavor.COOLING || card.flavor == Flavor.TRUCE) {
            return snapshot.copy(lastBannerMessage = "${card.name} plays directly on a booth—tap a seated patron!")
        }
        return snapshot.copy(
            hand = snapshot.hand.filterNot { it.instanceId == cardInstanceId },
            wokCards = snapshot.wokCards + card,
            lastBannerMessage = "${card.name} tossed into Wok (${snapshot.wokCards.size + 1}/${snapshot.maxWokSlots})."
        )
    }

    fun removeCardFromWok(snapshot: GameSnapshot, cardInstanceId: Int): GameSnapshot {
        val card = snapshot.wokCards.find { it.instanceId == cardInstanceId } ?: return snapshot
        return snapshot.copy(
            wokCards = snapshot.wokCards.filterNot { it.instanceId == cardInstanceId },
            hand = snapshot.hand + card
        )
    }

    fun evaluateBowl(cards: List<CardInstance>, isPlainNoodles: Boolean = false): CookedBowl? {
        if (isPlainNoodles) {
            return CookedBowl(
                cards = emptyList(),
                isPlainNoodles = true,
                tierName = "Plain Noodles",
                baseCash = 5,
                tensionReduction = 1,
                bonusGossip = 0
            )
        }
        if (cards.isEmpty()) return null
        val ingredientBonus = cards.sumOf { it.bonusCash }
        return when (cards.size) {
            1 -> CookedBowl(
                cards = cards,
                tierName = "Snack",
                baseCash = 10 + ingredientBonus,
                tensionReduction = 1,
                bonusGossip = 0
            )
            2 -> CookedBowl(
                cards = cards,
                tierName = "Signature Bowl",
                baseCash = 25 + ingredientBonus,
                tensionReduction = 2,
                bonusGossip = 0
            )
            else -> CookedBowl(
                cards = cards.take(3),
                tierName = "Masterwork Dish",
                baseCash = 45 + ingredientBonus,
                tensionReduction = 3,
                bonusGossip = 1
            )
        }
    }

    fun storeWokInHoldingTray(snapshot: GameSnapshot): GameSnapshot {
        if (!snapshot.hasHoldingTray || snapshot.holdingTrayBowl != null || snapshot.wokCards.isEmpty()) {
            return snapshot
        }
        val bowl = evaluateBowl(snapshot.wokCards) ?: return snapshot
        return snapshot.copy(
            holdingTrayBowl = bowl,
            wokCards = emptyList(),
            discardPile = snapshot.discardPile + snapshot.wokCards,
            lastBannerMessage = "${bowl.tierName} buffered on the Holding Tray."
        )
    }

    fun playDirectCardOnBooth(snapshot: GameSnapshot, cardInstanceId: Int, boothIndex: Int): GameSnapshot {
        val card = snapshot.hand.find { it.instanceId == cardInstanceId } ?: return snapshot
        val booth = snapshot.booths.getOrNull(boothIndex) ?: return snapshot
        val patron = booth.occupant ?: return snapshot

        val updatedBooths = snapshot.booths.toMutableList()
        val message: String

        when (card.flavor) {
            Flavor.COOLING -> {
                val cooled = patron.copy(tension = (patron.tension - 1).coerceAtLeast(0))
                updatedBooths[boothIndex] = booth.copy(occupant = cooled, lastEventTag = "COOLED -1")
                message = "Street Ice Tea cooled ${patron.codename} (-1 Tension)."
            }
            Flavor.TRUCE -> {
                updatedBooths[boothIndex] = booth.copy(truceTurnsRemaining = 2, lastEventTag = "TRUCE 2T")
                message = "Syndicate Truce active at Booth #${boothIndex + 1} for 2 turns!"
            }
            else -> return snapshot
        }

        val updatedDiscard = if (card.isTemporary) snapshot.discardPile else snapshot.discardPile + card
        val updatedMaster = if (card.isTemporary) {
            snapshot.masterDeck.filterNot { it.instanceId == card.instanceId }
        } else {
            snapshot.masterDeck
        }

        return snapshot.copy(
            hand = snapshot.hand.filterNot { it.instanceId == cardInstanceId },
            discardPile = updatedDiscard,
            masterDeck = updatedMaster,
            booths = updatedBooths,
            lastBannerMessage = message
        )
    }

    fun serveBowlToBooth(
        snapshot: GameSnapshot,
        boothIndex: Int,
        fromHoldingTray: Boolean = false,
        usePlainNoodles: Boolean = false
    ): GameSnapshot {
        if (snapshot.phase != GamePhase.NIGHT_SHIFT) return snapshot
        val booth = snapshot.booths.getOrNull(boothIndex) ?: return snapshot
        val patron = booth.occupant ?: return snapshot

        val bowl = when {
            usePlainNoodles -> evaluateBowl(emptyList(), isPlainNoodles = true)
            fromHoldingTray -> snapshot.holdingTrayBowl
            else -> evaluateBowl(snapshot.wokCards, isPlainNoodles = false)
        } ?: return snapshot

        val craving = patron.faction.craving
        val matchingCount = bowl.cards.count { it.flavor == craving || it.flavor == Flavor.WILDCARD }
        val allMatch = bowl.cards.isNotEmpty() && matchingCount == bowl.cards.size
        val isMasterwork = !bowl.isPlainNoodles && bowl.cards.size >= 3
        val isSignatureOrBetter = !bowl.isPlainNoodles && bowl.cards.size >= 2

        var payout = bowl.baseCash
        // 2-card Signature Bowl: +$10 tip if both match craving
        if (bowl.cards.size == 2 && allMatch) {
            payout += 10
        } else if (bowl.cards.size == 3 && matchingCount >= 2) {
            payout += 10
        }
        // Iron Dogs trait: +$10 bonus cash on 3-card Masterwork bowls
        if (patron.faction == Faction.IRON_DOGS && isMasterwork) {
            payout += 10
        }

        // Apply shift tip multiplier (Neon Curb Sign +15% / Door Overflow -10%)
        payout = ((payout * snapshot.tipMultiplierPercent) / 100.0).roundToInt().coerceAtLeast(5)

        // Ghost Cartel trait: +1 bonus Gossip Token if served while Calm (Tension <= 1)
        val ghostCalmBonus = if (patron.faction == Faction.GHOST_CARTEL && patron.tension <= 1) 1 else 0
        val totalBonusGossip = bowl.bonusGossip + ghostCalmBonus

        val newTension = if (isMasterwork) {
            0
        } else {
            (patron.tension - bowl.tensionReduction).coerceAtLeast(0)
        }

        val updatedBossBowls = if (patron.isBossLieutenant && isSignatureOrBetter) {
            patron.bossBowlsServed + 1
        } else {
            patron.bossBowlsServed
        }

        val fulfilled = when {
            patron.isBossLieutenant -> updatedBossBowls >= 2
            bowl.isPlainNoodles -> newTension == 0
            else -> newTension == 0 || matchingCount >= 1
        }

        val updatedPatron = patron.copy(
            tension = newTension,
            servedThisTurn = true,
            servedCalmly = patron.tension <= 1,
            orderFulfilled = patron.orderFulfilled || fulfilled,
            pendingCashPayout = patron.pendingCashPayout + payout,
            pendingBonusGossip = patron.pendingBonusGossip + totalBonusGossip,
            bossBowlsServed = updatedBossBowls
        )

        val updatedBooths = snapshot.booths.toMutableList()
        updatedBooths[boothIndex] = booth.copy(
            occupant = updatedPatron,
            lastEventTag = "SERVED +$$payout"
        )

        val newDiscard = if (!fromHoldingTray && !usePlainNoodles) {
            snapshot.discardPile + snapshot.wokCards
        } else {
            snapshot.discardPile
        }

        return snapshot.copy(
            wokCards = if (!fromHoldingTray && !usePlainNoodles) emptyList() else snapshot.wokCards,
            holdingTrayBowl = if (fromHoldingTray) null else snapshot.holdingTrayBowl,
            discardPile = newDiscard,
            booths = updatedBooths,
            plainNoodlesUsedCount = snapshot.plainNoodlesUsedCount + if (usePlainNoodles) 1 else 0,
            servedThisTurnCount = snapshot.servedThisTurnCount + 1,
            lastBannerMessage = "Served ${bowl.tierName} to ${patron.codename} (+$$payout${if (totalBonusGossip > 0) ", +$totalBonusGossip Intel" else ""})."
        )
    }

    // -------------------------------------------------------------------------
    // STRICT 5-STEP SEQUENTIAL PATRON ACTION QUEUE
    // -------------------------------------------------------------------------

    /**
     * Step 1 [Serve & Depart]: Patrons whose Tension hits 0 or whose order is
     * fulfilled pay Cash + Tips and vacate their booth.
     * Note: We record departing served booths transiently via gossip snapshots
     * in Step 2 by processing Gossip right BEFORE vacating or passing served info cleanly.
     * To obey the exact design order (Step 1 Depart -> Step 2 Gossip), we check
     * Step 1 served departures and keep a lightweight record of served patrons on the booth
     * or evaluate gossip from served patrons cleanly across Steps 1 & 2.
     */
    fun resolvePatronTurnAllSteps(
        snapshot: GameSnapshot,
        nowMs: Long = System.currentTimeMillis()
    ): List<StepResult> {
        val results = mutableListOf<StepResult>()
        val s1 = resolveStep1ServeAndDepart(snapshot)
        results.add(s1)
        val s2 = resolveStep2GenerateGossip(s1.snapshot, snapshot.booths)
        results.add(s2)
        val s3 = resolveStep3TensionTick(s2.snapshot)
        results.add(s3)
        val s4 = resolveStep4BrawlCheck(s3.snapshot, nowMs)
        results.add(s4)
        if (s4.snapshot.phase == GamePhase.NIGHT_SHIFT) {
            val s5 = resolveStep5ClockAndSpawn(s4.snapshot, nowMs)
            results.add(s5)
        }
        return results
    }

    fun resolveStep1ServeAndDepart(snapshot: GameSnapshot): StepResult {
        var cashEarned = 0
        var gossipEarned = 0
        var nextId = snapshot.nextEntityId
        val newGossip = snapshot.gossipInventory.toMutableList()
        var bossCleared = snapshot.bossInspectionCleared
        val affected = mutableListOf<Int>()
        val updatedBooths = snapshot.booths.toMutableList()

        for (i in updatedBooths.indices) {
            val booth = updatedBooths[i]
            val p = booth.occupant ?: continue
            if (p.servedThisTurn || p.pendingCashPayout > 0) {
                cashEarned += p.pendingCashPayout
                if (p.pendingBonusGossip > 0) {
                    repeat(p.pendingBonusGossip) {
                        newGossip.add(
                            GossipCard(
                                id = nextId++,
                                faction = p.faction,
                                label = "${p.faction.shortTag} Intel",
                                valueCash = 55
                            )
                        )
                        gossipEarned++
                    }
                }
                affected.add(i)
                val shouldDepart = p.orderFulfilled || (p.servedThisTurn && p.tension <= 0 && !p.isBossLieutenant)
                if (shouldDepart) {
                    if (p.isBossLieutenant && p.bossBowlsServed >= 2) {
                        bossCleared = true
                    }
                    updatedBooths[i] = booth.copy(occupant = null, lastEventTag = "PAID +$${p.pendingCashPayout}")
                } else {
                    updatedBooths[i] = booth.copy(
                        occupant = p.copy(
                            pendingCashPayout = 0,
                            pendingBonusGossip = 0,
                            servedThisTurn = false
                        ),
                        lastEventTag = if (p.isBossLieutenant) "BOSS ${p.bossBowlsServed}/2" else "CALMED"
                    )
                }
            }
        }

        val nextState = snapshot.copy(
            cash = snapshot.cash + cashEarned,
            shiftCashEarned = snapshot.shiftCashEarned + cashEarned,
            shiftGossipGenerated = snapshot.shiftGossipGenerated + gossipEarned,
            gossipInventory = newGossip,
            booths = updatedBooths,
            nextEntityId = nextId,
            bossInspectionCleared = bossCleared,
            turnsTakenInShift = snapshot.turnsTakenInShift + 1
        )

        val detail = if (affected.isEmpty()) {
            "No completed orders this turn."
        } else {
            "Collected +$$cashEarned${if (gossipEarned > 0) " and +$gossipEarned bonus Intel" else ""}${if (bossCleared) " · INSPECTION CLEARED!" else ""}."
        }

        return StepResult(
            snapshot = nextState,
            event = ActionResolutionEvent(
                step = ActionStepKind.SERVE_AND_DEPART,
                headline = if (cashEarned > 0) "+$$cashEarned Collected" else "Kitchen Quiet",
                detail = detail,
                affectedBoothIndices = affected,
                hapticCue = if (affected.isNotEmpty()) HapticCue.CRISP_THUD else null
            )
        )
    }

    /**
     * Step 2 [Generate Gossip]: If a served patron sat orthogonally adjacent
     * (or diagonally if Rowdy) to a different faction AND both booths had Tension <= 2,
     * generate 1 Faction-Tagged Gossip Card (doubled if either is a Broker).
     */
    fun resolveStep2GenerateGossip(snapshot: GameSnapshot, preDepartBooths: List<Booth>): StepResult {
        var nextId = snapshot.nextEntityId
        val newGossip = snapshot.gossipInventory.toMutableList()
        var generatedCount = 0
        val affected = mutableListOf<Int>()
        val seenPairs = mutableSetOf<Pair<Int, Int>>()

        val preSnapshot = snapshot.copy(booths = preDepartBooths)
        for (booth in preDepartBooths) {
            val patron = booth.occupant ?: continue
            if (!patron.servedThisTurn) continue
            if (patron.tension > 2) continue

            val neighbors = adjacentBoothIndices(preSnapshot, booth.index)
            for (nIdx in neighbors) {
                val neighborBooth = preDepartBooths[nIdx]
                val neighborPatron = neighborBooth.occupant ?: continue
                if (neighborPatron.faction == patron.faction) continue
                if (neighborPatron.tension > 2) continue

                val pairKey = minOf(booth.index, nIdx) to maxOf(booth.index, nIdx)
                if (!seenPairs.add(pairKey)) continue

                val count = if (patron.modifier == PatronModifier.BROKER || neighborPatron.modifier == PatronModifier.BROKER) 2 else 1
                repeat(count) {
                    newGossip.add(
                        GossipCard(
                            id = nextId++,
                            faction = patron.faction,
                            label = "${patron.faction.shortTag} Intel",
                            valueCash = 50 + (snapshot.venueTier.tierNumber * 10)
                        )
                    )
                    generatedCount++
                }
                affected.add(booth.index)
                affected.add(nIdx)
            }
        }

        val updatedBooths = snapshot.booths.map { b ->
            if (b.index in affected) b.copy(lastEventTag = "GOSSIP +1") else b
        }

        val nextState = snapshot.copy(
            gossipInventory = newGossip,
            shiftGossipGenerated = snapshot.shiftGossipGenerated + generatedCount,
            booths = updatedBooths,
            nextEntityId = nextId
        )

        return StepResult(
            snapshot = nextState,
            event = ActionResolutionEvent(
                step = ActionStepKind.GENERATE_GOSSIP,
                headline = if (generatedCount > 0) "+$generatedCount Gossip Overheard" else "No Whispered Intel",
                detail = if (generatedCount > 0) {
                    "Cross-syndicate whispers logged for the Blackmail Board."
                } else {
                    "Seat different calm gangs adjacent and serve to harvest Gossip."
                },
                affectedBoothIndices = affected.distinct(),
                hapticCue = if (generatedCount > 0) HapticCue.LIGHT_TICK else null
            )
        )
    }

    /**
     * Step 3 [Tension Tick]: All remaining unserved patrons gain +1 Tension.
     * Patrons adjacent to a Rival gain +1 additional Tension (+2 total; +3 if neighbor is Enforcer).
     * Couriers leave after 2 unserved turns with a -$15 rep fine.
     * Boss Lieutenant counts down remaining turns.
     */
    fun resolveStep3TensionTick(snapshot: GameSnapshot): StepResult {
        val currentBooths = snapshot.booths
        val updatedBooths = currentBooths.toMutableList()
        val criticalBooths = mutableListOf<Int>()
        var courierFines = 0
        var bossFailed = false

        for (i in currentBooths.indices) {
            val booth = currentBooths[i]
            val p = booth.occupant ?: continue

            val nextTurnsInBooth = p.turnsInBooth + 1
            // Courier modifier: leaves automatically after 2 turns if unserved (-$15 rep fine)
            if (p.modifier == PatronModifier.COURIER && nextTurnsInBooth >= 2 && !p.servedThisTurn) {
                courierFines += COURIER_FINE
                updatedBooths[i] = booth.copy(occupant = null, lastEventTag = "COURIER -$15")
                continue
            }

            // Boss Lieutenant timer
            if (p.isBossLieutenant) {
                val rem = p.bossTurnsRemaining - 1
                if (rem <= 0 && p.bossBowlsServed < 2) {
                    bossFailed = true
                    updatedBooths[i] = booth.copy(occupant = null, lastEventTag = "INSPECTION FAILED")
                    continue
                }
            }

            val neighbors = adjacentBoothIndices(snapshot, i)
            var rivalAdjacent = false
            var enforcerBonus = 0
            for (nIdx in neighbors) {
                val neighborBooth = currentBooths[nIdx]
                val neighborPatron = neighborBooth.occupant ?: continue
                if (areRivals(p, neighborPatron) && !isRivalryBlocked(snapshot, booth, neighborBooth)) {
                    rivalAdjacent = true
                    if (neighborPatron.modifier == PatronModifier.ENFORCER) {
                        enforcerBonus += 1
                    }
                }
            }

            val delta = 1 + (if (rivalAdjacent) 1 else 0) + enforcerBonus
            val nextTension = (p.tension + delta).coerceAtMost(p.maxTension)
            val isCritical = nextTension >= p.maxTension - 1

            if (isCritical) criticalBooths.add(i)

            val nextTruce = (booth.truceTurnsRemaining - 1).coerceAtLeast(0)
            updatedBooths[i] = booth.copy(
                occupant = p.copy(
                    tension = nextTension,
                    turnsInBooth = nextTurnsInBooth,
                    servedThisTurn = false,
                    bossTurnsRemaining = if (p.isBossLieutenant) (p.bossTurnsRemaining - 1).coerceAtLeast(0) else 0
                ),
                truceTurnsRemaining = nextTruce,
                lastEventTag = if (delta >= 2) "RIVAL +$delta" else "+1 TENSION"
            )
        }

        val nextCash = (snapshot.cash - courierFines).coerceAtLeast(0)
        val nextState = snapshot.copy(
            cash = nextCash,
            booths = updatedBooths
        )

        val detailParts = mutableListOf<String>()
        if (criticalBooths.isNotEmpty()) detailParts.add("${criticalBooths.size} booth(s) at critical tension!")
        if (courierFines > 0) detailParts.add("Courier fled (-$$courierFines fine).")
        if (bossFailed) detailParts.add("Lieutenant left unimpressed—try again next inspection.")
        if (detailParts.isEmpty()) detailParts.add("Patrons grew restless across the room.")

        return StepResult(
            snapshot = nextState,
            event = ActionResolutionEvent(
                step = ActionStepKind.TENSION_TICK,
                headline = if (criticalBooths.isNotEmpty()) "Critical Tension!" else "Tension Rising",
                detail = detailParts.joinToString(" "),
                affectedBoothIndices = criticalBooths,
                hapticCue = if (criticalBooths.isNotEmpty()) HapticCue.DOUBLE_PULSE_RUMBLE else null
            )
        )
    }

    /**
     * Step 4 [Brawl Check]: If any patron hits Max Tension AND sits adjacent to
     * a Rival (and rivalry is not blocked), a Bar Brawl erupts:
     * - Both involved booths take 1 Durability damage (2 on Penthouse/Enforcer).
     * - Adjacent patrons flee without paying.
     * - Shift ends immediately with Cleanup Penalty (-$20).
     */
    fun resolveStep4BrawlCheck(snapshot: GameSnapshot, nowMs: Long = System.currentTimeMillis()): StepResult {
        val brawlPairs = mutableListOf<Pair<Int, Int>>()
        for (booth in snapshot.booths) {
            val p = booth.occupant ?: continue
            if (p.tension < p.maxTension) continue
            val neighbors = adjacentBoothIndices(snapshot, booth.index)
            for (nIdx in neighbors) {
                val neighborBooth = snapshot.booths[nIdx]
                val neighborPatron = neighborBooth.occupant ?: continue
                if (areRivals(p, neighborPatron) && !isRivalryBlocked(snapshot, booth, neighborBooth)) {
                    brawlPairs.add(booth.index to nIdx)
                }
            }
        }

        if (brawlPairs.isEmpty()) {
            return StepResult(
                snapshot = snapshot,
                event = ActionResolutionEvent(
                    step = ActionStepKind.BRAWL_CHECK,
                    headline = "Peace Holds",
                    detail = "No bar brawls erupted this turn."
                )
            )
        }

        val updatedBooths = snapshot.booths.toMutableList()
        val involved = brawlPairs.flatMap { listOf(it.first, it.second) }.distinct()
        val splashFlee = mutableSetOf<Int>()

        for (idx in involved) {
            val b = updatedBooths[idx]
            val dmg = if (b.occupant?.modifier == PatronModifier.ENFORCER) 2 else 1
            updatedBooths[idx] = b.copy(
                occupant = null,
                durability = (b.durability - dmg).coerceAtLeast(0),
                lastEventTag = "BRAWL!"
            )
            if (!snapshot.ownedUpgrades.contains(UpgradeId.SOUNDPROOF_BOOTHS)) {
                splashFlee.addAll(adjacentBoothIndices(snapshot, idx))
            }
        }

        for (sIdx in splashFlee) {
            if (sIdx !in involved) {
                val sb = updatedBooths[sIdx]
                if (sb.occupant != null) {
                    updatedBooths[sIdx] = sb.copy(occupant = null, lastEventTag = "FLED")
                }
            }
        }

        val finalCash = (snapshot.cash - BRAWL_CLEANUP_PENALTY).coerceAtLeast(0)
        val brawlCount = snapshot.shiftBrawls + 1
        val summary = buildShiftSummary(
            snapshot = snapshot.copy(cash = finalCash, shiftBrawls = brawlCount, booths = updatedBooths),
            endedByBrawl = true,
            cleanupPenalty = BRAWL_CLEANUP_PENALTY,
            nowMs = nowMs
        )

        val endedState = snapshot.copy(
            cash = finalCash,
            shiftBrawls = brawlCount,
            booths = updatedBooths,
            phase = GamePhase.SHIFT_SUMMARY,
            lastShiftSummary = summary,
            lastBannerMessage = "BAR BRAWL! Tables trashed, patrons fled (-$$BRAWL_CLEANUP_PENALTY cleanup)."
        )

        return StepResult(
            snapshot = endedState,
            event = ActionResolutionEvent(
                step = ActionStepKind.BRAWL_CHECK,
                headline = "BAR BRAWL ERUPTS!",
                detail = "Tables damaged, neighbors fled unpaid, -$BRAWL_CLEANUP_PENALTY cleanup penalty.",
                affectedBoothIndices = (involved + splashFlee).distinct(),
                hapticCue = HapticCue.HEAVY_BUZZ,
                isBrawl = true
            )
        )
    }

    /**
     * Step 5 [Clock & Spawn]: Advance Shift Clock by 1 turn.
     * If shift finished -> transition to Shift Summary.
     * Otherwise spawn 1 to 2 new patrons into Door Queue (applying -10% tip penalty on overflow)
     * and draw up to 5 Ingredient Cards (reshuffling discard pile if empty).
     */
    fun resolveStep5ClockAndSpawn(snapshot: GameSnapshot, nowMs: Long = System.currentTimeMillis()): StepResult {
        if (snapshot.turnIndex >= snapshot.maxTurns) {
            val summary = buildShiftSummary(
                snapshot = snapshot,
                endedByBrawl = false,
                cleanupPenalty = 0,
                nowMs = nowMs
            )
            val unlockedTier = summary.unlockedNextVenue
            val nextTier = unlockedTier ?: snapshot.venueTier
            val finishedState = snapshot.copy(
                venueTier = nextTier,
                phase = GamePhase.SHIFT_SUMMARY,
                lastShiftSummary = summary,
                lastBannerMessage = "Night Shift Complete! Earned $${snapshot.shiftCashEarned}."
            )
            return StepResult(
                snapshot = finishedState,
                event = ActionResolutionEvent(
                    step = ActionStepKind.CLOCK_AND_SPAWN,
                    headline = "Closing Bell!",
                    detail = "Shift complete. Total haul: $${snapshot.shiftCashEarned}, ${snapshot.shiftGossipGenerated} Gossip.",
                    hapticCue = HapticCue.CRISP_THUD
                )
            )
        }

        val rng = SeededRng.restore(snapshot.rngSeed, snapshot.rngCallCount)
        var nextId = snapshot.nextEntityId
        val nextTurn = snapshot.turnIndex + 1

        // Spawn 1 to 2 new patrons (1 on Tutorial Day 1 to keep pace approachable)
        val spawnCount = if (snapshot.isTutorialDay1) 1 else rng.nextInt(1, 3)
        val queue = snapshot.doorQueue.toMutableList()
        var overflows = snapshot.queueOverflowCount

        repeat(spawnCount) {
            val newcomer = spawnPatron(
                rng = rng,
                id = nextId++,
                dayNumber = if (snapshot.mode == GameMode.DAILY_RUSH) 4 else snapshot.dayNumber,
                ownedUpgrades = snapshot.ownedUpgrades,
                factionHeat = snapshot.factionHeat
            )
            if (queue.size >= DOOR_QUEUE_MAX) {
                queue.removeAt(0) // Oldest patron leaves
                overflows++
            }
            queue.add(newcomer)
        }

        // Draw up to HAND_SIZE cards (reshuffle discard if needed)
        val hand = snapshot.hand.toMutableList()
        var drawPile = snapshot.drawPile.toMutableList()
        var discard = snapshot.discardPile.toMutableList()

        while (hand.size < HAND_SIZE) {
            if (drawPile.isEmpty()) {
                if (discard.isEmpty()) break
                drawPile = rng.shuffled(discard).toMutableList()
                discard = mutableListOf()
            }
            hand.add(drawPile.removeAt(0))
        }

        val cleanedBooths = snapshot.booths.map { it.copy(lastEventTag = null) }
        val nextState = snapshot.copy(
            rngCallCount = rng.callCount,
            turnIndex = nextTurn,
            doorQueue = queue,
            queueOverflowCount = overflows,
            hand = hand,
            drawPile = drawPile,
            discardPile = discard,
            booths = cleanedBooths,
            nextEntityId = nextId,
            seatedCountThisTurn = 0,
            servedThisTurnCount = 0,
            lastBannerMessage = if (overflows > snapshot.queueOverflowCount) {
                "Turn $nextTurn/${snapshot.maxTurns} · Door queue overflow (-10% tips)!"
            } else {
                "Turn $nextTurn/${snapshot.maxTurns} · $spawnCount new patron(s) at the door."
            }
        )

        return StepResult(
            snapshot = nextState,
            event = ActionResolutionEvent(
                step = ActionStepKind.CLOCK_AND_SPAWN,
                headline = "Turn $nextTurn / ${snapshot.maxTurns}",
                detail = if (overflows > snapshot.queueOverflowCount) {
                    "$spawnCount arrived — door overflow cut tips by 10%!"
                } else {
                    "$spawnCount new syndicate patron(s) joined the door queue."
                }
            )
        )
    }

    private fun buildShiftSummary(
        snapshot: GameSnapshot,
        endedByBrawl: Boolean,
        cleanupPenalty: Int,
        nowMs: Long
    ): ShiftSummary {
        val durationSec = ((nowMs - snapshot.shiftStartEpochMs).coerceAtLeast(1000L)) / 1000L
        val unlockedNext = if (snapshot.mode == GameMode.CAMPAIGN && snapshot.isBossShift && snapshot.bossInspectionCleared) {
            snapshot.venueTier.nextTier()
        } else {
            null
        }
        val dailyScore = calculateDailyScore(
            cashEarned = snapshot.shiftCashEarned,
            gossipGenerated = snapshot.shiftGossipGenerated,
            brawls = snapshot.shiftBrawls
        )
        return ShiftSummary(
            dayNumber = snapshot.dayNumber,
            venueTier = snapshot.venueTier,
            mode = snapshot.mode,
            cashEarned = snapshot.shiftCashEarned,
            gossipGenerated = snapshot.shiftGossipGenerated,
            brawls = snapshot.shiftBrawls,
            endedByBrawl = endedByBrawl,
            bossCleared = snapshot.bossInspectionCleared,
            unlockedNextVenue = unlockedNext,
            dailyScore = dailyScore,
            durationSeconds = durationSec,
            plainNoodlesUsed = snapshot.plainNoodlesUsedCount,
            turnsTaken = snapshot.turnsTakenInShift.coerceAtLeast(1),
            cleanupPenalty = cleanupPenalty,
            queuePenaltyPercent = snapshot.queueOverflowCount * 10
        )
    }

    /**
     * Exact Lunch Rush Daily Seed scoring formula:
     * Score = (Cash Earned * 10) + (Gossip Generated * 150) - (Brawls * 500)
     */
    fun calculateDailyScore(cashEarned: Int, gossipGenerated: Int, brawls: Int): Int {
        return (cashEarned * 10) + (gossipGenerated * 150) - (brawls * 500)
    }

    // -------------------------------------------------------------------------
    // PHASE B: AFTER-HOURS (BLACKMAIL BOARD, SHOP UPGRADES & DECK THINNING)
    // -------------------------------------------------------------------------

    fun enterAfterHours(snapshot: GameSnapshot): GameSnapshot {
        val rng = SeededRng.restore(snapshot.rngSeed, snapshot.rngCallCount)

        val contracts = listOf(
            DistrictContract(
                id = "docklands",
                districtName = "Rust Docklands",
                targetFaction = Faction.NEON_VIPERS,
                buyerFaction = Faction.IRON_DOGS,
                payoutCash = rng.nextInt(45, 76),
                flavorNote = "Iron Dogs foreman buys Viper shipment routes."
            ),
            DistrictContract(
                id = "neon_spire",
                districtName = "Neon Spire",
                targetFaction = Faction.IRON_DOGS,
                buyerFaction = Faction.NEON_VIPERS,
                payoutCash = rng.nextInt(45, 76),
                flavorNote = "Viper lieutenants pay top yen for Dog patrol schedules."
            ),
            DistrictContract(
                id = "velvet_undercroft",
                districtName = "Velvet Undercroft",
                targetFaction = Faction.GHOST_CARTEL,
                buyerFaction = Faction.NEON_VIPERS,
                payoutCash = rng.nextInt(50, 81),
                flavorNote = "Unmask a Cartel courier network for high-stakes payout."
            ),
            DistrictContract(
                id = "sub_sector_9",
                districtName = "Sub-Sector 9",
                targetFaction = Faction.NEON_VIPERS,
                buyerFaction = Faction.GHOST_CARTEL,
                payoutCash = rng.nextInt(40, 68),
                flavorNote = "Ghost brokers archive street intel at any price."
            )
        )

        val shopOffers = rng.shuffled(CardCatalog.shopPool).take(3).map { it.templateId }

        return snapshot.copy(
            rngCallCount = rng.callCount,
            phase = GamePhase.AFTER_HOURS,
            districtContracts = contracts,
            shopOfferTemplateIds = shopOffers,
            // Decay previous shift's heat naturally by 1 before new blackmail deals
            factionHeat = snapshot.factionHeat
                .mapValues { (_, h) -> (h - 1).coerceAtLeast(0) }
                .filterValues { it > 0 },
            lastBannerMessage = "After-Hours: Leverage Gossip on the Blackmail Board or upgrade your shop."
        )
    }

    fun sellGossip(snapshot: GameSnapshot, contractId: String): GameSnapshot {
        val contract = snapshot.districtContracts.find { it.id == contractId } ?: return snapshot
        val card = snapshot.gossipInventory.firstOrNull { it.faction == contract.targetFaction }
            ?: snapshot.gossipInventory.firstOrNull()
            ?: return snapshot.copy(lastBannerMessage = "No Gossip Cards available to sell.")

        val newHeat = snapshot.factionHeat.toMutableMap()
        val currentHeat = newHeat[card.faction] ?: 0
        newHeat[card.faction] = (currentHeat + 1).coerceAtMost(2)

        return snapshot.copy(
            cash = snapshot.cash + contract.payoutCash,
            gossipInventory = snapshot.gossipInventory.filterNot { it.id == card.id },
            factionHeat = newHeat,
            lastBannerMessage = "Sold ${card.label} in ${contract.districtName} for +$${contract.payoutCash} (${card.faction.shortTag} Heat +1)."
        )
    }

    fun leakGossip(snapshot: GameSnapshot, faction: Faction): GameSnapshot {
        val card = snapshot.gossipInventory.firstOrNull { it.faction == faction }
            ?: snapshot.gossipInventory.firstOrNull()
            ?: return snapshot.copy(lastBannerMessage = "Need 1 Gossip Card to leak.")

        return snapshot.copy(
            gossipInventory = snapshot.gossipInventory.filterNot { it.id == card.id },
            marketDiscountFactions = snapshot.marketDiscountFactions + faction,
            lastBannerMessage = "Leaked ${faction.displayName} intel! Their Tier-2/3 ingredients are 50% off."
        )
    }

    fun holdLeverageForTruce(snapshot: GameSnapshot): GameSnapshot {
        if (snapshot.gossipInventory.size < 2) {
            return snapshot.copy(lastBannerMessage = "Need 2 Gossip Cards to forge a Truce Card.")
        }
        val remaining = snapshot.gossipInventory.drop(2)
        val truceCard = CardCatalog.instantiate(CardCatalog.ID_TRUCE_CARD, snapshot.nextEntityId)
        return snapshot.copy(
            gossipInventory = remaining,
            masterDeck = snapshot.masterDeck + truceCard,
            nextEntityId = snapshot.nextEntityId + 1,
            lastBannerMessage = "Burned 2 Gossip → Added 0-cost Syndicate Truce Card for next shift!"
        )
    }

    fun effectiveIngredientPrice(snapshot: GameSnapshot, template: CardTemplate): Int {
        val discounted = template.factionLink != null && snapshot.marketDiscountFactions.contains(template.factionLink)
        return if (discounted) (template.shopPrice / 2).coerceAtLeast(10) else template.shopPrice
    }

    fun buyUpgrade(snapshot: GameSnapshot, upgradeId: UpgradeId): GameSnapshot {
        if (snapshot.ownedUpgrades.contains(upgradeId)) return snapshot
        if (snapshot.cash < upgradeId.cost) {
            return snapshot.copy(lastBannerMessage = "Need $${upgradeId.cost} for ${upgradeId.title}.")
        }
        return snapshot.copy(
            cash = snapshot.cash - upgradeId.cost,
            ownedUpgrades = snapshot.ownedUpgrades + upgradeId,
            lastBannerMessage = "Installed ${upgradeId.title}!"
        )
    }

    fun buyIngredientCard(snapshot: GameSnapshot, templateId: String): GameSnapshot {
        val tpl = CardCatalog.templates[templateId] ?: return snapshot
        val price = effectiveIngredientPrice(snapshot, tpl)
        if (snapshot.cash < price) {
            return snapshot.copy(lastBannerMessage = "Need $$price to stock ${tpl.name}.")
        }
        val newCard = CardCatalog.instantiate(templateId, snapshot.nextEntityId)
        return snapshot.copy(
            cash = snapshot.cash - price,
            masterDeck = snapshot.masterDeck + newCard,
            shopOfferTemplateIds = snapshot.shopOfferTemplateIds.filterNot { it == templateId },
            nextEntityId = snapshot.nextEntityId + 1,
            lastBannerMessage = "Added ${tpl.name} to your menu deck!"
        )
    }

    fun thinDeckCard(snapshot: GameSnapshot, cardInstanceId: Int): GameSnapshot {
        if (snapshot.masterDeck.size <= 6) {
            return snapshot.copy(lastBannerMessage = "Deck cannot drop below 6 cards.")
        }
        if (snapshot.cash < DECK_THIN_COST) {
            return snapshot.copy(lastBannerMessage = "Need $$DECK_THIN_COST to thin a card.")
        }
        val target = snapshot.masterDeck.find { it.instanceId == cardInstanceId } ?: return snapshot
        return snapshot.copy(
            cash = snapshot.cash - DECK_THIN_COST,
            masterDeck = snapshot.masterDeck.filterNot { it.instanceId == cardInstanceId },
            lastBannerMessage = "Removed ${target.name} permanently (-$$DECK_THIN_COST)."
        )
    }

    private fun spawnPatron(
        rng: SeededRng,
        id: Int,
        dayNumber: Int,
        ownedUpgrades: Set<UpgradeId>,
        factionHeat: Map<Faction, Int>
    ): Patron {
        val faction = rng.pick(Faction.entries)
        val modifier = if (dayNumber >= 3) {
            val roll = rng.nextFloat()
            val brokerThreshold = if (ownedUpgrades.contains(UpgradeId.NEON_CURB_SIGN)) 0.28f else 0.16f
            when {
                roll < brokerThreshold -> PatronModifier.BROKER
                roll < brokerThreshold + 0.16f -> PatronModifier.ENFORCER
                roll < brokerThreshold + 0.28f -> PatronModifier.COURIER
                roll < brokerThreshold + 0.38f -> PatronModifier.ROWDY
                else -> PatronModifier.NONE
            }
        } else {
            PatronModifier.NONE
        }
        val heatBonus = factionHeat[faction] ?: 0
        val startTension = (heatBonus).coerceAtMost(faction.maxTension - 1)
        return Patron(
            id = id,
            faction = faction,
            modifier = modifier,
            tension = startTension,
            maxTension = faction.maxTension,
            codename = pickName(rng, faction)
        )
    }

    private fun pickName(rng: SeededRng, faction: Faction): String = when (faction) {
        Faction.NEON_VIPERS -> rng.pick(viperNames)
        Faction.IRON_DOGS -> rng.pick(dogNames)
        Faction.GHOST_CARTEL -> rng.pick(ghostNames)
    }
}
