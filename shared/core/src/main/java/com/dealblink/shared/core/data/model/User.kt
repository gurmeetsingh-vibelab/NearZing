package com.dealblink.shared.core.data.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
@Parcelize
data class User(
    val id: String = "",
    val email: String = "",
    val name: String = "",
    val phone: String = "",
    val profileImageUrl: String = "",
    val userType: UserType = UserType.CUSTOMER,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) : Parcelable

enum class UserType {
    CUSTOMER,
    BUSINESS
}
