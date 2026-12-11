package com.example.data.repository

import android.content.Context
import androidx.annotation.RawRes
import com.wuxialife.wushi.core.data.R
import com.example.data.db.EventDao
import com.example.data.db.EventEntity
import com.example.data.db.MoshiProvider
import com.example.data.model.ActivityInfo
import com.example.data.model.CombatEncounterInfo
import com.example.data.model.CultivationManualCatalog
import com.example.data.model.CultivationManualInfo
import com.example.data.model.EventChoice
import com.example.data.model.EventConditions
import com.example.data.model.GameEvent
import com.example.data.model.RegionInfo
import com.example.data.model.SectInfo
import com.example.data.model.TechniqueInfo
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class ContentRepository(
    private val context: Context,
    private val eventDao: EventDao
) {
    private val moshi = MoshiProvider.moshi
    private val loadMutex = Mutex()
    private var isInitialized = false

    private var cachedEvents: List<GameEvent> = emptyList()
    private var cachedSects: List<SectInfo> = emptyList()
    private var cachedTechniques: List<TechniqueInfo> = emptyList()
    private var cachedActivities: List<ActivityInfo> = emptyList()
    private var cachedRegions: List<RegionInfo> = emptyList()
    private var cachedEncounters: List<CombatEncounterInfo> = emptyList()
    private var cachedCultivationManuals: List<CultivationManualInfo> = CultivationManualCatalog.all

    suspend fun ensureLoaded() {
        if (isInitialized) return
        loadMutex.withLock {
            if (isInitialized) return
            withContext(Dispatchers.IO) {
                cachedEvents = parseRawList<GameEvent>(R.raw.mvp_events)
                cachedSects = parseRawList<SectInfo>(R.raw.mvp_sects)
                cachedTechniques = parseRawList<TechniqueInfo>(R.raw.mvp_techniques)
                cachedActivities = parseRawList<ActivityInfo>(R.raw.mvp_activities)
                cachedRegions = parseRawList<RegionInfo>(R.raw.regions)
                cachedEncounters = parseRawList<CombatEncounterInfo>(R.raw.combat_encounters)
                cachedCultivationManuals = runCatching {
                    parseRawList<CultivationManualInfo>(R.raw.cultivation_manuals)
                }.getOrNull()?.takeIf { it.isNotEmpty() } ?: CultivationManualCatalog.all

                val conditionsAdapter = moshi.adapter(EventConditions::class.java)
                val choicesType = Types.newParameterizedType(List::class.java, EventChoice::class.java)
                val choicesAdapter = moshi.adapter<List<EventChoice>>(choicesType)

                val entities = cachedEvents.map { evt ->
                    EventEntity(
                        id = evt.id,
                        category = evt.category,
                        titleEn = evt.titleEn,
                        titleAr = evt.titleAr,
                        titleZh = evt.titleZh,
                        descriptionEn = evt.descriptionEn,
                        descriptionAr = evt.descriptionAr,
                        descriptionZh = evt.descriptionZh,
                        minAge = evt.minAge,
                        maxAge = evt.maxAge,
                        conditionsJson = conditionsAdapter.toJson(evt.conditions),
                        choicesJson = choicesAdapter.toJson(evt.choices),
                        followUp = evt.followUp
                    )
                }
                eventDao.insertAll(entities)
                isInitialized = true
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

    fun getTechniqueById(id: String): TechniqueInfo? = cachedTechniques.find { it.id == id }
    fun getSectById(id: String?): SectInfo? = id?.let { sid -> cachedSects.find { it.id == sid } }
    fun getRegionById(id: String): RegionInfo? = cachedRegions.find { it.id == id }
    fun getEncounterById(id: String): CombatEncounterInfo? = cachedEncounters.find { it.id == id }
    fun getCultivationManualById(id: String): CultivationManualInfo? =
        cachedCultivationManuals.find { it.id == id } ?: CultivationManualCatalog.byId(id)

    private inline fun <reified T> parseRawList(@RawRes resId: Int): List<T> {
        val json = context.resources.openRawResource(resId).bufferedReader().use { it.readText() }
        val type = Types.newParameterizedType(List::class.java, T::class.java)
        val adapter = moshi.adapter<List<T>>(type)
        return adapter.fromJson(json) ?: emptyList()
    }
}
