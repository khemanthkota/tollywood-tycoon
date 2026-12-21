package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.roundToInt

/** Illustrative genre-specific director briefs, not real cinematography/engineering standards. */
internal fun SandboxEquipmentType.brief(genre:Genre):SandboxEquipmentSample=when(this){
    SandboxEquipmentType.CAMERA -> when(genre){
        Genre.ACTION -> SandboxEquipmentSample(.68f,.25f)
        Genre.COMEDY -> SandboxEquipmentSample(.50f,.38f)
        Genre.ROMANCE -> SandboxEquipmentSample(.50f,.80f)
        Genre.THRILLER -> SandboxEquipmentSample(.35f,.65f)
        Genre.DRAMA -> SandboxEquipmentSample(.50f,.65f)
    }
    SandboxEquipmentType.LIGHT -> when(genre){
        Genre.ACTION -> SandboxEquipmentSample(.72f,.28f)
        Genre.COMEDY -> SandboxEquipmentSample(.86f,.50f)
        Genre.ROMANCE -> SandboxEquipmentSample(.62f,.82f)
        Genre.THRILLER -> SandboxEquipmentSample(.30f,.24f)
        Genre.DRAMA -> SandboxEquipmentSample(.54f,.55f)
    }
    SandboxEquipmentType.AUDIO -> SandboxEquipmentSample(.60f,.55f)
    SandboxEquipmentType.EDIT -> when(genre){
        Genre.ACTION,Genre.THRILLER -> SandboxEquipmentSample(.70f,.75f)
        else -> SandboxEquipmentSample(.50f,.33f)
    }
    SandboxEquipmentType.GRADE -> when(genre){
        Genre.ACTION -> SandboxEquipmentSample(.63f,.60f)
        Genre.COMEDY -> SandboxEquipmentSample(.78f,.72f)
        Genre.ROMANCE -> SandboxEquipmentSample(.65f,.69f)
        Genre.THRILLER -> SandboxEquipmentSample(.32f,.34f)
        Genre.DRAMA -> SandboxEquipmentSample(.52f,.45f)
    }
}
internal fun SandboxEquipmentSample.briefScore(target:SandboxEquipmentSample):Int {
    require(first.isFinite() && second.isFinite() && first in 0f..1f && second in 0f..1f)
    val distance=(abs(first-target.first)+abs(second-target.second))/2f
    return when {
        distance<=.15f -> 1
        distance>=.38f -> -1
        else -> 0
    }
}

/** At most one quality point per operation type, even with several audio/camera departments. */
internal fun sandboxEquipmentQualityAdjustment(
    settings:Map<FilmCraft,SandboxEquipmentSample>,assets:CraftAssets?,genre:Genre
):Int {
    val ready=assets?.sandboxReadyRoles().orEmpty()
    return settings.entries.filter { it.key in ready && it.key.sandboxEquipmentType()!=null }
        .groupBy { it.key.sandboxEquipmentType()!! }.entries.sumOf { (type,rows) ->
            rows.map { it.value.briefScore(type.brief(genre)) }.average().roundToInt()
        }.coerceIn(-5,5)
}
internal fun encodeSandboxEquipmentSettings(settings:Map<FilmCraft,SandboxEquipmentSample>):JSONObject=JSONObject().apply {
    settings.forEach { (craft,sample) ->
        put(craft.name,JSONObject().put("first",sample.first.toDouble()).put("second",sample.second.toDouble()))
    }
}
internal fun decodeSandboxEquipmentSettings(json:JSONObject?):Map<FilmCraft,SandboxEquipmentSample> =
    FilmCraft.entries.mapNotNull { craft ->
        val row=json?.optJSONObject(craft.name) ?: return@mapNotNull null
        if(craft.sandboxEquipmentType()==null)return@mapNotNull null
        val first=row.getDouble("first").toFloat();val second=row.getDouble("second").toFloat()
        require(first.isFinite() && second.isFinite() && first in 0f..1f && second in 0f..1f)
        craft to SandboxEquipmentSample(first,second)
    }.toMap()
