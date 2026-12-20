package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test

class EmpireSimulationEngineTest {
    private val base=EmpireSimulationSpec("QA sandbox",
        Talent.entries.filter { it.role==LeadRole.ACTOR }.maxBy { it.requiredFilms },
        Talent.entries.filter { it.role==LeadRole.ACTRESS }.maxBy { it.requiredFilms },
        Director.entries.maxBy { it.requiredFilms },Genre.ACTION,StoryScript.LAST_CONVOY,
        targetBudget=0,repetitions=2,seed=41)
    @Test fun unrestrictedRosterAndBudgetTargetDoNotBlockRuns() {
        val report=EmpireSimulationEngine.run(base)
        assertEquals(2,report.samples.size)
        assertEquals(0,report.withinTarget)
        report.samples.forEach {
            assertEquals(28,it.dailyGross.size)
            assertEquals(it.gross,it.dailyGross.sum())
            assertEquals(it.studioShare.toLong()+it.rights-it.cost,it.profit)
            assertTrue(it.quality in 0..100)
        }
        assertEquals(report,EmpireSimulationEngine.run(base))
    }
    @Test fun expensiveUnrestrictedMovieRunsEvenWithZeroBudgetTarget() {
        val expensive=base.copy(
            actor=Talent.entries.filter { it.role==LeadRole.ACTOR }.maxBy { it.fee },
            actress=Talent.entries.filter { it.role==LeadRole.ACTRESS }.maxBy { it.fee },
            director=Director.entries.maxBy { it.fee },
            extraExpense=100000,availableScreens=0,repetitions=1)
        val zero=EmpireSimulationEngine.run(expensive)
        val funded=EmpireSimulationEngine.run(expensive.copy(targetBudget=10000))
        assertEquals(1,zero.samples.size)
        assertTrue(zero.samples.single().cost>=100000)
        assertEquals(0,zero.withinTarget)
        assertEquals(zero.samples,funded.samples)
    }
    @Test fun conditionsChangeCostsAndAvailabilityWithoutTouchingCareer() {
        val noScreens=EmpireSimulationEngine.run(base.copy(availableScreens=0,repetitions=1)).samples.single()
        assertEquals(0,noScreens.gross)
        assertEquals(0,noScreens.studioShare)
        val extra=EmpireSimulationEngine.run(base.copy(availableScreens=0,repetitions=1,extraExpense=75)).samples.single()
        assertEquals(noScreens.cost+75,extra.cost)
        assertEquals(noScreens.profit-75,extra.profit)
        val streaming=EmpireSimulationEngine.run(base.copy(directStreaming=true,rightsFee=300,additionalDelay=12,repetitions=1)).samples.single()
        assertEquals(300,streaming.rights)
        assertEquals(0,streaming.gross)
        assertEquals(base.releaseDay+12,streaming.releaseDay)
        assertTrue(streaming.dailyGross.isEmpty())
    }

    @Test fun matchedComparisonLocksMarketButKeepsMovieChoices() {
        val control=base.copy(releaseDay=12,availableScreens=0,competitors=4,holiday=true,
            incident=Response.REPAIR,additionalDelay=9,openingPrice=Price.Premium,repetitions=2)
        val candidate=base.copy(title="Alternate",availableScreens=100,releaseDay=200,extraExpense=75,seed=99,repetitions=3)
        val pair=EmpireSimulationEngine.compare(control,candidate)
        assertEquals(3,pair.deltas.size)
        assertEquals(99,pair.baseline.spec.seed)
        assertEquals(0,pair.challenger.spec.availableScreens)
        assertEquals(12,pair.challenger.spec.releaseDay)
        assertEquals(Price.Premium,pair.challenger.spec.openingPrice)
        assertEquals(21+Response.REPAIR.delay,pair.challenger.samples.first().releaseDay)
        assertEquals(-75L,pair.averageDelta)
        assertEquals(3,pair.losses)
    }
    @Test fun targetIsOnlyBenchmarkAndIdenticalMoviesTie() {
        val pair=EmpireSimulationEngine.compare(base,base.copy(targetBudget=10000))
        assertEquals(0L,pair.averageDelta)
        assertEquals(2,pair.ties)
        assertEquals(pair.baseline.samples,pair.challenger.samples)
    }
    @Test fun allScenarioConditionsRoundTrip() {
        val spec=base.copy(crew=CraftInvestment.FREELANCE,releaseDay=350,availableScreens=75,
            competitors=5,demandPercent=140,holiday=true,openingPrice=Price.Blockbuster,
            laterPrice=Price.Affordable,reach=Reach.Wide,window=7,incident=Response.RENT,
            extraExpense=30,additionalDelay=6,rightsFee=200,directStreaming=true,seed=293,repetitions=10)
        assertEquals(spec,decodeSimulationScenario(org.json.JSONObject(spec.encodeScenario().toString())))
        assertEquals(base.copy(story=null,incident=null),decodeSimulationScenario(base.copy(story=null,incident=null).encodeScenario()))
    }
    @Test fun campusAssetsCanBeEditedAndUsedInMovieRuns() {
        val full=sandboxFullCampus(CraftCapability.WORLD_CLASS)
        assertEquals(FilmCraft.entries.size,full.levels.size)
        assertEquals(FilmCraft.entries.size-contractedTalentCrafts.size,full.sandboxReadyRoles().size)
        val reduced=full.sandboxSetTier(FilmCraft.EDITING,CraftAssetKind.EQUIPMENT,null)
        assertNull(reduced.level(FilmCraft.EDITING,CraftAssetKind.EQUIPMENT))
        assertTrue(FilmCraft.EDITING !in reduced.sandboxReadyRoles())
        val spec=base.copy(campusAssets=full,availableScreens=0,repetitions=1)
        assertEquals(spec,decodeSimulationScenario(org.json.JSONObject(spec.encodeScenario().toString())))
        val plain=EmpireSimulationEngine.run(spec.copy(campusAssets=null)).samples.single()
        val owned=EmpireSimulationEngine.run(spec).samples.single()
        assertTrue(owned.cost < plain.cost)
        assertTrue(owned.quality >= plain.quality)
    }
    @Test fun equipmentBriefAffectsMovieQualityOnlyForOwnedDepartments() {
        val full=sandboxFullCampus(CraftCapability.BASIC)
        val settings=mapOf(FilmCraft.CINEMATOGRAPHY to SandboxEquipmentType.CAMERA.brief(Genre.ACTION),
            FilmCraft.CAMERA_OPERATIONS to SandboxEquipmentType.CAMERA.brief(Genre.ACTION),
            FilmCraft.LIGHTING to SandboxEquipmentType.LIGHT.brief(Genre.ACTION))
        assertEquals(2,sandboxEquipmentQualityAdjustment(settings,full,Genre.ACTION))
        assertEquals(0,sandboxEquipmentQualityAdjustment(settings,null,Genre.ACTION))
        val poor=settings.mapValues { (_,v) -> SandboxEquipmentSample(if(v.first>.5f)0f else 1f,if(v.second>.5f)0f else 1f) }
        assertEquals(-2,sandboxEquipmentQualityAdjustment(poor,full,Genre.ACTION))
        val scenario=base.copy(actor=Talent.entries.filter{it.role==LeadRole.ACTOR}.minBy{it.skill},
            actress=Talent.entries.filter{it.role==LeadRole.ACTRESS}.minBy{it.skill},
            director=Director.entries.minBy{it.skill},story=null,campusAssets=full,availableScreens=0,repetitions=1)
        val neutral=EmpireSimulationEngine.run(scenario).samples.single()
        val configured=scenario.copy(equipmentSettings=settings)
        val good=EmpireSimulationEngine.run(configured).samples.single()
        val bad=EmpireSimulationEngine.run(scenario.copy(equipmentSettings=poor)).samples.single()
        assertEquals(neutral.quality+2,good.quality)
        assertEquals(neutral.quality-2,bad.quality)
        assertEquals(neutral.cost,good.cost)
        assertEquals(configured,decodeSimulationScenario(org.json.JSONObject(configured.encodeScenario().toString())))
    }
}
