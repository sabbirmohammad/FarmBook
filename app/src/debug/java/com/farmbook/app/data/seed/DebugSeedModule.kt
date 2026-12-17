package com.farmbook.app.data.seed

import com.farmbook.app.domain.repository.DemoSeedProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DebugSeedModule {
    @Binds
    @Singleton
    abstract fun bindDemoSeedProvider(impl: SeedDataGenerator): DemoSeedProvider
}
