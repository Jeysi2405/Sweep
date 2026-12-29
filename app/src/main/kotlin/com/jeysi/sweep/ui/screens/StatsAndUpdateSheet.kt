package com.jeysi.sweep.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.sweep.data.model.FormatUtils
import com.jeysi.sweep.data.model.ReleaseChangelog
import com.jeysi.sweep.data.model.TypeStat
import com.jeysi.sweep.ui.SweepUiState
import com.jeysi.sweep.ui.UpdateUiState
import com.jeysi.sweep.ui.theme.SweepColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsAndUpdateSheet(
  uiState: SweepUiState,
  onDismiss: () -> Unit,
  onCheckForUpdates: () -> Unit,
  onDownloadAndInstall: () -> Unit,
  onResetStats: () -> Unit,
  onResetKeptHistory: () -> Unit,
) {
  var showChangelog by remember { mutableStateOf(false) }
  var confirmResetStats by remember { mutableStateOf(false) }
  var confirmResetKept by remember { mutableStateOf(false) }

  val stats = uiState.lifetimeStats
  val sortedTypes = stats.byType.entries.sortedWith(
    compareByDescending<Map.Entry<String, TypeStat>> { it.value.count }
      .thenByDescending { it.value.bytes },
  )
  val topType = sortedTypes.firstOrNull()

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    containerColor = SweepColors.Surface,
    contentColor = SweepColors.Ink,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .navigationBarsPadding()
        .padding(horizontal = 16.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = "Stats & Updates",
        color = SweepColors.Ink,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
      )

      SectionLabel("CLEANUP STATS")

      // Primary lifetime metrics
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        StatCard(
          label = "Deleted",
          value = "${stats.deletedCount}",
          valueColor = SweepColors.Delete,
          sublabel = if (stats.deletedCount == 1) "photo" else "photos",
          modifier = Modifier.weight(1f),
        )
        StatCard(
          label = "Saved",
          value = FormatUtils.formatSizeMb(stats.savedBytes),
          valueColor = SweepColors.Keep,
          sublabel = "storage freed",
          modifier = Modifier.weight(1f),
        )
      }

      if (stats.deletedCount == 0) {
        Text(
          text = "Delete photos from your Recycle Bin to see file-type stats here.",
          color = SweepColors.InkMuted,
          fontSize = 12.sp,
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SweepColors.SurfaceElevated)
            .border(1.dp, SweepColors.Border, RoundedCornerShape(14.dp))
            .padding(14.dp),
        )
      } else {
        // Most deleted type
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SweepColors.SurfaceElevated)
            .border(1.dp, SweepColors.Border, RoundedCornerShape(16.dp))
            .padding(14.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(text = "Most Deleted", color = SweepColors.InkMuted, fontSize = 12.sp)
            Text(
              text = topType?.key ?: "None",
              color = SweepColors.Ink,
              fontSize = 18.sp,
              fontWeight = FontWeight.Bold,
            )
          }
          Column(horizontalAlignment = Alignment.End) {
            val pct = if (topType != null) {
              (topType.value.count * 100) / stats.deletedCount
            } else {
              0
            }
            Text(
              text = "$pct%",
              color = SweepColors.Ink,
              fontSize = 14.sp,
              fontWeight = FontWeight.SemiBold,
              style = TextStyle(fontFeatureSettings = "tnum"),
            )
            Text(
              text = "${topType?.value?.count ?: 0} items",
              color = SweepColors.InkMuted,
              fontSize = 11.sp,
              style = TextStyle(fontFeatureSettings = "tnum"),
            )
          }
        }

        // File type breakdown
        if (sortedTypes.isNotEmpty()) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .background(SweepColors.SurfaceElevated)
              .border(1.dp, SweepColors.Border, RoundedCornerShape(16.dp))
              .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "By File Type",
              color = SweepColors.InkMuted,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
            )
            sortedTypes.forEach { (type, typeStat) ->
              val ratio = (typeStat.count.toFloat() / stats.deletedCount.toFloat()).coerceIn(0.04f, 1f)
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(text = type, color = SweepColors.Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                  Text(
                    text = "${typeStat.count}  ·  ${FormatUtils.formatSizeMb(typeStat.bytes)}",
                    color = SweepColors.InkMuted,
                    fontSize = 12.sp,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                  )
                }
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(SweepColors.SurfacePressed),
                ) {
                  Box(
                    modifier = Modifier
                      .fillMaxWidth(ratio)
                      .height(6.dp)
                      .clip(RoundedCornerShape(999.dp))
                      .background(SweepColors.Delete),
                  )
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(2.dp))
      SectionLabel("APP & UPDATES")

      // In-app updater card
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(SweepColors.SurfaceElevated)
          .border(1.dp, SweepColors.Border, RoundedCornerShape(16.dp))
          .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = Icons.Outlined.SystemUpdate,
              contentDescription = null,
              tint = SweepColors.Accent,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Sweep",
              color = SweepColors.Ink,
              fontSize = 14.sp,
              fontWeight = FontWeight.SemiBold,
            )
          }
          Text(
            text = "v${uiState.currentVersionName}",
            color = SweepColors.InkMuted,
            fontSize = 12.sp,
            style = TextStyle(fontFeatureSettings = "tnum"),
            modifier = Modifier
              .clip(RoundedCornerShape(999.dp))
              .background(SweepColors.SurfacePressed)
              .padding(horizontal = 9.dp, vertical = 3.dp),
          )
        }

        when (val update = uiState.updateState) {
          UpdateUiState.Idle -> {
            OutlinedButton(
              onClick = onCheckForUpdates,
              border = BorderStroke(1.dp, SweepColors.BorderStrong),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(text = "Check for Updates", color = SweepColors.Ink, fontSize = 13.sp)
            }
          }

          UpdateUiState.Checking -> {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              CircularProgressIndicator(
                color = SweepColors.Accent,
                strokeWidth = 2.dp,
                modifier = Modifier.size(18.dp),
              )
              Text(text = "Checking for updates...", color = SweepColors.InkMuted, fontSize = 13.sp)
            }
          }

          UpdateUiState.UpToDate -> {
            Text(
              text = "You are on the latest version.",
              color = SweepColors.Keep,
              fontSize = 12.sp,
              fontWeight = FontWeight.Medium,
            )
            OutlinedButton(
              onClick = onCheckForUpdates,
              border = BorderStroke(1.dp, SweepColors.BorderStrong),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(text = "Check Again", color = SweepColors.Ink, fontSize = 13.sp)
            }
          }

          is UpdateUiState.Available -> {
            Text(
              text = "Update ${update.release.tagName} available (${FormatUtils.formatSizeMb(update.release.apkSizeBytes)})",
              color = SweepColors.Accent,
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
            )
            if (update.release.releaseNotes.isNotBlank()) {
              Text(
                text = update.release.releaseNotes,
                color = SweepColors.InkMuted,
                fontSize = 12.sp,
                lineHeight = 18.sp,
              )
            }
            Button(
              onClick = onDownloadAndInstall,
              colors = ButtonDefaults.buttonColors(
                containerColor = SweepColors.Accent,
                contentColor = SweepColors.Background,
              ),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(text = "Download & Install", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
          }

          is UpdateUiState.Downloading -> {
            val pct = (update.progress * 100f).toInt().coerceIn(0, 100)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(text = "Downloading ${update.release.tagName}", color = SweepColors.Ink, fontSize = 12.sp)
              Text(
                text = "$pct%",
                color = SweepColors.InkMuted,
                fontSize = 12.sp,
                style = TextStyle(fontFeatureSettings = "tnum"),
              )
            }
            LinearProgressIndicator(
              progress = { update.progress.coerceIn(0f, 1f) },
              color = SweepColors.Accent,
              trackColor = SweepColors.SurfacePressed,
              modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
            )
          }

          is UpdateUiState.ReadyToInstall -> {
            Text(
              text = "${update.release.tagName} downloaded and ready.",
              color = SweepColors.Keep,
              fontSize = 12.sp,
              fontWeight = FontWeight.Medium,
            )
            Button(
              onClick = onDownloadAndInstall,
              colors = ButtonDefaults.buttonColors(
                containerColor = SweepColors.Keep,
                contentColor = SweepColors.Background,
              ),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(text = "Install Update", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
          }

          is UpdateUiState.Error -> {
            Text(
              text = update.message,
              color = SweepColors.Delete,
              fontSize = 12.sp,
            )
            OutlinedButton(
              onClick = onCheckForUpdates,
              border = BorderStroke(1.dp, SweepColors.BorderStrong),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(text = "Retry", color = SweepColors.Ink, fontSize = 13.sp)
            }
          }
        }

        // Collapsible Release Log
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { showChangelog = !showChangelog }
            .padding(vertical = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Release Log",
            color = SweepColors.InkMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
          )
          Icon(
            imageVector = if (showChangelog) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
            contentDescription = null,
            tint = SweepColors.InkMuted,
            modifier = Modifier.size(18.dp),
          )
        }

        if (showChangelog) {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ReleaseChangelog.entries.forEach { entry ->
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = "v${entry.version}",
                  color = SweepColors.Ink,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Bold,
                  style = TextStyle(fontFeatureSettings = "tnum"),
                )
                entry.notes.forEach { line ->
                  Text(
                    text = "- $line",
                    color = SweepColors.InkMuted,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                  )
                }
              }
            }
          }
        }
      }

      // Utility resets with proper disabled contrast
      val canResetStats = stats.deletedCount > 0
      val canResetKept = uiState.keptAlbums.isNotEmpty()
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedButton(
          onClick = { confirmResetStats = true },
          enabled = canResetStats,
          border = BorderStroke(
            1.dp,
            if (canResetStats) SweepColors.BorderStrong else SweepColors.Border,
          ),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f),
        ) {
          Text(
            text = "Reset Stats",
            color = SweepColors.Ink.copy(alpha = if (canResetStats) 1f else 0.36f),
            fontSize = 12.sp,
          )
        }
        OutlinedButton(
          onClick = { confirmResetKept = true },
          enabled = canResetKept,
          border = BorderStroke(
            1.dp,
            if (canResetKept) SweepColors.BorderStrong else SweepColors.Border,
          ),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.weight(1f),
        ) {
          Text(
            text = "Reset Kept",
            color = SweepColors.Ink.copy(alpha = if (canResetKept) 1f else 0.36f),
            fontSize = 12.sp,
          )
        }
      }
    }
  }

  if (confirmResetStats) {
    AlertDialog(
      onDismissRequest = { confirmResetStats = false },
      containerColor = SweepColors.SurfaceElevated,
      titleContentColor = SweepColors.Ink,
      textContentColor = SweepColors.InkMuted,
      title = { Text("Reset cleanup stats?", fontWeight = FontWeight.Bold) },
      text = { Text("This clears your saved deleted count and MB freed totals.") },
      confirmButton = {
        Button(
          onClick = {
            confirmResetStats = false
            onResetStats()
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = SweepColors.Delete,
            contentColor = SweepColors.Background,
          ),
        ) {
          Text("Reset", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmResetStats = false }) {
          Text("Cancel", color = SweepColors.Ink)
        }
      },
    )
  }

  if (confirmResetKept) {
    AlertDialog(
      onDismissRequest = { confirmResetKept = false },
      containerColor = SweepColors.SurfaceElevated,
      titleContentColor = SweepColors.Ink,
      textContentColor = SweepColors.InkMuted,
      title = { Text("Reset kept history?", fontWeight = FontWeight.Bold) },
      text = { Text("All kept photos will move back to the Swipe deck. No files are deleted.") },
      confirmButton = {
        Button(
          onClick = {
            confirmResetKept = false
            onResetKeptHistory()
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = SweepColors.Keep,
            contentColor = SweepColors.Background,
          ),
        ) {
          Text("Reset", fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmResetKept = false }) {
          Text("Cancel", color = SweepColors.Ink)
        }
      },
    )
  }
}

@Composable
private fun SectionLabel(text: String) {
  Text(
    text = text,
    color = SweepColors.InkMuted,
    fontSize = 11.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 0.9.sp,
    modifier = Modifier.padding(horizontal = 2.dp),
  )
}

@Composable
private fun StatCard(
  label: String,
  value: String,
  valueColor: Color,
  sublabel: String,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(16.dp))
      .background(SweepColors.SurfaceElevated)
      .border(1.dp, SweepColors.Border, RoundedCornerShape(16.dp))
      .padding(14.dp),
  ) {
    Text(text = label, color = SweepColors.InkMuted, fontSize = 12.sp)
    Spacer(modifier = Modifier.height(4.dp))
    Text(
      text = value,
      color = valueColor,
      fontSize = 20.sp,
      fontWeight = FontWeight.Bold,
      style = TextStyle(fontFeatureSettings = "tnum"),
      maxLines = 1,
    )
    Text(text = sublabel, color = SweepColors.InkMuted, fontSize = 11.sp)
  }
}
