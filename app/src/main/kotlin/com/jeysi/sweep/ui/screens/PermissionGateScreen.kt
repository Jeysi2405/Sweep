package com.jeysi.sweep.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.sweep.R
import com.jeysi.sweep.ui.theme.SweepColors
import com.jeysi.sweep.ui.theme.SweepRadius
import com.jeysi.sweep.ui.theme.SweepSize
import com.jeysi.sweep.ui.theme.SweepSpacing

@Composable
fun PermissionGateScreen(
  needsAllFilesAccess: Boolean,
  onGrantAllFilesAccess: () -> Unit,
  onGrantReadPermission: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = SweepSpacing.lg),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(SweepRadius.xl))
        .background(SweepColors.Surface)
        .border(1.dp, SweepColors.Border, RoundedCornerShape(SweepRadius.xl))
        .padding(SweepSpacing.xl),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Image(
        painter = painterResource(id = R.drawable.sweep_logo),
        contentDescription = "Sweep logo",
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .size(64.dp)
          .clip(RoundedCornerShape(SweepRadius.lg))
          .border(1.dp, SweepColors.BorderStrong, RoundedCornerShape(SweepRadius.lg)),
      )

      Spacer(modifier = Modifier.height(SweepSpacing.lg))

      Text(
        text = "Storage Access",
        color = SweepColors.Ink,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(SweepSpacing.sm))

      Text(
        text = if (needsAllFilesAccess) {
          "Allow All Files Access to load and permanently delete photos directly."
        } else {
          "Allow storage access to load and clean up your photos."
        },
        color = SweepColors.InkMuted,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(SweepSpacing.xl))

      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(SweepSpacing.sm),
      ) {
        Button(
          onClick = if (needsAllFilesAccess) onGrantAllFilesAccess else onGrantReadPermission,
          colors = ButtonDefaults.buttonColors(
            containerColor = SweepColors.Ink,
            contentColor = SweepColors.Background,
          ),
          shape = RoundedCornerShape(SweepRadius.md),
          modifier = Modifier
            .fillMaxWidth()
            .height(SweepSize.primaryButton),
        ) {
          Text(
            text = if (needsAllFilesAccess) "Allow All Files Access" else "Allow Storage Access",
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
          )
        }

        if (needsAllFilesAccess) {
          OutlinedButton(
            onClick = onGrantReadPermission,
            border = BorderStroke(1.dp, SweepColors.BorderStrong),
            shape = RoundedCornerShape(SweepRadius.md),
            modifier = Modifier
              .fillMaxWidth()
              .height(SweepSize.touchMin),
          ) {
            Text(
              text = "Basic Photo Access",
              color = SweepColors.InkMuted,
              fontSize = 14.sp,
              fontWeight = FontWeight.Medium,
            )
          }
        }
      }
    }
  }
}
