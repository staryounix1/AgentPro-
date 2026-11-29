package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ai.CoverAspect
import com.example.data.ai.CreatorAiRepository
import com.example.data.model.CameraMotionType
import com.example.data.model.ProductionScene
import com.example.media.GeneratedVoiceover
import com.example.media.SceneMotionRenderer
import com.example.media.VoiceoverAudioEngine
import com.google.firebase.ai.type.QuotaExceededException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class SceneAssetState(
    val sceneNumber: Int,
    val imageBitmap: Bitmap? = null,
    val isGeneratingImage: Boolean = false,
    val imageError: String? = null,
    val animatedClipFile: File? = null,
    val isAnimatingClip: Boolean = false,
    val motionError: String? = null
)

data class Stage3PipelineUiState(
    val activeProjectId: String? = null,
    val sceneAssets: Map<Int, SceneAssetState> = emptyMap(),
    val voiceover: GeneratedVoiceover? = null,
    val isSynthesizingVoice: Boolean = false,
    val voiceError: String? = null,
    val isRunningFullPipeline: Boolean = false,
    val pipelineStatusLabel: String? = null
)

class ProductionPipelineViewModel(
    private val aiRepository: CreatorAiRepository,
    private val motionRenderer: SceneMotionRenderer,
    private val voiceoverEngine: VoiceoverAudioEngine
) : ViewModel() {

    private val _state = MutableStateFlow(Stage3PipelineUiState())
    val state: StateFlow<Stage3PipelineUiState> = _state.asStateFlow()

    fun bindProject(projectId: String) {
        if (_state.value.activeProjectId != projectId) {
            _state.value = Stage3PipelineUiState(activeProjectId = projectId)
        }
    }

    fun generateSceneImage(
        scene: ProductionScene,
        promptOverride: String,
        styleLabel: String,
        aspect: CoverAspect
    ) {
        val cleanPrompt = promptOverride.trim().ifBlank { scene.imagePrompt }
        viewModelScope.launch {
            generateSceneImageInternal(
                sceneNumber = scene.sceneNumber,
                prompt = cleanPrompt,
                styleLabel = styleLabel,
                aspect = aspect
            )
        }
    }

    fun animateSceneImage(
        scene: ProductionScene,
        motionPromptOverride: String,
        aspect: CoverAspect,
        durationMs: Long = 4_000L
    ) {
        val bitmap = _state.value.sceneAssets[scene.sceneNumber]?.imageBitmap
        if (bitmap == null) {
            updateScene(scene.sceneNumber) {
                it.copy(motionError = "Generate this scene's image first before animating it.")
            }
            return
        }
        viewModelScope.launch {
            val motionType = CameraMotionType.fromMotionPrompt(
                motionPromptOverride.ifBlank { scene.motionPrompt }
            )
            animateSceneInternal(
                sceneNumber = scene.sceneNumber,
                bitmap = bitmap,
                motionType = motionType,
                aspect = aspect,
                durationMs = durationMs
            )
        }
    }

    fun synthesizeVoiceover(
        scriptText: String,
        languageLabel: String,
        speechRate: Float = 1.0f
    ) {
        viewModelScope.launch {
            synthesizeVoiceInternal(scriptText, languageLabel, speechRate)
        }
    }

    fun runAllStage3Assets(
        scenes: List<ProductionScene>,
        scriptText: String,
        languageLabel: String,
        styleLabel: String,
        aspect: CoverAspect,
        speechRate: Float = 1.0f
    ) {
        if (_state.value.isRunningFullPipeline) return
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isRunningFullPipeline = true,
                    pipelineStatusLabel = "Starting Stage 3 asset pipeline..."
                )
            }
            try {
                // 1. Voiceover synthesis first (fast, measures total audio length)
                if (_state.value.voiceover == null && scriptText.isNotBlank()) {
                    _state.update { it.copy(pipelineStatusLabel = "Synthesizing voiceover audio...") }
                    synthesizeVoiceInternal(scriptText, languageLabel, speechRate)
                }

                // Target per-scene duration matches voiceover length if available (min 3.5s per scene)
                val voDurationMs = _state.value.voiceover?.durationMs ?: 0L
                val perSceneDurationMs = if (voDurationMs > 0L && scenes.isNotEmpty()) {
                    (voDurationMs / scenes.size).coerceIn(3_200L, 9_000L)
                } else {
                    4_000L
                }

                // 2. Generate image + animate motion clip per scene
                for ((idx, scene) in scenes.withIndex()) {
                    _state.update {
                        it.copy(
                            pipelineStatusLabel = "Scene ${idx + 1}/${scenes.size}: Generating image..."
                        )
                    }
                    val existingBitmap = _state.value.sceneAssets[scene.sceneNumber]?.imageBitmap
                    val bitmap = existingBitmap ?: generateSceneImageInternal(
                        sceneNumber = scene.sceneNumber,
                        prompt = scene.imagePrompt,
                        styleLabel = styleLabel,
                        aspect = aspect
                    )
                    if (bitmap != null && _state.value.sceneAssets[scene.sceneNumber]?.animatedClipFile == null) {
                        _state.update {
                            it.copy(
                                pipelineStatusLabel = "Scene ${idx + 1}/${scenes.size}: Animating camera motion..."
                            )
                        }
                        val motionType = CameraMotionType.fromMotionPrompt(scene.motionPrompt)
                            .takeIf { it != CameraMotionType.ZOOM_IN || scene.cameraMove == CameraMotionType.ZOOM_IN }
                            ?: scene.cameraMove
                        animateSceneInternal(
                            sceneNumber = scene.sceneNumber,
                            bitmap = bitmap,
                            motionType = motionType,
                            aspect = aspect,
                            durationMs = perSceneDurationMs
                        )
                    }
                }
            } finally {
                _state.update {
                    it.copy(
                        isRunningFullPipeline = false,
                        pipelineStatusLabel = null
                    )
                }
            }
        }
    }

    private suspend fun generateSceneImageInternal(
        sceneNumber: Int,
        prompt: String,
        styleLabel: String,
        aspect: CoverAspect
    ): Bitmap? {
        updateScene(sceneNumber) {
            it.copy(isGeneratingImage = true, imageError = null)
        }
        return try {
            val bitmap = aiRepository.generateCoverImage(
                promptText = prompt,
                styleLabel = styleLabel,
                aspect = aspect
            )
            updateScene(sceneNumber) {
                it.copy(imageBitmap = bitmap, isGeneratingImage = false, imageError = null)
            }
            bitmap
        } catch (e: TimeoutCancellationException) {
            updateScene(sceneNumber) {
                it.copy(isGeneratingImage = false, imageError = "Image generation timed out after 60s.")
            }
            null
        } catch (e: QuotaExceededException) {
            updateScene(sceneNumber) {
                it.copy(isGeneratingImage = false, imageError = "Image AI quota exceeded. Try another Cover engine in APIs.")
            }
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Scene $sceneNumber image failed", e)
            updateScene(sceneNumber) {
                it.copy(
                    isGeneratingImage = false,
                    imageError = e.localizedMessage ?: "Failed to generate scene image."
                )
            }
            null
        }
    }

    private suspend fun animateSceneInternal(
        sceneNumber: Int,
        bitmap: Bitmap,
        motionType: CameraMotionType,
        aspect: CoverAspect,
        durationMs: Long
    ) {
        updateScene(sceneNumber) {
            it.copy(isAnimatingClip = true, motionError = null)
        }
        try {
            val clipFile = motionRenderer.renderAnimatedClip(
                bitmap = bitmap,
                motionType = motionType,
                aspect = aspect,
                durationMs = durationMs,
                sceneNumber = sceneNumber
            )
            updateScene(sceneNumber) {
                it.copy(animatedClipFile = clipFile, isAnimatingClip = false, motionError = null)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Scene $sceneNumber animation failed", e)
            updateScene(sceneNumber) {
                it.copy(
                    isAnimatingClip = false,
                    motionError = e.localizedMessage ?: "Failed to animate scene clip."
                )
            }
        }
    }

    private suspend fun synthesizeVoiceInternal(
        scriptText: String,
        languageLabel: String,
        speechRate: Float
    ) {
        _state.update { it.copy(isSynthesizingVoice = true, voiceError = null) }
        try {
            val generated = voiceoverEngine.synthesizeVoiceover(
                scriptText = scriptText,
                languageLabel = languageLabel,
                speechRate = speechRate
            )
            _state.update {
                it.copy(voiceover = generated, isSynthesizingVoice = false, voiceError = null)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Voiceover synthesis failed", e)
            _state.update {
                it.copy(
                    isSynthesizingVoice = false,
                    voiceError = e.localizedMessage ?: "Voiceover synthesis failed."
                )
            }
        }
    }

    private fun updateScene(sceneNumber: Int, transform: (SceneAssetState) -> SceneAssetState) {
        _state.update { current ->
            val prev = current.sceneAssets[sceneNumber] ?: SceneAssetState(sceneNumber)
            val updatedMap = current.sceneAssets.toMutableMap().apply {
                put(sceneNumber, transform(prev))
            }
            current.copy(sceneAssets = updatedMap)
        }
    }

    companion object {
        private const val TAG = "ProductionPipelineVM"

        fun provideFactory(
            aiRepository: CreatorAiRepository,
            motionRenderer: SceneMotionRenderer,
            voiceoverEngine: VoiceoverAudioEngine
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                ProductionPipelineViewModel(aiRepository, motionRenderer, voiceoverEngine)
            }
        }
    }
}
