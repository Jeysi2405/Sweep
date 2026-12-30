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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
        .background(Color.Black)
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

      // Top metadata + close bar: File date top-left, Resolution & Size beside each other top-right
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .align(Alignment.TopCenter)
          .background(
            Brush.verticalGradient(
              colors = listOf(Color(0xD9000000), Color.Transparent),
            ),
          )
          .statusBarsPadding()
          .padding(horizontal = SweepSpacing.lg, vertical = SweepSpacing.md),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        AdaptivePhotoPill(
          text = FormatUtils.formatShortDate(photo.dateModifiedSec),
          isLightBackground = false,
          modifier = Modifier.weight(1f, fill = false),
        )

        Spacer(modifier = Modifier.width(SweepSpacing.sm))

        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          AdaptivePhotoPill(
            text = FormatUtils.formatResolution(photo.width, photo.height),
            isLightBackground = false,
            animateValue = true,
          )
          AdaptivePhotoPill(
            text = FormatUtils.formatSizeMb(photo.sizeBytes),
            isLightBackground = false,
          )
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
              colors = listOf(Color.Transparent, Color(0xEB000000), Color(0xFA000000)),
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
          text = photo.bucketName,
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
