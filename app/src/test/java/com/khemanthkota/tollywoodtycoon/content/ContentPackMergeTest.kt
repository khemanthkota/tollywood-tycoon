package com.khemanthkota.tollywoodtycoon.content

import org.junit.Assert.*
import org.junit.Test

class ContentPackMergeTest {
    private val ids = setOf("talent:NEWCOMER","director:DEBUT")
    private val artIds = setOf("building:SOUNDSTAGE", "asset:digital4k", "stage:shooting")
    private fun pack(body: String) = """{"formatVersion":1,"id":"example","name":"Example",$body}""".toByteArray()
    private fun parse(raw: ByteArray) = ContentPackFormat.parse(raw, ids, artIds, allowLibrary = true) { _,_ -> byteArrayOf(1,2,3) }
    private val theme = pack(""" "theme":{"label":"Christmas","gradient":["#00152B","#D6EFFF"]} """)
    private val profiles = pack(""" "profiles":[{"id":"talent:NEWCOMER","biography":"Bio","portrait":"AAAA"}] """)
    private val art = pack(""" "artwork":[{"id":"building:SOUNDSTAGE","image":"AAAA"},{"id":"asset:digital4k","image":"AAAA"},{"id":"stage:shooting","image":"AAAA"}] """)
    @Test fun independentImportsAndRemovalKeepOtherCategories() {
        val merged = ContentPackMerge.merge(ContentPackMerge.merge(profiles, art), theme)
        val all = parse(merged)
        assertEquals("Christmas", all.theme?.label)
        assertEquals("Bio", all.profiles["talent:NEWCOMER"]?.biography)
        assertEquals(3, all.artwork.size)
        val noTheme = parse(requireNotNull(ContentPackMerge.remove(merged, ContentSection.THEME)))
        assertNull(noTheme.theme)
        assertEquals(1, noTheme.profiles.size)
        assertEquals(3, noTheme.artwork.size)
        assertNull(ContentPackMerge.remove(theme, ContentSection.THEME))
    }
    @Test fun profileFieldUpdatesPreservePortraitAndOtherProfiles() {
        val update = pack(""" "profiles":[{"id":"talent:NEWCOMER","biography":"Updated"},{"id":"director:DEBUT","biography":"Director"}] """)
        val parsed = parse(ContentPackMerge.merge(profiles, update))
        assertEquals("Updated", parsed.profiles["talent:NEWCOMER"]?.biography)
        assertArrayEquals(byteArrayOf(1,2,3), parsed.profiles["talent:NEWCOMER"]?.portrait)
        assertEquals(2, parsed.profiles.size)
    }
    @Test fun rejectsUnknownAndUnsafeArtworkFields() {
        for (bad in listOf(
            pack(""" "artwork":[{"id":"asset:unknown","image":"AAAA"}] """),
            pack(""" "artwork":[{"id":"asset:digital4k","image":"AAAA","price":1}] """),
            pack(""" "artwork":[{"id":"stage:shooting","image":"AAAA"},{"id":"stage:shooting","image":"AAAA"}] """)
        )) assertTrue(runCatching { parse(bad) }.isFailure)
    }
    @Test fun savesMultipleThemesAndSwitchesWithoutLosingOtherContent() {
        val winter = theme.toString(Charsets.UTF_8).replace("example","winter").toByteArray()
        val summer = theme.toString(Charsets.UTF_8).replace("example","summer").replace("Christmas","Summer").toByteArray()
        val both = ContentPackMerge.merge(ContentPackMerge.merge(ContentPackMerge.merge(profiles, art), winter), summer)
        assertEquals(setOf("winter","summer"), parse(both).savedThemes.keys)
        assertEquals("Summer", parse(both).theme?.label)
        val switched = ContentPackMerge.selectTheme(both,"winter")
        assertEquals("Christmas",parse(switched).theme?.label)
        val builtIn = ContentPackMerge.selectTheme(switched,null)
        assertNull(parse(builtIn).theme)
        assertEquals(2,parse(builtIn).savedThemes.size)
        assertEquals(3,parse(builtIn).artwork.size)
        assertEquals(1,parse(builtIn).profiles.size)
        val deleted = parse(requireNotNull(ContentPackMerge.deleteTheme(switched,"winter")))
        assertNull(deleted.theme)
        assertEquals(setOf("summer"), deleted.savedThemes.keys)
        assertTrue(runCatching { ContentPackMerge.selectTheme(both,"missing") }.isFailure)
        assertTrue(runCatching { ContentPackFormat.parse(both, ids, artIds) { _,_ -> byteArrayOf(1) } }.isFailure)
    }

    @Test fun replacesSameThemeIdAndBoundsLibrarySize() {
        val upgraded = theme.toString(Charsets.UTF_8).replace("Christmas","Snow").toByteArray()
        val replacement = parse(ContentPackMerge.merge(theme, upgraded))
        assertEquals("Snow",replacement.theme?.label)
        assertEquals(1,replacement.savedThemes.size)
        var bytes = theme
        for (i in 1 until ContentPackFormat.MAX_THEMES) {
            val next = theme.toString(Charsets.UTF_8).replace("example","theme-$i").toByteArray()
            bytes = ContentPackMerge.merge(bytes,next)
        }
        assertEquals(ContentPackFormat.MAX_THEMES,parse(bytes).savedThemes.size)
        val extra = theme.toString(Charsets.UTF_8).replace("example","overflow").toByteArray()
        assertTrue(runCatching { ContentPackMerge.merge(bytes,extra) }.isFailure)
    }
}
