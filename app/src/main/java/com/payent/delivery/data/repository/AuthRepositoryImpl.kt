package com.payent.delivery.data.repository

import com.payent.delivery.core.common.DispatcherProvider
import com.payent.delivery.core.network.NetworkResult
import com.payent.delivery.core.network.safeApiCall
import com.payent.delivery.core.security.SessionManager
import com.payent.delivery.data.remote.AuthApiService
import com.payent.delivery.data.remote.dto.ForgotPasswordRequestDto
import com.payent.delivery.data.remote.dto.KycDocumentItemDto
import com.payent.delivery.data.remote.dto.KycStatusDataDto
import com.payent.delivery.data.remote.dto.KycSubmitRequestDto
import com.payent.delivery.data.remote.dto.LoginRequestDto
import com.payent.delivery.data.remote.dto.MpinRequestDto
import com.payent.delivery.data.remote.dto.RefreshTokenRequestDto
import com.payent.delivery.data.remote.dto.RegisterRequestDto
import com.payent.delivery.data.remote.dto.RegisterResponseDto
import com.payent.delivery.data.remote.dto.ResetPasswordRequestDto
import com.payent.delivery.data.remote.dto.SendOtpRequestDto
import com.payent.delivery.data.remote.dto.SendOtpResponseDto
import com.payent.delivery.data.remote.dto.SetupPasswordRequestDto
import com.payent.delivery.data.remote.dto.UpdateProfileRequestDto
import com.payent.delivery.data.remote.dto.VerifyOtpRequestDto
import com.payent.delivery.domain.model.AuthState
import com.payent.delivery.domain.model.DeliveryPartner
import com.payent.delivery.domain.model.KycStatus
import com.payent.delivery.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

class AuthRepositoryImpl(
    private val authApiService: AuthApiService,
    private val sessionManager: SessionManager,
    private val dispatchers: DispatcherProvider
) : AuthRepository {

    override val authStateFlow: Flow<AuthState> = combine(
        sessionManager.partnerIdFlow,
        sessionManager.partnerNameFlow,
        sessionManager.partnerPhoneFlow,
        sessionManager.authTokenFlow
    ) { partnerId, partnerName, phone, token ->
        if (!token.isNullOrBlank() && !partnerId.isNullOrBlank()) {
            AuthState.Authenticated(
                partnerId = partnerId,
                name = partnerName ?: "Delivery Partner",
                phoneNumber = phone ?: ""
            )
        } else {
            AuthState.Unauthenticated
        }
    }

    override suspend fun register(
        fullName: String,
        email: String,
        phoneNumber: String,
        vehicleType: String,
        vehicleRegNumber: String?,
        password: String?
    ): NetworkResult<RegisterResponseDto> {
        return safeApiCall(dispatchers.io) {
            authApiService.register(
                RegisterRequestDto(
                    name = fullName,
                    email = email,
                    phone = phoneNumber,
                    vehicleType = vehicleType,
                    vehicleRegistrationNumber = vehicleRegNumber,
                    password = password
                )
            )
        }
    }

    override suspend fun sendOtp(email: String): NetworkResult<SendOtpResponseDto> {
        return safeApiCall(dispatchers.io) {
            authApiService.sendOtp(SendOtpRequestDto(email = email))
        }
    }

    override suspend fun verifyOtp(email: String, otp: String): NetworkResult<Boolean> {
        return when (val result = safeApiCall(dispatchers.io) {
            authApiService.verifyOtp(VerifyOtpRequestDto(email = email, otp = otp))
        }) {
            is NetworkResult.Success -> NetworkResult.Success(result.data.success)
            is NetworkResult.ApiError -> NetworkResult.ApiError(result.code, result.message)
            is NetworkResult.NetworkError -> NetworkResult.NetworkError(result.exception)
            is NetworkResult.UnknownError -> NetworkResult.UnknownError(result.exception)
        }
    }

    override suspend fun setupMpin(phone: String, mpin: String): NetworkResult<Boolean> {
        return when (val result = safeApiCall(dispatchers.io) {
            authApiService.setupMpin(MpinRequestDto(phone = phone, mpin = mpin))
        }) {
            is NetworkResult.Success -> NetworkResult.Success(result.data.success)
            is NetworkResult.ApiError -> NetworkResult.ApiError(result.code, result.message)
            is NetworkResult.NetworkError -> NetworkResult.NetworkError(result.exception)
            is NetworkResult.UnknownError -> NetworkResult.UnknownError(result.exception)
        }
    }

    override suspend fun loginWithMpin(phone: String, mpin: String): NetworkResult<DeliveryPartner> {
        return when (val result = safeApiCall(dispatchers.io) {
            authApiService.loginWithMpin(MpinRequestDto(phone = phone, mpin = mpin))
        }) {
            is NetworkResult.Success -> {
                val resp = result.data
                val token = resp.data?.token ?: resp.token ?: ""
                val refreshToken = resp.data?.refreshToken ?: resp.refreshToken
                val partnerInfo = resp.data?.partner

                val partnerId = partnerInfo?.id ?: resp.partnerId ?: ""
                val partnerName = partnerInfo?.name ?: resp.name ?: "Delivery Partner"
                val pPhone = partnerInfo?.phone ?: resp.phoneNumber ?: phone
                val email = partnerInfo?.email ?: resp.email ?: ""
                val isOnline = partnerInfo?.isOnline ?: resp.isOnline
                val kycStatusStr = partnerInfo?.kycStatus ?: resp.kycStatus
                val vehicleType = partnerInfo?.vehicleType

                if (token.isNotBlank() && partnerId.isNotBlank()) {
                    sessionManager.savePartnerSession(
                        partnerId = partnerId,
                        partnerName = partnerName,
                        token = token,
                        refreshToken = refreshToken,
                        email = email,
                        phone = pPhone
                    )
                    NetworkResult.Success(
                        DeliveryPartner(
                            id = partnerId,
                            name = partnerName,
                            phoneNumber = pPhone,
                            email = email,
                            isOnline = isOnline,
                            kycStatus = parseKycStatus(kycStatusStr),
                            vehicleType = vehicleType,
                            vehicleRegistrationNumber = partnerInfo?.vehicleRegistrationNumber,
                            status = partnerInfo?.status
                        )
                    )
                } else {
                    NetworkResult.ApiError(500, "Invalid authentication response from server.")
                }
            }
            is NetworkResult.ApiError -> NetworkResult.ApiError(result.code, result.message)
            is NetworkResult.NetworkError -> NetworkResult.NetworkError(result.exception)
            is NetworkResult.UnknownError -> NetworkResult.UnknownError(result.exception)
        }
    }

    override suspend fun login(
        partnerIdOrEmail: String,
        password: String
    ): NetworkResult<DeliveryPartner> {
        return when (val result = safeApiCall(dispatchers.io) {
            authApiService.login(LoginRequestDto(partnerId = partnerIdOrEmail, password = password))
        }) {
            is NetworkResult.Success -> {
                val resp = result.data
                val token = resp.data?.token ?: resp.token ?: ""
                val refreshToken = resp.data?.refreshToken ?: resp.refreshToken
                val partnerInfo = resp.data?.partner

                val partnerId = partnerInfo?.id ?: resp.partnerId ?: partnerIdOrEmail
                val partnerName = partnerInfo?.name ?: resp.name ?: "Delivery Partner"
                val phone = partnerInfo?.phone ?: resp.phoneNumber ?: ""
                val email = partnerInfo?.email ?: resp.email ?: ""
                val isOnline = partnerInfo?.isOnline ?: resp.isOnline
                val kycStatusStr = partnerInfo?.kycStatus ?: resp.kycStatus
                val vehicleType = partnerInfo?.vehicleType

                if (token.isNotBlank() && partnerId.isNotBlank()) {
                    sessionManager.savePartnerSession(
                        partnerId = partnerId,
                        partnerName = partnerName,
                        token = token,
                        refreshToken = refreshToken,
                        email = email,
                        phone = phone
                    )
                }

                NetworkResult.Success(
                    DeliveryPartner(
                        id = partnerId,
                        name = partnerName,
                        phoneNumber = phone,
                        email = email,
                        isOnline = isOnline,
                        kycStatus = parseKycStatus(kycStatusStr),
                        vehicleType = vehicleType,
                        vehicleRegistrationNumber = partnerInfo?.vehicleRegistrationNumber,
                        rating = partnerInfo?.rating?.toFloat(),
                        totalDeliveries = partnerInfo?.totalDeliveries,
                        status = partnerInfo?.status
                    )
                )
            }
            is NetworkResult.ApiError -> NetworkResult.ApiError(result.code, result.message)
            is NetworkResult.NetworkError -> NetworkResult.NetworkError(result.exception)
            is NetworkResult.UnknownError -> NetworkResult.UnknownError(result.exception)
        }
    }

    override suspend fun setupPassword(
        setupToken: String,
        newPassword: String
    ): NetworkResult<Boolean> {
        return safeApiCall(dispatchers.io) {
            authApiService.setupPassword(
                SetupPasswordRequestDto(
                    setupToken = setupToken,
                    newPassword = newPassword
                )
            )
            true
        }
    }

    override suspend fun forgotPassword(identifier: String): NetworkResult<Boolean> {
        return safeApiCall(dispatchers.io) {
            authApiService.forgotPassword(ForgotPasswordRequestDto(identifier = identifier))
            true
        }
    }

    override suspend fun resetPassword(
        resetToken: String,
        newPassword: String
    ): NetworkResult<Boolean> {
        return safeApiCall(dispatchers.io) {
            authApiService.resetPassword(
                ResetPasswordRequestDto(
                    resetToken = resetToken,
                    newPassword = newPassword
                )
            )
            true
        }
    }

    override suspend fun refreshToken(): NetworkResult<Boolean> {
        val currentRefresh = sessionManager.getRefreshTokenSync()
        if (currentRefresh.isNullOrBlank()) {
            return NetworkResult.ApiError(401, "No refresh token available.")
        }
        return when (val result = safeApiCall(dispatchers.io) {
            authApiService.refreshToken(RefreshTokenRequestDto(refreshToken = currentRefresh))
        }) {
            is NetworkResult.Success -> {
                val resp = result.data
                val newToken = resp.data?.token ?: resp.token
                val newRefresh = resp.data?.refreshToken ?: resp.refreshToken
                if (!newToken.isNullOrBlank()) {
                    sessionManager.saveAuthToken(newToken)
                }
                if (!newRefresh.isNullOrBlank()) {
                    sessionManager.saveRefreshToken(newRefresh)
                }
                NetworkResult.Success(true)
            }
            is NetworkResult.ApiError -> NetworkResult.ApiError(result.code, result.message)
            is NetworkResult.NetworkError -> NetworkResult.NetworkError(result.exception)
            is NetworkResult.UnknownError -> NetworkResult.UnknownError(result.exception)
        }
    }

    override suspend fun getPartnerProfile(): NetworkResult<DeliveryPartner> {
        return when (val result = safeApiCall(dispatchers.io) {
            authApiService.getProfile()
        }) {
            is NetworkResult.Success -> {
                val profile = result.data.data
                if (profile != null) {
                    NetworkResult.Success(
                        DeliveryPartner(
                            id = profile.id,
                            name = profile.name,
                            phoneNumber = profile.phone ?: "",
                            email = profile.email,
                            address = profile.address,
                            pincode = profile.pincode,
                            isOnline = profile.isOnline,
                            kycStatus = parseKycStatus(profile.kycStatus),
                            vehicleType = profile.vehicleType,
                            vehicleRegistrationNumber = profile.vehicleRegistrationNumber,
                            rating = profile.rating?.toFloat(),
                            totalDeliveries = profile.totalDeliveries,
                            status = profile.status
                        )
                    )
                } else {
                    NetworkResult.ApiError(500, "Empty profile data received.")
                }
            }
            is NetworkResult.ApiError -> NetworkResult.ApiError(result.code, result.message)
            is NetworkResult.NetworkError -> NetworkResult.NetworkError(result.exception)
            is NetworkResult.UnknownError -> NetworkResult.UnknownError(result.exception)
        }
    }

    override suspend fun updatePartnerProfile(
        phone: String?,
        vehicleRegNumber: String?,
        name: String?,
        email: String?,
        address: String?,
        pincode: String?
    ): NetworkResult<DeliveryPartner> {
        val updateCall = safeApiCall(dispatchers.io) {
            authApiService.updateProfile(
                UpdateProfileRequestDto(
                    name = name,
                    email = email,
                    phone = phone,
                    address = address,
                    pincode = pincode,
                    vehicleRegistrationNumber = vehicleRegNumber
                )
            )
        }
        return when (updateCall) {
            is NetworkResult.Success -> getPartnerProfile()
            is NetworkResult.ApiError -> NetworkResult.ApiError(updateCall.code, updateCall.message)
            is NetworkResult.NetworkError -> NetworkResult.NetworkError(updateCall.exception)
            is NetworkResult.UnknownError -> NetworkResult.UnknownError(updateCall.exception)
        }
    }

    override suspend fun uploadKycDocument(
        documentType: String,
        file: File,
        mimeType: String
    ): NetworkResult<KycDocumentItemDto> {
        return safeApiCall(dispatchers.io) {
            val typeBody = documentType.toRequestBody("text/plain".toMediaTypeOrNull())
            val fileBody = file.asRequestBody(mimeType.toMediaTypeOrNull())
            val part = MultipartBody.Part.createFormData("file", file.name, fileBody)
            val resp = authApiService.uploadKycDocument(typeBody, part)
            resp.data ?: KycDocumentItemDto()
        }
    }

    override suspend fun submitKyc(
        drivingLicenseNumber: String,
        aadhaarNumber: String,
        bankAccountNumber: String,
        bankIfscCode: String,
        bankAccountHolderName: String,
        panNumber: String?
    ): NetworkResult<Boolean> {
        return safeApiCall(dispatchers.io) {
            authApiService.submitKyc(
                KycSubmitRequestDto(
                    drivingLicenseNumber = drivingLicenseNumber,
                    aadhaarNumber = aadhaarNumber,
                    bankAccountNumber = bankAccountNumber,
                    bankIfscCode = bankIfscCode,
                    bankAccountHolderName = bankAccountHolderName,
                    panNumber = panNumber
                )
            )
            true
        }
    }

    override suspend fun getKycStatus(): NetworkResult<KycStatusDataDto> {
        return safeApiCall(dispatchers.io) {
            val resp = authApiService.getKycStatus()
            resp.data ?: KycStatusDataDto(partnerId = "")
        }
    }

    override suspend fun logout(): NetworkResult<Boolean> {
        sessionManager.clearSession()
        return safeApiCall(dispatchers.io) {
            try {
                authApiService.logout()
            } catch (_: Exception) {}
            true
        }
    }

    private fun parseKycStatus(statusStr: String): KycStatus {
        return when (statusStr.uppercase().trim()) {
            "APPROVED", "VERIFIED" -> KycStatus.APPROVED
            "UNDER_REVIEW", "PENDING", "INCOMPLETE" -> KycStatus.PENDING
            "REJECTED" -> KycStatus.REJECTED
            "DOCUMENTS_SUBMITTED" -> KycStatus.DOCUMENTS_SUBMITTED
            else -> KycStatus.NOT_STARTED
        }
    }
}
