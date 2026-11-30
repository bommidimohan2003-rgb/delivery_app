package com.payent.delivery

import com.payent.delivery.core.network.NetworkResult
import com.payent.delivery.domain.model.DeliveryPartner
import com.payent.delivery.feature.auth.AuthViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private var mockRegisterResult: NetworkResult<com.payent.delivery.data.remote.dto.RegisterResponseDto> =
        NetworkResult.Success(com.payent.delivery.data.remote.dto.RegisterResponseDto(data = com.payent.delivery.data.remote.dto.RegisterDataDto("p1", "John Doe", "john@example.com", "+12345678901")))
    private var mockLoginResult: NetworkResult<DeliveryPartner> =
        NetworkResult.Success(DeliveryPartner(id = "p1", name = "John Doe", phoneNumber = "+12345678901"))
    private var mockSetupPasswordResult: NetworkResult<Boolean> = NetworkResult.Success(true)

    private val fakeAuthRepository = object : com.payent.delivery.testutil.FakeAuthRepository() {
        override suspend fun register(
            fullName: String,
            email: String,
            phoneNumber: String,
            vehicleType: String,
            vehicleRegNumber: String?
        ): NetworkResult<com.payent.delivery.data.remote.dto.RegisterResponseDto> = mockRegisterResult

        override suspend fun login(partnerIdOrEmail: String, password: String): NetworkResult<DeliveryPartner> = mockLoginResult

        override suspend fun setupPassword(setupToken: String, newPassword: String): NetworkResult<Boolean> = mockSetupPasswordResult

        override suspend fun getPartnerProfile(): NetworkResult<DeliveryPartner> = mockLoginResult

        override suspend fun logout(): NetworkResult<Boolean> = NetworkResult.Success(true)
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun register_showsErrors_whenFieldsAreEmpty() = runTest {
        val viewModel = AuthViewModel(fakeAuthRepository)
        viewModel.register()

        val state = viewModel.uiState.value
        assertNotNull(state.fullNameError)
        assertNotNull(state.emailError)
        assertNotNull(state.phoneNumberError)
        assertNotNull(state.passwordError)
    }

    @Test
    fun register_showsError_whenPasswordConfirmationMismatches() = runTest {
        val viewModel = AuthViewModel(fakeAuthRepository)
        viewModel.onFullNameChanged("John Doe")
        viewModel.onEmailChanged("john@example.com")
        viewModel.onPhoneNumberChanged("+12345678901")
        viewModel.onPasswordChanged("Secret123!")
        viewModel.onConfirmPasswordChanged("Different123!")

        viewModel.register()

        val state = viewModel.uiState.value
        assertNull(state.fullNameError)
        assertNull(state.emailError)
        assertNotNull(state.confirmPasswordError)
    }

    @Test
    fun register_succeeds_andMasksPhone_whenValid() = runTest {
        val viewModel = AuthViewModel(fakeAuthRepository)
        viewModel.onFullNameChanged("John Doe")
        viewModel.onEmailChanged("john@example.com")
        viewModel.onPhoneNumberChanged("+12345678901")
        viewModel.onPasswordChanged("Secret123!")
        viewModel.onConfirmPasswordChanged("Secret123!")

        viewModel.register()

        val state = viewModel.uiState.value
        assertTrue(state.isOtpSent)
        assertEquals("+12 ***** 8901", state.maskedPhoneNumber)
    }

    @Test
    fun login_showsError_whenCredentialsAreEmpty() = runTest {
        val viewModel = AuthViewModel(fakeAuthRepository)
        viewModel.login()

        val state = viewModel.uiState.value
        assertNotNull(state.emailError)
        assertNotNull(state.passwordError)
    }

    @Test
    fun login_handlesApiError_whenCredentialsInvalid() = runTest {
        mockLoginResult = NetworkResult.ApiError(401, "Invalid email or password.")
        val viewModel = AuthViewModel(fakeAuthRepository)
        viewModel.onEmailChanged("test@example.com")
        viewModel.onPasswordChanged("wrongpassword")

        viewModel.login()

        val state = viewModel.uiState.value
        assertEquals("Invalid credentials or account inactive.", state.errorMessage)
    }

    @Test
    fun setupPassword_showsError_whenFieldsAreEmpty() = runTest {
        val viewModel = AuthViewModel(fakeAuthRepository)
        viewModel.setupPassword()

        val state = viewModel.uiState.value
        assertNotNull(state.setupTokenError)
        assertNotNull(state.newPasswordError)
    }

    @Test
    fun setupPassword_succeeds_whenValid() = runTest {
        val viewModel = AuthViewModel(fakeAuthRepository)
        viewModel.onSetupTokenChanged("valid-token-123")
        viewModel.onNewPasswordChanged("SecurePass123!")
        viewModel.onConfirmNewPasswordChanged("SecurePass123!")

        var successCalled = false
        viewModel.setupPassword(onSuccess = { successCalled = true })
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertNull(state.errorMessage)
        assertNotNull(state.infoMessage)
        assertTrue(successCalled)
    }

    @Test
    fun verifyOtp_succeeds_whenCodeIsValid() = runTest {
        val viewModel = AuthViewModel(fakeAuthRepository)
        viewModel.onEmailChanged("john@example.com")
        viewModel.onOtpChanged("123456")

        var successCalled = false
        viewModel.verifyOtp(onSuccess = { successCalled = true })

        val state = viewModel.uiState.value
        assertTrue(state.isOtpVerified)
        assertTrue(successCalled)
        assertNull(state.errorMessage)
    }

    @Test
    fun verifyOtp_showsError_whenCodeIsShort() = runTest {
        val viewModel = AuthViewModel(fakeAuthRepository)
        viewModel.onEmailChanged("john@example.com")
        viewModel.onOtpChanged("12")

        viewModel.verifyOtp()

        val state = viewModel.uiState.value
        assertFalse(state.isOtpVerified)
        assertNotNull(state.errorMessage)
    }

    @Test
    fun sendOtpForExistingEmail_succeeds_andSetsOtpSent() = runTest {
        val viewModel = AuthViewModel(fakeAuthRepository)
        viewModel.sendOtpForExistingEmail("existing@example.com")

        val state = viewModel.uiState.value
        assertTrue(state.isOtpSent)
        assertEquals("existing@example.com", state.email)
        assertNull(state.errorMessage)
    }
}

