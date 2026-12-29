package com.jeysi.sweep.data.model

data class ReleaseLogEntry(
  val version: String,
  val notes: List<String>,
)

object ReleaseChangelog {
  val entries: List<ReleaseLogEntry> = listOf(
    ReleaseLogEntry(
      version = "1.1.4",
      notes = listOf(
        "Switched all app icons to Phosphor regular and filled icons",
        "Changed app typography to Google Sans across all screens and numbers",
        "Replaced the bottom bar with a floating pill navigation bar",
        "Removed hint texts for a cleaner interface",
        "Unified spacing, corner radius, touch targets, and card styles across all screens",
      ),
    ),
    ReleaseLogEntry(
      version = "1.0.7",
      notes = listOf(
        "Redesigned app icon with frosted Swipe Stack dark cards and emerald glow",
        "Animated Delete and Keep buttons so cards slide out smoothly on tap",
        "Added quick flick swipe gestures and tap to inspect full photo on Swipe and Bin screens",
        "Added system back navigation for Kept albums and tabs with a single clean top header",
        "Added Restore All button and direct-delete helper banner in Recycle Bin",
        "Polished bottom nav icons, Bin badge alignment, empty states, and dark button borders",
      ),
    ),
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
