package com.jeysi.sweep.data.model

data class ReleaseLogEntry(
  val version: String,
  val notes: List<String>,
)

object ReleaseChangelog {
  val entries: List<ReleaseLogEntry> = listOf(
    ReleaseLogEntry(
      version = "1.3.2",
      notes = listOf(
        "Removed the dark backing behind the floating action buttons on Swipe and Bin",
        "Removed the background pill and outline from the active tab in the floating nav bar",
        "Swapped the sort and folder buttons in the top bar and aligned the folder menu to the right edge",
        "Removed all dividers across menus and settings",
        "Moved the version badge beside App Update and placed the Check button on the right edge",
        "Added a native toast message when the app is already up to date",
      ),
    ),
    ReleaseLogEntry(
      version = "1.2.7",
      notes = listOf(
        "Made both floating navigation bars solid dark instead of translucent",
        "Moved Settings into the floating navigation bar as its own tab",
        "Removed outlines from the top floating action bars on Swipe and Bin screens",
        "Removed the count pill beside the top bar header",
        "Moved the folder filter and sort button into the top bar",
        "Changed the folder picker from a bottom sheet to a dropdown menu",
      ),
    ),
    ReleaseLogEntry(
      version = "1.2.1",
      notes = listOf(
        "Removed stats and replaced the top bar icon with a Phosphor settings gear",
        "Changed swipe photos to fit cleanly on screen instead of cropping",
        "Made swiping straight and steady with no wobble or tilt",
        "Removed confetti and shatter animations",
        "Added fading trash icon with red edge fade on delete and fading lock icon with green edge fade on keep",
        "Combined folder list items into one clean grouped card",
        "Added smooth sliding tab animation on the translucent floating nav bar",
        "Moved Bin Restore and Delete into a second floating pill bar above the main nav bar",
      ),
    ),
    ReleaseLogEntry(
      version = "1.1.4",
      notes = listOf(
        "Switched all app icons to Phosphor regular and filled icons",
        "Changed app font to Google Sans across all screens and numbers",
        "Replaced the bottom bar with a floating pill navigation bar",
        "Removed hint texts for a cleaner look",
        "Unified spacing, corners, touch targets, and card layout across all screens",
      ),
    ),
    ReleaseLogEntry(
      version = "1.0.7",
      notes = listOf(
        "Redesigned app icon with frosted Swipe Stack dark cards and emerald glow",
        "Animated Delete and Keep buttons so cards slide out smoothly on tap",
        "Added quick flick swipe gestures and tap to inspect full photo on Swipe and Bin screens",
        "Added system back navigation for Kept albums and tabs with a single clean top header",
        "Added Restore All button and quick All Files Access tip in Recycle Bin",
        "Polished bottom navigation icons, Bin badge alignment, empty states, and dark button borders",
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
