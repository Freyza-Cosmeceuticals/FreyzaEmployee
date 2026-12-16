package com.freyza.employee.presentation.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.freyza.employee.core.Result
import com.freyza.employee.core.util.Logger
import com.freyza.employee.core.util.SnackbarManager
import com.freyza.employee.domain.model.AppUpdateInfo
import com.freyza.employee.domain.repository.AppUpdateRepository
import com.freyza.employee.domain.repository.DownloadProgress
import com.freyza.employee.presentation.ui.state.AppUpdateState
import io.sentry.Breadcrumb
import io.sentry.Sentry
import io.sentry.SpanStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AppUpdateViewModel(
  private val repository: AppUpdateRepository,
  private val snackbarManager: SnackbarManager,
) : ViewModel() {

  companion object {
    private const val TAG = "AppUpdateViewModel"
  }

  private val _uiState = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
  val uiState: StateFlow<AppUpdateState> = _uiState.asStateFlow()

  fun checkForUpdate(force: Boolean = false) {
    if (_uiState.value is AppUpdateState.Checking ||
      _uiState.value is AppUpdateState.Downloading ||
      _uiState.value is AppUpdateState.ReadyToInstall
    ) {
      Logger.d(TAG, "Skipping update check: state is ${_uiState.value}")
      return
    }

    Logger.d(TAG, "Checking for updates (force=$force)")
    _uiState.value = AppUpdateState.Checking

    val transaction = Sentry.startTransaction("checkForUpdate", "app.update.check")

    viewModelScope.launch {
      when (val result = repository.checkForUpdate(force = force)) {
        is Result.Success -> {
          if (result.data.hasUpdate) {
            Logger.i(TAG, "Update available: ${result.data}")
            _uiState.value = AppUpdateState.UpdateAvailable(result.data)
          } else {
            Logger.d(TAG, "Already up to date")
            _uiState.value = AppUpdateState.Idle
            if (force) {
              snackbarManager.showSuccess("App is already up to date")
            }
          }
          transaction.status = SpanStatus.OK
          transaction.finish()
        }

        is Result.Error -> {
          Logger.e(TAG, "Update check failed: ${result.message}")
          if (force) {
            _uiState.value = AppUpdateState.Error(result.message, updateInfo = null)
            snackbarManager.showError("Failed to check for updates: ${result.message}")
          } else {
            _uiState.value = AppUpdateState.Idle
          }
          transaction.status = SpanStatus.INTERNAL_ERROR
          transaction.finish()
        }

        else -> {}
      }
    }
  }

  fun startDownload(targetInfo: AppUpdateInfo? = null) {
    val currentState = _uiState.value
    val updateInfo = targetInfo ?: when (currentState) {
      is AppUpdateState.UpdateAvailable -> currentState.updateInfo
      is AppUpdateState.Error -> currentState.updateInfo
      else -> null
    } ?: return

    Logger.i(TAG, "Starting update download for version ${updateInfo.versionName}-${updateInfo.buildNumber}")

    Sentry.addBreadcrumb(Breadcrumb().apply {
      category = "ui.action"
      message = "User initiated update download"
      setData("version", updateInfo.versionName)
      setData("buildNumber", updateInfo.buildNumber)
      setData("downloadUrl", updateInfo.downloadUrl)
      setData("isMandatory", updateInfo.isMandatory)
    })

    val transaction = Sentry.startTransaction("downloadAppUpdate", "app.update.flow")

    viewModelScope.launch {
      try {
        _uiState.value = AppUpdateState.Downloading(updateInfo, 0f)
        repository.downloadUpdate(updateInfo.downloadUrl).collect { progress ->
          when (progress) {
            is DownloadProgress.Progress -> {
              Logger.d(TAG, "Download progress: ${progress.percentage}")
              _uiState.value = AppUpdateState.Downloading(updateInfo, progress.percentage)
            }

            is DownloadProgress.Finished -> {
              Logger.d(TAG, "Download finished")
              _uiState.value = AppUpdateState.ReadyToInstall(updateInfo)
              transaction.status = SpanStatus.OK
            }

            is DownloadProgress.Error -> {
              Logger.e(TAG, "Download error: ${progress.message}")
              _uiState.value = AppUpdateState.Error(
                message = progress.message,
                updateInfo = updateInfo
              )
              transaction.status = SpanStatus.INTERNAL_ERROR
            }
          }
        }
      } catch (e: Exception) {
        transaction.status = SpanStatus.INTERNAL_ERROR
        transaction.throwable = e
        _uiState.value = AppUpdateState.Error(
          message = e.message ?: "Download failed",
          updateInfo = updateInfo
        )
      } finally {
        transaction.finish()
      }
    }
  }

  fun installUpdate() {
    val updateInfo = when (val currentState = _uiState.value) {
      is AppUpdateState.ReadyToInstall -> currentState.updateInfo
      is AppUpdateState.Error -> currentState.updateInfo
      else -> null
    } ?: return

    Logger.i(TAG, "Installing update")

    Sentry.addBreadcrumb(Breadcrumb().apply {
      category = "ui.action"
      message = "User confirmed APK installation"
      setData("version", updateInfo.versionName)
    })

    when (val result = repository.installUpdate()) {
      is Result.Error -> {
        _uiState.value = AppUpdateState.Error(
          message = result.message,
          updateInfo = updateInfo
        )
      }

      else -> {}
    }
  }

  fun retry() {
    val currentState = _uiState.value
    if (currentState !is AppUpdateState.Error) return

    val updateInfo = currentState.updateInfo
    if (updateInfo != null) {
      startDownload(updateInfo)
    } else {
      checkForUpdate(force = true)
    }
  }

  fun dismissUpdate() {
    val current = _uiState.value
    val stateName = when (current) {
      is AppUpdateState.Checking -> "Checking"
      is AppUpdateState.Downloading -> "Downloading"
      is AppUpdateState.Error -> "Error"
      is AppUpdateState.Idle -> "Idle"
      is AppUpdateState.ReadyToInstall -> "ReadyToInstall"
      is AppUpdateState.UpdateAvailable -> "UpdateAvailable"
    }
    Sentry.addBreadcrumb(Breadcrumb().apply {
      category = "ui.action"
      message = "User dismissed app update"
      setData("stateAtDismiss", stateName)
    })

    Logger.d(TAG, "Dismissing update")
    _uiState.value = AppUpdateState.Idle
  }
}
