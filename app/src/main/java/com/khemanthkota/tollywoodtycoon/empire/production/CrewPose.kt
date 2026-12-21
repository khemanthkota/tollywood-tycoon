package com.khemanthkota.tollywoodtycoon.empire

import kotlin.math.*

internal enum class CrewAction { WALK, DESK, CAMERA, PERFORM, GREET, IDLE }
internal data class CrewLimb(val upper:CampusPoint,val joint:CampusPoint,val end:CampusPoint)
internal data class CrewPose(
    val hips:CampusPoint,val chest:CampusPoint,val neck:CampusPoint,val head:CampusPoint,
    val legs:List<CrewLimb>,val arms:List<CrewLimb>
)

/** Continuous local joint positions. A planted foot remains on the ground in stationary poses. */
internal fun crewPose(action:CrewAction,phase:Float):CrewPose {
    val angle=phase*2f*PI.toFloat()
    val gait=sin(angle*4f)
    val sway=sin(angle)
    val desk=action==CrewAction.DESK
    val walking=action==CrewAction.WALK
    val hipY=if(desk).205f else .245f+(if(walking) .010f*abs(gait) else .003f*sway)
    val chestY=hipY+.135f
    val torsoZ=if(desk).030f else if(action==CrewAction.CAMERA).022f else 0f
    val hips=CampusPoint(0f,hipY,0f)
    val chest=CampusPoint(0f,chestY,torsoZ)
    val neck=CampusPoint(0f,chestY+.043f,torsoZ)
    val head=CampusPoint(0f,chestY+.098f,torsoZ)
    val legs=listOf(-1f,1f).map { side ->
        val swing=side*gait
        val lift=if(walking)maxOf(0f,swing)*.045f else 0f
        val kneeZ=if(desk).105f else if(walking)swing*.045f+.020f else .018f
        val footZ=if(desk).145f else if(walking)swing*.085f else 0f
        CrewLimb(CampusPoint(side*.049f,hipY,0f),
            CampusPoint(side*.053f,if(desk).115f else .13f+lift*.38f,kneeZ),
            CampusPoint(side*.056f,.027f+lift,footZ))
    }
    val arms=listOf(-1f,1f).map { side ->
        val shoulder=CampusPoint(side*.091f,chestY-.005f,torsoZ)
        val elbow:CampusPoint
        val hand:CampusPoint
        when(action){
            CrewAction.WALK -> {
                elbow=CampusPoint(side*.105f,chestY-.088f,-side*gait*.043f)
                hand=CampusPoint(side*.096f,hipY-.006f,-side*gait*.078f)
            }
            CrewAction.DESK -> {
                elbow=CampusPoint(side*.10f,chestY-.07f,.070f)
                hand=CampusPoint(side*.085f,chestY-.055f+side*.008f*sin(angle*4f),.165f)
            }
            CrewAction.CAMERA -> {
                elbow=CampusPoint(side*.12f,chestY-.055f,.09f)
                hand=CampusPoint(side*.075f,chestY+.015f+side*.007f*sway,.17f)
            }
            CrewAction.PERFORM -> {
                elbow=CampusPoint(side*(.13f+.025f*sway),chestY-.06f+.025f*side*sway,.055f)
                hand=CampusPoint(side*(.18f+.025f*sway),chestY-.025f+.07f*side*sway,.11f)
            }
            CrewAction.GREET -> {
                elbow=if(side>0)CampusPoint(.14f,chestY+.035f,.028f) else CampusPoint(-.10f,chestY-.09f,.015f)
                hand=if(side>0)CampusPoint(.18f+.035f*sin(angle*3f),chestY+.12f,.045f) else CampusPoint(-.09f,hipY,.02f)
            }
            CrewAction.IDLE -> {
                elbow=CampusPoint(side*.102f,chestY-.09f,.015f)
                hand=CampusPoint(side*.09f,hipY,.025f)
            }
        }
        CrewLimb(shoulder,elbow,hand)
    }
    return CrewPose(hips,chest,neck,head,legs,arms)
}

/** A bounded back-and-forth path, continuous at animation-cycle boundaries. */
internal fun crewWalkOffset(phase:Float,amplitude:Float):Float = sin(phase*2f*PI.toFloat())*amplitude
internal fun crewWalkYaw(phase:Float):Float = if(cos(phase*2f*PI.toFloat())>=0f) PI.toFloat()/2f else -PI.toFloat()/2f
