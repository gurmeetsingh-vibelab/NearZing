package com.dealblink.customer.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import com.dealblink.shared.ui.theme.AppRole
import com.dealblink.shared.ui.theme.NearZingTheme

@Composable
fun NearZingCustomerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    NearZingTheme(
        appRole = AppRole.CUSTOMER,
        darkTheme = darkTheme,
        content = content
    )
}

@Composable
fun DealBlinkCustomerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    @Suppress("UNUSED_PARAMETER") dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    NearZingCustomerTheme(
        darkTheme = darkTheme,
        content = content
    )
}
