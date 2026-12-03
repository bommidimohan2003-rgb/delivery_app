package com.payent.delivery.domain.repository

import com.payent.delivery.core.network.NetworkResult
import com.payent.delivery.data.remote.dto.KycDocumentItemDto
import com.payent.delivery.data.remote.dto.KycStatusDataDto
import com.payent.delivery.data.remote.dto.RegisterResponseDto
import com.payent.delivery.data.remote.dto.SendOtpResponseDto
import com.payent.delivery.domain.model.AuthState
import com.payent.delivery.domain.model.DeliveryPartner
import kotlinx.coroutines.flow.Flow
import java.io.File

interface AuthRepository {
    val authStateFlow: Flow<AuthState>
    suspend fun register(
        fullName: String,
        email: String,
        phoneNumber: String,
        vehicleType: String = "MOTORCYCLE",
        vehicleRegNumber: String? = null,
        password: String? = null
    ): NetworkResult<RegisterResponseDto>
    suspend fun sendOtp(email: String): NetworkResult<SendOtpResponseDto>
    suspend fun verifyOtp(email: String, otp: String): NetworkResult<Boolean>
    suspend fun login(partnerIdOrEmail: String, password: String): NetworkResult<DeliveryPartner>
    suspend fun setupMpin(phone: String, mpin: String): NetworkResult<Boolean> = NetworkResult.Success(true)
    suspend fun loginWithMpin(phone: String, mpin: String): NetworkResult<DeliveryPartner> =
        NetworkResult.ApiError(501, "MPIN login not implemented")
    suspend fun setupPassword(setupToken: String, newPassword: String): NetworkResult<Boolean>
    suspend fun forgotPassword(identifier: String): NetworkResult<Boolean>
    suspend fun resetPassword(resetToken: String, newPassword: String): NetworkResult<Boolean>
    suspend fun refreshToken(): NetworkResult<Boolean>
    suspend fun getPartnerProfile(): NetworkResult<DeliveryPartner>
    suspend fun updatePartnerProfile(
        phone: String? = null,
        vehicleRegNumber: String? = null,
        name: String? = null,
        email: String? = null,
        address: String? = null,
        pincode: String? = null
    ): NetworkResult<DeliveryPartner>
    suspend fun uploadKycDocument(documentType: String, file: File, mimeType: String): NetworkResult<KycDocumentItemDto>
    suspend fun submitKyc(
        drivingLicenseNumber: String,
        aadhaarNumber: String,
        bankAccountNumber: String,
        bankIfscCode: String,
        bankAccountHolderName: String,
        panNumber: String? = null
    ): NetworkResult<Boolean>
    suspend fun getKycStatus(): NetworkResult<KycStatusDataDto>
    suspend fun logout(): NetworkResult<Boolean>
}
