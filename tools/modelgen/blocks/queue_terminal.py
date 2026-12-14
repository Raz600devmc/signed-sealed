"""Electronic Queue Ticket Dispenser Terminal (Queue Terminal) — true 1x2x1 human-height floor kiosk!
Spans X: 2.2..13.8, Y: 0.0..29.6 (nearly 2 blocks tall), Z: 2.4..13.6. Front = north (-Z)."""
from ssgen.pix import Canvas, C, shade
from ssgen.geo import Mesh, M, F

ATLAS = 'queue_terminal'
BOUNDS = ((0, 0, 0), (16, 32, 16))
R = {
    'body':    (0, 0, 64, 64),
    'dark':    (64, 0, 48, 48),
    'steel':   (112, 0, 32, 32),
    'accent':  (144, 0, 32, 32),
    'plinth':  (176, 0, 48, 48),
    'face':    (0, 64, 64, 112),
    'screen':  (68, 64, 52, 44),
    'btn':     (68, 112, 52, 24),
    'side':    (124, 64, 48, 112),
    'back':    (176, 64, 64, 112),
    'ticket':  (0, 180, 48, 32),
}


def paint():
    c = Canvas(256, 256, '#232830', seed=191)
    # Warm official beige-grey metal kiosk body with deep blue/amber checkpoint trim
    c.enamel(*R['body'], '#c6c0b0', 191, wear_col='#e4dfd2')
    c.enamel(*R['dark'], '#272c35', 192, wear_col='#6d7684')
    c.brushed(*R['steel'], 'steel2', 193)
    c.enamel(*R['accent'], '#224c85', 194, wear_col='#7c9cc8')
    c.enamel(*R['plinth'], '#262b33', 195, wear_col='#646d7a')
    c.bevel(*R['plinth'], '#444c59', '#12151a')
    for bx in (179, 217):
        for by in (3, 41):
            c.bolt(bx, by, 'steel1')

    # ---- FRONT KIOSK COLUMN (64x112)
    x, y, w, h = R['face']
    c.enamel(x, y, w, h, '#cbc5b4', 196, wear_col='#e8e3d6')
    c.bevel(x, y, w, h, '#e8e4d8', '#7d7768')
    # Top blue header banner
    c.rect(x + 3, y + 3, w - 6, 15, '#224c85')
    c.bevel(x + 3, y + 3, w - 6, 15, '#4276bd', '#112645')
    c.text_c(x + w // 2, y + 8, 'QUEUE', 'yellow')
    # Ticket exit dispenser mouth in lower-middle
    c.panel(x + 12, y + 72, w - 24, 16, '#262b33', edge='#111419')
    c.rect(x + 16, y + 77, w - 32, 5, '#0b0d11')
    c.text_c(x + w // 2, y + 66, 'TAKE TICKET', '#224c85')
    # Lower vented service door
    c.outline(x + 6, y + 92, w - 12, 16, '#878070')
    c.vents(x + 12, y + 96, w - 24, 8, 2, True, '#5a554a', C('#cbc5b4'))

    # ---- LCD DISPLAY PANEL (52x44)
    x, y, w, h = R['screen']
    c.rect(x, y, w, h, '#112838')
    c.bevel(x, y, w, h, '#08141d', '#2b5b78')
    c.rect(x + 2, y + 2, w - 4, 8, '#1e5d82')
    c.text_c(x + w // 2, y + 3, 'TICKET', 'yellow')
    c.text_c(x + w // 2, y + 14, 'NEXT', '#82f5b8')
    c.rect(x + 6, y + 23, w - 12, 16, '#091822')
    c.text_c(x + w // 2, y + 28, 'A-01', '#ff5242')

    # ---- LARGE GREEN PUSH BUTTON (52x24)
    x, y, w, h = R['btn']
    c.enamel(x, y, w, h, '#289844', 197, wear_col='#7ce092')
    c.bevel(x, y, w, h, '#6ce088', '#145224')
    c.outline(x + 2, y + 2, w - 4, h - 4, '#1b6b2f')
    c.text_c(x + w // 2, y + 9, 'PRESS', '#f6fff8')

    # ---- SIDE & BACK
    x, y, w, h = R['side']
    c.enamel(x, y, w, h, '#beb8a8', 198, wear_col='#e0dbd0')
    c.bevel(x, y, w, h, '#ddd8ca', '#756f61')
    c.rect(x + 2, y + 3, w - 4, 15, '#1d4274')
    c.rect(x + 2, y + h - 6, w - 4, 5, '#272c35')

    x, y, w, h = R['back']
    c.enamel(x, y, w, h, '#b5afa0', 199, wear_col='#d8d3c6')
    c.bevel(x, y, w, h, '#d5d0c2', '#6e685a')
    c.vents(x + 12, y + 18, w - 24, 18, 4, True, '#585348', C('#b5afa0'))
    c.panel(x + 16, y + 52, 32, 14, 'steel2', edge='#282d35')
    c.text_c(x + 32, y + 55, 'Q-TERM', '#1c2026')
    c.text_c(x + 32, y + 61, '220V', '#9e2020')

    # ---- PEEKING PAPER TICKET STUB (48x32)
    x, y, w, h = R['ticket']
    c.rect(x, y, w, h, '#f6f0dc')
    c.outline(x, y, w, h, '#b8ae94')
    c.text_c(x + w // 2, y + 6, 'NO.', '#224c85')
    c.text_c(x + w // 2, y + 16, '001', '#b82424')
    return c


def build():
    m = Mesh('queue_terminal', ATLAS, R)
    body, dark, accent, steel = M('body'), M('dark'), M('accent'), M('steel')

    # Heavy bolted steel pedestal footplate (y=0..1.5)
    m.box(2.2, 0.0, 2.4, 13.8, 1.5, 13.6, dark, skip='d', u=F('plinth'))
    # Tall slim upright kiosk tower (y=1.5..20.5)
    m.box(3.8, 1.5, 5.0, 12.2, 20.5, 11.4, body,
          n=F('face'), s=F('back'), e=F('side', fu=True), w=F('side'))
    # Ergonomic angled upper touchscreen head at chest/eye height (y=20.0..29.2)
    with m.rot('x', -20, (8.0, 23.5, 8.2)):
        m.box(3.2, 19.6, 4.4, 12.8, 28.4, 11.4, accent, s=F('back'))
        m.box(4.0, 22.0, 4.05, 12.0, 27.4, 4.45, dark, skip='s', n=F('screen'))
        m.box(4.6, 20.1, 3.95, 11.4, 21.7, 4.45, M('btn'), skip='s', n=F('btn'))
    # Protruding thermal ticket printer mouth + peeking paper ticket stub at waist height (y=10.5..12.2)
    m.box(5.2, 10.6, 4.2, 10.8, 12.1, 5.05, dark, skip='s')
    with m.rot('x', 24, (8.0, 11.1, 4.2)):
        m.box(6.2, 9.9, 3.1, 9.8, 11.2, 4.3, M('ticket'), u=F('ticket'), n=F('ticket'))
    return {'queue_terminal': m}
