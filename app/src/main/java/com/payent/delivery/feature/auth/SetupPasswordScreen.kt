package com.payent.delivery.feature.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.payent.delivery.core.ui.rememberResponsiveMetrics

data class AuthPalette(
    val screenBg: Color = AuthTokens.ScreenBg,
    val textPrimary: Color = AuthTokens.TextPrimary,
    val textSecondary: Color = AuthTokens.TextSecondary,
    val inputBorderError: Color = AuthTokens.InputBorderError,
    val infoBg: Color = Color(0xFFEFF6FF),
    val errorBg: Color = Color(0xFFFEF2F2),
    val errorText: Color = Color(0xFFB91C1C)
)

private fun authPalette(): AuthPalette = AuthPalette()

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupPasswordScreen(
    viewModel: AuthViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToLogin: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()
    val palette = authPalette()
    val metrics = rememberResponsiveMetrics()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.screenBg),
        contentAlignment = Alignment.TopCenter
    ) {
        PaleGreenCurvedBackground(
            showTopRight = false,
            showBottomLeft = true
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = metrics.horizontalPadding)
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.Start
        ) {
            Spacer(modifier = Modifier.height(14.dp))

            AuthScreenHeader(
                title = "Setup Password",
                subtitle = "Enter your single-use setup token provided upon KYC approval to activate your account password.",
                onNavigateBack = onNavigateBack
            )

            Spacer(modifier = Modifier.height(24.dp))

            PartnerTextField(
                value = uiState.setupToken,
                onValueChange = viewModel::onSetupTokenChanged,
                placeholder = "Single-Use Setup Token",
                leadingIcon = Icons.Outlined.Key,
                errorMessage = uiState.setupTokenError,
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next
            )

            Spacer(modifier = Modifier.height(14.dp))

            PasswordTextField(
                value = uiState.newPassword,
                onValueChange = viewModel::onNewPasswordChanged,
                placeholder = "New Password (min 8 chars)",
                leadingIcon = Icons.Outlined.Lock,
                isPasswordVisible = uiState.isNewPasswordVisible,
                onToggleVisibility = viewModel::toggleNewPasswordVisibility,
                errorMessage = uiState.newPasswordError,
                imeAction = ImeAction.Next
            )

            Spacer(modifier = Modifier.height(14.dp))

            PasswordTextField(
                value = uiState.confirmNewPassword,
                onValueChange = viewModel::onConfirmNewPasswordChanged,
                placeholder = "Confirm New Password",
                leadingIcon = Icons.Outlined.Lock,
                isPasswordVisible = uiState.isConfirmNewPasswordVisible,
                onToggleVisibility = viewModel::toggleConfirmNewPasswordVisibility,
                errorMessage = uiState.confirmNewPasswordError,
                imeAction = ImeAction.Done,
                onImeAction = { viewModel.setupPassword(onSuccess = onNavigateToLogin) }
            )

            Spacer(modifier = Modifier.height(18.dp))

            AnimatedVisibility(
                visible = uiState.infoMessage != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                if (uiState.infoMessage != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.infoBg)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = palette.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = uiState.infoMessage ?: "",
                            style = TextStyle(
                                fontSize = 12.5.sp,
                                color = palette.textPrimary
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }

            AnimatedVisibility(
                visible = uiState.errorMessage != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                if (uiState.errorMessage != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.errorBg)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = palette.inputBorderError,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = uiState.errorMessage ?: "",
                            style = TextStyle(
                                fontSize = 12.5.sp,
                                color = palette.errorText
                            )
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }

            PrimaryBlackButton(
                text = "Activate & Set Password",
                onClick = { viewModel.setupPassword(onSuccess = onNavigateToLogin) },
                isLoading = uiState.isLoading
            )

            Spacer(modifier = Modifier.height(24.dp))

            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.Center,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Already have your password configured? ",
                    style = TextStyle(
                        fontSize = 13.5.sp,
                        color = palette.textSecondary
                    )
                )
                Text(
                    text = "Sign In →",
                    style = TextStyle(
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    ),
                    modifier = Modifier
                        .clickable(onClick = onNavigateToLogin)
                        .padding(vertical = 2.dp)
                )
            }
        }
    }
}
