"""Skin Draco's original model and export the poses used by the arena."""
from pathlib import Path

import bpy

HERE = Path(__file__).resolve().parent
OUTPUT = HERE.parents[2] / "src/main/resources/assets/green-garden/3d/draco.glb"

# Frame, wing lift, head pitch, back arch, tail sweep, body lift.
CLIPS = {
    "Flight": ((1, .24, -.04, -.025, -.10, .015), (7, -.34, .095, .06, .09, -.025),
               (13, .41, -.08, -.035, .14, .034), (19, -.24, .06, .04, -.12, -.015),
               (25, .24, -.04, -.025, -.10, .015)),
    "Warning": ((1, 0, .03, 0, 0, 0), (8, -.12, .13, .04, -.13, -.03),
                (17, .20, -.20, -.03, .15, .01), (25, .33, -.28, -.07, .08, .025)),
    "Bite": ((1, .18, -.15, -.06, .07, .01), (5, -.12, .34, .15, -.19, -.06),
             (9, -.03, .17, .06, -.07, -.03), (19, .02, .03, 0, .02, 0)),
    "Breath": ((1, .28, -.18, -.08, .08, .015), (5, .38, .14, .07, -.08, -.015),
               (11, .24, .20, .04, .15, -.015), (18, .30, .13, .03, -.13, -.008),
               (25, .14, .08, .02, 0, -.025)),
    "Gust": ((1, .32, -.10, -.04, 0, 0), (5, -.48, .15, .05, -.20, .07),
             (11, .41, -.05, -.03, .16, .02), (16, -.33, .13, .08, -.13, .05),
             (25, .10, -.02, 0, .04, 0)),
    "Swoop": ((1, .31, -.12, -.05, -.07, .03), (5, -.42, .12, .10, .11, .08),
              (12, .20, .16, .12, -.16, .055), (20, -.19, .15, .08, .10, .03),
              (25, .12, .15, .03, 0, -.03)),
    "Recover": ((1, -.26, .20, .03, -.02, -.045), (17, -.20, .27, .03, .065, -.057),
                (33, -.26, .20, .03, -.02, -.045)),
    "Fall": ((1, .05, .05, 0, 0, 0), (7, .34, -.21, -.12, .12, .02),
             (16, -.43, .31, .13, -.32, -.065), (24, -.50, .36, .14, -.37, -.075)),
}


def smooth(lo, hi, value):
    x = min(1, max(0, (value - lo) / (hi - lo)))
    return x * x * (3 - 2 * x)


def rig_model(mesh):
    data = bpy.data.armatures.new("Draco")
    rig = bpy.data.objects.new("Draco rig", data)
    bpy.context.collection.objects.link(rig)
    bpy.context.view_layer.objects.active = rig
    bpy.ops.object.mode_set(mode="EDIT")
    roots = {
        "back": (0, 0, .38), "head": (0, -.16, .47), "tail": (0, .10, .23),
        "wing_left": (-.13, .045, .53), "wing_right": (.13, .045, .53),
    }
    for name, root in roots.items():
        bone = data.edit_bones.new(name)
        bone.head, bone.tail = root, (root[0], root[1], root[2] + .17)
    bpy.ops.object.mode_set(mode="OBJECT")

    groups = {name: mesh.vertex_groups.new(name=name) for name in roots}
    for vertex in mesh.data.vertices:
        x, y, z = mesh.matrix_world @ vertex.co
        wing = smooth(.12, .33, abs(x)) * smooth(.28, .51, z)
        head = (1 - wing) * smooth(.07, .26, -y) * smooth(.28, .50, z)
        tail = (1 - wing - head) * smooth(.11, .32, y) * (1 - smooth(.29, .47, z))
        weights = {"back": 1 - wing - head - tail, "head": head, "tail": tail,
                   "wing_left" if x < 0 else "wing_right": wing}
        for name, weight in weights.items():
            if weight > 0:
                groups[name].add([vertex.index], weight, "REPLACE")
    transform = mesh.matrix_world.copy()
    mesh.parent = rig
    mesh.matrix_world = transform
    modifier = mesh.modifiers.new("Draco skin", "ARMATURE")
    modifier.object = rig
    return rig


def add_clip(rig, name, poses):
    animation = rig.animation_data_create()
    action = animation.action = bpy.data.actions.new(name)
    bones = rig.pose.bones
    for bone in bones:
        bone.rotation_mode = "XYZ"
    for frame, wing, head, back, tail, lift in poses:
        bones["wing_left"].rotation_euler.z = wing
        bones["wing_right"].rotation_euler.z = -wing
        bones["head"].rotation_euler.x = head
        bones["back"].rotation_euler.x = back
        bones["back"].location.y = lift
        bones["tail"].rotation_euler.y = tail
        for bone in bones:
            bone.keyframe_insert(data_path="rotation_euler", frame=frame)
        bones["back"].keyframe_insert(data_path="location", frame=frame)
    track = animation.nla_tracks.new()
    track.name = name
    track.strips.new(name, 1, action)
    animation.action = None
    track.mute = True


def main():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    bpy.context.scene.render.fps = 24
    bpy.ops.import_scene.gltf(filepath=str(HERE / "draco-static.glb"))
    mesh, = (obj for obj in bpy.context.scene.objects if obj.type == "MESH")
    rig = rig_model(mesh)
    for name, poses in CLIPS.items():
        add_clip(rig, name, poses)
    for track in rig.animation_data.nla_tracks:
        track.mute = False
    bpy.ops.export_scene.gltf(filepath=str(OUTPUT), export_format="GLB", export_yup=True,
                              export_animations=True, export_animation_mode="NLA_TRACKS")


if __name__ == "__main__":
    main()
