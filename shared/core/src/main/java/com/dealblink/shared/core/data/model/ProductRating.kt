package com.dealblink.shared.core.data.model

import android.os.Parcelable
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlinx.parcelize.Parcelize

@IgnoreExtraProperties
@Parcelize
data class ProductRating(
    val userId: String = "",
    val userName: String = "",
    val productId: String = "",
    val shopId: String = "",
    val rating: Int = 0, // 1 to 5
    val review: String = "",
    val timestamp: Long = System.currentTimeMillis()
) : Parcelable
