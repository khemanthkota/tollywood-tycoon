package com.khemanthkota.tollywoodtycoon.empire

data class StudioRelationships(val scores: Map<String, Int> = emptyMap()) {
    fun score(person: String) = scores[person] ?: 50
    fun change(person: String, delta: Int): StudioRelationships {
        require(person.isNotBlank())
        return copy(scores = scores + (person to (score(person).toLong()+delta).coerceIn(0,100).toInt()))
    }
    fun gift(person: String, cost: Int): StudioRelationships {
        require(cost in 1..100)
        return change(person, (cost / 5 + 1).coerceAtMost(15))
    }
    fun platformPremium(buyer: String): Int = (score(buyer)-50)/5
}
