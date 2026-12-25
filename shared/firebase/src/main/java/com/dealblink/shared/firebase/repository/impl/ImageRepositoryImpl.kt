package com.dealblink.shared.firebase.repository.impl

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import androidx.exifinterface.media.ExifInterface
import com.dealblink.shared.core.media.ImageUploadPolicy
import com.dealblink.shared.firebase.repository.ImageRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

class ImageRepositoryImpl(
    private val storage: FirebaseStorage,
    private val auth: FirebaseAuth,
    private val context: Context
) : ImageRepository {

    override suspend fun uploadShopBanner(shopId: String, imageUri: Uri): Result<String> =
        uploadOptimizedImage("shop_images", "shop_banner", imageUri, promotionProfile, null)

    override suspend fun uploadShopBanner(
        shopId: String,
        imageUri: Uri,
        onProgress: (Float) -> Unit
    ): Result<String> =
        uploadOptimizedImage("shop_images", "shop_banner", imageUri, promotionProfile, onProgress)

    override suspend fun uploadOfferImage(offerId: String, imageUri: Uri): Result<String> =
        uploadOptimizedImage("offer_images", "offer", imageUri, promotionProfile, null)

    override suspend fun uploadOfferImage(
        offerId: String,
        imageUri: Uri,
        onProgress: (Float) -> Unit
    ): Result<String> =
        uploadOptimizedImage("offer_images", "offer", imageUri, promotionProfile, onProgress)

    override suspend fun uploadProductImage(productId: String, imageUri: Uri): Result<String> =
        uploadOptimizedImage("product_images", "product", imageUri, productProfile, null)

    override suspend fun uploadProductImage(
        productId: String,
        imageUri: Uri,
        onProgress: (Float) -> Unit
    ): Result<String> =
        uploadOptimizedImage("product_images", "product", imageUri, productProfile, onProgress)

    override suspend fun uploadShopLogo(shopId: String, imageUri: Uri): Result<String> =
        uploadOptimizedImage("shop_images", "shop_logo", imageUri, logoProfile, null)

    override suspend fun uploadShopLogo(
        shopId: String,
        imageUri: Uri,
        onProgress: (Float) -> Unit
    ): Result<String> =
        uploadOptimizedImage("shop_images", "shop_logo", imageUri, logoProfile, onProgress)

    override suspend fun uploadEventImage(eventId: String, imageUri: Uri): Result<String> =
        uploadOptimizedImage("event_images", "event", imageUri, promotionProfile, null)

    override suspend fun deleteImage(imageUrl: String): Result<Unit> {
        return try {
            val trimmed = imageUrl.trim()
            if (trimmed.isBlank()) return Result.success(Unit)
            val isFirebaseStorageUrl =
                trimmed.startsWith("https://firebasestorage.googleapis.com/") ||
                    trimmed.startsWith("gs://")
            if (!isFirebaseStorageUrl) return Result.success(Unit)
            storage.getReferenceFromUrl(trimmed).delete().await()
            Result.success(Unit)
        } catch (exception: Exception) {
            Result.failure(exception)
        }
    }

    private suspend fun uploadOptimizedImage(
        folder: String,
        filePrefix: String,
        imageUri: Uri,
        profile: ImageProfile,
        onProgress: ((Float) -> Unit)?
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            onProgress?.invoke(0.05f)
            validateSelectedImage(imageUri, profile)

            val decodedBitmap = decodeSampledBitmap(imageUri, profile)
            val orientedBitmap = applyExifOrientation(imageUri, decodedBitmap)
            val optimizedBitmap = centerCropAndScale(
                source = orientedBitmap,
                targetWidth = profile.widthPx,
                targetHeight = profile.heightPx,
                preserveTransparency = profile.preserveTransparency
            )
            onProgress?.invoke(0.25f)
            val encodedImage = try {
                compressWebpToLimit(optimizedBitmap, profile.maxOutputBytes)
            } finally {
                optimizedBitmap.recycle()
                if (orientedBitmap !== decodedBitmap) orientedBitmap.recycle()
                decodedBitmap.recycle()
            }

            val user = auth.currentUser
                ?: throw IllegalStateException("Please sign in before uploading an image.")
            val fileName = "${filePrefix}_${System.currentTimeMillis()}.webp"
            val storageRef = storage.reference.child("users/${user.uid}/$folder/$fileName")
            val metadata = StorageMetadata.Builder()
                .setContentType("image/webp")
                .setCacheControl("public,max-age=31536000,immutable")
                .setCustomMetadata("optimized", "true")
                .setCustomMetadata("width", profile.widthPx.toString())
                .setCustomMetadata("height", profile.heightPx.toString())
                .setCustomMetadata("format", "webp")
                .setCustomMetadata("quality", encodedImage.quality.toString())
                .setCustomMetadata("bytes", encodedImage.bytes.size.toString())
                .build()

            val task = storageRef.putBytes(encodedImage.bytes, metadata)
            if (onProgress != null) {
                task.addOnProgressListener { snap ->
                    if (snap.totalByteCount > 0L) {
                        val transferFraction = snap.bytesTransferred.toFloat() / snap.totalByteCount.toFloat()
                        onProgress((0.25f + transferFraction * 0.7f).coerceIn(0.25f, 0.95f))
                    }
                }
            }
            val uploadTask = task.await()
            val downloadUrl = uploadTask.storage.downloadUrl.await()
            onProgress?.invoke(1.0f)
            Result.success(downloadUrl.toString())
        } catch (_: OutOfMemoryError) {
            Result.failure(
                IllegalArgumentException(
                    "This image is too large to process safely. Please choose a smaller image."
                )
            )
        } catch (exception: Exception) {
            Result.failure(exception)
        }
    }

    private fun validateSelectedImage(imageUri: Uri, profile: ImageProfile) {
        val contentType = context.contentResolver.getType(imageUri)
        if (contentType != null && !contentType.startsWith("image/")) {
            throw IllegalArgumentException("Please select a JPEG, PNG, WebP, or HEIC image.")
        }

        val sourceLength = context.contentResolver
            .openAssetFileDescriptor(imageUri, "r")
            ?.use { descriptor -> descriptor.length }
            ?: -1L
        if (sourceLength > profile.maxSourceBytes) {
            throw IllegalArgumentException(
                "Selected image must be ${profile.maxSourceMegabytes} MB or smaller."
            )
        }
    }

    private fun decodeSampledBitmap(imageUri: Uri, profile: ImageProfile): Bitmap {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val boundsStream = context.contentResolver.openInputStream(imageUri)
            ?: throw IllegalArgumentException("This photo couldn't be opened. Please choose another photo.")
        boundsStream.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw IllegalArgumentException("Please choose a JPEG, PNG, WebP, or HEIC photo.")
        }

        var sampleSize = 1
        while (
            bounds.outWidth / (sampleSize * 2) >= profile.widthPx &&
            bounds.outHeight / (sampleSize * 2) >= profile.heightPx
        ) {
            sampleSize *= 2
        }
        while (
            (bounds.outWidth.toLong() / sampleSize) *
                (bounds.outHeight.toLong() / sampleSize) > MAX_DECODED_PIXELS
        ) {
            sampleSize *= 2
        }

        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return context.contentResolver.openInputStream(imageUri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        } ?: throw IllegalArgumentException("Please choose a JPEG, PNG, WebP, or HEIC photo.")
    }

    private fun applyExifOrientation(imageUri: Uri, bitmap: Bitmap): Bitmap {
        val orientation = context.contentResolver.openInputStream(imageUri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.setScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun centerCropAndScale(
        source: Bitmap,
        targetWidth: Int,
        targetHeight: Int,
        preserveTransparency: Boolean
    ): Bitmap {
        val scale = max(
            targetWidth.toFloat() / source.width.toFloat(),
            targetHeight.toFloat() / source.height.toFloat()
        )
        val scaledWidth = max(targetWidth, (source.width * scale).roundToInt())
        val scaledHeight = max(targetHeight, (source.height * scale).roundToInt())
        val scaled = Bitmap.createScaledBitmap(source, scaledWidth, scaledHeight, true)
        val cropX = ((scaledWidth - targetWidth) / 2).coerceAtLeast(0)
        val cropY = ((scaledHeight - targetHeight) / 2).coerceAtLeast(0)
        val cropped = Bitmap.createBitmap(scaled, cropX, cropY, targetWidth, targetHeight)

        val output = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        Canvas(output).apply {
            if (!preserveTransparency) {
                drawColor(Color.WHITE)
            }
            drawBitmap(cropped, 0f, 0f, null)
        }
        if (cropped !== scaled && cropped !== source) cropped.recycle()
        if (scaled !== source) scaled.recycle()
        return output
    }

    private fun compressWebpToLimit(bitmap: Bitmap, maxBytes: Int): EncodedImage {
        var quality = STARTING_WEBP_QUALITY
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
        while (true) {
            val output = ByteArrayOutputStream()
            if (!bitmap.compress(format, quality, output)) {
                throw IllegalArgumentException("This photo couldn't be prepared. Please choose another photo.")
            }
            val compressed = output.toByteArray()
            if (compressed.size <= maxBytes) return EncodedImage(compressed, quality)
            if (quality <= MINIMUM_WEBP_QUALITY) break
            quality = (quality - WEBP_QUALITY_STEP).coerceAtLeast(MINIMUM_WEBP_QUALITY)
        }
        throw IllegalArgumentException(
            "This image is too detailed to fit the upload limit. Please choose a simpler image."
        )
    }

    private data class EncodedImage(val bytes: ByteArray, val quality: Int)

    private data class ImageProfile(
        val widthPx: Int,
        val heightPx: Int,
        val maxSourceMegabytes: Int,
        val maxOutputKilobytes: Int,
        val preserveTransparency: Boolean = false
    ) {
        val maxSourceBytes: Long = maxSourceMegabytes * 1024L * 1024L
        val maxOutputBytes: Int = maxOutputKilobytes * 1024
    }

    private companion object {
        const val MAX_DECODED_PIXELS = 16_000_000L
        const val STARTING_WEBP_QUALITY = 88
        const val MINIMUM_WEBP_QUALITY = 48
        const val WEBP_QUALITY_STEP = 5

        val productProfile = ImageProfile(
            widthPx = ImageUploadPolicy.PRODUCT_WIDTH_PX,
            heightPx = ImageUploadPolicy.PRODUCT_HEIGHT_PX,
            maxSourceMegabytes = ImageUploadPolicy.PRODUCT_MAX_SOURCE_MB,
            maxOutputKilobytes = ImageUploadPolicy.PRODUCT_MAX_OUTPUT_KB
        )
        val promotionProfile = ImageProfile(
            widthPx = ImageUploadPolicy.PROMOTION_WIDTH_PX,
            heightPx = ImageUploadPolicy.PROMOTION_HEIGHT_PX,
            maxSourceMegabytes = ImageUploadPolicy.PROMOTION_MAX_SOURCE_MB,
            maxOutputKilobytes = ImageUploadPolicy.PROMOTION_MAX_OUTPUT_KB
        )
        val logoProfile = ImageProfile(
            widthPx = ImageUploadPolicy.SHOP_LOGO_WIDTH_PX,
            heightPx = ImageUploadPolicy.SHOP_LOGO_HEIGHT_PX,
            maxSourceMegabytes = ImageUploadPolicy.SHOP_LOGO_MAX_SOURCE_MB,
            maxOutputKilobytes = ImageUploadPolicy.SHOP_LOGO_MAX_OUTPUT_KB,
            preserveTransparency = true
        )
    }
}
