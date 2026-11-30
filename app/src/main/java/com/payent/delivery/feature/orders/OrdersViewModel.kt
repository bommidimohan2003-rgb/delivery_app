package com.payent.delivery.feature.orders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.payent.delivery.core.alert.OrderAlertManager
import com.payent.delivery.core.network.NetworkResult
import com.payent.delivery.data.remote.dto.ActiveDeliveryDto
import com.payent.delivery.data.remote.dto.AssignmentDto
import com.payent.delivery.data.remote.dto.DeliveryStepResponseDto
import com.payent.delivery.domain.model.KycStatus
import com.payent.delivery.domain.model.Order
import com.payent.delivery.domain.model.OrderStatus
import com.payent.delivery.domain.repository.OrdersRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

class OrdersViewModel(
    private val ordersRepository: OrdersRepository,
    private val orderAlertManager: OrderAlertManager? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(OrdersUiState())
    val uiState: StateFlow<OrdersUiState> = _uiState.asStateFlow()

    private var pollingJob: Job? = null
    private var isScreenVisible: Boolean = false

    init {
        fetchOrders()
        refreshActiveDelivery()
    }

    fun setScreenVisible(visible: Boolean) {
        isScreenVisible = visible
        if (visible && _uiState.value.isOnline) {
            startPolling()
            refreshActiveDelivery()
        } else if (!visible) {
            stopPolling()
        }
    }

    fun updatePartnerKycStatus(status: KycStatus) {
        _uiState.update { it.copy(partnerKycStatus = status) }
    }

    fun updateOnlineStatus(isOnline: Boolean) {
        _uiState.update { it.copy(isOnline = isOnline) }
        if (isOnline && isScreenVisible) {
            startPolling()
        } else {
            stopPolling()
        }
    }

    fun startPolling() {
        if (!_uiState.value.isOnline || !isScreenVisible) return
        pollingJob?.cancel()
        pollingJob = viewModelScope.launch {
            while (isActive && _uiState.value.isOnline && isScreenVisible) {
                pollAvailableAssignments()
                delay(5000L)
            }
        }
    }

    fun stopPolling() {
        pollingJob?.cancel()
        pollingJob = null
    }

    suspend fun pollAvailableAssignments() {
        if (!_uiState.value.isOnline) return
        when (val result = ordersRepository.getAvailableAssignments()) {
            is NetworkResult.Success -> {
                val assignments = result.data
                _uiState.update { state ->
                    val mapped = assignments.map { dto ->
                        Order(
                            id = dto.assignmentId,
                            orderNumber = dto.bookingId ?: dto.assignmentId,
                            vendorName = "Vendor (${dto.pickupGeneralArea})",
                            vendorAddress = dto.pickupGeneralArea,
                            deliveryAddress = dto.dropGeneralArea,
                            rentalPeriod = "${dto.deliveryType} Delivery (${dto.secondsRemaining}s left)",
                            payoutAmount = 50.0,
                            status = OrderStatus.AVAILABLE
                        )
                    }
                    state.copy(
                        availableAssignments = assignments,
                        availableOrders = mapped
                    )
                }
            }
            else -> {}
        }
        refreshActiveDelivery()
    }

    fun refreshActiveDelivery() {
        viewModelScope.launch {
            when (val result = ordersRepository.getActiveDelivery()) {
                is NetworkResult.Success -> {
                    val active = result.data
                    _uiState.update { state ->
                        state.copy(
                            activeDelivery = active,
                            allowedNextSteps = active?.allowedNextSteps ?: emptyList()
                        )
                    }
                }
                else -> {}
            }
        }
    }

    fun rejectAssignment(assignmentId: String, reason: String? = null) {
        viewModelScope.launch {
            when (val result = ordersRepository.rejectAssignment(assignmentId, reason)) {
                is NetworkResult.Success -> {
                    val data = result.data
                    val cooldownMsg = if (data.inCooldown) {
                        "Cooldown active until ${data.cooldownUntil} due to consecutive rejections."
                    } else null

                    _uiState.update { state ->
                        state.copy(
                            availableOrders = state.availableOrders.filter { it.id != assignmentId },
                            availableAssignments = state.availableAssignments.filter { it.assignmentId != assignmentId },
                            rejectionCooldownMessage = cooldownMsg,
                            acceptNoticeMessage = "Assignment rejected."
                        )
                    }
                }
                is NetworkResult.ApiError -> {
                    _uiState.update { it.copy(errorMessage = result.message) }
                }
                else -> {}
            }
        }
    }

    fun progressDeliveryStep(
        stepAction: String,
        isRetry: Boolean = false,
        notes: String? = null,
        lat: Double? = null,
        lng: Double? = null,
        onSuccess: (DeliveryStepResponseDto) -> Unit = {}
    ) {
        val deliveryId = _uiState.value.activeDelivery?.deliveryId ?: return
        val currentKey = _uiState.value.stepIdempotencyKey

        val key = if (isRetry && currentKey != null) {
            currentKey
        } else {
            UUID.randomUUID().toString()
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isProgressingStep = true,
                    activeStepAction = stepAction,
                    stepIdempotencyKey = key,
                    stepErrorMessage = null
                )
            }
            when (val result = ordersRepository.progressStep(deliveryId, stepAction, key, notes, lat, lng)) {
                is NetworkResult.Success -> {
                    val stepData = result.data
                    _uiState.update { state ->
                        state.copy(
                            isProgressingStep = false,
                            activeStepAction = null,
                            stepIdempotencyKey = null,
                            stepErrorMessage = null,
                            acceptNoticeMessage = "Step progressed to ${stepData.newStatus}."
                        )
                    }
                    refreshActiveDelivery()
                    onSuccess(stepData)
                }
                is NetworkResult.ApiError -> {
                    val isConflict = result.code == 409
                    val errorMsg = if (isConflict) {
                        "Step was already processed or status has updated."
                    } else {
                        result.message ?: "Failed to progress step (${result.code})"
                    }
                    _uiState.update {
                        it.copy(
                            isProgressingStep = false,
                            activeStepAction = if (isConflict) null else stepAction,
                            stepIdempotencyKey = if (isConflict) null else key,
                            stepErrorMessage = errorMsg
                        )
                    }
                    if (isConflict) {
                        refreshActiveDelivery()
                    }
                }
                is NetworkResult.NetworkError, is NetworkResult.UnknownError -> {
                    _uiState.update {
                        it.copy(
                            isProgressingStep = false,
                            activeStepAction = stepAction,
                            stepIdempotencyKey = key,
                            stepErrorMessage = "Network failure progressing step. Tap Retry to resend safely."
                        )
                    }
                }
            }
        }
    }

    fun dismissOfflineWarningDialog() {
        _uiState.update { it.copy(showOfflineWarningDialog = false, orderToAccept = null) }
    }

    fun selectTab(tab: OrderTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun fetchOrders() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val availableResult = ordersRepository.getAvailableOrders()
            val activeResult = ordersRepository.getActiveOrders()

            _uiState.update { state ->
                val availList = (availableResult as? NetworkResult.Success)?.data ?: emptyList()
                val activeList = (activeResult as? NetworkResult.Success)?.data ?: emptyList()

                state.copy(
                    isLoading = false,
                    availableOrders = availList,
                    activeOrders = activeList
                )
            }
        }
    }

    fun openOrderDetails(order: Order) {
        orderAlertManager?.acknowledgeAlert(order.id)
        _uiState.update { it.copy(selectedOrderForDetails = order) }
    }

    fun closeOrderDetails() {
        _uiState.update { it.copy(selectedOrderForDetails = null) }
    }

    fun requestAcceptOrder(order: Order) {
        if (!_uiState.value.isOnline) {
            _uiState.update {
                it.copy(
                    showOfflineWarningDialog = true,
                    orderToAccept = order
                )
            }
            return
        }

        val kycStatus = _uiState.value.partnerKycStatus
        if (!kycStatus.isApproved) {
            _uiState.update {
                it.copy(
                    showKycRequiredDialog = true,
                    orderToAccept = order
                )
            }
            return
        }

        if (_uiState.value.activeOrders.any { it.id == order.id }) {
            _uiState.update {
                it.copy(
                    errorMessage = "Order ${order.orderNumber} is already in your active deliveries."
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                showAcceptConfirmationDialog = true,
                orderToAccept = order
            )
        }
    }

    fun dismissKycRequiredDialog() {
        _uiState.update {
            it.copy(
                showKycRequiredDialog = false,
                orderToAccept = null
            )
        }
    }

    fun cancelAcceptOrder() {
        _uiState.update {
            it.copy(
                showAcceptConfirmationDialog = false,
                orderToAccept = null
            )
        }
    }

    fun confirmAcceptOrder(onSuccess: (Order) -> Unit = {}) {
        val order = _uiState.value.orderToAccept ?: return
        if (!_uiState.value.isOnline) {
            _uiState.update {
                it.copy(
                    showAcceptConfirmationDialog = false,
                    showOfflineWarningDialog = true
                )
            }
            return
        }

        val kycStatus = _uiState.value.partnerKycStatus
        if (!kycStatus.isApproved) {
            _uiState.update {
                it.copy(
                    showKycRequiredDialog = true,
                    showAcceptConfirmationDialog = false
                )
            }
            return
        }

        // Live backend acceptance flow with Idempotency-Key
        val key = _uiState.value.lastUsedIdempotencyKey ?: UUID.randomUUID().toString()
        viewModelScope.launch {
            _uiState.update { it.copy(isAcceptingOrder = true, errorMessage = null, lastUsedIdempotencyKey = key) }
            when (val result = ordersRepository.acceptOrder(order.id, key)) {
                is NetworkResult.Success -> {
                    val acceptedOrder = result.data
                    _uiState.update { state ->
                        val updatedAvailable = state.availableOrders.filter { it.id != order.id }
                        val updatedActive = state.activeOrders.filter { it.id != acceptedOrder.id } + acceptedOrder

                        state.copy(
                            isAcceptingOrder = false,
                            showAcceptConfirmationDialog = false,
                            orderToAccept = null,
                            lastUsedIdempotencyKey = null,
                            availableOrders = updatedAvailable,
                            activeOrders = updatedActive,
                            selectedOrderForDetails = acceptedOrder,
                            selectedTab = OrderTab.ACTIVE,
                            acceptNoticeMessage = "Order ${acceptedOrder.orderNumber} accepted successfully!"
                        )
                    }
                    orderAlertManager?.onOrderAccepted(acceptedOrder.id)
                    refreshActiveDelivery()
                    onSuccess(acceptedOrder)
                }
                is NetworkResult.ApiError -> {
                    val isConflict = result.code == 409 || (result.message?.contains("ASSIGNMENT_ALREADY_CLAIMED", ignoreCase = true) == true)
                    val notice = if (isConflict) {
                        "Offer already claimed or expired by another partner."
                    } else {
                        result.message ?: "Failed to accept order (${result.code})"
                    }

                    _uiState.update { state ->
                        state.copy(
                            isAcceptingOrder = false,
                            showAcceptConfirmationDialog = false,
                            orderToAccept = null,
                            lastUsedIdempotencyKey = null,
                            lastFailedAssignmentId = order.id,
                            availableOrders = if (isConflict) state.availableOrders.filter { it.id != order.id } else state.availableOrders,
                            errorMessage = if (isConflict) null else notice,
                            acceptNoticeMessage = if (isConflict) notice else null
                        )
                    }
                    if (isConflict) {
                        fetchOrders()
                    }
                }
                is NetworkResult.NetworkError, is NetworkResult.UnknownError -> {
                    // Keep lastUsedIdempotencyKey so auto-retry will safely reuse the key
                    _uiState.update {
                        it.copy(
                            isAcceptingOrder = false,
                            showAcceptConfirmationDialog = false,
                            errorMessage = "Network error communicating with dispatch server. Tap retry to re-send."
                        )
                    }
                }
            }
        }
    }

    fun clearNoticeMessage() {
        _uiState.update {
            it.copy(
                acceptNoticeMessage = null,
                errorMessage = null
            )
        }
    }

    // -------------------------------------------------------------------------
    // Legacy Screen Compatibility Stubs (for unreferenced legacy journey screens)
    // -------------------------------------------------------------------------
    fun startDeliveryJourney(order: Order) {}
    fun updateLocationState(
        lat: Double? = null,
        lon: Double? = null,
        address: String? = null,
        hasPermission: Boolean = false,
        isGpsEnabled: Boolean = false,
        errorMessage: String? = null
    ) {}
    fun markInspectionComplete(order: Order) {}
    fun toggleCheckItem(index: Int) {}
    fun verifyCustomerPin(order: Order, pinOverride: String? = null, onSuccess: () -> Unit = {}): Boolean = false
    fun simulateRenterPinVerified(order: Order) {}
    fun verifyRenterOtp(order: Order, onSuccess: () -> Unit = {}): Boolean = false
    fun simulateRenterOtpFilled() {}
    fun onRenterOtpChanged(otp: String) {}
    fun markArrivedAtRenter(order: Order) {}
    fun sendOtpToRenter() {}
    fun simulateVendorPinEnteredInVendorApp(orderId: String) {}
    fun verifyVendorOtp(order: Order, onSuccess: () -> Unit = {}): Boolean = false
    fun sendOtpToVendor() {}
    fun sendPinRequestToVendor(order: Order) {}
    fun onVendorOtpChanged(otp: String) {}
    fun simulateVendorOtpFilled() {}
    fun markArrivedAtVendor(order: Order) {}
    fun submitProblemReport(order: Order): Boolean = false
    fun attachProblemPhoto(uri: String?, name: String) {}
    fun selectProblemCategory(category: String) {}
    fun onProblemDescriptionChanged(desc: String) {}

    override fun onCleared() {
        super.onCleared()
        stopPolling()
    }

    class Factory(
        private val ordersRepository: OrdersRepository,
        private val orderAlertManager: OrderAlertManager? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return OrdersViewModel(ordersRepository, orderAlertManager) as T
        }
    }
}
