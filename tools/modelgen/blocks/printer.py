"""90s Office Laser/Matrix Printer.
Hitbox (px): 1.0..15.0, 0.0..9.0, 2.0..14.0. Front = north (-Z)."""
from ssgen.pix import Canvas, C, shade, mix
from ssgen.geo import Mesh, M, F

ATLAS = 'printer'
R = {
    'beige': (0, 0, 64, 64),
    'beige_d': (64, 0, 32, 32),
    'dark': (96, 0, 32, 32),
    'steel': (64, 32, 32, 32),
    'paper_edge': (96, 32, 32, 32),
    'front': (0, 64, 84, 36),
    'top': (88, 64, 84, 56),
    'side': (0, 104, 64, 36),
    'back': (0, 144, 84, 36),
    'ctrl': (88, 124, 52, 26),
    'printed': (144, 124, 48, 42),
    'sheet_in': (196, 124, 48, 42),
    'tray_top': (88, 154, 52, 24),
    'slot_in': (176, 0, 64, 24),
}


def paint():
    c = Canvas(256, 256, '#282c34', seed=21)
    c.beige_plastic(*R['beige'], 'beige3', 21)
    c.beige_plastic(*R['beige_d'], 'beige2', 22)
    c.rect(*R['dark'], '#252930'); c.noise(*R['dark'], 0.05, 23)
    c.brushed(*R['steel'], 'steel1', 24)

    # paper stack edge (crisp horizontal sheet lines)
    x, y, w, h = R['paper_edge']
    c.rect(x, y, w, h, 'paper2')
    for yy in range(y, y + h, 2):
        c.hline(x, yy, w, 'paper0' if (yy % 4 == 0) else 'paper1')
    c.noise(x, y, w, h, 0.02, 25)

    # input slot cavity
    x, y, w, h = R['slot_in']
    c.rect(x, y, w, h, '#171a1f'); c.bevel(x, y, w, h, '#0b0d10', '#3d424b')
    for xx in range(x + 8, x + w - 8, 10):
        c.rect(xx, y + 6, 4, h - 12, '#3a404a')  # rubber feed rollers

    # ---- FRONT FACE (84x36): paper output slot + paper cassette drawer + badge
    x, y, w, h = R['front']
    c.beige_plastic(x, y, w, h, 'beige3', 26)
    c.bevel(x, y, w, h, 'beige5', 'beige0')
    # top dark exit mouth (left-center)
    c.rect(x + 6, y + 4, 52, 9, '#171a1f')
    c.bevel(x + 6, y + 4, 52, 9, '#0a0c0e', 'beige4')
    for rx in range(x + 12, x + 54, 11):
        c.rect(rx, y + 6, 4, 4, '#484e58')  # exit pinch rollers
    # badge on right side
    c.rect(x + 62, y + 5, 17, 7, '#22262d'); c.outline(x + 62, y + 5, 17, 7, 'beige1')
    c.text(x + 64, y + 6, 'LP4', 'brass3')
    # lower paper cassette drawer
    c.panel(x + 6, y + 17, 72, 15, 'beige2', edge='beige0')
    c.inset_panel(x + 28, y + 21, 28, 7, 'beige1', edge='beige0')  # handle recess
    c.rect(x + 11, y + 22, 8, 5, 'paper3'); c.outline(x + 11, y + 22, 8, 5, 'beige0')  # A4 size window
    c.text(x + 12, y + 22, 'A4', '#22262d')
    # power switch on bottom right
    c.rect(x + 64, y + 21, 9, 7, '#252930'); c.rect(x + 66, y + 23, 5, 3, '#c82020')

    # ---- TOP DECK (84x56): hinged service lid + paper guide markings
    x, y, w, h = R['top']
    c.beige_plastic(x, y, w, h, 'beige3', 27)
    c.bevel(x, y, w, h, 'beige5', 'beige1')
    # rear paper slot trim
    c.rect(x + 10, y + 4, 56, 10, '#181b20'); c.outline(x + 10, y + 4, 56, 10, 'beige0')
    # recessed top maintenance lid
    c.outline(x + 6, y + 18, 58, 30, 'beige0'); c.bevel(x + 7, y + 19, 56, 28, 'beige4', 'beige1')
    c.vents(x + 10, y + 22, 50, 12, 4, True, '#4c4635', C('beige3'))
    # subtle warning strip on lid
    c.rect(x + 12, y + 39, 18, 5, 'yellow'); c.outline(x + 12, y + 39, 18, 5, 'black')
    c.text(x + 14, y + 39, 'HOT', 'black')
    c.text(x + 34, y + 39, '220C', 'beige0')
    # side recess where angled control console mounts (right = -X -> right side of top tex)
    c.rect(x + 66, y + 20, 16, 32, 'beige2')

    # ---- SIDE (64x36): cooling vents + cassette side seam + grip
    x, y, w, h = R['side']
    c.beige_plastic(x, y, w, h, 'beige2', 28)
    c.bevel(x, y, w, h, 'beige4', 'beige0')
    c.vents(x + 8, y + 6, 30, 18, 6, True, '#3a3424', C('beige2'))
    c.inset_panel(x + 44, y + 10, 13, 10, 'beige1', edge='beige0')  # lift handhold
    c.hline(x + 2, y + 28, w - 4, 'beige0')
    c.screw(x + 3, y + 3, 'beige1'); c.screw(x + w - 6, y + 3, 'beige1')
    c.screw(x + 3, y + h - 6, 'beige1'); c.screw(x + w - 6, y + h - 6, 'beige1')

    # ---- BACK (84x36): parallel port, power socket, fan vent, serial sticker
    x, y, w, h = R['back']
    c.beige_plastic(x, y, w, h, 'beige2', 29)
    c.bevel(x, y, w, h, 'beige4', 'beige0')
    c.rect(x + 6, y + 5, 26, 26, '#363b44'); c.outline(x + 6, y + 5, 26, 26, '#181b20')
    c.holes(x + 8, y + 7, 22, 22, 3, '#101216')  # exhaust fan grille
    # parallel centronics port + IEC power socket
    c.rect(x + 38, y + 16, 16, 7, '#2a2e36'); c.outline(x + 38, y + 16, 16, 7, 'steel2')
    c.rect(x + 40, y + 18, 12, 3, '#101216')
    c.rect(x + 58, y + 14, 14, 10, '#181b20'); c.outline(x + 58, y + 14, 14, 10, 'steel0')
    c.rect(x + 61, y + 17, 2, 4, 'steel2'); c.rect(x + 65, y + 16, 2, 4, 'steel2'); c.rect(x + 69, y + 17, 2, 4, 'steel2')
    c.panel(x + 38, y + 5, 34, 8, 'paper2', edge='beige0')
    c.text(x + 40, y + 6, 'SER 98-04', '#2b2b2b')

    # ---- ANGLED CONTROL PANEL (52x26): green backlit LCD + LEDs + buttons
    x, y, w, h = R['ctrl']
    c.rect(x, y, w, h, '#30353e'); c.bevel(x, y, w, h, '#525966', '#15181d')
    # backlit monochrome green LCD
    c.rect(x + 3, y + 3, 30, 10, '#182418'); c.outline(x + 3, y + 3, 30, 10, '#101418')
    c.rect(x + 4, y + 4, 28, 8, '#6ca852'); c.noise(x + 4, y + 4, 28, 8, 0.04, 30)
    c.text(x + 6, y + 5, 'READY', '#132a10')
    # status LEDs
    c.led(x + 37, y + 4, 'green', 2, True, True, C('#30353e'))
    c.led(x + 42, y + 4, 'amber', 2, True, True, C('#30353e'))
    c.led(x + 47, y + 4, 'red', 2, False, False, C('#30353e'))
    c.text(x + 36, y + 8, 'ON', 'steel3')
    # 4 tactile membrane buttons
    btn_cols = [('green', 'PR'), ('blue', 'FD'), ('beige2', 'MN'), ('red', 'ST')]
    for i, (bc, lbl) in enumerate(btn_cols):
        bx = x + 3 + i * 12
        c.panel(bx, y + 15, 10, 8, bc, edge='#15181d')
        c.text(bx + 2, y + 16, lbl[0], 'white' if bc != 'beige2' else '#222')

    # ---- PRINTED DOCUMENT STICKING OUT (48x42)
    x, y, w, h = R['printed']
    c.paper(x, y, w, h, 'paper3', lines=None, seed=31)
    c.outline(x, y, w, h, 'paper0')
    # header rule + bold title + text rows + official red stamp
    c.rect(x + 4, y + 4, w - 8, 3, '#2b3240')
    for i in range(6):
        ln = w - 10 - (i * 5) % 14
        c.hline(x + 4, y + 10 + i * 4, ln, '#555c68')
        c.hline(x + 4, y + 11 + i * 4, max(4, ln - 6), '#8b929e')
    # red official circular/rectangular stamp at bottom-right
    c.outline(x + 26, y + 30, 16, 8, '#c62020')
    c.hline(x + 28, y + 32, 12, '#c62020'); c.hline(x + 28, y + 35, 10, '#c62020')
    # signature scribble bottom-left
    c.line(x + 5, y + 35, x + 11, y + 32, '#1f458a'); c.line(x + 11, y + 32, x + 18, y + 36, '#1f458a')

    # ---- BLANK PAPER STACK IN INPUT TRAY (48x42)
    x, y, w, h = R['sheet_in']
    c.paper(x, y, w, h, 'paper3', lines=None, seed=32)
    c.outline(x, y, w, h, 'paper0')
    c.hline(x + 1, y + 1, w - 2, 'white')

    # ---- OUTPUT CATCH TRAY
    x, y, w, h = R['tray_top']
    c.beige_plastic(x, y, w, h, 'beige2', 33)
    c.bevel(x, y, w, h, 'beige4', 'beige0')
    for xx in range(x + 6, x + w - 4, 8):
        c.vline(xx, y + 2, h - 4, 'beige1')  # paper guide ribs

    return c


def build():
    m = Mesh('printer', ATLAS, R)
    beige, beige_d, dark, steel = M('beige'), M('beige_d'), M('dark'), M('steel')
    # rubber feet
    for fx in (1.6, 12.8):
        for fz in (3.0, 12.2):
            m.box(fx, 0.0, fz, fx + 1.6, 0.45, fz + 1.4, dark, skip='u')
    # main lower/mid body (chamfered along Z slightly via crisp stepped top hood)
    m.box(1.2, 0.45, 2.8, 14.8, 6.2, 13.8, beige,
          n=F('front'), s=F('back'), e=F('side', fu=True), w=F('side'), u=F('top'))
    # upper printer hood (inset slightly for 90s stepped silhouette)
    m.cbox(1.6, 6.2, 4.2, 14.4, 8.2, 13.4, 0.4, 'x', beige, cap0=beige_d, cap1=beige_d)
    # top lid detail plate flush over upper hood
    m.box(2.0, 8.15, 4.6, 14.0, 8.35, 13.0, beige, skip='d', u=F('top'))
    # angled control console on front-right (-X side: x=1.5..5.6, z=2.8..5.0)
    k = [(1.6, 6.2, 2.85), (5.8, 6.2, 2.85), (1.6, 6.7, 2.85), (5.8, 6.7, 2.85),
         (1.6, 6.2, 5.2), (5.8, 6.2, 5.2), (1.6, 8.35, 5.2), (5.8, 8.35, 5.2)]
    m.hexa(k, dark, skip='d', u=F('ctrl'))
    # rear tilted paper input guide tray + paper stack (+20 deg tilts top BACK toward +Z)
    with m.rot('x', 20, (8.0, 8.0, 12.1)):
        # plastic backing plate
        m.box(3.4, 7.6, 12.1, 13.2, 11.4, 12.6, beige_d)
        # side paper guides (dark clips)
        m.box(3.7, 7.8, 11.4, 4.2, 10.4, 12.2, dark)
        m.box(12.4, 7.8, 11.4, 12.9, 10.4, 12.2, dark)
        # stack of white paper sheets resting on the tray
        m.box(4.2, 7.4, 11.45, 12.4, 10.9, 12.1, M('paper_edge'), n=F('sheet_in'), s=F('sheet_in'))
    # front fold-out output catch tray (sticks slightly forward at z=0.9..2.8)
    m.box(3.2, 3.8, 0.9, 13.4, 4.2, 2.85, beige_d, u=F('tray_top'))
    # tray wire end-stop lip
    m.box(3.6, 4.2, 0.85, 13.0, 4.55, 1.1, beige_d)
    # printed document emerging from the front slot onto the catch tray (-6 deg angles front tip slightly down onto tray)
    with m.rot('x', -6, (8.3, 4.6, 3.0)):
        m.box(4.4, 4.42, 1.15, 12.2, 4.58, 3.8, M('paper_edge'), u=F('printed'), d=F('sheet_in'))
    return {'printer': m}
