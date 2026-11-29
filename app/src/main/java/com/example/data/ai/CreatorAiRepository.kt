package com.example.data.ai

import android.graphics.Bitmap
import com.example.data.model.CameraMotionType
import com.example.data.model.GeneratedContentPack
import com.example.data.model.ProductionScene
import com.example.data.settings.AiProvider
import com.example.data.settings.AiSettingsStore
import com.example.data.settings.AiWorkflowStep
import com.example.data.settings.ContentCategory
import com.example.data.settings.ContentIdea
import com.example.data.settings.GroundingSource
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.AspectRatio
import com.google.firebase.ai.type.ImageConfig
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.ImageSize
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.Tool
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

    private val contentPackSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short catchy project title (max 80 chars)"),
            "hooks" to Schema.array(
                items = Schema.string(),
                description = "3 scroll-stopping opening hooks for the first 3 seconds"
            ),
            "scriptText" to Schema.string(
                description = "Teleprompter and voiceover-ready spoken script broken into natural sentences"
            ),
            "scenes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "sceneNumber" to Schema.integer(description = "1-based scene number"),
                        "timing" to Schema.string(description = "Timestamp span like 00:00-00:04"),
                        "cameraMove" to Schema.string(description = "One of ZOOM_IN, ZOOM_OUT, PAN_LEFT, PAN_RIGHT, DRIFT_UP, PULSE_DRAMATIC"),
                        "spokenLine" to Schema.string(description = "Spoken voiceover line for this scene in target language"),
                        "imagePrompt" to Schema.string(description = "Detailed English text-to-image prompt with character and style anchor"),
                        "motionPrompt" to Schema.string(description = "6-layer English Image-to-Video motion prompt describing camera, action, environment, lighting, pacing, and audio cues")
                    )
                ),
                description = "5 cohesive scene cards containing imagePrompt, spokenLine, and motionPrompt"
            ),
            "shotList" to Schema.array(
                items = Schema.string(),
                description = "5 concise shot summary cues"
            ),
            "caption" to Schema.string(
                description = "Ready-to-post social caption with CTA"
            ),
            "hashtags" to Schema.array(
                items = Schema.string(),
                description = "6-10 relevant hashtags starting with #"
            ),
            "coverPrompt" to Schema.string(
                description = "Detailed English cover/thumbnail visual prompt (no text overlays)"
            ),
            "editingNotes" to Schema.string(
                description = "Concise montage guide: cut pacing, zoom moments, text overlays, and SFX cues"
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

    /**
     * Stage 1 model uses Google Search grounding so ideas reflect real-time viral trends
     * across Facebook, TikTok, and Instagram globally.
     */
    private val socialTrendSearchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            tools = listOf(Tool.googleSearch())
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

    /**
     * Stage 1: Searches worldwide for 5 currently viral ideas scoped strictly to
     * Facebook, TikTok, and Instagram using Google Search grounding when available.
     */
    suspend fun generateContentIdeas(
        niche: String,
        audience: String,
        platform: String,
        language: String
    ): List<ContentIdea> = withTimeout(60_000L) {
        val config = settingsStore.getConfig(AiWorkflowStep.IDEA_GEN)
        val systemPrompt = "You are a Global Social Media Viral Trend Hunter researching Facebook, TikTok, and Instagram only. Always output valid JSON matching {\"ideas\":[{\"title\":\"\",\"sourcePlatform\":\"\",\"trendSignal\":\"\",\"hookPreview\":\"\",\"angle\":\"\",\"whyItWorks\":\"\",\"estimatedDuration\":\"\"}]}."
        val userPrompt = CategoryMegaPrompts.buildSocialViralSearchPrompt(
            keywordOrIdea = niche,
            audience = audience,
            language = language
        )

        var groundingSources: List<GroundingSource> = emptyList()
        val rawResponse = if (config.provider == AiProvider.BUILTIN_FIREBASE) {
            val response = socialTrendSearchModel.generateContent("$systemPrompt\n\n$userPrompt")
            val chunks = response.candidates.firstOrNull()?.groundingMetadata?.groundingChunks.orEmpty()
            groundingSources = chunks.mapNotNull { chunk ->
                val web = chunk.web ?: return@mapNotNull null
                val uri = web.uri?.trim().orEmpty()
                if (uri.startsWith("https://") || uri.startsWith("http://")) {
                    GroundingSource(
                        title = web.title?.trim().orEmpty().ifBlank { "Web Trend Source" },
                        url = uri
                    )
                } else {
                    null
                }
            }.distinctBy { it.url }.take(5)
            response.text ?: throw IllegalStateException("AI returned an empty viral trend list.")
        } else {
            externalClient.generateText(
                config = config,
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                expectJson = true,
                enableGoogleSearch = config.provider == AiProvider.GEMINI_API
            )
        }

        val json = extractJsonObject(rawResponse)
        val arr = json.optJSONArray("ideas")
            ?: throw IllegalStateException("AI response missing 'ideas' list.")
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val title = obj.optString("title").trim()
                if (title.isNotEmpty()) {
                    val rawPlat = obj.optString("sourcePlatform").trim()
                    val normalizedPlatform = when {
                        rawPlat.contains("facebook", ignoreCase = true) -> "Facebook"
                        rawPlat.contains("instagram", ignoreCase = true) -> "Instagram"
                        rawPlat.contains("tiktok", ignoreCase = true) -> "TikTok"
                        platform.contains("instagram", ignoreCase = true) -> "Instagram"
                        else -> "TikTok"
                    }
                    add(
                        ContentIdea(
                            title = title,
                            hookPreview = obj.optString("hookPreview").trim(),
                            angle = obj.optString("angle").trim(),
                            whyItWorks = obj.optString("whyItWorks").trim(),
                            estimatedDuration = obj.optString("estimatedDuration").ifBlank { "45s" },
                            sourcePlatform = normalizedPlatform,
                            trendSignal = obj.optString("trendSignal").trim(),
                            sources = if (i == 0) groundingSources else emptyList()
                        )
                    )
                }
            }
        }.take(5)
    }

    /**
     * Stage 2: Runs the category-specific 2026 Mega-Prompt (Story / Facts / Series / Cartoon)
     * to generate structured Image Prompts, Spoken Script, and 6-layer Motion Prompts.
     */
    suspend fun generateFullContentPack(
        topic: String,
        category: ContentCategory,
        platform: String,
        targetDuration: String,
        language: String
    ): GeneratedContentPack = withTimeout(60_000L) {
        val config = settingsStore.getConfig(AiWorkflowStep.SCRIPT_HOOKS)
        val systemPrompt = "You are an elite 2026 AI Showrunner & Prompt Engineer. Always return valid JSON containing keys: " +
            "title, hooks (array of 3), scriptText, scenes (array of 5 objects with sceneNumber, timing, cameraMove, spokenLine, imagePrompt, motionPrompt), shotList (array), caption, hashtags (array), coverPrompt, editingNotes."
        val userPrompt = CategoryMegaPrompts.buildCategoryMegaPrompt(
            category = category,
            topic = topic,
            platform = platform,
            targetDuration = targetDuration,
            language = language
        )

        val rawResponse = if (config.provider == AiProvider.BUILTIN_FIREBASE) {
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

        val json = extractJsonObject(rawResponse)
        val hooks = jsonArrayToList(json.optJSONArray("hooks"))
        val parsedScenes = buildList {
            val scenesArr = json.optJSONArray("scenes")
            if (scenesArr != null) {
                for (i in 0 until scenesArr.length()) {
                    val obj = scenesArr.optJSONObject(i) ?: continue
                    val imagePrompt = obj.optString("imagePrompt").trim()
                    val spokenLine = obj.optString("spokenLine").trim()
                    val motionPrompt = obj.optString("motionPrompt").trim()
                    if (imagePrompt.isNotEmpty() || spokenLine.isNotEmpty()) {
                        val safeMotion = motionPrompt.ifBlank {
                            "Slow cinematic push-in camera movement with natural lighting drift and atmospheric depth"
                        }
                        val moveStr = obj.optString("cameraMove").trim()
                        val move = if (moveStr.isNotBlank()) {
                            CameraMotionType.fromRaw(moveStr)
                        } else {
                            CameraMotionType.fromMotionPrompt(safeMotion)
                        }
                        add(
                            ProductionScene(
                                sceneNumber = obj.optInt("sceneNumber", i + 1),
                                timing = obj.optString("timing").ifBlank { "00:${"%02d".format(i * 4)}-00:${"%02d".format((i + 1) * 4)}" },
                                cameraMove = move,
                                spokenLine = spokenLine,
                                imagePrompt = imagePrompt.ifBlank { topic },
                                motionPrompt = safeMotion
                            )
                        )
                    }
                }
            }
        }

        val fallbackShotList = jsonArrayToList(json.optJSONArray("shotList"))
        val finalScenes = parsedScenes.ifEmpty {
            fallbackShotList.mapIndexed { idx, line ->
                ProductionScene.decodeFromShotLine(line, idx)
            }
        }
        val encodedShotList = if (finalScenes.isNotEmpty()) {
            finalScenes.map { it.encodeToShotLine() }
        } else {
            fallbackShotList
        }

        val combinedScript = json.optString("scriptText").trim().ifBlank {
            finalScenes.joinToString("\n") { it.spokenLine }.trim()
        }
        val hashtags = jsonArrayToList(json.optJSONArray("hashtags"))
            .map { if (it.startsWith("#")) it else "#$it" }

        GeneratedContentPack(
            title = json.optString("title").ifBlank { topic.take(60) },
            category = category,
            hooks = hooks,
            scriptText = combinedScript,
            shotList = encodedShotList,
            scenes = finalScenes,
            caption = json.optString("caption"),
            hashtags = hashtags,
            coverPrompt = json.optString("coverPrompt").ifBlank {
                finalScenes.firstOrNull()?.imagePrompt.orEmpty()
            },
            editingNotes = json.optString("editingNotes")
        )
    }

    fun streamScriptRewrite(
        currentScript: String,
        instruction: String,
        language: String
    ): Flow<String> {
        val config = settingsStore.getConfig(AiWorkflowStep.SCRIPT_HOOKS)
        val systemPrompt = "You are a script editor for video creators. Keep lines short and natural for a live teleprompter & voiceover. Return ONLY the updated spoken script without markdown."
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
        val fullPrompt = "$promptText. Style: $styleLabel, high-contrast studio lighting, crisp focal subject, vibrant creator aesthetic, clean composition, no text or watermarks."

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
                ?: throw IllegalStateException("No image was returned by the model.")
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

        val json = extractJsonObject(rawJson)
        val caption = json.optString("caption").trim()
        val hashtags = jsonArrayToList(json.optJSONArray("hashtags"))
            .map { if (it.startsWith("#")) it else "#$it" }
        caption to hashtags
    }

    private fun extractJsonObject(raw: String): JSONObject {
        val trimmed = raw.trim()
        val withoutFences = if (trimmed.startsWith("```")) {
            val firstNl = trimmed.indexOf('\n')
            val lastFence = trimmed.lastIndexOf("```")
            if (firstNl != -1 && lastFence > firstNl) {
                trimmed.substring(firstNl + 1, lastFence).trim()
            } else {
                trimmed
            }
        } else {
            trimmed
        }
        val startIdx = withoutFences.indexOf('{')
        val endIdx = withoutFences.lastIndexOf('}')
        val candidate = if (startIdx != -1 && endIdx > startIdx) {
            withoutFences.substring(startIdx, endIdx + 1)
        } else {
            withoutFences
        }
        return JSONObject(candidate)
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
