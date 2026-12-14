"""Generates textures for the Wall Document Frame (doc_frame):
- textures/entity/doc_frame.png (256x256: 3 styles: walnut+brass, steel+silver, gilded gold)
- textures/item/doc_frame.png (16x16 crisp pixel-art inventory icon)
"""
import os, sys
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

from ssgen.pix import Canvas, C, shade
from ssgen import out


def paint_entity_atlas():
    # 256x256 atlas with 3 horizontal bands (84px tall each) for 3 selectable frame styles!
    # Style 0 (y=0..83):   Walnut wood + Brushed Brass corners + Deep Navy velvet mat
    # Style 1 (y=84..167): Brushed Dark Steel + Chrome corners + Charcoal mat
    # Style 2 (y=168..251): Mahogany + Gilded Gold molding + Crimson velvet mat
    c = Canvas(256, 256, '#232730', seed=201)

    styles = [
        (0,   'wood1',   'brass2', '#1b2638', '#4a301c', 201),
        (84,  'slate3',  'steel3', '#232830', '#181c22', 202),
        (168, '#5a1e18', 'brass3', '#4b161b', '#330e0b', 203),
    ]
    for y0, frame_col, corner_col, mat_col, trim_col, seed in styles:
        # [0..127, y0..y0+80]: wood/metal molding bar texture
        if frame_col == 'wood1':
            c.wood(0, y0, 128, 80, seed=seed, pal=['wood0', 'wood1', 'wood2', 'wood3', 'wood2', 'wood1'])
        elif frame_col == 'slate3':
            c.brushed(0, y0, 128, 80, 'slate3', seed)
        else:
            c.wood(0, y0, 128, 80, seed=seed, pal=['#3e120e', '#521a14', '#68241c', '#7c2e24', '#68241c', '#521a14'])
        c.bevel(0, y0, 128, 80, shade(frame_col, 1.25), shade(frame_col, 0.55))
        c.outline(3, y0 + 3, 122, 74, trim_col)

        # [128..191, y0..y0+80]: decorative metal corner plate & brass plaque
        c.brushed(128, y0, 64, 40, corner_col, seed + 10)
        c.bevel(128, y0, 64, 40, shade(corner_col, 1.25), shade(corner_col, 0.55))
        c.rivet(132, y0 + 4, shade(corner_col, 1.35))
        c.rivet(186, y0 + 4, shade(corner_col, 1.35))
        c.rivet(132, y0 + 34, shade(corner_col, 1.35))
        c.rivet(186, y0 + 34, shade(corner_col, 1.35))

        # Bottom nameplate plaque [128..191, y0+40..y0+80]
        c.brushed(128, y0 + 40, 64, 40, corner_col, seed + 20)
        c.bevel(128, y0 + 40, 64, 40, shade(corner_col, 1.25), shade(corner_col, 0.55))
        c.outline(131, y0 + 43, 58, 34, shade(corner_col, 0.45))
        c.text_c(160, y0 + 57, 'OFFICIAL', '#1c1710')
        c.rivet(134, y0 + 59, shade(corner_col, 1.35))
        c.rivet(184, y0 + 59, shade(corner_col, 1.35))

        # [192..255, y0..y0+80]: velvet backing mat (visible when frame is empty or border around doc)
        c.rect(192, y0, 64, 80, mat_col)
        c.noise(192, y0, 64, 80, 0.06, seed + 30)
        c.bevel(192, y0, 64, 80, shade(mat_col, 0.65), shade(mat_col, 1.25))
        c.outline(196, y0 + 4, 56, 72, corner_col)
    return c


def paint_item_icon():
    c = Canvas(16, 16, (0, 0, 0, 0), seed=210)
    # Outer carved walnut frame (x=2..13, y=1..14)
    c.rect(2, 1, 12, 14, '#5c3b22')
    c.bevel(2, 1, 12, 14, '#8a5d38', '#331f11')
    # Brass corner accents
    for cx, cy in ((2, 1), (12, 1), (2, 13), (12, 13)):
        c.rect(cx, cy, 2, 2, '#d8aa38')
    # Velvet inner mat
    c.rect(4, 3, 8, 10, '#1e2c44')
    # Crisp white framed diploma/document inside
    c.rect(5, 4, 6, 8, '#f0ead8')
    c.hline(6, 5, 4, '#243c64')
    c.hline(6, 7, 4, '#6d6658')
    c.hline(6, 8, 3, '#6d6658')
    # Red official wax seal dot in bottom-right of diploma
    c.rect(9, 10, 2, 2, '#c82020')
    # Brass nameplate at bottom frame rim
    c.rect(6, 13, 4, 2, '#e2b642')
    return c


def main():
    out.write_png('textures/entity/doc_frame.png', paint_entity_atlas())
    out.write_png('textures/item/doc_frame.png', paint_item_icon())
    print('Wrote textures/entity/doc_frame.png and textures/item/doc_frame.png to both loaders!')


if __name__ == '__main__':
    main()
