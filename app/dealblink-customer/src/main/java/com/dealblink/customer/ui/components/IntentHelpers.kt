package com.dealblink.customer.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.dealblink.shared.core.config.AppConfig
import com.dealblink.shared.core.data.model.Event
import com.dealblink.shared.core.data.model.Offer
import com.dealblink.shared.core.data.model.Product
import com.dealblink.shared.core.data.model.Shop
import com.dealblink.shared.core.data.model.discountBadgeText
import com.dealblink.shared.core.format.CurrencyFormatter
import com.dealblink.shared.core.location.GeoUtils
import com.dealblink.shared.core.validation.UrlUtils

object CustomerIntents {

    fun openDirections(
        context: Context,
        latitude: Double,
        longitude: Double,
        label: String = ""
    ) {
        if (!GeoUtils.isValidCoordinate(latitude, longitude)) {
            Toast.makeText(context, "Directions are unavailable for this shop.", Toast.LENGTH_SHORT).show()
            return
        }
        val nativeUri = Uri.parse(GeoUtils.googleMapsDirectionsUri(latitude, longitude, label))
        val nativeIntent = Intent(Intent.ACTION_VIEW, nativeUri)
        val launchedNative = runCatching { context.startActivity(nativeIntent) }.isSuccess
        if (!launchedNative) {
            val webUrl = GeoUtils.googleMapsWebDirectionsUri(latitude, longitude)
            val launchedWeb = UrlUtils.isSafeExternalUrl(webUrl) &&
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(webUrl))) }.isSuccess
            if (!launchedWeb) {
                Toast.makeText(context, "No maps or browser app available.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun dialPhone(context: Context, phone: String) {
        val cleaned = phone.trim().filter { it.isDigit() || it == '+' || it == '-' || it == ' ' || it == '(' || it == ')' }
        val digitCount = cleaned.count { it.isDigit() }
        if (digitCount < 3) {
            Toast.makeText(context, "Phone number is unavailable.", Toast.LENGTH_SHORT).show()
            return
        }
        val launched = runCatching {
            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(cleaned)}")))
        }.isSuccess
        if (!launched) {
            Toast.makeText(context, "No phone app available on this device.", Toast.LENGTH_SHORT).show()
        }
    }

    fun openWhatsApp(context: Context, whatsappNumber: String, message: String = "") {
        val cleanDigits = whatsappNumber.filter { it.isDigit() }
        if (cleanDigits.length !in 7..15) {
            Toast.makeText(context, "WhatsApp contact is unavailable.", Toast.LENGTH_SHORT).show()
            return
        }
        val encodedMsg = if (message.isNotBlank()) "?text=${Uri.encode(message)}" else ""
        val waUrl = "https://wa.me/$cleanDigits$encodedMsg"
        if (!UrlUtils.isSafeExternalUrl(waUrl)) {
            Toast.makeText(context, "Could not open WhatsApp.", Toast.LENGTH_SHORT).show()
            return
        }
        val launched = runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(waUrl))) }.isSuccess
        if (!launched) {
            Toast.makeText(context, "Could not open WhatsApp.", Toast.LENGTH_SHORT).show()
        }
    }

    fun openUrl(context: Context, url: String) {
        val safeUrl = UrlUtils.normalizeSafeWebsiteUrl(url)
        if (safeUrl == null) {
            Toast.makeText(context, "This link isn't valid.", Toast.LENGTH_SHORT).show()
            return
        }
        val launched = runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
        }.isSuccess
        if (!launched) {
            Toast.makeText(context, "No browser app available.", Toast.LENGTH_SHORT).show()
        }
    }

    fun sendSupportEmail(context: Context, subject: String = "${AppConfig.APP_BRAND_NAME} Support") {
        val uri = Uri.parse("mailto:${AppConfig.SUPPORT_EMAIL}?subject=${Uri.encode(subject)}")
        val launched = runCatching { context.startActivity(Intent(Intent.ACTION_SENDTO, uri)) }.isSuccess
        if (!launched) {
            Toast.makeText(context, "Email us at ${AppConfig.SUPPORT_EMAIL}", Toast.LENGTH_LONG).show()
        }
    }

    fun shareShop(context: Context, shop: Shop) {
        val parts = buildList {
            add("Check out ${shop.name} on ${AppConfig.APP_BRAND_NAME}!")
            val location = listOf(shop.mallName, shop.address.formattedAddress)
                .filter { it.isNotBlank() }
                .joinToString(" · ")
            if (location.isNotBlank()) add("Location: $location")
            if (GeoUtils.isValidCoordinate(shop.address.latitude, shop.address.longitude)) {
                add("Directions: ${GeoUtils.googleMapsWebDirectionsUri(shop.address.latitude, shop.address.longitude)}")
            }
        }
        shareText(context, "Share Shop", parts.joinToString("\n"))
    }

    fun shareOffer(context: Context, offer: Offer, shopName: String, shop: Shop? = null) {
        val badge = offer.discountBadgeText()
        val parts = buildList {
            val headline = if (badge.isNotBlank()) "$badge — ${offer.title}" else offer.title
            add(if (shopName.isNotBlank()) "$headline at $shopName" else headline)
            if (offer.description.isNotBlank()) add(offer.description)
            shop?.let {
                if (it.address.formattedAddress.isNotBlank()) add("Visit: ${it.address.formattedAddress}")
                if (GeoUtils.isValidCoordinate(it.address.latitude, it.address.longitude)) {
                    add("Maps: ${GeoUtils.googleMapsWebDirectionsUri(it.address.latitude, it.address.longitude)}")
                }
            }
            add("Found on ${AppConfig.APP_BRAND_NAME}")
        }
        shareText(context, "Share Deal", parts.joinToString("\n"))
    }

    fun shareEvent(context: Context, event: Event, shopName: String) {
        val parts = buildList {
            add(if (shopName.isNotBlank()) "${event.title} at $shopName" else event.title)
            if (event.description.isNotBlank()) add(event.description)
            if (event.location.isNotBlank()) add("Venue: ${event.location}")
            add("Found on ${AppConfig.APP_BRAND_NAME}")
        }
        shareText(context, "Share Event", parts.joinToString("\n"))
    }

    fun shareProduct(context: Context, product: Product, shopName: String) {
        val parts = buildList {
            add("${product.name} — ${CurrencyFormatter.formatInr(product.price)}")
            if (shopName.isNotBlank()) add("Available in-store at $shopName")
            if (product.description.isNotBlank()) add(product.description)
            add("Found on ${AppConfig.APP_BRAND_NAME}")
        }
        shareText(context, "Share Product", parts.joinToString("\n"))
    }

    private fun shareText(context: Context, chooserTitle: String, body: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, body)
        }
        runCatching {
            context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
        }
    }
}
