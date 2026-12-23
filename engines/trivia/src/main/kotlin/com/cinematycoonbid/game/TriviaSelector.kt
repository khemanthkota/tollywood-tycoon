package com.cinematycoonbid.game

import kotlin.math.abs

/** Question IDs already played in the current cycle, and the IDs from the last few rounds. */
data class TriviaHistory(val seen: List<String> = emptyList(), val recent: List<String> = emptyList())

data class TriviaSelection(
    val questions: List<TriviaQuestion>,
    /** Names of categories with no question for the filter. The round is empty when this is not. */
    val missing: List<String>,
    val history: TriviaHistory,
    /** True only if no combination could avoid a repeated movie or similar question. */
    val relaxed: Boolean = false,
)

/** Mulberry32: small, fast and identical to the implementation in scripts/trivia/selector.js. */
internal class TriviaRng(private var state: Int) {
    fun next(bound: Int): Int {
        state += 0x6D2B79F5
        var t = state
        t = (t xor (t ushr 15)) * (t or 1)
        t = t xor (t + (t xor (t ushr 7)) * (t or 61))
        return (((t xor (t ushr 14)).toLong() and 0xFFFFFFFFL) % bound).toInt()
    }
    fun <T> shuffle(list: List<T>): List<T> {
        val a = list.toMutableList()
        for (i in a.size - 1 downTo 1) { val j = next(i + 1); val x = a[i]; a[i] = a[j]; a[j] = x }
        return a
    }
}

/**
 * Picks one question from every category. Mirrors scripts/trivia/selector.js step for step: the same bank, history and
 * seed must give the same round on both. The shared selection-fixture.json test checks this.
 */
object TriviaSelector {
    private const val ATTEMPTS = 40
    private const val RECENT = 50 // five rounds
    private val mixes = mapOf(
        "balanced" to listOf(3, 4, 3), "easy" to listOf(6, 3, 1), "medium" to listOf(2, 6, 2),
        "hard" to listOf(1, 3, 6), "expert" to listOf(0, 3, 7),
    )
    fun mix(difficulty: String): List<Int> = mixes[difficulty] ?: mixes.getValue("balanced")

    internal fun conflicts(a: TriviaQuestion, b: TriviaQuestion): Boolean {
        if (a.topics.any { it in b.topics } || a.answerKey == b.answerKey ||
            a.reveals(b) || b.reveals(a)) return true
        val x = a.words; val y = b.words; val shared = x.count { it in y }
        return shared * 5 >= (x.size + y.size - shared) * 3 // Jaccard similarity of at least 0.6
    }

    private fun assignLevels(rng: TriviaRng, order: List<String>, target: List<Int>, stock: Map<String, List<Boolean>>): Map<String, Int> {
        val slots = rng.shuffle(target.flatMapIndexed { level, count -> List(count) { level } })
        val owner = IntArray(slots.size) { -1 }
        fun place(i: Int, visited: BooleanArray): Boolean {
            for (s in slots.indices) {
                if (visited[s] || !stock.getValue(order[i])[slots[s]]) continue
                visited[s] = true
                if (owner[s] < 0 || place(owner[s], visited)) { owner[s] = i; return true }
            }
            return false
        }
        order.indices.forEach { place(it, BooleanArray(slots.size)) }
        val result = mutableMapOf<String, Int>(); val spare = ArrayDeque<Int>()
        owner.forEachIndexed { s, i -> if (i >= 0) result[order[i]] = slots[s] else spare.add(slots[s]) }
        order.forEach { if (it !in result) result[it] = spare.removeFirst() }
        return result
    }

    fun select(bank: TriviaBank, industry: String, difficulty: String, seed: Int,
               history: TriviaHistory = TriviaHistory(), language: String = ""): TriviaSelection {
        val rng = TriviaRng(seed)
        val target = mix(difficulty)
        val seen = history.seen.filterTo(linkedSetOf()) { it in bank.byId }
        val recent = history.recent.filter { it in bank.byId }
        val recentIds = recent.toSet()
        val recentTopics = recent.flatMapTo(mutableSetOf()) { bank.byId.getValue(it).topics }
        val ids = bank.categories.map { it.id }
        val pools = ids.associateWith { c ->
            bank.pools.getValue(c).filter { (industry == "all" || it.industry == industry) && (language.isEmpty() || it.language == language) }
        }
        val missing = bank.categories.filter { pools.getValue(it.id).isEmpty() }.map { it.name }
        if (missing.isNotEmpty() || ids.isEmpty()) return TriviaSelection(emptyList(), missing, TriviaHistory(seen.toList(), recent))

        val fresh = mutableMapOf<String, List<TriviaQuestion>>()
        val quiet = mutableMapOf<String, List<TriviaQuestion>>()
        val rested = mutableMapOf<String, List<TriviaQuestion>>()
        val stock = mutableMapOf<String, List<Boolean>>()
        for (c in ids) {
            val pool = pools.getValue(c)
            var unseen = pool.filter { it.id !in seen }
            if (unseen.isEmpty()) { // the whole eligible pool has been played: start a new cycle for it
                // Questions from the last few rounds sit out until the following cycle, unless nothing else is left.
                unseen = pool.filter { it.id !in recentIds }.ifEmpty { pool }
                unseen.forEach { seen.remove(it.id) }
            }
            fresh[c] = unseen
            rested[c] = pool.filter { it.id !in recentIds } // fallback that still avoids the last few rounds
            quiet[c] = unseen.filter { q -> q.topics.none { it in recentTopics } }
            stock[c] = triviaLevels.map { level -> unseen.any { it.difficulty == level } }
        }

        fun attempt(relaxed: Boolean): Pair<List<TriviaQuestion>, Int>? {
            val order = rng.shuffle(ids)
            val level = assignLevels(rng, order, target, stock)
            val chosen = mutableListOf<TriviaQuestion>()
            var cost = 0
            for (c in order) {
                val want = level.getValue(c)
                var best: TriviaQuestion? = null
                var bestCost = Int.MAX_VALUE
                for ((tier, base) in listOf(quiet.getValue(c) to 0, fresh.getValue(c) to 1, rested.getValue(c) to 100, pools.getValue(c) to 500)) {
                    if (bestCost <= base) break
                    for (q in rng.shuffle(tier)) {
                        var price = base + 10 * abs(triviaLevels.indexOf(q.difficulty) - want)
                        if (price >= bestCost) continue
                        val clash = chosen.any { conflicts(q, it) }
                        if (clash && !relaxed) continue
                        if (clash) price += 10_000
                        if (price < bestCost) { best = q; bestCost = price }
                        if (bestCost == base) break
                    }
                }
                chosen.add(best ?: return null)
                cost += bestCost
            }
            return chosen to cost
        }
        var round: Pair<List<TriviaQuestion>, Int>? = null
        var usedRelaxed = false
        for (relaxed in listOf(false, true)) {
            if (round != null) break
            usedRelaxed = relaxed
            for (a in 0 until ATTEMPTS) {
                val next = attempt(relaxed)
                if (next != null && next.second < (round?.second ?: Int.MAX_VALUE)) round = next
                if (round?.second == 0) break
            }
        }
        val chosen = checkNotNull(round).first
        val places = MutableList(8) { it % 4 }
        while (places.size < chosen.size) places.add(rng.next(4))
        val positions = rng.shuffle(places)
        val questions = chosen.mapIndexed { i, q ->
            val options = rng.shuffle(q.options.filter { it != q.answer }).toMutableList()
            options.add(positions[i], q.answer)
            q.copy(options = options, correct = positions[i])
        }
        questions.forEach { seen.add(it.id) }
        return TriviaSelection(questions, emptyList(), TriviaHistory(seen.toList(), (recent + questions.map { it.id }).takeLast(RECENT)), usedRelaxed)
    }
}
