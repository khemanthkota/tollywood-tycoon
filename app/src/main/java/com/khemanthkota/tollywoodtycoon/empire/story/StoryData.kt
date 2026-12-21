package com.khemanthkota.tollywoodtycoon.empire

import java.util.zip.GZIPInputStream
import kotlin.math.roundToInt
import org.json.JSONObject

// Quotes are in whole lakh throughout the native ledger. The catalog is advisory,
// never a second invoice for cast, crew, equipment or rights.
internal class CatalogStory(row: JSONObject) {
    val id = row.getString("id")
    val title = row.getString("title")
    val genre = Genre.valueOf(row.getString("genre"))
    val fee = row.getDouble("fee").roundToInt().coerceAtLeast(1)
    val writer = row.getString("writer")
    val lead = row.getString("lead")
    val partner = row.getString("partner")
    val premise = row.getString("premise")
    val quality = row.getDouble("quality").roundToInt()
    val runtime = row.getInt("runtime")
    val work = List(9) { row.getJSONArray("workload").getInt(it) }
    val importance = FilmCraft.entries.associateWith { row.getJSONObject("importance").getInt(it.name) }
    val locations = row.getInt("locations")
    val days = List(3) { row.getJSONArray("days").getInt(it) }
    val minimum = row.getDouble("minimum")
    val recommended = row.getDouble("recommended")
    val premium = row.getDouble("premium")
    val scope = when (row.getString("scale")) {
        "Micro-budget" -> StoryProductionScope.LEAN
        "Independent" -> StoryProductionScope.STANDARD
        else -> StoryProductionScope.AMBITIOUS
    }
    val needs = row.getJSONArray("needs").let { a ->
        List(a.length()) { FilmCraft.valueOf(a.getString(it)) }.toSet()
    }
    val roles = row.getJSONArray("roles").let { a -> List(a.length(), a::getString) }
    val major = List(roles.size) { row.getJSONArray("major").getBoolean(it) }
    val background = row.getInt("support") - roles.size
    val brief get() = "${days[0]} days prep · ${days[1]} shooting · ${days[2]} post · $locations locations\n" +
        "${roles.size} named supporting · $background background performers\n" +
        "Budget guide in K CC · $minimum minimum · $recommended recommended · $premium premium"

    // Do not pay rebates against an unknown or already-discounted invoice.
    private val incidents = row.getJSONArray("events").let { a ->
        List(a.length()) { index ->
            val item = a.getJSONArray(index)
            val options = item.getJSONArray(4)
            val event = ProductionEvent(item.getString(0), EventStage.entries[item.getInt(1)],
                item.getString(2), List(options.length()) { i ->
                    val option = options.getJSONArray(i)
                    val amount = option.getDouble(2)
                    EventChoice(option.getString(0), option.getString(1),
                        if (amount <= 0) 0 else amount.roundToInt().coerceAtLeast(1),
                        option.getDouble(3).roundToInt(), option.getInt(4))
                })
            event to item.getDouble(3)
        }
    }
    fun find(key: String) = incidents.firstOrNull { it.first.id == key }?.first
    fun selected(stage: EventStage, seed: Int) = incidents.filter { (event, probability) ->
        event.stage == stage && kotlin.random.Random(seed xor event.id.hashCode()).nextDouble() < probability
    }.map { it.first }
}

internal object StoryData {
    private val rows by lazy {
        val input = requireNotNull(javaClass.getResourceAsStream("/cinema/stories.jsonl.gz"))
        GZIPInputStream(input).bufferedReader().useLines { lines ->
            lines.map { CatalogStory(JSONObject(it)) }.associateBy { it.id }
        }
    }
    fun get(key: String) = rows.getValue(key)
    fun find(key: String) = if (key.startsWith("CE-")) rows[key.substringBefore("-I")]?.find(key) else null
}

internal val StoryScript.detail: CatalogStory?
    get() = if (name.startsWith("CE_")) StoryData.get(name.replace('_', '-')) else null

internal fun Production.duration(stage: Int): Int {
    val days = script?.detail?.days?.getOrNull(stage)
        ?: return ProductionEventSchedule.plannedStageDuration(stage, plan.creativeControl)
    return (days + if (stage == 0) plan.creativeControl.preproductionDaysAdjustment else 0).coerceAtLeast(1)
}
