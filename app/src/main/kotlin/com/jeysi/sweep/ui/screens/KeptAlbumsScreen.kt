package com.jeysi.sweep.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.jeysi.sweep.data.model.FormatUtils
import com.jeysi.sweep.data.model.KeptAlbum
import com.jeysi.sweep.data.model.PhotoItem
import com.jeysi.sweep.ui.components.PhIcon
import com.jeysi.sweep.ui.components.PhosphorIcons
import com.jeysi.sweep.ui.components.PhotoPreviewDialog
import com.jeysi.sweep.ui.components.SelectionCheckBadge
import com.jeysi.sweep.ui.components.photoGridDragSelect
import com.jeysi.sweep.ui.components.rememberSelectionScale
import com.jeysi.sweep.ui.theme.SweepColors
import com.jeysi.sweep.ui.theme.SweepRadius
import com.jeysi.sweep.ui.theme.SweepSize
import com.jeysi.sweep.ui.theme.SweepSpacing
import com.jeysi.sweep.ui.theme.SweepText

@Composable
fun KeptAlbumsScreen(
  albums: List<KeptAlbum>,
  openedAlbum: KeptAlbum?,
  topInset: Dp,
  selectedIds: Set<Long>,
  onSelectedIdsChange: (Set<Long>) -> Unit,
  onOpenAlbum: (Long?) -> Unit,
  onRemoveFromKept: (PhotoItem) -> Unit,
  onRemoveFromKeptBatch: (List<PhotoItem>) -> Unit,
  onMoveKeptToBin: (PhotoItem) -> Unit,
  onMoveKeptToBinBatch: (List<PhotoItem>) -> Unit,
  onGoToSwipe: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current
  var previewPhoto by remember { mutableStateOf<PhotoItem?>(null) }
  val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
  val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

  if (openedAlbum != null) {
    val gridState = rememberLazyGridState()
    val itemIds = remember(openedAlbum.photos) { openedAlbum.photos.map { it.id } }
    val inSelectionMode = selectedIds.isNotEmpty()

    Box(modifier = modifier.fillMaxSize()) {
      LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(
          start = SweepSpacing.md,
          top = statusBarTop + topInset + SweepSpacing.sm,
          end = SweepSpacing.md,
          bottom = navBarBottom + if (inSelectionMode) 156.dp else SweepSize.stickyNavClearance,
        ),
        horizontalArrangement = Arrangement.spacedBy(SweepSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(SweepSpacing.sm),
        modifier = Modifier
          .fillMaxSize()
          .photoGridDragSelect(
            gridState = gridState,
            itemIds = itemIds,
            selectedIds = selectedIds,
            startPadding = SweepSpacing.md,
            onSelectionChange = onSelectedIdsChange,
          ),
      ) {
        items(openedAlbum.photos, key = { it.id }) { photo ->
          val isSelected = photo.id in selectedIds
          val scale = rememberSelectionScale(isSelected)
          Box(
            modifier = Modifier
              .aspectRatio(1f)
              .graphicsLayer {
                scaleX = scale
                scaleY = scale
              }
              .clip(RoundedCornerShape(SweepRadius.md))
              .background(SweepColors.PhotoFrameBg)
              .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) SweepColors.Accent else SweepColors.Border,
                shape = RoundedCornerShape(SweepRadius.md),
              )
              .clickable {
                if (inSelectionMode) {
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                  val next = if (isSelected) selectedIds - photo.id else selectedIds + photo.id
                  onSelectedIdsChange(next)
                } else {
                  previewPhoto = photo
                }
              },
          ) {
            AsyncImage(
              model = photo.contentUriString,
              contentDescription = photo.displayName,
              contentScale = ContentScale.Fit,
              modifier = Modifier.fillMaxSize(),
            )
            if (inSelectionMode) {
              SelectionCheckBadge(
                isSelected = isSelected,
                modifier = Modifier
                  .align(Alignment.TopStart)
                  .padding(SweepSpacing.xs),
              )
            }
            Text(
              text = FormatUtils.formatSizeMb(photo.sizeBytes),
              style = SweepText.tabular(size = 11.sp, weight = FontWeight.SemiBold, color = SweepColors.Ink),
              modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(SweepSpacing.xs)
                .clip(RoundedCornerShape(SweepRadius.sm))
                .background(SweepColors.PillDark)
                .padding(horizontal = SweepSpacing.xs, vertical = 2.dp),
            )
          }
        }
      }

      if (inSelectionMode) {
        val selectedPhotos = openedAlbum.photos.filter { it.id in selectedIds }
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
              .background(SweepColors.NeutralSolidBg)
              .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onSelectedIdsChange(emptySet())
                onRemoveFromKeptBatch(selectedPhotos)
              },
            contentAlignment = Alignment.Center,
          ) {
            PhIcon(
              resId = PhosphorIcons.UndoRegular,
              contentDescription = "Unkeep selected",
              tint = SweepColors.Ink,
              size = SweepSize.iconLg,
            )
          }

          Box(
            modifier = Modifier
              .size(SweepSize.primaryButton)
              .clip(CircleShape)
              .background(SweepColors.Delete)
              .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onSelectedIdsChange(emptySet())
                onMoveKeptToBinBatch(selectedPhotos)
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
        }
      }
    }
  } else if (albums.isEmpty()) {
    Box(
      modifier = modifier
        .fillMaxSize()
        .navigationBarsPadding()
        .padding(top = statusBarTop + topInset, bottom = SweepSize.stickyNavBarHeight)
        .padding(SweepSpacing.xl),
      contentAlignment = Alignment.Center,
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
          modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(SweepColors.SurfaceElevated)
            .border(1.dp, SweepColors.Border, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          PhIcon(
            resId = PhosphorIcons.ImagesRegular,
            contentDescription = null,
            tint = SweepColors.InkMuted,
            size = SweepSize.iconLg,
          )
        }
        Spacer(modifier = Modifier.height(SweepSpacing.lg))
        Text(
          text = "No kept albums",
          color = SweepColors.Ink,
          fontSize = 16.sp,
          fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.height(SweepSpacing.lg))
        OutlinedButton(
          onClick = onGoToSwipe,
          border = BorderStroke(1.dp, SweepColors.BorderStrong),
          shape = RoundedCornerShape(SweepRadius.pill),
          modifier = Modifier.height(SweepSize.touchMin),
        ) {
          Text(
            text = "Go to Swipe",
            color = SweepColors.Ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }
  } else {
    LazyVerticalGrid(
      columns = GridCells.Fixed(2),
      contentPadding = PaddingValues(
        start = SweepSpacing.lg,
        top = statusBarTop + topInset + SweepSpacing.sm,
        end = SweepSpacing.lg,
        bottom = navBarBottom + SweepSize.stickyNavClearance,
      ),
      horizontalArrangement = Arrangement.spacedBy(SweepSpacing.md),
      verticalArrangement = Arrangement.spacedBy(SweepSpacing.md),
      modifier = modifier.fillMaxSize(),
    ) {
      items(albums, key = { it.bucketId ?: Long.MIN_VALUE }) { album ->
        val isAllKept = album.bucketId == null
        val borderColor = if (isAllKept) SweepColors.KeepBorder.copy(alpha = 0.55f) else SweepColors.Border
        Column(
          modifier = Modifier
            .clip(RoundedCornerShape(SweepRadius.lg))
            .background(SweepColors.Surface)
            .border(1.dp, borderColor, RoundedCornerShape(SweepRadius.lg))
            .clickable { onOpenAlbum(album.bucketId) },
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .aspectRatio(1.1f)
              .background(SweepColors.PhotoFrameBg),
          ) {
            if (album.coverUriString != null) {
              AsyncImage(
                model = album.coverUriString,
                contentDescription = album.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
              )
            }
            Text(
              text = "${album.photos.size}",
              style = SweepText.tabular(size = 11.sp, weight = FontWeight.Bold, color = SweepColors.Keep),
              modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(SweepSpacing.sm)
                .clip(RoundedCornerShape(SweepRadius.pill))
                .background(SweepColors.PillDark)
                .border(1.dp, SweepColors.KeepBorder, RoundedCornerShape(SweepRadius.pill))
                .padding(horizontal = SweepSpacing.sm, vertical = SweepSpacing.xs),
            )
          }
          Column(modifier = Modifier.padding(SweepSpacing.md)) {
            Text(
              text = album.name,
              color = SweepColors.Ink,
              fontSize = 14.sp,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(SweepSpacing.xs))
            Text(
              text = "${album.photos.size} · ${FormatUtils.formatSizeMb(album.totalBytes)}",
              style = SweepText.tabular(size = 12.sp, weight = FontWeight.Normal, color = SweepColors.InkMuted),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }

  previewPhoto?.let { photo ->
    PhotoPreviewDialog(
      photo = photo,
      onDismiss = { previewPhoto = null },
    ) {
      Row(
        modifier = Modifier
          .weight(1f)
          .height(SweepSize.touchMin)
          .clip(RoundedCornerShape(SweepRadius.md))
          .background(SweepColors.SurfaceElevated)
          .border(1.dp, SweepColors.BorderStrong, RoundedCornerShape(SweepRadius.md))
          .clickable {
            onRemoveFromKept(photo)
            previewPhoto = null
          },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        PhIcon(
          resId = PhosphorIcons.UndoRegular,
          contentDescription = null,
          tint = SweepColors.Ink,
          size = SweepSize.iconSm,
        )
        Spacer(modifier = Modifier.width(SweepSpacing.sm))
        Text(text = "Unkeep", color = SweepColors.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
      }

      Row(
        modifier = Modifier
          .weight(1f)
          .height(SweepSize.touchMin)
          .clip(RoundedCornerShape(SweepRadius.md))
          .background(SweepColors.DeleteWash)
          .border(1.dp, SweepColors.DeleteBorder, RoundedCornerShape(SweepRadius.md))
          .clickable {
            onMoveKeptToBin(photo)
            previewPhoto = null
          },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        PhIcon(
          resId = PhosphorIcons.TrashRegular,
          contentDescription = null,
          tint = SweepColors.Delete,
          size = SweepSize.iconSm,
        )
        Spacer(modifier = Modifier.width(SweepSpacing.sm))
        Text(text = "Move to Bin", color = SweepColors.Delete, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
      }
    }
  }
}
