package com.example.media

import android.content.Context
import android.media.MediaMetadataRetriever
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class GeneratedVoiceover(
    val file: File,
    val durationMs: Long,
    val languageUsed: String
)

class VoiceoverAudioEngine(private val context: Context) {

    suspend fun synthesizeVoiceover(
        scriptText: String,
        languageLabel: String,
        speechRate: Float = 1.0f
    ): GeneratedVoiceover = withContext(Dispatchers.IO) {
        val cleanText = scriptText
            .replace(Regex("[\\r\\n]+"), ". ")
            .replace(Regex("\\s{2,}"), " ")
            .trim()
        require(cleanText.isNotEmpty()) { "Script text is empty. Write or generate a script first." }

        val dir = File(context.cacheDir, "voiceovers").apply { mkdirs() }
        val outFile = File(dir, "vo_${System.currentTimeMillis()}.wav")

        val resolvedLocale = withTimeout(45_000L) {
            suspendCancellableCoroutine { cont ->
                var ttsRef: TextToSpeech? = null
                val utteranceId = "clipagent_vo_${UUID.randomUUID()}"

                fun cleanup() {
                    try {
                        ttsRef?.stop()
                        ttsRef?.shutdown()
                    } catch (_: Exception) {
                    }
                    ttsRef = null
                }

                cont.invokeOnCancellation { cleanup() }

                ttsRef = TextToSpeech(context.applicationContext) { initStatus ->
                    val tts = ttsRef
                    if (initStatus != TextToSpeech.SUCCESS || tts == null) {
                        cleanup()
                        if (cont.isActive) {
                            cont.resumeWithException(
                                IllegalStateException("Device Text-to-Speech engine is unavailable.")
                            )
                        }
                        return@TextToSpeech
                    }

                    val localeCandidates = when {
                        languageLabel.contains("Arabic", ignoreCase = true) ||
                            languageLabel.contains("Darija", ignoreCase = true) -> listOf(
                            Locale("ar", "MA"),
                            Locale("ar")
                        )
                        languageLabel.contains("French", ignoreCase = true) -> listOf(
                            Locale.FRANCE,
                            Locale.FRENCH
                        )
                        else -> listOf(Locale.US, Locale.ENGLISH)
                    }

                    var chosenLocale: Locale? = null
                    for (candidate in localeCandidates) {
                        val availability = tts.setLanguage(candidate)
                        if (availability != TextToSpeech.LANG_MISSING_DATA &&
                            availability != TextToSpeech.LANG_NOT_SUPPORTED
                        ) {
                            chosenLocale = candidate
                            break
                        }
                    }

                    if (chosenLocale == null) {
                        val fallback = Locale.getDefault()
                        val fbAvail = tts.setLanguage(fallback)
                        if (fbAvail != TextToSpeech.LANG_MISSING_DATA &&
                            fbAvail != TextToSpeech.LANG_NOT_SUPPORTED
                        ) {
                            chosenLocale = fallback
                        }
                    }

                    if (chosenLocale == null) {
                        cleanup()
                        if (cont.isActive) {
                            cont.resumeWithException(
                                IllegalStateException(
                                    "No voice pack installed for $languageLabel. Install Speech Services voices in Android Settings or switch script language."
                                )
                            )
                        }
                        return@TextToSpeech
                    }

                    tts.setSpeechRate(speechRate.coerceIn(0.6f, 1.6f))
                    tts.setPitch(1.0f)

                    tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(id: String?) = Unit

                        override fun onDone(id: String?) {
                            if (id != utteranceId) return
                            cleanup()
                            if (cont.isActive) {
                                cont.resume(chosenLocale.displayLanguage)
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(id: String?) {
                            if (id != utteranceId) return
                            cleanup()
                            if (cont.isActive) {
                                cont.resumeWithException(
                                    IllegalStateException("Voiceover synthesis failed.")
                                )
                            }
                        }

                        override fun onError(id: String?, errorCode: Int) {
                            if (id != utteranceId) return
                            cleanup()
                            if (cont.isActive) {
                                cont.resumeWithException(
                                    IllegalStateException("Voiceover synthesis error ($errorCode).")
                                )
                            }
                        }
                    })

                    val params = Bundle()
                    val queueRes = tts.synthesizeToFile(cleanText, params, outFile, utteranceId)
                    if (queueRes != TextToSpeech.SUCCESS) {
                        cleanup()
                        if (cont.isActive) {
                            cont.resumeWithException(
                                IllegalStateException("Unable to start TTS voiceover synthesis.")
                            )
                        }
                    }
                }
            }
        }

        if (!outFile.exists() || outFile.length() < 128L) {
            throw IllegalStateException(
                "Generated voiceover file was empty. Check that a voice pack for $languageLabel is installed on device."
            )
        }

        val durationMs = probeAudioDurationMs(outFile)
        GeneratedVoiceover(
            file = outFile,
            durationMs = durationMs,
            languageUsed = resolvedLocale
        )
    }

    private fun probeAudioDurationMs(file: File): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtLeast(500L)
                ?: 4_000L
        } catch (_: Exception) {
            4_000L
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }
}
