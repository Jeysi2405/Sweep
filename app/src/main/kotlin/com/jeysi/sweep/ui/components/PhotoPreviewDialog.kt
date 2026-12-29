package com.jeysi.sweep.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.jeysi.sweep.data.model.FormatUtils
import com.jeysi.sweep.data.model.PhotoItem
import com.jeysi.sweep.ui.theme.SweepColors
import com.jeysi.sweep.ui.theme.SweepRadius
import com.jeysi.sweep.ui.theme.SweepSize
import com.jeysi.sweep.ui.theme.SweepSpacing
import com.jeysi.sweep.ui.theme.SweepText

@Composable
fun PhotoPreviewDialog(
  photo: PhotoItem,
  onDismiss: () -> Unit,
  actions: @Composable RowScope.() -> Unit,
) {
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(
      usePlatformDefaultWidth = false,
      decorFitsSystemWindows = false,
    ),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color(0xFA060608))
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onDismiss,
        ),
    ) {
      AsyncImage(
        model = photo.contentUriString,
        contentDescription = photo.displayName,
        contentScale = ContentScale.Fit,
        modifier = Modifier
          .fillMaxSize()
          .padding(vertical = 80.dp),
      )

      // Top metadata + close bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .align(Alignment.TopCenter)
          .background(
            Brush.verticalGradient(
              colors = listOf(Color(0xD9060608), Color.Transparent),
            ),
          )
          .statusBarsPadding()
          .padding(horizontal = SweepSpacing.lg, vertical = SweepSpacing.md),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        PreviewPill(text = FormatUtils.formatResolution(photo.width, photo.height))

        Row(
          horizontalArrangement = Arrangement.spacedBy(SweepSpacing.sm),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          PreviewPill(text = FormatUtils.formatSizeMb(photo.sizeBytes))
          Box(
            modifier = Modifier
              .size(SweepSize.compactButton)
              .clip(CircleShape)
              .background(SweepColors.SurfaceElevated)
              .border(1.dp, SweepColors.BorderStrong, CircleShape)
              .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
          ) {
            PhIcon(
              resId = PhosphorIcons.XRegular,
              contentDescription = "Close",
              tint = SweepColors.Ink,
              size = SweepSize.iconMd,
            )
          }
        }
      }

      // Bottom details + actions
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .align(Alignment.BottomCenter)
          .background(
            Brush.verticalGradient(
              colors = listOf(Color.Transparent, Color(0xEB0B0B0D), Color(0xFA0B0B0D)),
            ),
          )
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
          )
          .navigationBarsPadding()
          .padding(
            start = SweepSpacing.lg,
            end = SweepSpacing.lg,
            top = SweepSpacing.xl,
            bottom = SweepSpacing.lg,
          ),
      ) {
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
          text = "${photo.bucketName} · ${FormatUtils.formatShortDate(photo.dateModifiedSec)}",
          style = SweepText.tabular(size = 12.sp, weight = FontWeight.Normal, color = SweepColors.InkMuted),
        )
        Spacer(modifier = Modifier.height(SweepSpacing.lg))
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(SweepSpacing.md),
          content = actions,
        )
      }
    }
  }
}

@Composable
private fun PreviewPill(text: String) {
  Text(
    text = text,
    style = SweepText.tabular(size = 12.sp, weight = FontWeight.SemiBold, color = SweepColors.Ink),
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
    modifier = Modifier
      .clip(RoundedCornerShape(SweepRadius.pill))
      .background(SweepColors.PillDark)
      .border(1.dp, SweepColors.BorderStrong, RoundedCornerShape(SweepRadius.pill))
      .padding(horizontal = SweepSpacing.md, vertical = SweepSpacing.xs),
  )
}
