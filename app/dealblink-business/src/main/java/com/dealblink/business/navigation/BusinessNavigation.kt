package com.dealblink.business.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.dealblink.business.ui.screens.auth.LoginScreen
import com.dealblink.business.ui.screens.auth.RegisterScreen
import com.dealblink.business.ui.screens.dashboard.DashboardScreen
import com.dealblink.business.ui.screens.offers.AddEditOfferScreen
import com.dealblink.business.ui.screens.offers.OffersScreen
import com.dealblink.business.ui.screens.products.AddEditProductScreen
import com.dealblink.business.ui.screens.products.ProductsScreen
import com.dealblink.business.ui.screens.profile.ProfileScreen
import com.dealblink.business.ui.screens.shop.AddEditShopScreen
import com.dealblink.business.ui.screens.shop.MapSelectionScreen
import com.dealblink.business.ui.screens.shop.ShopProfileScreen
import com.dealblink.business.ui.theme.ThemeMode
import com.dealblink.shared.core.data.model.OfferType
import com.google.firebase.auth.FirebaseAuth

private data class BusinessTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val TopLevelTabs = listOf(
    BusinessTab("dashboard", "Home", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    BusinessTab("offers", "Promotions", Icons.Filled.LocalOffer, Icons.Outlined.LocalOffer),
    BusinessTab("products", "Products", Icons.Filled.Inventory2, Icons.Outlined.Inventory2),
    BusinessTab("shop_profile", "Shop", Icons.Filled.Storefront, Icons.Outlined.Storefront)
)

private val TopLevelRoutes = TopLevelTabs.map { it.route }.toSet()

object MapSelectionResultKeys {
    const val FORMATTED_ADDRESS = "selected_address"
    const val STREET = "selected_street"
    const val CITY = "selected_city"
    const val STATE = "selected_state"
    const val ZIP_CODE = "selected_zip"
    const val COUNTRY = "selected_country"
    const val LAT = "selected_lat"
    const val LNG = "selected_lng"
}

@Composable
fun BusinessNavigation(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeModeChanged: (ThemeMode) -> Unit = {}
) {
    val startDestination = remember {
        if (FirebaseAuth.getInstance().currentUser != null) "dashboard" else "login"
    }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in TopLevelRoutes

    fun navigateToTab(route: String) {
        if (currentRoute == route) return
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateToAddOffer(offerType: OfferType? = null, productId: String? = null) {
        val params = buildList {
            if (offerType != null) add("offerType=${offerType.name}")
            if (!productId.isNullOrBlank()) add("productId=$productId")
        }
        val query = if (params.isEmpty()) "" else "?${params.joinToString("&")}"
        navController.navigate("add_offer$query")
    }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                Column {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        tonalElevation = 0.dp
                    ) {
                        TopLevelTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                        modifier = Modifier.size(21.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding()),
            enterTransition = { fadeIn(animationSpec = tween(220)) },
            exitTransition = { fadeOut(animationSpec = tween(180)) },
            popEnterTransition = { fadeIn(animationSpec = tween(200)) },
            popExitTransition = {
                slideOutOfContainer(
                    towards = AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = tween(220)
                ) + fadeOut(animationSpec = tween(180))
            }
        ) {
            composable("login") {
                LoginScreen(
                    onNavigateToRegister = { navController.navigate("register") },
                    onLoginSuccess = {
                        navController.navigate("dashboard") {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable("register") {
                RegisterScreen(
                    onNavigateToLogin = { navController.popBackStack() },
                    onRegisterSuccess = {
                        navController.navigate("dashboard") {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable("dashboard") {
                DashboardScreen(
                    onNavigateToProfile = { navController.navigate("profile") },
                    onNavigateToShopProfile = { navigateToTab("shop_profile") },
                    onNavigateToCreateShop = { navController.navigate("add_edit_shop") },
                    onNavigateToProducts = { navigateToTab("products") },
                    onNavigateToAddProduct = { navController.navigate("add_product") },
                    onNavigateToOffers = { navigateToTab("offers") },
                    onNavigateToAddOffer = { offerType -> navigateToAddOffer(offerType = offerType) }
                )
            }

            composable("profile") {
                ProfileScreen(
                    onNavigateBack = { navController.popBackStack() },
                    themeMode = themeMode,
                    onThemeModeChanged = onThemeModeChanged,
                    onSignOut = {
                        navController.navigate("login") {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable("shop_profile") {
                ShopProfileScreen(
                    navController = navController,
                    onNavigateToAddEditShop = { shop ->
                        if (shop != null) {
                            navController.navigate("add_edit_shop/${shop.id}")
                        } else {
                            navController.navigate("add_edit_shop")
                        }
                    },
                    onNavigateToProducts = { navigateToTab("products") },
                    onNavigateToOffers = { navigateToTab("offers") }
                )
            }

            composable("add_edit_shop") {
                AddEditShopScreen(
                    shopId = null,
                    navController = navController,
                    onNavigateBack = { navController.popBackStack() },
                    onShopSaved = { navController.popBackStack() }
                )
            }

            composable(
                route = "add_edit_shop/{shopId}",
                arguments = listOf(navArgument("shopId") { type = NavType.StringType })
            ) { entry ->
                val shopId = entry.arguments?.getString("shopId")
                AddEditShopScreen(
                    shopId = shopId,
                    navController = navController,
                    onNavigateBack = { navController.popBackStack() },
                    onShopSaved = { navController.popBackStack() }
                )
            }

            composable(
                route = "map_selection?lat={lat}&lng={lng}",
                arguments = listOf(
                    navArgument("lat") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument("lng") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { entry ->
                val initialLat = entry.arguments?.getString("lat")?.toDoubleOrNull()
                val initialLng = entry.arguments?.getString("lng")?.toDoubleOrNull()
                MapSelectionScreen(
                    initialLat = initialLat,
                    initialLng = initialLng,
                    onNavigateBack = { navController.popBackStack() },
                    onLocationSelected = { selection ->
                        navController.previousBackStackEntry?.savedStateHandle?.apply {
                            set(MapSelectionResultKeys.FORMATTED_ADDRESS, selection.formattedAddress)
                            set(MapSelectionResultKeys.STREET, selection.street)
                            set(MapSelectionResultKeys.CITY, selection.city)
                            set(MapSelectionResultKeys.STATE, selection.state)
                            set(MapSelectionResultKeys.ZIP_CODE, selection.zipCode)
                            set(MapSelectionResultKeys.COUNTRY, selection.country)
                            set(MapSelectionResultKeys.LAT, selection.latitude)
                            set(MapSelectionResultKeys.LNG, selection.longitude)
                        }
                        navController.popBackStack()
                    }
                )
            }

            composable("products") {
                ProductsScreen(
                    onNavigateToCreateShop = { navController.navigate("add_edit_shop") },
                    onNavigateToAddProduct = { navController.navigate("add_product") },
                    onNavigateToEditProduct = { productId ->
                        navController.navigate("edit_product/$productId")
                    },
                    onNavigateToAddOfferForProduct = { productId ->
                        navigateToAddOffer(offerType = OfferType.PRODUCT_DEAL, productId = productId)
                    }
                )
            }

            composable("add_product") {
                AddEditProductScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onProductSaved = { navController.popBackStack() }
                )
            }

            composable(
                route = "edit_product/{productId}",
                arguments = listOf(navArgument("productId") { type = NavType.StringType })
            ) { entry ->
                val productId = entry.arguments?.getString("productId").orEmpty()
                AddEditProductScreen(
                    productId = productId,
                    onNavigateBack = { navController.popBackStack() },
                    onProductSaved = { navController.popBackStack() }
                )
            }

            composable("offers") {
                OffersScreen(
                    onNavigateToCreateShop = { navController.navigate("add_edit_shop") },
                    onNavigateToAddOffer = { offerType -> navigateToAddOffer(offerType = offerType) },
                    onNavigateToEditOffer = { offerId ->
                        navController.navigate("edit_offer/$offerId")
                    }
                )
            }

            composable(
                route = "add_offer?offerType={offerType}&productId={productId}",
                arguments = listOf(
                    navArgument("offerType") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                    navArgument("productId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { entry ->
                val offerTypeArg = entry.arguments?.getString("offerType")
                val initialOfferType = offerTypeArg?.let { runCatching { OfferType.valueOf(it) }.getOrNull() }
                val productId = entry.arguments?.getString("productId")
                AddEditOfferScreen(
                    preselectedProductId = productId,
                    initialOfferType = initialOfferType,
                    onNavigateBack = { navController.popBackStack() },
                    onOfferSaved = { navController.popBackStack() }
                )
            }

            composable(
                route = "edit_offer/{offerId}",
                arguments = listOf(navArgument("offerId") { type = NavType.StringType })
            ) { entry ->
                val offerId = entry.arguments?.getString("offerId").orEmpty()
                AddEditOfferScreen(
                    offerId = offerId,
                    onNavigateBack = { navController.popBackStack() },
                    onOfferSaved = { navController.popBackStack() }
                )
            }
        }
    }
}
