package com.jeysi.sweep.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jeysi.sweep.ui.theme.SweepColors
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.delay

private class GridDragSession {
  var isDragging: Boolean = false
  var anchorIndex: Int = -1
  var targetSelect: Boolean = true
  var baseSelection: Set<Long> = emptySet()
  var lastPosition: Offset? = null

  fun start(anchor: Int, select: Boolean, base: Set<Long>, pos: Offset) {
    isDragging = true
    anchorIndex = anchor
    targetSelect = select
    baseSelection = base
    lastPosition = pos
  }

  fun end() {
    isDragging = false
    anchorIndex = -1
    baseSelection = emptySet()
    lastPosition = null
  }
}

private data class VisibleGridItemBounds(
  val keyId: Long,
  val left: Float,
  val top: Float,
  val right: Float,
  val bottom: Float,
)

private data class GridViewportMetrics(
  val viewportHeight: Float,
  val beforeContentPadding: Float,
  val viewportStartOffset: Float,
  val visibleItems: List<VisibleGridItemBounds>,
)

fun Modifier.photoGridDragSelect(
  gridState: LazyGridState,
  itemIds: List<Long>,
  selectedIds: Set<Long>,
  startPadding: Dp = 0.dp,
  enabled: Boolean = true,
  onSelectionChange: (Set<Long>) -> Unit,
): Modifier = photoDragSelectCore(
  scrollableState = gridState,
  stateKey = gridState,
  metricsProvider = {
    val info = gridState.layoutInfo
    GridViewportMetrics(
      viewportHeight = info.viewportSize.height.toFloat(),
      beforeContentPadding = info.beforeContentPadding.toFloat(),
      viewportStartOffset = info.viewportStartOffset.toFloat(),
      visibleItems = info.visibleItemsInfo.mapNotNull { item ->
        val id = item.key as? Long ?: return@mapNotNull null
        VisibleGridItemBounds(
          keyId = id,
          left = item.offset.x.toFloat(),
          top = item.offset.y.toFloat(),
          right = (item.offset.x + item.size.width).toFloat(),
          bottom = (item.offset.y + item.size.height).toFloat(),
        )
      },
    )
  },
  itemIds = itemIds,
  selectedIds = selectedIds,
  startPadding = startPadding,
  enabled = enabled,
  onSelectionChange = onSelectionChange,
)

fun Modifier.photoStaggeredGridDragSelect(
  gridState: LazyStaggeredGridState,
  itemIds: List<Long>,
  selectedIds: Set<Long>,
  startPadding: Dp = 0.dp,
  enabled: Boolean = true,
  onSelectionChange: (Set<Long>) -> Unit,
): Modifier = photoDragSelectCore(
  scrollableState = gridState,
  stateKey = gridState,
  metricsProvider = {
    val info = gridState.layoutInfo
    GridViewportMetrics(
      viewportHeight = info.viewportSize.height.toFloat(),
      beforeContentPadding = info.beforeContentPadding.toFloat(),
      viewportStartOffset = info.viewportStartOffset.toFloat(),
      visibleItems = info.visibleItemsInfo.mapNotNull { item ->
        val id = item.key as? Long ?: return@mapNotNull null
        VisibleGridItemBounds(
          keyId = id,
          left = item.offset.x.toFloat(),
          top = item.offset.y.toFloat(),
          right = (item.offset.x + item.size.width).toFloat(),
          bottom = (item.offset.y + item.size.height).toFloat(),
        )
      },
    )
  },
  itemIds = itemIds,
  selectedIds = selectedIds,
  startPadding = startPadding,
  enabled = enabled,
  onSelectionChange = onSelectionChange,
)

/**
 * Shared hold-and-swipe drag-select engine supporting both LazyVerticalGrid and
 * LazyVerticalStaggeredGrid with exact contentPadding alignment and edge auto-scrolling.
 */
private fun Modifier.photoDragSelectCore(
  scrollableState: ScrollableState,
  stateKey: Any,
  metricsProvider: () -> GridViewportMetrics,
  itemIds: List<Long>,
  selectedIds: Set<Long>,
  startPadding: Dp,
  enabled: Boolean,
  onSelectionChange: (Set<Long>) -> Unit,
): Modifier = composed {
  val haptics = LocalHapticFeedback.current
  val density = LocalDensity.current
  val autoScrollSpeed: MutableFloatState = remember { mutableFloatStateOf(0f) }
  val dragSession = remember { GridDragSession() }

  val itemIdToIndex = remember(itemIds) {
    HashMap<Long, Int>(itemIds.size).apply {
      itemIds.forEachIndexed { idx, id -> put(id, idx) }
    }
  }
  val latestItemIds by rememberUpdatedState(itemIds)
  val latestIndexMap by rememberUpdatedState(itemIdToIndex)
  val latestSelected by rememberUpdatedState(selectedIds)
  val latestOnChange by rememberUpdatedState(onSelectionChange)
  val latestMetrics by rememberUpdatedState(metricsProvider)

  val startPaddingPx = with(density) { startPadding.toPx() }
  val gutterSnapPx = with(density) { 20.dp.toPx() }
  val edgeExtraPx = with(density) { 44.dp.toPx() }
  val bottomEdgeZonePx = with(density) { 132.dp.toPx() }
  val edgeRampPx = with(density) { 72.dp.toPx() }
  val maxScrollStepPx = with(density) { 18.dp.toPx() }

  fun findItemIndexAt(position: Offset, allowGutterFallback: Boolean): Int {
    val metrics = latestMetrics()
    val visible = metrics.visibleItems
    val indexMap = latestIndexMap
    if (visible.isEmpty() || indexMap.isEmpty()) return -1

    val contentX = position.x - startPaddingPx
    val contentY = position.y + metrics.viewportStartOffset

    for (info in visible) {
      val idx = indexMap[info.keyId] ?: continue
      if (contentX in info.left..info.right && contentY in info.top..info.bottom) {
        return idx
      }
    }

    if (!allowGutterFallback) return -1

    var bestIdx = -1
    var bestDistSq = Float.MAX_VALUE
    for (info in visible) {
      val idx = indexMap[info.keyId] ?: continue
      val clampedX = contentX.coerceIn(info.left, info.right)
      val clampedY = contentY.coerceIn(info.top, info.bottom)
      val dx = contentX - clampedX
      val dy = contentY - clampedY
      val distSq = dx * dx + dy * dy
      if (distSq < bestDistSq) {
        bestDistSq = distSq
        bestIdx = idx
      }
    }
    return if (bestIdx >= 0 && bestDistSq <= gutterSnapPx * gutterSnapPx) bestIdx else -1
  }

  fun applyRange(currentIndex: Int) {
    val ids = latestItemIds
    if (!dragSession.isDragging || dragSession.anchorIndex < 0 || currentIndex < 0 || ids.isEmpty()) return
    val start = min(dragSession.anchorIndex, currentIndex).coerceIn(0, ids.lastIndex)
    val end = max(dragSession.anchorIndex, currentIndex).coerceIn(0, ids.lastIndex)
    val next = dragSession.baseSelection.toMutableSet()
    for (i in start..end) {
      val id = ids[i]
      if (dragSession.targetSelect) next.add(id) else next.remove(id)
    }
    if (next != latestSelected) {
      latestOnChange(next)
    }
  }

  LaunchedEffect(autoScrollSpeed.floatValue) {
    while (autoScrollSpeed.floatValue != 0f) {
      scrollableState.scrollBy(autoScrollSpeed.floatValue)
      val pos = dragSession.lastPosition
      if (dragSession.isDragging && pos != null) {
        val idx = findItemIndexAt(pos, allowGutterFallback = true)
        if (idx >= 0) applyRange(idx)
      }
      delay(16L)
    }
  }

  if (!enabled) {
    this
  } else {
    this.pointerInput(stateKey, enabled) {
      awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        val pointerId = down.id
        var lastPosition = down.position
        var cancelledBeforeLongPress = false

        val finishedBeforeTimeout = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
          while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
            if (!change.pressed) {
              cancelledBeforeLongPress = true
              break
            }
            lastPosition = change.position
            if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
              cancelledBeforeLongPress = true
              break
            }
          }
          true
        }

        if (finishedBeforeTimeout != null || cancelledBeforeLongPress) {
          return@awaitEachGesture
        }

        val hitIdx = findItemIndexAt(lastPosition, allowGutterFallback = false)
        if (hitIdx < 0) {
          return@awaitEachGesture
        }

        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        val hitId = latestItemIds[hitIdx]
        val shouldSelect = hitId !in latestSelected
        dragSession.start(
          anchor = hitIdx,
          select = shouldSelect,
          base = latestSelected,
          pos = lastPosition,
        )
        applyRange(hitIdx)

        try {
          while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
            change.consume()
            if (!change.pressed) {
              break
            }
            lastPosition = change.position
            dragSession.lastPosition = lastPosition

            val idx = findItemIndexAt(lastPosition, allowGutterFallback = true)
            if (idx >= 0) {
              applyRange(idx)
            }

            val metrics = latestMetrics()
            val viewportHeight = metrics.viewportHeight
            val topEdge = (metrics.beforeContentPadding + edgeExtraPx)
              .coerceAtMost(viewportHeight * 0.35f)
            val bottomEdge = (viewportHeight - bottomEdgeZonePx)
              .coerceAtLeast(viewportHeight * 0.65f)

            autoScrollSpeed.floatValue = when {
              lastPosition.y < topEdge -> {
                val factor = ((topEdge - lastPosition.y) / edgeRampPx).coerceIn(0.15f, 1f)
                -maxScrollStepPx * factor
              }

              lastPosition.y > bottomEdge -> {
                val factor = ((lastPosition.y - bottomEdge) / edgeRampPx).coerceIn(0.15f, 1f)
                maxScrollStepPx * factor
              }

              else -> 0f
            }
          }
        } finally {
          dragSession.end()
          autoScrollSpeed.floatValue = 0f
        }
      }
    }
  }
}

@Composable
fun SelectionCheckBadge(
  isSelected: Boolean,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .size(24.dp)
      .clip(CircleShape)
      .background(if (isSelected) SweepColors.Background else Color(0x66000000))
      .border(
        width = if (isSelected) 0.dp else 1.5.dp,
        color = if (isSelected) Color.Transparent else Color(0xCCFFFFFF),
        shape = CircleShape,
      ),
    contentAlignment = Alignment.Center,
  ) {
    if (isSelected) {
      PhIcon(
        resId = PhosphorIcons.CheckCircleFill,
        contentDescription = "Selected",
        tint = SweepColors.Accent,
        size = 24.dp,
      )
    }
  }
}

@Composable
fun rememberSelectionScale(isSelected: Boolean): Float {
  val scale by animateFloatAsState(
    targetValue = if (isSelected) 0.93f else 1f,
    animationSpec = tween(durationMillis = 140),
    label = "SelectionTileScale",
  )
  return scale
}
