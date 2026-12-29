package com.jeysi.sweep.data.updater

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SemVerTest {
  @Test
  fun parsesStandardAndPrefixedTags() {
    assertEquals(SemVer(1, 0, 0), SemVer.parse("v1.0.0"))
    assertEquals(SemVer(2, 14, 3), SemVer.parse("2.14.3"))
    assertEquals(SemVer(1, 2, 0), SemVer.parse("V1.2"))
    assertEquals(SemVer(3, 0, 1), SemVer.parse("v3.0.1-beta.1"))
  }

  @Test
  fun comparesVersionsCorrectly() {
    assertTrue(SemVer(1, 0, 1) > SemVer(1, 0, 0))
    assertTrue(SemVer(1, 1, 0) > SemVer(1, 0, 9))
    assertTrue(SemVer(2, 0, 0) > SemVer(1, 99, 99))
    assertEquals(0, SemVer(1, 2, 3).compareTo(SemVer(1, 2, 3)))
  }

  @Test
  fun rejectsInvalidStrings() {
    assertNull(SemVer.parse(""))
    assertNull(SemVer.parse("abc"))
    assertNull(SemVer.parse("1.2.3.4"))
    assertNull(SemVer.parse("-1.0.0"))
  }
}
