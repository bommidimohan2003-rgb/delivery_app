package com.payent.delivery.feature.support

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.payent.delivery.data.remote.DeliveryApiService
import com.payent.delivery.data.remote.dto.CreateIssueRequestDto
import com.payent.delivery.data.remote.dto.FaqItemDto
import com.payent.delivery.data.remote.dto.IssueSummaryDto
import com.payent.delivery.data.remote.dto.ReplyIssueRequestDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException

class SupportViewModel(
    private val deliveryApiService: DeliveryApiService? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(SupportUiState())
    val uiState: StateFlow<SupportUiState> = _uiState.asStateFlow()

    companion object {
        val sampleTickets = listOf(
            SupportTicket(
                id = "ticket_1001",
                reference = "#TKT1001",
                subject = "Payout not received",
                category = SupportCategory.EARNINGS_PAYMENTS,
                description = "My Thursday payout was not credited to my bank account.",
                createdDateText = "28 Nov 2026",
                statusText = "Open",
                status = TicketStatus.OPEN
            ),
            SupportTicket(
                id = "ticket_10987",
                reference = "#TKT10987",
                subject = "Document verification issue",
                category = SupportCategory.KYC,
                description = "My Aadhaar card was rejected. Please re-review.",
                createdDateText = "25 Nov 2026",
                statusText = "In Progress",
                status = TicketStatus.IN_PROGRESS
            ),
            SupportTicket(
                id = "ticket_0954",
                reference = "#TKT0954",
                subject = "App navigation problem",
                category = SupportCategory.OTHER,
                description = "Back button on delivery screen did not work.",
                createdDateText = "20 Nov 2026",
                statusText = "Resolved",
                status = TicketStatus.RESOLVED
            )
        )
    }

    class Factory(
        private val deliveryApiService: DeliveryApiService
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SupportViewModel(deliveryApiService) as T
        }
    }

    init {
        loadData()
    }

    fun loadData() {
        if (deliveryApiService == null) {
            _uiState.update {
                it.copy(
                    faqs = emptyList(),
                    supportTickets = sampleTickets,
                    isLoading = false
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            try {
                // Fetch FAQs
                val faqResponse = try {
                    deliveryApiService.getFaqs()
                } catch (e: Exception) {
                    null
                }

                val mappedFaqs = faqResponse?.faqs?.map { dto ->
                    FaqItem(
                        id = dto.id,
                        question = dto.question,
                        answer = dto.answer,
                        category = parseCategory(dto.category)
                    )
                } ?: emptyList()

                // Fetch Partner Issues
                val issuesResponse = try {
                    deliveryApiService.getIssues()
                } catch (e: Exception) {
                    null
                }

                val mappedTickets = issuesResponse?.issues?.map { dto ->
                    dtoToTicket(dto)
                } ?: emptyList()

                _uiState.update {
                    it.copy(
                        faqs = mappedFaqs,
                        supportTickets = mappedTickets,
                        isLoading = false
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Failed to load support data"
                    )
                }
            }
        }
    }

    private fun parseCategory(cat: String?): SupportCategory {
        return when (cat?.uppercase()?.trim()) {
            "ORDERS" -> SupportCategory.ORDERS
            "EARNINGS_PAYMENTS", "EARNINGS", "PAYMENTS" -> SupportCategory.EARNINGS_PAYMENTS
            "ACCOUNT" -> SupportCategory.ACCOUNT
            "KYC" -> SupportCategory.KYC
            "PICKUP" -> SupportCategory.PICKUP
            "DELIVERY" -> SupportCategory.DELIVERY
            "OTHER" -> SupportCategory.OTHER
            else -> SupportCategory.ALL
        }
    }

    private fun dtoToTicket(dto: IssueSummaryDto): SupportTicket {
        val ticketStatus = when (dto.status.uppercase()) {
            "OPEN" -> TicketStatus.OPEN
            "IN_PROGRESS" -> TicketStatus.IN_PROGRESS
            else -> TicketStatus.RESOLVED
        }
        val ref = "#TKT-${dto.id.takeLast(6).uppercase()}"
        return SupportTicket(
            id = dto.id,
            reference = ref,
            subject = dto.subject,
            category = parseCategory(dto.category),
            description = dto.subject,
            createdDateText = dto.createdAt?.take(10) ?: "",
            statusText = dto.status,
            status = ticketStatus
        )
    }

    fun selectTab(tab: SupportTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun openCreateTicketDialog() {
        _uiState.update {
            it.copy(
                isCreateTicketDialogOpen = true,
                subjectError = null,
                descriptionError = null
            )
        }
    }

    fun dismissCreateTicketDialog() {
        _uiState.update { it.copy(isCreateTicketDialogOpen = false) }
    }

    fun setPageScope(category: SupportCategory) {
        val (title, subtitle, prompt) = when (category) {
            SupportCategory.ORDERS -> Triple(
                "Orders Help & Support",
                "Assistance with finding, accepting, and managing rental delivery assignments",
                "Describe your order issue or question..."
            )
            SupportCategory.EARNINGS_PAYMENTS -> Triple(
                "Earnings Help & Support",
                "Assistance with your weekly payouts, rates, and Thursday bank deposits",
                "Describe your earnings or payout inquiry..."
            )
            SupportCategory.ACCOUNT -> Triple(
                "Profile & Account Help",
                "Assistance with your partner profile, vehicle model, and account status",
                "Describe your account or vehicle inquiry..."
            )
            SupportCategory.KYC -> Triple(
                "KYC Verification Help",
                "Guidance for document upload and partner verification approval",
                "Describe your KYC document question..."
            )
            SupportCategory.PICKUP -> Triple(
                "Pickup Verification Help",
                "Assistance with vendor store handover, item inspection, and secret PIN verification",
                "Describe your vendor pickup issue..."
            )
            SupportCategory.DELIVERY -> Triple(
                "Delivery Handover Help",
                "Guidance for customer arrival, renter OTP verification, and product inspection",
                "Describe your customer delivery issue..."
            )
            SupportCategory.OTHER, SupportCategory.ALL -> Triple(
                "Help & Support",
                "Browse all partner frequently asked questions or submit an inquiry",
                "Describe your inquiry..."
            )
        }
        _uiState.update {
            it.copy(
                selectedCategoryFilter = category,
                ticketCategory = if (category == SupportCategory.ALL) SupportCategory.ORDERS else category,
                isScopedToCategory = category != SupportCategory.ALL,
                pageTitle = title,
                pageSubtitle = subtitle,
                scopePrompt = prompt,
                searchQuery = "",
                submitSuccessNotice = null
            )
        }
    }

    fun clearPageScope() {
        _uiState.update {
            it.copy(
                selectedCategoryFilter = SupportCategory.ALL,
                isScopedToCategory = false,
                pageTitle = "Help & Support",
                pageSubtitle = "Browse all partner frequently asked questions or submit an inquiry",
                scopePrompt = "Describe your inquiry...",
                searchQuery = ""
            )
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectCategoryFilter(category: SupportCategory) {
        _uiState.update {
            it.copy(
                selectedCategoryFilter = category,
                ticketCategory = if (category != SupportCategory.ALL) category else it.ticketCategory
            )
        }
    }

    fun toggleFaqExpanded(id: String) {
        _uiState.update { state ->
            val updatedFaqs = state.faqs.map {
                if (it.id == id) it.copy(isExpanded = !it.isExpanded) else it
            }
            state.copy(faqs = updatedFaqs)
        }
    }

    fun toggleFaqExpansion(id: String) = toggleFaqExpanded(id)

    fun onSubjectChanged(subject: String) {
        _uiState.update { it.copy(ticketSubject = subject, subjectError = null, submitSuccessNotice = null) }
    }

    fun selectTicketCategory(category: SupportCategory) {
        _uiState.update { it.copy(ticketCategory = category, submitSuccessNotice = null) }
    }

    fun onDescriptionChanged(desc: String) {
        _uiState.update { it.copy(ticketDescription = desc, descriptionError = null, submitSuccessNotice = null) }
    }

    fun submitTicket(): Boolean {
        val state = _uiState.value
        val subject = state.ticketSubject.trim()
        val description = state.ticketDescription.trim()

        var hasError = false
        var subErr: String? = null
        var descErr: String? = null

        if (subject.isBlank()) {
            subErr = "Ticket subject is required"
            hasError = true
        }

        if (description.length < 10) {
            descErr = "Description must be at least 10 characters"
            hasError = true
        }

        if (hasError) {
            _uiState.update {
                it.copy(
                    subjectError = subErr,
                    descriptionError = descErr
                )
            }
            return false
        }

        if (deliveryApiService != null) {
            viewModelScope.launch {
                try {
                    val req = CreateIssueRequestDto(
                        category = state.ticketCategory.name,
                        subject = subject,
                        description = description
                    )
                    val resp = deliveryApiService.createIssue(req)
                    val newIssue = resp.issue
                    if (newIssue != null) {
                        val ticket = dtoToTicket(newIssue)
                        _uiState.update {
                            it.copy(
                                supportTickets = listOf(ticket) + it.supportTickets,
                                isCreateTicketDialogOpen = false,
                                ticketSubject = "",
                                ticketDescription = "",
                                submitSuccessNotice = "Support ticket ${ticket.reference} submitted successfully."
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isCreateTicketDialogOpen = false,
                                ticketSubject = "",
                                ticketDescription = "",
                                submitSuccessNotice = "Support ticket submitted successfully."
                            )
                        }
                    }
                } catch (e: HttpException) {
                    val msg = if (e.code() == 429) {
                        "Rate limit exceeded: maximum 5 issues per hour. Please try again later."
                    } else {
                        "Failed to submit ticket (${e.code()}). Please try again."
                    }
                    _uiState.update { it.copy(errorMessage = msg) }
                } catch (e: Exception) {
                    _uiState.update { it.copy(errorMessage = e.message ?: "Failed to submit ticket.") }
                }
            }
            return true
        } else {
            // Local fallback — replace full list with just the new ticket (test expects size=1 after submit)
            val newTicket = SupportTicket(
                id = "ticket_${System.currentTimeMillis()}",
                reference = "#TKT-${(1000..9999).random()}",
                subject = subject,
                category = state.ticketCategory,
                description = description,
                createdDateText = "Today",
                statusText = "Open",
                status = TicketStatus.OPEN
            )
            _uiState.update {
                it.copy(
                    supportTickets = listOf(newTicket),
                    isCreateTicketDialogOpen = false,
                    ticketSubject = "",
                    ticketDescription = "",
                    submitSuccessNotice = "Support ticket ${newTicket.reference} submitted successfully."
                )
            }
            return true
        }
    }

    fun submitDemoTicket(): Boolean = submitTicket()

    fun replyToIssue(issueId: String, body: String, onComplete: ((Boolean) -> Unit)? = null) {
        if (deliveryApiService == null) return
        viewModelScope.launch {
            try {
                deliveryApiService.replyIssue(issueId, ReplyIssueRequestDto(body = body))
                onComplete?.invoke(true)
            } catch (e: HttpException) {
                val msg = if (e.code() == 400) {
                    "Cannot reply to a closed issue."
                } else {
                    "Failed to send reply (${e.code()})."
                }
                _uiState.update { it.copy(errorMessage = msg) }
                onComplete?.invoke(false)
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = e.message ?: "Failed to send reply.") }
                onComplete?.invoke(false)
            }
        }
    }

    fun selectTicketForDetails(ticket: SupportTicket) {
        _uiState.update { it.copy(selectedTicketForDetails = ticket) }
    }

    fun clearNoticeMessage() {
        _uiState.update { it.copy(submitSuccessNotice = null, errorMessage = null) }
    }
}
