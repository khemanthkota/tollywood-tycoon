package com.khemanthkota.tollywoodtycoon.empire

import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.*

/** CPU-baked, low-frequency material detail sampled from the approved campus atlas. */
internal enum class StudioSurfaceTile { GRASS, ASPHALT, WALL, ROOF, FLOOR }
internal const val STUDIO_SURFACE_GRID=4
internal fun studioSurfaceShade(rgb:Int):Float {
    val luma=((rgb shr 16 and 255)*54+(rgb shr 8 and 255)*183+(rgb and 255)*19)/256
    return .72f + .28f*luma/255f
}

/** Lightweight procedural GLB rooms, with named equipment for picking. */
internal object StudioRoomModels {
    private enum class Shape { BOX, ELLIPSOID, CYLINDER }
    private data class Part(val name:String,val x:Double,val y:Double,val z:Double,val w:Double,val h:Double,val d:Double,val color:Int,
        val shape:Shape=Shape.BOX, val rotation:List<Float> = listOf(0f,0f,0f,1f))
    private const val SAMPLE_COUNT=33
    private data class SurfaceKey(val color:Int,val finish:Finish,val shape:Shape,val detail:StudioSurfaceTile?)
    private enum class Finish(val roughness:Double,val metallic:Double,val emissive:Double=0.0) {
        MATTE(.82,0.0), GLASS(.25,.12), METAL(.38,.58), SCREEN(.32,0.0,.30), LAMP(.45,0.0,.55)
    }
    private fun finish(name:String):Finish {
        val n=name.lowercase()
        return when {
            n.endsWith("window") || n.contains("mirror") && !n.contains("light") && !n.contains("divider") -> Finish.GLASS
            n.endsWith("screen") || n.endsWith("display") || n.endsWith("monitor") || n.contains("waveform") || n.contains("scope trace") -> Finish.SCREEN
            n.contains("mirror light") || n.contains("street lamp housing") || n.contains("led diffuser") || n.endsWith("entry light") || n.endsWith("wall light diffuser") -> Finish.LAMP
            n.contains("stand") || n.contains("tripod") || n.contains("wheel hub") || n.contains("metal") || n.contains("rail") || n.endsWith("roof vent") -> Finish.METAL
            else -> Finish.MATTE
        }
    }
    private data class Move(val x:Float=0f,val y:Float=0f,val z:Float=0f)
    private data class Track(val node:Int,val moves:List<Move>,val rotations:List<List<Float>>?=null)
    private fun detailFor(part:Part):StudioSurfaceTile? {
        if(part.shape!=Shape.BOX) return null
        val n=part.name.lowercase()
        return when {
            n=="district ground" -> StudioSurfaceTile.GRASS
            n=="central avenue" -> StudioSurfaceTile.ASPHALT
            n=="floor" || n=="pedestrian pavement" -> StudioSurfaceTile.FLOOR
            n=="rear wall" || n=="side wall" || n.endsWith(" walls") -> StudioSurfaceTile.WALL
            n.endsWith(" roof") || n.endsWith(" raised roof") -> StudioSurfaceTile.ROOF
            else -> null
        }
    }
    fun build(room:String, animated:Boolean=false, surfaceTiles:Map<StudioSurfaceTile,FloatArray> = emptyMap()):ByteArray {
        val parts=mutableListOf<Part>()
        val tracks=mutableListOf<Track>()
        fun box(n:String,x:Number,y:Number,z:Number,w:Number,h:Number,d:Number,c:Int) {
            val shape=when {
                n.contains("lens",ignoreCase=true) || n.contains("driver",ignoreCase=true) || n.contains("wheel",ignoreCase=true) -> Shape.CYLINDER
                n.contains("Microphone capsule") || n=="Boom microphone" -> Shape.ELLIPSOID
                else -> Shape.BOX
            }
            // Cylinders are Y-aligned. Lens and speaker axes run in Z; wheel axles in X.
            val around=when {
                shape!=Shape.CYLINDER -> listOf(0f,0f,0f,1f)
                n.contains("wheel",ignoreCase=true) -> listOf(0f,0f,.70710677f,.70710677f)
                else -> listOf(.70710677f,0f,0f,.70710677f)
            }
            val sx=if(shape==Shape.CYLINDER && n.contains("wheel",ignoreCase=true)) h else w
            val sy=if(shape==Shape.CYLINDER) { if(n.contains("wheel",ignoreCase=true)) w else d } else h
            val sz=if(shape==Shape.CYLINDER && !n.contains("wheel",ignoreCase=true)) h else d
            parts.add(Part(n,x.toDouble(),y.toDouble(),z.toDouble(),sx.toDouble(),sy.toDouble(),sz.toDouble(),c,shape,around))
        }
        data class Pose(val x:Double,val y:Double,val z:Double,val angle:Double=0.0)
        fun crew(x:Double,z:Double,direction:Float,jacket:Int,skin:Int,trousers:Int,hair:Int) {
            // Articulated low-poly walking model. Opposing leg/arm swing and knee flexion
            // keep the support shoe above the pavement. All motions are local visual activity.
            val upper=.29
            val lower=.29
            val ground=.08
            fun step(t:Double,side:Int):Pair<Double,Double> {
                val heading=if(t<=2.0) direction.toDouble() else -direction.toDouble()
                val swing=sin(t*2*PI)*side*(.55+.45*abs(sin(PI*t/2)))
                val thigh=heading*.43*swing
                val knee=thigh-heading*.55*max(0.0,-swing)
                return thigh to knee
            }
            fun hip(t:Double):Double = ground+.10+listOf(-1,1).maxOf { side ->
                val (a,b)=step(t,side)
                upper*cos(a)+lower*cos(b)
            }
            fun root(t:Double)=x+direction*(1-cos(PI*t/2))
            fun member(name:String,w:Double,h:Double,d:Double,color:Int,shape:Shape=Shape.ELLIPSOID,pose:(Double)->Pose) {
                val poses=(0 until SAMPLE_COUNT).map { pose(it*4.0/(SAMPLE_COUNT-1)) }
                val p=poses.first()
                fun rotation(a:Double)=listOf(0f,0f,sin(a/2).toFloat(),cos(a/2).toFloat())
                parts.add(Part("Crew $name",p.x,p.y,p.z,w,h,d,color,shape,rotation(p.angle)))
                if(animated) tracks.add(Track(parts.lastIndex,poses.map {
                    Move((it.x-p.x).toFloat(),(it.y-p.y).toFloat(),(it.z-p.z).toFloat())
                },poses.map { rotation(it.angle) }))
            }
            member("torso",.24,.41,.35,jacket) { t -> Pose(root(t),hip(t)+.23,z) }
            member("pelvis",.21,.16,.26,trousers) { t -> Pose(root(t),hip(t),z) }
            member("neck",.10,.11,.10,skin) { t -> Pose(root(t),hip(t)+.46,z) }
            member("head",.20,.24,.20,skin) { t -> Pose(root(t),hip(t)+.60,z) }
            member("hair",.21,.10,.21,hair) { t -> Pose(root(t),hip(t)+.69,z) }
            // Small crew identification tag faces the outside of the avenue; it travels with the torso.
            member("ID badge",.09,.13,.025,0xE1D5BD,Shape.BOX) { t ->
                Pose(root(t),hip(t)+.29,z+direction*.168)
            }
            for(side in listOf(-1,1)) {
                val label=if(side<0) "left" else "right"
                val lateral=z+side*.10
                fun joint(t:Double,which:Int):Pose {
                    val (a,b)=step(t,side)
                    val hx=root(t); val hy=hip(t)
                    val kx=hx+upper*sin(a); val ky=hy-upper*cos(a)
                    val ax=kx+lower*sin(b); val ay=ky-lower*cos(b)
                    return when(which) {
                        0 -> Pose((hx+kx)/2,(hy+ky)/2,lateral,a)
                        1 -> Pose((kx+ax)/2,(ky+ay)/2,lateral,b)
                        else -> Pose(ax,max(ground+.06,ay-.04),lateral)
                    }
                }
                member("$label thigh",.13,upper+.03,.14,trousers) { joint(it,0) }
                member("$label shin",.105,lower+.025,.12,trousers) { joint(it,1) }
                member("$label shoe",.22,.12,.13,0x272C32) { joint(it,2) }
                val armZ=z+side*.215
                fun arm(t:Double,segment:Int):Pose {
                    val (swing,_)=step(t,side)
                    val a=-swing*.8
                    val b=a-.16*direction
                    val sx=root(t); val sy=hip(t)+.38
                    val ex=sx+.19*sin(a); val ey=sy-.19*cos(a)
                    val wx=ex+.18*sin(b); val wy=ey-.18*cos(b)
                    return when(segment) {
                        0 -> Pose((sx+ex)/2,(sy+ey)/2,armZ,a)
                        1 -> Pose((ex+wx)/2,(ey+wy)/2,armZ,b)
                        else -> Pose(wx+.025*sin(b),wy-.025*cos(b),armZ,b)
                    }
                }
                member("$label upper arm",.10,.21,.10,jacket) { arm(it,0) }
                member("$label forearm",.085,.20,.085,skin) { arm(it,1) }
                member("$label hand",.085,.095,.08,skin) { arm(it,2) }
            }
        }
        // Symmetric electric equipment trolley shuttles along a single lane, never the sidewalk.
        // Wheels and contrasting hubs share the chassis translation and roll with distance travelled.
        fun utilityCart() {
            val startX=-1.8
            val laneZ=.55
            val radius=.18
            val travel=(0 until SAMPLE_COUNT).map { i ->
                1.8*(1-cos(2*PI*i/(SAMPLE_COUNT-1)))
            }
            fun wheelRotation(distance:Double):List<Float> {
                val half=-distance/(2*radius)
                val q=sqrt(.5)
                // Z-axis roll composed with the base Y-to-Z axle rotation.
                return listOf(q*cos(half),q*sin(half),q*sin(half),q*cos(half)).map { it.toFloat() }
            }
            fun component(name:String,x:Double,y:Double,z:Double,w:Double,h:Double,d:Double,color:Int,
                shape:Shape=Shape.BOX,rolling:Boolean=false) {
                val base=if(rolling) wheelRotation(0.0) else listOf(0f,0f,0f,1f)
                parts.add(Part("Utility cart $name",startX+x,y,laneZ+z,w,h,d,color,shape,base))
                if(animated) tracks.add(Track(parts.lastIndex,travel.map { Move(x=it.toFloat()) },
                    if(rolling) travel.map(::wheelRotation) else null))
            }
            component("chassis",0.0,.34,0.0,1.58,.22,.76,0x476D72)
            component("cargo deck",0.0,.49,0.0,1.48,.12,.72,0x626D73)
            component("equipment case",0.0,.72,0.0,.90,.34,.56,0x535967)
            for(end in listOf(-1,1)) {
                component("end light",end*.80,.36,0.0,.04,.10,.52,0xD7C59C)
                for(side in listOf(-1,1)) {
                    component("wheel",end*.53,.21,side*.36,.36,.13,.36,0x292F36,Shape.CYLINDER,true)
                    component("wheel hub",end*.53,.21,side*.435,.23,.025,.045,0xA9B4BA,Shape.BOX,true)
                }
            }
        }
        if (room !in listOf("CreativeDistrict", "TechnicalDistrict", "FinishingDistrict")) {
            box("Floor",0,-.1,0,7,.2,6,0x555B65)
            box("Rear wall",0,1.6,-3,7,3.2,.15,0x333D4C)
            box("Side wall",-3.5,1.6,0,.15,3.2,6,0x444D59)
            box("Rear wall baseboard",0,.10,-2.90,6.9,.18,.055,0x707781)
            box("Side wall baseboard",-3.40,.10,0,.055,.18,5.9,0x707781)
            for(i in -3..3) box("Floor joint",i,.002,0,.018,.004,5.94,0x494E57)
            for(i in -2..2) box("Floor joint",0,.003,i,6.90,.004,.018,0x494E57)
            // High-mounted practical fixtures leave the open-front room and equipment accessible.
            // Their diffusers are emissive materials, not additional shadow-casting lights.
            for(x in listOf(-1.95,1.95)) {
                box("Interior wall light housing",x,2.91,-2.84,1.48,.15,.14,0x515B66)
                box("Interior wall light diffuser",x,2.91,-2.75,1.36,.09,.05,0xF2DDB0)
            }
            box("Interior upper wall trim",0,3.12,-2.88,6.9,.09,.07,0x6D7780)
        }
        when(room) {
            "CreativeDistrict", "TechnicalDistrict", "FinishingDistrict" -> {
                val district = StudioScene.valueOf(room)
                val width = if (district == StudioScene.CreativeDistrict) 20 else 26
                box("District ground",0,-.16,0,width,.30,14,0x526E48)
                box("Central avenue",0,.01,0,width-1,.04,2.6,0x525A64)
                for(i in -(width/2-2)..(width/2-2) step 2) box("Avenue marking",i,.041,0,.7,.025,.09,0xC2B28B)
                for(side in listOf(-1,1)) {
                    box("Pedestrian pavement",0,.045,side*1.55,width-1,.07,.54,0x9B9A8F)
                    box("Pavement curb",0,.075,side*1.31,width-1,.13,.10,0xB7B5A8)
                    for(x in listOf(-width/3.0,width/3.0)) {
                        box("Street lamp base",x,.20,side*1.86,.30,.40,.30,0x656E70)
                        box("Street lamp post",x,1.25,side*1.86,.09,2.2,.09,0x4C5559)
                        box("Street lamp housing",x,2.37,side*1.86,.36,.14,.34,0xD7C59C)
                    }
                }
                crew(-2.8,1.56,1f,0x987151,0xB9896D,0x3B4651,0x463D35)
                crew(3.2,-1.56,-1f,0x547C93,0x8D6047,0x545C62,0x302F2E)
                utilityCart()
                fun building(scene: StudioScene,x:Double,z:Double,h:Double,style:Int) {
                    val prefix=scene.name
                    val roof=districtRoofColor(scene) ?: 0x557F8F
                    val doorZ=z + if(z<0) 1.78 else -1.78
                    val facing=-kotlin.math.sign(z)
                    box("$prefix foundation",x,.12,z,5.0,.24,3.65,0x939C9A)
                    val facade=listOf(0xB9AA94,0xA5B7BA,0xC1B39D,0xA6AAA9,0xB8A397,0xB3B8A3)[style]
                    box("$prefix walls",x,h/2+.24,z,4.7,h,3.45,facade)
                    box("$prefix roof",x,h+.34,z,4.98,.20,3.66,roof)
                    box("$prefix roof cornice",x,h+.19,z,5.0,.14,3.68,0xD0C6B1)
                    box("$prefix facade plinth",x,.30,z,4.80,.13,3.48,0x8F9695)
                    box("$prefix door frame",x,1.01,doorZ,1.24,1.84,.08,0x8B8273)
                    box("$prefix doorway",x,.95,doorZ,1.10,1.70,.12,0x374453)
                    box("$prefix entry canopy",x,1.98,doorZ+facing*.25,1.65,.13,.62,roof)
                    box("$prefix entry light",x,1.895,doorZ+facing*.25,1.18,.04,.24,0xF2DDB0)
                    box("$prefix roof vent",x+2.12,h+.58,z+.9,.40,.28,.58,0x899395)
                    box("$prefix walkway",x,.03,z+facing*2.4,1.2,.05,1.35,0x9BA6A6)
                    for(side in listOf(-1,1)) {
                        box("$prefix front window",x+side*1.45,1.2,doorZ,1.30,1.1,.10,0x416E80)
                        box("$prefix outer window",x+side*1.43,1.24,z-facing*1.76,1.28,1.02,.10,0x416E80)
                        box("$prefix window mullion",x+side*1.45,1.2,doorZ+facing*.06,.045,1.10,.02,0xCAD1C9)
                        box("$prefix window sill",x+side*1.45,.62,doorZ+facing*.07,1.4,.10,.20,0xC8BAA8)
                    }
                    when(style) {
                        0 -> for(i in 0..4) box("$prefix reading wing",x-1.8+i*.9,1.28,z-facing*1.86,.12,1.4,.10,roof)
                        1 -> box("$prefix raised roof",x,h+.61,z,3.50,.40,2.35,roof)
                        2 -> box("$prefix porch",x,1.96,z-facing*1.97,4.25,.15,.42,roof)
                        3 -> for(i in 0..5) box("$prefix acoustic siding",x-1.9+i*.76,1.30,z-facing*1.86,.25,1.75,.10,roof)
                        4 -> for(i in 0..4) box("$prefix service shutter",x-1.65+i*.83,1.28,z-facing*1.87,.66,1.6,.13,0x596671)
                        else -> for(side in listOf(-1,1)) box("$prefix display frame",x+side*1.40,1.24,z-facing*1.90,1.45,.10,.12,roof)
                    }
                }
                val rooms=StudioScene.entries.filter { it.district == district && it.craft != null }
                val columns = (rooms.size + 1) / 2
                rooms.forEachIndexed { i, scene ->
                    val count = if (i<columns) columns else rooms.size-columns
                    val x = (i%columns - (count-1)/2.0)*6.12
                    building(scene,x,if(i<columns) -4.05 else 4.05,if(i==3) 3.1 else 2.55,i % 6)
                }
                for(x in listOf(-width/2.0+.8,width/2.0-.8)) for(z in listOf(-5.8,5.8)) {
                    box("Landscape planter",x,.21,z,.9,.42,.9,0x807462)
                    box("Tree trunk",x,.79,z,.15,1.1,.15,0x725749)
                    parts.add(Part("Tree canopy",x,1.6,z,.96,1.0,.96,0x61864F,Shape.ELLIPSOID))
                    if(animated) tracks.add(Track(parts.lastIndex,(0 until SAMPLE_COUNT).map { i ->
                        Move(x=(.04*sin(2*PI*i/(SAMPLE_COUNT-1))*sign(z)).toFloat())
                    }))
                }
            }
            "ProductionSound" -> {
                box("Equipment rack",2.1,1.1,-2.0,1.3,2.20,.75,0x374652)
                for(i in 0..4) {
                    box("Wireless receiver",2.1,.43+i*.34,-1.60,1.15,.22,.12,0x586D77)
                    box("Receiver display",2.4,.43+i*.34,-1.52,.35,.12,.04,0x80C8AC)
                }
                box("Sound cart",-1.2,.65,.2,2.2,1.3,1.1,0x46525D)
                box("Field recorder",-1.2,1.42,.2,1.6,.24,.85,0x242F3A)
                for(i in 0..5) box("Recorder fader",-1.85+i*.26,1.56,.2,.085,.06,.42,0xBAC4BF)
                box("Boom stand",1.35,.96,.8,.12,1.92,.12,0x56616B)
                box("Boom pole",.48,1.92,.8,1.92,.10,.10,0x323B44)
                box("Boom microphone",-.51,1.92,.8,.40,.20,.20,0x777F82)
            }
            "SoundDesign" -> {
                for(i in 0..6) box("Acoustic panel",-2.58+i*.86,1.65,-2.83,.65,2.3,.15,0x49516D)
                box("Mix desk",0,.88,-.65,4.4,.18,1.45,0x73695F)
                for(x in listOf(-1.8,1.8)) {
                    box("Mix pedestal",x,.43,-.65,.4,.86,1.2,0x35434E)
                    box("Reference speaker",x,1.35,-1.13,.48,.75,.42,0x303942)
                }
                box("Playback monitor",0,1.62,-1.18,2.25,1.10,.12,0x587C93)
                for(i in 0..11) box("Waveform segment",-1+i*.18,1.62,-1.10,.12,.10+(i%4)*.14,.04,0x9BD5C1)
                box("Mix console",0,1.02,-.25,2.6,.15,.67,0x303A45)
                for(i in 0..9) box("Mix fader",-1.1+i*.24,1.12,-.25,.1,.06,.42,0xC0C6BB)
            }
            "DubbingBooth", "VocalBooth" -> {
                val vocal=room=="VocalBooth"
                val panel=if(vocal) 0x876D59 else 0x6C5474
                for(i in 0..6) box("Acoustic panel",-2.58+i*.86,1.52,-2.82,.66,2.45,.18,panel)
                box("Recording rug",0,.035,.1,3.1,.07,2.7,0x655E62)
                box("Microphone base",0,.08,.25,.66,.16,.66,0x333C44)
                box("Microphone stand",0,.9,.25,.09,1.8,.09,0x57636B)
                box("Microphone capsule",0,1.85,.25,.20,.38,.20,0xA8ADAF)
                box("Pop filter",0,1.79,.49,.39,.36,.045,0x242C34)
                box("Headphone hook",1.6,1.25,-.3,.15,2.0,.15,0x65717A)
                box("Headphones",1.6,2.16,-.3,.42,.25,.20,0x333A43)
                if(vocal) {
                    box("Sheet music stand",-.9,.66,-.48,.10,1.32,.10,0x4B5660)
                    box("Sheet music tray",-.9,1.35,-.48,.82,.54,.07,0x424D53)
                    box("Sheet music",-.9,1.36,-.43,.62,.43,.03,0xE4DCC7)
                    for(i in 0..4) box("Music staff",-.9,1.23+i*.065,-.40,.5,.015,.015,0x77776C)
                } else {
                    box("Dialogue screen",0,1.60,-2.55,2.8,1.35,.16,0x496B86)
                    box("Subtitle strip",0,1.19,-2.45,2.0,.13,.04,0xD8E1D3)
                    box("Script lectern",-.95,.68,-.40,.12,1.36,.12,0x4B5660)
                    box("Script page",-.95,1.39,-.40,.78,.48,.08,0xDDD3BD)
                }
            }
            "ColorSuite" -> {
                box("Reference display",0,1.88,-2.71,4.9,1.9,.14,0x354554)
                for(i in 0..5) box("Color reference swatch",-1.95+i*.78,1.88,-2.60,.76,1.25,.04,listOf(0xBB775E,0xD8BE73,0x71A275,0x659FA8,0x7779B0,0xB080A0)[i])
                box("Grading desk",0,.87,-.45,3.7,.15,1.15,0x635D58)
                for(x in listOf(-1.5,1.5)) box("Desk pedestal",x,.43,-.45,.35,.86,.95,0x3A414B)
                box("Scope monitor",1.05,1.40,-.85,1.10,.73,.10,0x294A56)
                for(i in 0..7) box("Scope trace",.65+i*.11,1.24+(i%3)*.12,-.78,.08,.15,.03,0x82D3A5)
                box("Grading console",-.55,1.02,-.2,1.93,.20,.66,0x37434D)
                for(i in 0..2) box("Color controls",-1.12+i*.57,1.16,-.20,.35,.11,.35,0x85949C)
            }
            "PublicityOffice" -> {
                box("Campaign board",0,1.83,-2.82,5.75,1.70,.12,0x9D9988)
                for(i in 0..3) {
                    box("Poster design",-2.10+i*1.4,1.83,-2.73,.98,1.4,.045,listOf(0xB47551,0x567E94,0x81719A,0x689278)[i])
                    box("Poster title block",-2.10+i*1.4,1.38,-2.69,.74,.18,.03,0xE1D5BA)
                }
                box("Campaign desk",-1.5,.83,.45,2.6,.16,1.3,0x987856)
                box("Design monitor",-1.5,1.39,.04,1.5,.82,.10,0x4B6474)
                box("Media calendar",2.3,1.72,-2.63,1.25,1.05,.08,0xCCBEA0)
                for(i in 0..4) for(j in 0..2) box("Campaign date",1.85+i*.22,1.38+j*.29,-2.57,.15,.18,.03,0x6C8B9A)
                box("Press kit cabinet",2.1,.72,.9,1.5,1.44,.8,0x52616B)
            }
            "HairStudio" -> {
                for(x in listOf(-1.6,1.6)) {
                    box("Styling counter",x,.94,-1.91,2.5,.16,.72,0x9B806D)
                    box("Styling mirror",x,1.83,-2.34,1.62,1.40,.08,0x92ACB2)
                    for(i in 0..4) box("Mirror light",x-.79+i*.395,2.62,-2.30,.15,.15,.08,0xE9D9AD)
                    box("Salon chair base",x,.13,-.40,.85,.26,.85,0x636B70)
                    box("Salon chair seat",x,.71,-.40,.85,.22,.77,0x75566C)
                    box("Salon chair back",x,1.12,-.10,.83,.79,.15,0x75566C)
                    for(i in 0..2) box("Styling tools",x-.44+i*.44,1.07,-1.91,.18,.10,.35,0x586C76)
                }
                box("Hair supplies cabinet",2.55,.85,1.8,1.0,1.7,.72,0xAA9A84)
            }
            "ArtStudio" -> {
                box("Concept board",0,1.86,-2.86,5.70,1.50,.10,0xB8B49D)
                for(i in 0..5) box("Concept sketch",-2.25+i*.90,1.86,-2.79,.73,1.08,.04,listOf(0x829BA5,0xC49B6C,0x879778)[i%3])
                box("Drafting table",-1.65,.91,.30,2.20,.14,1.27,0x9D805E)
                for(x in listOf(-2.55,-.75)) box("Drafting frame",x,.44,.30,.12,.88,.95,0x49545A)
                box("Miniature set base",1.55,.91,.35,2.70,.18,1.8,0xB4AE92)
                box("Miniature set facade",1.6,1.34,-.10,1.9,.68,.14,0xAA8C6B)
                for(i in 0..3) box("Material swatch",.59+i*.45,1.04,1.02,.35,.06,.26,listOf(0x9C7454,0x557B85,0xB7AD90,0x637975)[i])
            }
            "LocationOffice" -> {
                box("Location map board",0,1.84,-2.85,5.7,1.6,.10,0xA8B8A3)
                for(i in 0..4) {
                    box("Map route marker",-2.15+i*.98,1.5+(i%2)*.52,-2.77,.15,.15,.05,0x86645A)
                    box("Location photograph",-2.15+i*.98,2.43,-2.77,.72,.40,.05,0x537C8C)
                }
                box("Scouting desk",0,.85,.50,3.5,.15,1.25,0x856449)
                for(x in listOf(-1.4,1.4)) box("Desk pedestal",x,.43,.50,.35,.86,1.05,0x46525D)
                box("Scouting laptop",-.80,1.18,.23,.65,.50,.10,0x465D6B)
                box("Location permit folder",1.0,.97,.50,.75,.07,.54,0xCCC5AA)
                box("Field camera case",2.55,.44,1.68,.82,.88,.64,0x353E47)
            }
            "StuntGym" -> {
                box("Landing mat",0,.15,-.22,4.65,.30,3.6,0x52768C)
                for(x in listOf(-2.65,2.65)) box("Edge padding",x,.40,-.20,.40,.80,3.9,0xA78657)
                box("Balance platform",0,.52,-1.0,1.40,.25,.72,0x777D82)
                for(x in listOf(-2.2,2.2)) {
                    box("Training rail post",x,.92,-2.1,.14,1.84,.14,0x56616B)
                    box("Training rail foot",x,.09,-2.1,.58,.18,.50,0x56616B)
                }
                box("Training rail",0,1.85,-2.1,4.55,.12,.12,0x8C9290)
                box("Safety equipment cabinet",2.55,1.12,1.92,.95,2.24,.75,0x455968)
                for(i in 0..4) box("Cabinet shelf",2.55,.40+i*.40,2.31,.81,.08,.04,0x8F9B9B)
            }
            "DanceStudio" -> {
                box("Dance floor",0,.04,-.25,5.9,.08,4.8,0xAD8D64)
                box("Mirror wall",0,1.65,-2.85,5.8,2.65,.09,0x8EA6B3)
                for(i in 0..5) box("Mirror divider",-2.45+i*.98,1.65,-2.79,.05,2.65,.04,0xC7CDCC)
                box("Practice barre",0,1.09,-2.50,5.6,.11,.12,0x9D7957)
                for(x in listOf(-2.45,0.0,2.45)) box("Barre support",x,.54,-2.50,.10,1.08,.10,0x76817F)
                for(i in 0..3) box("Formation mark",-1.65+i*1.1,.09,.10,.18,.018,.18,0xDED3A7)
                box("Playback speaker",2.68,.61,1.92,.67,1.22,.64,0x2B3542)
                box("Speaker driver",2.68,.74,2.26,.45,.45,.04,0x737F88)
            }
            "PropsStore" -> {
                for(x in listOf(-2.3,2.3)) {
                    for(tier in 0..2) {
                        val y=.31+tier*.78
                        box("Prop shelf",x,y,-2.15,1.85,.10,.83,0x846C53)
                        for(i in 0..2) box("Labeled prop crate",x-.55+i*.55,y+.27,-2.12,.47,.43,.61,listOf(0xA48B6C,0x6F8A8D,0x786E91)[i])
                    }
                    for(side in listOf(-1,1)) box("Shelf upright",x+side*.90,1.14,-2.15,.08,2.28,.85,0x536269)
                }
                box("Prop assembly bench",0,.84,.3,2.7,.15,1.26,0x94744F)
                for(x in listOf(-1.15,1.15)) box("Bench leg",x,.42,.3,.15,.84,1.05,0x596168)
                box("Prop model",0,1.29,.3,.72,.70,.54,0xB69A67)
                box("Inspection tray",.93,.96,.4,.60,.10,.45,0x768A95)
            }
            "PracticalWorkshop" -> {
                box("Effects test platform",0,.17,-.82,3.8,.34,2.8,0x69767B)
                box("Scenic mockup wall",0,1.40,-2.15,3.75,2.55,.18,0xB29D84)
                for(i in 0..5) box("Scenic sample panel",-1.5+i*.60,1.30,-2.03,.48,1.25,.06,listOf(0xA3A9A3,0x9B7B63,0x81939D)[i%3])
                box("Wind machine stand",-2.45,.62,.82,.18,1.24,.18,0x697680)
                box("Wind machine housing",-2.45,1.38,.82,.85,.85,.42,0x465562)
                box("Rain rig support",2.35,1.1,-.85,.12,2.2,.12,0x707C82)
                box("Rain rig overhead bar",1.15,2.25,-.85,2.6,.13,.13,0x87A0A6)
                box("Effects control table",.6,.83,1.51,1.85,.15,.82,0x6C6E66)
                box("Control console",.6,.99,1.45,1.33,.18,.59,0x3F5360)
            }
            "TransportGarage" -> {
                box("Garage parking bay",0,.04,-.15,5.8,.08,4.65,0x657178)
                box("Van body",-.65,.93,-.1,1.75,1.55,3.40,0x879A9E)
                box("Van cab window",-.65,1.38,1.53,1.30,.65,.06,0x435D72)
                for(x in listOf(-1.57,.27)) for(z in listOf(-1.19,1.01)) {
                    box("Van tire",x,.35,z,.30,.66,.66,0x292F35)
                    box("Wheel hub",x+(if(x<0) -.17 else .17),.35,z,.05,.30,.30,0xA0ADB0)
                }
                box("Van loading doors",-.65,1.04,-1.83,1.65,1.20,.07,0x637E87)
                box("Dispatch desk",2.33,.86,-1.70,1.35,.15,1.15,0x8D755A)
                box("Dispatch board",1.9,1.98,-2.85,2.35,1.20,.11,0xBAC5B6)
                for(i in 0..4) box("Vehicle schedule",1.10+i*.4,1.98,-2.77,.30,.78,.04,0x77929E)
            }
            "ScriptStudio" -> {
                for(i in 0..5) {
                    box("Script shelf", -2.34,.37+i*.42,-2.42,1.63,.08,.70,0x8D6B50)
                    for(j in 0..3) box("Screenplay volume", -2.88+j*.31,.51+i*.42,-2.42,.22,.21,.46,listOf(0xA77759,0x51758B,0xBBA76A,0x8D6B94)[j])
                }
                box("Writing desk",.55,.84,.0,2.5,.13,1.1,0x896B52)
                for(x in listOf(-.55,1.65)) box("Desk leg",x,.40,0,.13,.8,.95,0x4D555B)
                box("Writing laptop",.55,.95,-.04,.62,.10,.42,0x303841)
                box("Laptop screen",.55,1.23,-.22,.59,.44,.07,0x659BAA)
                box("Story outline board",.65,1.92,-2.84,3.56,1.70,.10,0xD1C8B2)
                for(i in 0..5) box("Story beat",-.76+i*.56,1.89,-2.77,.40,.72,.035,0xA58866)
            }
            "DirectorSuite" -> {
                box("Director desk",0,.85,.08,3.1,.16,1.25,0x76533E)
                for(x in listOf(-1.30,1.30)) box("Desk base",x,.42,.08,.30,.84,.99,0x404C56)
                box("Director monitor",0,1.44,-.35,1.30,.82,.10,0x283843)
                box("Preview screen",0,1.44,-.28,1.19,.70,.035,0x678EA0)
                box("Storyboard board",0,1.87,-2.85,5.6,1.55,.10,0xC8C5B2)
                for(i in 0..5) {
                    val x=-2.20+(i%3)*2.15
                    val y=1.43+(i/3)*.74
                    box("Shot storyboard",x,y,-2.77,1.75,.56,.04,listOf(0x8C9C9D,0xB2A48B,0x738CA9)[i%3])
                }
                box("Director chair seat",0,.47,1.3,.60,.14,.64,0x515F76)
                box("Director chair back",0,.92,1.60,.60,.8,.12,0x515F76)
            }
            "CastingRoom" -> {
                box("Audition platform",0,.08,-1.55,3.8,.16,2.3,0x6D7780)
                box("Audition backdrop",0,1.61,-2.78,4.2,3.1,.15,0xA99F8B)
                box("Screen test camera",0,1.38,1.35,.55,.40,.52,0x242B35)
                box("Camera lens",0,1.38,1.02,.34,.32,.18,0x5A899C)
                box("Camera stand",0,.68,1.35,.12,1.22,.12,0x68737A)
                box("Reviewer desk",-2,.85,1.23,1.8,.14,1.0,0x80654E)
                box("Casting register",-2,.95,1.23,.78,.07,.62,0xB7C2B4)
                for(x in listOf(-2.3,2.3)) {
                    box("Audition light",x,2.20,-.7,.65,.42,.25,0xD6C6A3)
                    box("Light stand",x,1.07,-.7,.09,2.1,.09,0x67727A)
                }
            }
            "Rehearsal" -> {
                box("Rehearsal floor",0,.035,-.65,5.7,.06,4.1,0xA98765)
                for(i in 0..5) box("Stage blocking mark",-2.0+i*.8,.075,-1.4,.32,.025,.13,0xE4CE89)
                box("Mirror wall",0,1.63,-2.84,5.65,2.55,.08,0x7995A4)
                for(i in 0..6) box("Mirror divider",-2.80+i*.92,1.63,-2.775,.055,2.55,.055,0xB4C1C4)
                box("Rehearsal rail",0,1.01,-2.55,5.4,.08,.13,0xA9825B)
                for(x in listOf(-2.4,0.0,2.4)) box("Rail post",x,.52,-2.55,.10,1.05,.12,0x7E6A50)
                box("Rehearsal bench",2.56,.43,1.65,.74,.16,1.8,0x775E47)
                box("Dialogue script",2.56,.56,1.65,.46,.06,.32,0xD5C4A6)
            }
            "LightingStage" -> {
                box("Lighting workbench",-1.95,.83,-1.9,2.25,.15,1.1,0x79664E)
                box("Control console",-1.95,1.02,-1.9,1.75,.22,.68,0x242B33)
                for(i in 0..7) box("Console fader",-2.67+i*.20,1.15,-1.9,.08,.06,.40,0xB6C0BF)
                for(x in listOf(-1.9,0.0,1.9)) {
                    box("Lighting stand",x,1.0,.65,.10,2.0,.10,0x59656F)
                    box("Lighting stand foot",x,.10,.65,.74,.13,.68,0x4D5964)
                    box("LED panel housing",x,2.20,.65,.85,.51,.28,0x333D49)
                    box("LED diffuser",x,2.20,.81,.73,.42,.045,0xE9D7A6)
                }
                box("Gel storage",2.35,1.1,-2.13,1.35,2.2,.7,0x45535F)
                for(i in 0..3) box("Color gel",2.35,.5+i*.40,-1.75,.98,.27,.04,listOf(0xB65352,0x477BAE,0x80A37B,0xE3BF78)[i])
            }
            "MakeupSalon" -> {
                for(x in listOf(-1.72,1.72)) {
                    box("Makeup counter",x,.86,-1.92,2.6,.15,1.1,0x937653)
                    box("Makeup mirror",x,1.78,-2.48,2.17,1.40,.12,0x89A6B4)
                    for(side in listOf(-1,1)) for(i in 0..4)
                        box("Mirror lamp",x+side*1.10,1.18+i*.3,-2.37,.13,.13,.12,0xE6D7AA)
                    box("Makeup chair seat",x,.57,-.40,.64,.18,.65,0x594C67)
                    box("Makeup chair back",x,1.02,-.09,.64,.77,.13,0x594C67)
                    box("Chair pedestal",x,.27,-.40,.17,.54,.17,0x737E85)
                    for(i in 0..3) box("Makeup kit",x-.60+i*.38,.98,-1.73,.28,.10,.31,listOf(0xB68D78,0xA86F76,0xD6BE9A,0x6E7078)[i])
                }
            }
            "Recording" -> {
                for(i in 0..7) box("Acoustic panel $i",-2.8+i*.8,1.8,-2.86,.55,2,.12,0x796451)
                box("Mixing desk",0,.85,.8,2.8,.18,1.2,0x242933)
                for(i in 0..11) box("Mixer fader $i",-1.2+i*.21,.97,.8,.08,.06,.45,0xB8C5CD)
                for(x in listOf(-1.2,1.2)) box("Studio speaker",x,1.45,-.1,.45,.65,.4,0x20242A)
                box("Microphone stand",1.8,.8,-1.7,.06,1.6,.06,0xA7ADB5)
                box("Microphone",1.8,1.65,-1.7,.16,.3,.16,0xC4B59A)
            }
            "Wardrobe" -> {
                box("Wardrobe rack",-1.8,1.8,-1.8,2.6,.08,.08,0xB7B7B7)
                for(i in 0..7) box("Costume $i",-2.9+i*.3,1.05,-1.8,.23,1.35,.45,listOf(0xAA4F49,0x397D88,0xD6AB59,0x665588)[i%4])
                box("Fitting mirror",2,1.55,-2.8,1.3,2.2,.12,0xB5D0DB)
                box("Sewing table",1,.85,.8,2,.16,1,0xB28C68)
                box("Sewing machine",1,1.12,.8,.55,.4,.3,0xE4DFD0)
            }
            "Effects" -> {
                for(i in 0..2) {
                    val x=-2.2+i*2.2
                    box("VFX desk $i",x,.85,-1.1,1.8,.15,1,0x655548)
                    box("VFX monitor $i",x,1.5,-1.5,1.3,.75,.12,0x3A88A4)
                    box("Keyboard $i",x,.96,-.9,.65,.06,.25,0x252933)
                }
                box("Render rack",2.6,1.2,1.5,.7,2.4,.8,0x252A35)
                for(i in 0..8) box("Render server $i",2.6,.25+i*.23,1.94,.6,.12,.06,0x548DA2)
            }
            "CameraDepot" -> {
                // Equipment racks and a camera inspection bench. Shared cube geometry keeps the model small.
                for (side in listOf(-1,1)) {
                    val x = side * 2.35
                    for (tier in 0..2) {
                        val y = .35 + tier * .78
                        box("Equipment shelf $side $tier",x,y,-2.0,1.9,.10,.85,0x53616A)
                        for (item in 0..2) {
                            val cx = x-.59+item*.59
                            box("Camera case $side $tier $item",cx,y+.29,-1.91,.51,.45,.64,0x292D33)
                            box("Case latch $side $tier $item",cx,y+.30,-1.575,.23,.08,.04,0xC6A86F)
                        }
                    }
                    for (corner in listOf(-1,1)) box("Equipment shelf upright",x+corner*.9,1.2,-2.0,.095,2.4,.9,0x47535A)
                }
                box("Inspection bench",0,.88,.4,2.5,.14,1.25,0x84664D)
                for (x in listOf(-1.1,1.1)) box("Inspection bench leg",x,.43,.4,.13,.86,1.05,0x46535F)
                box("Camera body",0,1.18,.4,.58,.45,.52,0x222832)
                box("Camera lens",0,1.18,.78,.37,.34,.32,0x444E58)
                box("Camera lens glass",0,1.18,.96,.27,.27,.04,0x4B9FB0)
                box("Camera monitor",0,1.54,.28,.47,.25,.08,0x63A6B7)
            }
            "ProductionOffice" -> {
                box("Planning board",0,1.85,-2.87,5.6,1.55,.11,0xC6CBC1)
                for (row in 0..2) for (col in 0..5)
                    box("Schedule card $row $col",-2.12+col*.84,1.36+row*.46,-2.79,.64,.30,.04,
                        listOf(0xC58057,0x547FA2,0xBBA35F)[(row+col)%3])
                box("Meeting table",0,.84,.36,3.7,.16,1.25,0x84614A)
                for (x in listOf(-1.5,1.5)) box("Meeting table support",x,.4,.36,.21,.8,1.05,0x46505A)
                for (x in listOf(-1.3,0.0,1.3)) {
                    box("Meeting chair seat",x,.47,1.44,.55,.14,.55,0x3E576A)
                    box("Meeting chair back",x,.88,1.69,.55,.75,.12,0x3E576A)
                    box("Chair base",x,.22,1.44,.14,.44,.14,0x505A60)
                }
                box("Script folder",-1.1,.95,.34,.54,.08,.43,0xB3C4C6)
                box("Budget laptop",.8,.95,.34,.52,.09,.43,0x373D44)
                box("Budget laptop screen",.8,1.22,.14,.50,.42,.08,0x508D9F)
            }
            "SetWorkshop" -> {
                box("Timber rack",-2.4,1.0,-2.25,1.3,2.0,.66,0x666C70)
                for (i in 0..6) box("Timber stock $i",-2.88+i*.16,1.0,-1.87,.12,1.85,.12,0xAF865D)
                box("Fabrication bench",0,.88,.30,3.4,.16,1.30,0x896D52)
                for (x in listOf(-1.45,1.45)) box("Bench support",x,.44,.30,.17,.88,1.15,0x505C62)
                box("Bench vise",-1.25,1.14,.69,.43,.37,.34,0x4B6071)
                box("Painted set panel",1.6,1.4,-2.4,2.7,2.8,.16,0xBAC3C0)
                for (x in listOf(.45,1.6,2.75)) box("Set frame beam",x,1.4,-2.24,.12,2.7,.13,0xAC8157)
                box("Set frame crossbar",1.6,1.8,-2.24,2.5,.13,.13,0xAC8157)
                for (i in 0..3) {
                    box("Paint container $i",-1.2+i*.34,.99,.06,.24,.18,.24,
                        listOf(0xD5A263,0x527F9F,0x812D35,0x6B9064)[i])
                }
                box("Material cart",2.40,.48,1.28,1.0,.16,.62,0x6E7A80)
                for(x in listOf(2.02,2.78)) box("Cart wheel",x,.19,1.28,.23,.25,.54,0x262C32)
            }
            "Distribution" -> {
                for (i in 0..2) {
                    val x = -2.15 + i * 2.15
                    box("Campaign display frame $i",x,1.85,-2.86,1.8,1.55,.12,0x252E39)
                    box("Campaign display $i",x,1.85,-2.78,1.62,1.35,.05,
                        listOf(0xA56E46,0x487C9F,0x866E9E)[i])
                    for (bar in 0..2) box("Campaign display strip $i $bar",x,1.42+bar*.32,-2.74,
                        1.1-bar*.20,.10,.035,0xD6C9AB)
                }
                box("Booking desk",0,.85,.45,3.5,.15,1.20,0x77583E)
                for (x in listOf(-1.45,1.45)) box("Booking desk pedestal",x,.42,.45,.38,.84,.92,0x414B55)
                for (x in listOf(-.82,.82)) {
                    box("Booking terminal",x,1.28,.18,.82,.62,.11,0x303845)
                    box("Booking terminal screen",x,1.28,.25,.72,.51,.04,0x4E91A6)
                    box("Booking keyboard",x,.97,.67,.65,.05,.29,0x242B32)
                }
                box("Delivery cases",2.4,.48,1.45,.95,.95,.73,0x343D48)
                box("Delivery case latch",2.4,.54,1.84,.24,.12,.05,0xB7A47C)
            }
            else -> error("Unknown studio room")
        }
        if(animated) {
            // Duplicate equipment names are intentional; node indices distinguish each movable part.
            val equipmentPrefixes=listOf("Waveform segment","Scope trace","Recorder fader","Mix fader","Console fader","Mixer fader")
            parts.forEachIndexed { i,p ->
                if(equipmentPrefixes.any { p.name.startsWith(it) }) {
                    val sign=if(i%2==0) 1f else -1f
                    val waveform=p.name.startsWith("Waveform") || p.name.startsWith("Scope")
                    val moves=(0 until SAMPLE_COUNT).map { i ->
                        val delta=(.06*sin(i*2*PI/(SAMPLE_COUNT-1))).toFloat()
                        if(waveform) Move(y=delta*sign) else Move(z=delta*sign)
                    }
                    tracks.add(Track(i,moves))
                }
            }
        }
        // Shared cube geometry, outward-facing triangles with flat normals.
        val faces=arrayOf(
            floatArrayOf(1f,0f,0f, 1f,-1f,-1f, 1f,1f,-1f, 1f,1f,1f, 1f,-1f,1f),
            floatArrayOf(-1f,0f,0f, -1f,-1f,1f, -1f,1f,1f, -1f,1f,-1f, -1f,-1f,-1f),
            floatArrayOf(0f,1f,0f, -1f,1f,-1f, -1f,1f,1f, 1f,1f,1f, 1f,1f,-1f),
            floatArrayOf(0f,-1f,0f, -1f,-1f,1f, -1f,-1f,-1f, 1f,-1f,-1f, 1f,-1f,1f),
            floatArrayOf(0f,0f,1f, -1f,-1f,1f, 1f,-1f,1f, 1f,1f,1f, -1f,1f,1f),
            floatArrayOf(0f,0f,-1f, 1f,-1f,-1f, -1f,-1f,-1f, -1f,1f,-1f, 1f,1f,-1f))
        fun roundVertices(shape:Shape):List<Float> {
            val values=mutableListOf<Float>()
            fun vertex(x:Double,y:Double,z:Double,nx:Double,ny:Double,nz:Double) {
                values.addAll(listOf(x,y,z,nx,ny,nz).map { it.toFloat() })
            }
            if(shape==Shape.ELLIPSOID) {
                fun point(r:Int,c:Int) {
                    val lat=-PI/2+PI*r/4
                    val lon=2*PI*c/8
                    val nx=cos(lat)*cos(lon); val ny=sin(lat); val nz=cos(lat)*sin(lon)
                    vertex(nx*.5,ny*.5,nz*.5,nx,ny,nz)
                }
                for(r in 0..3) for(c in 0..7) {
                    if(r>0) { point(r,c);point(r+1,c);point(r,c+1) }
                    if(r<3) { point(r,c+1);point(r+1,c);point(r+1,c+1) }
                }
            } else {
                fun side(c:Int,y:Double) {
                    val a=2*PI*c/12; val nx=cos(a); val nz=sin(a)
                    vertex(.5*nx,y,.5*nz,nx,0.0,nz)
                }
                fun cap(c:Int,y:Double) {
                    val a=2*PI*c/12
                    vertex(.5*cos(a),y,.5*sin(a),0.0,if(y>0) 1.0 else -1.0,0.0)
                }
                for(c in 0..11) {
                    side(c,-.5);side(c,.5);side(c+1,-.5)
                    side(c+1,-.5);side(c,.5);side(c+1,.5)
                    vertex(0.0,.5,0.0,0.0,1.0,0.0);cap(c+1,.5);cap(c,.5)
                    vertex(0.0,-.5,0.0,0.0,-1.0,0.0);cap(c,-.5);cap(c+1,-.5)
                }
            }
            return values
        }
        val geometries=linkedMapOf<Shape,List<Float>>()
        val cube=mutableListOf<Float>()
        for(f in faces) for(i in intArrayOf(0,1,2,0,2,3)) {
            repeat(3){cube.add(f[3+i*3+it]/2)}
            repeat(3){cube.add(f[it])}
        }
        geometries[Shape.BOX]=cube
        for(shape in listOf(Shape.ELLIPSOID,Shape.CYLINDER)) if(parts.any { it.shape==shape }) geometries[shape]=roundVertices(shape)
        val usedDetails=parts.mapNotNull(::detailFor).distinct().filter { tile ->
            surfaceTiles[tile]?.let { values ->
                values.size==STUDIO_SURFACE_GRID*STUDIO_SURFACE_GRID && values.all { it.isFinite() && it in .72f..1f }
            } == true
        }
        // Subdivide only surfaces that use the sampled colors. Reuse positions/normals across
        // all detail tiles and a separate COLOR_0 accessor per tile, with no image/sampler dependency.
        val detailGeometry=mutableListOf<Float>()
        val detailSamples=mutableListOf<Int>()
        val divisions=STUDIO_SURFACE_GRID-1
        if(usedDetails.isNotEmpty()) for(f in faces) for(y in 0 until divisions) for(x in 0 until divisions) {
            for((ix,iy) in listOf(x to y,x+1 to y,x+1 to y+1,x to y,x+1 to y+1,x to y+1)) {
                val u=ix.toFloat()/divisions
                val v=iy.toFloat()/divisions
                repeat(3) { axis ->
                    val low=f[3+axis]*(1-u)+f[6+axis]*u
                    val high=f[12+axis]*(1-u)+f[9+axis]*u
                    detailGeometry.add((low*(1-v)+high*v)/2)
                }
                repeat(3) { detailGeometry.add(f[it]) }
                detailSamples.add(iy*STUDIO_SURFACE_GRID+ix)
            }
        }
        val geometryBytes=geometries.values.sumOf { it.size*4 }+detailGeometry.size*4
        val animBytes=if(tracks.isEmpty()) 0 else SAMPLE_COUNT*4+tracks.sumOf { SAMPLE_COUNT*(12+if(it.rotations==null) 0 else 16) }
        val colorBytes=usedDetails.size*detailSamples.size*12
        val bin=ByteBuffer.allocate(geometryBytes+animBytes+colorBytes).order(ByteOrder.LITTLE_ENDIAN)
        val views=JSONArray()
        val accessors=JSONArray()
        fun writeGeometry(vertices:List<Float>):Pair<Int,Int> {
            val offset=bin.position()
            vertices.forEach { bin.putFloat(it) }
            val view=views.length()
            views.put(JSONObject().put("buffer",0).put("byteOffset",offset).put("byteLength",vertices.size*4).put("byteStride",24).put("target",34962))
            val position=accessors.length()
            accessors.put(JSONObject().put("bufferView",view).put("componentType",5126).put("count",vertices.size/6).put("type","VEC3")
                .put("min",JSONArray(listOf(-.5,-.5,-.5))).put("max",JSONArray(listOf(.5,.5,.5))))
            val normal=accessors.length()
            accessors.put(JSONObject().put("bufferView",view).put("byteOffset",12).put("componentType",5126).put("count",vertices.size/6).put("type","VEC3"))
            return position to normal
        }
        val geometryAccessors=geometries.mapValues { (_,vertices) -> writeGeometry(vertices) }
        val detailAttributes=if(usedDetails.isNotEmpty()) writeGeometry(detailGeometry) else null
        val colorAccessors=mutableMapOf<StudioSurfaceTile,Int>()
        for(tile in usedDetails) {
            val offset=bin.position()
            val values=surfaceTiles.getValue(tile)
            detailSamples.forEach { index -> repeat(3) { bin.putFloat(values[index]) } }
            val view=views.length()
            views.put(JSONObject().put("buffer",0).put("byteOffset",offset).put("byteLength",detailSamples.size*12).put("target",34962))
            colorAccessors[tile]=accessors.length()
            accessors.put(JSONObject().put("bufferView",view).put("componentType",5126).put("count",detailSamples.size).put("type","VEC3"))
        }
        val materials=JSONArray(); val meshes=JSONArray(); val nodes=JSONArray(); val ids=JSONArray()
        // Reuse a mesh for each color/finish combination; named nodes remain individually pickable.
        val meshByMaterial=mutableMapOf<SurfaceKey,Int>()
        for((i,p) in parts.withIndex()){
            val surface=finish(p.name)
            val tile=detailFor(p)?.takeIf { it in colorAccessors }
            val meshIndex=meshByMaterial.getOrPut(SurfaceKey(p.color,surface,p.shape,tile)) {
                val index=materials.length()
                val rgb=listOf((p.color shr 16 and 255)/255.0,(p.color shr 8 and 255)/255.0,(p.color and 255)/255.0)
                val material=JSONObject().put("pbrMetallicRoughness",JSONObject()
                    .put("baseColorFactor",JSONArray(rgb+1.0)).put("metallicFactor",surface.metallic).put("roughnessFactor",surface.roughness))
                if(surface.emissive>0.0) material.put("emissiveFactor",JSONArray(rgb.map { it*surface.emissive }))
                materials.put(material)
                val attributes=if(tile!=null) checkNotNull(detailAttributes) else geometryAccessors.getValue(p.shape)
                val geometry=JSONObject().put("POSITION",attributes.first).put("NORMAL",attributes.second)
                tile?.let { geometry.put("COLOR_0",colorAccessors.getValue(it)) }
                meshes.put(JSONObject().put("primitives",JSONArray().put(JSONObject().put("attributes",geometry).put("material",index))))
                index
            }
            nodes.put(JSONObject().put("name",p.name).put("mesh",meshIndex).put("translation",JSONArray(listOf(p.x,p.y,p.z))).put("scale",JSONArray(listOf(p.w,p.h,p.d))).put("rotation",JSONArray(p.rotation)))
            ids.put(i)
        }
        val json=JSONObject().put("asset",JSONObject().put("version","2.0")).put("scene",0)
            .put("scenes",JSONArray().put(JSONObject().put("nodes",ids))).put("nodes",nodes).put("meshes",meshes).put("materials",materials)
        if(tracks.isNotEmpty()) {
            val timeOffset=bin.position()
            for(i in 0 until SAMPLE_COUNT) bin.putFloat(i*4f/(SAMPLE_COUNT-1))
            val timeView=views.length()
            views.put(JSONObject().put("buffer",0).put("byteOffset",timeOffset).put("byteLength",SAMPLE_COUNT*4))
            val timeAccessor=accessors.length()
            accessors.put(JSONObject().put("bufferView",timeView).put("componentType",5126).put("count",SAMPLE_COUNT)
                .put("type","SCALAR").put("min",JSONArray(listOf(0))).put("max",JSONArray(listOf(4))))
            val samplers=JSONArray()
            val channels=JSONArray()
            tracks.forEach { track ->
                val part=parts[track.node]
                fun channel(path:String,components:Int,values:List<List<Float>>) {
                    val offset=bin.position()
                    values.forEach { sample -> sample.forEach { bin.putFloat(it) } }
                    val view=views.length()
                    views.put(JSONObject().put("buffer",0).put("byteOffset",offset).put("byteLength",SAMPLE_COUNT*components*4))
                    val accessor=accessors.length()
                    accessors.put(JSONObject().put("bufferView",view).put("componentType",5126).put("count",SAMPLE_COUNT).put("type","VEC$components"))
                    val sampler=samplers.length()
                    samplers.put(JSONObject().put("input",timeAccessor).put("output",accessor).put("interpolation","LINEAR"))
                    channels.put(JSONObject().put("sampler",sampler).put("target",JSONObject().put("node",track.node).put("path",path)))
                }
                channel("translation",3,track.moves.map { move ->
                    listOf(part.x.toFloat()+move.x,part.y.toFloat()+move.y,part.z.toFloat()+move.z)
                })
                track.rotations?.let { channel("rotation",4,it) }
            }
            json.put("animations",JSONArray().put(JSONObject().put("name","Studio ambient activity").put("samplers",samplers).put("channels",channels)))
        }
        json.put("buffers",JSONArray().put(JSONObject().put("byteLength",bin.capacity())))
            .put("bufferViews",views).put("accessors",accessors)
        val raw=json.toString().toByteArray(Charsets.UTF_8)
        val padded=(raw.size+3)/4*4
        return ByteBuffer.allocate(28+padded+bin.capacity()).order(ByteOrder.LITTLE_ENDIAN)
            .putInt(0x46546C67).putInt(2).putInt(28+padded+bin.capacity()).putInt(padded).putInt(0x4E4F534A)
            .put(raw).apply{repeat(padded-raw.size){put(32.toByte())}}.putInt(bin.capacity()).putInt(0x004E4942).put(bin.array()).array()
    }
}


/** Equipment descriptions are informational; tapping a model never changes the studio ledger. */
internal fun studioRoomDetail(scene: StudioScene, name: String): String? {
    if (name.isBlank() || name in listOf("Floor", "Rear wall", "Side wall") || name.startsWith("Floor joint") ||
        name.endsWith("baseboard") || name.startsWith("Interior wall light") || name=="Interior upper wall trim") return null
    return when (scene) {
        StudioScene.ProductionSound -> when {
            name.startsWith("Field recorder") || name.startsWith("Recorder") || name.startsWith("Wireless") -> "Location recording · captures dialogue and sound during filming."
            name.startsWith("Boom") -> "Boom microphone · captures dialogue from outside the camera frame."
            else -> name
        }
        StudioScene.SoundDesign -> when {
            name.startsWith("Mix") || name.startsWith("Playback") || name.startsWith("Waveform") -> "Sound design desk · builds and balances the film's soundscape."
            else -> name
        }
        StudioScene.DubbingBooth -> when {
            name.startsWith("Microphone") || name.startsWith("Dialogue") || name.startsWith("Script") -> "Dubbing station · records replacement dialogue in sync with the picture."
            else -> name
        }
        StudioScene.VocalBooth -> when {
            name.startsWith("Microphone") || name.startsWith("Sheet music") || name.startsWith("Pop filter") -> "Vocal recording · records performances for the soundtrack."
            else -> name
        }
        StudioScene.ColorSuite -> when {
            name.startsWith("Color") || name.startsWith("Grading") || name.startsWith("Scope") || name.startsWith("Reference") -> "Color grading station · shapes the picture's color and consistency."
            else -> name
        }
        StudioScene.PublicityOffice -> when {
            name.startsWith("Campaign") || name.startsWith("Poster") || name.startsWith("Media") -> "Campaign planning · prepares posters and promotional schedules."
            else -> name
        }
        StudioScene.HairStudio -> when {
            name.startsWith("Styling") || name.startsWith("Salon") || name.startsWith("Mirror") -> "Hair styling station · creates and maintains the character's look."
            else -> name
        }
        StudioScene.CameraDepot -> when {
            name.startsWith("Camera case") || name.startsWith("Equipment shelf") || name.startsWith("Case latch") -> "Equipment storage · keeps cameras and accessories ready for shoots."
            name.startsWith("Camera ") || name.startsWith("Inspection bench") -> "Camera inspection · checks equipment before production."
            else -> name
        }
        StudioScene.ProductionOffice -> when {
            name.startsWith("Planning board") || name.startsWith("Schedule card") -> "Production schedule · coordinates cast, crews and shooting days."
            name.startsWith("Budget laptop") -> "Budget station · tracks planned and committed spending."
            name.startsWith("Script folder") -> "Script folder · keeps production documents together."
            else -> name
        }
        StudioScene.SetWorkshop -> when {
            name.startsWith("Timber") || name.startsWith("Material cart") -> "Material storage · prepares stock for the set."
            name.startsWith("Set frame") || name.startsWith("Painted set") || name.startsWith("Paint container") -> "Set fabrication · builds and finishes scenery."
            name.startsWith("Fabrication bench") || name.startsWith("Bench") -> "Workshop station · assembles set pieces."
            else -> name
        }
        StudioScene.Distribution -> when {
            name.startsWith("Campaign display") -> "Publicity board · reviews release campaign materials."
            name.startsWith("Booking") -> "Distribution desk · coordinates cinema bookings."
            name.startsWith("Delivery") -> "Delivery storage · prepares release materials."
            else -> name
        }
        StudioScene.ArtStudio -> when {
            name.startsWith("Concept") -> "Concept board · plans the visual style of the film."
            name.startsWith("Miniature") || name.startsWith("Material") -> "Scenic model · previews sets and finishes."
            else -> name
        }
        StudioScene.LocationOffice -> when {
            name.startsWith("Map") || name.startsWith("Location map") || name.startsWith("Location photograph") -> "Location board · compares possible filming locations."
            name.startsWith("Location permit") -> "Location documents · track site access and approvals."
            else -> name
        }
        StudioScene.StuntGym -> when {
            name.startsWith("Landing") || name.startsWith("Edge padding") -> "Training area · rehearses supervised stunt movements."
            name.startsWith("Safety") || name.startsWith("Cabinet") -> "Safety equipment storage · keeps protective gear organized."
            else -> name
        }
        StudioScene.DanceStudio -> when {
            name.startsWith("Formation") || name.startsWith("Dance floor") -> "Formation practice · coordinates performer movement."
            name.startsWith("Playback") || name.startsWith("Speaker") -> "Playback station · rehearses timing with music."
            else -> name
        }
        StudioScene.PropsStore -> when {
            name.startsWith("Prop shelf") || name.startsWith("Labeled") -> "Props inventory · keeps scene items organized."
            name.startsWith("Prop assembly") || name.startsWith("Prop model") -> "Props station · prepares objects for filming."
            else -> name
        }
        StudioScene.PracticalWorkshop -> when {
            name.startsWith("Scenic") -> "Scenic test panel · previews physical effects on set."
            name.startsWith("Wind") || name.startsWith("Rain") -> "Weather effects equipment · simulates weather on a controlled set."
            else -> name
        }
        StudioScene.TransportGarage -> when {
            name.startsWith("Van") || name.startsWith("Wheel") -> "Studio transport · moves crew and equipment between locations."
            name.startsWith("Dispatch") || name.startsWith("Vehicle schedule") -> "Dispatch station · coordinates vehicle bookings."
            else -> name
        }
        StudioScene.ScriptStudio -> when {
            name.startsWith("Script") || name.startsWith("Screenplay") -> "Screenplay library · stores drafts and revisions."
            name.startsWith("Story") || name.startsWith("Writing") || name.startsWith("Laptop") -> "Story planning · develops scenes, characters and dialogue."
            else -> name
        }
        StudioScene.DirectorSuite -> when {
            name.startsWith("Shot storyboard") || name.startsWith("Storyboard") -> "Storyboard · plans camera shots and scene order."
            name.startsWith("Director monitor") || name.startsWith("Preview screen") -> "Director preview · reviews the scene."
            else -> name
        }
        StudioScene.CastingRoom -> when {
            name.startsWith("Audition") || name.startsWith("Screen test") || name.startsWith("Camera") -> "Screen test · evaluates performers for their roles."
            name.startsWith("Casting register") || name.startsWith("Reviewer desk") -> "Casting review · compares audition notes."
            else -> name
        }
        StudioScene.Rehearsal -> when {
            name.startsWith("Stage blocking") || name.startsWith("Rehearsal floor") -> "Blocking marks · performers practice movement on set."
            name.startsWith("Dialogue") -> "Dialogue rehearsal · performers practice their lines."
            else -> name
        }
        StudioScene.LightingStage -> when {
            name.startsWith("LED") || name.startsWith("Lighting stand") -> "Lighting rig · adjusts the direction and color of light."
            name.startsWith("Color gel") -> "Lighting gels · change the color of the scene."
            name.startsWith("Console") || name.startsWith("Control") -> "Lighting console · controls the lighting fixtures."
            else -> name
        }
        StudioScene.MakeupSalon -> when {
            name.startsWith("Makeup kit") || name.startsWith("Makeup counter") -> "Makeup station · prepares the character look."
            name.startsWith("Mirror") || name.startsWith("Makeup mirror") -> "Continuity mirror · checks the look between takes."
            else -> name
        }
        else -> name
    }
}


internal fun districtRoofColor(scene: StudioScene): Int? = when(scene) {
    StudioScene.ScriptStudio -> 0x778EAA
    StudioScene.DirectorSuite -> 0x9C805B
    StudioScene.CastingRoom -> 0xA07792
    StudioScene.Rehearsal -> 0x628F81
    StudioScene.LightingStage -> 0x627BAB
    StudioScene.MakeupSalon -> 0xBD877A
    StudioScene.ArtStudio -> 0xA89C63
    StudioScene.LocationOffice -> 0x659C90
    StudioScene.StuntGym -> 0xAF6858
    StudioScene.DanceStudio -> 0x8C77A2
    StudioScene.PropsStore -> 0x975F42
    StudioScene.PracticalWorkshop -> 0x62798C
    StudioScene.TransportGarage -> 0x677D5D
    StudioScene.ProductionSound -> 0x688F9B
    StudioScene.SoundDesign -> 0x6F739C
    StudioScene.DubbingBooth -> 0x975B79
    StudioScene.ColorSuite -> 0x658CA0
    StudioScene.PublicityOffice -> 0xC09156
    StudioScene.HairStudio -> 0xAA7C8F
    StudioScene.VocalBooth -> 0x846D58
    else -> null
}
