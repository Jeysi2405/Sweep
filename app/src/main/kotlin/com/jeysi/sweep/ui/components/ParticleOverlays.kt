package com.jeysi.sweep.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private enum class ConfettiShape { RECT, CIRCLE, RIBBON }

private data class ConfettiParticle(
  val startXFrac: Float,
  val startYFrac: Float,
  val vx: Float,
  val vy: Float,
  val gravity: Float,
  val size: Float,
  val color: Color,
  val rotationStart: Float,
  val rotationSpeed: Float,
  val shape: ConfettiShape,
  val startTimeMs: Long,
  val durationMs: Long,
)

private data class ShatterShard(
  val startXFrac: Float,
  val startYFrac: Float,
  val vx: Float,
  val vy: Float,
  val gravity: Float,
  val size: Float,
  val aspect: Float,
  val color: Color,
  val rotationStart: Float,
  val rotationSpeed: Float,
  val startTimeMs: Long,
  val durationMs: Long,
)

private val ConfettiPalette = listOf(
  Color(0xFF22C55E),
  Color(0xFF4ADE80),
  Color(0xFF86EFAC),
  Color(0xFFFACC15),
  Color(0xFF38BDF8),
  Color(0xFFF4F4F8),
)

private val ShatterPalette = listOf(
  Color(0xFFEF4444),
  Color(0xFFF87171),
  Color(0xFFDC2626),
  Color(0xFFFB923C),
  Color(0xFF3F3F46),
  Color(0xFF27272A),
)

@Composable
fun ConfettiOverlay(
  burstTrigger: Int,
  modifier: Modifier = Modifier,
) {
  val particles = remember { mutableStateListOf<ConfettiParticle>() }
  var frameTimeMs by remember { mutableLongStateOf(0L) }

  LaunchedEffect(burstTrigger) {
    if (burstTrigger <= 0) return@LaunchedEffect
    val now = System.currentTimeMillis()
    val rng = Random(now + burstTrigger * 31L)
    repeat(58) {
      val angle = rng.nextDouble(-Math.PI * 0.82, -Math.PI * 0.14)
      val speed = rng.nextDouble(0.55, 1.35).toFloat()
      val fromRight = rng.nextBoolean()
      val startX = if (fromRight) rng.nextDouble(0.62, 0.90).toFloat() else rng.nextDouble(0.18, 0.58).toFloat()
      particles.add(
        ConfettiParticle(
          startXFrac = startX,
          startYFrac = rng.nextDouble(0.32, 0.52).toFloat(),
          vx = (cos(angle) * speed * 0.85f).toFloat(),
          vy = (sin(angle) * speed * 1.15f).toFloat(),
          gravity = rng.nextDouble(1.35, 1.95).toFloat(),
          size = rng.nextDouble(10.0, 22.0).toFloat(),
          color = ConfettiPalette[rng.nextInt(ConfettiPalette.size)],
          rotationStart = rng.nextFloat() * 360f,
          rotationSpeed = rng.nextDouble(-420.0, 420.0).toFloat(),
          shape = ConfettiShape.entries[rng.nextInt(ConfettiShape.entries.size)],
          startTimeMs = now,
          durationMs = rng.nextLong(800L, 1150L),
        ),
      )
    }
  }

  LaunchedEffect(particles.isNotEmpty()) {
    while (particles.isNotEmpty()) {
      withFrameNanos {
        val now = System.currentTimeMillis()
        frameTimeMs = now
        particles.removeAll { now - it.startTimeMs >= it.durationMs }
      }
    }
  }

  if (particles.isEmpty()) return

  Canvas(modifier = modifier.fillMaxSize()) {
    val now = frameTimeMs.takeIf { it > 0L } ?: System.currentTimeMillis()
    val w = size.width
    val h = size.height

    particles.forEach { p ->
      val elapsedSec = (now - p.startTimeMs).coerceAtLeast(0L) / 1000f
      val progress = ((now - p.startTimeMs).toFloat() / p.durationMs).coerceIn(0f, 1f)
      val drag = 1f - progress * 0.25f
      val x = w * p.startXFrac + p.vx * w * elapsedSec * drag
      val y = h * p.startYFrac + p.vy * h * elapsedSec + 0.5f * p.gravity * h * elapsedSec * elapsedSec
      val alpha = (1f - progress * progress).coerceIn(0f, 1f)
      val rot = p.rotationStart + p.rotationSpeed * elapsedSec
      val color = p.color.copy(alpha = alpha)

      rotate(degrees = rot, pivot = Offset(x, y)) {
        when (p.shape) {
          ConfettiShape.RECT -> {
            drawRoundRect(
              color = color,
              topLeft = Offset(x - p.size / 2f, y - p.size * 0.35f),
              size = Size(p.size, p.size * 0.7f),
              cornerRadius = CornerRadius(3f, 3f),
            )
          }

          ConfettiShape.CIRCLE -> {
            drawCircle(
              color = color,
              radius = p.size * 0.34f,
              center = Offset(x, y),
            )
          }

          ConfettiShape.RIBBON -> {
            drawRoundRect(
              color = color,
              topLeft = Offset(x - p.size * 0.75f, y - p.size * 0.16f),
              size = Size(p.size * 1.5f, p.size * 0.32f),
              cornerRadius = CornerRadius(4f, 4f),
            )
          }
        }
      }
    }
  }
}

@Composable
fun DeleteShatterOverlay(
  burstTrigger: Int,
  intense: Boolean,
  modifier: Modifier = Modifier,
) {
  val shards = remember { mutableStateListOf<ShatterShard>() }
  var frameTimeMs by remember { mutableLongStateOf(0L) }

  LaunchedEffect(burstTrigger) {
    if (burstTrigger <= 0) return@LaunchedEffect
    val now = System.currentTimeMillis()
    val rng = Random(now + burstTrigger * 97L)
    val count = if (intense) 56 else 38
    repeat(count) {
      val angle = rng.nextDouble(Math.PI * 0.58, Math.PI * 1.42)
      val speed = if (intense) {
        rng.nextDouble(0.42, 1.35).toFloat()
      } else {
        rng.nextDouble(0.35, 1.05).toFloat()
      }
      val originX = if (intense) rng.nextDouble(0.3, 0.75).toFloat() else rng.nextDouble(0.18, 0.48).toFloat()
      val originY = if (intense) rng.nextDouble(0.28, 0.65).toFloat() else rng.nextDouble(0.30, 0.62).toFloat()
      shards.add(
        ShatterShard(
          startXFrac = originX,
          startYFrac = originY,
          vx = (cos(angle) * speed * (if (intense) 1.0f else 0.9f)).toFloat(),
          vy = (sin(angle) * speed * 0.8f - 0.12f).toFloat(),
          gravity = rng.nextDouble(1.05, 1.65).toFloat(),
          size = rng.nextDouble(12.0, 28.0).toFloat(),
          aspect = rng.nextDouble(0.45, 0.95).toFloat(),
          color = ShatterPalette[rng.nextInt(ShatterPalette.size)],
          rotationStart = rng.nextFloat() * 360f,
          rotationSpeed = rng.nextDouble(-640.0, 640.0).toFloat(),
          startTimeMs = now,
          durationMs = rng.nextLong(480L, 740L),
        ),
      )
    }
  }

  LaunchedEffect(shards.isNotEmpty()) {
    while (shards.isNotEmpty()) {
      withFrameNanos {
        val now = System.currentTimeMillis()
        frameTimeMs = now
        shards.removeAll { now - it.startTimeMs >= it.durationMs }
      }
    }
  }

  if (shards.isEmpty()) return

  Canvas(modifier = modifier.fillMaxSize()) {
    val now = frameTimeMs.takeIf { it > 0L } ?: System.currentTimeMillis()
    val w = size.width
    val h = size.height

    shards.forEach { s ->
      val elapsedSec = (now - s.startTimeMs).coerceAtLeast(0L) / 1000f
      val progress = ((now - s.startTimeMs).toFloat() / s.durationMs).coerceIn(0f, 1f)
      val x = w * s.startXFrac + s.vx * w * elapsedSec
      val y = h * s.startYFrac + s.vy * h * elapsedSec + 0.5f * s.gravity * h * elapsedSec * elapsedSec
      val scale = (1f - progress * 0.72f).coerceAtLeast(0.15f)
      val alpha = (1f - progress * 1.15f).coerceIn(0f, 1f)
      val rot = s.rotationStart + s.rotationSpeed * elapsedSec
      val sz = s.size * scale

      val path = Path().apply {
        moveTo(x, y - sz * 0.65f)
        lineTo(x + sz * s.aspect, y + sz * 0.45f)
        lineTo(x - sz * 0.55f, y + sz * 0.55f)
        close()
      }

      rotate(degrees = rot, pivot = Offset(x, y)) {
        drawPath(path = path, color = s.color.copy(alpha = alpha))
      }
    }
  }
}
