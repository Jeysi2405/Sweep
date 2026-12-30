package com.jeysi.sweep.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow

/**
 * Quiet, restrained per-digit counter animation (no bounce, no overshoot).
 * Only the digits that actually change glide gently up or down by ~25% of line height.
 */
@Composable
fun AnimatedCounterText(
  count: Int,
  style: TextStyle,
  modifier: Modifier = Modifier,
  maxDisplay: Int? = null,
  prefix: String = "",
  suffix: String = "",
) {
  var previousCount by remember { mutableIntStateOf(count) }
  val isIncreasing = count >= previousCount
  SideEffect {
    previousCount = count
  }

  val formatted = if (maxDisplay != null && count > maxDisplay) {
    "$maxDisplay+"
  } else {
    "$count"
  }

  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (prefix.isNotEmpty()) {
      Text(text = prefix, style = style, maxLines = 1)
    }

    // Align character slots from the right so changing the ones place keeps tens rock-steady
    val totalChars = formatted.length
    for (i in 0 until totalChars) {
      val slotFromRight = totalChars - 1 - i
      val ch = formatted[i]
      androidx.compose.runtime.key(slotFromRight) {
        AnimatedContent(
          targetState = ch,
          transitionSpec = {
            val dir = if (isIncreasing) 1 else -1
            (slideInVertically(
              animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
              initialOffsetY = { (it * 0.28f * dir).toInt() },
            ) + fadeIn(animationSpec = tween(durationMillis = 150))) togetherWith
              (slideOutVertically(
                animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                targetOffsetY = { (it * 0.28f * -dir).toInt() },
              ) + fadeOut(animationSpec = tween(durationMillis = 120))) using
              SizeTransform(clip = false)
          },
          label = "DigitGlide_$slotFromRight",
        ) { targetChar ->
          Text(
            text = targetChar.toString(),
            style = style,
            maxLines = 1,
          )
        }
      }
    }

    if (suffix.isNotEmpty()) {
      Text(text = suffix, style = style, maxLines = 1)
    }
  }
}

/**
 * Quiet, restrained transition for formatted numeric values like "2.45 MB" or "1080 × 1920".
 */
@Composable
fun AnimatedValueText(
  text: String,
  style: TextStyle,
  modifier: Modifier = Modifier,
  maxLines: Int = 1,
  overflow: TextOverflow = TextOverflow.Ellipsis,
) {
  AnimatedContent(
    targetState = text,
    transitionSpec = {
      (slideInVertically(
        animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing),
        initialOffsetY = { (it * 0.22f).toInt() },
      ) + fadeIn(animationSpec = tween(durationMillis = 150))) togetherWith
        (slideOutVertically(
          animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
          targetOffsetY = { -(it * 0.22f).toInt() },
        ) + fadeOut(animationSpec = tween(durationMillis = 110))) using
        SizeTransform(clip = false)
    },
    label = "ValueGlide",
    modifier = modifier,
  ) { value ->
    Text(
      text = value,
      style = style,
      maxLines = maxLines,
      overflow = overflow,
    )
  }
}
