package com.jeysi.sweep.data.model

enum class DecisionStatus {
  KEPT,
  BIN,
}

enum class SortOrder(val label: String) {
  NEWEST("Newest"),
  LARGEST("Largest"),
}

data class FolderFilter(
  val bucketId: Long?,
  val name: String,
  val remainingCount: Int,
)

data class KeptAlbum(
  val bucketId: Long?,
  val name: String,
  val photos: List<PhotoItem>,
  val totalBytes: Long,
  val coverUriString: String?,
)

data class TypeStat(
  val count: Int,
  val bytes: Long,
)

data class CleanupStats(
  val deletedCount: Int = 0,
  val savedBytes: Long = 0L,
  val byType: Map<String, TypeStat> = emptyMap(),
)

data class DeleteBatchResult(
  val deletedPhotos: List<PhotoItem>,
  val failedPhotos: List<PhotoItem>,
  val freedBytes: Long,
)
