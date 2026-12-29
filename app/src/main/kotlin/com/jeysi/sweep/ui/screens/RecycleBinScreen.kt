package com.jeysi.sweep.ui.screens

import android.os.Build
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.jeysi.sweep.data.model.FormatUtils
import com.jeysi.sweep.data.model.PhotoItem
import com.jeysi.sweep.ui.components.PhIcon
import com.jeysi.sweep.ui.components.PhosphorIcons
import com.jeysi.sweep.ui.components.PhotoPreviewDialog
import com.jeysi.sweep.ui.theme.SweepColors
import com.jeysi.sweep.ui.theme.SweepRadius
import com.jeysi.sweep.ui.theme.SweepSize
import com.jeysi.sweep.ui.theme.SweepSpacing
import com.jeysi.sweep.ui.theme.SweepText

@Composable
fun RecycleBinScreen(
  binPhotos: List<PhotoItem>,
  binTotalBytes: Long,
  hasAllFilesAccess: Boolean,
  isDeleting: Boolean,
  deleteProgressCompleted: Int,
  deleteProgressTotal: Int,
  topInset: Dp,
  onRestorePhoto: (PhotoItem) -> Unit,
  onRestoreAll: () -> Unit,
  onConfirmEmptyBin: () -> Unit,
  onEnableAllFilesAccess: () -> Unit,
  onGoToSwipe: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showConfirmDialog by remember { mutableStateOf(false) }
  var showRestoreAllDialog by remember { mutableStateOf(false) }
  var previewPhoto by remember { mutableStateOf<PhotoItem?>(null) }
  val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
  val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

  Box(modifier = modifier.fillMaxSize()) {
    if (binPhotos.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .navigationBarsPadding()
          .padding(top = statusBarTop + topInset, bottom = SweepSize.floatingNavClearance)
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
              resId = PhosphorIcons.TrashRegular,
              contentDescription = null,
              tint = SweepColors.InkMuted,
              size = SweepSize.iconLg,
            )
          }
          Spacer(modifier = Modifier.height(SweepSpacing.lg))
          Text(
            text = "Recycle Bin is empty",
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
          bottom = navBarBottom + 184.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(SweepSpacing.md),
        verticalArrangement = Arrangement.spacedBy(SweepSpacing.md),
        modifier = Modifier.fillMaxSize(),
      ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !hasAllFilesAccess) {
          item(span = { GridItemSpan(2) }) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(SweepRadius.lg))
                .background(SweepColors.SurfaceElevated)
                .border(1.dp, SweepColors.BorderStrong, RoundedCornerShape(SweepRadius.lg))
                .padding(horizontal = SweepSpacing.md, vertical = SweepSpacing.sm),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "All Files Access off",
                color = SweepColors.InkMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
              )
              Text(
                text = "Enable",
                color = SweepColors.Accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                  .clip(RoundedCornerShape(SweepRadius.pill))
                  .background(SweepColors.AccentWash)
                  .clickable(onClick = onEnableAllFilesAccess)
                  .padding(horizontal = SweepSpacing.md, vertical = SweepSpacing.xs),
              )
            }
          }
        }

        items(binPhotos, key = { it.id }) { photo ->
          Column(
            modifier = Modifier
              .clip(RoundedCornerShape(SweepRadius.lg))
              .background(SweepColors.Surface)
              .border(1.dp, SweepColors.Border, RoundedCornerShape(SweepRadius.lg)),
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.1f)
                .background(SweepColors.PhotoFrameBg)
                .clickable(enabled = !isDeleting) { previewPhoto = photo },
            ) {
              AsyncImage(
                model = photo.contentUriString,
                contentDescription = photo.displayName,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
              )
              Text(
                text = FormatUtils.formatSizeMb(photo.sizeBytes),
                style = SweepText.tabular(size = 11.sp, weight = FontWeight.SemiBold, color = SweepColors.Ink),
                modifier = Modifier
                  .align(Alignment.BottomEnd)
                  .padding(SweepSpacing.sm)
                  .clip(RoundedCornerShape(SweepRadius.sm))
                  .background(SweepColors.PillDark)
                  .padding(horizontal = SweepSpacing.sm, vertical = SweepSpacing.xs),
              )
            }

            Column(
              modifier = Modifier.padding(SweepSpacing.md),
              verticalArrangement = Arrangement.spacedBy(SweepSpacing.sm),
            ) {
              Text(
                text = photo.displayName,
                color = SweepColors.Ink,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              // Icon-only Restore button per tile
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(SweepSize.compactButton)
                  .clip(RoundedCornerShape(SweepRadius.md))
                  .background(SweepColors.KeepSolidBg)
                  .clickable(enabled = !isDeleting) { onRestorePhoto(photo) },
                contentAlignment = Alignment.Center,
              ) {
                PhIcon(
                  resId = PhosphorIcons.UndoRegular,
                  contentDescription = "Restore",
                  tint = SweepColors.Keep,
                  size = SweepSize.iconMd,
                )
              }
            }
          }
        }
      }

      // Split icon-only floating Restore (left) & Bin Delete (right) buttons above main floating nav bar
      Box(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .navigationBarsPadding()
          .padding(start = SweepSpacing.lg, end = SweepSpacing.lg, bottom = 96.dp)
          .fillMaxWidth(),
        contentAlignment = Alignment.Center,
      ) {
        if (isDeleting) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(SweepRadius.pill))
              .background(SweepColors.SurfaceFloating)
              .padding(horizontal = SweepSpacing.lg, vertical = SweepSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(SweepSpacing.xs),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = "Deleting",
                color = SweepColors.Ink,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "$deleteProgressCompleted / $deleteProgressTotal",
                style = SweepText.tabular(size = 12.sp, weight = FontWeight.Medium, color = SweepColors.InkMuted),
              )
            }
            val progress = if (deleteProgressTotal > 0) {
              deleteProgressCompleted.toFloat() / deleteProgressTotal.toFloat()
            } else {
              0f
            }
            LinearProgressIndicator(
              progress = { progress.coerceIn(0f, 1f) },
              color = SweepColors.Delete,
              trackColor = SweepColors.SurfacePressed,
              modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(SweepRadius.pill)),
            )
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier
                .size(SweepSize.primaryButton)
                .clip(CircleShape)
                .background(SweepColors.KeepSolidBg)
                .clickable { showRestoreAllDialog = true },
              contentAlignment = Alignment.Center,
            ) {
              PhIcon(
                resId = PhosphorIcons.UndoRegular,
                contentDescription = "Restore all",
                tint = SweepColors.Keep,
                size = SweepSize.iconLg,
              )
            }

            Box(
              modifier = Modifier
                .size(SweepSize.primaryButton)
                .clip(CircleShape)
                .background(SweepColors.Delete)
                .clickable { showConfirmDialog = true },
              contentAlignment = Alignment.Center,
            ) {
              PhIcon(
                resId = PhosphorIcons.TrashFill,
                contentDescription = "Delete all",
                tint = SweepColors.Background,
                size = SweepSize.iconLg,
              )
            }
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
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(SweepSize.touchMin)
          .clip(RoundedCornerShape(SweepRadius.md))
          .background(SweepColors.KeepSolidBg)
          .clickable {
            onRestorePhoto(photo)
            previewPhoto = null
          },
        contentAlignment = Alignment.Center,
      ) {
        PhIcon(
          resId = PhosphorIcons.UndoRegular,
          contentDescription = "Restore",
          tint = SweepColors.Keep,
          size = SweepSize.iconMd,
        )
      }
    }
  }

  if (showRestoreAllDialog) {
    AlertDialog(
      onDismissRequest = { showRestoreAllDialog = false },
      shape = RoundedCornerShape(SweepRadius.xl),
      containerColor = SweepColors.SurfaceElevated,
      titleContentColor = SweepColors.Ink,
      textContentColor = SweepColors.InkMuted,
      title = {
        Text(text = "Restore all photos?", fontSize = 20.sp, fontWeight = FontWeight.Bold)
      },
      text = {
        Text(
          text = "Move ${binPhotos.size} ${if (binPhotos.size == 1) "photo" else "photos"} back to the Swipe deck.",
          fontSize = 14.sp,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showRestoreAllDialog = false
            onRestoreAll()
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = SweepColors.Keep,
            contentColor = SweepColors.Background,
          ),
          shape = RoundedCornerShape(SweepRadius.md),
          modifier = Modifier.height(SweepSize.compactButton),
        ) {
          Text(text = "Restore All", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
      },
      dismissButton = {
        TextButton(onClick = { showRestoreAllDialog = false }) {
          Text(text = "Cancel", color = SweepColors.Ink, fontSize = 14.sp)
        }
      },
    )
  }

  if (showConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showConfirmDialog = false },
      shape = RoundedCornerShape(SweepRadius.xl),
      containerColor = SweepColors.SurfaceElevated,
      titleContentColor = SweepColors.Ink,
      textContentColor = SweepColors.InkMuted,
      title = {
        Text(text = "Delete permanently?", fontSize = 20.sp, fontWeight = FontWeight.Bold)
      },
      text = {
        Text(
          text = "Remove ${binPhotos.size} ${if (binPhotos.size == 1) "photo" else "photos"} (${FormatUtils.formatSizeMb(binTotalBytes)}) from storage permanently. This cannot be undone.",
          fontSize = 14.sp,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showConfirmDialog = false
            onConfirmEmptyBin()
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = SweepColors.Delete,
            contentColor = SweepColors.Background,
          ),
          shape = RoundedCornerShape(SweepRadius.md),
          modifier = Modifier.height(SweepSize.compactButton),
        ) {
          Text(text = "Delete All", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
      },
      dismissButton = {
        TextButton(onClick = { showConfirmDialog = false }) {
          Text(text = "Cancel", color = SweepColors.Ink, fontSize = 14.sp)
        }
      },
    )
  }
}
