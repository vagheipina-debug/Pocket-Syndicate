package com.example

import com.example.game.engine.CardCatalog
import com.example.game.engine.DailySeedUtil
import com.example.game.engine.SeededRng
import com.example.game.engine.ShiftRulesEngine
import com.example.game.model.Faction
import com.example.game.model.GamePhase
import com.example.game.model.GossipCard
import com.example.game.model.Patron
import com.example.game.model.PatronModifier
import com.example.game.model.UpgradeId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PocketSyndicateEngineTest {

    @Test
    fun `seeded rng produces identical daily rush sequence and restores exact state`() {
        val date = "2026-12-13"
        val rushA = ShiftRulesEngine.createDailyRush(date, nowMs = 1000L)
        val rushB = ShiftRulesEngine.createDailyRush(date, nowMs = 1000L)

        assertEquals(rushA.rngSeed, rushB.rngSeed)
        assertEquals(rushA.rngCallCount, rushB.rngCallCount)
        assertEquals(rushA.hand.map { it.templateId }, rushB.hand.map { it.templateId })
        assertEquals(rushA.doorQueue.map { it.faction }, rushB.doorQueue.map { it.faction })

        val rng1 = SeededRng.fromSeed(DailySeedUtil.seedForDate(date))
        repeat(5) { rng1.nextInt(100) }
        val restored = SeededRng.restore(rng1.seed, rng1.callCount)
        assertEquals(rng1.nextInt(1000), restored.nextInt(1000))
    }

    @Test
    fun `daily rush scoring formula matches specification`() {
        // Score = (Cash Earned * 10) + (Gossip Generated * 150) - (Brawls * 500)
        assertEquals(1700, ShiftRulesEngine.calculateDailyScore(cashEarned = 140, gossipGenerated = 2, brawls = 0))
        assertEquals(750, ShiftRulesEngine.calculateDailyScore(cashEarned = 110, gossipGenerated = 1, brawls = 1))
    }

    @Test
    fun `cooking combos apply signature tip, iron dogs masterwork bonus, and ghost cartel calm whisperer`() {
        var snap = ShiftRulesEngine.createNewCampaign(seed = 42L, nowMs = 1000L)
        val dog = Patron(id = 500, faction = Faction.IRON_DOGS, tension = 2, maxTension = 4, codename = "Brutus")
        val ghost = Patron(id = 501, faction = Faction.GHOST_CARTEL, tension = 1, maxTension = 4, codename = "Cipher")

        val booths = snap.booths.toMutableList()
        booths[0] = booths[0].copy(occupant = dog, isUnlocked = true)
        booths[1] = booths[1].copy(occupant = ghost, isUnlocked = true)

        val masterworkCards = listOf(
            CardCatalog.instantiate(CardCatalog.ID_SYNTH_PORK, 901),
            CardCatalog.instantiate(CardCatalog.ID_SYNTH_PORK, 902),
            CardCatalog.instantiate(CardCatalog.ID_SCALLION_GARNISH, 903)
        )

        snap = snap.copy(
            booths = booths,
            ownedUpgrades = setOf(UpgradeId.THIRD_WOK_SLOT),
            wokCards = masterworkCards
        )

        // Serve 3-card Masterwork to Iron Dog: $45 base + $10 match + $10 Iron Dog Heavy Tipper = $65, +1 Gossip, Tension -> 0
        val afterDog = ShiftRulesEngine.serveBowlToBooth(snap, boothIndex = 0)
        val servedDog = afterDog.booths[0].occupant!!
        assertEquals(0, servedDog.tension)
        assertEquals(65, servedDog.pendingCashPayout)
        assertEquals(1, servedDog.pendingBonusGossip)

        // Serve Plain Noodles to Calm Ghost Cartel (tension 1 <= 1): +1 Ghost Whisperer bonus Gossip, $5 cash, tension -> 0
        val afterGhost = ShiftRulesEngine.serveBowlToBooth(afterDog, boothIndex = 1, usePlainNoodles = true)
        val servedGhost = afterGhost.booths[1].occupant!!
        assertEquals(0, servedGhost.tension)
        assertEquals(5, servedGhost.pendingCashPayout)
        assertEquals(1, servedGhost.pendingBonusGossip)
    }

    @Test
    fun `pre-drop preview detects orthogonal rivals, gossip pairs, and diagonal rowdy interaction`() {
        var snap = ShiftRulesEngine.createNewCampaign(seed = 99L, nowMs = 1000L)
        val unlockedBooths = snap.booths.map { it.copy(isUnlocked = true) }.toMutableList()
        // 2x2 grid: [0, 1] on row 0; [2, 3] on row 1. Booth 0 and Booth 3 are diagonal!
        val rowdyDog = Patron(id = 600, faction = Faction.IRON_DOGS, modifier = PatronModifier.ROWDY, tension = 1, codename = "Slag")
        unlockedBooths[0] = unlockedBooths[0].copy(occupant = rowdyDog)
        snap = snap.copy(booths = unlockedBooths)

        val viper = Patron(id = 601, faction = Faction.NEON_VIPERS, tension = 1, codename = "Vex")

        // Booth 1 is orthogonally adjacent to Booth 0 -> Rival + Gossip compatible (both tension <= 2)
        val orthoPreview = ShiftRulesEngine.previewPlacement(snap, boothIndex = 1, patron = viper)
        assertTrue(0 in orthoPreview.rivalNeighborIndices)
        assertTrue(0 in orthoPreview.gossipNeighborIndices)

        // Booth 3 is diagonally adjacent to Booth 0 -> interacts because Booth 0 patron is ROWDY
        val diagPreview = ShiftRulesEngine.previewPlacement(snap, boothIndex = 3, patron = viper)
        assertTrue(0 in diagPreview.rivalNeighborIndices)
    }

    @Test
    fun `action queue triggers brawl at max tension and next shift auto-repairs with duct tape`() {
        var snap = ShiftRulesEngine.createNewCampaign(seed = 77L, nowMs = 1000L)
        val viperCritical = Patron(id = 700, faction = Faction.NEON_VIPERS, tension = 2, maxTension = 3, codename = "Nyx")
        val dog = Patron(id = 701, faction = Faction.IRON_DOGS, tension = 1, maxTension = 4, codename = "Rivet")
        val booths = snap.booths.toMutableList()
        booths[0] = booths[0].copy(occupant = viperCritical, durability = 1, maxDurability = 1, isUnlocked = true)
        booths[1] = booths[1].copy(occupant = dog, durability = 1, maxDurability = 1, isUnlocked = true)
        snap = snap.copy(booths = booths, cash = 50)

        val steps = ShiftRulesEngine.resolvePatronTurnAllSteps(snap, nowMs = 5000L)
        val finalState = steps.last().snapshot

        assertEquals(GamePhase.SHIFT_SUMMARY, finalState.phase)
        assertNotNull(finalState.lastShiftSummary)
        assertTrue(finalState.lastShiftSummary!!.endedByBrawl)
        assertEquals(30, finalState.cash) // $50 - $20 cleanup penalty
        assertEquals(0, finalState.booths[0].durability)

        // Next shift auto-repairs broken booth with free duct tape at 1 durability
        val afterHours = ShiftRulesEngine.enterAfterHours(finalState)
        val nextShift = ShiftRulesEngine.startNextNightShift(afterHours, nowMs = 10000L)
        assertEquals(1, nextShift.booths[0].durability)
        assertTrue(nextShift.booths[0].isDuctTaped)
    }

    @Test
    fun `after-hours blackmail actions handle sell heat, leak 50 percent discount, and truce card`() {
        var snap = ShiftRulesEngine.createNewCampaign(seed = 123L, nowMs = 1000L)
        snap = snap.copy(
            gossipInventory = listOf(
                GossipCard(1, Faction.NEON_VIPERS, "VIPERS Intel", 55),
                GossipCard(2, Faction.IRON_DOGS, "DOGS Intel", 55),
                GossipCard(3, Faction.GHOST_CARTEL, "GHOST Intel", 55),
                GossipCard(4, Faction.NEON_VIPERS, "VIPERS Intel", 55)
            ),
            cash = 100
        )
        var after = ShiftRulesEngine.enterAfterHours(snap)
        val deckBefore = after.masterDeck.size

        // Sell gossip -> increases cash and adds Heat to target faction
        val contract = after.districtContracts.first()
        after = ShiftRulesEngine.sellGossip(after, contract.id)
        assertEquals(100 + contract.payoutCash, after.cash)
        assertEquals(1, after.factionHeat[contract.targetFaction])

        // Leak gossip -> 50% discount on Neon Vipers ingredients
        after = ShiftRulesEngine.leakGossip(after, Faction.NEON_VIPERS)
        val ghostPepper = CardCatalog.templates[CardCatalog.ID_GHOST_PEPPER]!!
        assertEquals(ghostPepper.shopPrice / 2, ShiftRulesEngine.effectiveIngredientPrice(after, ghostPepper))

        // Hold Leverage -> burns 2 gossip to add 0-cost Truce card
        after = ShiftRulesEngine.holdLeverageForTruce(after)
        assertEquals(deckBefore + 1, after.masterDeck.size)
        assertTrue(after.masterDeck.any { it.templateId == CardCatalog.ID_TRUCE_CARD })
        assertFalse(after.gossipInventory.isNotEmpty())
    }
}
