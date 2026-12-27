package com.cinematycoonbid.game

import java.security.SecureRandom
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Transport-independent party identity. Game engines keep their own round state. */
internal class UniversalPartySession(
    random: SecureRandom = SecureRandom(),
    val code: String = (100000 + random.nextInt(900000)).toString(),
    val organizerToken: String = UUID.randomUUID().toString(),
) {
    enum class Game { LOBBY, BID, CODEWORDS, TRIVIA, MYSTERY }
    data class Member(val id: String, val name: String, val token: String)
    data class PublicMember(val id: String, val name: String)
    data class Snapshot(val code: String, val game: Game, val revision: Long, val members: List<PublicMember>)
    private val members = linkedMapOf<String, Member>()
    private var organizerMember: Member? = null
    private var game = Game.LOBBY
    private var revision = 0L

    @Synchronized fun join(roomCode: String, name: String, resumeToken: String? = null, isOnline: (String) -> Boolean = { true }): Member {
        require(roomCode == code) { "Room not found" }
        if (!resumeToken.isNullOrBlank()) {
            return members.values.firstOrNull { it.token == resumeToken }
                ?: error("Invalid reconnect credential")
        }
        val clean = name.trim()
        require(clean.isNotEmpty() && clean.length <= 24) { "Enter a name of 1–24 characters" }
        // A guest whose browser lost its credential (a new hotspot address does this) may take back their own empty seat.
        members.values.firstOrNull { it.name.equals(clean, true) && it != organizerMember && !isOnline(it.id) }?.let { return it }
        require(members.size < 20) { "Room full" }
        require(members.values.none { it.name.equals(clean, true) }) { "Name already in use" }
        val member = Member(UUID.randomUUID().toString(), clean, UUID.randomUUID().toString())
        members[member.id] = member
        revision++
        return member
    }

    /** Gives up a seat. The organizer's own seat stays as long as the party does. */
    @Synchronized fun leave(id: String) {
        if (id != organizerMember?.id && members.remove(id) != null) revision++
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

    /** Contains credentials. Only for the server itself. */
    @Synchronized fun members(): List<Member> = members.values.toList()

    @Synchronized fun switchGame(token: String, next: Game): Snapshot {
        require(token == organizerToken) { "Only the organizer can switch games" }
        if (game != next) { game = next; revision++ }
        return snapshot()
    }

    @Synchronized fun snapshot(): Snapshot =
        Snapshot(code, game, revision, members.values.map { PublicMember(it.id, it.name) })

    /** Contains credentials. Only for the host phone's private storage. */
    @Synchronized fun save(): JSONObject = JSONObject().put("code", code).put("organizerToken", organizerToken)
        .put("organizer", organizerMember?.id ?: "").put("game", game.name).put("revision", revision)
        .put("members", JSONArray(members.values.map { JSONObject().put("id", it.id).put("name", it.name).put("token", it.token) }))

    companion object {
        fun restore(saved: JSONObject) = UniversalPartySession(code = saved.getString("code"), organizerToken = saved.getString("organizerToken")).apply {
            val list = saved.getJSONArray("members")
            for (i in 0 until list.length()) list.getJSONObject(i).let {
                members[it.getString("id")] = Member(it.getString("id"), it.getString("name"), it.getString("token"))
            }
            organizerMember = members[saved.getString("organizer")]
            game = Game.valueOf(saved.getString("game")); revision = saved.getLong("revision")
        }
    }
}
