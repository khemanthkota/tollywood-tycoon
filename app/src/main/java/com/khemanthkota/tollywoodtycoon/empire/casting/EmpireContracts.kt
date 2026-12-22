package com.khemanthkota.tollywoodtycoon.empire

internal fun Save.signMultiFilmAgreement(talent: Talent, id: String): Save? {
    if (career.completed < 5 || pending != null || slots.movies.isNotEmpty()) return null
    if (talent !in generationalRoster().performers || !talentRoster.isAvailable(talent, career.completed)) return null
    if (id.isBlank() || contracts.any { it.id == id ||
            (it.talent == talent.name && it.remainingFilms > 0 && it.expiresDay > gameDay) }) return null
    val signingFee = talent.fee / 2
    val reserves = productionReserves()
    if (reserves.cash.toLong() - reserves.payroll < signingFee) return null
    val agreement = TalentContract(id, talent.name, "player", ContractType.MULTI_FILM, 3,
        talent.fee * 80 / 100, signingFee, expiresDay = gameDay + 360)
    val ledger = ContractLedger(mapOf("player" to career.cash), contracts).sign(agreement, gameDay)
    return copy(career = career.copy(cash = ledger.cash.getValue("player")), contracts = ledger.contracts)
}

internal enum class TalentAgreementState(val label: String) {
    ACTIVE("Active"), EXPIRED("Expired"), COMPLETED("Completed")
}

internal fun TalentContract.agreementState(day: Int): TalentAgreementState = when {
    remainingFilms <= 0 -> TalentAgreementState.COMPLETED
    expiresDay <= day -> TalentAgreementState.EXPIRED
    else -> TalentAgreementState.ACTIVE
}
