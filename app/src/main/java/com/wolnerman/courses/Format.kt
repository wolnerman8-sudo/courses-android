package com.wolnerman.courses

import java.util.Locale

fun euro(amount: Double): String {
    val s = if (amount % 1.0 == 0.0) amount.toLong().toString()
    else String.format(Locale.FRANCE, "%.2f", amount)
    return "$s €"
}

fun fmtQty(q: Double): String =
    if (q % 1.0 == 0.0) q.toLong().toString() else String.format(Locale.FRANCE, "%.2f", q).trimEnd('0').trimEnd(',')

fun fmtUnitPrice(u: CompareLogic.UnitPrice): String = "${euro(u.per)} / ${u.unit}"
