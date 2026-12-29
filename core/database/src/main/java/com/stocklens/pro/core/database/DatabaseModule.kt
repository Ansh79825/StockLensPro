package com.stocklens.pro.core.database

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): StockLensDatabase {
        return Room.databaseBuilder(
            context,
            StockLensDatabase::class.java,
            "stocklens_pro.db"
        ).fallbackToDestructiveMigration(true).build()
    }

    @Provides
    fun provideDao(db: StockLensDatabase): StockLensDao = db.dao()
}
