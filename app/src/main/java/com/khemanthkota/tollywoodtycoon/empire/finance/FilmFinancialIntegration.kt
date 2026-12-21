package com.khemanthkota.tollywoodtycoon.empire

internal fun FilmProfitAndLoss.Companion.forHistory(history: List<FilmResult>, pendingPayments: List<StreamingPayment>): List<FilmProfitAndLoss> =
    summarize(history.map { film ->
        FilmFinancialSnapshot(film.title, film.gross, film.rights, film.revenue, film.cost,
            film.actualReleaseDay, film.ottSold, film.performance?.prepaidStoryRights ?: 0)
    }, pendingPayments)
