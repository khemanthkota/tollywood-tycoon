package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class ProductionBookingModuleTest {
    @Test fun overlappingBookingsAndOverBudgetReservationsAreRejected() {
        val booking = FilmBooking("film-a", "player", 10, 20, setOf("camera"), 60)
        val schedule = ProductionSchedule().reserve(booking, 100)
        assertFalse(schedule.available("camera", 15, 25))
        assertTrue(schedule.available("camera", 20, 25))
        assertThrows(IllegalArgumentException::class.java) {
            schedule.reserve(booking.copy(id="film-b", start=15, end=25), 100)
        }
        assertThrows(IllegalArgumentException::class.java) {
            schedule.reserve(booking.copy(id="film-c", start=20, end=25), 100)
        }
        assertTrue(schedule.release("film-a").available("camera", 15, 25))
    }
}
