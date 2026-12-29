package com.jeysi.sweep.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatUtilsTest {
  @Test
  fun formatsSizesInMegabytes() {
    assertEquals("0.00 MB", FormatUtils.formatSizeMb(0L))
    assertEquals("< 0.01 MB", FormatUtils.formatSizeMb(4096L))
    assertEquals("1.50 MB", FormatUtils.formatSizeMb(1_572_864L))
    assertEquals("12.5 MB", FormatUtils.formatSizeMb(13_107_200L))
  }

  @Test
  fun formatsResolutionAndHandlesMissing() {
    assertEquals("3024 × 4032", FormatUtils.formatResolution(3024, 4032))
    assertEquals("—", FormatUtils.formatResolution(0, 4032))
    assertEquals("—", FormatUtils.formatResolution(3024, 0))
  }

  @Test
  fun swapsDimensionsForRotatedExif() {
    assertEquals(4032 to 3024, FormatUtils.applyExifOrientation(3024, 4032, 90))
    assertEquals(4032 to 3024, FormatUtils.applyExifOrientation(3024, 4032, 270))
    assertEquals(3024 to 4032, FormatUtils.applyExifOrientation(3024, 4032, 180))
    assertEquals(3024 to 4032, FormatUtils.applyExifOrientation(3024, 4032, 0))
  }

  @Test
  fun resolvesFileTypesFromNameAndMime() {
    assertEquals("JPG", FormatUtils.resolveFileType("IMG_001.jpeg", "image/jpeg"))
    assertEquals("HEIC", FormatUtils.resolveFileType("photo.heic", "image/heic"))
    assertEquals("PNG", FormatUtils.resolveFileType("shot", "image/png"))
    assertEquals("OTHER", FormatUtils.resolveFileType("mystery", ""))
  }
}
