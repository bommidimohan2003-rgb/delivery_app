package com.payent.delivery.testutil

import com.payent.delivery.core.network.NetworkResult
import com.payent.delivery.data.remote.dto.ActiveDeliveryDto
import com.payent.delivery.data.remote.dto.AssignmentDto
import com.payent.delivery.data.remote.dto.DeliveryHistoryResponseDto
import com.payent.delivery.data.remote.dto.DeliveryStepResponseDto
import com.payent.delivery.data.remote.dto.KycDocumentItemDto
import com.payent.delivery.data.remote.dto.KycStatusDataDto
import com.payent.delivery.data.remote.dto.RegisterDataDto
import com.payent.delivery.data.remote.dto.RegisterResponseDto
import com.payent.delivery.data.remote.dto.RejectAssignmentResponseDto
import com.payent.delivery.data.remote.dto.StatusUpdateResponseDto
import com.payent.delivery.domain.model.AuthState
import com.payent.delivery.domain.model.DeliveryPartner
import com.payent.delivery.domain.model.KycStatus
import com.payent.delivery.domain.model.Order
import com.payent.delivery.domain.model.OrderStatus
import com.payent.delivery.domain.repository.AuthRepository
import com.payent.delivery.domain.repository.OrdersRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File

open class FakeAuthRepository(
    var partner: DeliveryPartner = DeliveryPartner(
        id = "1",
        name = "Test Partner",
        phoneNumber = "+1234567890",
        email = "test@example.com",
        kycStatus = KycStatus.VERIFIED
    )
) : AuthRepository {
    override val authStateFlow: Flow<AuthState> = MutableStateFlow(
        AuthState.Authenticated(
            partnerId = partner.id,
            name = partner.name,
            phoneNumber = partner.phoneNumber
        )
    )

    override suspend fun register(
        fullName: String,
        email: String,
        phoneNumber: String,
        vehicleType: String,
        vehicleRegNumber: String?
    ): NetworkResult<RegisterResponseDto> = NetworkResult.Success(
        RegisterResponseDto(
            success = true,
            message = "Registered",
            data = RegisterDataDto(
                partnerId = partner.id,
                name = fullName,
                email = email,
                phone = phoneNumber
            )
        )
    )

    override suspend fun login(partnerIdOrEmail: String, password: String): NetworkResult<DeliveryPartner> =
        NetworkResult.Success(partner)

    override suspend fun setupPassword(setupToken: String, newPassword: String): NetworkResult<Boolean> =
        NetworkResult.Success(true)

    override suspend fun forgotPassword(identifier: String): NetworkResult<Boolean> =
        NetworkResult.Success(true)

    override suspend fun resetPassword(resetToken: String, newPassword: String): NetworkResult<Boolean> =
        NetworkResult.Success(true)

    override suspend fun sendEmailOtp(email: String): NetworkResult<String?> =
        NetworkResult.Success("123456")

    override suspend fun verifyEmailOtp(email: String, otp: String): NetworkResult<Boolean> =
        NetworkResult.Success(true)

    override suspend fun refreshToken(): NetworkResult<Boolean> =
        NetworkResult.Success(true)

    override suspend fun updatePartnerProfile(
        phone: String?,
        vehicleRegNumber: String?
    ): NetworkResult<DeliveryPartner> =
        NetworkResult.Success(partner.copy(
            phoneNumber = phone ?: partner.phoneNumber,
            vehicleRegistrationNumber = vehicleRegNumber ?: partner.vehicleRegistrationNumber
        ))

    override suspend fun getPartnerProfile(): NetworkResult<DeliveryPartner> =
        NetworkResult.Success(partner)

    override suspend fun uploadKycDocument(documentType: String, file: File, mimeType: String): NetworkResult<KycDocumentItemDto> =
        NetworkResult.Success(KycDocumentItemDto(documentType = documentType))

    override suspend fun submitKyc(
        drivingLicenseNumber: String,
        aadhaarNumber: String,
        bankAccountNumber: String,
        bankIfscCode: String,
        bankAccountHolderName: String,
        panNumber: String?
    ): NetworkResult<Boolean> = NetworkResult.Success(true)

    override suspend fun getKycStatus(): NetworkResult<KycStatusDataDto> =
        NetworkResult.Success(KycStatusDataDto(partnerId = partner.id, status = "APPROVED"))

    override suspend fun logout(): NetworkResult<Boolean> =
        NetworkResult.Success(true)
}

open class FakeOrdersRepository : OrdersRepository {
    var availableList: List<Order> = emptyList()
    var activeList: List<Order> = emptyList()

    override suspend fun getAvailableOrders(): NetworkResult<List<Order>> =
        NetworkResult.Success(availableList)

    override suspend fun getAvailableAssignments(): NetworkResult<List<AssignmentDto>> =
        NetworkResult.Success(emptyList())

    override suspend fun getActiveOrders(): NetworkResult<List<Order>> =
        NetworkResult.Success(activeList)

    override suspend fun getActiveDelivery(): NetworkResult<ActiveDeliveryDto?> =
        NetworkResult.Success(null)

    override suspend fun getOrderHistory(limit: Int, offset: Int): NetworkResult<DeliveryHistoryResponseDto> =
        NetworkResult.Success(DeliveryHistoryResponseDto())

    override suspend fun acceptOrder(orderId: String, idempotencyKey: String?): NetworkResult<Order> =
        NetworkResult.Success(
            Order(
                id = orderId,
                orderNumber = "ORD-$orderId",
                vendorName = "Vendor Inc",
                vendorAddress = "Vendor St",
                deliveryAddress = "Renter St",
                rentalPeriod = "2 Days",
                payoutAmount = 50.0,
                status = OrderStatus.ACCEPTED
            )
        )

    override suspend fun rejectAssignment(assignmentId: String, reason: String?): NetworkResult<RejectAssignmentResponseDto> =
        NetworkResult.Success(RejectAssignmentResponseDto())

    override suspend fun progressStep(
        deliveryId: String,
        stepAction: String,
        idempotencyKey: String,
        notes: String?,
        latitude: Double?,
        longitude: Double?
    ): NetworkResult<DeliveryStepResponseDto> =
        NetworkResult.Success(DeliveryStepResponseDto(deliveryId = deliveryId, newStatus = stepAction))

    override suspend fun updateAvailabilityStatus(isOnline: Boolean): NetworkResult<StatusUpdateResponseDto> =
        NetworkResult.Success(StatusUpdateResponseDto(success = true, isOnline = isOnline, isBusy = false))
}
