package com.khemanthkota.tollywoodtycoon.empire

internal data class GenerationalRoster(val performers: List<Talent>, val directors: List<Director>) {
    companion object {
        private val actors = Schedule(Talent.entries.filter { it.role == LeadRole.ACTOR }, 30,
            Talent::debutYear, Talent::requiredFilms) { it.profile().ageAt(0) }
        private val actresses = Schedule(Talent.entries.filter { it.role == LeadRole.ACTRESS }, 60,
            Talent::debutYear, Talent::requiredFilms) { it.profile().ageAt(0) }
        private val directors = Schedule(Director.entries, 25, Director::debutYear, Director::requiredFilms) {
            it.profile().ageAt(0)
        }

        fun onDay(day: Int, seed: Int): GenerationalRoster {
            val year = (empireCalendarYear(day) - empireCalendarYear(0)).coerceAtLeast(0)
            return GenerationalRoster(actors.active(year, seed) + actresses.active(year, seed),
                directors.active(year, seed))
        }
    }
}

private class Schedule<T : Enum<T>>(
    entries: List<T>,
    size: Int,
    private val debut: (T) -> Int,
    private val requiredFilms: (T) -> Int,
    private val initialAge: (T) -> Int,
) {
    private val opening = entries.filter { debut(it) == 0 }.take(size)
    private val newcomers = entries.filter { debut(it) > 0 }.sortedBy(debut)

    fun active(year: Int, seed: Int): List<T> {
        val active = opening.toMutableList()
        for (newcomer in newcomers.takeWhile { debut(it) <= year }) {
            // Keep accessible contacts while established performers retire at different career stages.
            val retirement = active.filter { requiredFilms(it) > 0 || debut(it) > 0 }
                .maxByOrNull { person ->
                    debut(newcomer) - debut(person) + initialAge(person) +
                        Math.floorMod(seed xor person.name.hashCode(), 13)
                } ?: continue
            active.remove(retirement)
            active.add(newcomer)
        }
        return active
    }
}
