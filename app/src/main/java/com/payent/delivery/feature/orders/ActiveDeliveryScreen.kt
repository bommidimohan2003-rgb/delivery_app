package com.payent.delivery.feature.orders

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NearMe
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.payent.delivery.core.ui.rememberResponsiveMetrics
import com.payent.delivery.data.remote.dto.ActiveDeliveryDto
import com.payent.delivery.ui.theme.LocalPayentColors

/**
 * Authoritative Single Active Delivery Screen for Payent Delivery Partner.
 * Driven strictly by GET /api/delivery-partner/deliveries/active.
 * Action buttons are dynamically rendered directly from the server's allowedNextSteps list.
 */
@Composable
fun ActiveDeliveryScreen(
    viewModel: OrdersViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToOrders: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()
    val colors = LocalPayentColors.current
    val metrics = rememberResponsiveMetrics()
    val isDark = colors.isDark

    DisposableEffect(Unit) {
        viewModel.setScreenVisible(true)
        viewModel.refreshActiveDelivery()
        onDispose {
            viewModel.setScreenVisible(false)
        }
    }

    val activeDelivery = uiState.activeDelivery

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.screenBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = metrics.maxContentWidth)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = metrics.horizontalPadding)
                .verticalScroll(scrollState)
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Text(
                    text = "Active Delivery",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.textPrimary,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                IconButton(
                    onClick = { viewModel.refreshActiveDelivery() },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Refresh",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Notice / Success banner
            if (uiState.acceptNoticeMessage != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFECFDF5))
                        .border(1.dp, Color(0xFFA7F3D0), RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF059669),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = uiState.acceptNoticeMessage ?: "",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.sp,
                                color = Color(0xFF065F46)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Step progression error banner with safe retry
            if (uiState.stepErrorMessage != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFEF2F2))
                        .border(1.dp, Color(0xFFFECACA), RoundedCornerShape(12.dp))
                        .padding(14.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint = Color(0xFFDC2626),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = uiState.stepErrorMessage ?: "Action failed",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 13.sp,
                                    color = Color(0xFF991B1B)
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (uiState.stepIdempotencyKey != null && uiState.activeStepAction != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFDC2626))
                                    .clickable {
                                        viewModel.progressDeliveryStep(
                                            stepAction = uiState.activeStepAction!!,
                                            isRetry = true
                                        )
                                    }
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Retry Action",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (activeDelivery == null) {
                // Honest Empty State: No active delivery
                EmptyActiveDeliveryView(
                    isDark = isDark,
                    onNavigateToOrders = onNavigateToOrders
                )
            } else {
                ActiveDeliveryContentView(
                    delivery = activeDelivery,
                    allowedNextSteps = uiState.allowedNextSteps,
                    isProgressing = uiState.isProgressingStep,
                    activeStep = uiState.activeStepAction,
                    onStepClicked = { step ->
                        viewModel.progressDeliveryStep(stepAction = step, isRetry = false)
                    }
                )
            }

            Spacer(modifier = Modifier.height(metrics.bottomDockClearance))
        }
    }
}

@Composable
private fun ActiveDeliveryContentView(
    delivery: ActiveDeliveryDto,
    allowedNextSteps: List<String>,
    isProgressing: Boolean,
    activeStep: String?,
    onStepClicked: (String) -> Unit
) {
    val colors = LocalPayentColors.current
    val isDark = colors.isDark

    val cardBg = colors.cardBackground
    val borderColor = colors.border
    val textPrimary = colors.textPrimary
    val textSecondary = colors.textSecondary

    // 1. Meta / Status Card
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "DELIVERY ID",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        color = textSecondary
                    )
                    Text(
                        text = delivery.deliveryId,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = textPrimary
                    )
                }

                // Authoritative Status Pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9))
                        .border(1.dp, borderColor, RoundedCornerShape(20.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = delivery.status.replace("_", " "),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (delivery.status == "DELIVERED") Color(0xFF16A34A) else textPrimary
                    )
                }
            }

            if (delivery.bookingId != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Booking Ref: ${delivery.bookingId}",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = textSecondary
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // 2. Pickup Location Card (Real vendor / lender details)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Storefront,
                    contentDescription = null,
                    tint = textPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Pickup Location (Equipment Lender)",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = textPrimary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = delivery.pickup.address ?: "Pickup address unassigned",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = textPrimary
            )

            if (delivery.pickup.contactPhone != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Phone,
                        contentDescription = null,
                        tint = textSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = delivery.pickup.contactPhone,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = textSecondary
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    // 3. Drop Location Card (Staged address privacy - masked/unmasked as server returns)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.NearMe,
                        contentDescription = null,
                        tint = textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Delivery Destination (Customer)",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = textPrimary
                    )
                }

                if (delivery.drop.fullAddressMasked) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isDark) Color(0xFF1E2430) else Color(0xFFF1F5F9))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = textSecondary,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Masked",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = textSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = delivery.drop.address ?: "Drop address unassigned",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal
                ),
                color = if (delivery.drop.fullAddressMasked) textSecondary else textPrimary
            )

            if (delivery.drop.contactPhone != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Phone,
                        contentDescription = null,
                        tint = textSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = delivery.drop.contactPhone,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = textSecondary
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(24.dp))

    // 4. Action Buttons (Rendered strictly from server's allowedNextSteps list)
    Text(
        text = "Available Progression Steps",
        style = MaterialTheme.typography.labelSmall.copy(
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold
        ),
        color = textSecondary
    )

    Spacer(modifier = Modifier.height(10.dp))

    if (allowedNextSteps.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(colors.subtleSurface)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (delivery.status in listOf("DELIVERED", "CANCELLED", "RETURN_COMPLETED")) {
                    "Delivery reached terminal state (${delivery.status})."
                } else {
                    "No progression actions currently available for this delivery state."
                },
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                color = textSecondary,
                textAlign = TextAlign.Center
            )
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            allowedNextSteps.forEach { step ->
                val isCurrentActionProgressing = isProgressing && activeStep == step
                val isDestructive = step in listOf("PICKUP_FAILED", "DELIVERY_FAILED", "CANCELLED", "RETURN_PICKUP_FAILED", "RETURN_FAILED")

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            when {
                                isDestructive -> Color.Transparent
                                isDark -> Color.White
                                else -> Color.Black
                            }
                        )
                        .border(
                            width = if (isDestructive) 1.dp else 0.dp,
                            color = if (isDestructive) Color(0xFFEF4444) else Color.Transparent,
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable(enabled = !isProgressing) {
                            onStepClicked(step)
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCurrentActionProgressing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = if (isDestructive) Color(0xFFEF4444) else if (isDark) Color.Black else Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            text = formatStepActionTitle(step),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = when {
                                isDestructive -> Color(0xFFEF4444)
                                isDark -> Color.Black
                                else -> Color.White
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyActiveDeliveryView(
    isDark: Boolean,
    onNavigateToOrders: () -> Unit
) {
    val colors = LocalPayentColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(if (isDark) Color(0xFF1E293B) else Color(0xFFF1F5F9)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.LocalShipping,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(36.dp)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "No active delivery",
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            ),
            color = colors.textPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "You currently have no in-progress delivery assignments. When an offer is accepted, live tracking and steps appear here.",
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp),
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(if (isDark) Color.White else Color.Black)
                .clickable(onClick = onNavigateToOrders)
                .padding(horizontal = 24.dp, vertical = 12.dp)
        ) {
            Text(
                text = "View Available Offers",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = if (isDark) Color.Black else Color.White
            )
        }
    }
}

private fun formatStepActionTitle(stepAction: String): String {
    return when (stepAction.uppercase()) {
        "LENDER_REACHED" -> "Arrived at Lender Location"
        "ITEM_VERIFIED" -> "Equipment Verified & Picked Up"
        "OUT_FOR_DELIVERY" -> "Start Out for Delivery"
        "CUSTOMER_REACHED" -> "Arrived at Customer Location"
        "DELIVERED" -> "Confirm Delivery Completed"
        "PICKUP_FAILED" -> "Report Pickup Failed"
        "DELIVERY_FAILED" -> "Report Delivery Failed"
        "CANCELLED" -> "Cancel Assignment"
        "RETURN_PICKUP_REACHED" -> "Arrived at Customer for Return"
        "RETURN_ITEM_VERIFIED" -> "Return Item Inspected & Picked Up"
        "RETURN_IN_TRANSIT" -> "Out for Return to Lender"
        "RETURN_LENDER_REACHED" -> "Arrived at Lender Facility"
        "RETURN_COMPLETED" -> "Confirm Return Completed"
        "RETURN_PICKUP_FAILED" -> "Report Return Pickup Failed"
        "RETURN_FAILED" -> "Report Return Failed"
        else -> stepAction.replace("_", " ").lowercase().replaceFirstChar { it.uppercase() }
    }
}
