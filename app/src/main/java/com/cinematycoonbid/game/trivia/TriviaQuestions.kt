package com.cinematycoonbid.game

import java.text.Normalizer
import java.util.Collections
import java.util.Locale
import java.util.Random

internal data class TriviaQuestion(
    val industry: String,
    val difficulty: String,
    val prompt: String,
    val options: List<String>,
    val correct: Int,
    val visual: String = "",
    val kind: String = "text",
) {
    val answer: String get() = options[correct]

    fun shuffled(random: Random): TriviaQuestion {
        val mixed = options.toMutableList()
        Collections.shuffle(mixed, random)
        return copy(options = mixed, correct = mixed.indexOf(answer))
    }
}

private val triviaLevels = listOf("easy", "medium", "hard", "expert")
private val triviaSeparators = Regex("[^\\p{L}\\p{N}]+")
private fun triviaKey(text: String): String =
    Normalizer.normalize(text, Normalizer.Form.NFKC).lowercase(Locale.ROOT)
        .replace(triviaSeparators, " ").trim()

internal fun selectTriviaRound(
    bank: List<TriviaQuestion>,
    industry: String,
    difficulty: String,
    random: Random,
    count: Int = 10,
): List<TriviaQuestion> {
    val rank = triviaLevels.indexOf(difficulty).takeIf { it >= 0 } ?: triviaLevels.indexOf("hard")
    val candidates = bank.filter { question ->
        (industry == "all" || question.industry == industry) &&
            question.difficulty in triviaLevels && question.options.size == 4 &&
            question.correct in question.options.indices && triviaKey(question.prompt).isNotEmpty() &&
            question.options.map(::triviaKey).toSet().let { it.size == 4 && "" !in it } &&
            triviaKey(question.answer).let { answer ->
                answer.length < 4 || " $answer " !in " ${triviaKey(question.prompt)} "
            }
    }.toMutableList()
    Collections.shuffle(candidates, random)
    val seen = mutableSetOf<String>()
    return candidates.sortedBy { kotlin.math.abs(triviaLevels.indexOf(it.difficulty) - rank) }
        .asSequence()
        .filter { seen.add(triviaKey(it.prompt)) }
        .take(count)
        .map { it.shuffled(random) }
        .toList()
}
