package com.example.domain.engine

import com.example.data.model.ActionPointState
import com.example.data.model.AiCoreState
import com.example.data.model.Audience
import com.example.data.model.Character
import com.example.data.model.CrimeCase
import com.example.data.model.DeedKind
import com.example.data.model.DeedRecord
import com.example.data.model.Gender
import com.example.data.model.Location
import com.example.data.model.MarketState
import com.example.data.model.RegionId
import com.example.data.model.Stats
import com.example.data.model.TerritoryState
import com.example.data.model.WantedRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Phase 2 law engine: regional heat, secret/leak, statute, bribe,
 * safe haven, investigation -> LAW_ARREST, legacy bounty mirror,
 * prison, caps, determinism.
 */
class LawAndWantedEngineTest {

    private fun hero(
        age: Int = 30,
        region: RegionId = RegionId.CENTRAL_PLAINS,
        ai: AiCoreState = AiCoreState(),
        bounty: Long = 0L,
        wealth: Long = 5000L,
        smarts: Int = 50,
        prisonYearsLeft: Int = 0
    ): Character {
        val base = Character(
            id = "law_hero", name = "بطل القانون", gender = Gender.MALE,
            birthYear = 1000, currentAge = age, maxAge = 200, seed = 99L,
            stats = Stats(health = 100, wealth = wealth, smarts = smarts),
            location = Location(region = region),
            bounty = bounty,
            prisonYearsLeft = prisonYearsLeft
        )
        return base.copy(expansion = base.expansion.copy(ai = ai))
    }

    private fun deed(
        id: String = "deed_1",
        kind: DeedKind = DeedKind.CRIME,
        severity: Int = 60,
        witnesses: List<String> = listOf("npc_1", "npc_2"),
        visibility: String = "WITNESSED",
        regionId: String = "CENTRAL_PLAINS",
        sectId: String = "",
        spread: Int = 30,
        age: Int = 30
    ): DeedRecord = DeedRecord(
        id = id, kind = kind, age = age, severity = severity, valence = -60,
        witnessIds = witnesses, sectId = sectId, regionId = regionId,
        spread = spread, actorId = "player", visibility = visibility
    )

    private fun record(
        region: String = "CENTRAL_PLAINS",
        authority: String = "IMPERIAL_WATCH",
        heat: Int = 50,
        evidence: Int = 50,
        investigation: Int = 0,
        bountySilver: Long = heat * 12L
    ): WantedRecord = WantedRecord(
        regionId = region, authorityId = authority, heat = heat,
        bountySilver = bountySilver, evidence = evidence,
        investigation = investigation, lastCrimeAge = 29, statuteAge = -1
    )

    @Test
    fun witnessedCrimeRaisesHeatOnlyInItsRegion() {
        val after = LawAndWantedEngine.onDeed(hero(), deed())
        // severity 60 / 2 = 30 heat, evidence 30 + 10*2 witnesses.
        assertEquals(30, LawAndWantedEngine.heatIn(after, "CENTRAL_PLAINS"))
        assertEquals(0, LawAndWantedEngine.heatIn(after, "DESERTS"))
        assertEquals(0, LawAndWantedEngine.heatIn(after, "COASTS"))
        val wanted = after.expansion.ai.wanted.single()
        assertEquals(50, wanted.evidence)
        assertEquals(360L, wanted.bountySilver)
        val case = after.expansion.ai.crimeCases.single()
        assertEquals(50, case.evidence)
        assertEquals(2, case.witnessCount)
        assertEquals(42, case.statuteAge) // major band: 30 + 12
        // Mirror syncs the legacy field.
        assertEquals(360L, LawAndWantedEngine.syncLegacyBounty(after).bounty)
    }

    @Test
    fun absoluteLawStrictnessBendsDecayAndInvestigation() {
        fun withTerritory(
            controller: String,
            contestedBy: String,
            lawStrictness: Int
        ): Character = hero(
            ai = AiCoreState(
                wanted = listOf(
                    record(heat = 50, evidence = 50, investigation = 10)
                ),
                territories = listOf(
                    TerritoryState(
                        regionId = "CENTRAL_PLAINS",
                        controllerSectId = controller,
                        control = if (controller.isEmpty()) 0 else 60,
                        contestedBySectId = contestedBy,
                        lawStrictness = lawStrictness
                    )
                )
            ),
            bounty = 600L
        )
        // Strict contested region: pressure (90-50)/10 = +4.
        val (strict, _) = LawAndWantedEngine.tickYear(
            withTerritory("sect_a", "sect_b", 90), SeededRNG(7L)
        )
        // Unclaimed lax region: pressure (20-50)/10 = -3.
        val (lax, _) = LawAndWantedEngine.tickYear(
            withTerritory("", "", 20), SeededRNG(7L)
        )
        val strictRecord = strict.expansion.ai.wanted.single()
        val laxRecord = lax.expansion.ai.wanted.single()
        // Heat cools slower under strict law, faster where lax.
        assertEquals(49, strictRecord.heat)
        assertEquals(45, laxRecord.heat)
        // Investigation closes in faster under strict law.
        assertTrue(
            strictRecord.investigation > laxRecord.investigation
        )
    }

    @Test
    fun sectContextAlsoOpensSectLawRecord() {
        val after = LawAndWantedEngine.onDeed(
            hero(), deed(sectId = "sect_shaolin")
        )
        val authorities = after.expansion.ai.wanted.map { it.authorityId }.toSet()
        assertEquals(setOf("IMPERIAL_WATCH", "sect_shaolin"), authorities)
        assertTrue(after.expansion.ai.wanted.all { it.heat == 30 })
    }

    @Test
    fun minorAndNonCriminalDeedsOpenNoCase() {
        val minor = LawAndWantedEngine.onDeed(hero(), deed(severity = 24))
        assertTrue(minor.expansion.ai.crimeCases.isEmpty())
        assertTrue(minor.expansion.ai.wanted.isEmpty())
        val kind = LawAndWantedEngine.onDeed(
            hero(), deed(kind = DeedKind.RESCUE, severity = 90)
        )
        assertTrue(kind.expansion.ai.crimeCases.isEmpty())
    }

    @Test
    fun onDeedDedupesByDeedId() {
        val once = LawAndWantedEngine.onDeed(hero(), deed())
        val twice = LawAndWantedEngine.onDeed(once, deed())
        assertEquals(once, twice)
        assertEquals(1, twice.expansion.ai.crimeCases.size)
        assertEquals(30, LawAndWantedEngine.heatIn(twice, "CENTRAL_PLAINS"))
    }

    @Test
    fun secretCrimeHasNoHeatUntilItLeaks() {
        val secret = deed(
            witnesses = emptyList(), visibility = "SECRET", spread = 0
        )
        val after = LawAndWantedEngine.onDeed(hero(), secret)
        assertEquals(0, LawAndWantedEngine.heatIn(after, "CENTRAL_PLAINS"))
        assertEquals(0, after.expansion.ai.crimeCases.single().evidence)
        assertEquals(0, after.expansion.ai.wanted.single().evidence)

        // Still secret next year: tick changes nothing about the case.
        val stillSecret = after.copy(
            currentAge = 31,
            expansion = after.expansion.copy(
                ai = after.expansion.ai.copy(deeds = listOf(secret))
            )
        )
        val (tickedSecret, _) =
            LawAndWantedEngine.tickYear(stillSecret, SeededRNG(1L))
        assertEquals(0, LawAndWantedEngine.heatIn(tickedSecret, "CENTRAL_PLAINS"))
        assertEquals(0, tickedSecret.expansion.ai.crimeCases.single().evidence)

        // Ledger leaked it (RUMORED + spread): the tick activates it.
        val leaked = secret.copy(visibility = "RUMORED", spread = 40)
        val leakedChar = after.copy(
            currentAge = 32,
            expansion = after.expansion.copy(
                ai = after.expansion.ai.copy(deeds = listOf(leaked))
            )
        )
        val (ticked, effects) =
            LawAndWantedEngine.tickYear(leakedChar, SeededRNG(1L))
        assertTrue(ticked.expansion.ai.crimeCases.single().evidence > 0)
        // Heat 30 from the leak, minus 2 in-region decay.
        assertEquals(28, LawAndWantedEngine.heatIn(ticked, "CENTRAL_PLAINS"))
        assertTrue(effects.salientBeats.size <= 1)
    }

    @Test
    fun statuteBandsComeFromTuning() {
        fun statuteFor(severity: Int): Int =
            LawAndWantedEngine.onDeed(hero(), deed(severity = severity))
                .expansion.ai.crimeCases.single().statuteAge
        assertEquals(35, statuteFor(30)) // minor <40: +5
        assertEquals(42, statuteFor(50)) // major 40..69: +12
        assertEquals(55, statuteFor(80)) // grave >=70: +25
    }

    @Test
    fun statuteExpiryResolvesMinorButNotMajor() {
        val minorDeed = deed(id = "deed_minor", severity = 30)
        val majorDeed = deed(id = "deed_major", severity = 60)
        var character = LawAndWantedEngine.onDeed(hero(), minorDeed)
        character = LawAndWantedEngine.onDeed(character, majorDeed)
        character = character.copy(
            currentAge = 35,
            expansion = character.expansion.copy(
                ai = character.expansion.ai.copy(
                    deeds = listOf(minorDeed, majorDeed)
                )
            )
        )
        val (ticked, _) = LawAndWantedEngine.tickYear(character, SeededRNG(2L))
        val cases = ticked.expansion.ai.crimeCases.associateBy { it.deedId }
        assertTrue(cases.getValue("deed_minor").resolved)
        assertFalse(cases.getValue("deed_major").resolved)
    }

    @Test
    fun bribeClearsSmallBountyAtLegacyCost() {
        val character = hero(
            ai = AiCoreState(wanted = listOf(record(heat = 30, evidence = 60))),
            bounty = 360L, wealth = 1000L
        )
        val (after, code) = LawAndWantedEngine.bribe(character)
        assertEquals("BRIBE_CLEARED", code)
        assertEquals(820L, after.stats.wealth) // cost 360/2 = 180
        assertEquals(0, LawAndWantedEngine.heatIn(after, "CENTRAL_PLAINS"))
        assertEquals(0L, after.bounty)
        assertEquals(35, after.expansion.ai.wanted.single().evidence)
    }

    @Test
    fun bribeReducesLargeBountyByLegacyAmount() {
        val character = hero(
            ai = AiCoreState(wanted = listOf(record(heat = 80, evidence = 60))),
            bounty = 960L, wealth = 2000L
        )
        val (after, code) = LawAndWantedEngine.bribe(character)
        assertEquals("BRIBE_REDUCED", code)
        assertEquals(1550L, after.stats.wealth) // cost clamped to 450
        assertEquals(40, LawAndWantedEngine.heatIn(after, "CENTRAL_PLAINS"))
        assertEquals(510L, after.bounty) // 960 - 450
    }

    @Test
    fun bribeOnlyPartiallyLandsAtHighInvestigation() {
        val character = hero(
            ai = AiCoreState(
                wanted = listOf(
                    record(heat = 30, evidence = 60, investigation = 85)
                )
            ),
            bounty = 360L, wealth = 1000L
        )
        val (after, code) = LawAndWantedEngine.bribe(character)
        assertEquals("BRIBE_PARTIAL", code)
        // Would have cleared at bounty 360; partial never clears.
        assertEquals(15, LawAndWantedEngine.heatIn(after, "CENTRAL_PLAINS"))
        assertEquals(210L, after.bounty)
        assertEquals(75, after.expansion.ai.wanted.single().investigation)
        assertEquals(820L, after.stats.wealth)
    }

    @Test
    fun bribeInsufficientWealthIsNoOp() {
        val character = hero(
            ai = AiCoreState(wanted = listOf(record(heat = 30))),
            bounty = 360L, wealth = 100L
        )
        val (after, code) = LawAndWantedEngine.bribe(character)
        assertEquals("BRIBE_INSUFFICIENT:180", code)
        assertEquals(character, after)
    }

    @Test
    fun bribeNotWantedHereIsNoOp() {
        val character = hero(
            ai = AiCoreState(wanted = listOf(record(region = "DESERTS"))),
            bounty = 600L, wealth = 5000L
        )
        val (after, code) = LawAndWantedEngine.bribe(character)
        assertEquals("BRIBE_NOT_WANTED", code)
        assertEquals(character, after)
    }

    @Test
    fun fleeingToSafeHavenDecaysHeatFast() {
        val ai = AiCoreState(
            wanted = listOf(record(heat = 50)),
            markets = listOf(
                MarketState(regionId = "DESERTS", controllingSectId = "")
            )
        )
        val fled = hero(region = RegionId.DESERTS, ai = ai, bounty = 600L)
        assertEquals(0, LawAndWantedEngine.heatIn(fled, "DESERTS"))
        val (ticked, _) = LawAndWantedEngine.tickYear(fled, SeededRNG(3L))
        // Safe haven (unclaimed market, heat 0 there): -10.
        assertEquals(40, LawAndWantedEngine.heatIn(ticked, "CENTRAL_PLAINS"))
        assertEquals(480L, ticked.bounty)
    }

    @Test
    fun absentWithoutHavenDecaysSlowerAndUnderworldShelters() {
        val orthodoxMarket = MarketState(
            regionId = "DESERTS", controllingSectId = "sect_shaolin",
            routeSafety = 80
        )
        val base = AiCoreState(
            wanted = listOf(record(heat = 50)),
            markets = listOf(orthodoxMarket)
        )
        val fled = hero(region = RegionId.DESERTS, ai = base, bounty = 600L)
        val (ticked, _) = LawAndWantedEngine.tickYear(fled, SeededRNG(3L))
        assertEquals(44, LawAndWantedEngine.heatIn(ticked, "CENTRAL_PLAINS")) // -6

        val sheltered = hero(
            region = RegionId.DESERTS,
            ai = base.copy(
                audienceReputation = mapOf(Audience.UNDERWORLD.name to 30)
            ),
            bounty = 600L
        )
        val (tickedSheltered, _) =
            LawAndWantedEngine.tickYear(sheltered, SeededRNG(3L))
        assertEquals(
            40, LawAndWantedEngine.heatIn(tickedSheltered, "CENTRAL_PLAINS")
        ) // UNDERWORLD >= 30: -10 despite orthodox control
    }

    @Test
    fun inRegionDecayIsSlow() {
        val character = hero(
            ai = AiCoreState(wanted = listOf(record(heat = 50, evidence = 10))),
            bounty = 600L
        )
        val (ticked, _) = LawAndWantedEngine.tickYear(character, SeededRNG(3L))
        assertEquals(48, LawAndWantedEngine.heatIn(ticked, "CENTRAL_PLAINS"))
    }

    @Test
    fun safeHavenFlagIsDerivedAndCached() {
        val ai = AiCoreState(
            wanted = listOf(
                record(region = "DESERTS", heat = 0, evidence = 0, bountySilver = 0L)
            ),
            markets = listOf(
                MarketState(regionId = "DESERTS", controllingSectId = "sect_tang")
            )
        )
        val character = hero(ai = ai)
        val seeded = LawAndWantedEngine.ensureSeeded(character)
        // Unorthodox controlling sect + heat 0 -> haven flag cached.
        assertTrue(LawAndWantedEngine.isSafeHaven(seeded, "DESERTS"))
        assertFalse(LawAndWantedEngine.isSafeHaven(seeded, "COASTS"))
    }

    @Test
    fun investigationClosesInAndSchedulesLawArrestOnce() {
        val ai = AiCoreState(
            wanted = listOf(record(heat = 60, evidence = 90, investigation = 65)),
            markets = listOf(
                MarketState(regionId = "CENTRAL_PLAINS", routeSafety = 90)
            )
        )
        val character = hero(ai = ai, bounty = 720L)
        val (ticked, effects) = LawAndWantedEngine.tickYear(character, SeededRNG(4L))
        val wanted = ticked.expansion.ai.wanted.single()
        assertTrue(wanted.investigation >= 70)
        val arrests = ticked.expansion.ai.scheduled
            .filter { it.kind == LawAndWantedEngine.CONSEQUENCE_LAW_ARREST }
        assertEquals(1, arrests.size)
        assertEquals(31, arrests.single().dueAge)
        assertFalse(arrests.single().fired)
        assertEquals(1, effects.salientBeats.size)
        assertEquals(1, effects.gossipSeeds.size)

        // Next year: cooldown + pending dedupe keep it to one arrest.
        val (tickedAgain, _) = LawAndWantedEngine.tickYear(
            ticked.copy(currentAge = 31), SeededRNG(4L)
        )
        assertEquals(
            1,
            tickedAgain.expansion.ai.scheduled
                .count { it.kind == LawAndWantedEngine.CONSEQUENCE_LAW_ARREST }
        )
    }

    @Test
    fun investigationStaysColdWithoutEvidence() {
        val character = hero(
            ai = AiCoreState(
                wanted = listOf(record(heat = 60, evidence = 0, investigation = 40))
            ),
            bounty = 720L
        )
        val (ticked, _) = LawAndWantedEngine.tickYear(character, SeededRNG(4L))
        assertTrue(ticked.expansion.ai.wanted.single().investigation < 40)
        assertTrue(ticked.expansion.ai.scheduled.isEmpty())
    }

    @Test
    fun legacyBountySeedsOnceAndMirrorsThresholds() {
        val seeded150 = LawAndWantedEngine.ensureSeeded(hero(bounty = 150L))
        assertEquals(13, LawAndWantedEngine.heatIn(seeded150, "CENTRAL_PLAINS"))
        assertEquals(150L, LawAndWantedEngine.syncLegacyBounty(seeded150).bounty)
        // Idempotent: seeding again changes nothing.
        assertEquals(seeded150, LawAndWantedEngine.ensureSeeded(seeded150))

        val seeded800 = LawAndWantedEngine.ensureSeeded(hero(bounty = 800L))
        assertEquals(67, LawAndWantedEngine.heatIn(seeded800, "CENTRAL_PLAINS"))
        assertEquals(800L, LawAndWantedEngine.syncLegacyBounty(seeded800).bounty)

        // Heat-first records cross the same legacy thresholds.
        val heat13 = hero(
            ai = AiCoreState(wanted = listOf(record(heat = 13, evidence = 30))),
            bounty = 13L * LawAndWantedEngine.BOUNTY_PER_HEAT
        )
        assertTrue(LawAndWantedEngine.syncLegacyBounty(heat13).bounty >= 150L)
        val heat67 = hero(
            ai = AiCoreState(wanted = listOf(record(heat = 67, evidence = 60))),
            bounty = 67L * LawAndWantedEngine.BOUNTY_PER_HEAT
        )
        assertTrue(LawAndWantedEngine.syncLegacyBounty(heat67).bounty >= 800L)
    }

    @Test
    fun syncAbsorbsBountyDeltaInsteadOfErasingIt() {
        // EventEngine raised the field by 180 over the record's 120.
        val character = hero(
            ai = AiCoreState(wanted = listOf(record(heat = 10, evidence = 30))),
            bounty = 300L
        )
        val synced = LawAndWantedEngine.syncLegacyBounty(character)
        assertEquals(300L, synced.bounty)
        assertEquals(25, LawAndWantedEngine.heatIn(synced, "CENTRAL_PLAINS"))
        // Idempotent: no double counting on the second sync.
        assertEquals(synced, LawAndWantedEngine.syncLegacyBounty(synced))
    }

    @Test
    fun contractCrimeOpensCaseWithEvidence20() {
        val after = LawAndWantedEngine.onContractCrime(hero())
        val case = after.expansion.ai.crimeCases.single()
        assertEquals(20, case.evidence)
        assertEquals("CENTRAL_PLAINS", case.regionId)
        assertEquals(10, LawAndWantedEngine.heatIn(after, "CENTRAL_PLAINS"))
        val again = LawAndWantedEngine.onContractCrime(after)
        assertEquals(2, again.expansion.ai.crimeCases.size)
        assertEquals(20, LawAndWantedEngine.heatIn(again, "CENTRAL_PLAINS"))
    }

    @Test
    fun prisonPausesInvestigationDoublesDecayAndReleaseClears() {
        val ai = AiCoreState(
            wanted = listOf(record(heat = 60, evidence = 90, investigation = 60)),
            crimeCases = listOf(
                CrimeCase(
                    deedId = "deed_1", regionId = "CENTRAL_PLAINS",
                    authorityId = "IMPERIAL_WATCH", severity = 60,
                    evidence = 50, witnessCount = 2, openedAge = 29,
                    statuteAge = 41
                )
            )
        )
        val prisoner = hero(ai = ai, bounty = 720L, prisonYearsLeft = 2)
        val (served, _) = LawAndWantedEngine.tickYear(prisoner, SeededRNG(5L))
        val serving = served.expansion.ai.wanted.single()
        assertEquals("SERVING", serving.status)
        assertTrue(serving.investigation <= 60) // paused, not growing
        assertEquals(56, serving.heat) // in-region -2 doubled
        assertTrue(served.expansion.ai.scheduled.isEmpty())

        val released = served.copy(currentAge = 31, prisonYearsLeft = 0)
        val (free, _) = LawAndWantedEngine.tickYear(released, SeededRNG(5L))
        assertEquals(0, LawAndWantedEngine.heatIn(free, "CENTRAL_PLAINS"))
        assertEquals(0L, free.bounty)
        assertTrue(free.expansion.ai.crimeCases.single().resolved)
    }

    @Test
    fun graveCaseFloorsHeatWhileOpen() {
        val graveDeed = deed(
            id = "deed_grave", kind = DeedKind.MURDER, severity = 80
        )
        val ai = AiCoreState(
            wanted = listOf(record(heat = 26, evidence = 50)),
            crimeCases = listOf(
                CrimeCase(
                    deedId = "deed_grave", regionId = "CENTRAL_PLAINS",
                    authorityId = "IMPERIAL_WATCH", severity = 80,
                    evidence = 50, witnessCount = 2, openedAge = 29,
                    statuteAge = 54
                )
            ),
            deeds = listOf(graveDeed),
            markets = listOf(
                MarketState(regionId = "DESERTS", controllingSectId = "")
            )
        )
        val fled = hero(region = RegionId.DESERTS, ai = ai, bounty = 312L)
        val (ticked, _) = LawAndWantedEngine.tickYear(fled, SeededRNG(6L))
        // Haven decay -10: 26 -> 16. The grave floor (<= 12, decaying
        // with the statute) no longer pins heat at the old 25, so
        // flight cools below the patrol threshold over time.
        assertEquals(16, LawAndWantedEngine.heatIn(ticked, "CENTRAL_PLAINS"))
        assertTrue(LawAndWantedEngine.GRAVE_HEAT_FLOOR <= 12)

        // Years of haven flight: heat follows the decaying floor
        // down instead of being held at a fixed level.
        var cooled = ticked
        for (age in 31..40) {
            cooled = LawAndWantedEngine.tickYear(
                cooled.copy(currentAge = age), SeededRNG(6L)
            ).first
        }
        val cooledHeat = LawAndWantedEngine.heatIn(cooled, "CENTRAL_PLAINS")
        assertTrue("grave heat $cooledHeat after a decade fled", cooledHeat <= 8)
    }

    @Test
    fun capsHoldForWantedAndCases() {
        val manyWanted = (1..30).map { i ->
            record(authority = "sect_$i", heat = i, evidence = 10)
        }
        val manyCases = (1..20).map { i ->
            CrimeCase(
                deedId = "deed_$i", regionId = "CENTRAL_PLAINS",
                authorityId = "IMPERIAL_WATCH", severity = i,
                evidence = 10, openedAge = 20, statuteAge = 60
            )
        }
        val character = hero(
            ai = AiCoreState(wanted = manyWanted, crimeCases = manyCases),
            bounty = 240L
        )
        val (ticked, _) = LawAndWantedEngine.tickYear(character, SeededRNG(7L))
        assertEquals(
            AiTuning.MAX_WANTED_RECORDS, ticked.expansion.ai.wanted.size
        )
        assertEquals(
            AiTuning.MAX_CRIME_CASES, ticked.expansion.ai.crimeCases.size
        )
        // Highest heat survives the wanted cap.
        assertTrue(ticked.expansion.ai.wanted.any { it.heat >= 18 })
    }

    @Test
    fun tickIsDeterministic() {
        val ai = AiCoreState(
            wanted = listOf(
                record(heat = 60, evidence = 90, investigation = 65),
                record(region = "DESERTS", heat = 30, evidence = 40)
            ),
            markets = listOf(
                MarketState(regionId = "CENTRAL_PLAINS", routeSafety = 90)
            )
        )
        val character = hero(ai = ai, bounty = 720L)
        val first = LawAndWantedEngine.tickYear(character, SeededRNG(123L))
        val second = LawAndWantedEngine.tickYear(character, SeededRNG(123L))
        assertEquals(first, second)
    }

    @Test
    fun syncAppliesNegativeBountyDeltaInsteadOfErasingIt() {
        // EventEngine lowered the field by 240 (torn warrant); the
        // record still says 600. Sync must cut the record, not
        // restore the field.
        val case = CrimeCase(
            deedId = "deed_1", regionId = "CENTRAL_PLAINS",
            authorityId = "IMPERIAL_WATCH", severity = 60,
            evidence = 50, witnessCount = 2, openedAge = 29,
            statuteAge = 41
        )
        val character = hero(
            ai = AiCoreState(
                wanted = listOf(
                    record(heat = 50, evidence = 50, investigation = 40)
                ),
                crimeCases = listOf(case)
            ),
            bounty = 360L
        )
        val synced = LawAndWantedEngine.syncLegacyBounty(character)
        assertEquals(360L, synced.bounty)
        val wanted = synced.expansion.ai.wanted.single()
        assertEquals(360L, wanted.bountySilver)
        assertEquals(30, wanted.heat) // 50 * 360/600
        assertEquals(30, wanted.evidence)
        assertEquals(24, wanted.investigation)
        assertFalse(synced.expansion.ai.crimeCases.single().resolved)
        // Idempotent.
        assertEquals(synced, LawAndWantedEngine.syncLegacyBounty(synced))

        // Reduction to zero clears the record and resolves its case.
        val wiped = LawAndWantedEngine.syncLegacyBounty(
            character.copy(bounty = 0L)
        )
        assertEquals(0L, wiped.bounty)
        assertEquals(0, LawAndWantedEngine.heatIn(wiped, "CENTRAL_PLAINS"))
        assertTrue(wiped.expansion.ai.crimeCases.single().resolved)
    }

    @Test
    fun applyBountyDeltaRaisesAndLowersRecords() {
        val character = hero(
            ai = AiCoreState(wanted = listOf(record(heat = 50, evidence = 50))),
            bounty = 600L
        )
        val raised = LawAndWantedEngine.applyBountyDelta(character, 240L)
        assertEquals(840L, raised.bounty)
        assertEquals(70, LawAndWantedEngine.heatIn(raised, "CENTRAL_PLAINS"))

        val lowered = LawAndWantedEngine.applyBountyDelta(raised, -420L)
        assertEquals(420L, lowered.bounty)
        assertEquals(35, LawAndWantedEngine.heatIn(lowered, "CENTRAL_PLAINS"))

        val cleared = LawAndWantedEngine.applyBountyDelta(lowered, -9999L)
        assertEquals(0L, cleared.bounty)
        assertEquals(0, LawAndWantedEngine.heatIn(cleared, "CENTRAL_PLAINS"))
    }

    @Test
    fun deedBountyDeltaIsNotDoubleCounted() {
        // EventEngine already put the +150 bountyDelta in the field;
        // the deed (severity 60 -> heat 30 -> 360 silver) is the same
        // crime, so the total is max(150, 360), never 510.
        val character = hero(bounty = 150L)
        val after = LawAndWantedEngine.onDeed(character, deed())
        assertEquals(360L, after.bounty)
        val synced = LawAndWantedEngine.syncLegacyBounty(after)
        assertEquals(360L, synced.bounty)
        assertEquals(30, LawAndWantedEngine.heatIn(synced, "CENTRAL_PLAINS"))

        // A delta larger than the law silver wins whole: field 400,
        // law 360, sync absorbs only the 40 excess.
        val bigDelta = LawAndWantedEngine.syncLegacyBounty(
            LawAndWantedEngine.onDeed(hero(bounty = 400L), deed())
        )
        assertEquals(400L, bigDelta.bounty)
    }

    @Test
    fun contractCrimeIsSoleBountyWriter() {
        // +90 contract: exactly +90, not 90 + 10 heat x 12 = +210.
        val after = LawAndWantedEngine.onContractCrime(
            hero(), bountySilver = 90L
        )
        assertEquals(90L, after.bounty)
        assertEquals(10, LawAndWantedEngine.heatIn(after, "CENTRAL_PLAINS"))
        assertEquals(after, LawAndWantedEngine.syncLegacyBounty(after))

        // On top of an existing hunt it stacks exactly once.
        val hunted = hero(
            ai = AiCoreState(wanted = listOf(record(heat = 50))),
            bounty = 600L
        )
        val stacked = LawAndWantedEngine.onContractCrime(
            hunted, bountySilver = 90L
        )
        assertEquals(690L, stacked.bounty)
    }

    @Test
    fun investigationDecaysWhileAbsent() {
        val ai = AiCoreState(
            wanted = listOf(
                record(heat = 60, evidence = 90, investigation = 65)
            ),
            markets = listOf(
                MarketState(regionId = "DESERTS", controllingSectId = "sect_shaolin")
            )
        )
        val fled = hero(region = RegionId.DESERTS, ai = ai, bounty = 720L)
        val (ticked, _) = LawAndWantedEngine.tickYear(fled, SeededRNG(4L))
        val wanted = ticked.expansion.ai.wanted.single()
        // Absent: investigation cools instead of closing in, and no
        // arrest is scheduled against someone who is not there.
        assertEquals(60, wanted.investigation)
        assertTrue(ticked.expansion.ai.scheduled.isEmpty())
    }

    @Test
    fun bribeFullClearResolvesGraveCaseSoFloorCannotResurrect() {
        val graveCase = CrimeCase(
            deedId = "deed_grave", regionId = "CENTRAL_PLAINS",
            authorityId = "IMPERIAL_WATCH", severity = 80,
            evidence = 50, witnessCount = 2, openedAge = 29,
            statuteAge = 54
        )
        val character = hero(
            ai = AiCoreState(
                wanted = listOf(record(heat = 30, evidence = 50)),
                crimeCases = listOf(graveCase)
            ),
            bounty = 360L, wealth = 2000L
        )
        val (bribed, code) = LawAndWantedEngine.bribe(character)
        assertEquals("BRIBE_CLEARED", code)
        assertTrue(bribed.expansion.ai.crimeCases.single().resolved)
        val (ticked, _) = LawAndWantedEngine.tickYear(
            bribed.copy(currentAge = 31), SeededRNG(6L)
        )
        assertEquals(0, LawAndWantedEngine.heatIn(ticked, "CENTRAL_PLAINS"))
        assertEquals(0L, ticked.bounty)
    }

    @Test
    fun bribeCostOnlyWithImperialHeatHere() {
        val here = hero(
            ai = AiCoreState(wanted = listOf(record(heat = 30))),
            bounty = 360L
        )
        assertEquals(180L, LawAndWantedEngine.bribeCostSilver(here))
        // Heat only in another region: nothing to bribe here.
        val elsewhere = hero(
            ai = AiCoreState(wanted = listOf(record(region = "DESERTS"))),
            bounty = 600L
        )
        assertEquals(null, LawAndWantedEngine.bribeCostSilver(elsewhere))
        // Sect-law heat here is not the imperial watch's to sell.
        val sectOnly = hero(
            ai = AiCoreState(
                wanted = listOf(record(authority = "sect_shaolin", heat = 30))
            ),
            bounty = 360L
        )
        assertEquals(null, LawAndWantedEngine.bribeCostSilver(sectOnly))
    }

    @Test
    fun bribeWrapperChargesNothingWhenNotWantedHereOrBroke() {
        val world = WorldSimulationEngine()
        // Hunt is in another region: no silver, no AP, unchanged.
        val elsewhere = hero(
            ai = AiCoreState(wanted = listOf(record(region = "DESERTS"))),
            bounty = 600L, wealth = 5000L
        )
        val (afterElsewhere, elsewhereMessage) =
            world.bribeWatchBounty(elsewhere)
        assertEquals(elsewhere, afterElsewhere)
        assertTrue(elsewhereMessage.isNotBlank())

        // Wanted here but cannot pay: unchanged too.
        val broke = hero(
            ai = AiCoreState(wanted = listOf(record(heat = 30))),
            bounty = 360L, wealth = 100L
        )
        val (afterBroke, brokeMessage) = world.bribeWatchBounty(broke)
        assertEquals(broke, afterBroke)
        assertTrue(brokeMessage.contains("180"))

        // Can pay but no BLUE action point: still uncharged.
        val tired = hero(
            ai = AiCoreState(wanted = listOf(record(heat = 30))),
            bounty = 360L, wealth = 5000L
        ).let { base ->
            base.copy(
                expansion = base.expansion.copy(
                    actionPoints = ActionPointState(blueRemaining = 0)
                )
            )
        }
        val (afterTired, _) = world.bribeWatchBounty(tired)
        assertEquals(tired, afterTired)
    }

    @Test
    fun bribeWrapperReportsPostRecordBountyAndPartial() {
        val world = WorldSimulationEngine()
        // Partial landing: message says partial, bounty is the
        // post-bribe record maximum, charged exactly once + 1 AP.
        val partial = hero(
            ai = AiCoreState(
                wanted = listOf(
                    record(heat = 30, evidence = 60, investigation = 85)
                )
            ),
            bounty = 360L, wealth = 1000L
        )
        val (afterPartial, partialMessage) = world.bribeWatchBounty(partial)
        assertEquals(210L, afterPartial.bounty)
        assertEquals(820L, afterPartial.stats.wealth)
        assertEquals(
            partial.expansion.actionPoints.blueRemaining - 1,
            afterPartial.expansion.actionPoints.blueRemaining
        )
        assertTrue(partialMessage.contains("210"))
        assertTrue(partialMessage.contains("جزئياً"))

        // Local clear with another region still hot: NOT "cleared",
        // bounty reports the remaining region's record.
        val twoRegions = hero(
            ai = AiCoreState(
                wanted = listOf(
                    record(heat = 30),
                    record(region = "DESERTS", heat = 20, bountySilver = 240L)
                )
            ),
            bounty = 360L, wealth = 5000L
        )
        val (afterTwo, twoMessage) = world.bribeWatchBounty(twoRegions)
        assertEquals(240L, afterTwo.bounty)
        assertEquals(0, LawAndWantedEngine.heatIn(afterTwo, "CENTRAL_PLAINS"))
        assertTrue(twoMessage.contains("240"))
        assertFalse(twoMessage.contains("بالكامل"))
    }
}
