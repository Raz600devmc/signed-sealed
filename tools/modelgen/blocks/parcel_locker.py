"""Self-Service Postal Parcel Locker (Postamat) with 9 visible steel compartments & COD/PIN/Passport terminal.
Hitbox (px): 0.5..15.5, 0.0..16.0, 1.0..15.0. Front = north (-Z).
Note: Viewer looking at NORTH (-Z) sees +X on their LEFT and -X on their RIGHT!"""
from ssgen.pix import Canvas, C, shade, mix
from ssgen.geo import Mesh, M, F

ATLAS = 'parcel_locker'
R = {
    'navy':       (0, 0, 64, 64),
    'dark':       (64, 0, 48, 48),
    'steel':      (112, 0, 32, 32),
    'yellow':     (144, 0, 32, 32),
    'top':        (176, 0, 80, 72),
    'header':     (0, 64, 128, 22),
    'side':       (0, 90, 76, 96),
    'back':       (80, 90, 76, 96),
    'kiosk':      (160, 76, 48, 124),
    'screen':     (212, 76, 40, 36),
    'door_sm':    (0, 190, 36, 26),
    'door_md':    (40, 190, 36, 32),
    'door_lg':    (80, 190, 36, 44),
    'door_sm2':   (120, 190, 36, 26),
    'door_md2':   (160, 204, 36, 32),
    'door_lg2':   (200, 204, 36, 44),
    'keypad':     (212, 116, 36, 44),
    'pay_slot':   (212, 164, 36, 28),
}


def draw_door(c, reg, num, occupied, seed):
    x, y, w, h = reg
    # Enameled postal blue-grey steel locker door
    base = '#2b548e' if not occupied else '#264b80'
    c.enamel(x, y, w, h, base, seed, wear_col='#8c98a8')
    c.bevel(x, y, w, h, '#4a7bc0', '#142a4a')
    c.outline(x + 2, y + 2, w - 4, h - 4, '#1b3863')
    # Stenciled cell badge top-left
    c.rect(x + 4, y + 4, 13, 8, '#17273f')
    c.text(x + 5, y + 5, num, 'yellow')
    # Occupancy LED top-right (green = ready/free, amber = parcel waiting!)
    c.led(x + w - 7, y + 7, 'amber' if occupied else 'green', 2, True, occupied, C(base))
    # Recessed brushed-steel finger pull handle on right edge
    hy = y + h // 2 - 4
    c.inset_panel(x + w - 8, hy, 4, 9, '#1b222c', edge='#11161d')
    c.vline(x + w - 6, hy + 1, 7, 'steel3')
    # Small horizontal vents on medium/large doors
    if h >= 30:
        c.vents(x + 5, y + h - 10, w - 14, 6, 2, True, '#132138', C(base))
    c.rivet(x + 3, y + h - 4, 'steel2')


def paint():
    c = Canvas(256, 256, '#232830', seed=141)
    c.enamel(*R['navy'], '#1f3f6e', 141, wear_col='#7e8b9c')
    c.enamel(*R['dark'], '#272c35', 142, wear_col='#6d7684')
    c.brushed(*R['steel'], 'steel2', 143)
    c.enamel(*R['yellow'], '#e6ad1e', 144, wear_col='#f5d980')

    # ---- TOP CANOPY ROOF (80x72)
    x, y, w, h = R['top']
    c.enamel(x, y, w, h, '#1b365e', 145, wear_col='#748296')
    c.bevel(x, y, w, h, '#345c96', '#0e1e36')
    c.outline(x + 4, y + 4, w - 8, h - 8, '#142a4a')
    c.vents(x + 14, y + 14, w - 28, 16, 4, True, '#0f1c30', C('#1b365e'))
    for bx in (x + 5, x + w - 9):
        for by in (y + 5, y + h - 9):
            c.bolt(bx, by, 'steel1')

    # ---- ILLUMINATED POSTAL MARQUEE HEADER (128x22)
    x, y, w, h = R['header']
    c.enamel(x, y, w, h, '#1a355e', 146, wear_col='#70829c')
    c.bevel(x, y, w, h, '#3a66a6', '#0e1d36')
    # Bold postal yellow stripe band + dark sign insert
    c.rect(x + 2, y + 3, w - 4, h - 6, 'yellow')
    c.bevel(x + 2, y + 3, w - 4, h - 6, '#fae08a', '#9a6808')
    c.rect(x + 6, y + 5, 18, 12, '#1d3e6e')
    # Tiny crisp envelope icon inside left badge
    c.rect(x + 8, y + 7, 14, 8, 'paper3')
    c.line(x + 9, y + 8, x + 15, y + 11, '#1d3e6e')
    c.line(x + 21, y + 8, x + 15, y + 11, '#1d3e6e')
    c.disc(x + 15, y + 11, 1.5, '#cc181c')
    c.text(x + 28, y + 8, 'POSTAMAT 24/7', '#13233d')
    c.led(x + w - 10, y + 11, 'green', 2, True, True, C('yellow'))

    # ---- SIDE PANEL (76x96)
    x, y, w, h = R['side']
    c.enamel(x, y, w, h, '#1e3c68', 147, wear_col='#7a889c')
    c.bevel(x, y, w, h, '#37619e', '#10213d')
    c.rect(x + 3, y + 10, w - 6, 5, 'yellow'); c.hline(x + 3, y + 15, w - 6, '#9a6808')
    c.inset_panel(x + 8, y + 22, w - 16, 46, '#193358', edge='#0f1f38')
    c.text_c(x + w // 2, y + 34, 'PARCEL', 'yellow')
    c.text_c(x + w // 2, y + 44, 'LOCKER', 'paper2')
    c.vents(x + 14, y + 56, w - 28, 8, 2, True, '#0f1c30', C('#193358'))
    c.rect(x + 2, y + h - 7, w - 4, 6, '#232830')
    c.rivet(x + 3, y + 3, 'steel2'); c.rivet(x + w - 5, y + 3, 'steel2')

    # ---- BACK SERVICE PANEL (76x96)
    x, y, w, h = R['back']
    c.enamel(x, y, w, h, '#282e38', 148, wear_col='#6f7888')
    c.bevel(x, y, w, h, '#48505e', '#14171d')
    c.outline(x + 6, y + 6, w - 12, h - 14, '#1a1e26')
    c.vents(x + 14, y + 12, w - 28, 18, 4, True, '#101318', C('#282e38'))
    c.panel(x + 16, y + 40, 44, 18, 'steel2', edge='#14181f')
    c.text(x + 19, y + 43, 'PL-12', '#171b22')
    c.text(x + 19, y + 50, '220V AC', '#9e2020')
    for bx in (x + 4, x + w - 8):
        for by in (y + 4, y + h - 8):
            c.bolt(bx, by, 'steel1')

    # ---- RIGHT KIOSK TERMINAL COLUMN FACE (48x124)
    x, y, w, h = R['kiosk']
    c.enamel(x, y, w, h, '#2c323c', 149, wear_col='#7a8494')
    c.bevel(x, y, w, h, '#4c5564', '#15181f')
    # Screen recess surround
    c.inset_panel(x + 4, y + 5, w - 8, 36, '#141922', edge='#0c0f15')
    # RFID / Passport scan zone under keypad
    c.panel(x + 5, y + 76, w - 10, 18, '#1b283d', edge='steel2')
    c.text_c(x + w // 2, y + 79, 'ID/PASS', '#5fd6ff')
    c.ring(x + w // 2, y + 89, 3.0, '#44b8f0', 1.0)
    # Receipt printer slot near bottom
    c.rect(x + 8, y + 113, w - 16, 4, '#0c0e12')
    c.rect(x + 12, y + 114, w - 24, 3, 'paper3')
    c.rivet(x + 2, y + 2, 'steel2'); c.rivet(x + w - 4, y + 2, 'steel2')
    c.rivet(x + 2, y + h - 4, 'steel2'); c.rivet(x + w - 4, y + h - 4, 'steel2')

    # ---- BACKLIT KIOSK DISPLAY SCREEN (40x36)
    x, y, w, h = R['screen']
    c.rect(x, y, w, h, '#102836')
    c.bevel(x, y, w, h, '#08151d', '#29566e')
    c.rect(x + 2, y + 2, w - 4, 7, '#1d5e80')
    c.text(x + 4, y + 3, 'POST', 'yellow')
    c.text(x + 4, y + 11, 'PIN:', '#76f2b0')
    c.rect(x + 4, y + 18, w - 8, 8, '#091b24')
    c.text_c(x + w // 2, y + 19, '0428', '#d8f6ff')
    c.rect(x + 4, y + 27, w - 8, 7, '#e6ad1e')
    c.text_c(x + w // 2, y + 28, 'OPEN', '#122030')

    # ---- 3x4 PIN KEYPAD (36x44)
    x, y, w, h = R['keypad']
    c.brushed(x, y, w, h, 'steel2', 150)
    c.bevel(x, y, w, h, 'steel4', 'slate4')
    for row in range(4):
        for col in range(3):
            kx = x + 4 + col * 10
            ky = y + 4 + row * 9
            col_btn = '#38a84b' if (row == 3 and col == 2) else ('#cc3232' if (row == 3 and col == 0) else '#e2e6ec')
            c.rect(kx, ky, 8, 7, col_btn)
            c.bevel(kx, ky, 8, 7, shade(col_btn, 1.15), shade(col_btn, 0.55))

    # ---- COD / COIN PAYMENT SLOT (36x28)
    x, y, w, h = R['pay_slot']
    c.enamel(x, y, w, h, '#222730', 151)
    c.bevel(x, y, w, h, '#464e5c', '#101218')
    c.text_c(x + w // 2, y + 3, 'COD', 'yellow')
    # Vertical coin slot + bill acceptor mouth
    c.panel(x + 4, y + 11, 10, 12, 'steel2', edge='#0e1014')
    c.vline(x + 9, y + 13, 8, '#090b0f')
    c.panel(x + 17, y + 12, 15, 10, '#141820', edge='brass2')
    c.hline(x + 19, y + 17, 11, '#36d96a')

    # ---- 6 LOCKER DOOR STYLES (3 sizes x free/occupied variants)
    draw_door(c, R['door_sm'],  '01', False, 152)
    draw_door(c, R['door_sm2'], '02', True,  153)
    draw_door(c, R['door_md'],  '04', True,  154)
    draw_door(c, R['door_md2'], '05', False, 155)
    draw_door(c, R['door_lg'],  '07', False, 156)
    draw_door(c, R['door_lg2'], '08', True,  157)
    return c


def build():
    m = Mesh('parcel_locker', ATLAS, R)
    navy, dark, steel, yellow = M('navy'), M('dark'), M('steel'), M('yellow')

    # Recessed heavy steel toe-kick plinth
    m.box(0.8, 0.0, 1.5, 15.2, 0.85, 14.8, dark, skip='du')

    # Main postal cabinet shell (recessed front z=1.65 so locker doors & terminal protrude cleanly to z=1.1!)
    m.box(0.5, 0.85, 1.65, 15.5, 14.7, 15.0, navy,
          n=dark, s=F('back'), e=F('side', fu=True), w=F('side'))

    # Top illuminated marquee hood + overhanging rain brow (y=14.7..16.0, z=0.8..15.0)
    m.box(0.5, 14.7, 0.9, 15.5, 16.0, 15.0, navy,
          n=F('header'), s=F('back'), e=F('navy'), w=F('navy'), u=F('top'))

    # ---- LEFT/CENTER LOCKER BANK (viewer's left = +X: x=5.5..15.25, 3 columns x 3 rows)
    cols = [(12.15, 15.15), (8.90, 11.90), (5.65, 8.65)]
    rows = [
        (11.65, 14.45, ['door_sm', 'door_sm2', 'door_sm']),   # top small letter cells
        (7.25, 11.40,  ['door_md', 'door_md2', 'door_md']),   # middle standard parcel cells
        (1.10, 7.00,   ['door_lg', 'door_lg2', 'door_lg']),   # bottom large parcel cells
    ]
    for y0, y1, regs in rows:
        for (x0, x1), reg in zip(cols, regs):
            m.box(x0, y0, 1.15, x1, y1, 1.65, navy, skip='s', n=F(reg))

    # ---- RIGHT SELF-SERVICE TERMINAL COLUMN (viewer's right = -X: x=0.75..5.35)
    m.box(0.75, 1.10, 1.25, 5.35, 14.45, 1.65, dark, skip='s', n=F('kiosk'))
    # Protruding backlit screen bezel
    m.box(1.15, 10.25, 1.05, 4.95, 13.85, 1.28, dark, skip='s', n=F('screen'))
    # Angled/protruding steel PIN keypad
    m.box(1.30, 6.45, 0.95, 4.80, 9.75, 1.28, steel, skip='s', n=F('keypad'))
    # Protruding COD coin/bill acceptor module
    m.box(1.30, 2.35, 1.02, 4.80, 4.55, 1.28, dark, skip='s', n=F('pay_slot'))

    # Vertical yellow accent trim separating lockers from terminal
    m.box(5.36, 1.10, 1.35, 5.62, 14.45, 1.65, yellow, skip='s')
    return {'parcel_locker': m}
