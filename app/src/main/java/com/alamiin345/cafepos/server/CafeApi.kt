package com.alamiin345.cafepos.server

import com.alamiin345.cafepos.data.Sale
import java.time.Instant

interface CafeApi {
    suspend fun serverTime(): Instant

    suspend fun postOrder(sale: Sale): String
}
