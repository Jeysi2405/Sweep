package com.jeysi.sweep.data.media

import android.content.ContentUris
import android.content.Context
import android.content.IntentSender
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import com.jeysi.sweep.data.model.DeleteBatchResult
import com.jeysi.sweep.data.model.FormatUtils
import com.jeysi.sweep.data.model.PhotoItem
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MediaStorePhotoRepository(private val context: Context) : PhotoRepository {

  override suspend fun loadPhotos(): List<PhotoItem> = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    val projection = mutableListOf(
      MediaStore.Images.Media._ID,
      MediaStore.Images.Media.DISPLAY_NAME,
      MediaStore.Images.Media.SIZE,
      MediaStore.Images.Media.WIDTH,
      MediaStore.Images.Media.HEIGHT,
      MediaStore.Images.Media.ORIENTATION,
      MediaStore.Images.Media.DATE_MODIFIED,
      MediaStore.Images.Media.BUCKET_ID,
      MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
      MediaStore.Images.Media.DATA,
      MediaStore.Images.Media.MIME_TYPE,
    )

    val selection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      "(${MediaStore.Images.Media.IS_TRASHED} = 0 OR ${MediaStore.Images.Media.IS_TRASHED} IS NULL)"
    } else {
      null
    }

    val photos = mutableListOf<PhotoItem>()
    val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
    val sortOrder = "${MediaStore.Images.Media.DATE_MODIFIED} DESC"

    resolver.query(collection, projection.toTypedArray(), selection, null, sortOrder)?.use { cursor ->
      val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
      val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
      val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
      val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
      val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
      val orientCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.ORIENTATION)
      val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_MODIFIED)
      val bucketIdCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_ID)
      val bucketNameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
      val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA)
      val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)

      while (cursor.moveToNext()) {
        val id = cursor.getLong(idCol)
        val uri = ContentUris.withAppendedId(collection, id)
        val filePath = cursor.getString(dataCol) ?: ""
        val displayName = cursor.getString(nameCol) ?: filePath.substringAfterLast('/', "photo_$id")
        val sizeBytes = cursor.getLong(sizeCol).coerceAtLeast(
          if (filePath.isNotEmpty()) runCatching { File(filePath).length() }.getOrDefault(0L) else 0L,
        )
        val rawWidth = cursor.getInt(widthCol)
        val rawHeight = cursor.getInt(heightCol)
        val orientation = cursor.getInt(orientCol)
        val (width, height) = FormatUtils.applyExifOrientation(rawWidth, rawHeight, orientation)
        val dateModifiedSec = cursor.getLong(dateCol)
        val bucketId = cursor.getLong(bucketIdCol)
        val bucketName = cursor.getString(bucketNameCol)?.takeIf { it.isNotBlank() } ?: "Other"
        val mimeType = cursor.getString(mimeCol) ?: "image/*"

        photos.add(
          PhotoItem(
            id = id,
            contentUriString = uri.toString(),
            filePath = filePath,
            displayName = displayName,
            sizeBytes = sizeBytes,
            width = width,
            height = height,
            dateModifiedSec = dateModifiedSec,
            bucketId = bucketId,
            bucketName = bucketName,
            mimeType = mimeType,
          ),
        )
      }
    }

    photos
  }

  override suspend fun probeDimensionsIfMissing(photo: PhotoItem): Pair<Int, Int>? =
    withContext(Dispatchers.IO) {
      if (photo.width > 0 && photo.height > 0) return@withContext null
      val uri = Uri.parse(photo.contentUriString)
      runCatching {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, options)
        }
        val rawW = options.outWidth
        val rawH = options.outHeight
        if (rawW <= 0 || rawH <= 0) return@runCatching null

        var orientationDegrees = 0
        context.contentResolver.openInputStream(uri)?.use { exifStream ->
          val exif = ExifInterface(exifStream)
          orientationDegrees = when (
            exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
          ) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            else -> 0
          }
        }
        FormatUtils.applyExifOrientation(rawW, rawH, orientationDegrees)
      }.getOrNull()
    }

  override suspend fun deletePermanently(
    photos: List<PhotoItem>,
    onProgress: (completed: Int, total: Int) -> Unit,
  ): DeleteBatchResult = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    val hasAllFilesAccess = Build.VERSION.SDK_INT < Build.VERSION_CODES.R ||
      Environment.isExternalStorageManager()

    val deleted = mutableListOf<PhotoItem>()
    val failed = mutableListOf<PhotoItem>()
    var freedBytes = 0L
    val total = photos.size

    photos.forEachIndexed { index, photo ->
      val uri = Uri.parse(photo.contentUriString)
      var success = false

      if (hasAllFilesAccess && photo.filePath.isNotBlank()) {
        val file = File(photo.filePath)
        val fileRemoved = if (file.exists()) {
          runCatching { file.delete() }.getOrDefault(false) || !file.exists()
        } else {
          true
        }
        if (fileRemoved) {
          runCatching { resolver.delete(uri, null, null) }
          success = !file.exists()
        }
      }

      if (!success && Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
        val rows = runCatching { resolver.delete(uri, null, null) }.getOrDefault(0)
        success = rows > 0
      }

      if (success) {
        deleted.add(photo)
        freedBytes += photo.sizeBytes.coerceAtLeast(0L)
      } else {
        failed.add(photo)
      }

      onProgress(index + 1, total)
    }

    DeleteBatchResult(
      deletedPhotos = deleted,
      failedPhotos = failed,
      freedBytes = freedBytes,
    )
  }

  override fun createFallbackDeleteIntentSender(photos: List<PhotoItem>): IntentSender? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || photos.isEmpty()) return null
    val uris = photos.map { Uri.parse(it.contentUriString) }
    return runCatching {
      MediaStore.createDeleteRequest(context.contentResolver, uris).intentSender
    }.getOrNull()
  }
}
