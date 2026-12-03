package com.payent.delivery.data.remote

import com.payent.delivery.data.remote.dto.AcceptAssignmentResponseDto
import com.payent.delivery.data.remote.dto.ActiveDeliveryResponseDto
import com.payent.delivery.data.remote.dto.AvailableAssignmentsResponseDto
import com.payent.delivery.data.remote.dto.DeliveryHistoryResponseDto
import com.payent.delivery.data.remote.dto.DeliveryStepRequestDto
import com.payent.delivery.data.remote.dto.DeliveryStepResponseDto
import com.payent.delivery.data.remote.dto.RejectAssignmentRequestDto
import com.payent.delivery.data.remote.dto.RejectAssignmentResponseDto
import com.payent.delivery.data.remote.dto.StatusUpdateRequestDto
import com.payent.delivery.data.remote.dto.StatusUpdateResponseDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface DeliveryApiService {

    @POST("api/delivery-partner/status")
    suspend fun updateAvailabilityStatus(
        @Body body: StatusUpdateRequestDto
    ): StatusUpdateResponseDto

    @POST("api/delivery-partner/location")
    suspend fun updatePartnerLocation(
        @Body body: com.payent.delivery.data.remote.dto.LocationUpdateRequestDto
    ): com.payent.delivery.data.remote.dto.LocationUpdateResponseDto

    @GET("api/delivery-partner/assignments/available")
    suspend fun getAvailableAssignments(): AvailableAssignmentsResponseDto

    @POST("api/delivery-partner/assignments/{id}/accept")
    suspend fun acceptAssignment(
        @Path("id") assignmentId: String,
        @Header("Idempotency-Key") idempotencyKey: String
    ): AcceptAssignmentResponseDto

    @POST("api/delivery-partner/assignments/{id}/reject")
    suspend fun rejectAssignment(
        @Path("id") assignmentId: String,
        @Body body: RejectAssignmentRequestDto
    ): RejectAssignmentResponseDto

    @GET("api/delivery-partner/deliveries/active")
    suspend fun getActiveDelivery(): ActiveDeliveryResponseDto

    @POST("api/delivery-partner/deliveries/{id}/step")
    suspend fun progressDeliveryStep(
        @Path("id") deliveryId: String,
        @Header("Idempotency-Key") idempotencyKey: String,
        @Body body: DeliveryStepRequestDto
    ): DeliveryStepResponseDto

    @GET("api/delivery-partner/deliveries/history")
    suspend fun getDeliveryHistory(
        @Query("limit") limit: Int = 20,
        @Query("offset") offset: Int = 0
    ): DeliveryHistoryResponseDto

    @GET("api/delivery-partner/faqs")
    suspend fun getFaqs(): com.payent.delivery.data.remote.dto.FaqResponseDto

    @POST("api/delivery-partner/issues")
    suspend fun createIssue(
        @Body body: com.payent.delivery.data.remote.dto.CreateIssueRequestDto
    ): com.payent.delivery.data.remote.dto.IssueDetailResponseDto

    @GET("api/delivery-partner/issues")
    suspend fun getIssues(
        @Query("limit") limit: Int = 20,
        @Query("offset") offset: Int = 0
    ): com.payent.delivery.data.remote.dto.IssuesListResponseDto

    @GET("api/delivery-partner/issues/{id}")
    suspend fun getIssueDetail(
        @Path("id") issueId: String
    ): com.payent.delivery.data.remote.dto.IssueDetailResponseDto

    @POST("api/delivery-partner/issues/{id}/messages")
    suspend fun replyIssue(
        @Path("id") issueId: String,
        @Body body: com.payent.delivery.data.remote.dto.ReplyIssueRequestDto
    ): com.payent.delivery.data.remote.dto.GenericResponseDto
}
