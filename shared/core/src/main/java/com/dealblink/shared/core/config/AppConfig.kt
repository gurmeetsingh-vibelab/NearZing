package com.dealblink.shared.core.config

/**
 * Centralized NearZing branding, legal URLs, and regional defaults.
 * Updating brand names or policy URLs requires editing only this file.
 */
object AppConfig {
    const val APP_BRAND_NAME: String = "NearZing"
    const val PARTNER_BRAND_NAME: String = "NearZing Partner"

    const val PRIVACY_POLICY_URL: String = "https://nearzing.in/privacy"
    const val TERMS_OF_SERVICE_URL: String = "https://nearzing.in/terms"
    const val ACCOUNT_DELETION_INFO_URL: String = "https://nearzing.in/delete-account"
    const val SUPPORT_EMAIL: String = "support@nearzing.in"

    // Placeholder: replace with the official NearZing partner onboarding WhatsApp number before Play Store launch.
    const val SUPPORT_WHATSAPP_NUMBER: String = "+919999999999"

    const val DEFAULT_CURRENCY_SYMBOL: String = "₹"
    const val DEFAULT_TIMEZONE_ID: String = "Asia/Kolkata"
    const val DEFAULT_SEARCH_RADIUS_KM: Double = 25.0
}
