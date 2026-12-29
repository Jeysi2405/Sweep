package com.jeysi.sweep.data.updater

import java.io.File

sealed interface UpdateCheckResult {
  data class UpToDate(val currentVersion: String) : UpdateCheckResult
  data class UpdateAvailable(val release: ReleaseInfo) : UpdateCheckResult
  data class Error(val message: String) : UpdateCheckResult
}

interface ReleaseUpdater {
  suspend fun checkForUpdate(currentVersionName: String): UpdateCheckResult
  suspend fun downloadApk(release: ReleaseInfo, onProgress: (Float) -> Unit): File
}
