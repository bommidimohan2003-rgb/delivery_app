package com.payent.delivery.domain.model

data class Order(
    val id: String,
    val orderNumber: String,
    val vendorName: String,
    val vendorAddress: String,
    val deliveryAddress: String,
    val rentalPeriod: String,
    val payoutAmount: Double,
    val status: OrderStatus,
    val vendorLatitude: Double? = null,
    val vendorLongitude: Double? = null,
    val deliveryLatitude: Double? = null,
    val deliveryLongitude: Double? = null
)

enum class OrderStatus {
    AVAILABLE,
    ASSIGNED,
    ACCEPTED,
    JOURNEY_STARTED,
    ARRIVED_AT_VENDOR,
    VENDOR_PIN_SIMULATED,
    LENDER_REACHED,
    ITEM_VERIFIED,
    PICKUP_COMPLETED,
    DEMO_PICKUP_COMPLETED,
    DELIVERY_JOURNEY_STARTED,
    OUT_FOR_DELIVERY,
    ARRIVED_AT_RENTER,
    CUSTOMER_REACHED,
    DELIVERED,
    DELIVERY_DEMO_COMPLETED,
    PICKUP_FAILED,
    DELIVERY_FAILED,
    CANCELLED
}
