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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.sweep.data.model.FormatUtils
import com.jeysi.sweep.data.model.ReleaseChangelog
import com.jeysi.sweep.data.model.TypeStat
import com.jeysi.sweep.ui.SweepUiState
import com.jeysi.sweep.ui.UpdateUiState
import com.jeysi.sweep.ui.components.PhIcon
import com.jeysi.sweep.ui.components.PhosphorIcons
import com.jeysi.sweep.ui.theme.SweepColors
import com.jeysi.sweep.ui.theme.SweepRadius
import com.jeysi.sweep.ui.theme.SweepSize
import com.jeysi.sweep.ui.theme.SweepSpacing
import com.jeysi.sweep.ui.theme.SweepText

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
  val hasUpdate = uiState.updateState is UpdateUiState.Available ||
    uiState.updateState is UpdateUiState.ReadyToInstall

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
        .padding(horizontal = SweepSpacing.lg)
        .padding(bottom = SweepSpacing.xl),
      verticalArrangement = Arrangement.spacedBy(SweepSpacing.md),
    ) {
      Text(
        text = "Stats & Updates",
        color = SweepColors.Ink,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
      )

      SectionLabel("CLEANUP STATS")

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(SweepSpacing.md),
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

      if (stats.deletedCount > 0) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SweepRadius.lg))
            .background(SweepColors.SurfaceElevated)
            .border(1.dp, SweepColors.Border, RoundedCornerShape(SweepRadius.lg))
            .padding(SweepSpacing.lg),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(text = "Most Deleted", color = SweepColors.InkMuted, fontSize = 12.sp)
            Spacer(modifier = Modifier.height(SweepSpacing.xs))
            Text(
              text = topType?.key ?: "None",
              color = SweepColors.Ink,
              fontSize = 16.sp,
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
              style = SweepText.tabular(size = 14.sp, weight = FontWeight.SemiBold, color = SweepColors.Ink),
            )
            Text(
              text = "${topType?.value?.count ?: 0} items",
              style = SweepText.tabular(size = 12.sp, weight = FontWeight.Normal, color = SweepColors.InkMuted),
            )
          }
        }

        if (sortedTypes.isNotEmpty()) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(SweepRadius.lg))
              .background(SweepColors.SurfaceElevated)
              .border(1.dp, SweepColors.Border, RoundedCornerShape(SweepRadius.lg))
              .padding(SweepSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(SweepSpacing.md),
          ) {
            Text(
              text = "By File Type",
              color = SweepColors.InkMuted,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
            )
            sortedTypes.forEach { (type, typeStat) ->
              val ratio = (typeStat.count.toFloat() / stats.deletedCount.toFloat()).coerceIn(0.04f, 1f)
              Column(verticalArrangement = Arrangement.spacedBy(SweepSpacing.xs)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(text = type, color = SweepColors.Ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                  Text(
                    text = "${typeStat.count} · ${FormatUtils.formatSizeMb(typeStat.bytes)}",
                    style = SweepText.tabular(size = 12.sp, weight = FontWeight.Normal, color = SweepColors.InkMuted),
                  )
                }
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(SweepSpacing.sm)
                    .clip(RoundedCornerShape(SweepRadius.pill))
                    .background(SweepColors.SurfacePressed),
                ) {
                  Box(
                    modifier = Modifier
                      .fillMaxWidth(ratio)
                      .height(SweepSpacing.sm)
                      .clip(RoundedCornerShape(SweepRadius.pill))
                      .background(SweepColors.Delete),
                  )
                }
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(SweepSpacing.xs))
      SectionLabel("APP & UPDATES")

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(SweepRadius.lg))
          .background(SweepColors.SurfaceElevated)
          .border(1.dp, SweepColors.Border, RoundedCornerShape(SweepRadius.lg))
          .padding(SweepSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(SweepSpacing.md),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            PhIcon(
              resId = if (hasUpdate) PhosphorIcons.UpdateFill else PhosphorIcons.UpdateRegular,
              contentDescription = null,
              tint = SweepColors.Accent,
              size = SweepSize.iconMd,
            )
            Spacer(modifier = Modifier.width(SweepSpacing.sm))
            Text(
              text = "Sweep",
              color = SweepColors.Ink,
              fontSize = 14.sp,
              fontWeight = FontWeight.SemiBold,
            )
          }
          Text(
            text = "v${uiState.currentVersionName}",
            style = SweepText.tabular(size = 12.sp, weight = FontWeight.Medium, color = SweepColors.InkMuted),
            modifier = Modifier
              .clip(RoundedCornerShape(SweepRadius.pill))
              .background(SweepColors.SurfacePressed)
              .padding(horizontal = SweepSpacing.sm, vertical = SweepSpacing.xs),
          )
        }

        when (val update = uiState.updateState) {
          UpdateUiState.Idle -> {
            OutlinedButton(
              onClick = onCheckForUpdates,
              border = BorderStroke(1.dp, SweepColors.BorderStrong),
              shape = RoundedCornerShape(SweepRadius.md),
              modifier = Modifier
                .fillMaxWidth()
                .height(SweepSize.touchMin),
            ) {
              Text(text = "Check for Updates", color = SweepColors.Ink, fontSize = 14.sp)
            }
          }

          UpdateUiState.Checking -> {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(SweepSpacing.md),
            ) {
              CircularProgressIndicator(
                color = SweepColors.Accent,
                strokeWidth = 2.dp,
                modifier = Modifier.size(SweepSize.iconMd),
              )
              Text(text = "Checking", color = SweepColors.InkMuted, fontSize = 14.sp)
            }
          }

          UpdateUiState.UpToDate -> {
            Text(
              text = "Up to date",
              color = SweepColors.Keep,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
            )
            OutlinedButton(
              onClick = onCheckForUpdates,
              border = BorderStroke(1.dp, SweepColors.BorderStrong),
              shape = RoundedCornerShape(SweepRadius.md),
              modifier = Modifier
                .fillMaxWidth()
                .height(SweepSize.touchMin),
            ) {
              Text(text = "Check Again", color = SweepColors.Ink, fontSize = 14.sp)
            }
          }

          is UpdateUiState.Available -> {
            Text(
              text = "Update ${update.release.tagName} (${FormatUtils.formatSizeMb(update.release.apkSizeBytes)})",
              style = SweepText.tabular(size = 14.sp, weight = FontWeight.SemiBold, color = SweepColors.Accent),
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
              shape = RoundedCornerShape(SweepRadius.md),
              modifier = Modifier
                .fillMaxWidth()
                .height(SweepSize.touchMin),
            ) {
              Text(text = "Download & Install", fontWeight = FontWeight.Bold, fontSize = 14.sp)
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
                style = SweepText.tabular(size = 12.sp, weight = FontWeight.Medium, color = SweepColors.InkMuted),
              )
            }
            LinearProgressIndicator(
              progress = { update.progress.coerceIn(0f, 1f) },
              color = SweepColors.Accent,
              trackColor = SweepColors.SurfacePressed,
              modifier = Modifier
                .fillMaxWidth()
                .height(SweepSpacing.sm)
                .clip(RoundedCornerShape(SweepRadius.pill)),
            )
          }

          is UpdateUiState.ReadyToInstall -> {
            Text(
              text = "${update.release.tagName} ready",
              color = SweepColors.Keep,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
            )
            Button(
              onClick = onDownloadAndInstall,
              colors = ButtonDefaults.buttonColors(
                containerColor = SweepColors.Keep,
                contentColor = SweepColors.Background,
              ),
              shape = RoundedCornerShape(SweepRadius.md),
              modifier = Modifier
                .fillMaxWidth()
                .height(SweepSize.touchMin),
            ) {
              Text(text = "Install Update", fontWeight = FontWeight.Bold, fontSize = 14.sp)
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
              shape = RoundedCornerShape(SweepRadius.md),
              modifier = Modifier
                .fillMaxWidth()
                .height(SweepSize.touchMin),
            ) {
              Text(text = "Retry", color = SweepColors.Ink, fontSize = 14.sp)
            }
          }
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SweepRadius.sm))
            .clickable { showChangelog = !showChangelog }
            .padding(vertical = SweepSpacing.xs),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Release Log",
            color = SweepColors.InkMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
          )
          PhIcon(
            resId = if (showChangelog) PhosphorIcons.CaretUpRegular else PhosphorIcons.CaretDownRegular,
            contentDescription = null,
            tint = SweepColors.InkMuted,
            size = SweepSize.iconSm,
          )
        }

        if (showChangelog) {
          Column(verticalArrangement = Arrangement.spacedBy(SweepSpacing.md)) {
            ReleaseChangelog.entries.forEach { entry ->
              Column(verticalArrangement = Arrangement.spacedBy(SweepSpacing.xs)) {
                Text(
                  text = "v${entry.version}",
                  style = SweepText.tabular(size = 12.sp, weight = FontWeight.Bold, color = SweepColors.Ink),
                )
                entry.notes.forEach { line ->
                  Text(
                    text = "- $line",
                    color = SweepColors.InkMuted,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                  )
                }
              }
            }
          }
        }
      }

      val canResetStats = stats.deletedCount > 0
      val canResetKept = uiState.keptAlbums.isNotEmpty()
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(SweepSpacing.md),
      ) {
        OutlinedButton(
          onClick = { confirmResetStats = true },
          enabled = canResetStats,
          border = BorderStroke(
            1.dp,
            if (canResetStats) SweepColors.BorderStrong else SweepColors.Border,
          ),
          shape = RoundedCornerShape(SweepRadius.md),
          modifier = Modifier
            .weight(1f)
            .height(SweepSize.touchMin),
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
          shape = RoundedCornerShape(SweepRadius.md),
          modifier = Modifier
            .weight(1f)
            .height(SweepSize.touchMin),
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
      shape = RoundedCornerShape(SweepRadius.xl),
      containerColor = SweepColors.SurfaceElevated,
      titleContentColor = SweepColors.Ink,
      textContentColor = SweepColors.InkMuted,
      title = { Text("Reset stats?", fontSize = 20.sp, fontWeight = FontWeight.Bold) },
      text = { Text("Clear saved deleted count and storage totals.", fontSize = 14.sp) },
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
          shape = RoundedCornerShape(SweepRadius.md),
          modifier = Modifier.height(SweepSize.compactButton),
        ) {
          Text("Reset", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmResetStats = false }) {
          Text("Cancel", color = SweepColors.Ink, fontSize = 14.sp)
        }
      },
    )
  }

  if (confirmResetKept) {
    AlertDialog(
      onDismissRequest = { confirmResetKept = false },
      shape = RoundedCornerShape(SweepRadius.xl),
      containerColor = SweepColors.SurfaceElevated,
      titleContentColor = SweepColors.Ink,
      textContentColor = SweepColors.InkMuted,
      title = { Text("Reset kept?", fontSize = 20.sp, fontWeight = FontWeight.Bold) },
      text = { Text("Move all kept photos back to Swipe. No files are deleted.", fontSize = 14.sp) },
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
          shape = RoundedCornerShape(SweepRadius.md),
          modifier = Modifier.height(SweepSize.compactButton),
        ) {
          Text("Reset", fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
      },
      dismissButton = {
        TextButton(onClick = { confirmResetKept = false }) {
          Text("Cancel", color = SweepColors.Ink, fontSize = 14.sp)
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
    letterSpacing = 0.8.sp,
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
      .clip(RoundedCornerShape(SweepRadius.lg))
      .background(SweepColors.SurfaceElevated)
      .border(1.dp, SweepColors.Border, RoundedCornerShape(SweepRadius.lg))
      .padding(SweepSpacing.lg),
  ) {
    Text(text = label, color = SweepColors.InkMuted, fontSize = 12.sp)
    Spacer(modifier = Modifier.height(SweepSpacing.xs))
    Text(
      text = value,
      style = SweepText.tabular(size = 20.sp, weight = FontWeight.Bold, color = valueColor),
      maxLines = 1,
    )
    Text(text = sublabel, color = SweepColors.InkMuted, fontSize = 12.sp)
  }
}
