"""Author Green Garden's missing assets in Blender 4.5+.

Usage: blender -b --python art/green-garden/3d/build_models.py
"""
from math import cos, pi, sin
from pathlib import Path

import bpy
from mathutils import Vector

ROOT = Path(__file__).resolve().parents[3]
ASSETS = ROOT / "src/main/resources/assets/green-garden"
OUTPUT = ASSETS / "3d"


def material(name, color, roughness=.47, metal=0, glow=0):
    mat = bpy.data.materials.new(name)
    mat.use_nodes = True
    mat.diffuse_color = (*color, 1)
    shader = mat.node_tree.nodes["Principled BSDF"]
    shader.inputs["Base Color"].default_value = (*color, 1)
    shader.inputs["Roughness"].default_value = roughness
    shader.inputs["Metallic"].default_value = metal
    shader.inputs["Emission Color"].default_value = (*color, 1)
    shader.inputs["Emission Strength"].default_value = glow
    return mat


def finish(name, mat, smooth=True):
    obj = bpy.context.object
    obj.name = name
    obj.data.materials.append(mat)
    if smooth:
        for polygon in obj.data.polygons:
            polygon.use_smooth = True
    return obj


def bevel(obj, width):
    mod = obj.modifiers.new("Soft edges", "BEVEL")
    mod.width = width
    mod.segments = 3
    obj.modifiers.new("Weighted normals", "WEIGHTED_NORMAL")


def box(name, pos, size, mat, rounding=.02):
    bpy.ops.mesh.primitive_cube_add(size=1, location=pos)
    obj = finish(name, mat, False)
    obj.dimensions = size
    bpy.ops.object.transform_apply(location=False, rotation=False, scale=True)
    if rounding:
        bevel(obj, rounding)
    return obj


def ellipsoid(name, pos, radii, mat, tilt=0):
    bpy.ops.mesh.primitive_uv_sphere_add(segments=24, ring_count=12, location=pos)
    obj = finish(name, mat)
    obj.scale = radii
    obj.rotation_euler.y = tilt
    return obj


def disc(name, pos, radius, depth, mat):
    bpy.ops.mesh.primitive_cylinder_add(vertices=40, radius=radius, depth=depth, location=pos)
    obj = finish(name, mat, False)
    bevel(obj, min(depth / 3, .012))
    return obj


def ring(name, pos, radius, thickness, mat):
    bpy.ops.mesh.primitive_torus_add(major_segments=48, minor_segments=8,
                                    location=pos, major_radius=radius, minor_radius=thickness)
    return finish(name, mat)


def taper(name, start, end, base, tip, mat):
    vector = Vector(end) - Vector(start)
    bpy.ops.mesh.primitive_cone_add(vertices=14, radius1=base, radius2=tip,
        depth=vector.length, location=Vector(start) + vector / 2)
    obj = finish(name, mat)
    obj.rotation_euler = vector.to_track_quat('Z','Y').to_euler()
    return obj


def strand(name, points, radius, mat):
    data = bpy.data.curves.new(name, 'CURVE')
    data.dimensions = '3D'
    data.bevel_depth = radius
    data.bevel_resolution = 3
    data.use_fill_caps = True
    spline = data.splines.new('BEZIER')
    spline.bezier_points.add(len(points) - 1)
    for point, coords in zip(spline.bezier_points, points):
        point.co = coords
        point.handle_left_type = point.handle_right_type = 'AUTO'
    obj = bpy.data.objects.new(name, data)
    bpy.context.collection.objects.link(obj)
    data.materials.append(mat)
    return obj


def polygon(name, points, mat, thickness=.02):
    data = bpy.data.meshes.new(name)
    data.from_pydata(points, [], [tuple(range(len(points)))])
    data.update()
    obj = bpy.data.objects.new(name, data)
    bpy.context.collection.objects.link(obj)
    data.materials.append(mat)
    mod = obj.modifiers.new("Volume", "SOLIDIFY")
    mod.thickness = thickness
    bevel(obj, thickness * .4)
    return obj


def palette():
    return {
        'fern': material('Fern', (.16,.34,.08)),
        'moss': material('Moss', (.29,.48,.085)),
        'mint': material('Jade', (.075,.32,.22)),
        'sage': material('Sage highlights', (.39,.59,.19)),
        'dark': material('Dark iron', (.035,.062,.069), .37, .56),
        'gold': material('Aged bronze', (.55,.29,.07), .36, .7),
        'cream': material('Warm ivory', (.9,.79,.56)),
        'eye': material('Deep espresso', (.021,.017,.012), .3),
        'clay': material('Terracotta', (.53,.145,.068)),
        'red': material('Red enamel', (.64,.08,.048), .32, .23),
        'blue': material('Azure enamel', (.055,.25,.52), .35, .34),
        'cyan': material('Cyan glass', (.11,.65,.87), .26, .1, .55),
        'amber': material('Warning amber', (1,.37,.046), .42, 0, .65),
        'orange': material('Flame orange', (1,.135,.022), .3, 0, .85),
        'yellow': material('Flame core', (1,.67,.11), .34, 0, 1.2),
    }


def floor_tile():
    mat = material('Green Garden limestone', (.66,.55,.31), .84)
    nodes = mat.node_tree.nodes
    image = nodes.new('ShaderNodeTexImage')
    image.image = bpy.data.images.load(str(ASSETS / 'floor.png'))
    mat.node_tree.links.new(image.outputs['Color'], nodes['Principled BSDF'].inputs['Base Color'])
    # Top at height zero so walkable tiles and placement pivots share a plane.
    data = bpy.data.meshes.new('One tile')
    data.from_pydata([(-.5,-.5,0),(.5,-.5,0),(.5,.5,0),(-.5,.5,0)], [], [(0,1,2,3)])
    data.update()
    uv = data.uv_layers.new()
    for loop, coords in zip(uv.data, [(0,0),(1,0),(1,1),(0,1)]):
        loop.uv = coords
    obj = bpy.data.objects.new('Limestone floor tile', data)
    bpy.context.collection.objects.link(obj)
    data.materials.append(mat)


def enemy(p, chase=False):
    skin, shell = (p['clay'], p['red']) if chase else (p['fern'], p['moss'])
    ellipsoid('Rounded body', (0,.035,.255), (.27,.28,.21), skin)
    for side in (-1,1):
        for y in (-.12,.09,.22):
            ellipsoid('Crawler toe', (side*.218,y,.085), (.102,.077,.085), skin)
    ellipsoid('Shell', (0,.09,.33), (.232,.215,.135), shell)
    ellipsoid('Face', (0,-.174,.284), (.215,.147,.158), skin)
    for side in (-1,1):
        x = side*.092
        ellipsoid('Eye', (x,-.292,.32), (.055,.031,.064), p['cream'], side*.13)
        ellipsoid('Pupil', (x+side*.003,-.316,.326), (.024,.013,.036), p['eye'])
        ellipsoid('Catchlight', (x-.007,-.327,.341), (.006,.005,.008), p['cream'])
        if chase:
            taper('Raked horn', (side*.12,-.14,.39),(side*.20,-.15,.54),.038,.007,p['cream'])
        else:
            ellipsoid('Leaf frond', (side*.064,.016,.492),(.055,.032,.108),p['sage'],side*.71)
    strand('Mouth', [(-.032,-.309,.254),(0,-.316,.244),(.033,-.309,.254)],.007,p['eye'])
    for i in range(5):
        a=i*2*pi/5
        ellipsoid('Shell fleck',(.153*cos(a),.09+.13*sin(a),.421),(.043,.028,.015),p['gold' if chase else 'sage'])


def draco(p):
    green, shade, belly = p['mint'], p['fern'], p['sage']
    ellipsoid('Body', (0,.08,.38), (.285,.31,.321),green)
    ellipsoid('Belly', (0,-.15,.37), (.208,.135,.251),belly)
    ellipsoid('Head', (0,-.20,.726),(.255,.218,.214),green)
    ellipsoid('Snout', (0,-.368,.655),(.192,.143,.102),belly)
    tail=[(0,.29,.29),(.03,.43,.22),(.15,.62,.18),(.31,.71,.23),(.39,.61,.28)]
    for i,(a,b) in enumerate(zip(tail,tail[1:])):
        radius=.119-i*.024
        taper('Tail segment',a,b,radius,radius-.023,green)
        ellipsoid('Tail joint',b,(radius-.026,)*3,green)
    for side in (-1,1):
        x=lambda v:side*v
        ellipsoid('Haunch',(x(.205),.085,.176),(.15,.165,.161),shade)
        ellipsoid('Hind paw',(x(.22),-.025,.084),(.153,.153,.084),green)
        ellipsoid('Front paw',(x(.143),-.232,.07),(.102,.119,.07),green)
        taper('Forearm',(x(.183),-.11,.30),(x(.145),-.218,.111),.080,.064,green)
        for toe in (-1,0,1):
            taper('Toe claw',(x(.145)+toe*.046,-.304,.066),
                  (x(.145)+toe*.046,-.358,.034),.018,.006,p['cream'])
        taper('Horn base',(x(.148),-.116,.856),(x(.205),-.075,1.037),.057,.031,p['cream'])
        taper('Horn tip',(x(.205),-.075,1.036),(x(.259),-.019,1.107),.032,.004,p['cream'])
        ellipsoid('Eye',(x(.104),-.398,.761),(.057,.027,.061),p['gold'])
        ellipsoid('Pupil',(x(.1),-.420,.764),(.024,.013,.042),p['eye'])
        ellipsoid('Nostril',(x(.073),-.496,.685),(.025,.013,.015),shade)
        shoulder=(x(.19),.105,.55)
        elbow=(x(.35),.17,.82)
        tip=(x(.60),.24,.86)
        mid=(x(.50),.36,.61)
        inner=(x(.32),.41,.46)
        notch=(x(.43),.28,.54)
        polygon('Wing membrane',[shoulder,elbow,tip,mid,notch,inner],p['clay'],.022)
        for a,b in ((shoulder,elbow),(elbow,tip),(elbow,mid),(elbow,inner)):
            taper('Wing rib',a,b,.024,.012,shade)
        taper('Wing claw',elbow,(x(.351),.138,.897),.028,.004,p['cream'])
    for y,z in ((.03,.925),(.18,.70),(.30,.58),(.41,.35),(.55,.28)):
        taper('Dorsal spike',(0,y,z),(0,y+.065,z+.115),.058,.004,p['gold'])


def pumped(p):
    ellipsoid('Pumped enamel shell',(0,0,.28),(.321,.321,.28),p['red'])
    ring('Upper reinforcement',(0,0,.376),.294,.028,p['gold'])
    ring('Lower reinforcement',(0,0,.17),.285,.024,p['dark'])
    disc('Capped fuse socket',(0,0,.565),.095,.061,p['gold'])
    strand('Coiled fuse',[(0,0,.59),(.018,0,.66),(.08,0,.704),(.135,0,.684)],
           .018,p['cream'])
    for i in range(8):
        a=i*pi/4
        ellipsoid('Band rivet',(.312*cos(a),.312*sin(a),.375),(.018,)*3,p['gold'])


def remote(p):
    disc('Remote bomb body',(0,0,.162),.27,.324,p['dark'])
    ring('Blue guard ring',(0,0,.295),.232,.026,p['blue'])
    disc('Sender panel',(0,0,.332),.19,.026,p['blue'])
    disc('Status lamp',(0,0,.353),.077,.024,p['cyan'])
    taper('Antenna',(0,.13,.337),(.02,.15,.52),.018,.011,p['gold'])
    ellipsoid('Antenna cap',(.02,.15,.528),(.022,)*3,p['cyan'])
    for side in (-1,1):
        box('Grip',(side*.244,0,.17),(.075,.22,.156),p['blue'],.026)


def token(p, kind):
    tint = {'bomb':p['dark'], 'fire':p['red'], 'speed':p['mint'],
            'remote':p['blue'], 'heart':p['red']}[kind]
    disc('Power-up base',(0,0,.055),.263,.11,p['gold'])
    disc('Colored enamel inset',(0,0,.119),.222,.041,tint)
    ring('Badge rim',(0,0,.13),.231,.012,p['cream'])
    z=.157
    if kind=='bomb':
        ellipsoid('Bomb icon',(-.044,-.022,.197),(.104,.101,.052),p['cream'])
        strand('Fuse icon',[(.019,.057,.208),(.056,.091,.208),(.081,.11,.208)],.016,p['cream'])
        box('Plus vertical',(.104,-.065,.191),(.033,.118,.05),p['amber'],.008)
        box('Plus horizontal',(.104,-.065,.191),(.109,.034,.05),p['amber'],.008)
    elif kind=='fire':
        polygon('Flame icon',[(x,y,z) for x,y in [
            (0,-.147),(.107,-.083),(.131,.014),(.073,.114),(.042,.05),
            (-.012,.164),(-.111,.044),(-.093,-.094)]],p['yellow'],.039)
    elif kind=='speed':
        polygon('Lightning icon',[(x,y,z) for x,y in [
            (-.01,.157),(-.136,-.012),(-.027,-.012),(-.058,-.159),
            (.134,.028),(.033,.028),(.074,.157)]],p['cream'],.033)
    elif kind=='remote':
        ellipsoid('Signal emitter',(0,-.082,.19),(.034,.034,.027),p['cyan'])
        for r in (.081,.143):
            strand('Signal arc',[(r*cos(a),-.078+r*sin(a),.185)
                   for a in (.57,1.00,1.57,2.14,2.57)],.014,p['cream'])
    else:
        points=[(16*sin(a)**3/113,(13*cos(a)-5*cos(2*a)-2*cos(3*a)-cos(4*a))/113,z)
                for a in (2*pi*j/40 for j in range(40))]
        polygon('Heart icon',list(reversed(points)),p['cream'],.047)


def warning(p):
    for axis in range(4):
        a=axis*pi/2
        for side in (-1,1):
            x,y=.42*cos(a)-side*.33*sin(a),.42*sin(a)+side*.33*cos(a)
            obj=box('Corner marker',(x,y,.017),(.042,.173,.024),p['amber'],.008)
            obj.rotation_euler.z=a
    box('Warning stroke',(0,.055,.021),(.086,.224,.033),p['amber'],.014)
    disc('Warning dot',(0,-.113,.022),.049,.035,p['amber'])


def blast(p):
    for x,y,height,angle in ((0,0,.78,0),(-.13,-.02,.49,-.35),(.143,.028,.54,.4),
                            (-.018,.18,.36,-.22),(.025,-.18,.30,.15)):
        tip=(x+sin(angle)*height*.38,y,height)
        taper('Outer flame',(x,y,.022),tip,.104,.001,p['orange'])
        taper('Inner flame',(x,y,.053),(tip[0]*.72,y,height*.64),.059,.001,p['yellow'])
    ring('Blast rim',(0,0,.028),.34,.021,p['orange'])
    for i in range(8):
        a=i*pi/4
        ellipsoid('Ember',(.32*cos(a),.32*sin(a),.11+(i%3)*.083),(.024,)*3,p['yellow'])


def gust(p):
    for radius, phase, z in ((.34,0,.023),(.23,pi,.062)):
        strand('Wind trail', [(radius*cos(phase+i*.34),radius*sin(phase+i*.34),
               z+i*.013) for i in range(13)], .017, p['cyan'])
    ellipsoid('Wind spark',(.29,.082,.156),(.036,.024,.023),p['cream'])


def exit_lock(p):
    disc('Lock socket',(0,0,.027),.27,.054,p['dark'])
    ring('Lock ring',(0,0,.064),.21,.027,p['gold'])
    box('Lock bar',(0,-.034,.10),(.192,.122,.084),p['gold'],.021)
    strand('Lock shackle',[(-.056,.009,.13),(-.056,.122,.13),(0,.147,.13),
                         (.056,.122,.13),(.056,.009,.13)],.019,p['gold'])


def main():
    OUTPUT.mkdir(parents=True, exist_ok=True)
    factories = {
        'floor-tile': lambda p: floor_tile(),
        'enemy-patrol': enemy, 'enemy-chase': lambda p: enemy(p, True),
        'draco': draco, 'pumped-bomb': pumped, 'remote-bomb': remote,
        'warning-tile': warning, 'explosion-tile': blast, 'gust-tile': gust,
        'exit-lock': exit_lock,
    }
    factories.update({f'powerup-{k}': lambda p, kind=k: token(p, kind)
                      for k in ('bomb','fire','speed','remote','heart')})
    for name, factory in factories.items():
        bpy.ops.wm.read_factory_settings(use_empty=True)
        factory(palette())
        bpy.ops.object.select_all(action='SELECT')
        bpy.context.view_layer.objects.active = next(iter(bpy.context.selected_objects))
        bpy.ops.object.convert(target='MESH')
        image_format = 'JPEG' if name == 'floor-tile' else 'AUTO'
        bpy.ops.export_scene.gltf(filepath=str(OUTPUT / f'{name}.glb'), export_format='GLB',
                                  use_selection=True, export_yup=True,
                                  export_image_format=image_format, export_jpeg_quality=90)
        print(f'EXPORTED {name}', flush=True)


if __name__ == '__main__':
    main()
