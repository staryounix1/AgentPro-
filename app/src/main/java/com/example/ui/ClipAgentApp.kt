package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.auth.AuthScreen
import com.example.auth.LocalAuthStore
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOut
import com.example.data.ai.CreatorAiRepository
import com.example.data.model.ChecklistStep
import com.example.data.repository.ContentRepository
import com.example.data.settings.AiSettingsStore
import com.example.data.settings.AiWorkflowStep
import com.example.data.settings.ContentCategory
import com.example.media.SceneMotionRenderer
import com.example.media.VideoMontageEngine
import com.example.media.VoiceoverAudioEngine
import com.example.ui.components.ClipAgentBrandMark
import com.example.ui.screens.AiSettingsScreen
import com.example.ui.screens.CoverPublishScreen
import com.example.ui.screens.MontageLabScreen
import com.example.ui.screens.ScriptTeleprompterScreen
import com.example.ui.screens.StudioHomeScreen
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import com.example.ui.theme.studioColors
import com.example.ui.viewmodel.AiSettingsViewModel
import com.example.ui.viewmodel.MontageViewModel
import com.example.ui.viewmodel.ProductionPipelineViewModel
import com.example.ui.viewmodel.ProjectsUiState
import com.example.ui.viewmodel.StudioViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private data class NavTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val StudioTabs = listOf(
    NavTab(R.string.nav_studio, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "tab_studio"),
    NavTab(R.string.nav_script, Icons.Rounded.Description, Icons.Outlined.Description, "tab_script"),
    NavTab(R.string.nav_montage, Icons.Rounded.ContentCut, Icons.Outlined.ContentCut, "tab_montage"),
    NavTab(R.string.nav_publish, Icons.Rounded.Image, Icons.Outlined.Image, "tab_cover"),
    NavTab(R.string.nav_apis, Icons.Rounded.Tune, Icons.Outlined.Tune, "tab_apis")
)

@Composable
fun ClipAgentApp(
    isDarkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val firebaseAuth = remember { runCatching { Firebase.auth }.getOrNull() }
    var currentUser by remember { mutableStateOf(firebaseAuth?.currentUser) }
    var localAccount by remember { mutableStateOf(LocalAuthStore.current(context)) }

    DisposableEffect(firebaseAuth) {
        val auth = firebaseAuth ?: return@DisposableEffect onDispose {}
        val listener = FirebaseAuth.AuthStateListener { state ->
            currentUser = state.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (firebaseAuth?.currentUser == null && localAccount == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = firebaseAuth?.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val signedInUserId = currentUser?.uid ?: localAccount?.uid
    if (signedInUserId == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = firebaseAuth?.currentUser
                localAccount = LocalAuthStore.current(context)
            }
        )
    } else {
        androidx.compose.runtime.key(signedInUserId) {
            AuthenticatedStudioShell(
                currentUserId = signedInUserId,
                userDisplayName = currentUser?.displayName?.takeIf { it.isNotBlank() }
                    ?: currentUser?.email
                    ?: localAccount?.displayName
                    ?: localAccount?.email
                    ?: "Creator",
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
                onSignOut = {
                    signOut(credentialManager, scope) {
                        LocalAuthStore.signOut(context)
                        currentUser = null
                        localAccount = null
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedStudioShell(
    currentUserId: String,
    userDisplayName: String,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val databaseId = remember(context) { context.getString(R.string.firestore_database_id) }
    val db = remember(databaseId) { FirebaseFirestore.getInstance(databaseId) }
    val contentRepository = remember(db) { ContentRepository(db) }
    val settingsStore = remember(context) { AiSettingsStore(context.applicationContext) }
    val aiRepository = remember(settingsStore) { CreatorAiRepository(settingsStore) }
    val montageEngine = remember(context) { VideoMontageEngine(context.applicationContext) }
    val motionRenderer = remember(context) { SceneMotionRenderer(context.applicationContext) }
    val voiceoverEngine = remember(context) { VoiceoverAudioEngine(context.applicationContext) }

    val studioViewModel: StudioViewModel = viewModel(
        key = "studio_$currentUserId",
        factory = StudioViewModel.provideFactory(contentRepository, aiRepository, currentUserId)
    )
    val montageViewModel: MontageViewModel = viewModel(
        key = "montage_$currentUserId",
        factory = MontageViewModel.provideFactory(montageEngine, aiRepository)
    )
    val productionViewModel: ProductionPipelineViewModel = viewModel(
        key = "production_$currentUserId",
        factory = ProductionPipelineViewModel.provideFactory(aiRepository, motionRenderer, voiceoverEngine)
    )
    val aiSettingsViewModel: AiSettingsViewModel = viewModel(
        key = "ai_settings_$currentUserId",
        factory = AiSettingsViewModel.provideFactory(settingsStore)
    )

    val projectsState by studioViewModel.projectsState.collectAsStateWithLifecycle()
    val selectedProjectId by studioViewModel.selectedProjectId.collectAsStateWithLifecycle()
    val aiTaskState by studioViewModel.aiTaskState.collectAsStateWithLifecycle()
    val ideaGenState by studioViewModel.ideaGenState.collectAsStateWithLifecycle()
    val coverGenState by studioViewModel.coverGenState.collectAsStateWithLifecycle()
    val captionGenLoading by studioViewModel.captionGenLoading.collectAsStateWithLifecycle()
    val statusMessage by studioViewModel.statusMessage.collectAsStateWithLifecycle()
    val pipelineState by productionViewModel.state.collectAsStateWithLifecycle()
    val stepConfigs by aiSettingsViewModel.configs.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    var activeTab by rememberSaveable { mutableIntStateOf(0) }
    var focusedApiStep by rememberSaveable { mutableStateOf<AiWorkflowStep?>(null) }

    val openStepApiSettings: (AiWorkflowStep) -> Unit = { step ->
        focusedApiStep = step
        activeTab = 4
    }

    BackHandler(enabled = activeTab != 0) {
        activeTab = 0
    }

    val activeProject = remember(projectsState, selectedProjectId) {
        val list = (projectsState as? ProjectsUiState.Success)?.projects.orEmpty()
        list.firstOrNull { it.id == selectedProjectId } ?: list.firstOrNull()
    }
    val customEngineCount = remember(stepConfigs) {
        stepConfigs.values.count { it.isCustomConfigured }
    }
    val creatorInitial = remember(userDisplayName) {
        userDisplayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "C"
    }

    LaunchedEffect(activeProject?.id) {
        activeProject?.id?.let { productionViewModel.bindProject(it) }
    }

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            studioViewModel.clearStatusMessage()
        }
    }

    val studio = MaterialTheme.studioColors
    val bgColor = MaterialTheme.colorScheme.background
    val washPrimary = studio.accentPrimary.copy(alpha = if (studio.isDark) 0.09f else 0.055f)
    val washSecondary = studio.accentSecondary.copy(alpha = if (studio.isDark) 0.07f else 0.045f)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(washPrimary, Color.Transparent),
                        center = Offset(size.width * 0.15f, 0f),
                        radius = size.width * 0.85f
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.15f, 0f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(washSecondary, Color.Transparent),
                        center = Offset(size.width * 0.9f, size.height * 0.14f),
                        radius = size.width * 0.65f
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width * 0.9f, size.height * 0.14f)
                )
            }
    ) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.navigationBars,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = MaterialTheme.colorScheme.inverseSurface,
                        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                        actionColor = studio.accentSecondary,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            },
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                            titleContentColor = MaterialTheme.colorScheme.onSurface,
                            actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ClipAgentBrandMark()
                                Column(modifier = Modifier.weight(1f, fill = false)) {
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1
                                    )
                                    if (activeProject != null) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = activeProject.title,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = studio.accentPrimary,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                shape = RoundedCornerShape(5.dp)
                                            ) {
                                                Text(
                                                    text = "${activeProject.completedStepsCount()}/5",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        actions = {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .border(1.dp, studio.accentPrimary.copy(alpha = 0.35f), CircleShape)
                            ) {
                                Text(
                                    text = creatorInitial,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.width(2.dp))
                            IconButton(
                                onClick = onToggleTheme,
                                modifier = Modifier.testTag("theme_toggle_button")
                            ) {
                                Icon(
                                    imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                    contentDescription = if (isDarkTheme) "Switch to light mode" else "Switch to dark mode"
                                )
                            }
                            IconButton(
                                onClick = { activeTab = 4 },
                                modifier = Modifier.testTag("topbar_api_settings_button")
                            ) {
                                Box {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = stringResource(R.string.nav_apis)
                                    )
                                    if (customEngineCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(studio.success)
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = stringResource(R.string.sign_out)
                                )
                            }
                        }
                    )
                    HorizontalDivider(color = studio.hairline, thickness = 1.dp)
                }
            },
            bottomBar = {
                if (!useRail) {
                    Column {
                        HorizontalDivider(color = studio.hairline, thickness = 1.dp)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            StudioTabs.forEachIndexed { idx, tab ->
                                val selected = activeTab == idx
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { activeTab = idx },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        StudioTabs.forEachIndexed { idx, tab ->
                            val selected = activeTab == idx
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (activeTab) {
                        0 -> StudioHomeScreen(
                            projectsState = projectsState,
                            selectedProjectId = activeProject?.id,
                            aiTaskState = aiTaskState,
                            ideaGenState = ideaGenState,
                            stepConfigs = stepConfigs,
                            onGenerateIdeas = { niche, audience, platform, language ->
                                studioViewModel.generateIdeas(niche, audience, platform, language)
                            },
                            onDismissIdeaError = { studioViewModel.clearIdeas() },
                            onGeneratePack = { topic, category, platform, duration, language ->
                                studioViewModel.generateAndSavePack(
                                    topic = topic,
                                    category = category,
                                    platform = platform,
                                    targetDuration = duration,
                                    language = language,
                                    onCreated = { activeTab = 1 }
                                )
                            },
                            onDismissAiError = { studioViewModel.resetAiTaskState() },
                            onSelectProject = { studioViewModel.selectProject(it) },
                            onOpenTabForProject = { id, tab ->
                                studioViewModel.selectProject(id)
                                activeTab = tab
                            },
                            onOpenStepApiSettings = openStepApiSettings,
                            onDeleteProject = { studioViewModel.deleteProject(it) }
                        )

                        1 -> ScriptTeleprompterScreen(
                            project = activeProject,
                            aiTaskState = aiTaskState,
                            scriptStepConfig = stepConfigs[AiWorkflowStep.SCRIPT_HOOKS],
                            coverStepConfig = stepConfigs[AiWorkflowStep.COVER_ART],
                            pipelineState = pipelineState,
                            onGenerateSceneImage = { scene, promptOverride, styleLabel, aspect ->
                                productionViewModel.generateSceneImage(scene, promptOverride, styleLabel, aspect)
                            },
                            onAnimateScene = { scene, motionOverride, aspect ->
                                productionViewModel.animateSceneImage(scene, motionOverride, aspect)
                            },
                            onSynthesizeVoiceover = { script, lang, rate ->
                                productionViewModel.synthesizeVoiceover(script, lang, rate)
                            },
                            onRunAllStage3 = { scenes, script, lang, style, aspect, rate ->
                                productionViewModel.runAllStage3Assets(scenes, script, lang, style, aspect, rate)
                            },
                            onSendToFinalVideo = { clips, voiceover ->
                                montageViewModel.loadProducedAssets(clips, voiceover, replaceExisting = true)
                                activeTab = 2
                            },
                            onNotify = { msg ->
                                coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                            },
                            onSaveScriptAndHook = { id, script, hook ->
                                studioViewModel.saveScriptEdits(id, script, hook)
                            },
                            onPolishScript = { proj, instr, onStream ->
                                studioViewModel.polishScriptWithStreaming(proj, instr, onStream)
                            },
                            onMarkFilmed = { proj ->
                                studioViewModel.toggleChecklistStep(proj, ChecklistStep.SCRIPT_FILMED)
                            },
                            onOpenApiSettings = openStepApiSettings,
                            onGoToStudio = { activeTab = 0 }
                        )

                        2 -> MontageLabScreen(
                            montageViewModel = montageViewModel,
                            activeProject = activeProject,
                            montageStepConfig = stepConfigs[AiWorkflowStep.MONTAGE_CUT],
                            onSaveEditingNotes = { id, notes ->
                                studioViewModel.saveEditingNotes(id, notes)
                            },
                            onOpenApiSettings = openStepApiSettings
                        )

                        3 -> CoverPublishScreen(
                            project = activeProject,
                            coverGenState = coverGenState,
                            captionGenLoading = captionGenLoading,
                            coverStepConfig = stepConfigs[AiWorkflowStep.COVER_ART],
                            captionStepConfig = stepConfigs[AiWorkflowStep.CAPTION_SEO],
                            montageEngine = montageEngine,
                            onGenerateCover = { id, prompt, style, aspect ->
                                studioViewModel.generateCoverArt(id, prompt, style, aspect)
                            },
                            onOptimizeCaptionAndTags = { proj, onUpdated ->
                                studioViewModel.regenerateCaptionAndTags(proj, onUpdated)
                            },
                            onSaveCaption = { id, caption, tags ->
                                studioViewModel.saveCaptionAndTags(id, caption, tags)
                            },
                            onToggleChecklistStep = { proj, step ->
                                studioViewModel.toggleChecklistStep(proj, step)
                            },
                            onOpenApiSettings = openStepApiSettings,
                            onNotify = { msg ->
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(msg)
                                }
                            }
                        )

                        4 -> AiSettingsScreen(
                            viewModel = aiSettingsViewModel,
                            initialExpandedStep = focusedApiStep,
                            onNotify = { msg ->
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(msg)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
