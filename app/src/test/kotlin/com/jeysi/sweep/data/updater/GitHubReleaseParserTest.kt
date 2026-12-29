package com.jeysi.sweep.data.updater

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class GitHubReleaseParserTest {
  @Test
  fun selectsPreferredSweepApkAsset() {
    val json = """
      {
        "tag_name": "v1.2.0",
        "name": "Sweep v1.2.0",
        "body": "- Faster deck\n- Smoother confetti",
        "html_url": "https://github.com/Jeysi2405/Sweep/releases/tag/v1.2.0",
        "assets": [
          {
            "name": "other.apk",
            "browser_download_url": "https://example.com/other.apk",
            "size": 100
          },
          {
            "name": "Sweep-v1.2.0-release.apk",
            "browser_download_url": "https://example.com/Sweep-v1.2.0-release.apk",
            "size": 5242880
          }
        ]
      }
    """.trimIndent()

    val info = GitHubReleaseParser.parseLatestRelease(json)
    assertNotNull(info)
    assertEquals("v1.2.0", info!!.tagName)
    assertEquals(SemVer(1, 2, 0), info.version)
    assertEquals("Sweep-v1.2.0-release.apk", info.assetName)
    assertEquals(5_242_880L, info.apkSizeBytes)
  }

  @Test
  fun returnsNullWhenNoApkAssetPresent() {
    val json = """
      {
        "tag_name": "v1.1.0",
        "name": "No APK",
        "assets": [
          {
            "name": "notes.txt",
            "browser_download_url": "https://example.com/notes.txt",
            "size": 12
          }
        ]
      }
    """.trimIndent()

    assertNull(GitHubReleaseParser.parseLatestRelease(json))
  }
}
