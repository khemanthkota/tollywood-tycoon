package com.khemanthkota.tollywoodtycoon.empire

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class SandboxProductionDeviceTest {
    @get:Rule val compose=createComposeRule()
    @Test fun stageChoicesAndProgressPersist(){
        val store=SandboxProductionStore(InstrumentationRegistry.getInstrumentation().targetContext)
        val old=store.load()
        try {
            val spec=EmpireSimulationSpec("Device production",
                Talent.entries.first{it.role==LeadRole.ACTOR},Talent.entries.first{it.role==LeadRole.ACTRESS},
                Director.entries.first(),Genre.ACTION,null)
            val initial=SandboxProductionSession(spec)
            assertTrue(store.save(initial))
            compose.setContent {
                var session by remember { mutableStateOf(requireNotNull(store.load())) }
                MaterialTheme {
                    SandboxProductionScreen(session,onChange={next->
                        if(store.save(next)){session=next;true}else false
                    },onBack={},onSaveScenario={false})
                }
            }
            compose.onNodeWithTag("sandbox-production-option-RUSH").performScrollTo().performClick()
            compose.onNodeWithTag("sandbox-production-step").performScrollTo().performClick()
            assertEquals(1,store.load()?.progress)
            compose.onNodeWithTag("sandbox-production-step").performScrollTo().performClick()
            compose.onNodeWithTag("sandbox-production-stage").performScrollTo().assertTextContains("Principal photography")
            assertEquals(SandboxStage.SHOOT,store.load()?.stage)
            assertEquals(-2,store.load()?.movieSpec()?.stageQuality)
        }finally{if(old==null)store.clear() else store.save(old)}
    }
    @Test fun campaignControlChargesOnceAndDisablesWhileActive(){
        val spec=EmpireSimulationSpec("Device release",
            Talent.entries.first{it.role==LeadRole.ACTOR},Talent.entries.first{it.role==LeadRole.ACTRESS},
            Director.entries.first(),Genre.ACTION,null,releaseDay=60)
        var session=SandboxProductionSession(spec)
        repeat(4){
            session=session.choose(SandboxStageOption.STANDARD)
            repeat(requireNotNull(session.currentImpact).work){session=session.tick()}
        }
        var observed=SandboxProductionPortfolio(listOf(SandboxMovieProject("a",session)),
            calendarEnabled=true,studioDay=60,liveReleases=mapOf("a" to EmpireSimulationEngine.openLive(spec)))
        compose.setContent {
            var slate by remember{mutableStateOf(observed)}
            MaterialTheme {
                SandboxProductionScreen(session,onChange={false},onBack={},onSaveScenario={false},
                    studioDay=slate.studioDay,liveRelease=slate.liveReleases.getValue("a"),onManageDistribution={action->
                        val next=slate.manageDistribution("a",action)
                        if(next==null)false else {slate=next;observed=next;true}
                    })
            }
        }
        compose.onNodeWithTag("sandbox-dist-promote").performScrollTo().performClick()
        compose.onNodeWithTag("sandbox-dist-promote").assertIsNotEnabled()
        compose.runOnIdle {
            assertEquals(LiveDistribution.PROMOTION_COST,observed.liveReleases.getValue("a").promotionSpend)
            assertEquals(63,observed.liveReleases.getValue("a").promotionUntil)
        }
    }
}
