package com.cinematycoonbid.game

import org.junit.Assert.*
import org.junit.Test

class UniversalPartySessionTest {
    @Test fun identitiesSurviveEveryGameSwitch() {
        val party = UniversalPartySession()
        val player = party.join(party.code, "Player")
        for (game in UniversalPartySession.Game.entries) {
            val state = party.switchGame(party.organizerToken, game)
            assertEquals(party.code, state.code)
            assertEquals(game, state.game)
            assertEquals(player.id, state.members.single().id)
            assertEquals(player, party.join(party.code, "", player.token))
        }
    }
    @Test fun organizerPlayerHasIndependentIdentity() {
        val party = UniversalPartySession()
        val player = party.registerOrganizer(party.organizerToken, "Host")
        assertNotEquals(party.organizerToken, player.token)
        assertEquals(player, party.organizerPlayer(party.organizerToken))
        assertEquals(player, party.registerOrganizer(party.organizerToken, "Another name"))
        assertEquals(1, party.snapshot().members.size)
        assertTrue(runCatching { party.organizerPlayer(player.token) }.isFailure)
        assertTrue(runCatching { party.switchGame(player.token, UniversalPartySession.Game.BID) }.isFailure)
    }
    @Test fun guestCannotSwitchGames() {
        val party = UniversalPartySession()
        val player = party.join(party.code, "Guest")
        assertTrue(runCatching { party.switchGame(player.token, UniversalPartySession.Game.BID) }.isFailure)
        assertEquals(UniversalPartySession.Game.LOBBY, party.snapshot().game)
    }
    @Test fun duplicateNamesAndInvalidCredentialsAreRejected() {
        val party = UniversalPartySession()
        party.join(party.code, "Guest")
        assertTrue(runCatching { party.join(party.code, "guest") }.isFailure)
        assertTrue(runCatching { party.join(party.code, "Other", "invalid") }.isFailure)
        assertEquals(1, party.snapshot().members.size)
    }
}
