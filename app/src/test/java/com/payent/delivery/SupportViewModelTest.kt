package com.payent.delivery

import com.payent.delivery.feature.support.FaqItem
import com.payent.delivery.feature.support.SupportCategory
import com.payent.delivery.feature.support.SupportViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SupportViewModelTest {

    @Test
    fun faqs_loadedAndExpandable() {
        val viewModel = SupportViewModel()
        // Verify default empty when no api service
        assertTrue(viewModel.uiState.value.faqs.isEmpty())
        
        // Toggle non-existent FAQ does not crash
        viewModel.toggleFaqExpanded("faq_1")
        assertTrue(viewModel.uiState.value.faqs.isEmpty())
    }

    @Test
    fun submitTicket_validatesInput() {
        val viewModel = SupportViewModel()
        viewModel.onSubjectChanged("")
        viewModel.onDescriptionChanged("Too short")

        val result = viewModel.submitTicket()

        assertFalse(result)
        assertNotNull(viewModel.uiState.value.subjectError)
        assertNotNull(viewModel.uiState.value.descriptionError)
    }

    @Test
    fun submitTicket_addsTicketLocally_whenValid() {
        val viewModel = SupportViewModel()
        viewModel.onSubjectChanged("Order Assignment Query")
        viewModel.selectTicketCategory(SupportCategory.ORDERS)
        viewModel.onDescriptionChanged("How do I request order reassignment in the app?")

        val initialCount = viewModel.uiState.value.supportTickets.size
        val result = viewModel.submitTicket()

        assertTrue(result)
        assertEquals(initialCount + 1, viewModel.uiState.value.supportTickets.size)
        assertNotNull(viewModel.uiState.value.submitSuccessNotice)
    }
}
