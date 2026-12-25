package com.dealblink.shared.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity

/**
 * Compact phones need different composition, not globally smaller text.
 * The threshold also accounts for display scaling because screenWidthDp
 * decreases when the user selects a larger display size.
 */
@Composable
fun isCompactWidth(): Boolean {
    val configuration = LocalConfiguration.current
    val fontScale = LocalDensity.current.fontScale
    return configuration.screenWidthDp <= 360 || fontScale >= 1.1f
}
