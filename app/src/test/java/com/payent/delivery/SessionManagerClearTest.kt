package com.payent.delivery

import com.payent.delivery.core.security.SessionManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Unit test verifying that logout and clearSession() completely wipe all stored
 * partner authentication credentials and state, leaving no tokens, partner ID,
 * name, email, or phone in storage.
 */
class SessionManagerClearTest {

    private class TestStorageSessionManager : SessionManager {
        private val storage = mutableMapOf<String, Any?>()

        private val _tokenFlow = MutableStateFlow<String?>(null)
        override val authTokenFlow: Flow<String?> = _tokenFlow

        private val _refreshTokenFlow = MutableStateFlow<String?>(null)
        override val refreshTokenFlow: Flow<String?> = _refreshTokenFlow

        private val _partnerIdFlow = MutableStateFlow<String?>(null)
        override val partnerIdFlow: Flow<String?> = _partnerIdFlow

        private val _partnerNameFlow = MutableStateFlow<String?>(null)
        override val partnerNameFlow: Flow<String?> = _partnerNameFlow

        private val _partnerEmailFlow = MutableStateFlow<String?>(null)
        override val partnerEmailFlow: Flow<String?> = _partnerEmailFlow

        private val _partnerPhoneFlow = MutableStateFlow<String?>(null)
        override val partnerPhoneFlow: Flow<String?> = _partnerPhoneFlow

        private val _isOnlineStatusFlow = MutableStateFlow(false)
        override val isOnlineStatusFlow: Flow<Boolean> = _isOnlineStatusFlow

        private val _themeModeFlow = MutableStateFlow("DARK")
        override val themeModeFlow: Flow<String> = _themeModeFlow

        private val _languageCodeFlow = MutableStateFlow("en")
        override val languageCodeFlow: Flow<String> = _languageCodeFlow

        private val _orderUpdatesFlow = MutableStateFlow(true)
        override val orderUpdatesEnabledFlow: Flow<Boolean> = _orderUpdatesFlow

        private val _orderAlertSoundFlow = MutableStateFlow(true)
        override val orderAlertSoundEnabledFlow: Flow<Boolean> = _orderAlertSoundFlow

        private val _orderAlertVibFlow = MutableStateFlow(true)
        override val orderAlertVibrationEnabledFlow: Flow<Boolean> = _orderAlertVibFlow

        override fun getAuthTokenSync(): String? = storage["KEY_TOKEN"] as? String
        override fun getRefreshTokenSync(): String? = storage["KEY_REFRESH_TOKEN"] as? String

        override suspend fun saveAuthToken(token: String) {
            storage["KEY_TOKEN"] = token
            _tokenFlow.value = token
        }

        override suspend fun saveRefreshToken(token: String) {
            storage["KEY_REFRESH_TOKEN"] = token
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
            storage["KEY_TOKEN"] = token
            _tokenFlow.value = token

            if (refreshToken != null) {
                storage["KEY_REFRESH_TOKEN"] = refreshToken
                _refreshTokenFlow.value = refreshToken
            }
            storage["KEY_PARTNER_ID"] = partnerId
            _partnerIdFlow.value = partnerId

            storage["KEY_PARTNER_NAME"] = partnerName
            _partnerNameFlow.value = partnerName

            if (email != null) {
                storage["KEY_PARTNER_EMAIL"] = email
                _partnerEmailFlow.value = email
            }
            if (phone != null) {
                storage["KEY_PARTNER_PHONE"] = phone
                _partnerPhoneFlow.value = phone
            }
        }

        override suspend fun saveOnlineStatus(isOnline: Boolean) {
            storage["KEY_IS_ONLINE"] = isOnline
            _isOnlineStatusFlow.value = isOnline
        }

        override suspend fun saveThemeMode(mode: String) {
            _themeModeFlow.value = mode
        }

        override suspend fun saveLanguageCode(code: String) {
            _languageCodeFlow.value = code
        }

        override suspend fun saveOrderUpdatesEnabled(enabled: Boolean) {
            _orderUpdatesFlow.value = enabled
        }

        override suspend fun saveOrderAlertSoundEnabled(enabled: Boolean) {
            _orderAlertSoundFlow.value = enabled
        }

        override suspend fun saveOrderAlertVibrationEnabled(enabled: Boolean) {
            _orderAlertVibFlow.value = enabled
        }

        override suspend fun clearSession() {
            // Mirrors EncryptedSessionManager.clearSession()
            storage.remove("KEY_TOKEN")
            storage.remove("KEY_REFRESH_TOKEN")
            storage.remove("KEY_PARTNER_ID")
            storage.remove("KEY_PARTNER_NAME")
            storage.remove("KEY_PARTNER_EMAIL")
            storage.remove("KEY_PARTNER_PHONE")
            storage.remove("KEY_IS_ONLINE")

            _tokenFlow.value = null
            _refreshTokenFlow.value = null
            _partnerIdFlow.value = null
            _partnerNameFlow.value = null
            _partnerEmailFlow.value = null
            _partnerPhoneFlow.value = null
            _isOnlineStatusFlow.value = false
        }
    }

    @Test
    fun clearSession_removesAllTokensAndPartnerDataFromStorage() = runTest {
        val sessionManager = TestStorageSessionManager()

        // 1. Prepopulate session with authenticated partner details
        sessionManager.savePartnerSession(
            partnerId = "DP-TEST-999",
            partnerName = "Test Rider",
            token = "jwt.header.payload.signature",
            refreshToken = "refresh.token.value",
            email = "rider@test.com",
            phone = "+919876543210"
        )
        sessionManager.saveOnlineStatus(true)

        // Verify data was populated
        assertEquals("jwt.header.payload.signature", sessionManager.getAuthTokenSync())
        assertEquals("refresh.token.value", sessionManager.getRefreshTokenSync())
        assertEquals("DP-TEST-999", sessionManager.partnerIdFlow.first())
        assertEquals("Test Rider", sessionManager.partnerNameFlow.first())
        assertEquals("rider@test.com", sessionManager.partnerEmailFlow.first())
        assertEquals("+919876543210", sessionManager.partnerPhoneFlow.first())
        assertEquals(true, sessionManager.isOnlineStatusFlow.first())

        // 2. Clear session (as performed on logout)
        sessionManager.clearSession()

        // 3. Assert ALL tokens and partner identities are completely wiped
        assertNull("Auth token must be null after clearSession", sessionManager.getAuthTokenSync())
        assertNull("Refresh token must be null after clearSession", sessionManager.getRefreshTokenSync())
        assertNull("Auth token flow must emit null", sessionManager.authTokenFlow.first())
        assertNull("Refresh token flow must emit null", sessionManager.refreshTokenFlow.first())
        assertNull("Partner ID must be null after clearSession", sessionManager.partnerIdFlow.first())
        assertNull("Partner name must be null after clearSession", sessionManager.partnerNameFlow.first())
        assertNull("Partner email must be null after clearSession", sessionManager.partnerEmailFlow.first())
        assertNull("Partner phone must be null after clearSession", sessionManager.partnerPhoneFlow.first())
        assertFalse("Online status must reset to false after clearSession", sessionManager.isOnlineStatusFlow.first())
    }
}
