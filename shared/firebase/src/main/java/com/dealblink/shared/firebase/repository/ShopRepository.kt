package com.dealblink.shared.firebase.repository

import com.dealblink.shared.core.data.model.Shop
import com.dealblink.shared.core.data.model.ShopCategory
import kotlinx.coroutines.flow.Flow

interface ShopRepository {
    suspend fun createShop(shop: Shop): Result<Shop>
    suspend fun updateShop(shop: Shop): Result<Shop>
    suspend fun submitVerificationRequest(shopId: String, registrationNumber: String): Result<Unit>
    suspend fun deleteShop(shopId: String): Result<Unit>
    suspend fun getShop(shopId: String): Result<Shop>
    suspend fun getShopsByIds(shopIds: List<String>): Result<List<Shop>>
    suspend fun getShopByOwner(ownerId: String): Result<Shop?>
    suspend fun getShopsByCategory(category: ShopCategory): Result<List<Shop>>
    suspend fun getShopsBySubcategory(categoryId: String, subcategory: String): Result<List<Shop>>
    suspend fun getNearbyShops(latitude: Double, longitude: Double, radiusKm: Double = 10.0): Result<List<Shop>>
    suspend fun searchShops(query: String): Result<List<Shop>>
    suspend fun getAllShops(): Result<List<Shop>>
    fun observeShop(shopId: String): Flow<Shop?>
    fun observeShopByOwner(ownerId: String): Flow<Shop?>
    fun observeShopsByCategory(category: ShopCategory): Flow<List<Shop>>
}
