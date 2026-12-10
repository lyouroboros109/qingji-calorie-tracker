package com.jlsw.calorietracker.ui.update

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jlsw.calorietracker.data.local.HealthRepository
import com.jlsw.calorietracker.data.local.UpdateConfigPrefs
import com.jlsw.calorietracker.data.update.GitHubReleaseUpdater
import com.jlsw.calorietracker.data.update.ReleaseInfo
import com.jlsw.calorietracker.data.update.UpdateCheckResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class AppUpdateUiState(
    val currentVersion: String = "0.2.0",
    val checking: Boolean = false,
    val availableRelease: ReleaseInfo? = null,
    val downloading: Boolean = false,
    val downloadProgress: Float = 0f,
    val downloadedApk: File? = null,
    val statusMessage: String? = null,
    val isError: Boolean = false,
    val showDialog: Boolean = false
)

class AppUpdateViewModel(
    private val repository: HealthRepository,
    private val updater: GitHubReleaseUpdater,
    private val currentVersion: String
) : ViewModel() {

    private var hasAutoCheckedThisSession = false
    private var dismissedTagThisSession: String? = null

    private val _uiState = MutableStateFlow(AppUpdateUiState(currentVersion = currentVersion))
    val uiState: StateFlow<AppUpdateUiState> = _uiState.asStateFlow()

    fun checkSilentlyOnce() {
        if (hasAutoCheckedThisSession) return
        hasAutoCheckedThisSession = true
        viewModelScope.launch {
            val config = repository.getUpdateConfigOnce()
            if (!config.autoCheckOnLaunch || config.githubToken.isBlank() || config.githubRepo.isBlank()) {
                return@launch
            }
            val res = updater.checkLatestRelease(config, currentVersion)
            res.onSuccess { outcome ->
                if (outcome is UpdateCheckResult.Available &&
                    outcome.release.tagName != dismissedTagThisSession
                ) {
                    _uiState.update {
                        it.copy(
                            availableRelease = outcome.release,
                            downloadedApk = null,
                            downloadProgress = 0f,
                            statusMessage = "发现新版本 ${outcome.release.tagName}",
                            isError = false,
                            showDialog = true
                        )
                    }
                }
            }
        }
    }

    fun checkManually(overrideConfig: UpdateConfigPrefs? = null) {
        if (_uiState.value.checking || _uiState.value.downloading) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    checking = true,
                    statusMessage = "正在连接 GitHub 检查最新版本...",
                    isError = false
                )
            }
            val config = overrideConfig ?: repository.getUpdateConfigOnce()
            val res = updater.checkLatestRelease(config, currentVersion)
            res.fold(
                onSuccess = { outcome ->
                    when (outcome) {
                        is UpdateCheckResult.Available -> {
                            _uiState.update {
                                it.copy(
                                    checking = false,
                                    availableRelease = outcome.release,
                                    downloadedApk = null,
                                    downloadProgress = 0f,
                                    statusMessage = "发现新版本 ${outcome.release.tagName}",
                                    isError = false,
                                    showDialog = true
                                )
                            }
                        }
                        is UpdateCheckResult.UpToDate -> {
                            _uiState.update {
                                it.copy(
                                    checking = false,
                                    availableRelease = null,
                                    statusMessage = "当前已是最新版本（v$currentVersion，仓库最新 ${outcome.latestTag}）",
                                    isError = false,
                                    showDialog = false
                                )
                            }
                        }
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            checking = false,
                            statusMessage = err.message ?: "检查更新失败",
                            isError = true
                        )
                    }
                }
            )
        }
    }

    fun downloadAvailableApk(destFile: File) {
        val release = _uiState.value.availableRelease ?: return
        if (_uiState.value.downloading) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    downloading = true,
                    downloadProgress = 0f,
                    downloadedApk = null,
                    statusMessage = "正在从私人仓库下载 ${release.apkAssetName}...",
                    isError = false
                )
            }
            val config = repository.getUpdateConfigOnce()
            val res = updater.downloadApk(
                config = config,
                assetApiUrl = release.apkAssetApiUrl,
                destFile = destFile,
                onProgress = { p ->
                    _uiState.update { it.copy(downloadProgress = p) }
                }
            )
            res.fold(
                onSuccess = { file ->
                    _uiState.update {
                        it.copy(
                            downloading = false,
                            downloadProgress = 1f,
                            downloadedApk = file,
                            statusMessage = "安装包已就绪，点击「立即安装」即可覆盖更新",
                            isError = false
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            downloading = false,
                            statusMessage = err.message ?: "安装包下载失败",
                            isError = true
                        )
                    }
                }
            )
        }
    }

    fun reopenDialogIfAvailable() {
        if (_uiState.value.availableRelease != null) {
            _uiState.update { it.copy(showDialog = true) }
        }
    }

    fun dismissDialog() {
        val tag = _uiState.value.availableRelease?.tagName
        if (!_uiState.value.downloading) {
            if (tag != null) dismissedTagThisSession = tag
            _uiState.update { it.copy(showDialog = false) }
        }
    }

    companion object {
        fun factory(
            repository: HealthRepository,
            updater: GitHubReleaseUpdater,
            currentVersion: String
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                AppUpdateViewModel(repository, updater, currentVersion) as T
        }
    }
}
