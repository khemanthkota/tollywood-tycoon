package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject

class SandboxCampusBookingTest {
    private val spec=EmpireSimulationSpec("Movie",
        Talent.entries.first { it.role==LeadRole.ACTOR },Talent.entries.first { it.role==LeadRole.ACTRESS },
        Director.entries.first(),Genre.ACTION,null)
    private fun campus(vararg crafts:FilmCraft):CraftAssets=crafts.fold(CraftAssets()){ result,craft->
        result.sandboxSetTier(craft,CraftAssetKind.FACILITY,CraftCapability.BASIC)
            .sandboxSetTier(craft,CraftAssetKind.EQUIPMENT,CraftCapability.BASIC)
    }
    private fun ready(s:EmpireSimulationSpec,stage:SandboxStage):SandboxProductionSession {
        var session=SandboxProductionSession(s)
        repeat(stage.ordinal){
            session=session.choose(SandboxStageOption.STANDARD)
            repeat(requireNotNull(session.currentImpact).work){session=session.tick()}
        }
        return session.choose(SandboxStageOption.STANDARD)
    }
    private fun slate(a:SandboxProductionSession,b:SandboxProductionSession,enabled:Boolean=true)=
        SandboxProductionPortfolio(listOf(SandboxMovieProject("b",b),SandboxMovieProject("a",a)),
            resourceLimits=SandboxResourceLimits(campusBookings=enabled))
    @Test fun identicalOwnedPlotCannotServeTwoFilmsAtOnce(){
        val camera=FilmCraft.CINEMATOGRAPHY
        val a=ready(spec.copy(campusAssets=campus(camera)),SandboxStage.SHOOT)
        var p=slate(a,a)
        val schedule=p.resourceSchedule
        assertEquals(setOf("a"),schedule.advancing)
        assertEquals(setOf(CraftAssetKind.EQUIPMENT,CraftAssetKind.FACILITY),schedule.campusBookings.map{it.kind}.toSet())
        assertTrue(schedule.campusBookings.all{it.projectId=="a"&&it.craft==camera})
        assertEquals(2,schedule.blocked.getValue("b").size)
        repeat(SandboxStage.SHOOT.work){p=p.tickReady()}
        assertEquals(setOf("b"),p.resourceSchedule.advancing)
        assertEquals(SandboxStage.SHOOT.work,p.projects.first{it.id=="b"}.session.resourceWaitDays)
        assertTrue(p.resourceSchedule.campusBookings.all{it.projectId=="b"})
        val restored=SandboxProductionPortfolio.decode(JSONObject(p.encode().toString()))
        assertEquals(p,restored)
        assertEquals(p.resourceSchedule,restored.resourceSchedule)
    }
    @Test fun separateDepartmentsCanRunInParallelAndPartialBuildOutsources(){
        val camera=FilmCraft.CINEMATOGRAPHY
        val light=FilmCraft.LIGHTING
        val a=ready(spec.copy(campusAssets=campus(camera)),SandboxStage.SHOOT)
        val b=ready(spec.copy(campusAssets=campus(light)),SandboxStage.SHOOT)
        val p=slate(a,b)
        assertEquals(setOf("a","b"),p.resourceSchedule.advancing)
        assertEquals(setOf(camera,light),p.resourceSchedule.campusBookings.map{it.craft}.toSet())
        val partial=CraftAssets().sandboxSetTier(camera,CraftAssetKind.FACILITY,CraftCapability.BASIC)
        val q=slate(a,ready(spec.copy(campusAssets=partial),SandboxStage.SHOOT))
        assertEquals(setOf("a","b"),q.resourceSchedule.advancing)
        assertTrue(q.resourceSchedule.campusBookings.all{it.projectId=="a"})
    }
    @Test fun differentStagesAndUnrestrictedModeDoNotBlock(){
        val assets=campus(FilmCraft.CINEMATOGRAPHY,FilmCraft.EDITING)
        val a=ready(spec.copy(campusAssets=assets),SandboxStage.SHOOT)
        val b=ready(spec.copy(campusAssets=assets),SandboxStage.EDIT)
        assertEquals(setOf("a","b"),slate(a,b).resourceSchedule.advancing)
        val unlimited=slate(a,a,false).resourceSchedule
        assertEquals(setOf("a","b"),unlimited.advancing)
        assertTrue(unlimited.campusBookings.isEmpty())
    }
    @Test fun resourceBookingAtomicWhenPartOfBundleBusy(){
        val camera=FilmCraft.CINEMATOGRAPHY;val light=FilmCraft.LIGHTING
        val a=ready(spec.copy(campusAssets=campus(camera)),SandboxStage.SHOOT)
        val b=ready(spec.copy(campusAssets=campus(camera,light)),SandboxStage.SHOOT)
        val c=ready(spec.copy(campusAssets=campus(light)),SandboxStage.SHOOT)
        val p=slate(a,b).copy(projects=listOf(SandboxMovieProject("c",c),SandboxMovieProject("b",b),SandboxMovieProject("a",a)))
        assertEquals(setOf("a","c"),p.resourceSchedule.advancing)
        assertTrue(p.resourceSchedule.campusBookings.none{it.projectId=="b"})
        assertTrue(p.resourceSchedule.campusBookings.any{it.projectId=="c"&&it.craft==light})
    }
}
