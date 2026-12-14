"""Wall-Mounted Industrial Alarm Strobe Beacon & Siren Horn (off & on).
Hitbox (px): 3.5..12.5, 3.0..13.0, 9.5..16.0 (wall back at z=16, front faces -Z)."""
import math
from ssgen.pix import Canvas, C, shade, mix
from ssgen.geo import Mesh, M, F

ATLAS = 'alarm'
R = {
    'dark': (0, 0, 64, 64),
    'steel': (64, 0, 32, 32),
    'red_housing': (96, 0, 48, 48),
    'cage': (64, 32, 32, 32),
    'backplate': (0, 64, 64, 68),
    'dome_off': (68, 64, 64, 48),
    'dome_off_cap': (136, 64, 40, 40),
    'dome_on': (68, 116, 64, 48),
    'dome_on_cap': (136, 116, 40, 40),
    'horn_front': (0, 136, 56, 36),
    'horn_body': (0, 176, 56, 28),
    'hazard': (68, 168, 64, 16),
}


def paint_fresnel(c, reg, cap_reg, lit):
    # Wrapped cylindrical ribbed Fresnel beacon lens (side)
    x, y, w, h = reg
    if lit:
        base, hi, lo, core = '#ff2818', '#ff9452', '#c81010', '#fff0b8'
    else:
        base, hi, lo, core = '#8c1216', '#c62a2a', '#48080a', '#a82222'
    c.rect(x, y, w, h, base)
    # horizontal Fresnel rings + vertical optical flutes
    for xx in range(x, x + w, 4):
        c.vline(xx, y, h, lo)
        c.vline(xx + 1, y, h, base)
        c.vline(xx + 2, y, h, hi)
        if lit:
            c.vline(xx + 2, y + 8, h - 16, core)
        c.vline(xx + 3, y, h, shade(base, 0.85))
    for yy in range(y + 6, y + h - 4, 8):
        c.hline(x, yy, w, lo if not lit else '#e03018')
        c.hline(x, yy + 1, w, hi if not lit else '#ffd88a')
    # bright horizontal reflector band in middle
    if lit:
        for yy in range(y + h // 2 - 6, y + h // 2 + 6):
            k = 1.0 - abs(yy - (y + h // 2)) / 7.0
            for xx in range(x, x + w):
                c.px(xx, yy, mix(c.a[yy, xx], '#ffffff', k * 0.55))
    else:
        # subtle metallic reflector hint through dark ruby glass
        c.tint(x, y + h // 2 - 4, w, 8, 1.18)
    c.hline(x, y, w, lo); c.hline(x, y + h - 1, w, lo)

    # Front circular Fresnel bullseye cap
    cx0, cy0, cw, ch = cap_reg
    cx, cy = cx0 + cw / 2.0, cy0 + ch / 2.0
    c.rect(cx0, cy0, cw, ch, lo)
    for r in range(cw // 2, 0, -1):
        ring_mod = r % 4
        if lit:
            col = core if r < 6 else (hi if ring_mod < 2 else base)
        else:
            col = '#b82828' if r < 5 else (hi if ring_mod == 1 else (lo if ring_mod == 0 else base))
        c.disc(cx, cy, r, col)
    if lit:
        c.disc(cx, cy, 4.5, '#ffffff')
    else:
        # subtle specular glint arc on unlit ruby glass
        c.line(cx0 + 10, cy0 + 9, cx0 + 16, cy0 + 7, '#e87878')
        c.line(cx0 + 9, cy0 + 10, cx0 + 14, cy0 + 8, '#f5b4b4')


def paint():
    c = Canvas(256, 256, '#282c34', seed=141)
    c.enamel(*R['dark'], '#272c35', 141, wear_col='#747d8c')
    c.brushed(*R['steel'], 'steel2', 142)
    c.enamel(*R['red_housing'], '#a82220', 143, wear_col='#d88878')
    c.enamel(*R['cage'], '#38404c', 144, wear_col='#9aa3b0')
    c.hazard(*R['hazard'], 'yellow', 'black', period=6)

    # ---- WALL BACKPLATE (64x68): bolted heavy plate with hazard trim
    x, y, w, h = R['backplate']
    c.enamel(x, y, w, h, '#282d36', 145, wear_col='#798290')
    c.bevel(x, y, w, h, '#4c5563', '#13161b')
    c.hazard(x + 2, y + 2, w - 4, 5, 'yellow', 'black', period=6)
    c.hazard(x + 2, y + h - 7, w - 4, 5, 'yellow', 'black', period=6)
    for bx in (x + 3, x + w - 7):
        for by in (y + 9, y + h - 13):
            c.bolt(bx, by, 'steel2')
    c.outline(x + 8, y + 10, w - 16, h - 20, '#181b21')

    # ---- FRESNEL DOME (OFF & ON)
    paint_fresnel(c, R['dome_off'], R['dome_off_cap'], lit=False)
    paint_fresnel(c, R['dome_on'], R['dome_on_cap'], lit=True)

    # ---- SIREN HORN FRONT GRILLE (56x36)
    x, y, w, h = R['horn_front']
    c.enamel(x, y, w, h, '#2a3039', 146, wear_col='#7c8594')
    c.bevel(x, y, w, h, '#505968', '#14171d')
    # recessed speaker mouth + vertical acoustic fins
    c.inset_panel(x + 5, y + 5, w - 10, h - 12, '#14171c', edge='#0b0d10')
    for sx in range(x + 9, x + w - 9, 4):
        c.vline(sx, y + 7, h - 16, '#3c4452')
    c.disc(x + w / 2, y + 17, 5.5, '#343c48'); c.ring(x + w / 2, y + 17, 6.0, '#5a6374')
    c.disc(x + w / 2, y + 17, 2.5, 'steel2')
    c.text_c(x + w // 2, y + h - 6, 'ALARM', 'yellow')

    # ---- SIREN HORN HOUSING SIDE (56x28)
    x, y, w, h = R['horn_body']
    c.enamel(x, y, w, h, '#343b46', 147, wear_col='#858f9e')
    c.bevel(x, y, w, h, '#586272', '#191d24')
    c.vents(x + 8, y + 6, w - 16, h - 12, 4, True, '#14171d', C('#343b46'))
    return c


def _make_alarm(name, active):
    m = Mesh(name, ATLAS, R)
    dark, steel, red_h, cage = M('dark'), M('steel'), M('red_housing'), M('cage')
    dome_s = M('dome_on' if active else 'dome_off')
    dome_c = F('dome_on_cap' if active else 'dome_off_cap')

    # Bolted steel wall-mounting backplate flush against wall at z = 16.0 (watertight back face!)
    m.box(3.8, 3.3, 14.7, 12.2, 12.7, 16.0, dark, n=F('backplate'), s=dark)
    # Bottom armored cable conduit gland
    m.box(7.35, 2.7, 14.8, 8.65, 3.35, 15.65, steel, skip='u')

    # Lower industrial siren horn speaker housing (flared forward to z=11.0)
    h = [(5.1, 3.9, 11.1), (10.9, 3.9, 11.1), (5.1, 6.9, 11.1), (10.9, 6.9, 11.1),
         (4.5, 3.6, 14.7), (11.5, 3.6, 14.7), (4.5, 7.2, 14.7), (11.5, 7.2, 14.7)]
    m.hexa(h, M('horn_body'), n=F('horn_front'), s=dark)

    # Upper strobe beacon cast base collar (octagonal cylinder projecting toward -Z)
    cx, cy = 8.0, 10.0
    m.cyl(cx, cy, 2.65, 'z', 13.0, 14.7, 8, dark, cap0=dark, cap1=None, wrap=False)
    m.cyl(cx, cy, 2.35, 'z', 12.4, 13.05, 8, red_h, cap0=red_h, cap1=None, wrap=False)

    # Ribbed red Fresnel glass beacon dome (8-sided cylinder + tapered front cap)
    m.cyl(cx, cy, 2.02, 'z', 9.2, 12.45, 8, dome_s, cap0=dome_c, cap1=None, wrap=True)
    # Tapered front Fresnel dome bullseye tip
    m.cyl(cx, cy, 1.48, 'z', 8.55, 9.25, 8, dome_s, cap0=dome_c, cap1=None, wrap=True)

    # Protective industrial wire safety cage around the beacon dome!
    # 1) 4 heavy longitudinal guard bars (top, bottom, left, right) extending from base collar to front guard ring
    r_cage = 2.48
    t = 0.24
    for ang_deg in (0, 90, 180, 270):
        a = math.radians(ang_deg)
        bx = cx + r_cage * math.cos(a)
        by = cy + r_cage * math.sin(a)
        m.box(bx - t, by - t, 8.2, bx + t, by + t, 13.4, cage)
    # 2) Front & middle protective octagonal steel wire rings (built from 8 short bars around perimeter)
    ring_r = 2.52
    for zr in (8.22, 10.65):
        for i in range(8):
            a0 = math.radians(i * 45)
            a1 = math.radians((i + 1) * 45)
            x0, y0 = cx + ring_r * math.cos(a0), cy + ring_r * math.sin(a0)
            x1, y1 = cx + ring_r * math.cos(a1), cy + ring_r * math.sin(a1)
            mx, my = (x0 + x1) * 0.5, (y0 + y1) * 0.5
            seg_len = math.hypot(x1 - x0, y1 - y0) + 0.16
            seg_ang = math.degrees(math.atan2(y1 - y0, x1 - x0))
            with m.rot('z', seg_ang, (mx, my, zr)):
                m.box(mx - seg_len * 0.5, my - 0.18, zr, mx + seg_len * 0.5, my + 0.18, zr + 0.34, cage)
    # 3) Cross-guard bars over very front face (leaves bullseye clearly visible in the 4 quadrants)
    m.box(cx - 2.45, cy - 0.16, 8.15, cx + 2.45, cy + 0.16, 8.42, cage)
    m.box(cx - 0.16, cy - 2.45, 8.15, cx + 0.16, cy + 2.45, 8.42, cage)
    return m


def build():
    return {
        'alarm_off': _make_alarm('alarm_off', False),
        'alarm_on': _make_alarm('alarm_on', True),
    }
