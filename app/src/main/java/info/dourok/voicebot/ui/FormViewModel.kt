package info.dourok.voicebot.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import info.dourok.voicebot.NavigationEvents
import info.dourok.voicebot.UiState
import info.dourok.voicebot.data.FormRepository
import info.dourok.voicebot.data.FormResult
import info.dourok.voicebot.data.model.SelfHostConfig
import info.dourok.voicebot.data.model.ServerFormData
import info.dourok.voicebot.data.model.ServerType
import info.dourok.voicebot.data.model.TransportType
import info.dourok.voicebot.data.model.ValidationResult
import info.dourok.voicebot.data.model.XiaoZhiConfig
import info.dourok.voicebot.domain.SubmitFormUseCase
import info.dourok.voicebot.domain.ValidateFormUseCase
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// :feature:form/ui/FormViewModel.kt
@HiltViewModel
class FormViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val validateFormUseCase: ValidateFormUseCase,
    private val submitFormUseCase: SubmitFormUseCase,
    private val repository: FormRepository,
    @NavigationEvents private val navigationEvents: MutableSharedFlow<String>
) : ViewModel() {
    private val _formState = MutableStateFlow(loadSavedForm())
    val formState = _formState.asStateFlow()

    private fun loadSavedForm(): ServerFormData {
        val sp = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val defaults = ServerFormData()
        val serverType = runCatching {
            ServerType.valueOf(sp.getString("last_server_type", defaults.serverType.name) ?: defaults.serverType.name)
        }.getOrDefault(defaults.serverType)
        val transportType = runCatching {
            TransportType.valueOf(sp.getString("last_transport_type", defaults.xiaoZhiConfig.transportType.name) ?: defaults.xiaoZhiConfig.transportType.name)
        }.getOrDefault(defaults.xiaoZhiConfig.transportType)
        return ServerFormData(
            serverType = serverType,
            xiaoZhiConfig = XiaoZhiConfig(
                webSocketUrl = sp.getString("last_xz_ws_url", defaults.xiaoZhiConfig.webSocketUrl) ?: defaults.xiaoZhiConfig.webSocketUrl,
                qtaUrl = sp.getString("last_xz_qta_url", defaults.xiaoZhiConfig.qtaUrl) ?: defaults.xiaoZhiConfig.qtaUrl,
                transportType = transportType
            ),
            selfHostConfig = SelfHostConfig(
                webSocketUrl = sp.getString("last_self_ws_url", defaults.selfHostConfig.webSocketUrl) ?: defaults.selfHostConfig.webSocketUrl
            )
        )
    }

    private fun saveFormConfig(form: ServerFormData) {
        context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE).edit()
            .putBoolean("has_connected_once", true)
            .putString("last_server_type", form.serverType.name)
            .putString("last_transport_type", form.xiaoZhiConfig.transportType.name)
            .putString("last_xz_ws_url", form.xiaoZhiConfig.webSocketUrl)
            .putString("last_xz_qta_url", form.xiaoZhiConfig.qtaUrl)
            .putString("last_self_ws_url", form.selfHostConfig.webSocketUrl)
            .apply()
    }

    private val _validationResult = MutableStateFlow(ValidationResult(true))
    val validationResult = _validationResult.asStateFlow()

    private val _uiState = MutableStateFlow<UiState>(UiState.Idle)
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.resultFlow.collect {
                when (it) {
                    FormResult.SelfHostResult -> navigationEvents.emit("chat")
                    is FormResult.XiaoZhiResult -> it.otaResult?.let {
                        if (it.activation != null) {
                            Log.d("FormViewModel", "activationFlow: $it")
                            navigationEvents.emit("activation")
                        } else {
                            navigationEvents.emit("chat")
                        }
                    }

                    null -> {} // ignore
                }
            }
        }
    }

    // 更新 ServerType
    fun updateServerType(serverType: ServerType) {
        _formState.update { it.copy(serverType = serverType) }
        validateForm()
    }

    // 更新 XiaoZhi 配置
    fun updateXiaoZhiConfig(updater: XiaoZhiConfig) {
        _formState.update { it.copy(xiaoZhiConfig = updater) }
        validateForm()
    }

    // 更新 SelfHost 配置
    fun updateSelfHostConfig(updater: SelfHostConfig) {
        _formState.update { it.copy(selfHostConfig = updater) }
        validateForm()
    }

    private fun validateForm() {
        _validationResult.value = validateFormUseCase(_formState.value)
    }

    fun submitForm() {
        viewModelScope.launch {
            val validation = validateFormUseCase(_formState.value)
            _validationResult.value = validation

            if (validation.isValid) {
                _uiState.value = UiState.Loading
                val current = _formState.value
                val result = submitFormUseCase(current)
                if (result.isSuccess) {
                    saveFormConfig(current)
                    _uiState.value = UiState.Success("提交成功")
                } else {
                    _uiState.value = UiState.Error("提交失败")
                }
            }
        }
    }
}