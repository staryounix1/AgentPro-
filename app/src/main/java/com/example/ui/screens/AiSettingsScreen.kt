package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.settings.AiProvider
import com.example.data.settings.AiWorkflowStep
import com.example.data.settings.FreeProviderSuggestion
import com.example.data.settings.StepProviderConfig
import com.example.data.settings.detectProviderFromApiKey
import com.example.data.settings.freeProviderSuggestionsFor
import com.example.data.settings.pickPreferredModel
import com.example.ui.components.StudioGlassCard
import com.example.ui.components.StudioGradientButton
import com.example.ui.components.StudioSectionHeader
import com.example.ui.components.StudioStatusBadge
import com.example.ui.theme.studioColors
import com.example.ui.viewmodel.AiSettingsViewModel
import com.example.ui.viewmodel.ModelListStatus
import com.example.ui.viewmodel.StepTestStatus

@Composable
fun AiSettingsScreen(
    viewModel: AiSettingsViewModel,
    initialExpandedStep: AiWorkflowStep?,
    onNotify: (String) -> Unit
) {
    val configs by viewModel.configs.collectAsStateWithLifecycle()
    val testStatuses by viewModel.testStatuses.collectAsStateWithLifecycle()
    val modelStatuses by viewModel.modelStatuses.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val studio = MaterialTheme.studioColors

    var expandedStep by rememberSaveable {
        mutableStateOf<AiWorkflowStep?>(initialExpandedStep ?: AiWorkflowStep.IDEA_GEN)
    }
    var showBulkApply by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(initialExpandedStep) {
        if (initialExpandedStep != null) {
            expandedStep = initialExpandedStep
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Security, Gemini Compatibility & Bulk Tools Header
            item {
                StudioGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 22.dp
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StudioSectionHeader(
                            stepCode = "API HUB",
                            title = "AI Providers & Free Keys",
                            subtitle = "Assign any engine per stage or tap a free suggestion",
                            accent = studio.accentSecondary,
                            trailing = {
                                StudioStatusBadge(
                                    text = "KEYSTORE",
                                    color = studio.success
                                )
                            }
                        )

                        // Gemini compatibility info chip
                        Surface(
                            color = studio.accentSecondary.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, studio.accentSecondary.copy(alpha = 0.24f), RoundedCornerShape(12.dp))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Google Gemini API Key works on ALL 5 steps",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = studio.accentSecondary
                                    )
                                    Text(
                                        text = "Use AIza... across Idea Lab, Script, Montage, Cover Art & Caption SEO.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                TextButton(
                                    onClick = {
                                        runCatching {
                                            uriHandler.openUri("https://aistudio.google.com/apikey")
                                        }.onFailure {
                                            onNotify("Could not open Google AI Studio link.")
                                        }
                                    }
                                ) {
                                    Text("Get Key")
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(
                                        Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = "Open Google AI Studio",
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = studio.success,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Keys are encrypted locally on your device via Android Keystore.",
                                style = MaterialTheme.typography.labelSmall,
                                color = studio.success
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { showBulkApply = !showBulkApply }) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (showBulkApply) "Hide Quick Apply" else "Quick Apply Key to Text Steps")
                            }
                            TextButton(
                                onClick = {
                                    viewModel.resetAll()
                                    onNotify("All steps reset to Built-in AI.")
                                }
                            ) {
                                Text("Reset All")
                            }
                        }

                        AnimatedVisibility(visible = showBulkApply) {
                            BulkApplySection(
                                onApply = { provider, key, model, url ->
                                    viewModel.applyToAllTextSteps(provider, key, model, url)
                                    showBulkApply = false
                                    onNotify("Applied ${provider.shortBadge} to Steps 1, 2, 3 & 5.")
                                }
                            )
                        }
                    }
                }
            }

            // 5 Organized Per-Step Cards
            items(AiWorkflowStep.entries, key = { it.name }) { step ->
                val cfg = configs[step] ?: StepProviderConfig(step = step)
                val testStatus = testStatuses[step] ?: StepTestStatus.Idle
                StepApiConfigCard(
                    step = step,
                    savedConfig = cfg,
                    testStatus = testStatus,
                    modelStatus = modelStatuses[step] ?: ModelListStatus.Idle,
                    isExpanded = expandedStep == step,
                    onToggleExpand = {
                        expandedStep = if (expandedStep == step) null else step
                    },
                    onSave = { updated ->
                        viewModel.saveStepConfig(updated)
                        onNotify("${step.title} saved (${updated.provider.shortBadge}).")
                    },
                    onTest = { updated -> viewModel.testStep(updated) },
                    onFetchModels = { updated -> viewModel.fetchModels(updated) },
                    onReset = {
                        viewModel.resetStep(step)
                        onNotify("${step.title} reset to Built-in AI.")
                    },
                    onNotify = onNotify
                )
            }
        }
    }
}

@Composable
private fun BulkApplySection(
    onApply: (AiProvider, String, String, String) -> Unit
) {
    val textProviders = remember { AiProvider.entries.filter { it != AiProvider.BUILTIN_FIREBASE && it.supportsText } }
    var selectedProvider by remember { mutableStateOf(AiProvider.GEMINI_API) }
    var keyInput by remember { mutableStateOf("") }
    var modelInput by remember { mutableStateOf(AiProvider.GEMINI_API.defaultTextModel) }
    var urlInput by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }

    val studio = MaterialTheme.studioColors
    Surface(
        color = studio.subtleSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, studio.hairline, RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Apply one provider key to Idea, Script, Montage & Caption steps:",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                textProviders.forEach { p ->
                    FilterChip(
                        selected = selectedProvider == p,
                        onClick = {
                            selectedProvider = p
                            modelInput = p.defaultTextModel
                        },
                        label = { Text(p.shortBadge) }
                    )
                }
            }
            OutlinedTextField(
                value = keyInput,
                onValueChange = { keyInput = it },
                label = { Text("API Key (${selectedProvider.keyHint})") },
                singleLine = true,
                visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showKey = !showKey }) {
                        Icon(
                            imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = "Toggle key visibility"
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = modelInput,
                onValueChange = { modelInput = it },
                label = { Text("Model ID") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (selectedProvider == AiProvider.CUSTOM_OPENAI) {
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("HTTPS Base URL (e.g. https://api.deepseek.com/v1)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            StudioGradientButton(
                text = "Apply to Text Steps",
                onClick = { onApply(selectedProvider, keyInput, modelInput, urlInput) },
                enabled = keyInput.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun StepApiConfigCard(
    step: AiWorkflowStep,
    savedConfig: StepProviderConfig,
    testStatus: StepTestStatus,
    modelStatus: ModelListStatus,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onSave: (StepProviderConfig) -> Unit,
    onTest: (StepProviderConfig) -> Unit,
    onFetchModels: (StepProviderConfig) -> Unit,
    onReset: () -> Unit,
    onNotify: (String) -> Unit
) {
    val uriHandler = LocalUriHandler.current
    val studio = MaterialTheme.studioColors
    val compatibleProviders = remember(step) {
        if (step == AiWorkflowStep.COVER_ART) {
            AiProvider.entries.filter { it.supportsImage }
        } else {
            AiProvider.entries.filter { it.supportsText }
        }
    }
    val stepSuggestions = remember(step) { freeProviderSuggestionsFor(step) }

    var draftProvider by remember(savedConfig) { mutableStateOf(savedConfig.provider) }
    var draftKey by remember(savedConfig) { mutableStateOf(savedConfig.apiKey) }
    var draftModel by remember(savedConfig) { mutableStateOf(savedConfig.modelId) }
    var draftBaseUrl by remember(savedConfig) { mutableStateOf(savedConfig.customBaseUrl) }
    var showKey by remember { mutableStateOf(false) }

    val detectedProvider = detectProviderFromApiKey(draftKey)
    var autoFetchedKey by remember(savedConfig) { mutableStateOf<String?>(null) }
    var autoSavedKey by remember(savedConfig) { mutableStateOf<String?>(null) }

    LaunchedEffect(draftKey) {
        val detected = detectedProvider
        if (detected == null || detected !in compatibleProviders || draftKey == autoFetchedKey) {
            return@LaunchedEffect
        }
        kotlinx.coroutines.delay(800)
        val modelForDetected = if (detected != draftProvider) {
            draftProvider = detected
            detected.defaultModelFor(step).also { draftModel = it }
        } else {
            draftModel
        }
        autoFetchedKey = draftKey
        onFetchModels(
            StepProviderConfig(
                step = step,
                provider = detected,
                apiKey = draftKey.trim(),
                modelId = modelForDetected,
                customBaseUrl = draftBaseUrl
            )
        )
    }

    LaunchedEffect(modelStatus) {
        if (modelStatus is ModelListStatus.Success && draftKey.isNotBlank() && draftKey == autoFetchedKey) {
            val provider = detectedProvider?.takeIf { it in compatibleProviders } ?: draftProvider
            val chosen = if (draftModel.isNotBlank() && draftModel in modelStatus.models) {
                draftModel
            } else {
                pickPreferredModel(modelStatus.models, provider, step) ?: draftModel
            }
            draftModel = chosen
            if (autoSavedKey != draftKey) {
                autoSavedKey = draftKey
                onSave(
                    StepProviderConfig(
                        step = step,
                        provider = provider,
                        apiKey = draftKey.trim(),
                        modelId = chosen,
                        customBaseUrl = draftBaseUrl
                    )
                )
            }
        }
    }

    val isCustomActive = savedConfig.isCustomConfigured

    StudioGlassCard(
        highlighted = isExpanded,
        accentColor = studio.accentPrimary,
        cornerRadius = 18.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_step_${step.name}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Card Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = if (isCustomActive) studio.success.copy(alpha = 0.14f) else studio.accentPrimary.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .size(38.dp)
                        .border(
                            1.dp,
                            if (isCustomActive) studio.success.copy(alpha = 0.35f) else studio.accentPrimary.copy(alpha = 0.3f),
                            RoundedCornerShape(10.dp)
                        )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "0${step.stepNumber}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isCustomActive) studio.success else studio.accentPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(text = step.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = step.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioStatusBadge(
                            text = savedConfig.provider.shortBadge,
                            color = if (isCustomActive) studio.success else studio.accentSecondary
                        )
                        if (savedConfig.provider.requiresApiKey) {
                            Text(
                                text = savedConfig.maskedKeyPreview(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = "Expand step configuration"
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 4 Step-Specific Free Provider Suggestions with direct website links
                    Surface(
                        color = studio.subtleSurface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, studio.hairline, RoundedCornerShape(14.dp))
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
                                Text(
                                    text = "4 FREE PROVIDERS FOR STEP 0${step.stepNumber}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = studio.warning
                                )
                                Text(
                                    text = "Tap to apply or get key",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            stepSuggestions.forEachIndexed { idx, suggestion ->
                                val isPicked = draftProvider == suggestion.provider &&
                                    draftModel == suggestion.recommendedModel &&
                                    draftBaseUrl == suggestion.customBaseUrl

                                FreeSuggestionTile(
                                    suggestion = suggestion,
                                    isSelected = isPicked,
                                    onApply = {
                                        draftProvider = suggestion.provider
                                        draftModel = suggestion.recommendedModel
                                        draftBaseUrl = suggestion.customBaseUrl
                                        if (!suggestion.provider.requiresApiKey) {
                                            draftKey = ""
                                            onSave(
                                                StepProviderConfig(
                                                    step = step,
                                                    provider = suggestion.provider,
                                                    apiKey = "",
                                                    modelId = suggestion.recommendedModel,
                                                    customBaseUrl = ""
                                                )
                                            )
                                        } else {
                                            onNotify("Selected ${suggestion.title} (${suggestion.recommendedModel}). Paste your key or tap ${suggestion.websiteLabel}.")
                                        }
                                    },
                                    onOpenWebsite = {
                                        runCatching {
                                            uriHandler.openUri(suggestion.websiteUrl)
                                        }.onFailure {
                                            onNotify("Could not open ${suggestion.websiteLabel}")
                                        }
                                    },
                                    applyTag = "apply_suggestion_${step.name}_$idx",
                                    siteTag = "open_provider_site_${step.name}_$idx"
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SELECT AI PROVIDER",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (detectedProvider != null && detectedProvider in compatibleProviders) {
                            StudioStatusBadge(
                                text = "Detected: ${detectedProvider.shortBadge}",
                                color = studio.success
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    ) {
                        compatibleProviders.forEach { provider ->
                            FilterChip(
                                selected = draftProvider == provider,
                                onClick = {
                                    draftProvider = provider
                                    draftModel = provider.defaultModelFor(step)
                                    if (provider != AiProvider.CUSTOM_OPENAI) {
                                        draftBaseUrl = ""
                                    }
                                },
                                label = { Text(provider.shortBadge) }
                            )
                        }
                    }

                    if (draftProvider.requiresApiKey) {
                        OutlinedTextField(
                            value = draftKey,
                            onValueChange = { draftKey = it },
                            label = { Text("${draftProvider.shortBadge} API Key") },
                            placeholder = { Text(draftProvider.keyHint) },
                            singleLine = true,
                            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showKey = !showKey }) {
                                    Icon(
                                        imageVector = if (showKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = "Show or hide API key"
                                    )
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("api_key_input_${step.name}")
                        )

                        OutlinedTextField(
                            value = draftModel,
                            onValueChange = { draftModel = it },
                            label = { Text("Model ID") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (draftProvider == AiProvider.CUSTOM_OPENAI) {
                            OutlinedTextField(
                                value = draftBaseUrl,
                                onValueChange = { draftBaseUrl = it },
                                label = { Text("HTTPS Base URL") },
                                placeholder = { Text("https://api.mistral.ai/v1") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        Surface(
                            color = studio.accentSecondary.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, studio.accentSecondary.copy(alpha = 0.24f), RoundedCornerShape(12.dp))
                        ) {
                            Text(
                                text = "Using ClipAgent's built-in Gemini AI (${draftProvider.defaultModelFor(step)}) — ready to use with zero API key.",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    when (testStatus) {
                        is StepTestStatus.Testing -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Testing provider connection...", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        is StepTestStatus.Success -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = studio.success,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = testStatus.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = studio.success
                                )
                            }
                        }
                        is StepTestStatus.Error -> {
                            Text(
                                text = testStatus.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        StepTestStatus.Idle -> Unit
                    }

                    val pendingConfig = StepProviderConfig(
                        step = step,
                        provider = draftProvider,
                        apiKey = draftKey,
                        modelId = draftModel,
                        customBaseUrl = draftBaseUrl
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onSave(pendingConfig) },
                            enabled = !draftProvider.requiresApiKey || draftKey.isNotBlank(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_step_api_${step.name}")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save")
                        }

                        OutlinedButton(
                            onClick = { onTest(pendingConfig) },
                            enabled = testStatus !is StepTestStatus.Testing &&
                                (!draftProvider.requiresApiKey || draftKey.isNotBlank()),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Test Key")
                        }

                        IconButton(onClick = onReset) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Reset step to built-in")
                        }
                    }

                    OutlinedButton(
                        onClick = { onFetchModels(pendingConfig) },
                        enabled = modelStatus !is ModelListStatus.Loading &&
                            (!draftProvider.requiresApiKey || draftKey.isNotBlank()),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("fetch_models_${step.name}")
                    ) {
                        if (modelStatus is ModelListStatus.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Loading models...")
                        } else {
                            Icon(Icons.Rounded.List, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Fetch Available Models")
                        }
                    }

                    when (modelStatus) {
                        is ModelListStatus.Success -> {
                            Text(
                                text = "${modelStatus.models.size} models found on ${draftProvider.shortBadge} — tap one to use it",
                                style = MaterialTheme.typography.bodySmall,
                                color = studio.accentSecondary
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                modelStatus.models.take(60).forEach { model ->
                                    FilterChip(
                                        selected = draftModel == model,
                                        onClick = { draftModel = model },
                                        label = { Text(model, maxLines = 1) }
                                    )
                                }
                            }
                        }
                        is ModelListStatus.Error -> {
                            Text(
                                text = modelStatus.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        ModelListStatus.Loading, ModelListStatus.Idle -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun FreeSuggestionTile(
    suggestion: FreeProviderSuggestion,
    isSelected: Boolean,
    onApply: () -> Unit,
    onOpenWebsite: () -> Unit,
    applyTag: String,
    siteTag: String
) {
    val studio = MaterialTheme.studioColors
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.surface
            )
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) studio.accentPrimary else studio.hairline,
                shape = shape
            )
            .clickable(onClick = onApply)
            .padding(10.dp)
            .testTag(applyTag),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected suggestion",
                        tint = studio.accentPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = suggestion.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            StudioStatusBadge(
                text = suggestion.freeTierBadge,
                color = studio.success
            )
        }

        Text(
            text = suggestion.whyThisStep,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = suggestion.recommendedModel,
                style = MaterialTheme.typography.labelSmall,
                color = studio.accentSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                onClick = onOpenWebsite,
                color = studio.accentSecondary.copy(alpha = 0.1f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .border(1.dp, studio.accentSecondary.copy(alpha = 0.28f), RoundedCornerShape(8.dp))
                    .testTag(siteTag)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = suggestion.websiteLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = studio.accentSecondary
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "Open ${suggestion.title} website",
                        tint = studio.accentSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}
