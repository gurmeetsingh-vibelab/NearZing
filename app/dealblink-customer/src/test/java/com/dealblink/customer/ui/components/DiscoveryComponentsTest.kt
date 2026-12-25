package com.dealblink.customer.ui.components

import com.dealblink.shared.core.config.AppConfig
import com.dealblink.shared.core.data.model.Offer
import com.dealblink.shared.core.data.model.isLive
import com.dealblink.shared.core.validation.UrlUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class DiscoveryComponentsTest {

    @Test
    fun `permission errors are converted to customer friendly copy`() {
        assertEquals(
            "We couldn't complete this action right now. Please sign in again and retry.",
            customerFriendlyErrorMessage("PERMISSION_DENIED: Missing or insufficient permissions")
        )
    }

    @Test
    fun `firestore index errors are sanitized to warm consumer copy`() {
        val result = customerFriendlyErrorMessage("FAILED_PRECONDITION: The query requires an index on shops")
        assertFalse(result.contains("index", ignoreCase = true))
        assertFalse(result.contains("query", ignoreCase = true))
        assertEquals("We couldn't refresh right now. Please try again in a moment.", result)
    }

    @Test
    fun `technical exception details are never displayed`() {
        val result = customerFriendlyErrorMessage(
            "com.google.firebase.FirebaseException: status{code=13}",
            fallback = "Please try again."
        )

        assertEquals("Please try again.", result)
        assertFalse(result.contains("firebase", ignoreCase = true))
    }

    @Test
    fun `business account guidance identifies the partner app`() {
        assertEquals(
            "This email is linked to a business account. Please use the ${AppConfig.PARTNER_BRAND_NAME} app or sign in with a different email.",
            customerFriendlyErrorMessage("This app is for customers only")
        )
    }

    @Test
    fun `intentional validation copy remains specific`() {
        assertEquals(
            "Passwords do not match.",
            customerFriendlyErrorMessage("Passwords do not match.")
        )
    }

    @Test
    fun `distance calculation returns zero for the same point`() {
        val distance = distanceBetweenKm(28.6139, 77.2090, 28.6139, 77.2090)

        assertTrue(distance < 0.001)
    }

    @Test
    fun `promotion remains live through its date-only final day`() {
        val endOfSelectedDate = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val laterOnFinalDay = endOfSelectedDate + (12 * 60 * 60 * 1000L)
        val offer = Offer(
            isActive = true,
            startDate = endOfSelectedDate - 86_400_000L,
            endDate = endOfSelectedDate
        )

        assertTrue(offer.isLive(laterOnFinalDay))
    }

    @Test
    fun `external url validation blocks dangerous schemes and normalizes valid domains`() {
        assertNull(UrlUtils.normalizeSafeWebsiteUrl("javascript:alert(1)"))
        assertNull(UrlUtils.normalizeSafeWebsiteUrl("file:///etc/passwd"))
        assertNull(UrlUtils.normalizeSafeWebsiteUrl("intent://scan/#Intent;end"))
        assertEquals("https://nearzing.com", UrlUtils.normalizeSafeWebsiteUrl("nearzing.com"))
        assertTrue(UrlUtils.isSafeExternalUrl("https://nearzing.com/privacy"))
    }
}
