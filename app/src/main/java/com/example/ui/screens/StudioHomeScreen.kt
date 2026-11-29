package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ContentProject
import com.example.data.model.ProjectStatus
import com.example.data.settings.AiWorkflowStep
import com.example.data.settings.ContentIdea
import com.example.data.settings.StepProviderConfig
import com.example.ui.components.ActiveAiProviderPill
import com.example.ui.viewmodel.AiTaskState
import com.example.ui.viewmodel.IdeaGenState
import com.example.ui.viewmodel.ProjectsUiState

@Composable
fun StudioHomeScreen(
    projectsState: ProjectsUiState,
    selectedProjectId: String?,
    aiTaskState: AiTaskState,
    ideaGenState: IdeaGenState,
    stepConfigs: Map<AiWorkflowStep, StepProviderConfig>,
    onGenerateIdeas: (niche: String, audience: String, platform: String, language: String) -> Unit,
    onDismissIdeaError: () -> Unit,
    onGeneratePack: (topic: String, platform: String, tone: String, duration: String, language: String) -> Unit,
    onDismissAiError: () -> Unit,
    onSelectProject: (String) -> Unit,
    onOpenTabForProject: (projectId: String, tabIndex: Int) -> Unit,
    onOpenStepApiSettings: (AiWorkflowStep) -> Unit,
    onDeleteProject: (String) -> Unit
) {
    var showGenerator by rememberSaveable { mutableStateOf(true) }
    var generatorMode by rememberSaveable { mutableIntStateOf(0) } // 0 = Idea Lab, 1 = Full Pack
    var ideaNicheInput by rememberSaveable { mutableStateOf("") }
    var ideaAudienceInput by rememberSaveable { mutableStateOf("") }
    var topicInput by rememberSaveable { mutableStateOf("") }
    var selectedPlatform by rememberSaveable { mutableStateOf("TikTok / Reels") }
    var selectedTone by rememberSaveable { mutableStateOf("Viral") }
    var selectedDuration by rememberSaveable { mutableStateOf("60s") }
    var selectedLanguage by rememberSaveable { mutableStateOf("Darija / Arabic") }
    var statusFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    val platforms = listOf("TikTok / Reels", "YouTube Shorts", "YouTube Long", "Instagram")
    val tones = listOf("Viral", "Educational", "Storytelling", "Product Review")
    val durations = listOf("15s", "30s", "60s", "3-5m")
    val languages = listOf("Darija / Arabic", "English", "French")

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Hero Quick-Pipeline Header
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_studio_hero),
                                contentDescription = stringResource(R.string.cd_hero_banner),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Black.copy(alpha = 0.25f),
                                                MaterialTheme.colorScheme.surfaceContainer
                                            )
                                        )
                                    )
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "1-Tap Creator Pipeline",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Idea -> Script -> Teleprompter -> Cut -> Cover",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                IconButton(
                                    onClick = { showGenerator = !showGenerator },
                                    modifier = Modifier.testTag("toggle_generator_button")
                                ) {
                                    Icon(
                                        imageVector = if (showGenerator) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = "Toggle AI pack generator",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = showGenerator) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    SegmentedButton(
                                        selected = generatorMode == 0,
                                        onClick = { generatorMode = 0 },
                                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                                        icon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Lightbulb,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        modifier = Modifier.testTag("mode_idea_lab")
                                    ) {
                                        Text("1. Idea Lab")
                                    }
                                    SegmentedButton(
                                        selected = generatorMode == 1,
                                        onClick = { generatorMode = 1 },
                                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                                        icon = {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        modifier = Modifier.testTag("mode_full_pack")
                                    ) {
                                        Text("2. Full Pack")
                                    }
                                }

                                if (generatorMode == 0) {
                                    // Step 1: AI Idea & Topic Lab
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Step 1 AI Provider",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        ActiveAiProviderPill(
                                            step = AiWorkflowStep.IDEA_GEN,
                                            config = stepConfigs[AiWorkflowStep.IDEA_GEN],
                                            onClick = { onOpenStepApiSettings(AiWorkflowStep.IDEA_GEN) }
                                        )
                                    }

                                    OutlinedTextField(
                                        value = ideaNicheInput,
                                        onValueChange = { ideaNicheInput = it },
                                        label = { Text("Your niche or topic area") },
                                        placeholder = { Text("e.g. Smartphone photography, E-commerce, Tech tips") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("idea_niche_input")
                                    )

                                    OutlinedTextField(
                                        value = ideaAudienceInput,
                                        onValueChange = { ideaAudienceInput = it },
                                        label = { Text("Target audience (optional)") },
                                        placeholder = { Text("e.g. Moroccan small business owners") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    OptionChipGroup(
                                        label = "Platform",
                                        options = platforms,
                                        selected = selectedPlatform,
                                        onSelect = { selectedPlatform = it }
                                    )

                                    OptionChipGroup(
                                        label = "Language",
                                        options = languages,
                                        selected = selectedLanguage,
                                        onSelect = { selectedLanguage = it }
                                    )

                                    if (ideaGenState is IdeaGenState.Error) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.errorContainer,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = ideaGenState.message,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                TextButton(onClick = onDismissIdeaError) {
                                                    Text("Dismiss")
                                                }
                                            }
                                        }
                                    }

                                    val isGeneratingIdeas = ideaGenState is IdeaGenState.Loading
                                    Button(
                                        onClick = {
                                            onGenerateIdeas(
                                                ideaNicheInput,
                                                ideaAudienceInput,
                                                selectedPlatform,
                                                selectedLanguage
                                            )
                                        },
                                        enabled = !isGeneratingIdeas && ideaNicheInput.isNotBlank(),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.secondary
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("generate_ideas_button")
                                    ) {
                                        if (isGeneratingIdeas) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                color = MaterialTheme.colorScheme.onSecondary,
                                                strokeWidth = 2.dp
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text("Brainstorming viral ideas...")
                                        } else {
                                            Icon(Icons.Rounded.Lightbulb, contentDescription = null)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = stringResource(R.string.action_generate_ideas),
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    if (ideaGenState is IdeaGenState.Success) {
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Text(
                                                text = "Pick an idea to turn into a Full Pack",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                            ideaGenState.ideas.forEachIndexed { idx, idea ->
                                                ContentIdeaCard(
                                                    index = idx,
                                                    idea = idea,
                                                    onUseIdea = {
                                                        topicInput = "${idea.title} — ${idea.hookPreview}"
                                                        if (idea.estimatedDuration in durations) {
                                                            selectedDuration = idea.estimatedDuration
                                                        }
                                                        generatorMode = 1
                                                    }
                                                )
                                            }
                                        }
                                    }
                                } else {
                                    // Step 2: AI Full Production Pack (Hooks + Script + Shot List)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Step 2 AI Provider",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        ActiveAiProviderPill(
                                            step = AiWorkflowStep.SCRIPT_HOOKS,
                                            config = stepConfigs[AiWorkflowStep.SCRIPT_HOOKS],
                                            onClick = { onOpenStepApiSettings(AiWorkflowStep.SCRIPT_HOOKS) }
                                        )
                                    }

                                    OutlinedTextField(
                                        value = topicInput,
                                        onValueChange = { topicInput = it },
                                        label = { Text("What are you creating today?") },
                                        placeholder = { Text("e.g. How to edit Reels 5x faster with one app") },
                                        minLines = 2,
                                        maxLines = 4,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("topic_input")
                                    )

                                    OptionChipGroup(
                                        label = "Platform",
                                        options = platforms,
                                        selected = selectedPlatform,
                                        onSelect = { selectedPlatform = it }
                                    )

                                    OptionChipGroup(
                                        label = "Language",
                                        options = languages,
                                        selected = selectedLanguage,
                                        onSelect = { selectedLanguage = it }
                                    )

                                    OptionChipGroup(
                                        label = "Style & Duration",
                                        options = tones,
                                        selected = selectedTone,
                                        onSelect = { selectedTone = it }
                                    )

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.horizontalScroll(rememberScrollState())
                                    ) {
                                        durations.forEach { dur ->
                                            FilterChip(
                                                selected = selectedDuration == dur,
                                                onClick = { selectedDuration = dur },
                                                label = { Text(dur, style = MaterialTheme.typography.labelMedium) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                    selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                                )
                                            )
                                        }
                                    }

                                    if (aiTaskState is AiTaskState.Error) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.errorContainer,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = aiTaskState.message,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                TextButton(onClick = onDismissAiError) {
                                                    Text("Dismiss")
                                                }
                                            }
                                        }
                                    }

                                    val isGenerating = aiTaskState is AiTaskState.Loading
                                    Button(
                                        onClick = {
                                            onGeneratePack(
                                                topicInput,
                                                selectedPlatform,
                                                selectedTone,
                                                selectedDuration,
                                                selectedLanguage
                                            )
                                            topicInput = ""
                                        },
                                        enabled = !isGenerating && topicInput.isNotBlank(),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp)
                                            .testTag("generate_pack_button")
                                    ) {
                                        if (isGenerating) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                strokeWidth = 2.dp
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Text((aiTaskState as AiTaskState.Loading).label)
                                        } else {
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = stringResource(R.string.action_generate_pack),
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. Search & Status Filter Bar
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Your Studio Projects",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (!showGenerator) {
                            TextButton(onClick = { showGenerator = true }) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(stringResource(R.string.action_new_pack))
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search projects, hooks, topics...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("project_search_input")
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        FilterChip(
                            selected = statusFilter == null,
                            onClick = { statusFilter = null },
                            label = { Text("All") }
                        )
                        ProjectStatus.entries.forEach { st ->
                            FilterChip(
                                selected = statusFilter == st.name,
                                onClick = {
                                    statusFilter = if (statusFilter == st.name) null else st.name
                                },
                                label = { Text(st.label) }
                            )
                        }
                    }
                }
            }

            // 3. Projects List / Loading / Error / Empty State
            when (projectsState) {
                is ProjectsUiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }

                is ProjectsUiState.Error -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = projectsState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }

                is ProjectsUiState.Success -> {
                    val filtered = projectsState.projects.filter { proj ->
                        val matchesStatus = statusFilter == null || proj.status == statusFilter
                        val q = searchQuery.trim()
                        val matchesQuery = q.isEmpty() ||
                            proj.title.contains(q, ignoreCase = true) ||
                            proj.topic.contains(q, ignoreCase = true) ||
                            proj.selectedHook.contains(q, ignoreCase = true)
                        matchesStatus && matchesQuery
                    }

                    if (filtered.isEmpty()) {
                        item {
                            EmptyStudioState(
                                hasAnyProjects = projectsState.projects.isNotEmpty(),
                                onStartPack = { showGenerator = true }
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { project ->
                            ProjectStudioCard(
                                project = project,
                                isSelected = project.id == selectedProjectId,
                                onSelect = { onSelectProject(project.id) },
                                onOpenScript = { onOpenTabForProject(project.id, 1) },
                                onOpenMontage = { onOpenTabForProject(project.id, 2) },
                                onOpenCover = { onOpenTabForProject(project.id, 3) },
                                onRequestDelete = { pendingDeleteId = project.id }
                            )
                        }
                    }
                }
            }
        }
    }

    if (pendingDeleteId != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text("Delete project?") },
            text = { Text("This removes the script, hooks, shot list, and checklist from your studio.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteId?.let(onDeleteProject)
                        pendingDeleteId = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ContentIdeaCard(
    index: Int,
    idea: ContentIdea,
    onUseIdea: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                shape = RoundedCornerShape(14.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#${index + 1} · ${idea.title}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = idea.estimatedDuration,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            if (idea.angle.isNotBlank()) {
                Text(
                    text = "Angle: ${idea.angle}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (idea.hookPreview.isNotBlank()) {
                Text(
                    text = "\"${idea.hookPreview}\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (idea.whyItWorks.isNotBlank()) {
                Text(
                    text = idea.whyItWorks,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedButton(
                onClick = onUseIdea,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("use_idea_button_$index")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Turn into Full Pack")
            }
        }
    }
}

@Composable
private fun OptionChipGroup(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            options.forEach { opt ->
                FilterChip(
                    selected = selected == opt,
                    onClick = { onSelect(opt) },
                    label = { Text(opt, style = MaterialTheme.typography.bodySmall) }
                )
            }
        }
    }
}

@Composable
private fun ProjectStudioCard(
    project: ContentProject,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onOpenScript: () -> Unit,
    onOpenMontage: () -> Unit,
    onOpenCover: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val completed = project.completedStepsCount()
    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(18.dp)
            )
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onSelect)
            .testTag("project_card_${project.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = project.platform,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "${project.targetDuration} · ${project.parsedStatus.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Active project",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = project.title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(onClick = onRequestDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete project",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (project.selectedHook.isNotBlank()) {
                Text(
                    text = "Hook: \"${project.selectedHook}\"",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.tertiary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Pipeline Progress",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$completed/5 steps",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                LinearProgressIndicator(
                    progress = { completed / 5f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickJumpButton(
                    icon = Icons.Rounded.Description,
                    label = "Script",
                    onClick = onOpenScript,
                    modifier = Modifier.weight(1f)
                )
                QuickJumpButton(
                    icon = Icons.Rounded.ContentCut,
                    label = "Montage",
                    onClick = onOpenMontage,
                    modifier = Modifier.weight(1f)
                )
                QuickJumpButton(
                    icon = Icons.Rounded.Image,
                    label = "Cover",
                    onClick = onOpenCover,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun QuickJumpButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier.height(48.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun EmptyStudioState(
    hasAnyProjects: Boolean,
    onStartPack: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_projects),
                contentDescription = stringResource(R.string.cd_empty_projects),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Text(
                text = if (hasAnyProjects) "No matching projects" else "Your studio is ready",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = if (hasAnyProjects) {
                    "Try clearing your search or status filter."
                } else {
                    "Type any idea above to generate your hooks, teleprompter script, shot list, montage notes, and cover prompt in seconds."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!hasAnyProjects) {
                Button(onClick = onStartPack) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Create First Pack")
                }
            }
        }
    }
}
