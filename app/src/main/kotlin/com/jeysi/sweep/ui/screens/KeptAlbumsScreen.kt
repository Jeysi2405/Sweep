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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.jeysi.sweep.data.model.FormatUtils
import com.jeysi.sweep.data.model.KeptAlbum
import com.jeysi.sweep.data.model.PhotoItem
import com.jeysi.sweep.ui.theme.SweepColors

@Composable
fun KeptAlbumsScreen(
  albums: List<KeptAlbum>,
  openedAlbum: KeptAlbum?,
  onOpenAlbum: (Long?) -> Unit,
  onCloseAlbum: () -> Unit,
  onRemoveFromKept: (PhotoItem) -> Unit,
  onMoveKeptToBin: (PhotoItem) -> Unit,
  modifier: Modifier = Modifier,
) {
  var previewPhoto by remember { mutableStateOf<PhotoItem?>(null) }

  if (openedAlbum != null) {
    Column(modifier = modifier.fillMaxSize()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onCloseAlbum) {
          Icon(
            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = "Back to albums",
            tint = SweepColors.Ink,
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = openedAlbum.name,
            color = SweepColors.Ink,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${openedAlbum.photos.size} ${if (openedAlbum.photos.size == 1) "photo" else "photos"}  ·  ${FormatUtils.formatSizeMb(openedAlbum.totalBytes)}",
            color = SweepColors.InkMuted,
            fontSize = 12.sp,
            style = TextStyle(fontFeatureSettings = "tnum"),
          )
        }
      }

      LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxSize(),
      ) {
        items(openedAlbum.photos, key = { it.id }) { photo ->
          Box(
            modifier = Modifier
              .aspectRatio(1f)
              .clip(RoundedCornerShape(12.dp))
              .background(SweepColors.SurfaceElevated)
              .border(1.dp, SweepColors.Border, RoundedCornerShape(12.dp))
              .clickable { previewPhoto = photo },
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
              fontSize = 9.sp,
              fontWeight = FontWeight.SemiBold,
              style = TextStyle(fontFeatureSettings = "tnum"),
              modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(4.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(SweepColors.PillDark)
                .padding(horizontal = 5.dp, vertical = 2.dp),
            )
          }
        }
      }
    }
  } else {
    if (albums.isEmpty()) {
      Box(
        modifier = modifier
          .fillMaxSize()
          .padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Icon(
            imageVector = Icons.Outlined.PhotoLibrary,
            contentDescription = null,
            tint = SweepColors.InkMuted,
            modifier = Modifier.size(38.dp),
          )
          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = "No kept albums yet",
            color = SweepColors.Ink,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "Swipe right on photos to save them into albums by folder.",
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
        modifier = modifier.fillMaxSize(),
      ) {
        items(albums, key = { it.bucketId ?: Long.MIN_VALUE }) { album ->
          Column(
            modifier = Modifier
              .clip(RoundedCornerShape(18.dp))
              .background(SweepColors.Surface)
              .border(1.dp, SweepColors.Border, RoundedCornerShape(18.dp))
              .clickable { onOpenAlbum(album.bucketId) },
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.1f)
                .background(SweepColors.SurfaceElevated),
            ) {
              if (album.coverUriString != null) {
                AsyncImage(
                  model = album.coverUriString,
                  contentDescription = album.name,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.fillMaxSize(),
                )
              }
              Text(
                text = "${album.photos.size}",
                color = SweepColors.Keep,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                style = TextStyle(fontFeatureSettings = "tnum"),
                modifier = Modifier
                  .align(Alignment.TopEnd)
                  .padding(8.dp)
                  .clip(RoundedCornerShape(999.dp))
                  .background(SweepColors.PillDark)
                  .border(1.dp, SweepColors.KeepBorder, RoundedCornerShape(999.dp))
                  .padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
            Column(modifier = Modifier.padding(12.dp)) {
              Text(
                text = album.name,
                color = SweepColors.Ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = FormatUtils.formatSizeMb(album.totalBytes),
                color = SweepColors.InkMuted,
                fontSize = 11.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
              )
            }
          }
        }
      }
    }
  }

  previewPhoto?.let { photo ->
    Dialog(
      onDismissRequest = { previewPhoto = null },
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Color(0xF5060608)),
      ) {
        AsyncImage(
          model = photo.contentUriString,
          contentDescription = photo.displayName,
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxSize(),
        )

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.TopCenter)
            .padding(horizontal = 16.dp, vertical = 20.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = FormatUtils.formatResolution(photo.width, photo.height),
            color = SweepColors.Ink,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            style = TextStyle(fontFeatureSettings = "tnum"),
            modifier = Modifier
              .clip(RoundedCornerShape(999.dp))
              .background(SweepColors.PillDark)
              .border(1.dp, SweepColors.BorderStrong, RoundedCornerShape(999.dp))
              .padding(horizontal = 12.dp, vertical = 6.dp),
          )

          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = FormatUtils.formatSizeMb(photo.sizeBytes),
              color = SweepColors.Ink,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              style = TextStyle(fontFeatureSettings = "tnum"),
              modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(SweepColors.PillDark)
                .border(1.dp, SweepColors.BorderStrong, RoundedCornerShape(999.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            )
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(SweepColors.PillDark)
                .border(1.dp, SweepColors.BorderStrong, RoundedCornerShape(999.dp))
                .clickable { previewPhoto = null },
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "Close preview",
                tint = SweepColors.Ink,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.BottomCenter)
            .background(
              Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color(0xE60B0B0D)),
              ),
            )
            .padding(horizontal = 16.dp, vertical = 20.dp),
        ) {
          Text(
            text = photo.displayName,
            color = SweepColors.Ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${photo.bucketName}  ·  ${FormatUtils.formatShortDate(photo.dateModifiedSec)}",
            color = SweepColors.InkMuted,
            fontSize = 12.sp,
          )
          Spacer(modifier = Modifier.height(14.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(SweepColors.SurfaceElevated)
                .border(1.dp, SweepColors.BorderStrong, RoundedCornerShape(14.dp))
                .clickable {
                  onRemoveFromKept(photo)
                  previewPhoto = null
                },
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Outlined.Replay,
                contentDescription = null,
                tint = SweepColors.Ink,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(text = "Unkeep", color = SweepColors.Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }

            Row(
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(SweepColors.DeleteWash)
                .border(1.dp, SweepColors.DeleteBorder, RoundedCornerShape(14.dp))
                .clickable {
                  onMoveKeptToBin(photo)
                  previewPhoto = null
                },
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = null,
                tint = SweepColors.Delete,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(text = "Move to Bin", color = SweepColors.Delete, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }
  }
}
