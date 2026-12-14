"""Street / Office Standing Steel Mailbox.
Hitbox (px): 2.0..14.0, 0.0..16.0, 3.0..13.0. Front = north (-Z)."""
from ssgen.pix import Canvas, C, shade, mix
from ssgen.geo import Mesh, M, F

ATLAS = 'mailbox'
R = {
    'blue_metal': (0, 0, 64, 64),
    'dark_steel': (64, 0, 48, 48),
    'brushed': (112, 0, 48, 32),
    'brass': (112, 32, 32, 16),
    'red_flag': (160, 0, 32, 32),
    'roof': (192, 0, 64, 48),
    'front': (0, 64, 64, 72),
    'side': (68, 64, 52, 72),
    'back': (124, 64, 64, 72),
    'flap': (192, 64, 52, 16),
    'post': (192, 84, 32, 48),
    'plinth': (0, 140, 48, 48),
}


def paint():
    c = Canvas(256, 256, '#282c34', seed=51)
    # Deep postal steel blue enamel with chipped metal edges
    c.enamel(*R['blue_metal'], '#244b82', 51, wear_col='#8d96a3')
    c.enamel(*R['dark_steel'], '#2c313b', 52, wear_col='#747d8c')
    c.brushed(*R['brushed'], 'steel2', 53)
    c.brushed(*R['brass'], 'brass2', 54)
    c.enamel(*R['red_flag'], '#cc2424', 55, wear_col='#e8a090')
    c.enamel(*R['roof'], '#1d3e6d', 56, wear_col='#7c8a9e')
    c.bevel(*R['roof'], '#3665a6', '#102442')

    # ---- FRONT FACE OF MAILBOX CABINET (64x72)
    x, y, w, h = R['front']
    c.enamel(x, y, w, h, '#244b82', 57, wear_col='#8d96a3')
    c.bevel(x, y, w, h, '#3d6fb4', '#132a4c')
    # recessed mail drop slot cavity (flap sits above it in 3D)
    c.rect(x + 8, y + 6, 48, 12, '#10141a')
    c.bevel(x + 8, y + 6, 48, 12, '#07090c', '#3d6fb4')
    # gold/yellow postal stripe band
    c.rect(x + 3, y + 21, w - 6, 3, 'yellow'); c.hline(x + 3, y + 24, w - 6, '#9a6808')
    # crisp pixel-art postal envelope emblem in center!
    ex, ey, ew, eh = x + 15, y + 27, 34, 20
    c.rect(ex, ey, ew, eh, 'yellow'); c.outline(ex, ey, ew, eh, '#122544')
    c.rect(ex + 2, ey + 2, ew - 4, eh - 4, '#244b82')
    # inner crisp white/gold envelope icon
    c.rect(ex + 5, ey + 4, 24, 12, 'paper3'); c.outline(ex + 5, ey + 4, 24, 12, '#122544')
    c.line(ex + 6, ey + 5, ex + 17, ey + 11, '#244b82')
    c.line(ex + 27, ey + 5, ex + 17, ey + 11, '#244b82')
    c.line(ex + 6, ey + 14, ex + 13, ey + 9, '#9aa4b4')
    c.line(ex + 27, ey + 14, ex + 21, ey + 9, '#9aa4b4')
    c.disc(ex + 17, ey + 10, 2.2, '#cc181c')  # red wax seal!
    # lower collection door seam + schedule plaque + brass keyhole
    c.outline(x + 5, y + 50, w - 10, 18, '#132a4c')
    c.bevel(x + 6, y + 51, w - 12, 16, '#3867a8', '#152e52')
    c.panel(x + 10, y + 54, 30, 10, 'paper2', edge='#162844')
    c.text(x + 12, y + 56, 'POST', '#1a3868')
    c.hline(x + 12, y + 62, 22, '#6c737e')
    # brass lock cylinder
    c.disc(x + 50, y + 59, 3.8, 'brass3'); c.ring(x + 50, y + 59, 4.0, 'brass0')
    c.vline(x + 50, y + 58, 3, '#101216')
    c.rivet(x + 3, y + 3, 'steel2'); c.rivet(x + w - 5, y + 3, 'steel2')
    c.rivet(x + 3, y + h - 5, 'steel2'); c.rivet(x + w - 5, y + h - 5, 'steel2')

    # ---- SIDE FACE (52x72)
    x, y, w, h = R['side']
    c.enamel(x, y, w, h, '#204478', 58, wear_col='#848e9c')
    c.bevel(x, y, w, h, '#3866a6', '#112544')
    c.rect(x + 3, y + 21, w - 6, 3, 'yellow'); c.hline(x + 3, y + 24, w - 6, '#9a6808')
    # stamped side inset panel
    c.inset_panel(x + 8, y + 30, w - 16, 32, '#1d3e6d', edge='#112544')
    c.text_c(x + w // 2, y + 43, 'MAIL', 'yellow')
    c.rivet(x + 3, y + 3, 'steel2'); c.rivet(x + w - 5, y + 3, 'steel2')

    # ---- BACK FACE (64x72)
    x, y, w, h = R['back']
    c.enamel(x, y, w, h, '#1d3e6d', 59, wear_col='#7e8896')
    c.bevel(x, y, w, h, '#34609e', '#102240')
    c.rect(x + 3, y + 21, w - 6, 3, 'yellow')
    c.panel(x + 16, y + 36, 32, 14, 'steel2', edge='#16243a')
    c.text(x + 19, y + 38, 'BOX 07', '#181c24'); c.text(x + 19, y + 44, 'OFFICE', '#2a4a78')
    for bx in (x + 4, x + w - 8):
        for by in (y + 4, y + h - 8):
            c.bolt(bx, by, 'steel2')

    # ---- BRUSHED STEEL MAIL SLOT FLAP (52x16)
    x, y, w, h = R['flap']
    c.brushed(x, y, w, h, 'steel2', 60)
    c.bevel(x, y, w, h, 'steel4', 'slate4')
    c.text_c(x + w // 2, y + 5, 'LETTERS', '#1f242d')

    # ---- PEDESTAL POST & BOLTED BASE PLINTH
    x, y, w, h = R['post']
    c.enamel(x, y, w, h, '#2c313b', 61, wear_col='#6d7583')
    c.bevel(x, y, w, h, '#484f5d', '#181b20')
    c.vline(x + w // 2, y + 2, h - 4, '#3e4450')
    x, y, w, h = R['plinth']
    c.enamel(x, y, w, h, '#282d36', 62, wear_col='#6d7583')
    c.bevel(x, y, w, h, '#464d5b', '#14171c')
    for bx in (x + 3, x + w - 7):
        for by in (y + 3, y + h - 7):
            c.bolt(bx, by, 'steel2')
    return c


def build():
    m = Mesh('mailbox', ATLAS, R)
    blue, dark, steel, brass, red = M('blue_metal'), M('dark_steel'), M('brushed'), M('brass'), M('red_flag')
    # heavy bolted steel pedestal base
    m.box(4.4, 0.0, 4.4, 11.6, 0.9, 11.6, dark, skip='d', u=F('plinth'))
    m.box(5.6, 0.9, 5.6, 10.4, 1.6, 10.4, dark, skip='du')
    # central square pedestal column
    m.box(6.4, 1.6, 6.4, 9.6, 6.0, 9.6, M('post'), skip='du')
    # mounting collar under cabinet
    m.box(4.2, 5.8, 4.8, 11.8, 6.5, 11.2, dark, skip='u')
    # main postal blue steel cabinet
    m.box(3.2, 6.5, 4.2, 12.8, 14.3, 11.8, blue,
          n=F('front'), s=F('back'), e=F('side'), w=F('side'))
    # overhanging pitched/chamfered rainwater hood roof
    m.cbox(2.7, 14.2, 3.6, 13.3, 15.85, 12.3, 0.7, 'z', M('roof'), cap0=M('roof'), cap1=M('roof'))
    # brushed-steel hinged weather flap over mail slot (slightly tilted outward)
    with m.rot('x', 14, (8.0, 13.5, 4.1)):
        m.box(4.4, 12.4, 3.85, 11.6, 13.5, 4.25, steel, n=F('flap'))
    # brass lock escutcheon protruding gently
    m.box(4.8, 7.45, 4.05, 5.6, 8.25, 4.25, brass, skip='s')
    # red hinged postal indicator flag on right side (-X side: x=2.6..3.2, viewer's right!)
    m.box(2.75, 10.4, 6.8, 3.25, 11.4, 7.8, steel, skip='e')  # pivot bracket
    with m.rot('x', -18, (2.75, 10.9, 7.3)):
        m.box(2.55, 10.7, 7.05, 2.95, 14.6, 7.55, red)  # stem
        m.box(2.50, 13.3, 5.2, 2.98, 14.7, 7.2, red)    # flag paddle pointing forward
    return {'mailbox': m}
