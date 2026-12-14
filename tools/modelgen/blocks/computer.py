"""OfficeOS 98 computer: beige desktop case, bulging CRT, keyboard, mouse + pad.
Hitbox (px): 0.5..15.5, 0..14, 0.5..15.5. Front = north (-Z)."""
from ssgen.pix import Canvas, P, C, shade, mix
from ssgen.geo import Mesh, M, F

ATLAS = 'computer'
R = {
    'beige': (0, 0, 64, 64), 'beige_d': (64, 0, 32, 32), 'dark': (96, 0, 32, 32), 'glass': (64, 32, 16, 16),
    'cable': (80, 32, 16, 16), 'screen': (128, 0, 64, 46), 'pad_side': (96, 32, 32, 16),
    'mon_front': (0, 64, 66, 54), 'kbd': (66, 64, 64, 24), 'mousepad': (66, 90, 20, 24), 'mouse': (88, 90, 10, 14),
    'kbd_side': (100, 90, 28, 8), 'btn': (100, 100, 8, 8), 'mon_vents': (130, 64, 64, 32), 'mon_back': (130, 98, 40, 34),
    'case_front': (0, 128, 78, 21), 'case_side': (80, 128, 48, 21), 'case_back': (0, 152, 78, 21),
    'case_top': (128, 160, 80, 50),
}


def screen(c, x, y, w, h):
    """OfficeOS 98 desktop on a curved CRT."""
    c.rect(x, y, w, h, 'teal')
    c.noise(x, y, w, h, 0.03, 41)
    # desktop icons
    def icon(ix, iy, kind):
        if kind == 'pc':
            c.rect(ix, iy, 7, 5, 'win_grey'); c.rect(ix + 1, iy + 1, 5, 3, '#1060a0'); c.rect(ix + 2, iy + 5, 3, 1, 'win_grey_d')
        elif kind == 'folder':
            c.rect(ix, iy + 1, 7, 5, '#e8c84a'); c.rect(ix, iy, 3, 1, '#e8c84a'); c.hline(ix, iy + 5, 7, '#a88a20')
        elif kind == 'bin':
            c.rect(ix + 1, iy + 1, 5, 5, '#d0d0d0'); c.hline(ix, iy, 7, '#e8e8e8'); c.vline(ix + 3, iy + 2, 3, '#808080')
        elif kind == 'mail':
            c.rect(ix, iy + 1, 7, 5, 'white'); c.line(ix, iy + 1, ix + 3, iy + 3, '#808080'); c.line(ix + 6, iy + 1, ix + 3, iy + 3, '#808080')
        c.hline(ix, iy + 7, 7, 'white')
    for i, k in enumerate(['pc', 'folder', 'mail', 'bin']):
        icon(x + 3, y + 3 + i * 9, k)
    # window
    wx, wy, ww, wh = x + 15, y + 4, w - 19, h - 14
    c.rect(wx, wy, ww, wh, 'win_grey'); c.bevel(wx, wy, ww, wh, 'white', '#404040')
    c.grad_h(wx + 2, wy + 2, ww - 4, 7, 'navy', 'win_blue', 6)
    c.text(wx + 4, wy + 3, 'DOCS', 'white')
    for k in range(3):
        bx = wx + ww - 8 - k * 6 + 1
        c.rect(bx, wy + 3, 5, 5, 'win_grey'); c.bevel(bx, wy + 3, 5, 5, 'white', '#404040')
    c.px(wx + ww - 6, wy + 5, 'black'); c.px(wx + ww - 5, wy + 5, 'black')
    # document area
    c.rect(wx + 3, wy + 11, ww - 6, wh - 14, 'white')
    c.bevel(wx + 3, wy + 11, ww - 6, wh - 14, '#808080', '#e0e0e0')
    for i in range(5):
        ln = ww - 12 - (i * 7) % 13
        c.hline(wx + 5, wy + 14 + i * 3, ln, '#303030' if i == 0 else '#8a8a8a')
    # red APPROVED stamp on the document
    c.outline(wx + ww - 18, wy + wh - 11, 12, 6, '#c82020')
    c.hline(wx + ww - 16, wy + wh - 9, 8, '#c82020'); c.hline(wx + ww - 16, wy + wh - 7, 6, '#c82020')
    # taskbar
    ty = y + h - 7
    c.rect(x, ty, w, 7, 'win_grey'); c.hline(x, ty, w, 'white')
    c.rect(x + 1, ty + 1, 16, 5, 'win_grey'); c.bevel(x + 1, ty + 1, 16, 5, 'white', '#404040')
    for (dx, dy, col) in [(0, 0, '#e03020'), (2, 0, '#30a030'), (0, 2, '#2050d0'), (2, 2, '#f0c020')]:
        c.rect(x + 3 + dx, ty + 1 + dy, 2, 2, col)
    c.text(x + 8, ty + 1, 'GO', 'black')
    c.rect(x + 19, ty + 1, 18, 5, '#d4d4d4'); c.bevel(x + 19, ty + 1, 18, 5, '#404040', 'white')
    c.rect(x + w - 15, ty + 1, 14, 5, 'win_grey'); c.bevel(x + w - 15, ty + 1, 14, 5, '#808080', 'white')
    c.text(x + w - 13, ty + 1, '9:15', 'black', sp=0)
    # CRT: scanlines, vignette, rounded black corners, glare
    for yy in range(y, y + h, 2):
        c.tint(x, yy, w, 1, 0.9)
    for i in range(3):
        c.outline(x + i, y + i, w - 2 * i, h - 2 * i, shade('#0a1414', 1 + i * 0.6))
    for (cx, cy, sx, sy) in [(x, y, 1, 1), (x + w - 1, y, -1, 1), (x, y + h - 1, 1, -1), (x + w - 1, y + h - 1, -1, -1)]:
        for a in range(4):
            for b in range(4 - a):
                c.px(cx + sx * a, cy + sy * b, '#050808')
    for i in range(10):
        c.px(x + 5 + i, y + 4 + i // 3, mix(c.a[y + 4 + i // 3, x + 5 + i], 'white', 0.35))


def paint():
    c = Canvas(256, 256, '#282c34', seed=7)
    x, y, w, h = R['beige']; c.beige_plastic(x, y, w, h, 'beige3', 3)
    x, y, w, h = R['beige_d']; c.beige_plastic(x, y, w, h, 'beige2', 4)
    x, y, w, h = R['dark']; c.rect(x, y, w, h, '#2b2a27'); c.noise(x, y, w, h, 0.05, 5)
    x, y, w, h = R['glass']; c.rect(x, y, w, h, '#101615'); c.noise(x, y, w, h, 0.1, 6)
    x, y, w, h = R['cable']; c.rect(x, y, w, h, '#3a3833'); c.noise(x, y, w, h, 0.06, 7)
    x, y, w, h = R['pad_side']; c.rect(x, y, w, h, '#1a1d24'); c.noise(x, y, w, h, 0.08, 8)
    screen(c, *R['screen'])

    # ---- monitor front bezel (66x54), screen box covers px ~6..60 x 6..44
    x, y, w, h = R['mon_front']
    c.beige_plastic(x, y, w, h, 'beige3', 11)
    c.bevel(x, y, w, h, 'beige5', 'beige1')
    c.rect(x + 4, y + 4, w - 8, 43, 'beige1')  # inner recess shading
    c.rect(x + 5, y + 5, w - 10, 41, '#141a19')
    c.hline(x + 4, y + 47, w - 8, 'beige4')
    # bottom strip: logo + model name, LED, power button seat
    for (dx, dy, col) in [(0, 0, '#d83020'), (3, 0, '#30a040'), (0, 3, '#2a5cc8'), (3, 3, '#e8b820')]:
        c.rect(x + 6 + dx, y + 48 + dy, 2, 2, col)
    c.text(x + 13, y + 48, 'OFFICEOS', 'beige0')
    c.rect(x + 46, y + 49, 5, 3, 'beige1'); c.bevel(x + 46, y + 49, 5, 3, 'beige0', 'beige4')  # contrast knobs
    c.led(x + 53, y + 50, 'green', 2, True, True, C('beige3'))
    c.rect(x + 57, y + 48, 6, 5, 'beige1')

    # ---- monitor tube vents (slanted top) & back cap
    x, y, w, h = R['mon_vents']
    c.beige_plastic(x, y, w, h, 'beige2', 12)
    c.vents(x + 6, y + 4, w - 12, h - 8, 7, True, '#3a3424', C('beige2'))
    x, y, w, h = R['mon_back']
    c.beige_plastic(x, y, w, h, 'beige2', 13)
    c.vents(x + 3, y + 3, w - 6, 12, 4, True, '#3a3424', C('beige2'))
    c.panel(x + 6, y + 17, 28, 13, 'paper2', edge='#8a8576')
    c.text(x + 8, y + 19, 'CRT-14', '#303030'); c.text(x + 8, y + 25, '220V', '#a02020')
    c.bevel(x, y, w, h, 'beige4', 'beige0')

    # ---- keyboard top (64x24): front row at the bottom of the image
    x, y, w, h = R['kbd']
    c.beige_plastic(x, y, w, h, 'beige2', 14)
    c.bevel(x, y, w, h, 'beige4', 'beige0')
    kx0, ky0 = x + 2, y + 3

    def key(kx, ky, kw, col='beige4'):
        c.rect(kx, ky, kw, 3, col)
        c.hline(kx, ky + 3, kw, shade(col, 0.62))
        c.px(kx, ky, shade(col, 1.08))
    # function row
    key(kx0, ky0, 3, 'beige1')
    for i in range(12):
        key(kx0 + 5 + i * 3 + (i // 4) * 1, ky0, 2)
    for r in range(4):
        yy = ky0 + 5 + r * 4
        off = [0, 1, 2, 3][r]
        n = [13, 12, 11, 10][r]
        key(kx0, yy, 2 + off, 'beige1')
        for i in range(n):
            key(kx0 + 3 + off + i * 3, yy, 2)
        key(kx0 + 3 + off + n * 3, yy, 41 - (3 + off + n * 3), 'beige1')
    c.rect(kx0 + 10, ky0 + 21 - 1, 0, 0, 'beige4')
    # space bar row (part of row 4): long space bar
    c.rect(kx0 + 9, ky0 + 17, 22, 3, 'beige4'); c.hline(kx0 + 9, ky0 + 20, 22, shade('beige4', 0.62))
    # arrows + numpad
    for r in range(5):
        for i in range(4):
            key(x + 46 + i * 4, ky0 + r * 4, 3, 'beige4' if i < 3 else 'beige1')
    c.led(x + 47, y + 1, 'green', 1, True, False); c.led(x + 51, y + 1, 'green', 1, False, False)
    x, y, w, h = R['kbd_side']; c.beige_plastic(x, y, w, h, 'beige2', 15); c.hline(x, y, w, 'beige4')

    # ---- mouse pad + mouse
    x, y, w, h = R['mousepad']
    c.felt(x, y, w, h, '#24355a', 16)
    c.outline(x, y, w, h, '#151f36')
    c.disc(x + 10, y + 9, 5, '#2f4a7e'); c.text(x + 4, y + 16, 'OS98', '#e8c84a')
    x, y, w, h = R['mouse']
    c.beige_plastic(x, y, w, h, 'beige4', 17)
    c.bevel(x, y, w, h, 'beige5', 'beige1')
    # Buttons at TOP of texture (+Z, toward cable), palm rest at bottom (-Z)
    c.vline(x + 5, y + 1, 6, 'beige0')
    c.hline(x + 1, y + 7, w - 2, 'beige1')
    c.rect(x + 2, y + 8, 6, 4, 'beige3')
    x, y, w, h = R['btn']; c.panel(x, y, w, h, 'beige4', edge='beige0')

    # ---- desktop case front (78x21)
    x, y, w, h = R['case_front']
    c.beige_plastic(x, y, w, h, 'beige3', 18)
    c.hline(x, y, w, 'beige5'); c.hline(x, y + h - 1, w, 'beige0'); c.hline(x, y + h - 2, w, 'beige1')
    # 5.25" bay cover + 3.5" floppy drive
    c.panel(x + 3, y + 3, 28, 6, 'beige2', edge='beige1')
    c.hline(x + 6, y + 6, 22, 'beige1')
    c.panel(x + 3, y + 11, 28, 7, 'beige2', edge='beige1')
    c.rect(x + 7, y + 13, 16, 2, '#121212'); c.hline(x + 7, y + 15, 16, 'beige4')  # floppy slot
    c.rect(x + 25, y + 15, 4, 2, 'beige4'); c.bevel(x + 25, y + 15, 4, 2, 'beige5', 'beige0')  # eject
    c.led(x + 5, y + 16, 'green', 1, True, False)
    # badge
    c.rect(x + 34, y + 3, 18, 8, '#2b2a27'); c.outline(x + 34, y + 3, 18, 8, '#8a8576')
    for (dx, dy, col) in [(0, 0, '#d83020'), (2, 0, '#30a040'), (0, 2, '#2a5cc8'), (2, 2, '#e8b820')]:
        c.rect(x + 36 + dx, y + 5 + dy, 2, 2, col)
    c.text(x + 42, y + 5, '98', 'brass3')
    # turbo 7-segment display
    c.rect(x + 34, y + 13, 12, 6, '#160404'); c.outline(x + 34, y + 13, 12, 6, '#5a5446')
    c.text(x + 36, y + 13, '66', '#ff3020', sp=1)
    # LEDs: power (green) + HDD (amber)
    c.led(x + 50, y + 14, 'green', 2, True, True, C('beige3'))
    c.led(x + 55, y + 14, 'amber', 2, True, True, C('beige3'))
    c.text(x + 54, y + 4, 'P', 'beige0'); c.text(x + 54, y + 9, 'H', 'beige0')
    # power + turbo button seats (geometry buttons sit here)
    c.rect(x + 60, y + 3, 9, 9, 'beige1'); c.outline(x + 60, y + 3, 9, 9, 'beige0')
    c.rect(x + 61, y + 14, 6, 4, 'beige1'); c.outline(x + 61, y + 14, 6, 4, 'beige0')
    c.vents(x + 71, y + 3, 5, 15, 5, False, '#3a3424', C('beige3'))

    # ---- case side / back / top
    x, y, w, h = R['case_side']
    c.beige_plastic(x, y, w, h, 'beige2', 19)
    c.vents(x + 26, y + 4, 18, 13, 5, True, '#3a3424', C('beige2'))
    c.screw(x + 2, y + 2, 'beige1'); c.screw(x + 2, y + h - 5, 'beige1')
    c.hline(x, y, w, 'beige4'); c.hline(x, y + h - 1, w, 'beige0')
    x, y, w, h = R['case_back']
    c.rect(x, y, w, h, '#5c5e5c'); c.noise(x, y, w, h, 0.05, 20)
    c.disc(x + 11, y + 10, 8, '#2a2b2a'); c.holes(x + 3, y + 2, 17, 17, 3, '#101010')
    c.ring(x + 11, y + 10, 8.5, '#7a7c7a')
    c.rect(x + 24, y + 4, 10, 3, '#3060c0'); c.rect(x + 24, y + 9, 10, 3, '#a03070'); c.rect(x + 37, y + 4, 6, 3, '#30a050')
    for i in range(6):
        c.rect(x + 48 + i * 5, y + 2, 3, 17, '#6e706e'); c.vline(x + 48 + i * 5, y + 2, 17, '#8a8c8a')
    c.screw(x + 1, y + 1, 'steel2'); c.screw(x + w - 4, y + 1, 'steel2')
    x, y, w, h = R['case_top']
    c.beige_plastic(x, y, w, h, 'beige3', 21)
    c.hline(x, y, w, 'beige4')
    return c


def build():
    m = Mesh('computer', ATLAS, R)
    beige, beige_d, dark, glass = M('beige'), M('beige_d'), M('dark'), M('glass')
    # desktop case
    m.box(1.5, 0, 7, 14.5, 3.5, 15, beige, skip='d', n=F('case_front'), s=F('case_back'),
          e=F('case_side', fu=True), w=F('case_side'), u=F('case_top'))
    # case buttons (power + turbo) and floppy slot lip
    m.box(3.05, 1.55, 6.7, 4.45, 2.95, 7, M('btn'), skip='s', n=F('btn'))
    m.box(3.4, 0.55, 6.82, 4.25, 1.12, 7, M('btn'), skip='s', n=F('btn'))
    # monitor swivel foot + neck
    m.box(5.0, 3.5, 8.5, 11.0, 4.2, 13.5, beige_d, skip='d')
    m.box(6.5, 4.2, 9.5, 9.5, 5.0, 12.0, beige_d, skip='du')
    # CRT bezel (chamfered), front face carries the bezel decal
    m.cbox(2.5, 5.0, 6.0, 13.5, 14.0, 9.5, 0.6, 'z', beige, cap0=F('mon_front'), cap1=beige_d)
    # bulging CRT glass (subtle sleek bulge)
    m.box(3.5, 6.5, 5.75, 12.5, 13.1, 6.0, glass, skip='s', n=F('screen'))
    # power button on bezel
    m.box(3.05, 5.25, 5.75, 3.95, 5.95, 6.0, M('btn'), skip='s', n=F('btn'))
    # tapered tube
    zf, zb = 9.5, 14.9
    c = [(3.2, 5.6, zf), (12.8, 5.6, zf), (3.2, 13.4, zf), (12.8, 13.4, zf),
         (5.0, 6.6, zb), (11.0, 6.6, zb), (5.0, 11.8, zb), (11.0, 11.8, zb)]
    m.hexa(c, beige_d, skip='n', u=F('mon_vents'), s=F('mon_back'))
    # keyboard wedge (on viewer's left: +X side = 4.2..14.7)
    yf, yb = 0.55, 1.15
    k = [(4.2, 0, 1.2), (14.7, 0, 1.2), (4.2, yf, 1.2), (14.7, yf, 1.2),
         (4.2, 0, 5.2), (14.7, 0, 5.2), (4.2, yb, 5.2), (14.7, yb, 5.2)]
    m.hexa(k, M('kbd_side'), skip='d', u=F('kbd'))
    # keyboard cable to the case
    m.box(9.2, 0, 5.2, 9.5, 0.3, 7.0, M('cable'), skip='dns')
    # mouse pad, mouse, cable (on viewer's right: -X side = 0.8..3.7)
    m.box(0.8, 0, 1.0, 3.7, 0.15, 4.8, M('pad_side'), skip='d', u=F('mousepad'))
    m.cbox(1.5, 0.15, 1.9, 3.0, 0.85, 4.1, 0.45, 'y', M('beige'), cap1=F('mouse'))
    m.box(2.15, 0.15, 4.1, 2.35, 0.35, 7.0, M('cable'), skip='dns')
    return {'computer': m}
