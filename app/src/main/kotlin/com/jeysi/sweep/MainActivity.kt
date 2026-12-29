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
import androidx.annotation.DrawableRes
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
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
import com.jeysi.sweep.ui.components.PhIcon
import com.jeysi.sweep.ui.components.PhosphorIcons
import com.jeysi.sweep.ui.screens.KeptAlbumsScreen
import com.jeysi.sweep.ui.screens.PermissionGateScreen
import com.jeysi.sweep.ui.screens.RecycleBinScreen
import com.jeysi.sweep.ui.screens.SettingsSheet
import com.jeysi.sweep.ui.screens.SwipeScreen
import com.jeysi.sweep.ui.theme.SweepColors
import com.jeysi.sweep.ui.theme.SweepRadius
import com.jeysi.sweep.ui.theme.SweepSize
import com.jeysi.sweep.ui.theme.SweepSpacing
import com.jeysi.sweep.ui.theme.SweepText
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

  var showSettingsSheet by remember { mutableStateOf(false) }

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

  val snackbarBottomOffset = when {
    !canLoadPhotos -> SweepSpacing.lg
    uiState.selectedTab == SweepTab.SWIPE && uiState.deckPhotos.isNotEmpty() -> 148.dp
    uiState.selectedTab == SweepTab.BIN && uiState.binPhotos.isNotEmpty() -> 148.dp
    else -> 84.dp
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(SweepColors.Background),
  ) {
    Scaffold(
      containerColor = Color.Transparent,
      snackbarHost = {
        SnackbarHost(
          hostState = snackbarHostState,
          modifier = Modifier
            .navigationBarsPadding()
            .padding(bottom = snackbarBottomOffset),
        ) { data ->
          Snackbar(
            snackbarData = data,
            containerColor = SweepColors.SurfaceElevated,
            contentColor = SweepColors.Ink,
            shape = RoundedCornerShape(SweepRadius.pill),
            modifier = Modifier.padding(horizontal = SweepSpacing.xl),
          )
        }
      },
      topBar = {
        SweepTopBar(
          uiState = uiState,
          canLoadPhotos = canLoadPhotos,
          isSettingsOpen = showSettingsSheet,
          hasUpdateDot = hasUpdateAvailable,
          onBackFromAlbum = { viewModel.closeAlbumDetail() },
          onOpenSettings = { showSettingsSheet = true },
        )
      },
    ) { innerPadding ->
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(top = innerPadding.calculateTopPadding()),
      ) {
        if (uiState.showUpdateBanner && uiState.updateState is UpdateUiState.Available) {
          val release = (uiState.updateState as UpdateUiState.Available).release
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = SweepSpacing.lg, vertical = SweepSpacing.xs)
              .clip(RoundedCornerShape(SweepRadius.md))
              .background(SweepColors.AccentWash)
              .border(1.dp, SweepColors.Accent.copy(alpha = 0.45f), RoundedCornerShape(SweepRadius.md))
              .clickable { showSettingsSheet = true }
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

    // Literal floating translucent pill navigation bar with Fluent sliding indicator
    if (canLoadPhotos) {
      FloatingSweepNavBar(
        selectedTab = uiState.selectedTab,
        binCount = uiState.binPhotos.size,
        onSelectTab = { viewModel.selectTab(it) },
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(horizontal = SweepSpacing.xl, vertical = SweepSpacing.md),
      )
    }
  }

  if (showSettingsSheet) {
    SettingsSheet(
      uiState = uiState,
      onDismiss = { showSettingsSheet = false },
      onCheckForUpdates = { viewModel.checkForUpdates(silent = false) },
      onDownloadAndInstall = { viewModel.downloadAndInstallUpdate() },
      onResetKeptHistory = { viewModel.resetKeptHistory() },
    )
  }
}

@Composable
private fun SweepTopBar(
  uiState: SweepUiState,
  canLoadPhotos: Boolean,
  isSettingsOpen: Boolean,
  hasUpdateDot: Boolean,
  onBackFromAlbum: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  val openedAlbum = if (canLoadPhotos && uiState.selectedTab == SweepTab.KEPT) uiState.openedAlbum else null

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .statusBarsPadding()
      .padding(
        start = if (openedAlbum != null) SweepSpacing.sm else SweepSpacing.lg,
        end = SweepSpacing.lg,
        top = SweepSpacing.sm,
        bottom = SweepSpacing.sm,
      ),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (openedAlbum != null) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.weight(1f).padding(end = SweepSpacing.sm),
      ) {
        Box(
          modifier = Modifier
            .size(SweepSize.compactButton)
            .clip(CircleShape)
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
        Spacer(modifier = Modifier.width(SweepSpacing.sm))
        Column {
          Text(
            text = openedAlbum.name,
            color = SweepColors.Ink,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${openedAlbum.photos.size} · ${FormatUtils.formatSizeMb(openedAlbum.totalBytes)}",
            style = SweepText.tabular(size = 12.sp, weight = FontWeight.Normal, color = SweepColors.InkMuted),
          )
        }
      }
    } else {
      val title = when {
        !canLoadPhotos || uiState.selectedTab == SweepTab.SWIPE -> "Sweep"
        uiState.selectedTab == SweepTab.KEPT -> "Kept"
        else -> "Bin"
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
          fontSize = 24.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = (-0.4).sp,
        )
        if (pillText != null) {
          Spacer(modifier = Modifier.width(SweepSpacing.sm))
          Text(
            text = pillText,
            style = SweepText.tabular(size = 12.sp, weight = FontWeight.Medium, color = SweepColors.InkMuted),
            modifier = Modifier
              .clip(RoundedCornerShape(SweepRadius.pill))
              .background(SweepColors.Surface)
              .border(1.dp, SweepColors.Border, RoundedCornerShape(SweepRadius.pill))
              .padding(horizontal = SweepSpacing.sm, vertical = SweepSpacing.xs),
          )
        }
      }
    }

    // Settings gear button (Phosphor Gear Regular / Fill)
    Box {
      Box(
        modifier = Modifier
          .size(SweepSize.compactButton)
          .clip(CircleShape)
          .background(SweepColors.SurfaceElevated)
          .border(1.dp, SweepColors.Border, CircleShape)
          .clickable(onClick = onOpenSettings),
        contentAlignment = Alignment.Center,
      ) {
        PhIcon(
          resId = if (isSettingsOpen) PhosphorIcons.GearFill else PhosphorIcons.GearRegular,
          contentDescription = "Settings",
          tint = SweepColors.Ink,
          size = SweepSize.iconMd,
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
private fun FloatingSweepNavBar(
  selectedTab: SweepTab,
  binCount: Int,
  onSelectTab: (SweepTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  val capsuleShape = RoundedCornerShape(SweepRadius.pill)
  val selectedIndex = SweepTab.entries.indexOf(selectedTab).coerceAtLeast(0)

  BoxWithConstraints(
    modifier = modifier
      .fillMaxWidth()
      .height(SweepSize.floatingNavBarHeight)
      .shadow(
        elevation = 20.dp,
        shape = capsuleShape,
        ambientColor = Color.Black,
        spotColor = Color.Black,
      )
      .clip(capsuleShape)
      .background(SweepColors.SurfaceFloating)
      .border(1.dp, SweepColors.BorderStrong, capsuleShape)
      .padding(SweepSpacing.xs),
  ) {
    val slotWidth = maxWidth / 3f
    val indicatorOffset by animateDpAsState(
      targetValue = slotWidth * selectedIndex,
      animationSpec = spring(
        dampingRatio = 0.80f,
        stiffness = Spring.StiffnessMediumLow,
      ),
      label = "FluentNavIndicator",
    )

    // Smooth Fluent sliding active capsule indicator
    Box(
      modifier = Modifier
        .offset(x = indicatorOffset)
        .width(slotWidth)
        .fillMaxHeight()
        .clip(capsuleShape)
        .background(SweepColors.SurfaceFloatingActive)
        .border(1.dp, SweepColors.BorderStrong, capsuleShape),
    )

    Row(
      modifier = Modifier.fillMaxSize(),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      FloatingNavItem(
        label = SweepTab.SWIPE.label,
        filledIconRes = PhosphorIcons.CardsFill,
        regularIconRes = PhosphorIcons.CardsRegular,
        selected = selectedTab == SweepTab.SWIPE,
        badgeCount = 0,
        onClick = { onSelectTab(SweepTab.SWIPE) },
        modifier = Modifier.weight(1f),
      )
      FloatingNavItem(
        label = SweepTab.KEPT.label,
        filledIconRes = PhosphorIcons.ImagesFill,
        regularIconRes = PhosphorIcons.ImagesRegular,
        selected = selectedTab == SweepTab.KEPT,
        badgeCount = 0,
        onClick = { onSelectTab(SweepTab.KEPT) },
        modifier = Modifier.weight(1f),
      )
      FloatingNavItem(
        label = SweepTab.BIN.label,
        filledIconRes = PhosphorIcons.TrashFill,
        regularIconRes = PhosphorIcons.TrashRegular,
        selected = selectedTab == SweepTab.BIN,
        badgeCount = binCount,
        onClick = { onSelectTab(SweepTab.BIN) },
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
private fun FloatingNavItem(
  label: String,
  @DrawableRes filledIconRes: Int,
  @DrawableRes regularIconRes: Int,
  selected: Boolean,
  badgeCount: Int,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val contentColor by animateColorAsState(
    targetValue = if (selected) SweepColors.Ink else SweepColors.InkMuted,
    animationSpec = tween(durationMillis = 180),
    label = "NavContentColor",
  )
  val iconScale by animateFloatAsState(
    targetValue = if (selected) 1.08f else 1.0f,
    animationSpec = spring(
      dampingRatio = 0.72f,
      stiffness = Spring.StiffnessMedium,
    ),
    label = "NavIconScale",
  )

  Column(
    modifier = modifier
      .fillMaxHeight()
      .clip(RoundedCornerShape(SweepRadius.pill))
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
        size = SweepSize.iconMd,
      )
      if (badgeCount > 0) {
        Text(
          text = if (badgeCount > 99) "99+" else "$badgeCount",
          style = SweepText.tabular(size = 10.sp, weight = FontWeight.Bold, color = SweepColors.Background),
          modifier = Modifier
            .align(Alignment.TopEnd)
            .offset(x = 12.dp, y = (-4).dp)
            .clip(RoundedCornerShape(SweepRadius.pill))
            .background(SweepColors.Delete)
            .border(1.5.dp, SweepColors.Surface, RoundedCornerShape(SweepRadius.pill))
            .padding(horizontal = 4.dp, vertical = 1.dp),
        )
      }
    }
    Spacer(modifier = Modifier.height(2.dp))
    Text(
      text = label,
      color = contentColor,
      fontSize = 11.sp,
      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
    )
  }
}
