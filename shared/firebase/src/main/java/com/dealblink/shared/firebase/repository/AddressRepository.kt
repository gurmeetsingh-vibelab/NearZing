package com.dealblink.shared.firebase.repository

import com.dealblink.shared.core.data.model.SavedAddress
import kotlinx.coroutines.flow.Flow

interface AddressRepository {
    suspend fun saveAddress(address: SavedAddress): Result<SavedAddress>
    suspend fun updateAddress(address: SavedAddress): Result<SavedAddress>
    suspend fun deleteAddress(addressId: String): Result<Unit>
    suspend fun getUserAddresses(userId: String): Result<List<SavedAddress>>
    suspend fun getDefaultAddress(userId: String): Result<SavedAddress?>
    suspend fun setDefaultAddress(userId: String, addressId: String): Result<Unit>
    fun observeUserAddresses(userId: String): Flow<List<SavedAddress>>
}

