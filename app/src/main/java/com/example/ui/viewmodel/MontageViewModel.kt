package com.example.ui.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ai.CreatorAiRepository
import com.example.data.model.VideoClipSegment
import com.example.media.GeneratedVoiceover
import com.example.media.VideoMontageEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

sealed interface ExportUiState {
    data object Idle : ExportUiState
    data class Exporting(val progressPercent: Int) : ExportUiState
    data class Completed(val file: File, val savedToGallery: Boolean = false) : ExportUiState
    data class Error(val message: String) : ExportUiState
}

sealed interface MontagePlanState {
    data object Idle : MontagePlanState
    data object Loading : MontagePlanState
    data class Success(val planText: String) : MontagePlanState
    data class Error(val message: String) : MontagePlanState
}

class MontageViewModel(
    private val montageEngine: VideoMontageEngine,
    private val aiRepository: CreatorAiRepository
) : ViewModel() {

    private val _clips = MutableStateFlow<List<VideoClipSegment>>(emptyList())
    val clips: StateFlow<List<VideoClipSegment>> = _clips.asStateFlow()

    private val _activeClipId = MutableStateFlow<String?>(null)
    val activeClipId: StateFlow<String?> = _activeClipId.asStateFlow()

    private val _exportState = MutableStateFlow<ExportUiState>(ExportUiState.Idle)
    val exportState: StateFlow<ExportUiState> = _exportState.asStateFlow()

    private val _montagePlanState = MutableStateFlow<MontagePlanState>(MontagePlanState.Idle)
    val montagePlanState: StateFlow<MontagePlanState> = _montagePlanState.asStateFlow()

    private val _targetHeight = MutableStateFlow(1080)
    val targetHeight: StateFlow<Int> = _targetHeight.asStateFlow()

    private val _voiceoverAudio = MutableStateFlow<GeneratedVoiceover?>(null)
    val voiceoverAudio: StateFlow<GeneratedVoiceover?> = _voiceoverAudio.asStateFlow()

    private val _muteClipsWithVoiceover = MutableStateFlow(false)
    val muteClipsWithVoiceover: StateFlow<Boolean> = _muteClipsWithVoiceover.asStateFlow()

    fun loadProducedAssets(
        videoFiles: List<File>,
        voiceover: GeneratedVoiceover?,
        replaceExisting: Boolean = true
    ) {
        viewModelScope.launch {
            if (videoFiles.isNotEmpty()) {
                val inspected = videoFiles.filter { it.exists() && it.length() > 0L }
                    .map { file -> montageEngine.inspectClip(Uri.fromFile(file)) }
                if (inspected.isNotEmpty()) {
                    _clips.update { existing ->
                        if (replaceExisting) inspected else existing + inspected
                    }
                    _activeClipId.value = inspected.first().id
                }
            }
            if (voiceover != null) {
                _voiceoverAudio.value = voiceover
            }
            _exportState.value = ExportUiState.Idle
        }
    }

    fun clearVoiceoverAudio() {
        _voiceoverAudio.value = null
    }

    fun toggleMuteClipsWithVoiceover() {
        _muteClipsWithVoiceover.update { !it }
    }

    fun addPickedVideos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val inspected = uris.map { uri -> montageEngine.inspectClip(uri) }
            _clips.update { existing -> existing + inspected }
            if (_activeClipId.value == null) {
                _activeClipId.value = inspected.firstOrNull()?.id
            }
        }
    }

    fun selectClip(clipId: String) {
        _activeClipId.value = clipId
    }

    fun updateTrimRange(clipId: String, startMs: Long, endMs: Long) {
        _clips.update { list ->
            list.map { clip ->
                if (clip.id == clipId) {
                    val safeStart = startMs.coerceIn(0L, (clip.durationMs - 300L).coerceAtLeast(0L))
                    val safeEnd = endMs.coerceIn(safeStart + 300L, clip.durationMs.coerceAtLeast(safeStart + 300L))
                    clip.copy(startMs = safeStart, endMs = safeEnd)
                } else {
                    clip
                }
            }
        }
    }

    fun updateClipSpeed(clipId: String, speed: Float) {
        _clips.update { list ->
            list.map { if (it.id == clipId) it.copy(speed = speed) else it }
        }
    }

    fun toggleClipMute(clipId: String) {
        _clips.update { list ->
            list.map { if (it.id == clipId) it.copy(muteAudio = !it.muteAudio) else it }
        }
    }

    fun moveClipUp(clipId: String) {
        _clips.update { list ->
            val idx = list.indexOfFirst { it.id == clipId }
            if (idx > 0) {
                list.toMutableList().apply {
                    val item = removeAt(idx)
                    add(idx - 1, item)
                }
            } else list
        }
    }

    fun moveClipDown(clipId: String) {
        _clips.update { list ->
            val idx = list.indexOfFirst { it.id == clipId }
            if (idx >= 0 && idx < list.lastIndex) {
                list.toMutableList().apply {
                    val item = removeAt(idx)
                    add(idx + 1, item)
                }
            } else list
        }
    }

    fun removeClip(clipId: String) {
        _clips.update { list -> list.filterNot { it.id == clipId } }
        if (_activeClipId.value == clipId) {
            _activeClipId.value = _clips.value.firstOrNull()?.id
        }
    }

    fun setTargetResolution(height: Int) {
        _targetHeight.value = height
    }

    fun generateAiCutPlan(projectScript: String, platform: String, onSaveNotes: (String) -> Unit) {
        val currentClips = _clips.value
        val descriptions = if (currentClips.isEmpty()) {
            listOf("Opening hook shot (3s)", "Main explanation A-roll (25s)", "B-roll demonstration (15s)")
        } else {
            currentClips.mapIndexed { i, clip ->
                val trimmedSec = clip.trimmedDurationMs / 1000f
                "Clip ${i + 1}: ${clip.displayName} (${String.format("%.1fs", trimmedSec)}, speed ${clip.speed}x)"
            }
        }
        viewModelScope.launch {
            _montagePlanState.value = MontagePlanState.Loading
            try {
                val plan = aiRepository.generateMontageCutPlan(
                    clipDescriptions = descriptions,
                    projectScript = projectScript,
                    platform = platform
                )
                _montagePlanState.value = MontagePlanState.Success(plan)
                onSaveNotes(plan)
            } catch (e: TimeoutCancellationException) {
                _montagePlanState.value = MontagePlanState.Error("Montage AI timed out after 60s.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI montage plan failed", e)
                _montagePlanState.value = MontagePlanState.Error(e.localizedMessage ?: "Failed to generate cut plan.")
            }
        }
    }

    fun startExport() {
        val currentClips = _clips.value
        _exportState.value = ExportUiState.Exporting(0)
        montageEngine.startExport(
            clips = currentClips,
            targetHeight = _targetHeight.value,
            voiceoverFile = _voiceoverAudio.value?.file,
            muteClipsWhenVoiceover = _muteClipsWithVoiceover.value,
            onProgress = { pct ->
                _exportState.value = ExportUiState.Exporting(pct.coerceIn(0, 100))
            },
            onCompleted = { file ->
                _exportState.value = ExportUiState.Completed(file = file, savedToGallery = false)
            },
            onError = { msg ->
                _exportState.value = ExportUiState.Error(msg)
            }
        )
    }

    fun cancelExport() {
        montageEngine.cancelExport()
        _exportState.value = ExportUiState.Idle
    }

    fun saveExportToGallery(file: File) {
        viewModelScope.launch {
            montageEngine.saveVideoToGallery(file).onSuccess {
                _exportState.value = ExportUiState.Completed(file = file, savedToGallery = true)
            }.onFailure { err ->
                _exportState.value = ExportUiState.Error(err.localizedMessage ?: "Failed to save to gallery.")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        montageEngine.cancelExport()
    }

    companion object {
        private const val TAG = "MontageViewModel"

        fun provideFactory(
            montageEngine: VideoMontageEngine,
            aiRepository: CreatorAiRepository
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                MontageViewModel(montageEngine, aiRepository)
            }
        }
    }
}
