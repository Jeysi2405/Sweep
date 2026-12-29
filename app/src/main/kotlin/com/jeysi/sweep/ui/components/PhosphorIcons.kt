package com.jeysi.sweep.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.jeysi.sweep.R
import com.jeysi.sweep.ui.theme.SweepColors
import com.jeysi.sweep.ui.theme.SweepSize

object PhosphorIcons {
  @DrawableRes val CardsRegular = R.drawable.ph_cards_regular
  @DrawableRes val CardsFill = R.drawable.ph_cards_fill
  @DrawableRes val ImagesRegular = R.drawable.ph_images_regular
  @DrawableRes val ImagesFill = R.drawable.ph_images_fill
  @DrawableRes val TrashRegular = R.drawable.ph_trash_regular
  @DrawableRes val TrashFill = R.drawable.ph_trash_fill
  @DrawableRes val GearRegular = R.drawable.ph_gear_regular
  @DrawableRes val GearFill = R.drawable.ph_gear_fill
  @DrawableRes val LockFill = R.drawable.ph_lock_fill
  @DrawableRes val ArrowLeftRegular = R.drawable.ph_arrow_left_regular
  @DrawableRes val XRegular = R.drawable.ph_x_regular
  @DrawableRes val CheckRegular = R.drawable.ph_check_regular
  @DrawableRes val CheckCircleFill = R.drawable.ph_check_circle_fill
  @DrawableRes val UndoRegular = R.drawable.ph_undo_regular
  @DrawableRes val CaretDownRegular = R.drawable.ph_caret_down_regular
  @DrawableRes val CaretUpRegular = R.drawable.ph_caret_up_regular
  @DrawableRes val SortRegular = R.drawable.ph_sort_regular
  @DrawableRes val GridRegular = R.drawable.ph_grid_regular
  @DrawableRes val GridFill = R.drawable.ph_grid_fill
  @DrawableRes val UpdateRegular = R.drawable.ph_update_regular
  @DrawableRes val UpdateFill = R.drawable.ph_update_fill
}

@Composable
fun PhIcon(
  @DrawableRes resId: Int,
  contentDescription: String?,
  tint: Color = SweepColors.Ink,
  size: Dp = SweepSize.iconMd,
  modifier: Modifier = Modifier,
) {
  Icon(
    painter = painterResource(id = resId),
    contentDescription = contentDescription,
    tint = tint,
    modifier = modifier.size(size),
  )
}
