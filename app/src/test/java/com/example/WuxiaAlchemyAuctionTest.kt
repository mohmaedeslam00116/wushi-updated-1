package com.example

import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.CharacterExpansionState
import com.example.data.model.CombatEncounterInfo
import com.example.data.model.CombatStance
import com.example.data.model.Cultivation
import com.example.data.model.DantianState
import com.example.data.model.Equipment
import com.example.data.model.Gender
import com.example.data.model.InnateTalentId
import com.example.data.model.InventoryItem
import com.example.data.model.LearnedTechnique
import com.example.data.model.LongTermInjury
import com.example.data.model.MeridianProfile
import com.example.data.model.PillQuality
import com.example.data.model.Realm
import com.example.data.model.RootElement
import com.example.data.model.RootQualityGrade
import com.example.data.model.SpiritualRootProfile
import com.example.data.model.Stats
import com.example.data.story.StoryCatalog
import com.example.domain.engine.AlchemyEngine
import com.example.domain.engine.CombatEngine
import com.example.domain.engine.SeededRNG
import com.example.domain.engine.StoryEngine
import com.example.domain.engine.WorldSimulationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WuxiaAlchemyAuctionTest {

    private val alchemyEngine = AlchemyEngine()
    private val worldEngine = WorldSimulationEngine()
    private val combatEngine = CombatEngine()
    private val storyEngine = StoryEngine()

    private fun baseHero(
        silver: Long = 1000L,
        spiritStones: Long = 5L,
        comprehension: Int = 35
    ): Character = Character(
        id = "test_alchemy_hero",
        name = "Mu Xuan",
        gender = Gender.MALE,
        birthYear = 1042,
        currentAge = 18,
        maxAge = 85,
        seed = 9001L,
        stats = Stats(
            qi = 60,
            health = 70,
            smarts = 72,
            looks = 60,
            reputation = 40,
            karma = 15,
            wealth = silver,
            charisma = 55
        ),
        cultivation = Cultivation(
            realm = Realm.QI_CONDENSATION,
            rank = 5,
            progress = 50,
            qiPool = 140,
            qiCurrent = 80,
            comprehension = comprehension,
            bodyPurity = 55,
            meridians = 40
        ),
        inventory = listOf(
            InventoryItem(
                id = "herb_spirit",
                nameEn = "Spirit Herb",
                nameAr = "عشبة روحية",
                nameZh = "灵草",
                type = "material",
                quantity = 10,
                value = 20L
            )
        ),
        expansion = CharacterExpansionState(
            spiritStones = spiritStones,
            rootProfile = SpiritualRootProfile.single(RootElement.FIRE, RootQualityGrade.HIGH),
            meridianProfile = MeridianProfile(controlStability = 50),
            dantian = DantianState(
                dantianOpened = true,
                purity = 55,
                impurities = 30,
                stability = 75
            ),
            specialResources = mapOf(
                "res_last_leaf_dew" to 2,
                "res_first_furnace_ember" to 1,
                "res_midnight_lily_petal" to 2,
                "res_sunken_moon_drop" to 2,
                "res_violet_cloud_core" to 2
            )
        )
    )

    @Test
    fun `alchemy forecast scales with alchemy techniques, talents, and matching root`() {
        val plain = baseHero().copy(
            expansion = baseHero().expansion.copy(
                rootProfile = SpiritualRootProfile.single(RootElement.METAL, RootQualityGrade.MEDIUM),
                innateTalentIds = emptyList()
            )
        )
        val gifted = plain.copy(
            techniques = listOf(LearnedTechnique("tech_jade_cauldron_alchemy", proficiency = 85)),
            expansion = plain.expansion.copy(
                rootProfile = SpiritualRootProfile.single(RootElement.FIRE, RootQualityGrade.HIGH),
                innateTalentIds = listOf(InnateTalentId.HERB_HAND)
            )
        )
        val breakthroughRecipe = AlchemyEngine.recipesById.getValue("recipe_breakthrough_elixir")
        val fPlain = alchemyEngine.calculateBrewForecast(plain, breakthroughRecipe)
        val fGifted = alchemyEngine.calculateBrewForecast(gifted, breakthroughRecipe)

        assertTrue("Gifted alchemist success chance should exceed plain", fGifted.successChance > fPlain.successChance)
        assertTrue("Gifted high-grade odds should exceed plain", fGifted.highGradeChance > fPlain.highGradeChance)
        assertTrue("Burn risk should be lower for gifted alchemist", fGifted.burnRisk < fPlain.burnRisk)
    }

    @Test
    fun `alchemy brew deducts reagent and silver, records quality item and mastery xp`() {
        val hero = baseHero(silver = 500L).copy(
            cultivation = baseHero().cultivation.copy(comprehension = 75),
            techniques = listOf(LearnedTechnique("tech_jade_cauldron_alchemy", proficiency = 95)),
            expansion = baseHero().expansion.copy(
                alchemyMasteryXp = 80,
                innateTalentIds = listOf(InnateTalentId.HERB_HAND)
            )
        )
        val recipe = AlchemyEngine.recipesById.getValue("recipe_healing_balm")

        // Find a deterministic seed where this high-skill alchemist succeeds
        var outcome = alchemyEngine.brewPill(hero, recipe.id, SeededRNG(101L))
        for (seed in 102L..120L) {
            if (outcome.succeeded) break
            outcome = alchemyEngine.brewPill(hero, recipe.id, SeededRNG(seed))
        }

        assertTrue("Expected high-skill alchemist to succeed brewing healing balm", outcome.succeeded)
        assertNotNull(outcome.itemId)
        assertNotNull(outcome.quality)
        val updated = outcome.character
        assertEquals(500L - recipe.silverCost, updated.stats.wealth)
        assertEquals(1, updated.expansion.specialResources["res_last_leaf_dew"])
        assertTrue(updated.expansion.alchemyMasteryXp > hero.expansion.alchemyMasteryXp)
        assertTrue(updated.inventory.any { it.id == outcome.itemId && it.quantity >= 1 })
    }

    @Test
    fun `consuming pills heals injuries, purifies dantian, boosts meridians, grants breakthrough bonus and lifespan`() {
        val heroWithPills = baseHero().copy(
            stats = baseHero().stats.copy(health = 50),
            inventory = listOf(
                InventoryItem("pill_healing_balm__pure", "Healing Balm", "بلسم", "膏", "pill", 1, 65),
                InventoryItem("pill_dantian_clarity__normal", "Clarity", "صفاء", "丹", "pill", 1, 155),
                InventoryItem("pill_meridian_marrow__normal", "Meridian", "مسارات", "洗", "pill", 1, 195),
                InventoryItem("pill_breakthrough_elixir__pure", "Breakthrough", "اختراق", "破", "pill", 1, 260),
                InventoryItem("pill_longevity_crane__perfect", "Longevity", "طول عمر", "寿", "pill", 1, 360)
            ),
            expansion = baseHero().expansion.copy(
                injuries = listOf(
                    LongTermInjury("inj_1", "Cracked Ribs", "كسر في الأضلاع", "骨裂", severity = 2, remainingDays = 5)
                )
            )
        )

        val afterHeal = alchemyEngine.consumePill(heroWithPills, "pill_healing_balm__pure").also { assertTrue(it.succeeded) }.character
        assertTrue(afterHeal.stats.health > 50)
        assertTrue("Pure healing balm should clear active injury", afterHeal.expansion.injuries.isEmpty())

        val afterClarity = alchemyEngine.consumePill(afterHeal, "pill_dantian_clarity__normal").also { assertTrue(it.succeeded) }.character
        assertTrue(afterClarity.expansion.dantian.purity > afterHeal.expansion.dantian.purity)
        assertTrue(afterClarity.expansion.dantian.impurities < afterHeal.expansion.dantian.impurities)

        val afterMeridian = alchemyEngine.consumePill(afterClarity, "pill_meridian_marrow__normal").also { assertTrue(it.succeeded) }.character
        assertTrue(afterMeridian.cultivation.meridians > afterClarity.cultivation.meridians)
        assertTrue(afterMeridian.expansion.meridianProfile.controlStability > afterClarity.expansion.meridianProfile.controlStability)

        val afterBreak = alchemyEngine.consumePill(afterMeridian, "pill_breakthrough_elixir__pure").also { assertTrue(it.succeeded) }.character
        assertTrue(afterBreak.expansion.pendingBreakthroughPillBonus >= 15)

        val afterLongevity = alchemyEngine.consumePill(afterBreak, "pill_longevity_crane__perfect").also { assertTrue(it.succeeded) }.character
        assertEquals(afterBreak.maxAge + 5, afterLongevity.maxAge)
        assertEquals(afterBreak.cultivation.qiPool + 6, afterLongevity.cultivation.qiPool)
    }

    @Test
    fun `auction house populates lots, handles buyout, escrows bids, and settles won lots on tickDay`() {
        val hero = worldEngine.ensureAuctionLotsPopulated(baseHero(silver = 2500L))
        val lots = hero.expansion.worldState.auctionLots
        assertTrue("Auction house should start with rotating lots", lots.isNotEmpty())

        // 1. Test instant buyout on first lot
        val firstLot = lots.first()
        val (afterBuyout, bought, _) = worldEngine.placeAuctionBid(hero, firstLot.id, firstLot.buyoutSilver, SeededRNG(42L))
        assertTrue("Buyout should succeed", bought)
        assertEquals(2500L - firstLot.buyoutSilver, afterBuyout.stats.wealth)
        assertTrue(afterBuyout.expansion.worldState.auctionLots.first { it.id == firstLot.id }.settled)

        // 2. Test bidding on a remaining lot with no rival silver competition -> escrow & settle on tickDay
        val secondLot = afterBuyout.expansion.worldState.auctionLots.first { !it.settled }
        val quietWorld = afterBuyout.copy(
            expansion = afterBuyout.expansion.copy(
                worldState = afterBuyout.expansion.worldState.copy(rivals = emptyList())
            )
        )
        val (afterBid, leadHeld, _) = worldEngine.placeAuctionBid(quietWorld, secondLot.id, secondLot.startingBidSilver, SeededRNG(43L))
        assertTrue("Player bid should hold lead when uncontested", leadHeld)
        assertEquals(quietWorld.stats.wealth - secondLot.startingBidSilver, afterBid.stats.wealth)

        var ticked = afterBid
        repeat(secondLot.remainingDays) {
            ticked = worldEngine.tickDay(ticked, SeededRNG(100L + it)).first
        }
        assertTrue(
            "Won lot should appear in life log upon auction settlement",
            ticked.lifeLog.any { it.textEn.contains(secondLot.titleEn) }
        )
    }

    @Test
    fun `weapon tempering and spiritual root binding amplify equipment and combat modifiers`() {
        val base = baseHero(silver = 800L, spiritStones = 4L).copy(
            equipment = Equipment()
        )
        val (tempered, okTemper, _) = worldEngine.temperEquipment(base, isArmor = false, useSpiritStone = true)
        assertTrue(okTemper)
        assertEquals(2, tempered.equipment.weaponTemperLevel)
        assertTrue(tempered.equipment.effectiveWeaponModifier() > base.equipment.effectiveWeaponModifier())

        val (bound, okBind, _) = worldEngine.bindWeaponToRoot(tempered)
        assertTrue(okBind)
        assertEquals(RootElement.FIRE, bound.equipment.weaponElement)

        val dummyEncounter = CombatEncounterInfo(
            id = "enc_test",
            type = "DUEL",
            nameEn = "Sparring Disciple",
            nameAr = "تلميذ مبارز",
            nameZh = "切磋弟子",
            power = 25,
            health = 200,
            qi = 20,
            bribeCost = 50L,
            rewardWealth = 20L,
            rewardReputation = 5
        )
        val session = combatEngine.createSession(dummyEncounter)
        val (_, afterSession, _) = combatEngine.resolvePlayerStrike(
            character = bound,
            session = session,
            stance = CombatStance.BALANCED,
            technique = null,
            lang = AppLanguage.ENGLISH,
            rng = SeededRNG(77L)
        )
        assertTrue(
            "Combat modifiers summary should show Gear and Fire element resonance",
            afterSession.activeModifiersSummary.contains("Gear") &&
                afterSession.activeModifiersSummary.contains("Fire")
        )
    }

    @Test
    fun `no story arc choice requires or consumes action points`() {
        val allChoices = StoryCatalog.allArcs.flatMap { arc -> arc.nodes.flatMap { it.choices } }
        assertTrue("StoryCatalog should contain story choices", allChoices.isNotEmpty())
        allChoices.forEach { choice ->
            assertEquals("Story choice ${choice.id} must not require AP", null, choice.requiredAp)
            assertEquals("Story choice ${choice.id} must have 0 apCost", 0, choice.apCost)
        }

        val firstArc = StoryCatalog.allArcs.first()
        val firstNode = firstArc.nodes.first()
        val easyChoice = firstNode.choices.firstOrNull {
            it.minSmarts == null && it.minQi == null && it.minSilver == null &&
                it.minHealth == null && it.minComprehension == null && it.requiredTalentId == null &&
                it.requiredRootElements.isEmpty() && it.requiredMeridianStage == null &&
                it.requiredPhysiqueId == null && it.requiredFateStar == null &&
                it.requiredResourceId == null && it.minReputation == null && it.minRelationMeter == null
        } ?: firstNode.choices.last()

        val zeroApHero = baseHero().copy(
            expansion = baseHero().expansion.copy(
                actionPoints = baseHero().expansion.actionPoints.copy(
                    greenRemaining = 0,
                    redRemaining = 0,
                    blueRemaining = 0
                )
            )
        )
        val opened = storyEngine.openArc(zeroApHero, firstArc.arcId)
        val res = storyEngine.applyChoice(opened, firstNode.id, easyChoice.id)
        assertFalse("Resolving a story choice with 0 AP should not fail for lack of AP", !res.succeeded && res.messageEn.contains("Point"))
        assertEquals(0, res.character.expansion.actionPoints.greenRemaining)
        assertEquals(0, res.character.expansion.actionPoints.redRemaining)
        assertEquals(0, res.character.expansion.actionPoints.blueRemaining)
    }

    @Test
    fun `expanded alchemy recipes count at least 14 and regional armory equips valid realm weapons`() {
        assertTrue("Expected >= 14 alchemy recipes", AlchemyEngine.recipes.size >= 14)
        val nascentHero = baseHero(silver = 3000L, spiritStones = 60L).copy(
            cultivation = baseHero().cultivation.copy(realm = Realm.NASCENT_SOUL)
        )
        // Trying a realm 7 weapon at Nascent Soul (4) fails
        val (_, okTooHigh, _) = worldEngine.buyAndEquipEquipment(nascentHero, "wpn_tribulation_immortal_halberd")
        assertFalse(okTooHigh)

        // Buying Eastern Azure Dragon Sword (requires order 4) succeeds and updates weapon
        val (equippedHero, okBought, _) = worldEngine.buyAndEquipEquipment(nascentHero, "wpn_azure_dragon_sword")
        assertTrue(okBought)
        assertEquals("Eastern Azure Dragon Sword", equippedHero.equipment.weaponNameEn)
        assertEquals(RootElement.LIGHTNING, equippedHero.equipment.weaponElement)
    }
}
