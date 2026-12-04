#!/usr/bin/env python3
"""Blender-only original folded-paper studies for review, never release approval.

Run: blender --background --python tools/content/render_gate0.py -- --output content/gate0
Optional --ids 1,35 and --resolution 1440. Final metadata remains unapproved.
These are original multi-facet paper sculptures, not verified single-sheet
crease patterns. Do not credit them as traditional origami or use them to claim
Gate 0 passed before a human art/foldability/rights review.
"""
from __future__ import annotations

import argparse
import json
import math
from pathlib import Path
import sys

import bpy
from mathutils import Vector

ROOT = Path(__file__).resolve().parents[2]
TOKENS = {"kozo":"F2EDE4", "washi":"D9D2C5", "kuro":"2B2724", "ai":"26415E", "jade":"4E7C6B", "kraft":"B98A55", "gold":"C9A55A", "sakura":"E7B8B2", "beni":"A8432F"}
IDS = [1, 35, 60, 101, 132, 138, 189, 226, 309, 333]
MATERIALS = {}


def linear(v):
    return v/12.92 if v <= .04045 else ((v+.055)/1.055)**2.4


def paper(token):
    if token in MATERIALS:
        return MATERIALS[token]
    mat = bpy.data.materials.new("Paper / " + token)
    mat.use_nodes = True
    nodes = mat.node_tree.nodes
    bsdf = nodes.get("Principled BSDF")
    rgb = [linear(int(TOKENS[token][i:i+2], 16)/255) for i in (0,2,4)]
    bsdf.inputs["Base Color"].default_value = (*rgb, 1)
    bsdf.inputs["Roughness"].default_value = .94
    bsdf.inputs["Specular IOR Level"].default_value = .15
    noise = nodes.new("ShaderNodeTexNoise")
    noise.inputs["Scale"].default_value = 180
    noise.inputs["Detail"].default_value = 2
    bump = nodes.new("ShaderNodeBump")
    bump.inputs["Strength"].default_value = .09
    bump.inputs["Distance"].default_value = .006
    mat.node_tree.links.new(noise.outputs["Fac"], bump.inputs["Height"])
    mat.node_tree.links.new(bump.outputs["Normal"], bsdf.inputs["Normal"])
    MATERIALS[token] = mat
    return mat


def sheet(name, vertices, faces, token, thickness=.008):
    mesh = bpy.data.meshes.new(name)
    mesh.from_pydata(vertices, [], faces)
    mesh.update()
    obj = bpy.data.objects.new(name, mesh)
    bpy.context.collection.objects.link(obj)
    obj.data.materials.append(paper(token))
    solid = obj.modifiers.new("Paper edge", "SOLIDIFY")
    solid.thickness = thickness
    solid.offset = 0
    bevel = obj.modifiers.new("Soft fold edge", "BEVEL")
    bevel.width = .003
    bevel.segments = 1
    return obj


def ridge(name, base, tip, width, lift, token, z=0):
    bx, by = base
    tx, ty = tip
    dx, dy = tx-bx, ty-by
    length = math.hypot(dx,dy)
    px, py = -dy/length*width, dx/length*width
    mx, my = bx+dx*.45, by+dy*.45
    return sheet(name, [(bx,by,z),(mx+px,my+py,z+.025),(tx,ty,z+.045),(mx-px,my-py,z+.025),(mx,my,z+lift)],
                 [(0,1,4),(1,2,4),(2,3,4),(3,0,4)], token)


def fan(name, outline, center, token):
    verts = list(outline) + [center]
    return sheet(name, verts, [(i, (i+1)%len(outline), len(outline)) for i in range(len(outline))], token)


def crane():
    # Elevated wings, inward body pleats and reverse-fold suggestion in the neck.
    ridge("breast", (-.25,-.35), (.25,.32), .49,.38,"kozo", .22)
    sheet("left wing", [(-.25,-.14,.30),(-2.15,.96,.24),(-.65,.88,.65),(-.20,.21,.48),(-1.15,.62,.46)],
          [(0,1,4),(1,2,4),(2,3,4),(3,0,4)], "kozo")
    sheet("right wing", [(.19,-.05,.42),(1.87,1.43,.12),(.55,.94,.85),(.12,.32,.58),(1.1,.77,.55)],
          [(0,1,4),(1,2,4),(2,3,4),(3,0,4)], "kozo")
    sheet("long neck", [(-.14,.10,.48),(-.68,.70,.56),(-.98,1.58,.22),(-1.23,1.60,.18),(-.75,.50,.30)],
          [(0,1,4),(1,2,4),(2,3,4)], "kozo")
    sheet("folded head", [(-.99,1.58,.22),(-1.23,1.60,.18),(-1.51,1.36,.12),(-1.15,1.40,.30)], [(0,1,3),(1,2,3)], "kozo")
    sheet("red crown", [(-1.07,1.56,.24),(-1.20,1.59,.21),(-1.27,1.52,.23)], [(0,1,2)], "beni")
    ridge("tail", (.17,-.14),(.86,-1.32),.15,.15,"kozo", .19)


def morpho():
    for s in (-1,1):
        fan(f"upper wing {s}", [(s*.04,.12,.32),(s*1.73,1.34,.06),(s*1.93,.50,.09),(s*1.60,-.05,.16),(s*.08,-.20,.26)],(s*.80,.47,.66),"ai")
        fan(f"lower wing {s}", [(s*.08,-.16,.26),(s*1.58,-.07,.15),(s*1.30,-1.20,.08),(s*.62,-1.49,.15),(s*.02,-.62,.27)],(s*.65,-.65,.53),"ai")
        ridge(f"antenna {s}", (s*.025,.57),(s*.27,1.02),.025,.025,"kuro",.35)
    ridge("thorax",(0,-.80),(0,.74),.105,.18,"kuro",.33)


def frog():
    fan("body", [(-.66,-.65,.15),(.66,-.65,.15),(.55,.45,.15),(-.55,.45,.15)],(0,-.06,.62),"jade")
    fan("head", [(-.68,.41,.18),(-.64,.97,.20),(.64,.97,.20),(.68,.41,.18)],(0,.69,.59),"jade")
    for s in (-1,1):
        fan(f"folded hind leg {s}",[(s*.44,-.31,.31),(s*1.30,-.33,.13),(s*1.44,-1.24,.10),(s*.78,-.86,.20)],(s*1.01,-.69,.50),"jade")
        ridge(f"front leg {s}",(s*.48,.55),(s*1.10,.02),.12,.15,"jade",.13)
        ridge(f"front hand {s}",(s*1.05,.04),(s*1.50,.18),.14,.05,"jade",.12)
        ridge(f"back foot {s}",(s*1.21,-1.03),(s*1.62,-1.43),.19,.10,"jade",.1)
        ridge(f"red eye {s}",(s*.41,.76),(s*.49,1.10),.13,.12,"beni",.39)


def hummingbird():
    ridge("body",(-.45,-.57),(.52,.35),.31,.31,"jade",.24)
    ridge("head",(.33,.20),(.72,.64),.22,.18,"jade",.33)
    ridge("beak",(.63,.57),(1.80,.72),.055,.04,"jade",.39)
    sheet("raised near wing", [(-.02,.08,.35),(-.63,1.88,.18),(-1.19,1.02,.42),(-.57,.42,.62)], [(0,1,3),(1,2,3),(2,0,3)], "jade")
    sheet("rear wing", [(-.22,-.02,.18),(-1.94,.56,.10),(-.73,.77,.33)], [(0,1,2)], "jade")
    ridge("tail 1",(-.36,-.43),(-1.12,-1.13),.15,.10,"jade",.20)
    ridge("tail 2",(-.26,-.49),(-.64,-1.34),.13,.10,"jade",.22)
    sheet("ruby throat",[(.43,.26,.61),(.68,.37,.53),(.26,-.03,.53)],[(0,1,2)],"beni")


def hare():
    fan("haunch",[(-1.05,-.80,.15),(-1.23,.02,.08),(-.61,.58,.10),(.20,.18,.12),(.35,-.82,.16)],(-.43,-.18,.76),"kozo")
    fan("chest",[(.16,-.73,.21),(.65,-.79,.20),(.76,.28,.24),(.12,.46,.21)],(.45,-.1,.59),"kozo")
    ridge("head",(.35,.18),(.96,.72),.28,.25,"kozo",.27)
    ridge("near ear",(.58,.66),(.67,1.94),.15,.18,"kozo",.36)
    ridge("far ear",(.41,.68),(-.02,1.76),.13,.16,"kozo",.29)
    ridge("front paw",(.48,-.67),(1.04,-.89),.15,.1,"kozo",.15)
    ridge("back paw",(-.58,-.70),(.16,-.98),.22,.12,"kozo",.14)
    ridge("tail",(-1.02,-.35),(-1.52,-.01),.19,.17,"kozo",.10)


def koi():
    fan("fish body",[(-1.26,-.13,.15),(-.63,.57,.13),(.70,.40,.16),(1.16,.03,.18),(.59,-.44,.14),(-.53,-.47,.13)],(-.08,.07,.64),"kozo")
    sheet("forked tail",[(-1.01,-.08,.16),(-1.92,.89,.08),(-1.70,-.13,.20),(-2.02,-.94,.06),(-1.12,-.31,.19)],[(0,1,2),(0,2,4),(2,3,4)],"kozo")
    ridge("upper fin",(-.25,.43),(-.51,1.05),.27,.16,"kozo",.18)
    ridge("lower fin",(.05,-.33),(-.24,-.91),.28,.13,"kozo",.18)
    sheet("head marking",[(.63,.37,.22),(1.12,.02,.23),(.58,-.39,.20),(.43,.01,.57)],[(0,1,3),(1,2,3)],"beni")
    sheet("back marking",[(-.66,.54,.18),(-.18,.45,.31),(-.06,.07,.67),(-.60,-.10,.45)],[(0,1,2),(0,2,3)],"beni")


def lotus():
    for angle in range(0,360,45):
        a=math.radians(angle)
        ridge(f"leaf {angle}",(0,-.44),(math.cos(a)*1.67,math.sin(a)*.68-.47),.40,.11,"jade",.08)
    for layer,(count,length,width,z) in enumerate(((7,1.72,.40,.17),(5,1.38,.35,.39),(3,1.08,.29,.63))):
        for i in range(count):
            angle=math.radians(-79+158*i/max(1,count-1))
            ridge(f"petal {layer}-{i}",(0,-.42),(math.sin(angle)*length,math.cos(angle)*length-.42),width,.27,"sakura",z)


def dragonfly():
    for s in (-1,1):
        ridge(f"upper wing {s}",(s*.06,.39),(s*1.93,1.12),.30,.21,"ai",.25)
        ridge(f"lower wing {s}",(s*.08,.11),(s*1.95,-.31),.31,.23,"ai",.29)
    ridge("long abdomen",(0,-1.83),(0,.72),.13,.18,"ai",.34)
    ridge("head",(0,.63),(0,.97),.17,.18,"ai",.33)


def fox():
    fan("head",[(-1.08,.51,.15),(-.93,-.31,.21),(0,-1.20,.24),(.93,-.31,.21),(1.08,.51,.15)],(0,.04,.78),"beni")
    ridge("left ear",(-.70,.33),(-.93,1.71),.32,.22,"beni",.19)
    ridge("right ear",(.70,.33),(.93,1.71),.32,.22,"beni",.19)
    sheet("left cheek fold",[(-.99,-.18,.23),(-1.32,-.56,.09),(0,-1.18,.26),(-.39,-.33,.57)],[(0,1,3),(1,2,3)],"beni")
    sheet("right cheek fold",[(.99,-.18,.23),(1.32,-.56,.09),(0,-1.18,.26),(.39,-.33,.57)],[(0,3,1),(1,3,2)],"beni")
    ridge("muzzle",(0,-.60),(0,-1.25),.17,.18,"beni",.30)


def turtle():
    fan("shell",[(-.81,-.79,.15),(.0,-1.12,.14),(.82,-.78,.15),(1.02,.16,.16),(.59,.79,.17),(-.62,.82,.16),(-1.03,.13,.15)],(0,-.01,.75),"jade")
    for s in (-1,1):
        ridge(f"front flipper {s}",(s*.72,.44),(s*1.88,1.05),.29,.11,"jade",.10)
        ridge(f"hind flipper {s}",(s*.63,-.74),(s*1.31,-1.31),.25,.09,"jade",.08)
    ridge("head",(0,.65),(.01,1.47),.26,.20,"jade",.17)
    ridge("tail",(0,-.94),(0,-1.44),.09,.1,"jade",.1)


BUILDERS={1:crane,35:morpho,60:frog,101:hummingbird,132:hare,138:koi,189:lotus,226:dragonfly,309:fox,333:turtle}


def setup(resolution):
    bpy.ops.object.select_all(action="SELECT")
    bpy.ops.object.delete(use_global=False)
    scene=bpy.context.scene
    scene.render.engine="CYCLES"
    scene.cycles.device="CPU"
    scene.cycles.samples=24
    # Minimal Blender builds can omit OpenImageDenoise. Keep CPU reproducibility.
    scene.cycles.use_denoising=False
    scene.render.resolution_x=resolution
    scene.render.resolution_y=resolution
    scene.render.resolution_percentage=100
    scene.render.film_transparent=True
    scene.render.image_settings.file_format="PNG"
    scene.render.image_settings.color_mode="RGBA"
    scene.render.threads_mode="FIXED"
    scene.render.threads=4
    scene.view_settings.view_transform="Standard"
    scene.view_settings.look="Medium High Contrast" if "Medium High Contrast" in [] else "None"
    scene.view_settings.exposure=0
    scene.view_settings.gamma=1
    scene.world.use_nodes=True
    scene.world.node_tree.nodes.get("Background").inputs["Color"].default_value=(.65,.65,.65,1)
    scene.world.node_tree.nodes.get("Background").inputs["Strength"].default_value=.35
    bpy.ops.object.light_add(type="AREA", location=(-3,4,7))
    light=bpy.context.object
    light.name="LOCKED / single top-left key"
    light.data.energy=420
    light.data.shape="DISK"
    light.data.size=4.5
    light.rotation_euler=(Vector((0,0,.3))-light.location).to_track_quat("-Z","Y").to_euler()
    bpy.ops.object.camera_add(location=(0,-2.4,10))
    camera=bpy.context.object
    camera.name="LOCKED / orthographic paper camera"
    camera.rotation_euler=(Vector((0,0,.3))-camera.location).to_track_quat("-Z","Y").to_euler()
    camera.data.type="ORTHO"
    camera.data.ortho_scale=4.7
    scene.camera=camera
    return scene


def main():
    args=sys.argv[sys.argv.index("--")+1:] if "--" in sys.argv else []
    parser=argparse.ArgumentParser()
    parser.add_argument("--output",type=Path,default=ROOT/"content/gate0")
    parser.add_argument("--ids",default=",".join(map(str,IDS)))
    parser.add_argument("--resolution",type=int,default=1440)
    parsed=parser.parse_args(args)
    parsed.output.mkdir(parents=True,exist_ok=True)
    rows={r["fold_no"]:r for r in json.loads((ROOT/"content/catalogue.json").read_text())}
    scene=setup(parsed.resolution)
    selected=[int(x) for x in parsed.ids.split(",")]
    for num in selected:
        for obj in list(bpy.data.objects):
            if obj.type=="MESH":
                bpy.data.objects.remove(obj,do_unlink=True)
        BUILDERS[num]()
        folder=parsed.output/"renders"/f"{num:03}"
        folder.mkdir(parents=True,exist_ok=True)
        scene.render.filepath=str(folder/"subject.png")
        bpy.ops.render.render(write_still=True)
        # A per-model file is a rebuildable inspectable review deliverable.
        bpy.ops.wm.save_as_mainfile(filepath=str(folder/"study.blend"),compress=True)
        (folder/"study.json").write_text(json.dumps({"id":num,"name":rows[num]["name"],"status":"candidate","art_approved":False,
          "construction":"Original procedural multi-facet paper sculpture; physical foldability has not been verified.",
          "source":"tools/content/render_gate0.py","render_engine":"Blender Cycles CPU","samples":24,"resolution":parsed.resolution},indent=2)+"\n")
        print(f"ORI HON CANDIDATE {num:03} rendered; NOT APPROVED",flush=True)


if __name__=="__main__":
    main()
