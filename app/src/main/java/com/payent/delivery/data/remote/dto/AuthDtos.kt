package com.payent.delivery.data.remote.dto

import com.google.gson.annotations.SerializedName

data class RegisterRequestDto(
    val name: String,
    val email: String,
    val phone: String,
    @SerializedName("vehicle_type")
    val vehicleType: String = "MOTORCYCLE",
    @SerializedName("vehicle_registration_number")
    val vehicleRegistrationNumber: String? = null,
    val password: String? = null
)

data class SendOtpRequestDto(
    val email: String
)

data class SendOtpResponseDto(
    val success: Boolean = true,
    val message: String? = null,
    val otp: String? = null
)

data class VerifyOtpRequestDto(
    val email: String,
    val otp: String
)

data class RegisterResponseDto(
    val success: Boolean = true,
    val message: String? = null,
    val data: RegisterDataDto? = null
)

data class RegisterDataDto(
    @SerializedName("partner_id")
    val partnerId: String,
    val name: String,
    val email: String,
    val phone: String,
    @SerializedName("vehicle_type")
    val vehicleType: String? = null,
    val status: String? = null,
    @SerializedName("kyc_status")
    val kycStatus: String? = null,
    @SerializedName("created_at")
    val createdAt: String? = null,
    val otp: String? = null
)

data class LoginRequestDto(
    @SerializedName("partner_id")
    val partnerId: String,
    val password: String
)

data class SetupPasswordRequestDto(
    @SerializedName("setup_token")
    val setupToken: String,
    @SerializedName("new_password")
    val newPassword: String
)

data class RefreshTokenRequestDto(
    @SerializedName("refresh_token")
    val refreshToken: String
)

data class ForgotPasswordRequestDto(
    val identifier: String
)

data class ResetPasswordRequestDto(
    @SerializedName("reset_token")
    val resetToken: String,
    @SerializedName("new_password")
    val newPassword: String
)

data class GenericResponseDto(
    val success: Boolean = true,
    val message: String? = null
)

data class AuthResponseDto(
    val success: Boolean = true,
    val message: String? = null,
    val data: AuthDataDto? = null,
    // Top-level fallbacks if flat payload is received or constructed locally
    val token: String? = null,
    @SerializedName("refresh_token")
    val refreshToken: String? = null,
    @SerializedName("partner_id")
    val partnerId: String? = null,
    val name: String? = null,
    @SerializedName("phone_number")
    val phoneNumber: String? = null,
    val email: String? = null,
    @SerializedName("is_online")
    val isOnline: Boolean = false,
    @SerializedName("kyc_status")
    val kycStatus: String = "PENDING",
    val requiresOtp: Boolean = false,
    val maskedPhoneNumber: String? = null
)

data class AuthDataDto(
    val token: String? = null,
    @SerializedName("refresh_token")
    val refreshToken: String? = null,
    @SerializedName("must_change_password")
    val mustChangePassword: Boolean = false,
    val partner: PartnerInfoDto? = null
)

data class PartnerInfoDto(
    val id: String,
    val name: String,
    val email: String? = null,
    val phone: String? = null,
    val status: String? = null,
    @SerializedName("vehicle_type")
    val vehicleType: String? = null,
    @SerializedName("vehicle_registration_number")
    val vehicleRegistrationNumber: String? = null,
    @SerializedName("is_online")
    val isOnline: Boolean = false,
    @SerializedName("is_busy")
    val isBusy: Boolean = false,
    @SerializedName("kyc_status")
    val kycStatus: String = "NOT_STARTED",
    val rating: Double? = null,
    @SerializedName("total_deliveries")
    val totalDeliveries: Int? = null
)

data class PartnerProfileDto(
    val id: String,
    val name: String,
    val phone: String? = null,
    val email: String? = null,
    val address: String? = null,
    val pincode: String? = null,
    @SerializedName("is_online")
    val isOnline: Boolean = false,
    @SerializedName("is_busy")
    val isBusy: Boolean = false,
    @SerializedName("kyc_status")
    val kycStatus: String = "NOT_STARTED",
    val status: String? = null,
    @SerializedName("vehicle_type")
    val vehicleType: String? = null,
    @SerializedName("vehicle_registration_number")
    val vehicleRegistrationNumber: String? = null,
    val rating: Double? = null,
    @SerializedName("total_deliveries")
    val totalDeliveries: Int? = null
)

data class UpdateProfileRequestDto(
    val name: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val address: String? = null,
    val pincode: String? = null,
    @SerializedName("vehicle_registration_number")
    val vehicleRegistrationNumber: String? = null
)

data class MpinRequestDto(
    val phone: String,
    val mpin: String
)

data class ProfileResponseDto(
    val success: Boolean = true,
    val data: PartnerProfileDto? = null
)

data class KycDocumentUploadResponseDto(
    val success: Boolean = true,
    val message: String? = null,
    val data: KycDocumentItemDto? = null
)

data class KycDocumentItemDto(
    @SerializedName("document_id")
    val documentId: String? = null,
    @SerializedName("document_type")
    val documentType: String? = null,
    @SerializedName("file_name")
    val fileName: String? = null,
    @SerializedName("file_size")
    val fileSize: Long? = null,
    @SerializedName("is_verified")
    val isVerified: Boolean = false,
    @SerializedName("created_at")
    val createdAt: String? = null
)

data class KycSubmitRequestDto(
    @SerializedName("driving_license_number")
    val drivingLicenseNumber: String,
    @SerializedName("aadhaar_number")
    val aadhaarNumber: String,
    @SerializedName("bank_account_number")
    val bankAccountNumber: String,
    @SerializedName("bank_ifsc_code")
    val bankIfscCode: String,
    @SerializedName("bank_account_holder_name")
    val bankAccountHolderName: String,
    @SerializedName("pan_number")
    val panNumber: String? = null
)

data class KycStatusResponseDto(
    val success: Boolean = true,
    val data: KycStatusDataDto? = null
)

data class KycStatusDataDto(
    @SerializedName("partner_id")
    val partnerId: String,
    val status: String = "NOT_STARTED",
    @SerializedName("rejection_reason")
    val rejectionReason: String? = null,
    @SerializedName("submitted_at")
    val submittedAt: String? = null,
    @SerializedName("reviewed_at")
    val reviewedAt: String? = null,
    val documents: List<KycDocumentItemDto> = emptyList()
)
