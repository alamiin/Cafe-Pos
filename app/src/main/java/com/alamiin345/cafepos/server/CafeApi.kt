package com.alamiin345.cafepos.server

import java.time.Instant

interface CafeApi {
    suspend fun serverTime(): Instant
}
