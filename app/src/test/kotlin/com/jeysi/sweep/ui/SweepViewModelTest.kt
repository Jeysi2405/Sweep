package com.jeysi.sweep.ui

import android.content.IntentSender
import com.jeysi.sweep.data.local.SweepStateStore
import com.jeysi.sweep.data.media.PhotoRepository
import com.jeysi.sweep.data.model.CleanupStats
import com.jeysi.sweep.data.model.DecisionStatus
import com.jeysi.sweep.data.model.DeleteBatchResult
import com.jeysi.sweep.data.model.FormatUtils
import com.jeysi.sweep.data.model.PhotoItem
import com.jeysi.sweep.data.model.SortOrder
import com.jeysi.sweep.data.model.TypeStat
import com.jeysi.sweep.data.updater.ReleaseInfo
import com.jeysi.sweep.data.updater.ReleaseUpdater
import com.jeysi.sweep.data.updater.SemVer
import com.jeysi.sweep.data.updater.UpdateCheckResult
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SweepViewModelTest {
  private val testDispatcher = StandardTestDispatcher()

  private val p1 = PhotoItem(1L, "content://1", "/p1.jpg", "IMG_1.jpg", 2_000_000L, 1080, 1920, 300L, 10L, "Camera", "image/jpeg")
  private val p2 = PhotoItem(2L, "content://2", "/p2.png", "SHOT_2.png", 5_000_000L, 1440, 3200, 200L, 20L, "Screenshots", "image/png")
  private val p3 = PhotoItem(3L, "content://3", "/p3.jpg", "IMG_3.jpg", 1_000_000L, 1080, 1080, 100L, 10L, "Camera", "image/jpeg")

  @Before
  fun setup() {
    Dispatchers.setMain(testDispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun swipeKeepDeleteUndoAndRestoreFlow() = runTest {
    val store = FakeStateStore()
    val repo = FakePhotoRepository(listOf(p1, p2, p3))
    val updater = FakeReleaseUpdater()
    val vm = SweepViewModel(store, repo, updater, "1.0.0")

    vm.refreshPermissionsAndPhotos(hasReadPermission = true, hasAllFilesAccess = true)
    advanceUntilIdle()

    assertEquals(listOf(p1, p2, p3), vm.uiState.value.deckPhotos)

    vm.swipeRightKeep(p1)
    assertEquals(listOf(p2, p3), vm.uiState.value.deckPhotos)
    assertEquals(2, vm.uiState.value.keptAlbums.size) // All Kept + Camera
    assertEquals("All Kept", vm.uiState.value.keptAlbums[0].name)

    vm.swipeLeftDelete(p2)
    assertEquals(listOf(p3), vm.uiState.value.deckPhotos)
    assertEquals(listOf(p2), vm.uiState.value.binPhotos)
    assertEquals(5_000_000L, vm.uiState.value.binTotalBytes)

    vm.undoLastSwipe()
    assertEquals(listOf(p2, p3), vm.uiState.value.deckPhotos)
    assertTrue(vm.uiState.value.binPhotos.isEmpty())

    vm.swipeLeftDelete(p2)
    vm.restoreFromBin(p2)
    assertEquals(listOf(p2, p3), vm.uiState.value.deckPhotos)
    assertTrue(vm.uiState.value.binPhotos.isEmpty())

    vm.swipeLeftDelete(p2)
    vm.swipeLeftDelete(p3)
    assertEquals(2, vm.uiState.value.binPhotos.size)
    vm.restoreAllFromBin()
    assertTrue(vm.uiState.value.binPhotos.isEmpty())
    assertEquals(listOf(p2, p3), vm.uiState.value.deckPhotos)
  }

  @Test
  fun filterSortAndPermanentDeleteUpdateStats() = runTest {
    val store = FakeStateStore()
    val repo = FakePhotoRepository(listOf(p1, p2, p3))
    val updater = FakeReleaseUpdater()
    val vm = SweepViewModel(store, repo, updater, "1.0.0")

    vm.refreshPermissionsAndPhotos(hasReadPermission = true, hasAllFilesAccess = true)
    advanceUntilIdle()

    vm.toggleSortOrder()
    assertEquals(SortOrder.LARGEST, vm.uiState.value.sortOrder)
    assertEquals(listOf(p2, p1, p3), vm.uiState.value.deckPhotos)

    vm.selectFolder(10L)
    assertEquals(listOf(p1, p3), vm.uiState.value.deckPhotos)

    vm.selectFolder(null)
    vm.swipeLeftDelete(p2)
    vm.emptyBinPermanently()
    advanceUntilIdle()

    assertTrue(vm.uiState.value.binPhotos.isEmpty())
    assertEquals(1, vm.uiState.value.lifetimeStats.deletedCount)
    assertEquals(5_000_000L, vm.uiState.value.lifetimeStats.savedBytes)
    assertFalse(vm.uiState.value.isDeletingBin)
  }

  @Test
  fun detectsAvailableUpdate() = runTest {
    val release = ReleaseInfo(
      tagName = "v1.1.0",
      version = SemVer(1, 1, 0),
      title = "v1.1.0",
      releaseNotes = "- Better performance",
      assetName = "Sweep-v1.1.0-release.apk",
      apkDownloadUrl = "https://example.com/Sweep-v1.1.0-release.apk",
      apkSizeBytes = 4_000_000L,
      htmlUrl = "https://example.com/release",
    )
    val vm = SweepViewModel(
      FakeStateStore(),
      FakePhotoRepository(emptyList()),
      FakeReleaseUpdater(UpdateCheckResult.UpdateAvailable(release)),
      "1.0.0",
    )

    vm.checkForUpdates(silent = false)
    advanceUntilIdle()

    assertTrue(vm.uiState.value.updateState is UpdateUiState.Available)
    assertTrue(vm.uiState.value.showUpdateBanner)
  }

  @Test
  fun emitsUpToDateToastWhenAlreadyLatest() = runTest {
    val vm = SweepViewModel(
      FakeStateStore(),
      FakePhotoRepository(emptyList()),
      FakeReleaseUpdater(UpdateCheckResult.UpToDate("1.3.2")),
      "1.3.2",
    )
    val emitted = mutableListOf<SweepEffect>()
    val job = launch(UnconfinedTestDispatcher(testScheduler)) {
      vm.effects.collect { emitted.add(it) }
    }

    vm.checkForUpdates(silent = false)
    advanceUntilIdle()
    job.cancel()

    assertTrue(vm.uiState.value.updateState is UpdateUiState.UpToDate)
    assertTrue(emitted.any { it is SweepEffect.ShowToast && it.message == "App is up to date" })
  }

  @Test
  fun batchKeepDeleteRestoreAndUndoWorkTogether() = runTest {
    val store = FakeStateStore()
    val repo = FakePhotoRepository(listOf(p1, p2, p3))
    val vm = SweepViewModel(store, repo, FakeReleaseUpdater(), "1.5.2")

    vm.refreshPermissionsAndPhotos(hasReadPermission = true, hasAllFilesAccess = true)
    advanceUntilIdle()

    vm.keepPhotosBatch(listOf(p1, p2))
    assertEquals(listOf(p3), vm.uiState.value.deckPhotos)
    assertEquals(2, vm.uiState.value.keptAlbums.first { it.bucketId == null }.photos.size)

    vm.undoLastSwipe()
    assertEquals(listOf(p1, p2, p3), vm.uiState.value.deckPhotos)
    assertTrue(vm.uiState.value.keptAlbums.isEmpty())

    vm.deletePhotosToBinBatch(listOf(p1, p2))
    assertEquals(listOf(p1, p2), vm.uiState.value.binPhotos)

    vm.restoreFromBinBatch(listOf(p1))
    assertEquals(listOf(p2), vm.uiState.value.binPhotos)

    vm.deleteFromBinPermanently(listOf(p2))
    advanceUntilIdle()
    assertTrue(vm.uiState.value.binPhotos.isEmpty())
    assertEquals(1, vm.uiState.value.lifetimeStats.deletedCount)
  }

  private class FakeStateStore : SweepStateStore {
    private val map = mutableMapOf<Long, DecisionStatus>()
    private val stats = mutableMapOf<String, TypeStat>()

    override fun getDecisions(): Map<Long, DecisionStatus> = map.toMap()
    override fun setDecision(mediaId: Long, status: DecisionStatus) {
      map[mediaId] = status
    }
    override fun clearDecision(mediaId: Long) {
      map.remove(mediaId)
    }
    override fun removeDecisions(mediaIds: Collection<Long>) {
      mediaIds.forEach { map.remove(it) }
    }
    override fun clearAllKept() {
      map.entries.removeAll { it.value == DecisionStatus.KEPT }
    }
    override fun pruneMissingDecisions(liveIds: Set<Long>) {
      map.entries.removeAll { it.key !in liveIds }
    }
    override fun recordDeletedItems(items: List<PhotoItem>) {
      items.forEach { item ->
        val type = FormatUtils.resolveFileType(item.displayName, item.mimeType)
        val prev = stats[type] ?: TypeStat(0, 0L)
        stats[type] = TypeStat(prev.count + 1, prev.bytes + item.sizeBytes)
      }
    }
    override fun getLifetimeStats(): CleanupStats {
      return CleanupStats(
        deletedCount = stats.values.sumOf { it.count },
        savedBytes = stats.values.sumOf { it.bytes },
        byType = stats.toMap(),
      )
    }
    override fun resetLifetimeStats() {
      stats.clear()
    }
  }

  private class FakePhotoRepository(private val items: List<PhotoItem>) : PhotoRepository {
    override suspend fun loadPhotos(): List<PhotoItem> = items
    override suspend fun probeDimensionsIfMissing(photo: PhotoItem): Pair<Int, Int>? = null
    override suspend fun deletePermanently(
      photos: List<PhotoItem>,
      onProgress: (completed: Int, total: Int) -> Unit,
    ): DeleteBatchResult {
      photos.forEachIndexed { idx, _ -> onProgress(idx + 1, photos.size) }
      return DeleteBatchResult(
        deletedPhotos = photos,
        failedPhotos = emptyList(),
        freedBytes = photos.sumOf { it.sizeBytes },
      )
    }
    override fun createFallbackDeleteIntentSender(photos: List<PhotoItem>): IntentSender? = null
  }

  private class FakeReleaseUpdater(
    private val checkResult: UpdateCheckResult = UpdateCheckResult.UpToDate("1.0.0"),
  ) : ReleaseUpdater {
    override suspend fun checkForUpdate(currentVersionName: String): UpdateCheckResult = checkResult
    override suspend fun downloadApk(release: ReleaseInfo, onProgress: (Float) -> Unit): File {
      onProgress(1f)
      return File("fake.apk")
    }
  }
}
