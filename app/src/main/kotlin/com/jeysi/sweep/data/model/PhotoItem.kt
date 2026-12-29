package com.jeysi.sweep.data.model

data class PhotoItem(
  val id: Long,
  val contentUriString: String,
  val filePath: String,
  val displayName: String,
  val sizeBytes: Long,
  val width: Int,
  val height: Int,
  val dateModifiedSec: Long,
  val bucketId: Long,
  val bucketName: String,
  val mimeType: String,
)
