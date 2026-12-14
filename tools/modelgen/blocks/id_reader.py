"""Wall-Mounted Checkpoint ID & Passport Reader (idle / ok / deny).
Hitbox (px): 4.0..12.0, 2.0..14.0, 12.0..16.0 (back mounted at z=16, front faces -Z)."""
from ssgen.pix import Canvas, C, shade, mix
from ssgen.geo import Mesh, M, F

ATLAS = 'id_reader'
R = {
    'gunmetal': (0, 0, 64, 64),
    'dark': (64, 0, 32, 32),
    'steel': (96, 0, 32, 32),
    'backplate': (128, 0, 56, 76),
    'side': (192, 0, 24, 72),
    'front_body': (0, 64, 52, 78),
    'nfc_pad': (56, 64, 44, 34),
    'keypad': (56, 102, 44, 38),
    'bar_wait': (0, 148, 48, 12),
    'bar_ok': (52, 148, 48, 12),
    'bar_deny': (104, 148, 48, 12),
    'scr_wait': (0, 164, 48, 22),
    'scr_ok': (52, 164, 48, 22),
    'scr_deny': (104, 164, 48, 22),
    'slot_trim': (156, 148, 48, 12),
    'hazard': (156, 164, 48, 12),
}


def draw_status_bar(c, reg, col_hi, col_mid, col_edge):
    x, y, w, h = reg
    c.rect(x, y, w, h, col_edge)
    c.rect(x + 1, y + 1, w - 2, h - 2, col_mid)
    c.rect(x + 3, y + 3, w - 6, h - 6, col_hi)
    # subtle diffuser vertical ribs
    for xx in range(x + 4, x + w - 4, 4):
        c.vline(xx, y + 2, h - 4, mix(col_mid, col_hi, 0.5))
    c.hline(x + 3, y + 4, w - 6, mix(col_hi, '#ffffff', 0.45))


def draw_status_screen(c, reg, bg, fg, label, icon):
    x, y, w, h = reg
    c.rect(x, y, w, h, '#0e1116'); c.outline(x, y, w, h, 'steel0')
    c.rect(x + 2, y + 2, w - 4, h - 4, bg)
    # icon on left
    ix, iy = x + 5, y + 5
    if icon == 'wait':
        c.outline(ix, iy + 1, 9, 9, fg)
        c.hline(ix + 2, iy + 5, 5, fg); c.vline(ix + 4, iy + 3, 5, fg)
    elif icon == 'ok':
        # bold checkmark
        c.line(ix, iy + 6, ix + 3, iy + 9, fg); c.line(ix, iy + 7, ix + 3, iy + 10, fg)
        c.line(ix + 3, iy + 9, ix + 9, iy + 2, fg); c.line(ix + 3, iy + 10, ix + 9, iy + 3, fg)
    else:
        # bold X cross
        for d in range(9):
            c.rect(ix + d, iy + 1 + d, 2, 2, fg)
            c.rect(ix + 8 - d, iy + 1 + d, 2, 2, fg)
    c.text(x + 19, y + 8, label, fg)
    for yy in range(y + 2, y + h - 2, 2):
        c.tint(x + 2, yy, w - 4, 1, 0.9)


def paint():
    c = Canvas(256, 256, '#282c34', seed=61)
    c.enamel(*R['gunmetal'], '#2f353f', 61, wear_col='#7e8794')
    c.rect(*R['dark'], '#171a20'); c.noise(*R['dark'], 0.05, 62)
    c.brushed(*R['steel'], 'steel2', 63)

    # backplate with 4 hex bolts & yellow-black caution trim
    x, y, w, h = R['backplate']
    c.enamel(x, y, w, h, '#242932', 64, wear_col='#6c7482')
    c.bevel(x, y, w, h, '#464d5b', '#12151a')
    for bx in (x + 2, x + w - 6):
        for by in (y + 2, y + h - 6):
            c.bolt(bx, by, 'steel2')

    # side housing with swipe channel groove & vents
    x, y, w, h = R['side']
    c.enamel(x, y, w, h, '#353c48', 65)
    c.bevel(x, y, w, h, '#525b6a', '#1b1f26')
    c.vents(x + 5, y + 44, w - 10, 18, 5, True, '#13161b', C('#353c48'))
    c.screw(x + 4, y + 4, 'steel1'); c.screw(x + 4, y + h - 7, 'steel1')

    # front housing face (behind the protruding status bar, screen, NFC pad, slot, keypad)
    x, y, w, h = R['front_body']
    c.enamel(x, y, w, h, '#363d49', 66, wear_col='#8690a0')
    c.bevel(x, y, w, h, '#5a6374', '#1a1e25')
    c.rivet(x + 2, y + 2, 'steel2'); c.rivet(x + w - 4, y + 2, 'steel2')
    c.rivet(x + 2, y + h - 4, 'steel2'); c.rivet(x + w - 4, y + h - 4, 'steel2')

    # NFC contactless card/passport scan pad (44x34)
    x, y, w, h = R['nfc_pad']
    c.rect(x, y, w, h, '#1b2029'); c.bevel(x, y, w, h, '#3f4756', '#0d1015')
    c.outline(x + 2, y + 2, w - 4, h - 4, '#2d3543')
    # passport/ID card pictogram on left
    c.rect(x + 6, y + 9, 13, 16, '#2a4d84'); c.outline(x + 6, y + 9, 13, 16, '#8fb8f0')
    c.disc(x + 12.5, y + 15, 2.6, '#ffbb2b')
    c.hline(x + 8, y + 21, 9, '#8fb8f0')
    # contactless RFID wave arcs on right!
    cx, cy = x + 23, y + 17
    c.disc(cx, cy, 1.5, 'cyan')
    for rad in (4.5, 8.0, 11.5):
        for deg in range(-50, 51, 5):
            import math
            px = int(round(cx + rad * math.cos(math.radians(deg))))
            py = int(round(cy + rad * math.sin(math.radians(deg))))
            c.px(px, py, 'cyan' if rad < 10 else '#7ee8ff')
    c.text(x + 7, y + 27, 'ID / NFC', '#7a8a9e', sp=0)

    # tactile 3x4 PIN keypad (44x38)
    x, y, w, h = R['keypad']
    c.inset_panel(x, y, w, h, '#222730', edge='#12151a')
    labels = ['1', '2', '3', '4', '5', '6', '7', '8', '9', 'X', '0', 'O']
    for r in range(4):
        for col in range(3):
            kx = x + 4 + col * 13
            ky = y + 3 + r * 8
            ch = labels[r * 3 + col]
            bg = '#b82424' if ch == 'X' else ('#289642' if ch == 'O' else '#4c5464')
            c.panel(kx, ky, 10, 7, bg, edge='#14171d')
            c.text(kx + 3, ky + 1, ch, 'white')

    # 3 glowing status light bars + 3 OLED status screens
    draw_status_bar(c, R['bar_wait'], '#ffe48a', '#ffa818', '#7a4806')
    draw_status_bar(c, R['bar_ok'], '#a2ffaa', '#26e04c', '#0e581e')
    draw_status_bar(c, R['bar_deny'], '#ff988a', '#f22424', '#680c0c')

    draw_status_screen(c, R['scr_wait'], '#2a1d08', '#ffbb2b', 'SCAN', 'wait')
    draw_status_screen(c, R['scr_ok'], '#0c2a14', '#48ff70', 'PASS', 'ok')
    draw_status_screen(c, R['scr_deny'], '#300c0c', '#ff4440', 'DENY', 'deny')

    # card/passport slot metallic lip
    x, y, w, h = R['slot_trim']
    c.brushed(x, y, w, h, 'steel2', 67); c.bevel(x, y, w, h, 'steel4', 'slate4')
    c.rect(x + 4, y + 4, w - 8, 4, '#0c0e12')
    c.hline(x + 4, y + 8, w - 8, 'steel4')

    c.hazard(*R['hazard'], 'yellow', 'black', period=6)
    return c


def _make_variant(name, bar_reg, scr_reg):
    m = Mesh(name, ATLAS, R)
    gun, dark, steel = M('gunmetal'), M('dark'), M('steel')
    # wall mounting backplate flush against wall at z = 16.0 (keep 's' face so item/floating views are watertight!)
    m.box(4.0, 2.0, 15.1, 12.0, 14.0, 16.0, dark, n=F('backplate'), s=dark)
    # bottom cable conduit stub
    m.box(7.3, 1.85, 14.6, 8.7, 2.3, 15.4, steel)
    # main armored reader body (chamfered corners along Z)
    m.cbox(4.4, 2.4, 12.8, 11.6, 13.6, 15.1, 0.35, 'z', gun, cap0=F('front_body'), cap1=dark)
    # side textured detail strips
    m.box(4.35, 3.0, 13.1, 4.42, 13.0, 14.9, M('side'), skip='e', w=F('side'))
    m.box(11.58, 3.0, 13.1, 11.65, 13.0, 14.9, M('side'), skip='w', e=F('side', fu=True))
    # top bright glowing status light bar (sticks out slightly with bevel so it reads from side angles too!)
    m.box(4.8, 12.3, 12.35, 11.2, 13.3, 12.85, M(bar_reg), skip='s',
          n=F(bar_reg), u=F(bar_reg), e=F(bar_reg), w=F(bar_reg))
    # OLED status screen right below status bar
    m.box(4.9, 10.2, 12.55, 11.1, 12.0, 12.85, dark, skip='s', n=F(scr_reg))
    # contactless NFC/passport scanner pad (slightly angled upward for ergonomic scanning!)
    p = [(4.9, 6.7, 12.3), (11.1, 6.7, 12.3), (4.9, 9.9, 12.55), (11.1, 9.9, 12.55),
         (4.9, 6.7, 12.85), (11.1, 6.7, 12.85), (4.9, 9.9, 12.85), (11.1, 9.9, 12.85)]
    m.hexa(p, dark, skip='s', n=F('nfc_pad'))
    # horizontal magnetic/passport insertion slot lip
    m.box(4.8, 5.75, 12.25, 11.2, 6.55, 12.85, steel, skip='s', n=F('slot_trim'))
    # 3x4 PIN keypad recessed pad at bottom
    m.box(5.0, 2.85, 12.55, 11.0, 5.55, 12.85, dark, skip='s', n=F('keypad'))
    # subtle hazard warning collar on top rim
    m.box(4.8, 13.55, 13.1, 11.2, 13.75, 14.7, M('hazard'), skip='d', u=F('hazard'))
    return m


def build():
    return {
        'id_reader': _make_variant('id_reader', 'bar_wait', 'scr_wait'),
        'id_reader_ok': _make_variant('id_reader_ok', 'bar_ok', 'scr_ok'),
        'id_reader_deny': _make_variant('id_reader_deny', 'bar_deny', 'scr_deny'),
    }
