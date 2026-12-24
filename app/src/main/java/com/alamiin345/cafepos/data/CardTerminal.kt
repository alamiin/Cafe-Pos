package com.alamiin345.cafepos.data

import com.devsstream.terminal.LegacyCardTerminal
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

data class CardResult(val state: CardState, val authCode: String? = null, val reason: String? = null)

interface CardTerminal {
    suspend fun charge(amountPoisha: Long, ref: String): CardResult

    fun check(ref: String): CardResult
}

class LegacyCardTerminalClient(private val sdk: LegacyCardTerminal) : CardTerminal {
    override suspend fun charge(amountPoisha: Long, ref: String): CardResult {
        val answer = CompletableDeferred<CardResult>()
        try {
            sdk.charge(amountPoisha, ref, object : LegacyCardTerminal.Callback {
                override fun onApproved(authCode: String?) {
                    answer.complete(CardResult(CardState.APPROVED, authCode = authCode))
                }

                override fun onDeclined(reason: String?) {
                    answer.complete(CardResult(CardState.DECLINED, reason = reason))
                }
            })
        } catch (_: Exception) {
            return check(ref)
        }
        return withTimeoutOrNull(15.seconds) { answer.await() } ?: check(ref)
    }

    override fun check(ref: String): CardResult = when (sdk.queryStatus(ref)) {
        "APPROVED" -> CardResult(CardState.APPROVED)
        "DECLINED" -> CardResult(CardState.DECLINED)
        else -> CardResult(CardState.UNKNOWN)
    }
}
