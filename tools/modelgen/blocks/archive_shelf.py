"""Wooden Archive Shelving Unit with Oak/Walnut Grain & Brass Index Labels.
Hitbox (px): 0.0..16.0, 0.0..16.0, 2.0..16.0. Front = north (-Z).

CRITICAL ShelfRenderer.java CONSTRAINTS:
  - Both shelf bays MUST stay completely free across X in [1.0, 15.0] px ([0.0625, 0.9375] blocks).
  - Lower shelf top surface STRICTLY at Y = 0.0835 blocks = 1.336 px.
  - Upper shelf top surface STRICTLY at Y = 0.535  blocks = 8.560 px.
"""
from ssgen.pix import Canvas, C, shade, mix
from ssgen.geo import Mesh, M, F

ATLAS = 'archive_shelf'
R = {
    'wood_h': (0, 0, 96, 64),
    'wood_v': (96, 0, 64, 96),
    'wood_dark': (160, 0, 64, 64),
    'brass': (160, 64, 32, 32),
    'back_panel': (0, 64, 96, 96),
    'side_panel': (96, 96, 80, 96),
    'pillar_front': (192, 0, 16, 128),
    'shelf_front': (0, 164, 96, 12),
    'label_top': (0, 180, 44, 12),
    'label_bot': (48, 180, 44, 12),
    'cornice_front': (0, 196, 96, 14),
}

LOWER_Y = 0.0835 * 16.0  # 1.336 px
UPPER_Y = 0.535 * 16.0   # 8.560 px


def paint():
    c = Canvas(256, 256, '#282c34', seed=81)
    # Rich oak / dark walnut grain planks
    walnut = ['wood1', 'wood2', 'wood3', 'wood4', 'wood3', 'wood2']
    oak_dark = ['wood0', 'wood1', 'wood2', 'wood3', 'wood2', 'wood1']
    c.wood(*R['wood_h'], seed=81, vertical=False, pal=walnut, knots=2)
    c.wood(*R['wood_v'], seed=82, vertical=True, pal=walnut, knots=2)
    c.wood(*R['wood_dark'], seed=83, vertical=False, pal=oak_dark, knots=1)
    c.brushed(*R['brass'], 'brass2', 84)
    c.bevel(*R['brass'], 'brass4', 'brass0')

    # ---- PANELED WOODEN BACK BOARD (96x96)
    x, y, w, h = R['back_panel']
    c.wood(x, y, w, h, seed=85, vertical=True, pal=oak_dark, knots=2)
    # vertical tongue-and-groove plank seams
    for px in range(x + 16, x + w, 16):
        c.vline(px, y, h, 'wood0'); c.vline(px + 1, y, h, 'wood3')
    c.bevel(x, y, w, h, 'wood3', 'wood0')

    # ---- SIDE WALL PANEL (80x96) with classic recessed frame & brass corner brackets
    x, y, w, h = R['side_panel']
    c.wood(x, y, w, h, seed=86, vertical=True, pal=walnut, knots=2)
    c.bevel(x, y, w, h, 'wood5', 'wood0')
    # upper & lower framed inset panels
    c.inset_panel(x + 8, y + 8, w - 16, 36, 'wood2', edge='wood0')
    c.wood(x + 10, y + 10, w - 20, 32, seed=87, vertical=True, pal=oak_dark, knots=1)
    c.inset_panel(x + 8, y + 52, w - 16, 36, 'wood2', edge='wood0')
    c.wood(x + 10, y + 54, w - 20, 32, seed=88, vertical=True, pal=oak_dark, knots=1)
    # brass corner reinforcement brackets
    for bx in (x + 2, x + w - 10):
        for by in (y + 2, y + h - 10):
            c.panel(bx, by, 8, 8, 'brass2', edge='brass0')
            c.rivet(bx + 3, by + 3, 'brass4')

    # ---- FRONT STILE PILLAR (16x128) with brass corner L-plates & shelf pin marks
    x, y, w, h = R['pillar_front']
    c.wood(x, y, w, h, seed=89, vertical=True, pal=walnut, knots=1)
    c.bevel(x, y, w, h, 'wood5', 'wood0')
    # top & bottom brass corner guards
    c.panel(x + 1, y + 2, w - 2, 10, 'brass2', edge='brass0')
    c.rivet(x + 4, y + 5, 'brass4'); c.rivet(x + 10, y + 5, 'brass4')
    c.panel(x + 1, y + h - 12, w - 2, 10, 'brass2', edge='brass0')
    c.rivet(x + 4, y + h - 9, 'brass4'); c.rivet(x + 10, y + h - 9, 'brass4')

    # ---- SHELF BOARD FRONT EDGE (96x12)
    x, y, w, h = R['shelf_front']
    c.wood(x, y, w, h, seed=90, vertical=False, pal=walnut, knots=0)
    c.hline(x, y, w, 'wood5'); c.hline(x, y + 1, w, 'wood4')
    c.hline(x, y + h - 1, w, 'wood0'); c.hline(x, y + h - 2, w, 'wood1')

    # ---- BRASS INDEX LABEL HOLDERS (А-М / №01 and Н-Я / №02)
    def draw_label(reg, txt):
        lx, ly, lw, lh = reg
        c.panel(lx, ly, lw, lh, 'brass2', edge='brass0')
        c.rect(lx + 4, ly + 2, lw - 8, lh - 4, 'paper2')
        c.outline(lx + 4, ly + 2, lw - 8, lh - 4, 'brass0')
        c.text_c(lx + lw // 2, ly + 3, txt, '#261a10')
        c.rivet(lx + 1, ly + lh // 2 - 1, 'brass4')
        c.rivet(lx + lw - 3, ly + lh // 2 - 1, 'brass4')

    draw_label(R['label_top'], 'А-М №1')
    draw_label(R['label_bot'], 'Н-Я №2')

    # ---- TOP CORNICE FRONT MOULDING (96x14)
    x, y, w, h = R['cornice_front']
    c.wood(x, y, w, h, seed=91, vertical=False, pal=walnut, knots=0)
    c.hline(x, y, w, 'wood5'); c.hline(x, y + 3, w, 'wood0'); c.hline(x, y + 4, w, 'wood5')
    c.hline(x, y + h - 1, w, 'wood0')
    # centered brass archive serial plate
    c.panel(x + 34, y + 5, 28, 7, 'brass2', edge='brass0')
    c.text_c(x + 48, y + 6, 'ARCH', '#2a180c')
    return c


def build():
    m = Mesh('archive_shelf', ATLAS, R)
    wh, wv, wd, br = M('wood_h'), M('wood_v'), M('wood_dark'), M('brass')

    # Left (+X: 15..16) & Right (-X: 0..1.0) solid wooden side walls (strictly outside X in [1.0, 15.0]!)
    m.box(0.0, 0.0, 2.0, 1.0, 16.0, 16.0, wv, n=F('pillar_front'), w=F('side_panel'), e=M('wood_v'))
    m.box(15.0, 0.0, 2.0, 16.0, 16.0, 16.0, wv, n=F('pillar_front'), e=F('side_panel', fu=True), w=M('wood_v'))

    # Paneled wooden back board (z = 14.8..16.0, leaving z = 2.0..14.8 completely free!)
    m.box(1.0, 0.0, 14.8, 15.0, 16.0, 16.0, wd, skip='ew', n=F('back_panel'), s=F('back_panel'))

    # Bottom shelf board: top face STRICTLY at Y = LOWER_Y = 1.336 px (0.0835 blocks)
    m.box(1.0, 0.0, 2.5, 15.0, 0.45, 14.8, wd, skip='ewu')  # recessed base plinth kick
    m.box(1.0, 0.45, 2.0, 15.0, LOWER_Y, 14.8, wh, skip='ew', n=F('shelf_front'))

    # Middle / upper shelf board: top face STRICTLY at Y = UPPER_Y = 8.560 px (0.535 blocks)
    m.box(1.0, 7.66, 2.0, 15.0, UPPER_Y, 14.8, wh, skip='ew', n=F('shelf_front'))

    # Top cornice / crown roof board (y = 14.9..16.0)
    m.box(1.0, 14.9, 2.0, 15.0, 16.0, 14.8, wh, skip='ew', n=F('cornice_front'))
    # Subtle stepped cornice trim strip along front top edge (strictly y >= 15.2, never obstructing upper bay)
    m.box(0.0, 15.2, 1.65, 16.0, 16.0, 2.0, wh, skip='s', n=F('cornice_front'))

    # Brass index card label holders mounted cleanly on the front edge of each shelf board
    # Strictly below LOWER_Y (1.336) and UPPER_Y (8.560), outside the bays (z = 1.75..2.0)!
    m.box(5.6, 0.50, 1.78, 10.4, 1.28, 2.0, br, skip='s', n=F('label_bot'))
    m.box(5.6, 7.72, 1.78, 10.4, 8.50, 2.0, br, skip='s', n=F('label_top'))

    return {'archive_shelf': m}


def check(meshes):
    m = meshes['archive_shelf']
    # Group horizontal faces by Y (blocks) and verify coverage over X=[1..15], Z=[2..14.8]
    by_y = {}
    for pts, _ in m.faces:
        if all(abs(p[1] - pts[0][1]) < 1e-5 for p in pts):
            y = round(pts[0][1] / 16.0, 5)
            by_y.setdefault(y, []).extend(pts)
    for target in (0.0835, 0.535):
        pts = by_y.get(target, [])
        assert pts, f'Missing shelf top plane at Y={target}! Planes: {sorted(by_y)}'
        xs = [p[0] for p in pts]; zs = [p[2] for p in pts]
        assert min(xs) <= 1.01 and max(xs) >= 14.99 and min(zs) <= 2.01 and max(zs) >= 14.79, (
            f'Shelf plane Y={target} incomplete coverage: x=[{min(xs)},{max(xs)}] z=[{min(zs)},{max(zs)}]')
    # Verify NO vertex intrudes into either open bay (X in (1.01, 14.99), Z in (2.01, 14.79))
    for pts, _ in m.faces:
        xs = [p[0] for p in pts]; ys = [p[1] for p in pts]; zs = [p[2] for p in pts]
        if max(xs) > 1.01 and min(xs) < 14.99 and max(zs) > 2.01 and min(zs) < 14.79:
            assert not (max(ys) > LOWER_Y + 0.01 and min(ys) < 7.65), f'Obstruction in lower bay: {pts}'
            assert not (max(ys) > UPPER_Y + 0.01 and min(ys) < 14.89), f'Obstruction in upper bay: {pts}'
    return ['shelf tops verified at Y=0.0835 & Y=0.535; bays completely clear in X=[1..15], Z=[2..14.8]']
