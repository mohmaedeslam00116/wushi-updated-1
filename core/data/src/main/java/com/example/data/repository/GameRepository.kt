package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.example.data.db.CharacterDao
import com.example.data.db.CharacterEntity
import com.example.data.db.GossipDao
import com.example.data.db.GossipEntity
import com.example.data.db.MoshiProvider
import com.example.data.db.SaveDao
import com.example.data.db.SaveMetadataEntity
import com.example.data.db.WuxiaDatabase
import androidx.room.withTransaction
import com.example.data.model.AiCoreState
import com.example.data.model.CrimeCase
import com.example.data.model.DisasterKind
import com.example.data.model.DisasterPhase
import com.example.data.model.DisasterState
import com.example.data.model.EraKind
import com.example.data.model.EraRecord
import com.example.data.model.EraState
import com.example.data.model.MigrationRecord
import com.example.data.model.RegionPopulation
import com.example.data.model.TerritoryState
import com.example.data.model.WorldHistoryEntry
import com.example.data.model.DeedRecord
import com.example.data.model.FamilyAgentState
import com.example.data.model.KinLink
import com.example.data.model.MarketState
import com.example.data.model.NpcAgentState
import com.example.data.model.RegionId
import com.example.data.model.RelationshipType
import com.example.data.model.ScheduledConsequence
import com.example.data.model.SectAgentState
import com.example.data.model.WantedRecord
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.CharacterExpansionState
import com.example.data.model.Equipment
import com.example.data.model.Cultivation
import com.example.data.model.Gender
import com.example.data.model.GossipItem
import com.example.data.model.GossipSentiment
import com.example.data.model.GossipType
import com.example.data.model.Location
import com.example.data.model.Stats
import com.example.data.model.Trait
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.lang.reflect.Type
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap


/** Stored save/preference JSON could not be parsed. Thrown instead of
 * silently substituting empty state, so a corrupt save surfaces as a
 * visible load error and the raw stored data is never overwritten. */
class SaveDataException(val field: String, cause: Throwable? = null) :
    IllegalStateException("Saved data is corrupt or from an incompatible version (field: $field). The stored save was left untouched.", cause)

object SaveFormat {
    /** Bump when the bundle shape changes; older bundles migrate, newer are refused. */
    const val CURRENT_VERSION = 1
    const val MAX_IMPORT_CHARS = 2_000_000
}

@JsonClass(generateAdapter = true)
data class SaveBundle(
    val version: Int = SaveFormat.CURRENT_VERSION,
    val character: Character,
    val gossip: List<GossipItem> = emptyList(),
    val playtimeSeconds: Long = 0L
)

class GameRepository(
    private val context: Context,
    private val characterDao: CharacterDao,
    private val saveDao: SaveDao,
    private val gossipDao: GossipDao,
    private val database: WuxiaDatabase? = null
) {
    /** Room writes run in one transaction when the database handle is
     * available (production); DataStore writes always happen afterwards. */
    private suspend fun <T> inTransaction(block: suspend () -> T): T =
        if (database != null) database.withTransaction { block() } else block()

    private val moshi = MoshiProvider.moshi

    // Adapters are cached once: moshi.adapter(...) does reflective
    // lookup/creation work that must not repeat on every save.
    private val statsAdapter = moshi.adapter(Stats::class.java)
    private val cultivationAdapter = moshi.adapter(Cultivation::class.java)
    private val locationAdapter = moshi.adapter(Location::class.java)
    private val expansionAdapter = moshi.adapter(CharacterExpansionState::class.java)
    private val equipmentAdapter = moshi.adapter(Equipment::class.java)
    private val saveBundleAdapter = moshi.adapter(SaveBundle::class.java)
    private val intMapAdapter: JsonAdapter<Map<String, Int>> = moshi.adapter(
        Types.newParameterizedType(Map::class.java, String::class.java, Int::class.javaObjectType)
    )
    private val longMapAdapter: JsonAdapter<Map<String, Long>> = moshi.adapter(
        Types.newParameterizedType(Map::class.java, String::class.java, Long::class.javaObjectType)
    )
    private val listAdapters = ConcurrentHashMap<Type, JsonAdapter<*>>()
    private val objectAdapters = ConcurrentHashMap<Class<*>, JsonAdapter<*>>()

    @Suppress("UNCHECKED_CAST")
    private fun <T> listAdapter(elementClass: Class<T>): JsonAdapter<List<T>> {
        val type = Types.newParameterizedType(List::class.java, elementClass)
        return listAdapters.getOrPut(type) { moshi.adapter<List<T>>(type) } as JsonAdapter<List<T>>
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> objectAdapter(clazz: Class<T>): JsonAdapter<T> =
        objectAdapters.getOrPut(clazz) { moshi.adapter(clazz) } as JsonAdapter<T>

    /** Last gossip list instance actually written, per character. The
     * ViewModel passes the same immutable list instance on actions that
     * do not change gossip, so identity is a safe skip signal. Cleared
     * whenever gossip is written/deleted through another path. */
    @Volatile
    private var lastSavedGossip: Pair<String, List<GossipItem>>? = null

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val ARABIC_NUMERALS = booleanPreferencesKey("arabic_numerals")
        val DYSLEXIA_FONT_ENABLED = booleanPreferencesKey("dyslexia_font_enabled")
        val ACTIVE_CHAR_ID = stringPreferencesKey("active_character_id")
        val TEXT_SCALE = floatPreferencesKey("text_scale")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val MASTER_VOLUME = floatPreferencesKey("master_volume")
        val SOUND_VOLUME = floatPreferencesKey("sound_volume")
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")
        val TYPEWRITER_SPEED = intPreferencesKey("typewriter_speed")
        val AUTO_ADVANCE_DEFAULT = booleanPreferencesKey("auto_advance_default")
        val COLORBLIND_MODE = booleanPreferencesKey("colorblind_mode")
        val ROMANCE_INTENSITY = intPreferencesKey("romance_intensity")
        val VIOLENCE_INTENSITY = intPreferencesKey("violence_intensity")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val SEEN_HINTS = stringSetPreferencesKey("seen_hints")
        val PLAYTIME_MAP_JSON = stringPreferencesKey("slot_playtime_json")
        val LAST_EPITAPH = stringPreferencesKey("last_epitaph")
        val LEGACY_POINTS = intPreferencesKey("legacy_points")
        val LIFETIME_LEGACY_EARNED = intPreferencesKey("lifetime_legacy_earned")
        val TOTAL_LIVES_COMPLETED = intPreferencesKey("total_lives_completed")
        val REINCARNATION_UPGRADES_JSON = stringPreferencesKey("reincarnation_upgrades_json")
        val LEGACY_CLAIMED_IDS = stringSetPreferencesKey("legacy_claimed_character_ids")
    }

    val preferencesFlow: Flow<UserPreferences> = context.wuxiaDataStore.data.map { prefs ->
        val langCode = prefs[Keys.LANGUAGE] ?: AppLanguage.ARABIC.code
        val lang = AppLanguage.entries.find { it.code == langCode } ?: AppLanguage.ARABIC
        val playtimeJson = prefs[Keys.PLAYTIME_MAP_JSON] ?: "{}"
        UserPreferences(
            language = lang,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            arabicNumerals = prefs[Keys.ARABIC_NUMERALS] ?: false,
            dyslexiaFontEnabled = prefs[Keys.DYSLEXIA_FONT_ENABLED] ?: false,
            activeCharacterId = prefs[Keys.ACTIVE_CHAR_ID],
            textScale = (prefs[Keys.TEXT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.30f),
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            masterVolume = (prefs[Keys.MASTER_VOLUME] ?: 0.85f).coerceIn(0f, 1f),
            soundVolume = (prefs[Keys.SOUND_VOLUME] ?: 0.70f).coerceIn(0f, 1f),
            musicVolume = (prefs[Keys.MUSIC_VOLUME] ?: 0.45f).coerceIn(0f, 1f),
            typewriterSpeed = (prefs[Keys.TYPEWRITER_SPEED] ?: 2).coerceIn(1, 3),
            autoAdvanceDefault = prefs[Keys.AUTO_ADVANCE_DEFAULT] ?: false,
            colorblindMode = prefs[Keys.COLORBLIND_MODE] ?: false,
            romanceIntensity = (prefs[Keys.ROMANCE_INTENSITY] ?: 2).coerceIn(0, 2),
            violenceIntensity = (prefs[Keys.VIOLENCE_INTENSITY] ?: 2).coerceIn(0, 2),
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            seenHints = prefs[Keys.SEEN_HINTS] ?: emptySet(),
            slotPlaytimeSeconds = fromJsonLongMap(playtimeJson, "slot_playtime_json"),
            lastEpitaph = prefs[Keys.LAST_EPITAPH],
            legacyPoints = (prefs[Keys.LEGACY_POINTS] ?: 0).coerceAtLeast(0),
            lifetimeLegacyEarned = (prefs[Keys.LIFETIME_LEGACY_EARNED] ?: 0).coerceAtLeast(0),
            totalLivesCompleted = (prefs[Keys.TOTAL_LIVES_COMPLETED] ?: 0).coerceAtLeast(0),
            reincarnationUpgrades = fromJsonMap(prefs[Keys.REINCARNATION_UPGRADES_JSON] ?: "{}", "reincarnation_upgrades_json")
        )
    }.flowOn(Dispatchers.Default)

    val saveSlotsFlow: Flow<List<SaveMetadataEntity>> = saveDao.getAllSlots()

    fun observeCharacter(id: String): Flow<Character?> =
        characterDao.getCharacter(id).map { it?.toDomain() }.flowOn(Dispatchers.Default)

    suspend fun getCharacterOnce(id: String): Character? {
        val entity = characterDao.getCharacterOnce(id) ?: return null
        return withContext(Dispatchers.Default) { entity.toDomain() }
    }

    suspend fun getAllCharactersOnce(): List<Character> {
        val entities = characterDao.getAllOnce()
        return withContext(Dispatchers.Default) { entities.map { it.toDomain() } }
    }

    fun observeGossip(characterId: String): Flow<List<GossipItem>> =
        gossipDao.getForCharacter(characterId)
            .map { list -> list.map { it.toDomain() } }
            .flowOn(Dispatchers.Default)

    suspend fun getGossipOnce(characterId: String): List<GossipItem> {
        val entities = gossipDao.getForCharacterOnce(characterId)
        val items = withContext(Dispatchers.Default) { entities.map { it.toDomain() } }
        // Seed the identity cache with the DB truth: the ViewModel holds
        // this exact instance after a load/import, so its first persist
        // can skip rewriting unchanged gossip instead of rewriting the
        // whole list once. Over-cap legacy lists are not seeded; the
        // capped UI instance differs and the first persist rewrites it.
        if (items.size <= 150) lastSavedGossip = characterId to items
        return items
    }

    private fun slotEntity(character: Character, language: AppLanguage) = SaveMetadataEntity(
        slotId = "slot_${character.id}",
        characterId = character.id,
        characterName = character.name,
        currentAge = character.currentAge,
        generation = character.generation,
        realmLabel = character.cultivation.displayName(language),
        saveDate = System.currentTimeMillis()
    )

    suspend fun saveCharacter(
        character: Character,
        language: AppLanguage,
        activate: Boolean = true
    ) {
        // JSON mapping is CPU work: keep it off the caller's thread.
        val entity = withContext(Dispatchers.Default) { character.toEntity() }
        inTransaction {
            characterDao.insert(entity)
            saveDao.upsertSlot(slotEntity(character, language))
        }
        if (activate) {
            // DataStore last: a crash before this leaves the previous
            // active id, never an active id pointing at a half-written
            // character. Skipped entirely when already active (the
            // per-action persist path), avoiding a DataStore write and
            // a preferences re-emission on every action.
            setActiveCharacterId(character.id)
        }
    }

    /** Replace-set semantics: gossip removed in the UI (countered/trimmed)
     * is deleted from the DB too, instead of resurrecting on reload.
     * Choke point for the 150 cap: newest, then most-spread, survive.
     * Rewriting an unchanged list instance is skipped entirely. */
    suspend fun saveGossipList(characterId: String, items: List<GossipItem>) {
        val last = lastSavedGossip
        if (last != null && last.first == characterId && last.second === items) return
        val capped = withContext(Dispatchers.Default) {
            items.sortedWith(
                compareByDescending<GossipItem> { it.createdAge }
                    .thenByDescending { it.spreadCount }
            ).take(150)
        }
        inTransaction {
            gossipDao.deleteForCharacter(characterId)
            if (capped.isNotEmpty()) {
                gossipDao.insertAll(capped.map { it.copy(characterId = characterId).toEntity() })
            }
        }
        lastSavedGossip = characterId to items
    }

    suspend fun deleteSave(slotId: String, characterId: String) {
        if (lastSavedGossip?.first == characterId) lastSavedGossip = null
        inTransaction {
            saveDao.deleteSlot(slotId)
            characterDao.delete(characterId)
            gossipDao.deleteForCharacter(characterId)
        }
        context.wuxiaDataStore.edit { prefs ->
            val map = fromJsonLongMap(prefs[Keys.PLAYTIME_MAP_JSON] ?: "{}", "slot_playtime_json").toMutableMap()
            map.remove(characterId)
            prefs[Keys.PLAYTIME_MAP_JSON] = toJsonLongMap(map)
            if (prefs[Keys.ACTIVE_CHAR_ID] == characterId) prefs.remove(Keys.ACTIVE_CHAR_ID)
        }
    }

    suspend fun incrementPlaytime(characterId: String, deltaSeconds: Long) {
        if (deltaSeconds <= 0L) return
        context.wuxiaDataStore.edit { prefs ->
            val map = fromJsonLongMap(prefs[Keys.PLAYTIME_MAP_JSON] ?: "{}", "slot_playtime_json").toMutableMap()
            map[characterId] = (map[characterId] ?: 0L) + deltaSeconds
            prefs[Keys.PLAYTIME_MAP_JSON] = toJsonLongMap(map)
        }
    }

    suspend fun exportCharacterBundleJson(characterId: String): String? =
        withContext(Dispatchers.Default) {
            val character = getCharacterOnce(characterId) ?: return@withContext null
            val gossip = getGossipOnce(characterId).take(150)
            val prefs = preferencesFlow.first()
            val playtime = prefs.slotPlaytimeSeconds[characterId] ?: 0L
            val bundle = SaveBundle(
                version = SaveFormat.CURRENT_VERSION,
                character = character,
                gossip = gossip,
                playtimeSeconds = playtime
            )
            saveBundleAdapter.toJson(bundle)
        }


    // ------------------------------------------------ imported AI hygiene
    // core:data cannot depend on core:engine (AiSanitizer), so import
    // canonicalizes/dedupes/merges and applies protected rankings
    // BEFORE caps here, with model types only; the engine sanitizer
    // still runs on the next AI tick. Protected at caps: player's
    // house, spouse's house, feud/grave houses, head/heir members
    // and agents, unmatured kin, open crime cases.

    private fun importCanonicalRegion(raw: String): String? =
        runCatching { RegionId.valueOf(raw.trim().uppercase()) }
            .getOrNull()?.canonical()?.name

    private fun importFamilies(raw: Character): List<FamilyAgentState> {
        val spouseIds = raw.relationships
            .filter {
                it.isAlive && it.type == RelationshipType.SPOUSE &&
                    it.npcId.isNotBlank()
            }
            .map { it.npcId }.toSet()
        val merged = raw.expansion.ai.families
            .filter { it.familyId.isNotBlank() }
            .groupBy { it.familyId.trim().take(80) }
            .values
            .map { group ->
                val base = group.maxWithOrNull(
                    compareBy<FamilyAgentState> { it.memberIds.size }
                        .thenBy { it.memories.size }
                        .thenBy { it.resources }
                )!!
                base.copy(
                    memberIds = group.flatMap { it.memberIds }.distinct(),
                    memories = group.flatMap { it.memories },
                    goals = group.flatMap { it.goals },
                    alliedFamilyIds =
                        group.flatMap { it.alliedFamilyIds }.distinct(),
                    feudFamilyIds =
                        group.flatMap { it.feudFamilyIds }.distinct()
                )
            }
            .map { family ->
                val headId = family.headNpcId.trim().take(80)
                val heirId = family.heirNpcId.trim().take(80)
                val members = family.memberIds
                    .map { it.trim().take(80) }
                    .filter { it.isNotEmpty() }.distinct()
                val priority = listOf(headId, heirId)
                    .filter { it in members }
                val cappedMembers = if (
                    members.size <= AiCoreState.MAX_FAMILY_MEMBERS
                ) {
                    members.sorted()
                } else {
                    (priority + (members - priority.toSet()).sorted()
                        .take(
                            AiCoreState.MAX_FAMILY_MEMBERS - priority.size
                        )).sorted()
                }
                family.copy(
                    familyId = family.familyId.trim().take(80),
                    headNpcId = headId,
                    surname = family.surname.take(80),
                    regionId = importCanonicalRegion(family.regionId)
                        ?: "",
                    sectId = family.sectId.take(80),
                    memberIds = cappedMembers,
                    heirNpcId = heirId,
                    heirName = family.heirName.take(80),
                    doctrine = family.doctrine.entries
                        .take(32).associate { it.key to it.value },
                    memories = family.memories
                        .distinctBy { it.deedId }
                        .sortedByDescending { it.salience }
                        .take(AiCoreState.MAX_FAMILY_MEMORIES),
                    goals = family.goals
                        .distinctBy { it.kind to it.targetId }
                        .take(AiCoreState.MAX_GOALS_PER_AGENT),
                    alliedFamilyIds = family.alliedFamilyIds
                        .map { it.trim().take(80) }
                        .filter { it.isNotEmpty() }.distinct().sorted()
                        .take(AiCoreState.MAX_FAMILIES),
                    feudFamilyIds = family.feudFamilyIds
                        .map { it.trim().take(80) }
                        .filter { it.isNotEmpty() }.distinct().sorted()
                        .take(AiCoreState.MAX_FAMILIES),
                    lastMove = family.lastMove.take(64),
                    moveCooldowns = family.moveCooldowns.entries
                        .take(32).associate { it.key to it.value }
                )
            }
        fun rank(family: FamilyAgentState): Int = when {
            family.familyId == "family:player" -> 5
            family.headNpcId in spouseIds ||
                family.heirNpcId in spouseIds ||
                family.memberIds.any { it in spouseIds } -> 4
            "family:player" in family.feudFamilyIds -> 3
            family.memories.any {
                it.salience >= 40 && it.valence <= -30
            } -> 2
            "family:player" in family.alliedFamilyIds -> 1
            else -> 0
        }
        val capped = merged.sortedWith(
            compareByDescending<FamilyAgentState> { rank(it) }
                .thenByDescending {
                    it.resources + it.honor + it.cohesion +
                        kotlin.math.abs(it.stanceToPlayer)
                }.thenBy { it.familyId }
        ).take(AiCoreState.MAX_FAMILIES)
        val keptIds = capped.map { it.familyId }.toSet()
        return capped.map { family ->
            family.copy(
                alliedFamilyIds = family.alliedFamilyIds
                    .filter { it in keptIds && it != family.familyId },
                feudFamilyIds = family.feudFamilyIds
                    .filter { it in keptIds && it != family.familyId }
            )
        }.sortedBy { it.familyId }
    }

    private fun importKinLinks(
        raw: Character,
        families: List<FamilyAgentState>
    ): List<KinLink> {
        val headHeirIds = families
            .flatMap { listOf(it.headNpcId, it.heirNpcId) }
            .filter { it.isNotBlank() }.toSet()
        val merged = raw.expansion.ai.kinLinks
            .filter { it.npcId.isNotBlank() }
            .groupBy { it.npcId.trim().take(80) }
            .values
            .map { group ->
                val base = group.maxWithOrNull(
                    compareBy<KinLink> { it.inheritedDeedIds.size }
                        .thenBy { it.parentNpcIds.size }
                )!!
                base.copy(
                    npcId = base.npcId.trim().take(80),
                    familyId = base.familyId.trim().take(80),
                    parentNpcIds = group.flatMap { it.parentNpcIds }
                        .map { it.trim().take(80) }
                        .filter { it.isNotEmpty() }.distinct().sorted()
                        .take(4),
                    inheritedDeedIds =
                        group.flatMap { it.inheritedDeedIds }
                            .map { it.trim().take(80) }
                            .filter { it.isNotEmpty() }.distinct()
                            .sorted().take(12),
                    maturedAge = group.map { it.maturedAge }
                        .filter { it >= 0 }.minOrNull() ?: -1
                )
            }
        // One virtual-heir promise per house, stable id.
        val virtualByFamily = merged
            .filter { it.npcId.startsWith("heir:") && it.familyId.isNotBlank() }
            .groupBy { it.familyId }
        val seenVirtual = mutableSetOf<String>()
        val deduped = merged.mapNotNull { link ->
            val group = virtualByFamily[link.familyId]
            if (!link.npcId.startsWith("heir:") || group == null ||
                group.size <= 1
            ) {
                link
            } else if (!seenVirtual.add(link.familyId)) {
                null
            } else {
                link.copy(
                    npcId = "heir:${link.familyId}",
                    parentNpcIds = group.flatMap { it.parentNpcIds }
                        .distinct().sorted().take(4),
                    inheritedDeedIds =
                        group.flatMap { it.inheritedDeedIds }
                            .distinct().sorted().take(12),
                    maturedAge = group.map { it.maturedAge }
                        .filter { it >= 0 }.minOrNull() ?: -1
                )
            }
        }
        return deduped.sortedWith(
            compareBy<KinLink> { it.maturedAge >= 0 }
                .thenByDescending {
                    it.npcId in headHeirIds ||
                        "player" in it.parentNpcIds ||
                        it.npcId.startsWith("heir:")
                }
                .thenByDescending { it.inheritedDeedIds.size }
                .thenBy { it.npcId }
        ).take(AiCoreState.MAX_KIN_LINKS).sortedBy { it.npcId }
    }

    private fun importNpcAgents(
        raw: Character,
        families: List<FamilyAgentState>
    ): List<NpcAgentState> {
        val protectedIds = families
            .flatMap { listOf(it.headNpcId, it.heirNpcId) }
            .filter { it.isNotBlank() }.toSet() + raw.relationships
            .filter {
                it.isAlive && it.type == RelationshipType.SPOUSE &&
                    it.npcId.isNotBlank()
            }
            .map { it.npcId }
        return raw.expansion.ai.npcAgents
            .filter { it.npcId.isNotBlank() }
            .groupBy { it.npcId.trim().take(80) }
            .values
            .map { group ->
                group.maxWithOrNull(
                    compareBy<NpcAgentState> { it.memories.size }
                        .thenBy { it.goals.size }
                )!!
            }
            .sortedWith(
                compareByDescending<NpcAgentState> {
                    it.npcId.trim() in protectedIds
                }.thenByDescending {
                    it.memories.sumOf { memory -> memory.salience }
                }.thenBy { it.npcId }
            )
            .take(AiCoreState.MAX_NPC_AGENTS)
            .map { agent ->
                agent.copy(
                    npcId = agent.npcId.trim().take(80),
                    personality = agent.personality.entries
                        .take(32).associate { it.key to it.value },
                    goals = agent.goals
                        .distinctBy { it.kind to it.targetId }
                        .take(AiCoreState.MAX_GOALS_PER_AGENT),
                    memories = agent.memories
                        .distinctBy { it.deedId }
                        .sortedByDescending { it.salience }
                        .take(AiCoreState.MAX_MEMORIES_PER_AGENT),
                    actionCooldowns = agent.actionCooldowns.entries
                        .take(32).associate { it.key to it.value }
                )
            }
            .sortedBy { it.npcId }
    }

    private fun importSectAgents(raw: Character): List<SectAgentState> =
        raw.expansion.ai.sectAgents
            .filter { it.sectId.isNotBlank() }
            .groupBy { it.sectId.trim().take(80) }
            .values
            .map { group ->
                group.maxByOrNull { it.playerAttention + it.influence }!!
            }
            .sortedWith(
                compareByDescending<SectAgentState> {
                    it.sectId.trim() == raw.sectId
                }.thenBy { it.sectId }
            )
            .take(AiCoreState.MAX_SECT_AGENTS)
            .map { agent ->
                agent.copy(
                    sectId = agent.sectId.trim().take(80),
                    doctrine = agent.doctrine.entries
                        .take(32).associate { it.key to it.value },
                    moveCooldowns = agent.moveCooldowns.entries
                        .take(32).associate { it.key to it.value }
                )
            }
            .sortedBy { it.sectId }

    private fun importScheduled(
        raw: Character
    ): List<ScheduledConsequence> =
        raw.expansion.ai.scheduled
            .filter { it.id.isNotBlank() && it.kind.isNotBlank() }
            .groupBy { it.id.trim().take(80) }
            .values
            .map { group ->
                group.minWithOrNull(
                    compareBy<ScheduledConsequence> { it.fired }
                        .thenBy { it.dueAge }
                )!!
            }
            .sortedWith(
                compareBy<ScheduledConsequence> { it.fired }
                    .thenBy { it.dueAge }.thenBy { it.createdAge }
                    .thenBy { it.id }
            )
            .take(AiCoreState.MAX_SCHEDULED)
            .map { cons ->
                cons.copy(
                    id = cons.id.trim().take(80),
                    deedId = cons.deedId.trim().take(80),
                    kind = cons.kind.trim().take(64),
                    actorId = cons.actorId.trim().take(80)
                )
            }

    private fun importDeeds(
        raw: Character,
        scheduled: List<ScheduledConsequence>,
        kinLinks: List<KinLink>
    ): List<DeedRecord> {
        val protectedIds = scheduled.filter { !it.fired }
            .map { it.deedId }.toSet() +
            kinLinks.flatMap { it.inheritedDeedIds }
        return raw.expansion.ai.deeds
            .filter { it.id.isNotBlank() }
            .groupBy { it.id.trim().take(80) }
            .values
            .map { group ->
                group.maxByOrNull { it.severity + it.spread }!!
            }
            .sortedWith(
                compareByDescending<DeedRecord> {
                    it.id.trim() in protectedIds
                }.thenByDescending { it.severity }
                    .thenByDescending { it.age }.thenBy { it.id }
            )
            .take(AiCoreState.MAX_DEEDS)
            .map { deed ->
                deed.copy(
                    id = deed.id.trim().take(80),
                    witnessIds = deed.witnessIds
                        .map { it.trim().take(80) }
                        .filter { it.isNotEmpty() }.distinct().sorted()
                        .take(12),
                    audiences = deed.audiences.distinct().take(9),
                    targetId = deed.targetId.trim().take(80),
                    actorId = deed.actorId.trim().take(80)
                )
            }
            .sortedWith(compareBy({ it.age }, { it.id }))
    }

    private fun importMarkets(raw: Character): List<MarketState> =
        raw.expansion.ai.markets
            .mapNotNull { market ->
                val region = importCanonicalRegion(market.regionId)
                    ?: return@mapNotNull null
                market.copy(regionId = region)
            }
            .groupBy { it.regionId }
            .values
            .map { group ->
                group.maxWithOrNull(
                    compareBy<MarketState> { it.lastTickAge }
                        .thenBy { it.priceIndex.size }
                )!!
            }
            .sortedBy { it.regionId }
            .take(AiCoreState.MAX_MARKETS)
            .map { market ->
                market.copy(
                    priceIndex = market.priceIndex.entries
                        .take(8).associate { it.key to it.value },
                    supply = market.supply.entries
                        .take(8).associate { it.key to it.value },
                    demand = market.demand.entries
                        .take(8).associate { it.key to it.value },
                    controllingSectId = market.controllingSectId.take(80)
                )
            }

    private fun importWanted(raw: Character): List<WantedRecord> =
        raw.expansion.ai.wanted
            .mapNotNull { record ->
                val region = importCanonicalRegion(record.regionId)
                    ?: return@mapNotNull null
                if (record.authorityId.isBlank()) {
                    return@mapNotNull null
                }
                record.copy(
                    regionId = region,
                    authorityId = record.authorityId.trim().take(80)
                )
            }
            .groupBy { it.regionId to it.authorityId }
            .values
            .map { group ->
                val base = group.maxWithOrNull(
                    compareBy<WantedRecord> { it.heat }
                        .thenBy { it.bountySilver }
                )!!
                base.copy(
                    heat = group.maxOf { it.heat },
                    bountySilver = group.maxOf { it.bountySilver }
                        .coerceIn(0L, 10_000_000L),
                    evidence = group.maxOf { it.evidence },
                    investigation = group.maxOf { it.investigation },
                    status = base.status.take(64)
                )
            }
            .sortedWith(
                compareByDescending<WantedRecord> { it.heat }
                    .thenByDescending { it.bountySilver }
                    .thenBy { it.regionId }.thenBy { it.authorityId }
            )
            .take(AiCoreState.MAX_WANTED_RECORDS)
            .sortedWith(compareBy({ it.regionId }, { it.authorityId }))

    private fun importCrimeCases(
        raw: Character,
        scheduled: List<ScheduledConsequence>
    ): List<CrimeCase> {
        val pendingDeedIds = scheduled.filter { !it.fired }
            .map { it.deedId }.toSet()
        return raw.expansion.ai.crimeCases
            .filter { it.deedId.isNotBlank() }
            .groupBy { it.deedId.trim().take(80) }
            .values
            .map { group ->
                val base = group.maxWithOrNull(
                    compareBy<CrimeCase> { !it.resolved }
                        .thenBy { it.severity }
                )!!
                base.copy(
                    deedId = base.deedId.trim().take(80),
                    regionId = importCanonicalRegion(base.regionId) ?: "",
                    authorityId = base.authorityId.trim().take(80),
                    severity = group.maxOf { it.severity },
                    evidence = group.maxOf { it.evidence },
                    resolved = group.all { it.resolved }
                )
            }
            .sortedWith(
                compareBy<CrimeCase> { it.resolved }
                    .thenByDescending { it.deedId in pendingDeedIds }
                    .thenByDescending { it.severity }
                    .thenBy { it.deedId }
            )
            .take(AiCoreState.MAX_CRIME_CASES)
            .sortedWith(compareBy({ it.openedAge }, { it.deedId }))
    }

    // Phase 3 world state, mirroring AiSanitizer's caps/clamps with
    // model types only (core:data has no core:engine dependency):
    // canonical regions (legacy names fold, unknown drops — history
    // keeps "" instead), String-vocabulary kinds whitelisted, every
    // scale/age clamped, duplicates resolved deterministically, caps
    // at the AiCoreState limits, output sorted like the sanitizer.
    // History/era/disaster start ages may be negative (heir rebase),
    // so they clamp to -1000..1000 rather than 0..1000.

    /** String-vocabulary value: uppercased, [A-Z0-9_] only, capped. */
    private fun importVocab(raw: String): String =
        raw.trim().uppercase()
            .filter { it in 'A'..'Z' || it in '0'..'9' || it == '_' }
            .take(64)

    /** One territory per canonical region; first entry wins. */
    private fun importTerritories(raw: Character): List<TerritoryState> {
        val seen = mutableSetOf<String>()
        return raw.expansion.ai.territories.mapNotNull { territory ->
            val region = importCanonicalRegion(territory.regionId)
                ?: return@mapNotNull null
            if (!seen.add(region)) return@mapNotNull null
            val controller = territory.controllerSectId.trim().take(80)
            territory.copy(
                regionId = region,
                controllerSectId = controller,
                control = territory.control.coerceIn(0, 100),
                // A sect cannot contest its own hold.
                contestedBySectId = territory.contestedBySectId.trim()
                    .take(80)
                    .takeIf { it != controller } ?: "",
                warExhaustion = territory.warExhaustion.coerceIn(0, 100),
                truceUntilAge = territory.truceUntilAge
                    .coerceIn(-1, 1000),
                lastChangeAge = territory.lastChangeAge
                    .coerceIn(-1, 1000),
                safety = territory.safety.coerceIn(0, 100),
                lawStrictness = territory.lawStrictness.coerceIn(0, 100)
            )
        }.sortedBy { it.regionId }
            .take(AiCoreState.MAX_TERRITORIES)
    }

    /**
     * Active disasters: blank id, unknown region, or unknown kind
     * drops the entry; an unknown phase reads as WARNING. Duplicate
     * ids keep the first entry; over the cap the gravest survive.
     */
    private fun importDisasters(raw: Character): List<DisasterState> {
        val seen = mutableSetOf<String>()
        val cleaned = raw.expansion.ai.disasters.mapNotNull { disaster ->
            val id = disaster.id.trim().take(80)
            if (id.isEmpty() || !seen.add(id)) return@mapNotNull null
            val region = importCanonicalRegion(disaster.regionId)
                ?: return@mapNotNull null
            val kind = importVocab(disaster.kind)
            if (DisasterKind.entries.none { it.name == kind }) {
                return@mapNotNull null
            }
            disaster.copy(
                id = id,
                kind = kind,
                regionId = region,
                severity = disaster.severity.coerceIn(0, 100),
                phase = importVocab(disaster.phase)
                    .takeIf { phase ->
                        DisasterPhase.entries.any { it.name == phase }
                    } ?: "WARNING",
                startedAge = disaster.startedAge.coerceIn(-1000, 1000),
                yearsLeft = disaster.yearsLeft.coerceIn(0, 20),
                forewarnedAge = disaster.forewarnedAge.coerceIn(-1, 1000)
            )
        }
        val capped = if (cleaned.size <= AiCoreState.MAX_ACTIVE_DISASTERS) {
            cleaned
        } else {
            cleaned.sortedWith(
                compareByDescending<DisasterState> { it.severity }
                    .thenBy { it.startedAge }
                    .thenBy { it.id }
            ).take(AiCoreState.MAX_ACTIVE_DISASTERS)
        }
        return capped.sortedWith(compareBy({ it.startedAge }, { it.id }))
    }

    /** One population entry per canonical region, first wins. */
    private fun importPopulations(
        raw: Character
    ): List<RegionPopulation> {
        val seen = mutableSetOf<String>()
        return raw.expansion.ai.populations.mapNotNull { population ->
            val region = importCanonicalRegion(population.regionId)
                ?: return@mapNotNull null
            if (!seen.add(region)) return@mapNotNull null
            population.copy(
                regionId = region,
                populationIndex = population.populationIndex
                    .coerceIn(20, 200),
                prosperity = population.prosperity.coerceIn(0, 100),
                lastMigrationAge = population.lastMigrationAge
                    .coerceIn(-100, 1000)
            )
        }.sortedBy { it.regionId }
            .take(AiCoreState.MAX_POPULATIONS)
    }

    /**
     * The current era: an unknown kind reads as PROSPERITY rather
     * than dropping the era; indices clamp to 0..100, ages to the
     * sane stamp range, and an end before the start unschedules.
     */
    private fun importEra(raw: Character): EraState {
        val era = raw.expansion.ai.era
        val startedAge = era.startedAge.coerceIn(-1000, 1000)
        val endsAge = era.endsAge.coerceIn(-1, 1000)
        return era.copy(
            kind = importVocab(era.kind)
                .takeIf { kind ->
                    EraKind.entries.any { it.name == kind }
                } ?: "PROSPERITY",
            startedAge = startedAge,
            endsAge = if (endsAge >= 0 && endsAge < startedAge) {
                -1
            } else {
                endsAge
            },
            turmoilIndex = era.turmoilIndex.coerceIn(0, 100),
            prosperityIndex = era.prosperityIndex.coerceIn(0, 100)
        )
    }

    /**
     * Finished eras: unknown kind drops the record, exact
     * duplicates collapse, most recently ended survive the cap.
     */
    private fun importEraHistory(raw: Character): List<EraRecord> {
        val cleaned = raw.expansion.ai.eraHistory.mapNotNull { record ->
            val kind = importVocab(record.kind)
            if (EraKind.entries.none { it.name == kind }) {
                return@mapNotNull null
            }
            record.copy(
                kind = kind,
                startedAge = record.startedAge.coerceIn(-1000, 1000),
                endedAge = record.endedAge.coerceIn(-1000, 1000)
            )
        }.distinctBy {
            listOf(it.kind, it.startedAge, it.endedAge, it.nameSeed)
        }
        val capped = if (cleaned.size <= AiCoreState.MAX_ERA_HISTORY) {
            cleaned
        } else {
            cleaned.sortedWith(
                compareByDescending<EraRecord> { it.endedAge }
                    .thenByDescending { it.startedAge }
                    .thenBy { it.kind }
                    .thenBy { it.nameSeed }
            ).take(AiCoreState.MAX_ERA_HISTORY)
        }
        return capped.sortedWith(
            compareBy(
                { it.startedAge }, { it.endedAge },
                { it.kind }, { it.nameSeed }
            )
        )
    }

    /**
     * World history: an entry with no text in any language drops;
     * region canonicalizes or reads ""; kind is free vocabulary,
     * eraKind whitelisted or "". Text truncates to 300 chars per
     * language (chronicle rule) before dedupe. Prune keeps
     * importance 3 first, then 2, then 1, newest inside each band.
     */
    private fun importWorldHistory(
        raw: Character
    ): List<WorldHistoryEntry> {
        val cleaned = raw.expansion.ai.worldHistory
            .filter {
                it.textEn.isNotBlank() || it.textAr.isNotBlank() ||
                    it.textZh.isNotBlank()
            }
            .map { entry ->
                entry.copy(
                    age = entry.age.coerceIn(-1000, 1000),
                    kind = importVocab(entry.kind),
                    regionId = importCanonicalRegion(entry.regionId)
                        ?: "",
                    actorId = entry.actorId.trim().take(80),
                    eraKind = importVocab(entry.eraKind)
                        .takeIf { kind ->
                            EraKind.entries.any { it.name == kind }
                        } ?: "",
                    textEn = entry.textEn.take(300),
                    textAr = entry.textAr.take(300),
                    textZh = entry.textZh.take(300),
                    importance = entry.importance.coerceIn(1, 3)
                )
            }
            .distinctBy {
                listOf(
                    it.age, it.kind, it.regionId, it.actorId, it.textEn
                )
            }
        val capped = if (cleaned.size <= AiCoreState.MAX_WORLD_HISTORY) {
            cleaned
        } else {
            cleaned.sortedWith(
                compareByDescending<WorldHistoryEntry> { it.importance }
                    .thenByDescending { it.age }
                    .thenBy { it.kind }
                    .thenBy { it.regionId }
                    .thenBy { it.actorId }
                    .thenBy { it.textEn }
            ).take(AiCoreState.MAX_WORLD_HISTORY)
        }
        return capped.sortedWith(
            compareBy(
                { it.age }, { it.kind }, { it.regionId },
                { it.actorId }, { it.textEn }
            )
        )
    }

    /**
     * Migrations: both ends must canonicalize to different regions;
     * exact duplicates collapse; over the cap the newest survive.
     */
    private fun importMigrations(
        raw: Character
    ): List<MigrationRecord> {
        val cleaned = raw.expansion.ai.migrations
            .mapNotNull { migration ->
                val from = importCanonicalRegion(migration.fromRegionId)
                    ?: return@mapNotNull null
                val to = importCanonicalRegion(migration.toRegionId)
                    ?: return@mapNotNull null
                if (from == to) return@mapNotNull null
                migration.copy(
                    age = migration.age.coerceIn(-1000, 1000),
                    fromRegionId = from,
                    toRegionId = to,
                    familyId = migration.familyId.trim().take(80),
                    households = migration.households
                        .coerceIn(0, 10_000),
                    reason = importVocab(migration.reason)
                )
            }.distinctBy {
                listOf(
                    it.age, it.fromRegionId, it.toRegionId,
                    it.familyId, it.households, it.reason
                )
            }
        val capped = if (cleaned.size <= AiCoreState.MAX_MIGRATIONS) {
            cleaned
        } else {
            cleaned.sortedWith(
                compareByDescending<MigrationRecord> { it.age }
                    .thenBy { it.fromRegionId }
                    .thenBy { it.toRegionId }
                    .thenBy { it.familyId }
                    .thenByDescending { it.households }
                    .thenBy { it.reason }
            ).take(AiCoreState.MAX_MIGRATIONS)
        }
        return capped.sortedWith(
            compareBy(
                { it.age }, { it.fromRegionId }, { it.toRegionId },
                { it.familyId }, { it.households }, { it.reason }
            )
        )
    }

    suspend fun importCharacterBundleJson(json: String, language: AppLanguage): Character? =
        withContext(Dispatchers.Default) { importCharacterBundleJsonInternal(json, language) }

    private suspend fun importCharacterBundleJsonInternal(
        json: String,
        language: AppLanguage
    ): Character? {
        // Defensive load: an imported bundle is untrusted input. Refuse
        // oversized payloads and saves written by a newer format version
        // instead of half-applying them over a good chronicle.
        if (json.length > SaveFormat.MAX_IMPORT_CHARS) return null
        val parsed = runCatching { saveBundleAdapter.fromJson(json.trim()) }.getOrNull()
            ?: return null
        if (parsed.version !in 1..SaveFormat.CURRENT_VERSION) return null
        val raw = parsed.character
        // Canonicalize/dedupe/protect imported AI before any cap.
        val importedFamilies = importFamilies(raw)
        val importedKinLinks = importKinLinks(raw, importedFamilies)
        val importedScheduled = importScheduled(raw)
        val safeChar = raw.copy(
            id = raw.id.ifBlank { "char_imp_${System.currentTimeMillis()}" },
            name = raw.name.trim().take(40).ifBlank { "Nameless" },
            currentAge = raw.currentAge.coerceIn(0, 10_000),
            maxAge = raw.maxAge.coerceIn(1, 10_000),
            generation = raw.generation.coerceIn(1, 10_000),
            stats = raw.stats.clamped(),
            sectRankIndex = raw.sectRankIndex.coerceAtLeast(0),
            relationships = raw.relationships.take(500),
            techniques = raw.techniques.take(500),
            inventory = raw.inventory.take(500),
            propertyValue = raw.propertyValue.coerceAtLeast(0L),
            debt = raw.debt.coerceAtLeast(0L),
            careerSalary = raw.careerSalary.coerceAtLeast(0L),
            bounty = raw.bounty.coerceAtLeast(0L),
            prisonYearsLeft = raw.prisonYearsLeft.coerceAtLeast(0),
            mourningYearsLeft = raw.mourningYearsLeft.coerceAtLeast(0),
            lifeLog = raw.lifeLog.takeLast(2_000),
            expansion = raw.expansion.copy(
                // Sane cap: a crafted near-Long.MAX_VALUE counter would
                // overflow on the next persistState increment.
                actionCounter = raw.expansion.actionCounter.coerceIn(0L, 1_000_000_000L),
                // Drop unusable queue entries (blank id, no choices to
                // resolve with, impossible age window), dedupe by id,
                // clamp the window, and keep the newest entries.
                // Cap aligned with GameEngine.MAX_PENDING_EVENTS.
                pendingEvents = raw.expansion.pendingEvents
                    .filter { event ->
                        event.id.isNotBlank() && event.choices.isNotEmpty() &&
                            event.minAge in 0..120 && event.maxAge >= event.minAge
                    }
                    .distinctBy { it.id }
                    .map { event ->
                        event.copy(
                            maxAge = event.maxAge.coerceAtMost(10_000),
                            choices = event.choices.take(6)
                        )
                    }
                    .takeLast(8),
                // AI state is untrusted on import too: cap every list/map
                // at the AiCoreState limits and truncate chronicle text,
                // so a crafted bundle cannot bloat the save or the UI.
                // Pending consequences are kept ahead of fired ones.
                ai = raw.expansion.ai.copy(
                    npcAgents = importNpcAgents(raw, importedFamilies),
                    sectAgents = importSectAgents(raw),
                    diplomacy = raw.expansion.ai.diplomacy.entries
                        .map { (key, value) ->
                            val parts = key.split("|")
                                .map { it.trim() }
                            val canonical = if (parts.size == 2 &&
                                parts.all { it.isNotEmpty() }
                            ) {
                                parts.sorted().joinToString("|")
                            } else {
                                key.trim()
                            }
                            canonical to value
                        }
                        .distinctBy { it.first }
                        .take(45).associate { it.first to it.second },
                    deeds = importDeeds(
                        raw, importedScheduled, importedKinLinks
                    ),
                    audienceReputation = raw.expansion.ai.audienceReputation
                        .entries.take(9).associate { it.key to it.value },
                    scheduled = importedScheduled,
                    director = raw.expansion.ai.director.copy(
                        categoryLastFiredAge = raw.expansion.ai.director
                            .categoryLastFiredAge.entries.take(24)
                            .associate { it.key to it.value }
                    ),
                    chronicle = raw.expansion.ai.chronicle
                        .distinctBy {
                            listOf(
                                it.age, it.kind, it.actorId, it.deedId,
                                it.textEn
                            )
                        }
                        .takeLast(AiCoreState.MAX_CHRONICLE)
                        .map { entry ->
                            entry.copy(
                                textEn = entry.textEn.take(300),
                                textAr = entry.textAr.take(300),
                                textZh = entry.textZh.take(300)
                            )
                        },
                    templateLastFiredAge = raw.expansion.ai
                        .templateLastFiredAge.entries.take(32)
                        .associate { it.key to it.value },
                    families = importedFamilies,
                    kinLinks = importedKinLinks,
                    markets = importMarkets(raw),
                    wanted = importWanted(raw),
                    crimeCases = importCrimeCases(raw, importedScheduled),
                    territories = importTerritories(raw),
                    disasters = importDisasters(raw),
                    populations = importPopulations(raw),
                    era = importEra(raw),
                    eraHistory = importEraHistory(raw),
                    worldHistory = importWorldHistory(raw),
                    migrations = importMigrations(raw)
                ),
                livingWorld = raw.expansion.livingWorld.copy(
                    echoes = raw.expansion.livingWorld.echoes
                        .distinctBy { it.chainId to it.stage }
                        .takeLast(12),
                    rumors = raw.expansion.livingWorld.rumors
                        .distinctBy { it.id }
                        .takeLast(6).map {
                            it.copy(spread = it.spread.coerceIn(0, 100), distortion = it.distortion.coerceIn(0, 100))
                        },
                    sectStandings = raw.expansion.livingWorld.sectStandings.take(64).map {
                        it.copy(standing = it.standing.coerceIn(-100, 100))
                    },
                    obligations = raw.expansion.livingWorld.obligations
                        .distinctBy { it.id }
                        .takeLast(10),
                    newsArchive = raw.expansion.livingWorld.newsArchive.take(24)
                )
            )
        )
        // Never overwrite an existing life: on id collision the import gets
        // a fresh id and the existing chronicle is preserved untouched.
        val finalChar = if (characterDao.exists(safeChar.id)) {
            safeChar.copy(id = "char_imp_${UUID.randomUUID()}")
        } else {
            safeChar
        }
        // Gossip ids are a global primary key with REPLACE inserts: if
        // the character id changed (blank or collision re-mint), keeping
        // the bundle's gossip ids would steal the original save's gossip
        // rows. Re-mint them for the imported copy.
        val characterIdChanged = finalChar.id != raw.id
        val fixedGossip = parsed.gossip
            .distinctBy { it.id }
            .take(150)
            .map { item ->
                if (characterIdChanged) {
                    item.copy(id = "gossip_imp_${UUID.randomUUID()}", characterId = finalChar.id)
                } else {
                    item.copy(characterId = finalChar.id)
                }
            }
        val safePlaytime = parsed.playtimeSeconds.coerceIn(0L, 315_576_000L) // <= 10 years
        lastSavedGossip = null
        inTransaction {
            characterDao.insert(finalChar.toEntity())
            saveDao.upsertSlot(slotEntity(finalChar, language))
            // Always replace gossip, including with an empty list.
            gossipDao.deleteForCharacter(finalChar.id)
            if (fixedGossip.isNotEmpty()) {
                gossipDao.insertAll(fixedGossip.map { it.toEntity() })
            }
        }
        // DataStore last; always set playtime, including zero, so an import
        // is never a silent merge with a previous life.
        context.wuxiaDataStore.edit { prefs ->
            val map = fromJsonLongMap(prefs[Keys.PLAYTIME_MAP_JSON] ?: "{}", "slot_playtime_json").toMutableMap()
            map[finalChar.id] = safePlaytime
            prefs[Keys.PLAYTIME_MAP_JSON] = toJsonLongMap(map)
            prefs[Keys.ACTIVE_CHAR_ID] = finalChar.id
        }
        return finalChar
    }

    suspend fun resetAllData() {
        lastSavedGossip = null
        inTransaction {
            characterDao.deleteAll()
            saveDao.deleteAllSlots()
            gossipDao.deleteAll()
        }
        context.wuxiaDataStore.edit { prefs ->
            prefs.remove(Keys.ACTIVE_CHAR_ID)
            prefs.remove(Keys.PLAYTIME_MAP_JSON)
            prefs.remove(Keys.LAST_EPITAPH)
            prefs.remove(Keys.SEEN_HINTS)
            prefs.remove(Keys.LEGACY_POINTS)
            prefs.remove(Keys.LIFETIME_LEGACY_EARNED)
            prefs.remove(Keys.TOTAL_LIVES_COMPLETED)
            prefs.remove(Keys.REINCARNATION_UPGRADES_JSON)
            prefs.remove(Keys.LEGACY_CLAIMED_IDS)
            prefs[Keys.ONBOARDING_COMPLETED] = false
        }
    }

    /** Idempotent per character id: the claim record and the points land in
     * one atomic DataStore edit, so a crash, retry, or double-tap can never
     * grant the same life's legacy twice. Returns true only when granted. */
    suspend fun claimLegacyPoints(characterId: String, delta: Int): Boolean {
        if (delta <= 0) return false
        var granted = false
        context.wuxiaDataStore.edit { prefs ->
            val claimed = prefs[Keys.LEGACY_CLAIMED_IDS] ?: emptySet()
            if (characterId !in claimed) {
                val current = (prefs[Keys.LEGACY_POINTS] ?: 0).coerceAtLeast(0)
                val lifetime = (prefs[Keys.LIFETIME_LEGACY_EARNED] ?: 0).coerceAtLeast(0)
                val lives = (prefs[Keys.TOTAL_LIVES_COMPLETED] ?: 0).coerceAtLeast(0)
                prefs[Keys.LEGACY_POINTS] = current + delta
                prefs[Keys.LIFETIME_LEGACY_EARNED] = lifetime + delta
                prefs[Keys.TOTAL_LIVES_COMPLETED] = lives + 1
                prefs[Keys.LEGACY_CLAIMED_IDS] = claimed + characterId
                granted = true
            }
        }
        return granted
    }

    suspend fun purchaseReincarnationUpgrade(upgradeId: com.example.data.model.ReincarnationUpgradeId): Boolean {
        var purchased = false
        context.wuxiaDataStore.edit { prefs ->
            val points = (prefs[Keys.LEGACY_POINTS] ?: 0).coerceAtLeast(0)
            val currentMap = fromJsonMap(prefs[Keys.REINCARNATION_UPGRADES_JSON] ?: "{}", "reincarnation_upgrades_json").toMutableMap()
            val curLevel = (currentMap[upgradeId.name] ?: 0).coerceAtLeast(0)
            if (curLevel < upgradeId.maxLevel) {
                val cost = upgradeId.costForNextLevel(curLevel)
                if (points >= cost) {
                    prefs[Keys.LEGACY_POINTS] = points - cost
                    currentMap[upgradeId.name] = curLevel + 1
                    prefs[Keys.REINCARNATION_UPGRADES_JSON] = toJsonMap(currentMap)
                    purchased = true
                }
            }
        }
        return purchased
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.wuxiaDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        context.wuxiaDataStore.edit { it[Keys.REDUCED_MOTION] = enabled }
    }

    suspend fun setArabicNumerals(enabled: Boolean) {
        context.wuxiaDataStore.edit { it[Keys.ARABIC_NUMERALS] = enabled }
    }

    suspend fun setDyslexiaFontEnabled(enabled: Boolean) {
        context.wuxiaDataStore.edit { it[Keys.DYSLEXIA_FONT_ENABLED] = enabled }
    }

    suspend fun setTextScale(scale: Float) {
        context.wuxiaDataStore.edit { it[Keys.TEXT_SCALE] = scale.coerceIn(0.85f, 1.30f) }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.wuxiaDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setMasterVolume(volume: Float) {
        context.wuxiaDataStore.edit { it[Keys.MASTER_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setSoundVolume(volume: Float) {
        context.wuxiaDataStore.edit { it[Keys.SOUND_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setMusicVolume(volume: Float) {
        context.wuxiaDataStore.edit { it[Keys.MUSIC_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setTypewriterSpeed(speed: Int) {
        context.wuxiaDataStore.edit { it[Keys.TYPEWRITER_SPEED] = speed.coerceIn(1, 3) }
    }

    suspend fun setAutoAdvanceDefault(enabled: Boolean) {
        context.wuxiaDataStore.edit { it[Keys.AUTO_ADVANCE_DEFAULT] = enabled }
    }

    suspend fun setColorblindMode(enabled: Boolean) {
        context.wuxiaDataStore.edit { it[Keys.COLORBLIND_MODE] = enabled }
    }

    suspend fun setRomanceIntensity(level: Int) {
        context.wuxiaDataStore.edit { it[Keys.ROMANCE_INTENSITY] = level.coerceIn(0, 2) }
    }

    suspend fun setViolenceIntensity(level: Int) {
        context.wuxiaDataStore.edit { it[Keys.VIOLENCE_INTENSITY] = level.coerceIn(0, 2) }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.wuxiaDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun markHintSeen(hintKey: String) {
        context.wuxiaDataStore.edit { prefs ->
            val current = prefs[Keys.SEEN_HINTS] ?: emptySet()
            prefs[Keys.SEEN_HINTS] = current + hintKey
        }
    }

    suspend fun setLastEpitaph(epitaph: String?) {
        context.wuxiaDataStore.edit { prefs ->
            if (epitaph.isNullOrBlank()) prefs.remove(Keys.LAST_EPITAPH)
            else prefs[Keys.LAST_EPITAPH] = epitaph
        }
    }

    suspend fun setActiveCharacterId(id: String?) {
        // Skip the DataStore write (and the preferences re-emission it
        // triggers) when the stored value already matches.
        val current = context.wuxiaDataStore.data.first()[Keys.ACTIVE_CHAR_ID]
        if (current == id) return
        context.wuxiaDataStore.edit { prefs ->
            if (id == null) prefs.remove(Keys.ACTIVE_CHAR_ID)
            else prefs[Keys.ACTIVE_CHAR_ID] = id
        }
    }

    private fun Character.toEntity(): CharacterEntity = CharacterEntity(
        id = id,
        name = name,
        gender = gender.name,
        birthYear = birthYear,
        currentAge = currentAge,
        maxAge = maxAge,
        seed = seed,
        generation = generation,
        heirOf = heirOf,
        statsJson = statsAdapter.toJson(stats),
        traitsJson = toJsonList(traits.map { it.name }),
        cultivationJson = cultivationAdapter.toJson(cultivation),
        locationJson = locationAdapter.toJson(location),
        sectId = sectId,
        sectRankIndex = sectRankIndex,
        relationshipsJson = toJsonList(relationships),
        techniquesJson = toJsonList(techniques),
        inventoryJson = toJsonList(inventory),
        propertyValue = propertyValue,
        achievementsJson = toJsonList(achievements),
        ribbonsJson = toJsonList(ribbons),
        flagsJson = toJsonList(flags.toList()),
        activityCooldownsJson = toJsonMap(activityCooldowns),
        lifeLogJson = toJsonList(lifeLog),
        bloodlineHistoryJson = toJsonList(bloodlineHistory),
        isAlive = isAlive,
        causeOfDeath = causeOfDeath,
        mourningYearsLeft = mourningYearsLeft,
        expansionJson = expansionAdapter.toJson(expansion),
        debt = debt,
        careerTitleEn = careerTitleEn,
        careerTitleAr = careerTitleAr,
        careerTitleZh = careerTitleZh,
        careerSalary = careerSalary,
        bounty = bounty,
        prisonYearsLeft = prisonYearsLeft,
        trainedThisYear = trainedThisYear,
        studiedThisYear = studiedThisYear,
        equipmentJson = equipmentAdapter.toJson(equipment),
        consequenceFlagsJson = toJsonList(consequenceFlags)
    )

    private fun CharacterEntity.toDomain(): Character = Character(
        id = id,
        name = name,
        gender = try {
            Gender.valueOf(gender)
        } catch (e: IllegalArgumentException) {
            throw SaveDataException("gender", e)
        },
        birthYear = birthYear,
        currentAge = currentAge,
        maxAge = maxAge,
        seed = seed,
        generation = generation,
        heirOf = heirOf,
        stats = parseObject(statsJson, "statsJson", Stats::class.java),
        traits = fromJsonList<String>(traitsJson, "traitsJson").map {
            try {
                Trait.valueOf(it)
            } catch (e: IllegalArgumentException) {
                throw SaveDataException("traitsJson", e)
            }
        },
        cultivation = parseObject(cultivationJson, "cultivationJson", Cultivation::class.java),
        location = parseObject(locationJson, "locationJson", Location::class.java),
        sectId = sectId,
        sectRankIndex = sectRankIndex,
        relationships = fromJsonList(relationshipsJson, "relationshipsJson"),
        techniques = fromJsonList(techniquesJson, "techniquesJson"),
        inventory = fromJsonList(inventoryJson, "inventoryJson"),
        propertyValue = propertyValue,
        achievements = fromJsonList(achievementsJson, "achievementsJson"),
        ribbons = fromJsonList(ribbonsJson, "ribbonsJson"),
        flags = fromJsonList<String>(flagsJson, "flagsJson").toSet(),
        activityCooldowns = fromJsonMap(activityCooldownsJson, "activityCooldownsJson"),
        lifeLog = fromJsonList(lifeLogJson, "lifeLogJson"),
        bloodlineHistory = fromJsonList(bloodlineHistoryJson, "bloodlineHistoryJson"),
        isAlive = isAlive,
        causeOfDeath = causeOfDeath,
        mourningYearsLeft = mourningYearsLeft,
        expansion = if (expansionJson.isBlank() || expansionJson == "{}") {
            CharacterExpansionState()
        } else {
            parseObject(expansionJson, "expansionJson", CharacterExpansionState::class.java)
        },
        debt = debt,
        careerTitleEn = careerTitleEn,
        careerTitleAr = careerTitleAr,
        careerTitleZh = careerTitleZh,
        careerSalary = careerSalary,
        bounty = bounty,
        prisonYearsLeft = prisonYearsLeft,
        trainedThisYear = trainedThisYear,
        studiedThisYear = studiedThisYear,
        equipment = if (equipmentJson.isBlank() || equipmentJson == "{}") {
            Equipment()
        } else {
            parseObject(equipmentJson, "equipmentJson", Equipment::class.java)
        },
        consequenceFlags = fromJsonList(consequenceFlagsJson, "consequenceFlagsJson")
    )

    private fun GossipItem.toEntity(): GossipEntity = GossipEntity(
        id = id,
        characterId = characterId,
        contentEn = contentEn,
        contentAr = contentAr,
        contentZh = contentZh,
        type = type.name,
        sentiment = sentiment.name,
        originCity = originCity,
        spreadCount = spreadCount,
        createdAge = createdAge
    )

    private fun GossipEntity.toDomain(): GossipItem = GossipItem(
        id = id,
        characterId = characterId,
        contentEn = contentEn,
        contentAr = contentAr,
        contentZh = contentZh,
        type = try {
            GossipType.valueOf(type)
        } catch (e: IllegalArgumentException) {
            throw SaveDataException("gossip.type", e)
        },
        sentiment = try {
            GossipSentiment.valueOf(sentiment)
        } catch (e: IllegalArgumentException) {
            throw SaveDataException("gossip.sentiment", e)
        },
        originCity = originCity,
        spreadCount = spreadCount,
        createdAge = createdAge
    )

    private inline fun <reified T> toJsonList(list: List<T>): String =
        listAdapter(T::class.java).toJson(list)

    private fun <T> parseObject(json: String, field: String, clazz: Class<T>): T =
        try {
            objectAdapter(clazz).fromJson(json) ?: throw SaveDataException(field)
        } catch (e: SaveDataException) {
            throw e
        } catch (e: Exception) {
            throw SaveDataException(field, e)
        }

    // Strict parsing: corrupt stored JSON throws SaveDataException so the
    // load fails visibly and the raw row is never overwritten with emptied
    // state. Never substitute empty collections here.
    private inline fun <reified T> fromJsonList(json: String, field: String): List<T> {
        return try {
            listAdapter(T::class.java).fromJson(json) ?: throw SaveDataException(field)
        } catch (e: SaveDataException) {
            throw e
        } catch (e: Exception) {
            throw SaveDataException(field, e)
        }
    }

    private fun toJsonMap(map: Map<String, Int>): String = intMapAdapter.toJson(map)

    private fun fromJsonMap(json: String, field: String): Map<String, Int> {
        return try {
            intMapAdapter.fromJson(json) ?: throw SaveDataException(field)
        } catch (e: SaveDataException) {
            throw e
        } catch (e: Exception) {
            throw SaveDataException(field, e)
        }
    }

    private fun toJsonLongMap(map: Map<String, Long>): String = longMapAdapter.toJson(map)

    private fun fromJsonLongMap(json: String, field: String): Map<String, Long> {
        return try {
            longMapAdapter.fromJson(json) ?: throw SaveDataException(field)
        } catch (e: SaveDataException) {
            throw e
        } catch (e: Exception) {
            throw SaveDataException(field, e)
        }
    }
}
