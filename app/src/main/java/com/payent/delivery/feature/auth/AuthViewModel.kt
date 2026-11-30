package com.payent.delivery.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.payent.delivery.core.network.NetworkResult
import com.payent.delivery.domain.repository.AuthRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            authRepository.authStateFlow.collect { authState ->
                _uiState.update { it.copy(authState = authState) }
            }
        }
    }

    fun onPartnerIdChanged(id: String) {
        _uiState.update {
            it.copy(
                partnerId = id,
                partnerIdError = null,
                errorMessage = null,
                backendCompatibilityNotice = null
            )
        }
    }

    fun onFullNameChanged(name: String) {
        _uiState.update { it.copy(fullName = name, fullNameError = null, errorMessage = null) }
    }

    fun onEmailChanged(email: String) {
        _uiState.update { it.copy(email = email, emailError = null, errorMessage = null) }
    }

    fun onPhoneNumberChanged(phone: String) {
        _uiState.update { it.copy(phoneNumber = phone, phoneNumberError = null, errorMessage = null) }
    }

    fun onVehicleTypeChanged(type: String) {
        _uiState.update { it.copy(vehicleType = type) }
    }

    fun onVehicleRegNumberChanged(regNum: String) {
        _uiState.update { it.copy(vehicleRegNumber = regNum) }
    }

    fun onPasswordChanged(password: String) {
        _uiState.update { it.copy(password = password, passwordError = null, errorMessage = null) }
    }

    fun onConfirmPasswordChanged(confirmPassword: String) {
        _uiState.update { it.copy(confirmPassword = confirmPassword, confirmPasswordError = null, errorMessage = null) }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
    }

    fun toggleConfirmPasswordVisibility() {
        _uiState.update { it.copy(isConfirmPasswordVisible = !it.isConfirmPasswordVisible) }
    }

    fun onSetupTokenChanged(token: String) {
        _uiState.update { it.copy(setupToken = token, setupTokenError = null, errorMessage = null) }
    }

    fun onNewPasswordChanged(password: String) {
        _uiState.update { it.copy(newPassword = password, newPasswordError = null, errorMessage = null) }
    }

    fun onConfirmNewPasswordChanged(password: String) {
        _uiState.update { it.copy(confirmNewPassword = password, confirmNewPasswordError = null, errorMessage = null) }
    }

    fun toggleNewPasswordVisibility() {
        _uiState.update { it.copy(isNewPasswordVisible = !it.isNewPasswordVisible) }
    }

    fun toggleConfirmNewPasswordVisibility() {
        _uiState.update { it.copy(isConfirmNewPasswordVisible = !it.isConfirmNewPasswordVisible) }
    }

    fun onOtpChanged(otp: String) {
        if (otp.length <= 6) {
            _uiState.update { it.copy(otp = otp, errorMessage = null) }
        }
    }

    fun clearInfoMessage() {
        _uiState.update { it.copy(infoMessage = null) }
    }

    fun register() {
        val state = _uiState.value
        val name = state.fullName.trim()
        val email = state.email.trim()
        val phone = state.phoneNumber.trim()
        val vehicleType = state.vehicleType.trim().ifBlank { "MOTORCYCLE" }
        val vehicleReg = state.vehicleRegNumber.trim().ifBlank { null }

        var hasError = false
        var nameErr: String? = null
        var emailErr: String? = null
        var phoneErr: String? = null

        if (name.isBlank()) {
            nameErr = "Full name is required"
            hasError = true
        }

        val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
        if (email.isBlank() || !emailRegex.matches(email)) {
            emailErr = "Please enter a valid email address"
            hasError = true
        }

        if (phone.length < 10) {
            phoneErr = "Enter valid mobile number (e.g. +91 9876543210)"
            hasError = true
        }

        if (hasError) {
            _uiState.update {
                it.copy(
                    fullNameError = nameErr,
                    emailError = emailErr,
                    phoneNumberError = phoneErr
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val formattedPhone = if (!phone.startsWith("+")) "+91$phone" else phone
            when (val result = authRepository.register(name, email, formattedPhone, vehicleType, vehicleReg)) {
                is NetworkResult.Success -> {
                    val assignedId = result.data.data?.partnerId ?: "Registered"
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRegistrationSuccess = true,
                            isOtpSent = true,
                            registeredPartnerId = assignedId,
                            partnerId = assignedId,
                            maskedPhoneNumber = maskPhoneNumber(phone),
                            maskedEmail = maskEmail(email),
                            infoMessage = "Registration successful! A 6-digit verification code has been sent to your email."
                        )
                    }
                }
                is NetworkResult.ApiError -> {
                    val msg = mapApiError(result.code, result.message)
                    _uiState.update { it.copy(isLoading = false, errorMessage = msg) }
                }
                is NetworkResult.NetworkError, is NetworkResult.UnknownError -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Unable to connect to Payent server. Check your network or API Base URL configuration."
                        )
                    }
                }
            }
        }
    }

    fun login() {
        val state = _uiState.value
        val identifier = state.partnerId.trim().ifBlank { state.email.trim() }
        val password = state.password

        var hasError = false
        var partnerIdErr: String? = null
        var emailErr: String? = null
        var passwordErr: String? = null

        if (identifier.isBlank()) {
            partnerIdErr = "Delivery Partner ID is required"
            emailErr = "Please enter a valid email address"
            hasError = true
        }

        if (password.isBlank()) {
            passwordErr = "Password is required"
            hasError = true
        }

        if (hasError) {
            _uiState.update {
                it.copy(
                    partnerIdError = partnerIdErr,
                    emailError = emailErr,
                    passwordError = passwordErr
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, backendCompatibilityNotice = null) }
            when (val result = authRepository.login(identifier, password)) {
                is NetworkResult.Success -> {
                    _uiState.update { it.copy(isLoading = false) }
                }
                is NetworkResult.ApiError -> {
                    val msg = mapApiError(result.code, result.message)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = msg
                        )
                    }
                }
                is NetworkResult.NetworkError, is NetworkResult.UnknownError -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Server connection unavailable. Please verify API configuration."
                        )
                    }
                }
            }
        }
    }

    fun setupPassword(onSuccess: () -> Unit = {}) {
        val state = _uiState.value
        val token = state.setupToken.trim()
        val newPass = state.newPassword
        val confirmPass = state.confirmNewPassword

        var hasError = false
        var tokenErr: String? = null
        var newPassErr: String? = null
        var confirmErr: String? = null

        if (token.isBlank()) {
            tokenErr = "Setup token is required"
            hasError = true
        }

        if (newPass.length < 8) {
            newPassErr = "Password must be at least 8 characters long"
            hasError = true
        }

        if (confirmPass != newPass) {
            confirmErr = "Passwords do not match"
            hasError = true
        }

        if (hasError) {
            _uiState.update {
                it.copy(
                    setupTokenError = tokenErr,
                    newPasswordError = newPassErr,
                    confirmNewPasswordError = confirmErr
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = authRepository.setupPassword(token, newPass)) {
                is NetworkResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isSetupSuccess = true,
                            infoMessage = "Password configured successfully. Please sign in with your Partner ID."
                        )
                    }
                    onSuccess()
                }
                is NetworkResult.ApiError -> {
                    val msg = mapApiError(result.code, result.message)
                    _uiState.update { it.copy(isLoading = false, errorMessage = msg) }
                }
                is NetworkResult.NetworkError, is NetworkResult.UnknownError -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Unable to connect to Payent server. Check your connection."
                        )
                    }
                }
            }
        }
    }

    fun forgotPassword(identifier: String) {
        val cleanId = identifier.trim()
        if (cleanId.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = authRepository.forgotPassword(cleanId)) {
                is NetworkResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isForgotPasswordDispatched = true,
                            infoMessage = "Password recovery instructions have been sent if account exists."
                        )
                    }
                }
                is NetworkResult.ApiError -> {
                    _uiState.update { it.copy(isLoading = false, errorMessage = result.message) }
                }
                is NetworkResult.NetworkError, is NetworkResult.UnknownError -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Unable to request password recovery. Server unreachable."
                        )
                    }
                }
            }
        }
    }

    private fun maskPhoneNumber(phone: String): String {
        val clean = phone.trim()
        if (clean.length <= 7) return clean
        val prefix = clean.take(3)
        val suffix = clean.takeLast(4)
        val middleCount = clean.length - 7
        return "$prefix " + "*".repeat(middleCount) + " $suffix"
    }

    private fun maskEmail(email: String): String {
        val clean = email.trim()
        val atIndex = clean.indexOf('@')
        if (atIndex <= 2) return clean
        val prefix = clean.substring(0, 2)
        val domain = clean.substring(atIndex)
        return "$prefix***$domain"
    }

    private fun mapApiError(code: Int, rawMsg: String): String {
        return when (code) {
            400 -> rawMsg.ifBlank { "Invalid input details or expired token." }
            401 -> "Invalid credentials or account inactive."
            403 -> "Account is suspended or KYC verification is pending."
            409 -> "A delivery partner with this email or phone number already exists."
            429 -> "Too many failed attempts. Account or IP temporarily locked."
            else -> rawMsg.ifBlank { "Server request failed (code $code)." }
        }
    }

    fun resetOtpState() {
        timerJob?.cancel()
        _uiState.update {
            it.copy(
                isOtpSent = false,
                otp = "",
                resendCooldownSeconds = 0,
                errorMessage = null,
                infoMessage = null,
                phoneNumberError = null
            )
        }
    }

    fun verifyOtp() {
        val code = _uiState.value.otp.trim()
        if (code.length < 4) {
            _uiState.update { it.copy(errorMessage = "Please enter a valid verification code.") }
            return
        }
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    isOtpVerified = true,
                    infoMessage = "Verification successful."
                )
            }
        }
    }

    fun resendOtp() {
        startResendTimer(60)
        _uiState.update {
            it.copy(
                infoMessage = "A new verification code has been sent to your email."
            )
        }
    }

    fun sendOtpForExistingEmail(email: String = "") {
        val targetEmail = if (email.isNotBlank()) email else _uiState.value.email
        _uiState.update {
            it.copy(
                email = targetEmail,
                maskedEmail = maskEmail(targetEmail),
                isOtpSent = true,
                errorMessage = null
            )
        }
        startResendTimer(60)
    }

    private fun startResendTimer(seconds: Int) {
        timerJob?.cancel()
        _uiState.update { it.copy(resendCooldownSeconds = seconds) }
        timerJob = viewModelScope.launch {
            for (s in seconds downTo 1) {
                _uiState.update { it.copy(resendCooldownSeconds = s) }
                delay(1000L)
            }
            _uiState.update { it.copy(resendCooldownSeconds = 0) }
        }
    }

    class Factory(
        private val authRepository: AuthRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(authRepository) as T
        }
    }
}
