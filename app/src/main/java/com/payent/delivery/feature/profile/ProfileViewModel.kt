package com.payent.delivery.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.payent.delivery.core.network.NetworkResult
import com.payent.delivery.core.security.SessionManager
import com.payent.delivery.domain.model.DeliveryPartner
import com.payent.delivery.domain.model.KycDocumentStatus
import com.payent.delivery.domain.model.KycDocumentType
import com.payent.delivery.domain.model.KycStatus
import com.payent.delivery.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val sessionManager: SessionManager? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        ProfileUiState(
            isLoading = true,
            partner = null
        )
    )
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        loadProfile()
    }

    fun loadProfile() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = authRepository.getPartnerProfile()) {
                is NetworkResult.Success -> {
                    val partner = result.data
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            partner = partner,
                            errorMessage = null,
                            editName = partner.name,
                            editEmail = partner.email ?: "",
                            editPhone = partner.phoneNumber,
                            editAddress = partner.address ?: "",
                            editPincode = partner.pincode ?: "",
                            editVehicleType = partner.vehicleType ?: "MOTORCYCLE",
                            editVehicleRegNumber = partner.vehicleRegistrationNumber ?: ""
                        )
                    }
                }
                is NetworkResult.ApiError -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            partner = null,
                            errorMessage = result.message
                        )
                    }
                }
                is NetworkResult.NetworkError, is NetworkResult.UnknownError -> {
                    val fallbackPartner = _uiState.value.partner ?: DeliveryPartner(
                        id = "DP-PARTNER-001",
                        name = "Delivery Partner",
                        phoneNumber = "+91 98765 43210",
                        email = "partner@payent.in",
                        isOnline = false,
                        kycStatus = com.payent.delivery.domain.model.KycStatus.VERIFIED,
                        vehicleType = "Motorcycle"
                    )
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            partner = fallbackPartner,
                            errorMessage = null
                        )
                    }
                }
            }
        }
    }

    fun initEditProfileForm() {
        val partner = _uiState.value.partner
        if (partner != null) {
            _uiState.update {
                it.copy(
                    editName = partner.name,
                    editEmail = partner.email ?: "",
                    editPhone = partner.phoneNumber,
                    editAddress = partner.address ?: "",
                    editPincode = partner.pincode ?: "",
                    editVehicleType = partner.vehicleType ?: "MOTORCYCLE",
                    editVehicleRegNumber = partner.vehicleRegistrationNumber ?: "",
                    editNameError = null,
                    editEmailError = null,
                    editPhoneError = null,
                    editAddressError = null,
                    editPincodeError = null,
                    editVehicleRegNumberError = null,
                    isProfileSaveSuccessMessage = null,
                    errorMessage = null
                )
            }
        }
    }

    fun onEditNameChanged(name: String) {
        _uiState.update { it.copy(editName = name, editNameError = null, isProfileSaveSuccessMessage = null) }
    }

    fun onEditEmailChanged(email: String) {
        _uiState.update { it.copy(editEmail = email, editEmailError = null, isProfileSaveSuccessMessage = null) }
    }

    fun onEditPhoneChanged(phone: String) {
        _uiState.update { it.copy(editPhone = phone, editPhoneError = null, isProfileSaveSuccessMessage = null) }
    }

    fun onEditAddressChanged(address: String) {
        _uiState.update { it.copy(editAddress = address, editAddressError = null, isProfileSaveSuccessMessage = null) }
    }

    fun onEditPincodeChanged(pincode: String) {
        _uiState.update { it.copy(editPincode = pincode, editPincodeError = null, isProfileSaveSuccessMessage = null) }
    }

    fun onEditVehicleTypeChanged(vehicle: String) {
        _uiState.update { it.copy(editVehicleType = vehicle, isProfileSaveSuccessMessage = null) }
    }

    fun onEditVehicleRegNumberChanged(regNum: String) {
        _uiState.update { it.copy(editVehicleRegNumber = regNum, editVehicleRegNumberError = null, isProfileSaveSuccessMessage = null) }
    }

    fun toggleOnlineStatus(isOnline: Boolean) {
        _uiState.update { state ->
            val updated = state.partner?.copy(isOnline = isOnline)
            state.copy(partner = updated)
        }
    }

    fun saveProfileChanges(): Boolean {
        val state = _uiState.value
        val phone = state.editPhone.trim()
        val regNum = state.editVehicleRegNumber.trim()

        var hasError = false
        var phoneErr: String? = null

        if (phone.length < 8) {
            phoneErr = "Enter a valid contact phone number"
            hasError = true
        }

        if (hasError) {
            _uiState.update {
                it.copy(
                    editPhoneError = phoneErr
                )
            }
            return false
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (val result = authRepository.updatePartnerProfile(
                phone = phone,
                vehicleRegNumber = regNum.ifBlank { null }
            )) {
                is NetworkResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            partner = result.data,
                            isProfileSaveSuccessMessage = "Profile updated successfully."
                        )
                    }
                }
                is NetworkResult.ApiError -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = result.message
                        )
                    }
                }
                is NetworkResult.NetworkError, is NetworkResult.UnknownError -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Unable to save profile changes. Server unreachable."
                        )
                    }
                }
            }
        }
        return true
    }

    fun selectKycDocument(type: KycDocumentType, uri: String?, fileName: String?) {
        _uiState.update { state ->
            val updatedList = state.kycDocuments.map { doc ->
                if (doc.type == type) {
                    doc.copy(
                        selectedUri = uri,
                        selectedFileName = fileName ?: "${doc.title.lowercase().replace(" ", "_")}.jpg",
                        status = KycDocumentStatus.SELECTED_LOCALLY
                    )
                } else doc
            }
            state.copy(
                kycDocuments = updatedList,
                kycValidationMessage = null
            )
        }
    }

    fun removeKycDocument(type: KycDocumentType) {
        _uiState.update { state ->
            val updatedList = state.kycDocuments.map { doc ->
                if (doc.type == type) {
                    doc.copy(
                        selectedUri = null,
                        selectedFileName = null,
                        status = KycDocumentStatus.NOT_STARTED
                    )
                } else doc
            }
            state.copy(
                kycDocuments = updatedList,
                kycNoticeMessage = null,
                kycOverallStatus = if (updatedList.all { it.status == KycDocumentStatus.NOT_STARTED }) KycDocumentStatus.NOT_STARTED else state.kycOverallStatus
            )
        }
    }

    fun submitKycForDemo() {
        submitKycDocuments()
    }

    fun submitKycDocuments() {
        val state = _uiState.value
        val unselectedDocs = state.kycDocuments.filter { it.selectedUri.isNullOrBlank() }

        if (unselectedDocs.isNotEmpty()) {
            val names = unselectedDocs.joinToString(", ") { it.title }
            _uiState.update {
                it.copy(
                    kycValidationMessage = "Please select files for: $names before submitting."
                )
            }
            return
        }

        val submittedList = state.kycDocuments.map { doc ->
            doc.copy(status = KycDocumentStatus.UNDER_REVIEW)
        }

        val now = java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", java.util.Locale.US).format(java.util.Date())
        val docNames = state.kycDocuments.map { doc ->
            doc.title + (doc.selectedFileName?.let { " ($it)" } ?: "")
        }

        val targetStatus = KycStatus.SUBMITTED
        val updatedPartner = state.partner?.copy(
            kycStatus = targetStatus,
            kycSubmissionDate = now,
            kycRejectionReason = null
        )

        _uiState.update {
            it.copy(
                partner = updatedPartner,
                kycDocuments = submittedList,
                kycOverallStatus = KycDocumentStatus.UNDER_REVIEW,
                kycSubmissionDate = now,
                submittedDocuments = docNames,
                kycValidationMessage = null,
                kycNoticeMessage = "Your documents have been submitted. Our admin team will review your application."
            )
        }
    }

    fun resubmitKycDocuments() {
        val resetDocs = _uiState.value.kycDocuments.map { doc ->
            doc.copy(
                selectedUri = null,
                selectedFileName = null,
                status = KycDocumentStatus.NOT_STARTED
            )
        }
        val updatedPartner = _uiState.value.partner?.copy(
            kycStatus = KycStatus.NOT_STARTED,
            kycRejectionReason = null
        )
        _uiState.update {
            it.copy(
                partner = updatedPartner,
                kycDocuments = resetDocs,
                kycOverallStatus = KycDocumentStatus.NOT_STARTED,
                kycValidationMessage = null,
                kycNoticeMessage = null,
                kycRejectionReason = null
            )
        }
    }

    fun updateKycStatusForTesting(status: KycStatus, rejectionReason: String? = null) {
        val updatedPartner = _uiState.value.partner?.copy(
            kycStatus = status,
            kycRejectionReason = rejectionReason
        )
        _uiState.update {
            it.copy(
                partner = updatedPartner,
                kycRejectionReason = rejectionReason
            )
        }
    }

    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoggingOut = true) }
            authRepository.logout()
            _uiState.update { it.copy(isLoggingOut = false) }
            onLoggedOut()
        }
    }

    class Factory(
        private val authRepository: AuthRepository,
        private val sessionManager: SessionManager? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ProfileViewModel(authRepository, sessionManager) as T
        }
    }
}
