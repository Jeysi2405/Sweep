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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jeysi.sweep.data.local.SweepDatabaseHelper
import com.jeysi.sweep.data.media.MediaStorePhotoRepository
import com.jeysi.sweep.data.model.PhotoItem
import com.jeysi.sweep.data.updater.GitHubReleaseUpdater
import com.jeysi.sweep.ui.SweepEffect
import com.jeysi.sweep.ui.SweepTab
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
          snackbarHostState.showSnackbar(effect.message)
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
            modifier = Modifier.padding(bottom = 8.dp),
          )
        }
      },
      topBar = {
        SweepTopBar(
          progressText = if (canLoadPhotos && uiState.selectedTab == SweepTab.SWIPE && uiState.totalInFilterCount > 0) {
            val current = if (uiState.deckPhotos.isNotEmpty()) {
              uiState.reviewedInFilterCount + 1
            } else {
              uiState.totalInFilterCount
            }
            "$current / ${uiState.totalInFilterCount}"
          } else {
            null
          },
          hasUpdateDot = hasUpdateAvailable,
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
              .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Update ${release.tagName} available",
              color = SweepColors.Accent,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
            )
            Icon(
              imageVector = Icons.Outlined.Close,
              contentDescription = "Dismiss update banner",
              tint = SweepColors.InkMuted,
              modifier = Modifier
                .size(16.dp)
                .clickable { viewModel.dismissUpdateBanner() },
            )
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
          when (uiState.selectedTab) {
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
              modifier = Modifier.weight(1f),
            )

            SweepTab.KEPT -> KeptAlbumsScreen(
              albums = uiState.keptAlbums,
              openedAlbum = uiState.openedAlbum,
              onOpenAlbum = { viewModel.openAlbum(it) },
              onCloseAlbum = { viewModel.closeAlbumDetail() },
              onRemoveFromKept = { viewModel.removeFromKept(it) },
              onMoveKeptToBin = { viewModel.moveKeptToBin(it) },
              modifier = Modifier.weight(1f),
            )

            SweepTab.BIN -> RecycleBinScreen(
              binPhotos = uiState.binPhotos,
              binTotalBytes = uiState.binTotalBytes,
              isDeleting = uiState.isDeletingBin,
              deleteProgressCompleted = uiState.deleteProgressCompleted,
              deleteProgressTotal = uiState.deleteProgressTotal,
              onRestorePhoto = { viewModel.restoreFromBin(it) },
              onConfirmEmptyBin = { viewModel.emptyBinPermanently() },
              modifier = Modifier.weight(1f),
            )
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
  progressText: String?,
  hasUpdateDot: Boolean,
  onOpenStats: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .statusBarsPadding()
      .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(
        text = "Sweep",
        color = SweepColors.Ink,
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
      )
      if (progressText != null) {
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = progressText,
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

    Box {
      IconButton(onClick = onOpenStats) {
        Icon(
          imageVector = Icons.Outlined.BarChart,
          contentDescription = "Stats and Updates",
          tint = SweepColors.Ink,
        )
      }
      if (hasUpdateDot) {
        Box(
          modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(top = 10.dp, end = 10.dp)
            .size(8.dp)
            .clip(CircleShape)
            .background(SweepColors.Accent),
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
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .background(SweepColors.Surface)
      .border(1.dp, SweepColors.Border)
      .navigationBarsPadding()
      .padding(horizontal = 12.dp, vertical = 8.dp),
    horizontalArrangement = Arrangement.SpaceEvenly,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    BottomNavItem(
      label = SweepTab.SWIPE.label,
      icon = Icons.Outlined.Style,
      selected = selectedTab == SweepTab.SWIPE,
      badgeCount = 0,
      onClick = { onSelectTab(SweepTab.SWIPE) },
      modifier = Modifier.weight(1f),
    )
    BottomNavItem(
      label = SweepTab.KEPT.label,
      icon = Icons.Outlined.PhotoLibrary,
      selected = selectedTab == SweepTab.KEPT,
      badgeCount = 0,
      onClick = { onSelectTab(SweepTab.KEPT) },
      modifier = Modifier.weight(1f),
    )
    BottomNavItem(
      label = SweepTab.BIN.label,
      icon = Icons.Outlined.DeleteOutline,
      selected = selectedTab == SweepTab.BIN,
      badgeCount = binCount,
      onClick = { onSelectTab(SweepTab.BIN) },
      modifier = Modifier.weight(1f),
    )
  }
}

@Composable
private fun BottomNavItem(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  badgeCount: Int,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val contentColor = if (selected) SweepColors.Ink else SweepColors.InkMuted
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .background(if (selected) SweepColors.SurfaceElevated else Color.Transparent)
      .clickable(onClick = onClick)
      .padding(vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box {
      Icon(
        imageVector = icon,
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
            .padding(start = 12.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(SweepColors.Delete)
            .padding(horizontal = 4.dp, vertical = 1.dp),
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
