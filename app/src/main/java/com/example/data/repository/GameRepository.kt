package com.example.data.repository

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.db.CharacterDao
import com.example.data.db.CharacterEntity
import com.example.data.db.GossipDao
import com.example.data.db.GossipEntity
import com.example.data.db.MoshiProvider
import com.example.data.db.SaveDao
import androidx.room.withTransaction
import com.example.data.db.SaveMetadataEntity
import com.example.data.db.WuxiaDatabase
import com.example.data.model.AppLanguage
import com.example.data.model.Character
import com.example.data.model.Cultivation
import com.example.data.model.Gender
import com.example.data.model.GossipItem
import com.example.data.model.GossipSentiment
import com.example.data.model.GossipType
import com.example.data.model.Location
import com.example.data.model.Stats
import com.example.data.model.Trait
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Types
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "wuxia_preferences")

@JsonClass(generateAdapter = true)
data class SaveBundle(
    val version: Int = 1,
    val character: Character,
    val gossip: List<GossipItem> = emptyList(),
    val playtimeSeconds: Long = 0L
)

@Immutable
data class UserPreferences(
    val language: AppLanguage = AppLanguage.ARABIC,
    val reducedMotion: Boolean = false,
    val arabicNumerals: Boolean = false,
    val dyslexiaFontEnabled: Boolean = false,
    val activeCharacterId: String? = null,
    val textScale: Float = 1.0f,
    val hapticsEnabled: Boolean = true,
    val masterVolume: Float = 0.85f,
    val soundVolume: Float = 0.70f,
    val musicVolume: Float = 0.45f,
    val typewriterSpeed: Int = 2,
    val autoAdvanceDefault: Boolean = false,
    val colorblindMode: Boolean = false,
    val romanceIntensity: Int = 2,
    val violenceIntensity: Int = 2,
    val onboardingCompleted: Boolean = false,
    val seenHints: Set<String> = emptySet(),
    val slotPlaytimeSeconds: Map<String, Long> = emptyMap(),
    val lastEpitaph: String? = null
)

class GameRepository(
    private val context: Context,
    private val characterDao: CharacterDao,
    private val saveDao: SaveDao,
    private val gossipDao: GossipDao,
    private val database: WuxiaDatabase? = null
) {
    companion object {
        const val CURRENT_SAVE_VERSION = 1
        private const val MAX_IMPORT_JSON_BYTES = 2 * 1024 * 1024
    }

    private suspend fun <T> runInTransaction(block: suspend () -> T): T {
        val db = database
        return if (db != null) db.withTransaction { block() } else block()
    }
    private val moshi = MoshiProvider.moshi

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
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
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
            slotPlaytimeSeconds = fromJsonLongMap(playtimeJson),
            lastEpitaph = prefs[Keys.LAST_EPITAPH]
        )
    }

    val saveSlotsFlow: Flow<List<SaveMetadataEntity>> = saveDao.getAllSlots()

    fun observeCharacter(id: String): Flow<Character?> =
        characterDao.getCharacter(id).map { it?.toDomain() }

    suspend fun getCharacterOnce(id: String): Character? =
        characterDao.getCharacterOnce(id)?.toDomain()

    suspend fun getAllCharactersOnce(): List<Character> =
        characterDao.getAllOnce().map { it.toDomain() }

    fun observeGossip(characterId: String): Flow<List<GossipItem>> =
        gossipDao.getForCharacter(characterId).map { list -> list.map { it.toDomain() } }

    suspend fun getGossipOnce(characterId: String): List<GossipItem> =
        gossipDao.getForCharacterOnce(characterId).map { it.toDomain() }

    suspend fun saveCharacter(character: Character, language: AppLanguage) {
        runInTransaction {
            characterDao.insert(character.toEntity())
            saveDao.upsertSlot(
                SaveMetadataEntity(
                    slotId = "slot_${character.id}",
                    characterId = character.id,
                    characterName = character.name,
                    currentAge = character.currentAge,
                    generation = character.generation,
                    realmLabel = character.cultivation.displayName(language),
                    saveDate = System.currentTimeMillis(),
                    version = 2
                )
            )
        }
        setActiveCharacterId(character.id)
    }

    suspend fun saveCharacterAndGossip(character: Character, gossip: List<GossipItem>, language: AppLanguage) {
        runInTransaction {
            characterDao.insert(character.toEntity())
            saveDao.upsertSlot(
                SaveMetadataEntity(
                    slotId = "slot_${character.id}",
                    characterId = character.id,
                    characterName = character.name,
                    currentAge = character.currentAge,
                    generation = character.generation,
                    realmLabel = character.cultivation.displayName(language),
                    saveDate = System.currentTimeMillis(),
                    version = 2
                )
            )
            gossipDao.deleteForCharacter(character.id)
            if (gossip.isNotEmpty()) {
                gossipDao.insertAll(gossip.map { it.copy(characterId = character.id).toEntity() })
            }
        }
        setActiveCharacterId(character.id)
    }

    suspend fun saveGossipList(items: List<GossipItem>) {
        if (items.isNotEmpty()) {
            gossipDao.insertAll(items.map { it.toEntity() })
        }
    }

    suspend fun deleteSave(slotId: String, characterId: String) {
        runInTransaction {
            saveDao.deleteSlot(slotId)
            characterDao.delete(characterId)
            gossipDao.deleteForCharacter(characterId)
        }
        context.dataStore.edit { prefs ->
            val map = fromJsonLongMap(prefs[Keys.PLAYTIME_MAP_JSON] ?: "{}").toMutableMap()
            map.remove(characterId)
            prefs[Keys.PLAYTIME_MAP_JSON] = toJsonLongMap(map)
        }
    }

    suspend fun incrementPlaytime(characterId: String, deltaSeconds: Long) {
        if (deltaSeconds <= 0L) return
        context.dataStore.edit { prefs ->
            val map = fromJsonLongMap(prefs[Keys.PLAYTIME_MAP_JSON] ?: "{}").toMutableMap()
            map[characterId] = (map[characterId] ?: 0L) + deltaSeconds
            prefs[Keys.PLAYTIME_MAP_JSON] = toJsonLongMap(map)
        }
    }

    suspend fun exportCharacterBundleJson(characterId: String): String? {
        val character = getCharacterOnce(characterId) ?: return null
        val gossip = getGossipOnce(characterId)
        val prefs = preferencesFlow.first()
        val playtime = prefs.slotPlaytimeSeconds[characterId] ?: 0L
        val bundle = SaveBundle(
            version = 1,
            character = character,
            gossip = gossip,
            playtimeSeconds = playtime
        )
        return moshi.adapter(SaveBundle::class.java).toJson(bundle)
    }

    fun validateSaveBundleJson(json: String): SaveBundle? {
        val trimmed = json.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_IMPORT_JSON_BYTES) return null
        val parsed = runCatching { moshi.adapter(SaveBundle::class.java).fromJson(trimmed) }.getOrNull()
            ?: return null
        if (parsed.version !in 1..CURRENT_SAVE_VERSION) return null
        val c = parsed.character
        if (c.name.isBlank() || c.currentAge < 0 || c.maxAge < 1 || c.generation < 1) return null
        return parsed.copy(
            character = c.copy(stats = c.stats.clamped()),
            playtimeSeconds = parsed.playtimeSeconds.coerceAtLeast(0L)
        )
    }

    suspend fun importCharacterBundleJson(json: String, language: AppLanguage): Character? {
        val parsed = validateSaveBundleJson(json) ?: return null
        val safeChar = if (parsed.character.id.isBlank()) {
            parsed.character.copy(id = "char_imp_${System.currentTimeMillis()}")
        } else {
            parsed.character
        }
        val fixedGossip = parsed.gossip.map { it.copy(characterId = safeChar.id) }
        saveCharacterAndGossip(safeChar, fixedGossip, language)
        if (parsed.playtimeSeconds > 0L) {
            context.dataStore.edit { prefs ->
                val map = fromJsonLongMap(prefs[Keys.PLAYTIME_MAP_JSON] ?: "{}").toMutableMap()
                map[safeChar.id] = parsed.playtimeSeconds
                prefs[Keys.PLAYTIME_MAP_JSON] = toJsonLongMap(map)
            }
        }
        return safeChar
    }

    suspend fun resetAllData() {
        characterDao.deleteAll()
        saveDao.deleteAllSlots()
        gossipDao.deleteAll()
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.ACTIVE_CHAR_ID)
            prefs.remove(Keys.PLAYTIME_MAP_JSON)
            prefs.remove(Keys.LAST_EPITAPH)
            prefs.remove(Keys.SEEN_HINTS)
            prefs[Keys.ONBOARDING_COMPLETED] = false
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REDUCED_MOTION] = enabled }
    }

    suspend fun setArabicNumerals(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ARABIC_NUMERALS] = enabled }
    }

    suspend fun setDyslexiaFontEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYSLEXIA_FONT_ENABLED] = enabled }
    }

    suspend fun setTextScale(scale: Float) {
        context.dataStore.edit { it[Keys.TEXT_SCALE] = scale.coerceIn(0.85f, 1.30f) }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setMasterVolume(volume: Float) {
        context.dataStore.edit { it[Keys.MASTER_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setSoundVolume(volume: Float) {
        context.dataStore.edit { it[Keys.SOUND_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setMusicVolume(volume: Float) {
        context.dataStore.edit { it[Keys.MUSIC_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setTypewriterSpeed(speed: Int) {
        context.dataStore.edit { it[Keys.TYPEWRITER_SPEED] = speed.coerceIn(1, 3) }
    }

    suspend fun setAutoAdvanceDefault(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_ADVANCE_DEFAULT] = enabled }
    }

    suspend fun setColorblindMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.COLORBLIND_MODE] = enabled }
    }

    suspend fun setRomanceIntensity(level: Int) {
        context.dataStore.edit { it[Keys.ROMANCE_INTENSITY] = level.coerceIn(0, 2) }
    }

    suspend fun setViolenceIntensity(level: Int) {
        context.dataStore.edit { it[Keys.VIOLENCE_INTENSITY] = level.coerceIn(0, 2) }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun markHintSeen(hintKey: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.SEEN_HINTS] ?: emptySet()
            prefs[Keys.SEEN_HINTS] = current + hintKey
        }
    }

    suspend fun setLastEpitaph(epitaph: String?) {
        context.dataStore.edit { prefs ->
            if (epitaph.isNullOrBlank()) prefs.remove(Keys.LAST_EPITAPH)
            else prefs[Keys.LAST_EPITAPH] = epitaph
        }
    }

    suspend fun setActiveCharacterId(id: String?) {
        context.dataStore.edit { prefs ->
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
        statsJson = moshi.adapter(Stats::class.java).toJson(stats),
        traitsJson = toJsonList(traits.map { it.name }),
        cultivationJson = moshi.adapter(Cultivation::class.java).toJson(cultivation),
        locationJson = moshi.adapter(Location::class.java).toJson(location),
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
        mourningYearsLeft = mourningYearsLeft
    )

    private fun CharacterEntity.toDomain(): Character = Character(
        id = id,
        name = name,
        gender = runCatching { Gender.valueOf(gender) }.getOrDefault(Gender.MALE),
        birthYear = birthYear,
        currentAge = currentAge,
        maxAge = maxAge,
        seed = seed,
        generation = generation,
        heirOf = heirOf,
        stats = moshi.adapter(Stats::class.java).fromJson(statsJson) ?: Stats(),
        traits = fromJsonList<String>(traitsJson).mapNotNull { runCatching { Trait.valueOf(it) }.getOrNull() },
        cultivation = moshi.adapter(Cultivation::class.java).fromJson(cultivationJson) ?: Cultivation(),
        location = moshi.adapter(Location::class.java).fromJson(locationJson) ?: Location(),
        sectId = sectId,
        sectRankIndex = sectRankIndex,
        relationships = fromJsonList(relationshipsJson),
        techniques = fromJsonList(techniquesJson),
        inventory = fromJsonList(inventoryJson),
        propertyValue = propertyValue,
        achievements = fromJsonList(achievementsJson),
        ribbons = fromJsonList(ribbonsJson),
        flags = fromJsonList<String>(flagsJson).toSet(),
        activityCooldowns = fromJsonMap(activityCooldownsJson),
        lifeLog = fromJsonList(lifeLogJson),
        bloodlineHistory = fromJsonList(bloodlineHistoryJson),
        isAlive = isAlive,
        causeOfDeath = causeOfDeath,
        mourningYearsLeft = mourningYearsLeft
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
        type = runCatching { GossipType.valueOf(type) }.getOrDefault(GossipType.MIXED),
        sentiment = runCatching { GossipSentiment.valueOf(sentiment) }.getOrDefault(GossipSentiment.POSITIVE),
        originCity = originCity,
        spreadCount = spreadCount,
        createdAge = createdAge
    )

    private inline fun <reified T> toJsonList(list: List<T>): String {
        val type = Types.newParameterizedType(List::class.java, T::class.java)
        return moshi.adapter<List<T>>(type).toJson(list)
    }

    private inline fun <reified T> fromJsonList(json: String): List<T> {
        val type = Types.newParameterizedType(List::class.java, T::class.java)
        return runCatching { moshi.adapter<List<T>>(type).fromJson(json) }.getOrNull() ?: emptyList()
    }

    private fun toJsonMap(map: Map<String, Int>): String {
        val type = Types.newParameterizedType(Map::class.java, String::class.java, Int::class.javaObjectType)
        return moshi.adapter<Map<String, Int>>(type).toJson(map)
    }

    private fun fromJsonMap(json: String): Map<String, Int> {
        val type = Types.newParameterizedType(Map::class.java, String::class.java, Int::class.javaObjectType)
        return runCatching { moshi.adapter<Map<String, Int>>(type).fromJson(json) }.getOrNull() ?: emptyMap()
    }

    private fun toJsonLongMap(map: Map<String, Long>): String {
        val type = Types.newParameterizedType(Map::class.java, String::class.java, Long::class.javaObjectType)
        return moshi.adapter<Map<String, Long>>(type).toJson(map)
    }

    private fun fromJsonLongMap(json: String): Map<String, Long> {
        val type = Types.newParameterizedType(Map::class.java, String::class.java, Long::class.javaObjectType)
        return runCatching { moshi.adapter<Map<String, Long>>(type).fromJson(json) }.getOrNull() ?: emptyMap()
    }
}
