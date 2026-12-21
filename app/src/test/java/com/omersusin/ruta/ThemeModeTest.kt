package com.omersusin.ruta

import com.omersusin.ruta.data.RUTA_THEME_MODES
import com.omersusin.ruta.data.RutaThemeChoice
import com.omersusin.ruta.data.resolveThemeChoice
import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeModeTest {
    @Test
    fun amoledIsPureBlackDarkMode() {
        assertEquals(
            RutaThemeChoice(dark = true, amoled = true),
            resolveThemeChoice("amoled", systemDark = false),
        )
    }

    @Test
    fun darkAndLightIgnoreSystem() {
        assertEquals(
            RutaThemeChoice(dark = true, amoled = false),
            resolveThemeChoice("dark", systemDark = false),
        )
        assertEquals(
            RutaThemeChoice(dark = false, amoled = false),
            resolveThemeChoice("light", systemDark = true),
        )
    }

    @Test
    fun systemFollowsDeviceWithoutAmoled() {
        assertEquals(
            RutaThemeChoice(dark = true, amoled = false),
            resolveThemeChoice("system", systemDark = true),
        )
        assertEquals(
            RutaThemeChoice(dark = false, amoled = false),
            resolveThemeChoice("system", systemDark = false),
        )
        assertEquals(
            RutaThemeChoice(dark = false, amoled = false),
            resolveThemeChoice("bogus", systemDark = false),
        )
    }

    @Test
    fun allPersistedModesAreRecognised() {
        assertEquals(setOf("system", "light", "dark", "amoled"), RUTA_THEME_MODES)
    }
}
