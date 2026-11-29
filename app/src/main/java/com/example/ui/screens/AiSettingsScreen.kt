package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.settings.AiProvider
import com.example.data.settings.AiWorkflowStep
import com.example.data.settings.StepProviderConfig
import com.example.data.settings.detectProviderFromApiKey
import com.example.data.settings.pickPreferredModel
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
                .widthIn(max = 820.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Security & Organization Header
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Key,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "AI Providers & API Keys per Step",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        Text(
                            text = "Assign a different AI provider & API key to each stage of your workflow—or keep Built-in AI (free, no key needed).",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Keys are encrypted locally on your device via Android Keystore.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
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
                                Text(if (showBulkApply) "Hide Quick Apply" else "Quick Apply Key to All Text Steps")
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
                    }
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
    var selectedProvider by remember { mutableStateOf(AiProvider.OPENAI) }
    var keyInput by remember { mutableStateOf("") }
    var modelInput by remember { mutableStateOf(AiProvider.OPENAI.defaultTextModel) }
    var urlInput by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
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
            Button(
                onClick = { onApply(selectedProvider, keyInput, modelInput, urlInput) },
                enabled = keyInput.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Apply to Text Steps")
            }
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
    onReset: () -> Unit
) {
    val compatibleProviders = remember(step) {
        if (step == AiWorkflowStep.COVER_ART) {
            AiProvider.entries.filter { it.supportsImage }
        } else {
            AiProvider.entries.filter { it.supportsText }
        }
    }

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
        if (detected == null || draftKey == autoFetchedKey) return@LaunchedEffect
        kotlinx.coroutines.delay(800)
        if (detected != draftProvider) draftProvider = detected
        autoFetchedKey = draftKey
        onFetchModels(
            StepProviderConfig(
                step = step,
                provider = detected,
                apiKey = draftKey.trim(),
                modelId = draftModel,
                customBaseUrl = draftBaseUrl
            )
        )
    }

    LaunchedEffect(modelStatus) {
        if (modelStatus is ModelListStatus.Success && draftKey.isNotBlank() && draftKey == autoFetchedKey) {
            val provider = detectedProvider ?: draftProvider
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
    val borderColor = if (isExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isExpanded) 1.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(18.dp)
            )
            .clip(RoundedCornerShape(18.dp))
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
                    color = if (isCustomActive) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${step.stepNumber}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isCustomActive) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            }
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
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = savedConfig.provider.shortBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCustomActive) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Select AI Provider",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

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
                                placeholder = { Text("https://api.deepseek.com/v1") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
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
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = testStatus.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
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
                                color = MaterialTheme.colorScheme.secondary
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
