package com.khemanthkota.tollywoodtycoon.empire

internal const val MANAGER_HIRE_COST = 20

internal fun Save.canChangeManagers(): Boolean =
    career.completed >= 5 && pending == null && slots.movies.isEmpty()

private fun newManager(department: Department) =
    StudioManager(department.name, department, 75, 80, 5)

/** Reserve the extra next-month bills as well as the one-time recruitment fee. */
internal fun Save.managerHiringReserve(department: Department): Long {
    val revised = copy(managers = managers + newManager(department))
    return (revised.studioCashPlan().bills - studioCashPlan().bills).coerceAtLeast(0)
}

internal fun Save.hireManager(department: Department): Save? {
    if (!canChangeManagers() || managers.any { it.department == department }) return null
    if (studioCashPlan().spendable < MANAGER_HIRE_COST + managerHiringReserve(department)) return null
    return copy(career = career.copy(cash = career.cash - MANAGER_HIRE_COST),
        managers = managers + newManager(department))
}

internal fun Save.trainManager(id: String): Save? {
    if (!canChangeManagers()) return null
    val manager = managers.firstOrNull { it.id == id } ?: return null
    val cost = manager.salary.toLong() * 2
    if (cost > Int.MAX_VALUE || studioCashPlan().spendable < cost) return null
    val (trained, cash) = EmpireManagers.train(manager, career.cash)
    return copy(career = career.copy(cash = cash), managers = managers.map { if (it.id == id) trained else it })
}

internal fun Save.dismissManager(id: String): Save? {
    if (!canChangeManagers() || managers.none { it.id == id }) return null
    return copy(managers = managers.filterNot { it.id == id })
}
