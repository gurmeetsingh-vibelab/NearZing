package com.dealblink.shared.firebase.repository.impl

import com.dealblink.shared.core.data.model.Product
import com.dealblink.shared.core.data.model.Shop
import com.dealblink.shared.core.data.model.ProductRating
import com.dealblink.shared.core.data.model.withStandardText
import com.dealblink.shared.firebase.repository.ProductRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProductRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : ProductRepository {

    override suspend fun createProduct(product: Product): Result<Product> {
        return try {
            val standardizedProduct = product.withStandardText()
            val newProduct = standardizedProduct.copy(
                id = firestore.collection("products").document().id,
                searchKeywords = productSearchKeywords(standardizedProduct),
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            firestore.collection("products")
                .document(newProduct.id)
                .set(newProduct)
                .await()
            Result.success(newProduct)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateProduct(product: Product): Result<Product> {
        return try {
            val standardizedProduct = product.withStandardText()
            val updatedProduct = standardizedProduct.copy(
                searchKeywords = productSearchKeywords(standardizedProduct),
                updatedAt = System.currentTimeMillis()
            )
            firestore.collection("products")
                .document(product.id)
                .set(updatedProduct)
                .await()
            Result.success(updatedProduct)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteProduct(productId: String): Result<Unit> {
        return try {
            firestore.collection("products")
                .document(productId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getProduct(productId: String): Result<Product> {
        return try {
            val document = firestore.collection("products")
                .document(productId)
                .get()
                .await()
            
            val product = document.toObject(Product::class.java)?.withStandardText()
                ?: throw Exception("Product not found")
            
            Result.success(product)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getProductsByShop(shopId: String): Result<List<Product>> {
        return try {
            val querySnapshot = firestore.collection("products")
                .whereEqualTo("shopId", shopId)
                .whereEqualTo("available", true)
                .get()
                .await()
            
            val products = querySnapshot.documents.mapNotNull { document ->
                document.toObject(Product::class.java)?.withStandardText()
            }.filter { it.isAvailable }
            
            Result.success(products)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getAllProductsByShop(shopId: String): Result<List<Product>> {
        return try {
            val querySnapshot = firestore.collection("products")
                .whereEqualTo("shopId", shopId)
                .get()
                .await()
            
            val products = querySnapshot.documents.mapNotNull { document ->
                document.toObject(Product::class.java)?.withStandardText()
            }.sortedByDescending { it.createdAt }
            
            Result.success(products)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun searchProducts(query: String): Result<List<Product>> {
        return try {
            val querySnapshot = firestore.collection("products")
                .whereEqualTo("available", true)
                .limit(200)
                .get()
                .await()
            
            val products = querySnapshot.documents.mapNotNull { document ->
                document.toObject(Product::class.java)?.withStandardText()
            }.filter { product ->
                product.name.contains(query, ignoreCase = true) ||
                product.description.contains(query, ignoreCase = true) ||
                product.category.contains(query, ignoreCase = true)
            }
            
            Result.success(products)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getProductsByCategory(category: String): Result<List<Product>> {
        return try {
            val querySnapshot = firestore.collection("products")
                .whereEqualTo("category", category)
                .whereEqualTo("available", true)
                .get()
                .await()
            
            val products = querySnapshot.documents.mapNotNull { document ->
                document.toObject(Product::class.java)?.withStandardText()
            }
            
            Result.success(products)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun observeProductsByShop(shopId: String): Flow<List<Product>> = callbackFlow {
        val listener = firestore.collection("products")
            .whereEqualTo("shopId", shopId)
            .whereEqualTo("available", true)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                
                val products = snapshot?.documents?.mapNotNull { document ->
                    document.toObject(Product::class.java)?.withStandardText()
                }?.filter { it.isAvailable } ?: emptyList()
                
                trySend(products)
            }
        
        awaitClose { listener.remove() }
    }

    override fun observeAllProductsByShop(shopId: String): Flow<List<Product>> = callbackFlow {
        val listener = firestore.collection("products")
            .whereEqualTo("shopId", shopId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                
                val products = snapshot?.documents?.mapNotNull { document ->
                    document.toObject(Product::class.java)?.withStandardText()
                }?.sortedByDescending { it.createdAt } ?: emptyList()
                
                trySend(products)
            }
        
        awaitClose { listener.remove() }
    }

    override suspend fun rateProduct(productId: String, ratingValue: Int, review: String): Result<Unit> {
        return try {
            val user = FirebaseAuth.getInstance().currentUser ?: throw Exception("Please sign in to continue.")
            val productRef = firestore.collection("products").document(productId)
            val ratingId = "${user.uid}_$productId"
            val ratingRef = firestore.collection("ratings").document(ratingId)
            
            firestore.runTransaction { transaction ->
                val snapshot = transaction.get(productRef)
                val product = snapshot.toObject(Product::class.java) ?: return@runTransaction
                
                val oldProdRating = product.rating
                val oldProdCount = product.reviewCount
                
                val newProdCount = oldProdCount + 1
                val newProdRating = (oldProdRating * oldProdCount + ratingValue) / newProdCount
                
                // Update product aggregate
                transaction.update(productRef, "rating", newProdRating)
                transaction.update(productRef, "reviewCount", newProdCount)
                
                // Update Shop aggregate too
                val shopRef = firestore.collection("shops").document(product.shopId)
                val shopSnapshot = transaction.get(shopRef)
                val shop = shopSnapshot.toObject(Shop::class.java)
                if (shop != null) {
                    val oldShopRating = shop.rating
                    val oldShopCount = shop.reviewCount
                    val newShopCount = oldShopCount + 1
                    val newShopRating = (oldShopRating * oldShopCount + ratingValue) / newShopCount
                    
                    transaction.update(shopRef, "rating", newShopRating)
                    transaction.update(shopRef, "reviewCount", newShopCount)
                }
                
                // Save specific review
                val rating = ProductRating(
                    userId = user.uid,
                    userName = user.displayName ?: "Anonymous",
                    productId = productId,
                    shopId = product.shopId,
                    rating = ratingValue,
                    review = review
                )
                transaction.set(ratingRef, rating)
            }.await()
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun productSearchKeywords(product: Product): List<String> = sequenceOf(
        product.name,
        product.description,
        product.category,
        product.tags.joinToString(" ")
    ).flatMap { value ->
        value.lowercase().split(Regex("[^\\p{L}\\p{N}]+"))
            .asSequence()
    }.filter { it.length >= 2 }.distinct().take(80).toList()
}
