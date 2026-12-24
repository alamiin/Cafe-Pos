package com.alamiin345.cafepos.data

import com.alamiin345.cafepos.server.CafeApi
import kotlinx.coroutines.delay
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds

@Singleton
class ServerTime @Inject constructor(private val api: CafeApi, private val clock: TrustedClock, private val ticks: DeviceTicks) {
    suspend fun keepFresh() {
        var retry = 1.seconds
        while (true) {
            if (refresh()) {
                retry = 1.seconds
                delay(60.seconds)
            } else {
                delay(retry)
                retry = (retry * 2).coerceAtMost(30.seconds)
            }
        }
    }

    suspend fun refresh(): Boolean = try {
        val sentAt = ticks.elapsedMillis()
        val time = api.serverTime()
        clock.onServerTime(time, sentAt, receivedAt = ticks.elapsedMillis())
        true
    } catch (_: IOException) {
        clock.checkpoint()
        false
    }
}
