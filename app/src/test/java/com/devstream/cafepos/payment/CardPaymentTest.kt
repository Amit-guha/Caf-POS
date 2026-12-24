package com.devstream.cafepos.payment

import com.devsstream.terminal.LegacyCardTerminal
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CardPaymentTest {
    private val terminal = LegacyCardTerminal()
    private val payment = CardPayment(terminal)

    @Test fun `normal amount is approved`() = runBlocking {
        assertEquals(CardResult.Approved, payment.charge(600_00, "ref"))
    }

    @Test fun `TC-11 tail 13 is declined`() = runBlocking {
        assertEquals(CardResult.Declined("INSUFFICIENT_FUNDS"), payment.charge(1_013_00, "ref"))
    }

    @Test fun `TC-12 lost callback is approved after 15 seconds with one attempt`() = runTest {
        assertEquals(CardResult.Approved, payment.charge(1_077_00, "ref"))
        assertEquals(15_000, currentTime)
        assertEquals(1, terminal.attempts("ref"))
    }

    @Test fun `TC-13 double callback gives one result`() = runBlocking {
        val results = mutableListOf<CardResult>()
        launch { results += payment.charge(1_055_00, "ref") }
        delay(3_500)
        assertEquals(listOf<CardResult>(CardResult.Approved), results)
        assertEquals(1, terminal.attempts("ref"))
    }

    @Test fun `cancelled payment is not charged again`() = runBlocking {
        val job = launch { payment.charge(600_00, "ref") }
        delay(200)
        job.cancel()
        assertEquals(CardResult.Approved, payment.charge(600_00, "ref"))
        assertEquals(1, terminal.attempts("ref"))
    }

    @Test fun `simultaneous calls with one ref charge once`() = runBlocking {
        val refs = List(2_000) { "ref-$it" }
        val jobs = launch(Dispatchers.IO) {
            refs.forEach { ref -> repeat(2) { launch { payment.charge(600_00, ref) } } }
        }
        delay(1_500)
        jobs.cancelAndJoin()
        assertEquals(emptyList<String>(), refs.filter { terminal.attempts(it) != 1 })
    }

    @Test fun `no callback and no status is unknown`() = runTest {
        val silent = mockk<LegacyCardTerminal>(relaxUnitFun = true)
        every { silent.queryStatus(any()) } returns "NOT_FOUND"
        assertEquals(CardResult.Unknown, CardPayment(silent).charge(600_00, "ref"))
    }
}
