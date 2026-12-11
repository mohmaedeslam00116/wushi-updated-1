package com.example.ui

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.DatabaseModule
import com.example.data.db.SaveMetadataEntity
import com.example.data.model.ActivityInfo
import com.example.data.model.AppLanguage
import com.example.data.model.BreakthroughResult
import com.example.data.model.Character
import com.example.data.model.CombatEncounterInfo
import com.example.data.model.CombatSession
import com.example.data.model.CombatStance
import com.example.data.model.EventChoice
import com.example.data.model.EventResult
import com.example.data.model.GameEvent
import com.example.data.model.Gender
import com.example.data.model.GossipItem
import com.example.data.model.InteractionAction
import com.example.data.model.InventoryItem
import com.example.data.model.LifeLogEntry
import com.example.data.model.NpcRelationship
import com.example.data.model.RegionInfo
import com.example.data.model.SectInfo
import com.example.data.model.TechniqueInfo
import com.example.data.model.Trait
import com.example.data.repository.ContentRepository
import com.example.data.repository.GameRepository
import com.example.data.repository.UserPreferences
import com.example.domain.engine.GameEngine
import com.example.domain.engine.SeededRNG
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
    val activities: List<ActivityInfo> = emptyList(),
    val encounters: List<CombatEncounterInfo> = emptyList(),
    val activeEventQueue: List<GameEvent> = emptyList(),
    val activeEventResult: EventResult? = null,
    val activeBreakthroughResult: BreakthroughResult? = null,
    val activeCombatSession: CombatSession? = null,
    val showNewLifeDialog: Boolean = false,
    val bannerMessage: String? = null
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val db = DatabaseModule.provideDatabase(application)
    private val contentRepo = ContentRepository(application, db.eventDao())
    private val gameRepo = GameRepository(application, db.characterDao(), db.saveDao(), db.gossipDao(), db)
    val engine = GameEngine()

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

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
                            val loaded = gameRepo.getCharacterOnce(activeId)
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
        birthOmenSummary: Triple<String, String, String>? = null
    ) {
        viewModelScope.launch {
            val baseChar = engine.createNewCharacter(name, gender, region, traits, customSeed)
            val newChar = if (startingWealthBonus != 0L || birthOmenSummary != null) {
                val updatedStats = baseChar.stats.copy(
                    wealth = (baseChar.stats.wealth + startingWealthBonus).coerceAtLeast(10L)
                ).clamped()
                val omenLog = birthOmenSummary?.let { (en, ar, zh) ->
                    listOf(LifeLogEntry(age = 0, textEn = en, textAr = ar, textZh = zh, isMilestone = true))
                } ?: emptyList()
                baseChar.copy(
                    stats = updatedStats,
                    lifeLog = omenLog + baseChar.lifeLog
                )
            } else baseChar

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
                    showNewLifeDialog = false
                )
            }
        }
    }

    fun loadSaveSlot(characterId: String) {
        viewModelScope.launch {
            val loaded = runCatching { gameRepo.getCharacterOnce(characterId) }.getOrNull()
            if (loaded == null) {
                _uiState.update {
                    it.copy(actionError = "Selected chronicle could not be opened or is missing.")
                }
                return@launch
            }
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
        if (!current.isAlive || state.activeEventQueue.isNotEmpty() || state.activeCombatSession != null) return

        viewModelScope.launch {
            val outcome = engine.advanceYear(
                character = current,
                allEvents = contentRepo.getEvents(),
                allSects = contentRepo.getSects(),
                currentGossip = state.gossipList,
                allEncounters = contentRepo.getEncounters()
            )
            persistState(outcome.character, outcome.updatedGossip)
            val terrain = engine.combatEngine.terrainForRegion(outcome.character.location.region)
            val combatSession = outcome.spontaneousEncounter?.let {
                engine.combatEngine.createSession(it, isTournament = false, terrain = terrain)
            }
            _uiState.update {
                it.copy(
                    character = outcome.character,
                    gossipList = outcome.updatedGossip,
                    activeEventQueue = outcome.queuedEvents,
                    activeCombatSession = combatSession
                )
            }
        }
    }

    fun resolveEventChoice(event: GameEvent, choice: EventChoice) {
        val current = _uiState.value.character ?: return
        val rng = SeededRNG(SeededRNG.getAgeSeed(current.seed, current.currentAge) + event.id.hashCode())
        val (updated, result) = engine.eventEngine.resolveChoice(event, choice, current, rng)

        viewModelScope.launch {
            val followUpEvent = result.followUpEventId?.let { fid ->
                contentRepo.getEvents().find { it.id == fid }
            }
            val remaining = _uiState.value.activeEventQueue.drop(1).toMutableList()
            if (followUpEvent != null) remaining.add(0, followUpEvent)

            val terrain = engine.combatEngine.terrainForRegion(updated.location.region)
            val combat = result.triggeredCombatId?.let { eid ->
                contentRepo.getEncounterById(eid)?.let { engine.combatEngine.createSession(it, terrain = terrain) }
            }

            persistState(updated, _uiState.value.gossipList)
            _uiState.update {
                it.copy(
                    character = updated,
                    activeEventQueue = remaining,
                    activeEventResult = result,
                    activeCombatSession = combat ?: it.activeCombatSession
                )
            }
        }
    }

    fun dismissEventResult() {
        _uiState.update { it.copy(activeEventResult = null) }
    }

    fun attemptBreakthrough() {
        val current = _uiState.value.character ?: return
        if (!engine.cultivationEngine.canAttemptBreakthrough(current)) return
        val rng = SeededRNG(SeededRNG.getAgeSeed(current.seed, current.currentAge) + current.cultivation.rank * 77L)
        val (updated, result) = engine.cultivationEngine.attemptBreakthrough(current, rng)
        viewModelScope.launch {
            val evaluated = engine.legacyAndGossipEngine.evaluateAchievements(updated)
            persistState(evaluated, _uiState.value.gossipList)
            _uiState.update {
                it.copy(
                    character = evaluated,
                    activeBreakthroughResult = result
                )
            }
        }
    }

    fun dismissBreakthroughResult() {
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
        val msg = when (lang) {
            AppLanguage.ARABIC -> outcome.messageAr
            AppLanguage.ENGLISH -> outcome.messageEn
            AppLanguage.CHINESE -> outcome.messageZh
        }

        viewModelScope.launch {
            val newGossip = if (outcome.generatedGossip != null) {
                listOf(outcome.generatedGossip) + _uiState.value.gossipList
            } else _uiState.value.gossipList

            persistState(outcome.character, newGossip)

            val terrain = engine.combatEngine.terrainForRegion(outcome.character.location.region)
            val combatSession = when {
                outcome.triggersTournament -> contentRepo.getEncounters().firstOrNull()?.let {
                    engine.combatEngine.createTournamentSession(outcome.character.name, it, terrain, lang)
                }
                outcome.triggersCombat -> contentRepo.getEncounters().firstOrNull()?.let {
                    engine.combatEngine.createSession(it, isTournament = false, terrain = terrain)
                }
                else -> null
            }

            _uiState.update {
                it.copy(
                    character = outcome.character,
                    gossipList = newGossip,
                    activeCombatSession = combatSession ?: it.activeCombatSession,
                    bannerMessage = msg
                )
            }
        }
    }

    fun travelToRegion(region: RegionInfo, cityIndex: Int = 0) {
        val current = _uiState.value.character ?: return
        if (current.prisonYearsLeft > 0) {
            setLocalizedBanner("Cannot travel while imprisoned.", "لا يمكنك السفر أثناء قضاء العقوبة في السجن.", "身陷天牢，无法出行。")
            return
        }
        val (updated, ok) = engine.travelToRegion(current, region, cityIndex)
        if (!ok) {
            setLocalizedBanner("Insufficient silver for travel.", "الفضة لا تكفي للسفر إلى هذا الإقليم.", "银两不足，无法启程。")
            return
        }
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated) }
            setLocalizedBanner(
                "Arrived at ${region.nameEn}!",
                "وصلت إلى ${region.nameAr}!",
                "已抵达${region.nameZh}！"
            )
        }
    }

    fun joinSect(sect: SectInfo) {
        val current = _uiState.value.character ?: return
        val (updated, ok) = engine.joinSect(current, sect, contentRepo.getTechniques())
        if (!ok) {
            setLocalizedBanner(
                "Sect requirements not met.",
                "لم تستوفِ شروط الانضمام لهذه الطائفة بعد.",
                "尚未满足该门派入门条件。"
            )
            return
        }
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated) }
            setLocalizedBanner(
                "Joined ${sect.nameEn}!",
                "انضممت إلى ${sect.nameAr}!",
                "已拜入${sect.nameZh}！"
            )
        }
    }

    fun learnTechnique(tech: TechniqueInfo) {
        val current = _uiState.value.character ?: return
        val (updated, ok) = engine.learnTechnique(current, tech)
        if (!ok) {
            setLocalizedBanner(
                "Requires ${tech.minQi} Qi, ${tech.minSmarts} Smarts, and 100 silver.",
                "يتطلب ${tech.minQi} تشي، ${tech.minSmarts} ذكاء، و١٠٠ فضة.",
                "需要真气 ${tech.minQi}、智慧 ${tech.minSmarts} 及 100 银两。"
            )
            return
        }
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated) }
        }
    }

    fun interactWithNpc(npcId: String, action: InteractionAction) {
        val current = _uiState.value.character ?: return
        val updated = engine.relationshipEngine.applyInteraction(current, npcId, action)
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated) }
            when (action) {
                is InteractionAction.Divorce -> setLocalizedBanner("Marriage dissolved.", "تم الانفصال وإنهاء الزواج.", "已解除婚约。")
                is InteractionAction.ExplainGossip -> setLocalizedBanner("Clarified rumors directly.", "تم توضيح الشائعات مباشرة.", "已当面澄清传闻。")
                else -> Unit
            }
        }
    }

    fun proposeMarriage(npcId: String) {
        val current = _uiState.value.character ?: return
        val rng = SeededRNG(SeededRNG.getAgeSeed(current.seed, current.currentAge) + npcId.hashCode())
        val (updated, ok) = engine.relationshipEngine.proposeMarriage(current, npcId, rng)
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated) }
            if (ok) {
                setLocalizedBanner("Marriage ceremony celebrated!", "تم عقد القران بنجاح!", "喜结良缘！")
            } else {
                setLocalizedBanner("Proposal requirements not met or declined.", "لم تتحقق شروط الزواج أو رُفض الطلب.", "求婚条件未足或遭婉拒。")
            }
        }
    }

    fun tryHaveChild() {
        val current = _uiState.value.character ?: return
        val rng = SeededRNG(SeededRNG.getAgeSeed(current.seed, current.currentAge) + 404L)
        val (updated, child) = engine.relationshipEngine.tryHaveChild(current, rng)
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated) }
            if (child != null) {
                setLocalizedBanner("Welcomed ${child.name}!", "رُزقت بـ ${child.name}!", "喜得贵子 ${child.name}！")
            }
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

    private fun combatRng(current: Character, session: CombatSession, salt: Long): SeededRNG =
        SeededRNG(SeededRNG.getAgeSeed(current.seed, current.currentAge) + session.logs.size * 31L + session.enemyHealth * 7L + salt)

    fun executeCombatStrike(stance: CombatStance, technique: TechniqueInfo?) {
        val current = _uiState.value.character ?: return
        val session = _uiState.value.activeCombatSession ?: return
        val rng = combatRng(current, session, 11L)
        val (struckChar, updatedSession, _) = engine.combatEngine.resolvePlayerStrike(
            character = current,
            session = session,
            stance = stance,
            technique = technique,
            lang = _uiState.value.preferences.language,
            rng = rng
        )
        val updatedChar = if (updatedSession.isTournament && updatedSession.playerWon == true && session.playerWon != true) {
            val inv = struckChar.inventory.toMutableList()
            val idx = inv.indexOfFirst { it.id == "pill_qi" }
            if (idx >= 0) inv[idx] = inv[idx].copy(quantity = inv[idx].quantity + 1)
            else inv.add(InventoryItem("pill_qi", "Qi Condensation Pill", "حبة تكثيف التشي", "聚气丹", "pill", 1, 120))
            struckChar.copy(inventory = inv)
        } else struckChar

        viewModelScope.launch {
            persistState(updatedChar, _uiState.value.gossipList)
            _uiState.update {
                it.copy(character = updatedChar, activeCombatSession = updatedSession)
            }
        }
    }

    fun combatFlee() {
        val current = _uiState.value.character ?: return
        val session = _uiState.value.activeCombatSession ?: return
        val lang = _uiState.value.preferences.language
        val rng = combatRng(current, session, 23L)
        val (updated, fled) = engine.combatEngine.attemptFlee(current, session, rng)
        val failLog = when (lang) {
            AppLanguage.ARABIC -> "فشلت محاولة الانسحاب وتلقيت ١٢ ضرراً!"
            AppLanguage.ENGLISH -> "Failed to escape and took 12 damage!"
            AppLanguage.CHINESE -> "突围失败，受到 12 点伤害！"
        }
        val defeated = !updated.isAlive
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update {
                it.copy(
                    character = updated,
                    activeCombatSession = if (fled) null else session.copy(
                        isFinished = defeated,
                        playerWon = if (defeated) false else null,
                        logs = (listOf(failLog) + session.logs).take(20)
                    )
                )
            }
        }
    }

    fun combatNegotiate() {
        val current = _uiState.value.character ?: return
        val session = _uiState.value.activeCombatSession ?: return
        val lang = _uiState.value.preferences.language
        val rng = combatRng(current, session, 37L)
        val ok = engine.combatEngine.attemptNegotiate(current, rng)
        if (ok) {
            _uiState.update { it.copy(activeCombatSession = null) }
            setLocalizedBanner("Peaceful truce negotiated.", "نجح التفاوض في إنهاء النزاع.", "周旋成功，化干戈为玉帛。")
        } else {
            val (afterCounter, updatedSession, _) = engine.combatEngine.resolveFailedNegotiation(current, session, lang, rng)
            viewModelScope.launch {
                persistState(afterCounter, _uiState.value.gossipList)
                _uiState.update {
                    it.copy(character = afterCounter, activeCombatSession = updatedSession)
                }
            }
        }
    }

    fun combatBribe() {
        val current = _uiState.value.character ?: return
        val session = _uiState.value.activeCombatSession ?: return
        if (current.stats.wealth < session.bribeCost) return
        val updated = current.copy(
            stats = current.stats.copy(wealth = current.stats.wealth - session.bribeCost).clamped()
        )
        viewModelScope.launch {
            persistState(updated, _uiState.value.gossipList)
            _uiState.update { it.copy(character = updated, activeCombatSession = null) }
        }
    }

    fun closeCombatDialog() {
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
            val imported = gameRepo.importCharacterBundleJson(json, lang)
            if (imported != null) {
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
                setLocalizedBanner("Chronicle imported!", "تم استيراد المخطوطة بنجاح!", "存档导入成功！")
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
            setLocalizedBanner("All chronicles cleared.", "تم مسح جميع السجلات.", "已重置全部江湖记录。")
        }
    }

    fun saveNow() {
        val current = _uiState.value.character ?: return
        viewModelScope.launch {
            persistState(current, _uiState.value.gossipList)
            setLocalizedBanner("Chronicle saved!", "تم حفظ المخطوطة!", "存档成功！")
        }
    }

    fun clearBanner() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    private fun setLocalizedBanner(en: String, ar: String, zh: String) {
        val msg = when (_uiState.value.preferences.language) {
            AppLanguage.ARABIC -> ar
            AppLanguage.ENGLISH -> en
            AppLanguage.CHINESE -> zh
        }
        _uiState.update { it.copy(bannerMessage = msg) }
    }

    private suspend fun persistState(character: Character, gossip: List<GossipItem>) {
        val lang = _uiState.value.preferences.language
        gameRepo.saveCharacterAndGossip(character, gossip, lang)
        if (!character.isAlive) {
            val epitaph = buildEpitaphForCharacter(character, lang)
            gameRepo.setLastEpitaph("${character.name}: $epitaph")
        }
        refreshSavedCharacters()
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
