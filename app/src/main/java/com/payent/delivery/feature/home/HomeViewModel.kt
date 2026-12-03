package com.payent.delivery.feature.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.payent.delivery.core.location.LocationHelper
import com.payent.delivery.core.network.NetworkResult
import com.payent.delivery.core.security.SessionManager
import com.payent.delivery.domain.model.DeliveryPartner
import com.payent.delivery.domain.repository.AuthRepository
import com.payent.delivery.domain.repository.OrdersRepository
import com.payent.delivery.feature.orders.OrdersViewModel
import com.payent.delivery.feature.orders.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HomeViewModel(
    private val authRepository: AuthRepository,
    private val ordersRepository: OrdersRepository,
    private val sessionManager: SessionManager? = null,
    private val ordersViewModel: OrdersViewModel? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState(isLoading = true))
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        loadPartnerData()
        if (sessionManager != null) {
            viewModelScope.launch {
                sessionManager.isOnlineStatusFlow.collect { isOnline ->
                    _uiState.update { it.copy(isOnline = isOnline) }
                    ordersViewModel?.updateOnlineStatus(isOnline)
                }
            }
        }
        if (ordersViewModel != null) {
            viewModelScope.launch {
                ordersViewModel.uiState.collect { ordersState ->
                    _uiState.update { homeState ->
                        homeState.copy(
                            activeOrdersCount = ordersState.activeOrders.count { it.status.isActive },
                            activeOrder = ordersState.activeOrders.firstOrNull { it.status.isActive },
                            availableOrdersPreview = ordersState.availableOrders
                        )
                    }
                }
            }
        }
    }

    fun loadPartnerData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val currentAvailable = ordersViewModel?.uiState?.value?.availableOrders ?: emptyList()
            val currentActiveCount = ordersViewModel?.uiState?.value?.activeOrders?.count { it.status.isActive } ?: 0
            val currentActive = ordersViewModel?.uiState?.value?.activeOrders?.firstOrNull { it.status.isActive }

            when (val result = authRepository.getPartnerProfile()) {
                is NetworkResult.Success -> {
                    ordersViewModel?.updateOnlineStatus(result.data.isOnline)
                    ordersViewModel?.updatePartnerKycStatus(result.data.kycStatus)
                    _uiState.update {
                        it.copy(
                            partner = result.data,
                            isOnline = result.data.isOnline,
                            activeOrdersCount = currentActiveCount,
                            activeOrder = currentActive,
                            availableOrdersPreview = currentAvailable,
                            isLoading = false,
                            errorMessage = null,
                            isBackendConnected = true
                        )
                    }
                }
                is NetworkResult.ApiError -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isBackendConnected = false,
                            partner = null,
                            activeOrdersCount = currentActiveCount,
                            activeOrder = currentActive,
                            availableOrdersPreview = currentAvailable,
                            errorMessage = result.message
                        )
                    }
                }
                is NetworkResult.NetworkError, is NetworkResult.UnknownError -> {
                    val savedId = sessionManager?.partnerIdFlow?.firstOrNull() ?: ""
                    val savedName = sessionManager?.partnerNameFlow?.firstOrNull() ?: ""
                    val savedPhone = sessionManager?.partnerPhoneFlow?.firstOrNull() ?: ""
                    val savedEmail = sessionManager?.partnerEmailFlow?.firstOrNull()
                    val savedOnline = sessionManager?.isOnlineStatusFlow?.firstOrNull() ?: _uiState.value.isOnline

                    val localPartner = _uiState.value.partner?.copy(isOnline = savedOnline) ?: DeliveryPartner(
                        id = savedId,
                        name = savedName,
                        phoneNumber = savedPhone,
                        email = savedEmail,
                        isOnline = savedOnline,
                        kycStatus = com.payent.delivery.domain.model.KycStatus.NOT_STARTED,
                        vehicleType = "Motorcycle"
                    )
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isBackendConnected = false,
                            isOnline = savedOnline,
                            partner = localPartner,
                            activeOrdersCount = currentActiveCount,
                            activeOrder = currentActive,
                            availableOrdersPreview = currentAvailable,
                            errorMessage = null
                        )
                    }
                }
            }
        }
    }

    fun toggleOnlineStatus(online: Boolean) {
        val currentState = _uiState.value
        if (currentState.isUpdatingStatus || currentState.isOnline == online) {
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingStatus = true, errorMessage = null) }
            when (val result = ordersRepository.updateAvailabilityStatus(online)) {
                is NetworkResult.Success -> {
                    val serverOnline = result.data.isOnline
                    sessionManager?.saveOnlineStatus(serverOnline)
                    ordersViewModel?.updateOnlineStatus(serverOnline)
                    _uiState.update {
                        it.copy(
                            isOnline = serverOnline,
                            partner = it.partner?.copy(isOnline = serverOnline),
                            isUpdatingStatus = false,
                            errorMessage = null
                        )
                    }
                }
                is NetworkResult.ApiError -> {
                    if (result.code == 403) {
                        _uiState.update {
                            it.copy(
                                isUpdatingStatus = false,
                                errorMessage = result.message
                            )
                        }
                    } else {
                        // Fallback for 401 (local MPIN session) or 404/5xx endpoints: update status locally
                        sessionManager?.saveOnlineStatus(online)
                        ordersViewModel?.updateOnlineStatus(online)
                        _uiState.update {
                            it.copy(
                                isOnline = online,
                                partner = it.partner?.copy(isOnline = online),
                                isUpdatingStatus = false,
                                errorMessage = null
                            )
                        }
                    }
                }
                is NetworkResult.NetworkError, is NetworkResult.UnknownError -> {
                    // Local/offline fallback: persist availability status locally so toggle works immediately
                    sessionManager?.saveOnlineStatus(online)
                    ordersViewModel?.updateOnlineStatus(online)
                    _uiState.update {
                        it.copy(
                            isOnline = online,
                            partner = it.partner?.copy(isOnline = online),
                            isUpdatingStatus = false,
                            errorMessage = null
                        )
                    }
                }
            }
        }
    }

    fun refreshLocation(context: Context, onResult: (String) -> Unit = {}) {
        if (_uiState.value.isUpdatingLocation) return
        _uiState.update { it.copy(isUpdatingLocation = true) }

        LocationHelper.getCurrentOrLastKnownLocation(context) { locState ->
            val lat = locState.latitude
            val lon = locState.longitude
            if (lat != null && lon != null) {
                viewModelScope.launch {
                    val resolvedName = LocationHelper.reverseGeocodeLocationName(context, lat, lon)
                    _uiState.update {
                        it.copy(
                            locationName = resolvedName,
                            isUpdatingLocation = false
                        )
                    }
                    ordersRepository.updatePartnerLocation(
                        latitude = lat,
                        longitude = lon,
                        locationName = resolvedName
                    )
                    onResult(resolvedName)
                }
            } else {
                _uiState.update { it.copy(isUpdatingLocation = false) }
                onResult(locState.errorMessage ?: "Unable to fetch GPS location")
            }
        }
    }

    class Factory(
        private val authRepository: AuthRepository,
        private val ordersRepository: OrdersRepository,
        private val sessionManager: SessionManager? = null,
        private val ordersViewModel: OrdersViewModel? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(authRepository, ordersRepository, sessionManager, ordersViewModel) as T
        }
    }
}
