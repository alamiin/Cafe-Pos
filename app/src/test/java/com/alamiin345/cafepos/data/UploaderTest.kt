package com.alamiin345.cafepos.data

import com.alamiin345.cafepos.core.OrderLine
import com.alamiin345.cafepos.core.Selection
import com.alamiin345.cafepos.core.catalog
import com.alamiin345.cafepos.core.dhaka
import com.alamiin345.cafepos.core.priceOrder
import com.alamiin345.cafepos.server.CafeApi
import com.alamiin345.cafepos.server.FakeCafeServer
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UploaderTest {
    private val sales = FakeSaleDao()
    private val serverOrders = FakeServerOrders()
    private val server = startServer()
    private val uploader = startApp(server)

    private fun startServer() = FakeCafeServer(FakeTicks(), FakeAnchorStore(), serverOrders, random = NeverFails)

    private fun startApp(server: FakeCafeServer) = Uploader(sales, server) { !server.offline.value }

    private suspend fun sell(quantity: Int): Sale {
        val time = dhaka("2026-11-20T15:30:00")
        val order = priceOrder(listOf(OrderLine(Selection("croissant"), quantity)), catalog, null, time)
        return sales.payCash(order, order.payablePoisha, time)!!
    }

    private val states get() = sales.saved.map { it.upload }

    @Test fun `TC-14 offline sales wait and are uploaded in order when the connection is back`() = runTest {
        server.offline.value = true
        val ids = listOf(1, 2, 3).map { sell(it).id }
        repeat(6) { assertFalse(uploader.uploadAll()) }
        assertTrue(sales.saved.all { it.upload == UploadState.WAITING && it.attempts == 0 })

        server.offline.value = false
        assertTrue(uploader.uploadAll())
        assertEquals(ids, serverOrders.load().map { it.saleId })
        assertEquals(listOf("S-000001", "S-000002", "S-000003"), sales.saved.map { it.serverOrderNo })
        assertTrue(states.all { it == UploadState.SYNCED })
    }

    @Test fun `TC-15 an app closed after the server saved does not create a second order`() = runTest {
        val sale = sell(1)
        val number = server.postOrder(sale)
        assertEquals(UploadState.WAITING, sales.saved.single().upload)

        assertTrue(startApp(startServer()).uploadAll())
        assertEquals(1, serverOrders.load().size)
        assertEquals(number, sales.saved.single().serverOrderNo)
    }

    @Test fun `TC-16 five failures mark the sale failed and Retry uploads it`() = runTest {
        val sale = sell(1)
        server.failUploads.value = true
        repeat(4) {
            assertFalse(uploader.uploadAll())
            assertEquals(UploadState.WAITING, states.single())
        }
        uploader.uploadAll()
        assertEquals(UploadState.FAILED to 5, sales.saved.single().let { it.upload to it.attempts })
        assertEquals(sale.payments, sales.saved.single().payments)

        server.failUploads.value = false
        uploader.uploadAll()
        assertEquals(UploadState.FAILED, states.single())

        sales.retryUpload(sale.id)
        assertTrue(uploader.uploadAll())
        assertEquals(UploadState.SYNCED, states.single())
        assertEquals(1, serverOrders.load().size)
    }

    @Test fun `a later sale cannot overtake one that is still being tried`() = runTest {
        sell(1)
        sell(2)
        server.failUploads.value = true
        uploader.uploadAll()
        assertEquals(listOf(1, 0), sales.saved.map { it.attempts })
    }

    @Test fun `a failed sale does not hold up newer ones`() = runTest {
        sell(1)
        server.failUploads.value = true
        repeat(5) { uploader.uploadAll() }
        server.failUploads.value = false
        val second = sell(2)
        uploader.uploadAll()
        assertEquals(listOf(second.id), serverOrders.load().map { it.saleId })
    }

    @Test fun `a server that never answers counts as a failed try`() = runTest {
        sell(1)
        val silent = object : CafeApi {
            override suspend fun serverTime() = awaitCancellation()
            override suspend fun postOrder(sale: Sale) = awaitCancellation()
        }
        assertFalse(Uploader(sales, silent) { true }.uploadAll())
        assertEquals("Timed out", sales.saved.single().uploadError)
    }
}
