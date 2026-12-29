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
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.Icon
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.jeysi.sweep.data.model.FormatUtils
import com.jeysi.sweep.data.model.KeptAlbum
import com.jeysi.sweep.data.model.PhotoItem
import com.jeysi.sweep.ui.components.PhotoPreviewDialog
import com.jeysi.sweep.ui.theme.SweepColors

@Composable
fun KeptAlbumsScreen(
  albums: List<KeptAlbum>,
  openedAlbum: KeptAlbum?,
  onOpenAlbum: (Long?) -> Unit,
  onRemoveFromKept: (PhotoItem) -> Unit,
  onMoveKeptToBin: (PhotoItem) -> Unit,
  onGoToSwipe: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var previewPhoto by remember { mutableStateOf<PhotoItem?>(null) }

  if (openedAlbum != null) {
    LazyVerticalGrid(
      columns = GridCells.Fixed(3),
      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
      modifier = modifier.fillMaxSize(),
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
  } else if (albums.isEmpty()) {
    Box(
      modifier = modifier
        .fillMaxSize()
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
            imageVector = Icons.Outlined.PhotoLibrary,
            contentDescription = null,
            tint = SweepColors.InkMuted,
            modifier = Modifier.size(26.dp),
          )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = "No kept albums yet",
          color = SweepColors.Ink,
          fontSize = 17.sp,
          fontWeight = FontWeight.Bold,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Swipe right on photos to organize them here by folder.",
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
            text = "Start Swiping",
            color = SweepColors.Ink,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }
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
        val isAllKept = album.bucketId == null
        val borderColor = if (isAllKept) SweepColors.KeepBorder.copy(alpha = 0.55f) else SweepColors.Border
        Column(
          modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(SweepColors.Surface)
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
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
              text = "${album.photos.size} ${if (album.photos.size == 1) "photo" else "photos"}  ·  ${FormatUtils.formatSizeMb(album.totalBytes)}",
              color = SweepColors.InkMuted,
              fontSize = 11.sp,
              style = TextStyle(fontFeatureSettings = "tnum"),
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
