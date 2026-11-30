package com.payent.delivery.feature.auth

import com.payent.delivery.domain.model.AuthState

data class AuthUiState(
    // Delivery Partner ID / Login Fields
    val partnerId: String = "",
    val partnerIdError: String? = null,
    val backendCompatibilityNotice: String? = null,

    // Registration Fields
    val fullName: String = "",
    val username: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val vehicleType: String = "MOTORCYCLE",
    val vehicleRegNumber: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isPasswordVisible: Boolean = false,
    val isConfirmPasswordVisible: Boolean = false,

    // MPIN Fields & State (Mobile + MPIN Quick Login & Setup)
    val mobileNumberForMpin: String = "",
    val mobileNumberForMpinError: String? = null,
    val mpin: String = "",
    val mpinConfirm: String = "",
    val mpinError: String? = null,
    val isMpinMasked: Boolean = true,
    val isMpinLoginSuccess: Boolean = false,
    val isMpinSetupSuccess: Boolean = false,

    // Password Setup Fields (Post-KYC Approval Flow)
    val setupToken: String = "",
    val setupTokenError: String? = null,
    val newPassword: String = "",
    val newPasswordError: String? = null,
    val confirmNewPassword: String = "",
    val confirmNewPasswordError: String? = null,
    val isNewPasswordVisible: Boolean = false,
    val isConfirmNewPasswordVisible: Boolean = false,
    val isSetupSuccess: Boolean = false,

    // Forgot / Reset Password Fields
    val forgotPasswordIdentifier: String = "",
    val resetToken: String = "",
    val isForgotPasswordDispatched: Boolean = false,

    // Inline Validation Error Messages
    val fullNameError: String? = null,
    val emailError: String? = null,
    val phoneNumberError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,

    // OTP Fields & State (Email Verification)
    val otp: String = "",
    val maskedPhoneNumber: String = "",
    val maskedEmail: String = "",
    val resendCooldownSeconds: Int = 0,
    val isOtpSent: Boolean = false,
    val isOtpVerified: Boolean = false,

    // Registration Success
    val isRegistrationSuccess: Boolean = false,
    val isRegisteredSuccess: Boolean = false,
    val registeredPartnerId: String? = null,

    // General Screen State
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val authState: AuthState = AuthState.Unauthenticated
)
