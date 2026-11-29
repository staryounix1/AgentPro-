package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.ai.CoverAspect
import com.example.data.model.ChecklistStep
import com.example.data.model.ContentProject
import com.example.data.settings.AiWorkflowStep
import com.example.data.settings.StepProviderConfig
import com.example.media.VideoMontageEngine
import com.example.ui.components.ActiveAiProviderPill
import com.example.ui.components.PipelineProgressSegments
import com.example.ui.components.StudioGlassCard
import com.example.ui.components.StudioGradientButton
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.StudioStatusBadge
import com.example.ui.theme.studioColors
import com.example.ui.viewmodel.CoverGenState
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

@Composable
fun CoverPublishScreen(
    project: ContentProject?,
    coverGenState: CoverGenState,
    captionGenLoading: Boolean,
    coverStepConfig: StepProviderConfig?,
    captionStepConfig: StepProviderConfig?,
    montageEngine: VideoMontageEngine,
    onGenerateCover: (projectId: String?, prompt: String, styleLabel: String, aspect: CoverAspect) -> Unit,
    onOptimizeCaptionAndTags: (ContentProject, onUpdated: (String, List<String>) -> Unit) -> Unit,
    onSaveCaption: (projectId: String, caption: String, hashtags: List<String>) -> Unit,
    onToggleChecklistStep: (ContentProject, ChecklistStep) -> Unit,
    onOpenApiSettings: (AiWorkflowStep) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val studio = MaterialTheme.studioColors

    var coverPrompt by rememberSaveable(project?.id) {
        mutableStateOf(
            project?.coverPrompt?.ifBlank {
                "Dramatic creator studio closeup, vibrant lighting, expressive reaction"
            } ?: "Modern creator filming with glowing neon accents, high contrast thumbnail art"
        )
    }
    var selectedAspect by remember { mutableStateOf(CoverAspect.VERTICAL_9_16) }
    var selectedStyle by rememberSaveable { mutableStateOf("Neon Creator") }
    var captionInput by rememberSaveable(project?.id) { mutableStateOf(project?.caption.orEmpty()) }
    var hashtagsInput by rememberSaveable(project?.id) {
        mutableStateOf(project?.hashtags?.joinToString(" ").orEmpty())
    }
    var savedBitmapToGallery by remember { mutableStateOf(false) }

    val styles = listOf("Neon Creator", "Bold YouTube", "Minimal Dark", "Editorial")

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. AI Cover / Thumbnail Studio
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
                            stepCode = "COVER",
                            title = "AI Cover Studio",
                            subtitle = "Thumbnails & Reels covers without external tools",
                            accent = studio.accentPrimary,
                            trailing = {
                                ActiveAiProviderPill(
                                    step = AiWorkflowStep.COVER_ART,
                                    config = coverStepConfig,
                                    onClick = { onOpenApiSettings(AiWorkflowStep.COVER_ART) }
                                )
                            }
                        )

                        OutlinedTextField(
                            value = coverPrompt,
                            onValueChange = { coverPrompt = it },
                            label = { Text("Visual Cover Prompt") },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cover_prompt_input")
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "FORMAT & ASPECT",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                CoverAspect.entries.forEach { aspect ->
                                    FilterChip(
                                        selected = selectedAspect == aspect,
                                        onClick = { selectedAspect = aspect },
                                        label = { Text(aspect.label) }
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "ART DIRECTION",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                styles.forEach { st ->
                                    FilterChip(
                                        selected = selectedStyle == st,
                                        onClick = { selectedStyle = st },
                                        label = { Text(st) }
                                    )
                                }
                            }
                        }

                        StudioGradientButton(
                            text = stringResource(R.string.action_generate_cover),
                            icon = Icons.Rounded.AutoAwesome,
                            onClick = {
                                savedBitmapToGallery = false
                                onGenerateCover(project?.id, coverPrompt, selectedStyle, selectedAspect)
                            },
                            enabled = coverPrompt.isNotBlank(),
                            isLoading = coverGenState is CoverGenState.Loading,
                            loadingLabel = "Rendering studio artwork...",
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("generate_cover_button")
                        )

                        when (coverGenState) {
                            is CoverGenState.Idle -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(176.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            Brush.radialGradient(
                                                listOf(
                                                    studio.accentPrimary.copy(alpha = 0.08f),
                                                    studio.subtleSurface
                                                )
                                            )
                                        )
                                        .border(1.dp, studio.hairline, RoundedCornerShape(16.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            color = studio.accentSecondary.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    Icons.Rounded.Image,
                                                    contentDescription = null,
                                                    tint = studio.accentSecondary,
                                                    modifier = Modifier.size(26.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            "Your AI cover preview appears here",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            "${selectedAspect.label} · $selectedStyle",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            is CoverGenState.Loading -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(210.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(studio.subtleSurface)
                                        .border(1.dp, studio.accentSecondary.copy(alpha = 0.4f), RoundedCornerShape(16.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(color = studio.accentSecondary)
                                        Text(
                                            "Generating studio cover (may take 30-60s)...",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }

                            is CoverGenState.Success -> {
                                Image(
                                    bitmap = coverGenState.bitmap.asImageBitmap(),
                                    contentDescription = stringResource(R.string.cd_generated_cover),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .border(1.dp, studio.hairline, RoundedCornerShape(16.dp))
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                montageEngine.saveImageToGallery(
                                                    coverGenState.bitmap,
                                                    project?.title ?: "cover"
                                                ).onSuccess {
                                                    savedBitmapToGallery = true
                                                    onNotify("Cover saved to Pictures/ClipAgent")
                                                }.onFailure {
                                                    onNotify(it.localizedMessage ?: "Could not save image")
                                                }
                                            }
                                        },
                                        enabled = !savedBitmapToGallery,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (savedBitmapToGallery) "Saved" else stringResource(R.string.action_save_gallery))
                                    }

                                    Button(
                                        onClick = { shareCoverBitmap(context, coverGenState.bitmap) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.action_share))
                                    }
                                }
                            }

                            is CoverGenState.Error -> {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = coverGenState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. 1-Tap Copy Publish Kit
            if (project != null) {
                item {
                    val parsedTags = remember(hashtagsInput) {
                        hashtagsInput.split(Regex("\\s+")).filter { it.isNotBlank() }
                    }

                    StudioGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 20.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StudioSectionHeader(
                                stepCode = "SEO KIT",
                                title = "Publish Copy Kit",
                                subtitle = "${captionInput.length} chars · ${parsedTags.size} tags",
                                accent = studio.accentSecondary,
                                trailing = {
                                    ActiveAiProviderPill(
                                        step = AiWorkflowStep.CAPTION_SEO,
                                        config = captionStepConfig,
                                        onClick = { onOpenApiSettings(AiWorkflowStep.CAPTION_SEO) }
                                    )
                                }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onOptimizeCaptionAndTags(project) { newCaption, newTags ->
                                            captionInput = newCaption
                                            hashtagsInput = newTags.joinToString(" ")
                                        }
                                    },
                                    enabled = !captionGenLoading,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("optimize_caption_button")
                                ) {
                                    if (captionGenLoading) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Optimizing...")
                                    } else {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("AI Optimize")
                                    }
                                }

                                OutlinedButton(
                                    onClick = {
                                        onSaveCaption(project.id, captionInput, parsedTags)
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Save")
                                }
                            }

                            OutlinedTextField(
                                value = captionInput,
                                onValueChange = { captionInput = it },
                                label = { Text("Post Caption") },
                                minLines = 3,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = hashtagsInput,
                                onValueChange = { hashtagsInput = it },
                                label = { Text("Hashtags") },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            StudioGradientButton(
                                text = "Copy Caption + Hashtags",
                                icon = Icons.Rounded.ContentCopy,
                                gradientColors = listOf(studio.secondaryGradientStart, studio.secondaryGradientEnd),
                                onClick = {
                                    val fullCopy = buildString {
                                        append(captionInput.trim())
                                        if (hashtagsInput.isNotBlank()) {
                                            append("\n\n")
                                            append(hashtagsInput.trim())
                                        }
                                    }
                                    clipboard.setText(AnnotatedString(fullCopy))
                                    onNotify("Caption & hashtags copied!")
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("copy_publish_kit_button")
                            )
                        }
                    }
                }

                // 3. 5-Step Launch Checklist
                item {
                    val doneCount = project.completedStepsCount()
                    StudioGlassCard(
                        highlighted = doneCount == 5,
                        accentColor = studio.success,
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 20.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StudioSectionHeader(
                                stepCode = "$doneCount/5",
                                title = "Launch Checklist",
                                accent = if (doneCount == 5) studio.success else studio.warning,
                                trailing = if (doneCount == 5) {
                                    {
                                        StudioStatusBadge(
                                            text = "READY TO POST",
                                            color = studio.success,
                                            pulsing = true
                                        )
                                    }
                                } else null
                            )

                            PipelineProgressSegments(completedSteps = doneCount)

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                ChecklistStep.entries.forEach { step ->
                                    val checked = project.isStepDone(step)
                                    Surface(
                                        color = if (checked) studio.success.copy(alpha = 0.09f) else studio.subtleSurface,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onToggleChecklistStep(project, step) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = checked,
                                                onCheckedChange = { onToggleChecklistStep(project, step) }
                                            )
                                            Text(
                                                text = step.label,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (checked) {
                                                    studio.success
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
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
}

private fun shareCoverBitmap(context: Context, bitmap: Bitmap) {
    val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val outFile = File(exportDir, "ClipAgent_cover_${System.currentTimeMillis()}.jpg")
    FileOutputStream(outFile).use { stream ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, 94, stream)
    }
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        outFile
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/jpeg"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share Cover Art"))
}
