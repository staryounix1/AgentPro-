package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ai.ExternalAiClient
import com.example.data.settings.AiProvider
import com.example.data.settings.AiSettingsStore
import com.example.data.settings.AiWorkflowStep
import com.example.data.settings.StepProviderConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface StepTestStatus {
    data object Idle : StepTestStatus
    data object Testing : StepTestStatus
    data class Success(val message: String) : StepTestStatus
    data class Error(val message: String) : StepTestStatus
}

sealed interface ModelListStatus {
    data object Idle : ModelListStatus
    data object Loading : ModelListStatus
    data class Success(val models: List<String>) : ModelListStatus
    data class Error(val message: String) : ModelListStatus
}

class AiSettingsViewModel(
    private val settingsStore: AiSettingsStore,
    private val externalClient: ExternalAiClient = ExternalAiClient()
) : ViewModel() {

    val configs: StateFlow<Map<AiWorkflowStep, StepProviderConfig>> = settingsStore.configs

    private val _testStatuses = MutableStateFlow<Map<AiWorkflowStep, StepTestStatus>>(emptyMap())
    val testStatuses: StateFlow<Map<AiWorkflowStep, StepTestStatus>> = _testStatuses.asStateFlow()

    private val _modelStatuses = MutableStateFlow<Map<AiWorkflowStep, ModelListStatus>>(emptyMap())
    val modelStatuses: StateFlow<Map<AiWorkflowStep, ModelListStatus>> = _modelStatuses.asStateFlow()

    fun fetchModels(config: StepProviderConfig) {
        viewModelScope.launch {
            _modelStatuses.update { it + (config.step to ModelListStatus.Loading) }
            try {
                externalClient.fetchModels(config).fold(
                    onSuccess = { models ->
                        _modelStatuses.update { it + (config.step to ModelListStatus.Success(models)) }
                    },
                    onFailure = { err ->
                        _modelStatuses.update {
                            it + (config.step to ModelListStatus.Error(err.localizedMessage ?: "Could not load models"))
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _modelStatuses.update {
                    it + (config.step to ModelListStatus.Error(e.localizedMessage ?: "Could not load models"))
                }
            }
        }
    }

    fun saveStepConfig(config: StepProviderConfig) {
        settingsStore.updateStepConfig(config)
        _testStatuses.update { it + (config.step to StepTestStatus.Idle) }
    }

    fun applyToAllTextSteps(
        provider: AiProvider,
        apiKey: String,
        modelId: String,
        customBaseUrl: String
    ) {
        settingsStore.applyProviderToAllTextSteps(provider, apiKey, modelId, customBaseUrl)
        _testStatuses.value = emptyMap()
    }

    fun resetStep(step: AiWorkflowStep) {
        settingsStore.resetStep(step)
        _testStatuses.update { it + (step to StepTestStatus.Idle) }
    }

    fun resetAll() {
        settingsStore.resetAll()
        _testStatuses.value = emptyMap()
    }

    fun testStep(config: StepProviderConfig) {
        settingsStore.updateStepConfig(config)
        viewModelScope.launch {
            _testStatuses.update { it + (config.step to StepTestStatus.Testing) }
            try {
                val res = externalClient.testConnection(config)
                res.fold(
                    onSuccess = { msg ->
                        _testStatuses.update { it + (config.step to StepTestStatus.Success(msg)) }
                    },
                    onFailure = { err ->
                        _testStatuses.update {
                            it + (config.step to StepTestStatus.Error(err.localizedMessage ?: "Test failed"))
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _testStatuses.update {
                    it + (config.step to StepTestStatus.Error(e.localizedMessage ?: "Connection failed"))
                }
            }
        }
    }

    companion object {
        fun provideFactory(settingsStore: AiSettingsStore): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                AiSettingsViewModel(settingsStore)
            }
        }
    }
}
