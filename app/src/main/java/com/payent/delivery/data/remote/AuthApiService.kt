package com.payent.delivery.data.remote

import com.payent.delivery.data.remote.dto.AuthResponseDto
import com.payent.delivery.data.remote.dto.ForgotPasswordRequestDto
import com.payent.delivery.data.remote.dto.GenericResponseDto
import com.payent.delivery.data.remote.dto.KycDocumentUploadResponseDto
import com.payent.delivery.data.remote.dto.KycStatusResponseDto
import com.payent.delivery.data.remote.dto.KycSubmitRequestDto
import com.payent.delivery.data.remote.dto.LoginRequestDto
import com.payent.delivery.data.remote.dto.ProfileResponseDto
import com.payent.delivery.data.remote.dto.RefreshTokenRequestDto
import com.payent.delivery.data.remote.dto.RegisterRequestDto
import com.payent.delivery.data.remote.dto.RegisterResponseDto
import com.payent.delivery.data.remote.dto.ResetPasswordRequestDto
import com.payent.delivery.data.remote.dto.SendOtpRequestDto
import com.payent.delivery.data.remote.dto.SendOtpResponseDto
import com.payent.delivery.data.remote.dto.SetupPasswordRequestDto
import com.payent.delivery.data.remote.dto.UpdateProfileRequestDto
import com.payent.delivery.data.remote.dto.VerifyOtpRequestDto
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part

interface AuthApiService {

    @POST("api/delivery-partner/register")
    suspend fun register(@Body request: RegisterRequestDto): RegisterResponseDto

    @POST("api/delivery-partner/auth/send-otp")
    suspend fun sendOtp(@Body request: SendOtpRequestDto): SendOtpResponseDto

    @POST("api/delivery-partner/auth/verify-otp")
    suspend fun verifyOtp(@Body request: VerifyOtpRequestDto): GenericResponseDto

    @POST("api/delivery-partner/auth/login")
    suspend fun login(@Body request: LoginRequestDto): AuthResponseDto

    @POST("api/delivery-partner/auth/mpin/setup")
    suspend fun setupMpin(@Body request: com.payent.delivery.data.remote.dto.MpinRequestDto): GenericResponseDto

    @POST("api/delivery-partner/auth/mpin/login")
    suspend fun loginWithMpin(@Body request: com.payent.delivery.data.remote.dto.MpinRequestDto): AuthResponseDto

    @POST("api/delivery-partner/auth/setup-password")
    suspend fun setupPassword(@Body request: SetupPasswordRequestDto): GenericResponseDto

    @POST("api/delivery-partner/auth/refresh")
    suspend fun refreshToken(@Body request: RefreshTokenRequestDto): AuthResponseDto

    @POST("api/delivery-partner/auth/logout")
    suspend fun logout(): GenericResponseDto

    @POST("api/delivery-partner/auth/forgot-password")
    suspend fun forgotPassword(@Body request: ForgotPasswordRequestDto): GenericResponseDto

    @POST("api/delivery-partner/auth/reset-password")
    suspend fun resetPassword(@Body request: ResetPasswordRequestDto): GenericResponseDto

    @GET("api/delivery-partner/profile")
    suspend fun getProfile(): ProfileResponseDto

    @PUT("api/delivery-partner/profile")
    suspend fun updateProfile(@Body request: UpdateProfileRequestDto): GenericResponseDto

    @Multipart
    @POST("api/delivery-partner/kyc/documents")
    suspend fun uploadKycDocument(
        @Part("document_type") documentType: RequestBody,
        @Part file: MultipartBody.Part
    ): KycDocumentUploadResponseDto

    @POST("api/delivery-partner/kyc")
    suspend fun submitKyc(@Body request: KycSubmitRequestDto): GenericResponseDto

    @GET("api/delivery-partner/kyc/status")
    suspend fun getKycStatus(): KycStatusResponseDto
}
