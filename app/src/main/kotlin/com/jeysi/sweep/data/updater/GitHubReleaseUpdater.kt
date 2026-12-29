package com.jeysi.sweep.data.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.jeysi.sweep.BuildConfig
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class GitHubReleaseUpdater(
  private val context: Context,
  private val repoOwner: String = "Jeysi2405",
  private val repoName: String = "Sweep",
) : ReleaseUpdater {

  private val latestReleaseUrl: String
    get() = "https://api.github.com/repos/$repoOwner/$repoName/releases/latest"

  override suspend fun checkForUpdate(currentVersionName: String): UpdateCheckResult =
    withContext(Dispatchers.IO) {
      val currentVer = SemVer.parse(currentVersionName)
        ?: return@withContext UpdateCheckResult.Error("Invalid current version")

      val connection = (URL(latestReleaseUrl).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 10_000
        readTimeout = 15_000
        setRequestProperty("Accept", "application/vnd.github+json")
        setRequestProperty("User-Agent", "Sweep-Android/$currentVersionName")
      }

      try {
        val code = connection.responseCode
        if (code == HttpURLConnection.HTTP_NOT_FOUND) {
          return@withContext UpdateCheckResult.UpToDate(currentVersionName)
        }
        if (code !in 200..299) {
          return@withContext UpdateCheckResult.Error("Update server returned HTTP $code")
        }

        val body = connection.inputStream.bufferedReader().use { it.readText() }
        val release = GitHubReleaseParser.parseLatestRelease(body)
          ?: return@withContext UpdateCheckResult.UpToDate(currentVersionName)

        if (release.version > currentVer) {
          UpdateCheckResult.UpdateAvailable(release)
        } else {
          UpdateCheckResult.UpToDate(currentVersionName)
        }
      } catch (e: Exception) {
        UpdateCheckResult.Error(e.message ?: "Could not check for updates")
      } finally {
        connection.disconnect()
      }
    }

  override suspend fun downloadApk(
    release: ReleaseInfo,
    onProgress: (Float) -> Unit,
  ): File = withContext(Dispatchers.IO) {
    val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
    updatesDir.listFiles()?.forEach { oldFile ->
      runCatching { oldFile.delete() }
    }

    val safeName = release.assetName.replace(Regex("[^A-Za-z0-9._-]"), "_")
    val targetFile = File(updatesDir, safeName)

    var currentUrl = release.apkDownloadUrl
    var redirects = 0
    var connection: HttpURLConnection

    while (true) {
      connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
        instanceFollowRedirects = true
        connectTimeout = 15_000
        readTimeout = 60_000
        setRequestProperty("User-Agent", "Sweep-Android/${BuildConfig.VERSION_NAME}")
      }
      val code = connection.responseCode
      if (code in 301..308 && redirects < 5) {
        val location = connection.getHeaderField("Location")
        connection.disconnect()
        if (location.isNullOrBlank()) throw IllegalStateException("Redirect missing Location header")
        currentUrl = location
        redirects++
      } else {
        break
      }
    }

    try {
      val code = connection.responseCode
      if (code !in 200..299) {
        throw IllegalStateException("Download failed with HTTP $code")
      }

      val totalBytes = connection.contentLengthLong.takeIf { it > 0L } ?: release.apkSizeBytes
      var downloadedBytes = 0L
      val buffer = ByteArray(16 * 1024)

      onProgress(0f)
      connection.inputStream.use { input ->
        FileOutputStream(targetFile).use { output ->
          while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            output.write(buffer, 0, read)
            downloadedBytes += read
            if (totalBytes > 0L) {
              onProgress((downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
            }
          }
          output.flush()
        }
      }
      onProgress(1f)
      targetFile
    } finally {
      connection.disconnect()
    }
  }

  companion object {
    fun canInstallPackages(context: Context): Boolean {
      return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.packageManager.canRequestPackageInstalls()
      } else {
        true
      }
    }

    fun createUnknownSourcesSettingsIntent(context: Context): Intent {
      return Intent(
        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
        Uri.parse("package:${context.packageName}"),
      )
    }

    fun createInstallApkIntent(context: Context, apkFile: File): Intent {
      val uri = FileProvider.getUriForFile(
        context,
        "${BuildConfig.APPLICATION_ID}.fileprovider",
        apkFile,
      )
      return Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    }
  }
}
