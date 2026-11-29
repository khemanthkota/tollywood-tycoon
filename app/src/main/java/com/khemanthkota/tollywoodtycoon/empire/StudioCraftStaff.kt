package com.khemanthkota.tollywoodtycoon.empire

internal enum class CraftStaffRole(val label: String, val salary: Int, val craft: FilmCraft) {
    WRITING("Story and writing", 4, FilmCraft.WRITING),
    CAMERA("Camera and lighting", 5, FilmCraft.CINEMATOGRAPHY),
    POSTPRODUCTION("Editing and sound", 5, FilmCraft.EDITING),
    MARKETING("Marketing and release", 4, FilmCraft.PUBLICITY);

    val hiringCost get() = salary * 5
    val trainingCost get() = salary * 3
}

internal data class CraftSpecialist(val skill: Int = 55, val filmCredits: Int = 0) {
    init { require(skill in 55..MAX_SKILL && filmCredits >= 0) }

    val qualityBonus get() = when {
        skill >= 80 -> 3
        skill >= 65 -> 2
        else -> 1
    }

    fun completeFilm(): CraftSpecialist {
        if (filmCredits == Int.MAX_VALUE) return this
        val credits = filmCredits + 1
        return copy(
            filmCredits = credits,
            skill = if (credits % 3 == 0) (skill + 3).coerceAtMost(MAX_SKILL) else skill
        )
    }

    companion object {
        const val MAX_SKILL = 85
    }
}

internal data class CraftStaff(val specialists: Map<CraftStaffRole, CraftSpecialist> = emptyMap()) {
    val salaries get() = specialists.keys.sumOf { it.salary }
    val potentialQualityBonus get() = specialists.values.sumOf { it.qualityBonus }

    fun qualityBonus(assignments: Map<FilmCraft, CraftInvestment>): Int =
        specialists.filterKeys { it.worksOn(assignments) }.values.sumOf { it.qualityBonus }

    private fun CraftStaffRole.worksOn(assignments: Map<FilmCraft, CraftInvestment>): Boolean =
        assignments[craft] == CraftInvestment.IN_HOUSE || assignments[craft] == CraftInvestment.FREELANCE

    fun recruit(role: CraftStaffRole, availableLakh: Long, managerSalaries: Int): StaffChange? {
        val payroll = managerSalaries + salaries
        val salaryReserve = BusinessCalendar.employeeCost(payroll + role.salary, false) -
            BusinessCalendar.employeeCost(payroll, false)
        if (role in specialists || availableLakh < role.hiringCost.toLong() + salaryReserve) return null
        return StaffChange(this, copy(specialists = specialists + (role to CraftSpecialist())), role.hiringCost, salaryReserve)
    }

    fun train(role: CraftStaffRole, availableLakh: Long): StaffChange? {
        val specialist = specialists[role] ?: return null
        if (specialist.skill >= CraftSpecialist.MAX_SKILL || availableLakh < role.trainingCost) return null
        val trained = specialist.copy(skill = (specialist.skill + 5).coerceAtMost(CraftSpecialist.MAX_SKILL))
        return StaffChange(this, copy(specialists = specialists + (role to trained)), role.trainingCost)
    }

    fun dismiss(role: CraftStaffRole): StaffChange =
        StaffChange(this, copy(specialists = specialists - role), 0)

    fun completeFilm(assignments: Map<FilmCraft, CraftInvestment>): CraftStaff =
        copy(specialists = specialists.mapValues { (role, specialist) ->
            if (role.worksOn(assignments)) specialist.completeFilm() else specialist
        })
}

internal data class StaffChange(val previous: CraftStaff, val staff: CraftStaff, val cost: Int, val addedPayrollReserve: Int = 0)

internal fun Save.applyStaffChange(change: StaffChange): Save? {
    if (pending != null || slots.movies.isNotEmpty() || craftStaff != change.previous) return null
    if (change.cost > 0) {
        val payroll = BusinessCalendar.employeeCost(managers.sumOf { it.salary } + craftStaff.salaries, false)
        val loanReserve = (career.cash.toLong() - FinanceLedger(career.cash, loans, overdue).month().cash).coerceAtLeast(0L)
        if (career.cash.toLong() - payroll - loanReserve < change.cost.toLong() + change.addedPayrollReserve) return null
    }
    return copy(
        craftStaff = change.staff,
        career = career.copy(cash = career.cash - change.cost),
        accounts = accounts.record(-change.cost.toLong())
    )
}
