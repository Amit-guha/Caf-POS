package com.devstream.cafepos.core

import com.devstream.cafepos.core.model.Catalog
import com.devstream.cafepos.core.model.OrderLine
import com.devstream.cafepos.core.model.Promotion
import com.devstream.cafepos.core.model.Selection
import com.devstream.cafepos.core.pricing.CouponStatus
import com.devstream.cafepos.core.pricing.OrderDiscount
import com.devstream.cafepos.core.pricing.PriceBreakdown
import com.devstream.cafepos.core.pricing.priceOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.Instant

class PriceOrderTest {

    private fun line(productId: String, quantity: Int, sizeId: String? = null, vararg options: Pair<String, Int>) =
        OrderLine(productId, Selection(sizeId, mapOf(*options)), quantity)

    private fun x(quantity: Int) = line("latte", quantity, "large", "oat" to 1, "extra-shot" to 1, "vanilla" to 1)
    private val y = line("americano", 1, "regular", "extra-shot" to 2, "caramel" to 1)
    private val z = line("iced-tea", 1, "large", "vanilla" to 1)

    /** The order used by TC-06 to TC-08. */
    private val sampleOrder = listOf(x(2), line("croissant", 2), line("brownie", 2))

    /** [time] is shop time, for example 2026-11-20T15:30:00. */
    private fun price(
        lines: List<OrderLine>,
        time: String = "2026-11-20T12:00:00",
        coupon: String? = null,
        catalog: Catalog = testCatalog,
    ): PriceBreakdown = priceOrder(lines, catalog, coupon, Instant.parse("$time+06:00"))

    @Test fun `TC-05 unit prices of X, Y and Z`() {
        assertEquals(listOf(410_00L, 310_00L, 180_00L), price(listOf(x(1), y, z)).lines.map { it.unitPrice })
    }

    @Test fun `TC-06 happy hour with coupon is 1094`() {
        val result = price(sampleOrder, "2026-11-20T15:30:00", "DEVS10")
        assertEquals(listOf(820_00L, 300_00L, 240_00L), result.lines.map { it.lineTotal })
        assertEquals(120_00, result.bundleDiscount)
        assertEquals(82_00, result.happyHourDiscount)
        assertEquals(1_158_00, result.subtotal)
        assertEquals(OrderDiscount("C1", 115_80), result.orderDiscount)
        assertEquals(CouponStatus.VALID, result.couponStatus)
        assertEquals(52_11, result.vat)
        assertEquals(1_094_00, result.payable)
    }

    @Test fun `TC-07 same order at 17-00-00 is 1176`() {
        val result = price(sampleOrder, "2026-11-20T17:00:00", "DEVS10")
        assertEquals(0, result.happyHourDiscount)
        assertEquals(1_240_00, result.subtotal)
        assertEquals(OrderDiscount("C1", 120_00), result.orderDiscount)
        assertEquals(56_00, result.vat)
        assertEquals(1_176_00, result.payable)
    }

    @Test fun `TC-08 expired coupon is 1132`() {
        val result = price(sampleOrder, "2026-12-01T15:30:00", "DEVS10")
        assertEquals(CouponStatus.EXPIRED, result.couponStatus)
        assertEquals(OrderDiscount("T1", 80_00), result.orderDiscount)
        assertEquals(53_90, result.vat)
        assertEquals(1_132_00, result.payable)
    }

    @Test fun `happy hour includes 15-00-00 and ends before 17-00-00`() {
        fun discountAt(time: String) = price(listOf(x(1)), "2026-11-20T$time").happyHourDiscount
        assertEquals(0, discountAt("14:59:59"))
        assertEquals(41_00, discountAt("15:00:00"))
        assertEquals(41_00, discountAt("16:59:59"))
        assertEquals(0, discountAt("17:00:00"))
    }

    @Test fun `coupon is valid until the last second of November`() {
        fun statusAt(time: String) = price(sampleOrder, time, "DEVS10").couponStatus
        assertEquals(CouponStatus.VALID, statusAt("2026-11-30T23:59:59"))
        assertEquals(CouponStatus.EXPIRED, statusAt("2026-12-01T00:00:00"))
    }

    @Test fun `bakery free units are counted across lines`() {
        fun discount(vararg lines: OrderLine) = price(lines.toList()).bundleDiscount
        assertEquals(0, discount(line("croissant", 2)))
        assertEquals(120_00, discount(line("croissant", 2), line("brownie", 1)))
        assertEquals(120_00, discount(line("croissant", 2), line("brownie", 3)))
        assertEquals(270_00, discount(line("croissant", 5), line("brownie", 1)))
    }

    @Test fun `spend and save starts at exactly 1000`() {
        val sandwiches = line("chicken-sandwich", 2) // 640
        val at1000 = listOf(sandwiches, line("americano", 2)) // + 360
        assertEquals(OrderDiscount("T1", 80_00), price(at1000).orderDiscount)
        val at940 = listOf(sandwiches, line("croissant", 2)) // + 300
        assertEquals(null, price(at940).orderDiscount)
    }

    @Test fun `T1 wins a tie with the coupon`() {
        val equalAmounts = testCatalog.copy(
            promotions = testCatalog.promotions.map {
                if (it is Promotion.Coupon) it.copy(capPoisha = 80_00) else it
            }.reversed(),
        )
        val result = price(sampleOrder, coupon = "DEVS10", catalog = equalAmounts)
        assertEquals(OrderDiscount("T1", 80_00), result.orderDiscount)
        assertEquals(CouponStatus.VALID, result.couponStatus)
    }

    @Test fun `an unknown coupon gives no coupon discount`() {
        val result = price(listOf(x(1)), coupon = "NOPE")
        assertEquals(CouponStatus.UNKNOWN, result.couponStatus)
        assertEquals(null, result.orderDiscount)
    }

    @Test fun `prices follow the catalog`() {
        val version2 = testCatalog.copy(
            version = 2,
            products = testCatalog.products.map { if (it.id == "latte") it.copy(basePoisha = 240_00) else it },
        )
        assertEquals(430_00, price(listOf(x(1)), catalog = version2).lines.single().unitPrice)
    }

    @Test fun `an empty order costs nothing`() {
        assertEquals(0, price(emptyList(), coupon = "DEVS10").payable)
    }

    @Test fun `an unknown product is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { price(listOf(line("pizza", 1))) }
    }
}
