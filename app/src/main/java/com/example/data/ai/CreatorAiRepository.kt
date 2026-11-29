package com.example.data.ai

import android.graphics.Bitmap
import com.example.data.model.GeneratedContentPack
import com.example.data.settings.AiProvider
import com.example.data.settings.AiSettingsStore
import com.example.data.settings.AiWorkflowStep
import com.example.data.settings.ContentIdea
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

enum class CoverAspect(val label: String, val ratio: AspectRatio) {
    VERTICAL_9_16("9:16 Reels/TikTok", AspectRatio.PORTRAIT_9x16),
    LANDSCAPE_16_9("16:9 YouTube", AspectRatio.LANDSCAPE_16x9),
    SQUARE_1_1("1:1 Post", AspectRatio.SQUARE_1x1)
}

class CreatorAiRepository(
    private val settingsStore: AiSettingsStore,
    private val externalClient: ExternalAiClient = ExternalAiClient()
) {

    private val ideaListSchema = Schema.obj(
        properties = mapOf(
            "ideas" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Catchy video topic title"),
                        "hookPreview" to Schema.string(description = "Opening 3-second hook line"),
                        "angle" to Schema.string(description = "Unique storytelling or tutorial angle"),
                        "whyItWorks" to Schema.string(description = "Brief retention/virality reason"),
                        "estimatedDuration" to Schema.string(description = "Recommended duration like 30s, 60s, or 3m")
                    )
                ),
                description = "5 distinct, high-retention video ideas"
            )
        )
    )

    private val contentPackSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short catchy project title (max 80 chars)"),
            "hooks" to Schema.array(
                items = Schema.string(),
                description = "3 scroll-stopping opening hooks for the first 3 seconds"
            ),
            "scriptText" to Schema.string(
                description = "Teleprompter-ready spoken script broken into short, natural punchy sentences"
            ),
            "shotList" to Schema.array(
                items = Schema.string(),
                description = "5-8 scene-by-scene cues formatted as '00:00-00:04 | Framing | Action & B-roll'"
            ),
            "caption" to Schema.string(
                description = "Ready-to-post social caption with a clear call to action"
            ),
            "hashtags" to Schema.array(
                items = Schema.string(),
                description = "6-10 relevant hashtags starting with #"
            ),
            "coverPrompt" to Schema.string(
                description = "Detailed visual prompt for generating a high-CTR thumbnail or cover image (no text overlays)"
            ),
            "editingNotes" to Schema.string(
                description = "Concise montage guide: cut pacing, zoom moments, text overlays, and audio/SFX cues"
            )
        )
    )

    private val captionSeoSchema = Schema.obj(
        properties = mapOf(
            "caption" to Schema.string(description = "High-converting social post caption with CTA"),
            "hashtags" to Schema.array(
                items = Schema.string(),
                description = "8-12 targeted hashtags starting with #"
            )
        )
    )

    private val ideaModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = ideaListSchema
            }
        )
    }

    private val packModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = contentPackSchema
            }
        )
    }

    private val captionModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = captionSeoSchema
            }
        )
    }

    private val streamModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash"
        )
    }

    suspend fun generateContentIdeas(
        niche: String,
        audience: String,
        platform: String,
        language: String
    ): List<ContentIdea> = withTimeout(60_000L) {
        val config = settingsStore.getConfig(AiWorkflowStep.IDEA_GEN)
        val systemPrompt = "You are a viral content strategist. Always respond with valid JSON matching: " +
            "{\"ideas\":[{\"title\":\"\",\"hookPreview\":\"\",\"angle\":\"\",\"whyItWorks\":\"\",\"estimatedDuration\":\"\"}]}."
        val userPrompt = """
            Generate 5 distinct, high-performing video ideas for a creator.
            Niche / Theme: $niche
            Target Audience: ${audience.ifBlank { "General social media viewers" }}
            Platform: $platform
            Language for title, hookPreview, angle, whyItWorks: $language
            
            Make each idea practical, specific, and scroll-stopping so the creator can immediately turn one into a full production pack.
        """.trimIndent()

        val rawJson = if (config.provider == AiProvider.BUILTIN_FIREBASE) {
            ideaModel.generateContent(userPrompt).text
                ?: throw IllegalStateException("AI returned an empty idea list.")
        } else {
            externalClient.generateText(
                config = config,
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                expectJson = true
            )
        }

        val json = JSONObject(rawJson)
        val arr = json.optJSONArray("ideas")
            ?: throw IllegalStateException("AI response missing 'ideas' list.")
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val title = obj.optString("title").trim()
                if (title.isNotEmpty()) {
                    add(
                        ContentIdea(
                            title = title,
                            hookPreview = obj.optString("hookPreview").trim(),
                            angle = obj.optString("angle").trim(),
                            whyItWorks = obj.optString("whyItWorks").trim(),
                            estimatedDuration = obj.optString("estimatedDuration").ifBlank { "60s" }
                        )
                    )
                }
            }
        }
    }

    suspend fun generateFullContentPack(
        topic: String,
        platform: String,
        tone: String,
        targetDuration: String,
        language: String
    ): GeneratedContentPack = withTimeout(60_000L) {
        val config = settingsStore.getConfig(AiWorkflowStep.SCRIPT_HOOKS)
        val systemPrompt = "You are an elite video producer. Always respond with valid JSON containing keys: " +
            "title (string), hooks (array of 3 strings), scriptText (string), shotList (array of strings), " +
            "caption (string), hashtags (array of strings), coverPrompt (string), editingNotes (string)."
        val userPrompt = """
            Create a complete, ready-to-shoot production pack so the creator doesn't need multiple websites or hours of planning.
            
            Topic / Idea: $topic
            Platform: $platform
            Tone / Energy: $tone
            Target Duration: $targetDuration
            Language for hooks, script, and caption: $language
            
            Requirements:
            - Write spoken lines naturally in $language so the creator can read them straight from a teleprompter.
            - Hooks must grab attention in under 3 seconds.
            - Shot list must give clear framing + B-roll + cut timing.
            - Editing notes must give practical montage cut frequency, zoom-in beats, on-screen text cues, and SFX ideas.
            - Cover prompt must be in English, vivid and visual, with zero text inside the image description.
        """.trimIndent()

        val rawJson = if (config.provider == AiProvider.BUILTIN_FIREBASE) {
            packModel.generateContent(userPrompt).text
                ?: throw IllegalStateException("AI returned an empty response.")
        } else {
            externalClient.generateText(
                config = config,
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                expectJson = true
            )
        }

        val json = JSONObject(rawJson)
        val hooks = jsonArrayToList(json.optJSONArray("hooks"))
        val shotList = jsonArrayToList(json.optJSONArray("shotList"))
        val hashtags = jsonArrayToList(json.optJSONArray("hashtags"))
            .map { if (it.startsWith("#")) it else "#$it" }

        GeneratedContentPack(
            title = json.optString("title").ifBlank { topic.take(60) },
            hooks = hooks,
            scriptText = json.optString("scriptText"),
            shotList = shotList,
            caption = json.optString("caption"),
            hashtags = hashtags,
            coverPrompt = json.optString("coverPrompt"),
            editingNotes = json.optString("editingNotes")
        )
    }

    fun streamScriptRewrite(
        currentScript: String,
        instruction: String,
        language: String
    ): Flow<String> {
        val config = settingsStore.getConfig(AiWorkflowStep.SCRIPT_HOOKS)
        val systemPrompt = "You are a script editor for video creators. Keep lines short and natural for a live teleprompter. Return ONLY the updated spoken script without markdown."
        val userPrompt = """
            Instruction: $instruction
            Target Language: $language
            
            Original Script:
            $currentScript
        """.trimIndent()

        return if (config.provider == AiProvider.BUILTIN_FIREBASE) {
            streamModel.generateContentStream("$systemPrompt\n\n$userPrompt")
                .map { chunk -> chunk.text.orEmpty() }
        } else {
            flow {
                val result = externalClient.generateText(
                    config = config,
                    systemPrompt = systemPrompt,
                    userPrompt = userPrompt,
                    expectJson = false
                )
                emit(result)
            }
        }
    }

    suspend fun generateMontageCutPlan(
        clipDescriptions: List<String>,
        projectScript: String,
        platform: String
    ): String = withTimeout(60_000L) {
        val config = settingsStore.getConfig(AiWorkflowStep.MONTAGE_CUT)
        val systemPrompt = "You are an expert fast-paced video editor giving scannable, practical montage instructions."
        val userPrompt = """
            The creator has imported the following trimmed clips for $platform:
            ${clipDescriptions.joinToString("\n") { "- $it" }}
            
            Script / Context:
            ${projectScript.ifBlank { "No script attached; optimize for high retention." }}
            
            Give a crisp, timestamped montage cut plan:
            1. Exact order & pacing (which clip gets a 1.25x-1.5x speed ramp or jump cut)
            2. Where to place on-screen hook text and captions
            3. Beat/SFX cues (whoosh, riser, pop) to save editing time.
        """.trimIndent()

        if (config.provider == AiProvider.BUILTIN_FIREBASE) {
            streamModel.generateContent("$systemPrompt\n\n$userPrompt").text?.trim()?.takeIf { it.isNotEmpty() }
                ?: throw IllegalStateException("AI returned an empty montage plan.")
        } else {
            externalClient.generateText(
                config = config,
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                expectJson = false
            )
        }
    }

    suspend fun generateCoverImage(
        promptText: String,
        styleLabel: String,
        aspect: CoverAspect
    ): Bitmap = withTimeout(60_000L) {
        val config = settingsStore.getConfig(AiWorkflowStep.COVER_ART)
        val fullPrompt = "$promptText. Style: $styleLabel, high-contrast studio lighting, crisp focal subject, vibrant creator thumbnail aesthetic, clean composition, no text or watermarks."

        if (config.provider == AiProvider.BUILTIN_FIREBASE) {
            val genConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
                imageConfig = ImageConfig.builder()
                    .setAspectRatio(aspect.ratio)
                    .setImageSize(ImageSize.SIZE_1K)
                    .build()
            }
            val imageModel = Firebase.ai.generativeModel(
                modelName = "gemini-nano-banana-2.1",
                generationConfig = genConfig
            )
            val response = imageModel.generateContent(fullPrompt)
            val imagePart = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()

            imagePart?.image
                ?: throw IllegalStateException("No cover image was returned by the model.")
        } else {
            externalClient.generateImage(
                config = config,
                prompt = fullPrompt,
                aspect = aspect
            )
        }
    }

    suspend fun optimizeCaptionAndHashtags(
        topic: String,
        script: String,
        platform: String,
        language: String
    ): Pair<String, List<String>> = withTimeout(60_000L) {
        val config = settingsStore.getConfig(AiWorkflowStep.CAPTION_SEO)
        val systemPrompt = "You are a social media SEO expert. Always respond with valid JSON: {\"caption\":\"\",\"hashtags\":[\"#tag1\",\"#tag2\"]}."
        val userPrompt = """
            Write a high-converting caption with a strong CTA and 8-12 targeted hashtags.
            Platform: $platform
            Language: $language
            Topic: $topic
            Script summary: ${script.take(800)}
        """.trimIndent()

        val rawJson = if (config.provider == AiProvider.BUILTIN_FIREBASE) {
            captionModel.generateContent(userPrompt).text
                ?: throw IllegalStateException("AI returned empty caption data.")
        } else {
            externalClient.generateText(
                config = config,
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                expectJson = true
            )
        }

        val json = JSONObject(rawJson)
        val caption = json.optString("caption").trim()
        val hashtags = jsonArrayToList(json.optJSONArray("hashtags"))
            .map { if (it.startsWith("#")) it else "#$it" }
        caption to hashtags
    }

    private fun jsonArrayToList(arr: org.json.JSONArray?): List<String> = buildList {
        if (arr != null) {
            for (i in 0 until arr.length()) {
                val v = arr.optString(i).trim()
                if (v.isNotEmpty()) add(v)
            }
        }
    }
}
