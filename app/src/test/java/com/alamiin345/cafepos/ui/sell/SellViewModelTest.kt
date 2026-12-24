package com.alamiin345.cafepos.ui.sell

import com.alamiin345.cafepos.core.catalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class SellViewModelTest {
    private val sell = SellViewModel(Clock.fixed(Instant.parse("2026-11-20T03:00:00Z"), ZoneOffset.UTC))

    private fun pick(id: String) = sell.pick(catalog.product(id)!!)

    @Test fun `three croissants are one line and one is free`() {
        repeat(3) { pick("croissant") }
        assertEquals(3, sell.state.value.lines.single().quantity)
        assertEquals(31_500L, sell.state.value.quote?.payablePoisha)
    }

    @Test fun `a drink is not added before its size is chosen`() {
        pick("latte")
        assertEquals(0, sell.state.value.lines.size)
        assertNull(sell.state.value.quote)
    }
}
