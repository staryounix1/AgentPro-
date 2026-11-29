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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.ui.platform.LocalUriHandler
import com.example.R
import com.example.data.model.ContentProject
import com.example.data.model.ProjectStatus
import com.example.data.settings.AiWorkflowStep
import com.example.data.settings.ContentCategory
import com.example.data.settings.ContentIdea
import com.example.data.settings.StepProviderConfig
import com.example.ui.components.ActiveAiProviderPill
import com.example.ui.components.PipelineProgressSegments
import com.example.ui.components.StudioGlassCard
import com.example.ui.components.StudioGradientButton
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.StudioStatusBadge
import com.example.ui.theme.studioColors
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
    onGeneratePack: (topic: String, category: ContentCategory, platform: String, duration: String, language: String) -> Unit,
    onDismissAiError: () -> Unit,
    onSelectProject: (String) -> Unit,
    onOpenTabForProject: (projectId: String, tabIndex: Int) -> Unit,
    onOpenStepApiSettings: (AiWorkflowStep) -> Unit,
    onDeleteProject: (String) -> Unit
) {
    var showGenerator by rememberSaveable { mutableStateOf(true) }
    var generatorMode by rememberSaveable { mutableIntStateOf(0) } // 0 = Stage 1 Viral Radar, 1 = Stage 2 Mega-Prompt
    var ideaNicheInput by rememberSaveable { mutableStateOf("") }
    var ideaAudienceInput by rememberSaveable { mutableStateOf("") }
    var topicInput by rememberSaveable { mutableStateOf("") }
    var selectedPlatform by rememberSaveable { mutableStateOf("TikTok · Instagram · Facebook") }
    var selectedCategory by rememberSaveable { mutableStateOf(ContentCategory.STORY) }
    var selectedDuration by rememberSaveable { mutableStateOf("45s") }
    var selectedLanguage by rememberSaveable { mutableStateOf("Darija / Arabic") }
    var statusFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    val platforms = listOf("TikTok · Instagram · Facebook", "TikTok", "Instagram Reels", "Facebook Reels")
    val durations = listOf("15s", "30s", "45s", "60s")
    val languages = listOf("Darija / Arabic", "English", "French")

    val studio = MaterialTheme.studioColors
    val allProjects = (projectsState as? ProjectsUiState.Success)?.projects.orEmpty()
    val readyProjectsCount = allProjects.count { it.completedStepsCount() == 5 }
    val customEnginesCount = stepConfigs.values.count { it.isCustomConfigured }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Studio Telemetry Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StudioKpiTile(
                        label = "PROJECTS",
                        value = "${allProjects.size}",
                        accent = studio.accentPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    StudioKpiTile(
                        label = "READY TO POST",
                        value = "$readyProjectsCount",
                        accent = studio.success,
                        modifier = Modifier.weight(1f)
                    )
                    StudioKpiTile(
                        label = "AI ENGINES",
                        value = if (customEnginesCount > 0) "$customEnginesCount Custom" else "Built-in",
                        accent = studio.accentSecondary,
                        onClick = { onOpenStepApiSettings(AiWorkflowStep.IDEA_GEN) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 2. Hero AI Command Center
            item {
                StudioGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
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
                                            Color.Black.copy(alpha = 0.14f),
                                            Color(0xFF0F172A).copy(alpha = 0.86f)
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
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                StudioStatusBadge(
                                    text = "1-TAP CREATOR PIPELINE",
                                    color = Color(0xFF5EEAD4),
                                    pulsing = true
                                )
                                Text(
                                    text = "AI Production Command",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = "Idea · Script · Teleprompter · Cut · Cover",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                            Surface(
                                color = Color(0xFF0F172A).copy(alpha = 0.65f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                            ) {
                                IconButton(
                                    onClick = { showGenerator = !showGenerator },
                                    modifier = Modifier.testTag("toggle_generator_button")
                                ) {
                                    Icon(
                                        imageVector = if (showGenerator) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = "Toggle AI pack generator",
                                        tint = Color.White
                                    )
                                }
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
                                            imageVector = Icons.Rounded.Public,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    modifier = Modifier.testTag("mode_idea_lab")
                                ) {
                                    Text("1. Viral Search")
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
                                    Text("2. Mega-Prompt")
                                }
                            }

                            if (generatorMode == 0) {
                                // Stage 1: Global Viral Trend Search (FB · TikTok · Instagram ONLY)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "STAGE 01 · FB · TIKTOK · IG VIRAL SEARCH",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = studio.accentSecondary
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
                                    label = { Text("Enter keyword or idea to scan trends") },
                                    placeholder = { Text("e.g. AI tools, Mystery story, Morocco travel, Anime") },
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
                                    placeholder = { Text("e.g. Arab youth, global creators") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                OptionChipGroup(
                                    label = "Social Scope (FB · TikTok · Instagram Only)",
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
                                StudioGradientButton(
                                    text = "Search 5 Viral Ideas (FB · TikTok · IG)",
                                    icon = Icons.Rounded.Public,
                                    onClick = {
                                        onGenerateIdeas(
                                            ideaNicheInput,
                                            ideaAudienceInput,
                                            selectedPlatform,
                                            selectedLanguage
                                        )
                                    },
                                    enabled = ideaNicheInput.isNotBlank(),
                                    isLoading = isGeneratingIdeas,
                                    loadingLabel = "Searching viral trends on FB, TikTok & IG...",
                                    gradientColors = listOf(studio.secondaryGradientStart, studio.secondaryGradientEnd),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("generate_ideas_button")
                                )

                                if (ideaGenState is IdeaGenState.Success) {
                                    val uriHandler = LocalUriHandler.current
                                    val combinedSources = ideaGenState.ideas.flatMap { it.sources }.distinctBy { it.url }
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            text = "5 Global Viral Ideas (FB · TikTok · Instagram)",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = studio.accentSecondary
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
                                                    val lower = "${idea.angle} ${idea.title}".lowercase()
                                                    selectedCategory = when {
                                                        lower.contains("cartoon") || lower.contains("anime") || lower.contains("كرتون") -> ContentCategory.CARTOON
                                                        lower.contains("series") || lower.contains("episode") || lower.contains("مسلسل") -> ContentCategory.SERIES
                                                        lower.contains("fact") || lower.contains("info") || lower.contains("history") || lower.contains("معلومات") -> ContentCategory.FACTS
                                                        else -> ContentCategory.STORY
                                                    }
                                                    generatorMode = 1
                                                }
                                            )
                                        }
                                        if (combinedSources.isNotEmpty()) {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(
                                                    text = "GOOGLE SEARCH GROUNDING SOURCES",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                                ) {
                                                    combinedSources.forEach { src ->
                                                        FilterChip(
                                                            selected = false,
                                                            onClick = { runCatching { uriHandler.openUri(src.url) } },
                                                            leadingIcon = {
                                                                Icon(
                                                                    Icons.Rounded.OpenInNew,
                                                                    contentDescription = null,
                                                                    modifier = Modifier.size(14.dp)
                                                                )
                                                            },
                                                            label = {
                                                                Text(
                                                                    text = src.title.take(28),
                                                                    style = MaterialTheme.typography.labelSmall,
                                                                    maxLines = 1
                                                                )
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                // Stage 2: Category Mega-Prompt Studio (Story / Facts / Series / Cartoon)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "STAGE 02 · CATEGORY MEGA-PROMPT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = studio.accentPrimary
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
                                    label = { Text("Selected viral idea or custom concept") },
                                    placeholder = { Text("e.g. A forgotten door under a Marrakech riad") },
                                    minLines = 2,
                                    maxLines = 4,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("topic_input")
                                )

                                // 4 Genre Mega-Prompt Selector: Story / Facts / Series / Cartoon
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "MEGA-PROMPT CATEGORY (قصة · معلومات · مسلسل · كرتون)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.horizontalScroll(rememberScrollState())
                                    ) {
                                        ContentCategory.entries.forEach { cat ->
                                            FilterChip(
                                                selected = selectedCategory == cat,
                                                onClick = { selectedCategory = cat },
                                                label = {
                                                    Text(
                                                        text = "${cat.arabicLabel} · ${cat.shortLabel}",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                                ),
                                                modifier = Modifier.testTag("category_${cat.name.lowercase()}")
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
                                        Text(
                                            text = "2026 Mega-Prompt Blueprint: ${selectedCategory.blueprintSummary}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = studio.accentSecondary,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                }

                                OptionChipGroup(
                                    label = "Target Social Platform",
                                    options = platforms,
                                    selected = selectedPlatform,
                                    onSelect = { selectedPlatform = it }
                                )

                                OptionChipGroup(
                                    label = "Script & Voice Language",
                                    options = languages,
                                    selected = selectedLanguage,
                                    onSelect = { selectedLanguage = it }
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
                                StudioGradientButton(
                                    text = "Generate Images + Script + Motion Prompts",
                                    icon = Icons.Rounded.AutoAwesome,
                                    onClick = {
                                        onGeneratePack(
                                            topicInput,
                                            selectedCategory,
                                            selectedPlatform,
                                            selectedDuration,
                                            selectedLanguage
                                        )
                                        topicInput = ""
                                    },
                                    enabled = topicInput.isNotBlank(),
                                    isLoading = isGenerating,
                                    loadingLabel = (aiTaskState as? AiTaskState.Loading)?.label ?: "Running Mega-Prompt...",
                                    gradientColors = listOf(studio.buttonGradientStart, studio.buttonGradientEnd),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("generate_pack_button")
                                )
                            }
                        }
                    }
                }
            }

            // 3. Projects Workspace Header, Search & Filters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    StudioSectionHeader(
                        stepCode = "WORKSPACE",
                        title = "Your Studio Projects",
                        subtitle = "${allProjects.size} total · $readyProjectsCount ready to publish",
                        accent = studio.accentPrimary,
                        trailing = if (!showGenerator) {
                            {
                                TextButton(onClick = { showGenerator = true }) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(stringResource(R.string.action_new_pack))
                                }
                            }
                        } else null
                    )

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

            // 4. Projects List / Loading / Error / Empty State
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
                        StudioGlassCard(
                            highlighted = true,
                            accentColor = MaterialTheme.colorScheme.error,
                            containerColor = MaterialTheme.colorScheme.errorContainer,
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
private fun StudioKpiTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    StudioGlassCard(
        modifier = modifier,
        cornerRadius = 16.dp,
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ContentIdeaCard(
    index: Int,
    idea: ContentIdea,
    onUseIdea: () -> Unit
) {
    val studio = MaterialTheme.studioColors
    StudioGlassCard(
        containerColor = studio.subtleSurface,
        cornerRadius = 16.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = studio.accentSecondary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(7.dp)
                    ) {
                        Text(
                            text = "0${index + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = studio.accentSecondary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = idea.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                StudioStatusBadge(
                    text = "${idea.sourcePlatform} · ${idea.estimatedDuration}",
                    color = when {
                        idea.sourcePlatform.contains("Instagram", ignoreCase = true) -> studio.highlight
                        idea.sourcePlatform.contains("Facebook", ignoreCase = true) -> studio.accentPrimary
                        else -> studio.warning
                    }
                )
            }

            if (idea.trendSignal.isNotBlank()) {
                Text(
                    text = "VIRAL SIGNAL · ${idea.trendSignal}",
                    style = MaterialTheme.typography.labelSmall,
                    color = studio.success
                )
            }

            if (idea.angle.isNotBlank()) {
                Text(
                    text = "ANGLE · ${idea.angle}",
                    style = MaterialTheme.typography.labelSmall,
                    color = studio.accentPrimary
                )
            }

            if (idea.hookPreview.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(22.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(studio.warning)
                    )
                    Text(
                        text = "\"${idea.hookPreview}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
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
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("use_idea_button_$index")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Send to Stage 2 · Mega-Prompt")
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
    val studio = MaterialTheme.studioColors
    val completed = project.completedStepsCount()
    val statusColor = when (project.parsedStatus) {
        ProjectStatus.READY -> studio.success
        ProjectStatus.EDITED -> studio.accentSecondary
        ProjectStatus.FILMED -> studio.warning
        ProjectStatus.SCRIPTED -> studio.accentPrimary
        ProjectStatus.IDEA -> studio.accentSecondary
    }

    StudioGlassCard(
        highlighted = isSelected,
        accentColor = studio.accentPrimary,
        cornerRadius = 20.dp,
        onClick = onSelect,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("project_card_${project.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                            shape = RoundedCornerShape(7.dp)
                        ) {
                            Text(
                                text = project.platform,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        StudioStatusBadge(
                            text = "${project.targetDuration} · ${project.parsedStatus.label}",
                            color = statusColor
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Active project",
                                tint = studio.accentPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(studio.subtleSurface)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(24.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(studio.warning)
                    )
                    Text(
                        text = "\"${project.selectedHook}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "PRODUCTION PIPELINE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "$completed/5 DONE",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (completed == 5) studio.success else studio.accentSecondary
                    )
                }
                PipelineProgressSegments(completedSteps = completed)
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
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studio = MaterialTheme.studioColors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = studio.subtleSurface,
        modifier = modifier
            .height(48.dp)
            .border(1.dp, studio.hairline, RoundedCornerShape(12.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = studio.accentPrimary,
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
    StudioGlassCard(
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
                    .height(158.dp)
                    .clip(RoundedCornerShape(16.dp))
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
                StudioGradientButton(
                    text = "Create First Pack",
                    icon = Icons.Rounded.AutoAwesome,
                    onClick = onStartPack,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
