package com.dealblink.shared.firebase.repository.impl

import com.dealblink.shared.core.data.model.Event
import com.dealblink.shared.firebase.repository.EventRepository
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EventRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : EventRepository {

    override suspend fun createEvent(event: Event): Result<Event> {
        return try {
            val newEvent = event.copy(
                id = firestore.collection("events").document().id,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            firestore.collection("events").document(newEvent.id).set(newEvent).await()
            Result.success(newEvent)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateEvent(event: Event): Result<Event> {
        return try {
            val updatedEvent = event.copy(updatedAt = System.currentTimeMillis())
            firestore.collection("events").document(event.id).set(updatedEvent).await()
            Result.success(updatedEvent)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteEvent(eventId: String): Result<Unit> {
        return try {
            firestore.collection("events").document(eventId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getEvent(eventId: String): Result<Event> {
        return try {
            val document = firestore.collection("events").document(eventId).get().await()
            val event = toNormalizedEvent(document) ?: throw Exception("Event not found")
            Result.success(event)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getEventsByShop(shopId: String): Result<List<Event>> {
        return try {
            val querySnapshot = firestore.collection("events")
                .whereEqualTo("shopId", shopId)
                .whereEqualTo("active", true)
                .get()
                .await()
            val events = querySnapshot.documents
                .mapNotNull(::toNormalizedEvent)
                .sortedByDescending { it.createdAt }
            Result.success(events)
        } catch (e: Exception) {
            // Fallback when (shopId, active) composite index isn't deployed yet
            getActiveEvents().fold(
                onSuccess = { events -> Result.success(events.filter { it.shopId == shopId }) },
                onFailure = { Result.failure(e) }
            )
        }
    }

    override suspend fun getActiveEvents(): Result<List<Event>> {
        return try {
            val currentTime = System.currentTimeMillis()
            val querySnapshot = firestore.collection("events")
                .whereEqualTo("active", true)
                .limit(300)
                .get()
                .await()

            val events = querySnapshot.documents
                .mapNotNull(::toNormalizedEvent)
                .filter { inclusiveEndDate(it.endDate) >= currentTime }
                .sortedBy { it.startDate }

            Result.success(events)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getUpcomingEvents(): Result<List<Event>> {
        return try {
            val currentTime = System.currentTimeMillis()
            val querySnapshot = firestore.collection("events")
                .whereEqualTo("active", true)
                .limit(300)
                .get()
                .await()
            val events = querySnapshot.documents
                .mapNotNull(::toNormalizedEvent)
                .filter { it.startDate > currentTime }
                .sortedBy { it.startDate }
            Result.success(events)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun observeEventsByShop(shopId: String): Flow<List<Event>> = callbackFlow {
        val listener = firestore.collection("events")
            .whereEqualTo("shopId", shopId)
            .whereEqualTo("active", true)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val events = snapshot?.documents
                    ?.mapNotNull(::toNormalizedEvent)
                    ?.sortedByDescending { it.createdAt }
                    ?: emptyList()
                trySend(events)
            }
        awaitClose { listener.remove() }
    }

    override fun observeActiveEvents(): Flow<List<Event>> = callbackFlow {
        // Single-field `active == true` listener never requires a composite index.
        val listener = firestore.collection("events")
            .whereEqualTo("active", true)
            .limit(300)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val currentTime = System.currentTimeMillis()
                val events = snapshot?.documents
                    ?.mapNotNull(::toNormalizedEvent)
                    ?.filter { inclusiveEndDate(it.endDate) >= currentTime }
                    ?.sortedBy { it.startDate }
                    ?: emptyList()
                trySend(events)
            }
        awaitClose { listener.remove() }
    }

    private fun toNormalizedEvent(document: DocumentSnapshot): Event? {
        val raw = document.toObject(Event::class.java) ?: return null
        return if (raw.id.isBlank()) raw.copy(id = document.id) else raw
    }

    private fun inclusiveEndDate(endDate: Long): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = endDate }
        val isStartOfDay = cal.get(Calendar.HOUR_OF_DAY) == 0 &&
            cal.get(Calendar.MINUTE) == 0 &&
            cal.get(Calendar.SECOND) == 0 &&
            cal.get(Calendar.MILLISECOND) == 0
        return if (isStartOfDay) endDate + 86_400_000L - 1L else endDate
    }
}
