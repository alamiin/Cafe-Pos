package com.alamiin345.cafepos.data

import com.alamiin345.cafepos.core.OrderLine
import com.alamiin345.cafepos.core.Selection
import com.alamiin345.cafepos.core.catalog
import com.alamiin345.cafepos.core.dhaka
import com.alamiin345.cafepos.core.priceOrder
import com.alamiin345.cafepos.server.FakeCafeServer
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import kotlin.random.Random

class TrustedClockTest {
    private val ticks = FakeTicks()
    private val store = FakeAnchorStore()
    private val clock = TrustedClock(ticks, store)
    private val noon = dhaka("2026-11-20T12:00:00")

    private object NeverFails : Random() {
        override fun nextBits(bitCount: Int) = 0
        override fun nextLong(from: Long, until: Long) = from
        override fun nextDouble() = 0.99
    }

    @Test fun `TC-09 a wrong phone clock changes neither the price nor the date of the sale`() = runTest {
        var phone = dhaka("2026-11-19T09:00:00").toEpochMilli()
        val server = FakeCafeServer(ticks, FakeAnchorStore(), phoneMillis = { phone }, NeverFails)
        server.setTime(dhaka("2026-11-20T15:30:00"))
        assertTrue(ServerTime(server, clock, ticks).refresh())
        phone = dhaka("2027-01-01T00:00:00").toEpochMilli()

        val latte = Selection("latte", "large", mapOf("oat" to 1, "extra-shot" to 1, "vanilla" to 1))
        val lines = listOf(OrderLine(latte, 2), OrderLine(Selection("croissant"), 2), OrderLine(Selection("brownie"), 2))
        val order = priceOrder(lines, catalog, "DEVS10", clock.instant())
        assertEquals(109_400L, order.payablePoisha)
        assertEquals("2026-11-20", FakeSaleDao().payCash(order, 110_000, clock.instant())?.businessDate)
        assertEquals(dhaka("2026-11-20T15:30:00"), server.now())
    }

    @Test fun `time is unknown until the server answers`() = runTest {
        val server = FakeCafeServer(ticks, FakeAnchorStore(), random = NeverFails)
        server.offline.value = true
        assertFalse(ServerTime(server, clock, ticks).refresh())
        assertEquals(TimeStatus.UNKNOWN, clock.status.value)
    }

    @Test fun `time runs with the boot clock and allows for half the round trip`() {
        ticks.elapsed = 1_002_000
        clock.onServerTime(noon, sentAt = 1_000_000, receivedAt = 1_002_000)
        ticks.elapsed = 1_061_000
        assertEquals(noon.plusSeconds(60), clock.instant())
        assertEquals(TimeStatus.EXACT, clock.status.value)
    }

    @Test fun `time survives closing the app`() {
        clock.onServerTime(noon, 1_000_000, 1_000_000)
        ticks.elapsed += 5_000
        assertEquals(noon.plusSeconds(5), TrustedClock(ticks, store).instant())
    }

    @Test fun `after the phone restarts time is estimated until the server answers`() {
        clock.onServerTime(noon, 1_000_000, 1_000_000)
        ticks.elapsed += 60_000
        clock.checkpoint()
        ticks.boot = 2
        ticks.elapsed = 10_000

        val restarted = TrustedClock(ticks, store)
        assertEquals(noon.plusSeconds(70), restarted.instant())
        restarted.checkpoint()
        assertEquals(noon.plusSeconds(70), restarted.instant())
        assertEquals(TimeStatus.ESTIMATED, restarted.status.value)

        restarted.onServerTime(noon.plusSeconds(3_600), 10_000, 10_000)
        assertEquals(TimeStatus.EXACT, restarted.status.value)
        assertEquals(noon.plusSeconds(3_600), restarted.instant())
    }

    @Test fun `the fake server starts with the phone's time`() {
        val server = FakeCafeServer(ticks, FakeAnchorStore(), phoneMillis = { 5_000 })
        assertEquals(Instant.ofEpochMilli(5_000), server.now())
    }
}
