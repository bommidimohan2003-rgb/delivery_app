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
    LENDER_REACHED,
    ITEM_VERIFIED,
    OUT_FOR_DELIVERY,
    CUSTOMER_REACHED,
    DELIVERED,
    PICKUP_FAILED,
    DELIVERY_FAILED,
    CANCELLED
}
