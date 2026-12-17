package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject

class SandboxCampusLayoutTest {
    @Test fun moveToFreeGroundRejectRoadsAndOccupiedSpace() {
        val initial=SandboxCampusLayout()
        val craft=FilmCraft.WRITING
        val next=initial.move(craft,6.73f,-6.72f)!!
        assertEquals(SandboxPlot(6.75f,-6.75f),next.plot(craft))
        assertNull(initial.move(craft,0f,5f))
        assertNull(initial.move(craft,6.6f,6.9f))
        assertNull(initial.move(craft,50f,50f))
        assertNull(initial.move(craft,Float.NaN,0f))
        val other=initial.plot(FilmCraft.EDITING)
        assertNull(initial.move(craft,other.x,other.z))
        assertEquals(next,SandboxCampusLayout.decode(JSONObject(next.encode().toString())))
    }
    @Test fun swapRetainsCraftIdentityAndRestoresDefaults() {
        val initial=SandboxCampusLayout()
        val a=FilmCraft.WRITING
        val b=FilmCraft.EDITING
        val swapped=initial.swap(a,b)
        assertEquals(initial.plot(b),swapped.plot(a))
        assertEquals(initial.plot(a),swapped.plot(b))
        assertEquals(initial.facilities().map { it.craft to it.district },swapped.facilities().map { it.craft to it.district })
        assertEquals(swapped,SandboxCampusLayout.decode(JSONObject(swapped.encode().toString())))
        assertEquals(initial,swapped.swap(a,b))
    }
    @Test fun groundProjectionRoundTripsAtDifferentCameraAngles() {
        for(yaw in listOf(0f,.34f,1.57f,3.14f,5.2f)) {
            val camera=CampusCamera(360f,500f,yaw,1.8f,.12f,-.2f)
            val p=CampusPoint(6.75f,0f,-6.75f)
            val picked=camera.groundAt(camera.project(p))
            assertEquals(p.x,picked.x,.001f)
            assertEquals(p.z,picked.z,.001f)
        }
    }
}
