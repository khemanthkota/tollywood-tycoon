package com.khemanthkota.tollywoodtycoon.empire

internal data class Vendor(val id:String,val role:FilmCraft,val tier:Int,val skill:Int,val years:Int,val reliability:Int,val kit:String,val capacity:Int,val dayRate:Int,val terms:String){
 fun open(day:Int)= (day/7+role.ordinal*3+tier*5)%100<reliability
}
private val salaries=listOf(4,0,4,5,5,3,3,5,4,0,3,5,4,4,4,3,5,6,5,4,4,4,4,4,4,3,4,5,3)
internal val catalog=FilmCraft.entries.filter{it !in contractedTalentCrafts}.associateWith{r->
 (0..3).map{t->Vendor("N1-"+r.ordinal+"-"+t,r,t,listOf(70,75,83,91)[t],listOf(2,5,9,15)[t],listOf(90,94,97,99)[t],
 r.name+"-"+listOf("portable","studio","pro","redundant")[t],listOf(20,45,90,180)[t],salaries[r.ordinal]*listOf(5000,5750,7500,10000)[t],
 when(r.ordinal){7,8,10,13,24,25->"day";3,6,28->"hybrid";2,22,23->"fixed";else->"units"})}}
internal val vendors=catalog.values.flatten().associateBy{it.id}

internal fun Production.supplierSkill(role: FilmCraft) = vendors[craftSuppliers[role]]?.skill

/** Rates in rupees. Round the pooled invoice once, allocating spare lakhs by largest remainder. */
internal class StoryPackages(movie: Production, d: CatalogStory, day: Int, assets: CraftAssets,
                             busy: Collection<FilmCraft>, reserved: Set<String>) {
    override fun equals(other: Any?) = other is StoryPackages && other.quotes==quotes && other.optional==optional
    override fun hashCode() = quotes.hashCode()
    private val shoot = movie.duration(1)
    private val w = d.work
    private val small = w[7] <= 30 && w[1]+w[2] == 0
    private val pages = (d.runtime+14)/15
    private val cast = d.roles.size + 2
    private val sites = d.locations
    private val units = listOf(
        pages/3, 0, (d.roles.size-movie.plan.supportingCast.size+d.background+4)/5, (shoot+2)/3 + sites, sites + w[0]*2, cast, sites,
        shoot, if(small) sites else shoot, 0, if(small) cast else shoot, w[2]*2+w[1], w[5]*2,
        shoot, w[0]*4, w[0]+sites/2, maxOf(pages,d.days[2]/4), (w[3]+2)/3, 2+w[4]*2,
        pages, cast/2, pages/2, 4+w[6], 3+sites/2, if(small) 0 else shoot,
        if(small) 0 else cast, w[4], w[1]+w[2], sites+shoot*w[8]/100
    )
    private val needs = productionCraftNeeds(movie)
    val optional = catalog.keys.filter { units[it.ordinal]==0 && it !in needs }
    private val quotes = mutableMapOf<Pair<FilmCraft,CraftInvestment>,CraftQuote>()
    fun lookup(role:FilmCraft, source:CraftInvestment) = quotes[role to source]

    init {
        val basis = movie.plan.pricing
        for (source in listOf(CraftInvestment.FREELANCE,CraftInvestment.OUTSOURCED)) {
            val pool = mutableMapOf<FilmCraft,Pair<Vendor,Long>>()
            for ((role,options) in catalog) {
                val count = maxOf(1,units[role.ordinal])
                val minSkill = when {
                    source == CraftInvestment.OUTSOURCED -> 91
                    role in needs || d.importance.getValue(role)>=85 -> 83
                    d.importance.getValue(role)>=65 -> 75
                    else -> 70
                }
                val vendor = options.firstOrNull { it.id !in reserved && it.open(day) && it.skill>=minSkill &&
                    (it.capacity>=count || it.tier==3) } ?: continue
                val kit = when {
                    small && sites<=3 && w[0]<=2 -> 0 // portable kit included for a single unit
                    role !in busy && assets.level(role,CraftAssetKind.EQUIPMENT)!=null -> 0
                    role in setOf(FilmCraft.CINEMATOGRAPHY,FilmCraft.PRODUCTION_SOUND,FilmCraft.LIGHTING) -> shoot*3000
                    else -> 0
                }
                val materials = when(role) {
                    FilmCraft.SET_CONSTRUCTION -> w[0]*100000
                    FilmCraft.COSTUME -> cast*10000
                    FilmCraft.LOCATION -> sites*25000
                    else -> 0
                }
                // On a single unit, wardrobe and make-up fittings can be paired on one call sheet.
                val days = if(small && role in setOf(FilmCraft.COSTUME,FilmCraft.MAKEUP)) (count+1)/2 else count
                val price = (vendor.dayRate.toLong()*days+kit+materials)*basis/1000000
                if(role in optional) quotes[role to source] = CraftQuote(((price+99999)/100000).toInt(),vendor.id)
                else pool[role] = vendor to price
            }
            val extra = (pool.values.sumOf { it.second%100000 }+99999)/100000
            pool.entries.sortedByDescending { it.value.second%100000 }.forEachIndexed { index,(role,pair) ->
                val fee = (pair.second/100000).toInt()+if(index<extra) 1 else 0
                val floor = if(source==CraftInvestment.OUTSOURCED) lookup(role,CraftInvestment.FREELANCE)?.fee ?: 0 else 0
                quotes[role to source] = CraftQuote(maxOf(fee,floor),pair.first.id)
            }
        }
    }
}
// Unindexed lakh quote. Setup, then meals and unit support per crew-day.
// Cast, travel, locations, equipment and department labor already have separate invoice lines.
internal fun FilmPlan.scoped(script: StoryScript?): FilmPlan {
    val d = script?.detail ?: return this
    if(pricing==0 || operationsQuote!=null) return this
    val crewDays = d.work[7].toLong()*d.days[1]
    return copy(ensemble=ensembleQuote(d), operationsQuote=2+((crewDays*400+99999)/100000).toInt())
}
