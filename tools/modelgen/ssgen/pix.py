"""Pixel-art painting primitives for Signed & Sealed texture atlases.

Everything is deterministic (seeded) so re-running the generator reproduces byte-identical PNGs.
Colours are '#rrggbb' strings or (r, g, b[, a]) tuples.
"""
import math
import numpy as np
from PIL import Image

# --------------------------------------------------------------------------------------------
# Palette (shared with barrier_gate.png so every block reads as one family)
# --------------------------------------------------------------------------------------------
P = {
    # dark slate / gunmetal (barrier gate base)
    'ink': '#12161e', 'slate0': '#181b20', 'slate1': '#1f2227', 'slate2': '#282c34', 'slate3': '#2f343d',
    'slate4': '#404652', 'slate5': '#484e58', 'slate6': '#5d6470',
    # steel
    'steel0': '#6c737e', 'steel1': '#8a929e', 'steel2': '#a3abb5', 'steel3': '#bcc3cc', 'steel4': '#d9dee4',
    # hazard / signal
    'orange': '#e1831b', 'orange_d': '#b5650f', 'yellow': '#ffbb2b', 'yellow_d': '#e59b0b',
    'red': '#cc181c', 'red_d': '#8e0e12', 'red_l': '#ff4a3a', 'white': '#f6f6f4', 'black': '#0c0d10',
    'green': '#2ecc4a', 'green_l': '#8cff9c', 'green_d': '#17722a', 'amber': '#ffb020', 'amber_l': '#ffe08a',
    'cyan': '#38d4ff', 'blue': '#2a5ca8', 'blue_d': '#1a3a72', 'blue_l': '#5f93e0',
    # beige office plastic
    'beige0': '#7d735a', 'beige1': '#a09576', 'beige2': '#bdb393', 'beige3': '#d2c9aa', 'beige4': '#e3dcc1',
    'beige5': '#efe9d3',
    # dark walnut wood
    'wood0': '#2a180c', 'wood1': '#3b2414', 'wood2': '#4a2e19', 'wood3': '#5a3920', 'wood4': '#6b4529',
    'wood5': '#7e5532',
    # brass
    'brass0': '#5e4515', 'brass1': '#8a6a26', 'brass2': '#b48d3a', 'brass3': '#d8b45a', 'brass4': '#f3dc8e',
    # paper
    'paper0': '#bdb6a2', 'paper1': '#dcd6c4', 'paper2': '#eeeadd', 'paper3': '#fbf9f2',
    # OfficeOS 98
    'teal': '#008080', 'teal_d': '#006060', 'navy': '#000080', 'win_blue': '#1084d0', 'win_grey': '#c0c0c0',
    'win_grey_d': '#808080',
}


def C(c, a=255):
    """Normalise a colour to an RGBA tuple."""
    if isinstance(c, str):
        c = P.get(c, c)
        c = c.lstrip('#')
        if len(c) == 3:
            c = c[0] * 2 + c[1] * 2 + c[2] * 2
        return (int(c[0:2], 16), int(c[2:4], 16), int(c[4:6], 16), a)
    if len(c) == 3:
        return (c[0], c[1], c[2], a)
    return tuple(c)


def shade(c, k):
    r, g, b, a = C(c)
    return (max(0, min(255, int(r * k))), max(0, min(255, int(g * k))), max(0, min(255, int(b * k))), a)


def mix(c0, c1, t):
    a, b = C(c0), C(c1)
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(4))


# --------------------------------------------------------------------------------------------
# 3x5 pixel font (+ a few Cyrillic glyphs used on labels)
# --------------------------------------------------------------------------------------------
F35 = {
    'A': ["010", "101", "111", "101", "101"], 'B': ["110", "101", "110", "101", "110"],
    'C': ["011", "100", "100", "100", "011"], 'D': ["110", "101", "101", "101", "110"],
    'E': ["111", "100", "110", "100", "111"], 'F': ["111", "100", "110", "100", "100"],
    'G': ["011", "100", "101", "101", "011"], 'H': ["101", "101", "111", "101", "101"],
    'I': ["111", "010", "010", "010", "111"], 'J': ["001", "001", "001", "101", "010"],
    'K': ["101", "101", "110", "101", "101"], 'L': ["100", "100", "100", "100", "111"],
    'M': ["101", "111", "111", "101", "101"], 'N': ["110", "101", "101", "101", "101"],
    'O': ["010", "101", "101", "101", "010"], 'P': ["110", "101", "110", "100", "100"],
    'Q': ["010", "101", "101", "110", "011"], 'R': ["110", "101", "110", "101", "101"],
    'S': ["011", "100", "010", "001", "110"], 'T': ["111", "010", "010", "010", "010"],
    'U': ["101", "101", "101", "101", "111"], 'V': ["101", "101", "101", "101", "010"],
    'W': ["101", "101", "111", "111", "101"], 'X': ["101", "101", "010", "101", "101"],
    'Y': ["101", "101", "010", "010", "010"], 'Z': ["111", "001", "010", "100", "111"],
    '0': ["111", "101", "101", "101", "111"], '1': ["010", "110", "010", "010", "111"],
    '2': ["110", "001", "010", "100", "111"], '3': ["110", "001", "010", "001", "110"],
    '4': ["101", "101", "111", "001", "001"], '5': ["111", "100", "110", "001", "110"],
    '6': ["011", "100", "111", "101", "111"], '7': ["111", "001", "010", "010", "010"],
    '8': ["111", "101", "111", "101", "111"], '9': ["111", "101", "111", "001", "110"],
    ' ': ["000"] * 5, '-': ["000", "000", "111", "000", "000"], '.': ["000", "000", "000", "000", "010"],
    ':': ["000", "010", "000", "010", "000"], '/': ["001", "001", "010", "100", "100"],
    '!': ["010", "010", "010", "000", "010"], '+': ["000", "010", "111", "010", "000"],
    '>': ["100", "010", "001", "010", "100"], '<': ["001", "010", "100", "010", "001"],
    '°': ["010", "101", "010", "000", "000"], '_': ["000", "000", "000", "000", "111"],
    # Cyrillic
    'А': ["010", "101", "111", "101", "101"], 'Б': ["111", "100", "110", "101", "110"],
    'В': ["110", "101", "110", "101", "110"], 'Г': ["111", "100", "100", "100", "100"],
    'Д': ["011", "101", "101", "111", "101"], 'Е': ["111", "100", "110", "100", "111"],
    'Ж': ["101", "111", "010", "111", "101"], 'З': ["110", "001", "010", "001", "110"],
    'И': ["101", "101", "111", "111", "101"], 'К': ["101", "101", "110", "101", "101"],
    'Л': ["011", "101", "101", "101", "101"], 'М': ["101", "111", "111", "101", "101"],
    'Н': ["101", "101", "111", "101", "101"], 'О': ["010", "101", "101", "101", "010"],
    'П': ["111", "101", "101", "101", "101"], 'Р': ["110", "101", "110", "100", "100"],
    'С': ["011", "100", "100", "100", "011"], 'Т': ["111", "010", "010", "010", "010"],
    'У': ["101", "101", "011", "001", "110"], 'Ф': ["010", "111", "111", "010", "010"],
    'Х': ["101", "101", "010", "101", "101"], 'Ш': ["101", "101", "101", "111", "111"],
    'Э': ["110", "001", "011", "001", "110"], 'Ю': ["101", "111", "111", "111", "101"],
    'Я': ["011", "101", "011", "101", "101"], '№': ["1010", "1101", "1010", "1001", "1000"],
}


class Canvas:
    def __init__(self, w=256, h=256, bg='#282c34', seed=1):
        self.w, self.h = w, h
        self.a = np.zeros((h, w, 4), dtype=np.int32)
        self.a[:, :] = C(bg)
        self.rng = np.random.default_rng(seed)

    # ---------------------------------------------------------------- basic
    def px(self, x, y, c):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.a[int(y), int(x)] = C(c)

    def rect(self, x, y, w, h, c):
        x0, y0, x1, y1 = max(0, int(x)), max(0, int(y)), min(self.w, int(x + w)), min(self.h, int(y + h))
        if x1 > x0 and y1 > y0:
            self.a[y0:y1, x0:x1] = C(c)

    def hline(self, x, y, w, c):
        self.rect(x, y, w, 1, c)

    def vline(self, x, y, h, c):
        self.rect(x, y, 1, h, c)

    def outline(self, x, y, w, h, c):
        self.hline(x, y, w, c); self.hline(x, y + h - 1, w, c)
        self.vline(x, y, h, c); self.vline(x + w - 1, y, h, c)

    def bevel(self, x, y, w, h, hi, lo, inset=0):
        x += inset; y += inset; w -= 2 * inset; h -= 2 * inset
        self.hline(x, y, w - 1, hi); self.vline(x, y, h - 1, hi)
        self.hline(x + 1, y + h - 1, w - 1, lo); self.vline(x + w - 1, y + 1, h - 1, lo)

    def panel(self, x, y, w, h, base, hi=None, lo=None, edge=None, noise=0.0):
        """Raised panel: fill, 1px highlight top-left, shadow bottom-right, optional dark edge."""
        self.rect(x, y, w, h, base)
        if noise:
            self.noise(x, y, w, h, noise)
        if edge:
            self.outline(x, y, w, h, edge)
            x += 1; y += 1; w -= 2; h -= 2
        self.bevel(x, y, w, h, hi or shade(base, 1.18), lo or shade(base, 0.72))

    def inset_panel(self, x, y, w, h, base, edge=None):
        """Recessed panel (shadow top-left, highlight bottom-right)."""
        self.rect(x, y, w, h, base)
        if edge:
            self.outline(x, y, w, h, edge); x += 1; y += 1; w -= 2; h -= 2
        self.bevel(x, y, w, h, shade(base, 0.66), shade(base, 1.2))

    def noise(self, x, y, w, h, amp=0.05, seed=None, grain=1):
        rng = self.rng if seed is None else np.random.default_rng(seed)
        x0, y0, x1, y1 = max(0, int(x)), max(0, int(y)), min(self.w, int(x + w)), min(self.h, int(y + h))
        if x1 <= x0 or y1 <= y0:
            return
        gh, gw = (y1 - y0 + grain - 1) // grain, (x1 - x0 + grain - 1) // grain
        n = rng.uniform(1 - amp, 1 + amp, (gh, gw))
        n = np.repeat(np.repeat(n, grain, 0), grain, 1)[: y1 - y0, : x1 - x0]
        blk = self.a[y0:y1, x0:x1, :3].astype(np.float64) * n[..., None]
        self.a[y0:y1, x0:x1, :3] = np.clip(np.round(blk), 0, 255).astype(np.int32)

    def speckle(self, x, y, w, h, c, density=0.03, seed=None):
        rng = self.rng if seed is None else np.random.default_rng(seed)
        for yy in range(int(y), int(y + h)):
            for xx in range(int(x), int(x + w)):
                if rng.random() < density:
                    self.px(xx, yy, c)

    def tint(self, x, y, w, h, k):
        x0, y0, x1, y1 = max(0, int(x)), max(0, int(y)), min(self.w, int(x + w)), min(self.h, int(y + h))
        blk = self.a[y0:y1, x0:x1, :3].astype(np.float64) * k
        self.a[y0:y1, x0:x1, :3] = np.clip(np.round(blk), 0, 255).astype(np.int32)

    def grad_v(self, x, y, w, h, c0, c1, bands=None):
        bands = bands or h
        for i in range(h):
            t = math.floor(i * bands / h) / max(1, bands - 1)
            self.hline(x, y + i, w, mix(c0, c1, t))

    def grad_h(self, x, y, w, h, c0, c1, bands=None):
        bands = bands or w
        for i in range(w):
            t = math.floor(i * bands / w) / max(1, bands - 1)
            self.vline(x + i, y, h, mix(c0, c1, t))

    def line(self, x0, y0, x1, y1, c):
        x0, y0, x1, y1 = int(x0), int(y0), int(x1), int(y1)
        dx, dy = abs(x1 - x0), -abs(y1 - y0)
        sx, sy = (1 if x0 < x1 else -1), (1 if y0 < y1 else -1)
        err = dx + dy
        while True:
            self.px(x0, y0, c)
            if x0 == x1 and y0 == y1:
                break
            e2 = 2 * err
            if e2 >= dy:
                err += dy; x0 += sx
            if e2 <= dx:
                err += dx; y0 += sy

    def disc(self, cx, cy, r, c):
        for yy in range(int(cy - r - 1), int(cy + r + 2)):
            for xx in range(int(cx - r - 1), int(cx + r + 2)):
                if (xx + 0.5 - cx) ** 2 + (yy + 0.5 - cy) ** 2 <= r * r:
                    self.px(xx, yy, c)

    def ring(self, cx, cy, r, c, t=1.0):
        for yy in range(int(cy - r - 1), int(cy + r + 2)):
            for xx in range(int(cx - r - 1), int(cx + r + 2)):
                d = math.hypot(xx + 0.5 - cx, yy + 0.5 - cy)
                if r - t <= d <= r:
                    self.px(xx, yy, c)

    def round_rect(self, x, y, w, h, c, r=1):
        self.rect(x + r, y, w - 2 * r, h, c)
        self.rect(x, y + r, w, h - 2 * r, c)
        if r > 1:
            for i in range(1, r):
                self.rect(x + r - i, y + i, w - 2 * (r - i), h - 2 * i, c)

    # ---------------------------------------------------------------- text
    @staticmethod
    def text_w(s, scale=1, sp=1):
        w = 0
        for ch in s:
            g = F35.get(ch.upper(), F35[' '])
            w += (len(g[0]) + sp) * scale
        return max(0, w - sp * scale)

    def text(self, x, y, s, c, scale=1, sp=1, shadow=None):
        if shadow:
            self.text(x + scale, y + scale, s, shadow, scale, sp)
        cx = x
        for ch in s:
            g = F35.get(ch.upper(), F35.get(ch, F35[' ']))
            for r, row in enumerate(g):
                for k, bit in enumerate(row):
                    if bit == '1':
                        self.rect(cx + k * scale, y + r * scale, scale, scale, c)
            cx += (len(g[0]) + sp) * scale

    def text_c(self, cx, y, s, c, scale=1, sp=1, shadow=None):
        self.text(cx - self.text_w(s, scale, sp) // 2, y, s, c, scale, sp, shadow)

    # ---------------------------------------------------------------- hardware details
    def screw(self, x, y, base='steel2', kind='phillips'):
        """3x3 screw head with dark rim pixel shadow (top-left origin)."""
        b = C(base)
        self.rect(x, y, 3, 3, b)
        self.px(x, y, shade(b, 1.25)); self.px(x + 2, y + 2, shade(b, 0.55))
        self.px(x + 2, y, shade(b, 0.8)); self.px(x, y + 2, shade(b, 0.8))
        if kind == 'phillips':
            self.px(x + 1, y + 1, shade(b, 0.45))
        elif kind == 'slot':
            self.px(x, y + 1, shade(b, 0.5)); self.px(x + 1, y + 1, shade(b, 0.5)); self.px(x + 2, y + 1, shade(b, 0.5))

    def bolt(self, x, y, base='steel2'):
        """4x4 hex bolt head."""
        b = C(base)
        self.rect(x + 1, y, 2, 4, b); self.rect(x, y + 1, 4, 2, b)
        self.px(x + 1, y, shade(b, 1.3)); self.px(x, y + 1, shade(b, 1.2))
        self.px(x + 3, y + 2, shade(b, 0.6)); self.px(x + 2, y + 3, shade(b, 0.55))
        self.px(x + 1, y + 1, shade(b, 1.15)); self.px(x + 2, y + 2, shade(b, 0.8))

    def rivet(self, x, y, base='steel2'):
        b = C(base)
        self.px(x, y, shade(b, 1.3)); self.px(x + 1, y, b); self.px(x, y + 1, b); self.px(x + 1, y + 1, shade(b, 0.55))

    def vents(self, x, y, w, h, n, horizontal=True, dark='black', base=None, gap=None):
        """n evenly spaced slots inside rect; each slot = dark line with a lit lip under it."""
        if horizontal:
            step = h / n
            for i in range(n):
                yy = int(y + i * step + step / 2 - 1)
                self.hline(x, yy, w, dark)
                self.hline(x + 1, yy + 1, w - 1, shade(dark, 2.2) if base is None else shade(base, 0.7))
                if base is not None:
                    self.hline(x, yy - 1, w, shade(base, 1.15))
        else:
            step = w / n
            for i in range(n):
                xx = int(x + i * step + step / 2 - 1)
                self.vline(xx, y, h, dark)
                self.vline(xx + 1, y + 1, h - 1, shade(dark, 2.2) if base is None else shade(base, 0.7))
                if base is not None:
                    self.vline(xx - 1, y, h, shade(base, 1.15))

    def holes(self, x, y, w, h, pitch=3, dark='black', hi=None, stagger=True):
        """Perforated speaker / intercom grille."""
        r = 0
        yy = y + 1
        while yy < y + h - 1:
            off = (pitch // 2) if (stagger and r % 2) else 0
            xx = x + 1 + off
            while xx < x + w - 1:
                self.px(xx, yy, dark)
                if hi:
                    self.px(xx + 1, yy + 1, hi)
                xx += pitch
            yy += pitch - (1 if stagger else 0)
            r += 1

    def led(self, x, y, c, size=2, on=True, halo=True, bg=None):
        c = C(c)
        if on:
            if halo:
                hc = mix(bg or shade(c, 0.35), c, 0.45)
                self.rect(x - 1, y, size + 2, size, hc); self.rect(x, y - 1, size, size + 2, hc)
            self.rect(x, y, size, size, c)
            self.px(x, y, mix(c, '#ffffff', 0.65))
        else:
            self.rect(x, y, size, size, shade(c, 0.32))
            self.px(x, y, shade(c, 0.5))

    def scratches(self, x, y, w, h, c, n=6, seed=None, maxlen=6):
        rng = self.rng if seed is None else np.random.default_rng(seed)
        for _ in range(n):
            sx, sy = x + rng.integers(0, max(1, w)), y + rng.integers(0, max(1, h))
            ln = rng.integers(2, maxlen + 1)
            dx = 1 if rng.random() < 0.5 else -1
            for i in range(ln):
                if x <= sx < x + w and y <= sy < y + h:
                    self.px(sx, sy, c)
                sx += dx
                if rng.random() < 0.4:
                    sy += 1

    def wear(self, x, y, w, h, c, density=0.08, depth=2, seed=None):
        """Chipped paint along the rect border."""
        rng = self.rng if seed is None else np.random.default_rng(seed)
        for xx in range(int(x), int(x + w)):
            for yy in range(int(y), int(y + h)):
                d = min(xx - x, yy - y, x + w - 1 - xx, y + h - 1 - yy)
                if d < depth and rng.random() < density * (depth - d) / depth:
                    self.px(xx, yy, c)

    def hazard(self, x, y, w, h, c0='yellow', c1='black', period=8, flip=False):
        for yy in range(h):
            for xx in range(w):
                k = (xx + (h - yy if flip else yy)) % period
                self.px(x + xx, y + yy, c0 if k < period // 2 else c1)

    # ---------------------------------------------------------------- materials
    def beige_plastic(self, x, y, w, h, base='beige3', seed=None, vents=False):
        self.rect(x, y, w, h, base)
        self.noise(x, y, w, h, 0.02, seed)
        self.speckle(x, y, w, h, shade(base, 0.96), 0.05, seed)
        self.speckle(x, y, w, h, shade(base, 1.03), 0.03, None if seed is None else seed + 1)

    def wood(self, x, y, w, h, seed=0, vertical=False, pal=None, knots=1):
        pal = [C(p) for p in (pal or ['wood1', 'wood2', 'wood3', 'wood4', 'wood3', 'wood2'])]
        rng = np.random.default_rng(seed)
        L, S = (h, w) if vertical else (w, h)  # L along grain, S across grain
        ph = rng.uniform(0, 6.28, 4)
        rows = np.zeros((S, L))
        for s in range(S):
            off = rng.normal(0, 0.15)
            for l in range(L):
                v = s * 0.55 + 1.6 * math.sin(l * 0.045 + ph[0] + s * 0.02) + 0.8 * math.sin(l * 0.13 + ph[1]) + off
                rows[s, l] = v
        kn = [(rng.uniform(0, L), rng.uniform(0, S), rng.uniform(2.0, 3.5)) for _ in range(knots)]
        for s in range(S):
            for l in range(L):
                v = rows[s, l]
                for (kl, ks, kr) in kn:
                    d = math.hypot((l - kl) * 0.5, s - ks)
                    if d < kr * 2.2:
                        v += (kr * 2.2 - d) * 0.9
                idx = int(math.floor(v)) % len(pal)
                col = pal[idx]
                frac = v - math.floor(v)
                if frac < 0.12:
                    col = shade(col, 0.82)
                xx, yy = (x + s, y + l) if vertical else (x + l, y + s)
                self.px(xx, yy, col)
        self.noise(x, y, w, h, 0.03, seed + 7)
        for (kl, ks, kr) in kn:
            kx, ky = (x + ks, y + kl) if vertical else (x + kl, y + ks)
            self.disc(kx, ky, 1.2, pal[0])

    def brushed(self, x, y, w, h, base='steel2', seed=None, vertical=False, amp=0.06):
        rng = self.rng if seed is None else np.random.default_rng(seed)
        self.rect(x, y, w, h, base)
        if vertical:
            for xx in range(int(w)):
                self.tint(x + xx, y, 1, h, 1 + rng.uniform(-amp, amp))
        else:
            for yy in range(int(h)):
                self.tint(x, y + yy, w, 1, 1 + rng.uniform(-amp, amp))
        self.noise(x, y, w, h, 0.02, None if seed is None else seed + 3)

    def enamel(self, x, y, w, h, base, seed=None, wear_col=None, scratch=True):
        self.rect(x, y, w, h, base)
        self.noise(x, y, w, h, 0.025, seed, grain=1)
        self.noise(x, y, w, h, 0.03, None if seed is None else seed + 5, grain=4)
        if scratch:
            self.scratches(x, y, w, h, shade(base, 1.16), max(2, w * h // 300), None if seed is None else seed + 9)
        if wear_col:
            self.wear(x, y, w, h, wear_col, 0.12, 2, None if seed is None else seed + 11)

    def carbon(self, x, y, w, h, c0='#1c1f24', c1='#2c313a', c2='#0f1114'):
        for yy in range(h):
            for xx in range(w):
                bx, by = (xx // 2), (yy // 2)
                cell = (bx + by) % 2
                inner = (xx + yy) % 2
                col = (c1 if inner else c0) if cell else (c0 if inner else c2)
                self.px(x + xx, y + yy, col)

    def felt(self, x, y, w, h, base, seed=None):
        self.rect(x, y, w, h, base)
        self.noise(x, y, w, h, 0.07, seed)
        self.noise(x, y, w, h, 0.04, None if seed is None else seed + 1, grain=2)

    def paper(self, x, y, w, h, base='paper3', lines=None, line_col='#9aa7b8', seed=None, margin=2):
        self.rect(x, y, w, h, base)
        self.noise(x, y, w, h, 0.015, seed)
        if lines:
            for i, yy in enumerate(range(y + margin + 1, y + h - margin, lines)):
                ln = w - 2 * margin - (int((seed or 0) * 7 + i * 5) % max(1, (w // 3)))
                self.hline(x + margin, yy, max(2, ln), line_col)

    def crop(self, x, y, w, h):
        return self.a[y:y + h, x:x + w].copy()

    def paste(self, arr, x, y):
        h, w = arr.shape[:2]
        self.a[y:y + h, x:x + w] = arr

    def image(self):
        return Image.fromarray(np.clip(self.a, 0, 255).astype(np.uint8), 'RGBA')

    def save(self, path):
        self.image().save(path, optimize=True)
