package com.payent.delivery.core.security

import android.content.Context
import android.content.SharedPreferences
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "payent_delivery_session")

interface SessionManager {
    val authTokenFlow: Flow<String?>
    val refreshTokenFlow: Flow<String?>
    val partnerIdFlow: Flow<String?>
    val partnerNameFlow: Flow<String?>
    val partnerEmailFlow: Flow<String?>
    val partnerPhoneFlow: Flow<String?>
    val partnerAddressFlow: Flow<String?>
    val partnerPincodeFlow: Flow<String?>
    val isOnlineStatusFlow: Flow<Boolean>
    val themeModeFlow: Flow<String>
    val languageCodeFlow: Flow<String>
    val orderUpdatesEnabledFlow: Flow<Boolean>
    val orderAlertSoundEnabledFlow: Flow<Boolean>
    val orderAlertVibrationEnabledFlow: Flow<Boolean>

    fun getAuthTokenSync(): String?
    fun getRefreshTokenSync(): String?
    suspend fun saveAuthToken(token: String)
    suspend fun saveRefreshToken(token: String)
    suspend fun savePartnerSession(
        partnerId: String,
        partnerName: String,
        token: String,
        refreshToken: String? = null,
        email: String? = null,
        phone: String? = null
    )
    suspend fun savePartnerProfileDetails(
        name: String,
        email: String?,
        phone: String,
        address: String?,
        pincode: String?
    ) {}
    fun saveMpin(phone: String, mpin: String) {}
    fun getMpinPhoneSync(): String? = null
    fun verifyMpinSync(phone: String, mpin: String): Boolean = false
    suspend fun saveOnlineStatus(isOnline: Boolean)
    suspend fun saveThemeMode(mode: String)
    suspend fun saveLanguageCode(code: String)
    suspend fun saveOrderUpdatesEnabled(enabled: Boolean)
    suspend fun saveOrderAlertSoundEnabled(enabled: Boolean)
    suspend fun saveOrderAlertVibrationEnabled(enabled: Boolean)
    suspend fun clearSession()
}

class EncryptedSessionManager(private val context: Context) : SessionManager {

    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val encryptedPrefs: SharedPreferences = try {
        EncryptedSharedPreferences.create(
            context,
            "payent_secure_tokens",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (_: Exception) {
        context.getSharedPreferences("payent_secure_tokens_fallback", Context.MODE_PRIVATE)
    }

    private val _tokenFlow = MutableStateFlow(encryptedPrefs.getString(KEY_TOKEN, null))
    override val authTokenFlow: Flow<String?> = _tokenFlow.asStateFlow()

    private val _refreshTokenFlow = MutableStateFlow(encryptedPrefs.getString(KEY_REFRESH_TOKEN, null))
    override val refreshTokenFlow: Flow<String?> = _refreshTokenFlow.asStateFlow()

    companion object {
        private const val KEY_TOKEN = "secure_auth_token"
        private const val KEY_REFRESH_TOKEN = "secure_refresh_token"
        private const val KEY_MPIN_PHONE = "secure_mpin_phone"
        private const val KEY_MPIN_VALUE = "secure_mpin_value"
        private val KEY_PARTNER_ID = stringPreferencesKey("partner_id")
        private val KEY_PARTNER_NAME = stringPreferencesKey("partner_name")
        private val KEY_PARTNER_EMAIL = stringPreferencesKey("partner_email")
        private val KEY_PARTNER_PHONE = stringPreferencesKey("partner_phone")
        private val KEY_PARTNER_ADDRESS = stringPreferencesKey("partner_address")
        private val KEY_PARTNER_PINCODE = stringPreferencesKey("partner_pincode")
        private val KEY_IS_ONLINE = booleanPreferencesKey("is_online_status")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_LANGUAGE_CODE = stringPreferencesKey("language_code")
        private val KEY_ORDER_UPDATES_ENABLED = booleanPreferencesKey("order_updates_enabled")
        private val KEY_ORDER_ALERT_SOUND_ENABLED = booleanPreferencesKey("order_alert_sound_enabled")
        private val KEY_ORDER_ALERT_VIBRATION_ENABLED = booleanPreferencesKey("order_alert_vibration_enabled")
    }

    override val partnerIdFlow: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[KEY_PARTNER_ID]
    }

    override val partnerNameFlow: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[KEY_PARTNER_NAME]
    }

    override val partnerEmailFlow: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[KEY_PARTNER_EMAIL]
    }

    override val partnerPhoneFlow: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[KEY_PARTNER_PHONE]
    }

    override val partnerAddressFlow: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[KEY_PARTNER_ADDRESS]
    }

    override val partnerPincodeFlow: Flow<String?> = context.dataStore.data.map { preferences ->
        preferences[KEY_PARTNER_PINCODE]
    }

    override val isOnlineStatusFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_IS_ONLINE] ?: false
    }

    override val themeModeFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_THEME_MODE] ?: "DARK"
    }

    override val languageCodeFlow: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[KEY_LANGUAGE_CODE] ?: "en"
    }

    override val orderUpdatesEnabledFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_ORDER_UPDATES_ENABLED] ?: true
    }

    override val orderAlertSoundEnabledFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_ORDER_ALERT_SOUND_ENABLED] ?: true
    }

    override val orderAlertVibrationEnabledFlow: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[KEY_ORDER_ALERT_VIBRATION_ENABLED] ?: true
    }

    override fun getAuthTokenSync(): String? {
        return encryptedPrefs.getString(KEY_TOKEN, null)
    }

    override fun getRefreshTokenSync(): String? {
        return encryptedPrefs.getString(KEY_REFRESH_TOKEN, null)
    }

    override suspend fun saveAuthToken(token: String) {
        encryptedPrefs.edit().putString(KEY_TOKEN, token).apply()
        _tokenFlow.value = token
    }

    override suspend fun saveRefreshToken(token: String) {
        encryptedPrefs.edit().putString(KEY_REFRESH_TOKEN, token).apply()
        _refreshTokenFlow.value = token
    }

    override suspend fun savePartnerSession(
        partnerId: String,
        partnerName: String,
        token: String,
        refreshToken: String?,
        email: String?,
        phone: String?
    ) {
        val editor = encryptedPrefs.edit().putString(KEY_TOKEN, token)
        if (refreshToken != null) {
            editor.putString(KEY_REFRESH_TOKEN, refreshToken)
            _refreshTokenFlow.value = refreshToken
        }
        editor.apply()
        _tokenFlow.value = token

        context.dataStore.edit { preferences ->
            preferences[KEY_PARTNER_ID] = partnerId
            preferences[KEY_PARTNER_NAME] = partnerName
            if (email != null) {
                preferences[KEY_PARTNER_EMAIL] = email
            }
            if (phone != null) {
                preferences[KEY_PARTNER_PHONE] = phone
            }
        }
    }

    override suspend fun savePartnerProfileDetails(
        name: String,
        email: String?,
        phone: String,
        address: String?,
        pincode: String?
    ) {
        context.dataStore.edit { preferences ->
            if (name.isNotBlank()) preferences[KEY_PARTNER_NAME] = name
            if (!email.isNullOrBlank()) preferences[KEY_PARTNER_EMAIL] = email else preferences.remove(KEY_PARTNER_EMAIL)
            if (phone.isNotBlank()) preferences[KEY_PARTNER_PHONE] = phone
            if (!address.isNullOrBlank()) preferences[KEY_PARTNER_ADDRESS] = address else preferences.remove(KEY_PARTNER_ADDRESS)
            if (!pincode.isNullOrBlank()) preferences[KEY_PARTNER_PINCODE] = pincode else preferences.remove(KEY_PARTNER_PINCODE)
        }
    }

    private fun normalizePhone10(phone: String): String {
        val digits = phone.filter { it.isDigit() }
        return if (digits.length > 10) digits.takeLast(10) else digits
    }

    override fun saveMpin(phone: String, mpin: String) {
        encryptedPrefs.edit()
            .putString(KEY_MPIN_PHONE, normalizePhone10(phone))
            .putString(KEY_MPIN_VALUE, mpin.trim())
            .apply()
    }

    override fun getMpinPhoneSync(): String? {
        return encryptedPrefs.getString(KEY_MPIN_PHONE, null)
    }

    override fun verifyMpinSync(phone: String, mpin: String): Boolean {
        val savedPhone = encryptedPrefs.getString(KEY_MPIN_PHONE, null) ?: return false
        val savedMpin = encryptedPrefs.getString(KEY_MPIN_VALUE, null) ?: return false
        return normalizePhone10(phone) == savedPhone && mpin.trim() == savedMpin
    }

    override suspend fun saveOnlineStatus(isOnline: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_IS_ONLINE] = isOnline
        }
    }

    override suspend fun saveThemeMode(mode: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_THEME_MODE] = mode
        }
    }

    override suspend fun saveLanguageCode(code: String) {
        context.dataStore.edit { preferences ->
            preferences[KEY_LANGUAGE_CODE] = code
        }
    }

    override suspend fun saveOrderUpdatesEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_ORDER_UPDATES_ENABLED] = enabled
        }
    }

    override suspend fun saveOrderAlertSoundEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_ORDER_ALERT_SOUND_ENABLED] = enabled
        }
    }

    override suspend fun saveOrderAlertVibrationEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[KEY_ORDER_ALERT_VIBRATION_ENABLED] = enabled
        }
    }

    override suspend fun clearSession() {
        val savedMpinPhone = encryptedPrefs.getString(KEY_MPIN_PHONE, null)
        val savedMpinValue = encryptedPrefs.getString(KEY_MPIN_VALUE, null)
        encryptedPrefs.edit().clear().apply()
        if (savedMpinPhone != null && savedMpinValue != null) {
            encryptedPrefs.edit()
                .putString(KEY_MPIN_PHONE, savedMpinPhone)
                .putString(KEY_MPIN_VALUE, savedMpinValue)
                .apply()
        }
        _tokenFlow.value = null
        _refreshTokenFlow.value = null
        context.dataStore.edit { preferences ->
            preferences.remove(KEY_PARTNER_ID)
            preferences.remove(KEY_PARTNER_NAME)
            preferences.remove(KEY_PARTNER_EMAIL)
            preferences.remove(KEY_PARTNER_PHONE)
            preferences.remove(KEY_IS_ONLINE)
        }
    }
}
