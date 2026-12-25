package com.dealblink.shared.core.data.model

import java.util.Locale

private fun String.normalizedWhitespace(): String =
    trim().replace(Regex("\\s+"), " ")

/**
 * Legacy strict title-case rule: every alphabetic word starts with one uppercase letter
 * and all remaining letters are lowercase. Kept for explicit title formatting only.
 */
fun String.toStrictAppTitleCase(): String {
    val locale = Locale.getDefault()
    return lowercase(locale).replace(Regex("\\p{L}[\\p{L}\\p{M}’']*")) { match ->
        match.value.replaceFirstChar { first -> first.titlecase(locale) }
    }
}

/** Standard formatting for short user-entered names, labels, and titles. */
fun String.toAppTitleCase(): String {
    return normalizedWhitespace().toStrictAppTitleCase()
}

/**
 * Natural sentence case for descriptions, terms, and body copy.
 * Trims extra whitespace, preserves intentional acronyms (e.g. USB, MRP, UPI),
 * and capitalizes the start of sentences without title-casing every word.
 */
fun String.toAppSentenceCase(): String {
    val cleaned = normalizedWhitespace()
    if (cleaned.isEmpty()) return cleaned
    val locale = Locale.getDefault()
    val result = StringBuilder(cleaned.length)
    var capitalizeNext = true

    for (ch in cleaned) {
        if (capitalizeNext && ch.isLetter()) {
            result.append(ch.titlecase(locale))
            capitalizeNext = false
        } else {
            result.append(ch)
            if (ch == '.' || ch == '!' || ch == '?') {
                capitalizeNext = true
            }
        }
    }
    return result.toString()
}

fun Shop.withStandardText(): Shop = copy(
    name = name.toAppTitleCase(),
    description = description.toAppSentenceCase(),
    subcategory = subcategory.toAppTitleCase(),
    mallName = mallName.toAppTitleCase(),
    floorOrUnit = floorOrUnit.trim(),
    address = address.copy(
        street = address.street.toAppTitleCase(),
        city = address.city.toAppTitleCase(),
        state = address.state.toAppTitleCase()
    )
)

fun Product.withStandardText(): Product = copy(
    name = name.toAppTitleCase(),
    description = description.toAppSentenceCase(),
    category = category.toAppTitleCase(),
    tags = tags.map(String::toAppTitleCase).distinct()
)

fun Offer.withStandardText(): Offer = copy(
    title = title.toAppTitleCase(),
    description = description.toAppSentenceCase(),
    eventLocation = eventLocation.toAppTitleCase(),
    termsAndConditions = termsAndConditions.toAppSentenceCase()
)
