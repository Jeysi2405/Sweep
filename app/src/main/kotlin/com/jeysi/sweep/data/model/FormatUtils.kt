package com.jeysi.sweep.data.model

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FormatUtils {
  private const val BYTES_PER_MB = 1024.0 * 1024.0

  fun formatSizeMb(bytes: Long): String {
    if (bytes <= 0L) return "0.00 MB"
    if (bytes <= 10_485L) return "< 0.01 MB"
    val mb = bytes / BYTES_PER_MB
    return if (mb < 10.0) {
      String.format(Locale.US, "%.2f MB", mb)
    } else {
      String.format(Locale.US, "%.1f MB", mb)
    }
  }

  fun formatResolution(width: Int, height: Int): String {
    return if (width > 0 && height > 0) {
      "$width × $height"
    } else {
      "—"
    }
  }

  fun applyExifOrientation(width: Int, height: Int, orientationDegrees: Int): Pair<Int, Int> {
    val normalized = ((orientationDegrees % 360) + 360) % 360
    return if (normalized == 90 || normalized == 270) {
      height to width
    } else {
      width to height
    }
  }

  fun resolveFileType(displayName: String, mimeType: String): String {
    val ext = displayName.substringAfterLast('.', "").lowercase(Locale.US).trim()
    val candidate = if (ext.isNotEmpty() && ext != displayName.lowercase(Locale.US)) {
      ext
    } else {
      mimeType.substringAfter('/', "").lowercase(Locale.US).trim()
    }
    return when (candidate) {
      "jpg", "jpeg" -> "JPG"
      "heic", "heif" -> "HEIC"
      "png" -> "PNG"
      "webp" -> "WEBP"
      "gif" -> "GIF"
      "avif" -> "AVIF"
      "bmp", "x-ms-bmp" -> "BMP"
      "" -> "OTHER"
      else -> candidate.uppercase(Locale.US)
    }
  }

  fun formatShortDate(epochSeconds: Long): String {
    if (epochSeconds <= 0L) return "Unknown date"
    val formatter = SimpleDateFormat("MMM d, yyyy", Locale.US)
    return formatter.format(Date(epochSeconds * 1000L))
  }
}
