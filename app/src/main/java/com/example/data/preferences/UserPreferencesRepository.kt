package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.MeasurementUnit
import com.example.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "stitchpro_prefs")

data class BusinessPreferences(
    val businessName: String = "StitchPro Atelier",
    val businessPhone: String = "",
    val businessAddress: String = "",
    val businessLogoPath: String = "",
    val currencySymbol: String = "₦",
    val currencyCode: String = "NGN",
    val defaultMeasurementUnit: MeasurementUnit = MeasurementUnit.INCHES,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val notificationsEnabled: Boolean = true,
    val reminderDaysBefore: Int = 1
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val BUSINESS_NAME = stringPreferencesKey("business_name")
        val BUSINESS_PHONE = stringPreferencesKey("business_phone")
        val BUSINESS_ADDRESS = stringPreferencesKey("business_address")
        val BUSINESS_LOGO_PATH = stringPreferencesKey("business_logo_path")
        val CURRENCY_SYMBOL = stringPreferencesKey("currency_symbol")
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val DEFAULT_MEASUREMENT_UNIT = stringPreferencesKey("default_measurement_unit")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val REMINDER_DAYS_BEFORE = intPreferencesKey("reminder_days_before")
    }

    val preferencesFlow: Flow<BusinessPreferences> = context.dataStore.data.map { prefs ->
        BusinessPreferences(
            businessName = prefs[Keys.BUSINESS_NAME] ?: "StitchPro Atelier",
            businessPhone = prefs[Keys.BUSINESS_PHONE] ?: "",
            businessAddress = prefs[Keys.BUSINESS_ADDRESS] ?: "",
            businessLogoPath = prefs[Keys.BUSINESS_LOGO_PATH] ?: "",
            currencySymbol = prefs[Keys.CURRENCY_SYMBOL] ?: "₦",
            currencyCode = prefs[Keys.CURRENCY_CODE] ?: "NGN",
            defaultMeasurementUnit = MeasurementUnit.fromCode(prefs[Keys.DEFAULT_MEASUREMENT_UNIT]),
            themeMode = ThemeMode.fromCode(prefs[Keys.THEME_MODE]),
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            reminderDaysBefore = prefs[Keys.REMINDER_DAYS_BEFORE] ?: 1
        )
    }

    suspend fun getPreferencesOnce(): BusinessPreferences = preferencesFlow.first()

    suspend fun updateBusinessProfile(
        name: String,
        phone: String,
        address: String,
        logoPath: String
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BUSINESS_NAME] = name.ifBlank { "StitchPro Atelier" }
            prefs[Keys.BUSINESS_PHONE] = phone
            prefs[Keys.BUSINESS_ADDRESS] = address
            prefs[Keys.BUSINESS_LOGO_PATH] = logoPath
        }
    }

    suspend fun updateCurrency(symbol: String, code: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.CURRENCY_SYMBOL] = symbol
            prefs[Keys.CURRENCY_CODE] = code
        }
    }

    suspend fun updateDefaultUnit(unit: MeasurementUnit) {
        context.dataStore.edit { prefs ->
            prefs[Keys.DEFAULT_MEASUREMENT_UNIT] = unit.code
        }
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.dataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.code
        }
    }

    suspend fun updateNotificationSettings(enabled: Boolean, daysBefore: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.NOTIFICATIONS_ENABLED] = enabled
            prefs[Keys.REMINDER_DAYS_BEFORE] = daysBefore.coerceIn(0, 7)
        }
    }

    suspend fun restorePreferences(prefsModel: BusinessPreferences) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BUSINESS_NAME] = prefsModel.businessName
            prefs[Keys.BUSINESS_PHONE] = prefsModel.businessPhone
            prefs[Keys.BUSINESS_ADDRESS] = prefsModel.businessAddress
            prefs[Keys.BUSINESS_LOGO_PATH] = prefsModel.businessLogoPath
            prefs[Keys.CURRENCY_SYMBOL] = prefsModel.currencySymbol
            prefs[Keys.CURRENCY_CODE] = prefsModel.currencyCode
            prefs[Keys.DEFAULT_MEASUREMENT_UNIT] = prefsModel.defaultMeasurementUnit.code
            prefs[Keys.THEME_MODE] = prefsModel.themeMode.code
            prefs[Keys.NOTIFICATIONS_ENABLED] = prefsModel.notificationsEnabled
            prefs[Keys.REMINDER_DAYS_BEFORE] = prefsModel.reminderDaysBefore
        }
    }
}
