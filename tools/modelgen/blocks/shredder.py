"""Industrial Office Paper Shredder.
Hitbox (px): 2.0..14.0, 0.0..14.0, 3.0..13.0. Front = north (-Z)."""
from ssgen.pix import Canvas, C, shade, mix
from ssgen.geo import Mesh, M, F

ATLAS = 'shredder'
R = {
    'gunmetal': (0, 0, 64, 64),
    'head_grey': (64, 0, 64, 64),
    'dark': (128, 0, 32, 32),
    'steel': (160, 0, 32, 32),
    'window': (0, 64, 56, 68),
    'front_head': (60, 64, 68, 28),
    'top_head': (132, 64, 68, 48),
    'side_bin': (60, 96, 56, 68),
    'side_head': (132, 116, 56, 28),
    'back_bin': (0, 136, 56, 68),
    'paper_shred': (192, 0, 56, 56),
    'teeth': (192, 64, 56, 16),
    'warning': (192, 84, 44, 24),
}


def paint():
    c = Canvas(256, 256, '#282c34', seed=31)
    c.enamel(*R['gunmetal'], '#383e48', 31, wear_col='#7e8794')
    c.enamel(*R['head_grey'], '#4e5561', 32, wear_col='#8d96a3')
    c.rect(*R['dark'], '#1a1d22'); c.noise(*R['dark'], 0.05, 33)
    c.brushed(*R['steel'], 'steel2', 34)

    # ---- FRONT BIN WITH MESH/GLASS SHREDDED-PAPER VIEWING WINDOW (56x68)
    x, y, w, h = R['window']
    c.enamel(x, y, w, h, '#383e48', 35, wear_col='#7b8390')
    c.bevel(x, y, w, h, '#525a66', '#1e2228')
    # recessed window frame
    wx, wy, ww, wh = x + 8, y + 8, w - 16, h - 18
    c.rect(wx - 2, wy - 2, ww + 4, wh + 4, '#1b1f25')
    c.bevel(wx - 2, wy - 2, ww + 4, wh + 4, '#111418', '#5c6472')
    # inside bin dark background
    c.rect(wx, wy, ww, wh, '#181a1f')
    # shredded paper "noodle" heap filling lower 75% of window!
    rng = c.rng
    pile_y = wy + 12
    c.rect(wx, pile_y + 4, ww, wh - 16, 'paper1')
    # crisscross shredded strips with subtle text flecks & occasional red stamp confetti
    strip_cols = ['paper3', 'paper2', 'paper1', 'paper0', '#e8e4d4', '#cfc8b4']
    for i in range(110):
        sx = wx + int(rng.integers(0, ww))
        sy = pile_y + int(rng.integers(0, max(1, wh - 14)))
        ex = sx + int(rng.integers(-8, 9))
        ey = sy + int(rng.integers(3, 11))
        col = strip_cols[i % len(strip_cols)]
        # clip inside window
        for step in range(12):
            t = step / 11.0
            px = int(sx + (ex - sx) * t)
            py = int(sy + (ey - sy) * t)
            if wx <= px < wx + ww and wy + 8 <= py < wy + wh:
                c.px(px, py, col)
                if step % 4 == 2 and i % 5 == 0:
                    c.px(px, py, '#5a6270')  # tiny ink fleck
                elif step == 5 and i % 19 == 0:
                    c.px(px, py, '#c62020')  # tiny red stamp scrap
    # scalloped paper top pile edge
    for xx in range(wx, wx + ww):
        crest = pile_y + int(3 * ((xx * 7) % 5) / 4)
        c.rect(xx, wy, 1, max(0, crest - wy), '#171a20')
    # subtle dark wire mesh bars across window + diagonal glass specular highlight
    for yy in range(wy + 6, wy + wh, 8):
        c.hline(wx, yy, ww, '#242933')
    for xx in range(wx + 8, wx + ww, 10):
        c.vline(xx, wy, wh, '#20252e')
    for d in range(18):
        gx, gy = wx + 3 + d, wy + 2 + d
        if gx < wx + ww - 2 and gy < wy + wh - 2:
            c.px(gx, gy, mix(c.a[gy, gx], '#d6e6f5', 0.35))
            c.px(gx + 1, gy, mix(c.a[gy, gx + 1], '#d6e6f5', 0.22))
    # bin pull handle at bottom
    c.inset_panel(x + 18, y + h - 7, 20, 5, '#252931', edge='#14171c')
    c.screw(x + 2, y + 2, 'steel1'); c.screw(x + w - 5, y + 2, 'steel1')
    c.screw(x + 2, y + h - 5, 'steel1'); c.screw(x + w - 5, y + h - 5, 'steel1')

    # ---- SHREDDER HEAD FRONT (68x28): warning sticker, controls, brand plate
    x, y, w, h = R['front_head']
    c.enamel(x, y, w, h, '#4c535f', 36, wear_col='#8d96a3')
    c.bevel(x, y, w, h, '#6c7584', '#262b32')
    # yellow hazard sticker on left side
    sx, sy = x + 4, y + 4
    c.rect(sx, sy, 22, 18, 'yellow'); c.outline(sx, sy, 22, 18, 'black')
    # hazard triangle inside sticker
    for row in range(9):
        hw = row
        c.hline(sx + 10 - hw, sy + 2 + row, 2 * hw + 1, 'black')
        if row >= 2 and row < 8:
            c.hline(sx + 10 - (hw - 1), sy + 2 + row, max(1, 2 * (hw - 1) + 1), 'yellow')
    c.vline(sx + 10, sy + 5, 3, 'black'); c.px(sx + 10, sy + 9, 'black')
    c.text(sx + 2, sy + 12, 'HANDS', 'black', sp=0)
    # center brand badge
    c.rect(x + 29, y + 6, 17, 7, '#1d2128'); c.outline(x + 29, y + 6, 17, 7, 'steel1')
    c.text(x + 31, y + 7, 'CUT9', 'steel3')
    # control cluster on right: slide switch (REV/OFF/AUTO) + green/red LEDs
    c.inset_panel(x + 49, y + 4, 15, 20, '#23272f', edge='#15181d')
    c.led(x + 52, y + 7, 'green', 2, True, True, C('#23272f'))
    c.led(x + 58, y + 7, 'red', 2, False, False, C('#23272f'))
    # rocker switch
    c.rect(x + 52, y + 13, 9, 8, '#14171c')
    c.panel(x + 53, y + 14, 7, 4, '#d94030')

    # ---- SHREDDER HEAD TOP (68x48): central blade feed throat + warning icons
    x, y, w, h = R['top_head']
    c.enamel(x, y, w, h, '#4c535f', 37)
    c.bevel(x, y, w, h, '#707988', '#272c34')
    # feed slot recessed lip
    c.inset_panel(x + 7, y + 16, 54, 14, '#1a1d22', edge='#101216')
    # alternating steel cutter teeth visible in the throat!
    for tx in range(x + 9, x + 59, 3):
        c.rect(tx, y + 19, 2, 8, 'steel2' if ((tx // 3) % 2 == 0) else '#58606d')
        c.px(tx, y + 22, '#0d0f12')
    # yellow caution stripe along front lip of throat
    c.hazard(x + 8, y + 32, 52, 4, 'yellow', 'black', period=6)
    c.text(x + 18, y + 8, 'MAX 8', 'steel3')

    # ---- SIDE BIN (56x68) & SIDE HEAD (56x28)
    x, y, w, h = R['side_bin']
    c.enamel(x, y, w, h, '#343a44', 38, wear_col='#767e8b')
    c.bevel(x, y, w, h, '#4c5462', '#1c2026')
    for yy in range(y + 12, y + h - 10, 14):
        c.hline(x + 6, yy, w - 12, '#242931'); c.hline(x + 6, yy + 1, w - 12, '#4c5462')
    c.screw(x + 3, y + 3, 'steel1'); c.screw(x + w - 6, y + 3, 'steel1')

    x, y, w, h = R['side_head']
    c.enamel(x, y, w, h, '#4c535f', 39)
    c.bevel(x, y, w, h, '#6c7584', '#262b32')
    c.vents(x + 6, y + 6, 26, 16, 5, True, '#181b20', C('#4c535f'))
    c.inset_panel(x + 36, y + 8, 14, 10, '#242830', edge='#14171c')  # lift handle

    # ---- BACK BIN (56x68)
    x, y, w, h = R['back_bin']
    c.enamel(x, y, w, h, '#303640', 40)
    c.bevel(x, y, w, h, '#48505e', '#1a1e24')
    c.vents(x + 8, y + 10, 40, 22, 6, True, '#14171c', C('#303640'))
    c.panel(x + 14, y + 40, 28, 12, 'paper2', edge='#1b1f25')
    c.text(x + 16, y + 42, 'SHR-80', '#202020'); c.text(x + 16, y + 48, '220V', '#a02020')

    # ---- HALF-SHREDDED SHEET STICKING OUT OF TOP (56x56)
    x, y, w, h = R['paper_shred']
    c.paper(x, y, w, h, 'paper3', seed=41)
    c.outline(x, y, w, h, 'paper0')
    # official header + "CONFIDENTIAL" style red stamp + text lines
    c.rect(x + 5, y + 5, w - 10, 4, '#252a34')
    for i in range(6):
        c.hline(x + 5, y + 13 + i * 4, w - 12 - (i * 7) % 12, '#626a78')
    c.outline(x + 10, y + 20, 34, 9, '#c62020')
    c.text(x + 13, y + 22, 'SECRET', '#c62020')
    # vertical shred-cut slits starting at the bottom edge (entering the blades!)
    for sx in range(x + 4, x + w - 3, 4):
        c.vline(sx, y + h - 16, 16, '#282d36')
        c.vline(sx + 1, y + h - 12, 12, 'paper0')

    # ---- TEETH BAR
    x, y, w, h = R['teeth']
    c.rect(x, y, w, h, '#181b20')
    for tx in range(x + 2, x + w - 2, 4):
        c.rect(tx, y + 2, 2, h - 4, 'steel3')
    return c


def build():
    m = Mesh('shredder', ATLAS, R)
    gun, head, dark, steel = M('gunmetal'), M('head_grey'), M('dark'), M('steel')
    # 4 sturdy rubber caster feet
    for fx in (2.6, 12.0):
        for fz in (3.6, 11.2):
            m.box(fx, 0.0, fz, fx + 1.4, 0.6, fz + 1.4, dark, skip='u')
    # lower steel waste bin (slight chamfer via trim rails)
    m.box(2.4, 0.6, 3.4, 13.6, 10.2, 12.6, gun,
          n=F('window'), s=F('back_bin'), e=F('side_bin', fu=True), w=F('side_bin'))
    # subtle dark separation lip between bin and head
    m.box(2.5, 10.2, 3.5, 13.5, 10.6, 12.5, dark, skip='ud')
    # heavy chamfered shredder head housing
    m.box(2.1, 10.6, 3.1, 13.9, 13.6, 12.9, head,
          n=F('front_head'), s=head, e=F('side_head', fu=True), w=F('side_head'), u=F('top_head'))
    # raised beveled feed throat surround on top
    m.box(3.4, 13.6, 6.2, 12.6, 14.0, 9.8, dark, skip='d', u=F('teeth'))
    # thin metallic cutter bar visible right at throat edge
    m.box(4.0, 13.9, 7.6, 12.0, 14.1, 8.4, steel, skip='d', u=F('teeth'))
    # half-shredded paper sheet sticking slightly angled up out of the blades (+12 deg tilts top slightly back so viewer reads SECRET)
    with m.rot('x', 12, (8.0, 14.0, 8.0)):
        m.box(4.5, 13.6, 7.85, 11.5, 15.85, 8.1, M('paper_shred'), n=F('paper_shred'), s=F('paper_shred'))
    return {'shredder': m}
