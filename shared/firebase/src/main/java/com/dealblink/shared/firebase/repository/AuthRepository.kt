package com.dealblink.shared.firebase.repository

import com.dealblink.shared.core.data.model.User
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val currentUser: Flow<User?>
    val isAuthenticated: Flow<Boolean>

    suspend fun signIn(email: String, password: String): Result<User>
    suspend fun signUp(email: String, password: String, user: User): Result<User>
    suspend fun signOut(): Result<Unit>
    suspend fun resetPassword(email: String): Result<Unit>
    suspend fun updateUser(user: User): Result<User>
    suspend fun reauthenticate(password: String): Result<Unit>
    suspend fun reauthenticateAndDeleteAccount(password: String): Result<Unit>
    suspend fun deleteUser(): Result<Unit>
    suspend fun deleteAccount(): Result<Unit>
}
