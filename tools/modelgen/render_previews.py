"""Headless Blender 5.x preview renderer for generated OBJ + PNG models.

Usage:
  blender --background --python tools/modelgen/render_previews.py -- <preview_dir> <out_png_or_dir> [model ...]

Renders a crisp 2-view (front-3/4 + back-3/4) contact sheet of each model with nearest-neighbor
pixel-art sampling, flat lighting + key/fill sun so UV seams, proportions, and flipped normals
are immediately obvious.
"""
import math
import os
import sys
import bpy
from mathutils import Vector

argv = sys.argv[sys.argv.index('--') + 1:] if '--' in sys.argv else []
preview_dir = argv[0]
out_dir = argv[1]
only = argv[2:]

os.makedirs(out_dir, exist_ok=True)


def clear_scene():
    bpy.ops.wm.read_factory_settings(use_empty=True)


def setup_world_and_lights():
    scene = bpy.context.scene
    # Use Workbench or EEVEE; EEVEE Next in Blender 5.x supports Closest texture sampling cleanly
    for eng in ('BLENDER_EEVEE_NEXT', 'BLENDER_EEVEE', 'CYCLES'):
        try:
            scene.render.engine = eng
            break
        except Exception:
            pass
    if scene.render.engine == 'CYCLES':
        scene.cycles.samples = 16
        scene.cycles.use_denoising = False
    else:
        if hasattr(scene.eevee, 'taa_render_samples'):
            scene.eevee.taa_render_samples = 16
    scene.render.resolution_x = 512
    scene.render.resolution_y = 512
    scene.render.film_transparent = False
    scene.view_settings.view_transform = 'Standard'

    world = bpy.data.worlds.new('W')
    scene.world = world
    world.use_nodes = True
    bg = world.node_tree.nodes.get('Background')
    if bg:
        bg.inputs[0].default_value = (0.16, 0.18, 0.22, 1.0)
        bg.inputs[1].default_value = 0.75

    def add_sun(name, rot_deg, energy, color=(1, 1, 1)):
        ld = bpy.data.lights.new(name, 'SUN')
        ld.energy = energy
        ld.color = color
        lo = bpy.data.objects.new(name, ld)
        scene.collection.objects.link(lo)
        lo.rotation_euler = tuple(math.radians(a) for a in rot_deg)

    add_sun('Key', (52, 0, -35), 2.4, (1.0, 0.97, 0.92))
    add_sun('Fill', (40, 0, 145), 1.0, (0.82, 0.90, 1.0))
    add_sun('Rim', (-25, 0, 60), 0.6, (1.0, 1.0, 1.0))


def make_pixel_mat(name, png_path):
    mat = bpy.data.materials.new(name)
    mat.use_nodes = True
    mat.use_backface_culling = True  # Catch inverted normals immediately!
    nt = mat.node_tree
    nt.nodes.clear()
    out = nt.nodes.new('ShaderNodeOutputMaterial')
    bsdf = nt.nodes.new('ShaderNodeBsdfPrincipled')
    bsdf.inputs['Roughness'].default_value = 0.85
    if 'Specular IOR Level' in bsdf.inputs:
        bsdf.inputs['Specular IOR Level'].default_value = 0.15
    tex = nt.nodes.new('ShaderNodeTexImage')
    tex.interpolation = 'Closest'
    tex.image = bpy.data.images.load(png_path, check_existing=True)
    nt.links.new(tex.outputs['Color'], bsdf.inputs['Base Color'])
    nt.links.new(tex.outputs['Alpha'], bsdf.inputs['Alpha'])
    nt.links.new(bsdf.outputs['BSDF'], out.inputs['Surface'])
    return mat


def add_ground_and_markers(name):
    # Subtle 1x1 block footprint plate at y=0 (in Blender Z=0, since OBJ Y-up -> Blender Z-up on import)
    bpy.ops.mesh.primitive_plane_add(size=1.0, location=(0.5, 0.5, -0.001))
    g = bpy.context.active_object
    g.name = 'Footprint'
    m = bpy.data.materials.new('Floor')
    m.use_nodes = True
    bsdf = m.node_tree.nodes.get('Principled BSDF')
    if bsdf:
        bsdf.inputs['Base Color'].default_value = (0.24, 0.26, 0.30, 1.0)
        bsdf.inputs['Roughness'].default_value = 1.0
    g.data.materials.append(m)


def point_camera(cam, eye, target):
    cam.location = Vector(eye)
    direction = Vector(target) - cam.location
    cam.rotation_euler = direction.to_track_quat('-Z', 'Y').to_euler()


def import_obj_mc(obj_path, png_path):
    """Import OBJ preserving Minecraft coordinates: MC (X, Y, Z) -> Blender (X, -Z, Y) or (X, Z, Y)?
    Standard Blender OBJ import uses forward='-Z', up='Y', which maps OBJ (x, y, z) -> Blender (x, -z, y).
    Wait: let's test and check! In Blender (x, -z, y):
      OBJ X -> Blender +X
      OBJ Y (up) -> Blender +Z (up)
      OBJ -Z (front/North) -> Blender +Y!
      So the FRONT of the block faces +Y in Blender, center of block is (0.5, -0.5, 0.5)!
    """
    bpy.ops.wm.obj_import(filepath=obj_path, forward_axis='NEGATIVE_Z', up_axis='Y')
    objs = list(bpy.context.selected_objects)
    mat = make_pixel_mat('AtlasMat', png_path)
    for o in objs:
        o.data.materials.clear()
        o.data.materials.append(mat)
    return objs


def add_mc_box(name, x0, y0, z0, x1, y1, z1, rgba):
    """Adds a solid colored box in MC block coords (0..1) mapped into Blender (x, -z, y)."""
    cx, cy, cz = (x0 + x1) * 0.5, -(z0 + z1) * 0.5, (y0 + y1) * 0.5
    sx, sy, sz = abs(x1 - x0), abs(z1 - z0), abs(y1 - y0)
    bpy.ops.mesh.primitive_cube_add(size=1.0, location=(cx, cy, cz))
    o = bpy.context.active_object
    o.name = name
    o.scale = (sx, sy, sz)
    m = bpy.data.materials.new(name + '_m')
    m.use_nodes = True
    bsdf = m.node_tree.nodes.get('Principled BSDF')
    if bsdf:
        bsdf.inputs['Base Color'].default_value = rgba
        bsdf.inputs['Roughness'].default_value = 0.6
    o.data.materials.append(m)


def add_ber_fixtures(mname):
    """Adds exact BlockEntityRenderer item geometry (stamps, docs, folders) to visually verify fit!"""
    if mname == 'inspector_desk':
        # 4 custom stamps at Y=0.948, Z=0.5+0.305=0.805, X=0.5+{-0.37,-0.23,-0.09,0.05}
        cols = [(0.15, 0.72, 0.25, 1), (0.15, 0.42, 0.85, 1), (0.85, 0.18, 0.18, 1), (0.92, 0.72, 0.15, 1)]
        for i, lx in enumerate((-0.37, -0.23, -0.09, 0.05)):
            sx, sy, sz = 0.5 + lx, 0.948, 0.5 + 0.305
            add_mc_box(f'ws_b{i}', sx - 0.035, sy, sz - 0.035, sx + 0.035, sy + 0.024, sz + 0.035, (0.12, 0.13, 0.15, 1))
            add_mc_box(f'ws_c{i}', sx - 0.029, sy + 0.024, sz - 0.029, sx + 0.029, sy + 0.040, sz + 0.029, cols[i])
            add_mc_box(f'ws_h{i}', sx - 0.020, sy + 0.040, sz - 0.020, sx + 0.020, sy + 0.115, sz + 0.020, (0.48, 0.30, 0.18, 1))
        # 3 built-in stamps at Y=0.888, Z=0.5+0.02=0.52, X=0.5+{-0.39,-0.27,-0.15}
        for i, lx in enumerate((-0.39, -0.27, -0.15)):
            sx, sy, sz = 0.5 + lx, 0.888, 0.52
            add_mc_box(f'bs_b{i}', sx - 0.035, sy, sz - 0.035, sx + 0.035, sy + 0.024, sz + 0.035, (0.12, 0.13, 0.15, 1))
            add_mc_box(f'bs_c{i}', sx - 0.029, sy + 0.024, sz - 0.029, sx + 0.029, sy + 0.040, sz + 0.029, cols[i])
            add_mc_box(f'bs_h{i}', sx - 0.020, sy + 0.040, sz - 0.020, sx + 0.020, sy + 0.115, sz + 0.020, (0.48, 0.30, 0.18, 1))
        # Stacked papers at X=0.655, Z=0.38, Y=0.888..
        for i in range(4):
            y0 = 0.888 + i * 0.012
            add_mc_box(f'doc{i}', 0.655 - 0.136, y0, 0.38 - 0.193, 0.655 + 0.136, y0 + 0.010, 0.38 + 0.193,
                       (0.95 - i * 0.03, 0.93 - i * 0.03, 0.86 - i * 0.02, 1))
    elif mname == 'archive_shelf':
        # Folders on left + paper stack on right for BOTH shelves (Y=0.0835 and Y=0.535)
        for ri, sy in enumerate((0.0835, 0.535)):
            fcols = [(0.65, 0.18, 0.18, 1), (0.18, 0.35, 0.65, 1), (0.20, 0.52, 0.28, 1)]
            for fi, fc in enumerate(fcols):
                fx = 0.10 + fi * 0.06
                add_mc_box(f'f_{ri}_{fi}', fx, sy, 0.38, fx + 0.045, sy + 0.33, 0.62, fc)
            for si in range(4):
                y0 = sy + si * 0.014
                add_mc_box(f'p_{ri}_{si}', 0.45, y0, 0.28, 0.78, y0 + 0.011, 0.74, (0.94, 0.92, 0.85, 1))
    elif mname == 'shutter_window_open':
        # Document sitting on tray at (0.5, 0.155, 0.5)
        add_mc_box('tray_doc', 0.5 - 0.143, 0.155, 0.5 - 0.202, 0.5 + 0.143, 0.155 + 0.012, 0.5 + 0.202, (0.96, 0.94, 0.88, 1))


def render_model(mname, with_ber=False):
    obj_path = os.path.join(preview_dir, mname + '.obj')
    atlas_file = os.path.join(preview_dir, mname + '.atlas')
    atlas = open(atlas_file).read().strip() if os.path.exists(atlas_file) else mname
    png_path = os.path.join(preview_dir, atlas + '.png')

    clear_scene()
    setup_world_and_lights()
    objs = import_obj_mc(obj_path, png_path)
    if with_ber:
        add_ber_fixtures(mname)

    # Compute bounding box in Blender world coords
    corners = [o.matrix_world @ Vector(c) for o in objs for c in o.bound_box]
    mn = Vector((min(v.x for v in corners), min(v.y for v in corners), min(v.z for v in corners)))
    mx = Vector((max(v.x for v in corners), max(v.y for v in corners), max(v.z for v in corners)))
    center = (mn + mx) * 0.5

    # Floor plane directly under block footprint: OBJ x in [0,1], z in [0,1] -> Blender x in [0,1], y in [-1,0]
    bpy.ops.mesh.primitive_plane_add(size=1.0, location=(0.5, -0.5, -0.001))
    g = bpy.context.active_object
    m = bpy.data.materials.new('Floor')
    m.use_nodes = True
    bsdf = m.node_tree.nodes.get('Principled BSDF')
    if bsdf:
        bsdf.inputs['Base Color'].default_value = (0.25, 0.27, 0.31, 1.0)
        bsdf.inputs['Roughness'].default_value = 1.0
    g.data.materials.append(m)

    cam_data = bpy.data.cameras.new('Cam')
    cam_data.lens = 50
    cam = bpy.data.objects.new('Cam', cam_data)
    bpy.context.scene.collection.objects.link(cam)
    bpy.context.scene.camera = cam

    suf = '_ber' if with_ber else ''
    # Front-3/4 view (front faces +Y in Blender!)
    point_camera(cam, (center.x - 1.35, center.y + 1.55, center.z + 0.95), center)
    bpy.context.scene.render.filepath = os.path.join(out_dir, mname + suf + '_front.png')
    bpy.ops.render.render(write_still=True)

    # Back-3/4 view
    point_camera(cam, (center.x + 1.45, center.y - 1.45, center.z + 0.90), center)
    bpy.context.scene.render.filepath = os.path.join(out_dir, mname + suf + '_back.png')
    bpy.ops.render.render(write_still=True)


objs = [f[:-4] for f in sorted(os.listdir(preview_dir)) if f.endswith('.obj')]
if only:
    objs = [m for m in objs if m in only]
for mname in objs:
    print('Rendering', mname)
    render_model(mname, False)
    if mname in ('inspector_desk', 'archive_shelf', 'shutter_window_open'):
        print('Rendering BER verification', mname)
        render_model(mname, True)
