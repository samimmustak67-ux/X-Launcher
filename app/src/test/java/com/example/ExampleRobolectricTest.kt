package com.example

import com.example.data.model.LauncherConsoleMode
import com.example.data.model.LauncherCustomizationSettings
import com.example.data.model.LiveWallpaperType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ExampleRobolectricTest {

  @Test
  fun `verify console mode properties`() {
    val ps5 = LauncherConsoleMode.PS5
    assertEquals("PlayStation 5", ps5.displayName)
    assertNotNull(ps5.accentColor)

    val pad = LauncherConsoleMode.PAD
    assertEquals("Pad Dashboard", pad.displayName)

    val switchMode = LauncherConsoleMode.SWITCH
    assertEquals("Nintendo Switch", switchMode.displayName)

    val xbox = LauncherConsoleMode.XBOX
    assertEquals("Xbox Series X", xbox.displayName)
  }

  @Test
  fun `verify customization settings json export and import round trip`() {
    val original = LauncherCustomizationSettings(
      lastConsoleMode = LauncherConsoleMode.PAD,
      liveWallpaperType = LiveWallpaperType.STARFIELD,
      use24HourClock = true,
      reduceMotion = true
    )
    val json = original.toExportJson()
    val restored = LauncherCustomizationSettings.fromImportJson(json)
    assertNotNull(restored)
    assertEquals(LauncherConsoleMode.PAD, restored?.lastConsoleMode)
    assertEquals(LiveWallpaperType.STARFIELD, restored?.liveWallpaperType)
    assertEquals(true, restored?.use24HourClock)
    assertEquals(true, restored?.reduceMotion)
  }
}
