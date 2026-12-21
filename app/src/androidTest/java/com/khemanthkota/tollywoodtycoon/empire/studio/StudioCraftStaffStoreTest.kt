package com.khemanthkota.tollywoodtycoon.empire

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StudioCraftStaffStoreTest {
    @Test fun staffSkillsAndCreditsSurviveSaveAndOlderCareersHaveNoStaff() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("cinema_empire_v1", 0)
        val original = prefs.getString("career", null)
        val store = CareerStore(context)
        try {
            val staff = CraftStaff(mapOf(CraftStaffRole.POSTPRODUCTION to CraftSpecialist(71, 4)))
            assertTrue(store.write(Save(craftStaff = staff)))
            assertEquals(staff, store.load().craftStaff)

            val legacy = JSONObject(requireNotNull(prefs.getString("career", null)))
            legacy.remove("craftStaff")
            assertTrue(prefs.edit().putString("career", legacy.toString()).commit())
            assertEquals(CraftStaff(), store.load().craftStaff)
        } finally {
            val editor = prefs.edit()
            if (original == null) editor.remove("career") else editor.putString("career", original)
            editor.commit()
        }
    }
}
