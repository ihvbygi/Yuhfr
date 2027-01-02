package com.homegoods.tracker.di

import android.content.Context
import androidx.room.Room
import com.homegoods.tracker.data.local.AppDatabase
import com.homegoods.tracker.data.repository.OfflineOnlySyncGateway
import com.homegoods.tracker.data.repository.SyncGateway
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            AppDatabase.NAME
        )
            .addMigrations(
                AppDatabase.MIGRATION_1_2,
                AppDatabase.MIGRATION_2_3,
                AppDatabase.MIGRATION_3_4
            )
            .build()
    }

    @Provides
    @Singleton
    fun provideSyncGateway(): SyncGateway = OfflineOnlySyncGateway()
}
