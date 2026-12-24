package com.devstream.cafepos.core.pricing

import com.devstream.cafepos.core.model.Catalog
import com.devstream.cafepos.core.model.OrderLine
import com.devstream.cafepos.core.model.Product
import com.devstream.cafepos.core.model.Promotion
import com.devstream.cafepos.core.money.percentOf
import com.devstream.cafepos.core.money.roundToWholeBdt
import java.time.Instant
import java.time.ZoneId

/** Happy hour and the business day follow the shop's time zone, not the phone's. */
val SHOP_ZONE: ZoneId = ZoneId.of("Asia/Dhaka")

/** All amounts are in poisha. Discounts are positive numbers that were taken off. */
data class PriceBreakdown(
    val lines: List<PricedLine>,
    val bundleDiscount: Long,
    val happyHourDiscount: Long,
    val subtotal: Long,
    val orderDiscount: OrderDiscount?,
    val couponStatus: CouponStatus,
    val vat: Long,
    val payable: Long,
)

data class PricedLine(val line: OrderLine, val unitPrice: Long, val lineTotal: Long)

/** [promotionId] says which promotion won, for example T1 or C1. */
data class OrderDiscount(val promotionId: String, val amount: Long)

/** VALID means the code was accepted. A larger T1 can still win over it. */
enum class CouponStatus { NONE, VALID, EXPIRED, UNKNOWN }

/**
 * Pure: same input, same output. [serverTime] is passed in and never read from a clock.
 * The lines must already have passed validate(); an id that is not in the catalog throws.
 */
fun priceOrder(
    lines: List<OrderLine>,
    catalog: Catalog,
    coupon: String?,
    serverTime: Instant,
): PriceBreakdown {
    // Step 1: unit prices and line totals.
    val items = lines.map { line ->
        val product = catalog.products.find { it.id == line.productId }
            ?: throw IllegalArgumentException("Unknown product ${line.productId}")
        val unitPrice = unitPrice(line, product, catalog)
        Item(product, PricedLine(line, unitPrice, unitPrice * line.quantity))
    }

    // Steps 2 to 4: P1, P2 and the subtotal.
    val bundleDiscount = catalog.promotions.filterIsInstance<Promotion.CheapestFree>()
        .sumOf { cheapestFree(items, it) }
    val happyHourDiscount = catalog.promotions.filterIsInstance<Promotion.HappyHour>()
        .sumOf { happyHour(items, it, serverTime) }
    val subtotal = items.sumOf { it.priced.lineTotal } - bundleDiscount - happyHourDiscount

    // Step 5: only the larger order discount applies.
    val couponPromotion = findCoupon(coupon, catalog)
    val couponStatus = when {
        coupon.isNullOrBlank() -> CouponStatus.NONE
        couponPromotion == null -> CouponStatus.UNKNOWN
        serverTime >= couponPromotion.expiresAt -> CouponStatus.EXPIRED
        else -> CouponStatus.VALID
    }
    val orderDiscount = bestOrderDiscount(
        subtotal,
        catalog,
        couponPromotion.takeIf { couponStatus == CouponStatus.VALID },
    )

    // Step 6: VAT, then the only rounding to whole BDT.
    val discounted = subtotal - (orderDiscount?.amount ?: 0)
    val vat = percentOf(discounted, catalog.vatPercent)

    return PriceBreakdown(
        lines = items.map { it.priced },
        bundleDiscount = bundleDiscount,
        happyHourDiscount = happyHourDiscount,
        subtotal = subtotal,
        orderDiscount = orderDiscount,
        couponStatus = couponStatus,
        vat = vat,
        payable = roundToWholeBdt(discounted + vat),
    )
}

private class Item(val product: Product, val priced: PricedLine)

private fun unitPrice(line: OrderLine, product: Product, catalog: Catalog): Long {
    val sizeExtra = line.selection.sizeId?.let { sizeId ->
        product.sizes.find { it.id == sizeId }?.extraPoisha
            ?: throw IllegalArgumentException("Unknown size $sizeId for ${product.id}")
    } ?: 0

    val offered = catalog.groups.filter { it.id in product.groupIds }
        .flatMap { it.options }
        .associateBy { it.id }
    val optionsTotal = line.selection.options.filterValues { it > 0 }.entries.sumOf { (optionId, quantity) ->
        val option = offered[optionId]
            ?: throw IllegalArgumentException("Unknown option $optionId for ${product.id}")
        option.pricePoisha * quantity
    }

    return product.basePoisha + sizeExtra + optionsTotal
}

/** Looks at single units across the whole order, so the free ones can come from any line. */
private fun cheapestFree(items: List<Item>, promotion: Promotion.CheapestFree): Long {
    val unitPrices = items.filter { it.product.category == promotion.category }
        .flatMap { item -> List(item.priced.line.quantity) { item.priced.unitPrice } }
    return unitPrices.sorted().take(unitPrices.size / promotion.groupSize).sum()
}

/** Rounds per line, because the rule is "10% off every line total". */
private fun happyHour(items: List<Item>, promotion: Promotion.HappyHour, serverTime: Instant): Long {
    val shopTime = serverTime.atZone(SHOP_ZONE).toLocalTime()
    if (shopTime < promotion.from || shopTime >= promotion.until) return 0
    return items.filter { it.product.category == promotion.category }
        .sumOf { percentOf(it.priced.lineTotal, promotion.percent) }
}

private fun findCoupon(code: String?, catalog: Catalog): Promotion.Coupon? =
    catalog.promotions.filterIsInstance<Promotion.Coupon>()
        .find { it.code.equals(code?.trim(), ignoreCase = true) }

private fun bestOrderDiscount(subtotal: Long, catalog: Catalog, coupon: Promotion.Coupon?): OrderDiscount? {
    val spendAndSave = catalog.promotions.filterIsInstance<Promotion.SpendAndSave>()
        .filter { subtotal >= it.minSubtotalPoisha }
        .map { OrderDiscount(it.id, minOf(it.amountOffPoisha, subtotal)) }
    val fromCoupon = coupon?.let { OrderDiscount(it.id, minOf(percentOf(subtotal, it.percent), it.capPoisha)) }

    // On a tie maxByOrNull keeps the first one, so T1 has to come before the coupon.
    return (spendAndSave + listOfNotNull(fromCoupon))
        .filter { it.amount > 0 }
        .maxByOrNull { it.amount }
}
