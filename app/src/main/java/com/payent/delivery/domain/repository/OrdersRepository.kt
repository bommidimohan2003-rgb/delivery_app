package com.payent.delivery.domain.repository

import com.payent.delivery.core.network.NetworkResult
import com.payent.delivery.data.remote.dto.ActiveDeliveryDto
import com.payent.delivery.data.remote.dto.AssignmentDto
import com.payent.delivery.data.remote.dto.DeliveryHistoryResponseDto
import com.payent.delivery.data.remote.dto.DeliveryStepResponseDto
import com.payent.delivery.data.remote.dto.RejectAssignmentResponseDto
import com.payent.delivery.data.remote.dto.StatusUpdateResponseDto
import com.payent.delivery.domain.model.Order

interface OrdersRepository {
    suspend fun getAvailableOrders(): NetworkResult<List<Order>>
    suspend fun getAvailableAssignments(): NetworkResult<List<AssignmentDto>>
    suspend fun getActiveOrders(): NetworkResult<List<Order>>
    suspend fun getActiveDelivery(): NetworkResult<ActiveDeliveryDto?>
    suspend fun getOrderHistory(limit: Int = 20, offset: Int = 0): NetworkResult<DeliveryHistoryResponseDto>
    suspend fun acceptOrder(orderId: String, idempotencyKey: String? = null): NetworkResult<Order>
    suspend fun rejectAssignment(assignmentId: String, reason: String? = null): NetworkResult<RejectAssignmentResponseDto>
    suspend fun progressStep(
        deliveryId: String,
        stepAction: String,
        idempotencyKey: String,
        notes: String? = null,
        latitude: Double? = null,
        longitude: Double? = null
    ): NetworkResult<DeliveryStepResponseDto>
    suspend fun updateAvailabilityStatus(isOnline: Boolean): NetworkResult<StatusUpdateResponseDto>
    suspend fun updatePartnerLocation(
        latitude: Double,
        longitude: Double,
        locationName: String? = null
    ): NetworkResult<com.payent.delivery.data.remote.dto.LocationUpdateResponseDto> =
        NetworkResult.Success(
            com.payent.delivery.data.remote.dto.LocationUpdateResponseDto(
                success = true,
                latitude = latitude,
                longitude = longitude,
                locationName = locationName ?: ""
            )
        )
}
