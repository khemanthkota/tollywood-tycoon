package com.khemanthkota.tollywoodtycoon.empire

import kotlin.random.Random

/** Stable identity independent of the predefined casting roster. */
data class NewcomerProfile(
    val id: String,
    val displayName: String,
    val role: LeadRole,
    val debutDay: Int,
    val ageAtDebut: Int,
    val acting: Int,
    val athletic: Int,
    val dance: Int,
    val emotional: Int,
    val youthAppeal: Int,
    val potential: Int,
    val popularity: Int,
    val films: Int = 0
) {
    val feeLakh: Int get() = 3 + popularity * popularity / 100
    fun afterRelease(performance: Int, audienceResponse: Int): NewcomerProfile {
        val response = audienceResponse.coerceIn(0, 100)
        val skill = performance.coerceIn(0, 100)
        val gain = ((response - 50) / 5 + (skill - 50) / 10).coerceIn(-8, 15)
        return copy(popularity = (popularity + gain).coerceIn(0, 100),
            acting = (acting + if (skill >= 60 && acting < potential) 1 else 0).coerceAtMost(100),
            films = films + 1)
    }
}

object NewcomerFactory {
    fun create(seed: Int, sequence: Int, day: Int, role: LeadRole, name: String): NewcomerProfile {
        require(sequence >= 0 && day >= 0 && name.isNotBlank())
        val random = Random(seed.toLong() * 1000003L + sequence)
        val acting = random.nextInt(40, 86)
        return NewcomerProfile(
            id = "newcomer-$seed-$sequence", displayName = name, role = role,
            debutDay = day, ageAtDebut = random.nextInt(18, 31), acting = acting,
            athletic = random.nextInt(25, 96), dance = random.nextInt(25, 96),
            emotional = random.nextInt(35, 96), youthAppeal = random.nextInt(35, 96),
            potential = random.nextInt(acting, 101), popularity = random.nextInt(3, 21)
        )
    }
}

/** Reconstructible intake schedule; callers retain existing profiles and career progress. */
object NewcomerIntake {
    const val INTERVAL_DAYS = 180
    fun due(seed: Int, gameDay: Int, existing: List<NewcomerProfile>,
            nameFor: (Int, LeadRole) -> String): List<NewcomerProfile> {
        require(gameDay >= 0)
        val known = existing.map { it.id }.toHashSet()
        val additions = mutableListOf<NewcomerProfile>()
        for (wave in 1..(gameDay / INTERVAL_DAYS)) {
            for ((index, role) in listOf(LeadRole.ACTOR, LeadRole.ACTRESS).withIndex()) {
                val sequence = (wave - 1) * 2 + index
                if ("newcomer-$seed-$sequence" !in known) {
                    additions.add(NewcomerFactory.create(seed, sequence,
                        wave * INTERVAL_DAYS, role, nameFor(sequence, role)))
                }
            }
        }
        return additions
    }
}
