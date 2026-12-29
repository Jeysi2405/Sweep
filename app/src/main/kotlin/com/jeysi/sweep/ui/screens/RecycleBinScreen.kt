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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import com.jeysi.sweep.ui.theme.SweepColors

@Composable
fun RecycleBinScreen(
  binPhotos: List<PhotoItem>,
  binTotalBytes: Long,
  isDeleting: Boolean,
  deleteProgressCompleted: Int,
  deleteProgressTotal: Int,
  onRestorePhoto: (PhotoItem) -> Unit,
  onConfirmEmptyBin: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showConfirmDialog by remember { mutableStateOf(false) }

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
          Icon(
            imageVector = Icons.Outlined.DeleteOutline,
            contentDescription = null,
            tint = SweepColors.InkMuted,
            modifier = Modifier.size(38.dp),
          )
          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = "Recycle Bin is empty",
            color = SweepColors.Ink,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Swipe left on photos to queue them for permanent deletion.",
            color = SweepColors.InkMuted,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
          )
        }
      }
    } else {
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
                .background(SweepColors.SurfaceElevated),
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
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(SweepColors.KeepWash)
                  .border(1.dp, SweepColors.KeepBorder, RoundedCornerShape(10.dp))
                  .clickable(enabled = !isDeleting) { onRestorePhoto(photo) }
                  .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
              ) {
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

      // Sticky delete footer
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .background(SweepColors.Surface)
          .border(1.dp, SweepColors.Border)
          .padding(horizontal = 16.dp, vertical = 12.dp),
      ) {
        if (isDeleting) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(text = "Deleting from storage", color = SweepColors.Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
                text = "Reclaim ${FormatUtils.formatSizeMb(binTotalBytes)}",
                color = SweepColors.Ink,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(fontFeatureSettings = "tnum"),
              )
              Text(
                text = "${binPhotos.size} ${if (binPhotos.size == 1) "photo" else "photos"} staged",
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
