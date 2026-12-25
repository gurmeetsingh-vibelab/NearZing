package com.dealblink.shared.firebase.repository.impl

import com.dealblink.shared.core.data.model.Shop
import com.dealblink.shared.core.data.model.ShopCategory
import com.dealblink.shared.core.data.model.VerificationStatus
import com.dealblink.shared.core.data.model.isPubliclyVisible
import com.dealblink.shared.core.data.model.withStandardText
import com.dealblink.shared.core.location.GeoUtils
import com.dealblink.shared.firebase.repository.ShopRepository
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ShopRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : ShopRepository {

    override suspend fun createShop(shop: Shop): Result<Shop> {
        return try {
            val standardizedShop = shop.withStandardText()
            val shopData = standardizedShop.copy(
                verificationStatus = VerificationStatus.PENDING,
                verificationNote = "",
                rating = 0.0,
                reviewCount = 0,
                searchKeywords = shopSearchKeywords(standardizedShop),
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            val documentRef = firestore.collection("shops").document()
            val shopWithId = shopData.copy(id = documentRef.id)

            documentRef.set(shopWithId).await()
            Result.success(shopWithId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateShop(shop: Shop): Result<Shop> {
        return try {
            require(shop.id.isNotBlank()) { "Please select your shop before saving changes." }
            val standardizedShop = shop.withStandardText()
            val updatedShop = standardizedShop.copy(
                searchKeywords = shopSearchKeywords(standardizedShop),
                updatedAt = System.currentTimeMillis()
            )
            firestore.collection("shops").document(shop.id).set(updatedShop).await()
            Result.success(updatedShop)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun submitVerificationRequest(
        shopId: String,
        registrationNumber: String
    ): Result<Unit> {
        return try {
            require(shopId.isNotBlank()) { "Please save your shop profile first." }
            val cleanReg = registrationNumber.trim().take(40)
            val now = System.currentTimeMillis()
            // Updates ONLY merchant-owned verification metadata; `verificationStatus` remains strictly admin-controlled.
            firestore.collection("shops")
                .document(shopId)
                .update(
                    mapOf(
                        "businessRegistrationNumber" to cleanReg,
                        "verificationSubmittedAt" to now,
                        "updatedAt" to now
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteShop(shopId: String): Result<Unit> {
        return try {
            firestore.collection("shops").document(shopId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getShop(shopId: String): Result<Shop> {
        return try {
            val document = firestore.collection("shops").document(shopId).get().await()
            if (document.exists()) {
                val shop = document.toObject(Shop::class.java)?.withStandardText()
                if (shop != null) {
                    Result.success(shop)
                } else {
                    Result.failure(Exception("We couldn't load this shop right now. Please try again."))
                }
            } else {
                Result.failure(Exception("Shop not found"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getShopsByIds(shopIds: List<String>): Result<List<Shop>> {
        return try {
            val distinctIds = shopIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
            if (distinctIds.isEmpty()) return Result.success(emptyList())

            // Fetch each document in parallel so we NEVER require a (__name__, active,
            // verificationStatus) composite index, and gracefully skip deleted or unverified
            // shops without failing the entire Saved Shops batch.
            val resultsById = LinkedHashMap<String, Shop>()
            coroutineScope {
                distinctIds.chunked(FIRESTORE_WHERE_IN_LIMIT).forEach { chunk ->
                    val fetched = chunk.map { id ->
                        async {
                            runCatching {
                                val doc = firestore.collection("shops").document(id).get().await()
                                if (doc.exists()) toNormalizedShop(doc) else null
                            }.getOrNull()
                        }
                    }.awaitAll()

                    fetched.filterNotNull()
                        .filter { it.isPubliclyVisible() }
                        .forEach { shop -> resultsById[shop.id] = shop }
                }
            }

            // Preserve caller's bookmark order
            val ordered = distinctIds.mapNotNull { resultsById[it] }
            Result.success(ordered)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getShopByOwner(ownerId: String): Result<Shop?> {
        return try {
            val querySnapshot = firestore.collection("shops")
                .whereEqualTo("ownerId", ownerId)
                .limit(1)
                .get()
                .await()

            if (querySnapshot.isEmpty) {
                Result.success(null)
            } else {
                val shop = querySnapshot.documents.first().toObject(Shop::class.java)?.withStandardText()
                Result.success(shop)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getAllShops(): Result<List<Shop>> {
        return try {
            val querySnapshot = firestore.collection("shops")
                .whereEqualTo("active", true)
                .whereEqualTo("verificationStatus", VerificationStatus.VERIFIED.name)
                .limit(200)
                .get()
                .await()

            val shops = querySnapshot.documents.mapNotNull { document ->
                document.toObject(Shop::class.java)?.withStandardText()
            }
            Result.success(shops)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getShopsByCategory(category: ShopCategory): Result<List<Shop>> {
        return try {
            val querySnapshot = firestore.collection("shops")
                .whereEqualTo("category.id", category.id)
                .whereEqualTo("active", true)
                .whereEqualTo("verificationStatus", VerificationStatus.VERIFIED.name)
                .get()
                .await()

            val shops = querySnapshot.documents.mapNotNull { document ->
                document.toObject(Shop::class.java)?.withStandardText()
            }
            Result.success(shops)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getShopsBySubcategory(categoryId: String, subcategory: String): Result<List<Shop>> {
        return try {
            val querySnapshot = firestore.collection("shops")
                .whereEqualTo("category.id", categoryId)
                .whereEqualTo("subcategory", subcategory)
                .whereEqualTo("active", true)
                .whereEqualTo("verificationStatus", VerificationStatus.VERIFIED.name)
                .get()
                .await()

            val shops = querySnapshot.documents.mapNotNull { document ->
                document.toObject(Shop::class.java)?.withStandardText()
            }

            Result.success(shops)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getNearbyShops(latitude: Double, longitude: Double, radiusKm: Double): Result<List<Shop>> {
        return try {
            require(latitude in -90.0..90.0 && longitude in -180.0..180.0) {
                "Please choose a valid location on the map."
            }
            val safeRadius = radiusKm.coerceIn(1.0, 100.0)
            val snapshot = firestore.collection("shops")
                .whereEqualTo("active", true)
                .whereEqualTo("verificationStatus", VerificationStatus.VERIFIED.name)
                .limit(250)
                .get()
                .await()

            val nearbyShops = snapshot.documents
                .mapNotNull { it.toObject(Shop::class.java)?.withStandardText() }
                .map { shop ->
                    shop to GeoUtils.distanceKm(
                        latitude,
                        longitude,
                        shop.address.latitude,
                        shop.address.longitude
                    )
                }
                .filter { (_, distance) -> distance <= safeRadius }
                .sortedBy { (_, distance) -> distance }
                .map { (shop, _) -> shop }

            Result.success(nearbyShops)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun searchShops(query: String): Result<List<Shop>> {
        return try {
            val querySnapshot = firestore.collection("shops")
                .whereEqualTo("active", true)
                .whereEqualTo("verificationStatus", VerificationStatus.VERIFIED.name)
                .limit(200)
                .get()
                .await()

            val allShops = querySnapshot.documents.mapNotNull { document ->
                document.toObject(Shop::class.java)?.withStandardText()
            }

            val trimmed = query.trim()
            if (trimmed.isEmpty()) return Result.success(allShops)

            val filteredShops = allShops.filter { shop ->
                shop.name.contains(trimmed, ignoreCase = true) ||
                    shop.description.contains(trimmed, ignoreCase = true) ||
                    shop.category.name.contains(trimmed, ignoreCase = true) ||
                    shop.subcategory.contains(trimmed, ignoreCase = true) ||
                    shop.mallName.contains(trimmed, ignoreCase = true) ||
                    shop.address.city.contains(trimmed, ignoreCase = true)
            }

            Result.success(filteredShops)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun observeShop(shopId: String): Flow<Shop?> = callbackFlow {
        val listener = firestore.collection("shops").document(shopId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val shop = snapshot?.toObject(Shop::class.java)?.withStandardText()
                trySend(shop)
            }

        awaitClose { listener.remove() }
    }

    override fun observeShopByOwner(ownerId: String): Flow<Shop?> = callbackFlow {
        val listener = firestore.collection("shops")
            .whereEqualTo("ownerId", ownerId)
            .limit(1)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val shop = snapshot?.documents?.firstOrNull()
                    ?.toObject(Shop::class.java)
                    ?.withStandardText()
                trySend(shop)
            }

        awaitClose { listener.remove() }
    }

    override fun observeShopsByCategory(category: ShopCategory): Flow<List<Shop>> = callbackFlow {
        val listener = firestore.collection("shops")
            .whereEqualTo("category.id", category.id)
            .whereEqualTo("active", true)
            .whereEqualTo("verificationStatus", VerificationStatus.VERIFIED.name)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val shops = snapshot?.documents?.mapNotNull { document ->
                    document.toObject(Shop::class.java)?.withStandardText()
                } ?: emptyList()

                trySend(shops)
            }

        awaitClose { listener.remove() }
    }

    private fun toNormalizedShop(document: DocumentSnapshot): Shop? {
        val raw = document.toObject(Shop::class.java) ?: return null
        val withId = if (raw.id.isBlank()) raw.copy(id = document.id) else raw
        return withId.withStandardText()
    }

    private fun shopSearchKeywords(shop: Shop): List<String> = sequenceOf(
        shop.name,
        shop.description,
        shop.category.name,
        shop.subcategory,
        shop.mallName,
        shop.address.city,
        shop.address.formattedAddress
    ).flatMap { value ->
        value.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).asSequence()
    }.filter { it.length >= 2 }.distinct().take(80).toList()

    private companion object {
        const val FIRESTORE_WHERE_IN_LIMIT = 10
    }
}
