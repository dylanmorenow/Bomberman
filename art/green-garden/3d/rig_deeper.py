"""Add two animation clips to Deeper with Blender 4.5."""
from math import pi, sin
from pathlib import Path

import bpy

HERE = Path(__file__).resolve().parent
SOURCE = HERE / "deeper-static.glb"
OUTPUT = HERE.parents[2] / "src/main/resources/assets/green-garden/3d/deeper.glb"


def create_rig():
    rig_data = bpy.data.armatures.new("Deeper")
    rig = bpy.data.objects.new("Deeper rig", rig_data)
    bpy.context.collection.objects.link(rig)
    bpy.context.view_layer.objects.active = rig
    bpy.ops.object.mode_set(mode="EDIT")
    for name, head, tail in (
        ("body", (0, 0, 0.36), (0, 0, 0.76)),
        ("left_leg", (-0.13, 0, 0.32), (-0.13, 0, 0.08)),
        ("right_leg", (0.13, 0, 0.32), (0.13, 0, 0.08)),
    ):
        bone = rig_data.edit_bones.new(name)
        bone.head, bone.tail = head, tail
    bpy.ops.object.mode_set(mode="OBJECT")
    return rig


def bind(mesh, rig):
    groups = {name: mesh.vertex_groups.new(name=name) for name in ("body", "left_leg", "right_leg")}
    for vertex in mesh.data.vertices:
        point = mesh.matrix_world @ vertex.co
        # Blend the boot into the hip and leave the coat, hands, and backpack on the torso.
        leg = max(0, min(1, (0.34 - point.z) / 0.14)) * min(1, abs(point.x) / 0.07)
        leg = leg * leg * (3 - 2 * leg)
        if leg > 0:
            groups["left_leg" if point.x < 0 else "right_leg"].add([vertex.index], leg, "REPLACE")
        if leg < 1:
            groups["body"].add([vertex.index], 1 - leg, "REPLACE")
    transform = mesh.matrix_world.copy()
    mesh.parent = rig
    mesh.matrix_world = transform
    modifier = mesh.modifiers.new("Deeper skin", "ARMATURE")
    modifier.object = rig


def animate(rig, name, duration, walking):
    animation = rig.animation_data_create()
    animation.action = bpy.data.actions.new(name)
    action = animation.action
    body = rig.pose.bones["body"]
    left = rig.pose.bones["left_leg"]
    right = rig.pose.bones["right_leg"]
    for bone in (body, left, right):
        bone.rotation_mode = "XYZ"
    for step in range(9):
        frame = 1 + step * duration // 8
        wave = sin(step * 2 * pi / 8)
        body.rotation_euler.z = wave * (0.042 if walking else 0.012)
        body.location.y = abs(wave) * (0.021 if walking else 0.009)
        left.rotation_euler.x = wave * 0.39 if walking else 0
        right.rotation_euler.x = -left.rotation_euler.x
        for bone in (body, left, right):
            bone.keyframe_insert(data_path="rotation_euler", frame=frame)
            bone.keyframe_insert(data_path="location", frame=frame)
    track = animation.nla_tracks.new()
    track.name = name
    track.strips.new(name, 1, action)
    # Each exported track is an independent clip beginning at its first frame.
    animation.action = None
    track.mute = True


def main():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    bpy.context.scene.render.fps = 24
    bpy.ops.import_scene.gltf(filepath=str(SOURCE))
    meshes = [obj for obj in bpy.context.scene.objects if obj.type == "MESH"]
    assert len(meshes) == 1
    rig = create_rig()
    bind(meshes[0], rig)
    animate(rig, "Idle", 48, False)
    animate(rig, "Walk", 16, True)
    for track in rig.animation_data.nla_tracks:
        track.mute = False
    bpy.ops.export_scene.gltf(filepath=str(OUTPUT), export_format="GLB", export_yup=True,
                              export_animations=True, export_animation_mode="NLA_TRACKS")


if __name__ == "__main__":
    main()
