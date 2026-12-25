package com.dealblink.shared.core.error

import com.dealblink.shared.core.config.AppConfig
import java.util.Locale

/**
 * Converts service, Firebase, storage, and repository failures into warm,
 * consumer-friendly copy. Technical codes, stack details, and developer terms
 * are never exposed to end users.
 */
object UserFacingError {
    const val DEFAULT_FALLBACK: String =
        "Something didn't go through. Please try again in a moment."

    fun from(
        throwable: Throwable?,
        fallback: String = DEFAULT_FALLBACK
    ): String = fromMessage(throwable?.message, fallback)

    fun fromMessage(
        message: String?,
        fallback: String = DEFAULT_FALLBACK
    ): String {
        val safeFallback = sanitizeFallback(fallback)
        val original = message?.trim().orEmpty()
        if (original.isBlank()) return safeFallback

        val value = original.lowercase(Locale.ROOT)
        val customerApp = AppConfig.APP_BRAND_NAME
        val partnerApp = AppConfig.PARTNER_BRAND_NAME

        return when {
            value.contains("customers only") ->
                "This email is linked to a business account. Please use the $partnerApp app or sign in with a different email."

            value.contains("business users only") ->
                "This email is linked to a customer account. Please use the $customerApp app or sign in with a different email."

            value.contains("customer account") ->
                "This email is linked to a customer account. Please use the $customerApp app or sign in with a different email."

            value.contains("business account") ->
                "This email is linked to a business account. Please use the $partnerApp app or sign in with a different email."

            listOf(
                "invalid credential",
                "invalid-credential",
                "wrong password",
                "user-not-found",
                "invalid login",
                "malformed or has expired",
                "supplied auth credential is incorrect"
            ).any(value::contains) ->
                "The email or password didn't match. Please double-check and try again."

            listOf("invalid-email", "badly formatted", "invalid email").any(value::contains) ->
                "Please enter a valid email address."

            listOf("email-already-in-use", "email address is already", "already in use")
                .any(value::contains) ->
                "An account already exists for this email. Please sign in instead."

            listOf("weak-password", "password should be at least").any(value::contains) ->
                "Please choose a password with at least 6 characters."

            listOf("user-disabled", "account has been disabled").any(value::contains) ->
                "This account is temporarily unavailable. Please contact support for help."

            listOf(
                "too-many-requests",
                "too many requests",
                "blocked all requests",
                "unusual activity",
                "resource_exhausted"
            ).any(value::contains) ->
                "Too many attempts right now. Please wait a few minutes and try again."

            listOf("requires-recent-login", "recent authentication", "credential is too old")
                .any(value::contains) ->
                "For your security, please enter your password again to continue."

            listOf(
                "not authenticated",
                "authentication required",
                "no current user",
                "user not authenticated",
                "no user logged in",
                "session has expired",
                "unauthenticated"
            ).any(value::contains) ->
                "Please sign in to continue."

            listOf(
                "permission_denied",
                "permission denied",
                "insufficient permission",
                "missing permission",
                "unauthorized"
            ).any(value::contains) ->
                "We couldn't complete this action right now. Please sign in again and retry."

            listOf(
                "failed_precondition",
                "requires an index",
                "composite index",
                "aborted",
                "internal"
            ).any(value::contains) ->
                "We couldn't refresh right now. Please try again in a moment."

            listOf(
                "network",
                "offline",
                "unavailable",
                "timed out",
                "timeout",
                "deadline_exceeded",
                "unable to resolve host",
                "unknownhost",
                "network_error",
                "socket",
                "connection reset",
                "econn",
                "ssl",
                "tls"
            ).any(value::contains) ->
                "We couldn't connect right now. Please check your internet connection and try again."

            listOf("location permission", "location access").any(value::contains) ->
                "Location access helps show nearby shops. You can enable it anytime in Settings."

            listOf("location disabled", "gps disabled", "location services").any(value::contains) ->
                "Please turn on location services to find nearby shops."

            listOf("too detailed", "upload limit", "optimize this image", "too large to process")
                .any(value::contains) ->
                "This photo couldn't be prepared. Please choose a different photo."

            listOf(
                "format is not supported",
                "could not decode",
                "could not read",
                "unsupported image",
                "invalid image"
            ).any(value::contains) ->
                "Please choose a JPEG, PNG, WebP, or HEIC photo."

            value.contains("upload") && listOf("failed", "error", "exception").any(value::contains) ->
                "The photo couldn't be uploaded. Please check your connection and try again."

            listOf("storage quota", "quota exceeded").any(value::contains) ->
                "Photo uploads are temporarily unavailable. Please try again later."

            listOf("shop not found", "offer not found", "product not found", "event not found")
                .any(value::contains) ->
                "This item is no longer available. Please refresh to see the latest deals."

            listOf("invalid_argument", "invalid location coordinates").any(value::contains) ->
                "Please check your details and try again."

            isDeliberateUserMessage(value) -> original
            else -> safeFallback
        }
    }

    private fun sanitizeFallback(fallback: String): String {
        val cleaned = fallback.trim()
        if (cleaned.isBlank() || hasTechnicalJargon(cleaned.lowercase(Locale.ROOT))) {
            return DEFAULT_FALLBACK
        }
        return cleaned
    }

    private fun isDeliberateUserMessage(value: String): Boolean {
        if (value.length > 160 || hasTechnicalJargon(value)) return false
        val safePrefixes = listOf(
            "please ",
            "enter ",
            "select ",
            "choose ",
            "add ",
            "create ",
            "sign in ",
            "your session ",
            "password ",
            "passwords ",
            "start date ",
            "end date ",
            "start time ",
            "end time ",
            "selling price ",
            "mrp ",
            "discount ",
            "event ",
            "this photo ",
            "this image ",
            "this item ",
            "this email ",
            "we couldn't ",
            "an account already exists",
            "shop ",
            "offer ",
            "product ",
            "title ",
            "description ",
            "stock ",
            "selected image "
        )
        return safePrefixes.any(value::startsWith)
    }

    private fun hasTechnicalJargon(lowerValue: String): Boolean {
        val technicalTerms = listOf(
            "firestore",
            "firebase",
            "grpc",
            "precondition",
            "deadline_exceeded",
            "invalid_argument",
            "permission_denied",
            "unauthenticated",
            "unavailable",
            "resource_exhausted",
            "exception",
            "nullpointer",
            "classcast",
            "illegalstate",
            "illegalargument",
            "stacktrace",
            "java.",
            "kotlin.",
            "com.google.",
            "com.dealblink.",
            "android.",
            "http ",
            "https://",
            "status{",
            "code=",
            "socket",
            "host",
            "token",
            "uid",
            "query",
            "index",
            "document",
            "collection",
            "batch",
            "cursor",
            "parse",
            "json",
            "null",
            "id cannot be"
        )
        return technicalTerms.any(lowerValue::contains)
    }
}

fun userFacingErrorMessage(
    message: String?,
    fallback: String = UserFacingError.DEFAULT_FALLBACK
): String = UserFacingError.fromMessage(message, fallback)

fun Throwable.userFacingMessage(
    fallback: String = UserFacingError.DEFAULT_FALLBACK
): String = UserFacingError.from(this, fallback)
