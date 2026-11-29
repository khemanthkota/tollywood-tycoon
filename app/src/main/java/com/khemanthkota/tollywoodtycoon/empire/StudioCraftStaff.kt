package com.khemanthkota.tollywoodtycoon.empire

internal enum class CraftStaffRole(val label: String, val salary: Int, val craft: FilmCraft) {
    WRITING("Story and writing", 4, FilmCraft.WRITING),
    CAMERA("Cinematography", 5, FilmCraft.CINEMATOGRAPHY),
    POSTPRODUCTION("Editing", 5, FilmCraft.EDITING),
    MARKETING("Publicity", 4, FilmCraft.PUBLICITY),
    DIRECTION("Direction", 6, FilmCraft.DIRECTION),
    ACTING("Acting", 6, FilmCraft.ACTING),
    CAMERA_OPERATIONS("Camera operations", 4, FilmCraft.CAMERA_OPERATIONS),
    LIGHTING("Lighting", 4, FilmCraft.LIGHTING),
    ART_DIRECTION("Art direction", 5, FilmCraft.ART_DIRECTION),
    SET_CONSTRUCTION("Set construction", 4, FilmCraft.SET_CONSTRUCTION),
    MAKEUP("Makeup", 3, FilmCraft.MAKEUP),
    COSTUMES("Costumes", 3, FilmCraft.COSTUME),
    HAIR_STYLING("Hair styling", 3, FilmCraft.HAIR_STYLING),
    STUNTS("Stunts", 5, FilmCraft.STUNTS),
    CHOREOGRAPHY("Choreography", 4, FilmCraft.CHOREOGRAPHY),
    MUSIC("Music", 5, FilmCraft.MUSIC),
    SINGING("Singing", 4, FilmCraft.SINGING),
    SOUND_RECORDING("Sound recording", 4, FilmCraft.PRODUCTION_SOUND),
    DUBBING("Dubbing", 4, FilmCraft.DUBBING),
    VISUAL_EFFECTS("Visual effects", 6, FilmCraft.VISUAL_EFFECTS),
    PRACTICAL_EFFECTS("Practical effects", 5, FilmCraft.PRACTICAL_EFFECTS),
    COLOR_GRADING("Color grading", 4, FilmCraft.COLOR_GRADING),
    PRODUCTION_MANAGEMENT("Production management", 5, FilmCraft.PRODUCTION_MANAGEMENT),
    TRANSPORTATION("Transportation", 3, FilmCraft.TRANSPORTATION);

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

internal const val CRAFT_CONTRACT_DAYS = 120

internal data class CraftStaff(
    val specialists: Map<CraftStaffRole, CraftSpecialist> = emptyMap(),
    val contractEnds: Map<CraftStaffRole, Int> = emptyMap(),
) {
    fun contract(role: CraftStaffRole, day: Int, availableLakh: Long): StaffChange? {
        val cost = role.salary * 5
        if (role in specialists || (contractEnds[role] ?: 0) > day || availableLakh < cost) return null
        return StaffChange(this, copy(contractEnds = contractEnds + (role to (day + CRAFT_CONTRACT_DAYS))), cost)
    }

    fun availableFor(stageEnds: Map<CraftStage, Int>): Map<FilmCraft, CraftSpecialist> {
        val covered = contractEnds.filter { (role, end) -> (stageEnds[role.craft.stage] ?: Int.MAX_VALUE) <= end }
        return covered.mapKeys { it.key.craft }.mapValues { CraftSpecialist(skill = 65) } +
            specialists.mapKeys { it.key.craft }
    }

    val salaries get() = specialists.keys.sumOf { it.salary }
    val potentialQualityBonus get() = qualityContribution(specialists.values)

    fun qualityBonus(assignments: Map<FilmCraft, CraftInvestment>): Int =
        qualityContribution(specialists.filterKeys { it.worksOn(assignments) }.values)

    private fun qualityContribution(crew: Collection<CraftSpecialist>): Int {
        val raw = crew.sumOf { it.qualityBonus }
        val extra = (raw - 12).coerceAtLeast(0)
        return raw.coerceAtMost(12) + 6 * extra / (6 + extra)
    }

    private fun CraftStaffRole.worksOn(assignments: Map<FilmCraft, CraftInvestment>): Boolean =
        assignments[craft] == CraftInvestment.IN_HOUSE || assignments[craft] == CraftInvestment.FREELANCE

    fun recruit(role: CraftStaffRole, availableLakh: Long, managerSalaries: Int, day: Int = 0): StaffChange? {
        val payroll = managerSalaries + salaries
        val salaryReserve = BusinessCalendar.employeeCost(payroll + role.salary, false) -
            BusinessCalendar.employeeCost(payroll, false)
        if (role in specialists || (contractEnds[role] ?: 0) > day || availableLakh < role.hiringCost.toLong() + salaryReserve) return null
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
