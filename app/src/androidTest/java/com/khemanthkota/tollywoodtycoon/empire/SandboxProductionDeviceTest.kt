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
}
