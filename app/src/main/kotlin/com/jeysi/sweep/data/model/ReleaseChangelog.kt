package com.jeysi.sweep.data.model

enum class ChangelogKind {
  ADDED,
  CHANGED,
  REMOVED,
}

data class ChangelogItem(
  val kind: ChangelogKind,
  val text: String,
)

data class ReleaseLogEntry(
  val version: String,
  val notes: List<ChangelogItem>,
)

object ReleaseChangelog {
  val entries: List<ReleaseLogEntry> = listOf(
    ReleaseLogEntry(
      version = "1.6.8",
      notes = listOf(
        ChangelogItem(ChangelogKind.CHANGED, "Rebuilt card swiping with zero-recomposition GPU physics, momentum flicks, and next-photo preloading"),
        ChangelogItem(ChangelogKind.CHANGED, "Made frosted glass more translucent over content and pitch black over empty black backgrounds"),
        ChangelogItem(ChangelogKind.CHANGED, "Fitted photo outline boxes to each photo's natural size with no black bars across Swipe, Gallery, Kept, and Bin"),
        ChangelogItem(ChangelogKind.CHANGED, "Moved file date to top left and placed resolution and file size beside each other on top right"),
        ChangelogItem(ChangelogKind.ADDED, "Added adaptive black-and-white photo overlay text based on each corner's brightness"),
        ChangelogItem(ChangelogKind.ADDED, "Added subtle, restrained digit animations whenever numbers change"),
      ),
    ),
    ReleaseLogEntry(
      version = "1.5.2",
      notes = listOf(
        ChangelogItem(ChangelogKind.ADDED, "Added Gallery screen for batch selecting photos"),
        ChangelogItem(ChangelogKind.ADDED, "Added hold-and-swipe drag gesture to batch select photos across Gallery, Kept, and Bin"),
        ChangelogItem(ChangelogKind.ADDED, "Added batch Keep, Move to Bin, Unkeep, Restore, and permanent Delete actions"),
        ChangelogItem(ChangelogKind.CHANGED, "Changed floating navigation bar to a frosted glass sticky navigation bar"),
      ),
    ),
    ReleaseLogEntry(
      version = "1.4.4",
      notes = listOf(
        ChangelogItem(ChangelogKind.REMOVED, "Removed bin and lock overlay icons while swiping cards"),
        ChangelogItem(ChangelogKind.CHANGED, "Increased height of the main floating navigation bar"),
        ChangelogItem(ChangelogKind.ADDED, "Added confirmation prompt before restoring all photos in Bin"),
        ChangelogItem(ChangelogKind.CHANGED, "Upgraded top bar across all screens to real frosted glass blur"),
      ),
    ),
    ReleaseLogEntry(
      version = "1.3.9",
      notes = listOf(
        ChangelogItem(ChangelogKind.CHANGED, "Split Recycle Bin Restore and Delete into icon-only floating buttons"),
        ChangelogItem(ChangelogKind.CHANGED, "Applied frosted glass top bar across all screens"),
        ChangelogItem(ChangelogKind.CHANGED, "Fitted photos inside cards across Swipe, Kept, and Bin with no cropping"),
        ChangelogItem(ChangelogKind.ADDED, "Displayed current changelog with collapsible older changelogs"),
        ChangelogItem(ChangelogKind.ADDED, "Colored changelog bullets: green for added, blue for changed, red for removed"),
        ChangelogItem(ChangelogKind.REMOVED, "Removed Reset Kept Photos from Settings"),
        ChangelogItem(ChangelogKind.ADDED, "Added Privacy Policy, Terms of Use, Open Source Licenses, and Sweep by Jeysi footer"),
      ),
    ),
    ReleaseLogEntry(
      version = "1.3.2",
      notes = listOf(
        ChangelogItem(ChangelogKind.REMOVED, "Removed dark backing behind floating action buttons on Swipe and Bin"),
        ChangelogItem(ChangelogKind.REMOVED, "Removed background pill and outline from the active nav tab"),
        ChangelogItem(ChangelogKind.CHANGED, "Swapped sort and folder buttons in top bar and aligned folder menu to right edge"),
        ChangelogItem(ChangelogKind.REMOVED, "Removed all dividers across menus and settings"),
        ChangelogItem(ChangelogKind.CHANGED, "Moved version badge beside App Update and placed Check button on the right edge"),
        ChangelogItem(ChangelogKind.ADDED, "Added native toast message when the app is up to date"),
      ),
    ),
    ReleaseLogEntry(
      version = "1.2.7",
      notes = listOf(
        ChangelogItem(ChangelogKind.CHANGED, "Made both floating navigation bars solid dark instead of translucent"),
        ChangelogItem(ChangelogKind.CHANGED, "Moved Settings into the floating navigation bar as its own tab"),
        ChangelogItem(ChangelogKind.REMOVED, "Removed outlines from the top floating action bars on Swipe and Bin"),
        ChangelogItem(ChangelogKind.REMOVED, "Removed count pill beside the top bar header"),
        ChangelogItem(ChangelogKind.CHANGED, "Moved folder filter and sort button into the top bar"),
        ChangelogItem(ChangelogKind.CHANGED, "Changed folder picker from a bottom sheet to a dropdown menu"),
      ),
    ),
    ReleaseLogEntry(
      version = "1.2.1",
      notes = listOf(
        ChangelogItem(ChangelogKind.REMOVED, "Removed stats and replaced top bar button with Phosphor settings gear"),
        ChangelogItem(ChangelogKind.CHANGED, "Changed swipe photos to fit cleanly on screen instead of cropping"),
        ChangelogItem(ChangelogKind.CHANGED, "Made swiping straight and steady with no wobble or tilt"),
        ChangelogItem(ChangelogKind.REMOVED, "Removed confetti and shatter animations"),
        ChangelogItem(ChangelogKind.ADDED, "Added fading trash icon with red edge fade and fading lock icon with green edge fade"),
        ChangelogItem(ChangelogKind.CHANGED, "Combined folder list items into one grouped card"),
        ChangelogItem(ChangelogKind.ADDED, "Added smooth sliding tab animation on the floating nav bar"),
        ChangelogItem(ChangelogKind.CHANGED, "Moved Bin Restore and Delete into a second floating bar above the main nav bar"),
      ),
    ),
    ReleaseLogEntry(
      version = "1.1.4",
      notes = listOf(
        ChangelogItem(ChangelogKind.CHANGED, "Switched all app icons to Phosphor regular and filled icons"),
        ChangelogItem(ChangelogKind.CHANGED, "Changed app font to Google Sans across all screens and numbers"),
        ChangelogItem(ChangelogKind.CHANGED, "Replaced the bottom bar with a floating pill navigation bar"),
        ChangelogItem(ChangelogKind.REMOVED, "Removed hint texts for a cleaner interface"),
        ChangelogItem(ChangelogKind.CHANGED, "Unified spacing, corners, touch targets, and card layout across all screens"),
      ),
    ),
    ReleaseLogEntry(
      version = "1.0.7",
      notes = listOf(
        ChangelogItem(ChangelogKind.CHANGED, "Redesigned app icon with frosted Swipe Stack dark cards and emerald glow"),
        ChangelogItem(ChangelogKind.CHANGED, "Animated Delete and Keep buttons so cards slide out smoothly on tap"),
        ChangelogItem(ChangelogKind.ADDED, "Added quick flick swipes and tap to inspect full photos on Swipe and Bin"),
        ChangelogItem(ChangelogKind.ADDED, "Added system back navigation for Kept albums and tabs with one top header"),
        ChangelogItem(ChangelogKind.ADDED, "Added Restore All button and quick All Files Access tip in Recycle Bin"),
        ChangelogItem(ChangelogKind.CHANGED, "Polished navigation icons, Bin badge alignment, empty states, and button borders"),
      ),
    ),
    ReleaseLogEntry(
      version = "1.0.0",
      notes = listOf(
        ChangelogItem(ChangelogKind.ADDED, "Built native dark-theme Android app with Jetpack Compose"),
        ChangelogItem(ChangelogKind.ADDED, "Added swipe left to delete and swipe right to keep with undo support"),
        ChangelogItem(ChangelogKind.ADDED, "Added resolution badge top-left and MB size badge top-right of cards"),
        ChangelogItem(ChangelogKind.ADDED, "Added direct permanent deletion from storage via Recycle Bin with All Files Access"),
        ChangelogItem(ChangelogKind.ADDED, "Added Kept Albums grouped by device folder with full-screen viewer"),
        ChangelogItem(ChangelogKind.ADDED, "Added folder filter, Newest and Largest sort, and persistent local state"),
        ChangelogItem(ChangelogKind.ADDED, "Added GitHub Releases in-app updater with APK download progress"),
      ),
    ),
  )
}
