package com.khemanthkota.tollywoodtycoon.content

import org.junit.Assert.*
import org.junit.Test

class ContentPackFormatTest {
    private val ids = setOf("talent:NEWCOMER", "director:DEBUT")
    private fun pack(body: String) = """{"formatVersion":1,"id":"festival","name":"Festival",$body}"""
    private fun parse(json: String) = ContentPackFormat.parse(json.toByteArray(), ids) { _, limit ->
        assertTrue(limit == 1024 || limit == 2048)
        byteArrayOf(1, 2, 3)
    }
    private fun reject(json: String) { assertTrue(runCatching { parse(json) }.isFailure) }

    @Test fun supportsThemeAndExistingProfileWithoutChangingIdentity() {
        val content = parse(pack(""" "theme":{"label":"Festival","gradient":["#523387","#C76D11"],"stageColor":"#922C16","heroImage":"AAAA"},"profiles":[{"id":"talent:NEWCOMER","biography":"New biography","portrait":"AAAA"}]"""))
        assertEquals("Festival", content.theme?.label)
        assertEquals(listOf("#523387", "#C76D11"), content.theme?.gradient)
        assertEquals("New biography", content.profiles["talent:NEWCOMER"]?.biography)
        assertArrayEquals(byteArrayOf(1,2,3), content.profiles["talent:NEWCOMER"]?.portrait)
    }

    @Test fun refusesEngineChangesUnknownIdsDuplicatesAndInvalidColors() {
        reject(pack(""" "profiles":[{"id":"talent:NEWCOMER","fee":1,"biography":"Text"}]"""))
        reject(pack(""" "profiles":[{"id":"talent:NEWCOMER","skill":100,"biography":"Text"}]"""))
        reject(pack(""" "profiles":[{"id":"talent:UNKNOWN","biography":"Text"}]"""))
        reject(pack(""" "profiles":[{"id":"director:DEBUT","biography":"A"},{"id":"director:DEBUT","biography":"B"}]"""))
        reject(pack(""" "theme":{"label":"Bad","gradient":["javascript:alert(1)","#000000"]}"""))
        reject(pack(""" "profiles":[]"""))
        reject(pack(""" "profiles":[{"id":"talent:NEWCOMER"}]"""))
        reject(pack(""" "theme":{"label":"Bad","gradient":["#000000","#FFFFFF"],"script":"alert(1)"}"""))
    }

    @Test fun rejectsUnsupportedVersionAndOversizeBeforeParsing() {
        reject(pack(""" "theme":{"label":"A","gradient":["#003399","#FFFFFF"]}""").replace("formatVersion\":1","formatVersion\":2"))
        assertTrue(runCatching { ContentPackFormat.readBounded(ByteArray(ContentPackFormat.MAX_BYTES + 1).inputStream()) }.isFailure)
        assertTrue(runCatching { ContentPackFormat.parse(ByteArray(ContentPackFormat.MAX_BYTES + 1), ids) { _, _ -> byteArrayOf() } }.isFailure)
    }

    @Test fun rejectsLargeDecodedImageAndUnknownTopLevelField() {
        val json = pack(""" "profiles":[{"id":"talent:NEWCOMER","portrait":"AAAA"}]""")
        assertTrue(runCatching { ContentPackFormat.parse(json.toByteArray(), ids) { _, _ -> ByteArray(ContentPackFormat.MAX_IMAGE_BYTES + 1) } }.isFailure)
        reject(pack(""" "profiles":[{"id":"talent:NEWCOMER","biography":"Text"}],"engine":"anything" """))
    }
}
