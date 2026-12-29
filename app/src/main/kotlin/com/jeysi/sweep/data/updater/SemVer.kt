package com.jeysi.sweep.data.updater

data class SemVer(
  val major: Int,
  val minor: Int,
  val patch: Int,
) : Comparable<SemVer> {

  override fun compareTo(other: SemVer): Int {
    if (major != other.major) return major.compareTo(other.major)
    if (minor != other.minor) return minor.compareTo(other.minor)
    return patch.compareTo(other.patch)
  }

  override fun toString(): String = "$major.$minor.$patch"

  companion object {
    fun parse(raw: String): SemVer? {
      val cleaned = raw.trim()
        .removePrefix("v")
        .removePrefix("V")
        .substringBefore('-')
        .substringBefore('+')
      if (cleaned.isEmpty()) return null
      val parts = cleaned.split('.')
      if (parts.isEmpty() || parts.size > 3) return null
      val major = parts[0].toIntOrNull()?.takeIf { it >= 0 } ?: return null
      val minor = parts.getOrNull(1)?.let { it.toIntOrNull()?.takeIf { n -> n >= 0 } ?: return null } ?: 0
      val patch = parts.getOrNull(2)?.let { it.toIntOrNull()?.takeIf { n -> n >= 0 } ?: return null } ?: 0
      return SemVer(major, minor, patch)
    }
  }
}
