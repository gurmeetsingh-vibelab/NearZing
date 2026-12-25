package com.dealblink.shared.core

import com.dealblink.shared.core.config.AppConfig
import com.dealblink.shared.core.config.FeatureConfig
import com.dealblink.shared.core.data.model.Address
import com.dealblink.shared.core.data.model.BookmarkType
import com.dealblink.shared.core.data.model.BusinessDayHours
import com.dealblink.shared.core.data.model.CustomerBookmark
import com.dealblink.shared.core.data.model.Offer
import com.dealblink.shared.core.data.model.OfferStatus
import com.dealblink.shared.core.data.model.OfferType
import com.dealblink.shared.core.data.model.Product
import com.dealblink.shared.core.data.model.Shop
import com.dealblink.shared.core.data.model.VerificationStatus
import com.dealblink.shared.core.data.model.allImageUrls
import com.dealblink.shared.core.data.model.discountBadgeText
import com.dealblink.shared.core.data.model.discountPercentage
import com.dealblink.shared.core.data.model.formattedCountdown
import com.dealblink.shared.core.data.model.formattedWeeklyHours
import com.dealblink.shared.core.data.model.hasDiscount
import com.dealblink.shared.core.data.model.inclusiveEndDate
import com.dealblink.shared.core.data.model.isEndingSoon
import com.dealblink.shared.core.data.model.isInStock
import com.dealblink.shared.core.data.model.isOpenNow
import com.dealblink.shared.core.data.model.isPubliclyVisible
import com.dealblink.shared.core.data.model.openStatus
import com.dealblink.shared.core.data.model.resolvedTargetId
import com.dealblink.shared.core.data.model.savingsAmount
import com.dealblink.shared.core.data.model.status
import com.dealblink.shared.core.error.userFacingErrorMessage
import com.dealblink.shared.core.format.CurrencyFormatter
import com.dealblink.shared.core.location.GeoUtils
import com.dealblink.shared.core.data.model.hasSubmittedVerification
import com.dealblink.shared.core.data.model.isReadyForVerification
import com.dealblink.shared.core.data.model.verificationChecklist
import com.dealblink.shared.core.validation.OfferValidator
import com.dealblink.shared.core.validation.ProductValidator
import com.dealblink.shared.core.validation.ShopValidator
import com.dealblink.shared.core.validation.UrlUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class CoreDomainLogicTest {

    @Test
    fun geoUtils_calculatesAndFormatsDistanceAccurately() {
        assertFalse(GeoUtils.isValidCoordinate(0.0, 0.0))
        assertTrue(GeoUtils.isValidCoordinate(28.6139, 77.2090))

        // Approx 111 km per degree of latitude
        val dist = GeoUtils.distanceKm(28.0, 77.0, 29.0, 77.0)
        assertTrue(dist in 110.0..112.5)

        assertEquals("Nearby", GeoUtils.formatDistance(0.02))
        assertEquals("450 m", GeoUtils.formatDistance(0.452))
        assertEquals("2.4 km", GeoUtils.formatDistance(2.38))
        assertEquals("15 km", GeoUtils.formatDistance(15.2))
    }

    @Test
    fun currencyFormatter_formatsInrAndDiscountCleanly() {
        assertEquals("₹499", CurrencyFormatter.formatInr(499.0))
        assertEquals("₹1,250.50", CurrencyFormatter.formatInr(1250.5))
        assertEquals("25% OFF", CurrencyFormatter.formatDiscount(25.0, 0.0))
        assertEquals("₹200 OFF", CurrencyFormatter.formatDiscount(0.0, 200.0))
    }

    @Test
    fun shopOpenStatus_handlesRegularOvernightAndTemporarilyClosed() {
        val tz = TimeZone.getTimeZone("Asia/Kolkata")
        val shop = Shop(
            name = "Late Night Cafe",
            timeZoneId = "Asia/Kolkata",
            verificationStatus = VerificationStatus.VERIFIED,
            isActive = true,
            businessHours = mapOf(
                "Monday" to BusinessDayHours(closed = false, opensAt = "18:00", closesAt = "02:00"),
                "Tuesday" to BusinessDayHours(closed = true)
            )
        )
        assertTrue(shop.isPubliclyVisible())

        // Monday 22:00 IST -> open
        val monNight = Calendar.getInstance(tz).apply {
            set(2026, Calendar.MAY, 11, 22, 0, 0) // Monday
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertTrue(shop.isOpenNow(monNight))

        // Tuesday 01:00 IST -> still open from Monday overnight shift
        val tueEarly = Calendar.getInstance(tz).apply {
            set(2026, Calendar.MAY, 12, 1, 0, 0) // Tuesday
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertTrue(shop.isOpenNow(tueEarly))

        // Tuesday 14:00 IST -> closed
        val tueAfternoon = Calendar.getInstance(tz).apply {
            set(2026, Calendar.MAY, 12, 14, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertFalse(shop.isOpenNow(tueAfternoon))

        // Temporarily closed overrides open hours
        val tempClosed = shop.copy(temporarilyClosed = true)
        assertFalse(tempClosed.isOpenNow(monNight))
        assertTrue(tempClosed.openStatus(monNight).isTemporarilyClosed)

        val weekly = shop.formattedWeeklyHours()
        assertEquals(7, weekly.size)
        assertEquals("Monday", weekly[0].first)
        assertEquals("Closed", weekly[1].second)
    }

    @Test
    fun offerHelpers_preserveFlashSaleExactEndTimeAndFormatCountdown() {
        val midnight = Calendar.getInstance().apply {
            set(2026, Calendar.JUNE, 1, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val flash = Offer(
            id = "f1",
            title = "Midnight Flash",
            offerType = OfferType.FLASH_SALE,
            discountPercentage = 40.0,
            startDate = midnight - 3_600_000L,
            endDate = midnight,
            bannerUrl = "https://img/1.webp",
            imageUrls = listOf("https://img/1.webp", "https://img/2.webp")
        )
        // Flash sale exact midnight end is NOT extended by 24h
        assertEquals(midnight, flash.inclusiveEndDate())
        assertEquals(OfferStatus.LIVE, flash.status(midnight - 1_800_000L))
        assertTrue(flash.isEndingSoon(midnight - 1_800_000L))
        assertEquals("30m 00s left", flash.formattedCountdown(midnight - 1_800_000L))
        assertEquals("40% OFF", flash.discountBadgeText())
        assertEquals(2, flash.allImageUrls().size)

        // Regular legacy midnight discount IS inclusive through end of day
        val regular = flash.copy(offerType = OfferType.DISCOUNT)
        assertEquals(midnight + 86_400_000L - 1L, regular.inclusiveEndDate())
    }

    @Test
    fun productAndValidators_enforceDomainAndRuleConstraints() {
        val product = Product(
            name = "Running Shoes",
            price = 1500.0,
            originalPrice = 2000.0,
            stockQuantity = 10,
            isAvailable = true
        )
        assertTrue(product.hasDiscount())
        assertEquals(25, product.discountPercentage())
        assertEquals(500.0, product.savingsAmount(), 0.01)
        assertTrue(product.isInStock())
        assertTrue(ProductValidator.validate(product).isValid)

        val badProduct = product.copy(originalPrice = 1000.0)
        assertFalse(ProductValidator.validate(badProduct).isValid)

        // Discounted in-store event is valid with optional discount
        val now = System.currentTimeMillis()
        val discountedEvent = Offer(
            title = "Weekend Mega Sale Event",
            offerType = OfferType.SPECIAL_EVENT,
            discountPercentage = 15.0,
            startDate = now,
            endDate = now + 7_200_000L
        )
        assertTrue(OfferValidator.validate(discountedEvent).isValid)

        val badShop = Shop(name = "A", address = Address(latitude = 0.0, longitude = 0.0))
        val shopResult = ShopValidator.validate(badShop)
        assertFalse(shopResult.isValid)
        assertTrue("name" in shopResult.fieldErrors)
        assertTrue("location" in shopResult.fieldErrors)
    }

    @Test
    fun bookmarkIdFeatureConfigAndErrorMessages_matchLaunchPolicy() {
        assertFalse(FeatureConfig.IS_PRODUCT_RATING_ENABLED)
        assertEquals(
            "u1_OFFER_o9",
            CustomerBookmark.deterministicId("u1", BookmarkType.OFFER, "o9")
        )
        // Legacy bookmark with empty targetId resolves cleanly from shopId / offerId / eventId
        val legacyShop = CustomerBookmark(customerId = "u1", shopId = "s42", bookmarkType = BookmarkType.SHOP)
        assertEquals("s42", legacyShop.resolvedTargetId())
        val legacyOffer = CustomerBookmark(customerId = "u1", shopId = "s42", offerId = "o77", bookmarkType = BookmarkType.OFFER)
        assertEquals("o77", legacyOffer.resolvedTargetId())
        val legacyEvent = CustomerBookmark(customerId = "u1", shopId = "s42", eventId = "e11", bookmarkType = BookmarkType.EVENT)
        assertEquals("e11", legacyEvent.resolvedTargetId())
        val explicitTarget = CustomerBookmark(customerId = "u1", shopId = "s42", bookmarkType = BookmarkType.OFFER, targetId = "o99")
        assertEquals("o99", explicitTarget.resolvedTargetId())
        val msg = userFacingErrorMessage("customers only")
        assertEquals("NearZing", AppConfig.APP_BRAND_NAME)
        assertEquals("NearZing Partner", AppConfig.PARTNER_BRAND_NAME)
        assertEquals("support@nearzing.in", AppConfig.SUPPORT_EMAIL)
        assertTrue(msg.contains(AppConfig.PARTNER_BRAND_NAME))
        assertEquals(
            "We couldn't connect right now. Please check your internet connection and try again.",
            userFacingErrorMessage("network_error")
        )

        // Technical / Firebase / developer errors must NEVER leak to users
        val indexError = com.dealblink.shared.core.error.UserFacingError.from(
            RuntimeException("FAILED_PRECONDITION: The query requires an index on firestore collection offers")
        )
        assertFalse(indexError.lowercase().contains("firestore"))
        assertFalse(indexError.lowercase().contains("index"))
        assertFalse(indexError.lowercase().contains("precondition"))

        val permissionError = com.dealblink.shared.core.error.UserFacingError.from(
            RuntimeException("PERMISSION_DENIED: Missing or insufficient permissions for uid=abc123")
        )
        assertFalse(permissionError.lowercase().contains("permission_denied"))
        assertFalse(permissionError.lowercase().contains("uid"))

        val nullCrash = com.dealblink.shared.core.error.UserFacingError.from(
            NullPointerException("Attempt to invoke virtual method on null object reference token")
        )
        assertFalse(nullCrash.lowercase().contains("null"))
        assertFalse(nullCrash.lowercase().contains("token"))
        assertEquals(com.dealblink.shared.core.error.UserFacingError.DEFAULT_FALLBACK, nullCrash)

        val prefixedTechLeak = com.dealblink.shared.core.error.UserFacingError.from(
            IllegalArgumentException("Shop document uid cannot be null in firestore batch")
        )
        assertEquals(com.dealblink.shared.core.error.UserFacingError.DEFAULT_FALLBACK, prefixedTechLeak)
    }

    @Test
    fun shopVerificationChecklistAndUrlUtils_enforceCompletenessAndSafety() {
        val incomplete = Shop(name = "Cafe", bannerUrl = "", address = Address(latitude = 0.0, longitude = 0.0))
        assertFalse(incomplete.isReadyForVerification())
        assertEquals(5, incomplete.verificationChecklist().size)
        assertFalse(incomplete.hasSubmittedVerification())

        val complete = Shop(
            name = "NearZing Roasters",
            bannerUrl = "https://firebasestorage.googleapis.com/v0/b/test/o/banner.webp",
            address = Address(latitude = 28.6139, longitude = 77.2090),
            contactInfo = com.dealblink.shared.core.data.model.ContactInfo(phone = "+919876543210"),
            businessHours = mapOf("Monday" to BusinessDayHours(closed = false)),
            verificationSubmittedAt = 1_700_000_000_000L
        )
        assertTrue(complete.isReadyForVerification())
        assertTrue(complete.hasSubmittedVerification())

        assertTrue(UrlUtils.isSafeExternalUrl("https://nearzing.in/privacy"))
        assertTrue(UrlUtils.isSafeExternalUrl("http://example.com/menu"))
        assertFalse(UrlUtils.isSafeExternalUrl("javascript:alert(1)"))
        assertFalse(UrlUtils.isSafeExternalUrl("file:///etc/passwd"))
        assertFalse(UrlUtils.isSafeExternalUrl("intent://scan/#Intent;end"))
        assertFalse(UrlUtils.isSafeExternalUrl("content://com.dealblink.provider/secret"))
        assertEquals("https://myshop.in", UrlUtils.normalizeSafeWebsiteUrl("myshop.in"))
        assertEquals(null, UrlUtils.normalizeSafeWebsiteUrl("javascript:void(0)"))
    }
}
