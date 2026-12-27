package com.example.domain.engine

import com.example.data.model.AiCoreState

/**
 * AI core tuning (Phase 1, WP0): every cap, weight, and threshold the AI
 * engines share, in one place so balance passes never hunt through logic.
 *
 * Contracts live in the model layer (AiAgentModels / AiLedgerModels); this
 * object only numbers them. Scales used throughout: personality / doctrine /
 * sect stats / salience / severity / spread / tension are 0..100, valence /
 * reputation / diplomacy / momentum are -100..100, utility scores are
 * roughly 0..100 before noise.
 */
object AiTuning {

    // ---- Caps (single source of truth: AiCoreState companion) ----
    const val MAX_NPC_AGENTS = AiCoreState.MAX_NPC_AGENTS
    const val MAX_SECT_AGENTS = AiCoreState.MAX_SECT_AGENTS
    const val MAX_DEEDS = AiCoreState.MAX_DEEDS
    const val MAX_SCHEDULED = AiCoreState.MAX_SCHEDULED
    const val MAX_CHRONICLE = AiCoreState.MAX_CHRONICLE
    const val MAX_MEMORIES_PER_AGENT = AiCoreState.MAX_MEMORIES_PER_AGENT
    const val MAX_GOALS_PER_AGENT = AiCoreState.MAX_GOALS_PER_AGENT

    // ---- Shared scales ----
    const val STAT_MIN = 0
    const val STAT_MAX = 100
    const val SIGNED_MIN = -100
    const val SIGNED_MAX = 100
    /** Personality / doctrine value read for a missing axis. */
    const val NEUTRAL_AXIS = 50

    // ---- NPC utility scoring ----
    /** Weight of the matching personality axis in an action's utility. */
    const val PERSONALITY_WEIGHT = 0.45
    /** Weight of progress toward the agent's active goal. */
    const val GOAL_WEIGHT = 0.35
    /** Weight of the strongest relevant memory (valence x salience). */
    const val MEMORY_WEIGHT = 0.30
    /** Weight of powerMomentum for bold actions (challenge, revenge...). */
    const val MOMENTUM_WEIGHT = 0.15
    /**
     * Inertia: bonus added to repeating / continuing the current course
     * (last action family or telegraphed intent) so agents read as
     * deliberate instead of jittering between actions every year.
     */
    const val UTILITY_INERTIA_BONUS = 12.0
    /** Symmetric random noise added to each utility before argmax. */
    const val UTILITY_NOISE = 8.0
    /** Below this best-utility, the agent lies low instead of forcing a move. */
    const val UTILITY_ACT_THRESHOLD = 18.0
    /** Years an action stays blocked after use (per-action overrides may vary). */
    const val ACTION_COOLDOWN_YEARS = 2
    /** Years a hostile action (harm / revenge) stays blocked after use. */
    const val HOSTILE_COOLDOWN_YEARS = 3
    /** Years a telegraphed intent may sit before it must fire or lapse. */
    const val INTENT_MAX_YEARS = 3
    /** Goal progress at which a goal completes and is replaced. */
    const val GOAL_COMPLETE_PROGRESS = 100
    /** Dormant years after which an off-stage agent is retired from the roster. */
    const val DORMANT_RETIRE_YEARS = 15

    // ---- Salient budgets (what may surface to the player per year) ----
    /** Max NPC-agent beats surfaced to the player in one year. */
    const val SALIENT_NPC_BEATS_PER_YEAR = 2
    /** Max sect moves surfaced to the player in one year. */
    const val SALIENT_SECT_MOVES_PER_YEAR = 1
    /** Max scheduled consequences fired in one year. */
    const val SALIENT_CONSEQUENCES_PER_YEAR = 1
    /** Chronicle importance at or above which an entry may surface as news. */
    const val SALIENT_CHRONICLE_IMPORTANCE = 2

    // ---- Memory decay ----
    /** Salience lost per year for an ordinary memory. */
    const val MEMORY_SALIENCE_DECAY_PER_YEAR = 6
    /** Salience lost per year for a grave memory (severity at/above threshold). */
    const val MEMORY_GRAVE_DECAY_PER_YEAR = 2
    /** Severity at or above which a memory counts as grave and decays slowly. */
    const val MEMORY_GRAVE_SEVERITY = 70
    /** Valence magnitude lost per year as feelings cool toward neutral. */
    const val MEMORY_VALENCE_DECAY_PER_YEAR = 3
    /** Salience below which a memory is forgotten and dropped. */
    const val MEMORY_FORGET_SALIENCE = 5
    /** Salience at or above which a memory can drive an action on its own. */
    const val MEMORY_SALIENT_SALIENCE = 60

    // ---- Deeds, spread, audience reputation ----
    /** Spread gained per year by a witnessed deed that has an audience. */
    const val DEED_SPREAD_PER_YEAR = 12
    /** Spread at or above which a deed can seed a living-world rumor. */
    const val DEED_RUMOR_SPREAD = 50
    /** Reputation magnitude lost per year as audiences forget. */
    const val AUDIENCE_REPUTATION_DECAY_PER_YEAR = 2
    /** Years a scheduled consequence may be deferred before it must fire. */
    const val CONSEQUENCE_MAX_DEFERRALS = 3
    /** Years a fired/settled deed lingers in the ledger before pruning. */
    const val DEED_PRUNE_AFTER_YEARS = 25

    // ---- Director tension bands (0..100) ----
    /** Tension below this is a quiet band: relief beats only. */
    const val TENSION_QUIET_MAX = 24
    /** Tension at or above this is rising: ordinary emergent beats allowed. */
    const val TENSION_RISING_MIN = 25
    /** Tension at or above this is high: conflict beats preferred. */
    const val TENSION_HIGH_MIN = 50
    /** Tension at or above this is crisis band: a crisis beat may fire. */
    const val TENSION_CRISIS_MIN = 75
    /** Tension added by a crisis / hostile beat. */
    const val TENSION_CRISIS_GAIN = 18
    /** Tension removed by a relief beat. */
    const val TENSION_RELIEF_DROP = 22
    /** Tension drift toward the resting point each quiet year. */
    const val TENSION_QUIET_DECAY_PER_YEAR = 5
    /** Tension resting point the director drifts toward when nothing happens. */
    const val TENSION_RESTING = 30
    /** Quiet years after which the director forces a beat regardless of band. */
    const val DIRECTOR_MAX_QUIET_YEARS = 4
    /** Minimum years between two emergent beats. */
    const val EMERGENT_COOLDOWN_YEARS = 2
    /** Minimum years before the same beat/consequence template may refire. */
    const val TEMPLATE_COOLDOWN_YEARS = 6
    /** Minimum years between two beats of the same category. */
    const val CATEGORY_COOLDOWN_YEARS = 3
    /** Minimum years between crisis beats. */
    const val CRISIS_COOLDOWN_YEARS = 5
    /** Minimum years between relief beats. */
    const val RELIEF_COOLDOWN_YEARS = 3

    // ---- Sect agents ----
    /** Weight of the matching doctrine axis in a move's utility. */
    const val DOCTRINE_WEIGHT = 0.40
    /** Weight of institutional need (low stability -> purge, low wealth -> taxes...). */
    const val SECT_NEED_WEIGHT = 0.35
    /** Inertia bonus for continuing the sect's current ambition. */
    const val SECT_INERTIA_BONUS = 10.0
    /** Years a sect move stays blocked after use. */
    const val SECT_MOVE_COOLDOWN_YEARS = 3
    /** Years war / peace moves stay blocked after use. */
    const val SECT_WAR_COOLDOWN_YEARS = 6
    /** Max points any one sect stat may drift in a single year. */
    const val SECT_STAT_DRIFT_PER_YEAR = 4
    /** Player-attention lost per year when the player does nothing notable. */
    const val PLAYER_ATTENTION_DECAY_PER_YEAR = 6
    /** Player-attention at or above which a sect may court / sanction the player. */
    const val PLAYER_ATTENTION_ACT_THRESHOLD = 55
    /** Stability below which a sect is crisis-prone (purge / split pressure). */
    const val SECT_STABILITY_CRISIS = 25
    /** Aggression at or above which raid / war moves enter the utility pool. */
    const val SECT_AGGRESSION_WAR_MIN = 65

    // ---- Diplomacy (-100..100, key "sectA|sectB" with ids sorted) ----
    /** At or below this, two sects are at war. */
    const val DIPLOMACY_WAR_THRESHOLD = -70
    /** At or above this, two sects are sworn allies. */
    const val DIPLOMACY_ALLY_THRESHOLD = 70
    /** At or below this (but above war), relations are openly hostile. */
    const val DIPLOMACY_HOSTILE_THRESHOLD = -40
    /** At or above this (but below ally), relations are warm. */
    const val DIPLOMACY_FRIENDLY_THRESHOLD = 40
    /** Points diplomacy drifts toward neutral each year without new deeds. */
    const val DIPLOMACY_DRIFT_PER_YEAR = 2
    /** Diplomacy swing from a single grave deed between two sects. */
    const val DIPLOMACY_DEED_SWING = 15

    // ==================================================================
    // Phase 2 (WP0): families / kin, markets, law. Persisted math stays
    // Int-only: ratios are permille (1000 = x1.0), prices are permille
    // indices (1000 = base price).
    // ==================================================================

    // ---- Phase 2 caps (single source of truth: AiCoreState companion) ----
    const val MAX_FAMILIES = AiCoreState.MAX_FAMILIES
    const val MAX_FAMILY_MEMBERS = AiCoreState.MAX_FAMILY_MEMBERS
    const val MAX_FAMILY_MEMORIES = AiCoreState.MAX_FAMILY_MEMORIES
    const val MAX_KIN_LINKS = AiCoreState.MAX_KIN_LINKS
    const val MAX_MARKETS = AiCoreState.MAX_MARKETS
    const val MAX_WANTED_RECORDS = AiCoreState.MAX_WANTED_RECORDS
    const val MAX_CRIME_CASES = AiCoreState.MAX_CRIME_CASES

    // ---- Salient budgets, Phase 2 (what may surface per year) ----
    /** Max family moves surfaced to the player in one year. */
    const val SALIENT_FAMILY_MOVES_PER_YEAR = 1
    /** Max law / wanted beats surfaced to the player in one year. */
    const val SALIENT_LAW_BEATS_PER_YEAR = 1

    // ---- Family agents ----
    // Cooldowns mirror FamilyAgentEngine's own constants (move 2y,
    // hostile 3y) — keep the two in step; AiCoreEngine's heir
    // cooldown rebase caps at the hostile value.
    /** Years a family move stays blocked after use. */
    const val FAMILY_MOVE_COOLDOWN_YEARS = 2
    /** Years a hostile family move (feud raid / avenge kin) stays blocked. */
    const val FAMILY_HOSTILE_COOLDOWN_YEARS = 3
    /** Max points any one family stat may drift in a single year. */
    const val FAMILY_STAT_DRIFT_PER_YEAR = 4
    /** Dormant years after which an off-stage family is retired. */
    const val FAMILY_DORMANT_RETIRE_YEARS = 20

    // ---- Kin inheritance (child inherits a parent's memories, softened) ----
    /** Inherited valence = parent valence x 700/1000 (x0.7), Int math. */
    const val INHERITANCE_VALENCE_PERMILLE = 700
    /** Inherited valence magnitude never exceeds this, however grave. */
    const val INHERITANCE_VALENCE_CAP = 70
    /** Inherited salience = parent salience x 550/1000 (x0.55), Int math. */
    const val INHERITANCE_SALIENCE_PERMILLE = 550
    /** NPC age at which a KinLink matures and inheritance lands. */
    const val HEIR_MATURE_AGE = 16

    // ---- Markets (price index is permille: 1000 = base price) ----
    const val PRICE_INDEX_BASE_PERMILLE = 1000
    const val PRICE_INDEX_MIN_PERMILLE = 400
    const val PRICE_INDEX_MAX_PERMILLE = 2500
    /** Max permille a price index may move in one yearly tick. */
    const val PRICE_INDEX_MAX_STEP_PER_YEAR = 150
    /** Route safety the market drifts back toward in calm years. */
    const val ROUTE_SAFETY_RESTING = 70
    /**
     * Max tax percent a controlling sect / authority may skim.
     * Single cap everywhere: sanitizer, market fill/tick, the price
     * actually charged, and the UI readout all clamp to this
     * (MarketEngine.TAX_CAP_PERCENT mirrors it).
     */
    const val MARKET_TAX_MAX_PERCENT = 30
    /** Base silver price per unit at price index 1000, by commodity. */
    const val BASE_PRICE_GRAIN_SILVER = 10L
    const val BASE_PRICE_HERBS_SILVER = 60L
    const val BASE_PRICE_ORE_SILVER = 45L
    const val BASE_PRICE_WEAPONS_SILVER = 180L

    // ---- Law: heat bands (heat is 0..100) ----
    /** Heat at/above which a record reads HOT (active hunt). */
    const val HEAT_HOT_MIN = 70
    /** Heat at/above which a record reads WARM; below it, COLD. */
    const val HEAT_WARM_MIN = 40
    /** Heat at/above which a record reads HUNTED (bounty hunters join). */
    const val HEAT_HUNTED_MIN = 90
    // Heat decay is LOCATION-based, not band-based: where the player
    // is relative to the record's region decides how fast the trail
    // cools (prison doubles it). LawAndWantedEngine.tickYear reads
    // exactly these three values.
    /** Heat lost per year while the player is in the record's region. */
    const val HEAT_DECAY_IN_REGION_PER_YEAR = 2
    /** Heat lost per year while absent from the record's region. */
    const val HEAT_DECAY_ABSENT_PER_YEAR = 6
    /** Heat lost per year while absent in a safe haven. */
    const val HEAT_DECAY_SAFE_HAVEN_PER_YEAR = 10
    /** Investigation at/above which (with heat) an arrest is scheduled. */
    const val INVESTIGATION_ARREST_MIN = 70
    /** Heat at/above which (with investigation) an arrest is scheduled. */
    const val HEAT_ARREST_MIN = 40
    /** Investigation at/above which the watch's closing-in is hinted. */
    const val INVESTIGATION_HINT_MIN = 55
    /** Investigation at/above which a bribe only partially lands. */
    const val BRIBE_PARTIAL_INVESTIGATION_MIN = 80

    // ---- Law: statute bands (years until a case/record lapses) ----
    /** Severity below this is a minor case. */
    const val STATUTE_MINOR_MAX_SEVERITY = 39
    /** Severity at/above this is a grave case; between, major. */
    const val STATUTE_GRAVE_MIN_SEVERITY = 70
    const val STATUTE_YEARS_MINOR = 5
    const val STATUTE_YEARS_MAJOR = 12
    const val STATUTE_YEARS_GRAVE = 25

    // ==================================================================
    // Phase 3 (WP0): territory / war, disasters, population /
    // migration, eras. Persisted math stays Int-only; indices are
    // 0..100 except populationIndex (20..200, 100 = ordinary).
    // ==================================================================

    // ---- Phase 3 caps (single source of truth: AiCoreState companion) ----
    const val MAX_TERRITORIES = AiCoreState.MAX_TERRITORIES
    const val MAX_ACTIVE_DISASTERS = AiCoreState.MAX_ACTIVE_DISASTERS
    const val MAX_POPULATIONS = AiCoreState.MAX_POPULATIONS
    const val MAX_ERA_HISTORY = AiCoreState.MAX_ERA_HISTORY
    const val MAX_WORLD_HISTORY = AiCoreState.MAX_WORLD_HISTORY
    const val MAX_MIGRATIONS = AiCoreState.MAX_MIGRATIONS
    const val MAX_WARS_SIMULTANEOUS = AiCoreState.MAX_WARS_SIMULTANEOUS

    // ---- Territory / war ----
    /** Max control points a contest may shift in one yearly tick. */
    const val WAR_CONTROL_SHIFT_MAX_PER_YEAR = 15
    /** War exhaustion gained per year of open contest. */
    const val WAR_EXHAUSTION_GAIN_PER_YEAR = 8
    /** Years a settled contest stays under truce before reopening. */
    const val WAR_TRUCE_YEARS = 10

    // ---- Disasters ----
    /** Years of warning signs before a disaster turns ACTIVE. */
    const val DISASTER_FOREWARN_YEARS = 1

    // ---- Population / migration ----
    /** Headcount index floor: a region never fully empties. */
    const val POPULATION_INDEX_MIN = 20
    /** Headcount index ceiling: a region can only hold so many. */
    const val POPULATION_INDEX_MAX = 200
    /** Ordinary headcount index; migration flows read against it. */
    const val POPULATION_INDEX_BASE = 100
    /** Max population-index points one migration flow moves a year. */
    const val MIGRATION_FLOW_MAX_PER_YEAR = 6

    // ---- Eras ----
    /** Shortest an era may run before it can turn. */
    const val ERA_MIN_YEARS = 25
    /** Longest an era may run before it must turn. */
    const val ERA_MAX_YEARS = 60
}
