package com.devstream.cafepos.core.model

import java.time.Instant
import java.time.LocalTime

sealed interface Promotion {
    val id: String

    data class CheapestFree(
        override val id: String,
        val category: Category,
        val groupSize: Int,
    ) : Promotion {
        init {
            require(groupSize > 0) { "groupSize must be positive" }
        }
    }

    data class HappyHour(
        override val id: String,
        val category: Category,
        val percent: Int,
        val from: LocalTime,
        val until: LocalTime,
    ) : Promotion

    data class SpendAndSave(
        override val id: String,
        val minSubtotalPoisha: Long,
        val amountOffPoisha: Long,
    ) : Promotion

    data class Coupon(
        override val id: String,
        val code: String,
        val percent: Int,
        val capPoisha: Long,
        val expiresAt: Instant,
    ) : Promotion
}
