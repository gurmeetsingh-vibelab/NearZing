package com.dealblink.shared.firebase.repository.impl

import com.dealblink.shared.core.data.model.Offer
import com.dealblink.shared.core.data.model.OfferType
import com.dealblink.shared.core.data.model.isFlashSale
import com.dealblink.shared.core.data.model.isLive
import com.dealblink.shared.core.data.model.withStandardText
import com.dealblink.shared.firebase.repository.OfferRepository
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
class OfferRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : OfferRepository {

    override suspend fun createOffer(offer: Offer): Result<Offer> {
        return try {
            val standardizedOffer = offer.withStandardText()
            val newOffer = standardizedOffer.copy(
                id = firestore.collection("offers").document().id,
                searchKeywords = offerSearchKeywords(standardizedOffer),
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )

            firestore.collection("offers")
                .document(newOffer.id)
                .set(newOffer)
                .await()

            Result.success(newOffer)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateOffer(offer: Offer): Result<Offer> {
        return try {
            require(offer.id.isNotBlank()) { "Please select a promotion before saving changes." }
            val standardizedOffer = offer.withStandardText()
            val updatedOffer = standardizedOffer.copy(
                searchKeywords = offerSearchKeywords(standardizedOffer),
                updatedAt = System.currentTimeMillis()
            )
            firestore.collection("offers")
                .document(offer.id)
                .set(updatedOffer)
                .await()
            Result.success(updatedOffer)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteOffer(offerId: String): Result<Unit> {
        return try {
            firestore.collection("offers")
                .document(offerId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun setOfferActive(offerId: String, active: Boolean): Result<Unit> {
        return try {
            firestore.collection("offers")
                .document(offerId)
                .update(
                    mapOf(
                        "active" to active,
                        "updatedAt" to System.currentTimeMillis()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getOffer(offerId: String): Result<Offer> {
        return try {
            val document = firestore.collection("offers")
                .document(offerId)
                .get()
                .await()

            val offer = toNormalizedOffer(document)
                ?: throw Exception("Offer not found")

            Result.success(offer)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getOffersByIds(offerIds: List<String>): Result<List<Offer>> {
        return try {
            val distinctIds = offerIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
            if (distinctIds.isEmpty()) return Result.success(emptyList())

            // Fetch each document in parallel so we NEVER depend on a (__name__, active)
            // composite index, and gracefully skip deleted or deactivated offers without
            // failing the entire Saved Deals batch.
            val resultsById = LinkedHashMap<String, Offer>()
            coroutineScope {
                distinctIds.chunked(PARALLEL_FETCH_CHUNK_SIZE).forEach { chunk ->
                    val fetched = chunk.map { id ->
                        async {
                            runCatching {
                                val doc = firestore.collection("offers").document(id).get().await()
                                if (doc.exists()) toNormalizedOffer(doc) else null
                            }.getOrNull()
                        }
                    }.awaitAll()

                    fetched.filterNotNull()
                        .filter { it.isActive }
                        .forEach { offer -> resultsById[offer.id] = offer }
                }
            }

            val ordered = distinctIds.mapNotNull { resultsById[it] }
            Result.success(ordered)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getOffersByShop(shopId: String): Result<List<Offer>> {
        val currentTime = System.currentTimeMillis()
        val endDateFloor = currentTime - LEGACY_MIDNIGHT_BUFFER_MS
        return try {
            val querySnapshot = firestore.collection("offers")
                .whereEqualTo("shopId", shopId)
                .whereEqualTo("active", true)
                .whereGreaterThanOrEqualTo("endDate", endDateFloor)
                .limit(200)
                .get()
                .await()

            val offers = querySnapshot.documents
                .mapNotNull(::toNormalizedOffer)
                .filter { offer -> offer.shopId == shopId && offer.isLive(currentTime) }
                .sortedWith(LIVE_OFFER_COMPARATOR)

            Result.success(offers)
        } catch (e: Exception) {
            // Fallback when composite index isn't deployed yet.
            getActiveOffers().fold(
                onSuccess = { offers -> Result.success(offers.filter { it.shopId == shopId }) },
                onFailure = { Result.failure(e) }
            )
        }
    }

    override suspend fun getAllOffersByShop(shopId: String): Result<List<Offer>> {
        return try {
            val querySnapshot = firestore.collection("offers")
                .whereEqualTo("shopId", shopId)
                .get()
                .await()

            val offers = querySnapshot.documents
                .mapNotNull(::toNormalizedOffer)
                .sortedByDescending { it.createdAt }

            Result.success(offers)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getActiveOffers(): Result<List<Offer>> {
        val currentTime = System.currentTimeMillis()
        val endDateFloor = currentTime - LEGACY_MIDNIGHT_BUFFER_MS
        return try {
            val querySnapshot = firestore.collection("offers")
                .whereEqualTo("active", true)
                .whereGreaterThanOrEqualTo("endDate", endDateFloor)
                .limit(500)
                .get()
                .await()

            val offers = querySnapshot.documents
                .mapNotNull(::toNormalizedOffer)
                .filter { offer -> offer.isLive(currentTime) }
                .sortedWith(LIVE_OFFER_COMPARATOR)

            Result.success(offers)
        } catch (_: Exception) {
            // Fallback when (active, endDate) composite index isn't deployed yet
            try {
                val querySnapshot = firestore.collection("offers")
                    .whereEqualTo("active", true)
                    .limit(500)
                    .get()
                    .await()

                val offers = querySnapshot.documents
                    .mapNotNull(::toNormalizedOffer)
                    .filter { offer -> offer.isLive(currentTime) }
                    .sortedWith(LIVE_OFFER_COMPARATOR)

                Result.success(offers)
            } catch (fallbackError: Exception) {
                Result.failure(fallbackError)
            }
        }
    }

    override suspend fun getOffersByType(offerType: OfferType): Result<List<Offer>> {
        val currentTime = System.currentTimeMillis()
        val endDateFloor = currentTime - LEGACY_MIDNIGHT_BUFFER_MS
        return try {
            val querySnapshot = firestore.collection("offers")
                .whereEqualTo("offerType", offerType.name)
                .whereEqualTo("active", true)
                .whereGreaterThanOrEqualTo("endDate", endDateFloor)
                .limit(200)
                .get()
                .await()

            val offers = querySnapshot.documents
                .mapNotNull(::toNormalizedOffer)
                .filter { offer -> offer.offerType == offerType && offer.isLive(currentTime) }
                .sortedWith(LIVE_OFFER_COMPARATOR)

            Result.success(offers)
        } catch (e: Exception) {
            getActiveOffers().fold(
                onSuccess = { offers -> Result.success(offers.filter { it.offerType == offerType }) },
                onFailure = { Result.failure(e) }
            )
        }
    }

    override fun observeOffersByShop(shopId: String): Flow<List<Offer>> = callbackFlow {
        val listener = firestore.collection("offers")
            .whereEqualTo("shopId", shopId)
            .whereEqualTo("active", true)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val now = System.currentTimeMillis()
                val offers = snapshot?.documents
                    ?.mapNotNull(::toNormalizedOffer)
                    ?.filter { offer -> offer.shopId == shopId && offer.isLive(now) }
                    ?.sortedWith(LIVE_OFFER_COMPARATOR)
                    ?: emptyList()

                trySend(offers)
            }

        awaitClose { listener.remove() }
    }

    override fun observeAllOffersByShop(shopId: String): Flow<List<Offer>> = callbackFlow {
        val listener = firestore.collection("offers")
            .whereEqualTo("shopId", shopId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val offers = snapshot?.documents
                    ?.mapNotNull(::toNormalizedOffer)
                    ?.sortedByDescending { it.createdAt }
                    ?: emptyList()

                trySend(offers)
            }

        awaitClose { listener.remove() }
    }

    override fun observeActiveOffers(): Flow<List<Offer>> = callbackFlow {
        // Single-field `active == true` query never requires a composite index on live Firebase,
        // ensuring live Flash Sales, Promos, and Events stream reliably on every device.
        val listener = firestore.collection("offers")
            .whereEqualTo("active", true)
            .limit(500)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val evaluationTime = System.currentTimeMillis()
                val offers = snapshot?.documents
                    ?.mapNotNull(::toNormalizedOffer)
                    ?.filter { offer -> offer.isLive(evaluationTime) }
                    ?.sortedWith(LIVE_OFFER_COMPARATOR)
                    ?: emptyList()

                trySend(offers)
            }

        awaitClose { listener.remove() }
    }

    private fun toNormalizedOffer(document: DocumentSnapshot): Offer? {
        val raw = document.toObject(Offer::class.java) ?: return null
        val withId = if (raw.id.isBlank()) raw.copy(id = document.id) else raw
        return withId.withStandardText()
    }

    private fun offerSearchKeywords(offer: Offer): List<String> = sequenceOf(
        offer.title,
        offer.description,
        offer.offerType.displayName(),
        offer.eventLocation
    ).flatMap { value ->
        value.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).asSequence()
    }.filter { it.length >= 2 }.distinct().take(80).toList()

    private companion object {
        // 24h buffer so legacy date-only midnight endDates still qualify for inclusiveEndDate()
        const val LEGACY_MIDNIGHT_BUFFER_MS = 86_400_000L
        const val PARALLEL_FETCH_CHUNK_SIZE = 10

        val LIVE_OFFER_COMPARATOR: Comparator<Offer> =
            compareByDescending<Offer> { it.isFlashSale() }
                .thenBy { it.endDate }
                .thenByDescending { it.createdAt }
    }
}
