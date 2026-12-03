package com.payent.delivery.data.repository

import com.payent.delivery.core.common.DispatcherProvider
import com.payent.delivery.core.network.NetworkResult
import com.payent.delivery.core.network.safeApiCall
import com.payent.delivery.data.remote.DeliveryApiService
import com.payent.delivery.data.remote.dto.ActiveDeliveryDto
import com.payent.delivery.data.remote.dto.AssignmentDto
import com.payent.delivery.data.remote.dto.DeliveryHistoryResponseDto
import com.payent.delivery.data.remote.dto.DeliveryStepRequestDto
import com.payent.delivery.data.remote.dto.DeliveryStepResponseDto
import com.payent.delivery.data.remote.dto.RejectAssignmentRequestDto
import com.payent.delivery.data.remote.dto.RejectAssignmentResponseDto
import com.payent.delivery.data.remote.dto.StatusUpdateRequestDto
import com.payent.delivery.data.remote.dto.StatusUpdateResponseDto
import com.payent.delivery.domain.model.Order
import com.payent.delivery.domain.model.OrderStatus
import com.payent.delivery.domain.repository.OrdersRepository
import java.util.UUID

class OrdersRepositoryImpl(
    private val deliveryApiService: DeliveryApiService,
    private val dispatchers: DispatcherProvider
) : OrdersRepository {

    override suspend fun getAvailableAssignments(): NetworkResult<List<AssignmentDto>> {
        return when (val result = safeApiCall(dispatchers.io) {
            deliveryApiService.getAvailableAssignments()
        }) {
            is NetworkResult.Success -> NetworkResult.Success(result.data.availableAssignments)
            is NetworkResult.ApiError -> NetworkResult.ApiError(result.code, result.message)
            is NetworkResult.NetworkError -> NetworkResult.NetworkError(result.exception)
            is NetworkResult.UnknownError -> NetworkResult.UnknownError(result.exception)
        }
    }

    override suspend fun getAvailableOrders(): NetworkResult<List<Order>> {
        return when (val result = getAvailableAssignments()) {
            is NetworkResult.Success -> {
                val orders = result.data.map { dto ->
                    Order(
                        id = dto.assignmentId,
                        orderNumber = dto.bookingId ?: dto.assignmentId,
                        vendorName = dto.productTitle?.takeIf { it.isNotBlank() } ?: "Vendor (${dto.pickupGeneralArea})",
                        vendorAddress = dto.pickupGeneralArea,
                        deliveryAddress = dto.dropGeneralArea,
                        rentalPeriod = dto.rentalPeriod?.takeIf { it.isNotBlank() }
                            ?: "${dto.deliveryType} Delivery (${dto.secondsRemaining}s remaining)",
                        payoutAmount = dto.payoutAmount ?: 50.0,
                        status = OrderStatus.AVAILABLE
                    )
                }
                NetworkResult.Success(orders)
            }
            is NetworkResult.ApiError -> NetworkResult.ApiError(result.code, result.message)
            is NetworkResult.NetworkError -> NetworkResult.NetworkError(result.exception)
            is NetworkResult.UnknownError -> NetworkResult.UnknownError(result.exception)
        }
    }

    override suspend fun getActiveDelivery(): NetworkResult<ActiveDeliveryDto?> {
        return when (val result = safeApiCall(dispatchers.io) {
            deliveryApiService.getActiveDelivery()
        }) {
            is NetworkResult.Success -> {
                val active = if (result.data.hasActiveDelivery) result.data.delivery else null
                NetworkResult.Success(active)
            }
            is NetworkResult.ApiError -> NetworkResult.ApiError(result.code, result.message)
            is NetworkResult.NetworkError -> NetworkResult.NetworkError(result.exception)
            is NetworkResult.UnknownError -> NetworkResult.UnknownError(result.exception)
        }
    }

    override suspend fun getActiveOrders(): NetworkResult<List<Order>> {
        return when (val result = getActiveDelivery()) {
            is NetworkResult.Success -> {
                val active = result.data
                if (active != null) {
                    val order = Order(
                        id = active.deliveryId,
                        orderNumber = active.bookingId ?: active.deliveryId,
                        vendorName = "Equipment Vendor",
                        vendorAddress = active.pickup.address ?: "Vendor Location",
                        deliveryAddress = active.drop.address ?: "Customer Location",
                        rentalPeriod = "${active.deliveryType} (${active.status})",
                        payoutAmount = 50.0,
                        status = mapStatusToOrderStatus(active.status),
                        vendorLatitude = active.pickup.latitude ?: 12.9716,
                        vendorLongitude = active.pickup.longitude ?: 77.5946,
                        deliveryLatitude = active.drop.latitude ?: 12.9352,
                        deliveryLongitude = active.drop.longitude ?: 77.6245
                    )
                    NetworkResult.Success(listOf(order))
                } else {
                    NetworkResult.Success(emptyList())
                }
            }
            is NetworkResult.ApiError -> NetworkResult.ApiError(result.code, result.message)
            is NetworkResult.NetworkError -> NetworkResult.NetworkError(result.exception)
            is NetworkResult.UnknownError -> NetworkResult.UnknownError(result.exception)
        }
    }

    override suspend fun getOrderHistory(limit: Int, offset: Int): NetworkResult<DeliveryHistoryResponseDto> {
        return safeApiCall(dispatchers.io) {
            deliveryApiService.getDeliveryHistory(limit = limit, offset = offset)
        }
    }

    override suspend fun acceptOrder(orderId: String, idempotencyKey: String?): NetworkResult<Order> {
        val key = idempotencyKey ?: UUID.randomUUID().toString()
        return when (val result = safeApiCall(dispatchers.io) {
            deliveryApiService.acceptAssignment(assignmentId = orderId, idempotencyKey = key)
        }) {
            is NetworkResult.Success -> {
                val resp = result.data
                NetworkResult.Success(
                    Order(
                        id = resp.deliveryId ?: orderId,
                        orderNumber = resp.assignmentId ?: orderId,
                        vendorName = "Equipment Vendor",
                        vendorAddress = "Vendor Facility",
                        deliveryAddress = "Customer Location (Masked)",
                        rentalPeriod = "Active Delivery",
                        payoutAmount = 50.0,
                        status = OrderStatus.ACCEPTED
                    )
                )
            }
            is NetworkResult.ApiError -> NetworkResult.ApiError(result.code, result.message)
            is NetworkResult.NetworkError -> NetworkResult.NetworkError(result.exception)
            is NetworkResult.UnknownError -> NetworkResult.UnknownError(result.exception)
        }
    }

    override suspend fun rejectAssignment(
        assignmentId: String,
        reason: String?
    ): NetworkResult<RejectAssignmentResponseDto> {
        return safeApiCall(dispatchers.io) {
            deliveryApiService.rejectAssignment(
                assignmentId = assignmentId,
                body = RejectAssignmentRequestDto(rejectionReason = reason)
            )
        }
    }

    override suspend fun progressStep(
        deliveryId: String,
        stepAction: String,
        idempotencyKey: String,
        notes: String?,
        latitude: Double?,
        longitude: Double?
    ): NetworkResult<DeliveryStepResponseDto> {
        return safeApiCall(dispatchers.io) {
            deliveryApiService.progressDeliveryStep(
                deliveryId = deliveryId,
                idempotencyKey = idempotencyKey,
                body = DeliveryStepRequestDto(
                    stepAction = stepAction,
                    notes = notes,
                    latitude = latitude,
                    longitude = longitude
                )
            )
        }
    }

    override suspend fun updateAvailabilityStatus(isOnline: Boolean): NetworkResult<StatusUpdateResponseDto> {
        return safeApiCall(dispatchers.io) {
            deliveryApiService.updateAvailabilityStatus(
                StatusUpdateRequestDto(isOnline = isOnline)
            )
        }
    }

    override suspend fun updatePartnerLocation(
        latitude: Double,
        longitude: Double,
        locationName: String?
    ): NetworkResult<com.payent.delivery.data.remote.dto.LocationUpdateResponseDto> {
        return safeApiCall(dispatchers.io) {
            deliveryApiService.updatePartnerLocation(
                com.payent.delivery.data.remote.dto.LocationUpdateRequestDto(
                    latitude = latitude,
                    longitude = longitude,
                    locationName = locationName
                )
            )
        }
    }

    private fun mapStatusToOrderStatus(backendStatus: String): OrderStatus {
        return when (backendStatus.uppercase()) {
            "ASSIGNED" -> OrderStatus.ASSIGNED
            "LENDER_REACHED" -> OrderStatus.LENDER_REACHED
            "ITEM_VERIFIED" -> OrderStatus.ITEM_VERIFIED
            "OUT_FOR_DELIVERY" -> OrderStatus.OUT_FOR_DELIVERY
            "CUSTOMER_REACHED" -> OrderStatus.CUSTOMER_REACHED
            "DELIVERED" -> OrderStatus.DELIVERED
            "CANCELLED" -> OrderStatus.CANCELLED
            "PICKUP_FAILED" -> OrderStatus.PICKUP_FAILED
            "DELIVERY_FAILED" -> OrderStatus.DELIVERY_FAILED
            else -> OrderStatus.ASSIGNED
        }
    }
}
