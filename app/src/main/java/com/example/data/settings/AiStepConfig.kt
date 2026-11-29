package com.example.data.settings

enum class AiWorkflowStep(
    val stepNumber: Int,
    val title: String,
    val subtitle: String
) {
    IDEA_GEN(
        stepNumber = 1,
        title = "Idea & Topic Lab",
        subtitle = "Brainstorm viral video ideas & content angles"
    ),
    SCRIPT_HOOKS(
        stepNumber = 2,
        title = "Hooks, Script & Shot List",
        subtitle = "Write 3-sec hooks, teleprompter script & rewrites"
    ),
    MONTAGE_CUT(
        stepNumber = 3,
        title = "Montage & Cut Assistant",
        subtitle = "Plan cut timestamps, speed ramps & SFX cues"
    ),
    COVER_ART(
        stepNumber = 4,
        title = "Cover & Thumbnail Studio",
        subtitle = "Generate 9:16, 16:9 & 1:1 cover artwork"
    ),
    CAPTION_SEO(
        stepNumber = 5,
        title = "Caption & Hashtags",
        subtitle = "Optimize social captions, CTA & viral hashtags"
    )
}

enum class AiProvider(
    val displayName: String,
    val shortBadge: String,
    val requiresApiKey: Boolean,
    val supportsText: Boolean,
    val supportsImage: Boolean,
    val defaultTextModel: String,
    val defaultImageModel: String,
    val keyHint: String
) {
    BUILTIN_FIREBASE(
        displayName = "ClipAgent Built-in (Free)",
        shortBadge = "Built-in AI",
        requiresApiKey = false,
        supportsText = true,
        supportsImage = true,
        defaultTextModel = "gemini-3.8-flash",
        defaultImageModel = "gemini-nano-banana-2.1",
        keyHint = "No API key needed"
    ),
    OPENAI(
        displayName = "OpenAI",
        shortBadge = "OpenAI",
        requiresApiKey = true,
        supportsText = true,
        supportsImage = true,
        defaultTextModel = "gpt-4o-mini",
        defaultImageModel = "gpt-image-1",
        keyHint = "sk-..."
    ),
    ANTHROPIC(
        displayName = "Anthropic Claude",
        shortBadge = "Claude",
        requiresApiKey = true,
        supportsText = true,
        supportsImage = false,
        defaultTextModel = "claude-sonnet-4-20250514",
        defaultImageModel = "",
        keyHint = "sk-ant-..."
    ),
    GROQ(
        displayName = "Groq (Ultra-Fast)",
        shortBadge = "Groq",
        requiresApiKey = true,
        supportsText = true,
        supportsImage = false,
        defaultTextModel = "llama-3.3-70b-versatile",
        defaultImageModel = "",
        keyHint = "gsk_..."
    ),
    OPENROUTER(
        displayName = "OpenRouter",
        shortBadge = "OpenRouter",
        requiresApiKey = true,
        supportsText = true,
        supportsImage = false,
        defaultTextModel = "google/gemini-2.5-flash",
        defaultImageModel = "",
        keyHint = "sk-or-..."
    ),
    GEMINI_API(
        displayName = "Google Gemini (Custom Key)",
        shortBadge = "Gemini Key",
        requiresApiKey = true,
        supportsText = true,
        supportsImage = true,
        defaultTextModel = "gemini-2.5-flash",
        defaultImageModel = "imagen-3.0-generate-002",
        keyHint = "AIza..."
    ),
    CUSTOM_OPENAI(
        displayName = "Custom OpenAI-Compatible",
        shortBadge = "Custom API",
        requiresApiKey = true,
        supportsText = true,
        supportsImage = false,
        defaultTextModel = "deepseek-chat",
        defaultImageModel = "",
        keyHint = "Bearer API key"
    );

    fun defaultModelFor(step: AiWorkflowStep): String =
        if (step == AiWorkflowStep.COVER_ART) defaultImageModel.ifBlank { defaultTextModel } else defaultTextModel
}

data class StepProviderConfig(
    val step: AiWorkflowStep,
    val provider: AiProvider = AiProvider.BUILTIN_FIREBASE,
    val apiKey: String = "",
    val modelId: String = provider.defaultModelFor(step),
    val customBaseUrl: String = ""
) {
    val isCustomConfigured: Boolean
        get() = provider != AiProvider.BUILTIN_FIREBASE && apiKey.isNotBlank()

    fun maskedKeyPreview(): String {
        val trimmed = apiKey.trim()
        if (trimmed.isEmpty()) return "No key set"
        return if (trimmed.length <= 8) "••••" else "${trimmed.take(4)}••••${trimmed.takeLast(4)}"
    }
}

data class ContentIdea(
    val title: String,
    val hookPreview: String,
    val angle: String,
    val whyItWorks: String,
    val estimatedDuration: String
)

/** Recognises the provider from an API key prefix so the app can configure itself. */
fun detectProviderFromApiKey(apiKey: String): AiProvider? {
    val key = apiKey.trim()
    if (key.length < 20 || key.any { it.isWhitespace() }) return null
    return when {
        key.startsWith("sk-ant-") -> AiProvider.ANTHROPIC
        key.startsWith("sk-or-v1-") -> AiProvider.OPENROUTER
        key.startsWith("gsk_") -> AiProvider.GROQ
        key.startsWith("AIza") -> AiProvider.GEMINI_API
        key.startsWith("sk-proj-") || key.startsWith("sk-svcacct-") || key.startsWith("sk-") ->
            AiProvider.OPENAI
        else -> null
    }
}

/** Picks a sensible default model out of a fetched list for the given provider. */
fun pickPreferredModel(models: List<String>, provider: AiProvider, step: AiWorkflowStep): String? {
    if (models.isEmpty()) return null
    val preferred = provider.defaultModelFor(step)
    if (models.any { it == preferred }) return preferred
    val hints = listOf("flash", "mini", "sonnet", "gpt-4", "claude-3", "gemini")
    hints.forEach { hint ->
        models.firstOrNull { it.contains(hint, ignoreCase = true) }?.let { return it }
    }
    return models.first()
}
