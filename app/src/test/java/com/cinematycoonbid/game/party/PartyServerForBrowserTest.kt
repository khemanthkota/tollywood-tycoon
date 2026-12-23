package com.cinematycoonbid.game

import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/** Not a check by itself: keeps the real party server open for scripts/party-browser-e2e.cjs. */
class PartyServerForBrowserTest {
    @Test fun keepPartyServerOpen() {
        val seconds = System.getenv("PARTY_SERVER_SECONDS")?.toLongOrNull()
        assumeTrue("Set PARTY_SERVER_SECONDS to run", seconds != null)
        val assets = listOf(File("src/main/assets"), File("app/src/main/assets")).first { it.isDirectory }
        val server = LocalPartyServer(openAsset = { File(assets, it).inputStream() })
        server.start()
        try { Thread.sleep(requireNotNull(seconds) * 1000) } finally { server.stop() }
    }
}
