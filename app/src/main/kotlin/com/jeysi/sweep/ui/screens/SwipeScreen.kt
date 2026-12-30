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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.sweep.data.model.PhotoItem
import com.jeysi.sweep.ui.SweepUiState
import com.jeysi.sweep.ui.components.AnimatedCounterText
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

@Composable
fun SwipeScreen(
  uiState: SweepUiState,
  topInset: Dp,
  onSwipeLeftDelete: (PhotoItem) -> Unit,
  onSwipeRightKeep: (PhotoItem) -> Unit,
  onUndo: () -> Unit,
  onSelectFolder: (Long?) -> Unit,
  onProbeTopDimensions: () -> Unit,
  onOpenBin: () -> Unit,
  onOpenKept: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current
  val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
  var previewPhoto by remember { mutableStateOf<PhotoItem?>(null) }
  var actionCounter by remember { mutableIntStateOf(0) }
  var programmaticAction by remember { mutableStateOf<Pair<Int, SwipeDirection>?>(null) }
  // Read ONLY inside drawBehind so dragging causes ZERO recompositions of SwipeScreen
  val swipeProgressState = remember { mutableFloatStateOf(0f) }

  Box(modifier = modifier.fillMaxSize()) {
    when {
      uiState.isLoadingPhotos && uiState.deckPhotos.isEmpty() -> {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(top = statusBarTop + topInset)
            .navigationBarsPadding()
            .padding(bottom = SweepSize.stickyNavBarHeight),
          contentAlignment = Alignment.Center,
        ) {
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
      }

      uiState.deckPhotos.isEmpty() -> {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = SweepSpacing.lg)
            .padding(top = statusBarTop + topInset)
            .navigationBarsPadding()
            .padding(bottom = SweepSize.stickyNavBarHeight),
          contentAlignment = Alignment.Center,
        ) {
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
      }

      else -> {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .padding(
              start = SweepSpacing.lg,
              end = SweepSpacing.lg,
              top = statusBarTop + topInset + SweepSpacing.xs,
            )
            .navigationBarsPadding()
            .padding(bottom = 148.dp),
          contentAlignment = Alignment.Center,
        ) {
          SwipeCardDeck(
            photos = uiState.deckPhotos,
            swipeProgressState = swipeProgressState,
            onSwipeLeftDelete = onSwipeLeftDelete,
            onSwipeRightKeep = onSwipeRightKeep,
            onTopCardNeedsDimensions = onProbeTopDimensions,
            onCardTap = { previewPhoto = it },
            programmaticAction = programmaticAction,
            modifier = Modifier.fillMaxSize(),
          )
        }

        // Draw-phase screen-edge red (left) & green (right) fading color with zero recomposition
        Spacer(
          modifier = Modifier
            .fillMaxSize()
            .drawBehind {
              val progress = swipeProgressState.floatValue
              val edgeWidth = 72.dp.toPx()
              if (progress < -0.02f) {
                val intensity = abs(progress).coerceIn(0f, 1f)
                drawRect(
                  brush = Brush.horizontalGradient(
                    colors = listOf(
                      SweepColors.Delete.copy(alpha = 0.45f * intensity),
                      Color.Transparent,
                    ),
                    startX = 0f,
                    endX = edgeWidth,
                  ),
                  topLeft = Offset.Zero,
                  size = Size(edgeWidth, size.height),
                )
              } else if (progress > 0.02f) {
                val intensity = progress.coerceIn(0f, 1f)
                val startX = (size.width - edgeWidth).coerceAtLeast(0f)
                drawRect(
                  brush = Brush.horizontalGradient(
                    colors = listOf(
                      Color.Transparent,
                      SweepColors.Keep.copy(alpha = 0.45f * intensity),
                    ),
                    startX = startX,
                    endX = size.width,
                  ),
                  topLeft = Offset(startX, 0f),
                  size = Size(edgeWidth, size.height),
                )
              }
            },
        )

        val topPhoto = uiState.deckPhotos.firstOrNull()
        Row(
          modifier = Modifier
            .align(Alignment.BottomCenter)
            .navigationBarsPadding()
            .padding(start = SweepSpacing.lg, end = SweepSpacing.lg, bottom = 84.dp)
            .fillMaxWidth()
            .height(SweepSize.touchMin),
          horizontalArrangement = Arrangement.spacedBy(SweepSpacing.sm),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          FloatingActionPill(
            label = "Delete",
            iconRes = PhosphorIcons.TrashFill,
            tint = SweepColors.Delete,
            background = SweepColors.DeleteSolidBg,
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
            background = SweepColors.NeutralSolidBg,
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
            background = SweepColors.KeepSolidBg,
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
        background = SweepColors.DeleteSolidBg,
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
        background = SweepColors.KeepSolidBg,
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
}

@Composable
private fun FloatingActionPill(
  label: String,
  @DrawableRes iconRes: Int,
  tint: Color,
  background: Color,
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
internal fun AllCaughtUpCard(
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
        AnimatedCounterText(
          count = keptCount,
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
        AnimatedCounterText(
          count = binCount,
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
          AnimatedCounterText(
            count = binCount,
            prefix = "Review Bin (",
            suffix = ")",
            style = SweepText.tabular(size = 14.sp, weight = FontWeight.Bold, color = SweepColors.Delete),
          )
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
