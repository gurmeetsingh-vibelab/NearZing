package com.dealblink.customer.navigation

import android.net.Uri
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.dealblink.customer.ui.components.CustomerBottomBar
import com.dealblink.customer.ui.components.CustomerTab
import com.dealblink.customer.ui.screens.auth.LoginScreen
import com.dealblink.customer.ui.screens.auth.RegisterScreen
import com.dealblink.customer.ui.screens.bookmarks.BookmarksScreen
import com.dealblink.customer.ui.screens.home.HomeScreen
import com.dealblink.customer.ui.screens.location.AddressDetailsScreen
import com.dealblink.customer.ui.screens.location.LocationSelectionScreen
import com.dealblink.customer.ui.screens.location.MapConfirmationScreen
import com.dealblink.customer.ui.screens.location.MapSelectionScreen
import com.dealblink.customer.ui.screens.map.MapViewScreen
import com.dealblink.customer.ui.screens.offers.OffersListScreen
import com.dealblink.customer.ui.screens.profile.ProfileScreen
import com.dealblink.customer.ui.screens.search.SearchScreen
import com.dealblink.customer.ui.screens.shop.ShopDetailScreen
import com.dealblink.customer.ui.theme.ThemeMode

object CustomerRoutes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val HOME = "home"
    const val OFFERS_LIST = "offers_list"
    const val BOOKMARKS = "bookmarks"
    const val PROFILE = "profile"
    const val SEARCH = "search"
    const val MAP = "map"
    const val LOCATION_SELECTION = "location_selection"
    const val MAP_CONFIRMATION = "map_confirmation"
    const val MAP_SELECTION = "map_selection_customer"
    const val ADDRESS_DETAILS = "address_details"

    const val SHOP_DETAIL_PATTERN =
        "shop_detail/{shopId}?tab={tab}&offerId={offerId}&productId={productId}&eventId={eventId}"

    fun shopDetail(
        shopId: String,
        tab: Int = 0,
        offerId: String? = null,
        productId: String? = null,
        eventId: String? = null
    ): String {
        val params = buildList {
            add("tab=$tab")
            if (!offerId.isNullOrBlank()) add("offerId=${Uri.encode(offerId)}")
            if (!productId.isNullOrBlank()) add("productId=${Uri.encode(productId)}")
            if (!eventId.isNullOrBlank()) add("eventId=${Uri.encode(eventId)}")
        }.joinToString("&")
        return "shop_detail/${Uri.encode(shopId)}?$params"
    }
}

@Composable
fun CustomerNavigation(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    darkTheme: Boolean = false,
    onThemeModeChanged: (ThemeMode) -> Unit = {}
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute in CustomerTab.routes

    fun navigateToTab(tab: CustomerTab) {
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateHomeResetStack() {
        navController.navigate(CustomerRoutes.HOME) {
            popUpTo(0) { inclusive = true }
            launchSingleTop = true
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                CustomerBottomBar(
                    currentRoute = currentRoute,
                    onSelectTab = ::navigateToTab
                )
            }
        }
    ) { shellPadding ->
        NavHost(
            navController = navController,
            startDestination = CustomerRoutes.HOME,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = shellPadding.calculateBottomPadding()),
            enterTransition = { fadeIn(animationSpec = tween(180)) },
            exitTransition = { fadeOut(animationSpec = tween(140)) },
            popEnterTransition = { fadeIn(animationSpec = tween(180)) },
            popExitTransition = { fadeOut(animationSpec = tween(140)) }
        ) {
            composable(CustomerRoutes.LOGIN) {
                LoginScreen(
                    onNavigateToRegister = { navController.navigate(CustomerRoutes.REGISTER) },
                    onLoginSuccess = ::navigateHomeResetStack,
                    onContinueAsGuest = ::navigateHomeResetStack
                )
            }

            composable(CustomerRoutes.REGISTER) {
                RegisterScreen(
                    onNavigateToLogin = { navController.popBackStack() },
                    onRegisterSuccess = ::navigateHomeResetStack
                )
            }

            composable(CustomerRoutes.HOME) {
                HomeScreen(
                    navController = navController,
                    onNavigateToProfile = { navigateToTab(CustomerTab.PROFILE) },
                    onNavigateToSearch = { navController.navigate(CustomerRoutes.SEARCH) },
                    onNavigateToSignIn = { navController.navigate(CustomerRoutes.LOGIN) },
                    onNavigateToShopDetail = { shopId, tab, offerId, eventId ->
                        navController.navigate(
                            CustomerRoutes.shopDetail(
                                shopId = shopId,
                                tab = tab,
                                offerId = offerId,
                                eventId = eventId
                            )
                        )
                    },
                    onNavigateToMap = { navController.navigate(CustomerRoutes.MAP) },
                    onNavigateToLocationSelection = { navController.navigate(CustomerRoutes.LOCATION_SELECTION) },
                    onNavigateToOffersList = { navigateToTab(CustomerTab.EXPLORE) }
                )
            }

            composable(CustomerRoutes.OFFERS_LIST) {
                OffersListScreen(
                    onNavigateToSearch = { navController.navigate(CustomerRoutes.SEARCH) },
                    onNavigateToMap = { navController.navigate(CustomerRoutes.MAP) },
                    onNavigateToSignIn = { navController.navigate(CustomerRoutes.LOGIN) },
                    onNavigateToShopDetail = { shopId, offerId, eventId ->
                        navController.navigate(
                            CustomerRoutes.shopDetail(
                                shopId = shopId,
                                tab = 0,
                                offerId = offerId,
                                eventId = eventId
                            )
                        )
                    }
                )
            }

            composable(CustomerRoutes.PROFILE) {
                ProfileScreen(
                    themeMode = themeMode,
                    onThemeModeChanged = onThemeModeChanged,
                    onNavigateToLocationSelection = { navController.navigate(CustomerRoutes.LOCATION_SELECTION) },
                    onSignIn = { navController.navigate(CustomerRoutes.LOGIN) },
                    onSignOut = ::navigateHomeResetStack
                )
            }

            composable(CustomerRoutes.SEARCH) {
                SearchScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToLocationSelection = { navController.navigate(CustomerRoutes.LOCATION_SELECTION) },
                    onNavigateToShopDetail = { shopId, tab, offerId, productId, eventId ->
                        navController.navigate(
                            CustomerRoutes.shopDetail(
                                shopId = shopId,
                                tab = tab,
                                offerId = offerId,
                                productId = productId,
                                eventId = eventId
                            )
                        )
                    }
                )
            }

            composable(CustomerRoutes.BOOKMARKS) {
                BookmarksScreen(
                    onSignIn = { navController.navigate(CustomerRoutes.LOGIN) },
                    onExploreDeals = { navigateToTab(CustomerTab.EXPLORE) },
                    onNavigateToShopDetail = { shopId, offerId ->
                        navController.navigate(
                            CustomerRoutes.shopDetail(
                                shopId = shopId,
                                tab = 0,
                                offerId = offerId
                            )
                        )
                    }
                )
            }

            composable(CustomerRoutes.MAP) {
                MapViewScreen(
                    darkTheme = darkTheme,
                    onNavigateBack = { navController.popBackStack() },
                    onShopClick = { shopId ->
                        navController.navigate(CustomerRoutes.shopDetail(shopId = shopId))
                    }
                )
            }

            composable(
                route = CustomerRoutes.SHOP_DETAIL_PATTERN,
                arguments = listOf(
                    navArgument("shopId") { type = NavType.StringType },
                    navArgument("tab") { type = NavType.IntType; defaultValue = 0 },
                    navArgument("offerId") { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument("productId") { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument("eventId") { type = NavType.StringType; nullable = true; defaultValue = null }
                )
            ) { backStackEntry ->
                val shopId = backStackEntry.arguments?.getString("shopId").orEmpty()
                val initialTab = backStackEntry.arguments?.getInt("tab") ?: 0
                val highlightOfferId = backStackEntry.arguments?.getString("offerId")
                val highlightProductId = backStackEntry.arguments?.getString("productId")
                val highlightEventId = backStackEntry.arguments?.getString("eventId")
                ShopDetailScreen(
                    shopId = shopId,
                    initialTab = initialTab,
                    highlightOfferId = highlightOfferId,
                    highlightProductId = highlightProductId,
                    highlightEventId = highlightEventId,
                    onNavigateBack = { navController.popBackStack() },
                    onSignIn = { navController.navigate(CustomerRoutes.LOGIN) }
                )
            }

            // Location Management Flow (works for both guests and signed-in users)
            composable(CustomerRoutes.LOCATION_SELECTION) {
                LocationSelectionScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToCurrentLocation = { navController.navigate(CustomerRoutes.MAP_CONFIRMATION) },
                    onNavigateToMapSelection = { navController.navigate(CustomerRoutes.MAP_SELECTION) },
                    onNavigateToAddAddress = {
                        navController.currentBackStackEntry?.savedStateHandle?.apply {
                            set("address", "")
                            set("lat", 0.0)
                            set("lng", 0.0)
                        }
                        navController.navigate(CustomerRoutes.ADDRESS_DETAILS)
                    },
                    onAddressSelected = {
                        navController.previousBackStackEntry?.savedStateHandle?.set("should_refresh_location", true)
                        navController.popBackStack()
                    }
                )
            }

            composable(CustomerRoutes.MAP_CONFIRMATION) {
                MapConfirmationScreen(
                    darkTheme = darkTheme,
                    onNavigateBack = { navController.popBackStack() },
                    onUseAreaNow = ::navigateHomeResetStack,
                    onSaveWithLabel = { address, lat, lng ->
                        navController.currentBackStackEntry?.savedStateHandle?.apply {
                            set("address", address)
                            set("lat", lat)
                            set("lng", lng)
                        }
                        navController.navigate(CustomerRoutes.ADDRESS_DETAILS)
                    }
                )
            }

            composable(CustomerRoutes.MAP_SELECTION) {
                MapSelectionScreen(
                    darkTheme = darkTheme,
                    onNavigateBack = { navController.popBackStack() },
                    onUseAreaNow = ::navigateHomeResetStack,
                    onSaveWithLabel = { address, lat, lng ->
                        navController.currentBackStackEntry?.savedStateHandle?.apply {
                            set("address", address)
                            set("lat", lat)
                            set("lng", lng)
                        }
                        navController.navigate(CustomerRoutes.ADDRESS_DETAILS)
                    }
                )
            }

            composable(CustomerRoutes.ADDRESS_DETAILS) {
                val savedStateHandle = navController.previousBackStackEntry?.savedStateHandle
                val address = savedStateHandle?.get<String>("address").orEmpty()
                val lat = savedStateHandle?.get<Double>("lat") ?: 0.0
                val lng = savedStateHandle?.get<Double>("lng") ?: 0.0

                AddressDetailsScreen(
                    formattedAddress = address,
                    latitude = lat,
                    longitude = lng,
                    onNavigateBack = { navController.popBackStack() },
                    onAddressSaved = ::navigateHomeResetStack
                )
            }
        }
    }
}
