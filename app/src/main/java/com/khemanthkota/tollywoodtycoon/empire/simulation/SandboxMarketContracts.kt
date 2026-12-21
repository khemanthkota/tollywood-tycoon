package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONObject

/** Fictional sandbox distributor contracts: greater studio share trades off against reach. */
internal enum class SandboxDistributor(val label:String,val share:Int?,val screenCap:Int) {
    STANDARD("Studio-wide distributor",null,100),
    REGIONAL("Regional distributor",50,75),
    INDEPENDENT("Independent release",55,50)
}

internal data class SandboxOttQuote(val round:Int,val deal:RightsNegotiation) {
    fun encode()=JSONObject().put("round",round).put("buyer",deal.offer.buyer)
        .put("amount",deal.offer.guaranteedLakh).put("window",deal.offer.theatricalWindowDays)
        .put("counters",deal.rounds).put("status",deal.status.name)
    companion object {
        fun decode(j:JSONObject)=SandboxOttQuote(j.getInt("round"),
            RightsNegotiation(RightsOffer(j.getString("buyer"),RightsCategory.OTT,j.getInt("amount"),
                theatricalWindowDays=j.getInt("window")),j.getInt("counters"),DealStatus.valueOf(j.getString("status"))))
    }
}
internal fun SandboxLiveRelease.ottFilm(spec:EmpireSimulationSpec)=FilmResult(
    spec.title,quality,grossLakh,recognizedRights,studioShareLakh+recognizedRights,totalCost,0,
    actualReleaseDay=releaseDay,ottSold=rights>0,genre=spec.genre)

internal fun SandboxLiveRelease.ottOffers(spec:EmpireSimulationSpec,day:Int):List<RightsNegotiation>{
    // Final settled results remain immutable. Negotiate during the theatrical run.
    if(direct||theatricalComplete||rights>0||day-releaseDay !in 7 until ExhibitionRun.DURATION)return emptyList()
    val round=(day-releaseDay-7)/14
    return PostReleaseStreaming.offers(ottFilm(spec),releaseDay,day,false).map { offer->
        ottQuotes[offer.buyer]?.takeIf{it.round==round}?.deal ?: RightsNegotiation(offer)
    }
}
