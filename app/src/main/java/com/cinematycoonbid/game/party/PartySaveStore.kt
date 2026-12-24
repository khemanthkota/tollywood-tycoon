package com.cinematycoonbid.game

import java.io.File

/** One unfinished party on the host phone, so closing or losing the app does not end it for everyone. */
internal interface PartySaveStore {
    fun load(): String?
    fun save(party: String)
    fun clear()

    class InMemory(private var value: String? = null) : PartySaveStore {
        override fun load() = value
        override fun save(party: String) { value = party }
        override fun clear() { value = null }
    }

    /** [folder] must be private to the app and left out of backups: the file holds seats and hidden answers. */
    class OnDisk(private val folder: File) : PartySaveStore {
        private val file get() = File(folder, "party.json")
        override fun load() = runCatching { file.takeIf { it.isFile }?.readText() }.getOrNull()
        override fun save(party: String) {
            val next = File(folder, "party.json.new")
            next.writeText(party)
            // A crash during writing leaves the previous save in place.
            check(next.renameTo(file)) { "Could not save the party" }
        }
        override fun clear() { file.delete() }
    }
}
