"""Papers, Please Checkpoint Shutter Window (closed & open).
Hitbox (px):
  sill:  0..16, 0..2.5, 1..15
  hood:  0..16, 13..16, 3.5..12.5
  sides: 0..2 and 14..16, 2..13.5, 4.5..11.5
  shutter (closed): 1.5..14.5, 2..13.5, 7..9
Front = north (-Z).

CRITICAL ShutterRenderer.java CONSTRAINT:
  Document pass-through tray surface STRICTLY centered at (X=0.5, Z=0.5) = (8.0, 8.0) px
  at height Y = 0.155 blocks = 2.48 px!
"""
from ssgen.pix import Canvas, C, shade, mix
from ssgen.geo import Mesh, M, F

ATLAS = 'shutter_window'
R = {
    'frame': (0, 0, 64, 64),
    'dark': (64, 0, 32, 32),
    'steel': (96, 0, 32, 32),
    'hazard': (128, 0, 64, 16),
    'sill_top': (0, 64, 96, 84),
    'sill_front': (0, 152, 96, 18),
    'hood_front': (0, 174, 96, 22),
    'hood_top': (100, 174, 96, 56),
    'slats': (100, 64, 72, 68),
    'intercom': (176, 64, 24, 68),
    'pillar_side': (204, 64, 44, 68),
    'lock_bar': (100, 136, 72, 16),
}

TRAY_Y = 0.155 * 16.0  # 2.48 px


def paint():
    c = Canvas(256, 256, '#282c34', seed=111)
    c.enamel(*R['frame'], '#2b313a', 111, wear_col='#7e8794')
    c.rect(*R['dark'], '#171a20'); c.noise(*R['dark'], 0.05, 112)
    c.brushed(*R['steel'], 'steel2', 113)
    c.hazard(*R['hazard'], 'yellow', 'black', period=8)

    # ---- SILL TOP + CENTERED BRUSHED-STEEL DOCUMENT PASS-THROUGH TRAY (96x84)
    x, y, w, h = R['sill_top']
    c.enamel(x, y, w, h, '#303640', 114, wear_col='#78818e')
    c.bevel(x, y, w, h, '#505966', '#181c22')
    # recessed brushed stainless transfer tray centered strictly at (w/2, h/2)!
    tx, ty, tw, th = x + 14, y + 6, w - 28, h - 12
    c.rect(tx - 2, ty - 2, tw + 4, th + 4, '#1a1e25')
    c.brushed(tx, ty, tw, th, 'steel2', 115, vertical=False, amp=0.05)
    c.bevel(tx, ty, tw, th, 'slate5', 'steel4')  # recessed dish shading
    c.outline(tx + 4, ty + 4, tw - 8, th - 8, 'steel1')
    # subtle pass-through tray center dish grooves (symmetric from both sides of the booth!)
    c.outline(tx + 4, ty + 4, tw - 8, th - 8, 'steel1')
    for gx in range(tx + 12, tx + tw - 12, 8):
        c.vline(gx, ty + 8, 6, 'steel1'); c.vline(gx, ty + th - 14, 6, 'steel1')
    c.text_c(x + w // 2, ty + th - 11, 'PASS TRAY', '#525a66')
    # corner bolts on dark steel sill apron
    for bx in (x + 3, x + w - 7):
        for by in (y + 3, y + h - 7):
            c.bolt(bx, by, 'steel1')

    # ---- SILL FRONT EDGE (96x18)
    x, y, w, h = R['sill_front']
    c.enamel(x, y, w, h, '#2c323b', 116, wear_col='#7c8594')
    c.bevel(x, y, w, h, '#525b68', '#15181e')
    c.rect(x + 14, y + 4, w - 28, 4, 'steel2'); c.hline(x + 14, y + 8, w - 28, '#16191f')
    c.hazard(x + 2, y + h - 5, w - 4, 3, 'yellow', 'black', period=8)

    # ---- UPPER ROLLER HOOD FRONT (96x22)
    x, y, w, h = R['hood_front']
    c.enamel(x, y, w, h, '#2b313a', 117, wear_col='#7d8694')
    c.bevel(x, y, w, h, '#505968', '#15181f')
    # inspection access seam & bolts
    c.outline(x + 3, y + 3, w - 6, h - 6, '#1c2028')
    for bx in (x + 5, x + w - 9):
        c.bolt(bx, y + 5, 'steel2'); c.bolt(bx, y + h - 9, 'steel2')
    # Papers, Please checkpoint placard: "PASSPORTS" / booth badge
    c.panel(x + 18, y + 5, w - 36, 12, '#1d222b', edge='steel1')
    c.rect(x + 20, y + 7, 10, 8, 'yellow'); c.text(x + 22, y + 8, '01', 'black')
    c.text(x + 33, y + 8, 'PASSPORTS', 'paper2')

    # ---- UPPER HOOD TOP (96x56)
    x, y, w, h = R['hood_top']
    c.enamel(x, y, w, h, '#292f38', 118, wear_col='#767f8d')
    c.bevel(x, y, w, h, '#4c5563', '#15181f')
    c.vents(x + 14, y + 10, w - 28, h - 20, 5, True, '#13161b', C('#292f38'))

    # ---- CORRUGATED ROLLER SHUTTER SLATS (72x68)
    x, y, w, h = R['slats']
    c.rect(x, y, w, h, '#3c434e')
    slat_h = 6
    for sy in range(y, y + h, slat_h):
        sh = min(slat_h, y + h - sy)
        c.enamel(x, sy, w, sh, '#49515e', 120 + sy, scratch=False)
        c.hline(x, sy, w, '#707988')                 # top convex highlight
        if sh >= 2:
            c.hline(x, sy + 1, w, '#5d6675')
        if sh >= 4:
            c.hline(x, sy + sh - 2, w, '#2b3038')    # lower curve shadow
        c.hline(x, sy + sh - 1, w, '#14171d')        # deep slat interlock groove
    # vertical guide wear streaks near edges where slats slide in channels
    c.tint(x, y, 4, h, 0.78); c.tint(x + w - 4, y, 4, h, 0.78)
    c.scratches(x + 4, y + 4, w - 8, h - 8, '#7c8594', 10, 129, maxlen=8)
    # bold stenciled "CLOSED" notice in center of shutter!
    c.rect(x + 14, y + 25, w - 28, 13, '#22262e'); c.outline(x + 14, y + 25, w - 28, 13, 'yellow')
    c.text_c(x + w // 2, y + 29, 'CLOSED', 'yellow')

    # ---- SIDE PILLAR FRONT/BACK WITH INTERCOM GRILLE (24x68)
    x, y, w, h = R['intercom']
    c.enamel(x, y, w, h, '#2c323b', 130, wear_col='#7e8896')
    c.bevel(x, y, w, h, '#525b68', '#15181e')
    # perforated intercom speaker housing in upper-middle
    c.panel(x + 3, y + 12, w - 6, 26, 'steel2', edge='#14171c')
    c.rect(x + 5, y + 14, w - 10, 22, '#222730')
    c.holes(x + 6, y + 15, w - 12, 20, pitch=3, dark='#0b0d10', hi='#3c4452')
    # status LEDs + push-to-talk call button below intercom
    c.led(x + 7, y + 42, 'green', 2, True, True, C('#2c323b'))
    c.led(x + 15, y + 42, 'red', 2, False, False, C('#2c323b'))
    c.panel(x + 6, y + 48, 12, 10, '#3e4654', edge='#14171c')
    c.disc(x + 12, y + 53, 3.0, '#d83a2e')  # red call button
    c.rivet(x + 2, y + 3, 'steel2'); c.rivet(x + w - 4, y + 3, 'steel2')
    c.rivet(x + 2, y + h - 5, 'steel2'); c.rivet(x + w - 4, y + h - 5, 'steel2')

    # ---- SIDE PILLAR OUTER EDGE (44x68)
    x, y, w, h = R['pillar_side']
    c.enamel(x, y, w, h, '#2a3039', 131, wear_col='#7a8391')
    c.bevel(x, y, w, h, '#4c5563', '#14171d')
    c.vline(x + w // 2, y + 4, h - 8, '#1a1e26')
    for by in (y + 6, y + h // 2, y + h - 10):
        c.bolt(x + 4, by, 'steel1'); c.bolt(x + w - 8, by, 'steel1')

    # ---- BOTTOM SHUTTER LOCKING HEM BAR (72x16)
    x, y, w, h = R['lock_bar']
    c.enamel(x, y, w, h, '#232830', 132)
    c.hazard(x + 2, y + 2, w - 4, 5, 'yellow', 'black', period=8)
    c.panel(x + 24, y + 9, 24, 5, 'steel2', edge='#101216')  # pull handle recess
    return c


def _make_window(name, is_open):
    m = Mesh(name, ATLAS, R)
    frame, dark, steel = M('frame'), M('dark'), M('steel')

    # Heavy sill & brushed-steel document pass-through tray: top surface STRICTLY at Y = TRAY_Y = 2.48 px (0.155)!
    m.box(0.0, 0.0, 1.0, 16.0, TRAY_Y, 15.0, frame,
          n=F('sill_front'), s=F('sill_front'), u=F('sill_top'))

    # Upper roller-shutter steel hood housing (y=13.0..16.0, z=3.5..12.5)
    m.box(0.0, 13.0, 3.5, 16.0, 16.0, 12.5, frame,
          n=F('hood_front'), s=F('hood_front'), u=F('hood_top'))

    # Side bolted checkpoint steel pillars (x=0..2.0 and x=14.0..16.0, y=2.48..13.0, z=4.5..11.5)
    # Right pillar (-X, 0..2.0) carries the intercom speaker grille & call button on BOTH sides!
    m.box(0.0, TRAY_Y, 4.5, 2.0, 13.0, 11.5, frame, skip='du',
          n=F('intercom'), s=F('intercom'), w=F('pillar_side'))
    # Left pillar (+X, 14..16) clean armored frame column with vertical guide track
    m.box(14.0, TRAY_Y, 4.5, 16.0, 13.0, 11.5, frame, skip='du',
          n=F('pillar_side'), s=F('pillar_side'), e=F('pillar_side'))
    # Inner vertical shutter guide rails inside pillars (stay strictly outside x in [2.15..13.85])
    m.box(1.9, TRAY_Y, 6.8, 2.25, 13.0, 9.2, dark, skip='duw')
    m.box(13.75, TRAY_Y, 6.8, 14.1, 13.0, 9.2, dark, skip='due')

    if not is_open:
        # CLOSED: corrugated steel roller-shutter slats lowered all the way to the sill
        m.box(2.15, TRAY_Y + 0.85, 7.35, 13.85, 13.0, 8.65, M('slats'), skip='ewu',
              n=F('slats'), s=F('slats'))
        # Heavy bottom lock bar & lift handles resting on TRAY_Y
        m.box(2.15, TRAY_Y, 7.15, 13.85, TRAY_Y + 0.9, 8.85, dark, skip='ewd',
              n=F('lock_bar'), s=F('lock_bar'))
        # 3D pull handle on both front & back of lock bar
        m.box(6.5, TRAY_Y + 0.25, 6.8, 9.5, TRAY_Y + 0.65, 7.15, steel, skip='s')
        m.box(6.5, TRAY_Y + 0.25, 8.85, 9.5, TRAY_Y + 0.65, 9.2, steel, skip='n')
    else:
        # OPEN: shutter rolled up inside the hood; just bottom hem bar & handle peeking below hood
        m.box(2.15, 12.25, 7.2, 13.85, 13.0, 8.8, dark, skip='ewu',
              n=F('lock_bar'), s=F('lock_bar'))
        m.box(6.5, 12.4, 6.85, 9.5, 12.75, 7.2, steel, skip='s')
        m.box(6.5, 12.4, 8.8, 9.5, 12.75, 9.15, steel, skip='n')
    return m


def build():
    return {
        'shutter_window_closed': _make_window('shutter_window_closed', False),
        'shutter_window_open': _make_window('shutter_window_open', True),
    }


def check(meshes):
    out = []
    for k, m in meshes.items():
        has_tray = any(
            all(abs(p[1] - TRAY_Y) < 1e-4 for p in pts)
            and min(p[0] for p in pts) <= 5.0 and max(p[0] for p in pts) >= 11.0
            and min(p[2] for p in pts) <= 4.0 and max(p[2] for p in pts) >= 12.0
            for pts, _ in m.faces
        )
        assert has_tray, f'{k}: missing flat tray at Y=0.155 ({TRAY_Y} px)'
    # Verify open shutter has clear opening above tray at center (X=8, Z=8, Y in 2.5..12.2)
    mo = meshes['shutter_window_open']
    for pts, _ in mo.faces:
        xs = [p[0] for p in pts]; ys = [p[1] for p in pts]; zs = [p[2] for p in pts]
        if max(xs) > 2.3 and min(xs) < 13.7 and max(zs) > 4.6 and min(zs) < 11.4:
            assert not (max(ys) > TRAY_Y + 0.01 and min(ys) < 12.2), f'Open window obstructed: {pts}'
    out.append('tray verified at (0.5, 0.155, 0.5); open pass-through completely clear')
    return out
