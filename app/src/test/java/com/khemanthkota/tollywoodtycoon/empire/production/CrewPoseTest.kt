package com.khemanthkota.tollywoodtycoon.empire

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class CrewPoseTest {
    private fun points(p:CrewPose)=listOf(p.hips,p.chest,p.neck,p.head)+p.legs.flatMap { listOf(it.upper,it.joint,it.end) }+p.arms.flatMap { listOf(it.upper,it.joint,it.end) }

    @Test fun motionCyclesReturnToSamePoseAndRemainAboveFloor() {
        for(action in CrewAction.entries){
            val start=points(crewPose(action,0f));val end=points(crewPose(action,1f))
            assertTrue(start.zip(end).all { (a,b)->abs(a.x-b.x)<.001f&&abs(a.y-b.y)<.001f&&abs(a.z-b.z)<.001f })
            for(i in 0..48)assertTrue(points(crewPose(action,i/48f)).all { it.y>=0f&&it.y<=.7f })
        }
        assertEquals(crewWalkOffset(0f,.42f),crewWalkOffset(1f,.42f),.001f)
        assertEquals(.42f,crewWalkOffset(.25f,.42f),.001f)
        assertEquals(-.42f,crewWalkOffset(.75f,.42f),.001f)
    }
    @Test fun actionsHaveDistinctJointMovement() {
        val walk=crewPose(CrewAction.WALK,.0625f)
        assertTrue(walk.legs[0].end.z<walk.legs[1].end.z)
        assertTrue(walk.legs[1].end.y>walk.legs[0].end.y)
        val desk=crewPose(CrewAction.DESK,0f)
        assertTrue(desk.hips.y<walk.hips.y)
        assertTrue(desk.arms.all { it.end.z>it.joint.z })
        val camera=crewPose(CrewAction.CAMERA,0f)
        assertTrue(camera.arms.all { it.end.y>it.joint.y })
        val greet=crewPose(CrewAction.GREET,0f)
        assertTrue(greet.arms[1].end.y>greet.head.y)
        assertTrue(greet.legs.all { it.end.y==.027f })
    }
}
