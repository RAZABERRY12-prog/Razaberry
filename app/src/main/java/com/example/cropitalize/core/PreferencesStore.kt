package com.example.cropitalize.core

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.cropitalize.data.model.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.cropitalizeDataStore by preferencesDataStore(name = "cropitalize_prefs")

data class AppPreferences(
    val onboardingCompleted: Boolean = false,
    val darkThemeEnabled: Boolean = false,
    val demoModeEnabled: Boolean = false,
    val demoRole: UserRole = UserRole.INVESTOR
)

class PreferencesStore(context: Context) {
    private val store = context.applicationContext.cropitalizeDataStore

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val DEMO_MODE = booleanPreferencesKey("demo_mode")
        val DEMO_ROLE = stringPreferencesKey("demo_role")
    }

    val preferencesFlow: Flow<AppPreferences> = store.data.map { prefs ->
        AppPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            darkThemeEnabled = prefs[Keys.DARK_THEME] ?: false,
            demoModeEnabled = prefs[Keys.DEMO_MODE] ?: false,
            demoRole = UserRole.fromWire(prefs[Keys.DEMO_ROLE] ?: UserRole.INVESTOR.wire)
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        store.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setDarkThemeEnabled(enabled: Boolean) {
        store.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setDemoMode(enabled: Boolean, role: UserRole = UserRole.INVESTOR) {
        store.edit {
            it[Keys.DEMO_MODE] = enabled
            it[Keys.DEMO_ROLE] = role.wire
        }
    }

    suspend fun setDemoRole(role: UserRole) {
        store.edit { it[Keys.DEMO_ROLE] = role.wire }
    }
}
