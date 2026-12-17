package com.farmbook.app.data.seed

import com.farmbook.app.domain.repository.DemoSeedProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NoOpSeedProvider @Inject constructor() : DemoSeedProvider {
    override suspend fun seedDemoData(): String? = null
}

@Module
@InstallIn(SingletonComponent::class)
abstract class ReleaseSeedModule {
    @Binds
    @Singleton
    abstract fun bindDemoSeedProvider(impl: NoOpSeedProvider): DemoSeedProvider
}
