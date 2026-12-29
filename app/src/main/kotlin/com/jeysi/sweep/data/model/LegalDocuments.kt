package com.jeysi.sweep.data.model

data class LegalDocument(
  val title: String,
  val sections: List<Pair<String, String>>,
)

object LegalDocuments {
  val privacyPolicy = LegalDocument(
    title = "Privacy Policy",
    sections = listOf(
      "Local-First Storage" to
        "Sweep processes your photos entirely on your device. Your photos, albums, and swipe choices are never uploaded, sold, or shared with any external server.",
      "Device Permissions" to
        "All Files Access or photo read permission is used solely to display your images and permanently delete photos you confirm inside the Recycle Bin.",
      "Local App Data" to
        "Sweep stores your Kept and Recycle Bin selections in a private local database on your phone so you can pick up where you left off.",
      "App Updates" to
        "When checking for updates, Sweep contacts GitHub Releases (Jeysi2405/Sweep) to check the latest version number and download the signed APK when you choose to update.",
    ),
  )

  val termsOfUse = LegalDocument(
    title = "Terms of Use",
    sections = listOf(
      "Permanent Deletion" to
        "Confirming Delete inside the Recycle Bin permanently removes the selected photos directly from device storage and bypasses the system recycle bin. Deleted files cannot be recovered by Sweep.",
      "User Responsibility" to
        "You are solely responsible for reviewing photos in the Recycle Bin before confirming permanent deletion and for maintaining backups of important files.",
      "No Warranty" to
        "Sweep is provided as-is without warranties of any kind. The author is not liable for accidental data loss resulting from user-confirmed deletions.",
    ),
  )

  val openSourceLicenses = LegalDocument(
    title = "Open Source Licenses",
    sections = listOf(
      "Kotlin & Coroutines" to "Apache License 2.0",
      "AndroidX & Jetpack Compose" to "Apache License 2.0",
      "Coil Image Loader" to "Apache License 2.0",
      "Haze Backdrop Blur" to "Apache License 2.0",
      "Phosphor Icons" to "MIT License (phosphoricons.com)",
      "Google Sans" to "Open Font License (Google Fonts)",
    ),
  )

  val all: List<LegalDocument> = listOf(
    privacyPolicy,
    termsOfUse,
    openSourceLicenses,
  )
}
