package com.jeysi.sweep.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.jeysi.sweep.data.model.FormatUtils
import com.jeysi.sweep.data.model.PhotoItem
import com.jeysi.sweep.ui.theme.SweepColors
import kotlin.math.abs
import kotlin.math.min
import kotlinx.coroutines.launch

@Composable
fun SwipeCardDeck(
  photos: List<PhotoItem>,
  onSwipeLeftDelete: (PhotoItem) -> Unit,
  onSwipeRightKeep: (PhotoItem) -> Unit,
  onTopCardNeedsDimensions: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val haptics = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val swipeThresholdPx = with(density) { 108.dp.toPx() }
  val exitDistancePx = with(density) { 520.dp.toPx() }

  val topPhoto = photos.firstOrNull()
  val latestOnDelete by rememberUpdatedState(onSwipeLeftDelete)
  val latestOnKeep by rememberUpdatedState(onSwipeRightKeep)

  LaunchedEffect(topPhoto?.id) {
    if (topPhoto != null && (topPhoto.width <= 0 || topPhoto.height <= 0)) {
      onTopCardNeedsDimensions()
    }
  }

  val offsetX = remember(topPhoto?.id) { Animatable(0f) }
  val offsetY = remember(topPhoto?.id) { Animatable(0f) }
  var crossedThreshold by remember(topPhoto?.id) { mutableStateOf(false) }
  var isCommitting by remember(topPhoto?.id) { mutableStateOf(false) }

  val dragProgress = (abs(offsetX.value) / swipeThresholdPx).coerceIn(0f, 1f)

  Box(modifier = modifier.fillMaxSize()) {
    val visibleCount = min(3, photos.size)
    for (i in visibleCount - 1 downTo 0) {
      val item = photos[i]
      key(item.id) {
        val isTop = i == 0
        val scale = when (i) {
          0 -> 1f
          1 -> 0.95f + dragProgress * 0.05f
          else -> 0.90f + dragProgress * 0.05f
        }
        val translationY = with(density) {
          when (i) {
            0 -> offsetY.value
            1 -> (12f - dragProgress * 12f).dp.toPx()
            else -> (24f - dragProgress * 12f).dp.toPx()
          }
        }
        val cardAlpha = when (i) {
          0 -> 1f - (abs(offsetX.value) / (exitDistancePx * 1.15f)).coerceIn(0f, 0.75f)
          1 -> 0.62f + dragProgress * 0.38f
          else -> 0.30f + dragProgress * 0.32f
        }
        val rotationDeg = if (isTop) (offsetX.value / swipeThresholdPx) * 10.5f else 0f

        val cardModifier = Modifier
          .fillMaxSize()
          .graphicsLayer {
            this.translationX = if (isTop) offsetX.value else 0f
            this.translationY = translationY
            this.scaleX = scale
            this.scaleY = scale
            this.rotationZ = rotationDeg
            this.alpha = cardAlpha
          }
          .then(
            if (isTop) {
              Modifier.pointerInput(item.id) {
                detectDragGestures(
                  onDragStart = {
                    crossedThreshold = false
                  },
                  onDrag = { change, dragAmount ->
                    if (isCommitting) return@detectDragGestures
                    change.consume()
                    val newX = offsetX.value + dragAmount.x
                    val newY = offsetY.value + dragAmount.y * 0.2f
                    scope.launch {
                      offsetX.snapTo(newX)
                      offsetY.snapTo(newY)
                    }
                    val nowCrossed = abs(newX) >= swipeThresholdPx
                    if (nowCrossed && !crossedThreshold) {
                      crossedThreshold = true
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    } else if (!nowCrossed && crossedThreshold) {
                      crossedThreshold = false
                    }
                  },
                  onDragCancel = {
                    if (isCommitting) return@detectDragGestures
                    scope.launch {
                      offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.72f))
                    }
                    scope.launch {
                      offsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.72f))
                    }
                  },
                  onDragEnd = {
                    if (isCommitting) return@detectDragGestures
                    val x = offsetX.value
                    when {
                      x <= -swipeThresholdPx -> {
                        isCommitting = true
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        scope.launch {
                          offsetX.animateTo(-exitDistancePx, tween(durationMillis = 220))
                          latestOnDelete(item)
                        }
                      }

                      x >= swipeThresholdPx -> {
                        isCommitting = true
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        scope.launch {
                          offsetX.animateTo(exitDistancePx, tween(durationMillis = 220))
                          latestOnKeep(item)
                        }
                      }

                      else -> {
                        scope.launch {
                          offsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.72f))
                        }
                        scope.launch {
                          offsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.72f))
                        }
                      }
                    }
                  },
                )
              }
            } else {
              Modifier
            },
          )

        PhotoDeckCard(
          photo = item,
          swipeOffsetX = if (isTop) offsetX.value else 0f,
          swipeThresholdPx = swipeThresholdPx,
          modifier = cardModifier,
        )
      }
    }
  }
}

@Composable
private fun PhotoDeckCard(
  photo: PhotoItem,
  swipeOffsetX: Float,
  swipeThresholdPx: Float,
  modifier: Modifier = Modifier,
) {
  val cardShape = RoundedCornerShape(24.dp)
  val deleteAlpha = if (swipeOffsetX < -10f) {
    (abs(swipeOffsetX) / swipeThresholdPx).coerceIn(0f, 1f)
  } else {
    0f
  }
  val keepAlpha = if (swipeOffsetX > 10f) {
    (swipeOffsetX / swipeThresholdPx).coerceIn(0f, 1f)
  } else {
    0f
  }

  Box(
    modifier = modifier
      .clip(cardShape)
      .background(SweepColors.Surface)
      .border(1.dp, SweepColors.BorderStrong, cardShape),
  ) {
    AsyncImage(
      model = photo.contentUriString,
      contentDescription = photo.displayName,
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )

    if (deleteAlpha > 0f) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.horizontalGradient(
              colors = listOf(
                SweepColors.Delete.copy(alpha = 0.34f * deleteAlpha),
                Color.Transparent,
              ),
            ),
          ),
      )
    }

    if (keepAlpha > 0f) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.horizontalGradient(
              colors = listOf(
                Color.Transparent,
                SweepColors.Keep.copy(alpha = 0.34f * keepAlpha),
              ),
            ),
          ),
      )
    }

    // Top metadata pills: Resolution (top-left) and Size in MB (top-right)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp)
        .align(Alignment.TopCenter),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      MetadataPill(text = FormatUtils.formatResolution(photo.width, photo.height))
      MetadataPill(text = FormatUtils.formatSizeMb(photo.sizeBytes))
    }

    // Swipe stamps
    if (deleteAlpha > 0.05f) {
      SwipeStampBadge(
        label = "DELETE",
        color = SweepColors.Delete,
        modifier = Modifier
          .align(Alignment.TopStart)
          .padding(start = 18.dp, top = 62.dp)
          .alpha(deleteAlpha),
      )
    }

    if (keepAlpha > 0.05f) {
      SwipeStampBadge(
        label = "KEEP",
        color = SweepColors.Keep,
        modifier = Modifier
          .align(Alignment.TopEnd)
          .padding(end = 18.dp, top = 62.dp)
          .alpha(keepAlpha),
      )
    }

    // Bottom info scrim
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .align(Alignment.BottomCenter)
        .background(
          Brush.verticalGradient(
            colors = listOf(
              Color.Transparent,
              SweepColors.Background.copy(alpha = 0.72f),
              SweepColors.Background.copy(alpha = 0.94f),
            ),
          ),
        )
        .padding(start = 18.dp, end = 18.dp, top = 44.dp, bottom = 16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
          Text(
            text = photo.displayName,
            color = SweepColors.Ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = FormatUtils.formatShortDate(photo.dateModifiedSec),
            color = SweepColors.InkMuted,
            fontSize = 12.sp,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        MetadataPill(text = photo.bucketName)
      }
    }
  }
}

@Composable
private fun MetadataPill(text: String) {
  Text(
    text = text,
    color = SweepColors.Ink,
    fontSize = 11.sp,
    fontWeight = FontWeight.SemiBold,
    style = TextStyle(fontFeatureSettings = "tnum"),
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
    modifier = Modifier
      .clip(RoundedCornerShape(999.dp))
      .background(SweepColors.PillDark)
      .border(1.dp, SweepColors.BorderStrong, RoundedCornerShape(999.dp))
      .padding(horizontal = 10.dp, vertical = 5.dp),
  )
}

@Composable
private fun SwipeStampBadge(
  label: String,
  color: Color,
  modifier: Modifier = Modifier,
) {
  Text(
    text = label,
    color = color,
    fontSize = 13.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = 1.2.sp,
    modifier = modifier
      .clip(RoundedCornerShape(999.dp))
      .background(SweepColors.PillDark)
      .border(1.5.dp, color.copy(alpha = 0.85f), RoundedCornerShape(999.dp))
      .padding(horizontal = 14.dp, vertical = 6.dp),
  )
}
