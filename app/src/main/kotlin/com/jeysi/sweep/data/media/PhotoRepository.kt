package com.jeysi.sweep.data.media

import android.content.IntentSender
import com.jeysi.sweep.data.model.DeleteBatchResult
import com.jeysi.sweep.data.model.PhotoItem

interface PhotoRepository {
  suspend fun loadPhotos(): List<PhotoItem>
  suspend fun probeDimensionsIfMissing(photo: PhotoItem): Pair<Int, Int>?
  suspend fun deletePermanently(
    photos: List<PhotoItem>,
    onProgress: (completed: Int, total: Int) -> Unit,
  ): DeleteBatchResult

  fun createFallbackDeleteIntentSender(photos: List<PhotoItem>): IntentSender?
}
