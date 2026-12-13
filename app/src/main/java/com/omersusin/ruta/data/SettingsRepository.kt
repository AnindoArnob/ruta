package com.omersusin.ruta.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

// Single DataStore instance per process (delegate must live at top level).
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ruta_settings",
)

/**
 * User settings with product defaults (goal 10.000, metric, 0,74 m stride).
 * Height/weight start unset (0) until the user enters them in Settings;
 * weight drives the kcal estimate, height drives the suggested stride.
 */
data class RutaSettings(
    val goalSteps: Int = 10_000,
    val useKm: Boolean = true,
    val strideMeters: Float = 0.74f,
    val trackingEnabled: Boolean = true,
    val heightCm: Int = 0,
    val weightKg: Float = 0f,
)

class SettingsRepository(context: Context) {

    private val dataStore = context.applicationContext.settingsDataStore

    val settings: Flow<RutaSettings> = dataStore.data
        .catch { exception ->
            // Corrupted/unavailable store must never break the app shell.
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs ->
            RutaSettings(
                goalSteps = prefs[Keys.GOAL_STEPS] ?: RutaSettings().goalSteps,
                useKm = prefs[Keys.USE_KM] ?: true,
                strideMeters = prefs[Keys.STRIDE_METERS] ?: RutaSettings().strideMeters,
                trackingEnabled = prefs[Keys.TRACKING_ENABLED] ?: true,
                heightCm = prefs[Keys.HEIGHT_CM] ?: 0,
                weightKg = prefs[Keys.WEIGHT_KG] ?: 0f,
            )
        }

    suspend fun setGoalSteps(goalSteps: Int) {
        dataStore.edit { it[Keys.GOAL_STEPS] = goalSteps.coerceIn(1_000, 30_000) }
    }

    suspend fun setUseKm(useKm: Boolean) {
        dataStore.edit { it[Keys.USE_KM] = useKm }
    }

    suspend fun setStrideMeters(strideMeters: Float) {
        dataStore.edit { it[Keys.STRIDE_METERS] = strideMeters.coerceIn(0.50f, 1.10f) }
    }

    suspend fun setTrackingEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.TRACKING_ENABLED] = enabled }
    }

    suspend fun setHeightCm(heightCm: Int) {
        dataStore.edit { it[Keys.HEIGHT_CM] = heightCm.coerceIn(0, 230) }
    }

    suspend fun setWeightKg(weightKg: Float) {
        dataStore.edit { it[Keys.WEIGHT_KG] = weightKg.coerceIn(0f, 300f) }
    }

    private object Keys {
        val GOAL_STEPS = intPreferencesKey("goal_steps")
        val USE_KM = booleanPreferencesKey("use_km")
        val STRIDE_METERS = floatPreferencesKey("stride_meters")
        val TRACKING_ENABLED = booleanPreferencesKey("tracking_enabled")
        val HEIGHT_CM = intPreferencesKey("height_cm")
        val WEIGHT_KG = floatPreferencesKey("weight_kg")
    }
}
