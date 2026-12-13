package com.example.game.engine

import com.example.game.model.CardInstance
import com.example.game.model.Faction
import com.example.game.model.Flavor

data class CardTemplate(
    val templateId: String,
    val name: String,
    val flavor: Flavor,
    val tier: Int,
    val shopPrice: Int,
    val bonusCash: Int,
    val factionLink: Faction?,
    val description: String,
    val isStarter: Boolean = false,
    val isTemporary: Boolean = false
)

object CardCatalog {
    const val ID_CYBER_CHILI = "cyber_chili"
    const val ID_SYNTH_PORK = "synth_pork"
    const val ID_VOID_BROTH = "void_broth"
    const val ID_SCALLION_GARNISH = "scallion_garnish"
    const val ID_STREET_ICE_TEA = "street_ice_tea"
    const val ID_PLAIN_NOODLES = "plain_noodles"
    const val ID_TRUCE_CARD = "truce_card"

    // Tier 2 & 3 Shop Ingredients
    const val ID_WASABI_OIL = "wasabi_oil"
    const val ID_GHOST_PEPPER = "ghost_pepper"
    const val ID_BONE_MARROW = "bone_marrow"
    const val ID_WAGYU_SYNTH = "wagyu_synth"
    const val ID_BLACK_TRUFFLE = "black_truffle"
    const val ID_GOLDEN_SCALLION = "golden_scallion"

    val templates: Map<String, CardTemplate> = listOf(
        CardTemplate(
            templateId = ID_CYBER_CHILI,
            name = "Cyber-Chili",
            flavor = Flavor.SPICY,
            tier = 1,
            shopPrice = 20,
            bonusCash = 0,
            factionLink = Faction.NEON_VIPERS,
            description = "Spicy starter broth spice. Craved by Neon Vipers.",
            isStarter = true
        ),
        CardTemplate(
            templateId = ID_SYNTH_PORK,
            name = "Synth-Pork",
            flavor = Flavor.SAVORY,
            tier = 1,
            shopPrice = 20,
            bonusCash = 0,
            factionLink = Faction.IRON_DOGS,
            description = "Savory seared belly slices. Craved by Iron Dogs.",
            isStarter = true
        ),
        CardTemplate(
            templateId = ID_VOID_BROTH,
            name = "Void Broth",
            flavor = Flavor.UMAMI,
            tier = 1,
            shopPrice = 20,
            bonusCash = 0,
            factionLink = Faction.GHOST_CARTEL,
            description = "Deep umami stock. Craved by Ghost Cartel.",
            isStarter = true
        ),
        CardTemplate(
            templateId = ID_SCALLION_GARNISH,
            name = "Scallion Garnish",
            flavor = Flavor.WILDCARD,
            tier = 1,
            shopPrice = 30,
            bonusCash = 0,
            factionLink = null,
            description = "Wildcard — matches any flavor as a 2nd or 3rd wok card.",
            isStarter = true
        ),
        CardTemplate(
            templateId = ID_STREET_ICE_TEA,
            name = "Street Ice Tea",
            flavor = Flavor.COOLING,
            tier = 1,
            shopPrice = 25,
            bonusCash = 0,
            factionLink = null,
            description = "Cooling — tap a patron to reduce Tension by 1 without a wok.",
            isStarter = true
        ),
        CardTemplate(
            templateId = ID_PLAIN_NOODLES,
            name = "Plain Noodles",
            flavor = Flavor.PLAIN,
            tier = 0,
            shopPrice = 0,
            bonusCash = 0,
            factionLink = null,
            description = "Permanent Reserve — always available. -1 Tension, $5.",
            isStarter = true
        ),
        CardTemplate(
            templateId = ID_TRUCE_CARD,
            name = "Syndicate Truce",
            flavor = Flavor.TRUCE,
            tier = 2,
            shopPrice = 0,
            bonusCash = 0,
            factionLink = null,
            description = "0-cost Leverage — freezes rivalry Tension at a booth for 2 turns.",
            isStarter = false,
            isTemporary = true
        ),
        CardTemplate(
            templateId = ID_WASABI_OIL,
            name = "Wasabi Oil",
            flavor = Flavor.SPICY,
            tier = 2,
            shopPrice = 36,
            bonusCash = 8,
            factionLink = Faction.NEON_VIPERS,
            description = "Tier-2 Spicy kick (+$8 bowl bonus). Loved by Neon Vipers."
        ),
        CardTemplate(
            templateId = ID_GHOST_PEPPER,
            name = "Ghost Pepper",
            flavor = Flavor.SPICY,
            tier = 3,
            shopPrice = 54,
            bonusCash = 16,
            factionLink = Faction.NEON_VIPERS,
            description = "Tier-3 Volcanic Spicy (+$16 bowl bonus). Neon Viper favorite."
        ),
        CardTemplate(
            templateId = ID_BONE_MARROW,
            name = "Bone Marrow",
            flavor = Flavor.SAVORY,
            tier = 2,
            shopPrice = 36,
            bonusCash = 8,
            factionLink = Faction.IRON_DOGS,
            description = "Tier-2 Rich Savory (+$8 bowl bonus). Loved by Iron Dogs."
        ),
        CardTemplate(
            templateId = ID_WAGYU_SYNTH,
            name = "Wagyu Synth",
            flavor = Flavor.SAVORY,
            tier = 3,
            shopPrice = 54,
            bonusCash = 16,
            factionLink = Faction.IRON_DOGS,
            description = "Tier-3 Marbled Savory (+$16 bowl bonus). Iron Dog favorite."
        ),
        CardTemplate(
            templateId = ID_BLACK_TRUFFLE,
            name = "Black Truffle",
            flavor = Flavor.UMAMI,
            tier = 3,
            shopPrice = 54,
            bonusCash = 16,
            factionLink = Faction.GHOST_CARTEL,
            description = "Tier-3 Rare Umami (+$16 bowl bonus). Ghost Cartel favorite."
        ),
        CardTemplate(
            templateId = ID_GOLDEN_SCALLION,
            name = "Golden Scallion",
            flavor = Flavor.WILDCARD,
            tier = 2,
            shopPrice = 44,
            bonusCash = 10,
            factionLink = null,
            description = "Tier-2 Wildcard garnish (+$10 bowl bonus). Matches any craving."
        )
    ).associateBy { it.templateId }

    val shopPool: List<CardTemplate> = listOf(
        ID_WASABI_OIL,
        ID_GHOST_PEPPER,
        ID_BONE_MARROW,
        ID_WAGYU_SYNTH,
        ID_BLACK_TRUFFLE,
        ID_GOLDEN_SCALLION
    ).mapNotNull { templates[it] }

    fun instantiate(templateId: String, instanceId: Int): CardInstance {
        val tpl = templates[templateId] ?: error("Unknown card template: $templateId")
        return CardInstance(
            instanceId = instanceId,
            templateId = tpl.templateId,
            name = tpl.name,
            flavor = tpl.flavor,
            tier = tpl.tier,
            bonusCash = tpl.bonusCash,
            description = tpl.description,
            isStarter = tpl.isStarter,
            isTemporary = tpl.isTemporary
        )
    }

    fun buildStarterDeck(startId: Int = 1): Pair<List<CardInstance>, Int> {
        val ids = listOf(
            ID_CYBER_CHILI, ID_CYBER_CHILI, ID_CYBER_CHILI,
            ID_SYNTH_PORK, ID_SYNTH_PORK, ID_SYNTH_PORK,
            ID_VOID_BROTH, ID_VOID_BROTH, ID_VOID_BROTH,
            ID_SCALLION_GARNISH, ID_SCALLION_GARNISH,
            ID_STREET_ICE_TEA
        )
        var nextId = startId
        val cards = ids.map { tplId ->
            instantiate(tplId, nextId++)
        }
        return cards to nextId
    }
}
