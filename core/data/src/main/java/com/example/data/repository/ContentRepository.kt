package com.example.data.repository

import android.content.Context
import androidx.annotation.RawRes
import com.wuxialife.wushi.core.data.R
import com.example.data.db.EventDao
import com.example.data.db.MoshiProvider
import com.example.data.model.ActivityInfo
import com.example.data.model.CombatEncounterInfo
import com.example.data.model.CultivationManualCatalog
import com.example.data.model.CultivationManualInfo
import com.example.data.model.GameEvent
import com.example.data.model.RegionInfo
import com.example.data.model.SectInfo
import com.example.data.model.TechniqueInfo
import com.squareup.moshi.Types
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Loads the bundled content packs (base + pack2) from raw resources.
 *
 * Each pack loads independently: one corrupt pack must not take the whole
 * world down with it. Failures are collected, naming the pack, into
 * [contentError]; [ensureLoaded] only throws when a base pack the game
 * cannot start without (events or sects) failed or parsed empty, so the
 * caller can offer a retry and must not let play start on empty base
 * content. Callers should still surface [contentError] after a successful
 * [ensureLoaded] — it means a non-fatal pack (e.g. a pack2 file) failed,
 * or duplicate ids were dropped, and that content is missing.
 *
 * The cold-start Room event seeding that used to live here is gone: it
 * rewrote the whole events table on every launch and nothing ever read
 * it. The EventEntity table stays in the schema (no migration); the
 * [eventDao] constructor parameter is kept only because removing it
 * would touch the ViewModel and tests, and is no longer used.
 */
class ContentRepository(
    private val context: Context,
    // Kept for call-site compatibility; event seeding into Room was removed.
    @Suppress("UNUSED_PARAMETER") eventDao: EventDao
) {
    private val moshi = MoshiProvider.moshi
    private val loadMutex = Mutex()
    @Volatile private var isInitialized = false

    /** Pack-named load failures from the last [ensureLoaded], or null. */
    @Volatile
    var contentError: String? = null
        private set

    private var cachedEvents: List<GameEvent> = emptyList()
    private var cachedSects: List<SectInfo> = emptyList()
    private var cachedTechniques: List<TechniqueInfo> = emptyList()
    private var cachedActivities: List<ActivityInfo> = emptyList()
    private var cachedRegions: List<RegionInfo> = emptyList()
    private var cachedEncounters: List<CombatEncounterInfo> = emptyList()
    private var cachedCultivationManuals: List<CultivationManualInfo> = CultivationManualCatalog.all
    // Id indexes built once at load: lookups are O(1) instead of a linear
    // scan of the whole pack on every screen that asks for one entry.
    private var eventsById: Map<String, GameEvent> = emptyMap()
    private var techniquesById: Map<String, TechniqueInfo> = emptyMap()
    private var sectsById: Map<String, SectInfo> = emptyMap()
    private var regionsById: Map<String, RegionInfo> = emptyMap()
    private var encountersById: Map<String, CombatEncounterInfo> = emptyMap()
    private var manualsById: Map<String, CultivationManualInfo> = emptyMap()

    /**
     * Loads content once. With [forceReload] (the retry path) any cached
     * state and [contentError] are cleared and every pack is re-read, so
     * a retry after a failed or degraded load actually re-attempts it
     * instead of returning the cached failure.
     */
    suspend fun ensureLoaded(forceReload: Boolean = false) {
        if (isInitialized && !forceReload) return
        loadMutex.withLock {
            if (isInitialized && !forceReload) return
            if (forceReload) {
                isInitialized = false
                contentError = null
            }
            withContext(Dispatchers.IO) {
                val errors = mutableListOf<String>()

                val baseEvents = loadPack<GameEvent>("mvp_events", R.raw.mvp_events, errors)
                val pack2Events = loadPack<GameEvent>("events_pack2", R.raw.events_pack2, errors)
                val baseSects = loadPack<SectInfo>("mvp_sects", R.raw.mvp_sects, errors)
                val pack2Sects = loadPack<SectInfo>("sects_pack2", R.raw.sects_pack2, errors)
                val baseTechniques = loadPack<TechniqueInfo>("mvp_techniques", R.raw.mvp_techniques, errors)
                val pack2Techniques = loadPack<TechniqueInfo>("techniques_pack2", R.raw.techniques_pack2, errors)
                val activities = loadPack<ActivityInfo>("mvp_activities", R.raw.mvp_activities, errors)
                val regions = loadPack<RegionInfo>("regions", R.raw.regions, errors)
                val encounters = loadPack<CombatEncounterInfo>("combat_encounters", R.raw.combat_encounters, errors)
                val manuals = loadPack<CultivationManualInfo>("cultivation_manuals", R.raw.cultivation_manuals, errors)

                // An empty-but-valid base pack is a load failure, not a
                // playable world with no events/sects.
                if (baseEvents != null && baseEvents.isEmpty()) {
                    errors += "mvp_events: empty pack (no events)"
                }
                if (baseSects != null && baseSects.isEmpty()) {
                    errors += "mvp_sects: empty pack (no sects)"
                }

                // Base pack first, pack2 appended; the first definition
                // wins, so a duplicated id never shadows or
                // double-registers an entry and base content always wins.
                // Dropped duplicates are recorded, never silent.
                cachedEvents = ((baseEvents ?: emptyList()) + (pack2Events ?: emptyList()))
                    .distinctByIdRecording("events", errors) { it.id }
                cachedSects = ((baseSects ?: emptyList()) + (pack2Sects ?: emptyList()))
                    .distinctByIdRecording("sects", errors) { it.id }
                cachedTechniques = ((baseTechniques ?: emptyList()) + (pack2Techniques ?: emptyList()))
                    .distinctByIdRecording("techniques", errors) { it.id }
                cachedActivities = (activities ?: emptyList())
                    .distinctByIdRecording("mvp_activities", errors) { it.id }
                cachedRegions = (regions ?: emptyList())
                    .distinctByIdRecording("regions", errors) { it.id }
                cachedEncounters = (encounters ?: emptyList())
                    .distinctByIdRecording("combat_encounters", errors) { it.id }
                cachedCultivationManuals = manuals
                    ?.distinctByIdRecording("cultivation_manuals", errors) { it.id }
                    ?.takeIf { it.isNotEmpty() }
                    ?: CultivationManualCatalog.all

                eventsById = cachedEvents.associateBy { it.id }
                techniquesById = cachedTechniques.associateBy { it.id }
                sectsById = cachedSects.associateBy { it.id }
                regionsById = cachedRegions.associateBy { it.id }
                encountersById = cachedEncounters.associateBy { it.id }
                manualsById = cachedCultivationManuals.associateBy { it.id }

                contentError = errors.takeIf { it.isNotEmpty() }
                    ?.joinToString(separator = "; ")

                // The game cannot start without base events and sects;
                // anything else missing is degraded content, not a
                // failed launch. Empty base packs count as failed.
                // Staying uninitialized lets a retry re-attempt the load.
                isInitialized = !baseEvents.isNullOrEmpty() && !baseSects.isNullOrEmpty()
                if (!isInitialized) {
                    throw IllegalStateException(
                        contentError ?: "Unable to load world scrolls."
                    )
                }
            }
        }
    }

    fun getEvents(): List<GameEvent> = cachedEvents
    fun getSects(): List<SectInfo> = cachedSects
    fun getTechniques(): List<TechniqueInfo> = cachedTechniques
    fun getActivities(): List<ActivityInfo> = cachedActivities
    fun getRegions(): List<RegionInfo> = cachedRegions
    fun getEncounters(): List<CombatEncounterInfo> = cachedEncounters
    fun getCultivationManuals(): List<CultivationManualInfo> = cachedCultivationManuals

    fun getEventById(id: String): GameEvent? = eventsById[id]
    fun getTechniqueById(id: String): TechniqueInfo? = techniquesById[id]
    fun getSectById(id: String?): SectInfo? = id?.let { sectsById[it] }
    fun getRegionById(id: String): RegionInfo? = regionsById[id]
    fun getEncounterById(id: String): CombatEncounterInfo? = encountersById[id]
    fun getCultivationManualById(id: String): CultivationManualInfo? =
        manualsById[id] ?: CultivationManualCatalog.byId(id)

    /**
     * Loads one pack, recording a pack-named failure into [errors] and
     * returning null instead of aborting the whole content load.
     * Cancellation is never swallowed.
     */
    private inline fun <reified T> loadPack(
        packName: String,
        @RawRes resId: Int,
        errors: MutableList<String>
    ): List<T>? = try {
        parseRawList<T>(resId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        errors += "$packName: ${e.message ?: e.javaClass.simpleName}"
        null
    }

    /** distinctBy that records dropped duplicate ids into [errors]. */
    private fun <T> List<T>.distinctByIdRecording(
        packLabel: String,
        errors: MutableList<String>,
        id: (T) -> String
    ): List<T> {
        val seen = mutableSetOf<String>()
        val dropped = mutableListOf<String>()
        val kept = filter { entry ->
            if (seen.add(id(entry))) true else {
                dropped += id(entry)
                false
            }
        }
        if (dropped.isNotEmpty()) {
            errors += "$packLabel: duplicate ids dropped: ${dropped.distinct().joinToString()}"
        }
        return kept
    }

    private inline fun <reified T> parseRawList(@RawRes resId: Int): List<T> {
        val json = context.resources.openRawResource(resId).bufferedReader().use { it.readText() }
        val type = Types.newParameterizedType(List::class.java, T::class.java)
        val adapter = moshi.adapter<List<T>>(type)
        return adapter.fromJson(json) ?: emptyList()
    }
}
