package com.example.data.settings

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class AiSettingsStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val _configs = MutableStateFlow(loadAllConfigs())
    val configs: StateFlow<Map<AiWorkflowStep, StepProviderConfig>> = _configs.asStateFlow()

    fun getConfig(step: AiWorkflowStep): StepProviderConfig =
        _configs.value[step] ?: StepProviderConfig(step = step)

    fun updateStepConfig(config: StepProviderConfig) {
        val cleanModel = config.modelId.trim().ifBlank { config.provider.defaultModelFor(config.step) }
        val cleanUrl = config.customBaseUrl.trim()
        val cleanKey = config.apiKey.trim()

        val editor = prefs.edit()
        val prefix = config.step.name
        editor.putString("${prefix}_provider", config.provider.name)
        editor.putString("${prefix}_model", cleanModel)
        editor.putString("${prefix}_url", cleanUrl)
        if (cleanKey.isEmpty()) {
            editor.remove("${prefix}_key_enc")
        } else {
            editor.putString("${prefix}_key_enc", encryptString(cleanKey))
        }
        editor.apply()

        _configs.value = loadAllConfigs()
    }

    fun applyProviderToAllTextSteps(
        provider: AiProvider,
        apiKey: String,
        modelId: String,
        customBaseUrl: String
    ) {
        AiWorkflowStep.entries
            .filter { it != AiWorkflowStep.COVER_ART }
            .forEach { step ->
                val resolvedModel = modelId.trim().ifBlank { provider.defaultModelFor(step) }
                updateStepConfig(
                    StepProviderConfig(
                        step = step,
                        provider = provider,
                        apiKey = apiKey,
                        modelId = resolvedModel,
                        customBaseUrl = customBaseUrl
                    )
                )
            }
    }

    fun resetStep(step: AiWorkflowStep) {
        updateStepConfig(StepProviderConfig(step = step))
    }

    fun resetAll() {
        prefs.edit().clear().apply()
        _configs.value = loadAllConfigs()
    }

    private fun loadAllConfigs(): Map<AiWorkflowStep, StepProviderConfig> =
        AiWorkflowStep.entries.associateWith { step ->
            val prefix = step.name
            val providerName = prefs.getString("${prefix}_provider", null)
            val provider = AiProvider.entries.firstOrNull { it.name == providerName }
                ?: AiProvider.BUILTIN_FIREBASE
            val model = prefs.getString("${prefix}_model", null)
                ?.takeIf { it.isNotBlank() }
                ?: provider.defaultModelFor(step)
            val url = prefs.getString("${prefix}_url", "").orEmpty()
            val encKey = prefs.getString("${prefix}_key_enc", null)
            val decryptedKey = if (!encKey.isNullOrBlank()) decryptString(encKey) else ""

            StepProviderConfig(
                step = step,
                provider = provider,
                apiKey = decryptedKey,
                modelId = model,
                customBaseUrl = url
            )
        }

    private fun getOrCreateAesKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGen.init(spec)
        return keyGen.generateKey()
    }

    private fun encryptString(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateAesKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val buffer = ByteBuffer.allocate(4 + iv.size + encrypted.size)
        buffer.putInt(iv.size)
        buffer.put(iv)
        buffer.put(encrypted)
        return Base64.encodeToString(buffer.array(), Base64.NO_WRAP)
    }

    private fun decryptString(encoded: String): String {
        return try {
            val raw = Base64.decode(encoded, Base64.NO_WRAP)
            val buffer = ByteBuffer.wrap(raw)
            val ivSize = buffer.int
            if (ivSize !in 12..16) return ""
            val iv = ByteArray(ivSize)
            buffer.get(iv)
            val cipherBytes = ByteArray(buffer.remaining())
            buffer.get(cipherBytes)

            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateAesKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        } catch (_: Exception) {
            ""
        }
    }

    companion object {
        private const val PREFS_NAME = "clipagent_ai_settings"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "clipagent_api_keys_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
