package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

/** The file was written by the 1.2.2 (14) save code, with a film in production. Never edit it to make a test pass. */
class OldCareerUpgradeTest {
    @Test fun aCareerFromVersion122OpensWithNothingLostAndPlaysOn() {
        val raw = checkNotNull(javaClass.getResourceAsStream("/careers/version-1.2.2.json")).bufferedReader().readText()
        val opened = CareerSaveCodec.decode(raw)
        sameValues(JSONObject(raw), JSONObject(CareerSaveCodec.encode(opened.save, opened.journal)), "career")
        assertNotNull(opened.save.pending)
        assertEquals(5, opened.save.history.size)
        assertEquals(1, opened.save.theaters.size)
        var save = opened.save
        while (!save.hasBlockingProductionEvent() && save.gameDay < opened.save.gameDay + 365) {
            save = checkNotNull(save.settleStudioDay(save.gameDay + 1)).save
        }
        assertEquals(opened.save.history.map { it.title }, save.history.map { it.title })
    }

    /** Newer versions may add values, but every old one must still be there. */
    private fun sameValues(old: Any?, new: Any?, at: String) {
        when {
            old is JSONObject && new is JSONObject -> old.keys().asSequence().forEach { sameValues(old.get(it), new.opt(it), "$at.$it") }
            old is JSONArray && new is JSONArray -> {
                assertEquals(at, old.length(), new.length())
                (0 until old.length()).forEach { sameValues(old.get(it), new.get(it), "$at[$it]") }
            }
            old is Number && new is Number -> assertEquals(at, old.toDouble(), new.toDouble(), 0.0)
            else -> assertEquals(at, old, new)
        }
    }
}
