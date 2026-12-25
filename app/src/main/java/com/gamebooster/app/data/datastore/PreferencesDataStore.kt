package com.gamebooster.app.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gamebooster.app.domain.model.AppSettings
import com.gamebooster.app.domain.model.AppThemeStyle
import com.gamebooster.app.domain.model.GamingMode
import com.gamebooster.app.domain.model.HudConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.gameBoosterDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "game_booster_settings"
)

class PreferencesDataStore(private val context: Context) {

    private object Keys {
        val ACTIVE_MODE = stringPreferencesKey("active_mode")
        val DEFAULT_MODE = stringPreferencesKey("default_mode")
        val CUSTOM_REFRESH_MS = longPreferencesKey("custom_refresh_ms")
        val AUTO_ACTIVATE_HUD = booleanPreferencesKey("auto_activate_hud")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val SELECTED_SERVER_ID = stringPreferencesKey("selected_server_id")
        val AUTO_SELECT_SERVER = booleanPreferencesKey("auto_select_server")
        val THEME_STYLE = stringPreferencesKey("theme_style")

        val HUD_ENABLED = booleanPreferencesKey("hud_enabled")
        val HUD_COMPACT = booleanPreferencesKey("hud_compact")
        val HUD_HIDDEN_PILL = booleanPreferencesKey("hud_hidden_pill")
        val HUD_ALPHA = floatPreferencesKey("hud_alpha")
        val HUD_SCALE = floatPreferencesKey("hud_scale")
        val HUD_POS_X = intPreferencesKey("hud_pos_x")
        val HUD_POS_Y = intPreferencesKey("hud_pos_y")
        val HUD_SHOW_CPU = booleanPreferencesKey("hud_show_cpu")
        val HUD_SHOW_GPU = booleanPreferencesKey("hud_show_gpu")
        val HUD_SHOW_RAM = booleanPreferencesKey("hud_show_ram")
        val HUD_SHOW_BATTERY = booleanPreferencesKey("hud_show_battery")
        val HUD_SHOW_TEMP = booleanPreferencesKey("hud_show_temp")
        val HUD_SHOW_PING = booleanPreferencesKey("hud_show_ping")
    }

    val settingsFlow: Flow<AppSettings> = context.gameBoosterDataStore.data
        .catch { ex ->
            if (ex is IOException) emit(emptyPreferences()) else throw ex
        }
        .map { prefs -> prefs.toAppSettings() }

    suspend fun getSnapshot(): AppSettings = settingsFlow.first()

    suspend fun setActiveMode(mode: GamingMode) {
        context.gameBoosterDataStore.edit { it[Keys.ACTIVE_MODE] = mode.name }
    }

    suspend fun setDefaultMode(mode: GamingMode) {
        context.gameBoosterDataStore.edit { it[Keys.DEFAULT_MODE] = mode.name }
    }

    suspend fun setCustomRefreshRate(intervalMs: Long?) {
        context.gameBoosterDataStore.edit { prefs ->
            if (intervalMs == null) {
                prefs.remove(Keys.CUSTOM_REFRESH_MS)
            } else {
                prefs[Keys.CUSTOM_REFRESH_MS] = intervalMs
            }
        }
    }

    suspend fun setAutoActivateHudOnGameLaunch(enabled: Boolean) {
        context.gameBoosterDataStore.edit { it[Keys.AUTO_ACTIVATE_HUD] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.gameBoosterDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setSelectedTestServer(serverId: String) {
        context.gameBoosterDataStore.edit { it[Keys.SELECTED_SERVER_ID] = serverId }
    }

    suspend fun setAutoSelectServer(enabled: Boolean) {
        context.gameBoosterDataStore.edit { it[Keys.AUTO_SELECT_SERVER] = enabled }
    }

    suspend fun setThemeStyle(style: AppThemeStyle) {
        context.gameBoosterDataStore.edit { it[Keys.THEME_STYLE] = style.name }
    }

    suspend fun updateHudConfig(transform: (HudConfig) -> HudConfig) {
        context.gameBoosterDataStore.edit { prefs ->
            val current = prefs.toHudConfig()
            val updated = transform(current)
            prefs[Keys.HUD_ENABLED] = updated.enabled
            prefs[Keys.HUD_COMPACT] = updated.compactMode
            prefs[Keys.HUD_HIDDEN_PILL] = updated.hiddenToPill
            prefs[Keys.HUD_ALPHA] = updated.alpha.coerceIn(0.35f, 1.0f)
            prefs[Keys.HUD_SCALE] = updated.scale.coerceIn(0.75f, 1.5f)
            prefs[Keys.HUD_POS_X] = updated.positionX
            prefs[Keys.HUD_POS_Y] = updated.positionY
            prefs[Keys.HUD_SHOW_CPU] = updated.showCpu
            prefs[Keys.HUD_SHOW_GPU] = updated.showGpu
            prefs[Keys.HUD_SHOW_RAM] = updated.showRam
            prefs[Keys.HUD_SHOW_BATTERY] = updated.showBattery
            prefs[Keys.HUD_SHOW_TEMP] = updated.showTemperature
            prefs[Keys.HUD_SHOW_PING] = updated.showPing
        }
    }

    private fun Preferences.toHudConfig(): HudConfig = HudConfig(
        enabled = this[Keys.HUD_ENABLED] ?: false,
        compactMode = this[Keys.HUD_COMPACT] ?: true,
        hiddenToPill = this[Keys.HUD_HIDDEN_PILL] ?: false,
        alpha = this[Keys.HUD_ALPHA] ?: 0.88f,
        scale = this[Keys.HUD_SCALE] ?: 1.0f,
        positionX = this[Keys.HUD_POS_X] ?: 24,
        positionY = this[Keys.HUD_POS_Y] ?: 180,
        showCpu = this[Keys.HUD_SHOW_CPU] ?: true,
        showGpu = this[Keys.HUD_SHOW_GPU] ?: false,
        showRam = this[Keys.HUD_SHOW_RAM] ?: true,
        showBattery = this[Keys.HUD_SHOW_BATTERY] ?: true,
        showTemperature = this[Keys.HUD_SHOW_TEMP] ?: true,
        showPing = this[Keys.HUD_SHOW_PING] ?: true
    )

    private fun Preferences.toAppSettings(): AppSettings {
        val defaultMode = GamingMode.fromName(this[Keys.DEFAULT_MODE])
        return AppSettings(
            activeMode = GamingMode.fromName(this[Keys.ACTIVE_MODE] ?: defaultMode.name),
            defaultMode = defaultMode,
            customRefreshRateMs = this[Keys.CUSTOM_REFRESH_MS],
            autoActivateHudOnGameLaunch = this[Keys.AUTO_ACTIVATE_HUD] ?: true,
            notificationsEnabled = this[Keys.NOTIFICATIONS_ENABLED] ?: true,
            selectedTestServerId = this[Keys.SELECTED_SERVER_ID] ?: "cloudflare",
            autoSelectLowestLatencyServer = this[Keys.AUTO_SELECT_SERVER] ?: true,
            themeStyle = AppThemeStyle.fromName(this[Keys.THEME_STYLE]),
            hudConfig = this.toHudConfig()
        )
    }
}
