package com.cinematycoonbid.game

import org.junit.Assert.*
import org.junit.Test

class AuctionLotStateTest {
    @Test fun rejectsStaleAndUnaffordableBidsAndPreservesClock() {
        val lot=AuctionLotState()
        lot.open("1","actor","A",true,15,1000)
        assertEquals(16000L,lot.deadline)
        assertTrue(runCatching{lot.bid("p",100,"wrong",1,true,2000)}.isFailure)
        assertTrue(runCatching{lot.bid("p",0,"1",1,true,2000)}.isFailure)
        assertEquals(0,lot.highAmount)
        lot.bid("p",100,"1",1,true,14000)
        assertEquals(19000L,lot.deadline)
        assertTrue(runCatching{lot.bid("p",100,"1",2,true,15000)}.isFailure)
        lot.resume(2000)
        assertEquals(6000L,lot.remaining(15000))
        lot.close("P · 1")
        assertNull(lot.lot)
        assertEquals(1,lot.history.length())
        assertTrue(runCatching{lot.open("2","actor","A",false,30,0)}.isFailure)
    }
    @Test fun unsoldLotsCanReopenAndResetClearsHistory() {
        val lot=AuctionLotState()
        lot.open("1","actor","A",false,30,0)
        assertNull(lot.remaining(0))
        lot.close("Unsold")
        lot.open("2","actor","A",false,30,0)
        lot.reset()
        assertEquals(0,lot.history.length())
        assertNull(lot.highId)
        lot.open("3","actor","A",false,30,0)
    }
}
