package com.devstream.cafepos.core

import com.devstream.cafepos.core.money.percentOf
import com.devstream.cafepos.core.money.roundToWholeBdt
import org.junit.Assert.assertEquals
import org.junit.Test

class MoneyTest {
    @Test fun `percentages round half-up to a poisha`() {
        assertEquals(0, percentOf(9, 5)) // 0.45
        assertEquals(1, percentOf(10, 5)) // 0.50
        assertEquals(1, percentOf(29, 5)) // 1.45
        assertEquals(2, percentOf(30, 5)) // 1.50
    }

    @Test fun `payable rounds half-up to whole BDT`() {
        assertEquals(10_00, roundToWholeBdt(10_49))
        assertEquals(11_00, roundToWholeBdt(10_50))
        assertEquals(11_00, roundToWholeBdt(11_00))
    }
}
