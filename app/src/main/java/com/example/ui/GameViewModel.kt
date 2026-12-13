package com.example.ui

import android.app.Application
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
import com.example.domain.engine.GameEngine
import com.example.domain.engine.ReincarnationResult
import com.example.domain.engine.RivalActionType
import com.example.domain.engine.SeededRNG
import com.example.domain.engine.VesselCandidate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
    private val gameRepo = GameRepository(application, db.characterDao(), db.saveDao(), db.gossipDao())
    val engine = GameEngine()

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    @Volatile
    private var lastOverlayDismissedMs: Long = 0L

    private fun markOverlayDismissed() {
        lastOverlayDismissedMs = System.currentTimeMillis()
    }

    init {
        loadInitialData()

        viewModelScope.launch {
            runCatching {
                gameRepo.saveSlotsFlow.collectLatest { slots ->
                    _uiState.update { it.copy(saveSlots = slots) }
                    refreshSavedCharacters()
                }
            }.onFailure { err ->
                _uiState.update { it.copy(actionError = err.message ?: "Failed to load saved chronicles.") }
            }
        }
    }

    fun retryInitialization() {
        _uiState.update { it.copy(isLoading = true, initError = null, contentError = null) }
        loadInitialData()
    }

    fun clearActionError() {
        _uiState.update { it.copy(actionError = null) }
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            val contentResult = runCatching { contentRepo.ensureLoaded() }
            val contentErrMsg = contentResult.exceptionOrNull()?.let {
                it.message ?: "Unable to load world scrolls."
            }
            _uiState.update {
                it.copy(
                    regions = contentRepo.getRegions(),
                    sects = contentRepo.getSects(),
                    techniques = contentRepo.getTechniques(),
                    cultivationManuals = contentRepo.getCultivationManuals(),
                    activities = contentRepo.getActivities(),
                    encounters = contentRepo.getEncounters(),
                    contentError = contentErrMsg
                )
            }
            refreshSavedCharacters()

            runCatching {
                gameRepo.preferencesFlow.collectLatest { prefs ->
                    val currentChar = _uiState.value.character
                    val activeId = prefs.activeCharacterId
                    when {
                        activeId != null && currentChar?.id != activeId -> {
                            val loadedRaw = gameRepo.getCharacterOnce(activeId)
                            val loaded = loadedRaw?.let { engine.worldSimulationEngine.ensureAuctionLotsPopulated(it) }
                            val gossip = if (loaded != null) gameRepo.getGossipOnce(loaded.id) else emptyList()
                            _uiState.update {
                                it.copy(
                                    preferences = prefs,
                                    character = loaded,
                                    gossipList = gossip,
                                    isLoading = false,
                                    initError = null
                                )
                            }
                        }
                        else -> {
                            _uiState.update {
                                it.copy(
                                    preferences = prefs,
                                    isLoading = false,
                                    initError = null
                                )
                            }
                        }
                    }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        initError = err.message ?: "Unable to initialize preferences or save store."
                    )
                }
            }
        }
    }

    private suspend fun refreshSavedCharacters() {
        val all = runCatching { gameRepo.getAllCharactersOnce().associateBy { it.id } }.getOrDefault(emptyMap())
        _uiState.update { it.copy(savedCharactersMap = all) }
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
        viewModelScope.launch {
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

    fun loadSaveSlot(characterId: String) {
        viewModelScope.launch {
            val loadedRaw = runCatching { gameRepo.getCharacterOnce(characterId) }.getOrNull()
            if (loadedRaw == null) {
                _uiState.update {
                    it.copy(actionError = "Selected chronicle could not be opened or is missing.")
                }
                return@launch
            }
            val loaded = engine.worldSimulationEngine.ensureAuctionLotsPopulated(loadedRaw)
            val gossip = gameRepo.getGossipOnce(characterId)
            gameRepo.setActiveCharacterId(characterId)
            _uiState.update {
                it.copy(
                    character = loaded,
                    gossipList = gossip,
                    activeEventQueue = emptyList(),
                    activeEventResult = null,
                    activeCombatSession = null,
                    showNewLifeDialog = false,
                    actionError = null
                )
            }
        }
    }

    fun deleteSaveSlot(slotId: String, characterId: String) {
        viewModelScope.launch {
            gameRepo.deleteSave(slotId, characterId)
            if (_uiState.value.character?.id == characterId) {
                gameRepo.setActiveCharacterId(null)
                _uiState.update { it.copy(character = null, gossipList = emptyList()) }
            }
            refreshSavedCharacters()
        }
    }

    fun addSessionPlaytime(deltaSeconds: Long) {
        val activeId = _uiState.value.character?.id ?: return
        viewModelScope.launch {
            gameRepo.incrementPlaytime(activeId, deltaSeconds)
        }
    }

    fun ageUp() {
        val state = _uiState.value
        val current = state.character ?: return
        val elapsedSinceDismiss = System.currentTimeMillis() - lastOverlayDismissedMs
        if (!current.isAlive ||
            current.expansion.activeStoryNodeId != null ||
            state.activeEventQueue.isNotEmpty() ||
            state.activeEventResult != null ||
            state.activeBreakthroughResult != null ||
            state.activeCombatSession != null ||
            (lastOverlayDismissedMs > 0L && elapsedSinceDismiss < 600L)
        ) return

        viewModelScope.launch {
            val outcome = engine.advanceYear(
                character = current,
                allEvents = contentRepo.getEvents(),
                allSects = contentRepo.getSects(),
                currentGossip = state.gossipList,
                allEncounters = contentRepo.getEncounters()
            )
            val persistedChar = persistState(outcome.character, outcome.updatedGossip)
            val terrain = engine.combatEngine.terrainForRegion(persistedChar.location.region)
            val combatSession = if (persistedChar.isAlive) {
                outcome.spontaneousEncounter?.let {
                    engine.combatEngine.createSession(it, isTournament = false, terrain = terrain)
                }
            } else null
            _uiState.update {
                it.copy(
                    character = persistedChar,
                    gossipList = outcome.updatedGossip,
                    activeEventQueue = if (persistedChar.isAlive) outcome.queuedEvents else emptyList(),
                    activeEventResult = null,
                    activeCombatSession = combatSession
                )
            }
        }
    }

    fun resolveEventChoice(event: GameEvent, choice: EventChoice) {
        val current = _uiState.value.character ?: return
        val rng = SeededRNG(SeededRNG.getAgeSeed(current.seed, current.currentAge) + event.id.hashCode())
        val (resolvedChar, result) = engine.eventEngine.resolveChoice(event, choice, current, rng)
        val updated = engine.resolveAscensionEventIfApplicable(event, choice, resolvedChar, result.isSuccess, rng)

        viewModelScope.launch {
            val remaining = if (!updated.isAlive) {
                emptyList()
            } else {
                _uiState.value.activeEventQueue.drop(1)
            }

            val terrain = engine.combatEngine.terrainForRegion(updated.location.region)
            val combat = if (updated.isAlive) {
                result.triggeredCombatId?.let { eid ->
                    contentRepo.getEncounterById(eid)?.let { engine.combatEngine.createSession(it, terrain = terrain) }
                }
            } else null

            val persistedChar = persistState(updated, _uiState.value.gossipList)
            markOverlayDismissed()
            _uiState.update {
                it.copy(
                    character = persistedChar,
                    activeEventQueue = remaining,
                    activeEventResult = if (persistedChar.isAlive) result else null,
                    activeCombatSession = if (persistedChar.isAlive) (combat ?: it.activeCombatSession) else null
                )
            }
        }
    }

    fun dismissEventResult() {
        markOverlayDismissed()
        _uiState.update { it.copy(activeEventResult = null) }
    }

    fun attemptBreakthrough() {
        val current = _uiState.value.character ?: return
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
                viewModelScope.launch {
                    persistState(logged, _uiState.value.gossipList)
                    _uiState.update { it.copy(character = logged) }
                }
            }
            return
        }
        val rng = SeededRNG(SeededRNG.getAgeSeed(current.seed, current.currentAge) + current.cultivation.rank * 77L)
        val (updated, result) = engine.cultivationEngine.attemptBreakthrough(current, rng)
        viewModelScope.launch {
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

    fun dismissBreakthroughResult() {
        markOverlayDismissed()
        _uiState.update { it.copy(activeBreakthroughResult = null) }
    }

    fun treatQiDeviation() {
        val current = _uiState.value.character ?: return
        val updated = engine.cultivationEngine.treatQiDeviation(current)
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated) }
        }
    }

    fun performActivity(activity: ActivityInfo) {
        val current = _uiState.value.character ?: return
        val rng = SeededRNG(SeededRNG.getAgeSeed(current.seed, current.currentAge) + activity.id.hashCode())
        val outcome = engine.executeActivity(current, activity, rng)
        val lang = _uiState.value.preferences.language

        viewModelScope.launch {
            val newGossip = outcome.generatedGossip?.let {
                listOf(it) + _uiState.value.gossipList
            } ?: _uiState.value.gossipList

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

    fun travelToRegion(region: RegionInfo, cityIndex: Int = 0) {
        val current = _uiState.value.character ?: return
        val (updated, ok, msg) = engine.travelToRegionWithResult(current, region, cityIndex)
        if (!ok) {
            _uiState.update { it.copy(bannerMessage = msg) }
            return
        }
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated, bannerMessage = msg) }
        }
    }

    fun joinSect(sect: SectInfo) {
        val current = _uiState.value.character ?: return
        val (updated, ok) = engine.joinSect(current, sect, contentRepo.getTechniques())
        if (!ok) return
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated) }
        }
    }

    fun learnTechnique(tech: TechniqueInfo) {
        val current = _uiState.value.character ?: return
        val (updated, ok) = engine.learnTechnique(current, tech)
        if (!ok) return
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated) }
        }
    }

    fun interactWithNpc(npcId: String, action: InteractionAction) {
        val current = _uiState.value.character ?: return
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
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated) }
        }
    }

    fun proposeMarriage(npcId: String) {
        val current = _uiState.value.character ?: return
        val rng = SeededRNG(SeededRNG.getAgeSeed(current.seed, current.currentAge) + npcId.hashCode())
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
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated) }
        }
    }

    fun tryHaveChild() {
        val current = _uiState.value.character ?: return
        val rng = SeededRNG(SeededRNG.getAgeSeed(current.seed, current.currentAge) + 404L)
        val (updated, _) = engine.relationshipEngine.tryHaveChild(current, rng)
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated) }
        }
    }

    fun sendChildToSect(childId: String, sectId: String) {
        val current = _uiState.value.character ?: return
        val updated = engine.relationshipEngine.sendChildToSect(current, childId, sectId)
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated) }
        }
    }

    fun startSparDuel(npc: NpcRelationship) {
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

    fun executeCombatStrike(stance: CombatStance, technique: TechniqueInfo?) {
        val current = _uiState.value.character ?: return
        val session = _uiState.value.activeCombatSession ?: return
        val rng = SeededRNG(System.nanoTime())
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

        viewModelScope.launch {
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

    fun combatFlee() {
        val current = _uiState.value.character ?: return
        val session = _uiState.value.activeCombatSession ?: return
        val rng = SeededRNG(System.nanoTime())
        val (updated, fled) = engine.combatEngine.attemptFlee(current, session, rng)
        if (fled) markOverlayDismissed()
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update {
                it.copy(
                    character = updated,
                    activeCombatSession = if (fled) null else session.copy(
                        logs = listOf("Failed to escape!") + session.logs
                    )
                )
            }
        }
    }

    fun combatNegotiate() {
        val current = _uiState.value.character ?: return
        val session = _uiState.value.activeCombatSession ?: return
        val rng = SeededRNG(System.nanoTime())
        val ok = engine.combatEngine.attemptNegotiate(current, rng)
        if (ok) {
            markOverlayDismissed()
            val logged = appendActionLog(
                current,
                "Negotiated a peaceful truce with ${session.enemyNameEn}.",
                "نجحت في التفاوض وإنهاء النزاع مع ${session.enemyNameAr} بسلام.",
                "与 ${session.enemyNameZh} 达成和解。"
            )
            viewModelScope.launch {
                persistState(logged, _uiState.value.gossipList)
                _uiState.update { it.copy(character = logged, activeCombatSession = null) }
            }
        } else {
            _uiState.update {
                it.copy(activeCombatSession = session.copy(logs = listOf("Negotiation failed!") + session.logs))
            }
        }
    }

    fun combatBribe() {
        val current = _uiState.value.character ?: return
        val session = _uiState.value.activeCombatSession ?: return
        if (current.stats.wealth < session.bribeCost) return
        markOverlayDismissed()
        val updated = current.copy(
            stats = current.stats.copy(wealth = current.stats.wealth - session.bribeCost).clamped()
        )
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated, activeCombatSession = null) }
        }
    }

    fun closeCombatDialog() {
        markOverlayDismissed()
        _uiState.update { it.copy(activeCombatSession = null) }
    }

    fun counterGossipPublic(gossipId: String) {
        val current = _uiState.value.character ?: return
        val updated = current.copy(
            stats = current.stats.copy(reputation = current.stats.reputation + 5).clamped()
        )
        val nextGossip = _uiState.value.gossipList.filterNot { it.id == gossipId }
        viewModelScope.launch {
            persistState(updated, nextGossip)
            _uiState.update { it.copy(character = updated, gossipList = nextGossip) }
        }
    }

    fun counterGossipBribe(gossipId: String) {
        val current = _uiState.value.character ?: return
        if (current.stats.wealth < 120L) return
        val updated = current.copy(
            stats = current.stats.copy(wealth = current.stats.wealth - 120L).clamped()
        )
        val nextGossip = _uiState.value.gossipList.filterNot { it.id == gossipId }
        viewModelScope.launch {
            persistState(updated, nextGossip)
            _uiState.update { it.copy(character = updated, gossipList = nextGossip) }
        }
    }

    fun continueAsHeir(heirRel: NpcRelationship) {
        val parent = _uiState.value.character ?: return
        val lang = _uiState.value.preferences.language
        val rng = SeededRNG(parent.seed + parent.generation * 999L)
        val heirChar = engine.legacyAndGossipEngine.createHeirCharacter(parent, heirRel, lang, rng)
        viewModelScope.launch {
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
        viewModelScope.launch {
            onResult(gameRepo.exportCharacterBundleJson(targetId))
        }
    }

    fun importSaveJson(json: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val lang = _uiState.value.preferences.language
            val rawImported = gameRepo.importCharacterBundleJson(json, lang)
            if (rawImported != null) {
                val imported = engine.worldSimulationEngine.ensureAuctionLotsPopulated(rawImported)
                val gossip = gameRepo.getGossipOnce(imported.id)
                refreshSavedCharacters()
                _uiState.update {
                    it.copy(
                        character = imported,
                        gossipList = gossip,
                        activeEventQueue = emptyList(),
                        activeEventResult = null,
                        activeCombatSession = null,
                        showNewLifeDialog = false
                    )
                }
                onResult(true)
            } else {
                onResult(false)
            }
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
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

    fun saveNow() {
        val current = _uiState.value.character ?: return
        val updated = appendActionLog(
            current,
            "Chronicle manually saved.",
            "تم حفظ المخطوطة في السجل.",
            "手动保存江湖卷轴。"
        )
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated) }
        }
    }

    // --- Expansion Actions: Stories, Daily AP, Dantian, Zones, Living World, Soul & Reincarnation ---

    fun resolveStoryChoice(nodeId: String, choiceId: String) {
        val current = _uiState.value.character ?: return
        val result = engine.storyEngine.applyChoice(current, nodeId, choiceId)
        if (!result.succeeded) return
        markOverlayDismissed()
        viewModelScope.launch {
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

    fun endDay() {
        val current = _uiState.value.character ?: return
        if (!current.isAlive) return
        val rng = SeededRNG(current.seed + current.expansion.actionPoints.currentDay * 131L)
        val (updated, summaryLines) = engine.worldSimulationEngine.tickDay(current, rng)
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update {
                it.copy(
                    character = updated,
                    showDaySummaryDialog = true,
                    daySummaryLines = summaryLines
                )
            }
        }
    }

    fun dismissDaySummary() {
        markOverlayDismissed()
        _uiState.update { it.copy(showDaySummaryDialog = false) }
    }

    fun openDantian() {
        val current = _uiState.value.character ?: return
        val (updatedRaw, msg) = engine.dantianAndSoulEngine.openDantian(current)
        if (updatedRaw === current) {
            val logged = appendActionLog(current, msg, msg)
            viewModelScope.launch {
                persistState(logged, _uiState.value.gossipList)
                _uiState.update { it.copy(character = logged) }
            }
            return
        }
        viewModelScope.launch {
            persistState(updatedRaw, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updatedRaw) }
        }
    }

    fun cultivateDantian() {
        val current = _uiState.value.character ?: return
        if (!engine.birthDestinyEngine.hasSpiritualRoot(current) ||
            current.expansion.meridianProfile.stage == MeridianStage.CLOSED ||
            !current.expansion.dantian.dantianOpened
        ) return
        val spent = engine.actionPointEngine.spend(current, ActionPointType.GREEN, 1) ?: return
        val (updatedRaw, msg) = engine.dantianAndSoulEngine.cultivateDantian(spent)
        val updated = appendActionLog(updatedRaw, msg, msg)
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated) }
        }
    }

    fun purifyDantian() {
        val current = _uiState.value.character ?: return
        if (!engine.birthDestinyEngine.hasSpiritualRoot(current) ||
            current.expansion.meridianProfile.stage == MeridianStage.CLOSED ||
            !current.expansion.dantian.dantianOpened
        ) return
        val spent = engine.actionPointEngine.spend(current, ActionPointType.GREEN, 1) ?: return
        val (updatedRaw, msg) = engine.dantianAndSoulEngine.purifyDantian(spent)
        val updated = appendActionLog(updatedRaw, msg, msg)
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated) }
        }
    }

    fun advanceMeridianStage() {
        val current = _uiState.value.character ?: return
        val rng = SeededRNG(current.seed xor (current.currentAge.toLong() shl 16) xor current.expansion.meridianProfile.stage.order.toLong())
        val res = engine.birthDestinyEngine.advanceMeridians(current, rng)
        if (!res.succeeded) return
        val logged = appendActionLog(res.character, res.messageEn, res.messageAr, isMilestone = true)
        viewModelScope.launch {
            persistState(logged, _uiState.value.gossipList)
            _uiState.update { it.copy(character = logged) }
        }
    }

    fun craftSpecialRoot(specialRootId: String) {
        val current = _uiState.value.character ?: return
        val rng = SeededRNG(System.nanoTime())
        val res = engine.birthDestinyEngine.craftSpecialRoot(current, specialRootId, rng)
        val lang = _uiState.value.preferences.language
        val msg = if (lang == AppLanguage.ARABIC) res.messageAr else res.messageEn
        if (res.character === current) {
            _uiState.update { it.copy(bannerMessage = msg) }
            return
        }
        val logged = appendActionLog(res.character, res.messageEn, res.messageAr, isMilestone = true)
        viewModelScope.launch {
            persistState(logged, _uiState.value.gossipList)
            _uiState.update { it.copy(character = logged, bannerMessage = msg) }
        }
    }

    fun exploreCultivationZone(zoneId: CultivationZoneId) {
        val current = _uiState.value.character ?: return
        val zone = current.expansion.zoneProgress.find { it.zoneId == zoneId }
        if (zone == null || !zone.unlocked) return
        val spent = engine.actionPointEngine.spend(current, ActionPointType.RED, 1) ?: return
        val rng = SeededRNG(current.seed + current.expansion.actionPoints.currentDay * 97L + zoneId.order + System.nanoTime().rem(997L))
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
        viewModelScope.launch {
            persistState(logged, _uiState.value.gossipList)
            _uiState.update {
                it.copy(
                    character = logged,
                    activeCombatSession = combatSession ?: it.activeCombatSession
                )
            }
        }
    }

    fun interactWithRival(rivalId: String, action: RivalActionType) {
        val current = _uiState.value.character ?: return
        val rng = SeededRNG(current.seed + current.expansion.actionPoints.currentDay * 53L + rivalId.hashCode())
        val (updatedChar, msgAr, msgEn) = engine.worldSimulationEngine.interactWithRival(current, rivalId, action, rng)
        if (updatedChar === current) return
        val logged = appendActionLog(updatedChar, msgEn, msgAr)
        viewModelScope.launch {
            persistState(logged, _uiState.value.gossipList)
            _uiState.update { it.copy(character = logged) }
        }
    }

    fun duelRival(rivalId: String) {
        val current = _uiState.value.character ?: return
        val rival = current.expansion.worldState.rivals.find { it.id == rivalId } ?: return
        val spent = engine.actionPointEngine.spend(current, ActionPointType.RED, 1) ?: return
        val enc = engine.worldSimulationEngine.createDuelEncounterForRival(rival)
        val terrain = engine.combatEngine.terrainForRegion(spent.location.region)
        val session = engine.combatEngine.createSession(enc, isTournament = false, terrain = terrain)
        val logged = appendActionLog(
            spent,
            "Challenged rival ${rival.name} to a formal duel!",
            "تحدّيت المنافس ${rival.name} في مبارزة حاسمة!",
            isMilestone = true
        )
        viewModelScope.launch {
            persistState(logged, _uiState.value.gossipList)
            _uiState.update { it.copy(character = logged, activeCombatSession = session) }
        }
    }

    fun claimTimedOpportunity(oppId: String) {
        val current = _uiState.value.character ?: return
        val (updatedRaw, msg) = engine.worldSimulationEngine.claimOpportunity(current, oppId)
        if (updatedRaw === current) return
        val updated = appendActionLog(updatedRaw, msg, msg, isMilestone = true)
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated) }
        }
    }

    fun enterSecretRealm(realmId: String) {
        val current = _uiState.value.character ?: return
        val (updatedRaw, msg) = engine.worldSimulationEngine.enterSecretRealm(current, realmId)
        if (updatedRaw === current) return
        val updated = appendActionLog(updatedRaw, msg, msg, isMilestone = true)
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated) }
        }
    }

    fun enterTournament(type: TournamentType, tournamentId: String? = null) {
        val current = _uiState.value.character ?: return
        val lang = _uiState.value.preferences.language
        val rng = SeededRNG(current.seed + current.currentAge * 89L + System.nanoTime().rem(991L))
        val (nextChar, session, msg) = engine.worldSimulationEngine.enterTournament(
            character = current,
            type = type,
            tournamentId = tournamentId,
            combatEngine = engine.combatEngine,
            lang = lang,
            rng = rng
        )
        if (session == null) {
            _uiState.update { it.copy(bannerMessage = msg) }
            return
        }
        viewModelScope.launch {
            persistState(nextChar, _uiState.value.gossipList)
            _uiState.update {
                it.copy(
                    character = nextChar,
                    activeCombatSession = session,
                    bannerMessage = msg
                )
            }
        }
    }

    fun buyBlackMarketOffer(offerId: String) {
        val current = _uiState.value.character ?: return
        val (updatedRaw, msg) = engine.worldSimulationEngine.buyBlackMarketOffer(current, offerId)
        if (updatedRaw === current) {
            _uiState.update { it.copy(bannerMessage = msg) }
            return
        }
        val updated = appendActionLog(updatedRaw, msg, msg, isMilestone = true)
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated, bannerMessage = msg) }
        }
    }

    fun acceptUnderworldContract(contractId: String) {
        val current = _uiState.value.character ?: return
        val rng = SeededRNG(current.seed + current.currentAge * 71L + System.nanoTime().rem(997L))
        val (updatedRaw, ok, msg) = engine.worldSimulationEngine.acceptUnderworldContract(current, contractId, rng)
        if (updatedRaw === current) {
            _uiState.update { it.copy(bannerMessage = msg) }
            return
        }
        val updated = appendActionLog(updatedRaw, msg, msg, isMilestone = true)
        viewModelScope.launch {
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

    fun bribeWatchBounty() {
        val current = _uiState.value.character ?: return
        val (updated, msg) = engine.worldSimulationEngine.bribeWatchBounty(current)
        if (updated === current) {
            _uiState.update { it.copy(bannerMessage = msg) }
            return
        }
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated, bannerMessage = msg) }
        }
    }

    fun treatLongTermInjury(injuryId: String) {
        val current = _uiState.value.character ?: return
        val (updatedRaw, msg) = engine.worldSimulationEngine.treatInjury(current, injuryId)
        if (updatedRaw === current) return
        val updated = appendActionLog(updatedRaw, msg, msg)
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated) }
        }
    }

    fun trainSoul() {
        val current = _uiState.value.character ?: return
        val spent = engine.actionPointEngine.spend(current, ActionPointType.GREEN, 1) ?: return
        val (updatedRaw, msg) = engine.dantianAndSoulEngine.trainSoul(spent)
        val updated = appendActionLog(updatedRaw, msg, msg)
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated) }
        }
    }

    fun splitSoulFragment() {
        val current = _uiState.value.character ?: return
        val (updatedRaw, msg) = engine.dantianAndSoulEngine.splitSoulFragment(
            current,
            purposeAr = "شظية استطلاع ومراقبة محدودة",
            purposeEn = "Limited scouting awareness shard"
        )
        if (updatedRaw === current) return
        val updated = appendActionLog(updatedRaw, msg, msg, isMilestone = true)
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated) }
        }
    }

    fun recallSoulFragment(fragmentId: String) {
        val current = _uiState.value.character ?: return
        val recalled = engine.dantianAndSoulEngine.destroyOrRecallFragment(current, fragmentId, damaged = false)
        val updated = appendActionLog(recalled, "Recalled soul fragment safely.", "تمت استعادة الشظية الروحية.")
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated) }
        }
    }

    fun setSoulDomain(specialty: String) {
        val current = _uiState.value.character ?: return
        val (updatedRaw, msg) = engine.dantianAndSoulEngine.setSoulDomain(current, specialty)
        if (updatedRaw === current) return
        val updated = appendActionLog(updatedRaw, msg, msg, isMilestone = true)
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated) }
        }
    }

    fun archiveSoulMemory() {
        val current = _uiState.value.character ?: return
        val summary = "ذكرى عمر ${current.currentAge}: ${current.expansion.background.labelAr} (${current.cultivation.realm.labelAr})"
        val (updatedRaw, msg) = engine.dantianAndSoulEngine.archiveMemory(current, summary)
        if (updatedRaw === current) return
        val updated = appendActionLog(updatedRaw, msg, msg)
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated) }
        }
    }

    fun recruitDisciple() {
        val current = _uiState.value.character ?: return
        val rng = SeededRNG(current.seed + current.currentAge * 41L + current.expansion.disciples.size)
        val (updatedRaw, msg) = engine.worldSimulationEngine.recruitDisciple(current, rng)
        if (updatedRaw === current) return
        val updated = appendActionLog(updatedRaw, msg, msg, isMilestone = true)
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated) }
        }
    }

    fun trainDisciple(discipleId: String) {
        val current = _uiState.value.character ?: return
        val (updatedRaw, msg) = engine.worldSimulationEngine.trainDisciple(current, discipleId)
        if (updatedRaw === current) return
        val updated = appendActionLog(updatedRaw, msg, msg)
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated) }
        }
    }

    fun getReincarnationVessels(): List<VesselCandidate> {
        val current = _uiState.value.character ?: return emptyList()
        return engine.dantianAndSoulEngine.buildVesselCandidates(current)
    }

    fun attemptReincarnationRebirth() {
        val current = _uiState.value.character ?: return
        val rng = SeededRNG(System.nanoTime())
        val res = engine.dantianAndSoulEngine.attemptReincarnationRebirth(current, rng)
        viewModelScope.launch {
            if (res.succeeded) {
                gameRepo.saveCharacter(res.character, _uiState.value.preferences.language)
                refreshSavedCharacters()
            } else {
                persistState(res.character, _uiState.value.gossipList)
            }
            _uiState.update {
                it.copy(
                    character = res.character,
                    lastReincarnationResult = res
                )
            }
        }
    }

    fun attemptVesselReincarnation(vessel: VesselCandidate) {
        val current = _uiState.value.character ?: return
        val rng = SeededRNG(System.nanoTime())
        val res = engine.dantianAndSoulEngine.attemptVesselReincarnation(current, vessel, rng)
        viewModelScope.launch {
            if (res.succeeded) {
                gameRepo.saveCharacter(res.character, _uiState.value.preferences.language)
                refreshSavedCharacters()
            } else {
                persistState(res.character, _uiState.value.gossipList)
            }
            _uiState.update {
                it.copy(
                    character = res.character,
                    lastReincarnationResult = res
                )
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
        val current = _uiState.value.character ?: return
        val rng = SeededRNG(System.nanoTime() xor current.seed)
        val outcome = engine.alchemyEngine.brewPill(current, recipeId, rng)
        val msg = if (_uiState.value.preferences.language == AppLanguage.ARABIC) outcome.messageAr else outcome.messageEn
        val nextChar = if (outcome.character !== current) {
            appendActionLog(outcome.character, outcome.messageEn, outcome.messageAr)
        } else current
        viewModelScope.launch {
            val persisted = if (nextChar !== current) {
                persistState(nextChar, _uiState.value.gossipList)
            } else nextChar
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

    fun consumePill(itemId: String) {
        val current = _uiState.value.character ?: return
        val outcome = engine.alchemyEngine.consumePill(current, itemId)
        val msg = if (_uiState.value.preferences.language == AppLanguage.ARABIC) outcome.messageAr else outcome.messageEn
        if (!outcome.succeeded) {
            _uiState.update { it.copy(bannerMessage = msg) }
            return
        }
        val logged = appendActionLog(outcome.character, outcome.messageEn, outcome.messageAr)
        viewModelScope.launch {
            persistState(logged, _uiState.value.gossipList)
            _uiState.update { it.copy(character = logged, bannerMessage = msg) }
        }
    }

    fun placeAuctionBid(lotId: String, bidSilver: Long) {
        val current = _uiState.value.character ?: return
        val rng = SeededRNG(System.nanoTime() xor current.seed)
        val (nextRaw, _, msg) = engine.worldSimulationEngine.placeAuctionBid(current, lotId, bidSilver, rng)
        val nextChar = if (nextRaw !== current) {
            appendActionLog(nextRaw, msg, msg)
        } else current
        viewModelScope.launch {
            if (nextChar !== current) {
                persistState(nextChar, _uiState.value.gossipList)
            }
            _uiState.update { it.copy(character = nextChar, bannerMessage = msg) }
        }
    }

    fun temperEquipment(isArmor: Boolean, useSpiritStone: Boolean) {
        val current = _uiState.value.character ?: return
        val (nextRaw, ok, msg) = engine.worldSimulationEngine.temperEquipment(current, isArmor, useSpiritStone)
        if (!ok) {
            _uiState.update { it.copy(bannerMessage = msg) }
            return
        }
        val logged = appendActionLog(nextRaw, msg, msg)
        viewModelScope.launch {
            persistState(logged, _uiState.value.gossipList)
            _uiState.update { it.copy(character = logged, bannerMessage = msg) }
        }
    }

    fun bindWeaponToRoot() {
        val current = _uiState.value.character ?: return
        val (nextRaw, ok, msg) = engine.worldSimulationEngine.bindWeaponToRoot(current)
        if (!ok) {
            _uiState.update { it.copy(bannerMessage = msg) }
            return
        }
        val logged = appendActionLog(nextRaw, msg, msg, isMilestone = true)
        viewModelScope.launch {
            persistState(logged, _uiState.value.gossipList)
            _uiState.update { it.copy(character = logged, bannerMessage = msg) }
        }
    }

    fun buyEquipment(specId: String) {
        val current = _uiState.value.character ?: return
        val (nextRaw, ok, msg) = engine.worldSimulationEngine.buyAndEquipEquipment(current, specId)
        if (!ok) {
            _uiState.update { it.copy(bannerMessage = msg) }
            return
        }
        val logged = appendActionLog(nextRaw, msg, msg, isMilestone = true)
        viewModelScope.launch {
            persistState(logged, _uiState.value.gossipList)
            _uiState.update { it.copy(character = logged, bannerMessage = msg) }
        }
    }

    // --- Cultivation Manuals, Cultivation Methods, Body Tempering & Body Gates, Reincarnation Legacy ---

    fun learnCultivationManual(manual: CultivationManualInfo) {
        val current = _uiState.value.character ?: return
        val lang = _uiState.value.preferences.language
        val (updatedRaw, msg) = engine.cultivationEngine.learnCultivationManual(current, manual)
        if (updatedRaw === current) {
            _uiState.update { it.copy(bannerMessage = msg) }
            return
        }
        val title = manual.name(lang)
        val logged = appendActionLog(
            updatedRaw,
            "Learned Cultivation Manual: ${manual.nameEn}",
            "أتقنت دليل الزراعة: ${manual.nameAr}",
            "研习功法典籍：${manual.nameZh}",
            isMilestone = true
        )
        viewModelScope.launch {
            val persisted = persistState(logged, _uiState.value.gossipList)
            _uiState.update { it.copy(character = persisted, bannerMessage = "$msg ($title)") }
        }
    }

    fun equipCultivationManual(manualId: String?) {
        val current = _uiState.value.character ?: return
        val lang = _uiState.value.preferences.language
        val updatedRaw = engine.cultivationEngine.equipCultivationManual(current, manualId)
        if (updatedRaw === current) return
        val manualTitle = manualId?.let { id -> CultivationManualCatalog.byId(id)?.name(lang) }
        val msg = if (manualTitle != null) {
            if (lang == AppLanguage.ARABIC) "تم تفعيل دليل الزراعة: $manualTitle"
            else "Equipped Cultivation Manual: $manualTitle"
        } else {
            if (lang == AppLanguage.ARABIC) "تم إلغاء تفعيل دليل الزراعة."
            else "Unequipped Cultivation Manual."
        }
        viewModelScope.launch {
            val persisted = persistState(updatedRaw, _uiState.value.gossipList)
            _uiState.update { it.copy(character = persisted, bannerMessage = msg) }
        }
    }

    fun practiceCultivationMethod(method: CultivationMethodSpec) {
        val current = _uiState.value.character ?: return
        val lang = _uiState.value.preferences.language
        val rng = SeededRNG(System.nanoTime() xor current.seed)
        val res = engine.cultivationEngine.practiceCultivationMethod(current, method, rng)
        val msg = if (lang == AppLanguage.ARABIC) res.messageAr else res.messageEn
        if (!res.succeeded) {
            _uiState.update { it.copy(bannerMessage = msg) }
            return
        }
        val logged = appendActionLog(res.character, res.messageEn, res.messageAr)
        viewModelScope.launch {
            val persisted = persistState(logged, _uiState.value.gossipList)
            _uiState.update { it.copy(character = persisted, bannerMessage = msg) }
        }
    }

    fun temperBody(method: BodyTemperingMethod) {
        val current = _uiState.value.character ?: return
        val lang = _uiState.value.preferences.language
        val rng = SeededRNG(System.nanoTime() xor current.seed)
        val res = engine.dantianAndSoulEngine.temperBody(current, method, rng)
        val msg = if (lang == AppLanguage.ARABIC) res.messageAr else res.messageEn
        if (res.character === current) {
            _uiState.update { it.copy(bannerMessage = msg) }
            return
        }
        val logged = appendActionLog(
            res.character,
            res.messageEn,
            res.messageAr,
            isMilestone = res.reachedNewRealm || !res.character.isAlive
        )
        viewModelScope.launch {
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

    fun openBodyGate(gateIndex: Int, assistNpcId: String?) {
        val current = _uiState.value.character ?: return
        val lang = _uiState.value.preferences.language
        val ally = assistNpcId?.let { id -> current.relationships.find { it.npcId == id } }
        val rng = SeededRNG(System.nanoTime() xor (current.seed + gateIndex))
        val res = engine.dantianAndSoulEngine.openBodyGate(current, gateIndex, ally, rng)
        val msg = if (lang == AppLanguage.ARABIC) res.messageAr else res.messageEn
        if (res.character === current) {
            _uiState.update { it.copy(bannerMessage = msg) }
            return
        }
        val logged = appendActionLog(
            res.character,
            res.messageEn,
            res.messageAr,
            isMilestone = res.succeeded || !res.character.isAlive
        )
        viewModelScope.launch {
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

    fun claimLegacyAndEndLife() {
        val current = _uiState.value.character ?: return
        if (!current.isAlive) return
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
        viewModelScope.launch {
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

    fun purchaseReincarnationUpgrade(upgradeId: ReincarnationUpgradeId) {
        val lang = _uiState.value.preferences.language
        viewModelScope.launch {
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

    private suspend fun persistState(character: Character, gossip: List<GossipItem>): Character {
        val lang = _uiState.value.preferences.language
        val finalChar = if (!character.isAlive && !character.expansion.legacyClaimed) {
            val breakdown = engine.legacyAndGossipEngine.calculateLegacyBreakdown(character)
            gameRepo.addLegacyPoints(breakdown.totalPoints)
            character.copy(expansion = character.expansion.copy(legacyClaimed = true))
        } else {
            character
        }
        gameRepo.saveCharacter(finalChar, lang)
        gameRepo.saveGossipList(gossip)
        if (!finalChar.isAlive) {
            val epitaph = buildEpitaphForCharacter(finalChar, lang)
            gameRepo.setLastEpitaph("${finalChar.name}: $epitaph")
        }
        refreshSavedCharacters()
        return finalChar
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
