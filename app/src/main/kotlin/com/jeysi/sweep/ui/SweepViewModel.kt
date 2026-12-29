package com.jeysi.sweep.ui

import android.content.IntentSender
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.jeysi.sweep.data.local.SweepStateStore
import com.jeysi.sweep.data.media.PhotoRepository
import com.jeysi.sweep.data.model.CleanupStats
import com.jeysi.sweep.data.model.DecisionStatus
import com.jeysi.sweep.data.model.FolderFilter
import com.jeysi.sweep.data.model.FormatUtils
import com.jeysi.sweep.data.model.KeptAlbum
import com.jeysi.sweep.data.model.PhotoItem
import com.jeysi.sweep.data.model.SortOrder
import com.jeysi.sweep.data.updater.ReleaseInfo
import com.jeysi.sweep.data.updater.ReleaseUpdater
import com.jeysi.sweep.data.updater.UpdateCheckResult
import java.io.File
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class SweepTab(val label: String) {
  SWIPE("Swipe"),
  GALLERY("Gallery"),
  KEPT("Kept"),
  BIN("Bin"),
  SETTINGS("Settings"),
}

sealed interface UpdateUiState {
  data object Idle : UpdateUiState
  data object Checking : UpdateUiState
  data object UpToDate : UpdateUiState
  data class Available(val release: ReleaseInfo) : UpdateUiState
  data class Downloading(val release: ReleaseInfo, val progress: Float) : UpdateUiState
  data class ReadyToInstall(val release: ReleaseInfo, val apkFile: File) : UpdateUiState
  data class Error(val message: String) : UpdateUiState
}

data class SweepUiState(
  val hasStoragePermission: Boolean = false,
  val hasAllFilesAccess: Boolean = false,
  val isLoadingPhotos: Boolean = false,
  val selectedTab: SweepTab = SweepTab.SWIPE,
  val selectedFolderBucketId: Long? = null,
  val sortOrder: SortOrder = SortOrder.NEWEST,
  val availableFolders: List<FolderFilter> = emptyList(),
  val deckPhotos: List<PhotoItem> = emptyList(),
  val reviewedInFilterCount: Int = 0,
  val totalInFilterCount: Int = 0,
  val keptAlbums: List<KeptAlbum> = emptyList(),
  val openedAlbumBucketId: Long? = null,
  val isAlbumDetailOpen: Boolean = false,
  val binPhotos: List<PhotoItem> = emptyList(),
  val binTotalBytes: Long = 0L,
  val canUndo: Boolean = false,
  val lifetimeStats: CleanupStats = CleanupStats(),
  val isDeletingBin: Boolean = false,
  val deleteProgressCompleted: Int = 0,
  val deleteProgressTotal: Int = 0,
  val currentVersionName: String = "1.0.0",
  val updateState: UpdateUiState = UpdateUiState.Idle,
  val showUpdateBanner: Boolean = false,
) {
  val openedAlbum: KeptAlbum?
    get() = if (!isAlbumDetailOpen) {
      null
    } else {
      keptAlbums.firstOrNull { it.bucketId == openedAlbumBucketId }
    }
}

sealed interface SweepEffect {
  data class ShowToast(val message: String) : SweepEffect
  data class LaunchFallbackDelete(
    val intentSender: IntentSender,
    val photos: List<PhotoItem>,
  ) : SweepEffect

  data class InstallApk(val apkFile: File) : SweepEffect
}

private data class UndoEntry(
  val previousStatuses: Map<Long, DecisionStatus?>,
)

class SweepViewModel(
  private val stateStore: SweepStateStore,
  private val photoRepository: PhotoRepository,
  private val releaseUpdater: ReleaseUpdater,
  private val currentVersionName: String,
) : ViewModel() {

  private val _uiState = MutableStateFlow(
    SweepUiState(
      currentVersionName = currentVersionName,
      lifetimeStats = stateStore.getLifetimeStats(),
    ),
  )
  val uiState: StateFlow<SweepUiState> = _uiState.asStateFlow()

  private val _effects = MutableSharedFlow<SweepEffect>(extraBufferCapacity = 16)
  val effects: SharedFlow<SweepEffect> = _effects.asSharedFlow()

  private var allPhotos: List<PhotoItem> = emptyList()
  private var decisions: MutableMap<Long, DecisionStatus> = stateStore.getDecisions().toMutableMap()
  private val undoStack = ArrayDeque<UndoEntry>()
  private val probedIds = mutableSetOf<Long>()
  private var hasStartedInitialUpdateCheck = false

  fun refreshPermissionsAndPhotos(hasReadPermission: Boolean, hasAllFilesAccess: Boolean) {
    _uiState.value = _uiState.value.copy(
      hasStoragePermission = hasReadPermission,
      hasAllFilesAccess = hasAllFilesAccess,
    )
    if (hasReadPermission || hasAllFilesAccess) {
      loadPhotos()
    } else {
      allPhotos = emptyList()
      recomputeState(isLoading = false)
    }
  }

  fun loadPhotos() {
    if (_uiState.value.isLoadingPhotos) return
    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(isLoadingPhotos = true)
      val loaded = runCatching { photoRepository.loadPhotos() }.getOrDefault(emptyList())
      allPhotos = loaded
      val liveIds = loaded.mapTo(mutableSetOf()) { it.id }
      stateStore.pruneMissingDecisions(liveIds)
      decisions = stateStore.getDecisions().toMutableMap()
      recomputeState(isLoading = false)
    }
  }

  fun selectTab(tab: SweepTab) {
    val current = _uiState.value
    if (current.selectedTab == tab) {
      if (tab == SweepTab.KEPT && current.isAlbumDetailOpen) {
        _uiState.value = current.copy(isAlbumDetailOpen = false, openedAlbumBucketId = null)
      }
      return
    }
    _uiState.value = current.copy(
      selectedTab = tab,
      isAlbumDetailOpen = false,
      openedAlbumBucketId = null,
    )
  }

  fun openAlbum(bucketId: Long?) {
    _uiState.value = _uiState.value.copy(
      openedAlbumBucketId = bucketId,
      isAlbumDetailOpen = true,
    )
  }

  fun closeAlbumDetail() {
    _uiState.value = _uiState.value.copy(
      isAlbumDetailOpen = false,
      openedAlbumBucketId = null,
    )
  }

  fun selectFolder(bucketId: Long?) {
    _uiState.value = _uiState.value.copy(selectedFolderBucketId = bucketId)
    recomputeState()
  }

  fun toggleSortOrder() {
    val next = when (_uiState.value.sortOrder) {
      SortOrder.NEWEST -> SortOrder.LARGEST
      SortOrder.LARGEST -> SortOrder.NEWEST
    }
    _uiState.value = _uiState.value.copy(sortOrder = next)
    recomputeState()
  }

  fun swipeLeftDelete(photo: PhotoItem) {
    if (_uiState.value.isDeletingBin) return
    val prev = decisions[photo.id]
    decisions[photo.id] = DecisionStatus.BIN
    stateStore.setDecision(photo.id, DecisionStatus.BIN)
    undoStack.addLast(UndoEntry(mapOf(photo.id to prev)))
    recomputeState()
  }

  fun swipeRightKeep(photo: PhotoItem) {
    if (_uiState.value.isDeletingBin) return
    val prev = decisions[photo.id]
    decisions[photo.id] = DecisionStatus.KEPT
    stateStore.setDecision(photo.id, DecisionStatus.KEPT)
    undoStack.addLast(UndoEntry(mapOf(photo.id to prev)))
    recomputeState()
  }

  fun deletePhotosToBinBatch(photos: List<PhotoItem>) {
    if (_uiState.value.isDeletingBin || photos.isEmpty()) return
    val previous = mutableMapOf<Long, DecisionStatus?>()
    photos.forEach { photo ->
      previous[photo.id] = decisions[photo.id]
      decisions[photo.id] = DecisionStatus.BIN
      stateStore.setDecision(photo.id, DecisionStatus.BIN)
    }
    undoStack.addLast(UndoEntry(previous))
    recomputeState()
    val count = photos.size
    _effects.tryEmit(SweepEffect.ShowToast("Moved $count ${if (count == 1) "photo" else "photos"} to Bin"))
  }

  fun keepPhotosBatch(photos: List<PhotoItem>) {
    if (_uiState.value.isDeletingBin || photos.isEmpty()) return
    val previous = mutableMapOf<Long, DecisionStatus?>()
    photos.forEach { photo ->
      previous[photo.id] = decisions[photo.id]
      decisions[photo.id] = DecisionStatus.KEPT
      stateStore.setDecision(photo.id, DecisionStatus.KEPT)
    }
    undoStack.addLast(UndoEntry(previous))
    recomputeState()
    val count = photos.size
    _effects.tryEmit(SweepEffect.ShowToast("Kept $count ${if (count == 1) "photo" else "photos"}"))
  }

  fun undoLastSwipe() {
    if (_uiState.value.isDeletingBin) return
    val entry = undoStack.removeLastOrNull() ?: return
    entry.previousStatuses.forEach { (id, prev) ->
      if (prev == null) {
        decisions.remove(id)
        stateStore.clearDecision(id)
      } else {
        decisions[id] = prev
        stateStore.setDecision(id, prev)
      }
    }
    recomputeState()
    _effects.tryEmit(SweepEffect.ShowToast("Undone"))
  }

  fun restoreFromBin(photo: PhotoItem) {
    if (_uiState.value.isDeletingBin) return
    decisions.remove(photo.id)
    stateStore.clearDecision(photo.id)
    undoStack.removeAll { photo.id in it.previousStatuses }
    recomputeState()
    _effects.tryEmit(SweepEffect.ShowToast("Restored to deck"))
  }

  fun restoreFromBinBatch(photos: List<PhotoItem>) {
    if (_uiState.value.isDeletingBin || photos.isEmpty()) return
    val ids = photos.mapTo(mutableSetOf()) { it.id }
    ids.forEach { decisions.remove(it) }
    stateStore.removeDecisions(ids)
    undoStack.removeAll { entry -> entry.previousStatuses.keys.any { it in ids } }
    recomputeState()
    val count = photos.size
    _effects.tryEmit(SweepEffect.ShowToast("Restored $count ${if (count == 1) "photo" else "photos"}"))
  }

  fun restoreAllFromBin() {
    val current = _uiState.value
    if (current.isDeletingBin || current.binPhotos.isEmpty()) return
    val binIds = current.binPhotos.mapTo(mutableSetOf()) { it.id }
    binIds.forEach { decisions.remove(it) }
    stateStore.removeDecisions(binIds)
    undoStack.removeAll { entry -> entry.previousStatuses.keys.any { it in binIds } }
    recomputeState()
    _effects.tryEmit(SweepEffect.ShowToast("Restored all photos"))
  }

  fun removeFromKept(photo: PhotoItem) {
    decisions.remove(photo.id)
    stateStore.clearDecision(photo.id)
    undoStack.removeAll { photo.id in it.previousStatuses }
    recomputeState()
    _effects.tryEmit(SweepEffect.ShowToast("Moved back to deck"))
  }

  fun removeFromKeptBatch(photos: List<PhotoItem>) {
    if (photos.isEmpty()) return
    val ids = photos.mapTo(mutableSetOf()) { it.id }
    ids.forEach { decisions.remove(it) }
    stateStore.removeDecisions(ids)
    undoStack.removeAll { entry -> entry.previousStatuses.keys.any { it in ids } }
    recomputeState()
    val count = photos.size
    _effects.tryEmit(SweepEffect.ShowToast("Unkept $count ${if (count == 1) "photo" else "photos"}"))
  }

  fun moveKeptToBin(photo: PhotoItem) {
    decisions[photo.id] = DecisionStatus.BIN
    stateStore.setDecision(photo.id, DecisionStatus.BIN)
    undoStack.removeAll { photo.id in it.previousStatuses }
    recomputeState()
    _effects.tryEmit(SweepEffect.ShowToast("Moved to Bin"))
  }

  fun moveKeptToBinBatch(photos: List<PhotoItem>) {
    if (photos.isEmpty()) return
    val ids = photos.mapTo(mutableSetOf()) { it.id }
    photos.forEach { photo ->
      decisions[photo.id] = DecisionStatus.BIN
      stateStore.setDecision(photo.id, DecisionStatus.BIN)
    }
    undoStack.removeAll { entry -> entry.previousStatuses.keys.any { it in ids } }
    recomputeState()
    val count = photos.size
    _effects.tryEmit(SweepEffect.ShowToast("Moved $count ${if (count == 1) "photo" else "photos"} to Bin"))
  }

  fun emptyBinPermanently() {
    deleteFromBinPermanently(_uiState.value.binPhotos)
  }

  fun deleteFromBinPermanently(photos: List<PhotoItem>) {
    val current = _uiState.value
    if (current.isDeletingBin || photos.isEmpty()) return
    val queue = photos.toList()

    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(
        isDeletingBin = true,
        deleteProgressCompleted = 0,
        deleteProgressTotal = queue.size,
      )

      val result = photoRepository.deletePermanently(queue) { completed, total ->
        _uiState.value = _uiState.value.copy(
          deleteProgressCompleted = completed,
          deleteProgressTotal = total,
        )
      }

      if (result.deletedPhotos.isNotEmpty()) {
        val deletedIds = result.deletedPhotos.mapTo(mutableSetOf()) { it.id }
        stateStore.recordDeletedItems(result.deletedPhotos)
        stateStore.removeDecisions(deletedIds)
        deletedIds.forEach { decisions.remove(it) }
        undoStack.removeAll { entry -> entry.previousStatuses.keys.any { it in deletedIds } }
        allPhotos = allPhotos.filterNot { it.id in deletedIds }
      }

      _uiState.value = _uiState.value.copy(
        isDeletingBin = false,
        deleteProgressCompleted = 0,
        deleteProgressTotal = 0,
        lifetimeStats = stateStore.getLifetimeStats(),
      )
      recomputeState()

      if (result.deletedPhotos.isNotEmpty()) {
        val count = result.deletedPhotos.size
        val sizeText = FormatUtils.formatSizeMb(result.freedBytes)
        _effects.tryEmit(
          SweepEffect.ShowToast("Deleted $count ${if (count == 1) "photo" else "photos"} ($sizeText)"),
        )
      }

      if (result.failedPhotos.isNotEmpty()) {
        val sender = photoRepository.createFallbackDeleteIntentSender(result.failedPhotos)
        if (sender != null) {
          _effects.tryEmit(SweepEffect.LaunchFallbackDelete(sender, result.failedPhotos))
        } else {
          _effects.tryEmit(
            SweepEffect.ShowToast(
              "Could not delete ${result.failedPhotos.size} ${if (result.failedPhotos.size == 1) "photo" else "photos"}",
            ),
          )
        }
      }
    }
  }

  fun onFallbackDeleteSucceeded(photos: List<PhotoItem>) {
    if (photos.isEmpty()) return
    val deletedIds = photos.mapTo(mutableSetOf()) { it.id }
    val freed = photos.sumOf { it.sizeBytes.coerceAtLeast(0L) }
    stateStore.recordDeletedItems(photos)
    stateStore.removeDecisions(deletedIds)
    deletedIds.forEach { decisions.remove(it) }
    undoStack.removeAll { entry -> entry.previousStatuses.keys.any { it in deletedIds } }
    allPhotos = allPhotos.filterNot { it.id in deletedIds }
    _uiState.value = _uiState.value.copy(lifetimeStats = stateStore.getLifetimeStats())
    recomputeState()
    _effects.tryEmit(
      SweepEffect.ShowToast("Deleted ${photos.size} (${FormatUtils.formatSizeMb(freed)})"),
    )
  }

  fun probeTopCardDimensionsIfNeeded() {
    val top = _uiState.value.deckPhotos.firstOrNull() ?: return
    if (top.width > 0 && top.height > 0) return
    if (!probedIds.add(top.id)) return

    viewModelScope.launch {
      val dims = photoRepository.probeDimensionsIfMissing(top) ?: return@launch
      val (w, h) = dims
      if (w <= 0 || h <= 0) return@launch
      allPhotos = allPhotos.map { item ->
        if (item.id == top.id) item.copy(width = w, height = h) else item
      }
      recomputeState()
    }
  }

  fun runStartupUpdateCheckIfNeeded() {
    if (hasStartedInitialUpdateCheck) return
    hasStartedInitialUpdateCheck = true
    checkForUpdates(silent = true)
  }

  fun checkForUpdates(silent: Boolean = false) {
    val current = _uiState.value.updateState
    if (current is UpdateUiState.Checking || current is UpdateUiState.Downloading) return

    viewModelScope.launch {
      if (!silent) {
        _uiState.value = _uiState.value.copy(updateState = UpdateUiState.Checking)
      }
      when (val result = releaseUpdater.checkForUpdate(currentVersionName)) {
        is UpdateCheckResult.UpdateAvailable -> {
          _uiState.value = _uiState.value.copy(
            updateState = UpdateUiState.Available(result.release),
            showUpdateBanner = true,
          )
        }

        is UpdateCheckResult.UpToDate -> {
          _uiState.value = _uiState.value.copy(
            updateState = UpdateUiState.UpToDate,
            showUpdateBanner = false,
          )
          if (!silent) {
            _effects.tryEmit(SweepEffect.ShowToast("App is up to date"))
          }
        }

        is UpdateCheckResult.Error -> {
          if (!silent) {
            _uiState.value = _uiState.value.copy(updateState = UpdateUiState.Error(result.message))
          }
        }
      }
    }
  }

  fun dismissUpdateBanner() {
    _uiState.value = _uiState.value.copy(showUpdateBanner = false)
  }

  fun downloadAndInstallUpdate() {
    val state = _uiState.value.updateState
    val release = when (state) {
      is UpdateUiState.Available -> state.release
      is UpdateUiState.ReadyToInstall -> {
        _effects.tryEmit(SweepEffect.InstallApk(state.apkFile))
        return
      }
      else -> return
    }

    viewModelScope.launch {
      _uiState.value = _uiState.value.copy(
        updateState = UpdateUiState.Downloading(release, 0f),
      )
      runCatching {
        releaseUpdater.downloadApk(release) { progress ->
          _uiState.value = _uiState.value.copy(
            updateState = UpdateUiState.Downloading(release, progress),
          )
        }
      }.onSuccess { apkFile ->
        _uiState.value = _uiState.value.copy(
          updateState = UpdateUiState.ReadyToInstall(release, apkFile),
          showUpdateBanner = false,
        )
        _effects.tryEmit(SweepEffect.InstallApk(apkFile))
      }.onFailure { err ->
        _uiState.value = _uiState.value.copy(
          updateState = UpdateUiState.Error(err.message ?: "Download failed"),
        )
        _effects.tryEmit(SweepEffect.ShowToast("Update download failed"))
      }
    }
  }

  fun resetStats() {
    stateStore.resetLifetimeStats()
    _uiState.value = _uiState.value.copy(lifetimeStats = CleanupStats())
    _effects.tryEmit(SweepEffect.ShowToast("Stats cleared"))
  }

  fun resetKeptHistory() {
    stateStore.clearAllKept()
    val keptIds = decisions.filterValues { it == DecisionStatus.KEPT }.keys.toSet()
    keptIds.forEach { decisions.remove(it) }
    undoStack.removeAll { entry -> entry.previousStatuses.keys.any { it in keptIds } }
    recomputeState()
    _effects.tryEmit(SweepEffect.ShowToast("Kept history cleared"))
  }

  private fun recomputeState(isLoading: Boolean = _uiState.value.isLoadingPhotos) {
    val current = _uiState.value
    val selectedBucket = current.selectedFolderBucketId
    val sortOrder = current.sortOrder

    val undecidedAll = allPhotos.filter { decisions[it.id] == null }
    val keptAll = allPhotos.filter { decisions[it.id] == DecisionStatus.KEPT }
    val binAll = allPhotos.filter { decisions[it.id] == DecisionStatus.BIN }

    val folderCounts = undecidedAll.groupBy { it.bucketId to it.bucketName }
      .map { (key, items) ->
        FolderFilter(
          bucketId = key.first,
          name = key.second,
          remainingCount = items.size,
        )
      }
      .sortedWith(compareByDescending<FolderFilter> { it.remainingCount }.thenBy { it.name })

    val folders = buildList {
      add(FolderFilter(bucketId = null, name = "All Photos", remainingCount = undecidedAll.size))
      addAll(folderCounts)
    }

    val validSelectedBucket = if (
      selectedBucket != null && allPhotos.any { it.bucketId == selectedBucket }
    ) {
      selectedBucket
    } else {
      null
    }

    val photosInFilter = if (validSelectedBucket == null) {
      allPhotos
    } else {
      allPhotos.filter { it.bucketId == validSelectedBucket }
    }

    val deckBase = photosInFilter.filter { decisions[it.id] == null }
    val sortedDeck = when (sortOrder) {
      SortOrder.NEWEST -> deckBase.sortedWith(
        compareByDescending<PhotoItem> { it.dateModifiedSec }.thenByDescending { it.id },
      )
      SortOrder.LARGEST -> deckBase.sortedWith(
        compareByDescending<PhotoItem> { it.sizeBytes }.thenByDescending { it.dateModifiedSec },
      )
    }

    val totalInFilter = photosInFilter.size
    val reviewedInFilter = totalInFilter - deckBase.size

    val sortedKept = keptAll.sortedWith(
      compareByDescending<PhotoItem> { it.dateModifiedSec }.thenByDescending { it.id },
    )
    val albums = buildList {
      if (sortedKept.isNotEmpty()) {
        add(
          KeptAlbum(
            bucketId = null,
            name = "All Kept",
            photos = sortedKept,
            totalBytes = sortedKept.sumOf { it.sizeBytes.coerceAtLeast(0L) },
            coverUriString = sortedKept.firstOrNull()?.contentUriString,
          ),
        )
      }
      sortedKept.groupBy { it.bucketId to it.bucketName }
        .map { (key, photos) ->
          KeptAlbum(
            bucketId = key.first,
            name = key.second,
            photos = photos,
            totalBytes = photos.sumOf { it.sizeBytes.coerceAtLeast(0L) },
            coverUriString = photos.firstOrNull()?.contentUriString,
          )
        }
        .sortedWith(compareByDescending<KeptAlbum> { it.photos.size }.thenBy { it.name })
        .forEach { add(it) }
    }

    val sortedBin = binAll.sortedWith(
      compareByDescending<PhotoItem> { it.dateModifiedSec }.thenByDescending { it.id },
    )
    val keepDetailOpen = current.isAlbumDetailOpen &&
      albums.any { it.bucketId == current.openedAlbumBucketId }

    _uiState.value = current.copy(
      isLoadingPhotos = isLoading,
      selectedFolderBucketId = validSelectedBucket,
      availableFolders = folders,
      deckPhotos = sortedDeck,
      reviewedInFilterCount = reviewedInFilter,
      totalInFilterCount = totalInFilter,
      keptAlbums = albums,
      isAlbumDetailOpen = keepDetailOpen,
      openedAlbumBucketId = if (keepDetailOpen) current.openedAlbumBucketId else null,
      binPhotos = sortedBin,
      binTotalBytes = sortedBin.sumOf { it.sizeBytes.coerceAtLeast(0L) },
      canUndo = undoStack.isNotEmpty(),
      lifetimeStats = stateStore.getLifetimeStats(),
    )
  }

  class Factory(
    private val stateStore: SweepStateStore,
    private val photoRepository: PhotoRepository,
    private val releaseUpdater: ReleaseUpdater,
    private val currentVersionName: String,
  ) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return SweepViewModel(
        stateStore = stateStore,
        photoRepository = photoRepository,
        releaseUpdater = releaseUpdater,
        currentVersionName = currentVersionName,
      ) as T
    }
  }
}
