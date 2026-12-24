package com.devstream.cafepos.core.money

const val POISHA_PER_BDT = 100L

fun percentOf(amountPoisha: Long, percent: Int): Long = divideHalfUp(amountPoisha * percent, 100)

fun roundToWholeBdt(amountPoisha: Long): Long = divideHalfUp(amountPoisha, POISHA_PER_BDT) * POISHA_PER_BDT

private fun divideHalfUp(value: Long, divisor: Long): Long {
    require(value >= 0) { "Money cannot be negative here" }
    return (value + divisor / 2) / divisor
}
