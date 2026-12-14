"""Brushed-Steel Checkpoint / Transit Turnstile (closed & open).
Hitbox (px):
  STAND: 0..5.2, 0..16, 1..15 (stand on -X side, passage on +X side x=5.2..16)
  CLOSED arm: 5.2..16, 9..11, 7..9
  OPEN arm:   5.2..7.2, 1..11, 7..9
Front = north (-Z)."""
from ssgen.pix import Canvas, C, shade, mix
from ssgen.geo import Mesh, M, F

ATLAS = 'ticket_gate'
R = {
    'steel': (0, 0, 64, 64),
    'dark': (64, 0, 48, 48),
    'hazard': (112, 0, 48, 24),
    'arm_stripe': (112, 24, 48, 24),
    'chrome': (160, 0, 32, 32),
    'rubber': (192, 0, 32, 32),
    'side_panel': (0, 64, 72, 76),
    'top_deck': (76, 64, 34, 84),
    'front_stand': (114, 64, 34, 76),
    'sign_stop': (152, 64, 36, 36),
    'sign_go': (192, 64, 36, 36),
    'hub_plate': (152, 104, 36, 36),
    'slot_plate': (192, 104, 36, 36),
}


def paint():
    c = Canvas(256, 256, '#282c34', seed=71)
    c.brushed(*R['steel'], 'steel2', 71, vertical=False, amp=0.05)
    c.enamel(*R['dark'], '#242932', 72, wear_col='#747d8c')
    c.hazard(*R['hazard'], 'yellow', 'black', period=8)
    c.brushed(*R['chrome'], 'steel3', 73, vertical=True, amp=0.04)
    c.rect(*R['rubber'], '#16181c'); c.noise(*R['rubber'], 0.06, 74)

    # barrier arm reflective red/white/steel stripes (like barrier_gate!)
    x, y, w, h = R['arm_stripe']
    c.brushed(x, y, w, h, 'steel3', 75)
    for xx in range(0, w, 12):
        c.rect(x + xx, y, 6, h, '#cc181c')
        c.hline(x + xx, y + 1, 6, '#e84840')
    c.hline(x, y, w, 'steel4'); c.hline(x, y + h - 1, w, 'slate5')

    # ---- SIDE PANEL (72x76): brushed stainless + recessed maintenance door + hazard plinth strip
    x, y, w, h = R['side_panel']
    c.brushed(x, y, w, h, 'steel2', 76, vertical=False, amp=0.04)
    c.bevel(x, y, w, h, 'steel4', 'slate4')
    # dark vertical structural trim lines
    c.vline(x + 8, y + 2, h - 14, 'steel0'); c.vline(x + w - 9, y + 2, h - 14, 'steel0')
    # maintenance access hatch with keyhole & louvers
    c.outline(x + 14, y + 14, 44, 44, 'slate4')
    c.bevel(x + 15, y + 15, 42, 42, 'steel4', 'steel0')
    c.vents(x + 20, y + 40, 32, 14, 4, True, '#2a303a', C('steel2'))
    c.disc(x + 51, y + 24, 2.5, 'slate3'); c.vline(x + 51, y + 23, 3, 'black')
    # yellow-black hazard stripe along bottom kick-plate
    c.hazard(x + 2, y + h - 11, w - 4, 9, 'yellow', 'black', period=8)
    c.outline(x + 2, y + h - 11, w - 4, 9, 'slate0')
    c.rivet(x + 3, y + 3, 'steel3'); c.rivet(x + w - 5, y + 3, 'steel3')

    # ---- TOP STAINLESS DECK (34x84): front = bottom of image (-Z), back = top (+Z)
    x, y, w, h = R['top_deck']
    c.brushed(x, y, w, h, 'steel3', 77, vertical=True, amp=0.04)
    c.bevel(x, y, w, h, 'steel4', 'slate4')
    # ticket / card reader pad toward front (bottom half)
    c.rect(x + 5, y + 50, w - 10, 26, '#1c2129'); c.outline(x + 5, y + 50, w - 10, 26, 'steel0')
    # glowing cyan NFC icon + ticket slot bar
    c.rect(x + 9, y + 54, w - 18, 4, '#0c0e12'); c.hline(x + 9, y + 58, w - 18, 'yellow')  # ticket slot!
    c.outline(x + 10, y + 62, 14, 10, 'cyan')
    c.text(x + 12, y + 65, 'ID', 'cyan')
    # directional guide arrow on back half
    c.rect(x + 13, y + 14, 8, 20, '#2c3440')
    for i in range(6):
        c.hline(x + 17 - i, y + 34 + i, 2 * i + 1, 'yellow')
    c.hline(x + 15, y + 16, 4, 'yellow'); c.rect(x + 15, y + 16, 4, 18, 'yellow')

    # ---- FRONT FACE OF PEDESTAL (34x76)
    x, y, w, h = R['front_stand']
    c.enamel(x, y, w, h, '#2c323c', 78, wear_col='#7e8896')
    c.bevel(x, y, w, h, '#525b6a', '#16191f')
    # steel trim bezel around upper indicator display
    c.rect(x + 3, y + 4, w - 6, 30, '#14171c'); c.outline(x + 3, y + 4, w - 6, 30, 'steel2')
    # ticket slot fascia below indicator
    c.panel(x + 5, y + 38, w - 10, 14, 'steel2', edge='slate1')
    c.rect(x + 8, y + 43, w - 16, 4, '#0d1014'); c.hline(x + 8, y + 47, w - 16, 'yellow')
    c.text(x + 8, y + 55, 'PASS', 'steel3')
    c.hazard(x + 2, y + h - 11, w - 4, 9, 'yellow', 'black', period=6)

    # ---- ILLUMINATED STATUS SIGN: STOP (RED X)
    x, y, w, h = R['sign_stop']
    c.rect(x, y, w, h, '#101218'); c.bevel(x, y, w, h, 'steel2', '#0a0c10')
    c.rect(x + 3, y + 3, w - 6, h - 6, '#280a0c')
    # bright glowing red X
    for i in range(20):
        px1, py1 = x + 8 + i, y + 8 + i
        px2, py2 = x + 27 - i, y + 8 + i
        c.rect(px1 - 1, py1 - 1, 4, 4, '#ff2a2a'); c.rect(px1, py1, 2, 2, '#ff9888')
        c.rect(px2 - 1, py2 - 1, 4, 4, '#ff2a2a'); c.rect(px2, py2, 2, 2, '#ff9888')

    # ---- ILLUMINATED STATUS SIGN: GO (GREEN ARROW)
    x, y, w, h = R['sign_go']
    c.rect(x, y, w, h, '#101218'); c.bevel(x, y, w, h, 'steel2', '#0a0c10')
    c.rect(x + 3, y + 3, w - 6, h - 6, '#0a2612')
    # bright green pass arrow pointing forward/up!
    c.rect(x + 15, y + 14, 6, 14, '#2ce858'); c.rect(x + 16, y + 14, 4, 13, '#9affaa')
    for row in range(10):
        c.hline(x + 18 - row, y + 7 + row, 2 * row + 1, '#2ce858')
        if row >= 2:
            c.hline(x + 18 - (row - 2), y + 7 + row, 2 * (row - 2) + 1, '#9affaa')

    # ---- TRIPOD HUB BOLT PLATE (36x36)
    x, y, w, h = R['hub_plate']
    c.enamel(x, y, w, h, '#282d36', 79)
    c.disc(x + 18, y + 18, 14, '#3e4652'); c.ring(x + 18, y + 18, 14.5, '#14171c', 1.5)
    c.disc(x + 18, y + 18, 7, 'steel2'); c.ring(x + 18, y + 18, 7.5, '#1a1e25', 1.2)
    import math
    for i in range(6):
        a = i * math.pi / 3
        c.rivet(int(x + 17 + 10.5 * math.cos(a)), int(y + 17 + 10.5 * math.sin(a)), 'steel3')

    # ---- TICKET SLOT PLATE
    x, y, w, h = R['slot_plate']
    c.brushed(x, y, w, h, 'steel2', 80)
    c.bevel(x, y, w, h, 'steel4', 'slate4')
    c.rect(x + 6, y + 14, w - 12, 6, '#0e1014')
    c.hline(x + 6, y + 20, w - 12, 'yellow')
    return c


def _make_gate(name, is_open):
    m = Mesh(name, ATLAS, R)
    steel, dark, chrome, rub, stripe = M('steel'), M('dark'), M('chrome'), M('rubber'), M('arm_stripe')
    sign = 'sign_go' if is_open else 'sign_stop'

    # bolted dark floor flange plinth (on -X side: x=0.1..5.1)
    m.box(0.1, 0.0, 0.9, 5.15, 0.9, 15.1, dark, skip='d')
    # main brushed stainless turnstile pedestal body
    m.box(0.35, 0.9, 1.15, 4.95, 14.5, 14.85, steel,
          n=F('front_stand'), s=F('front_stand'), e=F('side_panel', fu=True), w=F('side_panel'))
    # chamfered stainless top deck
    m.cbox(0.2, 14.5, 1.0, 5.1, 15.8, 15.0, 0.35, 'z', steel, cap0=dark, cap1=dark)
    m.box(0.55, 15.72, 1.35, 4.75, 15.88, 14.65, steel, skip='d', u=F('top_deck'))
    # glowing front & back illuminated status signs (red X / green arrow)
    m.box(0.95, 10.6, 0.85, 4.35, 14.0, 1.2, dark, skip='s', n=F(sign))
    m.box(0.95, 10.6, 14.8, 4.35, 14.0, 15.15, dark, skip='n', s=F(sign))
    # raised card/ticket reader lip on front top edge
    m.box(1.1, 15.82, 1.8, 4.2, 16.0, 5.4, dark, skip='d', u=F('slot_plate'))

    # mechanical rotary tripod hub protruding into passage (+X side at x=4.95..6.3)
    m.box(4.95, 8.3, 6.4, 5.5, 11.7, 9.6, dark, skip='w', e=F('hub_plate'))
    m.cyl(8.0, 10.0, 1.25, 'x', 5.5, 6.3, 8, dark, cap1=F('hub_plate'), wrap=False)

    if not is_open:
        # CLOSED: horizontal stainless/red-striped barrier arm blocking passage (x=5.8..15.7, y=9.45..10.55, z=7.45..8.55)
        m.box(5.8, 9.45, 7.45, 15.2, 10.55, 8.55, stripe, skip='w')
        m.box(15.2, 9.4, 7.4, 15.75, 10.6, 8.6, rub, skip='w')  # protective rubber end-cap
        # secondary lower tripod arm angled down-back at 120 deg (classic 3-arm turnstile look)
        with m.rot('z', -58, (6.0, 9.9, 8.0)):
            m.box(5.8, 9.55, 7.6, 12.6, 10.35, 8.4, chrome, skip='w')
            m.box(12.6, 9.5, 7.55, 13.0, 10.4, 8.45, rub, skip='w')
    else:
        # OPEN: barrier arm dropped straight down vertically, clearing the passage (max X <= 6.95)!
        m.box(5.6, 1.6, 7.45, 6.7, 10.2, 8.55, stripe, skip='u')
        m.box(5.55, 1.15, 7.4, 6.75, 1.65, 8.6, rub, skip='u')
    return m


def build():
    return {
        'ticket_gate': _make_gate('ticket_gate', False),
        'ticket_gate_on': _make_gate('ticket_gate_on', True),
    }
