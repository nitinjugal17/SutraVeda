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
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nitinjugal.sutraveda.R
import com.nitinjugal.sutraveda.ui.screens.ChartsStudioScreen
import com.nitinjugal.sutraveda.ui.screens.LibraryScreen
import com.nitinjugal.sutraveda.ui.screens.OracleChatScreen
import com.nitinjugal.sutraveda.ui.screens.ProfilePipelineScreen
import com.nitinjugal.sutraveda.ui.screens.ServerHubScreen

enum class SutraTab(
    val route: String,
    val titleRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    ORACLE("oracle", R.string.nav_oracle, Icons.Filled.Forum, Icons.Outlined.Forum),
    CHARTS("charts", R.string.nav_charts, Icons.Filled.AutoGraph, Icons.Outlined.AutoGraph),
    HUB("hub", R.string.nav_server, Icons.Filled.Dns, Icons.Outlined.Dns),
    LIBRARY("library", R.string.nav_library, Icons.Filled.MenuBook, Icons.Outlined.MenuBook),
    PROFILE("profile", R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person)
}

@Composable
fun SutraVedaApp(viewModel: SutraViewModel) {
    val profile by viewModel.primaryProfile.collectAsStateWithLifecycle()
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

    var currentTab by rememberSaveable { mutableStateOf(SutraTab.ORACLE) }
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
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.titleRes)
                                    )
                                },
                                label = { Text(stringResource(tab.titleRes)) },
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
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.titleRes)
                                    )
                                },
                                label = { Text(stringResource(tab.titleRes)) },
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
                            profile = profile
                        )

                        SutraTab.HUB -> ServerHubScreen(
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
                            onOpenOracle = { currentTab = SutraTab.ORACLE },
                            onOpenCharts = { currentTab = SutraTab.CHARTS },
                            onOpenLibrary = { currentTab = SutraTab.LIBRARY },
                            onOpenProfile = { currentTab = SutraTab.PROFILE }
                        )

                        SutraTab.LIBRARY -> LibraryScreen(
                            chunks = chunks,
                            searchResults = ragResults,
                            routedQueries = summary?.routedQueries.orEmpty(),
                            onSearch = { q, d -> viewModel.runLibrarySearch(q, d) },
                            onImportBook = { uri, domain, name -> viewModel.importKnowledgeUri(uri, domain, name) },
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
                            onSearchCities = { viewModel.searchCities(it) },
                            onInvokeMcpTool = { viewModel.invokeMcpTool(it) },
                            onUpdateBridgeConfig = { viewModel.updateBridgeConfig(it) },
                            onProbeBridge = { viewModel.probeBridgeHealth() },
                            onSaveAndRun = { viewModel.saveAndRunProfile(it) },
                            onLoadSample = { viewModel.loadSampleBirthProfile() },
                            onRerunParallel = { viewModel.rerunPipeline() },
                            onToggleAutoSpeak = { viewModel.toggleAutoSpeak() },
                            onToggleOfflineStt = { viewModel.toggleOfflineStt() },
                            onSpeechRateChange = { viewModel.updateSpeechRate(it) },
                            onSpeechPitchChange = { viewModel.updateSpeechPitch(it) },
                            onTestVoice = { viewModel.speakMessage(it) },
                            onToggleDarkTheme = { viewModel.toggleDarkTheme() }
                        )
                    }
                }
            }
        }
    }
}
