package com.jeysi.sweep

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jeysi.sweep.data.local.SweepDatabaseHelper
import com.jeysi.sweep.data.media.MediaStorePhotoRepository
import com.jeysi.sweep.data.model.FolderFilter
import com.jeysi.sweep.data.model.FormatUtils
import com.jeysi.sweep.data.model.PhotoItem
import com.jeysi.sweep.data.updater.GitHubReleaseUpdater
import com.jeysi.sweep.ui.SweepEffect
import com.jeysi.sweep.ui.SweepTab
import com.jeysi.sweep.ui.SweepUiState
import com.jeysi.sweep.ui.SweepViewModel
import com.jeysi.sweep.ui.UpdateUiState
import com.jeysi.sweep.ui.components.AnimatedCounterText
import com.jeysi.sweep.ui.components.AnimatedValueText
import com.jeysi.sweep.ui.components.PhIcon
import com.jeysi.sweep.ui.components.PhosphorIcons
import com.jeysi.sweep.ui.screens.GalleryScreen
import com.jeysi.sweep.ui.screens.KeptAlbumsScreen
import com.jeysi.sweep.ui.screens.PermissionGateScreen
import com.jeysi.sweep.ui.screens.RecycleBinScreen
import com.jeysi.sweep.ui.screens.SettingsScreen
import com.jeysi.sweep.ui.screens.SwipeScreen
import com.jeysi.sweep.ui.theme.SweepColors
import com.jeysi.sweep.ui.theme.SweepRadius
import com.jeysi.sweep.ui.theme.SweepSize
import com.jeysi.sweep.ui.theme.SweepSpacing
import com.jeysi.sweep.ui.theme.SweepText
import com.jeysi.sweep.ui.theme.SweepTheme
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import java.io.File

class MainActivity : ComponentActivity() {

  private lateinit var viewModel: SweepViewModel
  private var pendingFallbackDeletePhotos: List<PhotoItem> = emptyList()
  private var pendingInstallApk: File? = null

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
    )

    val dbHelper = SweepDatabaseHelper(applicationContext)
    val photoRepo = MediaStorePhotoRepository(applicationContext)
    val updater = GitHubReleaseUpdater(applicationContext)
    val factory = SweepViewModel.Factory(
      stateStore = dbHelper,
      photoRepository = photoRepo,
      releaseUpdater = updater,
      currentVersionName = BuildConfig.VERSION_NAME,
    )
    viewModel = ViewModelProvider(this, factory)[SweepViewModel::class.java]

    setContent {
      SweepTheme {
        SweepApp(
          viewModel = viewModel,
          onOpenAllFilesSettings = { openAllFilesAccessSettings() },
          onRequestInstallApk = { apkFile -> triggerApkInstall(apkFile) },
          onStorePendingFallbackPhotos = { pendingFallbackDeletePhotos = it },
          onConsumePendingFallbackPhotos = {
            val list = pendingFallbackDeletePhotos
            pendingFallbackDeletePhotos = emptyList()
            list
          },
          onCheckPendingInstall = {
            val apk = pendingInstallApk
            if (apk != null && GitHubReleaseUpdater.canInstallPackages(this)) {
              pendingInstallApk = null
              launchInstaller(apk)
            }
          },
        )
      }
    }
  }

  private fun openAllFilesAccessSettings() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val intent = Intent(
        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
        Uri.parse("package:$packageName"),
      )
      runCatching { startActivity(intent) }.onFailure {
        startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
      }
    }
  }

  private fun triggerApkInstall(apkFile: File) {
    if (!GitHubReleaseUpdater.canInstallPackages(this)) {
      pendingInstallApk = apkFile
      startActivity(GitHubReleaseUpdater.createUnknownSourcesSettingsIntent(this))
      return
    }
    launchInstaller(apkFile)
  }

  private fun launchInstaller(apkFile: File) {
    runCatching {
      startActivity(GitHubReleaseUpdater.createInstallApkIntent(this, apkFile))
    }
  }
}

@Composable
private fun SweepApp(
  viewModel: SweepViewModel,
  onOpenAllFilesSettings: () -> Unit,
  onRequestInstallApk: (File) -> Unit,
  onStorePendingFallbackPhotos: (List<PhotoItem>) -> Unit,
  onConsumePendingFallbackPhotos: () -> List<PhotoItem>,
  onCheckPendingInstall: () -> Unit,
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val uiState by viewModel.uiState.collectAsState()

  var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

  // Clear selection whenever switching tabs, opening/closing albums, or changing folder filter
  LaunchedEffect(uiState.selectedTab, uiState.openedAlbumBucketId, uiState.isAlbumDetailOpen, uiState.selectedFolderBucketId) {
    selectedIds = emptySet()
  }

  val activeSelectableIds = remember(uiState) {
    when {
      uiState.selectedTab == SweepTab.GALLERY -> uiState.deckPhotos.map { it.id }
      uiState.selectedTab == SweepTab.KEPT && uiState.openedAlbum != null -> uiState.openedAlbum!!.photos.map { it.id }
      uiState.selectedTab == SweepTab.BIN -> uiState.binPhotos.map { it.id }
      else -> emptyList()
    }
  }

  // Prune stale IDs from selection after photos are modified/removed
  LaunchedEffect(activeSelectableIds) {
    if (selectedIds.isNotEmpty()) {
      val valid = activeSelectableIds.toSet()
      val pruned = selectedIds.intersect(valid)
      if (pruned != selectedIds) selectedIds = pruned
    }
  }

  BackHandler(
    enabled = selectedIds.isNotEmpty() ||
      uiState.isAlbumDetailOpen ||
      uiState.selectedTab != SweepTab.SWIPE,
  ) {
    when {
      selectedIds.isNotEmpty() -> selectedIds = emptySet()
      uiState.isAlbumDetailOpen -> viewModel.closeAlbumDetail()
      else -> viewModel.selectTab(SweepTab.SWIPE)
    }
  }

  fun checkPermissions(): Pair<Boolean, Boolean> {
    val allFiles = Build.VERSION.SDK_INT < Build.VERSION_CODES.R ||
      Environment.isExternalStorageManager()
    val readPerm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_MEDIA_IMAGES,
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_EXTERNAL_STORAGE,
      ) == PackageManager.PERMISSION_GRANTED
    }
    return readPerm to allFiles
  }

  val readPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions(),
  ) {
    val (readPerm, allFiles) = checkPermissions()
    viewModel.refreshPermissionsAndPhotos(readPerm, allFiles)
  }

  val fallbackDeleteLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartIntentSenderForResult(),
  ) { result ->
    val photos = onConsumePendingFallbackPhotos()
    if (result.resultCode == Activity.RESULT_OK) {
      viewModel.onFallbackDeleteSucceeded(photos)
    }
  }

  fun launchReadPermissionRequest() {
    val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    } else {
      arrayOf(
        Manifest.permission.READ_EXTERNAL_STORAGE,
        Manifest.permission.WRITE_EXTERNAL_STORAGE,
      )
    }
    readPermissionLauncher.launch(perms)
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        val (readPerm, allFiles) = checkPermissions()
        viewModel.refreshPermissionsAndPhotos(readPerm, allFiles)
        viewModel.runStartupUpdateCheckIfNeeded()
        onCheckPendingInstall()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  LaunchedEffect(viewModel) {
    viewModel.effects.collect { effect ->
      when (effect) {
        is SweepEffect.ShowToast -> {
          Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
        }

        is SweepEffect.LaunchFallbackDelete -> {
          onStorePendingFallbackPhotos(effect.photos)
          fallbackDeleteLauncher.launch(
            IntentSenderRequest.Builder(effect.intentSender).build(),
          )
        }

        is SweepEffect.InstallApk -> {
          onRequestInstallApk(effect.apkFile)
        }
      }
    }
  }

  val hasUpdateAvailable = uiState.updateState is UpdateUiState.Available ||
    uiState.updateState is UpdateUiState.ReadyToInstall
  val canLoadPhotos = uiState.hasStoragePermission || uiState.hasAllFilesAccess
  val hasBanner = uiState.showUpdateBanner && uiState.updateState is UpdateUiState.Available
  val effectiveTopInset = SweepSize.topBarContentHeight + if (hasBanner) 44.dp else 0.dp
  val hazeState = rememberHazeState(blurEnabled = true)

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(SweepColors.Background),
  ) {
    // Full-screen content registered as live blur source behind frosted glass top & bottom bars
    Box(
      modifier = Modifier
        .fillMaxSize()
        .hazeSource(state = hazeState)
        .background(SweepColors.Background),
    ) {
      if (!canLoadPhotos) {
        PermissionGateScreen(
          needsAllFilesAccess = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R,
          onGrantAllFilesAccess = onOpenAllFilesSettings,
          onGrantReadPermission = { launchReadPermissionRequest() },
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        Crossfade(
          targetState = uiState.selectedTab,
          animationSpec = tween(durationMillis = 150),
          label = "TabTransition",
          modifier = Modifier.fillMaxSize(),
        ) { tab ->
          when (tab) {
            SweepTab.SWIPE -> SwipeScreen(
              uiState = uiState,
              topInset = effectiveTopInset,
              onSwipeLeftDelete = { viewModel.swipeLeftDelete(it) },
              onSwipeRightKeep = { viewModel.swipeRightKeep(it) },
              onUndo = { viewModel.undoLastSwipe() },
              onSelectFolder = { viewModel.selectFolder(it) },
              onProbeTopDimensions = { viewModel.probeTopCardDimensionsIfNeeded() },
              onOpenBin = { viewModel.selectTab(SweepTab.BIN) },
              onOpenKept = { viewModel.selectTab(SweepTab.KEPT) },
            )

            SweepTab.GALLERY -> GalleryScreen(
              uiState = uiState,
              topInset = effectiveTopInset,
              selectedIds = selectedIds,
              onSelectedIdsChange = { selectedIds = it },
              onBatchDeleteToBin = { viewModel.deletePhotosToBinBatch(it) },
              onBatchKeep = { viewModel.keepPhotosBatch(it) },
              onUndo = { viewModel.undoLastSwipe() },
              onSelectFolder = { viewModel.selectFolder(it) },
              onOpenBin = { viewModel.selectTab(SweepTab.BIN) },
              onOpenKept = { viewModel.selectTab(SweepTab.KEPT) },
            )

            SweepTab.KEPT -> KeptAlbumsScreen(
              albums = uiState.keptAlbums,
              openedAlbum = uiState.openedAlbum,
              topInset = effectiveTopInset,
              selectedIds = selectedIds,
              onSelectedIdsChange = { selectedIds = it },
              onOpenAlbum = { viewModel.openAlbum(it) },
              onRemoveFromKept = { viewModel.removeFromKept(it) },
              onRemoveFromKeptBatch = { viewModel.removeFromKeptBatch(it) },
              onMoveKeptToBin = { viewModel.moveKeptToBin(it) },
              onMoveKeptToBinBatch = { viewModel.moveKeptToBinBatch(it) },
              onGoToSwipe = { viewModel.selectTab(SweepTab.SWIPE) },
            )

            SweepTab.BIN -> RecycleBinScreen(
              binPhotos = uiState.binPhotos,
              binTotalBytes = uiState.binTotalBytes,
              hasAllFilesAccess = uiState.hasAllFilesAccess,
              isDeleting = uiState.isDeletingBin,
              deleteProgressCompleted = uiState.deleteProgressCompleted,
              deleteProgressTotal = uiState.deleteProgressTotal,
              topInset = effectiveTopInset,
              selectedIds = selectedIds,
              onSelectedIdsChange = { selectedIds = it },
              onRestorePhoto = { viewModel.restoreFromBin(it) },
              onRestoreBatch = { viewModel.restoreFromBinBatch(it) },
              onRestoreAll = { viewModel.restoreAllFromBin() },
              onDeleteBatchPermanently = { viewModel.deleteFromBinPermanently(it) },
              onConfirmEmptyBin = { viewModel.emptyBinPermanently() },
              onEnableAllFilesAccess = onOpenAllFilesSettings,
              onGoToSwipe = { viewModel.selectTab(SweepTab.SWIPE) },
            )

            SweepTab.SETTINGS -> SettingsScreen(
              uiState = uiState,
              topInset = effectiveTopInset,
              onCheckForUpdates = { viewModel.checkForUpdates(silent = false) },
              onDownloadAndInstall = { viewModel.downloadAndInstallUpdate() },
            )
          }
        }
      }
    }

    // Translucent Frosted Glass Top Bar: pitch black over empty black, vivid blur over content
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .align(Alignment.TopCenter)
        .hazeEffect(
          state = hazeState,
          style = HazeStyle(
            backgroundColor = Color.Black,
            tint = HazeTint(color = SweepColors.FrostedGlassTint),
            blurRadius = 28.dp,
            noiseFactor = 0f,
          ),
        ),
    ) {
      val allSelected = activeSelectableIds.isNotEmpty() && selectedIds.size >= activeSelectableIds.size
      SweepTopBar(
        uiState = uiState,
        canLoadPhotos = canLoadPhotos,
        selectedCount = selectedIds.size,
        allSelected = allSelected,
        onClearSelection = { selectedIds = emptySet() },
        onToggleSelectAll = {
          selectedIds = if (allSelected) emptySet() else activeSelectableIds.toSet()
        },
        onBackFromAlbum = { viewModel.closeAlbumDetail() },
        onSelectFolder = { viewModel.selectFolder(it) },
        onToggleSort = { viewModel.toggleSortOrder() },
      )

      if (hasBanner) {
        val release = (uiState.updateState as UpdateUiState.Available).release
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = SweepSpacing.lg, vertical = SweepSpacing.xs)
            .clip(RoundedCornerShape(SweepRadius.md))
            .background(SweepColors.AccentWash)
            .border(1.dp, SweepColors.Accent.copy(alpha = 0.45f), RoundedCornerShape(SweepRadius.md))
            .clickable { viewModel.selectTab(SweepTab.SETTINGS) }
            .padding(start = SweepSpacing.md, end = SweepSpacing.xs, top = SweepSpacing.xs, bottom = SweepSpacing.xs),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Update ${release.tagName} available",
            color = SweepColors.Accent,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f),
          )
          Box(
            modifier = Modifier
              .size(32.dp)
              .clip(CircleShape)
              .clickable { viewModel.dismissUpdateBanner() },
            contentAlignment = Alignment.Center,
          ) {
            PhIcon(
              resId = PhosphorIcons.XRegular,
              contentDescription = "Dismiss",
              tint = SweepColors.InkMuted,
              size = SweepSize.iconSm,
            )
          }
        }
      }
    }

    // Frosted glass sticky bottom navigation bar
    if (canLoadPhotos) {
      StickyFrostedNavBar(
        selectedTab = uiState.selectedTab,
        binCount = uiState.binPhotos.size,
        hasUpdateDot = hasUpdateAvailable,
        hazeState = hazeState,
        onSelectTab = { viewModel.selectTab(it) },
        modifier = Modifier.align(Alignment.BottomCenter),
      )
    }
  }
}

@Composable
private fun SweepTopBar(
  uiState: SweepUiState,
  canLoadPhotos: Boolean,
  selectedCount: Int,
  allSelected: Boolean,
  onClearSelection: () -> Unit,
  onToggleSelectAll: () -> Unit,
  onBackFromAlbum: () -> Unit,
  onSelectFolder: (Long?) -> Unit,
  onToggleSort: () -> Unit,
) {
  val haptics = LocalHapticFeedback.current
  val openedAlbum = if (canLoadPhotos && uiState.selectedTab == SweepTab.KEPT) uiState.openedAlbum else null
  var folderMenuExpanded by remember { mutableStateOf(false) }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .statusBarsPadding()
      .height(SweepSize.topBarContentHeight)
      .padding(
        start = if (selectedCount > 0 || openedAlbum != null) SweepSpacing.sm else SweepSpacing.lg,
        end = SweepSpacing.lg,
      ),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (selectedCount > 0) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f),
      ) {
        Box(
          modifier = Modifier
            .size(SweepSize.compactButton)
            .clip(CircleShape)
            .background(SweepColors.FrostedChipBg)
            .border(1.dp, SweepColors.FrostedBorder, CircleShape)
            .clickable(onClick = onClearSelection),
          contentAlignment = Alignment.Center,
        ) {
          PhIcon(
            resId = PhosphorIcons.XRegular,
            contentDescription = "Cancel selection",
            tint = SweepColors.Ink,
            size = SweepSize.iconMd,
          )
        }
        Spacer(modifier = Modifier.width(SweepSpacing.md))
        AnimatedCounterText(
          count = selectedCount,
          suffix = " selected",
          style = SweepText.tabular(size = 18.sp, weight = FontWeight.Bold, color = SweepColors.Ink),
        )
      }

      Box(
        modifier = Modifier
          .height(36.dp)
          .clip(RoundedCornerShape(SweepRadius.pill))
          .background(SweepColors.FrostedChipBg)
          .border(1.dp, SweepColors.FrostedBorder, RoundedCornerShape(SweepRadius.pill))
          .clickable(onClick = onToggleSelectAll)
          .padding(horizontal = SweepSpacing.md),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = if (allSelected) "Clear" else "All",
          color = SweepColors.Ink,
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
        )
      }
    } else if (openedAlbum != null) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f),
      ) {
        Box(
          modifier = Modifier
            .size(SweepSize.compactButton)
            .clip(CircleShape)
            .background(SweepColors.FrostedChipBg)
            .border(1.dp, SweepColors.FrostedBorder, CircleShape)
            .clickable(onClick = onBackFromAlbum),
          contentAlignment = Alignment.Center,
        ) {
          PhIcon(
            resId = PhosphorIcons.ArrowLeftRegular,
            contentDescription = "Back",
            tint = SweepColors.Ink,
            size = SweepSize.iconMd,
          )
        }
        Spacer(modifier = Modifier.width(SweepSpacing.md))
        Column {
          Text(
            text = openedAlbum.name,
            color = SweepColors.Ink,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Row(verticalAlignment = Alignment.CenterVertically) {
            AnimatedCounterText(
              count = openedAlbum.photos.size,
              style = SweepText.tabular(size = 12.sp, weight = FontWeight.Normal, color = SweepColors.InkMuted),
            )
            Text(
              text = " · ",
              style = SweepText.tabular(size = 12.sp, weight = FontWeight.Normal, color = SweepColors.InkMuted),
            )
            AnimatedValueText(
              text = FormatUtils.formatSizeMb(openedAlbum.totalBytes),
              style = SweepText.tabular(size = 12.sp, weight = FontWeight.Normal, color = SweepColors.InkMuted),
            )
          }
        }
      }
    } else {
      val title = when {
        !canLoadPhotos || uiState.selectedTab == SweepTab.SWIPE -> "Sweep"
        uiState.selectedTab == SweepTab.GALLERY -> "Gallery"
        uiState.selectedTab == SweepTab.KEPT -> "Kept"
        uiState.selectedTab == SweepTab.BIN -> "Bin"
        else -> "Settings"
      }

      Text(
        text = title,
        color = SweepColors.Ink,
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.4).sp,
      )

      if (canLoadPhotos && (uiState.selectedTab == SweepTab.SWIPE || uiState.selectedTab == SweepTab.GALLERY)) {
        val selectedFolder = uiState.availableFolders.firstOrNull {
          it.bucketId == uiState.selectedFolderBucketId
        } ?: FolderFilter(null, "All Photos", uiState.deckPhotos.size)

        Row(
          horizontalArrangement = Arrangement.spacedBy(SweepSpacing.sm),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier
              .height(36.dp)
              .clip(RoundedCornerShape(SweepRadius.pill))
              .background(SweepColors.FrostedChipBg)
              .border(1.dp, SweepColors.FrostedBorder, RoundedCornerShape(SweepRadius.pill))
              .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleSort()
              }
              .padding(horizontal = SweepSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            PhIcon(
              resId = PhosphorIcons.SortRegular,
              contentDescription = null,
              tint = SweepColors.InkMuted,
              size = 14.dp,
            )
            Spacer(modifier = Modifier.width(SweepSpacing.xs))
            Text(
              text = uiState.sortOrder.label,
              color = SweepColors.Ink,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
            )
          }

          Box(contentAlignment = Alignment.TopEnd) {
            Row(
              modifier = Modifier
                .widthIn(max = 148.dp)
                .height(36.dp)
                .clip(RoundedCornerShape(SweepRadius.pill))
                .background(SweepColors.FrostedChipBg)
                .border(1.dp, SweepColors.FrostedBorder, RoundedCornerShape(SweepRadius.pill))
                .clickable { folderMenuExpanded = true }
                .padding(horizontal = SweepSpacing.md),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = selectedFolder.name,
                color = SweepColors.Ink,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
              )
              Spacer(modifier = Modifier.width(SweepSpacing.xs))
              PhIcon(
                resId = if (folderMenuExpanded) PhosphorIcons.CaretUpRegular else PhosphorIcons.CaretDownRegular,
                contentDescription = "Folders",
                tint = SweepColors.InkMuted,
                size = 14.dp,
              )
            }

            DropdownMenu(
              expanded = folderMenuExpanded,
              onDismissRequest = { folderMenuExpanded = false },
              offset = DpOffset(x = 0.dp, y = 6.dp),
              containerColor = SweepColors.SurfaceElevated,
              shape = RoundedCornerShape(SweepRadius.lg),
              border = BorderStroke(1.dp, SweepColors.BorderStrong),
              modifier = Modifier
                .widthIn(min = 196.dp, max = 260.dp)
                .heightIn(max = 360.dp),
            ) {
              uiState.availableFolders.forEach { folder ->
                val isSelected = folder.bucketId == uiState.selectedFolderBucketId
                DropdownMenuItem(
                  text = {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f).padding(end = SweepSpacing.md),
                      ) {
                        if (isSelected) {
                          PhIcon(
                            resId = PhosphorIcons.CheckRegular,
                            contentDescription = null,
                            tint = SweepColors.Keep,
                            size = 14.dp,
                          )
                          Spacer(modifier = Modifier.width(SweepSpacing.sm))
                        }
                        Text(
                          text = folder.name,
                          color = if (isSelected) SweepColors.Ink else SweepColors.InkMuted,
                          fontSize = 14.sp,
                          fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                      AnimatedCounterText(
                        count = folder.remainingCount,
                        style = SweepText.tabular(
                          size = 12.sp,
                          weight = FontWeight.SemiBold,
                          color = if (isSelected) SweepColors.Keep else SweepColors.InkMuted,
                        ),
                      )
                    }
                  },
                  onClick = {
                    onSelectFolder(folder.bucketId)
                    folderMenuExpanded = false
                  },
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StickyFrostedNavBar(
  selectedTab: SweepTab,
  binCount: Int,
  hasUpdateDot: Boolean,
  hazeState: HazeState,
  onSelectTab: (SweepTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .fillMaxWidth()
      .hazeEffect(
        state = hazeState,
        style = HazeStyle(
          backgroundColor = Color.Black,
          tint = HazeTint(color = SweepColors.FrostedGlassTint),
          blurRadius = 28.dp,
          noiseFactor = 0f,
        ),
      )
      .navigationBarsPadding(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(SweepSize.stickyNavBarHeight)
        .padding(horizontal = SweepSpacing.xs),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      StickyNavItem(
        label = SweepTab.SWIPE.label,
        filledIconRes = PhosphorIcons.CardsFill,
        regularIconRes = PhosphorIcons.CardsRegular,
        selected = selectedTab == SweepTab.SWIPE,
        badgeCount = 0,
        showDot = false,
        onClick = { onSelectTab(SweepTab.SWIPE) },
        modifier = Modifier.weight(1f),
      )
      StickyNavItem(
        label = SweepTab.GALLERY.label,
        filledIconRes = PhosphorIcons.GridFill,
        regularIconRes = PhosphorIcons.GridRegular,
        selected = selectedTab == SweepTab.GALLERY,
        badgeCount = 0,
        showDot = false,
        onClick = { onSelectTab(SweepTab.GALLERY) },
        modifier = Modifier.weight(1f),
      )
      StickyNavItem(
        label = SweepTab.KEPT.label,
        filledIconRes = PhosphorIcons.ImagesFill,
        regularIconRes = PhosphorIcons.ImagesRegular,
        selected = selectedTab == SweepTab.KEPT,
        badgeCount = 0,
        showDot = false,
        onClick = { onSelectTab(SweepTab.KEPT) },
        modifier = Modifier.weight(1f),
      )
      StickyNavItem(
        label = SweepTab.BIN.label,
        filledIconRes = PhosphorIcons.TrashFill,
        regularIconRes = PhosphorIcons.TrashRegular,
        selected = selectedTab == SweepTab.BIN,
        badgeCount = binCount,
        showDot = false,
        onClick = { onSelectTab(SweepTab.BIN) },
        modifier = Modifier.weight(1f),
      )
      StickyNavItem(
        label = SweepTab.SETTINGS.label,
        filledIconRes = PhosphorIcons.GearFill,
        regularIconRes = PhosphorIcons.GearRegular,
        selected = selectedTab == SweepTab.SETTINGS,
        badgeCount = 0,
        showDot = hasUpdateDot,
        onClick = { onSelectTab(SweepTab.SETTINGS) },
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun StickyNavItem(
  label: String,
  @DrawableRes filledIconRes: Int,
  @DrawableRes regularIconRes: Int,
  selected: Boolean,
  badgeCount: Int,
  showDot: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val contentColor by animateColorAsState(
    targetValue = if (selected) SweepColors.Ink else SweepColors.InkMuted,
    animationSpec = tween(durationMillis = 180),
    label = "NavContentColor",
  )
  val iconScale by animateFloatAsState(
    targetValue = if (selected) 1.12f else 1.0f,
    animationSpec = spring(
      dampingRatio = 0.72f,
      stiffness = Spring.StiffnessMedium,
    ),
    label = "NavIconScale",
  )

  Column(
    modifier = modifier
      .fillMaxHeight()
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onClick,
      ),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box(
      contentAlignment = Alignment.Center,
      modifier = Modifier.graphicsLayer {
        scaleX = iconScale
        scaleY = iconScale
      },
    ) {
      PhIcon(
        resId = if (selected) filledIconRes else regularIconRes,
        contentDescription = label,
        tint = contentColor,
        size = 22.dp,
      )
      if (badgeCount > 0) {
        AnimatedCounterText(
          count = badgeCount,
          maxDisplay = 99,
          style = SweepText.tabular(size = 10.sp, weight = FontWeight.Bold, color = SweepColors.Background),
          modifier = Modifier
            .align(Alignment.TopEnd)
            .offset(x = 12.dp, y = (-4).dp)
            .clip(RoundedCornerShape(SweepRadius.pill))
            .background(SweepColors.Delete)
            .border(1.5.dp, SweepColors.Background, RoundedCornerShape(SweepRadius.pill))
            .padding(horizontal = 4.dp, vertical = 1.dp),
        )
      } else if (showDot) {
        Box(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .offset(x = 4.dp, y = (-2).dp)
            .size(8.dp)
            .clip(CircleShape)
            .background(SweepColors.Accent)
            .border(1.5.dp, SweepColors.Background, CircleShape),
        )
      }
    }
    Spacer(modifier = Modifier.height(SweepSpacing.xs))
    Text(
      text = label,
      color = contentColor,
      fontSize = 11.sp,
      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
      maxLines = 1,
    )
  }
}
