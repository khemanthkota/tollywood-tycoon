package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class SandboxPortfolioDeviceTest {
    @get:Rule val compose=createComposeRule()
    @Test fun migrateLegacyAndAdvanceTwoReadyProjects(){
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val prefs=context.getSharedPreferences("cinema_empire_sandbox_production_v1",android.content.Context.MODE_PRIVATE)
        val oldPortfolio=prefs.getString("portfolio",null)
        val oldLegacy=prefs.getString("session",null)
        try {
            assertTrue(prefs.edit().remove("portfolio").remove("session").commit())
            val spec=EmpireSimulationSpec("Legacy film",
                Talent.entries.first{it.role==LeadRole.ACTOR},Talent.entries.first{it.role==LeadRole.ACTRESS},
                Director.entries.first(),Genre.ACTION,null)
            val legacy=SandboxProductionSession(spec).choose(SandboxStageOption.POLISH).tick()
            assertTrue(SandboxProductionStore(context).save(legacy))
            val store=SandboxProductionPortfolioStore(context)
            val migrated=store.load()
            assertEquals(legacy,migrated.projects.single().session)
            var added=migrated.add(spec.copy(title="Second film"),"second")
            added=added.update("second",added.projects.first().session.choose(SandboxStageOption.STANDARD))
            assertTrue(store.save(added))
            assertNull(prefs.getString("session",null))
            compose.setContent {
                var slate by remember { mutableStateOf(store.load()) }
                MaterialTheme {
                    SandboxProductionPortfolioScreen(slate,onUpdate={next->
                        if(store.save(next)){slate=next;true}else false
                    },onOpen={},onBack={})
                }
            }
            compose.onNodeWithTag("sandbox-portfolio-step").performClick()
            val persisted=store.load()
            assertEquals(2,persisted.projects.first{it.id=="legacy-production"}.session.progress)
            assertEquals(1,persisted.projects.first{it.id=="second"}.session.progress)
            assertEquals(2,persisted.readyCount)
        }finally{
            val edit=prefs.edit()
            if(oldPortfolio==null)edit.remove("portfolio")else edit.putString("portfolio",oldPortfolio)
            if(oldLegacy==null)edit.remove("session")else edit.putString("session",oldLegacy)
            edit.commit()
        }
    }
    @Test fun settleTwoCompletedFilmsAndPersistTheirResults(){
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val prefs=context.getSharedPreferences("cinema_empire_sandbox_production_v1",android.content.Context.MODE_PRIVATE)
        val oldPortfolio=prefs.getString("portfolio",null)
        val oldLegacy=prefs.getString("session",null)
        try {
            val spec=EmpireSimulationSpec("First film",
                Talent.entries.first{it.role==LeadRole.ACTOR},Talent.entries.first{it.role==LeadRole.ACTRESS},
                Director.entries.first(),Genre.ACTION,null,availableScreens=0)
            fun finish(s:EmpireSimulationSpec):SandboxProductionSession {
                var session=SandboxProductionSession(s)
                repeat(4){
                    session=session.choose(SandboxStageOption.STANDARD)
                    repeat(requireNotNull(session.currentImpact).work){session=session.tick()}
                }
                return session
            }
            val store=SandboxProductionPortfolioStore(context)
            assertTrue(store.save(SandboxProductionPortfolio(listOf(
                SandboxMovieProject("a",finish(spec)),SandboxMovieProject("b",finish(spec.copy(title="Second film")))))))
            compose.setContent {
                var slate by remember { mutableStateOf(store.load()) }
                MaterialTheme {
                    SandboxProductionPortfolioScreen(slate,onUpdate={next->
                        if(store.save(next)){slate=next;true}else false
                    },onOpen={},onBack={})
                }
            }
            compose.onNodeWithTag("sandbox-portfolio-settle").performScrollTo().performClick()
            compose.waitUntil(timeoutMillis=20000){store.load().settled.size==2}
            assertEquals(setOf("a","b"),store.load().settled.keys)
            assertTrue(store.load().unsettled.isEmpty())
        }finally{
            val edit=prefs.edit()
            if(oldPortfolio==null)edit.remove("portfolio")else edit.putString("portfolio",oldPortfolio)
            if(oldLegacy==null)edit.remove("session")else edit.putString("session",oldLegacy)
            edit.commit()
        }
    }
    @Test fun optionalLimitsQueueFilmOnSharedDashboard(){
        val spec=EmpireSimulationSpec("First",
            Talent.entries.first{it.role==LeadRole.ACTOR},Talent.entries.first{it.role==LeadRole.ACTRESS},
            Director.entries.first(),Genre.ACTION,null)
        val session=SandboxProductionSession(spec).choose(SandboxStageOption.STANDARD)
        var observed=SandboxProductionPortfolio(listOf(SandboxMovieProject("new",session),SandboxMovieProject("old",session)))
        compose.setContent {
            var slate by remember { mutableStateOf(observed) }
            MaterialTheme {
                SandboxProductionPortfolioScreen(slate,onUpdate={next->slate=next;observed=next;true},onOpen={},onBack={})
            }
        }
        compose.onNodeWithTag("sandbox-resource-limits").performClick()
        compose.onNodeWithTag("sandbox-limit-talent").performClick()
        compose.onNodeWithTag("sandbox-limit-apply").performClick()
        compose.onNodeWithTag("sandbox-portfolio-status").assertTextContains("1 queued",substring=true)
        compose.onNodeWithTag("sandbox-portfolio-step").performClick()
        compose.runOnIdle {
            assertTrue(observed.resourceLimits.talent)
            assertEquals(1,observed.projects.first{it.id=="old"}.session.progress)
            assertEquals(1,observed.projects.first{it.id=="new"}.session.resourceWaitDays)
        }
    }
    @Test fun studioCalendarCanScheduleAndJumpToFutureStart(){
        val spec=EmpireSimulationSpec("Future film",
            Talent.entries.first{it.role==LeadRole.ACTOR},Talent.entries.first{it.role==LeadRole.ACTRESS},
            Director.entries.first(),Genre.ACTION,null,releaseDay=60)
        val initial=SandboxProductionPortfolio().add(spec,"a")
        var observed=initial.update("a",initial.projects.single().session.choose(SandboxStageOption.STANDARD))
        compose.setContent {
            var slate by remember { mutableStateOf(observed) }
            MaterialTheme {
                SandboxProductionPortfolioScreen(slate,onUpdate={next->slate=next;observed=next;true},onOpen={},onBack={})
            }
        }
        compose.onNodeWithTag("sandbox-resource-limits").performClick()
        compose.onNodeWithTag("sandbox-calendar-enabled").performScrollTo().performClick()
        compose.onNodeWithTag("sandbox-limit-apply").performClick()
        compose.onNodeWithTag("sandbox-studio-date").assertTextContains(empireCalendarDate(0))
        compose.onNodeWithTag("sandbox-project-schedule-a").performScrollTo().performClick()
        compose.onNodeWithTag("sandbox-calendar-jump").performClick()
        compose.onNodeWithTag("sandbox-studio-date").assertTextContains(empireCalendarDate(39))
        compose.onNodeWithTag("sandbox-portfolio-step").performClick()
        compose.runOnIdle {
            assertTrue(observed.calendarEnabled)
            assertEquals(40,observed.studioDay)
            assertEquals(1,observed.projects.single().session.progress)
        }
    }
    @Test fun studioStepCollectsOneLiveExhibitionDay(){
        val spec=EmpireSimulationSpec("Opening day",
            Talent.entries.first{it.role==LeadRole.ACTOR},Talent.entries.first{it.role==LeadRole.ACTRESS},
            Director.entries.first(),Genre.ACTION,null,releaseDay=60,availableScreens=1,rightsFee=100)
        var session=SandboxProductionSession(spec)
        repeat(4){
            session=session.choose(SandboxStageOption.STANDARD)
            repeat(requireNotNull(session.currentImpact).work){session=session.tick()}
        }
        var observed=SandboxProductionPortfolio(listOf(SandboxMovieProject("a",session)),calendarEnabled=true,studioDay=60,
            liveReleases=mapOf("a" to EmpireSimulationEngine.openLive(spec)))
        compose.setContent {
            var slate by remember { mutableStateOf(observed) }
            MaterialTheme {
                SandboxProductionPortfolioScreen(slate,onUpdate={next->slate=next;observed=next;true},onOpen={},onBack={})
            }
        }
        compose.onNodeWithTag("sandbox-portfolio-step").performClick()
        compose.onNodeWithTag("sandbox-studio-date").assertTextContains(empireCalendarDate(61))
        compose.runOnIdle {
            assertEquals(1,observed.liveReleases.getValue("a").days.size)
            assertFalse(observed.liveReleases.getValue("a").rightsPaid)
        }
    }
}
