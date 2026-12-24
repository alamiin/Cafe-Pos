package com.alamiin345.cafepos.data

import com.alamiin345.cafepos.server.CafeApi
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds

const val MAX_ATTEMPTS = 5

fun interface Connection {
    fun isOnline(): Boolean
}

@Singleton
class Uploader @Inject constructor(private val sales: SaleDao, private val api: CafeApi, private val connection: Connection) {
    private val mutex = Mutex()

    suspend fun uploadAll(): Boolean = mutex.withLock { uploadWaiting() }

    private suspend fun uploadWaiting(): Boolean {
        while (true) {
            val sale = sales.nextToUpload() ?: return true
            if (!connection.isOnline()) return false
            try {
                val number = withTimeoutOrNull(15.seconds) { api.postOrder(sale) } ?: throw IOException("Timed out")
                sales.saveUpload(sale.id, UploadState.SYNCED, sale.attempts, error = null, serverOrderNo = number)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!connection.isOnline()) return false
                val attempts = sale.attempts + 1
                val state = if (attempts < MAX_ATTEMPTS) UploadState.WAITING else UploadState.FAILED
                sales.saveUpload(sale.id, state, attempts, e.message ?: "Unknown error", serverOrderNo = null)
                if (state == UploadState.WAITING) return false
            }
        }
    }
}
