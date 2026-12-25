package com.dealblink.business.ui.screens.products

import org.junit.Assert.assertEquals
import org.junit.Test

class ProductPricingTest {

    @Test
    fun enteringOnlyMrp_doesNotShowHundredPercentDiscount() {
        assertEquals(0, calculateProductDiscountPercent(originalPrice = 100.0, sellingPrice = 0.0))
    }

    @Test
    fun validPrices_calculateExpectedDiscount() {
        assertEquals(20, calculateProductDiscountPercent(originalPrice = 100.0, sellingPrice = 80.0))
    }

    @Test
    fun sellingPriceAtOrAboveMrp_hasNoDiscount() {
        assertEquals(0, calculateProductDiscountPercent(originalPrice = 100.0, sellingPrice = 100.0))
        assertEquals(0, calculateProductDiscountPercent(originalPrice = 100.0, sellingPrice = 120.0))
    }
}
