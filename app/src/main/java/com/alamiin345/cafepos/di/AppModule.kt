package com.alamiin345.cafepos.di

import android.content.Context
import androidx.room.Room
import com.alamiin345.cafepos.data.AndroidTicks
import com.alamiin345.cafepos.data.CardTerminal
import com.alamiin345.cafepos.data.Connection
import com.alamiin345.cafepos.data.CurrentOrderDao
import com.alamiin345.cafepos.data.DeviceTicks
import com.alamiin345.cafepos.data.LegacyCardTerminalClient
import com.alamiin345.cafepos.data.PhoneConnection
import com.alamiin345.cafepos.data.PosDatabase
import com.alamiin345.cafepos.data.PrefsAnchorStore
import com.alamiin345.cafepos.data.SaleDao
import com.alamiin345.cafepos.data.TrustedClock
import com.alamiin345.cafepos.server.CafeApi
import com.alamiin345.cafepos.server.FakeCafeServer
import com.alamiin345.cafepos.server.PrefsServerOrderStore
import com.devsstream.terminal.LegacyCardTerminal
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides @Singleton
    fun ticks(@ApplicationContext context: Context): DeviceTicks = AndroidTicks(context)

    @Provides @Singleton
    fun trustedClock(@ApplicationContext context: Context, ticks: DeviceTicks): TrustedClock =
        TrustedClock(ticks, PrefsAnchorStore(context, "clock"))

    @Provides
    fun clock(trustedClock: TrustedClock): Clock = trustedClock

    @Provides @Singleton
    fun fakeServer(@ApplicationContext context: Context, ticks: DeviceTicks): FakeCafeServer =
        FakeCafeServer(ticks, PrefsAnchorStore(context, "fake_server_clock"), PrefsServerOrderStore(context))

    @Provides @Singleton
    fun connection(@ApplicationContext context: Context, server: FakeCafeServer): Connection {
        val phone = PhoneConnection(context)
        return Connection { phone.isOnline() && !server.offline.value }
    }

    @Provides
    fun api(server: FakeCafeServer): CafeApi = server

    @Provides @Singleton
    fun database(@ApplicationContext context: Context): PosDatabase =
        Room.databaseBuilder(context, PosDatabase::class.java, "pos.db").build()

    @Provides
    fun currentOrder(database: PosDatabase): CurrentOrderDao = database.currentOrder()

    @Provides
    fun sales(database: PosDatabase): SaleDao = database.sales()

    @Provides @Singleton
    fun cardTerminal(): CardTerminal = LegacyCardTerminalClient(LegacyCardTerminal())

    @Provides @Singleton
    fun appScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
}
