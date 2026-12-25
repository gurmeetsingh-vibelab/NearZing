package com.dealblink.shared.firebase.di

import com.dealblink.shared.firebase.repository.AddressRepository
import com.dealblink.shared.firebase.repository.AuthRepository
import com.dealblink.shared.firebase.repository.BookmarkRepository
import com.dealblink.shared.firebase.repository.EventRepository
import com.dealblink.shared.firebase.repository.OfferRepository
import com.dealblink.shared.firebase.repository.ProductRepository
import com.dealblink.shared.firebase.repository.ShopRepository
import com.dealblink.shared.firebase.repository.impl.AddressRepositoryImpl
import com.dealblink.shared.firebase.repository.impl.AuthRepositoryImpl
import com.dealblink.shared.firebase.repository.impl.BookmarkRepositoryImpl
import com.dealblink.shared.firebase.repository.impl.EventRepositoryImpl
import com.dealblink.shared.firebase.repository.impl.OfferRepositoryImpl
import com.dealblink.shared.firebase.repository.impl.ProductRepositoryImpl
import com.dealblink.shared.firebase.repository.impl.ShopRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    abstract fun bindShopRepository(impl: ShopRepositoryImpl): ShopRepository

    @Binds
    abstract fun bindProductRepository(impl: ProductRepositoryImpl): ProductRepository

    @Binds
    abstract fun bindOfferRepository(impl: OfferRepositoryImpl): OfferRepository

    @Binds
    abstract fun bindEventRepository(impl: EventRepositoryImpl): EventRepository

    @Binds
    abstract fun bindBookmarkRepository(impl: BookmarkRepositoryImpl): BookmarkRepository

    @Binds
    abstract fun bindAddressRepository(impl: AddressRepositoryImpl): AddressRepository
}
