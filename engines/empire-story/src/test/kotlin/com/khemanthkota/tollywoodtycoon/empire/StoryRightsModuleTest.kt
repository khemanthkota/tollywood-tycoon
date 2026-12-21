package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class StoryRightsModuleTest {
    @Test fun catalogResourceAndSavedIdsRemainAvailable() {
        assertEquals(1500, StoryScript.entries.size)
        assertEquals(1000, StoryScript.entries.count { it.detail != null })
        assertEquals(StoryScript.CE_0001, StoryScript.fromSave("CE_0001"))
        val row = requireNotNull(StoryScript.CE_0001.detail)
        assertEquals("CE-0001", row.id)
        assertEquals(29, row.importance.size)
        assertEquals(row.title, StoryScript.CE_0001.title)
    }

    @Test fun rightsCannotBeBoughtTwiceAndPersistWithoutNewCharges() {
        val script = StoryScript.LAST_CONVOY
        assertNull(StoryLibrary().acquire(script, script.fee.toLong() - 1))
        val acquired = requireNotNull(StoryLibrary().acquire(script, script.fee.toLong()))
        assertEquals(mapOf(script to script.fee), acquired.unallocatedRights)
        assertNull(acquired.acquire(script, 10000))
        assertEquals(acquired, StoryLibraryPersistence.decode(StoryLibraryPersistence.encode(acquired)))
        assertEquals(CharacterSuitability.STRONG, script.suitability(Talent.STAR))
    }
}
