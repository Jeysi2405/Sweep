package com.jeysi.sweep.ui.screens

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.sweep.data.model.FolderFilter
import com.jeysi.sweep.data.model.PhotoItem
import com.jeysi.sweep.ui.SweepUiState
import com.jeysi.sweep.ui.components.PhIcon
import com.jeysi.sweep.ui.components.PhosphorIcons
import com.jeysi.sweep.ui.components.PhotoPreviewDialog
import com.jeysi.sweep.ui.components.SwipeCardDeck
import com.jeysi.sweep.ui.components.SwipeDirection
import com.jeysi.sweep.ui.theme.SweepColors
import com.jeysi.sweep.ui.theme.SweepRadius
import com.jeysi.sweep.ui.theme.SweepSize
import com.jeysi.sweep.ui.theme.SweepSpacing
import com.jeysi.sweep.ui.theme.SweepText
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeScreen(
  uiState: SweepUiState,
  onSwipeLeftDelete: (PhotoItem) -> Unit,
  onSwipeRightKeep: (PhotoItem) -> Unit,
  onUndo: () -> Unit,
  onSelectFolder: (Long?) -> Unit,
  onToggleSort: () -> Unit,
  onProbeTopDimensions: () -> Unit,
  onOpenBin: () -> Unit,
  onOpenKept: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current
  var showFolderSheet by remember { mutableStateOf(false) }
  var previewPhoto by remember { mutableStateOf<PhotoItem?>(null) }
  var actionCounter by remember { mutableIntStateOf(0) }
  var programmaticAction by remember { mutableStateOf<Pair<Int, SwipeDirection>?>(null) }
  var swipeProgress by remember { mutableFloatStateOf(0f) }

  val selectedFolder = uiState.availableFolders.firstOrNull {
    it.bucketId == uiState.selectedFolderBucketId
  } ?: FolderFilter(null, "All Photos", uiState.deckPhotos.size)

  Box(modifier = modifier.fillMaxSize()) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = SweepSpacing.lg)
        .navigationBarsPadding()
        .padding(bottom = 152.dp),
    ) {
      // Filter & sort bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = SweepSpacing.xs, bottom = SweepSpacing.md),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          modifier = Modifier
            .weight(1f, fill = false)
            .height(SweepSize.compactButton)
            .clip(RoundedCornerShape(SweepRadius.pill))
            .background(SweepColors.SurfaceElevated)
            .border(1.dp, SweepColors.Border, RoundedCornerShape(SweepRadius.pill))
            .clickable { showFolderSheet = true }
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
          Text(
            text = "${selectedFolder.remainingCount}",
            style = SweepText.tabular(size = 12.sp, weight = FontWeight.Medium, color = SweepColors.InkMuted),
            maxLines = 1,
          )
          Spacer(modifier = Modifier.width(SweepSpacing.xs))
          PhIcon(
            resId = PhosphorIcons.CaretDownRegular,
            contentDescription = "Choose folder",
            tint = SweepColors.InkMuted,
            size = SweepSize.iconSm,
          )
        }

        Spacer(modifier = Modifier.width(SweepSpacing.sm))

        Row(
          modifier = Modifier
            .height(SweepSize.compactButton)
            .clip(RoundedCornerShape(SweepRadius.pill))
            .background(SweepColors.SurfaceElevated)
            .border(1.dp, SweepColors.Border, RoundedCornerShape(SweepRadius.pill))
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
            size = SweepSize.iconSm,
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
      }

      // Center deck stage
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
        contentAlignment = Alignment.Center,
      ) {
        when {
          uiState.isLoadingPhotos && uiState.deckPhotos.isEmpty() -> {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              CircularProgressIndicator(
                color = SweepColors.Ink,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(32.dp),
              )
              Spacer(modifier = Modifier.height(SweepSpacing.md))
              Text(
                text = "Loading",
                color = SweepColors.InkMuted,
                fontSize = 14.sp,
              )
            }
          }

          uiState.deckPhotos.isEmpty() -> {
            AllCaughtUpCard(
              isFilteredFolder = uiState.selectedFolderBucketId != null,
              binCount = uiState.binPhotos.size,
              keptCount = uiState.keptAlbums.firstOrNull { it.bucketId == null }?.photos?.size ?: 0,
              canUndo = uiState.canUndo,
              onShowAllPhotos = { onSelectFolder(null) },
              onUndo = onUndo,
              onOpenBin = onOpenBin,
              onOpenKept = onOpenKept,
            )
          }

          else -> {
            SwipeCardDeck(
              photos = uiState.deckPhotos,
              onSwipeLeftDelete = onSwipeLeftDelete,
              onSwipeRightKeep = onSwipeRightKeep,
              onTopCardNeedsDimensions = onProbeTopDimensions,
              onCardTap = { previewPhoto = it },
              onSwipeProgressChanged = { swipeProgress = it },
              programmaticAction = programmaticAction,
              modifier = Modifier.fillMaxSize(),
            )
          }
        }
      }
    }

    // Screen-edge red fading color when swiping left toward the edge
    if (swipeProgress < -0.02f) {
      val intensity = abs(swipeProgress).coerceIn(0f, 1f)
      Box(
        modifier = Modifier
          .fillMaxHeight()
          .width(72.dp)
          .align(Alignment.CenterStart)
          .background(
            Brush.horizontalGradient(
              colors = listOf(
                SweepColors.Delete.copy(alpha = 0.45f * intensity),
                Color.Transparent,
              ),
            ),
          ),
      )
    }

    // Screen-edge green fading color when swiping right toward the edge
    if (swipeProgress > 0.02f) {
      val intensity = swipeProgress.coerceIn(0f, 1f)
      Box(
        modifier = Modifier
          .fillMaxHeight()
          .width(72.dp)
          .align(Alignment.CenterEnd)
          .background(
            Brush.horizontalGradient(
              colors = listOf(
                Color.Transparent,
                SweepColors.Keep.copy(alpha = 0.45f * intensity),
              ),
            ),
          ),
      )
    }

    // Floating Swipe Action Bar positioned right above the main floating nav bar
    if (uiState.deckPhotos.isNotEmpty()) {
      val topPhoto = uiState.deckPhotos.firstOrNull()
      val capsuleShape = RoundedCornerShape(SweepRadius.pill)
      Row(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(start = SweepSpacing.xl, end = SweepSpacing.xl, bottom = 80.dp)
          .fillMaxWidth()
          .height(56.dp)
          .shadow(
            elevation = 16.dp,
            shape = capsuleShape,
            ambientColor = Color.Black,
            spotColor = Color.Black,
          )
          .clip(capsuleShape)
          .background(SweepColors.SurfaceFloating)
          .border(1.dp, SweepColors.BorderStrong, capsuleShape)
          .padding(SweepSpacing.xs),
        horizontalArrangement = Arrangement.spacedBy(SweepSpacing.xs),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FloatingActionPill(
          label = "Delete",
          iconRes = PhosphorIcons.TrashFill,
          tint = SweepColors.Delete,
          background = SweepColors.DeleteWash,
          borderColor = SweepColors.DeleteBorder,
          enabled = topPhoto != null,
          onClick = {
            if (topPhoto != null) {
              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
              actionCounter++
              programmaticAction = actionCounter to SwipeDirection.LEFT_DELETE
            }
          },
          modifier = Modifier.weight(1.1f),
        )

        FloatingActionPill(
          label = "Undo",
          iconRes = PhosphorIcons.UndoRegular,
          tint = SweepColors.Ink,
          background = SweepColors.SurfaceFloatingActive,
          borderColor = SweepColors.Border,
          enabled = uiState.canUndo,
          onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onUndo()
          },
          modifier = Modifier.weight(0.9f),
        )

        FloatingActionPill(
          label = "Keep",
          iconRes = PhosphorIcons.LockFill,
          tint = SweepColors.Keep,
          background = SweepColors.KeepWash,
          borderColor = SweepColors.KeepBorder,
          enabled = topPhoto != null,
          onClick = {
            if (topPhoto != null) {
              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
              actionCounter++
              programmaticAction = actionCounter to SwipeDirection.RIGHT_KEEP
            }
          },
          modifier = Modifier.weight(1.1f),
        )
      }
    }
  }

  previewPhoto?.let { photo ->
    PhotoPreviewDialog(
      photo = photo,
      onDismiss = { previewPhoto = null },
    ) {
      FloatingActionPill(
        label = "Delete",
        iconRes = PhosphorIcons.TrashFill,
        tint = SweepColors.Delete,
        background = SweepColors.DeleteWash,
        borderColor = SweepColors.DeleteBorder,
        enabled = true,
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
          previewPhoto = null
          onSwipeLeftDelete(photo)
        },
        modifier = Modifier.weight(1f),
      )
      FloatingActionPill(
        label = "Keep",
        iconRes = PhosphorIcons.LockFill,
        tint = SweepColors.Keep,
        background = SweepColors.KeepWash,
        borderColor = SweepColors.KeepBorder,
        enabled = true,
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
          previewPhoto = null
          onSwipeRightKeep(photo)
        },
        modifier = Modifier.weight(1f),
      )
    }
  }

  // Folders Bottom Sheet with combined single grouped container
  if (showFolderSheet) {
    ModalBottomSheet(
      onDismissRequest = { showFolderSheet = false },
      sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
      containerColor = SweepColors.Surface,
      contentColor = SweepColors.Ink,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = SweepSpacing.lg)
          .padding(bottom = SweepSpacing.xl),
      ) {
        Text(
          text = "Folders",
          color = SweepColors.Ink,
          fontSize = 20.sp,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(bottom = SweepSpacing.md),
        )
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 420.dp)
            .clip(RoundedCornerShape(SweepRadius.lg))
            .background(SweepColors.SurfaceElevated)
            .border(1.dp, SweepColors.Border, RoundedCornerShape(SweepRadius.lg)),
        ) {
          itemsIndexed(
            items = uiState.availableFolders,
            key = { _, it -> it.bucketId ?: Long.MIN_VALUE },
          ) { index, folder ->
            val isSelected = folder.bucketId == uiState.selectedFolderBucketId
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = SweepSize.primaryButton)
                .background(if (isSelected) SweepColors.SurfacePressed else Color.Transparent)
                .clickable {
                  onSelectFolder(folder.bucketId)
                  showFolderSheet = false
                }
                .padding(horizontal = SweepSpacing.lg, vertical = SweepSpacing.md),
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
                    size = SweepSize.iconSm,
                  )
                  Spacer(modifier = Modifier.width(SweepSpacing.sm))
                }
                Text(
                  text = folder.name,
                  color = SweepColors.Ink,
                  fontSize = 14.sp,
                  fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Text(
                text = "${folder.remainingCount}",
                style = SweepText.tabular(
                  size = 12.sp,
                  weight = FontWeight.SemiBold,
                  color = if (isSelected) SweepColors.Keep else SweepColors.InkMuted,
                ),
              )
            }
            if (index < uiState.availableFolders.lastIndex) {
              HorizontalDivider(
                color = SweepColors.Border,
                thickness = 1.dp,
                modifier = Modifier.padding(horizontal = SweepSpacing.lg),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun FloatingActionPill(
  label: String,
  @DrawableRes iconRes: Int,
  tint: Color,
  background: Color,
  borderColor: Color,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .height(SweepSize.touchMin)
      .alpha(if (enabled) 1f else 0.36f)
      .clip(RoundedCornerShape(SweepRadius.pill))
      .background(background)
      .border(1.dp, borderColor, RoundedCornerShape(SweepRadius.pill))
      .clickable(enabled = enabled, onClick = onClick)
      .padding(horizontal = SweepSpacing.md),
    horizontalArrangement = Arrangement.Center,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    PhIcon(
      resId = iconRes,
      contentDescription = label,
      tint = tint,
      size = SweepSize.iconSm,
    )
    Spacer(modifier = Modifier.width(SweepSpacing.xs))
    Text(
      text = label,
      color = tint,
      fontSize = 12.sp,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
    )
  }
}

@Composable
private fun AllCaughtUpCard(
  isFilteredFolder: Boolean,
  binCount: Int,
  keptCount: Int,
  canUndo: Boolean,
  onShowAllPhotos: () -> Unit,
  onUndo: () -> Unit,
  onOpenBin: () -> Unit,
  onOpenKept: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(SweepRadius.xl))
      .background(SweepColors.Surface)
      .border(1.dp, SweepColors.Border, RoundedCornerShape(SweepRadius.xl))
      .padding(SweepSpacing.xl),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Box(
      modifier = Modifier
        .size(SweepSize.touchMin)
        .clip(CircleShape)
        .background(SweepColors.KeepWash)
        .border(1.dp, SweepColors.KeepBorder, CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      PhIcon(
        resId = PhosphorIcons.CheckCircleFill,
        contentDescription = null,
        tint = SweepColors.Keep,
        size = SweepSize.iconLg,
      )
    }

    Spacer(modifier = Modifier.height(SweepSpacing.lg))

    Text(
      text = "All Caught Up",
      color = SweepColors.Ink,
      fontSize = 20.sp,
      fontWeight = FontWeight.Bold,
    )

    Spacer(modifier = Modifier.height(SweepSpacing.lg))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(SweepSpacing.md),
    ) {
      Column(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(SweepRadius.lg))
          .background(SweepColors.SurfaceElevated)
          .border(1.dp, SweepColors.Border, RoundedCornerShape(SweepRadius.lg))
          .padding(SweepSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "$keptCount",
          style = SweepText.tabular(size = 20.sp, weight = FontWeight.Bold, color = SweepColors.Keep),
        )
        Spacer(modifier = Modifier.height(SweepSpacing.xs))
        Text(text = "Kept", color = SweepColors.InkMuted, fontSize = 12.sp)
      }

      Column(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(SweepRadius.lg))
          .background(SweepColors.SurfaceElevated)
          .border(1.dp, SweepColors.Border, RoundedCornerShape(SweepRadius.lg))
          .padding(SweepSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "$binCount",
          style = SweepText.tabular(size = 20.sp, weight = FontWeight.Bold, color = SweepColors.Delete),
        )
        Spacer(modifier = Modifier.height(SweepSpacing.xs))
        Text(text = "In Bin", color = SweepColors.InkMuted, fontSize = 12.sp)
      }
    }

    Spacer(modifier = Modifier.height(SweepSpacing.lg))

    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(SweepSpacing.sm),
    ) {
      if (isFilteredFolder) {
        Button(
          onClick = onShowAllPhotos,
          colors = ButtonDefaults.buttonColors(
            containerColor = SweepColors.Ink,
            contentColor = SweepColors.Background,
          ),
          shape = RoundedCornerShape(SweepRadius.md),
          modifier = Modifier
            .fillMaxWidth()
            .height(SweepSize.touchMin),
        ) {
          Text(text = "Show All Photos", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
      }

      if (binCount > 0) {
        Button(
          onClick = onOpenBin,
          colors = ButtonDefaults.buttonColors(
            containerColor = SweepColors.DeleteWash,
            contentColor = SweepColors.Delete,
          ),
          shape = RoundedCornerShape(SweepRadius.md),
          modifier = Modifier
            .fillMaxWidth()
            .height(SweepSize.touchMin)
            .border(1.dp, SweepColors.DeleteBorder, RoundedCornerShape(SweepRadius.md)),
        ) {
          Text(text = "Review Bin ($binCount)", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
      }

      if (keptCount > 0) {
        OutlinedButton(
          onClick = onOpenKept,
          border = BorderStroke(1.dp, SweepColors.BorderStrong),
          shape = RoundedCornerShape(SweepRadius.md),
          modifier = Modifier
            .fillMaxWidth()
            .height(SweepSize.touchMin),
        ) {
          Text(text = "Kept Albums", color = SweepColors.Ink, fontSize = 14.sp)
        }
      }

      if (canUndo) {
        OutlinedButton(
          onClick = onUndo,
          border = BorderStroke(1.dp, SweepColors.Border),
          shape = RoundedCornerShape(SweepRadius.md),
          modifier = Modifier
            .fillMaxWidth()
            .height(SweepSize.touchMin),
        ) {
          PhIcon(
            resId = PhosphorIcons.UndoRegular,
            contentDescription = null,
            tint = SweepColors.InkMuted,
            size = SweepSize.iconSm,
          )
          Spacer(modifier = Modifier.width(SweepSpacing.sm))
          Text(text = "Undo", color = SweepColors.InkMuted, fontSize = 14.sp)
        }
      }
    }
  }
}
