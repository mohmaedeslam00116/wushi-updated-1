package com.example.domain.engine

import com.example.data.model.Character
import com.example.data.model.EraKind
import com.example.data.model.EraRecord
import com.example.data.model.EraState
import com.example.data.model.GossipItem
import com.example.data.model.GossipSentiment
import com.example.data.model.GossipType
import com.example.data.model.WorldHistoryEntry

/**
 * Eras (AI Phase 3, WP-C): the decades-long temper of the world.
 *
 * One current [EraState] (PROSPERITY / TURMOIL / STAGNATION /
 * RECOVERY) rides in `ai.era` over a capped [EraRecord] history.
 * An era is not a pure timer: every year [tickYear] re-reads the
 * world — sect war pairs (diplomacy at/below
 * [AiTuning.DIPLOMACY_WAR_THRESHOLD]), contested territories,
 * active/warned disasters, average population prosperity, shocked
 * markets, average sect aggression — folds it into turmoil /
 * prosperity targets, and drifts the era indices toward those
 * targets by at most [INDEX_MAX_DRIFT_PER_YEAR] points. Bounded
 * drift is what makes an extreme reading "sustained": turmoil can
 * only reach the forced-turn line after years of real pressure,
 * never from one bad year.
 *
 * An era turns when either:
 *  - forced: turmoilIndex >= [FORCED_TURMOIL_INDEX] turns any era
 *    to TURMOIL early; prosperityIndex >= [FORCED_PROSPERITY_INDEX]
 *    with turmoilIndex <= [FORCED_CALM_TURMOIL_MAX] lets a RECOVERY
 *    or STAGNATION era turn to PROSPERITY early (TURMOIL must pass
 *    through RECOVERY first). Forced turns need the era to be at
 *    least [FORCED_MIN_ERA_YEARS] old, so a newborn era cannot
 *    flip-flop; a forced turn is the one documented exception to
 *    the [AiTuning.ERA_MIN_YEARS]..[AiTuning.ERA_MAX_YEARS] length
 *    band.
 *  - scheduled: age reaches endsAge (seeded 25..60 years out), and
 *    the next kind is picked by [transitionWeights] — state-shaped
 *    weights, never the same kind twice in a row.
 *
 * A turn pushes an [EraRecord] (capped at
 * [AiTuning.MAX_ERA_HISTORY], most recently ended kept — the
 * AiSanitizer rule), appends an importance-3 trilingual
 * "ERA_TURNED" line to world history via [WorldHistoryEngine],
 * and returns it plus one gossip seed in [AiEraEffects] for the
 * caller to merge exactly once. Indices carry across the turn:
 * the world does not reset because its name changed.
 *
 * The read-only weight functions ([directorTensionDelta],
 * [sectAggressionTargetShift], [marketVolatilityPermille]) are how
 * other engines feel the era; integration folds them into the
 * director / sect / market ticks. Disaster spawn frequency has ONE
 * source — DisasterEngine.eraFactorPermille (its numbers are the
 * live ones); there is deliberately no duplicate here. This
 * engine edits none of those.
 *
 * Determinism: fork-only randomness — the caller's [SeededRNG] is
 * never drawn from directly; the weighted turn pick, era length,
 * and name seed fork `ai-era-turn-<age>` / `ai-era-length-<age>` /
 * `ai-era-name-<age>`. Index drift and forced turns are pure
 * functions of world state. Era names derive from (kind, nameSeed)
 * alone — see [eraName].
 */
object EraEngine {

    // ---- Local tuning (documented here; lift into AiTuning at
    // integration if the owner wants one tuning file). ----
    /** Max index points turmoil/prosperity may move in one year. */
    const val INDEX_MAX_DRIFT_PER_YEAR = 6
    /** Turmoil at/above which any era is forced into TURMOIL. */
    const val FORCED_TURMOIL_INDEX = 85
    /** Prosperity at/above which a calm era may turn PROSPERITY. */
    const val FORCED_PROSPERITY_INDEX = 85
    /** Turmoil at/below which the prosperity turn counts as calm. */
    const val FORCED_CALM_TURMOIL_MAX = 15
    /** Youngest an era may be forced to turn (anti flip-flop). */
    const val FORCED_MIN_ERA_YEARS = 5
    /**
     * Years a seeded (old-save) era is backdated: it was already
     * underway before Phase 3 existed, so it must not read as
     * "just began" (the dawn gate window is 2 years).
     */
    const val SEEDED_ERA_BACKDATE_YEARS = 10
    /** Max aggression points the era drift moves a sect per year. */
    const val AGGRESSION_DRIFT_MAX_PER_YEAR = 2

    /** Parsed era kind; unknown vocabulary reads as PROSPERITY. */
    fun kindOf(era: EraState): EraKind =
        EraKind.entries.firstOrNull { it.name == era.kind.trim().uppercase() }
            ?: EraKind.PROSPERITY

    // ------------------------------------------------------------- seeding

    /**
     * Old-save seeding: an era with endsAge < 0 was never scheduled
     * (Phase 2 save / fresh life), so seed it from the world as it
     * stands — open wars, contested land, or an active disaster
     * mean the age is already TURMOIL, otherwise PROSPERITY. The
     * seeded era is backdated [SEEDED_ERA_BACKDATE_YEARS] years
     * (it predates the save format, so the dawn gate stays shut)
     * and ends [AiTuning.ERA_MIN_YEARS]..[AiTuning.ERA_MAX_YEARS]
     * years after that backdated start; indices set to the current
     * world reading. The chronicle's importance-3 lines import
     * into world history when that ledger is still empty
     * ([WorldHistoryEngine.seedFromChronicle]) REGARDLESS of
     * whether the era needed scheduling — an already-scheduled era
     * is otherwise returned untouched.
     */
    fun ensureSeeded(character: Character, rng: SeededRNG): Character {
        val ai = character.expansion.ai
        if (ai.era.endsAge >= 0) {
            return WorldHistoryEngine.seedFromChronicle(character)
        }
        val age = character.currentAge
        val startedAge = age - SEEDED_ERA_BACKDATE_YEARS
        val readings = readings(character)
        val kind = if (
            readings.warPairs > 0 || readings.contested > 0 ||
            readings.activeDisasters > 0
        ) {
            EraKind.TURMOIL
        } else {
            EraKind.PROSPERITY
        }
        val era = EraState(
            kind = kind.name,
            startedAge = startedAge,
            endsAge = startedAge + eraLength(rng, age),
            nameSeed = nameSeed(rng, age),
            turmoilIndex = turmoilTarget(readings),
            prosperityIndex = prosperityTarget(readings)
        )
        val seeded = character.copy(
            expansion = character.expansion.copy(ai = ai.copy(era = era))
        )
        return WorldHistoryEngine.seedFromChronicle(seeded)
    }

    // ------------------------------------------------------------- tick

    /**
     * One year of era time. Seeds first when needed (a seeding
     * tick never also turns the era it just created), drifts the
     * indices toward this year's world reading, then turns the
     * era when forced or due. Returns the updated character and
     * the tick's effects; state is already applied to the
     * character — do not re-apply [AiEraEffects.historyEntries].
     */
    fun tickYear(
        character: Character,
        rng: SeededRNG
    ): Pair<Character, AiEraEffects> {
        if (character.expansion.ai.era.endsAge < 0) {
            return ensureSeeded(character, rng) to AiEraEffects()
        }
        val age = character.currentAge
        val ai = character.expansion.ai
        val readings = readings(character)
        val drifted = ai.era.copy(
            kind = kindOf(ai.era).name,
            turmoilIndex = drift(
                ai.era.turmoilIndex, turmoilTarget(readings)
            ),
            prosperityIndex = drift(
                ai.era.prosperityIndex, prosperityTarget(readings)
            )
        )
        val nextKind = forcedKind(drifted, age)
            ?: if (age >= drifted.endsAge) {
                pickNextKind(drifted, age, readings, rng)
            } else {
                null
            }
        if (nextKind == null) {
            if (drifted == ai.era) return character to AiEraEffects()
            return character.copy(
                expansion = character.expansion.copy(
                    ai = ai.copy(era = drifted)
                )
            ) to AiEraEffects()
        }
        return turnEra(character, drifted, nextKind, age, rng)
    }

    /** Forced turn target for this year's indices, or null. */
    private fun forcedKind(era: EraState, age: Int): EraKind? {
        if (age - era.startedAge < FORCED_MIN_ERA_YEARS) return null
        val kind = kindOf(era)
        if (
            era.turmoilIndex >= FORCED_TURMOIL_INDEX &&
            kind != EraKind.TURMOIL
        ) {
            return EraKind.TURMOIL
        }
        if (
            era.prosperityIndex >= FORCED_PROSPERITY_INDEX &&
            era.turmoilIndex <= FORCED_CALM_TURMOIL_MAX &&
            (kind == EraKind.RECOVERY || kind == EraKind.STAGNATION)
        ) {
            return EraKind.PROSPERITY
        }
        return null
    }

    /**
     * Apply a turn: record the finished era (capped), start the
     * next one with carried-over indices, write the permanent
     * history line, seed one gossip item.
     */
    private fun turnEra(
        character: Character,
        ending: EraState,
        nextKind: EraKind,
        age: Int,
        rng: SeededRNG
    ): Pair<Character, AiEraEffects> {
        val ai = character.expansion.ai
        val record = EraRecord(
            kind = kindOf(ending).name,
            startedAge = ending.startedAge,
            endedAge = age,
            nameSeed = ending.nameSeed
        )
        val next = EraState(
            kind = nextKind.name,
            startedAge = age,
            endsAge = age + eraLength(rng, age),
            nameSeed = nameSeed(rng, age),
            turmoilIndex = ending.turmoilIndex,
            prosperityIndex = ending.prosperityIndex
        )
        val (oldEn, oldAr, oldZh) = eraName(ending)
        val (newEn, newAr, newZh) = eraName(next)
        val entry = WorldHistoryEntry(
            age = age,
            kind = "ERA_TURNED",
            regionId = "",
            actorId = "",
            eraKind = nextKind.name,
            textEn = "The $oldEn ended, and the $newEn began.",
            textAr = "انتهى $oldAr وبدأ $newAr.",
            textZh = "${oldZh}结束，${newZh}开启。",
            importance = 3
        )
        var result = character.copy(
            expansion = character.expansion.copy(
                ai = ai.copy(
                    era = next,
                    eraHistory = pruneEraHistory(ai.eraHistory + record)
                )
            )
        )
        result = WorldHistoryEngine.append(result, entry)
        val gossip = GossipItem(
            id = "gossip_era_${age}_${nextKind.name.lowercase()}",
            characterId = character.id,
            contentEn = entry.textEn,
            contentAr = entry.textAr,
            contentZh = entry.textZh,
            type = GossipType.TRUE,
            sentiment = if (
                nextKind == EraKind.TURMOIL ||
                nextKind == EraKind.STAGNATION
            ) {
                GossipSentiment.NEGATIVE
            } else {
                GossipSentiment.POSITIVE
            },
            originCity = character.location.cityEn,
            spreadCount = 5,
            createdAge = age
        )
        return result to AiEraEffects(
            gossipSeeds = listOf(gossip),
            historyEntries = listOf(entry),
            salientCount = 1
        )
    }

    /**
     * Finished-era cap, AiSanitizer rule: exact duplicates
     * collapse, over [AiTuning.MAX_ERA_HISTORY] the most recently
     * ended survive, result chronological.
     */
    private fun pruneEraHistory(
        history: List<EraRecord>
    ): List<EraRecord> {
        val cleaned = history.distinctBy {
            listOf(it.kind, it.startedAge, it.endedAge, it.nameSeed)
        }
        val capped = if (cleaned.size <= AiTuning.MAX_ERA_HISTORY) {
            cleaned
        } else {
            cleaned.sortedWith(
                compareByDescending<EraRecord> { it.endedAge }
                    .thenByDescending { it.startedAge }
                    .thenBy { it.kind }
                    .thenBy { it.nameSeed }
            ).take(AiTuning.MAX_ERA_HISTORY)
        }
        return capped.sortedWith(
            compareBy(
                { it.startedAge }, { it.endedAge },
                { it.kind }, { it.nameSeed }
            )
        )
    }

    // ------------------------------------------------------------- weights

    /**
     * Scheduled-turn weights from [era]'s kind, shaped by state.
     * The current kind always weighs 0 (an era never renews
     * itself under a new name). Base table:
     *
     * | from       | PROSPERITY | TURMOIL | STAGNATION | RECOVERY |
     * |------------|-----------:|--------:|-----------:|---------:|
     * | PROSPERITY | 0 | 30 | 25 | 0 |
     * | TURMOIL    | 5 | 0 | 20 | 55 |
     * | STAGNATION | 20 | 25 | 0 | 35 |
     * | RECOVERY   | 55 | 15 | 20 | 0 |
     *
     * Modifiers: a long peace (era age >= 45) and high average
     * sect aggression (>= [AiTuning.SECT_AGGRESSION_WAR_MIN]) each
     * add +20 to PROSPERITY -> TURMOIL, plus turmoilIndex/2;
     * low prosperity (< 40) adds +25 to PROSPERITY -> STAGNATION
     * and +20 to RECOVERY -> STAGNATION; TURMOIL -> RECOVERY gains
     * +20 once turmoilIndex < 40 (the fighting is spent);
     * RECOVERY -> PROSPERITY gains prosperityIndex/2; open war
     * pairs add +10 each to RECOVERY -> TURMOIL. Remaining
     * modifiers are inline below. At least one weight is always
     * positive, so a due era always turns.
     */
    fun transitionWeights(
        era: EraState,
        age: Int,
        avgSectAggression: Int,
        warPairs: Int
    ): Map<EraKind, Int> {
        val from = kindOf(era)
        val eraYears = (age - era.startedAge).coerceAtLeast(0)
        val weights = mutableMapOf(
            EraKind.PROSPERITY to 0,
            EraKind.TURMOIL to 0,
            EraKind.STAGNATION to 0,
            EraKind.RECOVERY to 0
        )
        when (from) {
            EraKind.PROSPERITY -> {
                var turmoil = 30 + era.turmoilIndex / 2
                if (eraYears >= 45) turmoil += 20 // long peace rots
                if (avgSectAggression >= AiTuning.SECT_AGGRESSION_WAR_MIN) {
                    turmoil += 20
                }
                var stagnation = 25
                if (era.prosperityIndex < 40) stagnation += 25
                if (era.turmoilIndex < 20 && era.prosperityIndex < 55) {
                    stagnation += 15 // quiet and thinning: drift
                }
                weights[EraKind.TURMOIL] = turmoil
                weights[EraKind.STAGNATION] = stagnation
            }
            EraKind.TURMOIL -> {
                var recovery = 55
                if (era.turmoilIndex < 40) recovery += 20
                var stagnation = 20
                if (era.prosperityIndex < 35) stagnation += 15
                var prosperity = 5
                if (
                    era.prosperityIndex >= 70 &&
                    era.turmoilIndex <= 25
                ) {
                    prosperity += 20
                }
                weights[EraKind.RECOVERY] = recovery
                weights[EraKind.STAGNATION] = stagnation
                weights[EraKind.PROSPERITY] = prosperity
            }
            EraKind.STAGNATION -> {
                var prosperity = 20
                if (era.prosperityIndex >= 60) prosperity += 25
                var turmoil = 25 + era.turmoilIndex / 2
                if (avgSectAggression >= AiTuning.SECT_AGGRESSION_WAR_MIN) {
                    turmoil += 15
                }
                weights[EraKind.RECOVERY] = 35
                weights[EraKind.TURMOIL] = turmoil
                weights[EraKind.PROSPERITY] = prosperity
            }
            EraKind.RECOVERY -> {
                var stagnation = 20
                if (era.prosperityIndex < 40) stagnation += 20
                weights[EraKind.PROSPERITY] =
                    55 + era.prosperityIndex / 2
                weights[EraKind.TURMOIL] =
                    15 + era.turmoilIndex / 2 + warPairs.coerceAtLeast(0) * 10
                weights[EraKind.STAGNATION] = stagnation
            }
        }
        weights[from] = 0
        return weights
    }

    /** Deterministic weighted pick among positive-weight kinds. */
    private fun pickNextKind(
        era: EraState,
        age: Int,
        readings: Readings,
        rng: SeededRNG
    ): EraKind {
        val weights = transitionWeights(
            era, age, readings.avgSectAggression, readings.warPairs
        )
        val total = weights.values.sum()
        if (total <= 0) return EraKind.RECOVERY
        var roll = rng.fork("ai-era-turn-$age").nextInt(1..total)
        for ((kind, weight) in weights) {
            if (weight <= 0) continue
            roll -= weight
            if (roll <= 0) return kind
        }
        return weights.entries.last { it.value > 0 }.key
    }

    // ------------------------------------------------- read-only era weights

    /**
     * Director tension delta for one year under [era]: TURMOIL
     * +12, STAGNATION +3, RECOVERY -4, PROSPERITY -8, plus
     * (turmoilIndex - 50) / 10 (-5..+5) so a hot era presses
     * harder than a merely named one. Integration adds this in
     * AiDirector.updateTension's world-pressure fold.
     */
    fun directorTensionDelta(era: EraState): Int {
        val base = when (kindOf(era)) {
            EraKind.TURMOIL -> 12
            EraKind.STAGNATION -> 3
            EraKind.RECOVERY -> -4
            EraKind.PROSPERITY -> -8
        }
        return base + (era.turmoilIndex.coerceIn(0, 100) - 50) / 10
    }

    /**
     * Sect aggression TARGET shift under [era], added to each
     * sect's doctrine target (ambition+vengeance)/2: TURMOIL +20
     * (war feeds war), PROSPERITY +8 (rich rivals worth raiding),
     * STAGNATION -8 (no surplus to march on), RECOVERY -16 (hands
     * busy rebuilding). This is a target, not a yearly delta:
     * AiCoreEngine drifts aggression toward doctrine+shift by at
     * most [AGGRESSION_DRIFT_MAX_PER_YEAR] points a year, so a long
     * turmoil era cannot saturate every sect at 100 the way the
     * old accumulating +10/yr delta did.
     */
    fun sectAggressionTargetShift(era: EraState): Int =
        when (kindOf(era)) {
            EraKind.TURMOIL -> 20
            EraKind.PROSPERITY -> 8
            EraKind.STAGNATION -> -8
            EraKind.RECOVERY -> -16
        }

    /**
     * Market price-volatility multiplier, permille (1000 =
     * unchanged): TURMOIL 1600, RECOVERY 1100 (reopening roads,
     * uneven supply), PROSPERITY 850, STAGNATION 700 (little
     * moves, prices included).
     */
    fun marketVolatilityPermille(era: EraState): Int =
        when (kindOf(era)) {
            EraKind.TURMOIL -> 1600
            EraKind.RECOVERY -> 1100
            EraKind.PROSPERITY -> 850
            EraKind.STAGNATION -> 700
        }

    // ------------------------------------------------------------- naming

    /** Trilingual era name (En, Ar, Zh) from kind + nameSeed. */
    fun eraName(era: EraState): Triple<String, String, String> =
        eraName(kindOf(era), era.nameSeed)

    /** Trilingual name of a finished era, for history display. */
    fun eraName(record: EraRecord): Triple<String, String, String> =
        eraName(
            EraKind.entries.firstOrNull { it.name == record.kind }
                ?: EraKind.PROSPERITY,
            record.nameSeed
        )

    /**
     * Deterministic trilingual era name: one adjective and one
     * noun picked by a splitmix-style hash of (kind, nameSeed)
     * from per-kind aligned word lists (6 x 6 = 36 names per
     * kind), so the same seed always names the same era in every
     * language and no prose is stored in the save. Forms:
     * En "Era of the {Adj} {Noun}", Ar "عصر {noun} {adj}",
     * Zh "{adj}{noun}时代".
     */
    fun eraName(
        kind: EraKind,
        nameSeed: Int
    ): Triple<String, String, String> {
        val words = ERA_WORDS.getValue(kind)
        val hash = mix(nameSeed, kind.ordinal)
        val adj = words.adjectives[
            (hash ushr 33).toInt().mod(words.adjectives.size)
        ]
        val noun = words.nouns[
            mix(nameSeed, kind.ordinal + 101)
                .ushr(33).toInt().mod(words.nouns.size)
        ]
        return Triple(
            "Era of the ${adj.first} ${noun.first}",
            "عصر ${noun.second} ${adj.second}",
            "${adj.third}${noun.third}时代"
        )
    }

    /** Splitmix64-style mix; stable across Kotlin versions. */
    private fun mix(seed: Int, salt: Int): Long {
        var z = seed.toLong() * -7046029254386353131L +
            salt.toLong() * -4658895280553007687L
        z = (z xor (z ushr 30)) * -4658895280553007687L
        z = (z xor (z ushr 27)) * -7723592293110705685L
        return z xor (z ushr 31)
    }

    /** Aligned (En, Ar, Zh) adjective / noun lists for one kind. */
    private class EraWords(
        val adjectives: List<Triple<String, String, String>>,
        val nouns: List<Triple<String, String, String>>
    )

    private val ERA_WORDS: Map<EraKind, EraWords> = mapOf(
        EraKind.PROSPERITY to EraWords(
            adjectives = listOf(
                Triple("Golden", "الذهبي", "鎏金"),
                Triple("Jade", "اليشمي", "翠玉"),
                Triple("Amber", "الكهرماني", "琥珀"),
                Triple("Silver", "الفضي", "银辉"),
                Triple("Blossoming", "المزهر", "繁花"),
                Triple("Lush", "الوارف", "青葱")
            ),
            nouns = listOf(
                Triple("Harvest", "الحصاد", "丰收"),
                Triple("River", "النهر", "长河"),
                Triple("Market", "السوق", "市集"),
                Triple("Orchard", "البستان", "果园"),
                Triple("Harbor", "الميناء", "港湾"),
                Triple("Road", "الطريق", "大道")
            )
        ),
        EraKind.TURMOIL to EraWords(
            adjectives = listOf(
                Triple("Broken", "المكسور", "断裂"),
                Triple("Ashen", "الرمادي", "灰烬"),
                Triple("Iron", "الحديدي", "铁铸"),
                Triple("Scarred", "المجروح", "伤痕"),
                Triple("Shattered", "المحطّم", "破碎"),
                Triple("Restless", "القلق", "动荡")
            ),
            nouns = listOf(
                Triple("Banner", "اللواء", "战旗"),
                Triple("Road", "الطريق", "驿道"),
                Triple("Border", "الحدّ", "边关"),
                Triple("Bell", "الجرس", "钟声"),
                Triple("Bridge", "الجسر", "桥梁"),
                Triple("Plain", "السهل", "原野")
            )
        ),
        EraKind.STAGNATION to EraWords(
            adjectives = listOf(
                Triple("Quiet", "الهادئ", "沉寂"),
                Triple("Dusty", "المغبرّ", "尘封"),
                Triple("Still", "الساكن", "静止"),
                Triple("Fading", "الباهت", "黯淡"),
                Triple("Narrow", "الضيّق", "狭窄"),
                Triple("Sleeping", "النائم", "沉睡")
            ),
            nouns = listOf(
                Triple("Reservoir", "الخزان", "水库"),
                Triple("Ledger", "الدفتر", "账册"),
                Triple("Gate", "الباب", "城门"),
                Triple("Mill", "الطاحون", "磨坊"),
                Triple("Storehouse", "المخزن", "仓廪"),
                Triple("Passage", "الممرّ", "巷道")
            )
        ),
        EraKind.RECOVERY to EraWords(
            adjectives = listOf(
                Triple("Mending", "المرمِّم", "修补"),
                Triple("Returning", "العائد", "归来"),
                Triple("Patient", "الصبور", "耐心"),
                Triple("Greening", "المخضرّ", "新绿"),
                Triple("Renewed", "الجديد", "重建"),
                Triple("Dawning", "المشرق", "晨光")
            ),
            nouns = listOf(
                Triple("Roof", "السقف", "屋顶"),
                Triple("Seedlings", "الغرس", "幼苗"),
                Triple("Workshop", "المشغل", "工坊"),
                Triple("Crossing", "المعبر", "渡口"),
                Triple("Hearth", "الموقد", "炉火"),
                Triple("Field", "الحقل", "田野")
            )
        )
    )

    // ------------------------------------------------------------- readings

    /** This year's world-state inputs, counted once per tick. */
    private data class Readings(
        val warPairs: Int,
        val contested: Int,
        val activeDisasters: Int,
        val warnedDisasters: Int,
        val marketShocks: Int,
        val avgPopulationProsperity: Int,
        val avgSectAggression: Int
    )

    private fun readings(character: Character): Readings {
        val ai = character.expansion.ai
        return Readings(
            warPairs = ai.diplomacy.values
                .count { it <= AiTuning.DIPLOMACY_WAR_THRESHOLD },
            contested = ai.territories
                .count { it.contestedBySectId.isNotBlank() },
            activeDisasters = ai.disasters
                .count { it.phase.trim().uppercase() == "ACTIVE" },
            warnedDisasters = ai.disasters
                .count { it.phase.trim().uppercase() == "WARNING" },
            marketShocks = ai.markets.count { it.shockYearsLeft > 0 },
            avgPopulationProsperity = if (ai.populations.isEmpty()) {
                50
            } else {
                ai.populations.sumOf { it.prosperity.coerceIn(0, 100) } /
                    ai.populations.size
            },
            avgSectAggression = if (ai.sectAgents.isEmpty()) {
                50
            } else {
                ai.sectAgents.sumOf { it.aggression.coerceIn(0, 100) } /
                    ai.sectAgents.size
            }
        )
    }

    /**
     * Where turmoil is heading: open war pairs weigh most, then
     * contested land and active disasters; warned disasters and
     * shocked markets add dread; aggression above the midpoint
     * and population prosperity below it each add up to +25.
     * Counts cap at their world maxima so one input cannot
     * saturate the index alone.
     */
    private fun turmoilTarget(r: Readings): Int {
        val raw = r.warPairs.coerceAtMost(4) * 18 +
            r.contested.coerceAtMost(AiTuning.MAX_WARS_SIMULTANEOUS) * 14 +
            r.activeDisasters.coerceAtMost(AiTuning.MAX_ACTIVE_DISASTERS) * 16 +
            r.warnedDisasters.coerceAtMost(AiTuning.MAX_ACTIVE_DISASTERS) * 6 +
            r.marketShocks.coerceAtMost(AiTuning.MAX_MARKETS) * 6 +
            (r.avgSectAggression - 50).coerceAtLeast(0) / 2 +
            (50 - r.avgPopulationProsperity).coerceAtLeast(0) / 2
        return raw.coerceIn(0, 100)
    }

    /**
     * Where prosperity is heading: average population prosperity
     * is the base; war, contest, disaster, and market shock drag
     * it down; a wholly untroubled world earns a +8 peace bonus.
     */
    private fun prosperityTarget(r: Readings): Int {
        val peaceBonus = if (
            r.warPairs == 0 && r.contested == 0 &&
            r.activeDisasters == 0 && r.marketShocks == 0
        ) {
            8
        } else {
            0
        }
        val raw = r.avgPopulationProsperity + peaceBonus -
            r.warPairs.coerceAtMost(4) * 6 -
            r.contested.coerceAtMost(AiTuning.MAX_WARS_SIMULTANEOUS) * 5 -
            r.activeDisasters.coerceAtMost(AiTuning.MAX_ACTIVE_DISASTERS) * 8 -
            r.warnedDisasters.coerceAtMost(AiTuning.MAX_ACTIVE_DISASTERS) * 2 -
            r.marketShocks.coerceAtMost(AiTuning.MAX_MARKETS) * 5
        return raw.coerceIn(0, 100)
    }

    /** Bounded drift of [current] toward [target] for one year. */
    private fun drift(current: Int, target: Int): Int {
        val gap = target.coerceIn(0, 100) - current.coerceIn(0, 100)
        // Clamped step never overshoots the target.
        val step = gap.coerceIn(
            -INDEX_MAX_DRIFT_PER_YEAR, INDEX_MAX_DRIFT_PER_YEAR
        )
        return (current.coerceIn(0, 100) + step).coerceIn(0, 100)
    }

    private fun eraLength(rng: SeededRNG, age: Int): Int =
        rng.fork("ai-era-length-$age")
            .nextInt(AiTuning.ERA_MIN_YEARS..AiTuning.ERA_MAX_YEARS)

    private fun nameSeed(rng: SeededRNG, age: Int): Int =
        rng.fork("ai-era-name-$age").nextInt(0..999_999_999)
}
