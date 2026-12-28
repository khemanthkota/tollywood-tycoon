package com.cinematycoonbid.game

import org.junit.Assert.*
import org.junit.Test

class PartyAssetRoutesTest {
    @Test fun publicRoutesAndLegacyAliasesAreStable() {
        assertEquals("multiplayer.html",PartyAssetRoutes.filename("/join"))
        assertEquals("party-modes.html",PartyAssetRoutes.filename("/party-modes.html"))
        assertEquals("scripts/party-hub.js",PartyAssetRoutes.filename("/party-hub.js"))
        assertEquals("scripts/party-hub.js",PartyAssetRoutes.filename("/scripts/party-hub.js"))
        for (help in listOf("scripts/help/topics.js", "scripts/help/help.js", "styles/help/help.css")) assertEquals(help, PartyAssetRoutes.filename("/$help"))
        assertEquals("image/webp",PartyAssetRoutes.mime(PartyAssetRoutes.filename("/images/shared/trivia.webp")))
    }
    @Test fun privateDataAndArbitraryPathsAreNotAllowed() {
        for (path in listOf("/data/trivia-lan-bank.json","/data/mystery/stories/silent-mirror/clues.json","/data/mystery/stories/index.json","/scripts/mystery/engine/game.js","/scripts/mystery/engine/clues.js","/data/trivia-beta-18000.json","/../private","/models/studio/backlot.glb","/scripts/trivia/facts.js","/scripts/trivia/selector.js","/trivia/manifest.json","/trivia/categories/music.json","/game.html")) {
            assertEquals("",PartyAssetRoutes.filename(path))
        }
    }
}
