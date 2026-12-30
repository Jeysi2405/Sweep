package com.jeysi.sweep.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.size.Precision
import com.jeysi.sweep.data.model.FormatUtils
import com.jeysi.sweep.data.model.PhotoItem
import com.jeysi.sweep.ui.theme.SweepColors
import com.jeysi.sweep.ui.theme.SweepRadius
import com.jeysi.sweep.ui.theme.SweepSpacing
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

enum class SwipeDirection {
  LEFT_DELETE,
  RIGHT_KEEP,
}

@Composable
fun SwipeCardDeck(
  photos: List<PhotoItem>,
  swipeProgressState: MutableFloatState,
  onSwipeLeftDelete: (PhotoItem) -> Unit,
  onSwipeRightKeep: (PhotoItem) -> Unit,
  onTopCardNeedsDimensions: () -> Unit,
  onCardTap: (PhotoItem) -> Unit = {},
  programmaticAction: Pair<Int, SwipeDirection>? = null,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val density = LocalDensity.current
  val haptics = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()

  val swipeThresholdPx = with(density) { 96.dp.toPx() }
  val flickMinDistancePx = with(density) { 28.dp.toPx() }
  val flickVelocityPx = 480f

  val topPhoto = photos.firstOrNull()
  val latestOnDelete by rememberUpdatedState(onSwipeLeftDelete)
  val latestOnKeep by rememberUpdatedState(onSwipeRightKeep)
  val latestOnTap by rememberUpdatedState(onCardTap)

  // Pre-warm next 4 photos into Coil memory cache & luminance cache so handoffs have zero stutter
  val preloadSlice = photos.take(4)
  LaunchedEffect(preloadSlice.map { it.id }) {
    preloadSlice.forEach { photo ->
      val req = ImageRequest.Builder(context)
        .data(photo.contentUriString)
        .size(1440)
        .precision(Precision.INEXACT)
        .memoryCacheKey("deck_${photo.id}")
        .build()
      context.imageLoader.enqueue(req)
      launch {
        PhotoLuminanceCache.analyze(context, photo.id, photo.contentUriString)
      }
    }
  }

  LaunchedEffect(topPhoto?.id) {
    swipeProgressState.floatValue = 0f
    if (topPhoto != null && (topPhoto.width <= 0 || topPhoto.height <= 0)) {
      onTopCardNeedsDimensions()
    }
  }

  // Drag offset kept in a MutableFloatState read ONLY in graphicsLayer/draw phases (0 recompositions!)
  val dragX = remember(topPhoto?.id) { mutableFloatStateOf(0f) }
  var animJob by remember(topPhoto?.id) { mutableStateOf<Job?>(null) }
  var isCommitting by remember(topPhoto?.id) { mutableStateOf(false) }

  fun updateDragX(newX: Float) {
    dragX.floatValue = newX
    swipeProgressState.floatValue = (newX / swipeThresholdPx).coerceIn(-1f, 1f)
  }

  BoxWithConstraints(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.Center,
  ) {
    val maxWidthDp = maxWidth
    val maxHeightDp = maxHeight
    val exitDistancePx = with(density) { (maxWidthDp.toPx() * 1.18f).coerceAtLeast(420.dp.toPx()) }

    fun commitSwipe(photo: PhotoItem, direction: SwipeDirection, initialVelocity: Float) {
      if (isCommitting) return
      isCommitting = true
      animJob?.cancel()
      haptics.performHapticFeedback(HapticFeedbackType.LongPress)
      val target = if (direction == SwipeDirection.LEFT_DELETE) -exitDistancePx else exitDistancePx
      val startX = dragX.floatValue
      animJob = scope.launch {
        if (abs(initialVelocity) > 120f) {
          animate(
            initialValue = startX,
            targetValue = target,
            initialVelocity = initialVelocity.coerceIn(-6500f, 6500f),
            animationSpec = spring(
              dampingRatio = Spring.DampingRatioNoBouncy,
              stiffness = 580f,
              visibilityThreshold = 4f,
            ),
          ) { value, _ ->
            updateDragX(value)
          }
        } else {
          animate(
            initialValue = startX,
            targetValue = target,
            animationSpec = tween(durationMillis = 175, easing = FastOutSlowInEasing),
          ) { value, _ ->
            updateDragX(value)
          }
        }
        swipeProgressState.floatValue = 0f
        when (direction) {
          SwipeDirection.LEFT_DELETE -> latestOnDelete(photo)
          SwipeDirection.RIGHT_KEEP -> latestOnKeep(photo)
        }
      }
    }

    fun snapBack(initialVelocity: Float) {
      if (isCommitting) return
      animJob?.cancel()
      val startX = dragX.floatValue
      animJob = scope.launch {
        animate(
          initialValue = startX,
          targetValue = 0f,
          initialVelocity = initialVelocity.coerceIn(-2800f, 2800f),
          animationSpec = spring(
            dampingRatio = 0.86f,
            stiffness = 480f,
            visibilityThreshold = 0.5f,
          ),
        ) { value, _ ->
          updateDragX(value)
        }
      }
    }

    LaunchedEffect(programmaticAction?.first) {
      val action = programmaticAction ?: return@LaunchedEffect
      val currentTop = topPhoto ?: return@LaunchedEffect
      commitSwipe(currentTop, action.second, initialVelocity = 0f)
    }

    // Gesture input lives on this STATIONARY container (never translated!) so coordinates
    // never oscillate and VelocityTracker measures true 1:1 finger speed.
    Box(
      modifier = Modifier
        .fillMaxSize()
        .pointerInput(topPhoto?.id, exitDistancePx) {
          val currentTop = topPhoto ?: return@pointerInput
          awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (isCommitting) return@awaitEachGesture

            // Seamlessly catch card if user touches it mid-snap-back
            animJob?.cancel()
            animJob = null

            val pointerId = down.id
            val velocityTracker = VelocityTracker()
            velocityTracker.addPosition(down.uptimeMillis, down.position)

            var crossedSlop = false
            var isHorizontalDragging = false
            var crossedThreshold = abs(dragX.floatValue) >= swipeThresholdPx

            while (true) {
              val event = awaitPointerEvent()
              val change = event.changes.firstOrNull { it.id == pointerId } ?: break

              if (!change.pressed) {
                if (!crossedSlop && abs(dragX.floatValue) < 12f) {
                  latestOnTap(currentTop)
                }
                break
              }

              velocityTracker.addPosition(change.uptimeMillis, change.position)
              val deltaX = change.position.x - change.previousPosition.x

              if (!crossedSlop) {
                val totalDx = change.position.x - down.position.x
                val totalDy = change.position.y - down.position.y
                if (hypot(totalDx, totalDy) >= viewConfiguration.touchSlop) {
                  crossedSlop = true
                  if (abs(totalDx) >= abs(totalDy) * 0.65f) {
                    isHorizontalDragging = true
                    change.consume()
                    updateDragX(dragX.floatValue + totalDx)
                  }
                }
              } else if (isHorizontalDragging) {
                change.consume()
                val newX = dragX.floatValue + deltaX
                updateDragX(newX)
                val nowCrossed = abs(newX) >= swipeThresholdPx
                if (nowCrossed && !crossedThreshold) {
                  crossedThreshold = true
                  haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                } else if (!nowCrossed && crossedThreshold) {
                  crossedThreshold = false
                }
              }
            }

            if (isHorizontalDragging || abs(dragX.floatValue) > 0.5f) {
              val x = dragX.floatValue
              val vx = velocityTracker.calculateVelocity().x
              val isLeftCommit = x <= -swipeThresholdPx ||
                (x <= -flickMinDistancePx && vx <= -flickVelocityPx)
              val isRightCommit = x >= swipeThresholdPx ||
                (x >= flickMinDistancePx && vx >= flickVelocityPx)
              when {
                isLeftCommit -> commitSwipe(currentTop, SwipeDirection.LEFT_DELETE, vx)
                isRightCommit -> commitSwipe(currentTop, SwipeDirection.RIGHT_KEEP, vx)
                else -> snapBack(vx)
              }
            }
          }
        },
      contentAlignment = Alignment.Center,
    ) {
      // Render only top 2 cards to halve GPU overdraw; next card fades in cleanly on drag
      // so mismatched aspect ratios never peek out awkwardly behind the resting card.
      val visibleCount = min(2, photos.size)
      for (i in visibleCount - 1 downTo 0) {
        val item = photos[i]
        key(item.id) {
          val isTop = i == 0
          PhotoDeckCard(
            photo = item,
            maxWidth = maxWidthDp,
            maxHeight = maxHeightDp,
            swipeThresholdPx = swipeThresholdPx,
            dragXProvider = if (isTop) ({ dragX.floatValue }) else ({ 0f }),
            modifier = Modifier.graphicsLayer {
              val curX = dragX.floatValue
              val progress = (abs(curX) / swipeThresholdPx).coerceIn(0f, 1f)
              if (isTop) {
                translationX = curX
                translationY = 0f
                scaleX = 1f
                scaleY = 1f
                rotationZ = 0f
                alpha = 1f - (abs(curX) / (exitDistancePx * 1.15f)).coerceIn(0f, 0.85f)
              } else {
                val reveal = ((progress - 0.03f) / 0.88f).coerceIn(0f, 1f)
                translationX = 0f
                translationY = 0f
                val s = 0.94f + 0.06f * reveal
                scaleX = s
                scaleY = s
                rotationZ = 0f
                alpha = reveal
              }
            },
          )
        }
      }
    }
  }
}

@Composable
private fun PhotoDeckCard(
  photo: PhotoItem,
  maxWidth: Dp,
  maxHeight: Dp,
  swipeThresholdPx: Float,
  dragXProvider: () -> Float,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val contrast = rememberPhotoContrast(photo)

  val initialAspect = if (photo.width > 0 && photo.height > 0) {
    photo.width.toFloat() / photo.height.toFloat()
  } else {
    0f
  }
  var resolvedAspect by remember(photo.id, photo.width, photo.height) {
    mutableFloatStateOf(initialAspect)
  }

  val effectiveAspect = if (resolvedAspect > 0f) resolvedAspect else 0.75f
  val containerAspect = if (maxHeight > 0.dp) maxWidth / maxHeight else 0.75f
  val (cardWidth, cardHeight) = if (effectiveAspect >= containerAspect) {
    maxWidth to (maxWidth / effectiveAspect)
  } else {
    (maxHeight * effectiveAspect) to maxHeight
  }

  val cornerRadius = if (cardHeight < 140.dp) SweepRadius.lg else SweepRadius.xl
  val cardShape = RoundedCornerShape(cornerRadius)

  val imageRequest = remember(photo.id, photo.contentUriString) {
    ImageRequest.Builder(context)
      .data(photo.contentUriString)
      .size(1440)
      .precision(Precision.INEXACT)
      .memoryCacheKey("deck_${photo.id}")
      .crossfade(false)
      .build()
  }

  Box(
    modifier = modifier
      .size(width = cardWidth, height = cardHeight)
      .clip(cardShape)
      .drawWithContent {
        drawContent()
        val x = dragXProvider()
        val deleteAlpha = if (x < -4f) (abs(x) / swipeThresholdPx).coerceIn(0f, 1f) else 0f
        val keepAlpha = if (x > 4f) (x / swipeThresholdPx).coerceIn(0f, 1f) else 0f

        if (deleteAlpha > 0f) {
          drawRect(
            brush = Brush.horizontalGradient(
              colors = listOf(
                SweepColors.Delete.copy(alpha = 0.44f * deleteAlpha),
                SweepColors.Delete.copy(alpha = 0.10f * deleteAlpha),
                Color.Transparent,
              ),
            ),
          )
        } else if (keepAlpha > 0f) {
          drawRect(
            brush = Brush.horizontalGradient(
              colors = listOf(
                Color.Transparent,
                SweepColors.Keep.copy(alpha = 0.10f * keepAlpha),
                SweepColors.Keep.copy(alpha = 0.44f * keepAlpha),
              ),
            ),
          )
        }

        val borderColor = when {
          deleteAlpha > 0.05f -> SweepColors.Delete.copy(alpha = 0.30f + 0.65f * deleteAlpha)
          keepAlpha > 0.05f -> SweepColors.Keep.copy(alpha = 0.30f + 0.65f * keepAlpha)
          else -> SweepColors.BorderStrong
        }
        val radiusPx = cornerRadius.toPx()
        drawRoundRect(
          color = borderColor,
          cornerRadius = CornerRadius(radiusPx, radiusPx),
          style = Stroke(width = 1.dp.toPx()),
        )
      },
  ) {
    // Card bounds match the photo's exact aspect ratio -> zero black bars, zero cropping
    AsyncImage(
      model = imageRequest,
      contentDescription = photo.displayName,
      contentScale = ContentScale.Crop,
      onSuccess = { state ->
        if (resolvedAspect <= 0f) {
          val intrinsic = state.painter.intrinsicSize
          if (intrinsic.width > 0f && intrinsic.height > 0f) {
            resolvedAspect = intrinsic.width / intrinsic.height
          }
        }
      },
      modifier = Modifier.fillMaxSize(),
    )

    // Top row: File date (top-left), Resolution & Size beside each other (top-right)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(SweepSpacing.md)
        .align(Alignment.TopCenter),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      AdaptivePhotoPill(
        text = FormatUtils.formatShortDate(photo.dateModifiedSec),
        isLightBackground = contrast.topStartLight,
        modifier = Modifier.weight(1f, fill = false),
      )

      Spacer(modifier = Modifier.width(SweepSpacing.sm))

      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        AdaptivePhotoPill(
          text = FormatUtils.formatResolution(photo.width, photo.height),
          isLightBackground = contrast.topEndLight,
          animateValue = true,
        )
        AdaptivePhotoPill(
          text = FormatUtils.formatSizeMb(photo.sizeBytes),
          isLightBackground = contrast.topEndLight,
        )
      }
    }

    // Bottom row: File name (bottom-left) & Folder (bottom-right)
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(SweepSpacing.md)
        .align(Alignment.BottomCenter),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      AdaptivePhotoPill(
        text = photo.displayName,
        isLightBackground = contrast.bottomStartLight,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.weight(1f, fill = false),
      )

      Spacer(modifier = Modifier.width(SweepSpacing.sm))

      AdaptivePhotoPill(
        text = photo.bucketName,
        isLightBackground = contrast.bottomEndLight,
        modifier = Modifier.widthIn(max = 128.dp),
      )
    }
  }
}
