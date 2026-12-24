package com.alamiin345.cafepos.core

import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyTest {
    @Test fun `percent rounds half up to the poisha`() {
        assertEquals(4703, Money.percent(94050, 500))
        assertEquals(1, Money.percent(5, 1000))
        assertEquals(0, Money.percent(4, 1000))
    }

    @Test fun `payable rounds half up to whole BDT`() {
        assertEquals(109400, Money.roundToWholeBdt(109431))
        assertEquals(34700, Money.roundToWholeBdt(34650))
        assertEquals(34600, Money.roundToWholeBdt(34649))
    }

    @Test fun `format groups thousands`() {
        assertEquals("1,094.31", Money.format(109431))
        assertEquals("0.05", Money.format(5))
        assertEquals("-1,234,567.00", Money.format(-123456700))
    }
}
