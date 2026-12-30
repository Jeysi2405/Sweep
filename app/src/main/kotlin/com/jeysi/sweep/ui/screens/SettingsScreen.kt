package com.jeysi.sweep.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeysi.sweep.data.model.ChangelogItem
import com.jeysi.sweep.data.model.ChangelogKind
import com.jeysi.sweep.data.model.FormatUtils
import com.jeysi.sweep.data.model.LegalDocument
import com.jeysi.sweep.data.model.LegalDocuments
import com.jeysi.sweep.data.model.ReleaseChangelog
import com.jeysi.sweep.ui.SweepUiState
import com.jeysi.sweep.ui.UpdateUiState
import com.jeysi.sweep.ui.components.AnimatedCounterText
import com.jeysi.sweep.ui.components.PhIcon
import com.jeysi.sweep.ui.components.PhosphorIcons
import com.jeysi.sweep.ui.theme.SweepColors
import com.jeysi.sweep.ui.theme.SweepRadius
import com.jeysi.sweep.ui.theme.SweepSize
import com.jeysi.sweep.ui.theme.SweepSpacing
import com.jeysi.sweep.ui.theme.SweepText

@Composable
fun SettingsScreen(
  uiState: SweepUiState,
  topInset: Dp,
  onCheckForUpdates: () -> Unit,
  onDownloadAndInstall: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var showOlderChangelogs by remember { mutableStateOf(false) }
  var openedLegalDoc by remember { mutableStateOf<LegalDocument?>(null) }

  val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
  val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

  val updateState = uiState.updateState
  val hasUpdate = updateState is UpdateUiState.Available ||
    updateState is UpdateUiState.ReadyToInstall
  val isChecking = updateState is UpdateUiState.Checking
  val isDownloading = updateState is UpdateUiState.Downloading

  val currentChangelog = ReleaseChangelog.entries.firstOrNull()
  val olderChangelogs = ReleaseChangelog.entries.drop(1)

  Column(
    modifier = modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(
        start = SweepSpacing.lg,
        end = SweepSpacing.lg,
        top = statusBarTop + topInset + SweepSpacing.sm,
        bottom = navBarBottom + SweepSize.stickyNavClearance,
      ),
    verticalArrangement = Arrangement.spacedBy(SweepSpacing.md),
  ) {
    // App Update & Changelog card
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(SweepRadius.lg))
        .background(SweepColors.Surface)
        .border(1.dp, SweepColors.Border, RoundedCornerShape(SweepRadius.lg))
        .padding(SweepSpacing.lg),
      verticalArrangement = Arrangement.spacedBy(SweepSpacing.md),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f).padding(end = SweepSpacing.sm),
        ) {
          PhIcon(
            resId = if (hasUpdate) PhosphorIcons.UpdateFill else PhosphorIcons.UpdateRegular,
            contentDescription = null,
            tint = SweepColors.Accent,
            size = SweepSize.iconMd,
          )
          Spacer(modifier = Modifier.width(SweepSpacing.sm))
          Text(
            text = "App Update",
            color = SweepColors.Ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
          )
          Spacer(modifier = Modifier.width(SweepSpacing.sm))
          Text(
            text = "v${uiState.currentVersionName}",
            style = SweepText.tabular(size = 12.sp, weight = FontWeight.Medium, color = SweepColors.InkMuted),
            modifier = Modifier
              .clip(RoundedCornerShape(SweepRadius.pill))
              .background(SweepColors.SurfaceElevated)
              .padding(horizontal = SweepSpacing.sm, vertical = SweepSpacing.xs),
          )
        }

        Box(
          modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(SweepRadius.pill))
            .background(SweepColors.SurfaceElevated)
            .border(1.dp, SweepColors.BorderStrong, RoundedCornerShape(SweepRadius.pill))
            .clickable(enabled = !isChecking && !isDownloading, onClick = onCheckForUpdates)
            .padding(horizontal = SweepSpacing.md),
          contentAlignment = Alignment.Center,
        ) {
          if (isChecking) {
            CircularProgressIndicator(
              color = SweepColors.Accent,
              strokeWidth = 2.dp,
              modifier = Modifier.size(14.dp),
            )
          } else {
            Text(
              text = "Check",
              color = SweepColors.Ink,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }

      when (updateState) {
        is UpdateUiState.Available -> {
          Text(
            text = "Update ${updateState.release.tagName} (${FormatUtils.formatSizeMb(updateState.release.apkSizeBytes)})",
            style = SweepText.tabular(size = 14.sp, weight = FontWeight.SemiBold, color = SweepColors.Accent),
          )
          if (updateState.release.releaseNotes.isNotBlank()) {
            Text(
              text = updateState.release.releaseNotes,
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
          val pct = (updateState.progress * 100f).toInt().coerceIn(0, 100)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(text = "Downloading ${updateState.release.tagName}", color = SweepColors.Ink, fontSize = 12.sp)
            AnimatedCounterText(
              count = pct,
              suffix = "%",
              style = SweepText.tabular(size = 12.sp, weight = FontWeight.Medium, color = SweepColors.InkMuted),
            )
          }
          LinearProgressIndicator(
            progress = { updateState.progress.coerceIn(0f, 1f) },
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
            text = "${updateState.release.tagName} ready",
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
            text = updateState.message,
            color = SweepColors.Delete,
            fontSize = 12.sp,
          )
        }

        UpdateUiState.Idle,
        UpdateUiState.Checking,
        UpdateUiState.UpToDate,
        -> Unit
      }

      // Current version changelog always shown with colored kind bullets
      if (currentChangelog != null) {
        Column(verticalArrangement = Arrangement.spacedBy(SweepSpacing.xs)) {
          Text(
            text = "What's new in v${currentChangelog.version}",
            style = SweepText.tabular(size = 12.sp, weight = FontWeight.SemiBold, color = SweepColors.Ink),
          )
          currentChangelog.notes.forEach { item ->
            ChangelogBulletRow(item = item)
          }
        }
      }

      // Collapsible menu for older changelogs
      if (olderChangelogs.isNotEmpty()) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(SweepRadius.sm))
            .clickable { showOlderChangelogs = !showOlderChangelogs }
            .padding(vertical = SweepSpacing.xs),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Older Changelogs",
            color = SweepColors.InkMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
          )
          PhIcon(
            resId = if (showOlderChangelogs) PhosphorIcons.CaretUpRegular else PhosphorIcons.CaretDownRegular,
            contentDescription = null,
            tint = SweepColors.InkMuted,
            size = SweepSize.iconSm,
          )
        }

        if (showOlderChangelogs) {
          Column(verticalArrangement = Arrangement.spacedBy(SweepSpacing.md)) {
            olderChangelogs.forEach { entry ->
              Column(verticalArrangement = Arrangement.spacedBy(SweepSpacing.xs)) {
                Text(
                  text = "v${entry.version}",
                  style = SweepText.tabular(size = 12.sp, weight = FontWeight.Bold, color = SweepColors.Ink),
                )
                entry.notes.forEach { item ->
                  ChangelogBulletRow(item = item)
                }
              }
            }
          }
        }
      }
    }

    // Legal Documents card
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(SweepRadius.lg))
        .background(SweepColors.Surface)
        .border(1.dp, SweepColors.Border, RoundedCornerShape(SweepRadius.lg))
        .padding(SweepSpacing.lg),
      verticalArrangement = Arrangement.spacedBy(SweepSpacing.sm),
    ) {
      Text(
        text = "Legal",
        color = SweepColors.InkMuted,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
      )
      LegalDocuments.all.forEach { doc ->
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .height(SweepSize.compactButton)
            .clip(RoundedCornerShape(SweepRadius.md))
            .clickable { openedLegalDoc = doc }
            .padding(horizontal = SweepSpacing.xs),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = doc.title,
            color = SweepColors.Ink,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
          )
          PhIcon(
            resId = PhosphorIcons.CaretDownRegular,
            contentDescription = null,
            tint = SweepColors.InkMuted,
            size = SweepSize.iconSm,
          )
        }
      }
    }

    // Footer: App name by Jeysi & All rights reserved
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = SweepSpacing.lg, bottom = SweepSpacing.sm),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(SweepSpacing.xs),
    ) {
      Text(
        text = "Sweep by Jeysi",
        color = SweepColors.Ink,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
      )
      Text(
        text = "© 2026 Jeysi. All rights reserved.",
        style = SweepText.tabular(size = 12.sp, weight = FontWeight.Normal, color = SweepColors.InkMuted),
        textAlign = TextAlign.Center,
      )
    }
  }

  openedLegalDoc?.let { doc ->
    AlertDialog(
      onDismissRequest = { openedLegalDoc = null },
      shape = RoundedCornerShape(SweepRadius.xl),
      containerColor = SweepColors.SurfaceElevated,
      titleContentColor = SweepColors.Ink,
      textContentColor = SweepColors.InkMuted,
      title = {
        Text(text = doc.title, fontSize = 20.sp, fontWeight = FontWeight.Bold)
      },
      text = {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 360.dp)
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(SweepSpacing.md),
        ) {
          doc.sections.forEach { (heading, body) ->
            Column(verticalArrangement = Arrangement.spacedBy(SweepSpacing.xs)) {
              Text(
                text = heading,
                color = SweepColors.Ink,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = body,
                color = SweepColors.InkMuted,
                fontSize = 12.sp,
                lineHeight = 18.sp,
              )
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { openedLegalDoc = null }) {
          Text(text = "Close", color = SweepColors.Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
      },
    )
  }
}

@Composable
private fun ChangelogBulletRow(item: ChangelogItem) {
  val bulletColor = when (item.kind) {
    ChangelogKind.ADDED -> SweepColors.Keep
    ChangelogKind.CHANGED -> SweepColors.Accent
    ChangelogKind.REMOVED -> SweepColors.Delete
  }
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(SweepSpacing.sm),
    verticalAlignment = Alignment.Top,
  ) {
    Box(
      modifier = Modifier
        .padding(top = 6.dp)
        .size(6.dp)
        .clip(CircleShape)
        .background(bulletColor),
    )
    Text(
      text = item.text,
      color = SweepColors.InkMuted,
      fontSize = 12.sp,
      lineHeight = 17.sp,
      modifier = Modifier.weight(1f),
    )
  }
}
