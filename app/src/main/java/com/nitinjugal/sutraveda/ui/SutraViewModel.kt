package com.nitinjugal.sutraveda.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import com.nitinjugal.sutraveda.data.CachedCalculationEntity
import com.nitinjugal.sutraveda.data.ChatMessageEntity
import com.nitinjugal.sutraveda.data.KnowledgeChunkEntity
import com.nitinjugal.sutraveda.data.SutraDatabase
import com.nitinjugal.sutraveda.data.SutraRepository
import com.nitinjugal.sutraveda.data.VoicePrefsStore
import com.nitinjugal.sutraveda.data.VoiceSettings
import com.nitinjugal.sutraveda.engine.BridgeHealthReport
import com.nitinjugal.sutraveda.engine.CircleRelationshipEngine
import com.nitinjugal.sutraveda.engine.GeocodingClient
import com.nitinjugal.sutraveda.engine.LocalAnalysisServer
import com.nitinjugal.sutraveda.engine.LocalApiProbeResult
import com.nitinjugal.sutraveda.engine.LocalLanBridgeClient
import com.nitinjugal.sutraveda.engine.LocalRagEngine
import com.nitinjugal.sutraveda.engine.LocalServerDataProvider
import com.nitinjugal.sutraveda.engine.LocalServerState
import com.nitinjugal.sutraveda.engine.McpToolRegistry
import com.nitinjugal.sutraveda.engine.MultiDomainOrchestrator
import com.nitinjugal.sutraveda.engine.NumerologyEngine
import com.nitinjugal.sutraveda.engine.PalmAndFaceVisionEngine
import com.nitinjugal.sutraveda.engine.VedicAstrologyEngine
import com.nitinjugal.sutraveda.model.AnalysisFocus
import com.nitinjugal.sutraveda.model.BirthProfile
import com.nitinjugal.sutraveda.model.CircleMemberSnapshot
import com.nitinjugal.sutraveda.model.CircleOverviewReport
import com.nitinjugal.sutraveda.model.CityOption
import com.nitinjugal.sutraveda.model.LocalBridgeConfig
import com.nitinjugal.sutraveda.model.McpToolCallRecord
import com.nitinjugal.sutraveda.model.OfflineCityGazetteer
import com.nitinjugal.sutraveda.model.PairRelationshipReport
import com.nitinjugal.sutraveda.model.PipelineRunSummary
import com.nitinjugal.sutraveda.model.RagCitation
import com.nitinjugal.sutraveda.model.RelationshipType
import com.nitinjugal.sutraveda.voice.OfflineVoiceManager
import com.nitinjugal.sutraveda.voice.VoiceRuntimeStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class SutraViewModel(application: Application) : AndroidViewModel(application) {

    private val database: SutraDatabase = Room.databaseBuilder(
        application,
        SutraDatabase::class.java,
        "sutraveda_offline.db"
    )
        .addMigrations(SutraDatabase.MIGRATION_2_3, SutraDatabase.MIGRATION_3_4)
        .fallbackToDestructiveMigrationOnDowngrade(true)
        .build()

    private val repository = SutraRepository(database)
    private val prefsStore = VoicePrefsStore(application)

    private var pendingVoiceDomainFilter: String? = null

    private val voiceManager = OfflineVoiceManager(application) { transcript ->
        val domain = pendingVoiceDomainFilter
        pendingVoiceDomainFilter = null
        submitQuery(transcript, modeLabel = "Voice STT", domainFilter = domain)
    }

    val voiceSettings: StateFlow<VoiceSettings> = prefsStore.settings.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), VoiceSettings()
    )

    val voiceStatus: StateFlow<VoiceRuntimeStatus> = voiceManager.status

    val primaryProfile: StateFlow<BirthProfile?> = repository.primaryProfile.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), null
    )

    val allProfiles: StateFlow<List<BirthProfile>> = repository.allProfiles.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val cachedCalculations: StateFlow<List<CachedCalculationEntity>> = repository.allCachedCalculations.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val knowledgeChunks: StateFlow<List<KnowledgeChunkEntity>> = repository.knowledgeChunks.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val chatMessages: StateFlow<List<ChatMessageEntity>> = repository.chatMessages.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    private val _circleSnapshots = MutableStateFlow<List<CircleMemberSnapshot>>(emptyList())
    val circleSnapshots: StateFlow<List<CircleMemberSnapshot>> = _circleSnapshots.asStateFlow()

    private val _circleOverview = MutableStateFlow<CircleOverviewReport?>(null)
    val circleOverview: StateFlow<CircleOverviewReport?> = _circleOverview.asStateFlow()

    private val _focusedMemberId = MutableStateFlow<Long?>(null)
    val focusedMemberId: StateFlow<Long?> = _focusedMemberId.asStateFlow()

    private val _activeRelationshipReport = MutableStateFlow<PairRelationshipReport?>(null)
    val activeRelationshipReport: StateFlow<PairRelationshipReport?> = _activeRelationshipReport.asStateFlow()

    private val _pipelineSummary = MutableStateFlow<PipelineRunSummary?>(null)
    val pipelineSummary: StateFlow<PipelineRunSummary?> = _pipelineSummary.asStateFlow()

    private val _isPipelineRunning = MutableStateFlow(false)
    val isPipelineRunning: StateFlow<Boolean> = _isPipelineRunning.asStateFlow()

    private data class ProfileBiometrics(
        val palmUri: Uri? = null,
        val palmEdge: Bitmap? = null,
        val palmCaptured: Bitmap? = null,
        val palmBitmap: Bitmap? = null,
        val faceUri: Uri? = null,
        val faceCaptured: Bitmap? = null,
        val faceBitmap: Bitmap? = null,
        val palmWidthRatio: Float? = null,
        val palmFingerRatio: Float? = null,
        val faceUpperRatio: Float? = null,
        val faceMiddleRatio: Float? = null,
        val faceLowerRatio: Float? = null
    )

    // Strictly isolated per profile ID so Palm/Face photos & sliders NEVER leak across profiles
    private val biometricsByProfile = mutableMapOf<Long, ProfileBiometrics>()

    private fun saveCurrentBiometricsInto(profileId: Long) {
        biometricsByProfile[profileId] = ProfileBiometrics(
            palmUri = _palmUri.value,
            palmEdge = _palmEdgeBitmap.value,
            palmCaptured = _palmCapturedBitmap.value,
            palmBitmap = cachedPalmBitmap,
            faceUri = _faceUri.value,
            faceCaptured = _faceCapturedBitmap.value,
            faceBitmap = cachedFaceBitmap,
            palmWidthRatio = _palmWidthRatio.value,
            palmFingerRatio = _palmFingerRatio.value,
            faceUpperRatio = _faceUpperRatio.value,
            faceMiddleRatio = _faceMiddleRatio.value,
            faceLowerRatio = _faceLowerRatio.value
        )
    }

    private fun restoreBiometricsFor(profile: BirthProfile) {
        val base = MultiDomainOrchestrator.baselineBiometricsFor(profile)
        val saved = biometricsByProfile[profile.id]
        _palmUri.value = saved?.palmUri
        _palmEdgeBitmap.value = saved?.palmEdge
        _palmCapturedBitmap.value = saved?.palmCaptured
        cachedPalmBitmap = saved?.palmBitmap
        _faceUri.value = saved?.faceUri
        _faceCapturedBitmap.value = saved?.faceCaptured
        cachedFaceBitmap = saved?.faceBitmap
        _palmWidthRatio.value = saved?.palmWidthRatio ?: base.palmWidthRatio
        _palmFingerRatio.value = saved?.palmFingerRatio ?: base.palmFingerRatio
        _faceUpperRatio.value = saved?.faceUpperRatio ?: base.faceUpperRatio
        _faceMiddleRatio.value = saved?.faceMiddleRatio ?: base.faceMiddleRatio
        _faceLowerRatio.value = saved?.faceLowerRatio ?: base.faceLowerRatio
    }

    private val _palmUri = MutableStateFlow<Uri?>(null)
    val palmUri: StateFlow<Uri?> = _palmUri.asStateFlow()

    private val _palmEdgeBitmap = MutableStateFlow<Bitmap?>(null)
    val palmEdgeBitmap: StateFlow<Bitmap?> = _palmEdgeBitmap.asStateFlow()

    private val _palmCapturedBitmap = MutableStateFlow<Bitmap?>(null)
    val palmCapturedBitmap: StateFlow<Bitmap?> = _palmCapturedBitmap.asStateFlow()

    private var cachedPalmBitmap: Bitmap? = null
    private var cachedFaceBitmap: Bitmap? = null

    private val _faceUri = MutableStateFlow<Uri?>(null)
    val faceUri: StateFlow<Uri?> = _faceUri.asStateFlow()

    private val _faceCapturedBitmap = MutableStateFlow<Bitmap?>(null)
    val faceCapturedBitmap: StateFlow<Bitmap?> = _faceCapturedBitmap.asStateFlow()

    private val _palmWidthRatio = MutableStateFlow(0.80f)
    val palmWidthRatio: StateFlow<Float> = _palmWidthRatio.asStateFlow()

    private val _palmFingerRatio = MutableStateFlow(0.78f)
    val palmFingerRatio: StateFlow<Float> = _palmFingerRatio.asStateFlow()

    private val _faceUpperRatio = MutableStateFlow(0.33f)
    val faceUpperRatio: StateFlow<Float> = _faceUpperRatio.asStateFlow()

    private val _faceMiddleRatio = MutableStateFlow(0.34f)
    val faceMiddleRatio: StateFlow<Float> = _faceMiddleRatio.asStateFlow()

    private val _faceLowerRatio = MutableStateFlow(0.33f)
    val faceLowerRatio: StateFlow<Float> = _faceLowerRatio.asStateFlow()

    private val _ragResults = MutableStateFlow<List<RagCitation>>(emptyList())
    val ragResults: StateFlow<List<RagCitation>> = _ragResults.asStateFlow()

    private val _bridgeConfig = MutableStateFlow(LocalBridgeConfig())
    val bridgeConfig: StateFlow<LocalBridgeConfig> = _bridgeConfig.asStateFlow()

    private val _bridgeHealth = MutableStateFlow<BridgeHealthReport?>(null)
    val bridgeHealth: StateFlow<BridgeHealthReport?> = _bridgeHealth.asStateFlow()

    private val _lastMcpCall = MutableStateFlow<McpToolCallRecord?>(null)
    val lastMcpCall: StateFlow<McpToolCallRecord?> = _lastMcpCall.asStateFlow()

    private val _citySearchResults = MutableStateFlow<List<CityOption>>(OfflineCityGazetteer.cities)
    val citySearchResults: StateFlow<List<CityOption>> = _citySearchResults.asStateFlow()

    private val _isSearchingCities = MutableStateFlow(false)
    val isSearchingCities: StateFlow<Boolean> = _isSearchingCities.asStateFlow()

    private var citySearchJob: Job? = null

    private val _feedbackBanner = MutableStateFlow<String?>(null)
    val feedbackBanner: StateFlow<String?> = _feedbackBanner.asStateFlow()

    private val _freshShloka = MutableStateFlow<com.nitinjugal.sutraveda.engine.ItihasaShlokaEngine.ShlokaEntry?>(null)
    val freshShloka: StateFlow<com.nitinjugal.sutraveda.engine.ItihasaShlokaEngine.ShlokaEntry?> = _freshShloka.asStateFlow()

    private val _isFetchingShloka = MutableStateFlow(false)
    val isFetchingShloka: StateFlow<Boolean> = _isFetchingShloka.asStateFlow()

    private var freshShlokaCounter = 0

    fun fetchFreshShloka() {
        viewModelScope.launch {
            _isFetchingShloka.value = true
            try {
                val preferHindi = voiceSettings.value.showHindiShlokaMeaning
                val entry = com.nitinjugal.sutraveda.engine.ItihasaShlokaEngine.fetchFreshGitaVerseOrFallback(freshShlokaCounter++, preferHindi)
                _freshShloka.value = entry
                _feedbackBanner.value = if (entry.id.startsWith("live_")) {
                    "Fresh verse received: ${entry.sourceTitle}"
                } else {
                    "Sacred verse from offline Itihāsa library: ${entry.sourceTitle}"
                }
            } finally {
                _isFetchingShloka.value = false
            }
        }
    }

    private val localServer = LocalAnalysisServer(object : LocalServerDataProvider {
        override fun getProfile(): BirthProfile? = primaryProfile.value
        override fun getSummary(): PipelineRunSummary? = _pipelineSummary.value
        override fun getKnowledgeChunkCount(): Int = knowledgeChunks.value.size
        override fun getChatMessageCount(): Int = chatMessages.value.size
        override fun getAllProfiles(): List<BirthProfile> = allProfiles.value
        override fun getCircleOverview(): CircleOverviewReport? = _circleOverview.value
        override fun getVoiceStatusText(): String = buildString {
            append(if (voiceStatus.value.sttAvailable) "STT ready" else "STT fallback")
            append(" • ${voiceStatus.value.offlineVoiceCount} offline TTS voices")
        }

        override suspend fun runFullAnalysis(
            overrideProfile: BirthProfile?,
            palmWidthRatio: Float?,
            palmFingerRatio: Float?,
            faceUpperRatio: Float?,
            faceMiddleRatio: Float?,
            faceLowerRatio: Float?
        ): PipelineRunSummary? {
            val target = overrideProfile ?: primaryProfile.value ?: defaultSampleProfile()
            if (overrideProfile != null) {
                repository.saveProfile(target)
            }
            val pw = palmWidthRatio?.coerceIn(0.62f, 0.98f) ?: _palmWidthRatio.value
            val pf = palmFingerRatio?.coerceIn(0.62f, 0.96f) ?: _palmFingerRatio.value
            val fu = faceUpperRatio?.coerceIn(0.2f, 0.5f) ?: _faceUpperRatio.value
            val fm = faceMiddleRatio?.coerceIn(0.2f, 0.5f) ?: _faceMiddleRatio.value
            val fl = faceLowerRatio?.coerceIn(0.2f, 0.5f) ?: _faceLowerRatio.value
            _palmWidthRatio.value = pw
            _palmFingerRatio.value = pf
            _faceUpperRatio.value = fu
            _faceMiddleRatio.value = fm
            _faceLowerRatio.value = fl
            val result = MultiDomainOrchestrator.runAllParallel(
                profile = target,
                palmBitmap = cachedPalmBitmap,
                palmUri = _palmUri.value?.toString(),
                palmWidthRatio = pw,
                palmFingerRatio = pf,
                faceBitmap = cachedFaceBitmap,
                faceUri = _faceUri.value?.toString(),
                faceUpperRatio = fu,
                faceMiddleRatio = fm,
                faceLowerRatio = fl
            )
            _pipelineSummary.value = result
            return result
        }

        override suspend fun searchRag(query: String, domain: String?): List<RagCitation> {
            val chunks = repository.getAllChunksSnapshot()
            return withContext(Dispatchers.Default) {
                LocalRagEngine.search(query, chunks, domain, topKPerDomain = 4)
            }
        }

        override suspend fun answerChat(question: String): JSONObject {
            val chunks = repository.getAllChunksSnapshot()
            val (ans, spoken) = withContext(Dispatchers.Default) {
                LocalRagEngine.answerCrossDomain(
                    question = question,
                    summary = _pipelineSummary.value,
                    chunks = chunks,
                    profile = primaryProfile.value,
                    circleMembers = _circleSnapshots.value,
                    focusedMemberId = _focusedMemberId.value
                )
            }
            val mcp = McpToolRegistry.invokeLocal(ans.toolName, _pipelineSummary.value, profile = primaryProfile.value)
            _lastMcpCall.value = mcp
            val bundle = _pipelineSummary.value?.let { sum ->
                com.nitinjugal.sutraveda.engine.BirthTimeSensitivityEngine.buildGroundedLlmBundle(
                    profile = primaryProfile.value,
                    report = sum.jyotish,
                    citations = ans.citations,
                    question = question,
                    mcpToolName = ans.toolName,
                    mcpResponseJson = mcp.responseJson
                )
            }
            return JSONObject().apply {
                put("question", question)
                put("tool", ans.toolName)
                put("answer", ans.text)
                put("spoken_text", spoken)
                put("citations", JSONArray(serializeCitations(ans.citations)))
                if (bundle != null) put("grounded_llm_bundle", bundle)
            }
        }
    })

    val serverState: StateFlow<LocalServerState> = localServer.state

    private val _lastApiProbe = MutableStateFlow<LocalApiProbeResult?>(null)
    val lastApiProbe: StateFlow<LocalApiProbeResult?> = _lastApiProbe.asStateFlow()

    private val _isProbingApi = MutableStateFlow(false)
    val isProbingApi: StateFlow<Boolean> = _isProbingApi.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            // Auto-seed default birth profile on fresh install so all 4 engines, D-charts, Dashas & RAG are live immediately
            if (repository.primaryProfile.first() == null) {
                val defaultProfile = defaultSampleProfile()
                repository.saveProfile(defaultProfile)
                runAllEngines(defaultProfile)
            }
            // Keep TTS rate/pitch & selected offline Oracle language synced with persisted settings
            var lastLangId = ""
            prefsStore.settings.collect { s ->
                voiceManager.applyTtsSettings(s.speechRate, s.speechPitch)
                voiceManager.applySanskritVoiceMode(s.sanskritVoiceMode)
                if (s.oracleLanguageId != lastLangId) {
                    lastLangId = s.oracleLanguageId
                    val lang = com.nitinjugal.sutraveda.engine.OracleLanguage.fromId(s.oracleLanguageId)
                    voiceManager.applyLanguage(lang.bcp47Tag, lang.englishName)
                }
            }
        }
        viewModelScope.launch {
            repository.primaryProfile.collect { profile ->
                if (profile != null && _pipelineSummary.value == null) {
                    runAllEngines(profile)
                }
            }
        }
        viewModelScope.launch {
            repository.allProfiles.collect { profiles ->
                rebuildCircleSnapshots(profiles)
            }
        }
        // Start embedded in-app HTTP + MCP analysis server on loopback 127.0.0.1:8765
        viewModelScope.launch(Dispatchers.IO) {
            localServer.start(LocalAnalysisServer.DEFAULT_PORT, bindLan = false)
        }
    }

    private fun defaultSampleProfile(): BirthProfile = BirthProfile(
        id = 1L,
        fullName = "Arjun Sharma",
        year = 1994,
        month = 8,
        day = 15,
        hour = 6,
        minute = 45,
        timezoneOffsetHours = 5.5,
        latitude = 28.6139,
        longitude = 77.2090,
        cityName = "New Delhi"
    )

    fun loadSampleBirthProfile() {
        saveAndRunProfile(defaultSampleProfile())
        _feedbackBanner.value = "Loaded sample chart (Arjun Sharma • New Delhi). Edit anytime in Profile."
    }

    fun searchCities(query: String) {
        citySearchJob?.cancel()
        val trimmed = query.trim()
        // Immediately show instant offline gazetteer results while live search runs
        _citySearchResults.value = OfflineCityGazetteer.searchOffline(trimmed)
        if (trimmed.length < 2) {
            _isSearchingCities.value = false
            return
        }
        citySearchJob = viewModelScope.launch {
            delay(280)
            _isSearchingCities.value = true
            try {
                _citySearchResults.value = GeocodingClient.searchCities(getApplication(), trimmed)
            } finally {
                _isSearchingCities.value = false
            }
        }
    }

    fun saveAndRunProfile(profile: BirthProfile) {
        viewModelScope.launch {
            val savedId = repository.saveProfile(profile)
            val saved = profile.copy(id = savedId, isPrimary = true)
            runAllEngines(saved)
            // Refresh any open relationship analysis and active RAG results immediately
            _activeRelationshipReport.value?.let { openPair ->
                if (openPair.memberProfile.id != savedId) {
                    analyzeRelationship(openPair.memberProfile.id, openPair.focus)
                } else {
                    _activeRelationshipReport.value = null
                }
            }
            if (_ragResults.value.isNotEmpty()) {
                runLibrarySearch(
                    query = "${saved.fullName} ${saved.cityName} lagna dasha",
                    domainFilter = null
                )
            }
            _feedbackBanner.value = "Updated ${saved.fullName} (${saved.formattedDate()}) — all charts, mindmaps & remedies recalculated."
        }
    }

    fun saveMemberProfile(profile: BirthProfile) {
        viewModelScope.launch {
            val isNew = profile.id <= 0L
            val savedId = repository.saveMemberProfile(profile)
            val saved = profile.copy(id = savedId)
            // Compute & cache in Room immediately so charts & Oracle use cached values offline
            withContext(Dispatchers.Default) {
                val summary = MultiDomainOrchestrator.runAllParallel(saved)
                repository.cacheCalculation(saved, summary)
            }
            rebuildCircleSnapshots(repository.getAllProfilesSnapshot())
            _feedbackBanner.value = if (isNew) {
                "Added ${saved.fullName} (${saved.relationship}) to your Patrika Vault."
            } else {
                "Updated ${saved.fullName} (${saved.relationship})."
            }
        }
    }

    fun switchActiveProfile(profileId: Long) {
        viewModelScope.launch {
            primaryProfile.value?.let { prev -> saveCurrentBiometricsInto(prev.id) }
            repository.switchPrimaryProfile(profileId)
            val next = repository.getProfileById(profileId) ?: return@launch
            if (_focusedMemberId.value == profileId) {
                _focusedMemberId.value = null
            }
            // Swap in the target profile's own isolated Palm/Face photos & ratios (zero cross-leak!)
            restoreBiometricsFor(next)
            runAllEngines(next)
            _feedbackBanner.value = "Active profile switched to ${next.fullName} (unique Jyotish, Anka, Palm & Face)."
        }
    }

    fun deleteMemberProfile(profileId: Long) {
        viewModelScope.launch {
            val removed = repository.deleteMemberProfile(profileId)
            if (removed) {
                biometricsByProfile.remove(profileId)
                if (_focusedMemberId.value == profileId) _focusedMemberId.value = null
                if (_activeRelationshipReport.value?.memberProfile?.id == profileId) {
                    _activeRelationshipReport.value = null
                }
                rebuildCircleSnapshots(repository.getAllProfilesSnapshot())
                _feedbackBanner.value = "Member removed from your Patrika Vault."
            } else {
                _feedbackBanner.value = "Keep at least one birth chart in your Vault."
            }
        }
    }

    fun analyzeRelationship(memberId: Long, focus: AnalysisFocus? = null) {
        viewModelScope.launch {
            val primary = primaryProfile.value ?: repository.getPrimaryProfileOnce() ?: return@launch
            val pSummary = _pipelineSummary.value ?: MultiDomainOrchestrator.runAllParallel(primary)
            val member = repository.getProfileById(memberId) ?: return@launch
            val resolvedFocus = focus ?: RelationshipType.fromLabel(member.relationship).recommendedFocus
            val report = withContext(Dispatchers.Default) {
                val existingSnap = _circleSnapshots.value.firstOrNull { it.profile.id == memberId }
                val mJyotish = existingSnap?.jyotish ?: VedicAstrologyEngine.analyze(member)
                val mNum = existingSnap?.numerology ?: NumerologyEngine.analyze(member)
                CircleRelationshipEngine.analyzePair(
                    primary = primary,
                    primaryJyotish = pSummary.jyotish,
                    primaryNum = pSummary.numerology,
                    member = member,
                    memberJyotish = mJyotish,
                    memberNum = mNum,
                    focus = resolvedFocus
                )
            }
            repository.saveRelationshipAnalysis(report)
            _activeRelationshipReport.value = report
        }
    }

    fun clearActiveRelationshipReport() {
        _activeRelationshipReport.value = null
    }

    fun setFocusedMemberForOracle(memberId: Long?) {
        _focusedMemberId.value = memberId
    }

    fun rerunPipeline() {
        val profile = primaryProfile.value ?: return
        runAllEngines(profile)
    }

    private fun runAllEngines(profile: BirthProfile) {
        viewModelScope.launch {
            _isPipelineRunning.value = true
            val bio = biometricsByProfile[profile.id]
            val base = MultiDomainOrchestrator.baselineBiometricsFor(profile)
            val useW = bio?.palmWidthRatio ?: base.palmWidthRatio
            val useF = bio?.palmFingerRatio ?: base.palmFingerRatio
            val useU = bio?.faceUpperRatio ?: base.faceUpperRatio
            val useM = bio?.faceMiddleRatio ?: base.faceMiddleRatio
            val useL = bio?.faceLowerRatio ?: base.faceLowerRatio
            _palmWidthRatio.value = useW
            _palmFingerRatio.value = useF
            _faceUpperRatio.value = useU
            _faceMiddleRatio.value = useM
            _faceLowerRatio.value = useL
            val result = MultiDomainOrchestrator.runAllParallel(
                profile = profile,
                palmBitmap = bio?.palmBitmap,
                palmUri = bio?.palmUri?.toString(),
                palmWidthRatio = useW,
                palmFingerRatio = useF,
                faceBitmap = bio?.faceBitmap,
                faceUri = bio?.faceUri?.toString(),
                faceUpperRatio = useU,
                faceMiddleRatio = useM,
                faceLowerRatio = useL
            )
            _pipelineSummary.value = result
            withContext(Dispatchers.IO) {
                repository.cacheCalculation(profile, result)
            }
            rebuildCircleSnapshots(repository.getAllProfilesSnapshot())
            _isPipelineRunning.value = false
        }
    }

    private suspend fun rebuildCircleSnapshots(profiles: List<BirthProfile>) {
        if (profiles.isEmpty()) {
            _circleSnapshots.value = emptyList()
            _circleOverview.value = null
            return
        }
        val primary = profiles.firstOrNull { it.isPrimary } ?: profiles.first()
        val (snaps, overview) = withContext(Dispatchers.Default) {
            val memberProfiles = profiles.filter { it.id != primary.id }
            val memberSnaps = memberProfiles.map { m ->
                val cache = repository.getCachedCalculation(m.id)
                val isFresh = cache != null && cache.profileSignature == m.signatureKey()
                val j = VedicAstrologyEngine.analyze(m)
                val n = NumerologyEngine.analyze(m)
                if (!isFresh) {
                    val full = MultiDomainOrchestrator.runAllParallel(m)
                    repository.cacheCalculation(m, full)
                }
                CircleMemberSnapshot(
                    profile = m,
                    jyotish = j,
                    numerology = n,
                    isFromCache = isFresh
                )
            }
            val pSum = _pipelineSummary.value
            val pJ = pSum?.jyotish ?: VedicAstrologyEngine.analyze(primary)
            val pN = pSum?.numerology ?: NumerologyEngine.analyze(primary)
            val ov = CircleRelationshipEngine.analyzeCircle(primary, pJ, pN, memberSnaps)
            Pair(memberSnaps, ov)
        }
        _circleSnapshots.value = snaps
        _circleOverview.value = overview
    }

    fun updatePalmPhoto(uri: Uri) {
        viewModelScope.launch {
            _palmUri.value = uri
            _palmCapturedBitmap.value = null
            val (bmp, edge) = withContext(Dispatchers.Default) {
                val loaded = PalmAndFaceVisionEngine.loadScaledBitmap(getApplication(), uri)
                val edgeMap = loaded?.let { PalmAndFaceVisionEngine.generateEdgeOverlayBitmap(it) }
                Pair(loaded, edgeMap)
            }
            cachedPalmBitmap = bmp
            _palmEdgeBitmap.value = edge
            primaryProfile.value?.let {
                saveCurrentBiometricsInto(it.id)
                runAllEngines(it)
            }
            _feedbackBanner.value = if (bmp != null) {
                "Palm ridge map saved for ${primaryProfile.value?.fullName ?: "active profile"}."
            } else {
                "Could not decode palm image."
            }
        }
    }

    fun updatePalmCapturedBitmap(bitmap: Bitmap) {
        viewModelScope.launch {
            _palmUri.value = null
            _palmCapturedBitmap.value = bitmap
            cachedPalmBitmap = bitmap
            val edge = withContext(Dispatchers.Default) {
                PalmAndFaceVisionEngine.generateEdgeOverlayBitmap(bitmap)
            }
            _palmEdgeBitmap.value = edge
            primaryProfile.value?.let {
                saveCurrentBiometricsInto(it.id)
                runAllEngines(it)
            }
            _feedbackBanner.value = "Captured palm saved for ${primaryProfile.value?.fullName ?: "active profile"}."
        }
    }

    fun updatePalmRatios(widthRatio: Float, fingerRatio: Float) {
        _palmWidthRatio.value = widthRatio.coerceIn(0.62f, 0.98f)
        _palmFingerRatio.value = fingerRatio.coerceIn(0.62f, 0.96f)
        primaryProfile.value?.let {
            saveCurrentBiometricsInto(it.id)
            runAllEngines(it)
        }
    }

    fun updateFacePhoto(uri: Uri) {
        viewModelScope.launch {
            _faceUri.value = uri
            _faceCapturedBitmap.value = null
            val bmp = withContext(Dispatchers.Default) {
                PalmAndFaceVisionEngine.loadScaledBitmap(getApplication(), uri)
            }
            cachedFaceBitmap = bmp
            primaryProfile.value?.let {
                saveCurrentBiometricsInto(it.id)
                runAllEngines(it)
            }
            _feedbackBanner.value = if (bmp != null) {
                "Face harmony saved for ${primaryProfile.value?.fullName ?: "active profile"}."
            } else {
                "Could not decode face image."
            }
        }
    }

    fun updateFaceCapturedBitmap(bitmap: Bitmap) {
        viewModelScope.launch {
            _faceUri.value = null
            _faceCapturedBitmap.value = bitmap
            cachedFaceBitmap = bitmap
            primaryProfile.value?.let {
                saveCurrentBiometricsInto(it.id)
                runAllEngines(it)
            }
            _feedbackBanner.value = "Captured face mapped to Mukha Samudrika points offline."
        }
    }

    fun updateFaceRatios(upper: Float, middle: Float, lower: Float) {
        _faceUpperRatio.value = upper.coerceIn(0.2f, 0.5f)
        _faceMiddleRatio.value = middle.coerceIn(0.2f, 0.5f)
        _faceLowerRatio.value = lower.coerceIn(0.2f, 0.5f)
        primaryProfile.value?.let {
            saveCurrentBiometricsInto(it.id)
            runAllEngines(it)
        }
    }

    fun submitQuery(
        rawQuery: String,
        modeLabel: String = "Text",
        domainFilter: String? = null
    ) {
        val text = rawQuery.trim()
        if (text.isEmpty()) return

        viewModelScope.launch {
            repository.saveMessage(
                ChatMessageEntity(
                    isUser = true,
                    text = text,
                    spokenText = text,
                    modeLabel = modeLabel
                )
            )

            val chunks = repository.getAllChunksSnapshot()
            val (localAnswer, localSpoken) = withContext(Dispatchers.Default) {
                LocalRagEngine.answerCrossDomain(
                    question = text,
                    summary = _pipelineSummary.value,
                    chunks = chunks,
                    domainFilter = domainFilter,
                    profile = primaryProfile.value,
                    circleMembers = _circleSnapshots.value,
                    focusedMemberId = _focusedMemberId.value
                )
            }

            // Also execute MCP JSON-RPC trace for LibreJyotish tool auditing (with active profile!)
            val mcpRecord = McpToolRegistry.invokeLocal(
                toolName = localAnswer.toolName,
                summary = _pipelineSummary.value,
                profile = primaryProfile.value
            )
            _lastMcpCall.value = mcpRecord

            // If user explicitly enabled their local-LAN Ollama host, send strict grounded JSON + sensitivity + RAG bundle
            val bridge = _bridgeConfig.value
            val activeSum = _pipelineSummary.value
            val ollamaReply = if (bridge.bridgeEnabled && activeSum != null) {
                val bundle = com.nitinjugal.sutraveda.engine.BirthTimeSensitivityEngine.buildGroundedLlmBundle(
                    profile = primaryProfile.value,
                    report = activeSum.jyotish,
                    citations = localAnswer.citations,
                    question = text,
                    mcpToolName = localAnswer.toolName,
                    mcpResponseJson = mcpRecord.responseJson
                )
                LocalLanBridgeClient.generateOllamaSynthesis(
                    config = bridge,
                    systemPrompt = com.nitinjugal.sutraveda.engine.BirthTimeSensitivityEngine.STRICT_GROUNDED_SYSTEM_PROMPT,
                    userPrompt = bundle.toString()
                )
            } else null

            val activeLang = com.nitinjugal.sutraveda.engine.OracleLanguage.fromId(voiceSettings.value.oracleLanguageId)
            val activeSummarySnapshot = _pipelineSummary.value
            val localizedPair = if (activeLang != com.nitinjugal.sutraveda.engine.OracleLanguage.ENGLISH && activeSummarySnapshot != null) {
                withContext(Dispatchers.Default) {
                    com.nitinjugal.sutraveda.engine.OracleLanguageEngine.buildLocalizedReply(
                        lang = activeLang,
                        question = text,
                        profile = primaryProfile.value,
                        summary = activeSummarySnapshot
                    )
                }
            } else null

            // Rich, warm, question-specific Acharya reading (never hijacks Palmistry, Face, Numerology, Nadi, Circle, Gochar, SAV, Dasha, or Audit)
            val acharyaPair = if (ollamaReply == null && localizedPair == null && activeSummarySnapshot != null &&
                com.nitinjugal.sutraveda.engine.HumanizedAcharyaSynthesizer.shouldHandle(
                    question = text,
                    hasFocusedMember = _focusedMemberId.value != null,
                    baseToolName = localAnswer.toolName
                )
            ) {
                withContext(Dispatchers.Default) {
                    com.nitinjugal.sutraveda.engine.HumanizedAcharyaSynthesizer.synthesize(
                        question = text,
                        profile = primaryProfile.value,
                        summary = activeSummarySnapshot,
                        citations = localAnswer.citations,
                        baseToolName = localAnswer.toolName
                    )
                }
            } else null

            // Context-matched Mahabharata / Ramayana opening & closing shlokas (rotating & non-repetitive)
            val detectedTopic = com.nitinjugal.sutraveda.engine.OracleLanguageEngine.detectTopic(text)
            val mahaPlanet = activeSummarySnapshot?.jyotish?.currentMahadasha.orEmpty()
            val (openingShloka, closingShloka) = com.nitinjugal.sutraveda.engine.ItihasaShlokaEngine.selectOpeningAndClosing(
                topic = detectedTopic,
                mahadashaPlanet = mahaPlanet
            )

            val showVerses = voiceSettings.value.showShlokaVerses
            val preferHindiShloka = voiceSettings.value.showHindiShlokaMeaning
            val skipVerseTts = voiceSettings.value.skipShlokaTts
            val openingMeaning = com.nitinjugal.sutraveda.engine.ItihasaShlokaEngine.meaningFor(openingShloka, preferHindiShloka)
            val closingMeaning = com.nitinjugal.sutraveda.engine.ItihasaShlokaEngine.meaningFor(closingShloka, preferHindiShloka)

            val rawCoreText = ollamaReply ?: localizedPair?.first ?: acharyaPair?.displayText ?: localAnswer.text
            val coreText = if (voiceSettings.value.simpleLearningMode && activeLang == com.nitinjugal.sutraveda.engine.OracleLanguage.ENGLISH) {
                com.nitinjugal.sutraveda.engine.AstroPlainGlossary.annotateFirstOccurrence(rawCoreText)
            } else {
                rawCoreText
            }
            val coreSpoken = ollamaReply ?: localizedPair?.second ?: acharyaPair?.spokenText ?: localSpoken
            val finalText = if (showVerses) {
                buildString {
                    appendLine("🕉 ${openingShloka.sourceTitle}")
                    appendLine(openingShloka.devanagari)
                    if (activeLang != com.nitinjugal.sutraveda.engine.OracleLanguage.ENGLISH && !preferHindiShloka) {
                        appendLine(openingShloka.transliteration)
                    }
                    appendLine("\"$openingMeaning\"")
                    appendLine()
                    append(coreText)
                    appendLine()
                    appendLine()
                    appendLine("🙏 ${closingShloka.sourceTitle}")
                    appendLine(closingShloka.devanagari)
                    if (activeLang != com.nitinjugal.sutraveda.engine.OracleLanguage.ENGLISH && !preferHindiShloka) {
                        appendLine(closingShloka.transliteration)
                    }
                    append("\"$closingMeaning\"")
                }
            } else {
                coreText
            }
            val finalSpoken = if (showVerses && !skipVerseTts) {
                when {
                    activeLang == com.nitinjugal.sutraveda.engine.OracleLanguage.ENGLISH ->
                        "${openingShloka.devanagari}\n\n$openingMeaning\n\n$coreSpoken\n\n${closingShloka.devanagari}\n\n$closingMeaning"
                    preferHindiShloka || activeLang == com.nitinjugal.sutraveda.engine.OracleLanguage.HINDI ->
                        "${openingShloka.devanagari}\n\n$openingMeaning\n\n$coreSpoken\n\n${closingShloka.devanagari}\n\n$closingMeaning"
                    else ->
                        "${openingShloka.devanagari}\n\n$coreSpoken\n\n${closingShloka.devanagari}"
                }
            } else {
                coreSpoken
            }
            val citationsJson = serializeCitations(localAnswer.citations)
            repository.saveMessage(
                ChatMessageEntity(
                    isUser = false,
                    text = finalText,
                    spokenText = finalSpoken,
                    modeLabel = when {
                        ollamaReply != null -> "Open-Source LLM Acharya"
                        localizedPair != null -> activeLang.shortChip
                        else -> "Vedic Acharya Wisdom"
                    },
                    citationsJson = citationsJson,
                    activeToolName = com.nitinjugal.sutraveda.engine.ItihasaShlokaEngine.friendlyJyotishaLabel(
                        acharyaPair?.toolName ?: localAnswer.toolName
                    )
                )
            )

            val settings = prefsStore.settings.first()
            if (settings.autoSpeak) {
                voiceManager.speak(finalSpoken)
            }
        }
    }

    fun invokeMcpTool(toolName: String) {
        viewModelScope.launch {
            val localRec = withContext(Dispatchers.Default) {
                McpToolRegistry.invokeLocal(toolName, _pipelineSummary.value)
            }
            val cfg = _bridgeConfig.value
            val remoteResp = if (cfg.bridgeEnabled) {
                LocalLanBridgeClient.callRemoteMcpTool(cfg, localRec.requestJson)
            } else null
            _lastMcpCall.value = if (remoteResp != null) {
                localRec.copy(source = "remote_mcp", responseJson = remoteResp)
            } else {
                localRec
            }
            _feedbackBanner.value = "Invoked $toolName via ${if (remoteResp != null) "remote LibreJyotish MCP" else "in-app MCP"}."
        }
    }

    fun updateBridgeConfig(config: LocalBridgeConfig) {
        _bridgeConfig.value = config
    }

    fun probeBridgeHealth() {
        viewModelScope.launch {
            val report = LocalLanBridgeClient.probeHealth(_bridgeConfig.value)
            _bridgeHealth.value = report
            _feedbackBanner.value = report.summary
        }
    }

    fun runLibrarySearch(query: String, domainFilter: String?) {
        viewModelScope.launch {
            val chunks = repository.getAllChunksSnapshot()
            val hits = withContext(Dispatchers.Default) {
                LocalRagEngine.search(
                    query = query,
                    chunks = chunks,
                    domainFilter = domainFilter,
                    topKPerDomain = 4
                )
            }
            _ragResults.value = hits
        }
    }

    fun importKnowledgeUri(
        uri: Uri,
        domain: String,
        displayName: String,
        ayanamsha: String = "Lahiri / Chitrapaksha",
        chartSystem: String = "Sidereal Whole-Sign"
    ) {
        viewModelScope.launch {
            val raw = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openInputStream(uri)
                        ?.bufferedReader()
                        ?.use { it.readText() }
                }.getOrNull()
            }
            if (raw.isNullOrBlank()) {
                _feedbackBanner.value = "Selected file was empty or unreadable."
                return@launch
            }
            val ollamaVec = if (_bridgeConfig.value.bridgeEnabled) {
                LocalLanBridgeClient.fetchOllamaEmbedding(_bridgeConfig.value, raw.take(800))
                    ?.joinToString(prefix = "[", postfix = "]") { String.format(java.util.Locale.US, "%.4f", it) }
            } else null
            val datasetLabel = if (displayName.endsWith(".jsonl", true) || displayName.endsWith(".json", true)) {
                "Imported QA Dataset"
            } else "User Import"
            val count = repository.indexDocument(
                domain = domain,
                title = displayName.substringBeforeLast('.').ifBlank { "Imported Text" },
                content = raw,
                externalEmbeddingJson = ollamaVec,
                ayanamsha = ayanamsha,
                chartSystem = chartSystem,
                sourceDataset = datasetLabel
            )
            _feedbackBanner.value = "Indexed $count offline chunks into $domain [$ayanamsha] (${if (ollamaVec != null) "Ollama embed" else "local vector"})."
        }
    }

    fun removeKnowledgeChunk(id: Long) {
        viewModelScope.launch { repository.removeChunk(id) }
    }

    fun clearChat() {
        voiceManager.stopSpeaking()
        viewModelScope.launch { repository.clearConversation() }
    }

    fun startVoiceListening(domainFilter: String? = null) {
        pendingVoiceDomainFilter = domainFilter
        voiceManager.startListening(preferOffline = voiceSettings.value.preferOfflineStt)
    }

    fun stopVoiceListening() {
        voiceManager.stopListening()
    }

    fun recheckVoiceAvailability() {
        voiceManager.recheckAvailability()
    }

    fun speakMessage(text: String, messageId: Long? = null) {
        voiceManager.speak(text, messageId)
    }

    fun stopSpeaking() {
        voiceManager.stopSpeaking()
    }

    fun toggleAutoSpeak() {
        viewModelScope.launch {
            val next = !voiceSettings.value.autoSpeak
            prefsStore.updateAutoSpeak(next)
            if (!next) voiceManager.stopSpeaking()
        }
    }

    fun toggleOfflineStt() {
        viewModelScope.launch {
            prefsStore.updateOfflineStt(!voiceSettings.value.preferOfflineStt)
        }
    }

    fun updateSpeechRate(rate: Float) {
        viewModelScope.launch { prefsStore.updateRate(rate) }
    }

    fun updateSpeechPitch(pitch: Float) {
        viewModelScope.launch { prefsStore.updatePitch(pitch) }
    }

    fun updateSanskritVoiceMode(mode: String) {
        voiceManager.applySanskritVoiceMode(mode)
        viewModelScope.launch { prefsStore.updateSanskritVoiceMode(mode) }
    }

    fun updateWaveStyle(styleId: String) {
        viewModelScope.launch { prefsStore.updateWaveStyle(styleId) }
    }

    fun toggleDarkTheme() {
        viewModelScope.launch {
            prefsStore.updateDarkTheme(!voiceSettings.value.darkTheme)
        }
    }

    fun toggleSimpleLearningMode() {
        viewModelScope.launch {
            prefsStore.updateSimpleLearningMode(!voiceSettings.value.simpleLearningMode)
        }
    }

    fun updateOracleLanguage(languageId: String) {
        val lang = com.nitinjugal.sutraveda.engine.OracleLanguage.fromId(languageId)
        voiceManager.applyLanguage(lang.bcp47Tag, lang.englishName)
        viewModelScope.launch {
            prefsStore.updateOracleLanguage(lang.id)
        }
        _feedbackBanner.value = "Language set to ${lang.nativeName} (100% offline)."
    }

    fun toggleTranslateAppUi() {
        val next = !voiceSettings.value.translateAppUi
        viewModelScope.launch {
            prefsStore.updateTranslateAppUi(next)
        }
        val activeLang = com.nitinjugal.sutraveda.engine.OracleLanguage.fromId(voiceSettings.value.oracleLanguageId)
        _feedbackBanner.value = if (next && activeLang != com.nitinjugal.sutraveda.engine.OracleLanguage.ENGLISH) {
            "App menus & feature names switched to ${activeLang.nativeName}."
        } else if (next) {
            "UI translation enabled — choose Hindi, Odia, Sambalpuri, Bengali, or Kannada to switch menus."
        } else {
            "App menus kept in English (Oracle stays in ${activeLang.nativeName})."
        }
    }

    fun toggleSkipShlokaTts() {
        val next = !voiceSettings.value.skipShlokaTts
        viewModelScope.launch { prefsStore.updateSkipShlokaTts(next) }
        _feedbackBanner.value = if (next) "Voice (TTS) will skip Gītā/Itihāsa verses." else "Voice (TTS) will read shloka meanings aloud."
    }

    fun toggleShowShlokaVerses() {
        val next = !voiceSettings.value.showShlokaVerses
        viewModelScope.launch { prefsStore.updateShowShlokaVerses(next) }
        _feedbackBanner.value = if (next) "Gītā & Itihāsa shloka verses shown across the app." else "Gītā & Itihāsa shloka banners hidden."
    }

    fun toggleShowHindiShlokaMeaning() {
        val next = !voiceSettings.value.showHindiShlokaMeaning
        viewModelScope.launch { prefsStore.updateShowHindiShlokaMeaning(next) }
        _feedbackBanner.value = if (next) "Shloka meanings switched to Hindi (हिन्दी)." else "Shloka meanings switched to English."
    }

    fun toggleKeepScreenOn() {
        val next = !voiceSettings.value.keepScreenOn
        viewModelScope.launch { prefsStore.updateKeepScreenOn(next) }
        _feedbackBanner.value = if (next) "Screen will stay awake while using SutraVeda." else "Screen follows device sleep timer."
    }

    fun dismissBanner() {
        _feedbackBanner.value = null
        voiceManager.clearStatusNote()
    }

    fun startLocalServer(port: Int, bindLan: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            localServer.start(port, bindLan)
            val st = localServer.state.value
            _feedbackBanner.value = if (st.isRunning) {
                "Embedded server running at ${st.displayUrl}"
            } else {
                st.errorMessage ?: "Could not start embedded server."
            }
        }
    }

    fun stopLocalServer() {
        viewModelScope.launch(Dispatchers.IO) {
            localServer.stop()
            _feedbackBanner.value = "Embedded analysis server stopped."
        }
    }

    fun clearServerLogs() {
        localServer.clearLogs()
    }

    fun invokeServerEndpoint(method: String, path: String, jsonBody: String? = null) {
        viewModelScope.launch {
            _isProbingApi.value = true
            try {
                val res = localServer.callLoopback(method, path, jsonBody)
                _lastApiProbe.value = res
                _feedbackBanner.value = "$method $path → HTTP ${res.statusCode} (${res.latencyMs}ms)"
            } finally {
                _isProbingApi.value = false
            }
        }
    }

    fun sendServerChatQuery(question: String) {
        val body = JSONObject().put("question", question).toString()
        invokeServerEndpoint("POST", "/api/chat", body)
    }

    override fun onCleared() {
        super.onCleared()
        localServer.shutdown()
        voiceManager.release()
    }

    companion object {
        fun serializeCitations(citations: List<RagCitation>): String {
            val arr = JSONArray()
            citations.forEach { c ->
                arr.put(JSONObject().apply {
                    put("id", c.id)
                    put("domain", c.domain)
                    put("title", c.sourceTitle)
                    put("tags", c.tags)
                    put("snippet", c.snippet)
                    put("score", c.score.toDouble())
                    put("folder_path", c.folderPath)
                    put("ayanamsha", c.ayanamsha)
                    put("chart_system", c.chartSystem)
                    put("source_dataset", c.sourceDataset)
                })
            }
            return arr.toString()
        }

        fun parseCitations(json: String): List<RagCitation> {
            return runCatching {
                val arr = JSONArray(json)
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    RagCitation(
                        id = o.optLong("id", 0L),
                        domain = o.optString("domain"),
                        sourceTitle = o.optString("title"),
                        tags = o.optString("tags"),
                        snippet = o.optString("snippet"),
                        score = o.optDouble("score", 0.0).toFloat(),
                        folderPath = o.optString("folder_path", "/kb/"),
                        ayanamsha = o.optString("ayanamsha", "Lahiri / Chitrapaksha"),
                        chartSystem = o.optString("chart_system", "Sidereal Whole-Sign"),
                        sourceDataset = o.optString("source_dataset", "BPHS / SutraVeda")
                    )
                }
            }.getOrDefault(emptyList())
        }
    }
}
