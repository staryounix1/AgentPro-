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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ChecklistStep
import com.example.data.model.ContentProject
import com.example.data.settings.AiWorkflowStep
import com.example.data.settings.StepProviderConfig
import com.example.ui.components.ActiveAiProviderPill
import com.example.ui.viewmodel.AiTaskState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ScriptTeleprompterScreen(
    project: ContentProject?,
    aiTaskState: AiTaskState,
    scriptStepConfig: StepProviderConfig?,
    onSaveScriptAndHook: (projectId: String, script: String, selectedHook: String) -> Unit,
    onPolishScript: (ContentProject, instruction: String, onStreamText: (String) -> Unit) -> Unit,
    onMarkFilmed: (ContentProject) -> Unit,
    onOpenApiSettings: (AiWorkflowStep) -> Unit,
    onGoToStudio: () -> Unit
) {
    if (project == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.widthIn(max = 460.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp)
                    )
                    Text("No active project selected", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Generate a new AI Content Pack or tap any project in Studio to edit its hooks, shot list, and launch the live teleprompter.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onGoToStudio) {
                        Text("Open Studio")
                    }
                }
            }
        }
        return
    }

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

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header + Teleprompter Launch CTA
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = project.title,
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Text(
                                    text = "${project.platform} · ${project.language} · ${project.targetDuration}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        Button(
                            onClick = { showTeleprompter = true },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("launch_teleprompter_button")
                        ) {
                            Icon(Icons.Rounded.PlayCircleFilled, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Launch Live Teleprompter", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Viral Hooks Selector
            if (project.hooks.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "First 3 Seconds — Pick Your Hook",
                            style = MaterialTheme.typography.titleMedium
                        )
                        project.hooks.forEachIndexed { idx, hook ->
                            val isChosen = hook == activeHook
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isChosen) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        width = if (isChosen) 1.5.dp else 1.dp,
                                        color = if (isChosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        activeHook = hook
                                        onSaveScriptAndHook(project.id, editableScript, hook)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "#${idx + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = hook,
                                        style = MaterialTheme.typography.bodyLarge,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (isChosen) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected hook",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // AI Streaming Script Polish Actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text("AI Instant Polish", style = MaterialTheme.typography.titleMedium)
                        }
                        ActiveAiProviderPill(
                            step = AiWorkflowStep.SCRIPT_HOOKS,
                            config = scriptStepConfig,
                            onClick = { onOpenApiSettings(AiWorkflowStep.SCRIPT_HOOKS) }
                        )
                    }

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
                                label = { Text(label) },
                                enabled = aiTaskState !is AiTaskState.Loading && aiTaskState !is AiTaskState.Streaming
                            )
                        }
                    }

                    if (aiTaskState is AiTaskState.Loading || aiTaskState is AiTaskState.Streaming) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            // Editable Teleprompter Script
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Spoken Script", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(
                            onClick = { onSaveScriptAndHook(project.id, editableScript, activeHook) },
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
                        minLines = 7,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("script_editor_input")
                    )
                }
            }

            // Scene-by-Scene Shot List
            if (project.shotList.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Scene-by-Scene Shot List", style = MaterialTheme.typography.titleMedium)
                        project.shotList.forEachIndexed { index, cue ->
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "S${index + 1}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = cue,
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
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var isPlaying by remember { mutableStateOf(false) }
    var speedMultiplier by remember { mutableFloatStateOf(1.4f) }
    var fontSizeSp by remember { mutableFloatStateOf(28f) }
    var isMirrored by remember { mutableStateOf(false) }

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

    Surface(
        color = Color.Black,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Top bar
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

                Text(
                    text = "LIVE TELEPROMPTER",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                IconButton(onClick = { isMirrored = !isMirrored }) {
                    Icon(
                        imageVector = Icons.Rounded.Flip,
                        contentDescription = "Mirror text",
                        tint = if (isMirrored) MaterialTheme.colorScheme.secondary else Color.White
                    )
                }
            }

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
                        .padding(horizontal = 12.dp, vertical = 48.dp)
                ) {
                    if (hook.isNotBlank()) {
                        Text(
                            text = hook,
                            fontSize = (fontSizeSp + 2f).sp,
                            lineHeight = (fontSizeSp * 1.4f).sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.tertiary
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
                    Spacer(modifier = Modifier.height(240.dp))
                }

                // Eye-line indicator
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 64.dp)
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
                )
            }

            // Bottom Teleprompter Controls
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF161922)),
                shape = RoundedCornerShape(18.dp),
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
                        Text("Speed", style = MaterialTheme.typography.labelSmall, color = Color.LightGray, modifier = Modifier.width(46.dp))
                        Slider(
                            value = speedMultiplier,
                            onValueChange = { speedMultiplier = it },
                            valueRange = 0.5f..4.0f,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = String.format("%.1fx", speedMultiplier),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Size", style = MaterialTheme.typography.labelSmall, color = Color.LightGray, modifier = Modifier.width(46.dp))
                        Slider(
                            value = fontSizeSp,
                            onValueChange = { fontSizeSp = it },
                            valueRange = 20f..44f,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${fontSizeSp.toInt()}sp",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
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
                            }
                        ) {
                            Icon(Icons.Rounded.Replay, contentDescription = "Reset scroll")
                        }

                        Button(
                            onClick = { isPlaying = !isPlaying },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("teleprompter_play_pause_button")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play"
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isPlaying) "Pause" else "Scroll")
                        }

                        OutlinedButton(
                            onClick = onMarkFilmed,
                            enabled = !isAlreadyFilmed
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isAlreadyFilmed) "Filmed" else "Mark Filmed")
                        }
                    }
                }
            }
        }
    }
}
