package com.khemanthkota.tollywoodtycoon.empire

/** Proportional screen allocation, independent of Android and career saves. */
object ScreenAllocation {
    fun allocate(requests: Map<Int, Int>, available: Int): Map<Int, Int> {
        require(available >= 0 && requests.values.all { it >= 0 })
        val total = requests.values.sumOf { it.toLong() }
        if (total <= available) return requests
        val weighted = requests.mapValues { (_, request) -> request.toLong() * available }
        val allocated = weighted.mapValues { (_, weight) -> (weight / total).toInt() }.toMutableMap()
        val spare = available - allocated.values.sum()
        // Use the largest fractional shares first, breaking equal shares in film-history order.
        weighted.entries.sortedWith(compareByDescending<Map.Entry<Int, Long>> { it.value % total }.thenBy { it.key })
            .take(spare).forEach { (index, _) -> allocated[index] = allocated.getValue(index) + 1 }
        return allocated
    }
}
