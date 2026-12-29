package com.jeysi.sweep.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Swipe
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.sweep.R
import com.jeysi.sweep.ui.theme.SweepColors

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
      .padding(horizontal = 20.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(24.dp))
        .background(SweepColors.Surface)
        .border(1.dp, SweepColors.Border, RoundedCornerShape(24.dp))
        .padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Image(
        painter = painterResource(id = R.drawable.sweep_logo),
        contentDescription = "Sweep logo",
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .size(64.dp)
          .clip(RoundedCornerShape(18.dp))
          .border(1.dp, SweepColors.BorderStrong, RoundedCornerShape(18.dp)),
      )

      Spacer(modifier = Modifier.height(18.dp))

      Text(
        text = "Allow Photo Access",
        color = SweepColors.Ink,
        fontSize = 21.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = if (needsAllFilesAccess) {
          "Sweep needs All Files Access to load your photos and wipe Recycle Bin items straight from storage with no popups."
        } else {
          "Allow storage access so Sweep can load your photos and free up space."
        },
        color = SweepColors.InkMuted,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(18.dp))

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(SweepColors.SurfaceElevated)
          .border(1.dp, SweepColors.Border, RoundedCornerShape(16.dp))
          .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OnboardingRow(
          icon = Icons.Outlined.Swipe,
          text = "Swipe left to bin, swipe right to keep",
        )
        OnboardingRow(
          icon = Icons.Outlined.DeleteOutline,
          text = "Empty Bin to permanently delete files",
        )
      }

      Spacer(modifier = Modifier.height(22.dp))

      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = if (needsAllFilesAccess) onGrantAllFilesAccess else onGrantReadPermission,
          colors = ButtonDefaults.buttonColors(
            containerColor = SweepColors.Ink,
            contentColor = SweepColors.Background,
          ),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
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
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp),
          ) {
            Text(
              text = "Use Basic Photo Access",
              color = SweepColors.InkMuted,
              fontSize = 13.sp,
              fontWeight = FontWeight.Medium,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun OnboardingRow(
  icon: ImageVector,
  text: String,
) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = SweepColors.Ink,
      modifier = Modifier.size(18.dp),
    )
    Spacer(modifier = Modifier.width(10.dp))
    Text(
      text = text,
      color = SweepColors.Ink,
      fontSize = 13.sp,
      fontWeight = FontWeight.Medium,
    )
  }
}
