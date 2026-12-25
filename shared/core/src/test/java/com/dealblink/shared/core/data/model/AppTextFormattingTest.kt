package com.dealblink.shared.core.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class AppTextFormattingTest {

    @Test
    fun strictTitleCase_capitalizesEveryWordAndLowercasesRemainingLetters() {
        assertEquals(
            "Welcome To Our New Application Dashboard",
            "wELCOME to OUR new APPLICATION dashboard".toStrictAppTitleCase()
        )
        assertEquals(
            "First Name And Last Name (Optional)",
            "FIRST name AND last NAME (OPTIONAL)".toStrictAppTitleCase()
        )
    }

    @Test
    fun titleCase_normalizesEveryWord() {
        assertEquals("Usb Mobile Charger", "uSb MOBILE charger".toAppTitleCase())
        assertEquals("Men's T-Shirts", "MEN'S t-SHIRTS".toAppTitleCase())
    }

    @Test
    fun sentenceCase_normalizesWhitespaceAndPreservesAcronyms() {
        assertEquals(
            "Fresh food with USB charging tables. Open 24/7 for UPI payments!",
            "  fresh   food with USB charging tables.   open 24/7 for UPI payments!  ".toAppSentenceCase()
        )
    }

    @Test
    fun productFormatting_usesTitleCaseForNameAndSentenceCaseForDescription() {
        val formatted = Product(
            name = "PREMIUM phone CASE",
            description = "protects your phone from drops. compatible with USB-C cables.",
            category = "mobile ACCESSORIES",
            tags = listOf("NEW arrival", "new ARRIVAL")
        ).withStandardText()

        assertEquals("Premium Phone Case", formatted.name)
        assertEquals("Protects your phone from drops. Compatible with USB-C cables.", formatted.description)
        assertEquals("Mobile Accessories", formatted.category)
        assertEquals(listOf("New Arrival"), formatted.tags)
    }
}
