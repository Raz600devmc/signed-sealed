"""Generates the Courier Drone 256x256 pixel-art texture atlas (4x4 grid of 64x64 tiles),
its detailed 3D Minecraft item model (models/item/courier_drone.json), and an optional
Blender-renderable preview OBJ.

Usage: python tools/modelgen/build_drone.py [--preview DIR] [--no-write]
"""
import json
import math
import os
import sys
from collections import OrderedDict

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

from ssgen.pix import Canvas, C, shade, mix  # noqa: E402
from ssgen.geo import Mesh, M, F  # noqa: E402
from ssgen import out  # noqa: E402

# 4x4 grid of 64x64 tiles
TILES = {
    'carbon':       (0,   0, 64, 64),
    'chassis_side': (64,  0, 64, 64),
    'top_shell':    (128, 0, 64, 64),
    'badge_top':    (192, 0, 64, 64),

    'camera_front': (0,   64, 64, 64),
    'battery_rear': (64,  64, 64, 64),
    'motor_bell':   (128, 64, 64, 64),
    'rotor_blade':  (192, 64, 64, 64),

    'skid_steel':   (0,   128, 64, 64),
    'clamp_hazard': (64,  128, 64, 64),
    'strap':        (128, 128, 64, 64),
    'arm_strut':    (192, 128, 64, 64),

    'led_cyan':     (0,   192, 64, 64),
    'led_amber':    (64,  192, 64, 64),
    'led_green':    (128, 192, 64, 64),
    'led_red':      (192, 192, 64, 64),
}


def draw_led_tile(c, reg, col_mid, col_hi, col_dark):
    x, y, w, h = reg
    c.rect(x, y, w, h, col_dark)
    c.rect(x + 3, y + 3, w - 6, h - 6, col_mid)
    c.rect(x + 8, y + 8, w - 16, h - 16, col_hi)
    # frosted diffuser ribs
    for xx in range(x + 6, x + w - 6, 6):
        c.vline(xx, y + 4, h - 8, mix(col_mid, col_dark, 0.35))
        c.vline(xx + 1, y + 8, h - 16, mix(col_hi, '#ffffff', 0.45))
    c.bevel(x + 2, y + 2, w - 4, h - 4, mix(col_hi, '#ffffff', 0.55), col_dark)


def paint_atlas():
    c = Canvas(256, 256, '#1c1f26', seed=201)

    # (0,0) CARBON FIBER HULL
    x, y, w, h = TILES['carbon']
    c.carbon(x, y, w, h, '#1d2129', '#2e3440', '#12151b')
    c.bevel(x, y, w, h, '#464e5c', '#0e1015')
    for bx in (x + 3, x + w - 7):
        for by in (y + 3, y + h - 7):
            c.bolt(bx, by, 'steel1')

    # (1,0) CHASSIS SIDE: dark gunmetal + yellow-blue postal stripe + cooling vents + MAIL/EXPRESS
    x, y, w, h = TILES['chassis_side']
    c.enamel(x, y, w, h, '#282e38', 202, wear_col='#747d8c')
    c.bevel(x, y, w, h, '#4e5766', '#14171d')
    # top postal yellow & royal-blue racing stripes
    c.rect(x + 2, y + 4, w - 4, 8, 'yellow'); c.hline(x + 2, y + 12, w - 4, '#9a6808')
    c.rect(x + 2, y + 13, w - 4, 6, '#2454a0'); c.hline(x + 2, y + 19, w - 4, '#132d58')
    # crisp "MAIL / EXPRESS" stencil sticker on left-center
    c.panel(x + 4, y + 23, 35, 22, '#f2efe6', edge='#14171d')
    c.rect(x + 5, y + 24, 33, 8, '#2454a0')
    c.text_c(x + 21, y + 25, 'MAIL', 'yellow')
    c.text_c(x + 21, y + 35, 'EXPRS', '#c61c1c', sp=0)
    # cooling louvers on right side
    c.vents(x + 42, y + 24, 18, 20, 5, True, '#0f1216', C('#282e38'))
    # bottom carbon bumper strip + rivets
    c.rect(x + 2, y + 50, w - 4, 12, '#1c2028'); c.hline(x + 2, y + 50, w - 4, '#48505e')
    for rx in range(x + 6, x + w - 4, 12):
        c.rivet(rx, y + 55, 'steel2')

    # (2,0) TOP SHELL: postal golden-yellow armored cowling with blue stripe & vents
    x, y, w, h = TILES['top_shell']
    c.enamel(x, y, w, h, '#e4a420', 203, wear_col='#7e8896')
    c.bevel(x, y, w, h, '#ffcf5c', '#8c5c08')
    # royal blue center racing stripes
    c.rect(x + 24, y + 2, 16, h - 4, '#2454a0')
    c.vline(x + 23, y + 2, h - 4, '#f4f4f0'); c.vline(x + 40, y + 2, h - 4, '#f4f4f0')
    # side cooling vents
    c.vents(x + 5, y + 14, 14, 36, 6, True, '#382208', C('#e4a420'))
    c.vents(x + 45, y + 14, 14, 36, 6, True, '#382208', C('#e4a420'))
    for bx in (x + 4, x + w - 8):
        for by in (y + 4, y + h - 8):
            c.bolt(bx, by, 'steel2')

    # (3,0) POSTAL TOP BADGE: royal-blue emblem plate with winged white envelope + red wax seal!
    x, y, w, h = TILES['badge_top']
    c.enamel(x, y, w, h, '#224c8c', 204, wear_col='#8ca8d4')
    c.outline(x, y, w, h, '#102242')
    c.outline(x + 2, y + 2, w - 4, h - 4, 'yellow')
    c.outline(x + 3, y + 3, w - 6, h - 6, '#b87d10')
    # golden wings flanking envelope
    for side in (-1, 1):
        for row, ln in enumerate([11, 9, 7]):
            wx = (x + 32 + side * (14 + row)) if side > 0 else (x + 32 - 14 - row - ln)
            c.rect(wx, y + 21 + row * 4, ln, 2, 'yellow')
    # crisp white postal envelope in center
    ex, ey, ew, eh = x + 18, y + 19, 28, 18
    c.rect(ex, ey, ew, eh, 'paper3'); c.outline(ex, ey, ew, eh, '#102242')
    c.line(ex + 1, ey + 1, ex + 14, ey + 10, '#224c8c')
    c.line(ex + ew - 2, ey + 1, ex + 14, ey + 10, '#224c8c')
    c.line(ex + 1, ey + eh - 2, ex + 10, ey + 10, '#9aa4b4')
    c.line(ex + ew - 2, ey + eh - 2, ex + 18, ey + 10, '#9aa4b4')
    c.disc(ex + 14, ey + 10, 3.0, '#cc181c'); c.px(ex + 13, ey + 9, '#ff6a60')
    c.text_c(x + 32, y + 8, 'POSTAL', 'yellow')
    c.text_c(x + 32, y + 44, 'AIR-01', 'paper2')

    # (0,1) FRONT CAMERA GIMBAL LENS
    x, y, w, h = TILES['camera_front']
    c.enamel(x, y, w, h, '#252a33', 205, wear_col='#747d8c')
    c.bevel(x, y, w, h, '#4c5563', '#111419')
    cx, cy = x + 32, y + 32
    # brushed steel bezel ring + recessed black barrel + multi-layered blue-cyan optic lens!
    c.disc(cx, cy, 23, '#3c4452'); c.ring(cx, cy, 23.5, '#12151a', 1.8)
    c.disc(cx, cy, 19, '#12161e'); c.ring(cx, cy, 19.5, 'steel2', 1.5)
    c.disc(cx, cy, 14, '#132b48')
    c.disc(cx, cy, 9.5, '#1a4a7a')
    c.disc(cx, cy, 5.0, '#0a121c')
    # bright cyan & white lens reflections
    c.disc(cx - 5, cy - 5, 3.2, '#4ce4ff'); c.disc(cx - 6, cy - 6, 1.5, '#ffffff')
    c.disc(cx + 5, cy + 5, 1.6, '#2e8ec8')
    # tiny rangefinder sensor & yellow stripe corners
    c.led(x + 9, y + 9, 'red', 3, True, True, C('#252a33'))
    c.rect(x + 48, y + 7, 9, 5, '#111419'); c.rect(x + 49, y + 8, 7, 3, '#2c6888')
    c.bolt(x + 4, y + h - 8, 'steel2'); c.bolt(x + w - 8, y + h - 8, 'steel2')

    # (1,1) REAR BATTERY PACK + COOLING FINS + CHARGE METER
    x, y, w, h = TILES['battery_rear']
    c.enamel(x, y, w, h, '#262b34', 206, wear_col='#747d8c')
    c.bevel(x, y, w, h, '#4c5563', '#12151b')
    c.hazard(x + 3, y + 3, w - 6, 8, 'yellow', 'black', period=8)
    # 4-segment green battery charge meter
    c.rect(x + 8, y + 15, 48, 10, '#12151b'); c.outline(x + 8, y + 15, 48, 10, 'steel0')
    for i in range(4):
        c.rect(x + 11 + i * 11, y + 17, 9, 6, '#34e860' if i < 3 else '#1e4228')
        if i < 3:
            c.hline(x + 11 + i * 11, y + 17, 9, '#9cffb4')
    # cooling heatsink vents + 24V stencil
    c.vents(x + 8, y + 30, 48, 18, 5, True, '#0d1014', C('#262b34'))
    c.text_c(x + 32, y + 53, '24V LIPO', 'yellow')

    # (2,1) BRUSHLESS MOTOR BELL (anodized dark aluminum + copper windings peeking through vents!)
    x, y, w, h = TILES['motor_bell']
    c.enamel(x, y, w, h, '#22262f', 207)
    c.bevel(x, y, w, h, '#4c5566', '#101216')
    # brushed steel top collar band
    c.brushed(x, y, w, 12, 'steel2', 208); c.hline(x, y + 12, w, '#111419')
    # copper stator coil cutouts around middle
    for xx in range(x + 4, x + w - 4, 10):
        c.rect(xx, y + 18, 6, 26, '#121418')
        # horizontal copper wire turns!
        for yy in range(y + 20, y + 42, 3):
            c.hline(xx + 1, yy, 4, '#d47a2c')
            c.hline(xx + 1, yy + 1, 4, '#8e4814')
    c.rect(x, y + 50, w, 14, '#323945'); c.hline(x, y + 50, w, '#5a6475')
    c.text_c(x + 32, y + 54, '2200KV', 'steel3', sp=0)

    # (3,1) ROTOR BLADE: dark carbon strip with brushed hub & bright yellow safety tips!
    x, y, w, h = TILES['rotor_blade']
    c.carbon(x, y, w, h, '#22262e', '#323844', '#16191f')
    # bright yellow-orange safety warning tips at left & right ends
    c.rect(x, y, 10, h, 'yellow'); c.rect(x + w - 10, y, 10, h, 'yellow')
    c.rect(x + 10, y, 3, h, '#cc181c'); c.rect(x + w - 13, y, 3, h, '#cc181c')
    # sleek center aerodynamic ridge highlight + metal hub center
    c.hline(x, y + h // 2 - 2, w, '#4d5666'); c.hline(x, y + h // 2 + 2, w, '#12151b')
    c.brushed(x + 24, y, 16, h, 'steel2', 209); c.outline(x + 24, y, 16, h, '#14171d')

    # (0,2) LANDING SKID TITANIUM STEEL
    x, y, w, h = TILES['skid_steel']
    c.brushed(x, y, w, h, '#48505d', 210)
    c.bevel(x, y, w, h, '#6f798a', '#1c2028')
    # dark rubber bumper cuffs at both ends
    c.rect(x, y, 10, h, '#181b20'); c.rect(x + w - 10, y, 10, h, '#181b20')
    c.hline(x + 10, y + 6, w - 20, '#6a7486')
    c.rivet(x + 14, y + 10, 'steel3'); c.rivet(x + w - 16, y + 10, 'steel3')

    # (1,2) UNDERBELLY CARGO CLAMP (hazard striped heavy winch)
    x, y, w, h = TILES['clamp_hazard']
    c.enamel(x, y, w, h, '#303642', 211)
    c.hazard(x + 4, y + 4, w - 8, 18, 'yellow', 'black', period=8)
    c.hazard(x + 4, y + h - 22, w - 8, 18, 'yellow', 'black', period=8)
    c.panel(x + 6, y + 25, w - 12, 14, 'steel2', edge='#14171d')
    c.text_c(x + 32, y + 29, 'CARGO', '#1a1e26')

    # (2,2) WOVEN NYLON CARGO HARNESS STRAP
    x, y, w, h = TILES['strap']
    c.rect(x, y, w, h, '#1f4582')
    # woven herringbone / ribbed strap pattern + center yellow safety stripe + metal buckle
    for yy in range(y, y + h, 3):
        c.hline(x, yy, w, '#2a5ca8')
        c.hline(x, yy + 1, w, '#163260')
    c.rect(x + 22, y, 20, h, '#e5a420')
    for yy in range(y, y + h, 3):
        c.hline(x + 22, yy, 20, '#ffcb4d')
    # metallic buckle clasp in middle
    c.panel(x + 8, y + 24, w - 16, 16, 'steel2', edge='#12151b')
    c.rect(x + 18, y + 28, w - 36, 8, '#181b20')

    # (3,2) CARBON ROTOR ARM STRUT WITH WIRE CONDUIT STRIPE
    x, y, w, h = TILES['arm_strut']
    c.carbon(x, y, w, h, '#1f232b', '#303744', '#13161c')
    c.bevel(x, y, w, h, '#485160', '#0e1015')
    # lengthwise yellow + blue wire conduit channel down center
    c.rect(x + 24, y + 4, 8, h - 8, 'yellow')
    c.rect(x + 32, y + 4, 8, h - 8, '#2454a0')
    c.outline(x + 24, y + 4, 16, h - 8, '#101216')
    c.bolt(x + 6, y + 6, 'steel2'); c.bolt(x + w - 10, y + 6, 'steel2')
    c.bolt(x + 6, y + h - 10, 'steel2'); c.bolt(x + w - 10, y + h - 10, 'steel2')

    # Row 3: Glowing frosted LED tiles
    draw_led_tile(c, TILES['led_cyan'],  '#26c8ff', '#aef0ff', '#0a4868')
    draw_led_tile(c, TILES['led_amber'], '#ffa818', '#ffe48a', '#6e3d06')
    draw_led_tile(c, TILES['led_green'], '#2ce658', '#a6ffb8', '#0e5420')
    draw_led_tile(c, TILES['led_red'],   '#f02424', '#ff988a', '#640c0c')
    return c


def tile_uv_json(name):
    """Returns [u0, v0, u1, v1] in Minecraft 0..16 item-JSON UV space with tiny bleed inset."""
    x, y, w, h = TILES[name]
    eps = 0.08
    return [round(x / 16.0 + eps, 3), round(y / 16.0 + eps, 3),
            round((x + w) / 16.0 - eps, 3), round((y + h) / 16.0 - eps, 3)]


def make_item_json():
    """Detailed 3D Minecraft JSON item model mapped to signedsealed:item/courier_drone_3d (256x256)."""
    elems = []

    def add_box(fr, to, faces_map, rot=None, shade_flag=True, face_rot=None):
        fdict = OrderedDict()
        for side in ('north', 'south', 'east', 'west', 'up', 'down'):
            tname = faces_map if isinstance(faces_map, str) else faces_map.get(side, faces_map.get('*', 'carbon'))
            if tname is None:
                continue
            fd = OrderedDict([('uv', tile_uv_json(tname)), ('texture', '#0')])
            if face_rot and side in face_rot:
                fd['rotation'] = face_rot[side]
            fdict[side] = fd
        el = OrderedDict([('from', [round(v, 3) for v in fr]), ('to', [round(v, 3) for v in to])])
        if rot:
            el['rotation'] = OrderedDict([('origin', rot[0]), ('axis', rot[1]), ('angle', rot[2])])
        if not shade_flag:
            el['shade'] = False
        el['faces'] = fdict
        elems.append(el)

    # Center of item is (8, 8, 8); front of drone is +Z (south in item JSON), matching entity!
    # 1. Central carbon/gunmetal hull (4.5..11.5 x 6.2..8.6 x 4.2..11.8)
    add_box([4.5, 6.2, 4.2], [11.5, 8.6, 11.8], {
        'south': 'camera_front', 'north': 'battery_rear',
        'east': 'chassis_side', 'west': 'chassis_side',
        'up': 'top_shell', 'down': 'carbon',
    })
    # 2. Armored postal yellow top cowling + royal-blue postal badge plate
    add_box([5.1, 8.6, 5.1], [10.9, 9.7, 10.9], {
        '*': 'top_shell', 'up': 'top_shell', 'east': 'chassis_side', 'west': 'chassis_side',
    })
    add_box([6.1, 9.7, 6.1], [9.9, 10.05, 9.9], {'*': 'top_shell', 'up': 'badge_top'})
    # 3. Front camera gimbal pod (+Z) + glowing cyan status LED brow
    add_box([6.6, 6.1, 11.7], [9.4, 7.9, 12.6], {'*': 'carbon', 'south': 'camera_front'})
    add_box([6.7, 8.0, 11.6], [9.3, 8.7, 12.3], 'led_cyan', shade_flag=False)
    # 4. Rear battery pack bulge (-Z)
    add_box([5.4, 6.5, 3.5], [10.6, 8.3, 4.3], {'*': 'carbon', 'north': 'battery_rear'})
    # 5. Underbelly cargo winch & folded cargo harness straps
    add_box([6.8, 5.1, 6.8], [9.2, 6.2, 9.2], 'clamp_hazard')
    add_box([6.3, 4.5, 7.5], [6.9, 5.6, 8.5], 'strap')
    add_box([9.1, 4.5, 7.5], [9.7, 5.6, 8.5], 'strap')
    # 6. Landing skids & vertical struts
    add_box([4.9, 3.8, 4.6], [5.5, 4.4, 11.4], 'skid_steel')
    add_box([10.5, 3.8, 4.6], [11.1, 4.4, 11.4], 'skid_steel')
    add_box([5.0, 4.3, 6.0], [5.5, 6.3, 6.6], 'skid_steel')
    add_box([5.0, 4.3, 9.4], [5.5, 6.3, 10.0], 'skid_steel')
    add_box([10.5, 4.3, 6.0], [11.0, 6.3, 6.6], 'skid_steel')
    add_box([10.5, 4.3, 9.4], [11.0, 6.3, 10.0], 'skid_steel')
    # 7. Diagonal carbon arms (using MC JSON 45 / -45 deg rotation!)
    add_box([7.55, 7.15, 2.0], [8.45, 7.95, 14.0], 'arm_strut', rot=([8, 7.5, 8], 'y', 45))
    add_box([7.55, 7.15, 2.0], [8.45, 7.95, 14.0], 'arm_strut', rot=([8, 7.5, 8], 'y', -45))
    # 8. 4 brushless motors, nav LEDs, and carbon/yellow-tip rotor blades!
    motors = [(3.7, 3.7, 'led_red'), (12.3, 3.7, 'led_red'), (3.7, 12.3, 'led_green'), (12.3, 12.3, 'led_green')]
    for idx, (mx, mz, nav) in enumerate(motors):
        add_box([mx - 0.8, 7.0, mz - 0.8], [mx + 0.8, 8.6, mz + 0.8], {'*': 'motor_bell', 'up': 'skid_steel', 'down': 'carbon'})
        add_box([mx - 0.45, 6.65, mz - 0.45], [mx + 0.45, 7.0, mz + 0.45], nav, shade_flag=False)
        # Hub nut
        add_box([mx - 0.3, 8.6, mz - 0.3], [mx + 0.3, 9.0, mz + 0.3], 'skid_steel')
        # Rotor blades (X-crossed, slightly staggered angle per motor for lively silhouette!)
        ang = 22.5 if idx % 2 == 0 else -22.5
        add_box([mx - 3.0, 8.75, mz - 0.35], [mx + 3.0, 8.95, mz + 0.35], 'rotor_blade', rot=([mx, 8.85, mz], 'y', ang))
        add_box([mx - 0.35, 8.76, mz - 3.0], [mx + 0.35, 8.96, mz + 3.0], 'rotor_blade',
                rot=([mx, 8.85, mz], 'y', ang), face_rot={'up': 90, 'down': 90})

    model = OrderedDict([
        ('credit', 'Signed & Sealed 3D Courier Drone (generated by tools/modelgen/build_drone.py)'),
        ('gui_light', 'side'),
        ('textures', OrderedDict([
            ('0', 'signedsealed:item/courier_drone_3d'),
            ('particle', 'signedsealed:item/courier_drone_3d'),
        ])),
        ('elements', elems),
        ('display', OrderedDict([
            ('gui', OrderedDict([('rotation', [28, 140, 0]), ('translation', [0, 0.5, 0]), ('scale', [0.82, 0.82, 0.82])])),
            ('ground', OrderedDict([('rotation', [0, 0, 0]), ('translation', [0, 3, 0]), ('scale', [0.45, 0.45, 0.45])])),
            ('fixed', OrderedDict([('rotation', [0, 180, 0]), ('translation', [0, 0, 0]), ('scale', [0.85, 0.85, 0.85])])),
            ('thirdperson_righthand', OrderedDict([('rotation', [65, 180, 0]), ('translation', [0, 2.5, 1]), ('scale', [0.55, 0.55, 0.55])])),
            ('thirdperson_lefthand', OrderedDict([('rotation', [65, 180, 0]), ('translation', [0, 2.5, 1]), ('scale', [0.55, 0.55, 0.55])])),
            ('firstperson_righthand', OrderedDict([('rotation', [8, 145, 0]), ('translation', [0.5, 2.5, 0]), ('scale', [0.60, 0.60, 0.60])])),
            ('firstperson_lefthand', OrderedDict([('rotation', [8, 145, 0]), ('translation', [0.5, 2.5, 0]), ('scale', [0.60, 0.60, 0.60])])),
        ])),
    ])
    return json.dumps(model, indent=2) + '\n'


def build_preview_mesh():
    """Builds a Blender-renderable preview OBJ matching the CourierDroneRenderer geometry (facing -Z for our preview camera)."""
    m = Mesh('courier_drone', 'courier_drone', TILES)
    # Mirror Z -> 16-Z so the drone nose faces -Z (front of preview camera!)
    m.box(4.5, 6.2, 4.2, 11.5, 8.6, 11.8, F('carbon'),
          n=F('camera_front'), s=F('battery_rear'), e=F('chassis_side'), w=F('chassis_side'), u=F('top_shell'))
    m.box(5.1, 8.6, 5.1, 10.9, 9.7, 10.9, F('top_shell'), e=F('chassis_side'), w=F('chassis_side'))
    m.box(6.1, 9.7, 6.1, 9.9, 10.05, 9.9, F('top_shell'), u=F('badge_top'))
    # Front camera pod & glowing cyan status LED
    m.box(6.6, 6.1, 3.4, 9.4, 7.9, 4.3, F('carbon'), n=F('camera_front'))
    m.box(6.7, 8.0, 3.7, 9.3, 8.7, 4.4, F('led_cyan'))
    # Rear battery pack
    m.box(5.4, 6.5, 11.7, 10.6, 8.3, 12.5, F('carbon'), s=F('battery_rear'))
    # Cargo clamp + hanging harness straps
    m.box(6.8, 5.1, 6.8, 9.2, 6.2, 9.2, F('clamp_hazard'))
    for sx in (6.4, 9.2):
        m.box(sx, 4.2, 7.5, sx + 0.5, 5.6, 8.5, F('strap'))
    # Landing skids
    for sx in (4.9, 10.5):
        m.box(sx, 3.8, 4.6, sx + 0.6, 4.4, 11.4, F('skid_steel'))
        m.box(sx + 0.05, 4.3, 6.0, sx + 0.55, 6.3, 6.6, F('skid_steel'))
        m.box(sx + 0.05, 4.3, 9.4, sx + 0.55, 6.3, 10.0, F('skid_steel'))
    # 4 diagonal arms, brushless motors, nav LEDs & carbon/yellow-tip blades
    for ang in (45, -45):
        with m.rot('y', ang, (8.0, 7.5, 8.0)):
            m.box(7.55, 7.15, 1.9, 8.45, 7.95, 14.1, F('arm_strut'))
    for idx, (mx, mz, nav) in enumerate([(3.7, 3.7, 'led_green'), (12.3, 3.7, 'led_green'),
                                         (3.7, 12.3, 'led_red'), (12.3, 12.3, 'led_red')]):
        m.box(mx - 0.8, 7.0, mz - 0.8, mx + 0.8, 8.6, mz + 0.8, F('motor_bell'), u=F('skid_steel'), d=F('carbon'))
        m.box(mx - 0.45, 6.65, mz - 0.45, mx + 0.45, 7.0, mz + 0.45, F(nav))
        m.box(mx - 0.3, 8.6, mz - 0.3, mx + 0.3, 9.0, mz + 0.3, F('skid_steel'))
        ang = 22.5 if idx % 2 == 0 else -22.5
        with m.rot('y', ang, (mx, 8.85, mz)):
            m.box(mx - 3.0, 8.75, mz - 0.35, mx + 3.0, 8.95, mz + 0.35, F('rotor_blade'))
        with m.rot('y', ang + 90.0, (mx, 8.85, mz)):
            m.box(mx - 3.0, 8.76, mz - 0.35, mx + 3.0, 8.96, mz + 0.35, F('rotor_blade'))
    return m


def main(argv):
    preview = None
    write = True
    i = 0
    while i < len(argv):
        if argv[i] == '--preview':
            preview = argv[i + 1]; i += 2; continue
        if argv[i] == '--no-write':
            write = False; i += 1; continue
        i += 1
    atlas = paint_atlas()
    item_json = make_item_json()
    if write:
        out.write_png('textures/entity/courier_drone.png', atlas)
        out.write_png('textures/item/courier_drone_3d.png', atlas)
        out.write_text('models/item/courier_drone.json', item_json)
        print('Wrote courier_drone.png, courier_drone_3d.png, models/item/courier_drone.json to all projects')
    if preview:
        os.makedirs(preview, exist_ok=True)
        atlas.save(os.path.join(preview, 'courier_drone.png'))
        pm = build_preview_mesh()
        with open(os.path.join(preview, 'courier_drone.obj'), 'w', newline='\n') as f:
            f.write(pm.to_obj('Preview of CourierDroneRenderer / item geometry'))
        with open(os.path.join(preview, 'courier_drone.atlas'), 'w') as f:
            f.write('courier_drone')
        print('Saved preview OBJ + atlas in', preview)


if __name__ == '__main__':
    main(sys.argv[1:])
