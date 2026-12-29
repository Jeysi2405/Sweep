package com.jeysi.sweep.data.model

data class ReleaseLogEntry(
  val version: String,
  val notes: List<String>,
)

object ReleaseChangelog {
  val entries: List<ReleaseLogEntry> = listOf(
    ReleaseLogEntry(
      version = "1.0.0",
      notes = listOf(
        "Built native dark-theme Android app with Jetpack Compose",
        "Added swipe left to delete and swipe right to keep with undo support",
        "Added resolution badge at top-left and MB size badge at top-right of cards",
        "Added confetti animation when keeping and shatter animation when deleting",
        "Added direct permanent deletion from storage via Recycle Bin with All Files Access",
        "Added Kept Albums grouped by device folder with full-screen viewer",
        "Added folder filter, Newest and Largest sorting, persistent local state, and cleanup stats",
        "Added GitHub Releases in-app updater with APK download progress and installer handoff",
      ),
    ),
  )
}
