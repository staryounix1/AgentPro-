package com.example.data.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.example.data.settings.AiProvider
import com.example.data.settings.AiWorkflowStep
import com.example.data.settings.StepProviderConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URI
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class ExternalAiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun generateText(
        config: StepProviderConfig,
        systemPrompt: String,
        userPrompt: String,
        expectJson: Boolean = false,
        enableGoogleSearch: Boolean = false
    ): String = withContext(Dispatchers.IO) {
        val key = config.apiKey.trim()
        require(key.isNotEmpty()) {
            "API key missing for ${config.step.title} (${config.provider.displayName}). Add it in APIs Settings."
        }
        val model = config.modelId.trim().ifBlank { config.provider.defaultModelFor(config.step) }

        when (config.provider) {
            AiProvider.OPENAI -> callOpenAiCompatible(
                endpointUrl = "https://api.openai.com/v1/chat/completions",
                apiKey = key,
                model = model,
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                expectJson = expectJson
            )

            AiProvider.GROQ -> callOpenAiCompatible(
                endpointUrl = "https://api.groq.com/openai/v1/chat/completions",
                apiKey = key,
                model = model,
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                expectJson = expectJson
            )

            AiProvider.OPENROUTER -> callOpenAiCompatible(
                endpointUrl = "https://openrouter.ai/api/v1/chat/completions",
                apiKey = key,
                model = model,
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                expectJson = expectJson,
                extraHeaders = mapOf("X-Title" to "ClipAgent")
            )

            AiProvider.HUGGINGFACE -> callOpenAiCompatible(
                endpointUrl = "https://router.huggingface.co/v1/chat/completions",
                apiKey = key,
                model = model,
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                expectJson = false
            )

            AiProvider.TOGETHER -> callOpenAiCompatible(
                endpointUrl = "https://api.together.xyz/v1/chat/completions",
                apiKey = key,
                model = model,
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                expectJson = expectJson
            )

            AiProvider.CUSTOM_OPENAI -> {
                val base = validateHttpsBaseUrl(config.customBaseUrl)
                val endpoint = if (base.endsWith("/chat/completions")) {
                    base
                } else {
                    "${base.trimEnd('/')}/chat/completions"
                }
                callOpenAiCompatible(
                    endpointUrl = endpoint,
                    apiKey = key,
                    model = model,
                    systemPrompt = systemPrompt,
                    userPrompt = userPrompt,
                    expectJson = expectJson
                )
            }

            AiProvider.ANTHROPIC -> callAnthropic(
                apiKey = key,
                model = model,
                systemPrompt = systemPrompt,
                userPrompt = userPrompt
            )

            AiProvider.GEMINI_API -> callGeminiRest(
                apiKey = key,
                model = model,
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                expectJson = expectJson,
                enableGoogleSearch = enableGoogleSearch
            )

            AiProvider.BUILTIN_FIREBASE -> error("Built-in Firebase provider must be routed through Firebase.ai")
        }
    }

    suspend fun generateImage(
        config: StepProviderConfig,
        prompt: String,
        aspect: CoverAspect
    ): Bitmap = withContext(Dispatchers.IO) {
        val key = config.apiKey.trim()
        require(key.isNotEmpty()) {
            "API key missing for Cover Studio (${config.provider.displayName}). Add it in APIs Settings."
        }
        val model = config.modelId.trim().ifBlank { config.provider.defaultImageModel }

        when (config.provider) {
            AiProvider.OPENAI -> {
                val size = when (aspect) {
                    CoverAspect.VERTICAL_9_16 -> "1024x1536"
                    CoverAspect.LANDSCAPE_16_9 -> "1536x1024"
                    CoverAspect.SQUARE_1_1 -> "1024x1024"
                }
                val payload = JSONObject().apply {
                    put("model", model)
                    put("prompt", prompt)
                    put("n", 1)
                    put("size", if (model.contains("dall-e-3")) {
                        when (aspect) {
                            CoverAspect.VERTICAL_9_16 -> "1024x1792"
                            CoverAspect.LANDSCAPE_16_9 -> "1792x1024"
                            CoverAspect.SQUARE_1_1 -> "1024x1024"
                        }
                    } else size)
                    if (model.contains("dall-e")) {
                        put("response_format", "b64_json")
                    }
                }

                val request = Request.Builder()
                    .url("https://api.openai.com/v1/images/generations")
                    .addHeader("Authorization", "Bearer $key")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()

                client.newCall(request).execute().use { response ->
                    val bodyStr = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw IllegalStateException(parseErrorMessage("OpenAI", response.code, bodyStr))
                    }
                    val data = JSONObject(bodyStr).getJSONArray("data").getJSONObject(0)
                    val b64 = data.optString("b64_json")
                    if (b64.isNotBlank()) {
                        val bytes = Base64.decode(b64, Base64.DEFAULT)
                        return@withContext BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            ?: throw IllegalStateException("Failed to decode generated image.")
                    }
                    val imageUrl = data.optString("url")
                    if (imageUrl.isNotBlank()) {
                        return@withContext downloadBitmap(imageUrl)
                    }
                    throw IllegalStateException("OpenAI did not return image data.")
                }
            }

            AiProvider.GEMINI_API -> {
                val ratioStr = when (aspect) {
                    CoverAspect.VERTICAL_9_16 -> "9:16"
                    CoverAspect.LANDSCAPE_16_9 -> "16:9"
                    CoverAspect.SQUARE_1_1 -> "1:1"
                }
                if (model.contains("imagen", ignoreCase = true)) {
                    val payload = JSONObject().apply {
                        put("instances", JSONArray().put(JSONObject().put("prompt", prompt)))
                        put(
                            "parameters",
                            JSONObject().apply {
                                put("sampleCount", 1)
                                put("aspectRatio", ratioStr)
                            }
                        )
                    }
                    val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:predict"
                    val request = Request.Builder()
                        .url(url)
                        .addHeader("x-goog-api-key", key)
                        .post(payload.toString().toRequestBody(jsonMediaType))
                        .build()

                    client.newCall(request).execute().use { response ->
                        val bodyStr = response.body?.string().orEmpty()
                        if (!response.isSuccessful) {
                            throw IllegalStateException(parseErrorMessage("Gemini Image", response.code, bodyStr))
                        }
                        val pred = JSONObject(bodyStr).getJSONArray("predictions").getJSONObject(0)
                        val b64 = pred.getString("bytesBase64Encoded")
                        val bytes = Base64.decode(b64, Base64.DEFAULT)
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            ?: throw IllegalStateException("Failed to decode Gemini image.")
                    }
                } else {
                    val aspectHintPrompt = "$prompt. Target aspect ratio: $ratioStr."
                    val payload = JSONObject().apply {
                        put(
                            "contents",
                            JSONArray().put(
                                JSONObject().put(
                                    "parts",
                                    JSONArray().put(JSONObject().put("text", aspectHintPrompt))
                                )
                            )
                        )
                        put(
                            "generationConfig",
                            JSONObject().put("responseModalities", JSONArray().put("TEXT").put("IMAGE"))
                        )
                    }
                    val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"
                    val request = Request.Builder()
                        .url(url)
                        .addHeader("x-goog-api-key", key)
                        .post(payload.toString().toRequestBody(jsonMediaType))
                        .build()

                    client.newCall(request).execute().use { response ->
                        val bodyStr = response.body?.string().orEmpty()
                        if (!response.isSuccessful) {
                            throw IllegalStateException(parseErrorMessage("Gemini Image", response.code, bodyStr))
                        }
                        val candidates = JSONObject(bodyStr).optJSONArray("candidates")
                            ?: throw IllegalStateException("Gemini did not return image candidates.")
                        val parts = candidates.getJSONObject(0).getJSONObject("content").getJSONArray("parts")
                        for (i in 0 until parts.length()) {
                            val inlineData = parts.optJSONObject(i)?.optJSONObject("inlineData")
                            val b64 = inlineData?.optString("data").orEmpty()
                            if (b64.isNotBlank()) {
                                val bytes = Base64.decode(b64, Base64.DEFAULT)
                                return@withContext BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                                    ?: throw IllegalStateException("Failed to decode Gemini image.")
                            }
                        }
                        throw IllegalStateException("Gemini model '$model' did not return an image. Try gemini-2.0-flash-preview-image-generation or imagen-3.0-generate-002.")
                    }
                }
            }

            AiProvider.HUGGINGFACE -> {
                val safeModel = model.split("/").joinToString("/") { URLEncoder.encode(it, "UTF-8") }
                val payload = JSONObject().apply {
                    put("inputs", "$prompt (${aspect.label})")
                }
                val request = Request.Builder()
                    .url("https://router.huggingface.co/hf-inference/models/$safeModel")
                    .addHeader("Authorization", "Bearer $key")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()

                client.newCall(request).execute().use { response ->
                    val bytes = response.body?.bytes() ?: ByteArray(0)
                    if (!response.isSuccessful) {
                        val errText = bytes.toString(Charsets.UTF_8)
                        throw IllegalStateException(parseErrorMessage("Hugging Face", response.code, errText))
                    }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        ?: throw IllegalStateException("Failed to decode Hugging Face image.")
                }
            }

            AiProvider.TOGETHER -> {
                val (width, height) = when (aspect) {
                    CoverAspect.VERTICAL_9_16 -> 768 to 1344
                    CoverAspect.LANDSCAPE_16_9 -> 1344 to 768
                    CoverAspect.SQUARE_1_1 -> 1024 to 1024
                }
                val payload = JSONObject().apply {
                    put("model", model)
                    put("prompt", prompt)
                    put("width", width)
                    put("height", height)
                    put("n", 1)
                    put("response_format", "b64_json")
                }
                val request = Request.Builder()
                    .url("https://api.together.xyz/v1/images/generations")
                    .addHeader("Authorization", "Bearer $key")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()

                client.newCall(request).execute().use { response ->
                    val bodyStr = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw IllegalStateException(parseErrorMessage("Together AI", response.code, bodyStr))
                    }
                    val data = JSONObject(bodyStr).getJSONArray("data").getJSONObject(0)
                    val b64 = data.optString("b64_json")
                    if (b64.isNotBlank()) {
                        val bytes = Base64.decode(b64, Base64.DEFAULT)
                        return@withContext BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            ?: throw IllegalStateException("Failed to decode Together AI image.")
                    }
                    val imageUrl = data.optString("url")
                    if (imageUrl.isNotBlank()) {
                        return@withContext downloadBitmap(imageUrl)
                    }
                    throw IllegalStateException("Together AI did not return image data.")
                }
            }

            else -> throw IllegalArgumentException(
                "${config.provider.displayName} does not support image generation. Choose Built-in AI, Gemini Key, Hugging Face, Together AI, or OpenAI."
            )
        }
    }

    suspend fun testConnection(config: StepProviderConfig): Result<String> = withContext(Dispatchers.IO) {
        try {
            if (config.provider == AiProvider.BUILTIN_FIREBASE) {
                return@withContext Result.success("ClipAgent Built-in AI ready (no API key required)")
            }
            if (config.apiKey.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Enter an API key first."))
            }
            if (config.step == AiWorkflowStep.COVER_ART && !config.provider.supportsImage) {
                return@withContext Result.failure(
                    IllegalArgumentException("Selected provider does not support Cover Art image generation.")
                )
            }
            if (config.step == AiWorkflowStep.COVER_ART) {
                val model = config.modelId.trim().ifBlank { config.provider.defaultImageModel }
                val key = config.apiKey.trim()
                val reqBuilder = when (config.provider) {
                    AiProvider.OPENAI -> Request.Builder()
                        .url("https://api.openai.com/v1/models")
                        .addHeader("Authorization", "Bearer $key")
                    AiProvider.GEMINI_API -> Request.Builder()
                        .url("https://generativelanguage.googleapis.com/v1beta/models?pageSize=10")
                        .addHeader("x-goog-api-key", key)
                    AiProvider.HUGGINGFACE -> Request.Builder()
                        .url("https://router.huggingface.co/v1/models")
                        .addHeader("Authorization", "Bearer $key")
                    AiProvider.TOGETHER -> Request.Builder()
                        .url("https://api.together.xyz/v1/models")
                        .addHeader("Authorization", "Bearer $key")
                    else -> null
                }
                if (reqBuilder != null) {
                    client.newCall(reqBuilder.get().build()).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            val body = resp.body?.string().orEmpty()
                            return@withContext Result.failure(
                                IllegalStateException(parseErrorMessage(config.provider.shortBadge, resp.code, body))
                            )
                        }
                    }
                }
                return@withContext Result.success("Verified ${config.provider.shortBadge} ($model)")
            }

            generateText(
                config = config,
                systemPrompt = "Reply with OK only.",
                userPrompt = "Ping",
                expectJson = false
            )
            val model = config.modelId.trim().ifBlank { config.provider.defaultModelFor(config.step) }
            Result.success("Connected to ${config.provider.shortBadge} ($model)")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchModels(config: StepProviderConfig): Result<List<String>> = withContext(Dispatchers.IO) {
        try {
            if (config.provider == AiProvider.BUILTIN_FIREBASE) {
                return@withContext Result.success(
                    listOf(config.provider.defaultTextModel, config.provider.defaultImageModel)
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .distinct()
                )
            }
            if (config.apiKey.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Enter an API key first."))
            }
            val key = config.apiKey.trim()
            val models = when (config.provider) {
                AiProvider.OPENAI -> fetchOpenAiStyleModels(
                    url = "https://api.openai.com/v1/models",
                    apiKey = key,
                    label = "OpenAI"
                )

                AiProvider.GROQ -> fetchOpenAiStyleModels(
                    url = "https://api.groq.com/openai/v1/models",
                    apiKey = key,
                    label = "Groq"
                )

                AiProvider.OPENROUTER -> fetchOpenAiStyleModels(
                    url = "https://openrouter.ai/api/v1/models",
                    apiKey = key,
                    label = "OpenRouter"
                )

                AiProvider.HUGGINGFACE -> {
                    if (config.step == AiWorkflowStep.COVER_ART) {
                        // Validate token against HF router, then return curated fast free FLUX/SDXL image models
                        fetchOpenAiStyleModels(
                            url = "https://router.huggingface.co/v1/models",
                            apiKey = key,
                            label = "Hugging Face"
                        )
                        listOf(
                            "black-forest-labs/FLUX.1-schnell",
                            "black-forest-labs/FLUX.1-dev",
                            "stabilityai/stable-diffusion-xl-base-1.0"
                        )
                    } else {
                        fetchOpenAiStyleModels(
                            url = "https://router.huggingface.co/v1/models",
                            apiKey = key,
                            label = "Hugging Face"
                        )
                    }
                }

                AiProvider.TOGETHER -> fetchTogetherModels(
                    apiKey = key,
                    imageOnly = config.step == AiWorkflowStep.COVER_ART
                )

                AiProvider.CUSTOM_OPENAI -> {
                    val base = validateHttpsBaseUrl(config.customBaseUrl).trimEnd('/')
                    fetchOpenAiStyleModels(url = "$base/models", apiKey = key, label = "Custom API")
                }

                AiProvider.ANTHROPIC -> {
                    val json = getJson(
                        url = "https://api.anthropic.com/v1/models?limit=100",
                        headers = mapOf(
                            "x-api-key" to key,
                            "anthropic-version" to "2023-06-01"
                        )
                    )
                    readIdList(json, "data", "id")
                }

                AiProvider.GEMINI_API -> {
                    val json = getJson(
                        url = "https://generativelanguage.googleapis.com/v1beta/models?pageSize=200",
                        headers = mapOf("x-goog-api-key" to key)
                    )
                    val arr = json.optJSONArray("models") ?: JSONArray()
                    (0 until arr.length()).mapNotNull { i ->
                        val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                        val name = obj.optString("name").removePrefix("models/")
                        val methods = obj.optJSONArray("supportedGenerationMethods")
                        val supportsStep = if (config.step == AiWorkflowStep.COVER_ART) {
                            (methods != null && (0 until methods.length()).any { methods.optString(it) == "predict" }) ||
                                name.contains("imagen", ignoreCase = true) ||
                                name.contains("image", ignoreCase = true)
                        } else {
                            methods == null ||
                                (0 until methods.length()).any { methods.optString(it) == "generateContent" }
                        }
                        name.takeIf { it.isNotBlank() && supportsStep }
                    }
                }

                AiProvider.BUILTIN_FIREBASE -> emptyList()
            }.distinct().sorted()

            if (models.isEmpty()) {
                Result.failure(IllegalStateException("No models returned by ${config.provider.shortBadge}."))
            } else {
                Result.success(models)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun fetchTogetherModels(apiKey: String, imageOnly: Boolean): List<String> {
        val request = Request.Builder()
            .url("https://api.together.xyz/v1/models")
            .addHeader("Authorization", "Bearer $apiKey")
            .get()
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException(parseErrorMessage("Together AI", response.code, body))
            }
            val arr = if (body.trimStart().startsWith("[")) {
                JSONArray(body)
            } else {
                JSONObject(body).optJSONArray("data") ?: JSONArray()
            }
            return (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val id = obj.optString("id")
                val type = obj.optString("type").lowercase()
                val matches = if (imageOnly) {
                    type == "image" || id.contains("flux", ignoreCase = true)
                } else {
                    type.isEmpty() || type == "chat" || type == "language"
                }
                id.takeIf { it.isNotBlank() && matches }
            }
        }
    }

    private fun fetchOpenAiStyleModels(url: String, apiKey: String, label: String): List<String> {
        val json = getJson(url = url, headers = mapOf("Authorization" to "Bearer $apiKey"), label = label)
        return readIdList(json, "data", "id")
    }

    private fun readIdList(json: JSONObject, arrayKey: String, idKey: String): List<String> {
        val arr = json.optJSONArray(arrayKey) ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            arr.optJSONObject(i)?.optString(idKey)?.takeIf { it.isNotBlank() }
        }
    }

    private fun getJson(
        url: String,
        headers: Map<String, String> = emptyMap(),
        label: String = "Provider"
    ): JSONObject {
        val builder = Request.Builder().url(url).get()
        headers.forEach { (name, value) -> builder.addHeader(name, value) }
        client.newCall(builder.build()).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException(parseErrorMessage(label, response.code, body))
            }
            return JSONObject(body)
        }
    }

    private fun callOpenAiCompatible(
        endpointUrl: String,
        apiKey: String,
        model: String,
        systemPrompt: String,
        userPrompt: String,
        expectJson: Boolean,
        extraHeaders: Map<String, String> = emptyMap()
    ): String {
        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put("content", systemPrompt))
            .put(JSONObject().put("role", "user").put("content", userPrompt))

        val payload = JSONObject().apply {
            put("model", model)
            put("messages", messages)
            put("temperature", 0.7)
            if (expectJson) {
                put("response_format", JSONObject().put("type", "json_object"))
            }
        }

        val reqBuilder = Request.Builder()
            .url(endpointUrl)
            .addHeader("Authorization", "Bearer $apiKey")
            .post(payload.toString().toRequestBody(jsonMediaType))
        extraHeaders.forEach { (k, v) -> reqBuilder.addHeader(k, v) }

        client.newCall(reqBuilder.build()).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException(parseErrorMessage("Provider", response.code, bodyStr))
            }
            val content = JSONObject(bodyStr)
                .getJSONArray("choices")
                .getJSONObject(0)
                .getJSONObject("message")
                .getString("content")
            return stripCodeFences(content)
        }
    }

    private fun callAnthropic(
        apiKey: String,
        model: String,
        systemPrompt: String,
        userPrompt: String
    ): String {
        val payload = JSONObject().apply {
            put("model", model)
            put("max_tokens", 2048)
            put("system", systemPrompt)
            put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", userPrompt)))
        }

        val request = Request.Builder()
            .url("https://api.anthropic.com/v1/messages")
            .addHeader("x-api-key", apiKey)
            .addHeader("anthropic-version", "2023-06-01")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException(parseErrorMessage("Claude", response.code, bodyStr))
            }
            val contentArr = JSONObject(bodyStr).getJSONArray("content")
            val text = (0 until contentArr.length())
                .map { contentArr.getJSONObject(it) }
                .firstOrNull { it.optString("type") == "text" }
                ?.optString("text")
                .orEmpty()
            return stripCodeFences(text)
        }
    }

    private fun callGeminiRest(
        apiKey: String,
        model: String,
        systemPrompt: String,
        userPrompt: String,
        expectJson: Boolean,
        enableGoogleSearch: Boolean = false
    ): String {
        val payload = JSONObject().apply {
            put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt)))
            )
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", userPrompt)))
                )
            )
            if (enableGoogleSearch) {
                put("tools", JSONArray().put(JSONObject().put("google_search", JSONObject())))
            } else if (expectJson) {
                put("generationConfig", JSONObject().put("responseMimeType", "application/json"))
            }
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent"
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        client.newCall(request).execute().use { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException(parseErrorMessage("Gemini API", response.code, bodyStr))
            }
            val candidates = JSONObject(bodyStr).getJSONArray("candidates")
            val parts = candidates.getJSONObject(0).getJSONObject("content").getJSONArray("parts")
            val text = parts.getJSONObject(0).getString("text")
            return stripCodeFences(text)
        }
    }

    private fun downloadBitmap(imageUrl: String): Bitmap {
        val uri = URI(imageUrl)
        require(uri.scheme.equals("https", ignoreCase = true)) { "Unsafe image URL scheme." }
        val request = Request.Builder().url(imageUrl).get().build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("Failed to download image (${resp.code})")
            val bytes = resp.body?.bytes() ?: throw IllegalStateException("Empty image body")
            return BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: throw IllegalStateException("Invalid image bytes")
        }
    }

    private fun validateHttpsBaseUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        require(trimmed.isNotEmpty()) { "Enter a Custom Base URL (https://...) in APIs Settings." }
        val parsed = URI(trimmed)
        require(parsed.scheme.equals("https", ignoreCase = true) && !parsed.host.isNullOrBlank()) {
            "Custom Base URL must be a valid https:// URL."
        }
        return trimmed
    }

    private fun stripCodeFences(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("```")) return trimmed
        val firstNewline = trimmed.indexOf('\n')
        val lastFence = trimmed.lastIndexOf("```")
        return if (firstNewline != -1 && lastFence > firstNewline) {
            trimmed.substring(firstNewline + 1, lastFence).trim()
        } else {
            trimmed
        }
    }

    private fun parseErrorMessage(providerLabel: String, code: Int, body: String): String {
        val extracted = try {
            val json = JSONObject(body)
            json.optJSONObject("error")?.optString("message")
                ?: json.optString("error").takeIf { it.isNotBlank() && !it.startsWith("{") }
                ?: json.optString("message")
        } catch (_: Exception) {
            null
        }
        return "$providerLabel error ($code): ${extracted?.takeIf { it.isNotBlank() } ?: "Request failed"}"
    }
}
