package com.dealblink.shared.firebase.repository

import com.dealblink.shared.core.data.model.Event
import kotlinx.coroutines.flow.Flow

interface EventRepository {
    suspend fun createEvent(event: Event): Result<Event>
    suspend fun updateEvent(event: Event): Result<Event>
    suspend fun deleteEvent(eventId: String): Result<Unit>
    suspend fun getEvent(eventId: String): Result<Event>
    suspend fun getEventsByShop(shopId: String): Result<List<Event>>
    suspend fun getActiveEvents(): Result<List<Event>>
    suspend fun getUpcomingEvents(): Result<List<Event>>
    fun observeEventsByShop(shopId: String): Flow<List<Event>>
    fun observeActiveEvents(): Flow<List<Event>>
}
