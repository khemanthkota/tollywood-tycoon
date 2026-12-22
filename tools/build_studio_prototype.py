"""Generate original offline GLB scenes. Run from root with blender -b -t 2 -P this_file."""
from pathlib import Path
import math
import random
import sys
import bpy

OUT = Path("app/src/main/assets/models/studio").resolve()
random.seed(23)

def material(name, color, grain=0, emit=0, metal=0):
    mat = bpy.data.materials.new(name)
    mat.use_nodes = True
    nodes = mat.node_tree.nodes
    shader = nodes.get("Principled BSDF")
    shader.inputs["Base Color"].default_value = (*color, 1)
    shader.inputs["Metallic"].default_value = metal
    shader.inputs["Roughness"].default_value = .58
    if emit:
        shader.inputs["Emission Color"].default_value = (*color, 1)
        shader.inputs["Emission Strength"].default_value = emit
    if grain:
        img = bpy.data.images.new(name, width=64, height=64)
        pixels = []
        for y in range(64):
            for x in range(64):
                value = 1 - grain * random.random()
                if name == "Oak" and y % 13 == 0:
                    value *= .6
                if name == "Concrete" and (x % 32 == 0 or y % 32 == 0):
                    value *= .62
                pixels.extend([min(1, component ** .45 * value) for component in color] + [1])
        img.pixels = pixels
        img.pack()
        texture = nodes.new("ShaderNodeTexImage")
        texture.image = img
        mat.node_tree.links.new(texture.outputs["Color"], shader.inputs["Base Color"])
    return mat

def box(name, loc, dims, mat, bevel=.025):
    bpy.ops.mesh.primitive_cube_add(size=1, location=loc)
    obj = bpy.context.object
    obj.name = name
    obj.dimensions = dims
    bpy.ops.object.transform_apply(location=False, rotation=False, scale=True)
    if bevel:
        edge = obj.modifiers.new("Rounded edges", "BEVEL")
        edge.width = bevel
        edge.segments = 2
        bpy.ops.object.modifier_apply(modifier=edge.name)
        norm = obj.modifiers.new("Normals", "WEIGHTED_NORMAL")
        bpy.ops.object.modifier_apply(modifier=norm.name)
    obj.data.materials.append(mat)
    return obj

def sphere(name, loc, dims, mat):
    bpy.ops.mesh.primitive_uv_sphere_add(segments=16, ring_count=8, location=loc)
    obj = bpy.context.object
    obj.name = name
    obj.scale = dims
    obj.data.materials.append(mat)
    for poly in obj.data.polygons:
        poly.use_smooth = True
    return obj

def person(x, y, jacket, skin, sitting=False):
    root = bpy.data.objects.new("Moving crew member", None)
    bpy.context.collection.objects.link(root)
    base = .25 if sitting else 0
    parts = [
        sphere("Head", (0, 0, 1.66-base), (.137,.118,.166), skin),
        sphere("Hair", (0, .022, 1.75-base), (.139,.116,.102), black),
        sphere("Jacket", (0, .02, 1.25-base), (.228,.135,.306), jacket),
    ]
    for side in (-1, 1):
        arm = sphere("Sleeve", (side*.23, -.015, 1.24-base), (.075,.080,.235), jacket)
        arm.rotation_euler.y = side*.2
        parts.extend([arm, sphere("Hand", (side*.28,-.012,1-base), (.052,.055,.080), skin)])
        parts.append(sphere("Trousers", (side*.105,0,.55), (.098,.091,.4), black))
        parts.append(sphere("Boot", (side*.105,-.08,.12), (.10,.15,.079), black))
    for part in parts:
        part.parent = root
    for frame, dx, turn in [(1,0,-.08),(24,.15,.11),(48,0,-.08)]:
        root.location = (x+dx, y, 0)
        root.rotation_euler.z = turn
        root.keyframe_insert("location", frame=frame)
        root.keyframe_insert("rotation_euler", frame=frame)
    root.animation_data.action.name = "Working crew"

def export(name):
    bpy.context.scene.frame_set(1)
    bpy.ops.export_scene.gltf(filepath=str(OUT / (name + ".glb")), export_format="GLB",
        export_animation_mode="SCENE", export_frame_range=True)

def begin():
    bpy.ops.object.select_all(action="SELECT")
    bpy.ops.object.delete(use_global=False)
    bpy.context.scene.frame_start = 1
    bpy.context.scene.frame_end = 48
    bpy.context.scene.render.fps = 24

OUT.mkdir(parents=True, exist_ok=True)
concrete=material("Concrete",(.28,.29,.30),.24)
oak=material("Oak",(.49,.27,.13),.20)
black=material("Charcoal",(.035,.043,.056),.18)
metal=material("Brushed steel",(.43,.47,.51),.13,metal=.45)
blue=material("Indigo acoustic fabric",(.10,.18,.31),.22)
warm=material("Ochre",(.77,.30,.09),.13)
white=material("Diffuser",(.93,.81,.56),emit=1)
screen=material("Monitor",(.09,.56,.91),emit=.75)
skin=material("Golden brown",(.57,.31,.17))
deep=material("Deep brown",(.28,.11,.055))
green=material("Painted cyc",(.09,.48,.31),.1)
glass=material("Tinted glazing",(.16,.35,.45),metal=.35)
grass=material("Grass",(.19,.34,.14),.27)

begin()
box("Backlot", (0,0,-.22),(26,25,.4), grass)
box("Drive and loading area", (0,-2.7,-.015),(21,3.4,.05), concrete)
for x in range(-9,11,2):
    box("Road marking", (x,-2.7,.02),(.8,.06,.012),white,0)
for x in (-10,10):
    for y in (-4,0,4):
        box("Tree trunk",(x,y,.55),(.15,.15,1.1),oak)
        sphere("Tree crown",(x,y,1.63),(.65,.61,.98),grass)
box("High bay structure",(-4,2,2.05),(8,6,4.1),metal)
for i in range(29):
    box("Standing seam",(-7.9+i*.28,2,4.14),(.055,6.1,.12),black,.008)
for i in range(23):
    box("Siding rib",(-7.9+i*.35,-1.03,2),(.07,.10,3.8),black,.007)
box("Loading door",(-4,-1.12,1.45),(3.1,.25,2.9),black)
for z in range(1,13):
    box("Door slat",(-4,-1.26,z*.21),(2.96,.03,.025),metal,0)
box("Soundstage marquee",(-4,-1.28,3.5),(3.55,.20,.22),white)
box("Edit house main mass",(4,2,1.5),(6.6,5,3),concrete)
box("Edit house canopy",(4,-.56,2.4),(7,.96,.20),oak)
box("Edit house windows",(4,-.52,1.57),(6.2,.15,1.5),glass)
for x in range(1,8):
    box("Window mullion",(x,-.64,1.57),(.08,.12,1.52),black)
box("Edit roof parapet",(4,2,3.15),(6.8,5.2,.32),blue)
# Three low buildings on the opposite side of the main road. Their named
# surfaces are selectable in Filament and open the corresponding room previews.
# Keep meshes simple, use existing textures and ensure all doors face the road.
def rooftop_label(name, text, loc, size=.82):
    bpy.ops.object.text_add(location=loc)
    label = bpy.context.object
    label.name = name
    label.data.body = text
    label.data.align_x = "CENTER"
    label.data.align_y = "CENTER"
    label.data.size = size
    label.data.materials.append(white)
    bpy.ops.object.convert(target="MESH")

rooftop_label("Soundstage marquee roof", "SOUNDSTAGE", (-4,2,4.28), .84)
rooftop_label("Edit roof sign", "EDITING", (4,2,3.38), .84)

def annex(prefix, x, height, accent, glazing):
    y = -6.9
    w, d = 5.1, 3.5
    box(prefix + " foundation", (x,y,.12),(w+.25,d+.25,.24), concrete,0)
    box(prefix + " walls", (x,y,height/2+.14),(w,d,height), concrete,.018)
    box(prefix + " roof", (x,y,height+.22),(w+.25,d+.26,.20), accent,.015)
    for side in (-1,1):
        box(prefix + " front window", (x+side*1.42,y+d/2+.02,1.08),(1.35,.09,1.15), glazing,0)
        box(prefix + " window frame", (x+side*1.42,y+d/2+.075,1.08),(.08,.10,1.18),black,0)
    box(prefix + " doorway", (x,y+d/2+.03,.96),(.95,.09,1.65),black,0)
    box(prefix + " canopy", (x,y+d/2+.34,1.96),(1.75,.8,.12),accent,0)
    box(prefix + " entry path", (x,-4.6,.02),(1.3,1.3,.045),concrete,0)
    # The outer elevation is visible from the opening camera angle; distinguish
    # each building with windows, acoustic strips, or server-room vents.
    if prefix == "Recording":
        for i in range(8):
            box(prefix + " acoustic facade", (x-2.1+i*.6,y-d/2-.035,1.10),(.32,.10,1.6),blue,0)
    elif prefix == "Wardrobe":
        for side in (-1,1):
            box(prefix + " display window", (x+side*1.28,y-d/2-.03,1.18),(2.1,.10,1.40),glass,0)
            box(prefix + " display frame", (x+side*1.28,y-d/2-.09,1.18),(.08,.08,1.40),warm,0)
        box(prefix + " display awning", (x,y-d/2-.27,1.97),(4.8,.65,.15),warm,0)
    else:
        for i in range(5):
            box(prefix + " ventilation", (x-1.95+i*.97,y-d/2-.04,1.26),(.67,.15,1.4),black,0)
        box(prefix + " signal band", (x,y-d/2-.15,2.15),(4.4,.08,.16),screen,0)
    # Roof lettering is readable from the opening orbit and itself selectable.
    rooftop_label(prefix + " rooftop sign", prefix.upper(), (x,y,height+.35))

annex("Recording", -7.1, 2.3, blue, glass)
annex("Wardrobe", 0, 2.1, warm, glass)
annex("Effects", 7.1, 2.6, green, screen)

# A second avenue connects production services behind the original soundstage.
box("Service lane", (0,5.9,.012),(24,1.6,.04),concrete,0)
for x in range(-10,12,2):
    box("Service lane marking",(x,5.9,.038),(.7,.065,.012),white,0)

def service_building(prefix, title, x, height, accent, style):
    y = 9.0
    w, d = 4.95, 3.3
    box(prefix + " walls",(x,y,height/2),(w,d,height),concrete,.015)
    box(prefix + " roof",(x,y,height+.10),(w+.18,d+.18,.20),accent,0)
    box(prefix + " doorway",(x,y-d/2-.03,.91),(.95,.08,1.7),black,0)
    box(prefix + " entry path",(x,6.80,.035),(1.05,1.10,.02),concrete,0)
    if style == "depot":
        for side in (-1,1):
            box(prefix + " loading bay",(x+side*1.48,y-d/2-.08,.87),(1.35,.15,1.6),metal,0)
            for row in range(4):
                box(prefix + " shutter rail",(x+side*1.48,y-d/2-.17,.32+row*.36),(1.35,.05,.06),black,0)
    elif style == "office":
        for side in (-1,1):
            box(prefix + " office window",(x+side*1.48,y-d/2-.04,1.26),(1.6,.10,1.12),glass,0)
            box(prefix + " window divider",(x+side*1.48,y-d/2-.10,1.26),(.07,.09,1.12),accent,0)
        box(prefix + " lobby awning",(x,y-d/2-.40,2.0),(4.8,.85,.15),oak,0)
    elif style == "workshop":
        box(prefix + " roller door",(x,y-d/2-.08,1.1),(3.6,.16,2.05),black,0)
        for row in range(5):
            box(prefix + " roller slat",(x,y-d/2-.18,.4+row*.32),(3.5,.06,.07),metal,0)
    else:
        for side in (-1,1):
            box(prefix + " poster lightbox",(x+side*1.48,y-d/2-.10,1.3),(1.2,.12,1.7),screen if side==-1 else warm,0)
        box(prefix + " marquee",(x,y-d/2-.35,2.35),(4.8,.74,.18),white,0)
    rooftop_label(prefix + " rooftop sign", title, (x,y,height+.22), .78)

service_building("CameraDepot","CAMERAS",-9,2.4,blue,"depot")
service_building("ProductionOffice","OFFICE",-3,2.7,oak,"office")
service_building("SetWorkshop","WORKSHOP",3,2.5,warm,"workshop")
service_building("Distribution","RELEASE",9,2.8,green,"release")
person(-3,-2,warm,deep)
person(4,-2,blue,skin)
export("backlot")
if "--" in sys.argv and "backlot-only" in sys.argv[sys.argv.index("--")+1:]:
    sys.exit(0)

begin()
box("Studio floor",(0,0,-.14),(12,9,.28),concrete)
box("Acoustic rear wall",(0,4.1,2.15),(12,.3,4.3),black)
box("Side wall",(-5.8,1.6,2.2),(.3,5,4.4),blue)
box("Green cyclorama",(0,2.7,1.55),(7,.3,3.1),green,.14)
box("Set floor",(0,1.35,.02),(7,2.7,.05),green)
for x in (-4,-2,0,2,4):
    box("Overhead truss",(x,1,4.2),(.14,6.6,.18),metal)
    box("Softbox",(x,.6,3.92),(.76,.47,.16),white,.06)
for z in (.8,2.,3.2):
    box("Rear acoustic rail",(0,3.9,z),(11,.09,.10),metal)
for x in (-3.9, 3.9):
    box("Road case",(x,1.4,.36),(1.1,.64,.72),black)
    for z in (.12,.60):
        box("Case bumper",(x,1.05,z),(1.12,.06,.10),metal)
for side in (-1,1):
    leg=box("Tripod leg",(side*.24,-1.68,.57),(.07,.07,1.22),metal)
    leg.rotation_euler.y=-side*.41
leg=box("Tripod rear leg",(0,-2.01,.57),(.07,.07,1.22),metal)
leg.rotation_euler.x=.40
box("Camera body",(0,-1.72,1.24),(.46,.54,.34),black)
box("Matte box",(0,-1.37,1.24),(.56,.16,.36),metal)
box("Camera monitor",(0,-1.88,1.52),(.36,.09,.20),screen)
person(.65,-2.1,blue,deep)
person(-.65,1.25,warm,skin)
export("soundstage")

begin()
box("Oak floor",(0,0,-.14),(10,8,.28),oak)
box("Acoustic wall",(0,3.6,1.65),(10,.3,3.3),blue)
box("Side wall",(-4.8,1.2,1.65),(.3,5,3.3),concrete)
for x in range(-14,15):
    box("Acoustic slat",(x*.31,3.40,1.9),(.052,.12,2.64),oak)
box("Bias light",(0,3.20,2.84),(8,.09,.10),white)
for x in (-2.7,2.7):
    box("Speaker cabinet",(x,2.9,1.55),(.60,.45,.8),black)
    sphere("Speaker cone",(x,2.65,1.54),(.18,.055,.18),metal)
box("Worktop",(0,1.80,.82),(5.9,1.25,.10),oak)
for x in (-2.75,2.75):
    box("Desk pedestal",(x,1.8,.40),(.37,.86,.8),black)
for x in (-1.46,0,1.46):
    box("Grading monitor bezel",(x,2.22,1.32),(1.39,.12,.79),black)
    box("Screen panel",(x,2.14,1.33),(1.29,.07,.67),blue)
    for row in range(5):
        box("Edit timeline track",(x-.46+row*.092,2.095,1.11+row*.09),
            (.28+random.random()*.42,.012,.041),screen if row%2 else warm)
box("Control surface",(0,1.43,.91),(1.5,.49,.09),black)
for row in range(4):
    for col in range(10):
        box("Console key",((col-4.5)*.114,1.26+row*.10,.965),(.063,.054,.018),
            screen if (col+row)%4==0 else metal,.006)
box("Editing chair",(0,.4,.43),(.62,.5,.17),blue)
box("Chair back",(0,.15,.79),(.62,.13,.65),blue)
for x in (3.9,4.4):
    box("Media rack",(x,2,1.10),(.42,.78,2.2),black)
    for row in range(9):
        box("Rack indicator",(x,1.595,.25+row*.16),(.19,.012,.035),screen)
person(.12,.46,blue,skin,True)
person(2.14,.30,warm,deep)
export("editing")
