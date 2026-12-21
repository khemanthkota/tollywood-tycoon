package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Test

class StudioCraftStaffTest {
    @Test fun allRequestedCraftsCanHireSpecialistsWithoutUnboundedQuality() {
        val roles = CraftStaffRole.entries
        assertEquals(24, roles.map { it.craft }.toSet().size)
        val staff = CraftStaff(roles.associateWith { CraftSpecialist(CraftSpecialist.MAX_SKILL) })
        val assignments = roles.associate { it.craft to CraftInvestment.IN_HOUSE }
        assertEquals(17, staff.qualityBonus(assignments))
        assertEquals(0, staff.qualityBonus(emptyMap()))
        assertTrue(staff.completeFilm(assignments).specialists.values.all { it.filmCredits == 1 })
    }

    @Test fun hiringProtectsTheFirstMonthOfPayrollAndCannotBeDuplicated() {
        val roster = CraftStaff()
        val role = CraftStaffRole.CAMERA
        val managerSalaries = 5
        val payroll = BusinessCalendar.employeeCost(managerSalaries + role.salary, false)
        val reserve = payroll - BusinessCalendar.employeeCost(managerSalaries, false)
        assertNull(roster.recruit(role, role.hiringCost.toLong() + reserve - 1, managerSalaries))
        val hired = requireNotNull(roster.recruit(role, role.hiringCost.toLong() + reserve, managerSalaries))
        assertEquals(role.hiringCost, hired.cost)
        assertNull(hired.staff.recruit(role, 1_000, managerSalaries))

        val month = BusinessCalendar.closeDay(31, cash = 200, accounts = BusinessAccounts(), salaries = managerSalaries + hired.staff.salaries)
        assertEquals(200 - payroll, month.cash)
        assertEquals(-payroll.toLong(), month.accounts.taxableProfit)
    }

    @Test fun aStaleStaffPurchaseCannotConsumeCurrentReservesOrChargeTwice() {
        val state = Save(career = Career(cash = 100))
        val purchase = requireNotNull(state.craftStaff.recruit(CraftStaffRole.CAMERA, 100, 0))
        assertNull(state.copy(career = state.career.copy(cash = 25)).applyStaffChange(purchase))

        val updated = requireNotNull(state.applyStaffChange(purchase))
        assertEquals(75, updated.career.cash)
        assertEquals(-25L, updated.accounts.taxableProfit)
        assertNull(updated.applyStaffChange(purchase))
    }

    @Test fun trainingAndActualFilmCreditsImproveSkillWithinTheCap() {
        val role = CraftStaffRole.MARKETING
        var staff = CraftStaff(mapOf(role to CraftSpecialist()))
        assertNull(staff.train(role, role.trainingCost.toLong() - 1))
        repeat(2) {
            val change = requireNotNull(staff.train(role, role.trainingCost.toLong()))
            assertEquals(role.trainingCost, change.cost)
            staff = change.staff
        }
        assertEquals(CraftSpecialist(65, 0), staff.specialists[role])
        assertEquals(2, staff.potentialQualityBonus)
        repeat(3) { staff = staff.completeFilm(CraftStaffRole.entries.associate { it.craft to CraftInvestment.IN_HOUSE }) }
        assertEquals(CraftSpecialist(68, 3), staff.specialists[role])
        repeat(30) { staff = staff.completeFilm(CraftStaffRole.entries.associate { it.craft to CraftInvestment.IN_HOUSE }) }
        assertEquals(CraftSpecialist(CraftSpecialist.MAX_SKILL, 33), staff.specialists[role])
        assertNull(staff.train(role, 1_000))
        assertEquals(0, staff.dismiss(role).staff.salaries)
    }

    @Test fun permanentCrewChangesQualityWithoutASecondFilmCharge() {
        val career = Career(seed = 42)
        val plan = FilmPlan("Festival Road", Genre.DRAMA, Talent.NEWCOMER, Director.DEBUT, 150)
        val movie = EmpireEngine.start(career, plan)
        val assignments = listOf(CraftStaffRole.WRITING, CraftStaffRole.CAMERA)
            .associate { it.craft to CraftInvestment.IN_HOUSE }
        val defaultFilm = EmpireEngine.finish(career, movie, crafts = assignments).second
        val staff = CraftStaff(mapOf(CraftStaffRole.WRITING to CraftSpecialist(80), CraftStaffRole.CAMERA to CraftSpecialist()))
        val (_, supported) = EmpireEngine.finishWithRights(career, movie, null, assignments, null, staff = staff)

        assertEquals(defaultFilm.quality + 4, supported.quality)
        assertEquals(defaultFilm.cost, supported.cost)
        assertEquals(0, staff.specialists.getValue(CraftStaffRole.WRITING).filmCredits)
    }

    @Test fun onlyHandsOnAssignmentsDevelopTheSpecialist() {
        val role = CraftStaffRole.WRITING
        val specialist = CraftSpecialist()
        val staff = CraftStaff(mapOf(role to specialist))
        val outsourced = mapOf(role.craft to CraftInvestment.OUTSOURCED)
        assertEquals(0, staff.qualityBonus(outsourced))
        assertEquals(staff, staff.completeFilm(outsourced))
        val internal = mapOf(role.craft to CraftInvestment.IN_HOUSE)
        assertEquals(1, staff.qualityBonus(internal))
        assertEquals(1, staff.completeFilm(internal).specialists.getValue(role).filmCredits)
    }
}
