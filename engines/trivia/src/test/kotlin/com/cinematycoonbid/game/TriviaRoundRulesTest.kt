package com.cinematycoonbid.game

import org.junit.Assert.*
import org.junit.Test

class TriviaRoundRulesTest {
    @Test fun correctAnswersEarnExactly100Points() {
        assertEquals(100,TriviaRoundRules.pointsFor(2,2))
        assertEquals(0,TriviaRoundRules.pointsFor(1,2))
        assertEquals(0,TriviaRoundRules.pointsFor(-1,2))
    }
    private val files=mapOf(
        "trivia/manifest.json" to """{"categories":[{"id":"music","name":"Songs","file":"categories/music.json"},{"id":"cast","name":"Actors","file":"categories/cast.json"}]}""",
        "trivia/categories/music.json" to """[{"id":"m1","category":"music","industry":"tollywood","language":"te","difficulty":"hard","question":"Question?","options":["A","B","C","D"],"answer":"B","topics":["film"]}]""",
    )
    private fun open(path:String)=(files[path]?:error("missing $path")).byteInputStream()
    @Test fun readsTheManifestAndReportsAnUnreadableCategoryAsEmpty() {
        val bank=TriviaRoundRules.loadBank(::open)
        assertEquals(listOf("music","cast"),bank.categories.map{it.id})
        assertEquals(1,bank.size);assertEquals("B",bank.byId.getValue("m1").answer)
        assertEquals(listOf("Actors"),TriviaSelector.select(bank,"all","balanced",1).missing)
    }
    @Test fun theSoloBundleIsOneValidJsonDocument() {
        val bundle=org.json.JSONObject(TriviaRoundRules.bundle(::open))
        assertEquals("m1",bundle.getJSONObject("categories").getJSONArray("music").getJSONObject(0).getString("id"))
        assertEquals(0,bundle.getJSONObject("categories").getJSONArray("cast").length())
    }
    @Test fun aManifestCannotPointOutsideTheCategoryFolder() {
        assertThrows(IllegalArgumentException::class.java) {
            TriviaRoundRules.loadBank { """{"categories":[{"id":"x","name":"X","file":"../data/secret.json"}]}""".byteInputStream() }
        }
    }
    @Test fun damagedHistoryStartsFresh() {
        assertEquals(TriviaHistory(),TriviaRoundRules.historyFromJson("not json"))
        assertEquals(TriviaHistory(),TriviaRoundRules.historyFromJson(null))
    }
}
