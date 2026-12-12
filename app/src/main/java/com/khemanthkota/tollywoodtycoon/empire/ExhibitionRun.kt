package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject
import kotlin.math.roundToInt

/** The settlement forecast stays in the save while the public film record tracks collections to date. */
data class ExhibitionRun(
    val targetGross: Int,
    val targetStudioShare: Int,
    val daysCollected: Int = 0,
    val distribution: LiveDistribution? = null,
    val ottBonus: TheatricalOttBonus? = null,
    val recordedDailyGross: List<Int> = emptyList(),
    val track: Track? = null,
    val ledger: Sales? = null,
) {
    init {
        require(targetGross >= 0 && targetStudioShare in 0..targetGross && daysCollected in 0..DURATION)
    }

    val complete: Boolean get() = daysCollected == DURATION

    internal fun encode() = JSONObject().put("gross", targetGross)
        .put("share", targetStudioShare).put("days", daysCollected).put("distribution", distribution?.encode())
        .put("route",track?.encode()).put("admissionsV1",ledger?.saveSales()).put("ottBonus", ottBonus?.encode()).put("recordedDailyGross", org.json.JSONArray(recordedDailyGross))

    internal fun collect(film: FilmResult, day: Int, allocatedScreens: Int? = null): FilmResult {
        val elapsed = (day.toLong() - film.actualReleaseDay + 1).coerceIn(0L, DURATION.toLong()).toInt()
        if (elapsed <= daysCollected) return film
        val deployment = distribution
        val screens = allocatedScreens ?: deployment?.openingScreens
        val capacity = if (deployment != null && screens != null) {
            (screens.toDouble() / deployment.openingScreens).coerceIn(0.0, 1.5)
        } else 1.0
        var gross = film.gross
        var revenue = film.revenue
        val daily = recordedDailyGross.toMutableList()
        for (collected in daysCollected + 1..elapsed) {
            val collectionDay = film.actualReleaseDay.toLong() + collected - 1
            val promoted = deployment?.promotionThrough?.let { through ->
                collectionDay <= through && collectionDay > through.toLong() - LiveDistribution.PROMOTION_DAYS
            } ?: false
            val exposure = capacity * if (promoted) 1.25 else 1.0
            val grossDelta = total(targetGross, collected) - total(targetGross, collected - 1)
            val receipts = total(targetStudioShare, collected) - total(targetStudioShare, collected - 1)
            val collectedGross = (grossDelta * exposure).roundToInt()
            daily.add(collectedGross)
            gross = Math.addExact(gross, collectedGross)
            revenue = Math.addExact(revenue, (receipts * exposure).roundToInt())
        }
        return film.copy(
            gross = gross,
            revenue = revenue,
            exhibition = copy(daysCollected = elapsed, recordedDailyGross = daily,
                distribution = deployment?.copy(lastScreens = screens ?: deployment.lastScreens)),
        )
    }

    private fun total(amount: Int, days: Int): Int =
        (amount.toLong() * cumulativeWeight[days] / cumulativeWeight.last()).toInt()

    companion object {
        const val DURATION = 28
        private val cumulativeWeight = (0 until DURATION).runningFold(0) { weight, index ->
            weight + when (index) {
                0 -> 17
                1 -> 14
                2 -> 12
                in 3..6 -> 5
                in 7..13 -> 3
                in 14..20 -> 2
                else -> 1
            }
        }

        internal fun decode(json: JSONObject?): ExhibitionRun? = json?.let {
            ExhibitionRun(it.getInt("gross"), it.getInt("share"), it.getInt("days"),
                LiveDistribution.decode(it.optJSONObject("distribution")),
                TheatricalOttBonus.decode(it.optJSONObject("ottBonus")),
                it.optJSONArray("recordedDailyGross")?.let { days ->
                    (0 until days.length().coerceAtMost(DURATION)).map { index -> days.getInt(index) }
                }.orEmpty(),it.optJSONObject("route")?.let(Track::decode),it.optJSONObject("admissionsV1")?.restoreSales())
        }

        internal fun open(projected: FilmResult, forecast: ReleaseForecast? = null, ottBonus: TheatricalOttBonus? = null): FilmResult {
            if (projected.gross <= 0) return projected
            val distribution = forecast?.takeIf { it.availableScreens > 0 }?.let {
                LiveDistribution(it.availableScreens, (it.availableScreens - it.studioScreens).coerceIn(0, 100), it.studioScreens)
            }
            val run = ExhibitionRun(projected.gross, projected.revenue - projected.rights, distribution = distribution, ottBonus = ottBonus)
            return run.collect(projected.copy(gross = 0, revenue = projected.rights, exhibition = run), projected.actualReleaseDay)
        }
    }
}

internal fun Sales.saveSales()=JSONObject().apply{
 for((key,arr) in listOf("sold" to sold,"cap" to cap,"screens" to screens,"adv" to adv,"shows" to shows))put(key,org.json.JSONArray(arr.toList()))
 put("cash",org.json.JSONArray(cash.toList()))
 put("hire",org.json.JSONArray(hire.toList()))
 put("fees",fees)
}
internal fun JSONObject.restoreSales():Sales{
 val o=Sales()
 for((key,arr) in listOf("sold" to o.sold,"cap" to o.cap,"screens" to o.screens,"adv" to o.adv,"shows" to o.shows)){
 val a=getJSONArray(key);require(a.length()==28)
 for(i in arr.indices)arr[i]=a.getInt(i)
 }
 for(i in 0..27){
 o.cash[i]=getJSONArray("cash").getLong(i)
 o.hire[i]=getJSONArray("hire").getLong(i)
 require(o.adv[i] in 0..o.sold[i] && o.sold[i]<=o.cap[i] && o.hire[i] in 0..o.cash[i])
 }
 o.dates=o.cap.count{it>0}
 o.fees=getLong("fees");require(o.fees>=0)
 return o
}
