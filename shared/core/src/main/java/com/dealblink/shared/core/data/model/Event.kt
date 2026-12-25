package com.dealblink.shared.core.data.model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import kotlinx.parcelize.RawValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName

@IgnoreExtraProperties
@Parcelize
data class Event(
    val id: String = "",
    val shopId: String = "",
    val title: String = "",
    val description: String = "",
    val eventType: EventType = EventType.SALE,
    val startDate: Long = System.currentTimeMillis(),
    val endDate: Long = System.currentTimeMillis(),
    val location: String = "",
    val imageUrls: @RawValue List<String> = emptyList(), // Changed to multiple images
    val imageUrl: String = "", // Keep for backward compatibility/single thumb
    val bannerUrl: String = "", // Professional banner photo
    
    @get:PropertyName("active")
    @set:PropertyName("active")
    var isActive: Boolean = true,
    
    val maxAttendees: Int = 0,
    val currentAttendees: Int = 0,
    val specialOffers: @RawValue List<String> = emptyList(), // Offer IDs
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) : Parcelable

@Parcelize
enum class EventType : Parcelable {
    SALE,
    LAUNCH,
    WORKSHOP,
    MEETING,
    CELEBRATION,
    OTHER
}
