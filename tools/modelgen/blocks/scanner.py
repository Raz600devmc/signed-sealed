"""Retro Flatbed Document/Passport Scanner.
Hitbox (px): 1.0..15.0, 0.0..5.0, 2.0..14.0. Front = north (-Z)."""
from ssgen.pix import Canvas, C, shade, mix
from ssgen.geo import Mesh, M, F

ATLAS = 'scanner'
R = {
    'beige': (0, 0, 64, 64),
    'beige_d': (64, 0, 32, 32),
    'dark': (96, 0, 32, 32),
    'foam': (128, 0, 64, 48),
    'glass_bed': (0, 64, 88, 68),
    'lid_top': (92, 64, 88, 68),
    'front': (0, 136, 92, 24),
    'side': (96, 136, 72, 24),
    'back': (0, 164, 92, 24),
    'ctrl': (96, 164, 60, 22),
    'lamp': (196, 0, 48, 12),
}


def paint():
    c = Canvas(256, 256, '#282c34', seed=41)
    c.beige_plastic(*R['beige'], 'beige3', 41)
    c.beige_plastic(*R['beige_d'], 'beige2', 42)
    c.rect(*R['dark'], '#22262e'); c.noise(*R['dark'], 0.05, 43)

    # white foam pad on underside of lid
    x, y, w, h = R['foam']
    c.beige_plastic(x, y, w, h, 'beige2', 44)
    c.panel(x + 5, y + 4, w - 10, h - 8, '#f0efe9', edge='beige0', noise=0.02)
    c.outline(x + 8, y + 7, w - 16, h - 14, '#dcdad0')

    # ---- GLASS SCANNER BED WITH GREEN CARRIAGE LAMP & RULER (88x68)
    x, y, w, h = R['glass_bed']
    c.beige_plastic(x, y, w, h, 'beige3', 45)
    c.bevel(x, y, w, h, 'beige5', 'beige0')
    # ruler ticks along top and left bezel
    c.rect(x + 6, y + 2, w - 12, 4, 'beige2')
    for rx in range(x + 8, x + w - 8, 4):
        c.vline(rx, y + 3, 3 if (rx % 8 == 0) else 2, '#5a5343')
    c.rect(x + 2, y + 6, 4, h - 12, 'beige2')
    for ry in range(y + 8, y + h - 8, 4):
        c.hline(x + 3, ry, 3 if (ry % 8 == 0) else 2, '#5a5343')
    # dark glass platen
    gx, gy, gw, gh = x + 7, y + 7, w - 14, h - 14
    c.rect(gx, gy, gw, gh, '#11181c'); c.outline(gx, gy, gw, gh, '#080b0d')
    # internal guide rails visible under glass
    c.rect(gx + 4, gy + 2, 2, gh - 4, '#242c34')
    c.rect(gx + gw - 6, gy + 2, 2, gh - 4, '#242c34')
    c.rect(gx + gw // 2 - 1, gy + 2, 2, gh - 4, '#1b232a')
    # glowing green CCFL scanning carriage bar across the middle!
    cy = gy + 24
    # green glow halo
    for dy in range(-5, 8):
        k = max(0.0, 1.0 - abs(dy - 1) / 6.5)
        for xx in range(gx + 3, gx + gw - 3):
            c.px(xx, cy + dy, mix(c.a[cy + dy, xx], '#38ff7a', k * 0.55))
    c.rect(gx + 3, cy - 1, gw - 6, 4, '#2c343d')
    c.rect(gx + 5, cy, gw - 10, 2, '#9affb8')
    c.hline(gx + 5, cy, gw - 10, '#e6ffef')
    # diagonal glass reflection streaks
    for i in range(28):
        for off in (0, 1, 8):
            rx, ry = gx + 8 + i + off, gy + 4 + i
            if gx < rx < gx + gw - 1 and gy < ry < gy + gh - 1:
                c.px(rx, ry, mix(c.a[ry, rx], '#c8e4f8', 0.24 if off < 2 else 0.14))
    # small alignment arrow in top-left corner of platen
    c.px(gx + 1, gy + 1, 'yellow'); c.px(gx + 2, gy + 1, 'yellow'); c.px(gx + 1, gy + 2, 'yellow')

    # ---- LID TOP (88x68)
    x, y, w, h = R['lid_top']
    c.beige_plastic(x, y, w, h, 'beige3', 46)
    c.bevel(x, y, w, h, 'beige5', 'beige0')
    c.outline(x + 6, y + 6, w - 12, h - 12, 'beige1')
    c.bevel(x + 7, y + 7, w - 14, h - 14, 'beige4', 'beige1')
    # embossed badge on front edge of lid
    c.rect(x + 12, y + h - 16, 36, 7, '#282d36'); c.outline(x + 12, y + h - 16, 36, 7, 'beige1')
    c.text(x + 14, y + h - 15, 'SCAN-98', 'brass3')
    c.rect(x + 52, y + h - 15, 24, 5, 'beige2')
    c.text(x + 54, y + h - 15, '1200D', 'beige0')

    # ---- FRONT FACE (92x24): Scan / Copy buttons + power LED + model badge
    x, y, w, h = R['front']
    c.beige_plastic(x, y, w, h, 'beige3', 47)
    c.bevel(x, y, w, h, 'beige5', 'beige0')
    # dark accent bar across left-center
    c.rect(x + 5, y + 5, 34, 13, '#252a32'); c.bevel(x + 5, y + 5, 34, 13, '#16191f', '#4a515e')
    c.text(x + 8, y + 9, 'SCANNER', 'steel3')
    # green power LED + amber ready LED
    c.led(x + 44, y + 10, 'green', 2, True, True, C('beige3'))
    c.led(x + 50, y + 10, 'amber', 2, True, True, C('beige3'))
    # 3 big tactile office buttons: SCAN (green), COPY (blue), STOP (red-orange)
    c.panel(x + 56, y + 6, 11, 11, '#2ca84a', edge='#144820')
    c.text(x + 59, y + 9, 'S', 'white')
    c.panel(x + 69, y + 6, 10, 11, '#2c64b8', edge='#142e58')
    c.text(x + 72, y + 9, 'C', 'white')
    c.panel(x + 81, y + 6, 8, 11, 'beige2', edge='beige0')
    c.text(x + 83, y + 9, 'X', '#3a3426')

    # ---- SIDE (72x24)
    x, y, w, h = R['side']
    c.beige_plastic(x, y, w, h, 'beige2', 48)
    c.bevel(x, y, w, h, 'beige4', 'beige0')
    c.vents(x + 12, y + 6, 36, 12, 4, True, '#3d3626', C('beige2'))
    c.screw(x + 3, y + 3, 'beige1'); c.screw(x + w - 6, y + 3, 'beige1')

    # ---- BACK (92x24): SCSI port, DC jack, hinge mounts
    x, y, w, h = R['back']
    c.beige_plastic(x, y, w, h, 'beige2', 49)
    c.bevel(x, y, w, h, 'beige4', 'beige0')
    c.rect(x + 12, y + 7, 18, 8, '#232830'); c.outline(x + 12, y + 7, 18, 8, 'steel2')
    c.rect(x + 36, y + 8, 8, 6, '#181b20'); c.disc(x + 40, y + 11, 2, 'steel2')
    c.panel(x + 54, y + 5, 28, 12, 'paper2', edge='beige0')
    c.text(x + 56, y + 7, 'OPT-12', '#222'); c.text(x + 56, y + 12, '12V DC', '#a02020')

    # ---- GLOWING LAMP BAR
    x, y, w, h = R['lamp']
    c.rect(x, y, w, h, '#28b858')
    c.rect(x + 2, y + 3, w - 4, h - 6, '#b8ffd0')
    c.hline(x + 2, y + 5, w - 4, 'white')
    return c


def build():
    m = Mesh('scanner', ATLAS, R)
    beige, beige_d, dark = M('beige'), M('beige_d'), M('dark')
    # low rubber feet
    for fx in (1.5, 13.3):
        for fz in (2.5, 12.5):
            m.box(fx, 0.0, fz, fx + 1.2, 0.35, fz + 1.0, dark, skip='u')
    # low-profile scanner chassis (hitbox 1..15, 0..5, 2..14)
    m.box(1.1, 0.35, 2.2, 14.9, 3.6, 13.8, beige,
          n=F('front'), s=F('back'), e=F('side', fu=True), w=F('side'), u=F('glass_bed'))
    # subtle raised frame rim around glass bed so the scan bed looks recessed
    m.box(1.1, 3.6, 2.2, 14.9, 4.0, 3.1, beige, skip='d')
    m.box(1.1, 3.6, 12.9, 14.9, 4.0, 13.8, beige, skip='d')
    m.box(1.1, 3.6, 3.1, 2.0, 4.0, 12.9, beige, skip='dns')
    m.box(14.0, 3.6, 3.1, 14.9, 4.0, 12.9, beige, skip='dns')
    # visible glowing green lamp carriage bar sitting on the platen rail
    m.box(2.3, 3.62, 7.2, 13.7, 3.88, 7.9, M('lamp'), skip='d', u=F('lamp'))
    # 2 sturdy rear lid hinges
    for hx in (3.0, 11.4):
        m.box(hx, 3.7, 13.1, hx + 1.6, 4.9, 13.9, dark)
    # hinged lid propped slightly ajar (+26 deg -> lifts front UP!) so you see the glowing green lamp & platen clearly!
    with m.rot('x', 26, (8.0, 4.3, 13.4)):
        m.box(1.2, 4.1, 2.3, 14.8, 5.0, 13.7, beige, u=F('lid_top'), d=F('foam'))
        # ergonomic front finger-lift tab on lid
        m.box(6.0, 4.1, 1.9, 10.0, 4.65, 2.3, beige_d, skip='s')
    return {'scanner': m}
