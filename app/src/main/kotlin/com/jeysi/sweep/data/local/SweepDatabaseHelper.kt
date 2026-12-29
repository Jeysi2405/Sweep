package com.jeysi.sweep.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.jeysi.sweep.data.model.CleanupStats
import com.jeysi.sweep.data.model.DecisionStatus
import com.jeysi.sweep.data.model.FormatUtils
import com.jeysi.sweep.data.model.PhotoItem
import com.jeysi.sweep.data.model.TypeStat

class SweepDatabaseHelper(context: Context) :
  SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION), SweepStateStore {

  override fun onCreate(db: SQLiteDatabase) {
    db.execSQL(
      """
      CREATE TABLE IF NOT EXISTS $TABLE_DECISIONS (
        $COL_MEDIA_ID INTEGER PRIMARY KEY,
        $COL_STATUS TEXT NOT NULL,
        $COL_UPDATED_AT INTEGER NOT NULL
      )
      """.trimIndent(),
    )
    db.execSQL(
      """
      CREATE TABLE IF NOT EXISTS $TABLE_STATS (
        $COL_FILE_TYPE TEXT PRIMARY KEY,
        $COL_DELETED_COUNT INTEGER NOT NULL,
        $COL_SAVED_BYTES INTEGER NOT NULL
      )
      """.trimIndent(),
    )
  }

  override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
    // No migrations yet (version 1).
  }

  override fun getDecisions(): Map<Long, DecisionStatus> {
    val result = mutableMapOf<Long, DecisionStatus>()
    readableDatabase.rawQuery(
      "SELECT $COL_MEDIA_ID, $COL_STATUS FROM $TABLE_DECISIONS",
      null,
    ).use { cursor ->
      while (cursor.moveToNext()) {
        val id = cursor.getLong(0)
        val rawStatus = cursor.getString(1)
        val status = runCatching { DecisionStatus.valueOf(rawStatus) }.getOrNull()
        if (status != null) {
          result[id] = status
        }
      }
    }
    return result
  }

  override fun setDecision(mediaId: Long, status: DecisionStatus) {
    val values = ContentValues().apply {
      put(COL_MEDIA_ID, mediaId)
      put(COL_STATUS, status.name)
      put(COL_UPDATED_AT, System.currentTimeMillis())
    }
    writableDatabase.insertWithOnConflict(
      TABLE_DECISIONS,
      null,
      values,
      SQLiteDatabase.CONFLICT_REPLACE,
    )
  }

  override fun clearDecision(mediaId: Long) {
    writableDatabase.delete(TABLE_DECISIONS, "$COL_MEDIA_ID = ?", arrayOf(mediaId.toString()))
  }

  override fun removeDecisions(mediaIds: Collection<Long>) {
    if (mediaIds.isEmpty()) return
    val db = writableDatabase
    db.beginTransaction()
    try {
      mediaIds.forEach { id ->
        db.delete(TABLE_DECISIONS, "$COL_MEDIA_ID = ?", arrayOf(id.toString()))
      }
      db.setTransactionSuccessful()
    } finally {
      db.endTransaction()
    }
  }

  override fun clearAllKept() {
    writableDatabase.delete(
      TABLE_DECISIONS,
      "$COL_STATUS = ?",
      arrayOf(DecisionStatus.KEPT.name),
    )
  }

  override fun pruneMissingDecisions(liveIds: Set<Long>) {
    val existing = getDecisions().keys
    val missing = existing.filter { it !in liveIds }
    if (missing.isNotEmpty()) {
      removeDecisions(missing)
    }
  }

  override fun recordDeletedItems(items: List<PhotoItem>) {
    if (items.isEmpty()) return
    val db = writableDatabase
    db.beginTransaction()
    try {
      val grouped = items.groupBy { FormatUtils.resolveFileType(it.displayName, it.mimeType) }
      grouped.forEach { (fileType, groupItems) ->
        var currentCount = 0
        var currentBytes = 0L
        db.rawQuery(
          "SELECT $COL_DELETED_COUNT, $COL_SAVED_BYTES FROM $TABLE_STATS WHERE $COL_FILE_TYPE = ?",
          arrayOf(fileType),
        ).use { cursor ->
          if (cursor.moveToFirst()) {
            currentCount = cursor.getInt(0)
            currentBytes = cursor.getLong(1)
          }
        }
        val addedCount = groupItems.size
        val addedBytes = groupItems.sumOf { it.sizeBytes.coerceAtLeast(0L) }
        val values = ContentValues().apply {
          put(COL_FILE_TYPE, fileType)
          put(COL_DELETED_COUNT, currentCount + addedCount)
          put(COL_SAVED_BYTES, currentBytes + addedBytes)
        }
        db.insertWithOnConflict(
          TABLE_STATS,
          null,
          values,
          SQLiteDatabase.CONFLICT_REPLACE,
        )
      }
      db.setTransactionSuccessful()
    } finally {
      db.endTransaction()
    }
  }

  override fun getLifetimeStats(): CleanupStats {
    val byType = mutableMapOf<String, TypeStat>()
    var totalCount = 0
    var totalBytes = 0L
    readableDatabase.rawQuery(
      "SELECT $COL_FILE_TYPE, $COL_DELETED_COUNT, $COL_SAVED_BYTES FROM $TABLE_STATS",
      null,
    ).use { cursor ->
      while (cursor.moveToNext()) {
        val fileType = cursor.getString(0)
        val count = cursor.getInt(1)
        val bytes = cursor.getLong(2)
        if (count > 0) {
          byType[fileType] = TypeStat(count = count, bytes = bytes)
          totalCount += count
          totalBytes += bytes
        }
      }
    }
    return CleanupStats(
      deletedCount = totalCount,
      savedBytes = totalBytes,
      byType = byType,
    )
  }

  override fun resetLifetimeStats() {
    writableDatabase.delete(TABLE_STATS, null, null)
  }

  companion object {
    private const val DB_NAME = "sweep.db"
    private const val DB_VERSION = 1

    private const val TABLE_DECISIONS = "photo_decisions"
    private const val COL_MEDIA_ID = "media_id"
    private const val COL_STATUS = "status"
    private const val COL_UPDATED_AT = "updated_at"

    private const val TABLE_STATS = "lifetime_stats"
    private const val COL_FILE_TYPE = "file_type"
    private const val COL_DELETED_COUNT = "deleted_count"
    private const val COL_SAVED_BYTES = "saved_bytes"
  }
}
