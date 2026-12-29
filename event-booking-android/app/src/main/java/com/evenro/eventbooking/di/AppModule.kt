package com.evenro.eventbooking.di

import com.evenro.eventbooking.core.data.AuthRepository
import com.evenro.eventbooking.core.data.CatalogRepository
import com.evenro.eventbooking.core.data.DefaultAuthRepository
import com.evenro.eventbooking.core.data.DefaultCatalogRepository
import com.evenro.eventbooking.core.data.DefaultNotificationRepository
import com.evenro.eventbooking.core.data.DefaultOrderRepository
import com.evenro.eventbooking.core.data.DefaultSubscriptionRepository
import com.evenro.eventbooking.core.data.DefaultUserRepository
import com.evenro.eventbooking.core.data.NotificationRepository
import com.evenro.eventbooking.core.data.OrderRepository
import com.evenro.eventbooking.core.data.SubscriptionRepository
import com.evenro.eventbooking.core.data.UserRepository
import com.evenro.eventbooking.core.datastore.SessionManager
import com.evenro.eventbooking.core.datastore.SessionSource
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

@Module
@InstallIn(SingletonComponent::class)
object DispatchersModule {
    @Provides
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: DefaultAuthRepository): AuthRepository

    @Binds
    @Singleton
    abstract fun bindUserRepository(impl: DefaultUserRepository): UserRepository

    @Binds
    @Singleton
    abstract fun bindCatalogRepository(impl: DefaultCatalogRepository): CatalogRepository

    @Binds
    @Singleton
    abstract fun bindSubscriptionRepository(impl: DefaultSubscriptionRepository): SubscriptionRepository

    @Binds
    @Singleton
    abstract fun bindNotificationRepository(impl: DefaultNotificationRepository): NotificationRepository

    @Binds
    @Singleton
    abstract fun bindOrderRepository(impl: DefaultOrderRepository): OrderRepository

    @Binds
    @Singleton
    abstract fun bindSessionSource(impl: SessionManager): SessionSource
}
