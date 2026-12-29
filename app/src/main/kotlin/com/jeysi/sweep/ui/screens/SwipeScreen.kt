package com.jeysi.sweep.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.sweep.data.model.FolderFilter
import com.jeysi.sweep.data.model.PhotoItem
import com.jeysi.sweep.data.model.SortOrder
import com.jeysi.sweep.ui.SweepUiState
import com.jeysi.sweep.ui.components.SwipeCardDeck
import com.jeysi.sweep.ui.theme.SweepColors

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

  val selectedFolder = uiState.availableFolders.firstOrNull {
    it.bucketId == uiState.selectedFolderBucketId
  } ?: FolderFilter(null, "All Photos", uiState.deckPhotos.size)

  Column(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = 16.dp),
  ) {
    // Filter & sort bar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 4.dp, bottom = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        modifier = Modifier
          .clip(RoundedCornerShape(999.dp))
          .background(SweepColors.SurfaceElevated)
          .border(1.dp, SweepColors.Border, RoundedCornerShape(999.dp))
          .clickable { showFolderSheet = true }
          .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = selectedFolder.name,
          color = SweepColors.Ink,
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = "(${selectedFolder.remainingCount})",
          color = SweepColors.InkMuted,
          fontSize = 12.sp,
          style = TextStyle(fontFeatureSettings = "tnum"),
        )
        Spacer(modifier = Modifier.width(2.dp))
        Icon(
          imageVector = Icons.Outlined.KeyboardArrowDown,
          contentDescription = "Choose folder",
          tint = SweepColors.InkMuted,
          modifier = Modifier.size(16.dp),
        )
      }

      Row(
        modifier = Modifier
          .clip(RoundedCornerShape(999.dp))
          .background(SweepColors.SurfaceElevated)
          .border(1.dp, SweepColors.Border, RoundedCornerShape(999.dp))
          .clickable { onToggleSort() }
          .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Outlined.SwapVert,
          contentDescription = null,
          tint = SweepColors.InkMuted,
          modifier = Modifier.size(15.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = uiState.sortOrder.label,
          color = SweepColors.Ink,
          fontSize = 12.sp,
          fontWeight = FontWeight.SemiBold,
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
              modifier = Modifier.size(34.dp),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text = "Loading photos",
              color = SweepColors.InkMuted,
              fontSize = 13.sp,
            )
          }
        }

        uiState.deckPhotos.isEmpty() -> {
          AllCaughtUpCard(
            binCount = uiState.binPhotos.size,
            keptCount = uiState.keptAlbums.firstOrNull { it.bucketId == null }?.photos?.size ?: 0,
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
            modifier = Modifier.fillMaxSize(),
          )
        }
      }
    }

    // Hint text
    if (uiState.deckPhotos.isNotEmpty()) {
      Text(
        text = "Swipe left to delete  ·  Swipe right to keep",
        color = SweepColors.InkMuted,
        fontSize = 11.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 10.dp, bottom = 6.dp),
      )
    } else {
      Spacer(modifier = Modifier.height(10.dp))
    }

    // Thumb action bar
    val topPhoto = uiState.deckPhotos.firstOrNull()
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(bottom = 12.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      ActionPillButton(
        label = "Delete",
        icon = Icons.Outlined.Close,
        tint = SweepColors.Delete,
        background = SweepColors.DeleteWash,
        borderColor = SweepColors.DeleteBorder,
        enabled = topPhoto != null,
        onClick = {
          topPhoto?.let {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onSwipeLeftDelete(it)
          }
        },
        modifier = Modifier.weight(1.1f),
      )

      ActionPillButton(
        label = "Undo",
        icon = Icons.Outlined.Replay,
        tint = SweepColors.Ink,
        background = SweepColors.SurfaceElevated,
        borderColor = SweepColors.Border,
        enabled = uiState.canUndo,
        onClick = {
          haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
          onUndo()
        },
        modifier = Modifier.weight(0.88f),
      )

      ActionPillButton(
        label = "Keep",
        icon = Icons.Outlined.Check,
        tint = SweepColors.Keep,
        background = SweepColors.KeepWash,
        borderColor = SweepColors.KeepBorder,
        enabled = topPhoto != null,
        onClick = {
          topPhoto?.let {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            onSwipeRightKeep(it)
          }
        },
        modifier = Modifier.weight(1.1f),
      )
    }
  }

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
          .padding(horizontal = 16.dp)
          .padding(bottom = 24.dp),
      ) {
        Text(
          text = "Filter by Folder",
          color = SweepColors.Ink,
          fontSize = 18.sp,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
        )
        LazyColumn(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(uiState.availableFolders, key = { it.bucketId ?: Long.MIN_VALUE }) { folder ->
            val isSelected = folder.bucketId == uiState.selectedFolderBucketId
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(if (isSelected) SweepColors.SurfacePressed else SweepColors.SurfaceElevated)
                .border(
                  1.dp,
                  if (isSelected) SweepColors.BorderStrong else SweepColors.Border,
                  RoundedCornerShape(14.dp),
                )
                .clickable {
                  onSelectFolder(folder.bucketId)
                  showFolderSheet = false
                }
                .padding(horizontal = 14.dp, vertical = 14.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = folder.name,
                color = SweepColors.Ink,
                fontSize = 14.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "${folder.remainingCount} left",
                color = if (isSelected) SweepColors.Keep else SweepColors.InkMuted,
                fontSize = 12.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ActionPillButton(
  label: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  tint: Color,
  background: Color,
  borderColor: Color,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .height(54.dp)
      .alpha(if (enabled) 1f else 0.36f)
      .clip(RoundedCornerShape(999.dp))
      .background(background)
      .border(1.dp, borderColor, RoundedCornerShape(999.dp))
      .clickable(enabled = enabled, onClick = onClick)
      .padding(horizontal = 10.dp),
    horizontalArrangement = Arrangement.Center,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = tint,
      modifier = Modifier.size(18.dp),
    )
    Spacer(modifier = Modifier.width(5.dp))
    Text(
      text = label,
      color = tint,
      fontSize = 13.sp,
      fontWeight = FontWeight.Bold,
      maxLines = 1,
    )
  }
}

@Composable
private fun AllCaughtUpCard(
  binCount: Int,
  keptCount: Int,
  onOpenBin: () -> Unit,
  onOpenKept: () -> Unit,
) {
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(24.dp))
      .background(SweepColors.Surface)
      .border(1.dp, SweepColors.Border, RoundedCornerShape(24.dp))
      .padding(24.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(
      text = "All Caught Up",
      color = SweepColors.Ink,
      fontSize = 22.sp,
      fontWeight = FontWeight.Bold,
    )
    Spacer(modifier = Modifier.height(6.dp))
    Text(
      text = "No unreviewed photos in this folder.",
      color = SweepColors.InkMuted,
      fontSize = 13.sp,
      textAlign = TextAlign.Center,
    )
    Spacer(modifier = Modifier.height(20.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Column(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(16.dp))
          .background(SweepColors.SurfaceElevated)
          .border(1.dp, SweepColors.Border, RoundedCornerShape(16.dp))
          .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "$keptCount",
          color = SweepColors.Keep,
          fontSize = 20.sp,
          fontWeight = FontWeight.Bold,
          style = TextStyle(fontFeatureSettings = "tnum"),
        )
        Text(text = "Kept", color = SweepColors.InkMuted, fontSize = 12.sp)
      }

      Column(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(16.dp))
          .background(SweepColors.SurfaceElevated)
          .border(1.dp, SweepColors.Border, RoundedCornerShape(16.dp))
          .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = "$binCount",
          color = SweepColors.Delete,
          fontSize = 20.sp,
          fontWeight = FontWeight.Bold,
          style = TextStyle(fontFeatureSettings = "tnum"),
        )
        Text(text = "In Bin", color = SweepColors.InkMuted, fontSize = 12.sp)
      }
    }

    Spacer(modifier = Modifier.height(18.dp))

    if (binCount > 0) {
      Button(
        onClick = onOpenBin,
        colors = ButtonDefaults.buttonColors(
          containerColor = SweepColors.DeleteWash,
          contentColor = SweepColors.Delete,
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .border(1.dp, SweepColors.DeleteBorder, RoundedCornerShape(14.dp)),
      ) {
        Text(text = "Review Bin ($binCount)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
      }
      Spacer(modifier = Modifier.height(8.dp))
    }

    if (keptCount > 0) {
      OutlinedButton(
        onClick = onOpenKept,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp),
      ) {
        Text(text = "Browse Kept Albums", color = SweepColors.Ink, fontSize = 13.sp)
      }
    }
  }
}
