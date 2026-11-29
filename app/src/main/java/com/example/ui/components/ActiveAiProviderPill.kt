package com.example.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.settings.AiWorkflowStep
import com.example.data.settings.StepProviderConfig

@Composable
fun ActiveAiProviderPill(
    step: AiWorkflowStep,
    config: StepProviderConfig?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeConfig = config ?: StepProviderConfig(step = step)
    val isCustom = activeConfig.isCustomConfigured
    val label = if (isCustom) {
        "${activeConfig.provider.shortBadge} · ${activeConfig.modelId.ifBlank { activeConfig.provider.defaultModelFor(step) }}"
    } else {
        activeConfig.provider.shortBadge
    }

    AssistChip(
        onClick = onClick,
        leadingIcon = {
            Icon(
                imageVector = if (isCustom) Icons.Rounded.Key else Icons.Rounded.Tune,
                contentDescription = "Configure ${step.title} AI provider",
                modifier = Modifier.size(16.dp)
            )
        },
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        shape = RoundedCornerShape(10.dp),
        colors = AssistChipDefaults.assistChipColors(
            containerColor = if (isCustom) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
            labelColor = if (isCustom) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.primary
            },
            leadingIconContentColor = if (isCustom) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.primary
            }
        ),
        modifier = modifier.testTag("provider_pill_${step.name}")
    )
}
