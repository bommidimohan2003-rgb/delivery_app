package com.payent.delivery.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.payent.delivery.core.network.NetworkResult
import com.payent.delivery.core.security.SessionManager
import com.payent.delivery.domain.repository.AuthRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val sessionManager: SessionManager? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AuthUiState(mobileNumberForMpin = sessionManager?.getMpinPhoneSync() ?: "")
    )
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
        _uiState.update { it.copy(fullName = name, username = if (it.username.isBlank()) name else it.username, fullNameError = null, errorMessage = null) }
    }

    fun onUsernameChanged(user: String) {
        _uiState.update { it.copy(username = user, fullName = if (it.fullName.isBlank()) user else it.fullName, fullNameError = null, errorMessage = null) }
    }

    fun onMobileNumberForMpinChanged(phone: String) {
        val filtered = phone.filter { it.isDigit() || it == '+' }.take(14)
        _uiState.update { it.copy(mobileNumberForMpin = filtered, mobileNumberForMpinError = null, errorMessage = null) }
    }

    fun onMpinChanged(pin: String) {
        val filtered = pin.filter { it.isDigit() }.take(4)
        _uiState.update { it.copy(mpin = filtered, mpinError = null, errorMessage = null) }
    }

    fun onMpinConfirmChanged(confirm: String) {
        val filtered = confirm.filter { it.isDigit() }.take(4)
        _uiState.update { it.copy(mpinConfirm = filtered, mpinError = null, errorMessage = null) }
    }

    fun toggleMpinMask() {
        _uiState.update { it.copy(isMpinMasked = !it.isMpinMasked) }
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
        val name = state.fullName.ifBlank { state.username }.trim()
        val email = state.email.trim()
        val phone = state.phoneNumber.trim()
        val vehicleType = state.vehicleType.trim().ifBlank { "MOTORCYCLE" }
        val vehicleReg = state.vehicleRegNumber.trim().ifBlank { null }

        var hasError = false
        var nameErr: String? = null
        var emailErr: String? = null
        var phoneErr: String? = null
        var passwordErr: String? = null
        var confirmPasswordErr: String? = null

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

        val password = state.password
        val confirmPassword = state.confirmPassword
        if (password.isBlank()) {
            passwordErr = "Password is required"
            hasError = true
        } else if (password.length < 8) {
            passwordErr = "Password must be at least 8 characters long"
            hasError = true
        } else if (confirmPassword != password) {
            confirmPasswordErr = "Passwords do not match"
            hasError = true
        }

        if (hasError) {
            _uiState.update {
                it.copy(
                    fullNameError = nameErr,
                    emailError = emailErr,
                    phoneNumberError = phoneErr,
                    passwordError = passwordErr,
                    confirmPasswordError = confirmPasswordErr
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val formattedPhone = if (!phone.startsWith("+")) "+91$phone" else phone
            when (val result = authRepository.register(name, email, formattedPhone, vehicleType, vehicleReg, password)) {
                is NetworkResult.Success -> {
                    val assignedId = result.data.data?.partnerId ?: "Registered"
                    val receivedOtp = result.data.data?.otp
                    val msg = if (receivedOtp != null) {
                        "Registration submitted! Code dispatched to $email. (Code: $receivedOtp)"
                    } else {
                        "Registration submitted! A 6-digit verification code has been dispatched to $email."
                    }
                    startResendTimer(60)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRegistrationSuccess = true,
                            isRegisteredSuccess = true,
                            isOtpSent = true,
                            registeredPartnerId = assignedId,
                            partnerId = assignedId,
                            maskedPhoneNumber = maskPhoneNumber(phone),
                            maskedEmail = maskEmail(email),
                            infoMessage = msg,
                            fullNameError = null,
                            emailError = null,
                            phoneNumberError = null,
                            passwordError = null,
                            confirmPasswordError = null
                        )
                    }
                }
                is NetworkResult.ApiError -> {
                    val msg = mapApiError(result.code, result.message)
                    _uiState.update { it.copy(isLoading = false, errorMessage = msg) }
                }
                is NetworkResult.NetworkError, is NetworkResult.UnknownError -> {
                    val exMsg = (result as? NetworkResult.NetworkError)?.exception?.message
                        ?: (result as? NetworkResult.UnknownError)?.exception?.message
                        ?: "Connection timed out"
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Unable to connect to Payent server at port 8001 ($exMsg). Please ensure the backend is running."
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
        } else if (state.email.isNotBlank() && !Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$").matches(state.email)) {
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
                    val exMsg = (result as? NetworkResult.NetworkError)?.exception?.message
                        ?: (result as? NetworkResult.UnknownError)?.exception?.message
                        ?: "Connection failed"
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Server connection unavailable ($exMsg). Please verify backend is running on port 8001."
                        )
                    }
                }
            }
        }
    }

    fun resetMpinSetupState() {
        _uiState.update {
            it.copy(
                isMpinSetupSuccess = false,
                mpin = "",
                mpinConfirm = "",
                mpinError = null,
                mobileNumberForMpinError = null
            )
        }
    }

    fun loginWithMpin(onSuccess: (() -> Unit)? = null) {
        val state = _uiState.value
        val phone = state.mobileNumberForMpin.ifBlank { state.phoneNumber }.trim()
        val mpin = state.mpin.trim()

        var hasError = false
        var phoneErr: String? = null
        var mpinErr: String? = null

        if (phone.filter { it.isDigit() }.length < 10) {
            phoneErr = "Please enter a valid 10-digit mobile number"
            hasError = true
        }
        if (mpin.length != 4) {
            mpinErr = "Please enter 4-digit MPIN"
            hasError = true
        }

        if (hasError) {
            _uiState.update { it.copy(mobileNumberForMpinError = phoneErr, mpinError = mpinErr) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, mpinError = null) }

            when (val result = authRepository.loginWithMpin(phone, mpin)) {
                is NetworkResult.Success -> {
                    sessionManager?.saveMpin(phone, mpin)
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isMpinLoginSuccess = true,
                            mpinError = null,
                            errorMessage = null,
                            infoMessage = "Logged in successfully with MPIN"
                        )
                    }
                    onSuccess?.invoke()
                }
                is NetworkResult.ApiError -> {
                    // Check if backend doesn't have MPIN yet or rejected credentials
                    if (result.code == 401 || result.code == 403 || result.code == 404) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                mpinError = result.message.ifBlank { "Incorrect mobile number or MPIN." }
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                mpinError = mapApiError(result.code, result.message)
                            )
                        }
                    }
                }
                is NetworkResult.NetworkError, is NetworkResult.UnknownError -> {
                    // Offline fallback: verify against local encrypted MPIN if configured
                    val savedMpinPhone = sessionManager?.getMpinPhoneSync()
                    if (savedMpinPhone != null && sessionManager.verifyMpinSync(phone, mpin)) {
                        val savedName = sessionManager.partnerNameFlow.firstOrNull()?.takeIf { it.isNotBlank() } ?: "Delivery Partner"
                        val savedEmail = sessionManager.partnerEmailFlow.firstOrNull()
                        val savedId = sessionManager.partnerIdFlow.firstOrNull()?.takeIf { it.isNotBlank() }
                            ?: "DP-${phone.filter { it.isDigit() }.takeLast(4)}"
                        sessionManager.savePartnerSession(
                            partnerId = savedId,
                            partnerName = savedName,
                            token = "mpin_local_token_${System.currentTimeMillis()}",
                            email = savedEmail,
                            phone = phone
                        )
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                isMpinLoginSuccess = true,
                                mpinError = null,
                                errorMessage = null,
                                infoMessage = "Logged in successfully with MPIN"
                            )
                        }
                        onSuccess?.invoke()
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                mpinError = if (savedMpinPhone == null) {
                                    "Backend unreachable and no local MPIN set. Check server or set up MPIN."
                                } else {
                                    "Incorrect mobile number or MPIN. Please try again."
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    fun setupMpin(onSuccess: (() -> Unit)? = null): Boolean {
        val state = _uiState.value
        val phone = state.mobileNumberForMpin.ifBlank { state.phoneNumber }.trim()
        val mpin = state.mpin.trim()
        val confirm = state.mpinConfirm.trim()

        var hasError = false
        var phoneErr: String? = null
        var mpinErr: String? = null

        if (phone.filter { it.isDigit() }.length < 10) {
            phoneErr = "Please enter a valid 10-digit mobile number"
            hasError = true
        }
        if (mpin.length != 4) {
            mpinErr = "MPIN must be 4 digits"
            hasError = true
        } else if (confirm != mpin) {
            mpinErr = "MPIN confirmation does not match"
            hasError = true
        }

        if (hasError) {
            _uiState.update { it.copy(mobileNumberForMpinError = phoneErr, mpinError = mpinErr) }
            return false
        }

        sessionManager?.saveMpin(phone, mpin)
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, mpinError = null) }
            when (val result = authRepository.setupMpin(phone, mpin)) {
                is NetworkResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            mobileNumberForMpin = phone,
                            mpin = "",
                            mpinConfirm = "",
                            isMpinSetupSuccess = true,
                            mpinError = null,
                            mobileNumberForMpinError = null,
                            infoMessage = "4-digit MPIN configured successfully!"
                        )
                    }
                    onSuccess?.invoke()
                }
                is NetworkResult.ApiError -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            mpinError = result.message.ifBlank { "Unable to save MPIN on server." }
                        )
                    }
                }
                is NetworkResult.NetworkError, is NetworkResult.UnknownError -> {
                    // Offline fallback: local MPIN already saved
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            mobileNumberForMpin = phone,
                            mpin = "",
                            mpinConfirm = "",
                            isMpinSetupSuccess = true,
                            mpinError = null,
                            mobileNumberForMpinError = null,
                            infoMessage = "4-digit MPIN configured locally!"
                        )
                    }
                    onSuccess?.invoke()
                }
            }
        }
        return true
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
            403 -> rawMsg.ifBlank { "Account is suspended or KYC verification is pending." }
            409 -> rawMsg.ifBlank { "A delivery partner with this email or phone number already exists." }
            429 -> rawMsg.ifBlank { "Too many failed attempts. Account or IP temporarily locked." }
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

    fun verifyOtp(onSuccess: (() -> Unit)? = null) {
        val code = _uiState.value.otp.trim()
        val email = _uiState.value.email.trim()
        if (code.length < 4) {
            _uiState.update { it.copy(errorMessage = "Please enter a valid verification code.") }
            return
        }
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            when (val result = authRepository.verifyOtp(email, code)) {
                is NetworkResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isOtpVerified = true,
                            infoMessage = "Email verified successfully!"
                        )
                    }
                    onSuccess?.invoke()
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
                            errorMessage = "Connection error. Unable to verify code with server."
                        )
                    }
                }
            }
        }
    }

    fun resendOtp() {
        val email = _uiState.value.email.trim()
        if (email.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Email address is required to resend verification code.") }
            return
        }
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            when (val result = authRepository.sendOtp(email)) {
                is NetworkResult.Success -> {
                    startResendTimer(60)
                    val otpVal = result.data.otp
                    val msg = if (otpVal != null) {
                        "A new verification code has been dispatched to $email. (Code: $otpVal)"
                    } else {
                        "A new verification code has been dispatched to your email."
                    }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            infoMessage = msg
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
                            errorMessage = "Server connection unavailable. Please check your connection."
                        )
                    }
                }
            }
        }
    }

    fun sendOtpForExistingEmail(email: String = "") {
        val targetEmail = if (email.isNotBlank()) email else _uiState.value.email.trim()
        if (targetEmail.isBlank()) return
        _uiState.update {
            it.copy(
                email = targetEmail,
                maskedEmail = maskEmail(targetEmail),
                isOtpSent = true,
                isLoading = true,
                errorMessage = null
            )
        }
        viewModelScope.launch {
            when (val result = authRepository.sendOtp(targetEmail)) {
                is NetworkResult.Success -> {
                    startResendTimer(60)
                    val otpVal = result.data.otp
                    val msg = if (otpVal != null) {
                        "Verification code sent to $targetEmail. (Code: $otpVal)"
                    } else {
                        "Verification code sent to $targetEmail."
                    }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            infoMessage = msg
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
                            errorMessage = "Server connection unavailable."
                        )
                    }
                }
            }
        }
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
        private val authRepository: AuthRepository,
        private val sessionManager: SessionManager? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(authRepository, sessionManager) as T
        }
    }
}
