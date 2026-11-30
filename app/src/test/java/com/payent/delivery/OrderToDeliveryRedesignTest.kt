package com.payent.delivery

import com.payent.delivery.core.network.NetworkResult
import com.payent.delivery.data.remote.dto.ActiveDeliveryDto
import com.payent.delivery.data.remote.dto.DeliveryStepResponseDto
import com.payent.delivery.domain.model.KycStatus
import com.payent.delivery.domain.model.Order
import com.payent.delivery.domain.model.OrderStatus
import com.payent.delivery.domain.repository.OrdersRepository
import com.payent.delivery.feature.orders.OrdersViewModel
import com.payent.delivery.feature.orders.getOrderDisplayInfo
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
class OrderToDeliveryRedesignTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val testOrders = listOf(
        Order(
            id = "ord_101",
            orderNumber = "PAYENT-ORD-8821",
            vendorName = "Apex Bike Rentals (Downtown)",
            vendorAddress = "742 Evergreen Ave, Sector 4",
            deliveryAddress = "104 West 4th Street, Metro Heights, Apt 12B",
            rentalPeriod = "2-Day Rental — Mountain Bike",
            payoutAmount = 45.00,
            status = OrderStatus.AVAILABLE
        ),
        Order(
            id = "ord_102",
            orderNumber = "PAYENT-ORD-8822",
            vendorName = "Payent Camera Studio",
            vendorAddress = "104 West 4th Street, Bay 9",
            deliveryAddress = "310 Broad Street, Creative Hub #301",
            rentalPeriod = "3-Day Rental — DSLR 4K Camera",
            payoutAmount = 85.00,
            status = OrderStatus.AVAILABLE
        ),
        Order(
            id = "ord_103",
            orderNumber = "PAYENT-ORD-8823",
            vendorName = "CampCraft Gear Co.",
            vendorAddress = "21 Park Avenue, Green Ridge",
            deliveryAddress = "450 University Ave, Event Hall 2",
            rentalPeriod = "4-Day Rental — Camping Tent",
            payoutAmount = 120.00,
            status = OrderStatus.AVAILABLE
        ),
        Order(
            id = "ord_104",
            orderNumber = "PAYENT-ORD-8824",
            vendorName = "PowerPro Rentals",
            vendorAddress = "56 Lake View St, Sector 12",
            deliveryAddress = "Tower 7, DLF Cyber City",
            rentalPeriod = "2-Day Rental — Generator",
            payoutAmount = 150.00,
            status = OrderStatus.AVAILABLE
        )
    )

    private var activeDeliveryStub: ActiveDeliveryDto? = ActiveDeliveryDto(
        deliveryId = "del_active_99",
        bookingId = "PAYENT-ORD-8821",
        deliveryType = "OUTBOUND",
        status = "ASSIGNED",
        allowedNextSteps = listOf("LENDER_REACHED", "PICKUP_FAILED", "CANCELLED")
    )

    private val mockOrdersRepository = object : com.payent.delivery.testutil.FakeOrdersRepository() {
        init {
            availableList = testOrders
        }

        override suspend fun getActiveDelivery(): NetworkResult<ActiveDeliveryDto?> =
            NetworkResult.Success(activeDeliveryStub)

        override suspend fun progressStep(
            deliveryId: String,
            stepAction: String,
            idempotencyKey: String,
            notes: String?,
            latitude: Double?,
            longitude: Double?
        ): NetworkResult<DeliveryStepResponseDto> {
            activeDeliveryStub = activeDeliveryStub?.copy(
                status = stepAction,
                allowedNextSteps = listOf("ITEM_VERIFIED")
            )
            return NetworkResult.Success(
                DeliveryStepResponseDto(
                    deliveryId = deliveryId,
                    newStatus = stepAction,
                    isTerminal = false
                )
            )
        }
    }

    private lateinit var viewModel: OrdersViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = OrdersViewModel(mockOrdersRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testDynamicOrderDetailsDisplayInfoForAllProducts() {
        // Mountain Bike
        val bikeOrder = testOrders[0]
        val bikeInfo = getOrderDisplayInfo(bikeOrder)
        assertEquals("Mountain Bike", bikeInfo.title)
        assertEquals("Sports & Fitness", bikeInfo.category)
        assertNotNull(bikeInfo.drawableRes)

        // DSLR Camera
        val cameraOrder = testOrders[1]
        val cameraInfo = getOrderDisplayInfo(cameraOrder)
        assertEquals("DSLR Camera", cameraInfo.title)
        assertEquals("Electronics", cameraInfo.category)
        assertNotNull(cameraInfo.drawableRes)

        // Camping Tent
        val tentOrder = testOrders[2]
        val tentInfo = getOrderDisplayInfo(tentOrder)
        assertEquals("Camping Tent", tentInfo.title)
        assertEquals("Outdoor & Gear", tentInfo.category)
        assertNotNull(tentInfo.drawableRes)

        // Generator
        val genOrder = testOrders[3]
        val genInfo = getOrderDisplayInfo(genOrder)
        assertEquals("Generator", genInfo.title)
        assertEquals("Machinery & Power", genInfo.category)
        assertNotNull(genInfo.drawableRes)
    }

    @Test
    fun testAtomicOrderAcceptanceRequiresKycAndOnline() = runTest {
        val order = testOrders.first()

        // 1. Offline partner cannot accept
        viewModel.updateOnlineStatus(false)
        viewModel.requestAcceptOrder(order)
        assertTrue(viewModel.uiState.value.showOfflineWarningDialog)
        assertFalse(viewModel.uiState.value.showAcceptConfirmationDialog)

        // 2. Unverified KYC partner cannot accept
        viewModel.dismissOfflineWarningDialog()
        viewModel.updateOnlineStatus(true)
        viewModel.updatePartnerKycStatus(KycStatus.NOT_VERIFIED)
        viewModel.requestAcceptOrder(order)
        assertTrue(viewModel.uiState.value.showKycRequiredDialog)
        assertFalse(viewModel.uiState.value.showAcceptConfirmationDialog)

        // 3. Online and Verified KYC partner triggers confirmation dialog
        viewModel.dismissKycRequiredDialog()
        viewModel.updatePartnerKycStatus(KycStatus.VERIFIED)
        viewModel.requestAcceptOrder(order)
        assertTrue(viewModel.uiState.value.showAcceptConfirmationDialog)

        // 4. Confirm acceptance adds order to active and sets status to ACCEPTED
        var acceptedCallbackOrder: Order? = null
        viewModel.confirmAcceptOrder { acceptedCallbackOrder = it }
        assertNotNull(acceptedCallbackOrder)
        assertEquals(OrderStatus.ACCEPTED, acceptedCallbackOrder?.status)
    }

    @Test
    fun testProgressDeliveryStep_succeeds_andRefreshesActiveDelivery() = runTest {
        viewModel.refreshActiveDelivery()
        val initialDelivery = viewModel.uiState.value.activeDelivery
        assertNotNull(initialDelivery)
        assertEquals("ASSIGNED", initialDelivery?.status)
        assertEquals(listOf("LENDER_REACHED", "PICKUP_FAILED", "CANCELLED"), viewModel.uiState.value.allowedNextSteps)

        // Progress step: LENDER_REACHED
        viewModel.progressDeliveryStep(stepAction = "LENDER_REACHED")

        val state = viewModel.uiState.value
        assertFalse(state.isProgressingStep)
        assertNull(state.activeStepAction)
        assertNull(state.stepIdempotencyKey)
        assertNull(state.stepErrorMessage)
        assertEquals("LENDER_REACHED", state.activeDelivery?.status)
    }
}
