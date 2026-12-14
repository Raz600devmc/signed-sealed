"""Papers, Please Checkpoint Inspector's Desk.
Hitbox (px): 0.0..16.0, 0.0..14.0, 0.5..15.5. Front = north (-Z, inspector sits on -Z side).

CRITICAL DeskRenderer.java CONSTRAINTS (local NORTH-facing coords centered at (0.5, 0, 0.5)):
  - Desktop / blotter top surface STRICTLY at Y = 0.888 blocks = 14.208 px:
      * 3 built-in stamps sit at X = -0.39, -0.27, -0.15 -> px 1.76, 3.68, 5.60; Z = +0.02 -> px 8.32
      * Stacked documents sit at X = +0.155 -> px 10.48; Z = -0.12 -> px 6.08
  - 4 custom brass stamp wells at back (+Z = +0.305 -> px 12.88):
      * X = -0.37, -0.23, -0.09, +0.05 -> px 2.08, 4.32, 6.56, 8.80
      * Well floor STRICTLY at Y = 0.948 blocks = 15.168 px!
"""
from ssgen.pix import Canvas, C, shade, mix
from ssgen.geo import Mesh, M, F

ATLAS = 'inspector_desk'
R = {
    'wood_h': (0, 0, 96, 64),
    'wood_v': (96, 0, 64, 64),
    'brass': (160, 0, 32, 32),
    'felt_well': (192, 0, 32, 32),
    'inkpad_top': (160, 32, 48, 32),
    'nameplate': (208, 32, 44, 14),
    'top_desk': (0, 64, 112, 104),
    'ped_right': (116, 64, 44, 88),
    'ped_left': (164, 64, 44, 88),
    'center_drw': (116, 156, 44, 20),
    'side_panel': (0, 172, 92, 80),
    'modesty': (96, 180, 104, 72),
    'well_floor': (212, 64, 40, 18),
    'rack_front': (208, 86, 48, 16),
}

DESK_Y = 0.888 * 16.0   # 14.208 px
WELL_Y = 0.948 * 16.0   # 15.168 px
STAMP_XS = [8.0 + x * 16.0 for x in (-0.37, -0.23, -0.09, 0.05)]  # [2.08, 4.32, 6.56, 8.80]
STAMP_Z = 8.0 + 0.305 * 16.0  # 12.88 px


def paint():
    c = Canvas(256, 256, '#282c34', seed=151)
    walnut = ['wood1', 'wood2', 'wood3', 'wood4', 'wood3', 'wood2']
    dark_w = ['wood0', 'wood1', 'wood2', 'wood3', 'wood2', 'wood1']
    c.wood(*R['wood_h'], seed=151, vertical=False, pal=walnut, knots=2)
    c.wood(*R['wood_v'], seed=152, vertical=True, pal=walnut, knots=2)
    c.brushed(*R['brass'], 'brass2', 153); c.bevel(*R['brass'], 'brass4', 'brass0')
    c.felt(*R['felt_well'], '#192a3d', 154); c.outline(*R['felt_well'], 'brass1')

    # ---- DESKTOP TOP TEXTURE (112x104) mapping X in [0..16], Z in [0.6..15.4]:
    # Remember BASIS['u']: U=-X (left=+X=16, right=-X=0), V=+Z (top=+Z=15.4, bottom=-Z=0.6)!
    x, y, w, h = R['top_desk']
    c.wood(x, y, w, h, seed=155, vertical=False, pal=walnut, knots=2)
    c.bevel(x, y, w, h, 'wood5', 'wood0')
    c.outline(x + 2, y + 2, w - 4, h - 4, 'wood0')
    # Brass corner reinforcement L-plates on desktop
    for cx0, cy0 in [(x + 1, y + 1), (x + w - 9, y + 1), (x + 1, y + h - 9), (x + w - 9, y + h - 9)]:
        c.panel(cx0, cy0, 8, 8, 'brass2', edge='brass0')
        c.rivet(cx0 + 3, cy0 + 3, 'brass4')

    def to_uv(mx, mz):
        # Convert model px (mx in 0..16, mz in 0.6..15.4) to desktop texture pixel (px, py)
        u = (16.0 - mx) / 16.0
        v = (15.4 - mz) / 14.8
        return int(round(x + u * w)), int(round(y + v * h))

    # Rich dark-navy / bottle-green inspector blotter pad covering X in [6.8..15.1], Z in [1.4..10.6]!
    bx0, by0 = to_uv(15.1, 10.6)
    bx1, by1 = to_uv(6.8, 1.4)
    bw, bh = bx1 - bx0, by1 - by0
    c.rect(bx0 - 2, by0 - 2, bw + 4, bh + 4, 'wood0')
    c.outline(bx0 - 1, by0 - 1, bw + 2, bh + 2, 'brass2')
    c.felt(bx0, by0, bw, bh, '#16283d', 156)  # deep inspector navy felt blotter
    c.outline(bx0 + 3, by0 + 3, bw - 6, bh - 6, '#8a6f30')  # gold-tooled blotter border
    # subtle leather corner tabs on blotter
    for (lx, ly) in [(bx0, by0), (bx0 + bw - 6, by0), (bx0, by0 + bh - 6), (bx0 + bw - 6, by0 + bh - 6)]:
        c.rect(lx, ly, 6, 6, '#261b12'); c.outline(lx, ly, 6, 6, 'brass1')

    # Colored ink coaster rings directly beneath the 3 built-in checkpoint stamps (ENTRY / EXIT / DENIED)!
    # X = 1.76 (green), 3.68 (blue), 5.60 (red), Z = 8.32
    for smx, col in [(1.76, '#1e8e3e'), (3.68, '#1f56b3'), (5.60, '#c62020')]:
        sx, sy = to_uv(smx, 8.32)
        c.rect(sx - 5, sy - 5, 11, 11, 'wood0')
        c.rect(sx - 4, sy - 4, 9, 9, '#241810')
        c.outline(sx - 4, sy - 4, 9, 9, 'brass1')
        c.rect(sx - 3, sy - 3, 7, 7, shade(col, 0.72))

    # Subtle ruler markings along front inspector edge
    rx0, ry0 = to_uv(6.2, 2.2)
    c.rect(rx0, ry0, 32, 4, 'brass2'); c.outline(rx0, ry0, 32, 4, 'brass0')
    for tx in range(rx0 + 2, rx0 + 30, 3):
        c.vline(tx, ry0 + 1, 2, 'wood0')

    # ---- WELL FLOOR STRIP (40x18)
    x, y, w, h = R['well_floor']
    c.felt(x, y, w, h, '#1a2d42', 157)
    c.outline(x, y, w, h, 'brass1')

    # ---- STAMP RACK FRONT FACE (48x16)
    x, y, w, h = R['rack_front']
    c.wood(x, y, w, h, seed=158, vertical=False, pal=dark_w, knots=0)
    c.bevel(x, y, w, h, 'brass2', 'wood0')
    c.hline(x + 2, y + 2, w - 4, 'brass3')
    c.text_c(x + w // 2, y + 6, 'STAMPS', 'brass3')

    # ---- DESK INK PAD + BRASS NAMEPLATE (back-left accessory)
    x, y, w, h = R['inkpad_top']
    c.wood(x, y, w, h, seed=159, vertical=False, pal=dark_w, knots=0)
    c.bevel(x, y, w, h, 'brass3', 'wood0')
    c.panel(x + 4, y + 4, 18, 24, '#1a2c44', edge='brass2')  # navy ink pad
    c.panel(x + 26, y + 4, 18, 24, '#6e1618', edge='brass2')  # red ink pad
    x, y, w, h = R['nameplate']
    c.brushed(x, y, w, h, 'brass2', 160); c.bevel(x, y, w, h, 'brass4', 'brass0')
    c.text_c(x + w // 2, y + 4, 'INSPECTOR', '#241608', sp=0)

    # ---- DRAWER PEDESTALS (inspector side -Z): right = 3 drawers, left = 2 deep archive drawers
    def draw_ped(reg, n_drw, seed):
        px, py, pw, ph = reg
        c.wood(px, py, pw, ph, seed=seed, vertical=True, pal=dark_w, knots=1)
        c.bevel(px, py, pw, ph, 'wood4', 'wood0')
        margin = 4
        avail = ph - 10
        dh = avail // n_drw
        for i in range(n_drw):
            dy = py + 4 + i * dh
            c.wood(px + margin, dy + 1, pw - 2 * margin, dh - 3, seed=seed + 10 + i, vertical=False, pal=walnut, knots=0)
            c.bevel(px + margin, dy + 1, pw - 2 * margin, dh - 3, 'wood5', 'wood0')
            c.outline(px + margin + 2, dy + 3, pw - 2 * margin - 4, dh - 7, 'wood1')
            # brass cup-pull handle + label plate
            hx, hy = px + pw // 2 - 7, dy + dh // 2 - 2
            c.panel(hx, hy, 14, 5, 'brass2', edge='brass0')
            c.hline(hx + 2, hy + 2, 10, 'brass4')
            if i == 0:
                # keyhole on top drawer
                c.disc(px + pw - 9, dy + 6, 2.0, 'brass3'); c.px(px + pw - 9, dy + 6, 'black')
        # brass kickplate at bottom
        c.panel(px + 2, py + ph - 5, pw - 4, 4, 'brass1', edge='wood0')

    draw_ped(R['ped_right'], 3, 161)
    draw_ped(R['ped_left'], 2, 165)

    # ---- CENTER PENCIL DRAWER (44x20)
    x, y, w, h = R['center_drw']
    c.wood(x, y, w, h, seed=170, vertical=False, pal=walnut, knots=0)
    c.bevel(x, y, w, h, 'wood5', 'wood0')
    c.panel(x + 15, y + 7, 14, 5, 'brass2', edge='brass0')
    c.disc(x + w - 7, y + 9, 2.2, 'brass3'); c.px(x + w - 7, y + 9, 'black')

    # ---- SIDE PANEL (92x80): classic recessed walnut framing
    x, y, w, h = R['side_panel']
    c.wood(x, y, w, h, seed=171, vertical=True, pal=walnut, knots=2)
    c.bevel(x, y, w, h, 'wood5', 'wood0')
    c.inset_panel(x + 8, y + 8, w - 16, h - 20, 'wood2', edge='wood0')
    c.wood(x + 10, y + 10, w - 20, h - 24, seed=172, vertical=True, pal=dark_w, knots=1)
    c.panel(x + 2, y + h - 7, w - 4, 5, 'brass1', edge='wood0')

    # ---- BACK / VISITOR-SIDE MODESTY PANEL (104x72): heavy 3-panel wainscot + checkpoint badge
    x, y, w, h = R['modesty']
    c.wood(x, y, w, h, seed=173, vertical=False, pal=walnut, knots=2)
    c.bevel(x, y, w, h, 'wood5', 'wood0')
    for i in range(3):
        px = x + 6 + i * 32
        c.inset_panel(px, y + 8, 28, h - 20, 'wood2', edge='wood0')
        c.wood(px + 2, y + 10, 24, h - 24, seed=174 + i, vertical=True, pal=dark_w, knots=1)
    # central brass checkpoint seal plaque on middle panel
    c.panel(x + 41, y + 24, 22, 16, 'brass2', edge='brass0')
    c.outline(x + 43, y + 26, 18, 12, 'brass0')
    c.text_c(x + 52, y + 29, 'KPP', '#26170a')
    c.panel(x + 2, y + h - 7, w - 4, 5, 'brass1', edge='wood0')
    return c


def build():
    m = Mesh('inspector_desk', ATLAS, R)
    wh, wv, br = M('wood_h'), M('wood_v'), M('brass')

    # Massive molded desktop slab: TOP SURFACE STRICTLY at Y = DESK_Y = 14.208 px (0.888 blocks)!
    m.box(0.0, 13.15, 0.6, 16.0, DESK_Y, 15.4, wh, u=F('top_desk'))
    # subtle decorative under-bevel lip
    m.box(0.3, 12.75, 0.9, 15.7, 13.15, 15.1, wh, skip='u')

    # Right pedestal (-X: 0.4..5.4, 3 drawers facing -Z) & Left pedestal (+X: 10.6..15.6, 2 drawers facing -Z)
    m.box(0.4, 0.0, 1.1, 5.4, 12.75, 14.9, wv, skip='u',
          n=F('ped_right'), w=F('side_panel'), s=wh)
    m.box(10.6, 0.0, 1.1, 15.6, 12.75, 14.9, wv, skip='u',
          n=F('ped_left'), e=F('side_panel', fu=True), s=wh)

    # 3D protruding brass cup-pull handles on inspector's drawers (-Z)
    for dy in (2.3, 6.1, 9.9):
        m.box(2.1, dy, 0.78, 3.7, dy + 0.55, 1.1, br, skip='s')
    for dy in (3.4, 8.8):
        m.box(12.3, dy, 0.78, 13.9, dy + 0.55, 1.1, br, skip='s')

    # Center pencil drawer above knee-well (x=5.4..10.6, y=10.6..12.75)
    m.box(5.4, 10.6, 1.1, 10.6, 12.75, 13.4, wh, skip='ewu', n=F('center_drw'))
    m.box(7.3, 11.4, 0.8, 8.7, 11.85, 1.1, br, skip='s')

    # Back / visitor-side wooden modesty panel spanning full width across +Z (z=13.4..14.9)
    m.box(0.4, 0.0, 13.4, 15.6, 12.75, 14.9, wh, skip='u', s=F('modesty'))

    # 4-SLOT BRASS STAMP RACK at the back (+Z = 12.88 px, X = 2.08, 4.32, 6.56, 8.80):
    # Plinth floor STRICTLY at Y = WELL_Y = 15.168 px (0.948 blocks)!
    m.box(1.0, DESK_Y, 11.7, 9.9, WELL_Y, 14.1, wh, skip='d', n=F('rack_front'), s=wh, u=F('well_floor'))
    # Low brass frame rails strictly OUTSIDE all four 1.12x1.12 stamp footprints (z in 12.32..13.44)!
    rim_top = 15.88
    m.box(1.0, WELL_Y, 11.7, 9.9, rim_top, 12.08, br, skip='d')   # front brass lip
    m.box(1.0, WELL_Y, 13.68, 9.9, rim_top, 14.1, br, skip='d')   # back brass lip
    for x0, x1 in [(1.0, 1.34), (3.04, 3.36), (5.28, 5.60), (7.52, 7.84), (9.56, 9.9)]:
        m.box(x0, WELL_Y, 12.08, x1, rim_top, 13.68, br, skip='dns')

    # Back-left desk accessory (x=10.8..15.2, z=11.7..14.4): dual ink-pad tray + angled brass INSPECTOR nameplate
    m.box(10.8, DESK_Y, 11.7, 15.2, 14.95, 14.4, wh, skip='d', u=F('inkpad_top'))
    # angled brass nameplate sitting facing the visitor (+Z) on back edge of ink-pad box
    np_v = [(11.0, 14.95, 13.6), (15.0, 14.95, 13.6), (11.0, 15.85, 13.9), (15.0, 15.85, 13.9),
            (11.0, 14.95, 14.4), (15.0, 14.95, 14.4), (11.0, 15.85, 14.2), (15.0, 15.85, 14.2)]
    m.hexa(np_v, br, skip='d', s=F('nameplate'), n=F('nameplate'))

    return {'inspector_desk': m}


def check(meshes):
    m = meshes['inspector_desk']
    # 1. Verify flat desktop at Y = 0.888 (14.208 px)
    has_desk = any(
        all(abs(p[1] - DESK_Y) < 1e-4 for p in pts)
        and min(p[0] for p in pts) <= 0.1 and max(p[0] for p in pts) >= 15.9
        and min(p[2] for p in pts) <= 1.0 and max(p[2] for p in pts) >= 15.0
        for pts, _ in m.faces
    )
    assert has_desk, f'Missing desktop plane at Y=0.888 ({DESK_Y} px)!'
    # 2. Verify flat well floor at Y = 0.948 (15.168 px) covering all 4 wells
    has_well = any(
        all(abs(p[1] - WELL_Y) < 1e-4 for p in pts)
        and min(p[0] for p in pts) <= 1.1 and max(p[0] for p in pts) >= 9.8
        and min(p[2] for p in pts) <= 11.8 and max(p[2] for p in pts) >= 14.0
        for pts, _ in m.faces
    )
    assert has_well, f'Missing stamp well floor at Y=0.948 ({WELL_Y} px)!'
    # 3. Verify NO geometry intrudes above DESK_Y inside the 3 built-in stamp pads or document blotter zone
    for pts, _ in m.faces:
        xs = [p[0] for p in pts]; ys = [p[1] for p in pts]; zs = [p[2] for p in pts]
        if max(ys) > DESK_Y + 0.01:
            # Check 3 built-in stamps (X=1.76, 3.68, 5.60; Z=8.32; pad +-0.58)
            for sx in (1.76, 3.68, 5.60):
                assert not (max(xs) > sx - 0.58 and min(xs) < sx + 0.58
                            and max(zs) > 8.32 - 0.58 and min(zs) < 8.32 + 0.58), f'Built-in stamp {sx} obstructed: {pts}'
            # Check document stack area (X=10.48 +- 2.3, Z=6.08 +- 3.2)
            assert not (max(xs) > 8.1 and min(xs) < 12.8 and max(zs) > 2.8 and min(zs) < 9.3), f'Doc stack obstructed: {pts}'
        # Check 4 custom stamp wells above WELL_Y
        if max(ys) > WELL_Y + 0.01:
            for sx in STAMP_XS:
                assert not (max(xs) > sx - 0.58 and min(xs) < sx + 0.58
                            and max(zs) > STAMP_Z - 0.58 and min(zs) < STAMP_Z + 0.58), f'Well {sx} obstructed: {pts}'
    return ['desktop Y=0.888, 4 stamp wells Y=0.948, and all stamp/document footprints verified clear!']
