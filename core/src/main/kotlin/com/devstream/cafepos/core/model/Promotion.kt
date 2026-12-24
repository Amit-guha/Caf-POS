package com.devstream.cafepos.core.model

import java.time.Instant
import java.time.LocalTime

/** The kinds of promotion the engine understands. All numbers come from the catalog. */
sealed interface Promotion {
    val id: String

    /** For every [groupSize] units of [category] in the order, the cheapest unit is free. */
    data class CheapestFree(
        override val id: String,
        val category: Category,
        val groupSize: Int,
    ) : Promotion {
        init {
            require(groupSize > 0) { "groupSize must be positive" }
        }
    }

    /** [percent] off each [category] line, [from] inclusive to [until] exclusive, in shop time. */
    data class HappyHour(
        override val id: String,
        val category: Category,
        val percent: Int,
        val from: LocalTime,
        val until: LocalTime,
    ) : Promotion

    /** A fixed amount off when the subtotal reaches [minSubtotalPoisha]. */
    data class SpendAndSave(
        override val id: String,
        val minSubtotalPoisha: Long,
        val amountOffPoisha: Long,
    ) : Promotion

    /** [percent] of the subtotal, at most [capPoisha], valid only before [expiresAt]. */
    data class Coupon(
        override val id: String,
        val code: String,
        val percent: Int,
        val capPoisha: Long,
        val expiresAt: Instant,
    ) : Promotion
}
