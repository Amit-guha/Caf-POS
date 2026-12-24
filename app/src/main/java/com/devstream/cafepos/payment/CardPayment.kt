package com.devstream.cafepos.payment

import com.devsstream.terminal.LegacyCardTerminal
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

sealed interface CardResult {
    data object Approved : CardResult
    data class Declined(val reason: String) : CardResult
    data object Unknown : CardResult
}

@Singleton
class CardPayment @Inject constructor(private val terminal: LegacyCardTerminal) {

    suspend fun charge(amountPoisha: Long, ref: String): CardResult {
        val result = CompletableDeferred<CardResult>()
        val callback = object : LegacyCardTerminal.Callback {
            override fun onApproved(authCode: String) {
                result.complete(CardResult.Approved)
            }

            override fun onDeclined(reason: String) {
                result.complete(CardResult.Declined(reason))
            }
        }
        synchronized(terminal) {
            if (terminal.queryStatus(ref) != "NOT_FOUND") return check(ref)
            terminal.charge(amountPoisha, ref, callback)
        }
        return withTimeoutOrNull(15_000) { result.await() } ?: check(ref)
    }

    fun check(ref: String): CardResult = when (terminal.queryStatus(ref)) {
        "APPROVED" -> CardResult.Approved
        "DECLINED" -> CardResult.Declined("DECLINED")
        else -> CardResult.Unknown
    }
}
