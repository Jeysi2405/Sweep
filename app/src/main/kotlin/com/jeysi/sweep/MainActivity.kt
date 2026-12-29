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
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jeysi.sweep.data.local.SweepDatabaseHelper
import com.jeysi.sweep.data.media.MediaStorePhotoRepository
import com.jeysi.sweep.data.model.FormatUtils
import com.jeysi.sweep.data.model.PhotoItem
import com.jeysi.sweep.data.updater.GitHubReleaseUpdater
import com.jeysi.sweep.ui.SweepEffect
import com.jeysi.sweep.ui.SweepTab
import com.jeysi.sweep.ui.SweepUiState
import com.jeysi.sweep.ui.SweepViewModel
import com.jeysi.sweep.ui.UpdateUiState
import com.jeysi.sweep.ui.components.ConfettiOverlay
import com.jeysi.sweep.ui.components.DeleteShatterOverlay
import com.jeysi.sweep.ui.screens.KeptAlbumsScreen
import com.jeysi.sweep.ui.screens.PermissionGateScreen
import com.jeysi.sweep.ui.screens.RecycleBinScreen
import com.jeysi.sweep.ui.screens.StatsAndUpdateSheet
import com.jeysi.sweep.ui.screens.SwipeScreen
import com.jeysi.sweep.ui.theme.SweepColors
import com.jeysi.sweep.ui.theme.SweepTheme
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
  val snackbarHostState = remember { SnackbarHostState() }

  var showStatsSheet by remember { mutableStateOf(false) }
  var confettiTrigger by remember { mutableIntStateOf(0) }
  var shatterTrigger by remember { mutableIntStateOf(0) }
  var shatterIntense by remember { mutableStateOf(false) }

  // Back button closes album detail first, then returns to Swipe tab
  BackHandler(enabled = uiState.isAlbumDetailOpen || uiState.selectedTab != SweepTab.SWIPE) {
    if (uiState.isAlbumDetailOpen) {
      viewModel.closeAlbumDetail()
    } else {
      viewModel.selectTab(SweepTab.SWIPE)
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
        SweepEffect.TriggerConfetti -> {
          confettiTrigger++
        }

        is SweepEffect.TriggerDeleteShatter -> {
          shatterIntense = effect.intense
          shatterTrigger++
        }

        is SweepEffect.ShowToast -> {
          snackbarHostState.currentSnackbarData?.dismiss()
          snackbarHostState.showSnackbar(
            message = effect.message,
            duration = SnackbarDuration.Short,
          )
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

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(SweepColors.Background),
  ) {
    Scaffold(
      containerColor = SweepColors.Background,
      snackbarHost = {
        SnackbarHost(snackbarHostState) { data ->
          Snackbar(
            snackbarData = data,
            containerColor = SweepColors.SurfaceElevated,
            contentColor = SweepColors.Ink,
            shape = RoundedCornerShape(999.dp),
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
          )
        }
      },
      topBar = {
        SweepTopBar(
          uiState = uiState,
          canLoadPhotos = canLoadPhotos,
          hasUpdateDot = hasUpdateAvailable,
          onBackFromAlbum = { viewModel.closeAlbumDetail() },
          onOpenStats = { showStatsSheet = true },
        )
      },
      bottomBar = {
        if (canLoadPhotos) {
          SweepBottomBar(
            selectedTab = uiState.selectedTab,
            binCount = uiState.binPhotos.size,
            onSelectTab = { viewModel.selectTab(it) },
          )
        }
      },
    ) { innerPadding ->
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (uiState.showUpdateBanner && uiState.updateState is UpdateUiState.Available) {
          val release = (uiState.updateState as UpdateUiState.Available).release
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 4.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(SweepColors.AccentWash)
              .border(1.dp, SweepColors.Accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
              .clickable { showStatsSheet = true }
              .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Update ${release.tagName} ready  ·  Tap to install",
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
              Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "Dismiss update banner",
                tint = SweepColors.InkMuted,
                modifier = Modifier.size(16.dp),
              )
            }
          }
        }

        if (!canLoadPhotos) {
          PermissionGateScreen(
            needsAllFilesAccess = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R,
            onGrantAllFilesAccess = onOpenAllFilesSettings,
            onGrantReadPermission = { launchReadPermissionRequest() },
            modifier = Modifier.weight(1f),
          )
        } else {
          Crossfade(
            targetState = uiState.selectedTab,
            animationSpec = tween(durationMillis = 150),
            label = "TabTransition",
            modifier = Modifier.weight(1f),
          ) { tab ->
            when (tab) {
              SweepTab.SWIPE -> SwipeScreen(
                uiState = uiState,
                onSwipeLeftDelete = { viewModel.swipeLeftDelete(it) },
                onSwipeRightKeep = { viewModel.swipeRightKeep(it) },
                onUndo = { viewModel.undoLastSwipe() },
                onSelectFolder = { viewModel.selectFolder(it) },
                onToggleSort = { viewModel.toggleSortOrder() },
                onProbeTopDimensions = { viewModel.probeTopCardDimensionsIfNeeded() },
                onOpenBin = { viewModel.selectTab(SweepTab.BIN) },
                onOpenKept = { viewModel.selectTab(SweepTab.KEPT) },
              )

              SweepTab.KEPT -> KeptAlbumsScreen(
                albums = uiState.keptAlbums,
                openedAlbum = uiState.openedAlbum,
                onOpenAlbum = { viewModel.openAlbum(it) },
                onRemoveFromKept = { viewModel.removeFromKept(it) },
                onMoveKeptToBin = { viewModel.moveKeptToBin(it) },
                onGoToSwipe = { viewModel.selectTab(SweepTab.SWIPE) },
              )

              SweepTab.BIN -> RecycleBinScreen(
                binPhotos = uiState.binPhotos,
                binTotalBytes = uiState.binTotalBytes,
                hasAllFilesAccess = uiState.hasAllFilesAccess,
                isDeleting = uiState.isDeletingBin,
                deleteProgressCompleted = uiState.deleteProgressCompleted,
                deleteProgressTotal = uiState.deleteProgressTotal,
                onRestorePhoto = { viewModel.restoreFromBin(it) },
                onRestoreAll = { viewModel.restoreAllFromBin() },
                onConfirmEmptyBin = { viewModel.emptyBinPermanently() },
                onEnableAllFilesAccess = onOpenAllFilesSettings,
                onGoToSwipe = { viewModel.selectTab(SweepTab.SWIPE) },
              )
            }
          }
        }
      }
    }

    // Full-screen non-blocking particle overlays
    ConfettiOverlay(burstTrigger = confettiTrigger)
    DeleteShatterOverlay(burstTrigger = shatterTrigger, intense = shatterIntense)
  }

  if (showStatsSheet) {
    StatsAndUpdateSheet(
      uiState = uiState,
      onDismiss = { showStatsSheet = false },
      onCheckForUpdates = { viewModel.checkForUpdates(silent = false) },
      onDownloadAndInstall = { viewModel.downloadAndInstallUpdate() },
      onResetStats = { viewModel.resetStats() },
      onResetKeptHistory = { viewModel.resetKeptHistory() },
    )
  }
}

@Composable
private fun SweepTopBar(
  uiState: SweepUiState,
  canLoadPhotos: Boolean,
  hasUpdateDot: Boolean,
  onBackFromAlbum: () -> Unit,
  onOpenStats: () -> Unit,
) {
  val openedAlbum = if (canLoadPhotos && uiState.selectedTab == SweepTab.KEPT) uiState.openedAlbum else null

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .statusBarsPadding()
      .padding(start = if (openedAlbum != null) 8.dp else 16.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (openedAlbum != null) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f).padding(end = 8.dp),
      ) {
        Box(
          modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(onClick = onBackFromAlbum),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = "Back to albums",
            tint = SweepColors.Ink,
            modifier = Modifier.size(22.dp),
          )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Column {
          Text(
            text = openedAlbum.name,
            color = SweepColors.Ink,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${openedAlbum.photos.size} ${if (openedAlbum.photos.size == 1) "photo" else "photos"}  ·  ${FormatUtils.formatSizeMb(openedAlbum.totalBytes)}",
            color = SweepColors.InkMuted,
            fontSize = 11.sp,
            style = TextStyle(fontFeatureSettings = "tnum"),
          )
        }
      }
    } else {
      val title = when {
        !canLoadPhotos || uiState.selectedTab == SweepTab.SWIPE -> "Sweep"
        uiState.selectedTab == SweepTab.KEPT -> "Kept"
        else -> "Recycle Bin"
      }
      val pillText = when {
        !canLoadPhotos -> null
        uiState.selectedTab == SweepTab.SWIPE && uiState.totalInFilterCount > 0 -> {
          val current = if (uiState.deckPhotos.isNotEmpty()) {
            uiState.reviewedInFilterCount + 1
          } else {
            uiState.totalInFilterCount
          }
          "$current / ${uiState.totalInFilterCount}"
        }

        uiState.selectedTab == SweepTab.KEPT -> {
          val keptCount = uiState.keptAlbums.firstOrNull { it.bucketId == null }?.photos?.size ?: 0
          if (keptCount > 0) "$keptCount" else null
        }

        uiState.selectedTab == SweepTab.BIN -> {
          if (uiState.binPhotos.isNotEmpty()) {
            "${uiState.binPhotos.size} · ${FormatUtils.formatSizeMb(uiState.binTotalBytes)}"
          } else {
            null
          }
        }

        else -> null
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = title,
          color = SweepColors.Ink,
          fontSize = 22.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = (-0.5).sp,
        )
        if (pillText != null) {
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = pillText,
            color = SweepColors.InkMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            style = TextStyle(fontFeatureSettings = "tnum"),
            modifier = Modifier
              .clip(RoundedCornerShape(999.dp))
              .background(SweepColors.Surface)
              .border(1.dp, SweepColors.Border, RoundedCornerShape(999.dp))
              .padding(horizontal = 9.dp, vertical = 3.dp),
          )
        }
      }
    }

    // Crisp circular elevated Stats & Updates button
    Box {
      Box(
        modifier = Modifier
          .size(38.dp)
          .clip(CircleShape)
          .background(SweepColors.SurfaceElevated)
          .border(1.dp, SweepColors.Border, CircleShape)
          .clickable(onClick = onOpenStats),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Outlined.BarChart,
          contentDescription = "Stats and Updates",
          tint = SweepColors.Ink,
          modifier = Modifier.size(19.dp),
        )
      }
      if (hasUpdateDot) {
        Box(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .offset(x = 1.dp, y = (-1).dp)
            .size(10.dp)
            .clip(CircleShape)
            .background(SweepColors.Accent)
            .border(1.5.dp, SweepColors.Background, CircleShape),
        )
      }
    }
  }
}

@Composable
private fun SweepBottomBar(
  selectedTab: SweepTab,
  binCount: Int,
  onSelectTab: (SweepTab) -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .background(SweepColors.Surface),
  ) {
    HorizontalDivider(color = SweepColors.Border, thickness = 1.dp)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 12.dp, vertical = 8.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      BottomNavItem(
        label = SweepTab.SWIPE.label,
        selectedIcon = Icons.Filled.Style,
        unselectedIcon = Icons.Outlined.Style,
        selected = selectedTab == SweepTab.SWIPE,
        badgeCount = 0,
        onClick = { onSelectTab(SweepTab.SWIPE) },
        modifier = Modifier.weight(1f),
      )
      BottomNavItem(
        label = SweepTab.KEPT.label,
        selectedIcon = Icons.Filled.PhotoLibrary,
        unselectedIcon = Icons.Outlined.PhotoLibrary,
        selected = selectedTab == SweepTab.KEPT,
        badgeCount = 0,
        onClick = { onSelectTab(SweepTab.KEPT) },
        modifier = Modifier.weight(1f),
      )
      BottomNavItem(
        label = SweepTab.BIN.label,
        selectedIcon = Icons.Filled.Delete,
        unselectedIcon = Icons.Outlined.DeleteOutline,
        selected = selectedTab == SweepTab.BIN,
        badgeCount = binCount,
        onClick = { onSelectTab(SweepTab.BIN) },
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun BottomNavItem(
  label: String,
  selectedIcon: ImageVector,
  unselectedIcon: ImageVector,
  selected: Boolean,
  badgeCount: Int,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val contentColor by animateColorAsState(
    targetValue = if (selected) SweepColors.Ink else SweepColors.InkMuted,
    animationSpec = tween(160),
    label = "NavContentColor",
  )
  val bgColor by animateColorAsState(
    targetValue = if (selected) SweepColors.SurfaceElevated else Color.Transparent,
    animationSpec = tween(160),
    label = "NavBgColor",
  )

  Column(
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .background(bgColor)
      .clickable(onClick = onClick)
      .padding(vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector = if (selected) selectedIcon else unselectedIcon,
        contentDescription = label,
        tint = contentColor,
        modifier = Modifier.size(22.dp),
      )
      if (badgeCount > 0) {
        Text(
          text = if (badgeCount > 99) "99+" else "$badgeCount",
          color = SweepColors.Background,
          fontSize = 9.sp,
          fontWeight = FontWeight.Bold,
          style = TextStyle(fontFeatureSettings = "tnum"),
          modifier = Modifier
            .align(Alignment.TopEnd)
            .offset(x = 12.dp, y = (-5).dp)
            .clip(RoundedCornerShape(999.dp))
            .background(SweepColors.Delete)
            .border(1.5.dp, SweepColors.Surface, RoundedCornerShape(999.dp))
            .padding(horizontal = 5.dp, vertical = 1.dp),
        )
      }
    }
    Spacer(modifier = Modifier.height(3.dp))
    Text(
      text = label,
      color = contentColor,
      fontSize = 11.sp,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
    )
  }
}
