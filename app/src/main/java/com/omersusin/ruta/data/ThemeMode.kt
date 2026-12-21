package com.omersusin.ruta.data

/** Resolved theme choice: dark surfaces on/off, AMOLED true-black on/off. */
data class RutaThemeChoice(val dark: Boolean, val amoled: Boolean)

/** Theme modes persisted by SettingsRepository. */
val RUTA_THEME_MODES = setOf("system", "light", "dark", "amoled")

/**
 * Maps the stored theme mode to the flags RutaTheme takes. AMOLED is a
 * pure-black variant of dark mode and never applies to the light theme.
 */
fun resolveThemeChoice(mode: String, systemDark: Boolean): RutaThemeChoice = when (mode) {
    "dark" -> RutaThemeChoice(dark = true, amoled = false)
    "amoled" -> RutaThemeChoice(dark = true, amoled = true)
    "light" -> RutaThemeChoice(dark = false, amoled = false)
    else -> RutaThemeChoice(dark = systemDark, amoled = false)
}
