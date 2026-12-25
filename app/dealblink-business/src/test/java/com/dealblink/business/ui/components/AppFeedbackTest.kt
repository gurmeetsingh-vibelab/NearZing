package com.dealblink.business.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppFeedbackTest {

    @Test
    fun `permission errors are replaced with a user friendly message`() {
        val result = userFriendlyErrorMessage(
            "PERMISSION_DENIED: Missing or insufficient permissions."
        )

        assertEquals(
            "We couldn't complete this action right now. Please sign in again and retry.",
            result
        )
    }

    @Test
    fun `technical exception details are not exposed`() {
        val result = userFriendlyErrorMessage(
            "com.google.firebase.FirebaseException: internal status{code=13}",
            fallback = "Please try again."
        )

        assertFalse(result.contains("firebase", ignoreCase = true))
        assertFalse(result.contains("status{", ignoreCase = true))
        assertFalse(result.contains("code=13", ignoreCase = true))
        assertTrue(result.contains("try again", ignoreCase = true))
    }

    @Test
    fun `intentional validation messages remain specific`() {
        assertEquals(
            "Passwords do not match.",
            userFriendlyErrorMessage("Passwords do not match.")
        )
    }

    @Test
    fun `customer account guidance identifies the correct app`() {
        val result = userFriendlyErrorMessage("This app is for business users only")
        assertTrue(result.contains("customer account", ignoreCase = true))
        assertTrue(result.contains("NearZing", ignoreCase = true))
    }
}
