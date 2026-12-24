package com.alamiin345.cafepos.data

import com.alamiin345.cafepos.server.ServerOrder
import com.alamiin345.cafepos.server.ServerOrderStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.flowOf
import java.time.Instant
import kotlin.random.Random

class FakeOrderDao : CurrentOrderDao {
    var saved: CurrentOrder? = null
    override suspend fun load() = saved
    override suspend fun save(order: CurrentOrder) {
        saved = order
    }
}

class FakeSaleDao(private val order: FakeOrderDao = FakeOrderDao()) : SaleDao {
    val saved = mutableListOf<Sale>()
    var checkout: Checkout? = null
    var beforeInsert: suspend () -> Unit = {}

    override suspend fun loadCheckout() = checkout
    override suspend fun saveCheckout(checkout: Checkout) {
        this.checkout = checkout
    }
    override suspend fun clearCheckout() {
        checkout = null
    }
    override suspend fun clearCurrentOrder() {
        order.saved = null
    }
    override fun observeOn(date: String) = flowOf(saved.filter { it.businessDate == date })
    override fun observeAll() = flowOf(saved.reversed())
    override fun observeNewestWaiting() = flowOf(saved.lastOrNull { it.upload == UploadState.WAITING }?.id)
    override suspend fun nextToUpload() = saved.firstOrNull { it.upload == UploadState.WAITING }
    override suspend fun saveUpload(id: String, state: UploadState, attempts: Int, error: String?, serverOrderNo: String?) = change(id) {
        it.copy(upload = state, attempts = attempts, uploadError = error, serverOrderNo = serverOrderNo)
    }
    override suspend fun retryUpload(id: String) = change(id) {
        if (it.upload == UploadState.FAILED) it.copy(upload = UploadState.WAITING, attempts = 0, uploadError = null) else it
    }
    private fun change(id: String, new: (Sale) -> Sale) = saved.replaceAll { if (it.id == id) new(it) else it }
    override suspend fun countOn(date: String) = saved.count { it.businessDate == date }
    override suspend fun insert(sale: Sale) {
        beforeInsert()
        saved += sale
    }
}

class FakeTerminal(private val status: CardState = CardState.UNKNOWN) : CardTerminal {
    val charged = mutableListOf<String>()
    var answer = CompletableDeferred<CardResult>()

    override suspend fun charge(amountPoisha: Long, ref: String): CardResult {
        charged += ref
        return answer.await()
    }

    override fun check(ref: String) = CardResult(status)

    fun answers(state: CardState) {
        val waiting = answer
        answer = CompletableDeferred()
        waiting.complete(CardResult(state, authCode = "AUTH-1".takeIf { state == CardState.APPROVED }))
    }
}

class FakeTicks(var elapsed: Long = 1_000_000, var boot: Int = 1) : DeviceTicks {
    override fun elapsedMillis() = elapsed
    override fun bootId() = boot
}

class FakeAnchorStore : AnchorStore {
    private var saved: ClockAnchor? = null
    override fun load() = saved
    override fun save(anchor: ClockAnchor) {
        saved = anchor
    }
}

fun clockAt(time: Instant) = TrustedClock(FakeTicks(), FakeAnchorStore()).apply { onServerTime(time, 1_000_000, 1_000_000) }

class FakeServerOrders : ServerOrderStore {
    private var saved = emptyList<ServerOrder>()
    override fun load() = saved
    override fun save(orders: List<ServerOrder>) {
        saved = orders
    }
}

object NeverFails : Random() {
    override fun nextBits(bitCount: Int) = 0
    override fun nextLong(from: Long, until: Long) = from
    override fun nextDouble() = 0.99
}
