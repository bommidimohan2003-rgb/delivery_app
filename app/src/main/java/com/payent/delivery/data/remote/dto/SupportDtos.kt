package com.payent.delivery.data.remote.dto

import com.google.gson.annotations.SerializedName

// -------------------------------------------------------------------------
// FAQs DTOs
// -------------------------------------------------------------------------

data class FaqItemDto(
    val id: String,
    val question: String,
    val answer: String,
    val category: String? = null
)

data class FaqResponseDto(
    val success: Boolean = true,
    val total: Int = 0,
    val faqs: List<FaqItemDto> = emptyList()
)

// -------------------------------------------------------------------------
// Issues DTOs
// -------------------------------------------------------------------------

data class CreateIssueRequestDto(
    val category: String,
    val priority: String = "MEDIUM",
    val subject: String,
    val description: String,
    val deliveryId: String? = null
)

data class IssueSummaryDto(
    val id: String,
    val category: String,
    val priority: String,
    val status: String,
    val subject: String,
    @SerializedName("delivery_id")
    val deliveryId: String? = null,
    @SerializedName("created_at")
    val createdAt: String? = null,
    @SerializedName("updated_at")
    val updatedAt: String? = null,
    @SerializedName("message_count")
    val messageCount: Int = 0
)

data class IssueMessageDto(
    val id: String,
    @SerializedName("author_type")
    val authorType: String,
    @SerializedName("author_id")
    val authorId: String? = null,
    val body: String,
    @SerializedName("created_at")
    val createdAt: String? = null
)

data class IssuesListResponseDto(
    val success: Boolean = true,
    val total: Int = 0,
    val issues: List<IssueSummaryDto> = emptyList()
)

data class IssueDetailResponseDto(
    val success: Boolean = true,
    val message: String? = null,
    val issue: IssueSummaryDto? = null,
    val messages: List<IssueMessageDto> = emptyList()
)

data class ReplyIssueRequestDto(
    val body: String
)
