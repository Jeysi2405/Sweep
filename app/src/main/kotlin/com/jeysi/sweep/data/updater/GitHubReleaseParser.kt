package com.jeysi.sweep.data.updater

import org.json.JSONObject

data class ReleaseInfo(
  val tagName: String,
  val version: SemVer,
  val title: String,
  val releaseNotes: String,
  val assetName: String,
  val apkDownloadUrl: String,
  val apkSizeBytes: Long,
  val htmlUrl: String,
)

object GitHubReleaseParser {
  fun parseLatestRelease(json: String): ReleaseInfo? {
    val root = runCatching { JSONObject(json) }.getOrNull() ?: return null
    val tagName = root.optString("tag_name").trim()
    val version = SemVer.parse(tagName) ?: return null
    val title = root.optString("name").ifBlank { tagName }
    val body = root.optString("body").trim()
    val htmlUrl = root.optString("html_url").trim()

    val assets = root.optJSONArray("assets") ?: return null
    var preferred: JSONObject? = null
    var fallbackApk: JSONObject? = null

    for (i in 0 until assets.length()) {
      val asset = assets.optJSONObject(i) ?: continue
      val name = asset.optString("name").trim()
      val url = asset.optString("browser_download_url").trim()
      if (!name.endsWith(".apk", ignoreCase = true) || url.isEmpty()) continue
      if (fallbackApk == null) fallbackApk = asset
      if (name.startsWith("Sweep-v", ignoreCase = true)) {
        preferred = asset
        break
      }
    }

    val chosen = preferred ?: fallbackApk ?: return null
    return ReleaseInfo(
      tagName = tagName,
      version = version,
      title = title,
      releaseNotes = body,
      assetName = chosen.optString("name").trim(),
      apkDownloadUrl = chosen.optString("browser_download_url").trim(),
      apkSizeBytes = chosen.optLong("size", 0L).coerceAtLeast(0L),
      htmlUrl = htmlUrl,
    )
  }
}
