package com.example.domain.engine

import com.example.data.model.AiCoreState
import com.example.data.model.Audience
import com.example.data.model.Character
import com.example.data.model.ChronicleEntry
import com.example.data.model.DeedKind
import com.example.data.model.DeedRecord
import com.example.data.model.EventConsequences
import com.example.data.model.FactionReputation
import com.example.data.model.Gender
import com.example.data.model.LivingWorldState
import com.example.data.model.NpcActionKind
import com.example.data.model.NpcAgentState
import com.example.data.model.Rumor
import com.example.data.model.ScheduledConsequence
import com.example.data.model.Stats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConsequenceLedgerEngineTest {

    private fun hero(
        age: Int = 20,
        ai: AiCoreState = AiCoreState(),
        livingWorld: LivingWorldState = LivingWorldState(),
        sectId: String? = null
    ): Character = Character(
        id = "test", name = "بطل الاختبار", gender = Gender.MALE,
        birthYear = 1042, currentAge = age, seed = 42L,
        stats = Stats(reputation = 40), sectId = sectId
    ).let {
        it.copy(
            expansion = it.expansion.copy(ai = ai, livingWorld = livingWorld)
        )
    }

    private fun Character.aged(years: Int = 1) = copy(currentAge = currentAge + years)

    @Test
    fun `witnessed rescue reaches early audiences, projects reputation, schedules repaid kindness`() {
        val fx = ConsequenceLedgerEngine.recordDeed(
            hero(sectId = "sect_a"), DeedKind.RESCUE, severity = 80, valence = 80,
            targetId = "npc_saved", witnessIds = listOf("npc_b", "npc_a", "npc_a"),
            rng = SeededRNG(7L)
        )
        val deed = fx.deed!!
        assertEquals(listOf("npc_a", "npc_b"), deed.witnessIds)
        // Spread 12 + 20 + 4 = 36: local, sect, family — not yet merchants.
        assertEquals(
            listOf(Audience.LOCAL_CITY, Audience.PLAYER_SECT, Audience.FAMILY),
            fx.newlyReachedAudiences
        )
        val ai = fx.character.expansion.ai
        assertEquals(1, ai.deeds.size)
        assertTrue((ai.audienceReputation[Audience.LOCAL_CITY.name] ?: 0) > 0)
        assertTrue(fx.character.expansion.factionReputation.local > 0)
        assertTrue(fx.character.expansion.factionReputation.jianghu > 0) // half of sect
        val repaid = fx.newlyScheduled.single {
            it.kind == ConsequenceLedgerEngine.CONSEQUENCE_REPAID
        }
        assertEquals("npc_saved", repaid.actorId)
        assertTrue(repaid.dueAge - 20 in 10..20)
        // Grave deed enters the chronicle trilingually.
        val entry = fx.chronicleEntries.single()
        assertTrue(entry.textEn.isNotBlank() && entry.textAr.isNotBlank() && entry.textZh.isNotBlank())
        assertEquals(3, entry.importance)
        assertEquals(deed.id, entry.deedId)
    }

    @Test
    fun `secret murder moves nothing public until it leaks`() {
        val fx = ConsequenceLedgerEngine.recordDeed(
            hero(), DeedKind.MURDER, severity = 90, valence = -90,
            targetId = "npc_victim", witnessIds = listOf("npc_w1", "npc_w2"),
            visibility = ConsequenceLedgerEngine.VISIBILITY_SECRET,
            rng = SeededRNG(11L)
        )
        assertTrue(fx.newlyReachedAudiences.isEmpty())
        assertTrue(fx.audienceDeltas.isEmpty())
        assertTrue(fx.character.expansion.ai.audienceReputation.isEmpty())
        assertEquals(FactionReputation(), fx.character.expansion.factionReputation)
        // Private revenge is scheduled at once; public court/legend are not.
        val kinds = fx.newlyScheduled.map { it.kind }.toSet()
        assertTrue(ConsequenceLedgerEngine.CONSEQUENCE_REVENGE in kinds)
        assertFalse(ConsequenceLedgerEngine.CONSEQUENCE_COURT in kinds)
        assertFalse(ConsequenceLedgerEngine.CONSEQUENCE_LEGEND in kinds)
        val revenge = fx.newlyScheduled.single {
            it.kind == ConsequenceLedgerEngine.CONSEQUENCE_REVENGE
        }
        assertEquals("kin_of_npc_victim", revenge.actorId)
        assertTrue(revenge.dueAge - 20 in 2..10)

        // Tick yearly until the leak roll lands; reputation only moves then.
        var character = fx.character
        var leaked: AiLedgerEffects? = null
        for (year in 1..200) {
            character = character.aged()
            val tick = ConsequenceLedgerEngine.tickYear(character, SeededRNG(11L))
            character = tick.character
            if (tick.leakedDeedIds.isNotEmpty()) {
                leaked = tick
                break
            }
            assertTrue(character.expansion.ai.audienceReputation.isEmpty())
        }
        assertNotNull("secret deed should leak within 200 years", leaked)
        assertTrue(
            (character.expansion.ai.audienceReputation[Audience.LOCAL_CITY.name] ?: 0) < 0
        )
        // Court + legend are scheduled from the leak, in their bands.
        val scheduled = character.expansion.ai.scheduled
        val court = scheduled.single { it.kind == ConsequenceLedgerEngine.CONSEQUENCE_COURT }
        assertTrue(court.dueAge - court.createdAge in 1..5)
        val legend = scheduled.single { it.kind == ConsequenceLedgerEngine.CONSEQUENCE_LEGEND }
        assertTrue(legend.dueAge - legend.createdAge in 5..15)
        assertTrue(leaked!!.chronicleEntries.any { it.kind == "DEED_LEAKED" })
    }

    @Test
    fun `propagation reaches audiences in order and seeds gossip and rumor exactly once`() {
        val fx = ConsequenceLedgerEngine.recordDeed(
            hero(), DeedKind.DUEL_WIN, severity = 90, valence = 70,
            witnessIds = listOf("npc_a"), rng = SeededRNG(3L)
        )
        var character = fx.character
        val reachedOrder = fx.newlyReachedAudiences.toMutableList()
        var gossip: AiLedgerEffects? = null
        for (year in 1..8) {
            character = character.aged()
            val tick = ConsequenceLedgerEngine.tickYear(character, SeededRNG(3L))
            character = tick.character
            reachedOrder += tick.newlyReachedAudiences
            if (tick.gossipSeeds.isNotEmpty()) {
                assertNull("gossip seeded twice", gossip)
                gossip = tick
            }
        }
        // Order is the fixed propagation order (no sect context here).
        val expectedOrder = ConsequenceLedgerEngine.AUDIENCE_ORDER.map { it.first }
            .filter { it != Audience.PLAYER_SECT }
        assertEquals(expectedOrder, reachedOrder)
        assertNotNull(gossip)
        val deed = character.expansion.ai.deeds.single()
        assertEquals("ai_gossip_test_${deed.id}", gossip!!.gossipSeed!!.id)
        assertEquals(deed.gossipId, gossip.gossipSeed!!.id)
        assertTrue(gossip.gossipSeed!!.contentAr.isNotBlank())
        // Rumor seed respects living-world crisis thresholds.
        val rumor = gossip.rumorSeed!!
        assertEquals("ai_rumor_${deed.id}", rumor.id)
        assertTrue(rumor.spread < 70 && rumor.distortion < 45)
        assertEquals(
            1,
            character.expansion.livingWorld.rumors.count { it.id == rumor.id }
        )
        // Jianghu loves a duel win.
        assertTrue(
            (character.expansion.ai.audienceReputation[Audience.JIANGHU.name] ?: 0) > 0
        )
        assertTrue(character.expansion.factionReputation.jianghu > 0)
    }

    @Test
    fun `rumor seed respects the living world rumor cap`() {
        val full = LivingWorldState(
            rumors = (1..LivingWorldState.MAX_RUMORS).map {
                Rumor(id = "rumor_$it", topicId = "t$it", bornAge = 18)
            }
        )
        val fx = ConsequenceLedgerEngine.recordDeed(
            hero(livingWorld = full), DeedKind.RESCUE, severity = 90, valence = 80,
            targetId = "npc_saved", rng = SeededRNG(5L)
        )
        var character = fx.character
        var sawGossip = false
        for (year in 1..6) {
            character = character.aged()
            val tick = ConsequenceLedgerEngine.tickYear(character, SeededRNG(5L))
            character = tick.character
            if (tick.gossipSeeds.isNotEmpty()) {
                sawGossip = true
                assertTrue(tick.rumorSeeds.isEmpty())
            }
        }
        assertTrue(sawGossip)
        assertEquals(
            LivingWorldState.MAX_RUMORS,
            character.expansion.livingWorld.rumors.size
        )
    }

    @Test
    fun `sensitivity matrix inverts approval for unorthodox and underworld`() {
        assertTrue(
            ConsequenceLedgerEngine.audienceDelta(
                DeedKind.CRIME, 80, -80, Audience.RIGHTEOUS_SECTS
            ) < 0
        )
        assertTrue(
            ConsequenceLedgerEngine.audienceDelta(
                DeedKind.CRIME, 80, -80, Audience.IMPERIAL_COURT
            ) < 0
        )
        assertTrue(
            ConsequenceLedgerEngine.audienceDelta(
                DeedKind.CRIME, 80, -80, Audience.UNORTHODOX_SECTS
            ) > 0
        )
        assertTrue(
            ConsequenceLedgerEngine.audienceDelta(
                DeedKind.CRIME, 80, -80, Audience.UNDERWORLD
            ) > 0
        )
        // Projection: underworld approval lands in hiddenSecret.
        val projected = ConsequenceLedgerEngine.projectAudienceDeltas(
            FactionReputation(),
            mapOf(Audience.UNDERWORLD.name to 12, Audience.MERCHANTS.name to -6)
        )
        assertEquals(12, projected.hiddenSecret)
        assertEquals(-6, projected.merchantsFamilies)
    }

    @Test
    fun `delay bands for sanction and court`() {
        val defiance = ConsequenceLedgerEngine.recordDeed(
            hero(sectId = "sect_a"), DeedKind.SECT_DEFIANCE,
            severity = 70, valence = -60, rng = SeededRNG(9L)
        )
        val sanction = defiance.newlyScheduled.single {
            it.kind == ConsequenceLedgerEngine.CONSEQUENCE_SANCTION
        }
        assertEquals("sect_a", sanction.actorId)
        assertTrue(sanction.dueAge - 20 in 1..3)

        // Witnessed crime: an unwitnessed one would be SECRET and the
        // court summons would only schedule after it leaks.
        val crime = ConsequenceLedgerEngine.recordDeed(
            hero(), DeedKind.CRIME, severity = 60, valence = -70,
            witnessIds = listOf("npc_witness"), rng = SeededRNG(9L)
        )
        val court = crime.newlyScheduled.single {
            it.kind == ConsequenceLedgerEngine.CONSEQUENCE_COURT
        }
        assertTrue(court.dueAge - 20 in 1..5)
    }

    @Test
    fun `due consequences fire once, overflow defers, deferral cap forces firing, dead actor mutates`() {
        fun cons(id: String, deferrals: Int, actor: String = "npc_x") =
            ScheduledConsequence(
                id = id, deedId = "deed_1", kind = ConsequenceLedgerEngine.CONSEQUENCE_REVENGE,
                actorId = actor, dueAge = 20, createdAge = 15, deferrals = deferrals
            )
        val ai = AiCoreState(
            scheduled = listOf(
                cons("cons_a", deferrals = 0),
                cons("cons_b", deferrals = 0),
                cons("cons_c", deferrals = AiTuning.CONSEQUENCE_MAX_DEFERRALS, actor = "npc_dead")
            )
        )
        val tick = ConsequenceLedgerEngine.tickYear(
            hero(ai = ai), SeededRNG(1L),
            deadActorIds = setOf("npc_dead"), maxDueToFire = 1
        )
        // One by budget + the capped one forced past the budget.
        assertEquals(listOf("cons_a", "cons_c"), tick.dueConsequences.map { it.id })
        assertEquals(
            "REVENGE_VISIT_BY_KIN",
            tick.dueConsequences.single { it.id == "cons_c" }.kind
        )
        val stored = tick.character.expansion.ai.scheduled.associateBy { it.id }
        assertTrue(stored.getValue("cons_a").fired)
        assertTrue(stored.getValue("cons_c").fired)
        assertFalse(stored.getValue("cons_b").fired)
        assertEquals(21, stored.getValue("cons_b").dueAge)
        assertEquals(1, stored.getValue("cons_b").deferrals)

        // Fired-once: next year only the deferred one can fire.
        val next = ConsequenceLedgerEngine.tickYear(
            tick.character.aged(), SeededRNG(1L), maxDueToFire = 5
        )
        assertEquals(listOf("cons_b"), next.dueConsequences.map { it.id })

        // Manual deferral respects the cap.
        val capped = hero(
            ai = AiCoreState(
                scheduled = listOf(
                    cons("cons_c", deferrals = AiTuning.CONSEQUENCE_MAX_DEFERRALS)
                )
            )
        )
        val refused = ConsequenceLedgerEngine.deferConsequence(capped, "cons_c")
        assertEquals(capped, refused.character)
        val allowed = ConsequenceLedgerEngine.deferConsequence(
            hero(ai = AiCoreState(scheduled = listOf(cons("cons_a", 0)))),
            "cons_a", years = 2
        )
        val deferred = allowed.character.expansion.ai.scheduled.single()
        assertEquals(22, deferred.dueAge)
        assertEquals(1, deferred.deferrals)
    }

    @Test
    fun `classify infers deeds from consequence deltas and ignores trivia`() {
        val crime = ConsequenceLedgerEngine.classify(
            EventConsequences(karma = -6, reputation = 4, bountyDelta = 1500, prisonYears = 1)
        )!!
        assertEquals(DeedKind.CRIME, crime.kind)
        assertTrue(crime.severity >= 60)
        assertTrue(crime.valence <= -20)

        val generosity = ConsequenceLedgerEngine.classify(
            EventConsequences(karma = 6, wealth = -300, reputation = 3)
        )!!
        assertEquals(DeedKind.GENEROSITY, generosity.kind)
        assertTrue(generosity.valence > 0)

        val duel = ConsequenceLedgerEngine.classify(
            EventConsequences(reputation = 6, karma = 1), category = "COMBAT"
        )!!
        assertEquals(DeedKind.DUEL_WIN, duel.kind)

        assertNull(ConsequenceLedgerEngine.classify(EventConsequences(karma = 1, reputation = 1)))
        assertNull(
            ConsequenceLedgerEngine.recordClassified(
                hero(), EventConsequences(karma = 1), rng = SeededRNG(2L)
            )
        )
        val recorded = ConsequenceLedgerEngine.recordClassified(
            hero(), EventConsequences(karma = -8, bountyDelta = 800),
            targetId = "npc_victim", rng = SeededRNG(2L)
        )!!
        assertEquals(DeedKind.CRIME, recorded.deed!!.kind)
        // No witnesses: the classified crime is SECRET until it leaks.
        assertEquals(
            ConsequenceLedgerEngine.VISIBILITY_SECRET,
            recorded.deed!!.visibility
        )
        assertTrue(recorded.chronicleEntries.isEmpty())
    }

    @Test
    fun `ledger prune is bounded and importance weighted`() {
        val deeds = (1..50).map { i ->
            DeedRecord(
                id = "deed_$i", kind = DeedKind.HELP, age = 10,
                severity = i, valence = i, spread = 50, settled = i <= 10
            )
        }
        val pruned = ConsequenceLedgerEngine.pruneDeeds(deeds, currentAge = 20)
        assertEquals(AiTuning.MAX_DEEDS, pruned.size)
        assertTrue(pruned.any { it.id == "deed_50" })
        assertFalse(pruned.any { it.id == "deed_1" })

        // Settled and long past are forgotten even under the cap;
        // a pending consequence protects its deed.
        val old = listOf(
            DeedRecord(id = "old_settled", age = 10, severity = 90, settled = true),
            DeedRecord(id = "old_pending", age = 10, severity = 90, settled = true),
            DeedRecord(id = "fresh", age = 39, severity = 10)
        )
        val kept = ConsequenceLedgerEngine.pruneDeeds(
            old, currentAge = 40, pendingDeedIds = setOf("old_pending")
        )
        assertEquals(listOf("old_pending", "fresh"), kept.map { it.id })
    }

    @Test
    fun `chronicle prune keeps importance first at cap 80 and append dedupes`() {
        val entries = (1..90).map { i ->
            ChronicleEntry(
                age = i, kind = "DEED", deedId = "deed_$i",
                textEn = "entry $i", textAr = "سطر $i", textZh = "记$i",
                importance = if (i <= 10) 3 else 1
            )
        }
        val pruned = ChronicleEngine.prune(entries)
        assertEquals(AiTuning.MAX_CHRONICLE, pruned.size)
        // All ten importance-3 lines survive; oldest trivia goes first.
        assertEquals(10, pruned.count { it.importance == 3 })
        assertFalse(pruned.any { it.deedId == "deed_11" })
        assertTrue(pruned.any { it.deedId == "deed_90" })
        assertEquals(pruned.map { it.age }.sorted(), pruned.map { it.age })

        val entry = entries.first()
        val once = ChronicleEngine.appendEntry(emptyList(), entry)
        val twice = ChronicleEngine.appendEntry(once, entry)
        assertEquals(once, twice)
    }

    @Test
    fun `hinted intentions rank hostile first and expire`() {
        val ai = AiCoreState(
            npcAgents = listOf(
                NpcAgentState(
                    npcId = "npc_friend", intent = NpcActionKind.GIFT.name,
                    intentSinceAge = 20
                ),
                NpcAgentState(
                    npcId = "npc_foe", intent = NpcActionKind.REVENGE.name,
                    intentSinceAge = 19
                ),
                NpcAgentState(
                    npcId = "npc_stale", intent = NpcActionKind.REVENGE.name,
                    intentSinceAge = 10
                ),
                NpcAgentState(npcId = "npc_quiet")
            )
        )
        val hints = ChronicleEngine.hintedIntentions(hero(ai = ai))
        assertEquals(listOf("npc_foe", "npc_friend"), hints.map { it.actorId })
        assertEquals(3, hints.first().importance)
        assertTrue(hints.all { it.textAr.isNotBlank() && it.textZh.isNotBlank() })
    }

    @Test
    fun `deterministic and fork only rng`() {
        val rngA = SeededRNG(99L)
        val first = ConsequenceLedgerEngine.recordDeed(
            hero(), DeedKind.MURDER, severity = 85, valence = -85,
            targetId = "npc_victim", rng = rngA
        )
        val second = ConsequenceLedgerEngine.recordDeed(
            hero(), DeedKind.MURDER, severity = 85, valence = -85,
            targetId = "npc_victim", rng = SeededRNG(99L)
        )
        assertEquals(first.character, second.character)
        assertEquals(first.newlyScheduled, second.newlyScheduled)
        // The caller's stream was never advanced: only forks were used.
        assertEquals(SeededRNG(99L).nextInt(0..1_000_000), rngA.nextInt(0..1_000_000))
    }
}
