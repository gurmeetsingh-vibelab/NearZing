package com.dealblink.shared.core.config

/**
 * FeatureConfig allows enabling or disabling specific application features
 * independently of the main code flow.
 */
object FeatureConfig {

    /**
     * Toggles the product rating and review system.
     * Disabled at launch to match Firestore security rules (unmoderated client
     * writes to `ratings` are disallowed until a moderated review flow ships).
     */
    var IS_PRODUCT_RATING_ENABLED: Boolean = false

    /**
     * Toggles the multiple image upload/display feature for promotions and events.
     */
    var IS_MULTI_IMAGE_SUPPORT_ENABLED: Boolean = true
}
