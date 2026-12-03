package com.payent.delivery.data.remote.dto

import com.google.gson.annotations.SerializedName

data class StatusUpdateRequestDto(
    @SerializedName("isOnline")
    val isOnline: Boolean
)

data class StatusUpdateResponseDto(
    val success: Boolean = true,
    @SerializedName("isOnline")
    val isOnline: Boolean = false,
    @SerializedName("isBusy")
    val isBusy: Boolean = false
)

data class LocationUpdateRequestDto(
    val latitude: Double,
    val longitude: Double,
    @SerializedName("locationName")
    val locationName: String? = null
)

data class LocationUpdateResponseDto(
    val success: Boolean = true,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    @SerializedName("locationName")
    val locationName: String = ""
)

data class AvailableAssignmentsResponseDto(
    val success: Boolean = true,
    @SerializedName("isEligible")
    val isEligible: Boolean = true,
    @SerializedName("ineligibilityReason")
    val ineligibilityReason: String? = null,
    val count: Int = 0,
    @SerializedName("availableAssignments")
    val availableAssignments: List<AssignmentDto> = emptyList()
)

data class AssignmentDto(
    @SerializedName("assignmentId")
    val assignmentId: String,
    @SerializedName("deliveryId")
    val deliveryId: String,
    @SerializedName("bookingId")
    val bookingId: String? = null,
    @SerializedName("deliveryType")
    val deliveryType: String = "OUTBOUND",
    @SerializedName("productTitle")
    val productTitle: String? = null,
    @SerializedName("productImage")
    val productImage: String? = null,
    @SerializedName("rentalPeriod")
    val rentalPeriod: String? = null,
    @SerializedName("payoutAmount")
    val payoutAmount: Double? = null,
    @SerializedName("pickupGeneralArea")
    val pickupGeneralArea: String = "",
    @SerializedName("dropGeneralArea")
    val dropGeneralArea: String = "",
    @SerializedName("expiresAt")
    val expiresAt: String = "",
    @SerializedName("secondsRemaining")
    val secondsRemaining: Int = 0
)

data class AcceptAssignmentResponseDto(
    val success: Boolean = true,
    val message: String? = null,
    @SerializedName("assignmentId")
    val assignmentId: String? = null,
    @SerializedName("deliveryId")
    val deliveryId: String? = null,
    val status: String? = null,
    @SerializedName("assignedAt")
    val assignedAt: String? = null
)

data class RejectAssignmentRequestDto(
    @SerializedName("rejectionReason")
    val rejectionReason: String? = null
)

data class RejectAssignmentResponseDto(
    val success: Boolean = true,
    val message: String? = null,
    @SerializedName("consecutiveRejections")
    val consecutiveRejections: Int = 0,
    @SerializedName("inCooldown")
    val inCooldown: Boolean = false,
    @SerializedName("cooldownUntil")
    val cooldownUntil: String? = null
)

data class ActiveDeliveryResponseDto(
    val success: Boolean = true,
    @SerializedName("hasActiveDelivery")
    val hasActiveDelivery: Boolean = false,
    val delivery: ActiveDeliveryDto? = null
)

data class ActiveDeliveryDto(
    @SerializedName("deliveryId")
    val deliveryId: String,
    @SerializedName("bookingId")
    val bookingId: String? = null,
    @SerializedName("deliveryType")
    val deliveryType: String = "OUTBOUND",
    val status: String,
    val pickup: LocationInfoDto = LocationInfoDto(),
    val drop: DropLocationInfoDto = DropLocationInfoDto(),
    @SerializedName("nextValidStep")
    val nextValidStep: String? = null,
    @SerializedName("allowedNextSteps")
    val allowedNextSteps: List<String> = emptyList(),
    @SerializedName("updatedAt")
    val updatedAt: String? = null
)

data class LocationInfoDto(
    val address: String? = null,
    @SerializedName("contactPhone")
    val contactPhone: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
)

data class DropLocationInfoDto(
    val address: String? = null,
    @SerializedName("contactPhone")
    val contactPhone: String? = null,
    @SerializedName("fullAddressMasked")
    val fullAddressMasked: Boolean = true,
    val latitude: Double? = null,
    val longitude: Double? = null
)

data class DeliveryStepRequestDto(
    @SerializedName("stepAction")
    val stepAction: String,
    val notes: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null
)

data class DeliveryStepResponseDto(
    val success: Boolean = true,
    @SerializedName("deliveryId")
    val deliveryId: String? = null,
    @SerializedName("previousStatus")
    val previousStatus: String? = null,
    @SerializedName("newStatus")
    val newStatus: String? = null,
    @SerializedName("isTerminal")
    val isTerminal: Boolean = false,
    @SerializedName("updatedAt")
    val updatedAt: String? = null
)

data class DeliveryHistoryResponseDto(
    val success: Boolean = true,
    val total: Int = 0,
    val limit: Int = 20,
    val offset: Int = 0,
    val deliveries: List<HistoryDeliveryItemDto> = emptyList()
)

data class HistoryDeliveryItemDto(
    @SerializedName("deliveryId")
    val deliveryId: String,
    @SerializedName("bookingId")
    val bookingId: String? = null,
    @SerializedName("deliveryType")
    val deliveryType: String = "OUTBOUND",
    val status: String,
    val pickup: HistoryLocationDto? = null,
    val drop: HistoryLocationDto? = null,
    @SerializedName("completedAt")
    val completedAt: String? = null,
    @SerializedName("createdAt")
    val createdAt: String? = null
)

data class HistoryLocationDto(
    val address: String? = null,
    @SerializedName("contactPhone")
    val contactPhone: String? = null
)
