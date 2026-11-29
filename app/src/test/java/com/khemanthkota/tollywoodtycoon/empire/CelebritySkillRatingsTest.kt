package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CelebritySkillRatingsTest {
    @Test fun chartRatingsAreBoundedAndCoverTheRoleSpecificSkills() {
        val performerLabels = listOf(
            "Acting", "Comedy", "Emotion", "Action", "Dance", "Dialogue",
            "Romance", "Presence", "Professionalism", "Audience"
        )
        val directorLabels = listOf(
            "Storytelling", "Genre craft", "Budget discipline",
            "Creativity", "Schedule management", "Talent direction"
        )
        Talent.entries.forEach { talent ->
            val profile = talent.profile()
            assertEquals(performerLabels, profile.ratings.map { it.label })
            assertEquals(talent.skill, profile.ratings.first().score)
            assertEquals(talent.appeal, profile.ratings.last().score)
            assertEquals(2, profile.specialties.distinct().size)
            assertTrue(profile.ratings.all { it.score in 0..100 })
        }
        Director.entries.forEach { director ->
            val profile = director.profile()
            assertEquals(director, profile.director)
            assertEquals(directorLabels, profile.ratings.map { it.label })
            assertEquals(director.skill, profile.ratings.first().score)
            assertTrue(profile.ratings.all { it.score in 0..100 })
        }
    }

    @Test fun visiblePerformerSpecialtiesChangeOriginalFilmQualityAndPreserveCosts() {
        val career = Career(seed = 42)
        val lead = Talent.NEWCOMER
        val primary = lead.profile().specialties.first()
        val secondary = lead.profile().specialties.last()
        val other = Genre.ACTION
        fun release(genre: Genre): FilmResult {
            val plan = FilmPlan("Film", genre, lead, Director.DEBUT, 200)
            return EmpireEngine.finish(career, EmpireEngine.start(career, plan, originalPremise = "A reunion changes everything.")).second
        }

        val againstType = release(other)
        assertEquals(againstType.quality + 3, release(primary).quality)
        assertEquals(againstType.quality + 1, release(secondary).quality)
        assertEquals(againstType.cost, release(primary).cost)
    }
}
