package com.cinematycoonbid.game

import android.content.Context

/** Remembers which party trivia questions were played, across rounds and app restarts. */
internal interface TriviaHistoryStore {
    fun load(): TriviaHistory
    fun save(history: TriviaHistory)

    class InMemory(private var value: TriviaHistory = TriviaHistory()) : TriviaHistoryStore {
        override fun load() = value
        override fun save(history: TriviaHistory) { value = history }
    }

    class Preferences(context: Context) : TriviaHistoryStore {
        private val store = context.getSharedPreferences("party_trivia_history", Context.MODE_PRIVATE)
        override fun load() = TriviaRoundRules.historyFromJson(store.getString("history", null))
        override fun save(history: TriviaHistory) { store.edit().putString("history", TriviaRoundRules.historyToJson(history)).apply() }
    }
}
