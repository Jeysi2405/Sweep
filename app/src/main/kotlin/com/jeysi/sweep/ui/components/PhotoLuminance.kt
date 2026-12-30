package com.jeysi.sweep.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.drawable.BitmapDrawable
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.imageLoader
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.jeysi.sweep.data.model.PhotoItem
import com.jeysi.sweep.ui.theme.SweepRadius
import com.jeysi.sweep.ui.theme.SweepSpacing
import com.jeysi.sweep.ui.theme.SweepText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Per-region luminance result telling overlays whether each corner of the photo is light
 * (so adaptive text switches to pure Black) or dark (so adaptive text switches to pure White).
 */
data class PhotoRegionContrast(
  val topStartLight: Boolean = false,
  val topEndLight: Boolean = false,
  val bottomStartLight: Boolean = false,
  val bottomEndLight: Boolean = false,
) {
  companion object {
    val DarkDefault = PhotoRegionContrast()
  }
}

object PhotoLuminanceCache {
  private val cache = LruCache<Long, PhotoRegionContrast>(512)

  fun getCached(photoId: Long): PhotoRegionContrast? = cache.get(photoId)

  suspend fun analyze(
    context: Context,
    photoId: Long,
    contentUriString: String,
  ): PhotoRegionContrast {
    cache.get(photoId)?.let { return it }

    val computed = withContext(Dispatchers.IO) {
      runCatching {
        val request = ImageRequest.Builder(context)
          .data(contentUriString)
          .size(32, 32)
          .allowHardware(false)
          .memoryCachePolicy(CachePolicy.DISABLED)
          .diskCachePolicy(CachePolicy.DISABLED)
          .build()
        val result = context.imageLoader.execute(request)
        val bitmap = ((result as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap
          ?: return@runCatching PhotoRegionContrast.DarkDefault

        if (bitmap.width <= 0 || bitmap.height <= 0) {
          return@runCatching PhotoRegionContrast.DarkDefault
        }

        PhotoRegionContrast(
          topStartLight = sampleRegionLuminance(bitmap, 0.0f, 0.48f, 0.0f, 0.18f) >= 0.50f,
          topEndLight = sampleRegionLuminance(bitmap, 0.45f, 1.0f, 0.0f, 0.18f) >= 0.50f,
          bottomStartLight = sampleRegionLuminance(bitmap, 0.0f, 0.65f, 0.80f, 1.0f) >= 0.50f,
          bottomEndLight = sampleRegionLuminance(bitmap, 0.52f, 1.0f, 0.78f, 1.0f) >= 0.50f,
        )
      }.getOrDefault(PhotoRegionContrast.DarkDefault)
    }

    cache.put(photoId, computed)
    return computed
  }

  private fun sampleRegionLuminance(
    bitmap: Bitmap,
    xStartFrac: Float,
    xEndFrac: Float,
    yStartFrac: Float,
    yEndFrac: Float,
  ): Float {
    val w = bitmap.width
    val h = bitmap.height
    val x0 = (w * xStartFrac).toInt().coerceIn(0, w - 1)
    val x1 = (w * xEndFrac).toInt().coerceIn(x0 + 1, w)
    val y0 = (h * yStartFrac).toInt().coerceIn(0, h - 1)
    val y1 = (h * yEndFrac).toInt().coerceIn(y0 + 1, h)

    var sum = 0f
    var count = 0
    for (y in y0 until y1) {
      for (x in x0 until x1) {
        val px = bitmap.getPixel(x, y)
        val alpha = AndroidColor.alpha(px) / 255f
        val r = AndroidColor.red(px) * alpha
        val g = AndroidColor.green(px) * alpha
        val b = AndroidColor.blue(px) * alpha
        sum += (0.299f * r + 0.587f * g + 0.114f * b) / 255f
        count++
      }
    }
    return if (count > 0) sum / count else 0f
  }
}

@Composable
fun rememberPhotoContrast(photo: PhotoItem): PhotoRegionContrast {
  val context = LocalContext.current
  var contrast by remember(photo.id) {
    mutableStateOf(PhotoLuminanceCache.getCached(photo.id) ?: PhotoRegionContrast.DarkDefault)
  }
  LaunchedEffect(photo.id) {
    if (PhotoLuminanceCache.getCached(photo.id) == null) {
      contrast = PhotoLuminanceCache.analyze(context, photo.id, photo.contentUriString)
    }
  }
  return contrast
}

/**
 * Monochrome adaptive overlay pill strictly using black and white.
 * Light photo regions -> Black text on translucent White pill.
 * Dark photo regions -> White text on translucent Black pill.
 */
@Composable
fun AdaptivePhotoPill(
  text: String,
  isLightBackground: Boolean,
  modifier: Modifier = Modifier,
  fontSize: TextUnit = 11.sp,
  fontWeight: FontWeight = FontWeight.SemiBold,
  horizontalPadding: Dp = SweepSpacing.sm,
  verticalPadding: Dp = 4.dp,
  cornerRadius: Dp = SweepRadius.pill,
  animateValue: Boolean = false,
) {
  val textColor by animateColorAsState(
    targetValue = if (isLightBackground) Color.Black else Color.White,
    animationSpec = tween(durationMillis = 160),
    label = "AdaptiveTextColor",
  )
  val pillBg by animateColorAsState(
    targetValue = if (isLightBackground) Color.White.copy(alpha = 0.78f) else Color.Black.copy(alpha = 0.68f),
    animationSpec = tween(durationMillis = 160),
    label = "AdaptivePillBg",
  )
  val pillBorder by animateColorAsState(
    targetValue = if (isLightBackground) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.20f),
    animationSpec = tween(durationMillis = 160),
    label = "AdaptivePillBorder",
  )

  val style = SweepText.tabular(size = fontSize, weight = fontWeight, color = textColor)
  val shape = RoundedCornerShape(cornerRadius)

  Box(
    modifier = modifier
      .clip(shape)
      .background(pillBg)
      .border(0.75.dp, pillBorder, shape)
      .padding(horizontal = horizontalPadding, vertical = verticalPadding),
  ) {
    if (animateValue) {
      AnimatedValueText(
        text = text,
        style = style,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    } else {
      Text(
        text = text,
        style = style,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

/**
 * Adaptive black-and-white counter badge for photo corners (e.g. Kept album count).
 */
@Composable
fun AdaptivePhotoCounterPill(
  count: Int,
  isLightBackground: Boolean,
  modifier: Modifier = Modifier,
) {
  val textColor by animateColorAsState(
    targetValue = if (isLightBackground) Color.Black else Color.White,
    animationSpec = tween(durationMillis = 160),
    label = "AdaptiveCounterTextColor",
  )
  val pillBg by animateColorAsState(
    targetValue = if (isLightBackground) Color.White.copy(alpha = 0.78f) else Color.Black.copy(alpha = 0.68f),
    animationSpec = tween(durationMillis = 160),
    label = "AdaptiveCounterPillBg",
  )
  val pillBorder by animateColorAsState(
    targetValue = if (isLightBackground) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.20f),
    animationSpec = tween(durationMillis = 160),
    label = "AdaptiveCounterPillBorder",
  )
  val shape = RoundedCornerShape(SweepRadius.pill)

  Box(
    modifier = modifier
      .clip(shape)
      .background(pillBg)
      .border(0.75.dp, pillBorder, shape)
      .padding(horizontal = SweepSpacing.sm, vertical = 4.dp),
  ) {
    AnimatedCounterText(
      count = count,
      style = SweepText.tabular(size = 11.sp, weight = FontWeight.Bold, color = textColor),
    )
  }
}
