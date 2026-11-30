package com.payent.delivery.feature.auth

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.payent.delivery.ui.theme.LocalPayentColors

/**
 * Screen for setting up or resetting a 4-digit MPIN for quick mobile login.
 * Strictly adheres to Payent design standards and color palette.
 */
@Composable
fun MpinSetupScreen(
    viewModel: AuthViewModel,
    onNavigateBack: () -> Unit,
    onMpinSetupComplete: () -> Unit = onNavigateBack
) {
    val uiState by viewModel.uiState.collectAsState()
    val colors = LocalPayentColors.current
    val scrollState = rememberScrollState()
    val context = LocalContext.current

    LaunchedEffect(uiState.isMpinSetupSuccess) {
        if (uiState.isMpinSetupSuccess) {
            Toast.makeText(context, "MPIN configured successfully!", Toast.LENGTH_SHORT).show()
            onMpinSetupComplete()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = colors.screenBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.Start
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // 1. Circular Back Button
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colors.cardBackground)
                    .border(BorderStroke(1.5.dp, colors.borderSubtle), CircleShape)
                    .clickable { onNavigateBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 2. Title & Subtitle
            Text(
                text = "Set up MPIN",
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary,
                letterSpacing = (-0.5).sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Create a 4-digit PIN for quick and secure login using your registered mobile number.",
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = colors.textSecondary
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Error banner if any
            AnimatedVisibility(
                visible = uiState.mpinError != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                if (uiState.mpinError != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.accentErrorBg)
                            .border(BorderStroke(1.dp, colors.accentErrorBorder), RoundedCornerShape(12.dp))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = colors.accentError,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = uiState.mpinError ?: "",
                            fontSize = 13.sp,
                            color = colors.accentError
                        )
                    }
                }
            }

            // Card container for MPIN setup
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(colors.cardBackground)
                    .border(BorderStroke(1.5.dp, colors.borderSubtle), RoundedCornerShape(24.dp))
                    .padding(20.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Step 1: Mobile Number Confirmation
                    Column {
                        Text(
                            text = "MOBILE NUMBER",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textSecondary,
                            letterSpacing = 1.2.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        LoginInputField(
                            value = uiState.mobileNumberForMpin.ifBlank { uiState.phoneNumber },
                            onValueChange = viewModel::onMobileNumberForMpinChanged,
                            placeholder = "Enter 10-digit Mobile Number",
                            leadingIcon = Icons.Outlined.Phone,
                            keyboardType = KeyboardType.Phone,
                            imeAction = ImeAction.Next,
                            isError = uiState.mobileNumberForMpinError != null,
                            errorMessage = uiState.mobileNumberForMpinError
                        )
                    }

                    // Step 2: Enter 4-Digit MPIN
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ENTER 4-DIGIT MPIN",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textSecondary,
                                letterSpacing = 1.2.sp
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { viewModel.toggleMpinMask() }
                            ) {
                                Icon(
                                    imageVector = if (uiState.isMpinMasked) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                                    contentDescription = if (uiState.isMpinMasked) "Show MPIN" else "Hide MPIN",
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (uiState.isMpinMasked) "Show" else "Hide",
                                    fontSize = 12.sp,
                                    color = colors.textSecondary,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        MpinSetupBoxes(
                            pin = uiState.mpin,
                            onPinChange = viewModel::onMpinChanged,
                            isMasked = uiState.isMpinMasked
                        )
                    }

                    // Step 3: Confirm 4-Digit MPIN
                    Column {
                        Text(
                            text = "CONFIRM 4-DIGIT MPIN",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textSecondary,
                            letterSpacing = 1.2.sp
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        MpinSetupBoxes(
                            pin = uiState.mpinConfirm,
                            onPinChange = viewModel::onMpinConfirmChanged,
                            isMasked = uiState.isMpinMasked,
                            onImeConfirm = { viewModel.setupMpin() }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Button: Save & Set MPIN
                    Button(
                        onClick = { viewModel.setupMpin() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(28.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryActionBg,
                            contentColor = colors.primaryActionFg
                        )
                    ) {
                        Text(
                            text = "Save MPIN",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.primaryActionFg
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}

@Composable
private fun MpinSetupBoxes(
    pin: String,
    onPinChange: (String) -> Unit,
    isMasked: Boolean,
    onImeConfirm: () -> Unit = {}
) {
    val colors = LocalPayentColors.current
    val focusRequester = remember { FocusRequester() }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        BasicTextField(
            value = pin,
            onValueChange = { input ->
                val filtered = input.filter { it.isDigit() }.take(4)
                onPinChange(filtered)
            },
            modifier = Modifier
                .size(1.dp)
                .focusRequester(focusRequester),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.NumberPassword,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { onImeConfirm() }
            ),
            cursorBrush = SolidColor(Color.Transparent),
            textStyle = MaterialTheme.typography.bodySmall.copy(color = Color.Transparent)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { focusRequester.requestFocus() },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (index in 0 until 4) {
                val digit = pin.getOrNull(index)?.toString()
                val isFocused = pin.length == index

                Box(
                    modifier = Modifier
                        .size(width = 64.dp, height = 60.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.screenBackground)
                        .border(
                            BorderStroke(
                                1.5.dp,
                                when {
                                    isFocused -> colors.primaryActionBg
                                    digit != null -> colors.textPrimary
                                    else -> colors.borderSubtle
                                }
                            ),
                            RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (digit != null) {
                        if (isMasked) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(colors.textPrimary)
                            )
                        } else {
                            Text(
                                text = digit,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}
