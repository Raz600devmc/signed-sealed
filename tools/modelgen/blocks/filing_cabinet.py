"""Industrial 4-Drawer Steel Office Filing Cabinet.
Hitbox (px): 1.0..15.0, 0.0..16.0, 1.0..15.0. Front = north (-Z)."""
from ssgen.pix import Canvas, C, shade, mix
from ssgen.geo import Mesh, M, F

ATLAS = 'filing_cabinet'
R = {
    'steel_olive': (0, 0, 64, 64),
    'steel_dark': (64, 0, 48, 48),
    'chrome': (112, 0, 32, 32),
    'brass': (144, 0, 32, 32),
    'top': (176, 0, 80, 80),
    'side': (0, 64, 80, 96),
    'back': (84, 64, 80, 96),
    'drawer_0': (0, 164, 80, 22),
    'drawer_1': (84, 164, 80, 22),
    'drawer_2': (0, 190, 80, 22),
    'drawer_3': (84, 190, 80, 22),
    'header_lock': (168, 84, 80, 12),
    'gap_dark': (168, 100, 32, 32),
}


def draw_drawer(c, reg, lbl, seed):
    x, y, w, h = reg
    # industrial grey-olive enameled steel drawer front (matching retro government office palette)
    c.enamel(x, y, w, h, '#5b6563', seed, wear_col='#9ba5a3')
    c.bevel(x, y, w, h, '#7d8886', '#333a38')
    # inner stamped bevel border
    c.outline(x + 2, y + 2, w - 4, h - 4, '#444d4b')
    # centered metallic/brass index label frame at upper-center
    lx, ly, lw, lh = x + 26, y + 3, 28, 9
    c.panel(lx, ly, lw, lh, 'brass2', edge='#282b2a')
    c.rect(lx + 3, ly + 2, lw - 6, lh - 4, 'paper3')
    c.text_c(lx + lw // 2, ly + 2, lbl, '#202428')
    c.rivet(lx + 1, ly + 4, 'brass4'); c.rivet(lx + lw - 3, ly + 4, 'brass4')
    # recessed shadow seat for the 3D D-pull handle below label
    c.inset_panel(x + 27, y + 13, 26, 6, '#39403e', edge='#242928')
    # thumb release latch button on right side of handle
    c.panel(x + 56, y + 14, 6, 4, 'steel3', edge='#242928')


def paint():
    c = Canvas(256, 256, '#282c34', seed=91)
    c.enamel(*R['steel_olive'], '#525c5a', 91, wear_col='#929c9a')
    c.enamel(*R['steel_dark'], '#2c3234', 92, wear_col='#6d7578')
    c.brushed(*R['chrome'], 'steel3', 93)
    c.brushed(*R['brass'], 'brass2', 94)
    c.rect(*R['gap_dark'], '#171a1d'); c.noise(*R['gap_dark'], 0.04, 95)

    # ---- TOP PANEL (80x80)
    x, y, w, h = R['top']
    c.enamel(x, y, w, h, '#586260', 96, wear_col='#9ba5a3')
    c.bevel(x, y, w, h, '#7d8886', '#313736')
    c.outline(x + 4, y + 4, w - 8, h - 8, '#46504e')
    # subtle coffee-cup ring stain / office wear mark for character!
    c.ring(x + 54, y + 48, 8.5, '#4c5452', 1.2)

    # ---- SIDE PANEL (80x96): stamped industrial steel cabinet side with stiffening ribs
    x, y, w, h = R['side']
    c.enamel(x, y, w, h, '#4d5755', 97, wear_col='#8d9795')
    c.bevel(x, y, w, h, '#707b79', '#2b3130')
    for yy in (y + 22, y + 46, y + 70):
        c.hline(x + 6, yy, w - 12, '#38403e'); c.hline(x + 6, yy + 1, w - 12, '#687371')
    # recessed base kick-plate at bottom
    c.rect(x + 2, y + h - 6, w - 4, 5, '#252a2c')
    c.rivet(x + 3, y + 3, 'steel2'); c.rivet(x + w - 5, y + 3, 'steel2')

    # ---- BACK PANEL (80x96): stamped X-brace / louvers + asset serial plate
    x, y, w, h = R['back']
    c.enamel(x, y, w, h, '#46504e', 98, wear_col='#858f8d')
    c.bevel(x, y, w, h, '#677270', '#272c2b')
    c.outline(x + 6, y + 6, w - 12, h - 14, '#363e3c')
    c.vents(x + 16, y + 12, 48, 16, 4, True, '#1e2224', C('#46504e'))
    c.panel(x + 22, y + 40, 36, 14, 'steel2', edge='#202426')
    c.text(x + 25, y + 42, 'CAB-4D', '#1e2226'); c.text(x + 25, y + 48, 'STEEL', '#3a4248')
    for bx in (x + 3, x + w - 7):
        for by in (y + 3, y + h - 7):
            c.bolt(bx, by, 'steel1')

    # ---- 4 DRAWER FRONTS WITH A-F / G-M / N-S / T-Z LABELS
    draw_drawer(c, R['drawer_0'], 'A-F', 100)
    draw_drawer(c, R['drawer_1'], 'G-M', 101)
    draw_drawer(c, R['drawer_2'], 'N-S', 102)
    draw_drawer(c, R['drawer_3'], 'T-Z', 103)

    # ---- TOP LOCK RAIL STRIP (80x12): key cylinder at viewer's right (-X -> right side of front tex)
    x, y, w, h = R['header_lock']
    c.enamel(x, y, w, h, '#4d5755', 104)
    c.bevel(x, y, w, h, '#747f7d', '#2c3231')
    # brand strip left
    c.rect(x + 6, y + 3, 24, 6, '#262b2c'); c.text(x + 8, y + 4, 'FILE4', 'brass3')
    # brass barrel lock cylinder on right!
    c.disc(x + 68, y + 6, 4.0, 'brass3'); c.ring(x + 68, y + 6, 4.2, 'brass0')
    c.vline(x + 68, y + 4, 4, '#111316')
    return c


def build():
    m = Mesh('filing_cabinet', ATLAS, R)
    olive, dark, chrome, brass, gap = M('steel_olive'), M('steel_dark'), M('chrome'), M('brass'), M('gap_dark')

    # recessed dark base toe-kick
    m.box(1.2, 0.0, 1.3, 14.8, 0.7, 14.8, dark, skip='du')
    # main cabinet outer steel shell (front recessed to z=1.6 so drawers protrude flush to z=1.05!)
    m.box(1.0, 0.7, 1.55, 15.0, 16.0, 15.0, olive,
          n=gap, s=F('back'), e=F('side', fu=True), w=F('side'), u=F('top'))
    # top lock header bar flush with drawer fronts (y=15.05..16.0, z=1.05..1.55)
    m.box(1.0, 15.05, 1.05, 15.0, 16.0, 1.55, olive, skip='s', n=F('header_lock'))
    # protruding brass lock cylinder at top-right (-X side: x=2.6..3.6)
    m.box(2.7, 15.22, 0.88, 3.5, 15.85, 1.05, brass, skip='s')

    # 4 protruding drawer fronts + 3D brushed-steel D-pull handles (top drawer = A-F, bottom = T-Z)
    drawers = [
        (11.65, 14.85, 'drawer_0'),
        (8.25, 11.45, 'drawer_1'),
        (4.85, 8.05, 'drawer_2'),
        (1.05, 4.65, 'drawer_3'),
    ]
    for y0, y1, reg in drawers:
        m.box(1.25, y0, 1.05, 14.75, y1, 1.55, olive, skip='s', n=F(reg))
        # crisp 3-part D-pull handle centered in X (x=5.6..10.4), lower half of drawer
        hy = y0 + (y1 - y0) * 0.28
        m.box(5.7, hy - 0.25, 0.55, 6.2, hy + 0.25, 1.05, chrome, skip='s')     # right post
        m.box(9.8, hy - 0.25, 0.55, 10.3, hy + 0.25, 1.05, chrome, skip='s')    # left post
        m.box(5.7, hy - 0.25, 0.35, 10.3, hy + 0.25, 0.62, chrome)              # horizontal grip bar
    return {'filing_cabinet': m}
