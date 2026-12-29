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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.jeysi.sweep.data.model.FormatUtils
import com.jeysi.sweep.data.model.PhotoItem
import com.jeysi.sweep.ui.components.PhotoPreviewDialog
import com.jeysi.sweep.ui.theme.SweepColors

@Composable
fun RecycleBinScreen(
  binPhotos: List<PhotoItem>,
  binTotalBytes: Long,
  hasAllFilesAccess: Boolean,
  isDeleting: Boolean,
  deleteProgressCompleted: Int,
  deleteProgressTotal: Int,
  onRestorePhoto: (PhotoItem) -> Unit,
  onRestoreAll: () -> Unit,
  onConfirmEmptyBin: () -> Unit,
  onEnableAllFilesAccess: () -> Unit,
  onGoToSwipe: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showConfirmDialog by remember { mutableStateOf(false) }
  var previewPhoto by remember { mutableStateOf<PhotoItem?>(null) }

  Column(modifier = modifier.fillMaxSize()) {
    if (binPhotos.isEmpty()) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f)
          .padding(24.dp),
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
            Icon(
              imageVector = Icons.Outlined.DeleteOutline,
              contentDescription = null,
              tint = SweepColors.InkMuted,
              modifier = Modifier.size(26.dp),
            )
          }
          Spacer(modifier = Modifier.height(14.dp))
          Text(
            text = "Recycle Bin is empty",
            color = SweepColors.Ink,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Swipe left on photos to stage them here for permanent deletion.",
            color = SweepColors.InkMuted,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(18.dp))
          OutlinedButton(
            onClick = onGoToSwipe,
            border = BorderStroke(1.dp, SweepColors.BorderStrong),
            shape = RoundedCornerShape(999.dp),
          ) {
            Text(
              text = "Back to Swipe",
              color = SweepColors.Ink,
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    } else {
      // Optional direct-delete hint if user only granted basic read permission on Android 11+
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !hasAllFilesAccess) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 4.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(SweepColors.SurfaceElevated)
            .border(1.dp, SweepColors.BorderStrong, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Enable All Files Access to delete directly with no popups.",
            color = SweepColors.InkMuted,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f).padding(end = 10.dp),
          )
          Text(
            text = "Enable",
            color = SweepColors.Accent,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
              .clip(RoundedCornerShape(999.dp))
              .background(SweepColors.AccentWash)
              .clickable(onClick = onEnableAllFilesAccess)
              .padding(horizontal = 10.dp, vertical = 6.dp),
          )
        }
      }

      // Quick bar with tap-to-inspect cue + Restore All when multiple staged
      if (binPhotos.size > 1 && !isDeleting) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 2.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Tap any photo to inspect",
            color = SweepColors.InkMuted,
            fontSize = 12.sp,
          )
          Text(
            text = "Restore All",
            color = SweepColors.Keep,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
              .clip(RoundedCornerShape(999.dp))
              .clickable(onClick = onRestoreAll)
              .padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f),
      ) {
        items(binPhotos, key = { it.id }) { photo ->
          Column(
            modifier = Modifier
              .clip(RoundedCornerShape(18.dp))
              .background(SweepColors.Surface)
              .border(1.dp, SweepColors.Border, RoundedCornerShape(18.dp)),
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.15f)
                .background(SweepColors.SurfaceElevated)
                .clickable(enabled = !isDeleting) { previewPhoto = photo },
            ) {
              AsyncImage(
                model = photo.contentUriString,
                contentDescription = photo.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
              Text(
                text = FormatUtils.formatSizeMb(photo.sizeBytes),
                color = SweepColors.Ink,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(fontFeatureSettings = "tnum"),
                modifier = Modifier
                  .align(Alignment.BottomEnd)
                  .padding(8.dp)
                  .clip(RoundedCornerShape(8.dp))
                  .background(SweepColors.PillDark)
                  .padding(horizontal = 7.dp, vertical = 3.dp),
              )
            }

            Column(
              modifier = Modifier.padding(10.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = photo.displayName,
                color = SweepColors.Ink,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(38.dp)
                  .clip(RoundedCornerShape(10.dp))
                  .background(SweepColors.KeepWash)
                  .border(1.dp, SweepColors.KeepBorder, RoundedCornerShape(10.dp))
                  .clickable(enabled = !isDeleting) { onRestorePhoto(photo) },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = Icons.Outlined.Replay,
                  contentDescription = null,
                  tint = SweepColors.Keep,
                  modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                  text = "Restore",
                  color = SweepColors.Keep,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      }

      // Sticky delete footer with crisp single top divider
      HorizontalDivider(color = SweepColors.Border, thickness = 1.dp)
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(SweepColors.Surface)
          .padding(horizontal = 16.dp, vertical = 12.dp),
      ) {
        if (isDeleting) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Deleting from storage",
              color = SweepColors.Ink,
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = "$deleteProgressCompleted / $deleteProgressTotal",
              color = SweepColors.InkMuted,
              fontSize = 12.sp,
              style = TextStyle(fontFeatureSettings = "tnum"),
            )
          }
          Spacer(modifier = Modifier.height(8.dp))
          val progress = if (deleteProgressTotal > 0) {
            deleteProgressCompleted.toFloat() / deleteProgressTotal.toFloat()
          } else {
            0f
          }
          LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            color = SweepColors.Delete,
            trackColor = SweepColors.SurfaceElevated,
            modifier = Modifier
              .fillMaxWidth()
              .height(6.dp)
              .clip(RoundedCornerShape(999.dp)),
          )
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = "Free ${FormatUtils.formatSizeMb(binTotalBytes)}",
                color = SweepColors.Ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(fontFeatureSettings = "tnum"),
              )
              Text(
                text = "${binPhotos.size} ${if (binPhotos.size == 1) "photo" else "photos"} ready to delete",
                color = SweepColors.InkMuted,
                fontSize = 12.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
              )
            }
            Button(
              onClick = { showConfirmDialog = true },
              colors = ButtonDefaults.buttonColors(
                containerColor = SweepColors.Delete,
                contentColor = SweepColors.Background,
              ),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.height(46.dp),
            ) {
              Text(
                text = "Delete All",
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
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
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(SweepColors.KeepWash)
          .border(1.dp, SweepColors.KeepBorder, RoundedCornerShape(14.dp))
          .clickable {
            onRestorePhoto(photo)
            previewPhoto = null
          },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Outlined.Replay,
          contentDescription = null,
          tint = SweepColors.Keep,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = "Restore to Deck", color = SweepColors.Keep, fontSize = 13.sp, fontWeight = FontWeight.Bold)
      }
    }
  }

  if (showConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showConfirmDialog = false },
      containerColor = SweepColors.SurfaceElevated,
      titleContentColor = SweepColors.Ink,
      textContentColor = SweepColors.InkMuted,
      title = {
        Text(text = "Delete permanently?", fontWeight = FontWeight.Bold)
      },
      text = {
        Text(
          text = "This removes ${binPhotos.size} ${if (binPhotos.size == 1) "photo" else "photos"} (${FormatUtils.formatSizeMb(binTotalBytes)}) directly from your device storage and bypasses the system recycle bin. This cannot be undone.",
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
          shape = RoundedCornerShape(12.dp),
        ) {
          Text(text = "Delete All", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showConfirmDialog = false }) {
          Text(text = "Cancel", color = SweepColors.Ink)
        }
      },
    )
  }
}
