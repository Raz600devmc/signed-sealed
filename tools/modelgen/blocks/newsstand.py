"""Retro Street Press Stand / Newspaper Kiosk (Newsstand) — true 2x2x1 multi-block kiosk!
Spans X: -15.2..15.2 (2 blocks wide), Y: 0.0..31.6 (2 blocks tall), Z: 0.6..14.8 (1 block deep).
Front = north (-Z). NewsstandRenderer draws a large crisp live front page onto the slanted rack!"""
from ssgen.pix import Canvas, C, shade
from ssgen.geo import Mesh, M, F

ATLAS = 'newsstand'
BOUNDS = ((-16, 0, 0), (16, 32, 16))
R = {
    'green':      (0, 0, 64, 64),
    'dark':       (64, 0, 48, 48),
    'steel':      (112, 0, 32, 32),
    'brass':      (144, 0, 32, 32),
    'canopy':     (176, 0, 80, 48),
    'marquee':    (0, 64, 128, 24),
    'base_front': (0, 92, 96, 60),
    'side':       (100, 92, 64, 96),
    'back':       (168, 92, 84, 96),
    'shelf':      (0, 156, 96, 56),
    'coinbox':    (100, 192, 48, 44),
    'stack_edge': (152, 192, 64, 24),
}


def paint():
    c = Canvas(256, 256, '#232830', seed=171)
    # Classic European/Soviet dark forest-green enameled press kiosk metal
    c.enamel(*R['green'], '#244a3a', 171, wear_col='#8ba094')
    c.enamel(*R['dark'], '#272c33', 172, wear_col='#6d7684')
    c.brushed(*R['steel'], 'steel2', 173)
    c.brushed(*R['brass'], 'brass2', 174)

    # ---- STRIPED PRESS AWNING CANOPY (80x48)
    x, y, w, h = R['canopy']
    for sx in range(0, w, 10):
        col = '#b82824' if (sx // 10) % 2 == 0 else '#ece2cc'
        c.rect(x + sx, y, min(10, w - sx), h, col)
        c.noise(x + sx, y, min(10, w - sx), h, 0.04, 175 + sx)
    c.bevel(x, y, w, h, '#ffffff', '#1a1a1a')
    c.hline(x, y + h - 3, w, '#7a1916')

    # ---- TOP MARQUEE SIGNBOARD: "PRESS · DAILY" (128x24)
    x, y, w, h = R['marquee']
    c.enamel(x, y, w, h, '#1c3b2e', 176, wear_col='#7b9688')
    c.bevel(x, y, w, h, '#3a6e58', '#0e2119')
    c.panel(x + 4, y + 3, w - 8, h - 6, '#f0e6d0', edge='brass2')
    c.rect(x + 6, y + 5, 22, h - 10, '#b82824')
    c.text_c(x + 17, y + 9, 'NEWS', 'paper3')
    c.text(x + 33, y + 9, 'DAILY PRESS', '#1c2420')
    c.rivet(x + 2, y + 2, 'brass3'); c.rivet(x + w - 4, y + 2, 'brass3')

    # ---- LOWER CABINET FRONT WITH COIN BOX & MAGAZINE STORAGE (96x60)
    x, y, w, h = R['base_front']
    c.enamel(x, y, w, h, '#244a3a', 177, wear_col='#89a094')
    c.bevel(x, y, w, h, '#3d735c', '#12261e')
    c.inset_panel(x + 6, y + 6, 52, 46, '#1b382c', edge='#0f2119')
    c.text_c(x + 32, y + 14, 'FRESH', 'yellow')
    c.text_c(x + 32, y + 25, 'ISSUES', 'paper2')
    c.hline(x + 12, y + 36, 40, 'brass2')
    c.text_c(x + 32, y + 40, '24H', 'paper2')
    # Right lockable coin vault door
    c.panel(x + 62, y + 8, 28, 42, '#2d333d', edge='#13161c')
    c.text_c(x + 76, y + 12, 'PAY', 'yellow')
    c.panel(x + 69, y + 21, 14, 10, 'steel2', edge='#111419')
    c.vline(x + 76, y + 23, 6, '#0a0c10')
    c.disc(x + 76, y + 40, 3.0, 'brass3'); c.ring(x + 76, y + 40, 3.2, 'brass0')

    # ---- SIDE PANEL (64x96)
    x, y, w, h = R['side']
    c.enamel(x, y, w, h, '#1f4234', 178, wear_col='#80988c')
    c.bevel(x, y, w, h, '#386b56', '#10241c')
    c.rect(x + 3, y + 14, w - 6, 4, 'brass2')
    c.inset_panel(x + 8, y + 24, w - 16, 44, '#183328', edge='#0e1f18')
    c.text_c(x + w // 2, y + 42, 'PRESS', 'paper2')
    c.rect(x + 2, y + h - 6, w - 4, 5, '#22262c')

    # ---- BACK PANEL (84x96)
    x, y, w, h = R['back']
    c.enamel(x, y, w, h, '#1c3b2e', 179, wear_col='#7c9286')
    c.bevel(x, y, w, h, '#356350', '#0e2019')
    c.outline(x + 6, y + 6, w - 12, h - 14, '#142b22')
    c.panel(x + 20, y + 36, 44, 16, 'steel2', edge='#12161c')
    c.text_c(x + 42, y + 39, 'KIOSK', '#1a2024')
    c.text_c(x + 42, y + 46, 'PRESS-1', '#244a3a')
    for bx in (x + 4, x + w - 8):
        for by in (y + 4, y + h - 8):
            c.bolt(bx, by, 'steel1')

    # ---- DISPLAY SHELF BACKDROP (96x56)
    x, y, w, h = R['shelf']
    c.enamel(x, y, w, h, '#1c362b', 180)
    c.bevel(x, y, w, h, '#11211b', '#386854')
    c.outline(x + 6, y + 6, w - 12, h - 12, 'brass2')
    c.text_c(x + w // 2, y + h // 2 - 3, 'NO ISSUE', '#6e8c7e')

    # ---- STACKED NEWSPAPER PAPER EDGES (64x24)
    x, y, w, h = R['stack_edge']
    c.rect(x, y, w, h, '#e8e0cc')
    for ly in range(y + 1, y + h, 2):
        c.hline(x, ly, w, '#c4bba6')
    c.bevel(x, y, w, h, '#f6f1e4', '#9c9482')

    # ---- COIN BOX SIDE DETAIL
    x, y, w, h = R['coinbox']
    c.enamel(x, y, w, h, '#2c323b', 181)
    c.bevel(x, y, w, h, '#4d5664', '#14171d')
    return c


def build():
    m = Mesh('newsstand', ATLAS, R)
    green, dark, steel, brass = M('green'), M('dark'), M('steel'), M('brass')

    # Heavy recessed steel plinth base across full 2-block width (y=0..1.6)
    m.box(-14.6, 0.0, 2.6, 14.6, 1.6, 14.4, dark, skip='du')

    # Lower forest-green kiosk cabinet with storage & right-hand coin vault (y=1.6..11.8)
    m.box(-15.0, 1.6, 2.6, 15.0, 11.8, 14.6, green,
          n=F('base_front'), s=F('back'), e=F('side', fu=True), w=F('side'))
    # Counter ledge with brass front molding (y=11.4..12.2)
    m.box(-15.2, 11.4, 2.0, 15.2, 12.2, 14.8, brass)

    # Full-height showcase backboard & side cheek walls (y=12.2..26.6)
    m.box(-15.0, 12.2, 12.2, 15.0, 26.6, 14.6, green, n=F('shelf'), s=F('back'), e=F('side', fu=True), w=F('side'))
    m.box(-15.0, 12.2, 3.2, -13.4, 26.6, 12.2, green, skip='s', w=F('side'))
    m.box(13.4, 12.2, 3.2, 15.0, 26.6, 12.2, green, skip='s', e=F('side', fu=True))
    # Brass showcase side trim pillars
    m.box(-15.1, 12.2, 2.9, -13.6, 26.6, 3.4, brass)
    m.box(13.6, 12.2, 2.9, 15.1, 26.6, 3.4, brass)

    # Wide slanted newspaper display rack (tilted cleanly so big live newspapers face buyers!)
    with m.rot('x', -24, (0.0, 12.8, 7.6)):
        m.box(-13.4, 12.2, 4.0, 13.4, 13.0, 12.8, dark)
        # Left & Center wide newspaper stacks (live front page renders right on top of left/center stack!)
        m.box(-3.6, 13.0, 4.8, 12.4, 14.4, 12.0, M('stack_edge'))
        # Right secondary magazine/edition stack
        m.box(-12.4, 13.0, 4.8, -4.8, 14.2, 11.6, M('stack_edge'))
        # Brushed brass front retaining rail bar holding newspapers
        m.box(-13.2, 13.0, 3.9, 13.2, 14.5, 4.5, brass)

    # Upper secondary leaflet shelf on upper backboard (y=21.8..22.6)
    m.box(-13.4, 21.8, 9.2, 13.4, 22.5, 12.2, dark)
    m.box(-13.2, 22.5, 9.2, 13.2, 23.3, 9.6, brass)

    # Grand overhead marquee signboard: "NEWS · DAILY PRESS" (y=26.6..30.6)
    m.box(-15.2, 26.6, 2.2, 15.2, 30.6, 14.8, green, n=F('marquee'), s=F('back'))

    # Striped red & cream sloped awning canopy hood protruding over the front (y=28.2..31.5, z=0.4..7.2)
    with m.rot('x', 18, (0.0, 29.8, 3.2)):
        m.box(-15.4, 28.8, 0.5, 15.4, 30.0, 6.8, M('canopy'), u=F('canopy'), n=F('canopy'))
    return {'newsstand': m}
