package com.jeysi.sweep.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.jeysi.sweep.data.model.FormatUtils
import com.jeysi.sweep.data.model.PhotoItem
import com.jeysi.sweep.ui.SweepUiState
import com.jeysi.sweep.ui.components.AdaptivePhotoPill
import com.jeysi.sweep.ui.components.PhIcon
import com.jeysi.sweep.ui.components.PhosphorIcons
import com.jeysi.sweep.ui.components.SelectionCheckBadge
import com.jeysi.sweep.ui.components.photoStaggeredGridDragSelect
import com.jeysi.sweep.ui.components.rememberPhotoContrast
import com.jeysi.sweep.ui.components.rememberSelectionScale
import com.jeysi.sweep.ui.theme.SweepColors
import com.jeysi.sweep.ui.theme.SweepRadius
import com.jeysi.sweep.ui.theme.SweepSize
import com.jeysi.sweep.ui.theme.SweepSpacing

@Composable
fun GalleryScreen(
  uiState: SweepUiState,
  topInset: Dp,
  selectedIds: Set<Long>,
  onSelectedIdsChange: (Set<Long>) -> Unit,
  onBatchDeleteToBin: (List<PhotoItem>) -> Unit,
  onBatchKeep: (List<PhotoItem>) -> Unit,
  onUndo: () -> Unit,
  onSelectFolder: (Long?) -> Unit,
  onOpenBin: () -> Unit,
  onOpenKept: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val haptics = LocalHapticFeedback.current
  val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
  val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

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
        val gridState = rememberLazyStaggeredGridState()
        val itemIds = remember(uiState.deckPhotos) { uiState.deckPhotos.map { it.id } }
        val inSelection = selectedIds.isNotEmpty()

        LazyVerticalStaggeredGrid(
          state = gridState,
          columns = StaggeredGridCells.Fixed(3),
          contentPadding = PaddingValues(
            start = SweepSpacing.md,
            top = statusBarTop + topInset + SweepSpacing.sm,
            end = SweepSpacing.md,
            bottom = navBarBottom + if (inSelection) 156.dp else SweepSize.stickyNavClearance,
          ),
          horizontalArrangement = Arrangement.spacedBy(SweepSpacing.sm),
          verticalItemSpacing = SweepSpacing.sm,
          modifier = Modifier
            .fillMaxSize()
            .photoStaggeredGridDragSelect(
              gridState = gridState,
              itemIds = itemIds,
              selectedIds = selectedIds,
              startPadding = SweepSpacing.md,
              onSelectionChange = onSelectedIdsChange,
            ),
        ) {
          items(uiState.deckPhotos, key = { it.id }) { photo ->
            val isSelected = photo.id in selectedIds
            val scale = rememberSelectionScale(isSelected)
            val contrast = rememberPhotoContrast(photo)

            val initialAspect = if (photo.width > 0 && photo.height > 0) {
              photo.width.toFloat() / photo.height.toFloat()
            } else {
              0f
            }
            var resolvedAspect by remember(photo.id, photo.width, photo.height) {
              mutableFloatStateOf(initialAspect)
            }
            val displayAspect = (if (resolvedAspect > 0f) resolvedAspect else 1f).coerceIn(0.42f, 2.4f)

            val imageRequest = remember(photo.id, photo.contentUriString) {
              ImageRequest.Builder(context)
                .data(photo.contentUriString)
                .size(540)
                .precision(Precision.INEXACT)
                .crossfade(false)
                .build()
            }

            Box(
              modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(displayAspect)
                .graphicsLayer {
                  scaleX = scale
                  scaleY = scale
                }
                .clip(RoundedCornerShape(SweepRadius.md))
                .border(
                  width = if (isSelected) 2.dp else 1.dp,
                  color = if (isSelected) SweepColors.Accent else SweepColors.Border,
                  shape = RoundedCornerShape(SweepRadius.md),
                )
                .clickable {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  val next = if (isSelected) selectedIds - photo.id else selectedIds + photo.id
                  onSelectedIdsChange(next)
                },
            ) {
              AsyncImage(
                model = imageRequest,
                contentDescription = photo.displayName,
                contentScale = ContentScale.Crop,
                onSuccess = { state ->
                  if (resolvedAspect <= 0f) {
                    val s = state.painter.intrinsicSize
                    if (s.width > 0f && s.height > 0f) {
                      resolvedAspect = s.width / s.height
                    }
                  }
                },
                modifier = Modifier.fillMaxSize(),
              )

              SelectionCheckBadge(
                isSelected = isSelected,
                modifier = Modifier
                  .align(Alignment.TopStart)
                  .padding(SweepSpacing.xs),
              )

              AdaptivePhotoPill(
                text = FormatUtils.formatSizeMb(photo.sizeBytes),
                isLightBackground = contrast.bottomEndLight,
                fontSize = 10.sp,
                horizontalPadding = 6.dp,
                verticalPadding = 2.dp,
                cornerRadius = SweepRadius.sm,
                modifier = Modifier
                  .align(Alignment.BottomEnd)
                  .padding(SweepSpacing.xs),
              )
            }
          }
        }

        if (inSelection) {
          val selectedPhotos = uiState.deckPhotos.filter { it.id in selectedIds }
          Row(
            modifier = Modifier
              .align(Alignment.BottomCenter)
              .navigationBarsPadding()
              .padding(start = SweepSpacing.lg, end = SweepSpacing.lg, bottom = 84.dp)
              .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier
                .size(SweepSize.primaryButton)
                .clip(CircleShape)
                .background(SweepColors.Delete)
                .clickable {
                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                  onSelectedIdsChange(emptySet())
                  onBatchDeleteToBin(selectedPhotos)
                },
              contentAlignment = Alignment.Center,
            ) {
              PhIcon(
                resId = PhosphorIcons.TrashFill,
                contentDescription = "Move selected to Bin",
                tint = SweepColors.Background,
                size = SweepSize.iconLg,
              )
            }

            Box(
              modifier = Modifier
                .size(SweepSize.primaryButton)
                .clip(CircleShape)
                .background(SweepColors.Keep)
                .clickable {
                  haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                  onSelectedIdsChange(emptySet())
                  onBatchKeep(selectedPhotos)
                },
              contentAlignment = Alignment.Center,
            ) {
              PhIcon(
                resId = PhosphorIcons.LockFill,
                contentDescription = "Keep selected",
                tint = SweepColors.Background,
                size = SweepSize.iconLg,
              )
            }
          }
        }
      }
    }
  }
}
