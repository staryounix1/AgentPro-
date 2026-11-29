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
import com.example.data.model.ChecklistStep
import com.example.data.model.ContentProject
import com.example.data.model.ProjectStatus
import com.example.data.repository.ContentRepository
import com.example.data.settings.ContentCategory
import com.example.data.settings.ContentIdea
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

sealed interface ProjectsUiState {
    data object Loading : ProjectsUiState
    data class Success(val projects: List<ContentProject>) : ProjectsUiState
    data class Error(val message: String) : ProjectsUiState
}

sealed interface IdeaGenState {
    data object Idle : IdeaGenState
    data object Loading : IdeaGenState
    data class Success(val ideas: List<ContentIdea>) : IdeaGenState
    data class Error(val message: String) : IdeaGenState
}

sealed interface AiTaskState {
    data object Idle : AiTaskState
    data class Loading(val label: String) : AiTaskState
    data class Streaming(val partialText: String) : AiTaskState
    data class Success(val message: String) : AiTaskState
    data class Error(val message: String) : AiTaskState
}

sealed interface CoverGenState {
    data object Idle : CoverGenState
    data object Loading : CoverGenState
    data class Success(val bitmap: Bitmap) : CoverGenState
    data class Error(val message: String) : CoverGenState
}

class StudioViewModel(
    private val repository: ContentRepository,
    private val aiRepository: CreatorAiRepository,
    private val currentUserId: String
) : ViewModel() {

    val projectsState: StateFlow<ProjectsUiState> = repository.observeProjects(currentUserId)
        .map<List<ContentProject>, ProjectsUiState> { ProjectsUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing projects", rootError)
            emit(ProjectsUiState.Error(rootError.message ?: "Failed to load projects"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = ProjectsUiState.Loading
        )

    private val _selectedProjectId = MutableStateFlow<String?>(null)
    val selectedProjectId: StateFlow<String?> = _selectedProjectId.asStateFlow()

    private val _ideaGenState = MutableStateFlow<IdeaGenState>(IdeaGenState.Idle)
    val ideaGenState: StateFlow<IdeaGenState> = _ideaGenState.asStateFlow()

    private val _aiTaskState = MutableStateFlow<AiTaskState>(AiTaskState.Idle)
    val aiTaskState: StateFlow<AiTaskState> = _aiTaskState.asStateFlow()

    private val _coverGenState = MutableStateFlow<CoverGenState>(CoverGenState.Idle)
    val coverGenState: StateFlow<CoverGenState> = _coverGenState.asStateFlow()

    private val _captionGenLoading = MutableStateFlow(false)
    val captionGenLoading: StateFlow<Boolean> = _captionGenLoading.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun selectProject(projectId: String) {
        _selectedProjectId.value = projectId
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun resetAiTaskState() {
        _aiTaskState.value = AiTaskState.Idle
    }

    fun clearIdeas() {
        _ideaGenState.value = IdeaGenState.Idle
    }

    fun generateIdeas(
        niche: String,
        audience: String,
        platform: String,
        language: String
    ) {
        val cleanNiche = niche.trim()
        if (cleanNiche.isEmpty()) {
            _ideaGenState.value = IdeaGenState.Error("Enter your niche or topic area first.")
            return
        }
        viewModelScope.launch {
            _ideaGenState.value = IdeaGenState.Loading
            try {
                val ideas = aiRepository.generateContentIdeas(
                    niche = cleanNiche,
                    audience = audience.trim(),
                    platform = platform,
                    language = language
                )
                if (ideas.isEmpty()) {
                    _ideaGenState.value = IdeaGenState.Error("No ideas were returned. Try refining your niche.")
                } else {
                    _ideaGenState.value = IdeaGenState.Success(ideas)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Idea generation timed out", e)
                _ideaGenState.value = IdeaGenState.Error("Idea generation timed out after 60s.")
            } catch (e: QuotaExceededException) {
                Log.e(TAG, "Idea generation quota exceeded", e)
                _ideaGenState.value = IdeaGenState.Error("AI quota reached. Try another provider in APIs Settings.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Idea generation failed", e)
                _ideaGenState.value = IdeaGenState.Error(e.localizedMessage ?: "Failed to generate ideas.")
            }
        }
    }

    fun generateAndSavePack(
        topic: String,
        category: ContentCategory,
        platform: String,
        targetDuration: String,
        language: String,
        onCreated: (String) -> Unit
    ) {
        val cleanTopic = topic.trim()
        if (cleanTopic.isEmpty()) {
            _aiTaskState.value = AiTaskState.Error("Enter a video topic or idea first.")
            return
        }
        viewModelScope.launch {
            _aiTaskState.value = AiTaskState.Loading(
                "Running ${category.shortLabel} (${category.arabicLabel}) Mega-Prompt..."
            )
            try {
                val pack = aiRepository.generateFullContentPack(
                    topic = cleanTopic,
                    category = category,
                    platform = platform,
                    targetDuration = targetDuration,
                    language = language
                )
                val saveResult = repository.createProjectFromPack(
                    topic = cleanTopic,
                    platform = platform,
                    tone = category.name,
                    targetDuration = targetDuration,
                    language = language,
                    pack = pack
                )
                saveResult.fold(
                    onSuccess = { newId ->
                        _selectedProjectId.value = newId
                        _aiTaskState.value = AiTaskState.Success("Full production pack ready!")
                        onCreated(newId)
                    },
                    onFailure = { err ->
                        _aiTaskState.value = AiTaskState.Error(
                            err.localizedMessage ?: "Generated pack, but failed to save to cloud."
                        )
                    }
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Content pack generation timed out", e)
                _aiTaskState.value = AiTaskState.Error("AI generation timed out after 60s. Please retry.")
            } catch (e: QuotaExceededException) {
                Log.e(TAG, "AI quota exceeded", e)
                _aiTaskState.value = AiTaskState.Error("AI rate limit reached. Please wait a moment and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate content pack", e)
                _aiTaskState.value = AiTaskState.Error(e.localizedMessage ?: "Failed to generate content pack.")
            }
        }
    }

    fun polishScriptWithStreaming(
        project: ContentProject,
        instruction: String,
        onScriptUpdated: (String) -> Unit
    ) {
        val source = project.scriptText.trim().ifBlank { project.topic }
        viewModelScope.launch {
            _aiTaskState.value = AiTaskState.Loading("Rewriting script...")
            val builder = StringBuilder()
            try {
                withTimeout(60_000L) {
                    aiRepository.streamScriptRewrite(
                        currentScript = source,
                        instruction = instruction,
                        language = project.language
                    ).collect { chunk ->
                        builder.append(chunk)
                        val partial = builder.toString()
                        _aiTaskState.value = AiTaskState.Streaming(partial)
                        onScriptUpdated(partial)
                    }
                }
                val finalScript = builder.toString().trim().take(12_000)
                if (finalScript.isNotEmpty()) {
                    onScriptUpdated(finalScript)
                    repository.updateProjectFields(
                        project.id,
                        mapOf("scriptText" to finalScript)
                    )
                    _aiTaskState.value = AiTaskState.Success("Script updated & saved.")
                } else {
                    _aiTaskState.value = AiTaskState.Error("AI returned an empty script.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Script rewrite timed out", e)
                _aiTaskState.value = AiTaskState.Error("Script rewrite timed out.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Script rewrite failed", e)
                _aiTaskState.value = AiTaskState.Error(e.localizedMessage ?: "Script rewrite failed.")
            }
        }
    }

    fun regenerateCaptionAndTags(
        project: ContentProject,
        onUpdated: (String, List<String>) -> Unit
    ) {
        viewModelScope.launch {
            _captionGenLoading.value = true
            try {
                val (caption, tags) = aiRepository.optimizeCaptionAndHashtags(
                    topic = project.topic,
                    script = project.scriptText,
                    platform = project.platform,
                    language = project.language
                )
                onUpdated(caption, tags)
                saveCaptionAndTags(project.id, caption, tags)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Caption optimization failed", e)
                _statusMessage.value = e.localizedMessage ?: "Failed to optimize caption."
            } finally {
                _captionGenLoading.value = false
            }
        }
    }

    fun saveScriptEdits(projectId: String, scriptText: String, selectedHook: String) {
        viewModelScope.launch {
            val res = repository.updateProjectFields(
                projectId,
                mapOf(
                    "scriptText" to scriptText.trim().take(12_000),
                    "selectedHook" to selectedHook.trim().take(300)
                )
            )
            res.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Could not save script."
            }
        }
    }

    fun toggleChecklistStep(project: ContentProject, step: ChecklistStep) {
        val nextMask = project.toggleStepMask(step)
        viewModelScope.launch {
            val updates = mutableMapOf<String, Any>("checklistMask" to nextMask)
            if (nextMask == 31L) {
                updates["status"] = ProjectStatus.READY.name
            }
            val res = repository.updateProjectFields(project.id, updates)
            res.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to update checklist."
            }
        }
    }

    fun saveCaptionAndTags(projectId: String, caption: String, hashtags: List<String>) {
        viewModelScope.launch {
            val cleanTags = hashtags.map { it.trim() }.filter { it.isNotEmpty() }.take(30)
            val res = repository.updateProjectFields(
                projectId,
                mapOf(
                    "caption" to caption.trim().take(3000),
                    "hashtags" to cleanTags
                )
            )
            res.onSuccess {
                _statusMessage.value = "Caption & hashtags saved."
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to save caption."
            }
        }
    }

    fun saveEditingNotes(projectId: String, notes: String) {
        viewModelScope.launch {
            repository.updateProjectFields(
                projectId,
                mapOf("editingNotes" to notes.trim().take(5000))
            )
        }
    }

    fun generateCoverArt(
        projectId: String?,
        prompt: String,
        styleLabel: String,
        aspect: CoverAspect
    ) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) {
            _coverGenState.value = CoverGenState.Error("Describe your cover visual first.")
            return
        }
        viewModelScope.launch {
            _coverGenState.value = CoverGenState.Loading
            try {
                val bitmap = aiRepository.generateCoverImage(
                    promptText = cleanPrompt,
                    styleLabel = styleLabel,
                    aspect = aspect
                )
                _coverGenState.value = CoverGenState.Success(bitmap)
                if (!projectId.isNullOrBlank()) {
                    repository.updateProjectFields(
                        projectId,
                        mapOf("coverPrompt" to cleanPrompt.take(1000))
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Cover generation timed out", e)
                _coverGenState.value = CoverGenState.Error("Cover generation timed out after 60s.")
            } catch (e: QuotaExceededException) {
                Log.e(TAG, "Cover quota exceeded", e)
                _coverGenState.value = CoverGenState.Error("Image generation quota exceeded. Please try again later.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Cover generation failed", e)
                _coverGenState.value = CoverGenState.Error(e.localizedMessage ?: "Cover generation failed.")
            }
        }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            val res = repository.deleteProject(projectId)
            res.onSuccess {
                if (_selectedProjectId.value == projectId) {
                    _selectedProjectId.value = null
                }
                _statusMessage.value = "Project deleted."
            }.onFailure {
                _statusMessage.value = it.localizedMessage ?: "Failed to delete project."
            }
        }
    }

    companion object {
        private const val TAG = "StudioViewModel"

        fun provideFactory(
            repository: ContentRepository,
            aiRepository: CreatorAiRepository,
            currentUserId: String
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                StudioViewModel(repository, aiRepository, currentUserId)
            }
        }
    }
}
