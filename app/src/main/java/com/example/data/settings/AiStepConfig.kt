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
    GEMINI_API(
        displayName = "Google Gemini (Custom Key)",
        shortBadge = "Gemini Key",
        requiresApiKey = true,
        supportsText = true,
        supportsImage = true,
        defaultTextModel = "gemini-2.5-flash",
        defaultImageModel = "gemini-2.0-flash-preview-image-generation",
        keyHint = "AIza..."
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
    HUGGINGFACE(
        displayName = "Hugging Face (Free Tier)",
        shortBadge = "HuggingFace",
        requiresApiKey = true,
        supportsText = true,
        supportsImage = true,
        defaultTextModel = "Qwen/Qwen2.5-72B-Instruct",
        defaultImageModel = "black-forest-labs/FLUX.1-schnell",
        keyHint = "hf_..."
    ),
    TOGETHER(
        displayName = "Together AI (Free Tier)",
        shortBadge = "Together AI",
        requiresApiKey = true,
        supportsText = true,
        supportsImage = true,
        defaultTextModel = "meta-llama/Llama-3.3-70B-Instruct-Turbo-Free",
        defaultImageModel = "black-forest-labs/FLUX.1-schnell-Free",
        keyHint = "tgp_v1_..."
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

enum class ContentCategory(
    val shortLabel: String,
    val arabicLabel: String,
    val englishTitle: String,
    val blueprintSummary: String,
    val recommendedAspectHint: String
) {
    STORY(
        shortLabel = "Story",
        arabicLabel = "قصة",
        englishTitle = "Cinematic Storytelling",
        blueprintSummary = "3-act hook & twist + shallow-DOF visuals + 6-layer I2V micro-expression & dolly motion",
        recommendedAspectHint = "9:16 Vertical Drama"
    ),
    FACTS(
        shortLabel = "Facts",
        arabicLabel = "معلومات",
        englishTitle = "Viral Info & Documentary",
        blueprintSummary = "Pattern-interrupt hook + visual proof B-roll + editorial parallax & spotlight motion",
        recommendedAspectHint = "9:16 Edutainment"
    ),
    SERIES(
        shortLabel = "Series",
        arabicLabel = "مسلسل",
        englishTitle = "Episodic Mini-Series",
        blueprintSummary = "Locked Character Anchor Bible across all scenes + dramatic cliffhanger + orbit/crash-zoom motion",
        recommendedAspectHint = "9:16 Episodic Drama"
    ),
    CARTOON(
        shortLabel = "Cartoon",
        arabicLabel = "كرتون",
        englishTitle = "Stylized 3D/Anime Cartoon",
        blueprintSummary = "Locked stylized animation Bible + expressive squash-and-stretch + dynamic whip-pan motion",
        recommendedAspectHint = "9:16 Stylized Animation"
    );

    companion object {
        fun fromRaw(raw: String?): ContentCategory {
            if (raw.isNullOrBlank()) return STORY
            return entries.firstOrNull {
                it.name.equals(raw, ignoreCase = true) ||
                    it.shortLabel.equals(raw, ignoreCase = true) ||
                    it.arabicLabel == raw ||
                    it.englishTitle.equals(raw, ignoreCase = true)
            } ?: STORY
        }
    }
}

data class GroundingSource(
    val title: String,
    val url: String
)

data class ContentIdea(
    val title: String,
    val hookPreview: String,
    val angle: String,
    val whyItWorks: String,
    val estimatedDuration: String,
    val sourcePlatform: String = "TikTok",
    val trendSignal: String = "",
    val sources: List<GroundingSource> = emptyList()
)

data class FreeProviderSuggestion(
    val title: String,
    val provider: AiProvider,
    val recommendedModel: String,
    val customBaseUrl: String = "",
    val freeTierBadge: String,
    val whyThisStep: String,
    val websiteUrl: String,
    val websiteLabel: String
)

/**
 * Returns 4 tailored free-tier provider suggestions specifically chosen for the given workflow step,
 * each with a direct link to the provider's API key portal.
 */
fun freeProviderSuggestionsFor(step: AiWorkflowStep): List<FreeProviderSuggestion> = when (step) {
    AiWorkflowStep.IDEA_GEN -> listOf(
        FreeProviderSuggestion(
            title = "ClipAgent Built-in AI",
            provider = AiProvider.BUILTIN_FIREBASE,
            recommendedModel = "gemini-3.8-flash",
            freeTierBadge = "FREE · NO KEY",
            whyThisStep = "Ready immediately for viral niche brainstorming & JSON idea packs.",
            websiteUrl = "https://aistudio.google.com/apikey",
            websiteLabel = "aistudio.google.com"
        ),
        FreeProviderSuggestion(
            title = "Groq Cloud",
            provider = AiProvider.GROQ,
            recommendedModel = "llama-3.3-70b-versatile",
            freeTierBadge = "FREE TIER · FAST",
            whyThisStep = "Sub-second idea bursts with generous free developer limits.",
            websiteUrl = "https://console.groq.com/keys",
            websiteLabel = "console.groq.com"
        ),
        FreeProviderSuggestion(
            title = "Google Gemini API",
            provider = AiProvider.GEMINI_API,
            recommendedModel = "gemini-2.5-flash",
            freeTierBadge = "FREE AI STUDIO",
            whyThisStep = "Top-tier Darija, Arabic, French & English trend ideation.",
            websiteUrl = "https://aistudio.google.com/apikey",
            websiteLabel = "aistudio.google.com"
        ),
        FreeProviderSuggestion(
            title = "Cerebras Inference",
            provider = AiProvider.CUSTOM_OPENAI,
            recommendedModel = "llama-3.3-70b",
            customBaseUrl = "https://api.cerebras.ai/v1",
            freeTierBadge = "FREE TIER · INSTANT",
            whyThisStep = "Instant token throughput for brainstorming 5+ angles at once.",
            websiteUrl = "https://cloud.cerebras.ai/",
            websiteLabel = "cloud.cerebras.ai"
        )
    )

    AiWorkflowStep.SCRIPT_HOOKS -> listOf(
        FreeProviderSuggestion(
            title = "Google Gemini API",
            provider = AiProvider.GEMINI_API,
            recommendedModel = "gemini-2.5-flash",
            freeTierBadge = "FREE AI STUDIO",
            whyThisStep = "Natural spoken Darija, Arabic, FR & EN teleprompter scripts.",
            websiteUrl = "https://aistudio.google.com/apikey",
            websiteLabel = "aistudio.google.com"
        ),
        FreeProviderSuggestion(
            title = "OpenRouter (:free)",
            provider = AiProvider.OPENROUTER,
            recommendedModel = "deepseek/deepseek-chat-v3-0324:free",
            freeTierBadge = "FREE MODELS",
            whyThisStep = "Strong 3-second viral hooks & high-retention storytelling.",
            websiteUrl = "https://openrouter.ai/keys",
            websiteLabel = "openrouter.ai"
        ),
        FreeProviderSuggestion(
            title = "Mistral AI",
            provider = AiProvider.CUSTOM_OPENAI,
            recommendedModel = "mistral-small-latest",
            customBaseUrl = "https://api.mistral.ai/v1",
            freeTierBadge = "FREE EXPERIMENT",
            whyThisStep = "Sharp French, English & multilingual script rewrites.",
            websiteUrl = "https://console.mistral.ai/api-keys/",
            websiteLabel = "console.mistral.ai"
        ),
        FreeProviderSuggestion(
            title = "Groq Cloud",
            provider = AiProvider.GROQ,
            recommendedModel = "llama-3.3-70b-versatile",
            freeTierBadge = "FREE TIER · FAST",
            whyThisStep = "Instant script polish and scene-by-scene shot list generation.",
            websiteUrl = "https://console.groq.com/keys",
            websiteLabel = "console.groq.com"
        )
    )

    AiWorkflowStep.MONTAGE_CUT -> listOf(
        FreeProviderSuggestion(
            title = "Groq Cloud",
            provider = AiProvider.GROQ,
            recommendedModel = "llama-3.3-70b-versatile",
            freeTierBadge = "FREE TIER · FAST",
            whyThisStep = "Fast cut-timestamp pacing and speed-ramp cue sheets.",
            websiteUrl = "https://console.groq.com/keys",
            websiteLabel = "console.groq.com"
        ),
        FreeProviderSuggestion(
            title = "Google Gemini API",
            provider = AiProvider.GEMINI_API,
            recommendedModel = "gemini-2.5-flash",
            freeTierBadge = "FREE AI STUDIO",
            whyThisStep = "Precise clip order, retention beats, and SFX marker timing.",
            websiteUrl = "https://aistudio.google.com/apikey",
            websiteLabel = "aistudio.google.com"
        ),
        FreeProviderSuggestion(
            title = "OpenRouter (:free)",
            provider = AiProvider.OPENROUTER,
            recommendedModel = "deepseek/deepseek-r1:free",
            freeTierBadge = "FREE REASONING",
            whyThisStep = "Deep structural pacing breakdown for multi-clip montages.",
            websiteUrl = "https://openrouter.ai/keys",
            websiteLabel = "openrouter.ai"
        ),
        FreeProviderSuggestion(
            title = "Hugging Face Inference",
            provider = AiProvider.HUGGINGFACE,
            recommendedModel = "Qwen/Qwen2.5-72B-Instruct",
            freeTierBadge = "FREE TOKEN",
            whyThisStep = "Structured editing checklists and B-roll transition cues.",
            websiteUrl = "https://huggingface.co/settings/tokens",
            websiteLabel = "huggingface.co"
        )
    )

    AiWorkflowStep.COVER_ART -> listOf(
        FreeProviderSuggestion(
            title = "ClipAgent Built-in AI",
            provider = AiProvider.BUILTIN_FIREBASE,
            recommendedModel = "gemini-nano-banana-2.1",
            freeTierBadge = "FREE · NO KEY",
            whyThisStep = "Built-in Nano Banana cover studio ready in 1 tap.",
            websiteUrl = "https://aistudio.google.com/apikey",
            websiteLabel = "aistudio.google.com"
        ),
        FreeProviderSuggestion(
            title = "Google Gemini Image",
            provider = AiProvider.GEMINI_API,
            recommendedModel = "gemini-2.0-flash-preview-image-generation",
            freeTierBadge = "FREE AI STUDIO",
            whyThisStep = "Use your free AI Studio key for high-contrast thumbnails.",
            websiteUrl = "https://aistudio.google.com/apikey",
            websiteLabel = "aistudio.google.com"
        ),
        FreeProviderSuggestion(
            title = "Hugging Face FLUX.1",
            provider = AiProvider.HUGGINGFACE,
            recommendedModel = "black-forest-labs/FLUX.1-schnell",
            freeTierBadge = "FREE FLUX API",
            whyThisStep = "Photorealistic FLUX.1 creator covers via free HF token.",
            websiteUrl = "https://huggingface.co/settings/tokens",
            websiteLabel = "huggingface.co"
        ),
        FreeProviderSuggestion(
            title = "Together AI (FLUX Free)",
            provider = AiProvider.TOGETHER,
            recommendedModel = "black-forest-labs/FLUX.1-schnell-Free",
            freeTierBadge = "FREE IMAGE TIER",
            whyThisStep = "Dedicated fast FLUX.1-schnell-Free endpoint for thumbnails.",
            websiteUrl = "https://api.together.ai/settings/api-keys",
            websiteLabel = "api.together.ai"
        )
    )

    AiWorkflowStep.CAPTION_SEO -> listOf(
        FreeProviderSuggestion(
            title = "Mistral AI",
            provider = AiProvider.CUSTOM_OPENAI,
            recommendedModel = "mistral-small-latest",
            customBaseUrl = "https://api.mistral.ai/v1",
            freeTierBadge = "FREE EXPERIMENT",
            whyThisStep = "High-converting FR, EN & Arabic captions with crisp CTAs.",
            websiteUrl = "https://console.mistral.ai/api-keys/",
            websiteLabel = "console.mistral.ai"
        ),
        FreeProviderSuggestion(
            title = "Google Gemini API",
            provider = AiProvider.GEMINI_API,
            recommendedModel = "gemini-2.5-flash",
            freeTierBadge = "FREE AI STUDIO",
            whyThisStep = "Viral Darija hooks, Reels SEO copy & targeted hashtags.",
            websiteUrl = "https://aistudio.google.com/apikey",
            websiteLabel = "aistudio.google.com"
        ),
        FreeProviderSuggestion(
            title = "OpenRouter (:free)",
            provider = AiProvider.OPENROUTER,
            recommendedModel = "google/gemma-3-27b-it:free",
            freeTierBadge = "FREE MODELS",
            whyThisStep = "Free multi-platform social descriptions & hashtag sets.",
            websiteUrl = "https://openrouter.ai/keys",
            websiteLabel = "openrouter.ai"
        ),
        FreeProviderSuggestion(
            title = "ClipAgent Built-in AI",
            provider = AiProvider.BUILTIN_FIREBASE,
            recommendedModel = "gemini-3.8-flash",
            freeTierBadge = "FREE · NO KEY",
            whyThisStep = "Always-ready zero-config SEO optimizer & tag generator.",
            websiteUrl = "https://aistudio.google.com/apikey",
            websiteLabel = "aistudio.google.com"
        )
    )
}

/** Recognises the provider from an API key prefix so the app can configure itself. */
fun detectProviderFromApiKey(apiKey: String): AiProvider? {
    val key = apiKey.trim()
    if (key.length < 20 || key.any { it.isWhitespace() }) return null
    return when {
        key.startsWith("sk-ant-") -> AiProvider.ANTHROPIC
        key.startsWith("sk-or-v1-") -> AiProvider.OPENROUTER
        key.startsWith("gsk_") -> AiProvider.GROQ
        key.startsWith("AIza") -> AiProvider.GEMINI_API
        key.startsWith("hf_") -> AiProvider.HUGGINGFACE
        key.startsWith("tgp_v1_") -> AiProvider.TOGETHER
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
    val hints = if (step == AiWorkflowStep.COVER_ART) {
        listOf("flux", "gpt-image", "dall-e", "image", "imagen", "nano-banana")
    } else {
        listOf("flash", "mini", "sonnet", "gpt-4", "claude-3", "gemini", "llama-3.3", "qwen")
    }
    hints.forEach { hint ->
        models.firstOrNull { it.contains(hint, ignoreCase = true) }?.let { return it }
    }
    return models.first()
}
