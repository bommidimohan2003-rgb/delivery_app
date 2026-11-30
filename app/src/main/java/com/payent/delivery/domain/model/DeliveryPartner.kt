package com.payent.delivery.domain.model

data class DeliveryPartner(
    val id: String,
    val name: String,
    val phoneNumber: String,
    val email: String? = null,
    val address: String? = null,
    val pincode: String? = null,
    val isOnline: Boolean = false,
    val kycStatus: KycStatus = KycStatus.NOT_STARTED,
    val vehicleType: String? = null,
    val vehicleRegistrationNumber: String? = null,
    val rating: Float? = null,
    val totalDeliveries: Int? = null,
    val status: String? = null,
    val kycRejectionReason: String? = null,
    val kycSubmissionDate: String? = null
)

enum class KycStatus {
    NOT_STARTED,
    DOCUMENTS_SUBMITTED,
    PENDING,
    APPROVED,
    REJECTED,
    // Preserved for backward compatibility with existing tests and logic
    NOT_SUBMITTED,
    SELECTED_LOCALLY,
    NOT_VERIFIED,
    VERIFIED,
    SUBMITTED,
    UNDER_REVIEW;

    val isApproved: Boolean
        get() = this == APPROVED || this == VERIFIED
}

data class KycDocument(
    val type: KycDocumentType,
    val title: String,
    val description: String,
    val selectedUri: String? = null,
    val selectedFileName: String? = null,
    val status: KycDocumentStatus = KycDocumentStatus.NOT_STARTED
)

enum class KycDocumentType {
    DRIVING_LICENCE,
    AADHAAR_CARD,
    BANK_PASSBOOK
}

enum class KycDocumentStatus {
    NOT_STARTED,
    SELECTED_LOCALLY,
    NOT_VERIFIED,
    UNDER_REVIEW,
    SUBMITTED,
    APPROVED,
    REJECTED
}
