package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.hisabDataStore: DataStore<Preferences> by preferencesDataStore(name = "hisab_prefs")

class ThemePreferences(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_BUDGET = doublePreferencesKey("default_budget")
        val FAMILY_ID = stringPreferencesKey("family_id")
        val LAST_SYNCED_AT = longPreferencesKey("last_synced_at")
    }

    val themePreference: Flow<ThemePreference> = context.hisabDataStore.data.map { prefs ->
        ThemePreference.fromId(prefs[Keys.THEME_MODE] ?: ThemePreference.LIGHT.id)
    }

    val defaultBudget: Flow<Double> = context.hisabDataStore.data.map { prefs ->
        prefs[Keys.DEFAULT_BUDGET] ?: 40000.0
    }

    val familyId: Flow<String?> = context.hisabDataStore.data.map { prefs ->
        prefs[Keys.FAMILY_ID]?.takeIf { it.isNotBlank() }
    }

    val lastSyncedAt: Flow<Long?> = context.hisabDataStore.data.map { prefs ->
        prefs[Keys.LAST_SYNCED_AT]?.takeIf { it > 0L }
    }

    suspend fun setThemePreference(preference: ThemePreference) {
        context.hisabDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = preference.id
        }
    }

    suspend fun setDefaultBudget(amount: Double) {
        context.hisabDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_BUDGET] = amount.coerceAtLeast(0.0)
        }
    }

    suspend fun setFamilyId(familyId: String?) {
        context.hisabDataStore.edit { prefs ->
            if (familyId.isNullOrBlank()) {
                prefs.remove(Keys.FAMILY_ID)
            } else {
                prefs[Keys.FAMILY_ID] = familyId.trim().uppercase()
            }
        }
    }

    suspend fun setLastSyncedAt(millis: Long) {
        context.hisabDataStore.edit { prefs ->
            prefs[Keys.LAST_SYNCED_AT] = millis
        }
    }

    suspend fun clearFamilySync() {
        context.hisabDataStore.edit { prefs ->
            prefs.remove(Keys.FAMILY_ID)
            prefs.remove(Keys.LAST_SYNCED_AT)
        }
    }
}
