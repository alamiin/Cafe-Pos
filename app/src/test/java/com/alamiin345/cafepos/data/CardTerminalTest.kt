package com.alamiin345.cafepos.data

import com.devsstream.terminal.LegacyCardTerminal
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CardTerminalTest {
    private val sdk = LegacyCardTerminal()
    private val client = LegacyCardTerminalClient(sdk)

    @Test fun `TC-11 a decline is passed on with its reason`() = runBlocking {
        assertEquals(CardResult(CardState.DECLINED, reason = "INSUFFICIENT_FUNDS"), client.charge(61_300, "A"))
    }

    @Test fun `TC-12 a lost callback is settled by asking after 15 seconds, without a second charge`() = runTest {
        assertEquals(CardState.APPROVED, client.charge(67_700, "A").state)
        assertEquals(15_000L, currentTime)
        assertEquals(1, sdk.attempts("A"))
    }

    @Test fun `TC-13 a second callback is ignored`() = runBlocking {
        assertEquals(CardState.APPROVED, client.charge(65_500, "A").state)
        Thread.sleep(1_300)
        assertEquals(1, sdk.attempts("A"))
    }

    @Test fun `a reference the terminal does not know is not treated as unpaid`() {
        assertEquals(CardState.UNKNOWN, client.check("missing").state)
    }
}
