package com.alamiin345.cafepos.di

import android.content.Context
import androidx.room.Room
import com.alamiin345.cafepos.data.CurrentOrderDao
import com.alamiin345.cafepos.data.PosDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides @Singleton
    fun clock(): Clock = Clock.systemUTC()

    @Provides @Singleton
    fun database(@ApplicationContext context: Context): PosDatabase =
        Room.databaseBuilder(context, PosDatabase::class.java, "pos.db").build()

    @Provides
    fun currentOrder(database: PosDatabase): CurrentOrderDao = database.currentOrder()
}
