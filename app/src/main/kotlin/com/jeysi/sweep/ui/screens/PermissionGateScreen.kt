package com.jeysi.sweep.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
      Box(
        modifier = Modifier
          .size(56.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(SweepColors.SurfaceElevated)
          .border(1.dp, SweepColors.BorderStrong, RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Outlined.FolderOpen,
          contentDescription = null,
          tint = SweepColors.Ink,
          modifier = Modifier.size(28.dp),
        )
      }

      Spacer(modifier = Modifier.height(18.dp))

      Text(
        text = "Storage Access Needed",
        color = SweepColors.Ink,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = if (needsAllFilesAccess) {
          "Allow All Files Access so Sweep can load your photos and permanently delete Recycle Bin items straight from storage without extra popups."
        } else {
          "Allow photo storage access so Sweep can load your images and clean up deleted photos."
        },
        color = SweepColors.InkMuted,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        textAlign = TextAlign.Center,
      )

      Spacer(modifier = Modifier.height(24.dp))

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
            text = if (needsAllFilesAccess) "Open All Files Access" else "Allow Storage Access",
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
          )
        }

        if (needsAllFilesAccess) {
          OutlinedButton(
            onClick = onGrantReadPermission,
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
