package com.alamiin345.cafepos.server

import com.alamiin345.cafepos.data.AnchorStore
import com.alamiin345.cafepos.data.ClockAnchor
import com.alamiin345.cafepos.data.DeviceTicks
import com.alamiin345.cafepos.data.Sale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.IOException
import java.time.Instant
import kotlin.random.Random

class FakeCafeServer(
    private val ticks: DeviceTicks,
    private val store: AnchorStore,
    private val orderStore: ServerOrderStore,
    private val phoneMillis: () -> Long = System::currentTimeMillis,
    private val random: Random = Random.Default,
) : CafeApi {
    val offline = MutableStateFlow(false)
    val failUploads = MutableStateFlow(false)
    val orders = MutableStateFlow(orderStore.load())

    @Volatile var afterNextSave: (() -> Unit)? = null

    override suspend fun serverTime(): Instant = call { now() }

    override suspend fun postOrder(sale: Sale): String {
        if (failUploads.value) throw IOException("HTTP 500")
        val number = call { save(sale) }
        if (random.nextDouble() < 0.10) throw IOException("HTTP 500")
        return number
    }

    private fun save(sale: Sale): String {
        orders.value.find { it.saleId == sale.id }?.let { return it.number }
        val number = "S-${(orders.value.size + 1).toString().padStart(6, '0')}"
        val all = orders.value + ServerOrder(number, sale.id, sale.receiptNo)
        orderStore.save(all)
        orders.value = all
        afterNextSave?.invoke()
        afterNextSave = null
        return number
    }

    fun now(): Instant {
        val saved = store.load()?.takeUnless { it.rebooted(ticks) }
        if (saved == null) setTime(Instant.ofEpochMilli(phoneMillis()))
        return Instant.ofEpochMilli((saved ?: store.load()!!).millisNow(ticks))
    }

    fun setTime(time: Instant) = store.save(ClockAnchor(time.toEpochMilli(), ticks.elapsedMillis(), ticks.bootId()))

    private suspend fun <T> call(work: () -> T): T {
        val latency = random.nextLong(300, 2_000)
        delay(latency / 2)
        if (offline.value || random.nextDouble() < 0.20) throw IOException("Network error")
        val result = work()
        delay(latency / 2)
        if (offline.value) throw IOException("Connection lost")
        return result
    }
}
