package com.dealblink.shared.firebase.repository

import com.dealblink.shared.core.data.model.Product
import kotlinx.coroutines.flow.Flow

interface ProductRepository {
    suspend fun createProduct(product: Product): Result<Product>
    suspend fun updateProduct(product: Product): Result<Product>
    suspend fun deleteProduct(productId: String): Result<Unit>
    suspend fun getProduct(productId: String): Result<Product>
    suspend fun getProductsByShop(shopId: String): Result<List<Product>>
    suspend fun getAllProductsByShop(shopId: String): Result<List<Product>> // For shop owners
    suspend fun searchProducts(query: String): Result<List<Product>>
    suspend fun getProductsByCategory(category: String): Result<List<Product>>
    fun observeProductsByShop(shopId: String): Flow<List<Product>>
    fun observeAllProductsByShop(shopId: String): Flow<List<Product>>
    
    // Rating feature
    suspend fun rateProduct(productId: String, ratingValue: Int, review: String): Result<Unit>
}
