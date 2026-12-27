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
    @Test fun threeCallsStartAgainAfterEveryBid() {
        val lot=AuctionLotState()
        lot.open("1","actor","A",true,15,0,threeCalls=true)
        assertEquals(0,lot.call(0)) // the reveal belongs to the first call
        assertEquals(0,lot.call(4_000));assertEquals(0,lot.call(18_999))
        assertEquals(1,lot.call(19_000));assertEquals(2,lot.call(34_000));assertEquals(2,lot.call(48_999))
        assertFalse(lot.expired(48_999));assertTrue(lot.expired(49_000))
        lot.bid("p",100,"1",1,true,40_000)
        assertEquals(0,lot.call(40_000));assertEquals(2,lot.call(70_000))
        assertTrue(lot.expired(85_000))
        assertEquals(15,lot.callSeconds)
    }
    @Test fun aPausedClockWaitsAndRefusesBids() {
        val lot=AuctionLotState()
        lot.open("1","actor","A",true,10,0,threeCalls=true)
        lot.pause(14_000)
        assertFalse(lot.expired(500_000));assertEquals(20_000L,lot.remaining(500_000));assertEquals(1,lot.call(500_000))
        assertTrue(runCatching{lot.bid("p",100,"1",1,true,15_000)}.isFailure)
        val copy=AuctionLotState();copy.restore(lot.save(500_000),900_000)
        assertTrue(copy.paused);assertEquals(20_000L,copy.remaining(950_000))
        lot.unpause(500_000)
        lot.bid("p",100,"1",1,true,501_000)
        assertEquals("p",lot.highId)
    }
    @Test fun largerRaisesMustStillBeatTheHighestBid() {
        val lot=AuctionLotState()
        lot.open("1","actor","A",false,30,0)
        lot.bid("p",100,"1",5,false,0)
        assertTrue(runCatching{lot.bid("q",100,"1",5,false,0)}.isFailure)
        assertTrue(runCatching{lot.bid("q",6,"1",7,false,0)}.isFailure)
        lot.bid("q",100,"1",7,false,0)
        assertEquals(7,lot.highAmount)
    }
    @Test fun revealedCountsAStarOnceEvenAfterASecondChance() {
        val lot=AuctionLotState()
        lot.open("1","actor","A",false,30,0);lot.close("Unsold")
        lot.open("2","director","A",false,30,0);lot.close("Unsold")
        lot.open("3","actor","A",false,30,0)
        assertEquals(2,lot.revealed())
    }
}
