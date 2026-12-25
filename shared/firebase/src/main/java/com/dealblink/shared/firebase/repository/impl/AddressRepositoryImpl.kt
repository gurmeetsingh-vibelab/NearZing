package com.dealblink.shared.firebase.repository.impl

import com.dealblink.shared.core.data.model.SavedAddress
import com.dealblink.shared.firebase.repository.AddressRepository
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class AddressRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : AddressRepository {

    private val addressesCollection = firestore.collection("addresses")

    override suspend fun saveAddress(address: SavedAddress): Result<SavedAddress> {
        return try {
            val docRef = if (address.id.isEmpty()) {
                addressesCollection.document()
            } else {
                addressesCollection.document(address.id)
            }

            val addressWithId = address.copy(
                id = docRef.id,
                updatedAt = System.currentTimeMillis()
            )

            if (addressWithId.isDefaultAddress && addressWithId.userId.isNotBlank()) {
                val existingDefaults = addressesCollection
                    .whereEqualTo("userId", addressWithId.userId)
                    .whereEqualTo("isDefault", true)
                    .get()
                    .await()
                val batch = firestore.batch()
                existingDefaults.documents
                    .filter { it.id != docRef.id }
                    .forEach { doc -> batch.update(doc.reference, "isDefault", false) }
                batch.set(docRef, addressWithId)
                batch.commit().await()
            } else {
                docRef.set(addressWithId).await()
            }

            Result.success(addressWithId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateAddress(address: SavedAddress): Result<SavedAddress> {
        return try {
            require(address.id.isNotBlank()) { "Please select an address before saving changes." }
            saveAddress(address)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteAddress(addressId: String): Result<Unit> {
        return try {
            addressesCollection.document(addressId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getUserAddresses(userId: String): Result<List<SavedAddress>> {
        return try {
            val snapshot = addressesCollection
                .whereEqualTo("userId", userId)
                .get()
                .await()

            val addresses = snapshot.documents.mapNotNull { doc ->
                doc.toObject(SavedAddress::class.java)
            }.sortedByDescending { it.createdAt }

            Result.success(addresses)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getDefaultAddress(userId: String): Result<SavedAddress?> {
        return try {
            val snapshot = addressesCollection
                .whereEqualTo("userId", userId)
                .whereEqualTo("isDefault", true)
                .limit(1)
                .get()
                .await()

            val address = snapshot.documents.firstOrNull()?.toObject(SavedAddress::class.java)
            Result.success(address)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun setDefaultAddress(userId: String, addressId: String): Result<Unit> {
        return try {
            val userAddresses = addressesCollection
                .whereEqualTo("userId", userId)
                .whereEqualTo("isDefault", true)
                .get()
                .await()

            val batch = firestore.batch()
            userAddresses.documents.forEach { doc ->
                if (doc.id != addressId) {
                    batch.update(doc.reference, "isDefault", false)
                }
            }
            batch.update(
                addressesCollection.document(addressId),
                mapOf(
                    "isDefault" to true,
                    "updatedAt" to System.currentTimeMillis()
                )
            )
            batch.commit().await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun observeUserAddresses(userId: String): Flow<List<SavedAddress>> = callbackFlow {
        val subscription = addressesCollection
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val addresses = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(SavedAddress::class.java)
                }?.sortedByDescending { it.createdAt } ?: emptyList()

                trySend(addresses)
            }

        awaitClose { subscription.remove() }
    }
}
