package com.dealblink.shared.firebase.repository

import android.net.Uri

interface ImageRepository {
    suspend fun uploadShopBanner(shopId: String, imageUri: Uri): Result<String>
    suspend fun uploadOfferImage(offerId: String, imageUri: Uri): Result<String>
    suspend fun uploadProductImage(productId: String, imageUri: Uri): Result<String>
    suspend fun uploadShopLogo(shopId: String, imageUri: Uri): Result<String>
    suspend fun uploadEventImage(eventId: String, imageUri: Uri): Result<String>

    suspend fun uploadShopBanner(
        shopId: String,
        imageUri: Uri,
        onProgress: (Float) -> Unit
    ): Result<String> = uploadShopBanner(shopId, imageUri)

    suspend fun uploadOfferImage(
        offerId: String,
        imageUri: Uri,
        onProgress: (Float) -> Unit
    ): Result<String> = uploadOfferImage(offerId, imageUri)

    suspend fun uploadProductImage(
        productId: String,
        imageUri: Uri,
        onProgress: (Float) -> Unit
    ): Result<String> = uploadProductImage(productId, imageUri)

    suspend fun uploadShopLogo(
        shopId: String,
        imageUri: Uri,
        onProgress: (Float) -> Unit
    ): Result<String> = uploadShopLogo(shopId, imageUri)

    suspend fun deleteImage(imageUrl: String): Result<Unit>
}
