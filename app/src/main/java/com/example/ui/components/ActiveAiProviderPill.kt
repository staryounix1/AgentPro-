package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.settings.AiWorkflowStep
import com.example.data.settings.StepProviderConfig
import com.example.ui.theme.studioColors

@Composable
fun ActiveAiProviderPill(
    step: AiWorkflowStep,
    config: StepProviderConfig?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val studio = MaterialTheme.studioColors
    val activeConfig = config ?: StepProviderConfig(step = step)
    val isCustom = activeConfig.isCustomConfigured
    val accent = if (isCustom) studio.success else studio.accentSecondary
    val label = if (isCustom) {
        "${activeConfig.provider.shortBadge} · ${activeConfig.modelId.ifBlank { activeConfig.provider.defaultModelFor(step) }}"
    } else {
        activeConfig.provider.shortBadge
    }

    val shape = RoundedCornerShape(999.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .heightIn(min = 34.dp)
            .clip(shape)
            .background(if (isCustom) studio.success.copy(alpha = 0.11f) else studio.subtleSurface)
            .border(
                width = 1.dp,
                color = if (isCustom) studio.success.copy(alpha = 0.32f) else studio.hairline,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("provider_pill_${step.name}")
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(accent)
        )
        Icon(
            imageVector = if (isCustom) Icons.Rounded.Key else Icons.Rounded.Tune,
            contentDescription = "Configure ${step.title} AI provider",
            tint = accent,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
