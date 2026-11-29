package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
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
                .widthIn(max = 820.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. AI Cover / Thumbnail Studio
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
                            Text(
                                text = "AI Cover Studio",
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.weight(1f)
                            )
                            ActiveAiProviderPill(
                                step = AiWorkflowStep.COVER_ART,
                                config = coverStepConfig,
                                onClick = { onOpenApiSettings(AiWorkflowStep.COVER_ART) }
                            )
                        }
                        Text(
                            text = "Generate ready-to-upload covers without opening Canva or Photoshop.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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

                        Button(
                            onClick = {
                                savedBitmapToGallery = false
                                onGenerateCover(project?.id, coverPrompt, selectedStyle, selectedAspect)
                            },
                            enabled = coverGenState !is CoverGenState.Loading && coverPrompt.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("generate_cover_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.action_generate_cover), fontWeight = FontWeight.Bold)
                        }

                        when (coverGenState) {
                            is CoverGenState.Idle -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(
                                            Icons.Rounded.Image,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(38.dp)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            "Your AI cover preview appears here",
                                            style = MaterialTheme.typography.bodySmall,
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
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator()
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
                                        .clip(RoundedCornerShape(14.dp))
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
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (savedBitmapToGallery) "Saved" else stringResource(R.string.action_save_gallery))
                                    }

                                    Button(
                                        onClick = { shareCoverBitmap(context, coverGenState.bitmap) },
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
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Publish Copy Kit",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                ActiveAiProviderPill(
                                    step = AiWorkflowStep.CAPTION_SEO,
                                    config = captionStepConfig,
                                    onClick = { onOpenApiSettings(AiWorkflowStep.CAPTION_SEO) }
                                )
                            }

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
                                        val tags = hashtagsInput.split(Regex("\\s+")).filter { it.isNotBlank() }
                                        onSaveCaption(project.id, captionInput, tags)
                                    }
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

                            Button(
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
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Copy Caption + Hashtags")
                            }
                        }
                    }
                }

                // 3. 5-Step Production Checklist
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Launch Checklist", style = MaterialTheme.typography.titleMedium)
                                if (project.completedStepsCount() == 5) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            "READY TO POST",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }

                            ChecklistStep.entries.forEach { step ->
                                val checked = project.isStepDone(step)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onToggleChecklistStep(project, step) }
                                        .padding(vertical = 4.dp),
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
                                            MaterialTheme.colorScheme.onSurfaceVariant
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
