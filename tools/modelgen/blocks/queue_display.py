"""Wall-Mounted Electronic Queue LED Display Board (Queue Display).
Hitbox (px): 0.5..15.5, 4.0..13.5, 12.5..16.0. Front = north (-Z) (hangs on south wall when facing NORTH).
Note: QueueDisplayRenderer draws live glowing red/amber LED numbers right over the dark screen recess!"""
from ssgen.pix import Canvas, C
from ssgen.geo import Mesh, M, F

ATLAS = 'queue_display'
R = {
    'casing': (0, 0, 64, 64),
    'dark':   (64, 0, 48, 48),
    'steel':  (112, 0, 32, 32),
    'front':  (0, 64, 128, 76),
    'back':   (132, 64, 112, 76),
    'side':   (0, 144, 36, 76),
}


def paint():
    c = Canvas(256, 256, '#232830', seed=205)
    c.enamel(*R['casing'], '#262b34', 205, wear_col='#6d7686')
    c.rect(*R['dark'], '#12151b'); c.noise(*R['dark'], 0.04, 206)
    c.brushed(*R['steel'], 'steel2', 207)

    # ---- FRONT BEZEL & DARK MATRIX LED SCREEN GLASS (128x76)
    x, y, w, h = R['front']
    c.enamel(x, y, w, h, '#282e38', 208, wear_col='#747e90')
    c.bevel(x, y, w, h, '#4d5666', '#13161c')
    # Top header bar: "QUEUE · WINDOW"
    c.rect(x + 4, y + 4, w - 8, 13, '#1d3e6e')
    c.bevel(x + 4, y + 4, w - 8, 13, '#3c6eb2', '#0f223d')
    c.text(x + 9, y + 8, 'QUEUE', 'yellow')
    c.text(x + 76, y + 8, 'WINDOW', 'paper2')
    # Deep recessed tinted LED glass panel (live numbers render right in front of this!)
    c.inset_panel(x + 6, y + 20, w - 12, 48, '#0c1014', edge='#06080b')
    # Faint dot-matrix grid texture inside dark screen glass
    for gy in range(y + 23, y + 66, 4):
        c.hline(x + 9, gy, w - 18, '#131920')
    # Center vertical separator bar between Ticket # and Window #
    c.rect(x + 71, y + 23, 2, 42, '#222a36')
    # Power & chime LEDs on bottom rim
    c.led(x + 12, y + 71, 'green', 2, True, True, C('#282e38'))
    c.text(x + 19, y + 69, 'LED-88', '#8c96a6')
    c.rivet(x + 3, y + 3, 'steel2'); c.rivet(x + w - 5, y + 3, 'steel2')
    c.rivet(x + 3, y + h - 5, 'steel2'); c.rivet(x + w - 5, y + h - 5, 'steel2')

    # ---- BACK MOUNTING PLATE (112x76)
    x, y, w, h = R['back']
    c.enamel(x, y, w, h, '#222730', 209)
    c.bevel(x, y, w, h, '#424a58', '#101318')
    c.vents(x + 16, y + 14, w - 32, 22, 4, True, '#0d1015', C('#222730'))
    for bx in (x + 6, x + w - 10):
        for by in (y + 6, y + h - 10):
            c.bolt(bx, by, 'steel1')

    # ---- SIDE EDGE (36x76)
    x, y, w, h = R['side']
    c.enamel(x, y, w, h, '#242a33', 210)
    c.bevel(x, y, w, h, '#485160', '#12151a')
    c.vents(x + 8, y + 18, w - 16, 40, 5, True, '#0d1015', C('#242a33'))
    return c


def build():
    m = Mesh('queue_display', ATLAS, R)
    casing, steel = M('casing'), M('steel')
    # Wall mounting bracket rails at back (z=15.1..16.0)
    m.box(2.0, 5.2, 15.1, 14.0, 6.2, 16.0, steel, skip='n')
    m.box(2.0, 11.2, 15.1, 14.0, 12.2, 16.0, steel, skip='n')
    # Main wide LED display chassis (x=0.5..15.5, y=4.0..13.5, z=12.6..15.2)
    m.box(0.5, 4.0, 12.6, 15.5, 13.5, 15.2, casing,
          n=F('front'), s=F('back'), e=F('side', fu=True), w=F('side'))
    # Subtle top glare visor shading the LED glass (z=11.9..12.6)
    m.box(0.5, 13.05, 11.9, 15.5, 13.5, 12.6, casing, skip='s')
    return {'queue_display': m}
