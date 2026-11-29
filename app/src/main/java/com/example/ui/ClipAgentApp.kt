package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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
import com.example.media.VideoMontageEngine
import com.example.ui.screens.AiSettingsScreen
import com.example.ui.screens.CoverPublishScreen
import com.example.ui.screens.MontageLabScreen
import com.example.ui.screens.ScriptTeleprompterScreen
import com.example.ui.screens.StudioHomeScreen
import com.example.ui.viewmodel.AiSettingsViewModel
import com.example.ui.viewmodel.MontageViewModel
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
fun ClipAgentApp() {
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
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val databaseId = remember(context) { context.getString(R.string.firestore_database_id) }
    val db = remember(databaseId) { FirebaseFirestore.getInstance(databaseId) }
    val contentRepository = remember(db) { ContentRepository(db) }
    val settingsStore = remember(context) { AiSettingsStore(context.applicationContext) }
    val aiRepository = remember(settingsStore) { CreatorAiRepository(settingsStore) }
    val montageEngine = remember(context) { VideoMontageEngine(context.applicationContext) }

    val studioViewModel: StudioViewModel = viewModel(
        key = "studio_$currentUserId",
        factory = StudioViewModel.provideFactory(contentRepository, aiRepository, currentUserId)
    )
    val montageViewModel: MontageViewModel = viewModel(
        key = "montage_$currentUserId",
        factory = MontageViewModel.provideFactory(montageEngine, aiRepository)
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

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            studioViewModel.clearStatusMessage()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.navigationBars,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge
                            )
                            if (activeProject != null) {
                                Spacer(modifier = Modifier.width(10.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = activeProject.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    },
                    actions = {
                        Text(
                            text = userDisplayName.substringBefore("@"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconButton(
                            onClick = { activeTab = 4 },
                            modifier = Modifier.testTag("topbar_api_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = stringResource(R.string.nav_apis)
                            )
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
            },
            bottomBar = {
                if (!useRail) {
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
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(tab.testTag)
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
                            onGeneratePack = { topic, platform, tone, duration, language ->
                                studioViewModel.generateAndSavePack(
                                    topic = topic,
                                    platform = platform,
                                    tone = tone,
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
