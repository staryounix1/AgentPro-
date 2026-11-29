package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ai.CoverAspect
import com.example.data.model.ChecklistStep
import com.example.data.model.ContentProject
import com.example.data.model.ProductionScene
import com.example.data.settings.AiWorkflowStep
import com.example.data.settings.StepProviderConfig
import com.example.media.GeneratedVoiceover
import com.example.ui.components.ActiveAiProviderPill
import com.example.ui.components.StudioGlassCard
import com.example.ui.components.StudioGradientButton
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.StudioStatusBadge
import com.example.ui.theme.studioColors
import com.example.ui.viewmodel.AiTaskState
import com.example.ui.viewmodel.Stage3PipelineUiState
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.runtime.mutableIntStateOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@Composable
fun ScriptTeleprompterScreen(
    project: ContentProject?,
    aiTaskState: AiTaskState,
    scriptStepConfig: StepProviderConfig?,
    coverStepConfig: StepProviderConfig?,
    pipelineState: Stage3PipelineUiState,
    onGenerateSceneImage: (scene: ProductionScene, promptOverride: String, styleLabel: String, aspect: CoverAspect) -> Unit,
    onAnimateScene: (scene: ProductionScene, motionPromptOverride: String, aspect: CoverAspect) -> Unit,
    onSynthesizeVoiceover: (scriptText: String, languageLabel: String, speechRate: Float) -> Unit,
    onRunAllStage3: (scenes: List<ProductionScene>, scriptText: String, languageLabel: String, styleLabel: String, aspect: CoverAspect, speechRate: Float) -> Unit,
    onSendToFinalVideo: (videoClips: List<File>, voiceover: GeneratedVoiceover?) -> Unit,
    onNotify: (String) -> Unit,
    onSaveScriptAndHook: (projectId: String, script: String, selectedHook: String) -> Unit,
    onPolishScript: (ContentProject, instruction: String, onStreamText: (String) -> Unit) -> Unit,
    onMarkFilmed: (ContentProject) -> Unit,
    onOpenApiSettings: (AiWorkflowStep) -> Unit,
    onGoToStudio: () -> Unit
) {
    val studio = MaterialTheme.studioColors
    if (project == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            StudioGlassCard(
                modifier = Modifier.widthIn(max = 460.dp),
                cornerRadius = 22.dp
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = studio.accentPrimary.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Videocam,
                                contentDescription = null,
                                tint = studio.accentPrimary,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    Text("No active project selected", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Generate a new AI Content Pack or tap any project in Studio to edit its hooks, shot list, and launch the live teleprompter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    StudioGradientButton(
                        text = "Open Studio",
                        onClick = onGoToStudio,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
        return
    }

    var workspaceMode by rememberSaveable(project.id) { mutableIntStateOf(0) } // 0 = Stage 3 AI Assets, 1 = Script & Teleprompter
    var editableScript by remember(project.id) { mutableStateOf(project.scriptText) }
    var activeHook by remember(project.id) { mutableStateOf(project.selectedHook) }
    var showTeleprompter by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(project.scriptText) {
        if (aiTaskState !is AiTaskState.Streaming && editableScript.isBlank() && project.scriptText.isNotBlank()) {
            editableScript = project.scriptText
        }
    }

    if (showTeleprompter) {
        TeleprompterFullscreenOverlay(
            hook = activeHook,
            script = editableScript,
            isAlreadyFilmed = project.isStepDone(ChecklistStep.SCRIPT_FILMED),
            onMarkFilmed = { onMarkFilmed(project) },
            onClose = { showTeleprompter = false }
        )
        return
    }

    val wordCount = remember(editableScript) {
        editableScript.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }
    val estimatedReadSec = remember(wordCount) {
        ((wordCount / 2.3f).toInt()).coerceAtLeast(if (wordCount > 0) 5 else 0)
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 860.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            SegmentedButton(
                selected = workspaceMode == 0,
                onClick = { workspaceMode = 0 },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.MovieCreation,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                modifier = Modifier.testTag("mode_stage3_assets")
            ) {
                Text("Stage 3 · AI Assets")
            }
            SegmentedButton(
                selected = workspaceMode == 1,
                onClick = { workspaceMode = 1 },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.AutoFixHigh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                modifier = Modifier.testTag("mode_script_teleprompter")
            ) {
                Text("Script & Teleprompter")
            }
        }

        if (workspaceMode == 0) {
            ProductionPipelineWorkspace(
                project = project,
                pipelineState = pipelineState,
                coverStepConfig = coverStepConfig,
                onGenerateSceneImage = onGenerateSceneImage,
                onAnimateScene = onAnimateScene,
                onSynthesizeVoiceover = onSynthesizeVoiceover,
                onRunAllStage3 = onRunAllStage3,
                onSendToFinalVideo = onSendToFinalVideo,
                onOpenApiSettings = onOpenApiSettings,
                onNotify = onNotify
            )
            return
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 860.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            // 1. Director's Studio Header + Teleprompter Launch CTA
            item {
                StudioGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StudioStatusBadge(
                                        text = "${project.platform} · ${project.language}",
                                        color = studio.accentSecondary
                                    )
                                    if (project.isStepDone(ChecklistStep.SCRIPT_FILMED)) {
                                        StudioStatusBadge(text = "FILMED", color = studio.success)
                                    }
                                }
                                Text(
                                    text = project.title,
                                    style = MaterialTheme.typography.headlineMedium
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                color = studio.subtleSurface,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .border(1.dp, studio.hairline, RoundedCornerShape(10.dp))
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text("EST. READ TIME", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("~${estimatedReadSec}s", style = MaterialTheme.typography.titleMedium, color = studio.accentSecondary)
                                }
                            }
                            Surface(
                                color = studio.subtleSurface,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .border(1.dp, studio.hairline, RoundedCornerShape(10.dp))
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text("SCRIPT LENGTH", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("$wordCount words", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }

                        StudioGradientButton(
                            text = "Launch Live Teleprompter",
                            icon = Icons.Rounded.PlayCircleFilled,
                            onClick = { showTeleprompter = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("launch_teleprompter_button")
                        )
                    }
                }
            }

            // 2. Viral Hooks Selector
            if (project.hooks.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        StudioSectionHeader(
                            stepCode = "HOOKS",
                            title = "First 3 Seconds — Pick Your Hook",
                            accent = studio.warning
                        )
                        project.hooks.forEachIndexed { idx, hook ->
                            val isChosen = hook == activeHook
                            StudioGlassCard(
                                highlighted = isChosen,
                                accentColor = studio.accentPrimary,
                                containerColor = if (isChosen) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                cornerRadius = 16.dp,
                                onClick = {
                                    activeHook = hook
                                    onSaveScriptAndHook(project.id, editableScript, hook)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = if (isChosen) studio.accentPrimary.copy(alpha = 0.16f) else studio.subtleSurface,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "0${idx + 1}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isChosen) studio.accentPrimary else studio.warning,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = hook,
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isChosen) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(studio.accentPrimary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Selected hook",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. AI Streaming Script Polish Actions
            item {
                StudioGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 18.dp
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StudioSectionHeader(
                            stepCode = "POLISH",
                            title = "AI Instant Rewrite",
                            accent = studio.accentSecondary,
                            trailing = {
                                ActiveAiProviderPill(
                                    step = AiWorkflowStep.SCRIPT_HOOKS,
                                    config = scriptStepConfig,
                                    onClick = { onOpenApiSettings(AiWorkflowStep.SCRIPT_HOOKS) }
                                )
                            }
                        )

                        val polishActions = listOf(
                            "Punchier & faster" to "Make the script punchier, remove filler words, and boost retention.",
                            "Shorten 30%" to "Condense this script by 30% while keeping every key value point.",
                            "Moroccan Darija" to "Rewrite naturally in engaging Moroccan Darija suitable for spoken video.",
                            "English" to "Translate and adapt naturally into crisp spoken English.",
                            "French" to "Translate and adapt naturally into crisp spoken French."
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            polishActions.forEach { (label, prompt) ->
                                AssistChip(
                                    onClick = {
                                        onPolishScript(project, prompt) { streamed ->
                                            editableScript = streamed
                                        }
                                    },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = studio.accentSecondary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    },
                                    label = { Text(label) },
                                    enabled = aiTaskState !is AiTaskState.Loading && aiTaskState !is AiTaskState.Streaming
                                )
                            }
                        }

                        if (aiTaskState is AiTaskState.Loading || aiTaskState is AiTaskState.Streaming) {
                            LinearProgressIndicator(
                                color = studio.accentSecondary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }

            // 4. Editable Teleprompter Script
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Spoken Script", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "$wordCount words · ~${estimatedReadSec}s speaking pace",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { onSaveScriptAndHook(project.id, editableScript, activeHook) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("save_script_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save")
                        }
                    }

                    OutlinedTextField(
                        value = editableScript,
                        onValueChange = { editableScript = it },
                        minLines = 8,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("script_editor_input")
                    )
                }
            }

            // 5. Scene-by-Scene Storyboard Shot List
            val scenes = project.parsedScenes
            if (scenes.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        StudioSectionHeader(
                            stepCode = "SHOTS",
                            title = "Scene-by-Scene Storyboard",
                            subtitle = "${scenes.size} planned scenes",
                            accent = studio.success
                        )
                        scenes.forEach { scene ->
                            StudioGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 16.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Surface(
                                        color = studio.accentSecondary.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.border(
                                            1.dp,
                                            studio.accentSecondary.copy(alpha = 0.3f),
                                            RoundedCornerShape(8.dp)
                                        )
                                    ) {
                                        Text(
                                            text = "S${scene.sceneNumber}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = studio.accentSecondary,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = scene.toDisplaySummary(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
}

@Composable
private fun TeleprompterFullscreenOverlay(
    hook: String,
    script: String,
    isAlreadyFilmed: Boolean,
    onMarkFilmed: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    var isPlaying by remember { mutableStateOf(false) }
    var speedMultiplier by remember { mutableFloatStateOf(1.4f) }
    var fontSizeSp by remember { mutableFloatStateOf(28f) }
    var isMirrored by remember { mutableStateOf(false) }

    val scrollProgress = if (scrollState.maxValue > 0) {
        (scrollState.value / scrollState.maxValue.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    LaunchedEffect(isPlaying, speedMultiplier) {
        while (isPlaying) {
            val deltaPx = (speedMultiplier * 2.5f).toInt().coerceAtLeast(1)
            val next = scrollState.value + deltaPx
            if (next >= scrollState.maxValue) {
                scrollState.scrollTo(scrollState.maxValue)
                isPlaying = false
                break
            }
            scrollState.scrollTo(next)
            delay(16L)
        }
    }

    val stageBg = MaterialTheme.studioColors.cinemaBackdrop
    val stageAccent = Color(0xFF818CF8)
    val stageTeal = Color(0xFF2DD4BF)
    val stageAmber = Color(0xFFFBBF24)
    val stageOutline = Color(0xFF283347)

    Surface(
        color = stageBg,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp)
        ) {
            // Top Broadcast HUD
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_teleprompter_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_teleprompter),
                        tint = Color.White
                    )
                }

                StudioStatusBadge(
                    text = if (isPlaying) "SCROLLING · ${(scrollProgress * 100).toInt()}%" else "LIVE TELEPROMPTER",
                    color = if (isPlaying) stageAccent else stageTeal,
                    pulsing = isPlaying
                )

                IconButton(onClick = { isMirrored = !isMirrored }) {
                    Icon(
                        imageVector = Icons.Rounded.Flip,
                        contentDescription = "Mirror text",
                        tint = if (isMirrored) stageTeal else Color.White
                    )
                }
            }

            LinearProgressIndicator(
                progress = { scrollProgress },
                color = stageAccent,
                trackColor = stageOutline,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
            )

            // Reading Guide Strip + Scrolling Text
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = if (isMirrored) -1f else 1f
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(horizontal = 12.dp, vertical = 56.dp)
                ) {
                    if (hook.isNotBlank()) {
                        Text(
                            text = hook,
                            fontSize = (fontSizeSp + 2f).sp,
                            lineHeight = (fontSizeSp * 1.4f).sp,
                            fontWeight = FontWeight.Bold,
                            color = stageAmber
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                    Text(
                        text = script.ifBlank { "No script written yet." },
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * 1.45f).sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(260.dp))
                }

                // Soft Bottom Eye-Line Focus Vignette
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(64.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, stageBg)
                            )
                        )
                )

                // Eye-line focus band
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 68.dp)
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(stageAccent, stageTeal)
                            )
                        )
                )
            }

            // Floating Glass Teleprompter Control Deck
            StudioGlassCard(
                containerColor = Color(0xFF161D2B),
                cornerRadius = 20.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("SPEED", style = MaterialTheme.typography.labelSmall, color = Color.LightGray, modifier = Modifier.width(48.dp))
                        Slider(
                            value = speedMultiplier,
                            onValueChange = { speedMultiplier = it },
                            valueRange = 0.5f..4.0f,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = String.format(Locale.US, "%.1fx", speedMultiplier),
                            style = MaterialTheme.typography.labelMedium,
                            color = stageTeal
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("SIZE", style = MaterialTheme.typography.labelSmall, color = Color.LightGray, modifier = Modifier.width(48.dp))
                        Slider(
                            value = fontSizeSp,
                            onValueChange = { fontSizeSp = it },
                            valueRange = 20f..44f,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${fontSizeSp.toInt()}sp",
                            style = MaterialTheme.typography.labelMedium,
                            color = stageTeal
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                isPlaying = false
                                scope.launch { scrollState.scrollTo(0) }
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Replay, contentDescription = "Reset scroll", tint = Color.White)
                        }

                        Button(
                            onClick = { isPlaying = !isPlaying },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = stageAccent,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("teleprompter_play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play"
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isPlaying) "Pause" else "Scroll", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onMarkFilmed,
                            enabled = !isAlreadyFilmed,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp), tint = stageTeal)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isAlreadyFilmed) "Filmed" else "Mark Filmed", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}
