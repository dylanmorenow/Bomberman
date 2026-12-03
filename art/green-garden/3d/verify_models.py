"""Reimport each shipped GLB, verify placement, and render the review sheet."""
import json
import struct
import sys
from pathlib import Path

import bpy
from mathutils import Vector

HERE = Path(__file__).resolve().parent
MODELS = HERE.parents[2] / "src/main/resources/assets/green-garden/3d"

GROUPS = {
    "arena": ["floor-tile", "stone-block", "wood-crate", "reinforced-block", "exit-arch", "exit-lock"],
    "actors": ["deeper", "enemy-patrol", "enemy-chase", "draco"],
    "bombs": ["normal-bomb", "pumped-bomb", "remote-bomb"],
    "powerUps": ["powerup-bomb", "powerup-fire", "powerup-speed", "powerup-remote", "powerup-heart"],
    "effects": ["warning-tile", "explosion-tile", "gust-tile"],
}
TRIPO = {
    "stone-block", "wood-crate", "reinforced-block", "exit-arch", "deeper",
    "draco", "enemy-patrol", "enemy-chase",
}


def inspect_glb(file):
    with file.open("rb") as raw:
        magic, version, size, count, kind = struct.unpack("<4sIIII", raw.read(20))
        assert (magic, version, size, kind) == (b"glTF", 2, file.stat().st_size, 0x4E4F534A), file
        content = json.loads(raw.read(count))
    assert not content.get("extensionsRequired"), file
    assert all("bufferView" in img and "uri" not in img
               for img in content.get("images", [])), file


def load_placed(name, x, y):
    file = MODELS / f"{name}.glb"
    inspect_glb(file)
    previous = set(bpy.context.scene.objects)
    bpy.ops.import_scene.gltf(filepath=str(file))
    # Blender adds a viewport-only bone shape when importing a skinned GLB.
    actors = {obj for obj in set(bpy.context.scene.objects) - previous
              if not any(collection.name == "glTF_not_exported" for collection in obj.users_collection)}
    meshes = [o for o in actors if o.type == 'MESH']
    assert meshes and all(len(o.data.polygons) for o in meshes), name
    points = [o.matrix_world @ vertex.co for o in meshes for vertex in o.data.vertices]
    low = [min(v[i] for v in points) for i in range(3)]
    high = [max(v[i] for v in points) for i in range(3)]
    width, depth, height = [round(b - a, 4) for a,b in zip(low,high)]
    assert abs(low[2]) < .016, (name, low)  # Allow clearance for floor overlays.
    assert name == "draco" or max(width, depth) <= 1.001, (name, width, depth)
    for obj in meshes:
        obj.data.calc_loop_triangles()
    triangles = sum(len(o.data.loop_triangles) for o in meshes)
    assert 0 < triangles < 30000, (name, triangles)
    materials = {m for o in meshes for m in o.data.materials if m}
    assert materials, name
    images = {n.image for m in materials if m.use_nodes for n in m.node_tree.nodes
              if n.type == 'TEX_IMAGE' and n.image}
    if name in TRIPO or name == "floor-tile":
        assert images and all(i.size[0] > 0 and i.size[1] > 0 for i in images), name
    for obj in actors:
        if obj.parent not in actors:
            obj.location += Vector((x, y, 0))
    return {"file": file.name, "triangles": triangles, "embeddedImages": len(images),
            "width": width, "depth": depth, "height": height,
            "source": "Tripo H2.5 + Blender" if name in TRIPO else "Blender"}


def aim(obj, at):
    obj.rotation_euler = (Vector(at) - obj.location).to_track_quat('-Z', 'Y').to_euler()


def render():
    def matte(name, color):
        mat = bpy.data.materials.new(name)
        mat.diffuse_color = (*color, 1)
        return mat

    bpy.ops.mesh.primitive_plane_add(size=200, location=(0, 0, -.13))
    bpy.context.object.data.materials.append(matte("Sage backing", (.21,.29,.24)))
    scene = bpy.context.scene
    scene.world = bpy.data.worlds.new('Studio fill')
    scene.world.use_nodes = True
    scene.world.node_tree.nodes['Background'].inputs[0].default_value = (.55,.62,.54,1)
    scene.world.node_tree.nodes['Background'].inputs[1].default_value = .45
    bpy.ops.object.camera_add(location=(1.8,-13,17))
    scene.camera = bpy.context.object
    scene.camera.data.type = 'ORTHO'
    scene.camera.data.ortho_scale = 11
    aim(scene.camera, (0,.02,.18))
    for pos, power, size in [((-4,-5,9),2300,7), ((5,3,7),1550,6)]:
        bpy.ops.object.light_add(type='AREA', location=pos)
        light = bpy.context.object
        light.data.energy = power
        light.data.size = size
        aim(light, (0,0,0))
    scene.render.engine = 'CYCLES'
    scene.cycles.samples = 18
    scene.cycles.use_denoising = True
    scene.render.resolution_x = 1500
    scene.render.resolution_y = 990
    scene.render.resolution_percentage = 100
    scene.render.filepath = str(HERE / 'preview.png')
    bpy.ops.render.render(write_still=True)


def main():
    bpy.ops.wm.read_factory_settings(use_empty=True)
    rows = [
        GROUPS["arena"],
        GROUPS["actors"] + GROUPS["bombs"][:2],
        GROUPS["bombs"][2:] + GROUPS["powerUps"],
        GROUPS["effects"],
    ]
    assert set(MODELS.glob("*.glb")) == {MODELS / (n+".glb") for row in rows for n in row}
    assets = {}
    base = bpy.data.materials.new("Limestone plinth")
    base.diffuse_color = (.42,.39,.295,1)
    for row, names in enumerate(rows):
        for col, name in enumerate(names):
            x = (col - (len(names)-1)/2) * 1.52
            y = (1.5 - row) * 1.54
            assets[name] = load_placed(name, x, y)
            bpy.ops.mesh.primitive_cube_add(size=1, location=(x,y,-.063))
            slab = bpy.context.object
            slab.dimensions = (1.14,1.14,.118)
            bpy.ops.object.transform_apply(location=False, rotation=False, scale=True)
            slab.data.materials.append(base)
            edge = slab.modifiers.new("Round edge", "BEVEL")
            edge.width = .036
            edge.segments = 3
            slab.modifiers.new("Normals", "WEIGHTED_NORMAL")
    manifest = {"version": 1, "units": "one unit per tile", "axis": "Y up; front +Z",
                "pivot": "ground level", "groups": GROUPS, "assets": assets}
    (MODELS / "manifest.json").write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
    print(f"VERIFIED {len(assets)} assets", flush=True)
    if "--" in sys.argv and "--render" in sys.argv[sys.argv.index("--")+1:]:
        render()


if __name__ == '__main__':
    main()
