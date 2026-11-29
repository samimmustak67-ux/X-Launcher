package com.example

import com.example.data.model.LauncherConsoleMode
import com.example.data.model.LauncherCustomizationSettings
import com.example.data.model.LiveWallpaperType
import com.example.data.repository.WallpaperRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

  @Test
  fun `verify all 6 console modes defined`() {
    val modes = LauncherConsoleMode.values()
    assertEquals(6, modes.size)
    assertTrue(modes.any { it == LauncherConsoleMode.PS5 })
    assertTrue(modes.any { it == LauncherConsoleMode.PAD })
    assertTrue(modes.any { it == LauncherConsoleMode.XBOX })
    assertTrue(modes.any { it == LauncherConsoleMode.SWITCH })
    assertTrue(modes.any { it == LauncherConsoleMode.MACOS })
    assertTrue(modes.any { it == LauncherConsoleMode.PC })
  }

  @Test
  fun `verify live wallpapers and default presets available`() {
    val presets = WallpaperRepository.DEFAULT_PRESETS
    assertTrue(presets.isNotEmpty())
    assertEquals("ps5_cosmic", presets.first().id)

    val liveTypes = LiveWallpaperType.values()
    assertEquals(6, liveTypes.size)
    assertTrue(liveTypes.contains(LiveWallpaperType.AURORA))
    assertTrue(liveTypes.contains(LiveWallpaperType.STARFIELD))
    assertTrue(liveTypes.contains(LiveWallpaperType.RAIN_GLASS))
    assertTrue(liveTypes.contains(LiveWallpaperType.BOKEH))
    assertTrue(liveTypes.contains(LiveWallpaperType.GRADIENT_MESH))
  }

  @Test
  fun `verify customization settings defaults and per mode lookup`() {
    val settings = LauncherCustomizationSettings(
      lastConsoleMode = LauncherConsoleMode.PAD,
      liveWallpaperType = LiveWallpaperType.STARFIELD,
      use24HourClock = true,
      reduceMotion = true
    )
    assertEquals(LauncherConsoleMode.PAD, settings.lastConsoleMode)
    assertEquals(LiveWallpaperType.STARFIELD, settings.liveWallpaperType)
    assertEquals(true, settings.use24HourClock)
    assertEquals(true, settings.reduceMotion)
    assertEquals("pad", settings.modeConfigFor(LauncherConsoleMode.PAD).modeId)
  }
}
