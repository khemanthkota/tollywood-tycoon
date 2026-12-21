package com.khemanthkota.tollywoodtycoon.empire

import kotlin.math.roundToLong

data class FilmFinancialSnapshot(val title: String, val gross: Int, val rights: Int, val revenue: Int,
                                 val cost: Int, val actualReleaseDay: Int, val ottSold: Boolean,
                                 val prepaidStoryRights: Int = 0)

data class FilmProfitAndLoss(
    val theatricalGross: Long,
    val studioBoxOfficeShare: Long,
    val recognizedRights: Long,
    val productionCost: Long,
    val outstandingRights: Long?,
    val prepaidStoryRights: Long = 0,
) {
    val recognizedRevenue: Long get() = studioBoxOfficeShare + recognizedRights
    val recognizedProfit: Long get() = recognizedRevenue - productionCost
    val fullCost: Long get() = productionCost + prepaidStoryRights
    val profitAfterRights: Long get() = recognizedRevenue - fullCost
    val roiAfterRightsPercent: Long?
        get() = if (fullCost > 0) (profitAfterRights * 100.0 / fullCost).roundToLong() else null
    val roiPercent: Long?
        get() = if (productionCost > 0) (recognizedProfit * 100.0 / productionCost).roundToLong() else null
    val collectedRevenue: Long? get() = outstandingRights?.let { recognizedRevenue - it }
    val collectedNet: Long? get() = collectedRevenue?.minus(productionCost)

    companion object {
        fun summarize(history: List<FilmFinancialSnapshot>, pendingPayments: List<StreamingPayment>): List<FilmProfitAndLoss> {
            val byTitle = history.indices.groupBy { history[it].title }
            val outstanding = LongArray(history.size)
            val ambiguous = BooleanArray(history.size)

            // Existing streaming records identify a film by title. Keep overlapping candidates
            // unresolved so one receivable cannot reduce cash collected on more than one film.
            for (payment in pendingPayments) {
                if (payment.amount == 0) continue
                val candidates = byTitle[payment.film].orEmpty().filter { index ->
                    val film = history[index]
                    film.ottSold && film.actualReleaseDay <= payment.dueDay && film.rights >= payment.amount
                }
                val index = candidates.singleOrNull()
                if (index == null) {
                    candidates.forEach { ambiguous[it] = true }
                } else {
                    outstanding[index] += payment.amount.toLong()
                }
            }

            return history.mapIndexed { index, film ->
                val pending = outstanding[index].takeUnless { ambiguous[index] || it > film.rights }
                FilmProfitAndLoss(
                    theatricalGross = film.gross.toLong(),
                    studioBoxOfficeShare = film.revenue.toLong() - film.rights,
                    recognizedRights = film.rights.toLong(),
                    productionCost = film.cost.toLong(),
                    outstandingRights = pending,
                    prepaidStoryRights = film.prepaidStoryRights.toLong(),
                )
            }
        }
    }
}

fun FilmProfitAndLoss.additionalGrossToBreakEven(sharePercent: Int?): Long? {
    if (profitAfterRights >= 0) return 0
    if (sharePercent != null && sharePercent > 0) {
        return (-profitAfterRights * 100 + sharePercent - 1) / sharePercent
    }
    if (studioBoxOfficeShare <= 0 || theatricalGross <= 0) return null
    // Old saves retain the actual gross and studio receipts, so this is an estimate.
    return (-profitAfterRights * theatricalGross + studioBoxOfficeShare - 1) / studioBoxOfficeShare
}
