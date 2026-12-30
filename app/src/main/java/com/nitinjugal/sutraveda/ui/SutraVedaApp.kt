package com.nitinjugal.sutraveda.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nitinjugal.sutraveda.R
import com.nitinjugal.sutraveda.ui.screens.ChartsStudioScreen
import com.nitinjugal.sutraveda.ui.screens.LibraryScreen
import com.nitinjugal.sutraveda.ui.screens.NadiAstrologyDialog
import com.nitinjugal.sutraveda.ui.screens.OracleChatScreen
import com.nitinjugal.sutraveda.ui.screens.ProfilePipelineScreen
import com.nitinjugal.sutraveda.ui.screens.ServerHubScreen
import com.nitinjugal.sutraveda.ui.screens.VedicUniverseScreen

enum class SutraTab(
    val route: String,
    val titleRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    ORACLE("oracle", R.string.nav_oracle, Icons.Filled.Forum, Icons.Outlined.Forum),
    CHARTS("charts", R.string.nav_charts, Icons.Filled.AutoGraph, Icons.Outlined.AutoGraph),
    HUB("hub", R.string.nav_server, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    LIBRARY("library", R.string.nav_library, Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook),
    PROFILE("profile", R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person)
}

@Composable
fun SutraVedaApp(viewModel: SutraViewModel) {
    val profile by viewModel.primaryProfile.collectAsStateWithLifecycle()
    val allProfiles by viewModel.allProfiles.collectAsStateWithLifecycle()
    val cachedCalculations by viewModel.cachedCalculations.collectAsStateWithLifecycle()
    val circleOverview by viewModel.circleOverview.collectAsStateWithLifecycle()
    val focusedMemberId by viewModel.focusedMemberId.collectAsStateWithLifecycle()
    val circleSnapshots by viewModel.circleSnapshots.collectAsStateWithLifecycle()
    val activeRelationshipReport by viewModel.activeRelationshipReport.collectAsStateWithLifecycle()
    val summary by viewModel.pipelineSummary.collectAsStateWithLifecycle()
    val isRunning by viewModel.isPipelineRunning.collectAsStateWithLifecycle()
    val messages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val chunks by viewModel.knowledgeChunks.collectAsStateWithLifecycle()
    val ragResults by viewModel.ragResults.collectAsStateWithLifecycle()
    val voiceSettings by viewModel.voiceSettings.collectAsStateWithLifecycle()
    val voiceStatus by viewModel.voiceStatus.collectAsStateWithLifecycle()
    val palmUri by viewModel.palmUri.collectAsStateWithLifecycle()
    val palmCaptured by viewModel.palmCapturedBitmap.collectAsStateWithLifecycle()
    val palmEdge by viewModel.palmEdgeBitmap.collectAsStateWithLifecycle()
    val faceUri by viewModel.faceUri.collectAsStateWithLifecycle()
    val faceCaptured by viewModel.faceCapturedBitmap.collectAsStateWithLifecycle()
    val palmW by viewModel.palmWidthRatio.collectAsStateWithLifecycle()
    val palmF by viewModel.palmFingerRatio.collectAsStateWithLifecycle()
    val faceU by viewModel.faceUpperRatio.collectAsStateWithLifecycle()
    val faceM by viewModel.faceMiddleRatio.collectAsStateWithLifecycle()
    val faceL by viewModel.faceLowerRatio.collectAsStateWithLifecycle()
    val bridgeConfig by viewModel.bridgeConfig.collectAsStateWithLifecycle()
    val bridgeHealth by viewModel.bridgeHealth.collectAsStateWithLifecycle()
    val lastMcpCall by viewModel.lastMcpCall.collectAsStateWithLifecycle()
    val cityResults by viewModel.citySearchResults.collectAsStateWithLifecycle()
    val isSearchingCities by viewModel.isSearchingCities.collectAsStateWithLifecycle()
    val serverState by viewModel.serverState.collectAsStateWithLifecycle()
    val lastApiProbe by viewModel.lastApiProbe.collectAsStateWithLifecycle()
    val isProbingApi by viewModel.isProbingApi.collectAsStateWithLifecycle()
    val banner by viewModel.feedbackBanner.collectAsStateWithLifecycle()
    val freshShloka by viewModel.freshShloka.collectAsStateWithLifecycle()
    val isFetchingShloka by viewModel.isFetchingShloka.collectAsStateWithLifecycle()

    val effectiveUiLang = remember(voiceSettings.translateAppUi, voiceSettings.oracleLanguageId) {
        if (voiceSettings.translateAppUi) {
            com.nitinjugal.sutraveda.engine.OracleLanguage.fromId(voiceSettings.oracleLanguageId)
        } else {
            com.nitinjugal.sutraveda.engine.OracleLanguage.ENGLISH
        }
    }
    val appStrings = remember(effectiveUiLang) {
        com.nitinjugal.sutraveda.engine.AppLocalization.stringsFor(effectiveUiLang)
    }

    var currentTab by rememberSaveable { mutableStateOf(SutraTab.ORACLE) }
    var showDevServerModal by rememberSaveable { mutableStateOf(false) }
    var showNadiStudioModal by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(banner, voiceStatus.statusNote) {
        val msg = banner ?: voiceStatus.statusNote
        if (!msg.isNullOrBlank() && !voiceStatus.isListening) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissBanner()
        }
    }

    if (currentTab != SutraTab.ORACLE) {
        BackHandler { currentTab = SutraTab.ORACLE }
    }

    val localView = androidx.compose.ui.platform.LocalView.current
    LaunchedEffect(voiceSettings.keepScreenOn) {
        localView.keepScreenOn = voiceSettings.keepScreenOn
    }

    androidx.compose.runtime.CompositionLocalProvider(
        com.nitinjugal.sutraveda.engine.LocalAppStrings provides appStrings,
        com.nitinjugal.sutraveda.engine.LocalSimpleMode provides voiceSettings.simpleLearningMode,
        com.nitinjugal.sutraveda.engine.LocalShowShlokaVerses provides voiceSettings.showShlokaVerses,
        com.nitinjugal.sutraveda.engine.LocalShowHindiShlokaMeaning provides voiceSettings.showHindiShlokaMeaning
    ) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 6.dp
                    ) {
                        SutraTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val tabLabel = when (tab) {
                                SutraTab.ORACLE -> appStrings.navOracle
                                SutraTab.CHARTS -> appStrings.navCharts
                                SutraTab.HUB -> appStrings.navExplore
                                SutraTab.LIBRARY -> appStrings.navLibrary
                                SutraTab.PROFILE -> appStrings.navProfile
                            }
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel
                                    )
                                },
                                label = { Text(tabLabel, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        SutraTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val tabLabel = when (tab) {
                                SutraTab.ORACLE -> appStrings.navOracle
                                SutraTab.CHARTS -> appStrings.navCharts
                                SutraTab.HUB -> appStrings.navExplore
                                SutraTab.LIBRARY -> appStrings.navLibrary
                                SutraTab.PROFILE -> appStrings.navProfile
                            }
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel
                                    )
                                },
                                label = { Text(tabLabel, maxLines = 1) },
                                modifier = Modifier.testTag("nav_rail_${tab.route}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    when (currentTab) {
                        SutraTab.ORACLE -> OracleChatScreen(
                            profile = profile,
                            summary = summary,
                            messages = messages,
                            voiceSettings = voiceSettings,
                            voiceStatus = voiceStatus,
                            onSendQuery = { viewModel.submitQuery(it) },
                            onStartListening = { viewModel.startVoiceListening() },
                            onStopListening = { viewModel.stopVoiceListening() },
                            onSpeak = { text, id -> viewModel.speakMessage(text, id) },
                            onStopSpeaking = { viewModel.stopSpeaking() },
                            onToggleAutoSpeak = { viewModel.toggleAutoSpeak() },
                            onClearChat = { viewModel.clearChat() },
                            onLoadSample = { viewModel.loadSampleBirthProfile() },
                            onOpenProfile = { currentTab = SutraTab.PROFILE },
                            knowledgeChunkCount = chunks.size,
                            circleMembers = allProfiles.filter { !it.isPrimary },
                            focusedMemberId = focusedMemberId,
                            onSelectFocusedMember = { viewModel.setFocusedMemberForOracle(it) },
                            oracleLanguage = com.nitinjugal.sutraveda.engine.OracleLanguage.fromId(voiceSettings.oracleLanguageId),
                            onSelectOracleLanguage = { viewModel.updateOracleLanguage(it.id) },
                            onToggleTranslateAppUi = { viewModel.toggleTranslateAppUi() },
                            onToggleSimpleMode = { viewModel.toggleSimpleLearningMode() },
                            onSendScopedQuery = { q, mode, domain ->
                                viewModel.submitQuery(q, modeLabel = mode, domainFilter = domain)
                            },
                            onStartScopedListening = { domain ->
                                viewModel.startVoiceListening(domainFilter = domain)
                            },
                            onRecheckVoice = { viewModel.recheckVoiceAvailability() },
                            onToggleOfflineStt = { viewModel.toggleOfflineStt() },
                            onSpeechRateChange = { viewModel.updateSpeechRate(it) },
                            onSpeechPitchChange = { viewModel.updateSpeechPitch(it) },
                            onWaveStyleChange = { viewModel.updateWaveStyle(it) }
                        )

                        SutraTab.CHARTS -> ChartsStudioScreen(
                            summary = summary,
                            palmUri = palmUri,
                            palmEdgeBitmap = palmEdge,
                            faceUri = faceUri,
                            palmWidthRatio = palmW,
                            palmFingerRatio = palmF,
                            faceUpperRatio = faceU,
                            faceMiddleRatio = faceM,
                            faceLowerRatio = faceL,
                            onLoadSample = { viewModel.loadSampleBirthProfile() },
                            onOpenProfile = { currentTab = SutraTab.PROFILE },
                            onPalmPhotoSelected = { viewModel.updatePalmPhoto(it) },
                            onPalmRatiosChanged = { w, f -> viewModel.updatePalmRatios(w, f) },
                            onFacePhotoSelected = { viewModel.updateFacePhoto(it) },
                            onFaceRatiosChanged = { u, m, l -> viewModel.updateFaceRatios(u, m, l) },
                            palmCapturedBitmap = palmCaptured,
                            onPalmCapturedBitmap = { viewModel.updatePalmCapturedBitmap(it) },
                            faceCapturedBitmap = faceCaptured,
                            onFaceCapturedBitmap = { viewModel.updateFaceCapturedBitmap(it) },
                            profile = profile,
                            onToggleSimpleMode = { viewModel.toggleSimpleLearningMode() }
                        )

                        SutraTab.HUB -> VedicUniverseScreen(
                            profile = profile,
                            summary = summary,
                            circleOverview = circleOverview,
                            simpleMode = voiceSettings.simpleLearningMode,
                            onAskOracle = { q ->
                                viewModel.setFocusedMemberForOracle(null)
                                viewModel.submitQuery(q)
                                currentTab = SutraTab.ORACLE
                            },
                            onOpenSettings = { currentTab = SutraTab.PROFILE },
                            onOpenCharts = { currentTab = SutraTab.CHARTS },
                            onOpenNadiStudio = { showNadiStudioModal = true },
                            onLoadSample = { viewModel.loadSampleBirthProfile() },
                            onToggleSimpleMode = { viewModel.toggleSimpleLearningMode() }
                        )

                        SutraTab.LIBRARY -> LibraryScreen(
                            chunks = chunks,
                            searchResults = ragResults,
                            routedQueries = summary?.routedQueries.orEmpty(),
                            mahadashaPlanet = summary?.jyotish?.currentMahadasha.orEmpty(),
                            freshShloka = freshShloka,
                            isFetchingShloka = isFetchingShloka,
                            onFetchFreshShloka = { viewModel.fetchFreshShloka() },
                            onSearch = { q, d -> viewModel.runLibrarySearch(q, d) },
                            onImportBook = { uri, domain, name, ayanamsha, chartSystem ->
                                viewModel.importKnowledgeUri(uri, domain, name, ayanamsha, chartSystem)
                            },
                            onDeleteChunk = { viewModel.removeKnowledgeChunk(it) }
                        )

                        SutraTab.PROFILE -> ProfilePipelineScreen(
                            profile = profile,
                            summary = summary,
                            isRunning = isRunning,
                            voiceSettings = voiceSettings,
                            voiceStatus = voiceStatus,
                            bridgeConfig = bridgeConfig,
                            bridgeHealth = bridgeHealth,
                            lastMcpCall = lastMcpCall,
                            citySearchResults = cityResults,
                            isSearchingCities = isSearchingCities,
                            allProfiles = allProfiles,
                            cachedCalculations = cachedCalculations,
                            circleOverview = circleOverview,
                            activeRelationshipReport = activeRelationshipReport,
                            knowledgeChunkCount = chunks.size,
                            onSearchCities = { viewModel.searchCities(it) },
                            onInvokeMcpTool = { viewModel.invokeMcpTool(it) },
                            onUpdateBridgeConfig = { viewModel.updateBridgeConfig(it) },
                            onProbeBridge = { viewModel.probeBridgeHealth() },
                            onSaveAndRun = { viewModel.saveAndRunProfile(it) },
                            onSaveMember = { viewModel.saveMemberProfile(it) },
                            onSwitchPrimary = { viewModel.switchActiveProfile(it) },
                            onDeleteMember = { viewModel.deleteMemberProfile(it) },
                            onAnalyzePair = { memberId, focus -> viewModel.analyzeRelationship(memberId, focus) },
                            onDismissAnalysis = { viewModel.clearActiveRelationshipReport() },
                            onAskOracleAboutCircle = { question, memberId ->
                                viewModel.setFocusedMemberForOracle(memberId)
                                viewModel.submitQuery(question)
                                currentTab = SutraTab.ORACLE
                            },
                            onLoadSample = { viewModel.loadSampleBirthProfile() },
                            onRerunParallel = { viewModel.rerunPipeline() },
                            onToggleAutoSpeak = { viewModel.toggleAutoSpeak() },
                            onToggleOfflineStt = { viewModel.toggleOfflineStt() },
                            onSpeechRateChange = { viewModel.updateSpeechRate(it) },
                            onSpeechPitchChange = { viewModel.updateSpeechPitch(it) },
                            onSanskritVoiceModeChange = { viewModel.updateSanskritVoiceMode(it) },
                            onTestVoice = { viewModel.speakMessage(it) },
                            onToggleDarkTheme = { viewModel.toggleDarkTheme() },
                            onToggleSimpleMode = { viewModel.toggleSimpleLearningMode() },
                            onSelectOracleLanguage = { viewModel.updateOracleLanguage(it.id) },
                            onToggleTranslateAppUi = { viewModel.toggleTranslateAppUi() },
                            onToggleSkipShlokaTts = { viewModel.toggleSkipShlokaTts() },
                            onToggleShowShlokaVerses = { viewModel.toggleShowShlokaVerses() },
                            onToggleShowHindiShlokaMeaning = { viewModel.toggleShowHindiShlokaMeaning() },
                            onToggleKeepScreenOn = { viewModel.toggleKeepScreenOn() },
                            onOpenDevServer = { showDevServerModal = true }
                        )
                    }
                }
            }
        }

        val currentSum = summary
        if (showNadiStudioModal && currentSum != null) {
            NadiAstrologyDialog(
                profile = profile,
                jyotish = currentSum.jyotish,
                circleMembers = circleSnapshots,
                onAskOracle = { q ->
                    viewModel.setFocusedMemberForOracle(null)
                    viewModel.submitQuery(q)
                    currentTab = SutraTab.ORACLE
                },
                onDismiss = { showNadiStudioModal = false }
            )
        }

        // Hidden-by-default Embedded HTTP & MCP Developer Server (opened via Settings -> Advanced)
        if (showDevServerModal) {
            Dialog(
                onDismissRequest = { showDevServerModal = false },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.fillMaxSize()
                ) {
                    androidx.compose.foundation.layout.Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { showDevServerModal = false }) {
                                Icon(Icons.Filled.Close, contentDescription = "Close developer server")
                            }
                            Text("Developer Offline Server & MCP", style = MaterialTheme.typography.titleMedium)
                        }
                        ServerHubScreen(
                            serverState = serverState,
                            profile = profile,
                            summary = summary,
                            knowledgeCount = chunks.size,
                            chatCount = messages.size,
                            voiceStatus = voiceStatus,
                            lastProbe = lastApiProbe,
                            isProbing = isProbingApi,
                            onStartServer = { port, lan -> viewModel.startLocalServer(port, lan) },
                            onStopServer = { viewModel.stopLocalServer() },
                            onClearLogs = { viewModel.clearServerLogs() },
                            onInvokeEndpoint = { m, p, b -> viewModel.invokeServerEndpoint(m, p, b) },
                            onSendServerChat = { q -> viewModel.sendServerChatQuery(q) },
                            onOpenOracle = {
                                showDevServerModal = false
                                currentTab = SutraTab.ORACLE
                            },
                            onOpenCharts = {
                                showDevServerModal = false
                                currentTab = SutraTab.CHARTS
                            },
                            onOpenLibrary = {
                                showDevServerModal = false
                                currentTab = SutraTab.LIBRARY
                            },
                            onOpenProfile = {
                                showDevServerModal = false
                                currentTab = SutraTab.PROFILE
                            }
                        )
                    }
                }
            }
        }
    }
    }
}
