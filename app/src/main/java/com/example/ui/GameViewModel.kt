package com.example.ui

import android.app.Application
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.DatabaseModule
import com.example.data.db.SaveMetadataEntity
import com.example.data.model.ActionPointType
import com.example.data.model.ActivityInfo
import com.example.data.model.AppLanguage
import com.example.data.model.BirthDestinyBundle
import com.example.data.model.BodyTemperingMethod
import com.example.data.model.BreakthroughResult
import com.example.data.model.Character
import com.example.data.model.CharacterBackground
import com.example.data.model.CombatEncounterInfo
import com.example.data.model.CombatSession
import com.example.data.model.CombatStance
import com.example.data.model.Commodity
import com.example.data.model.CultivationManualCatalog
import com.example.data.model.CultivationManualInfo
import com.example.data.model.CultivationMethodSpec
import com.example.data.model.CultivationZoneId
import com.example.data.model.EventChoice
import com.example.data.model.EventResult
import com.example.data.model.GameEvent
import com.example.data.model.Gender
import com.example.data.model.GossipItem
import com.example.data.model.InteractionAction
import com.example.data.model.InventoryItem
import com.example.data.model.LifeLogEntry
import com.example.data.model.MeridianStage
import com.example.data.model.NpcRelationship
import com.example.data.model.RegionInfo
import com.example.data.model.ReincarnationUpgradeId
import com.example.data.model.SectInfo
import com.example.data.model.SpiritualRootType
import com.example.data.model.TechniqueInfo
import com.example.data.model.TournamentType
import com.example.data.model.Trait
import com.example.data.repository.ContentRepository
import com.example.data.repository.GameRepository
import com.example.data.repository.UserPreferences
import com.example.domain.engine.DeterministicStreams
import com.example.domain.engine.GameEngine
import com.example.domain.engine.MarketEngine
import com.example.domain.engine.ReincarnationResult
import com.example.domain.engine.RivalActionType
import com.example.domain.engine.SeededRNG
import com.example.domain.engine.VesselCandidate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicBoolean

@Immutable
data class GameUiState(
    val isLoading: Boolean = true,
    val initError: String? = null,
    val contentError: String? = null,
    val actionError: String? = null,
    val preferences: UserPreferences = UserPreferences(),
    val character: Character? = null,
    val saveSlots: List<SaveMetadataEntity> = emptyList(),
    val savedCharactersMap: Map<String, Character> = emptyMap(),
    val gossipList: List<GossipItem> = emptyList(),
    val regions: List<RegionInfo> = emptyList(),
    val sects: List<SectInfo> = emptyList(),
    val techniques: List<TechniqueInfo> = emptyList(),
    val cultivationManuals: List<CultivationManualInfo> = CultivationManualCatalog.all,
    val activities: List<ActivityInfo> = emptyList(),
    val encounters: List<CombatEncounterInfo> = emptyList(),
    val activeEventQueue: List<GameEvent> = emptyList(),
    val activeEventResult: EventResult? = null,
    val activeBreakthroughResult: BreakthroughResult? = null,
    val activeCombatSession: CombatSession? = null,
    val showNewLifeDialog: Boolean = false,
    val showDaySummaryDialog: Boolean = false,
    val daySummaryLines: List<String> = emptyList(),
    val lastReincarnationResult: ReincarnationResult? = null,
    val bannerMessage: String? = null
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val db = DatabaseModule.provideDatabase(application)
    private val contentRepo = ContentRepository(application, db.eventDao())
    private val gameRepo = GameRepository(application, db.characterDao(), db.saveDao(), db.gossipDao(), db)
    val engine = GameEngine()

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    @Volatile
    private var lastOverlayDismissedMs: Long = 0L

    // Re-entrancy guard: checked synchronously before any mutating action
    // computes from the current state, released only after its persist and
    // UI update finish. A second tap while busy is dropped, never queued.
    private val actionBusy = AtomicBoolean(false)
    private val persistMutex = Mutex()

    // The single initial-load / preferences collector job. Retry cancels
    // the previous one before relaunching, so collectors never stack up
    // and race each other applying snapshots to the UI.
    private var loadJob: Job? = null

    // Fatal base-content failure (ensureLoaded threw). While set, the
    // preferences collector must not clear initError: play stays blocked
    // behind the retry screen instead of starting on empty content.
    @Volatile
    private var fatalContentError: String? = null

    private fun launchGuarded(onRejected: () -> Unit = {}, block: suspend () -> Unit) {
        if (!actionBusy.compareAndSet(false, true)) {
            onRejected()
            return
        }
        // Guard CAS above is synchronous on the caller thread; the work
        // itself (engine simulation + JSON/Room mapping) runs on Default.
        // Blocks only touch StateFlow/engine/repository, never Android UI
        // APIs, and the guard is released in finally after the block ends.
        viewModelScope.launch(Dispatchers.Default) {
            try {
                block()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(actionError = e.message ?: "The chronicle could not be saved.")
                }
            } finally {
                actionBusy.set(false)
            }
        }
    }

    /** Deterministic per-action RNG: same life seed + age + persisted
     * action counter + stream always reproduces the same roll. The
     * counter advances in persistState in the same save as the outcome,
     * so a repeated action is a new roll and a reload cannot re-roll. */
    private fun actionRng(character: Character, stream: String): SeededRNG =
        DeterministicStreams.forAction(
            seed = character.seed,
            age = character.currentAge,
            counter = character.expansion.actionCounter,
            stream = stream
        )

    /**
     * Merge events surfaced this year into the persisted pending queue
     * without dropping deferred entries: follow-ups pushed back by
     * prison/story/seal/echo priority, and future-dated follow-ups, stay
     * queued until advanceYear surfaces them when due. Deduped by id (a
     * due pending event re-surfaced by advanceYear is already queued).
     * Deferred follow-ups are never evicted by a surfaced annual event
     * at the cap; the surfaced event is dropped from persistence (and
     * logged) instead. Displayed entries stay in pendingEvents until
     * resolved — removal happens on resolve, never on display.
     */
    private fun withPendingQueue(character: Character, queue: List<GameEvent>): Character {
        if (!character.isAlive) {
            return character.copy(
                expansion = character.expansion.copy(pendingEvents = emptyList())
            )
        }
        // Existing pending entries are deferred follow-ups and are kept
        // first: a surfaced annual (random/seal/echo) event must never
        // evict one at the cap. When the queue is full of follow-ups
        // the surfaced event still displays this year but is not
        // persisted; the drop is logged, never silent.
        val merged = character.expansion.pendingEvents.toMutableList()
        for (event in queue) {
            when {
                merged.any { it.id == event.id } -> Unit // already queued
                merged.size < GameEngine.MAX_PENDING_EVENTS -> merged += event
                else -> Log.w(
                    "GameViewModel",
                    "Pending queue full of follow-ups; not persisting surfaced event ${event.id}"
                )
            }
        }
        return character.copy(
            expansion = character.expansion.copy(pendingEvents = merged)
        )
    }

    /**
     * Display queue after a load/import: only pending events whose age
     * window has opened. Future-dated follow-ups stay hidden in
     * pendingEvents until advanceYear surfaces them at minAge.
     */
    private fun duePendingQueue(character: Character): List<GameEvent> =
        if (character.isAlive) {
            // Expiry first, matching advanceYear: the due follow-up
            // whose window closes soonest displays first.
            character.expansion.pendingEvents
                .filter { character.currentAge >= it.minAge }
                .sortedBy { it.maxAge }
                .take(GameEngine.MAX_PENDING_EVENTS)
        } else emptyList()

    /**
     * Gossip capped at 150, reusing the exact list instance when it is
     * already within cap. Identity matters: the repository skips
     * rewriting gossip when handed the instance it last wrote/loaded,
     * and a fresh take(150) copy on every action defeated that skip.
     */
    private fun cappedGossip(gossip: List<GossipItem>): List<GossipItem> =
        if (gossip.size <= 150) gossip else gossip.take(150)

    private fun markOverlayDismissed() {
        lastOverlayDismissedMs = System.currentTimeMillis()
    }

    init {
        loadInitialData()

        viewModelScope.launch(Dispatchers.Default) {
            runCatching {
                gameRepo.saveSlotsFlow.collectLatest { slots ->
                    // Slots only: persistState maintains savedCharactersMap
                    // incrementally; a full reload per save was the jank.
                    _uiState.update { it.copy(saveSlots = slots) }
                }
            }.onFailure { err ->
                if (err is CancellationException) throw err
                _uiState.update { it.copy(actionError = err.message ?: "Failed to load saved chronicles.") }
            }
        }
    }

    fun retryInitialization() {
        _uiState.update { it.copy(isLoading = true, initError = null, contentError = null) }
        // Force a real content reload: a plain ensureLoaded() would
        // return the cached (possibly empty/degraded) packs.
        loadInitialData(forceReloadContent = true)
    }

    fun clearActionError() {
        _uiState.update { it.copy(actionError = null) }
    }

    private fun loadInitialData(forceReloadContent: Boolean = false) {
        // One collector only: cancel the previous load (and its
        // preferences collector) before relaunching, so a retry can
        // never stack collectors that race applying snapshots.
        loadJob?.cancel()
        loadJob = viewModelScope.launch(Dispatchers.Default) {
            // Cancellation is rethrown, never converted into a content
            // error: swallowing it would break the cancel above.
            val contentFailure: String? = try {
                contentRepo.ensureLoaded(forceReload = forceReloadContent)
                null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.message ?: "Unable to load world scrolls."
            }
            fatalContentError = contentFailure
            // A non-fatal pack failure (e.g. a pack2 file) or dropped
            // duplicate ids do not throw from ensureLoaded; surface
            // contentRepo.contentError too so missing content is never
            // silent. A fatal failure also sets initError, which blocks
            // play behind the retry screen until a retry succeeds.
            val contentErrMsg = contentFailure ?: contentRepo.contentError
            _uiState.update {
                it.copy(
                    regions = contentRepo.getRegions(),
                    sects = contentRepo.getSects(),
                    techniques = contentRepo.getTechniques(),
                    cultivationManuals = contentRepo.getCultivationManuals(),
                    activities = contentRepo.getActivities(),
                    encounters = contentRepo.getEncounters(),
                    contentError = contentErrMsg,
                    initError = contentFailure,
                    isLoading = if (contentFailure != null) false else it.isLoading
                )
            }
            refreshSavedCharacters()

            try {
                gameRepo.preferencesFlow.collectLatest { prefs ->
                    val currentChar = _uiState.value.character
                    val activeId = prefs.activeCharacterId
                    when {
                        activeId != null && currentChar?.id != activeId -> {
                            // Capture the UI identity/counter at load
                            // start. This collector is not behind the
                            // action guard, so a guarded action may
                            // persist and advance the UI while the DB
                            // snapshot below is loading; applying that
                            // snapshot afterwards would roll back the
                            // action counter, pending queue and gossip.
                            val capturedId = currentChar?.id
                            val capturedCounter =
                                currentChar?.expansion?.actionCounter ?: -1L
                            val loadedRaw = gameRepo.getCharacterOnce(activeId)
                            if (loadedRaw == null) {
                                // Active id points at a missing character:
                                // surface it instead of silently starting
                                // empty — unless the UI has meanwhile
                                // moved to that very character.
                                _uiState.update { state ->
                                    if (state.character?.id == activeId) {
                                        state.copy(
                                            preferences = prefs,
                                            isLoading = false,
                                            initError = fatalContentError
                                        )
                                    } else {
                                        state.copy(
                                            preferences = prefs,
                                            isLoading = false,
                                            initError = fatalContentError
                                                ?: "The active chronicle is missing from the save store. Your other saves were left untouched."
                                        )
                                    }
                                }
                            } else {
                                val loaded = engine.worldSimulationEngine.ensureAuctionLotsPopulated(loadedRaw)
                                val gossip = gameRepo.getGossipOnce(loaded.id)
                                _uiState.update { state ->
                                    val uiChar = state.character
                                    val uiCounter =
                                        uiChar?.expansion?.actionCounter ?: -1L
                                    val uiAdvanced = uiChar?.id != capturedId ||
                                        uiCounter != capturedCounter
                                    // Never overwrite the character already
                                    // in the UI with an older/equal-counter
                                    // snapshot of the same id.
                                    val staleSameId = uiChar != null &&
                                        uiChar.id == loaded.id &&
                                        loaded.expansion.actionCounter <= uiCounter
                                    val loadedStrictlyNewer = uiChar != null &&
                                        uiChar.id == loaded.id &&
                                        loaded.expansion.actionCounter > uiCounter
                                    if (staleSameId || (uiAdvanced && !loadedStrictlyNewer)) {
                                        // Stale snapshot: keep the UI
                                        // character/gossip/queue exactly
                                        // as the newer action left them.
                                        state.copy(
                                            preferences = prefs,
                                            isLoading = false,
                                            initError = fatalContentError
                                        )
                                    } else {
                                        state.copy(
                                            preferences = prefs,
                                            character = loaded,
                                            gossipList = cappedGossip(gossip),
                                            activeEventQueue = duePendingQueue(loaded),
                                            isLoading = false,
                                            initError = fatalContentError
                                        )
                                    }
                                }
                            }
                        }
                        else -> {
                            _uiState.update {
                                it.copy(
                                    preferences = prefs,
                                    isLoading = false,
                                    // Preserve a fatal content error:
                                    // clearing it here would let play
                                    // start on empty base content.
                                    initError = fatalContentError
                                )
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        initError = fatalContentError
                            ?: e.message
                            ?: "Unable to initialize preferences or save store."
                    )
                }
            }
        }
    }

    private suspend fun refreshSavedCharacters() {
        // A corrupt save must surface, not masquerade as "no saves exist";
        // keep the previous map on failure.
        runCatching { gameRepo.getAllCharactersOnce().associateBy { it.id } }
            .onSuccess { all -> _uiState.update { it.copy(savedCharactersMap = all) } }
            .onFailure { err ->
                if (err is kotlinx.coroutines.CancellationException) throw err
                _uiState.update {
                    it.copy(actionError = err.message ?: "A saved chronicle could not be read.")
                }
            }
    }

    fun openNewLifeCreator() {
        _uiState.update { it.copy(showNewLifeDialog = true) }
    }

    fun dismissNewLifeCreator() {
        _uiState.update { it.copy(showNewLifeDialog = false) }
    }

    fun startNewLife(
        name: String,
        gender: Gender,
        region: RegionInfo,
        traits: List<Trait>,
        customSeed: Long?,
        startingWealthBonus: Long = 0L,
        birthOmenSummary: Triple<String, String, String>? = null,
        background: CharacterBackground = CharacterBackground.ORPHAN,
        spiritualRoot: SpiritualRootType = SpiritualRootType.NONE,
        birthBundle: BirthDestinyBundle? = null,
        rerollsUsed: Int = 0,
        rerollsRemaining: Int = 3,
        birthOmenId: String? = null
    ) {
        launchGuarded {
            coroutineScope {
                val baseChar = engine.createNewCharacter(
                    name = name,
                    gender = gender,
                    startingRegion = region,
                    traits = traits,
                    customSeed = customSeed,
                    background = background,
                    spiritualRoot = spiritualRoot,
                    birthBundle = birthBundle,
                    rerollsUsed = rerollsUsed,
                    rerollsRemaining = rerollsRemaining,
                    birthOmenId = birthOmenId,
                    reincarnationUpgrades = _uiState.value.preferences.reincarnationUpgrades
                )
                val newChar = engine.worldSimulationEngine.ensureAuctionLotsPopulated(
                    if (startingWealthBonus != 0L || (birthOmenSummary != null && birthOmenId == null)) {
                        val updatedStats = baseChar.stats.copy(
                            wealth = (baseChar.stats.wealth + startingWealthBonus).coerceAtLeast(10L)
                        ).clamped()
                        val omenLog = if (birthOmenId == null && birthOmenSummary != null) {
                            listOf(LifeLogEntry(age = 0, textEn = birthOmenSummary.first, textAr = birthOmenSummary.second, textZh = birthOmenSummary.third, isMilestone = true))
                        } else emptyList()
                        baseChar.copy(
                            stats = updatedStats,
                            lifeLog = omenLog + baseChar.lifeLog
                        )
                    } else baseChar
                )

                gameRepo.saveCharacter(newChar, _uiState.value.preferences.language)
                refreshSavedCharacters()
                _uiState.update {
                    it.copy(
                        character = newChar,
                        gossipList = emptyList(),
                        activeEventQueue = emptyList(),
                        activeEventResult = null,
                        activeBreakthroughResult = null,
                        activeCombatSession = null,
                        showNewLifeDialog = false,
                        lastReincarnationResult = null
                    )
                }
            }

        }
    }

    fun loadSaveSlot(characterId: String) {
        launchGuarded {
            coroutineScope {
                val loadResult = runCatching { gameRepo.getCharacterOnce(characterId) }
                val loadedRaw = loadResult.getOrNull()
                if (loadedRaw == null) {
                    _uiState.update {
                        it.copy(
                            actionError = loadResult.exceptionOrNull()?.message
                                ?: "Selected chronicle could not be opened or is missing."
                        )
                    }
                    return@coroutineScope
                }
                val loaded = engine.worldSimulationEngine.ensureAuctionLotsPopulated(loadedRaw)
                val gossip = gameRepo.getGossipOnce(characterId)
                gameRepo.setActiveCharacterId(characterId)
                _uiState.update {
                    it.copy(
                        character = loaded,
                        gossipList = cappedGossip(gossip),
                        activeEventQueue = duePendingQueue(loaded),
                        activeEventResult = null,
                        activeCombatSession = null,
                        showNewLifeDialog = false,
                        actionError = null
                    )
                }
            }

        }
    }

    fun deleteSaveSlot(slotId: String, characterId: String) {
        launchGuarded {
            coroutineScope {
                gameRepo.deleteSave(slotId, characterId)
                if (_uiState.value.character?.id == characterId) {
                    gameRepo.setActiveCharacterId(null)
                    _uiState.update { it.copy(character = null, gossipList = emptyList()) }
                }
                refreshSavedCharacters()
            }

        }
    }

    fun addSessionPlaytime(deltaSeconds: Long) {
        val activeId = _uiState.value.character?.id ?: return
        addSessionPlaytime(activeId, deltaSeconds)
    }

    /**
     * Credits playtime to an explicit character. The ticker captures
     * the id when its effect starts, so a flush landing after a slot
     * switch credits the character who actually accrued the time,
     * never whoever happens to be active when the flush runs.
     */
    fun addSessionPlaytime(characterId: String, deltaSeconds: Long) {
        if (deltaSeconds <= 0L) return
        viewModelScope.launch {
            runCatching { gameRepo.incrementPlaytime(characterId, deltaSeconds) }
                .onFailure { err ->
                    if (err is kotlinx.coroutines.CancellationException) throw err
                    _uiState.update {
                        it.copy(actionError = err.message ?: "Playtime could not be recorded.")
                    }
                }
        }
    }

    fun ageUp() {
        launchGuarded {
            val state = _uiState.value
            val current = state.character ?: return@launchGuarded
            val elapsedSinceDismiss = System.currentTimeMillis() - lastOverlayDismissedMs
            if (!current.isAlive ||
                current.expansion.activeStoryNodeId != null ||
                state.activeEventQueue.isNotEmpty() ||
                state.activeEventResult != null ||
                state.activeBreakthroughResult != null ||
                state.activeCombatSession != null ||
                (lastOverlayDismissedMs > 0L && elapsedSinceDismiss < 600L)
            ) return@launchGuarded

            coroutineScope {
                val outcome = engine.advanceYear(
                    character = current,
                    allEvents = contentRepo.getEvents(),
                    allSects = contentRepo.getSects(),
                    currentGossip = state.gossipList,
                    allEncounters = contentRepo.getEncounters()
                )
                val queued = if (outcome.character.isAlive) {
                    outcome.queuedEvents.take(GameEngine.MAX_PENDING_EVENTS)
                } else emptyList()
                // One capped instance shared by persist and UI: two
                // separate take(150) copies broke the repository's
                // unchanged-gossip identity skip.
                val cappedUpdatedGossip = cappedGossip(outcome.updatedGossip)
                val persistedChar = persistState(
                    withPendingQueue(outcome.character, queued),
                    cappedUpdatedGossip
                )
                val terrain = engine.combatEngine.terrainForRegion(persistedChar.location.region)
                val combatSession = if (persistedChar.isAlive) {
                    outcome.spontaneousEncounter?.let {
                        engine.combatEngine.createSession(it, isTournament = false, terrain = terrain)
                    }
                } else null
                _uiState.update {
                    it.copy(
                        character = persistedChar,
                        gossipList = cappedUpdatedGossip,
                        // Only this year's surfaced events display now;
                        // deferred/future pending entries remain queued
                        // in the persisted character for a later year.
                        activeEventQueue = if (persistedChar.isAlive) queued else emptyList(),
                        activeEventResult = null,
                        activeCombatSession = combatSession
                    )
                }
            }

        }
    }

    fun resolveEventChoice(event: GameEvent, choice: EventChoice) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val rng = actionRng(current, "event:${event.id}")
            val (resolvedChar, result) = engine.eventEngine.resolveChoice(event, choice, current, rng)
            val updated = engine.resolveAscensionEventIfApplicable(event, choice, resolvedChar, result.isSuccess, rng)

            coroutineScope {
                // EventEngine maps success -> followUp and failure ->
                // followUpOnFailure into result.followUpEventId.
                val followUp = result.followUpEventId?.let { followUpId ->
                    contentRepo.getEventById(followUpId).also { snapshot ->
                        if (snapshot == null) {
                            Log.w("GameViewModel", "Follow-up event not in content pack: $followUpId")
                        }
                    }
                }
                // Engine queue contract: the resolved entry is consumed
                // from pendingEvents on resolve (never on display, so an
                // app kill before resolving re-shows it) and the follow-up
                // is enqueued with dedupe + the shared cap. Deferred
                // pending entries are untouched by this.
                val queueUpdated = if (updated.isAlive) {
                    engine.onEventQueueResolved(updated, event.id, followUp)
                } else {
                    updated
                }
                // Display queue: previous queue minus the resolved event.
                // The follow-up joins immediately only when already due;
                // a future-dated follow-up stays in pendingEvents until
                // advanceYear surfaces it once minAge is reached.
                val remainingDisplay = if (!queueUpdated.isAlive) {
                    emptyList()
                } else {
                    val queue = _uiState.value.activeEventQueue
                    val resolvedIndex = queue.indexOfFirst { it.id == event.id }
                    val base = if (resolvedIndex >= 0) {
                        queue.filterIndexed { index, _ -> index != resolvedIndex }
                    } else {
                        queue
                    }
                    if (followUp != null &&
                        queueUpdated.currentAge >= followUp.minAge &&
                        base.none { it.id == followUp.id }
                    ) {
                        (base + followUp).take(GameEngine.MAX_PENDING_EVENTS)
                    } else {
                        base
                    }
                }

                val terrain = engine.combatEngine.terrainForRegion(queueUpdated.location.region)
                val combat = if (queueUpdated.isAlive) {
                    result.triggeredCombatId?.let { eid ->
                        contentRepo.getEncounterById(eid)?.let { engine.combatEngine.createSession(it, terrain = terrain) }
                    }
                } else null

                val persistedChar = persistState(
                    queueUpdated,
                    _uiState.value.gossipList
                )
                markOverlayDismissed()
                _uiState.update {
                    it.copy(
                        character = persistedChar,
                        activeEventQueue = if (persistedChar.isAlive) {
                            remainingDisplay
                        } else emptyList(),
                        activeEventResult = if (persistedChar.isAlive) result else null,
                        activeCombatSession = if (persistedChar.isAlive) (combat ?: it.activeCombatSession) else null
                    )
                }
            }

        }
    }

    fun dismissEventResult() {
        markOverlayDismissed()
        _uiState.update { it.copy(activeEventResult = null) }
    }

    fun attemptBreakthrough() {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            if (!engine.cultivationEngine.canAttemptBreakthrough(current)) {
                val logged = when (engine.cultivationEngine.breakthroughBlocker(current)) {
                    "NO_ROOT" -> appendActionLog(
                        current,
                        "Breakthrough blocked: No Spiritual Root. Awaken a root through rare arcs or focus on mortal Jianghu paths.",
                        "الاختراق مغلق: لا تملك جذراً روحياً. أيقظ جذراً عبر المسارات النادرة أو ركّز على فنون الجيانغهو.",
                        "无灵根无法突破境界。"
                    )
                    "MERIDIAN_CLOSED" -> appendActionLog(
                        current,
                        "Breakthrough blocked: Meridians are Closed (Stage 1). Open your meridians first.",
                        "الاختراق مغلق: خطوط طولك مغلقة (المرحلة ١). افتح خطوط طولك أولاً.",
                        "经脉闭塞，请先打通经脉。"
                    )
                    else -> current
                }
                if (logged !== current) {
                    coroutineScope {
                        val persisted = persistState(logged, _uiState.value.gossipList)
                        _uiState.update { it.copy(character = persisted) }
                    }
                }
                return@launchGuarded
            }
            val rng = actionRng(current, "breakthrough:${current.cultivation.rank}")
            val (updated, result) = engine.cultivationEngine.attemptBreakthrough(current, rng)
            coroutineScope {
                val evaluated = engine.legacyAndGossipEngine.evaluateAchievements(updated)
                val persisted = persistState(evaluated, _uiState.value.gossipList)
                _uiState.update {
                    it.copy(
                        character = persisted,
                        activeBreakthroughResult = if (persisted.isAlive) result else null,
                        activeEventQueue = if (persisted.isAlive) it.activeEventQueue else emptyList(),
                        activeEventResult = if (persisted.isAlive) it.activeEventResult else null,
                        activeCombatSession = if (persisted.isAlive) it.activeCombatSession else null
                    )
                }
            }

        }
    }

    fun dismissBreakthroughResult() {
        markOverlayDismissed()
        _uiState.update { it.copy(activeBreakthroughResult = null) }
    }

    fun treatQiDeviation() {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val updated = engine.cultivationEngine.treatQiDeviation(current)
            coroutineScope {
                val persisted = persistState(updated, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted) }
            }

        }
    }

    fun performActivity(activity: ActivityInfo) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val rng = actionRng(current, "activity:${activity.id}")
            val outcome = engine.executeActivity(current, activity, rng)
            val lang = _uiState.value.preferences.language

            coroutineScope {
                // No new gossip: reuse the UI list instance itself so
                // the repository can skip rewriting unchanged gossip.
                val newGossip = outcome.generatedGossip?.let {
                    cappedGossip(listOf(it) + _uiState.value.gossipList)
                } ?: cappedGossip(_uiState.value.gossipList)

                val persisted = persistState(outcome.character, newGossip)

                val terrain = engine.combatEngine.terrainForRegion(persisted.location.region)
                val combatSession = if (persisted.isAlive) {
                    when {
                        outcome.triggersTournament -> contentRepo.getEncounters().firstOrNull()?.let {
                            engine.combatEngine.createTournamentSession(persisted.name, it, terrain, lang)
                        }
                        outcome.triggersCombat -> contentRepo.getEncounters().firstOrNull()?.let {
                            engine.combatEngine.createSession(it, isTournament = false, terrain = terrain)
                        }
                        else -> null
                    }
                } else null

                _uiState.update {
                    it.copy(
                        character = persisted,
                        gossipList = newGossip,
                        activeEventQueue = if (persisted.isAlive) it.activeEventQueue else emptyList(),
                        activeEventResult = if (persisted.isAlive) it.activeEventResult else null,
                        activeCombatSession = if (persisted.isAlive) (combatSession ?: it.activeCombatSession) else null
                    )
                }
            }

        }
    }

    fun travelToRegion(region: RegionInfo, cityIndex: Int = 0) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val (updated, ok, msg) = engine.travelToRegionWithResult(current, region, cityIndex)
            if (!ok) {
                _uiState.update { it.copy(bannerMessage = msg) }
                return@launchGuarded
            }
            coroutineScope {
                val persisted = persistState(updated, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted, bannerMessage = msg) }
            }

        }
    }

    fun joinSect(sect: SectInfo) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val (updated, ok) = engine.joinSect(current, sect, contentRepo.getTechniques())
            if (!ok) return@launchGuarded
            coroutineScope {
                val persisted = persistState(updated, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted) }
            }

        }
    }

    fun learnTechnique(tech: TechniqueInfo) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val (updated, ok) = engine.learnTechnique(current, tech)
            if (!ok) return@launchGuarded
            coroutineScope {
                val persisted = persistState(updated, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted) }
            }

        }
    }

    fun interactWithNpc(npcId: String, action: InteractionAction) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val applied = engine.relationshipEngine.applyInteraction(current, npcId, action)
            val updated = when (action) {
                is InteractionAction.Divorce -> appendActionLog(
                    applied,
                    "Marriage dissolved.",
                    "تم الانفصال وإنهاء الزواج.",
                    "已解除婚约。"
                )
                is InteractionAction.ExplainGossip -> appendActionLog(
                    applied,
                    "Clarified rumors directly.",
                    "تم توضيح الشائعات مباشرة.",
                    "已当面澄清传闻。"
                )
                else -> applied
            }
            coroutineScope {
                val persisted = persistState(updated, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted) }
            }

        }
    }

    fun proposeMarriage(npcId: String) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val rng = actionRng(current, "npc-marriage:$npcId")
            val (proposed, ok) = engine.relationshipEngine.proposeMarriage(current, npcId, rng)
            val updated = if (ok) {
                proposed
            } else {
                appendActionLog(
                    proposed,
                    "Marriage proposal requirements not met or declined.",
                    "لم تتحقق شروط الزواج أو رُفض الطلب.",
                    "求婚条件未足或遭婉拒。"
                )
            }
            coroutineScope {
                val persisted = persistState(updated, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted) }
            }

        }
    }

    fun tryHaveChild() {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val rng = actionRng(current, "child")
            val (updated, _) = engine.relationshipEngine.tryHaveChild(current, rng)
            coroutineScope {
                val persisted = persistState(updated, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted) }
            }

        }
    }

    fun sendChildToSect(childId: String, sectId: String) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val updated = engine.relationshipEngine.sendChildToSect(current, childId, sectId)
            coroutineScope {
                val persisted = persistState(updated, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted) }
            }

        }
    }

    fun startSparDuel(npc: NpcRelationship) {
        launchGuarded {
            val current = _uiState.value.character
            val terrain = if (current != null) engine.combatEngine.terrainForRegion(current.location.region) else com.example.data.model.TerrainType.CITY
            val session = CombatSession(
                enemyNameEn = npc.name,
                enemyNameAr = npc.name,
                enemyNameZh = npc.name,
                enemyMaxHealth = 75 + npc.cultivationRealm.order * 12,
                enemyHealth = 75 + npc.cultivationRealm.order * 12,
                enemyPower = 28 + npc.cultivationRealm.order * 10,
                enemyQi = 35 + npc.cultivationRealm.order * 10,
                bribeCost = 100L,
                rewardWealth = 60L,
                rewardReputation = 8,
                terrain = terrain,
                enemyRealmOrder = npc.cultivationRealm.order
            )
            _uiState.update { it.copy(activeCombatSession = session) }

        }
    }

    fun executeCombatStrike(stance: CombatStance, technique: TechniqueInfo?) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val session = _uiState.value.activeCombatSession ?: return@launchGuarded
            val rng = actionRng(current, "combat-strike:${session.enemyNameEn}")
            val actionMode = when {
                stance == CombatStance.EVASIVE && technique == null && (session.isTournament || session.isFriendlyOrTournament) ->
                    com.example.domain.engine.CombatActionMode.DELIBERATE_MISTAKE
                stance == CombatStance.DEFENSIVE ->
                    com.example.domain.engine.CombatActionMode.DEFEND_SKILL
                else ->
                    com.example.domain.engine.CombatActionMode.STRIKE
            }
            val (struckChar, updatedSession, _) = engine.combatEngine.resolveCombatTurn(
                character = current,
                session = session,
                mode = actionMode,
                technique = technique,
                lang = _uiState.value.preferences.language,
                rng = rng
            )
            val updatedChar = if (updatedSession.isTournament && updatedSession.isFinished && !session.isFinished) {
                engine.worldSimulationEngine.recordTournamentResult(
                    character = struckChar,
                    session = updatedSession,
                    playerWon = updatedSession.playerWon == true
                )
            } else struckChar

            coroutineScope {
                val persisted = persistState(updatedChar, _uiState.value.gossipList)
                _uiState.update {
                    it.copy(
                        character = persisted,
                        activeEventQueue = if (persisted.isAlive) it.activeEventQueue else emptyList(),
                        activeEventResult = if (persisted.isAlive) it.activeEventResult else null,
                        activeCombatSession = if (persisted.isAlive) updatedSession else null
                    )
                }
            }

        }
    }

    fun combatFlee() {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val session = _uiState.value.activeCombatSession ?: return@launchGuarded
            val rng = actionRng(current, "combat-flee:${session.enemyNameEn}")
            val (updated, fled) = engine.combatEngine.attemptFlee(current, session, rng)
            if (fled) markOverlayDismissed()
            coroutineScope {
                val persisted = persistState(updated, _uiState.value.gossipList)
                _uiState.update {
                    it.copy(
                        character = persisted,
                        activeCombatSession = if (fled) null else session.copy(
                            logs = listOf("Failed to escape!") + session.logs
                        )
                    )
                }
            }

        }
    }

    fun combatNegotiate() {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val session = _uiState.value.activeCombatSession ?: return@launchGuarded
            val rng = actionRng(current, "combat-negotiate:${session.enemyNameEn}")
            val ok = engine.combatEngine.attemptNegotiate(current, rng)
            if (ok) {
                markOverlayDismissed()
                val logged = appendActionLog(
                    current,
                    "Negotiated a peaceful truce with ${session.enemyNameEn}.",
                    "نجحت في التفاوض وإنهاء النزاع مع ${session.enemyNameAr} بسلام.",
                    "与 ${session.enemyNameZh} 达成和解。"
                )
                coroutineScope {
                    val persisted = persistState(logged, _uiState.value.gossipList)
                    _uiState.update { it.copy(character = persisted, activeCombatSession = null) }
                }
            } else {
                // Persist the failed attempt: the roll consumed this
                // action counter, and only a save advances it.
                val logged = appendActionLog(
                    current,
                    "Negotiation with ${session.enemyNameEn} failed.",
                    "فشل التفاوض مع ${session.enemyNameAr}.",
                    "与 ${session.enemyNameZh} 谈判失败。"
                )
                coroutineScope {
                    val persisted = persistState(logged, _uiState.value.gossipList)
                    _uiState.update {
                        it.copy(
                            character = persisted,
                            activeCombatSession = session.copy(logs = listOf("Negotiation failed!") + session.logs)
                        )
                    }
                }
            }

        }
    }

    fun combatBribe() {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val session = _uiState.value.activeCombatSession ?: return@launchGuarded
            if (current.stats.wealth < session.bribeCost) return@launchGuarded
            markOverlayDismissed()
            val updated = current.copy(
                stats = current.stats.copy(wealth = current.stats.wealth - session.bribeCost).clamped()
            )
            coroutineScope {
                val persisted = persistState(updated, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted, activeCombatSession = null) }
            }

        }
    }

    fun closeCombatDialog() {
        markOverlayDismissed()
        _uiState.update { it.copy(activeCombatSession = null) }
    }

    fun counterGossipPublic(gossipId: String) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val updated = current.copy(
                stats = current.stats.copy(reputation = current.stats.reputation + 5).clamped()
            )
            val nextGossip = cappedGossip(_uiState.value.gossipList.filterNot { it.id == gossipId })
            coroutineScope {
                val persisted = persistState(updated, nextGossip)
                _uiState.update { it.copy(character = persisted, gossipList = nextGossip) }
            }

        }
    }

    fun counterGossipBribe(gossipId: String) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            if (current.stats.wealth < 120L) return@launchGuarded
            val updated = current.copy(
                stats = current.stats.copy(wealth = current.stats.wealth - 120L).clamped()
            )
            val nextGossip = cappedGossip(_uiState.value.gossipList.filterNot { it.id == gossipId })
            coroutineScope {
                val persisted = persistState(updated, nextGossip)
                _uiState.update { it.copy(character = persisted, gossipList = nextGossip) }
            }

        }
    }

    fun continueAsHeir(heirRel: NpcRelationship) {
        launchGuarded {
            val parent = _uiState.value.character ?: return@launchGuarded
            val lang = _uiState.value.preferences.language
            val rng = actionRng(parent, "heir:${parent.generation}:${heirRel.npcId}")
            val heirRaw = engine.legacyAndGossipEngine.createHeirCharacter(parent, heirRel, lang, rng)
            val heirChar = heirRaw.copy(
                expansion = heirRaw.expansion.copy(
                    pendingEvents = emptyList(),
                    // The heir creation consumes the parent's action:
                    // persist parent counter + 1 with the heir (this
                    // path bypasses persistState), matching the
                    // reincarnation paths, instead of resetting to 0.
                    actionCounter = parent.expansion.actionCounter.coerceAtLeast(0L) + 1L
                )
            )
            coroutineScope {
                gameRepo.saveCharacter(heirChar, lang)
                refreshSavedCharacters()
                _uiState.update {
                    it.copy(
                        character = heirChar,
                        gossipList = emptyList(),
                        activeEventQueue = emptyList(),
                        activeEventResult = null,
                        activeBreakthroughResult = null,
                        activeCombatSession = null
                    )
                }
            }

        }
    }

    // Settings & Preferences
    fun setLanguage(lang: AppLanguage) {
        viewModelScope.launch { gameRepo.setLanguage(lang) }
    }

    fun setReducedMotion(enabled: Boolean) {
        viewModelScope.launch { gameRepo.setReducedMotion(enabled) }
    }

    fun setArabicNumerals(enabled: Boolean) {
        viewModelScope.launch { gameRepo.setArabicNumerals(enabled) }
    }

    fun setDyslexiaFontEnabled(enabled: Boolean) {
        viewModelScope.launch { gameRepo.setDyslexiaFontEnabled(enabled) }
    }

    fun setTextScale(scale: Float) {
        viewModelScope.launch { gameRepo.setTextScale(scale) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { gameRepo.setHapticsEnabled(enabled) }
    }

    fun setMasterVolume(volume: Float) {
        viewModelScope.launch { gameRepo.setMasterVolume(volume) }
    }

    fun setSoundVolume(volume: Float) {
        viewModelScope.launch { gameRepo.setSoundVolume(volume) }
    }

    fun setMusicVolume(volume: Float) {
        viewModelScope.launch { gameRepo.setMusicVolume(volume) }
    }

    fun setTypewriterSpeed(speed: Int) {
        viewModelScope.launch { gameRepo.setTypewriterSpeed(speed) }
    }

    fun setAutoAdvanceDefault(enabled: Boolean) {
        viewModelScope.launch { gameRepo.setAutoAdvanceDefault(enabled) }
    }

    fun setColorblindMode(enabled: Boolean) {
        viewModelScope.launch { gameRepo.setColorblindMode(enabled) }
    }

    fun setRomanceIntensity(level: Int) {
        viewModelScope.launch { gameRepo.setRomanceIntensity(level) }
    }

    fun setViolenceIntensity(level: Int) {
        viewModelScope.launch { gameRepo.setViolenceIntensity(level) }
    }

    fun completeOnboarding() {
        viewModelScope.launch { gameRepo.setOnboardingCompleted(true) }
    }

    fun replayOnboarding() {
        viewModelScope.launch { gameRepo.setOnboardingCompleted(false) }
    }

    fun markHintSeen(hintKey: String) {
        viewModelScope.launch { gameRepo.markHintSeen(hintKey) }
    }

    fun exportSaveJson(characterId: String?, onResult: (String?) -> Unit) {
        val targetId = characterId ?: _uiState.value.character?.id ?: _uiState.value.saveSlots.firstOrNull()?.characterId
        if (targetId == null) {
            onResult(null)
            return
        }
        viewModelScope.launch(Dispatchers.Default) {
            // Snapshot under persistMutex: character and gossip are
            // written as separate transactions inside persistState, so
            // an unguarded export could capture a torn pair (new
            // character, old gossip) mid-persist.
            val result = runCatching {
                persistMutex.withLock { gameRepo.exportCharacterBundleJson(targetId) }
            }
            result.exceptionOrNull()?.let { err ->
                if (err is kotlinx.coroutines.CancellationException) throw err
                _uiState.update {
                    it.copy(actionError = err.message ?: "The chronicle could not be exported.")
                }
            }
            // Callback may drive share/UI: deliver it on Main.
            withContext(Dispatchers.Main) { onResult(result.getOrNull()) }
        }
    }

    fun importSaveJson(json: String, onResult: (Boolean) -> Unit) {
        launchGuarded(onRejected = { onResult(false) }) {
            coroutineScope {
                val lang = _uiState.value.preferences.language
                val rawImported = gameRepo.importCharacterBundleJson(json, lang)
                if (rawImported != null) {
                    val imported = engine.worldSimulationEngine.ensureAuctionLotsPopulated(rawImported)
                    val gossip = gameRepo.getGossipOnce(imported.id)
                    refreshSavedCharacters()
                    _uiState.update {
                        it.copy(
                            character = imported,
                            gossipList = cappedGossip(gossip),
                            activeEventQueue = duePendingQueue(imported),
                            activeEventResult = null,
                            activeCombatSession = null,
                            showNewLifeDialog = false
                        )
                    }
                    withContext(Dispatchers.Main) { onResult(true) }
                } else {
                    withContext(Dispatchers.Main) { onResult(false) }
                }
            }

        }
    }

    fun resetAllData() {
        launchGuarded {
            coroutineScope {
                gameRepo.resetAllData()
                _uiState.update {
                    it.copy(
                        character = null,
                        saveSlots = emptyList(),
                        savedCharactersMap = emptyMap(),
                        gossipList = emptyList(),
                        activeEventQueue = emptyList(),
                        activeEventResult = null,
                        activeBreakthroughResult = null,
                        activeCombatSession = null,
                        showNewLifeDialog = false
                    )
                }
            }

        }
    }

    fun saveNow() {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val updated = appendActionLog(
                current,
                "Chronicle manually saved.",
                "تم حفظ المخطوطة في السجل.",
                "手动保存江湖卷轴。"
            )
            coroutineScope {
                val persisted = persistState(updated, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted) }
            }

        }
    }

    // --- Expansion Actions: Stories, Daily AP, Dantian, Zones, Living World, Soul & Reincarnation ---

    fun resolveStoryChoice(nodeId: String, choiceId: String) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val result = engine.storyEngine.applyChoice(current, nodeId, choiceId)
            if (!result.succeeded) return@launchGuarded
            markOverlayDismissed()
            coroutineScope {
                val persisted = persistState(result.character, _uiState.value.gossipList)
                val terrain = engine.combatEngine.terrainForRegion(persisted.location.region)
                val combat = if (persisted.isAlive) {
                    result.triggerCombatEncounterId?.let { eid ->
                        contentRepo.getEncounterById(eid)?.let { engine.combatEngine.createSession(it, terrain = terrain) }
                    }
                } else null
                _uiState.update {
                    it.copy(
                        character = persisted,
                        activeEventQueue = if (persisted.isAlive) it.activeEventQueue else emptyList(),
                        activeEventResult = if (persisted.isAlive) it.activeEventResult else null,
                        activeCombatSession = if (persisted.isAlive) (combat ?: it.activeCombatSession) else null
                    )
                }
            }

        }
    }

    fun endDay() {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            if (!current.isAlive) return@launchGuarded
            val rng = actionRng(current, "end-day:${current.expansion.actionPoints.currentDay}")
            val (updated, summaryLines) = engine.worldSimulationEngine.tickDay(current, rng)
            coroutineScope {
                val persisted = persistState(updated, _uiState.value.gossipList)
                _uiState.update {
                    it.copy(
                        character = persisted,
                        showDaySummaryDialog = true,
                        daySummaryLines = summaryLines
                    )
                }
            }

        }
    }

    fun dismissDaySummary() {
        markOverlayDismissed()
        _uiState.update { it.copy(showDaySummaryDialog = false) }
    }

    fun openDantian() {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val (updatedRaw, msg) = engine.dantianAndSoulEngine.openDantian(current)
            if (updatedRaw === current) {
                val logged = appendActionLog(current, msg, msg)
                coroutineScope {
                    val persisted = persistState(logged, _uiState.value.gossipList)
                    _uiState.update { it.copy(character = persisted) }
                }
                return@launchGuarded
            }
            coroutineScope {
                val persisted = persistState(updatedRaw, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted) }
            }

        }
    }

    fun cultivateDantian() {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            if (!engine.birthDestinyEngine.hasSpiritualRoot(current) ||
                current.expansion.meridianProfile.stage == MeridianStage.CLOSED ||
                !current.expansion.dantian.dantianOpened
            ) return@launchGuarded
            val spent = engine.actionPointEngine.spend(current, ActionPointType.GREEN, 1) ?: return@launchGuarded
            val (updatedRaw, msg) = engine.dantianAndSoulEngine.cultivateDantian(spent)
            val updated = appendActionLog(updatedRaw, msg, msg)
            coroutineScope {
                val persisted = persistState(updated, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted) }
            }

        }
    }

    fun purifyDantian() {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            if (!engine.birthDestinyEngine.hasSpiritualRoot(current) ||
                current.expansion.meridianProfile.stage == MeridianStage.CLOSED ||
                !current.expansion.dantian.dantianOpened
            ) return@launchGuarded
            val spent = engine.actionPointEngine.spend(current, ActionPointType.GREEN, 1) ?: return@launchGuarded
            val (updatedRaw, msg) = engine.dantianAndSoulEngine.purifyDantian(spent)
            val updated = appendActionLog(updatedRaw, msg, msg)
            coroutineScope {
                val persisted = persistState(updated, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted) }
            }

        }
    }

    fun advanceMeridianStage() {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val rng = actionRng(current, "meridian:${current.expansion.meridianProfile.stage.order}")
            val res = engine.birthDestinyEngine.advanceMeridians(current, rng)
            val logged = appendActionLog(
                res.character, res.messageEn, res.messageAr,
                isMilestone = res.succeeded
            )
            coroutineScope {
                val persisted = persistState(logged, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted) }
            }

        }
    }

    fun craftSpecialRoot(specialRootId: String) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val rng = actionRng(current, "craft-root:$specialRootId")
            val res = engine.birthDestinyEngine.craftSpecialRoot(current, specialRootId, rng)
            val lang = _uiState.value.preferences.language
            val msg = if (lang == AppLanguage.ARABIC) res.messageAr else res.messageEn
            val logged = appendActionLog(
                res.character, res.messageEn, res.messageAr,
                isMilestone = res.character !== current
            )
            coroutineScope {
                val persisted = persistState(logged, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted, bannerMessage = msg) }
            }

        }
    }

    fun exploreCultivationZone(zoneId: CultivationZoneId) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val zone = current.expansion.zoneProgress.find { it.zoneId == zoneId }
            if (zone == null || !zone.unlocked) return@launchGuarded
            val spent = engine.actionPointEngine.spend(current, ActionPointType.RED, 1) ?: return@launchGuarded
            val rng = actionRng(current, "zone:${zoneId.name}")
            val exploreRes = engine.worldSimulationEngine.exploreZoneWithDetails(spent, zoneId, rng)
            val logged = appendActionLog(
                exploreRes.character,
                exploreRes.messageEn,
                exploreRes.messageAr,
                isMilestone = exploreRes.droppedResourceId != null || exploreRes.encounterId != null
            )
            val terrain = engine.combatEngine.terrainForRegion(logged.location.region)
            val encounterInfo = exploreRes.encounterId?.let { eid ->
                contentRepo.getEncounterById(eid) ?: contentRepo.getEncounters().firstOrNull()
            }
            val combatSession = encounterInfo?.let {
                engine.combatEngine.createSession(it, isTournament = false, terrain = terrain)
            }
            coroutineScope {
                val persisted = persistState(logged, _uiState.value.gossipList)
                _uiState.update {
                    it.copy(
                        character = persisted,
                        activeCombatSession = combatSession ?: it.activeCombatSession
                    )
                }
            }

        }
    }

    fun interactWithRival(rivalId: String, action: RivalActionType) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val rng = actionRng(current, "rival:$rivalId:${action.name}")
            val (updatedChar, msgAr, msgEn) = engine.worldSimulationEngine.interactWithRival(current, rivalId, action, rng)
            val logged = appendActionLog(updatedChar, msgEn, msgAr)
            coroutineScope {
                val persisted = persistState(logged, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted) }
            }

        }
    }

    fun duelRival(rivalId: String) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val rival = current.expansion.worldState.rivals.find { it.id == rivalId } ?: return@launchGuarded
            val spent = engine.actionPointEngine.spend(current, ActionPointType.RED, 1) ?: return@launchGuarded
            val enc = engine.worldSimulationEngine.createDuelEncounterForRival(rival)
            val terrain = engine.combatEngine.terrainForRegion(spent.location.region)
            val session = engine.combatEngine.createSession(enc, isTournament = false, terrain = terrain)
            val logged = appendActionLog(
                spent,
                "Challenged rival ${rival.name} to a formal duel!",
                "تحدّيت المنافس ${rival.name} في مبارزة حاسمة!",
                isMilestone = true
            )
            coroutineScope {
                val persisted = persistState(logged, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted, activeCombatSession = session) }
            }

        }
    }

    fun claimTimedOpportunity(oppId: String) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val (updatedRaw, msg) = engine.worldSimulationEngine.claimOpportunity(current, oppId)
            if (updatedRaw === current) return@launchGuarded
            val updated = appendActionLog(updatedRaw, msg, msg, isMilestone = true)
            coroutineScope {
                val persisted = persistState(updated, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted) }
            }

        }
    }

    fun enterSecretRealm(realmId: String) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val (updatedRaw, msg) = engine.worldSimulationEngine.enterSecretRealm(current, realmId)
            if (updatedRaw === current) return@launchGuarded
            val updated = appendActionLog(updatedRaw, msg, msg, isMilestone = true)
            coroutineScope {
                val persisted = persistState(updated, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted) }
            }

        }
    }

    fun enterTournament(type: TournamentType, tournamentId: String? = null) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val lang = _uiState.value.preferences.language
            val rng = actionRng(current, "tournament:${type.name}:${tournamentId ?: "open"}")
            val (nextChar, session, msg) = engine.worldSimulationEngine.enterTournament(
                character = current,
                type = type,
                tournamentId = tournamentId,
                combatEngine = engine.combatEngine,
                lang = lang,
                rng = rng
            )
            coroutineScope {
                // Persist even when no session starts: the entry roll
                // consumed this action counter.
                val toPersist = if (session == null) appendActionLog(nextChar, msg, msg) else nextChar
                val persisted = persistState(toPersist, _uiState.value.gossipList)
                _uiState.update {
                    it.copy(
                        character = persisted,
                        activeCombatSession = session ?: it.activeCombatSession,
                        bannerMessage = msg
                    )
                }
            }

        }
    }

    fun buyBlackMarketOffer(offerId: String) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val (updatedRaw, msg) = engine.worldSimulationEngine.buyBlackMarketOffer(current, offerId)
            if (updatedRaw === current) {
                _uiState.update { it.copy(bannerMessage = msg) }
                return@launchGuarded
            }
            val updated = appendActionLog(updatedRaw, msg, msg, isMilestone = true)
            coroutineScope {
                val persisted = persistState(updated, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted, bannerMessage = msg) }
            }

        }
    }

    /**
     * Phase 2 regional market trade (MarketSection callback): parse the
     * commodity, delegate pricing/stock/wealth to MarketEngine, and
     * persist like buyBlackMarketOffer. MarketEngine reports a short
     * message code; a code with spaces is shown verbatim, otherwise a
     * plain Arabic summary is synthesized. An unchanged character means
     * the trade was refused — banner only, nothing persisted.
     */
    fun tradeCommodity(commodityId: String, qty: Int, buy: Boolean) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val commodity = runCatching {
                Commodity.valueOf(commodityId.trim().uppercase())
            }.getOrNull()
            if (commodity == null || qty <= 0) {
                _uiState.update {
                    it.copy(bannerMessage = "سلعة أو كمية غير صالحة للتجارة.")
                }
                return@launchGuarded
            }
            val (updatedRaw, code) = if (buy) {
                MarketEngine.buy(current, commodity, qty)
            } else {
                MarketEngine.sell(current, commodity, qty)
            }
            val msg = code.takeIf { it.isNotBlank() && ' ' in it }
                ?: if (updatedRaw == current) {
                    if (buy) {
                        "تعذّر الشراء: تحقق من فضتك ومخزون السوق."
                    } else {
                        "تعذّر البيع: تحقق من مخزونك وطلب السوق."
                    }
                } else if (buy) {
                    "اشتريت $qty من ${commodity.name} من سوق الإقليم."
                } else {
                    "بعت $qty من ${commodity.name} في سوق الإقليم."
                }
            if (updatedRaw == current) {
                _uiState.update { it.copy(bannerMessage = msg) }
                return@launchGuarded
            }
            val updated = appendActionLog(updatedRaw, msg, msg)
            coroutineScope {
                val persisted = persistState(updated, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted, bannerMessage = msg) }
            }
        }
    }

    fun acceptUnderworldContract(contractId: String) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val rng = actionRng(current, "contract:$contractId")
            val (updatedRaw, ok, msg) = engine.worldSimulationEngine.acceptUnderworldContract(current, contractId, rng)
            val updated = appendActionLog(updatedRaw, msg, msg, isMilestone = ok)
            coroutineScope {
                val persisted = persistState(updated, _uiState.value.gossipList)
                _uiState.update {
                    it.copy(
                        character = persisted,
                        bannerMessage = msg,
                        activeEventQueue = if (persisted.isAlive) it.activeEventQueue else emptyList(),
                        activeEventResult = if (persisted.isAlive) it.activeEventResult else null,
                        activeCombatSession = if (persisted.isAlive) it.activeCombatSession else null
                    )
                }
            }

        }
    }

    fun bribeWatchBounty() {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val (updated, msg) = engine.worldSimulationEngine.bribeWatchBounty(current)
            if (updated === current) {
                _uiState.update { it.copy(bannerMessage = msg) }
                return@launchGuarded
            }
            coroutineScope {
                val persisted = persistState(updated, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted, bannerMessage = msg) }
            }

        }
    }

    fun treatLongTermInjury(injuryId: String) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val (updatedRaw, msg) = engine.worldSimulationEngine.treatInjury(current, injuryId)
            if (updatedRaw === current) return@launchGuarded
            val updated = appendActionLog(updatedRaw, msg, msg)
            coroutineScope {
                val persisted = persistState(updated, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted) }
            }

        }
    }

    fun trainSoul() {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val spent = engine.actionPointEngine.spend(current, ActionPointType.GREEN, 1) ?: return@launchGuarded
            val (updatedRaw, msg) = engine.dantianAndSoulEngine.trainSoul(spent)
            val updated = appendActionLog(updatedRaw, msg, msg)
            coroutineScope {
                val persisted = persistState(updated, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted) }
            }

        }
    }

    fun splitSoulFragment() {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val (updatedRaw, msg) = engine.dantianAndSoulEngine.splitSoulFragment(
                current,
                purposeAr = "شظية استطلاع ومراقبة محدودة",
                purposeEn = "Limited scouting awareness shard"
            )
            if (updatedRaw === current) return@launchGuarded
            val updated = appendActionLog(updatedRaw, msg, msg, isMilestone = true)
            coroutineScope {
                val persisted = persistState(updated, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted) }
            }

        }
    }

    fun recallSoulFragment(fragmentId: String) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val recalled = engine.dantianAndSoulEngine.destroyOrRecallFragment(current, fragmentId, damaged = false)
            val updated = appendActionLog(recalled, "Recalled soul fragment safely.", "تمت استعادة الشظية الروحية.")
            coroutineScope {
                val persisted = persistState(updated, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted) }
            }

        }
    }

    fun setSoulDomain(specialty: String) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val (updatedRaw, msg) = engine.dantianAndSoulEngine.setSoulDomain(current, specialty)
            if (updatedRaw === current) return@launchGuarded
            val updated = appendActionLog(updatedRaw, msg, msg, isMilestone = true)
            coroutineScope {
                val persisted = persistState(updated, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted) }
            }

        }
    }

    fun archiveSoulMemory() {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val summary = "ذكرى عمر ${current.currentAge}: ${current.expansion.background.labelAr} (${current.cultivation.realm.labelAr})"
            val (updatedRaw, msg) = engine.dantianAndSoulEngine.archiveMemory(current, summary)
            if (updatedRaw === current) return@launchGuarded
            val updated = appendActionLog(updatedRaw, msg, msg)
            coroutineScope {
                val persisted = persistState(updated, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted) }
            }

        }
    }

    fun recruitDisciple() {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val rng = actionRng(current, "disciple-recruit")
            val (updatedRaw, msg) = engine.worldSimulationEngine.recruitDisciple(current, rng)
            val updated = appendActionLog(
                updatedRaw, msg, msg,
                isMilestone = updatedRaw !== current
            )
            coroutineScope {
                val persisted = persistState(updated, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted) }
            }

        }
    }

    fun trainDisciple(discipleId: String) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val (updatedRaw, msg) = engine.worldSimulationEngine.trainDisciple(current, discipleId)
            if (updatedRaw === current) return@launchGuarded
            val updated = appendActionLog(updatedRaw, msg, msg)
            coroutineScope {
                val persisted = persistState(updated, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted) }
            }

        }
    }

    fun getReincarnationVessels(): List<VesselCandidate> {
        val current = _uiState.value.character ?: return emptyList()
        return engine.dantianAndSoulEngine.buildVesselCandidates(current)
    }

    fun attemptReincarnationRebirth() {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val rng = actionRng(current, "reincarnation-rebirth")
            val res = engine.dantianAndSoulEngine.attemptReincarnationRebirth(current, rng)
            coroutineScope {
                val persisted = if (res.succeeded) {
                    // New life: pending events of the old life are dropped
                    // and the consumed action counter advances in the
                    // same save (this path bypasses persistState).
                    val reborn = res.character.copy(
                        expansion = res.character.expansion.copy(
                            pendingEvents = emptyList(),
                            actionCounter = current.expansion.actionCounter.coerceAtLeast(0L) + 1L
                        )
                    )
                    gameRepo.saveCharacter(reborn, _uiState.value.preferences.language)
                    refreshSavedCharacters()
                    reborn
                } else {
                    persistState(res.character, _uiState.value.gossipList)
                }
                _uiState.update {
                    it.copy(
                        character = persisted,
                        // New life, new chronicle: the old life's gossip
                        // must not follow the reborn character (new id).
                        // On failure the same life continues, gossip stays.
                        gossipList = if (res.succeeded) emptyList() else it.gossipList,
                        activeEventQueue = duePendingQueue(persisted),
                        lastReincarnationResult = res
                    )
                }
            }

        }
    }

    fun attemptVesselReincarnation(vessel: VesselCandidate) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val rng = actionRng(current, "reincarnation-vessel:${vessel.id}")
            val res = engine.dantianAndSoulEngine.attemptVesselReincarnation(current, vessel, rng)
            coroutineScope {
                val persisted = if (res.succeeded) {
                    // New life: pending events of the old life are dropped
                    // and the consumed action counter advances in the
                    // same save (this path bypasses persistState).
                    val reborn = res.character.copy(
                        expansion = res.character.expansion.copy(
                            pendingEvents = emptyList(),
                            actionCounter = current.expansion.actionCounter.coerceAtLeast(0L) + 1L
                        )
                    )
                    gameRepo.saveCharacter(reborn, _uiState.value.preferences.language)
                    refreshSavedCharacters()
                    reborn
                } else {
                    persistState(res.character, _uiState.value.gossipList)
                }
                _uiState.update {
                    it.copy(
                        character = persisted,
                        // New life, new chronicle: the old life's gossip
                        // must not follow the reborn character (new id).
                        // On failure the same life continues, gossip stays.
                        gossipList = if (res.succeeded) emptyList() else it.gossipList,
                        activeEventQueue = duePendingQueue(persisted),
                        lastReincarnationResult = res
                    )
                }
            }

        }
    }

    fun clearReincarnationResult() {
        _uiState.update { it.copy(lastReincarnationResult = null) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    // --- Alchemy, Grand Auction House, & Artifact Forge ---

    fun brewPill(recipeId: String) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val rng = actionRng(current, "brew:$recipeId")
            val outcome = engine.alchemyEngine.brewPill(current, recipeId, rng)
            val msg = if (_uiState.value.preferences.language == AppLanguage.ARABIC) outcome.messageAr else outcome.messageEn
            val nextChar = appendActionLog(outcome.character, outcome.messageEn, outcome.messageAr)
            coroutineScope {
                val persisted = persistState(nextChar, _uiState.value.gossipList)
                _uiState.update {
                    it.copy(
                        character = persisted,
                        bannerMessage = msg,
                        activeEventQueue = if (persisted.isAlive) it.activeEventQueue else emptyList(),
                        activeEventResult = if (persisted.isAlive) it.activeEventResult else null,
                        activeCombatSession = if (persisted.isAlive) it.activeCombatSession else null
                    )
                }
            }

        }
    }

    fun consumePill(itemId: String) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val outcome = engine.alchemyEngine.consumePill(current, itemId)
            val msg = if (_uiState.value.preferences.language == AppLanguage.ARABIC) outcome.messageAr else outcome.messageEn
            if (!outcome.succeeded) {
                _uiState.update { it.copy(bannerMessage = msg) }
                return@launchGuarded
            }
            val logged = appendActionLog(outcome.character, outcome.messageEn, outcome.messageAr)
            coroutineScope {
                val persisted = persistState(logged, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted, bannerMessage = msg) }
            }

        }
    }

    fun placeAuctionBid(lotId: String, bidSilver: Long) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val rng = actionRng(current, "auction:$lotId")
            val (nextRaw, _, msg) = engine.worldSimulationEngine.placeAuctionBid(current, lotId, bidSilver, rng)
            val nextChar = appendActionLog(nextRaw, msg, msg)
            coroutineScope {
                val persisted = persistState(nextChar, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted, bannerMessage = msg) }
            }

        }
    }

    fun temperEquipment(isArmor: Boolean, useSpiritStone: Boolean) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val (nextRaw, ok, msg) = engine.worldSimulationEngine.temperEquipment(current, isArmor, useSpiritStone)
            if (!ok) {
                _uiState.update { it.copy(bannerMessage = msg) }
                return@launchGuarded
            }
            val logged = appendActionLog(nextRaw, msg, msg)
            coroutineScope {
                val persisted = persistState(logged, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted, bannerMessage = msg) }
            }

        }
    }

    fun bindWeaponToRoot() {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val (nextRaw, ok, msg) = engine.worldSimulationEngine.bindWeaponToRoot(current)
            if (!ok) {
                _uiState.update { it.copy(bannerMessage = msg) }
                return@launchGuarded
            }
            val logged = appendActionLog(nextRaw, msg, msg, isMilestone = true)
            coroutineScope {
                val persisted = persistState(logged, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted, bannerMessage = msg) }
            }

        }
    }

    fun buyEquipment(specId: String) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val (nextRaw, ok, msg) = engine.worldSimulationEngine.buyAndEquipEquipment(current, specId)
            if (!ok) {
                _uiState.update { it.copy(bannerMessage = msg) }
                return@launchGuarded
            }
            val logged = appendActionLog(nextRaw, msg, msg, isMilestone = true)
            coroutineScope {
                val persisted = persistState(logged, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted, bannerMessage = msg) }
            }

        }
    }

    // --- Cultivation Manuals, Cultivation Methods, Body Tempering & Body Gates, Reincarnation Legacy ---

    fun learnCultivationManual(manual: CultivationManualInfo) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val lang = _uiState.value.preferences.language
            val (updatedRaw, msg) = engine.cultivationEngine.learnCultivationManual(current, manual)
            if (updatedRaw === current) {
                _uiState.update { it.copy(bannerMessage = msg) }
                return@launchGuarded
            }
            val title = manual.name(lang)
            val logged = appendActionLog(
                updatedRaw,
                "Learned Cultivation Manual: ${manual.nameEn}",
                "أتقنت دليل الزراعة: ${manual.nameAr}",
                "研习功法典籍：${manual.nameZh}",
                isMilestone = true
            )
            coroutineScope {
                val persisted = persistState(logged, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted, bannerMessage = "$msg ($title)") }
            }

        }
    }

    fun equipCultivationManual(manualId: String?) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val lang = _uiState.value.preferences.language
            val updatedRaw = engine.cultivationEngine.equipCultivationManual(current, manualId)
            if (updatedRaw === current) return@launchGuarded
            val manualTitle = manualId?.let { id -> CultivationManualCatalog.byId(id)?.name(lang) }
            val msg = if (manualTitle != null) {
                if (lang == AppLanguage.ARABIC) "تم تفعيل دليل الزراعة: $manualTitle"
                else "Equipped Cultivation Manual: $manualTitle"
            } else {
                if (lang == AppLanguage.ARABIC) "تم إلغاء تفعيل دليل الزراعة."
                else "Unequipped Cultivation Manual."
            }
            coroutineScope {
                val persisted = persistState(updatedRaw, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted, bannerMessage = msg) }
            }

        }
    }

    fun practiceCultivationMethod(method: CultivationMethodSpec) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val lang = _uiState.value.preferences.language
            val rng = actionRng(current, "practice:${method.id}")
            val res = engine.cultivationEngine.practiceCultivationMethod(current, method, rng)
            val msg = if (lang == AppLanguage.ARABIC) res.messageAr else res.messageEn
            val logged = appendActionLog(res.character, res.messageEn, res.messageAr)
            coroutineScope {
                val persisted = persistState(logged, _uiState.value.gossipList)
                _uiState.update { it.copy(character = persisted, bannerMessage = msg) }
            }

        }
    }

    fun temperBody(method: BodyTemperingMethod) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val lang = _uiState.value.preferences.language
            val rng = actionRng(current, "temper-body:${method.name}")
            val res = engine.dantianAndSoulEngine.temperBody(current, method, rng)
            val msg = if (lang == AppLanguage.ARABIC) res.messageAr else res.messageEn
            val logged = appendActionLog(
                res.character,
                res.messageEn,
                res.messageAr,
                isMilestone = res.reachedNewRealm || !res.character.isAlive
            )
            coroutineScope {
                val persisted = persistState(logged, _uiState.value.gossipList)
                _uiState.update {
                    it.copy(
                        character = persisted,
                        bannerMessage = msg,
                        activeEventQueue = if (persisted.isAlive) it.activeEventQueue else emptyList(),
                        activeEventResult = if (persisted.isAlive) it.activeEventResult else null,
                        activeCombatSession = if (persisted.isAlive) it.activeCombatSession else null
                    )
                }
            }

        }
    }

    fun openBodyGate(gateIndex: Int, assistNpcId: String?) {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            val lang = _uiState.value.preferences.language
            val ally = assistNpcId?.let { id -> current.relationships.find { it.npcId == id } }
            val rng = actionRng(current, "body-gate:$gateIndex")
            val res = engine.dantianAndSoulEngine.openBodyGate(current, gateIndex, ally, rng)
            val msg = if (lang == AppLanguage.ARABIC) res.messageAr else res.messageEn
            val logged = appendActionLog(
                res.character,
                res.messageEn,
                res.messageAr,
                isMilestone = res.succeeded || !res.character.isAlive
            )
            coroutineScope {
                val persisted = persistState(logged, _uiState.value.gossipList)
                _uiState.update {
                    it.copy(
                        character = persisted,
                        bannerMessage = msg,
                        activeEventQueue = if (persisted.isAlive) it.activeEventQueue else emptyList(),
                        activeEventResult = if (persisted.isAlive) it.activeEventResult else null,
                        activeCombatSession = if (persisted.isAlive) it.activeCombatSession else null
                    )
                }
            }

        }
    }

    fun claimLegacyAndEndLife() {
        launchGuarded {
            val current = _uiState.value.character ?: return@launchGuarded
            if (!current.isAlive) return@launchGuarded
            val lang = _uiState.value.preferences.language
            val ended = appendActionLog(
                current.copy(
                    isAlive = false,
                    causeOfDeath = if (lang == AppLanguage.ARABIC) {
                        "آثر طيّ الفصل الفاني واحتساب إرثه"
                    } else {
                        "Concluded mortal chapter to claim legacy"
                    }
                ),
                en = "Chose to conclude this mortal life and claim accumulated Legacy Points.",
                ar = "اختار طيّ هذه الحياة واحتساب نقاط الإرث المكتسبة للتناسخ.",
                zh = "主动结束此世，结算轮回传承点数。",
                isMilestone = true
            )
            coroutineScope {
                val persisted = persistState(ended, _uiState.value.gossipList)
                _uiState.update {
                    it.copy(
                        character = persisted,
                        activeEventQueue = emptyList(),
                        activeEventResult = null,
                        activeBreakthroughResult = null,
                        activeCombatSession = null
                    )
                }
            }

        }
    }

    fun purchaseReincarnationUpgrade(upgradeId: ReincarnationUpgradeId) {
        launchGuarded {
            val lang = _uiState.value.preferences.language
            coroutineScope {
                val ok = gameRepo.purchaseReincarnationUpgrade(upgradeId)
                val msg = if (ok) {
                    when (lang) {
                        AppLanguage.ARABIC -> "تمت ترقية «${upgradeId.labelAr}» بنقاط الإرث!"
                        AppLanguage.ENGLISH -> "Upgraded ${upgradeId.labelEn}!"
                        AppLanguage.CHINESE -> "已升级「${upgradeId.labelZh}」！"
                    }
                } else {
                    when (lang) {
                        AppLanguage.ARABIC -> "نقاط الإرث غير كافية أو بلغت الترقية حدها الأقصى."
                        AppLanguage.ENGLISH -> "Insufficient Legacy Points or upgrade maxed out."
                        AppLanguage.CHINESE -> "传承点不足或已满级。"
                    }
                }
                _uiState.update { it.copy(bannerMessage = msg) }
            }

        }
    }

    private fun appendActionLog(
        character: Character,
        en: String,
        ar: String,
        zh: String = en,
        isMilestone: Boolean = false
    ): Character {
        val entry = LifeLogEntry(
            age = character.currentAge,
            textEn = en,
            textAr = ar,
            textZh = zh,
            isMilestone = isMilestone
        )
        return character.copy(lifeLog = (listOf(entry) + character.lifeLog).take(120))
    }

    /**
     * Single save choke point. The returned character is the persisted
     * one: its action counter has advanced by one (same save as the
     * action outcome, so deterministic rolls cannot repeat after a
     * reload), death has cleared pending events, and the legacy-claimed
     * flag is set before points are credited. Callers must use the
     * return value, never the pre-persist copy.
     */
    private suspend fun persistState(character: Character, gossip: List<GossipItem>): Character =
        persistMutex.withLock {
            val lang = _uiState.value.preferences.language
            val needsLegacyClaim = !character.isAlive && !character.expansion.legacyClaimed
            val finalChar = character.copy(
                expansion = character.expansion.copy(
                    actionCounter = character.expansion.actionCounter.coerceAtLeast(0L) + 1L,
                    pendingEvents = if (character.isAlive) {
                        // Cap the queue but never truncate away a
                        // must-fired AI consequence (":cons_" id); those
                        // are kept even past the cap.
                        val pending = character.expansion.pendingEvents
                        if (pending.size <= GameEngine.MAX_PENDING_EVENTS) {
                            pending
                        } else {
                            val consequences = pending.filter { ":cons_" in it.id }
                            val others = pending.filter { ":cons_" !in it.id }
                                .take(
                                    (GameEngine.MAX_PENDING_EVENTS -
                                        consequences.size).coerceAtLeast(0)
                                )
                            val keepIds = (consequences + others)
                                .map { it.id }.toSet()
                            pending.filter { it.id in keepIds }
                        }
                    } else {
                        emptyList()
                    },
                    legacyClaimed = character.expansion.legacyClaimed || needsLegacyClaim
                )
            )
            // Save the claimed state first, then credit points through the
            // idempotent per-character claim: neither a crash nor a retry
            // can grant the same life's legacy twice. The active-id
            // DataStore write (last, inside saveCharacter) is skipped
            // when this character is already the active one.
            val alreadyActive = _uiState.value.preferences.activeCharacterId == finalChar.id
            gameRepo.saveCharacter(finalChar, lang, activate = !alreadyActive)
            // Pass the identical instance when already within cap so
            // the repository can skip rewriting unchanged gossip.
            gameRepo.saveGossipList(finalChar.id, cappedGossip(gossip))
            if (needsLegacyClaim) {
                val breakdown = engine.legacyAndGossipEngine.calculateLegacyBreakdown(character)
                gameRepo.claimLegacyPoints(finalChar.id, breakdown.totalPoints)
            }
            if (!finalChar.isAlive) {
                val epitaph = buildEpitaphForCharacter(finalChar, lang)
                gameRepo.setLastEpitaph("${finalChar.name}: $epitaph")
            }
            // Incremental map update instead of reloading every save.
            _uiState.update { state ->
                state.copy(
                    savedCharactersMap = state.savedCharactersMap + (finalChar.id to finalChar),
                    activeEventQueue = if (finalChar.isAlive) state.activeEventQueue else emptyList()
                )
            }
            finalChar
        }

    private fun buildEpitaphForCharacter(character: Character, lang: AppLanguage): String {
        val topFeat = character.achievements.maxByOrNull { it.unlockedAge }
        if (topFeat != null) return topFeat.title(lang)
        val realmName = when (lang) {
            AppLanguage.ARABIC -> character.cultivation.realm.labelAr
            AppLanguage.ENGLISH -> character.cultivation.realm.labelEn
            AppLanguage.CHINESE -> character.cultivation.realm.labelZh
        }
        return when (lang) {
            AppLanguage.ARABIC -> "بلغ مقام $realmName"
            AppLanguage.ENGLISH -> "Walked to $realmName"
            AppLanguage.CHINESE -> "修至${realmName}"
        }
    }
}
