package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.data.model.ContentProject
import com.example.data.model.VideoClipSegment
import com.example.data.settings.AiWorkflowStep
import com.example.data.settings.StepProviderConfig
import com.example.ui.components.ActiveAiProviderPill
import com.example.ui.components.StudioGlassCard
import com.example.ui.components.StudioGradientButton
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.StudioStatusBadge
import com.example.ui.components.StudioTimelineWaveform
import com.example.ui.theme.studioColors
import com.example.ui.viewmodel.ExportUiState
import com.example.ui.viewmodel.MontagePlanState
import com.example.ui.viewmodel.MontageViewModel
import java.io.File
import java.util.Locale

@Composable
fun MontageLabScreen(
    montageViewModel: MontageViewModel,
    activeProject: ContentProject?,
    montageStepConfig: StepProviderConfig?,
    onSaveEditingNotes: (projectId: String, notes: String) -> Unit,
    onOpenApiSettings: (AiWorkflowStep) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val studio = MaterialTheme.studioColors
    val clips by montageViewModel.clips.collectAsStateWithLifecycle()
    val activeClipId by montageViewModel.activeClipId.collectAsStateWithLifecycle()
    val exportState by montageViewModel.exportState.collectAsStateWithLifecycle()
    val montagePlanState by montageViewModel.montagePlanState.collectAsStateWithLifecycle()
    val targetHeight by montageViewModel.targetHeight.collectAsStateWithLifecycle()
    val voiceoverAudio by montageViewModel.voiceoverAudio.collectAsStateWithLifecycle()
    val muteClipsWithVoiceover by montageViewModel.muteClipsWithVoiceover.collectAsStateWithLifecycle()

    val activeClip = clips.firstOrNull { it.id == activeClipId } ?: clips.firstOrNull()

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        montageViewModel.addPickedVideos(uris)
    }

    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                exoPlayer.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.release()
        }
    }

    LaunchedEffect(
        activeClip?.uri,
        activeClip?.startMs,
        activeClip?.endMs,
        activeClip?.speed,
        activeClip?.muteAudio
    ) {
        if (activeClip != null) {
            val item = MediaItem.Builder()
                .setUri(activeClip.uri)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(activeClip.startMs)
                        .setEndPositionMs(activeClip.endMs.coerceAtLeast(activeClip.startMs + 300L))
                        .build()
                )
                .build()
            exoPlayer.setMediaItem(item)
            exoPlayer.setPlaybackSpeed(activeClip.speed)
            exoPlayer.volume = if (activeClip.muteAudio) 0f else 1f
            exoPlayer.prepare()
        } else {
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
        }
    }

    val totalDurationMs = clips.sumOf { it.trimmedDurationMs }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Cinema NLE Monitor & Media Picker
            item {
                StudioGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StudioSectionHeader(
                            stepCode = "NLE LAB",
                            title = "Montage & Cut Lab",
                            subtitle = if (clips.isEmpty()) {
                                "Import clips to trim, speed-tune & export MP4"
                            } else {
                                "${clips.size} clips · Sequence ${formatSeconds(totalDurationMs)}"
                            },
                            accent = studio.accentSecondary,
                            trailing = {
                                Button(
                                    onClick = {
                                        videoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("pick_clips_button")
                                ) {
                                    Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(stringResource(R.string.action_pick_clips))
                                }
                            }
                        )

                        if (activeClip != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(1.dp, studio.hairline, RoundedCornerShape(16.dp))
                                    .background(studio.cinemaBackdrop)
                            ) {
                                AndroidView(
                                    factory = { ctx ->
                                        PlayerView(ctx).apply {
                                            player = exoPlayer
                                            useController = true
                                        }
                                    },
                                    update = { view ->
                                        if (view.player !== exoPlayer) {
                                            view.player = exoPlayer
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StudioStatusBadge(
                                        text = "${targetHeight}p",
                                        color = Color(0xFF5EEAD4)
                                    )
                                    if (activeClip.speed != 1.0f) {
                                        StudioStatusBadge(
                                            text = "${activeClip.speed}x",
                                            color = Color(0xFFFBBF24)
                                        )
                                    }
                                    if (activeClip.muteAudio) {
                                        StudioStatusBadge(
                                            text = "MUTED",
                                            color = Color(0xFFFB7185)
                                        )
                                    }
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(184.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(studio.subtleSurface)
                                    .border(1.dp, studio.hairline, RoundedCornerShape(16.dp))
                                    .clickable {
                                        videoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        color = studio.accentSecondary.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.size(52.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Movie,
                                                contentDescription = null,
                                                tint = studio.accentSecondary,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "Tap 'Pick Clips' to import raw videos",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Zero storage permissions needed · Up to 10 clips",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Waveform Timeline, Trim, Speed & Audio Controls
            if (activeClip != null) {
                item {
                    StudioGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 20.dp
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
                                Text(
                                    text = "TRIM · ${activeClip.displayName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                StudioStatusBadge(
                                    text = "${formatSeconds(activeClip.startMs)} -> ${formatSeconds(activeClip.endMs)}",
                                    color = studio.accentSecondary
                                )
                            }

                            val maxMs = activeClip.durationMs.coerceAtLeast(1000L).toFloat()
                            StudioTimelineWaveform(
                                seedKey = activeClip.id,
                                startFraction = activeClip.startMs / maxMs,
                                endFraction = activeClip.endMs / maxMs
                            )

                            RangeSlider(
                                value = activeClip.startMs.toFloat()..activeClip.endMs.toFloat(),
                                onValueChange = { range ->
                                    montageViewModel.updateTrimRange(
                                        activeClip.id,
                                        range.start.toLong(),
                                        range.endInclusive.toLong()
                                    )
                                },
                                valueRange = 0f..maxMs,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                text = "PLAYBACK SPEED",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                                    FilterChip(
                                        selected = activeClip.speed == spd,
                                        onClick = { montageViewModel.updateClipSpeed(activeClip.id, spd) },
                                        label = { Text("${spd}x", style = MaterialTheme.typography.labelMedium) }
                                    )
                                }
                            }

                            Surface(
                                color = studio.subtleSurface,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, studio.hairline, RoundedCornerShape(12.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Mute Original Audio", style = MaterialTheme.typography.bodyMedium)
                                    Switch(
                                        checked = activeClip.muteAudio,
                                        onCheckedChange = { montageViewModel.toggleClipMute(activeClip.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Timeline Sequence Queue
            if (clips.isNotEmpty()) {
                item {
                    StudioSectionHeader(
                        stepCode = "TRACK",
                        title = "Timeline Sequence",
                        subtitle = "${clips.size} active clips",
                        accent = studio.accentPrimary
                    )
                }
                itemsIndexed(clips, key = { _, item -> item.id }) { index, clip ->
                    TimelineClipRow(
                        index = index,
                        totalCount = clips.size,
                        clip = clip,
                        isSelected = clip.id == activeClip?.id,
                        onSelect = { montageViewModel.selectClip(clip.id) },
                        onMoveUp = { montageViewModel.moveClipUp(clip.id) },
                        onMoveDown = { montageViewModel.moveClipDown(clip.id) },
                        onRemove = { montageViewModel.removeClip(clip.id) }
                    )
                }
            }

            // 4. AI Auto-Cut & Pacing Assistant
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
                            stepCode = "AI CUT",
                            title = "Pacing & SFX Assistant",
                            accent = studio.warning,
                            trailing = {
                                ActiveAiProviderPill(
                                    step = AiWorkflowStep.MONTAGE_CUT,
                                    config = montageStepConfig,
                                    onClick = { onOpenApiSettings(AiWorkflowStep.MONTAGE_CUT) }
                                )
                            }
                        )

                        OutlinedButton(
                            onClick = {
                                montageViewModel.generateAiCutPlan(
                                    projectScript = activeProject?.scriptText.orEmpty(),
                                    platform = activeProject?.platform ?: "TikTok / Reels",
                                    onSaveNotes = { plan ->
                                        if (activeProject != null) {
                                            onSaveEditingNotes(activeProject.id, plan)
                                        }
                                    }
                                )
                            },
                            enabled = montagePlanState !is MontagePlanState.Loading,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("generate_cut_plan_button")
                        ) {
                            if (montagePlanState is MontagePlanState.Loading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Analyzing pacing & cuts...")
                            } else {
                                Icon(Icons.Rounded.ContentCut, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Generate Cut Timestamps & SFX Cues")
                            }
                        }

                        when (val plan = montagePlanState) {
                            is MontagePlanState.Success -> {
                                Surface(
                                    color = studio.subtleSurface,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = plan.planText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                            is MontagePlanState.Error -> {
                                Text(
                                    text = plan.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            else -> {
                                val savedNotes = activeProject?.editingNotes.orEmpty()
                                if (savedNotes.isNotBlank()) {
                                    Surface(
                                        color = studio.subtleSurface,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = savedNotes,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Real MP4 Render & Share Suite (Video Sequence + Optional Stage 3 Voiceover)
            item {
                StudioGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StudioSectionHeader(
                            stepCode = "STAGE 04",
                            title = "Export Final Video",
                            subtitle = if (voiceoverAudio != null) {
                                "Video scenes + Stage 3 voiceover audio mix"
                            } else {
                                "Hardware-accelerated MP4 output"
                            },
                            accent = studio.success
                        )

                        if (voiceoverAudio != null) {
                            val vo = voiceoverAudio!!
                            Surface(
                                color = studio.success.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, studio.success.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            StudioStatusBadge(text = "VOICEOVER TRACK ATTACHED", color = studio.success)
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "${vo.languageUsed} · ${formatSeconds(vo.durationMs)}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        IconButton(onClick = { montageViewModel.clearVoiceoverAudio() }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Remove voiceover track")
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Mute original clip audio under voiceover",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Switch(
                                            checked = muteClipsWithVoiceover,
                                            onCheckedChange = { montageViewModel.toggleMuteClipsWithVoiceover() }
                                        )
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(720 to "720p Fast", 1080 to "1080p HD").forEach { (h, label) ->
                                FilterChip(
                                    selected = targetHeight == h,
                                    onClick = { montageViewModel.setTargetResolution(h) },
                                    label = { Text(label) }
                                )
                            }
                        }

                        when (val state = exportState) {
                            is ExportUiState.Exporting -> {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Rendering MP4...", style = MaterialTheme.typography.bodySmall)
                                        Text("${state.progressPercent}%", style = MaterialTheme.typography.labelMedium, color = studio.accentSecondary)
                                    }
                                    LinearProgressIndicator(
                                        progress = { state.progressPercent / 100f },
                                        color = studio.accentSecondary,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(4.dp))
                                    )
                                    OutlinedButton(
                                        onClick = { montageViewModel.cancelExport() },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Cancel Export")
                                    }
                                }
                            }

                            is ExportUiState.Completed -> {
                                Surface(
                                    color = studio.success.copy(alpha = 0.11f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, studio.success.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = studio.success
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = if (state.savedToGallery) {
                                                "Saved to Movies/ClipAgent!"
                                            } else {
                                                "Export ready: ${state.file.name}"
                                            },
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { montageViewModel.saveExportToGallery(state.file) },
                                        enabled = !state.savedToGallery,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (state.savedToGallery) "Saved" else stringResource(R.string.action_save_gallery))
                                    }
                                    Button(
                                        onClick = { shareVideoFile(context, state.file) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.action_share))
                                    }
                                }
                            }

                            is ExportUiState.Error -> {
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }

                            ExportUiState.Idle -> Unit
                        }

                        if (exportState !is ExportUiState.Exporting) {
                            StudioGradientButton(
                                text = stringResource(R.string.action_export_mp4),
                                icon = Icons.Rounded.Add,
                                onClick = { montageViewModel.startExport() },
                                enabled = clips.isNotEmpty(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("export_mp4_button")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineClipRow(
    index: Int,
    totalCount: Int,
    clip: VideoClipSegment,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit
) {
    val studio = MaterialTheme.studioColors
    StudioGlassCard(
        highlighted = isSelected,
        accentColor = studio.accentPrimary,
        cornerRadius = 16.dp,
        onClick = onSelect,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (clip.thumbnail != null) {
                Image(
                    bitmap = clip.thumbnail.asImageBitmap(),
                    contentDescription = clip.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 76.dp, height = 50.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(width = 76.dp, height = 50.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(studio.subtleSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Movie, contentDescription = null)
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "0${index + 1} · ${clip.displayName}",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${formatSeconds(clip.trimmedDurationMs)} · ${clip.speed}x" +
                        if (clip.muteAudio) " · Muted" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = studio.accentSecondary
                )
            }

            IconButton(onClick = onMoveUp, enabled = index > 0) {
                Icon(Icons.Rounded.ArrowUpward, contentDescription = stringResource(R.string.cd_move_clip_up))
            }
            IconButton(onClick = onMoveDown, enabled = index < totalCount - 1) {
                Icon(Icons.Rounded.ArrowDownward, contentDescription = stringResource(R.string.cd_move_clip_down))
            }
            IconButton(onClick = onRemove) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_remove_clip),
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

private fun formatSeconds(ms: Long): String {
    val sec = ms / 1000f
    return String.format(Locale.US, "%.1fs", sec)
}

private fun shareVideoFile(context: android.content.Context, file: File) {
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "video/mp4"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share Montage Video"))
}
