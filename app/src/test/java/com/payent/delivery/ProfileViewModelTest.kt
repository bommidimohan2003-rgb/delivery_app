package com.payent.delivery

import com.payent.delivery.core.network.NetworkResult
import com.payent.delivery.data.remote.dto.AuthResponseDto
import com.payent.delivery.domain.model.AuthState
import com.payent.delivery.domain.model.DeliveryPartner
import com.payent.delivery.domain.model.KycDocumentStatus
import com.payent.delivery.domain.model.KycDocumentType
import com.payent.delivery.domain.model.KycStatus
import com.payent.delivery.domain.repository.AuthRepository
import com.payent.delivery.feature.profile.ProfileViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ProfileViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val testPartner = DeliveryPartner(
        id = "p_101",
        name = "Test Partner",
        phoneNumber = "+1234567890",
        email = "test@example.com",
        kycStatus = KycStatus.NOT_STARTED
    )

    private val fakeAuthRepository = object : com.payent.delivery.testutil.FakeAuthRepository(testPartner) {}

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun editProfileValidation_failsWhenPhoneInvalid() = runTest {
        val viewModel = ProfileViewModel(fakeAuthRepository)
        viewModel.initEditProfileForm()

        viewModel.onEditPhoneChanged("123")
        val result = viewModel.saveProfileChanges()

        assertFalse(result)
        assertNotNull(viewModel.uiState.value.editPhoneError)
    }

    @Test
    fun saveProfileChanges_updatesLocallyWhenValid() = runTest {
        val viewModel = ProfileViewModel(fakeAuthRepository)
        viewModel.initEditProfileForm()

        viewModel.onEditPhoneChanged("+12345678901")
        viewModel.onEditVehicleRegNumberChanged("KA01AB1234")

        val result = viewModel.saveProfileChanges()

        assertTrue(result)
        assertEquals("+12345678901", viewModel.uiState.value.partner?.phoneNumber)
        assertEquals("KA01AB1234", viewModel.uiState.value.partner?.vehicleRegistrationNumber)
        assertNotNull(viewModel.uiState.value.isProfileSaveSuccessMessage)
    }

    @Test
    fun kycDocumentSelection_andSubmission() = runTest {
        val viewModel = ProfileViewModel(fakeAuthRepository)

        viewModel.selectKycDocument(KycDocumentType.DRIVING_LICENCE, "content://uri_dl", "dl.jpg")
        viewModel.selectKycDocument(KycDocumentType.AADHAAR_CARD, "content://uri_aadhaar", "aadhaar.jpg")
        viewModel.selectKycDocument(KycDocumentType.BANK_PASSBOOK, "content://uri_passbook", "passbook.jpg")

        viewModel.submitKycDocuments()

        assertEquals(KycDocumentStatus.UNDER_REVIEW, viewModel.uiState.value.kycOverallStatus)
        assertEquals(KycStatus.SUBMITTED, viewModel.uiState.value.partner?.kycStatus)
    }
}
