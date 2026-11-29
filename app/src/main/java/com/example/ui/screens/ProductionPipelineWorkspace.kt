package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.ai.CoverAspect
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
import com.example.ui.viewmodel.SceneAssetState
import com.example.ui.viewmodel.Stage3PipelineUiState
import java.io.File
import java.util.Locale

@Composable
fun ProductionPipelineWorkspace(
    project: ContentProject,
    pipelineState: Stage3PipelineUiState,
    coverStepConfig: StepProviderConfig?,
    onGenerateSceneImage: (scene: ProductionScene, promptOverride: String, styleLabel: String, aspect: CoverAspect) -> Unit,
    onAnimateScene: (scene: ProductionScene, motionPromptOverride: String, aspect: CoverAspect) -> Unit,
    onSynthesizeVoiceover: (scriptText: String, languageLabel: String, speechRate: Float) -> Unit,
    onRunAllStage3: (scenes: List<ProductionScene>, scriptText: String, languageLabel: String, styleLabel: String, aspect: CoverAspect, speechRate: Float) -> Unit,
    onSendToFinalVideo: (videoClips: List<File>, voiceover: GeneratedVoiceover?) -> Unit,
    onOpenApiSettings: (AiWorkflowStep) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val studio = MaterialTheme.studioColors
    val scenes = remember(project.id, project.shotList) { project.parsedScenes }
    var selectedAspect by remember { mutableStateOf(CoverAspect.VERTICAL_9_16) }
    var speechRate by rememberSaveable(project.id) { mutableFloatStateOf(1.0f) }

    val voicePlayer = remember(context) { ExoPlayer.Builder(context).build() }
    var isVoicePlaying by remember { mutableStateOf(false) }

    DisposableEffect(voicePlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                isVoicePlaying = isPlaying
            }
        }
        voicePlayer.addListener(listener)
        onDispose {
            voicePlayer.removeListener(listener)
            voicePlayer.release()
        }
    }

    LaunchedEffect(pipelineState.voiceover?.file?.absolutePath) {
        val voFile = pipelineState.voiceover?.file
        if (voFile != null && voFile.exists()) {
            voicePlayer.setMediaItem(MediaItem.fromUri(android.net.Uri.fromFile(voFile)))
            voicePlayer.prepare()
        }
    }

    val readyImagesCount = scenes.count { pipelineState.sceneAssets[it.sceneNumber]?.imageBitmap != null }
    val readyClips = scenes.mapNotNull { pipelineState.sceneAssets[it.sceneNumber]?.animatedClipFile }
    val category = project.parsedCategory
    val artStyleLabel = "${category.englishTitle} Studio"

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 860.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Stage 3 Command Banner + Batch Runner
        item {
            StudioGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StudioSectionHeader(
                        stepCode = "STAGE 03",
                        title = "Generate Images, Motion & Voice",
                        subtitle = "${category.arabicLabel} · ${category.shortLabel} · ${scenes.size} scenes from Stage 2",
                        accent = studio.accentSecondary,
                        trailing = {
                            ActiveAiProviderPill(
                                step = AiWorkflowStep.COVER_ART,
                                config = coverStepConfig,
                                onClick = { onOpenApiSettings(AiWorkflowStep.COVER_ART) }
                            )
                        }
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        CoverAspect.entries.forEach { aspect ->
                            FilterChip(
                                selected = selectedAspect == aspect,
                                onClick = { selectedAspect = aspect },
                                label = { Text(aspect.label, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusCounterBadge(
                            label = "IMAGES",
                            value = "$readyImagesCount/${scenes.size}",
                            color = studio.accentSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        StatusCounterBadge(
                            label = "ANIMATED",
                            value = "${readyClips.size}/${scenes.size}",
                            color = studio.accentPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        StatusCounterBadge(
                            label = "VOICEOVER",
                            value = if (pipelineState.voiceover != null) "Ready" else "Pending",
                            color = studio.success,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (pipelineState.isRunningFullPipeline && pipelineState.pipelineStatusLabel != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = pipelineState.pipelineStatusLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = studio.accentSecondary
                            )
                            LinearProgressIndicator(
                                color = studio.accentSecondary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }

                    StudioGradientButton(
                        text = "Run Stage 3: Generate Images + Motion + Voice",
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = {
                            onRunAllStage3(
                                scenes,
                                project.scriptText,
                                project.language,
                                artStyleLabel,
                                selectedAspect,
                                speechRate
                            )
                        },
                        enabled = scenes.isNotEmpty() && !pipelineState.isRunningFullPipeline,
                        isLoading = pipelineState.isRunningFullPipeline,
                        loadingLabel = pipelineState.pipelineStatusLabel ?: "Generating assets...",
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("run_all_stage3_button")
                    )
                }
            }
        }

        // 2. Stage 3 Voiceover Synthesis Card
        item {
            StudioGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StudioSectionHeader(
                        stepCode = "AUDIO",
                        title = "Voiceover Synthesis (${project.language})",
                        subtitle = if (pipelineState.voiceover != null) {
                            "${String.format(Locale.US, "%.1fs", pipelineState.voiceover.durationMs / 1000f)} · ${pipelineState.voiceover.languageUsed}"
                        } else {
                            "Convert Stage 2 script into spoken audio track"
                        },
                        accent = studio.success
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Pace:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        listOf(0.9f to "0.9x Calm", 1.0f to "1.0x Normal", 1.15f to "1.15x Fast").forEach { (rate, lbl) ->
                            FilterChip(
                                selected = speechRate == rate,
                                onClick = { speechRate = rate },
                                label = { Text(lbl, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    if (pipelineState.voiceError != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = pipelineState.voiceError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                onSynthesizeVoiceover(project.scriptText, project.language, speechRate)
                            },
                            enabled = !pipelineState.isSynthesizingVoice && project.scriptText.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("synthesize_voiceover_button")
                        ) {
                            if (pipelineState.isSynthesizingVoice) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Synthesizing Audio...")
                            } else {
                                Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (pipelineState.voiceover != null) "Regenerate Voice" else "Generate Voice Audio")
                            }
                        }

                        if (pipelineState.voiceover != null) {
                            Button(
                                onClick = {
                                    if (isVoicePlaying) {
                                        voicePlayer.pause()
                                    } else {
                                        voicePlayer.seekTo(0)
                                        voicePlayer.play()
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("play_voiceover_button")
                            ) {
                                Icon(
                                    imageVector = if (isVoicePlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isVoicePlaying) "Pause voiceover" else "Play voiceover"
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isVoicePlaying) "Pause" else "Play")
                            }
                        }
                    }
                }
            }
        }

        // 3. Scene-by-Scene Image + Motion Prompt Cards
        items(scenes, key = { "${project.id}_scene_${it.sceneNumber}" }) { scene ->
            val assetState = pipelineState.sceneAssets[scene.sceneNumber] ?: SceneAssetState(scene.sceneNumber)
            SceneProductionCard(
                scene = scene,
                assetState = assetState,
                onCopyText = { label, text ->
                    clipboard.setText(AnnotatedString(text))
                    onNotify("$label copied")
                },
                onGenerateImage = { prompt ->
                    onGenerateSceneImage(scene, prompt, artStyleLabel, selectedAspect)
                },
                onAnimateImage = { motionPrompt ->
                    onAnimateScene(scene, motionPrompt, selectedAspect)
                }
            )
        }

        // 4. Stage 3 -> Stage 4 Bridge CTA
        item {
            StudioGlassCard(
                highlighted = readyClips.isNotEmpty(),
                accentColor = studio.success,
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 22.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StudioSectionHeader(
                        stepCode = "STAGE 04",
                        title = "Compile Final Video",
                        subtitle = "${readyClips.size} animated clips + ${if (pipelineState.voiceover != null) "voiceover audio" else "no voiceover yet"}",
                        accent = studio.success
                    )

                    StudioGradientButton(
                        text = "Send Assets to Final Video Studio (${readyClips.size} clips)",
                        icon = Icons.Rounded.Movie,
                        gradientColors = listOf(studio.successGradientStart, studio.successGradientEnd),
                        onClick = {
                            onSendToFinalVideo(readyClips, pipelineState.voiceover)
                        },
                        enabled = readyClips.isNotEmpty() || pipelineState.voiceover != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("send_to_montage_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun SceneProductionCard(
    scene: ProductionScene,
    assetState: SceneAssetState,
    onCopyText: (label: String, text: String) -> Unit,
    onGenerateImage: (promptOverride: String) -> Unit,
    onAnimateImage: (motionPromptOverride: String) -> Unit
) {
    val studio = MaterialTheme.studioColors
    var editableImagePrompt by rememberSaveable(scene.sceneNumber, scene.imagePrompt) {
        mutableStateOf(scene.imagePrompt)
    }
    var editableMotionPrompt by rememberSaveable(scene.sceneNumber, scene.motionPrompt) {
        mutableStateOf(scene.motionPrompt)
    }

    StudioGlassCard(
        highlighted = assetState.animatedClipFile != null,
        accentColor = studio.success,
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StudioStatusBadge(text = "SCENE 0${scene.sceneNumber}", color = studio.accentSecondary)
                    StudioStatusBadge(text = scene.timing, color = studio.warning)
                }
                if (assetState.animatedClipFile != null) {
                    StudioStatusBadge(text = "MP4 READY", color = studio.success)
                }
            }

            if (scene.spokenLine.isNotBlank()) {
                Surface(
                    color = studio.subtleSurface,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = studio.success,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "\"${scene.spokenLine}\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Image Preview or Placeholder
            when {
                assetState.isGeneratingImage -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(studio.subtleSurface)
                            .border(1.dp, studio.accentSecondary.copy(alpha = 0.4f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(color = studio.accentSecondary)
                            Text("Generating Scene ${scene.sceneNumber} image...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                assetState.imageBitmap != null -> {
                    Image(
                        bitmap = assetState.imageBitmap.asImageBitmap(),
                        contentDescription = "Scene ${scene.sceneNumber} visual",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, studio.hairline, RoundedCornerShape(14.dp))
                    )
                }
            }

            if (assetState.imageError != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = assetState.imageError,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Image Prompt Field + Generate Image CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("IMAGE PROMPT", style = MaterialTheme.typography.labelSmall, color = studio.accentSecondary)
                IconButton(onClick = { onCopyText("Image prompt", editableImagePrompt) }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy image prompt", modifier = Modifier.size(16.dp))
                }
            }

            OutlinedTextField(
                value = editableImagePrompt,
                onValueChange = { editableImagePrompt = it },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // 6-Layer Motion Prompt Field
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "I2V MOTION PROMPT · ${scene.cameraMove.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = studio.accentPrimary
                )
                IconButton(onClick = { onCopyText("Motion prompt", editableMotionPrompt) }) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy motion prompt", modifier = Modifier.size(16.dp))
                }
            }

            OutlinedTextField(
                value = editableMotionPrompt,
                onValueChange = { editableMotionPrompt = it },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (assetState.motionError != null) {
                Text(
                    text = assetState.motionError,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onGenerateImage(editableImagePrompt) },
                    enabled = !assetState.isGeneratingImage && editableImagePrompt.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (assetState.imageBitmap == null) "Generate Image" else "Regenerate")
                }

                Button(
                    onClick = { onAnimateImage(editableMotionPrompt) },
                    enabled = assetState.imageBitmap != null && !assetState.isAnimatingClip,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (assetState.isAnimatingClip) {
                        CircularProgressIndicator(modifier = Modifier.size(15.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Animating...")
                    } else if (assetState.animatedClipFile != null) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Re-Animate MP4")
                    } else {
                        Icon(Icons.Rounded.Animation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Animate MP4")
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusCounterBadge(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    val studio = MaterialTheme.studioColors
    Surface(
        color = studio.subtleSurface,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.border(1.dp, studio.hairline, RoundedCornerShape(12.dp))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        }
    }
}
