package com.dealblink.shared.firebase.repository

import com.dealblink.shared.core.data.model.Offer
import com.dealblink.shared.core.data.model.OfferType
import kotlinx.coroutines.flow.Flow

interface OfferRepository {
    suspend fun createOffer(offer: Offer): Result<Offer>
    suspend fun updateOffer(offer: Offer): Result<Offer>
    suspend fun deleteOffer(offerId: String): Result<Unit>
    suspend fun setOfferActive(offerId: String, active: Boolean): Result<Unit>
    suspend fun getOffer(offerId: String): Result<Offer>
    suspend fun getOffersByIds(offerIds: List<String>): Result<List<Offer>>
    suspend fun getOffersByShop(shopId: String): Result<List<Offer>> // Customer app - only active live offers
    suspend fun getAllOffersByShop(shopId: String): Result<List<Offer>> // Business app - all offers including inactive/expired
    suspend fun getActiveOffers(): Result<List<Offer>>
    suspend fun getOffersByType(offerType: OfferType): Result<List<Offer>>
    fun observeOffersByShop(shopId: String): Flow<List<Offer>>
    fun observeAllOffersByShop(shopId: String): Flow<List<Offer>>
    fun observeActiveOffers(): Flow<List<Offer>>
}
