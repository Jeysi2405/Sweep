package com.jeysi.sweep.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.jeysi.sweep.data.model.FormatUtils
import com.jeysi.sweep.data.model.PhotoItem
import com.jeysi.sweep.ui.theme.SweepColors
import com.jeysi.sweep.ui.theme.SweepRadius
import com.jeysi.sweep.ui.theme.SweepSpacing
import com.jeysi.sweep.ui.theme.SweepText
import kotlin.math.abs
import kotlin.math.min
import kotlinx.coroutines.launch

enum class SwipeDirection {
  LEFT_DELETE,
  RIGHT_KEEP,
}

@Composable
fun SwipeCardDeck(
  photos: List<PhotoItem>,
  onSwipeLeftDelete: (PhotoItem) -> Unit,
  onSwipeRightKeep: (PhotoItem) -> Unit,
  onTopCardNeedsDimensions: () -> Unit,
  onCardTap: (PhotoItem) -> Unit = {},
  onSwipeProgressChanged: (Float) -> Unit = {},
  programmaticAction: Pair<Int, SwipeDirection>? = null,
  modifier: Modifier = Modifier,
) {
  val density = LocalDensity.current
  val haptics = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val swipeThresholdPx = with(density) { 104.dp.toPx() }
  val flickMinDistancePx = with(density) { 36.dp.toPx() }
  val exitDistancePx = with(density) { 520.dp.toPx() }

  val topPhoto = photos.firstOrNull()
  val latestOnDelete by rememberUpdatedState(onSwipeLeftDelete)
  val latestOnKeep by rememberUpdatedState(onSwipeRightKeep)
  val latestOnTap by rememberUpdatedState(onCardTap)
  val latestOnProgress by rememberUpdatedState(onSwipeProgressChanged)

  LaunchedEffect(topPhoto?.id) {
    latestOnProgress(0f)
    if (topPhoto != null && (topPhoto.width <= 0 || topPhoto.height <= 0)) {
      onTopCardNeedsDimensions()
    }
  }

  val offsetX = remember(topPhoto?.id) { Animatable(0f) }
  var crossedThreshold by remember(topPhoto?.id) { mutableStateOf(false) }
  var isCommitting by remember(topPhoto?.id) { mutableStateOf(false) }

  val signedProgress = (offsetX.value / swipeThresholdPx).coerceIn(-1f, 1f)
  LaunchedEffect(signedProgress) {
    latestOnProgress(signedProgress)
  }

  LaunchedEffect(programmaticAction?.first) {
    val action = programmaticAction ?: return@LaunchedEffect
    val currentTop = topPhoto ?: return@LaunchedEffect
    if (isCommitting) return@LaunchedEffect
    isCommitting = true
    when (action.second) {
      SwipeDirection.LEFT_DELETE -> {
        offsetX.animateTo(-exitDistancePx, tween(durationMillis = 220))
        latestOnProgress(0f)
        latestOnDelete(currentTop)
      }

      SwipeDirection.RIGHT_KEEP -> {
        offsetX.animateTo(exitDistancePx, tween(durationMillis = 220))
        latestOnProgress(0f)
        latestOnKeep(currentTop)
      }
    }
  }

  val dragProgress = abs(signedProgress)

  Box(modifier = modifier.fillMaxSize()) {
    val visibleCount = min(3, photos.size)
    for (i in visibleCount - 1 downTo 0) {
      val item = photos[i]
      key(item.id) {
        val isTop = i == 0
        val scale = when (i) {
          0 -> 1f
          1 -> 0.96f + dragProgress * 0.04f
          else -> 0.92f + dragProgress * 0.04f
        }
        val translationY = with(density) {
          when (i) {
            0 -> 0f // Steady straight standing swipe with zero vertical wobble
            1 -> (10f - dragProgress * 10f).dp.toPx()
            else -> (20f - dragProgress * 10f).dp.toPx()
          }
        }
        val cardAlpha = when (i) {
          0 -> 1f - (abs(offsetX.value) / (exitDistancePx * 1.1f)).coerceIn(0f, 0.8f)
          1 -> 0.60f + dragProgress * 0.40f
          else -> 0.28f + dragProgress * 0.32f
        }

        val cardModifier = Modifier
          .fillMaxSize()
          .graphicsLayer {
            this.translationX = if (isTop) offsetX.value else 0f
            this.translationY = translationY
            this.scaleX = scale
            this.scaleY = scale
            this.rotationZ = 0f // Straight standing, zero tilt
            this.alpha = cardAlpha
          }
          .then(
            if (isTop) {
              Modifier
                .pointerInput(item.id) {
                  detectTapGestures(
                    onTap = {
                      if (!isCommitting && abs(offsetX.value) < 6f) {
                        latestOnTap(item)
                      }
                    },
                  )
                }
                .pointerInput(item.id) {
                  val velocityTracker = VelocityTracker()
                  detectHorizontalDragGestures(
                    onDragStart = {
                      crossedThreshold = false
                      velocityTracker.resetTracking()
                    },
                    onHorizontalDrag = { change, dragAmount ->
                      if (isCommitting) return@detectHorizontalDragGestures
                      change.consume()
                      velocityTracker.addPosition(change.uptimeMillis, change.position)
                      val newX = offsetX.value + dragAmount
                      scope.launch {
                        offsetX.snapTo(newX)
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
                      if (isCommitting) return@detectHorizontalDragGestures
                      scope.launch {
                        offsetX.animateTo(
                          0f,
                          spring(
                            stiffness = Spring.StiffnessMedium,
                            dampingRatio = Spring.DampingRatioNoBouncy,
                          ),
                        )
                      }
                    },
                    onDragEnd = {
                      if (isCommitting) return@detectHorizontalDragGestures
                      val x = offsetX.value
                      val vx = velocityTracker.calculateVelocity().x
                      val isLeftCommit = x <= -swipeThresholdPx || (x <= -flickMinDistancePx && vx <= -650f)
                      val isRightCommit = x >= swipeThresholdPx || (x >= flickMinDistancePx && vx >= 650f)
                      when {
                        isLeftCommit -> {
                          isCommitting = true
                          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                          scope.launch {
                            offsetX.animateTo(-exitDistancePx, tween(durationMillis = 200))
                            latestOnProgress(0f)
                            latestOnDelete(item)
                          }
                        }

                        isRightCommit -> {
                          isCommitting = true
                          haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                          scope.launch {
                            offsetX.animateTo(exitDistancePx, tween(durationMillis = 200))
                            latestOnProgress(0f)
                            latestOnKeep(item)
                          }
                        }

                        else -> {
                          scope.launch {
                            offsetX.animateTo(
                              0f,
                              spring(
                                stiffness = Spring.StiffnessMedium,
                                dampingRatio = Spring.DampingRatioNoBouncy,
                              ),
                            )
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
  val cardShape = RoundedCornerShape(SweepRadius.xl)
  val deleteAlpha = if (swipeOffsetX < -6f) {
    (abs(swipeOffsetX) / swipeThresholdPx).coerceIn(0f, 1f)
  } else {
    0f
  }
  val keepAlpha = if (swipeOffsetX > 6f) {
    (swipeOffsetX / swipeThresholdPx).coerceIn(0f, 1f)
  } else {
    0f
  }

  val dynamicBorderColor = when {
    deleteAlpha > 0.05f -> SweepColors.Delete.copy(alpha = 0.25f + 0.65f * deleteAlpha)
    keepAlpha > 0.05f -> SweepColors.Keep.copy(alpha = 0.25f + 0.65f * keepAlpha)
    else -> SweepColors.BorderStrong
  }

  Box(
    modifier = modifier
      .clip(cardShape)
      .background(SweepColors.PhotoFrameBg)
      .border(1.dp, dynamicBorderColor, cardShape),
  ) {
    // Fit the full photo inside the screen/card without cropping
    AsyncImage(
      model = photo.contentUriString,
      contentDescription = photo.displayName,
      contentScale = ContentScale.Fit,
      modifier = Modifier.fillMaxSize(),
    )

    // Subtle top gradient for metadata pills
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(68.dp)
        .align(Alignment.TopCenter)
        .background(
          Brush.verticalGradient(
            colors = listOf(
              SweepColors.Background.copy(alpha = 0.56f),
              Color.Transparent,
            ),
          ),
        ),
    )

    // Red fading overlay on left swipe (deleting)
    if (deleteAlpha > 0f) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.horizontalGradient(
              colors = listOf(
                SweepColors.Delete.copy(alpha = 0.44f * deleteAlpha),
                SweepColors.Delete.copy(alpha = 0.10f * deleteAlpha),
                Color.Transparent,
              ),
            ),
          ),
      )
    }

    // Green fading overlay on right swipe (keeping)
    if (keepAlpha > 0f) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.horizontalGradient(
              colors = listOf(
                Color.Transparent,
                SweepColors.Keep.copy(alpha = 0.10f * keepAlpha),
                SweepColors.Keep.copy(alpha = 0.44f * keepAlpha),
              ),
            ),
          ),
      )
    }

    // Resolution (top-left) and Size in MB (top-right)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(SweepSpacing.lg)
        .align(Alignment.TopCenter),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      MetadataPill(text = FormatUtils.formatResolution(photo.width, photo.height))
      MetadataPill(text = FormatUtils.formatSizeMb(photo.sizeBytes))
    }

    // Fading Trash Can icon when deleting
    if (deleteAlpha > 0.02f) {
      FadingSwipeIcon(
        iconRes = PhosphorIcons.TrashFill,
        tint = SweepColors.Delete,
        progress = deleteAlpha,
        modifier = Modifier.align(Alignment.Center),
      )
    }

    // Fading Lock icon when keeping
    if (keepAlpha > 0.02f) {
      FadingSwipeIcon(
        iconRes = PhosphorIcons.LockFill,
        tint = SweepColors.Keep,
        progress = keepAlpha,
        modifier = Modifier.align(Alignment.Center),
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
        .padding(
          start = SweepSpacing.lg,
          end = SweepSpacing.lg,
          top = 36.dp,
          bottom = SweepSpacing.lg,
        ),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom,
      ) {
        Column(modifier = Modifier.weight(1f).padding(end = SweepSpacing.md)) {
          Text(
            text = photo.displayName,
            color = SweepColors.Ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(SweepSpacing.xs))
          Text(
            text = FormatUtils.formatShortDate(photo.dateModifiedSec),
            style = SweepText.tabular(size = 12.sp, weight = FontWeight.Normal, color = SweepColors.InkMuted),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        MetadataPill(
          text = photo.bucketName,
          modifier = Modifier.widthIn(max = 128.dp),
        )
      }
    }
  }
}

@Composable
private fun FadingSwipeIcon(
  @DrawableRes iconRes: Int,
  tint: Color,
  progress: Float,
  modifier: Modifier = Modifier,
) {
  val iconScale = 0.78f + progress * 0.22f
  Box(
    modifier = modifier
      .size(84.dp)
      .graphicsLayer {
        scaleX = iconScale
        scaleY = iconScale
      }
      .alpha(progress)
      .clip(CircleShape)
      .background(SweepColors.PillDark)
      .border(1.5.dp, tint.copy(alpha = 0.75f), CircleShape),
    contentAlignment = Alignment.Center,
  ) {
    PhIcon(
      resId = iconRes,
      contentDescription = null,
      tint = tint,
      size = 38.dp,
    )
  }
}

@Composable
private fun MetadataPill(
  text: String,
  modifier: Modifier = Modifier,
) {
  Text(
    text = text,
    style = SweepText.tabular(size = 12.sp, weight = FontWeight.SemiBold, color = SweepColors.Ink),
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
    modifier = modifier
      .clip(RoundedCornerShape(SweepRadius.pill))
      .background(SweepColors.PillDark)
      .border(1.dp, SweepColors.BorderStrong, RoundedCornerShape(SweepRadius.pill))
      .padding(horizontal = SweepSpacing.md, vertical = SweepSpacing.xs),
  )
}
