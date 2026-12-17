package com.farmbook.app.data.backup

import com.farmbook.app.domain.backup.BackupProvider
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class BackupModule {
    @Binds
    @Singleton
    abstract fun bindGoogleDriveAuthGateway(impl: DefaultGoogleDriveAuthGateway): GoogleDriveAuthGateway

    @Binds
    @Singleton
    abstract fun bindBackupProvider(impl: DriveAppDataBackupProvider): BackupProvider
}
