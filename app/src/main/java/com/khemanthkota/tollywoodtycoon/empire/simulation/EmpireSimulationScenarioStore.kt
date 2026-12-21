package com.khemanthkota.tollywoodtycoon.empire

import android.content.Context
import org.json.JSONObject
import org.json.JSONArray
import java.util.UUID

internal data class SavedSimulationScenario(val id:String,val spec:EmpireSimulationSpec)

internal fun EmpireSimulationSpec.encodeScenario():JSONObject = JSONObject().apply {
    put("version",1);put("title",title);put("actor",actor.name);put("actress",actress.name)
    put("director",director.name);put("genre",genre.name);put("story",story?.name ?: "")
    put("target",targetBudget);put("crew",crew.name);put("day",releaseDay)
    put("screens",availableScreens);put("competitors",competitors);put("demand",demandPercent)
    put("holiday",holiday);put("opening",openingPrice.name);put("later",laterPrice.name)
    put("reach",reach.name);put("window",window);put("incident",incident?.name ?: "")
    put("extra",extraExpense);put("delay",additionalDelay);put("rights",rightsFee)
    put("streamingWindowDays",streamingWindowDays);put("direct",directStreaming);put("seed",seed);put("runs",repetitions)
    campusAssets?.let { put("campusAssets",it.encode()) }
    if(equipmentSettings.isNotEmpty())put("equipmentSettings",encodeSandboxEquipmentSettings(equipmentSettings))
    if(stageQuality!=0)put("stageQuality",stageQuality)
}

internal fun decodeSimulationScenario(j:JSONObject):EmpireSimulationSpec {
    require(j.getInt("version")==1) { "Unsupported saved scenario version." }
    return EmpireSimulationSpec(
        title=j.getString("title"),actor=Talent.valueOf(j.getString("actor")),
        actress=Talent.valueOf(j.getString("actress")),director=Director.valueOf(j.getString("director")),
        genre=Genre.valueOf(j.getString("genre")),story=j.getString("story").takeIf { it.isNotEmpty() }?.let(StoryScript::valueOf),
        targetBudget=j.getInt("target"),crew=CraftInvestment.valueOf(j.getString("crew")),
        releaseDay=j.getInt("day"),availableScreens=j.getInt("screens"),competitors=j.getInt("competitors"),
        demandPercent=j.getInt("demand"),holiday=j.getBoolean("holiday"),
        openingPrice=Price.valueOf(j.getString("opening")),laterPrice=Price.valueOf(j.getString("later")),
        reach=Reach.valueOf(j.getString("reach")),window=j.getInt("window"),
        incident=j.getString("incident").takeIf { it.isNotEmpty() }?.let(Response::valueOf),
        extraExpense=j.getInt("extra"),additionalDelay=j.getInt("delay"),rightsFee=j.getInt("rights"),
        directStreaming=j.getBoolean("direct"),seed=j.getInt("seed"),repetitions=j.getInt("runs"),
        campusAssets=j.optJSONObject("campusAssets")?.let { CraftAssets.decode(it) },
        equipmentSettings=decodeSandboxEquipmentSettings(j.optJSONObject("equipmentSettings")),
        stageQuality=j.optInt("stageQuality",0),streamingWindowDays=j.optInt("streamingWindowDays",28))
}

/** Separate preferences file, no modification of career slots or studio saves. */
internal class EmpireSimulationScenarioStore(context:Context) {
    private val prefs=context.getSharedPreferences("cinema_empire_simulation_scenarios_v1",Context.MODE_PRIVATE)
    fun list():List<SavedSimulationScenario> {
        val items=JSONArray(prefs.getString("scenarios","[]") ?: "[]")
        return List(items.length()) { index ->
            val row=items.getJSONObject(index)
            SavedSimulationScenario(row.getString("id"),decodeSimulationScenario(row.getJSONObject("spec")))
        }
    }
    private fun write(items:List<SavedSimulationScenario>):Boolean {
        val array=JSONArray()
        items.forEach { array.put(JSONObject().put("id",it.id).put("spec",it.spec.encodeScenario())) }
        return prefs.edit().putString("scenarios",array.toString()).commit()
    }
    fun save(spec:EmpireSimulationSpec):Boolean = write(listOf(SavedSimulationScenario(UUID.randomUUID().toString(),spec))+list())
    fun delete(id:String):Boolean = write(list().filterNot { it.id==id })
}
