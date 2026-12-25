package com.dealblink.shared.firebase.repository.impl

import com.dealblink.shared.core.data.model.User
import com.dealblink.shared.firebase.repository.AuthRepository
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.WriteBatch
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val storage: FirebaseStorage
) : AuthRepository {

    override val currentUser: Flow<User?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val firebaseUser = firebaseAuth.currentUser
            if (firebaseUser != null) {
                fetchUserProfileWithRetry(firebaseUser) { user ->
                    trySend(user)
                }
            } else {
                trySend(null)
            }
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    override val isAuthenticated: Flow<Boolean> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser != null)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    override suspend fun signIn(email: String, password: String): Result<User> {
        return try {
            val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
            val firebaseUser = result.user ?: throw Exception("We couldn't sign you in right now. Please try again.")

            val userDoc = fetchUserDocumentWithRetry(firebaseUser)

            val user = userDoc.toObject(User::class.java)
                ?: throw Exception("We couldn't find your account details. Please sign in again.")

            val userWithFixedTimestamps = user.copy(
                createdAt = convertTimestampToLong(userDoc, "createdAt", user.createdAt),
                updatedAt = convertTimestampToLong(userDoc, "updatedAt", user.updatedAt)
            )

            Result.success(userWithFixedTimestamps)
        } catch (e: Exception) {
            auth.signOut()
            Result.failure(e)
        }
    }

    private fun fetchUserProfileWithRetry(firebaseUser: FirebaseUser, onResult: (User?) -> Unit) {
        fun mapUser(document: DocumentSnapshot): User? {
            val user = document.toObject(User::class.java) ?: return null
            return user.copy(
                id = user.id.ifBlank { firebaseUser.uid },
                createdAt = convertTimestampToLong(document, "createdAt", user.createdAt),
                updatedAt = convertTimestampToLong(document, "updatedAt", user.updatedAt)
            )
        }

        firestore.collection("users")
            .document(firebaseUser.uid)
            .get()
            .addOnSuccessListener { onResult(mapUser(it)) }
            .addOnFailureListener {
                firebaseUser.getIdToken(false)
                    .addOnSuccessListener {
                        firestore.collection("users")
                            .document(firebaseUser.uid)
                            .get()
                            .addOnSuccessListener { onResult(mapUser(it)) }
                            .addOnFailureListener { onResult(null) }
                    }
                    .addOnFailureListener { onResult(null) }
            }
    }

    private suspend fun fetchUserDocumentWithRetry(firebaseUser: FirebaseUser): DocumentSnapshot {
        return try {
            firestore.collection("users")
                .document(firebaseUser.uid)
                .get()
                .await()
        } catch (_: Exception) {
            firebaseUser.getIdToken(false).await()
            firestore.collection("users")
                .document(firebaseUser.uid)
                .get()
                .await()
        }
    }

    override suspend fun signUp(email: String, password: String, user: User): Result<User> {
        var createdUser: FirebaseUser? = null
        return try {
            val cleanEmail = email.trim()
            val result = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
            val firebaseUser = result.user ?: throw Exception("We couldn't create your account right now. Please try again.")
            createdUser = firebaseUser

            val newUser = user.copy(
                id = firebaseUser.uid,
                email = cleanEmail,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )

            firestore.collection("users")
                .document(firebaseUser.uid)
                .set(newUser)
                .await()

            Result.success(newUser)
        } catch (e: Exception) {
            try {
                createdUser?.delete()?.await()
            } catch (_: Exception) {
                auth.signOut()
            }
            Result.failure(e)
        }
    }

    override suspend fun signOut(): Result<Unit> {
        return try {
            auth.signOut()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun resetPassword(email: String): Result<Unit> {
        return try {
            auth.sendPasswordResetEmail(email.trim()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateUser(user: User): Result<User> {
        return try {
            val authenticatedUid = auth.currentUser?.uid
                ?: return Result.failure(IllegalStateException("Please sign in to continue."))
            val updatedUser = user.copy(
                id = authenticatedUid,
                updatedAt = System.currentTimeMillis()
            )
            firestore.collection("users")
                .document(authenticatedUid)
                .set(updatedUser)
                .await()
            Result.success(updatedUser)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun reauthenticate(password: String): Result<Unit> {
        return try {
            val currentUser = auth.currentUser
                ?: return Result.failure(IllegalStateException("Please sign in to continue."))
            val email = currentUser.email?.takeIf { it.isNotBlank() }
                ?: return Result.failure(IllegalStateException("We couldn't verify your email right now. Please sign in again."))
            val credential = EmailAuthProvider.getCredential(email, password)
            currentUser.reauthenticate(credential).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun reauthenticateAndDeleteAccount(password: String): Result<Unit> {
        val reauthResult = reauthenticate(password)
        if (reauthResult.isFailure) {
            return reauthResult
        }
        return performAccountDeletion(skipFreshnessCheck = true)
    }

    override suspend fun deleteUser(): Result<Unit> = deleteAccount()

    override suspend fun deleteAccount(): Result<Unit> =
        performAccountDeletion(skipFreshnessCheck = false)

    private suspend fun performAccountDeletion(skipFreshnessCheck: Boolean): Result<Unit> {
        return try {
            val currentUser = auth.currentUser ?: throw IllegalStateException("Please sign in to continue.")
            val userId = currentUser.uid

            if (!skipFreshnessCheck) {
                // Verify recent authentication BEFORE modifying any Firestore or Storage data
                // so a FirebaseAuthRecentLoginRequiredException never leaves wiped user data.
                val tokenResult = currentUser.getIdToken(false).await()
                val nowSeconds = System.currentTimeMillis() / 1000L
                val authAgeSeconds = nowSeconds - tokenResult.authTimestamp
                if (tokenResult.authTimestamp <= 0L || authAgeSeconds > RECENT_LOGIN_WINDOW_SECONDS) {
                    return Result.failure(IllegalStateException("requires-recent-login"))
                }
            }

            val now = System.currentTimeMillis()
            val operations = mutableListOf<(WriteBatch) -> Unit>()

            val shopsQuery = firestore.collection("shops")
                .whereEqualTo("ownerId", userId)
                .get()
                .await()

            for (shopDoc in shopsQuery.documents) {
                operations += { batch ->
                    batch.update(shopDoc.reference, mapOf("active" to false, "updatedAt" to now))
                }
                collectShopContentDeactivations(shopDoc.id, now, operations)
            }

            collectOwnedDeletes("bookmarks", "customerId", userId, operations)
            collectOwnedDeletes("addresses", "userId", userId, operations)

            val userRef = firestore.collection("users").document(userId)
            operations += { batch -> batch.delete(userRef) }

            commitInBatches(operations)

            // Best-effort cleanup of user's uploaded media in Storage
            cleanupUserStorageFolder(userId)

            currentUser.delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun collectShopContentDeactivations(
        shopId: String,
        now: Long,
        operations: MutableList<(WriteBatch) -> Unit>
    ) {
        val offersQuery = firestore.collection("offers")
            .whereEqualTo("shopId", shopId)
            .get()
            .await()
        offersQuery.documents.forEach { offerDoc ->
            operations += { batch ->
                batch.update(offerDoc.reference, mapOf("active" to false, "updatedAt" to now))
            }
        }

        val productsQuery = firestore.collection("products")
            .whereEqualTo("shopId", shopId)
            .get()
            .await()
        productsQuery.documents.forEach { productDoc ->
            operations += { batch ->
                batch.update(productDoc.reference, mapOf("available" to false, "updatedAt" to now))
            }
        }

        val eventsQuery = firestore.collection("events")
            .whereEqualTo("shopId", shopId)
            .get()
            .await()
        eventsQuery.documents.forEach { eventDoc ->
            operations += { batch ->
                batch.update(eventDoc.reference, mapOf("active" to false, "updatedAt" to now))
            }
        }
    }

    private suspend fun collectOwnedDeletes(
        collection: String,
        ownerField: String,
        userId: String,
        operations: MutableList<(WriteBatch) -> Unit>
    ) {
        val snapshot = firestore.collection(collection)
            .whereEqualTo(ownerField, userId)
            .get()
            .await()
        snapshot.documents.forEach { doc ->
            operations += { batch -> batch.delete(doc.reference) }
        }
    }

    private suspend fun commitInBatches(operations: List<(WriteBatch) -> Unit>) {
        operations.chunked(BATCH_CHUNK_SIZE).forEach { chunk ->
            val batch = firestore.batch()
            chunk.forEach { op -> op(batch) }
            batch.commit().await()
        }
    }

    private suspend fun cleanupUserStorageFolder(userId: String) {
        runCatching {
            val rootRef = storage.reference.child("users/$userId")
            deleteStorageRecursively(rootRef)
        }
    }

    private suspend fun deleteStorageRecursively(ref: com.google.firebase.storage.StorageReference) {
        val listResult = ref.listAll().await()
        listResult.items.forEach { item ->
            runCatching { item.delete().await() }
        }
        listResult.prefixes.forEach { prefix ->
            runCatching { deleteStorageRecursively(prefix) }
        }
    }

    private fun convertTimestampToLong(document: DocumentSnapshot, fieldName: String, fallback: Long): Long {
        return try {
            val timestamp = document.get(fieldName)
            when {
                timestamp is Long -> timestamp
                timestamp is Number -> timestamp.toLong()
                timestamp != null -> {
                    try {
                        val toDateMethod = timestamp.javaClass.getMethod("toDate")
                        val date = toDateMethod.invoke(timestamp) as java.util.Date
                        date.time
                    } catch (_: Exception) {
                        fallback
                    }
                }
                else -> fallback
            }
        } catch (_: Exception) {
            fallback
        }
    }

    private companion object {
        const val RECENT_LOGIN_WINDOW_SECONDS = 300L
        const val BATCH_CHUNK_SIZE = 400
    }
}
