package com.cinematycoonbid.game

import java.security.SecureRandom
import java.util.UUID

/** Transport-independent party identity. Game engines keep their own round state. */
internal class UniversalPartySession(private val random: SecureRandom = SecureRandom()) {
    enum class Game { LOBBY, BID, CODEWORDS, TRIVIA }
    data class Member(val id: String, val name: String, val token: String)
    data class PublicMember(val id: String, val name: String)
    data class Snapshot(val code: String, val game: Game, val revision: Long, val members: List<PublicMember>)
    val code = (100000 + random.nextInt(900000)).toString()
    val organizerToken = UUID.randomUUID().toString()
    private val members = linkedMapOf<String, Member>()
    private var organizerMember: Member? = null
    private var game = Game.LOBBY
    private var revision = 0L

    @Synchronized fun join(roomCode: String, name: String, resumeToken: String? = null): Member {
        require(roomCode == code) { "Room not found" }
        if (!resumeToken.isNullOrBlank()) {
            return members.values.firstOrNull { it.token == resumeToken }
                ?: error("Invalid reconnect credential")
        }
        val clean = name.trim()
        require(clean.isNotEmpty() && clean.length <= 24) { "Enter a name of 1–24 characters" }
        require(members.size < 20) { "Room full" }
        require(members.values.none { it.name.equals(clean, true) }) { "Name already in use" }
        val member = Member(UUID.randomUUID().toString(), clean, UUID.randomUUID().toString())
        members[member.id] = member
        revision++
        return member
    }

    @Synchronized fun registerOrganizer(token: String, name: String): Member {
        require(token == organizerToken) { "Only the organizer can register as a player" }
        organizerMember?.let { return it }
        return join(code, name).also { organizerMember = it }
    }

    @Synchronized fun organizerPlayer(token: String): Member? {
        require(token == organizerToken) { "Invalid organizer credential" }
        return organizerMember
    }

    @Synchronized fun member(token: String): Member = members.values.firstOrNull { it.token == token } ?: error("Invalid party member credential")

    @Synchronized fun switchGame(token: String, next: Game): Snapshot {
        require(token == organizerToken) { "Only the organizer can switch games" }
        if (game != next) { game = next; revision++ }
        return snapshot()
    }

    @Synchronized fun snapshot(): Snapshot =
        Snapshot(code, game, revision, members.values.map { PublicMember(it.id, it.name) })
}
