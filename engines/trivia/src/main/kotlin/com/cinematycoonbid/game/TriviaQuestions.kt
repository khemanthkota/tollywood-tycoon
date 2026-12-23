package com.cinematycoonbid.game

import java.text.Normalizer
import java.util.Locale

data class TriviaQuestion(
    val industry: String,
    val difficulty: String,
    val prompt: String,
    val options: List<String>,
    val correct: Int,
    val visual: String = "",
    val kind: String = "text",
    val id: String = "",
    val category: String = "",
    val language: String = "",
    val topics: List<String> = emptyList(),
) {
    val answer: String get() = options[correct]
    // Comparison keys are reused across thousands of candidate checks per round.
    internal val promptKey by lazy(LazyThreadSafetyMode.NONE) { triviaKey(prompt) }
    internal val answerKey by lazy(LazyThreadSafetyMode.NONE) { triviaKey(answer) }
    internal val words by lazy(LazyThreadSafetyMode.NONE) {
        "$promptKey $answerKey".split(" ").filter { it.isNotEmpty() && it !in triviaStopWords }.toSet()
    }
    internal fun reveals(other: TriviaQuestion): Boolean =
        other.answerKey.length >= 4 && " ${other.answerKey} " in " $promptKey "
}

private val triviaStopWords = setOf("the", "a", "an", "of", "in", "which", "who", "what", "was", "is", "these", "film", "films",
    "movie", "did", "by", "for", "and", "both", "to", "this")

data class TriviaCategory(val id: String, val name: String)

private val triviaSeparators = Regex("[^\\p{L}\\p{N}]+")
internal fun triviaKey(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFKC).lowercase(Locale.ROOT)
        .replace(triviaSeparators, " ").trim()

internal val triviaLevels = listOf("easy", "medium", "hard")

/** A scored question needs four distinct options, exactly one listed answer, and a prompt that does not contain it. */
internal fun TriviaQuestion.isPlayable(): Boolean =
    difficulty in triviaLevels && options.size == 4 && correct in options.indices && promptKey.isNotEmpty() &&
        options.map(::triviaKey).toSet().let { it.size == 4 && "" !in it } && !reveals(this)

/** Validated questions grouped by category, in manifest order. */
class TriviaBank(val categories: List<TriviaCategory>, questions: List<TriviaQuestion>) {
    val pools: Map<String, List<TriviaQuestion>> = categories.associate { category ->
        category.id to questions.filter { it.category == category.id && it.isPlayable() }
    }
    val byId: Map<String, TriviaQuestion> = pools.values.flatten().associateBy { it.id }
    val size: Int get() = byId.size
}
