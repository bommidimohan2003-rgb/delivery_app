package com.payent.delivery.feature.orders

import com.payent.delivery.data.remote.dto.ActiveDeliveryDto
import com.payent.delivery.data.remote.dto.AssignmentDto
import com.payent.delivery.domain.model.KycStatus
import com.payent.delivery.domain.model.Order

data class OrdersUiState(
    val selectedTab: OrderTab = OrderTab.AVAILABLE,
    val availableOrders: List<Order> = emptyList(),
    val availableAssignments: List<AssignmentDto> = emptyList(),
    val activeOrders: List<Order> = emptyList(),
    val completedOrders: List<Order> = emptyList(),
    val activeDelivery: ActiveDeliveryDto? = null,
    val allowedNextSteps: List<String> = emptyList(),
    val selectedOrderForDetails: Order? = null,
    val showAcceptConfirmationDialog: Boolean = false,
    val orderToAccept: Order? = null,
    val acceptNoticeMessage: String? = null,

    // Online / Acceptance Eligibility State
    val isOnline: Boolean = true,
    val showOfflineWarningDialog: Boolean = false,
    val isAcceptingOrder: Boolean = false,

    // KYC Verification Order Acceptance Blocking State
    val partnerKycStatus: KycStatus = KycStatus.VERIFIED,
    val showKycRequiredDialog: Boolean = false,

    // Live GPS and Navigation State
    val partnerLatitude: Double? = null,
    val partnerLongitude: Double? = null,
    val partnerResolvedAddress: String? = null,
    val isLocationPermissionGranted: Boolean = false,
    val isGpsEnabled: Boolean = true,
    val isResolvingLocation: Boolean = false,
    val locationErrorMessage: String? = null,

    // Idempotency & Step Progression State
    val lastUsedIdempotencyKey: String? = null,
    val lastFailedAssignmentId: String? = null,
    val rejectionCooldownMessage: String? = null,

    val isProgressingStep: Boolean = false,
    val activeStepAction: String? = null,
    val stepIdempotencyKey: String? = null,
    val stepErrorMessage: String? = null,

    val isLoading: Boolean = false,
    val errorMessage: String? = null,

    // Legacy Journey Compatibility State
    val hasOpenProblemReport: Boolean = false,
    val problemReportSummary: String? = null,
    val isInspectionMarkedComplete: Boolean = false,
    val isCheckItemProductCorrect: Boolean = false,
    val isCheckItemConditionInspected: Boolean = false,
    val isCheckItemAccessoriesPresent: Boolean = false,
    val isCheckItemMatchesOrder: Boolean = false,
    val isCheckItemRenterInspected: Boolean = false,
    val isDeliveryCompleted: Boolean = false,
    val customerPinInput: String = "",
    val customerPinError: String? = null,
    val isRenterPinSimulated: Boolean = false,
    val isArrivedAtRenter: Boolean = false,
    val renterOtpInput: String = "",
    val renterOtpError: String? = null,
    val isArrivedAtVendor: Boolean = false,
    val vendorOtpInput: String = "",
    val vendorOtpError: String? = null,
    val isJourneyStarted: Boolean = false,
    val isVendorPinSimulated: Boolean = false,
    val isVendorPinRequestSent: Boolean = false,
    val isWaitingForVendorPin: Boolean = false,
    val vendorPinInput: String = "",
    val vendorPinError: String? = null,
    val isOtpRequested: Boolean = false,
    val isPickupCompleted: Boolean = false,
    val isDeliveryJourneyStarted: Boolean = false,
    val isRenterOtpVerified: Boolean = false,
    val isVendorOtpSent: Boolean = false,
    val selectedProblemCategory: String? = null,
    val problemDescription: String = "",
    val problemPhotoFileName: String? = null
)

enum class OrderTab {
    AVAILABLE,
    ACTIVE,
    HISTORY
}
