package com.example.domain.engine

import com.example.data.model.Character
import com.example.data.model.Gender
import com.example.data.model.LivingWorldState
import com.example.data.model.PersonalityAxis
import com.example.data.model.SectAgentState
import com.example.data.model.SectInfo
import com.example.data.model.SectMoveKind
import com.example.data.model.SectStanding
import com.example.data.model.Stats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SectAgentEngineTest {

    private val engine = SectAgentEngine()

    // Fixture mirrors the real catalog (mvp_sects + sects_pack2): same ids,
    // types, allies/enemies, stipends and reputation bonuses.
    private fun sect(
        id: String, nameEn: String, type: String, region: String,
        stipend: Long, reputationBonus: Int,
        allies: List<String> = emptyList(), enemies: List<String> = emptyList()
    ) = SectInfo(
        id = id, nameEn = nameEn, nameAr = "طائفة $nameEn", nameZh = "${nameEn}派",
        type = type, location = "HQ", region = region,
        specialtyEn = "Arts", specialtyAr = "فنون", specialtyZh = "武艺",
        descriptionEn = "A sect.", descriptionAr = "طائفة.", descriptionZh = "一个门派。",
        minAge = 12, minReputation = 0, femaleOnly = false,
        stipend = stipend, reputationBonus = reputationBonus,
        ranks = listOf("Disciple"), ranksAr = listOf("تلميذ"), ranksZh = listOf("弟子"),
        obligations = emptyList(), allies = allies, enemies = enemies
    )

    private val catalog = listOf(
        sect("sect_shaolin", "Shaolin Temple", "orthodox_buddhist", "MOUNTAINS", 50, 10,
            allies = listOf("sect_wudang", "sect_emei"), enemies = listOf("sect_tang")),
        sect("sect_wudang", "Wudang Sect", "orthodox_daoist", "MOUNTAINS", 50, 10,
            allies = listOf("sect_shaolin", "sect_emei")),
        sect("sect_beggar", "Beggar Sect", "unorthodox", "CENTRAL_PLAINS", 30, 5,
            allies = listOf("sect_shaolin")),
        sect("sect_tang", "Tang Clan", "unorthodox", "FORESTS", 80, 5,
            enemies = listOf("sect_shaolin", "sect_emei")),
        sect("sect_emei", "Emei Sect", "orthodox_buddhist_female", "MOUNTAINS", 50, 10,
            allies = listOf("sect_shaolin", "sect_wudang"), enemies = listOf("sect_tang")),
        sect("sect_azure_cloud", "Azure Cloud Sect", "orthodox_sword", "CENTRAL_PLAINS", 55, 10,
            allies = listOf("sect_wudang", "sect_emerald_valley"),
            enemies = listOf("sect_crimson_lotus")),
        sect("sect_iron_fist", "Iron Fist Sect", "orthodox_fist", "NORTHERN_PLAINS", 45, 8,
            allies = listOf("sect_shaolin", "sect_azure_cloud"),
            enemies = listOf("sect_crimson_lotus", "sect_tang")),
        sect("sect_emerald_valley", "Emerald Valley Sect", "orthodox_medicine", "SOUTHERN_BORDER", 50, 10,
            allies = listOf("sect_emei", "sect_azure_cloud"),
            enemies = listOf("sect_tang", "sect_crimson_lotus")),
        sect("sect_crimson_lotus", "Crimson Lotus Sect", "unorthodox_lotus", "DESERTS", 85, 5,
            allies = listOf("sect_tang"),
            enemies = listOf("sect_azure_cloud", "sect_iron_fist", "sect_emerald_valley"))
    )

    private fun hero(
        age: Int = 20,
        sectId: String? = null,
        reputation: Int = 40,
        karma: Int = 0,
        standings: List<SectStanding> = emptyList()
    ) = Character(
        id = "test", name = "بطل الاختبار", gender = Gender.MALE,
        birthYear = 1042, currentAge = age, seed = 42L, sectId = sectId,
        stats = Stats(reputation = reputation, karma = karma)
    ).let {
        it.copy(expansion = it.expansion.copy(
            livingWorld = LivingWorldState(sectStandings = standings)
        ))
    }

    private fun seeded(character: Character = hero()): Character =
        engine.ensureSeeded(character, catalog, SeededRNG(7L))

    private fun modifyAgent(
        character: Character, sectId: String,
        transform: (SectAgentState) -> SectAgentState
    ): Character {
        val ai = character.expansion.ai
        return character.copy(expansion = character.expansion.copy(ai = ai.copy(
            sectAgents = ai.sectAgents.map { if (it.sectId == sectId) transform(it) else it }
        )))
    }

    private fun setDiplomacy(character: Character, a: String, b: String, value: Int): Character {
        val ai = character.expansion.ai
        return character.copy(expansion = character.expansion.copy(ai = ai.copy(
            diplomacy = ai.diplomacy + (engine.diplomacyKey(a, b) to value)
        )))
    }

    /** Blocks every move except LIE_LOW (and [allowed] per sect) via cooldowns. */
    private fun freeze(
        character: Character,
        allowed: Map<String, Set<SectMoveKind>> = emptyMap()
    ): Character {
        val ai = character.expansion.ai
        val agents = ai.sectAgents.map { agent ->
            val allow = allowed[agent.sectId] ?: emptySet()
            val cooldowns = agent.moveCooldowns.toMutableMap()
            SectMoveKind.entries
                .filter { it != SectMoveKind.LIE_LOW && it !in allow }
                .forEach {
                    cooldowns[it.name] =
                        maxOf(cooldowns[it.name] ?: 0, character.currentAge + 5)
                }
            agent.copy(moveCooldowns = cooldowns)
        }
        return character.copy(expansion = character.expansion.copy(
            ai = ai.copy(sectAgents = agents)
        ))
    }

    private fun agentOf(character: Character, sectId: String): SectAgentState =
        character.expansion.ai.sectAgents.first { it.sectId == sectId }

    private fun strongDoctrine(agent: SectAgentState): SectAgentState =
        agent.copy(doctrine = PersonalityAxis.entries.associate { it.name to 90 })

    // --------------------------------------------------------------- seeding

    @Test
    fun `seeds nine sect agents with doctrine from type, deterministically`() {
        val a = seeded()
        val b = seeded()
        assertEquals(a, b)
        val agents = a.expansion.ai.sectAgents
        assertEquals(9, agents.size)
        assertEquals(agents.map { it.sectId }.sorted(), agents.map { it.sectId })
        for (agent in agents) {
            assertEquals(PersonalityAxis.entries.size, agent.doctrine.size)
            assertTrue(agent.doctrine.values.all { it in 0..100 })
            assertTrue(
                listOf(agent.power, agent.wealth, agent.aggression,
                    agent.stability, agent.influence).all { it in 5..95 }
            )
        }
        val shaolin = agentOf(a, "sect_shaolin")
        val tang = agentOf(a, "sect_tang")
        // Orthodox buddhist compassion vs unorthodox vengeance/greed.
        assertTrue(
            shaolin.doctrine.getValue(PersonalityAxis.COMPASSION.name) >
                tang.doctrine.getValue(PersonalityAxis.COMPASSION.name)
        )
        assertTrue(tang.aggression > shaolin.aggression)
        assertTrue(shaolin.stability > tang.stability)
        // Idempotent: re-seeding with another rng preserves living agents.
        assertEquals(a, engine.ensureSeeded(a, catalog, SeededRNG(999L)))
    }

    @Test
    fun `diplomacy matrix is sorted-pair, symmetric, with ally and enemy baselines`() {
        val character = seeded()
        val diplomacy = character.expansion.ai.diplomacy
        assertEquals(36, diplomacy.size) // C(9,2)
        for ((key, value) in diplomacy) {
            val (x, y) = key.split("|")
            assertTrue("key not canonical: $key", x < y)
            assertTrue(value in -100..100)
            assertEquals(value, engine.diplomacyBetween(diplomacy, y, x))
        }
        assertEquals(40, engine.diplomacyBetween(diplomacy, "sect_shaolin", "sect_wudang"))
        assertEquals(40, engine.diplomacyBetween(diplomacy, "sect_beggar", "sect_shaolin"))
        assertEquals(-50, engine.diplomacyBetween(diplomacy, "sect_tang", "sect_shaolin"))
        assertEquals(-50, engine.diplomacyBetween(diplomacy, "sect_crimson_lotus", "sect_azure_cloud"))
        assertEquals(0, engine.diplomacyBetween(diplomacy, "sect_shaolin", "sect_azure_cloud"))
    }

    @Test
    fun `seeding preserves existing agents and refills missing pieces`() {
        var character = seeded()
        character = modifyAgent(character, "sect_azure_cloud") { it.copy(power = 77) }
        val ai = character.expansion.ai
        character = character.copy(expansion = character.expansion.copy(ai = ai.copy(
            sectAgents = ai.sectAgents.filterNot { it.sectId == "sect_beggar" },
            diplomacy = ai.diplomacy - engine.diplomacyKey("sect_shaolin", "sect_wudang")
        )))
        val restored = engine.ensureSeeded(character, catalog, SeededRNG(123L))
        assertEquals(9, restored.expansion.ai.sectAgents.size)
        assertEquals(77, agentOf(restored, "sect_azure_cloud").power)
        assertEquals(
            40,
            engine.diplomacyBetween(
                restored.expansion.ai.diplomacy, "sect_shaolin", "sect_wudang"
            )
        )
    }

    // ------------------------------------------------------------------ tick

    @Test
    fun `yearly tick is deterministic and bounded`() {
        val character = seeded(hero(reputation = 70))
        val first = engine.tickYear(character, catalog, SeededRNG(11L))
        val second = engine.tickYear(character, catalog, SeededRNG(11L))
        assertEquals(first, second)
        val fx = first.effects
        assertEquals(9, fx.moves.size)
        assertEquals(fx.moves.map { it.sectId }.sorted(), fx.moves.map { it.sectId })
        assertTrue(fx.standingDeltas.values.all { it in -10..10 })
        assertTrue(fx.regionSafetyDelta in -10..10)
        assertTrue(fx.priceDeltaPercent in -10..15)
        assertEquals(fx.recruitmentOpen.sorted().distinct(), fx.recruitmentOpen)
        for (entry in fx.chronicle) {
            assertTrue(entry.textEn.isNotBlank())
            assertTrue(entry.textAr.isNotBlank())
            assertTrue(entry.textZh.isNotBlank())
            assertTrue(entry.importance >= 2)
        }
        // At most one salient surface: surfaced is a single entry, and the
        // life log grows by at most one line.
        assertTrue(fx.surfaced?.let { it in fx.chronicle } ?: true)
        assertTrue(first.character.lifeLog.size <= character.lifeLog.size + 1)
        assertEquals(character.currentAge, first.character.expansion.ai.lastTickAge)
        for (agent in first.character.expansion.ai.sectAgents) {
            assertTrue(agent.lastMove.isNotBlank())
            assertEquals(character.currentAge, agent.lastMoveAge)
            assertTrue(
                listOf(agent.power, agent.wealth, agent.aggression,
                    agent.stability, agent.influence, agent.playerAttention)
                    .all { it in 0..100 }
            )
        }
    }

    @Test
    fun `diplomacy drifts toward baseline, not neutral`() {
        var character = seeded()
        character = setDiplomacy(character, "sect_shaolin", "sect_wudang", 90) // ally base 40
        character = setDiplomacy(character, "sect_shaolin", "sect_tang", -60) // enemy base -50
        character = setDiplomacy(character, "sect_shaolin", "sect_azure_cloud", 30) // base 0
        character = freeze(character)
        val after = engine.tickYear(character, catalog, SeededRNG(3L)).character
        val diplomacy = after.expansion.ai.diplomacy
        assertEquals(88, engine.diplomacyBetween(diplomacy, "sect_wudang", "sect_shaolin"))
        assertEquals(-58, engine.diplomacyBetween(diplomacy, "sect_tang", "sect_shaolin"))
        assertEquals(28, engine.diplomacyBetween(diplomacy, "sect_azure_cloud", "sect_shaolin"))
        assertTrue(
            engine.tickYear(character, catalog, SeededRNG(3L)).effects.moves
                .all { it.kind == SectMoveKind.LIE_LOW }
        )
    }

    @Test
    fun `cooldowns block a repeat move next year`() {
        var character = seeded()
        character = modifyAgent(character, "sect_azure_cloud") {
            strongDoctrine(it).copy(power = 30, stability = 90, wealth = 90)
        }
        character = freeze(
            character,
            mapOf("sect_azure_cloud" to setOf(SectMoveKind.RECRUIT))
        )
        val first = engine.tickYear(character, catalog, SeededRNG(5L))
        val azure = agentOf(first.character, "sect_azure_cloud")
        assertEquals(SectMoveKind.RECRUIT.name, azure.lastMove)
        assertEquals(
            character.currentAge + AiTuning.SECT_MOVE_COOLDOWN_YEARS,
            azure.moveCooldowns[SectMoveKind.RECRUIT.name]
        )
        assertTrue("sect_azure_cloud" in first.effects.recruitmentOpen)

        val nextYear = freeze(
            first.character.copy(currentAge = character.currentAge + 1),
            mapOf("sect_azure_cloud" to setOf(SectMoveKind.RECRUIT))
        )
        val second = engine.tickYear(nextYear, catalog, SeededRNG(6L))
        assertEquals(
            SectMoveKind.LIE_LOW,
            second.effects.moves.first { it.sectId == "sect_azure_cloud" }.kind
        )
    }

    // -------------------------------------------------------------------- war

    @Test
    fun `ongoing war resolves by power and shifts influence wealth stability`() {
        var character = seeded()
        character = modifyAgent(character, "sect_shaolin") {
            it.copy(power = 95, influence = 90, wealth = 90, stability = 90)
        }
        character = modifyAgent(character, "sect_tang") {
            it.copy(power = 10, influence = 10, wealth = 50, stability = 90)
        }
        character = freeze(setDiplomacy(character, "sect_shaolin", "sect_tang", -80))
        val result = engine.tickYear(character, catalog, SeededRNG(9L))
        val shaolin = agentOf(result.character, "sect_shaolin")
        val tang = agentOf(result.character, "sect_tang")
        // Power gap (95 vs 10) beats any roll: shaolin wins the campaign.
        assertEquals(94, shaolin.influence)
        assertEquals(93, shaolin.wealth)
        assertEquals(6, tang.influence)
        assertEquals(46, tang.wealth)
        assertTrue(tang.power < 10)
        // Diplomacy deepens past the war threshold; roads grow unsafe.
        assertTrue(
            engine.diplomacyBetween(
                result.character.expansion.ai.diplomacy, "sect_shaolin", "sect_tang"
            ) <= AiTuning.DIPLOMACY_WAR_THRESHOLD
        )
        assertTrue(result.effects.regionSafetyDelta < 0)
        assertTrue(result.effects.priceDeltaPercent > 0)
        val war = result.effects.chronicle.single()
        assertEquals("SECT_WAR", war.kind)
        assertEquals(3, war.importance)
        assertTrue(war.textEn.isNotBlank() && war.textAr.isNotBlank() && war.textZh.isNotBlank())
        assertEquals(war, result.effects.surfaced)
    }

    @Test
    fun `aggressive sect declares war on a hostile rival`() {
        var character = seeded()
        character = modifyAgent(character, "sect_tang") {
            strongDoctrine(it).copy(aggression = 95, power = 80, stability = 90, wealth = 90)
        }
        character = modifyAgent(character, "sect_shaolin") {
            it.copy(power = 40, stability = 90)
        }
        character = freeze(
            character,
            mapOf("sect_tang" to setOf(SectMoveKind.DECLARE_WAR))
        )
        val result = engine.tickYear(character, catalog, SeededRNG(13L))
        val move = result.effects.moves.first { it.sectId == "sect_tang" }
        assertEquals(SectMoveKind.DECLARE_WAR, move.kind)
        assertTrue(
            engine.diplomacyBetween(
                result.character.expansion.ai.diplomacy, "sect_tang", move.targetId
            ) <= AiTuning.DIPLOMACY_WAR_THRESHOLD
        )
        assertTrue(result.effects.chronicle.any { it.kind == "SECT_WAR_DECLARED" })
        assertEquals(
            character.currentAge + AiTuning.SECT_WAR_COOLDOWN_YEARS,
            agentOf(result.character, "sect_tang")
                .moveCooldowns[SectMoveKind.DECLARE_WAR.name]
        )
    }

    @Test
    fun `exhausted sect makes peace and diplomacy rebounds`() {
        var character = seeded()
        character = modifyAgent(character, "sect_shaolin") {
            strongDoctrine(it).copy(stability = 20, wealth = 20, power = 50)
        }
        character = modifyAgent(character, "sect_tang") {
            it.copy(stability = 90, power = 50)
        }
        character = setDiplomacy(character, "sect_shaolin", "sect_tang", -85)
        character = freeze(
            character,
            mapOf("sect_shaolin" to setOf(SectMoveKind.MAKE_PEACE))
        )
        val result = engine.tickYear(character, catalog, SeededRNG(17L))
        assertEquals(
            SectMoveKind.MAKE_PEACE,
            result.effects.moves.first { it.sectId == "sect_shaolin" }.kind
        )
        assertTrue(
            engine.diplomacyBetween(
                result.character.expansion.ai.diplomacy, "sect_shaolin", "sect_tang"
            ) > AiTuning.DIPLOMACY_WAR_THRESHOLD
        )
        assertTrue(result.effects.chronicle.any { it.kind == "SECT_PEACE" })
    }

    // ----------------------------------------------------------- player-facing

    @Test
    fun `attentive sect courts a famous player and standing is applied once`() {
        var character = seeded(hero(reputation = 80))
        character = modifyAgent(character, "sect_azure_cloud") {
            strongDoctrine(it).copy(playerAttention = 90, stability = 90, wealth = 90)
        }
        character = freeze(
            character,
            mapOf("sect_azure_cloud" to setOf(SectMoveKind.COURT_PLAYER))
        )
        val result = engine.tickYear(character, catalog, SeededRNG(19L))
        assertEquals(
            SectMoveKind.COURT_PLAYER,
            result.effects.moves.first { it.sectId == "sect_azure_cloud" }.kind
        )
        assertEquals(6, result.effects.standingDeltas["sect_azure_cloud"])
        // Applied via LivingWorldEngine exactly once, with memory text.
        val standing = result.character.expansion.livingWorld.sectStandings
            .first { it.sectId == "sect_azure_cloud" }
        assertEquals(6, standing.standing)
        assertTrue(standing.memoryEn.isNotBlank() && standing.memoryAr.isNotBlank())
        assertTrue("sect_azure_cloud" in result.effects.recruitmentOpen)
        // Attention is spent, so courting cannot spam every year.
        assertTrue(agentOf(result.character, "sect_azure_cloud").playerAttention < 90)
    }

    @Test
    fun `attentive sect sanctions a player it holds a grudge against`() {
        var character = seeded(
            hero(karma = -50, standings = listOf(SectStanding("sect_tang", -40)))
        )
        character = modifyAgent(character, "sect_tang") {
            strongDoctrine(it).copy(playerAttention = 90, stability = 90, wealth = 90)
        }
        character = freeze(
            character,
            mapOf("sect_tang" to setOf(SectMoveKind.SANCTION_PLAYER))
        )
        val result = engine.tickYear(character, catalog, SeededRNG(23L))
        assertEquals(
            SectMoveKind.SANCTION_PLAYER,
            result.effects.moves.first { it.sectId == "sect_tang" }.kind
        )
        assertEquals(-8, result.effects.standingDeltas["sect_tang"])
        assertEquals(
            -48,
            result.character.expansion.livingWorld.sectStandings
                .first { it.sectId == "sect_tang" }.standing
        )
    }

    // ------------------------------------------------------------------ soak

    @Test
    fun `forty years stay clamped, capped, varied and salient-bounded`() {
        var character = seeded(hero(reputation = 65))
        val kindsSeen = mutableSetOf<SectMoveKind>()
        repeat(40) { year ->
            val beforeLog = character.lifeLog.size
            val result = engine.tickYear(
                character, catalog, SeededRNG(1000L + year)
            )
            character = result.character.copy(currentAge = character.currentAge + 1)
            kindsSeen += result.effects.moves.map { it.kind }
            assertEquals(9, result.effects.moves.size)
            assertTrue(result.character.lifeLog.size <= beforeLog + 1)
            assertTrue(result.effects.standingDeltas.values.all { it in -10..10 })
            assertTrue(result.effects.regionSafetyDelta in -10..10)
            assertTrue(result.effects.priceDeltaPercent in -10..15)
            val ai = result.character.expansion.ai
            assertEquals(9, ai.sectAgents.size)
            assertTrue(ai.chronicle.size <= AiTuning.MAX_CHRONICLE)
            assertTrue(ai.diplomacy.values.all { it in -100..100 })
            assertTrue(ai.diplomacy.keys.all { key ->
                val (x, y) = key.split("|"); x < y
            })
            for (agent in ai.sectAgents) {
                assertTrue(
                    listOf(agent.power, agent.wealth, agent.aggression,
                        agent.stability, agent.influence, agent.playerAttention)
                        .all { it in 0..100 }
                )
            }
            for (entry in result.effects.chronicle) {
                assertTrue(entry.textEn.isNotBlank())
                assertTrue(entry.textAr.isNotBlank())
                assertTrue(entry.textZh.isNotBlank())
                val en = entry.textEn.lowercase()
                assertTrue("god" !in en && "deity" !in en && "إله" !in entry.textAr)
            }
        }
        assertTrue("expected varied sect moves, saw $kindsSeen", kindsSeen.size >= 6)
    }

    @Test
    fun `empty catalog and dead character are untouched`() {
        val character = hero()
        val empty = engine.tickYear(character, emptyList(), SeededRNG(1L))
        assertEquals(character, empty.character)
        assertTrue(empty.effects.moves.isEmpty())

        val dead = seeded().copy(isAlive = false)
        val result = engine.tickYear(dead, catalog, SeededRNG(1L))
        assertEquals(dead, result.character)
        assertTrue(result.effects.moves.isEmpty())
        assertEquals(character, engine.ensureSeeded(character, emptyList(), SeededRNG(1L)))
    }
}
