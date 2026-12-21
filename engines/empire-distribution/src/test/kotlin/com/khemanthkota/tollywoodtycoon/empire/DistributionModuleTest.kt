package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class DistributionModuleTest {
    @Test fun screenAllocationPreservesExistingTieBreakAndCapacity() {
        assertEquals(mapOf(0 to 33, 1 to 32), ScreenAllocation.allocate(linkedMapOf(1 to 100, 0 to 100), 65))
        assertEquals(mapOf(0 to 0, 1 to 1, 2 to 0), ScreenAllocation.allocate(mapOf(0 to 1, 1 to 99, 2 to 0), 1))
        assertEquals(mapOf(0 to 0, 1 to 0), ScreenAllocation.allocate(mapOf(0 to 42, 1 to 1), 0))
        assertEquals(emptyMap<Int, Int>(), ScreenAllocation.allocate(emptyMap(), 5))
    }

    @Test fun ticketIndexRetainsBaseYearAndAnnualInflation() {
        assertEquals(100, Prices.at(100, 0))
        assertEquals(104, Prices.at(100, 365))
        assertEquals(104, IndexBook.ticket(100, 365))
        assertEquals(110, IndexBook.ticket(100, 365, 0.10))
    }

    @Test fun dailyReceiptsConserveCashAndAdvanceTrack() {
        val movie = Picture(80, 60, 85, 10, 120)
        val track = Track(movie.suggest(), movie.runtime)
        val order = Order(movie, track)
        val books = Circuit.play(0, 100, false, mapOf(0 to order, 1 to order), rate = Prices.rate)
        assertEquals(2, books.size)
        assertTrue(books.values.sumOf { it.gross } > 0)
        for (book in books.values) {
            assertEquals(book.gross, book.producer + book.theater + book.distributor + book.fee + book.levy)
            assertTrue(book.sold <= book.capacity)
            assertEquals(1, book.next().age)
            assertEquals(book.gross, book.next().paid)
            assertEquals(book.producer, book.next().net)
        }
        val closed = Circuit.play(0, 0, false, mapOf(0 to order)).getValue(0)
        assertEquals(0L, closed.gross)
        assertEquals(0, closed.screens)
    }

    @Test fun trackPersistenceRoundTripsExistingJsonFields() {
        val movie = Picture(80, 60, 85, 10, 120)
        val track = Track(movie.suggest(), movie.runtime, review = 82, batch = true, pid = "movie-1")
        val next = Circuit.play(0, 100, false, mapOf(0 to Order(movie, track))).getValue(0).next()
        assertEquals(next, Track.decode(next.encode()))
    }
}
