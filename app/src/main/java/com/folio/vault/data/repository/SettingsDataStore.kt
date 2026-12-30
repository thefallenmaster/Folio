package com.folio.vault.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.folio.vault.data.local.SortDirection
import com.folio.vault.data.local.SortField
import com.folio.vault.data.local.ThemeMode
import com.folio.vault.data.local.ViewMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.folioDataStore: DataStore<Preferences> by preferencesDataStore(name = "folio_prefs")

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val defaultViewMode: ViewMode = ViewMode.GRID,
    val sortField: SortField = SortField.NAME,
    val sortDirection: SortDirection = SortDirection.ASCENDING,
    val hideInAppSwitcher: Boolean = false,
    val appLockEnabled: Boolean = false
)

class SettingsDataStore(
    private val context: Context
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_VIEW_MODE = stringPreferencesKey("default_view_mode")
        val SORT_FIELD = stringPreferencesKey("sort_field")
        val SORT_DIRECTION = stringPreferencesKey("sort_direction")
        val HIDE_IN_APP_SWITCHER = booleanPreferencesKey("hide_in_app_switcher")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
    }

    val settingsFlow: Flow<AppSettings> = context.folioDataStore.data.map { prefs ->
        AppSettings(
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            defaultViewMode = prefs[Keys.DEFAULT_VIEW_MODE]
                ?.let { runCatching { ViewMode.valueOf(it) }.getOrNull() }
                ?: ViewMode.GRID,
            sortField = prefs[Keys.SORT_FIELD]
                ?.let { runCatching { SortField.valueOf(it) }.getOrNull() }
                ?: SortField.NAME,
            sortDirection = prefs[Keys.SORT_DIRECTION]
                ?.let { runCatching { SortDirection.valueOf(it) }.getOrNull() }
                ?: SortDirection.ASCENDING,
            hideInAppSwitcher = prefs[Keys.HIDE_IN_APP_SWITCHER] ?: false,
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.folioDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDefaultViewMode(mode: ViewMode) {
        context.folioDataStore.edit { it[Keys.DEFAULT_VIEW_MODE] = mode.name }
    }

    suspend fun setSort(field: SortField, direction: SortDirection) {
        context.folioDataStore.edit { prefs ->
            prefs[Keys.SORT_FIELD] = field.name
            prefs[Keys.SORT_DIRECTION] = direction.name
        }
    }

    suspend fun setHideInAppSwitcher(enabled: Boolean) {
        context.folioDataStore.edit { it[Keys.HIDE_IN_APP_SWITCHER] = enabled }
    }

    suspend fun setAppLockEnabled(enabled: Boolean) {
        context.folioDataStore.edit { it[Keys.APP_LOCK_ENABLED] = enabled }
    }
}
