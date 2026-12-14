"""Tiny procedural mesh builder -> Wavefront OBJ for Forge/NeoForge `obj` loaders.

Units: model pixels (0..16 = one block). Written OBJ is in blocks (0..1).
Faces are emitted counter-clockwise seen from outside, so the Newell normal written as `vn`
always points outward (MC culls back faces).

Facing convention (matches blockstates): the FRONT of every block is NORTH = -Z.
Texture orientation per face (texture 'up' / 'right' as seen by a viewer looking at the face):
  n(-Z): right=-X up=+Y | s(+Z): right=+X up=+Y | e(+X): right=-Z up=+Y | w(-X): right=+Z up=+Y
  u(+Y): right=-X up=+Z (front edge at the bottom of the image) | d(-Y): right=-X up=-Z
"""
import math
from contextlib import contextmanager
import numpy as np

BASIS = {
    'n': ((-1, 0, 0), (0, 1, 0)), 's': ((1, 0, 0), (0, 1, 0)),
    'e': ((0, 0, -1), (0, 1, 0)), 'w': ((0, 0, 1), (0, 1, 0)),
    'u': ((-1, 0, 0), (0, 0, 1)), 'd': ((-1, 0, 0), (0, 0, -1)),
}
# corner index = xbit + 2*ybit + 4*zbit
HEX_FACES = {
    'u': (2, 6, 7, 3), 'd': (4, 0, 1, 5), 'n': (3, 1, 0, 2),
    's': (6, 4, 5, 7), 'w': (2, 0, 4, 6), 'e': (7, 5, 1, 3),
}


class M:
    """Material/UV spec: region name or (x, y, w, h) atlas-pixel rect.

    mode 'tile': constant texel density (d atlas px per model px), faces bigger than the
                 region are split into repeating tiles.
    mode 'fit' : stretch the whole region over the face (decals, screens, labels).
    """

    def __init__(self, region, mode='tile', rot=0, fu=False, fv=False, d=None, sub=None):
        self.region, self.mode, self.rot, self.fu, self.fv, self.d, self.sub = region, mode, rot, fu, fv, d, sub

    def fit(self, rot=None):
        return M(self.region, 'fit', self.rot if rot is None else rot, self.fu, self.fv, self.d, self.sub)


def F(region, rot=0, fu=False, fv=False):
    return M(region, 'fit', rot, fu, fv)


def newell(pts):
    n = np.zeros(3)
    for i in range(len(pts)):
        a, b = np.asarray(pts[i], float), np.asarray(pts[(i + 1) % len(pts)], float)
        n += [(a[1] - b[1]) * (a[2] + b[2]), (a[2] - b[2]) * (a[0] + b[0]), (a[0] - b[0]) * (a[1] + b[1])]
    ln = np.linalg.norm(n)
    return n / ln if ln > 1e-12 else None


def dom_face(n):
    i = int(np.argmax(np.abs(n)))
    return [('w', 'e'), ('d', 'u'), ('n', 's')][i][1 if n[i] > 0 else 0]


def rotm(axis, deg):
    a = math.radians(deg)
    c, s = math.cos(a), math.sin(a)
    R = np.eye(4)
    if axis == 'x':
        R[1:3, 1:3] = [[c, -s], [s, c]]
    elif axis == 'y':
        R[0, 0], R[0, 2], R[2, 0], R[2, 2] = c, s, -s, c
    else:
        R[0:2, 0:2] = [[c, -s], [s, c]]
    return R


def trans(x, y, z):
    T = np.eye(4)
    T[:3, 3] = [x, y, z]
    return T


class Mesh:
    def __init__(self, name, atlas, regions, size=(256, 256), density=6):
        self.name, self.atlas, self.regions = name, atlas, regions
        self.W, self.H = size
        self.D = density
        self.faces = []  # (pos list, uv list)
        self.stack = [np.eye(4)]

    # ------------------------------------------------------------ transforms
    @contextmanager
    def xf(self, T):
        self.stack.append(self.stack[-1] @ T)
        try:
            yield
        finally:
            self.stack.pop()

    def rot(self, axis, deg, pivot=(0, 0, 0)):
        px, py, pz = pivot
        return self.xf(trans(px, py, pz) @ rotm(axis, deg) @ trans(-px, -py, -pz))

    def move(self, x, y, z):
        return self.xf(trans(x, y, z))

    def _T(self, p):
        v = self.stack[-1] @ np.array([p[0], p[1], p[2], 1.0])
        return (v[0], v[1], v[2])

    # ------------------------------------------------------------ regions / uv
    def reg(self, r):
        if isinstance(r, str):
            return self.regions[r]
        return r

    def _project(self, pts, face):
        U, V = BASIS[face]
        return [(p[0] * U[0] + p[1] * U[1] + p[2] * U[2], p[0] * V[0] + p[1] * V[1] + p[2] * V[2]) for p in pts]

    def _uv(self, pts, mat, face=None, bounds=None):
        n = newell(pts)
        face = face or dom_face(n)
        uv = self._project(pts, face)
        rx, ry, rw, rh = self.reg(mat.region)
        if mat.sub:  # sub-rect of region in normalised coords
            sx0, sy0, sx1, sy1 = mat.sub
            rx, ry, rw, rh = rx + rw * sx0, ry + rh * sy0, rw * (sx1 - sx0), rh * (sy1 - sy0)
        us, vs = [a for a, _ in uv], [b for _, b in uv]
        u0, u1, v0, v1 = bounds if bounds else (min(us), max(us), min(vs), max(vs))
        out = []
        if mat.mode == 'fit':
            eps_u = min(0.25, rw * 0.04)
            eps_v = min(0.25, rh * 0.04)
            for (u, v) in uv:
                s = (u - u0) / (u1 - u0) if u1 > u0 else 0.0
                t = (v1 - v) / (v1 - v0) if v1 > v0 else 0.0
                if mat.fu:
                    s = 1 - s
                if mat.fv:
                    t = 1 - t
                r = mat.rot % 360
                if r == 90:
                    s, t = t, 1 - s
                elif r == 180:
                    s, t = 1 - s, 1 - t
                elif r == 270:
                    s, t = 1 - t, s
                out.append((rx + eps_u + s * (rw - 2 * eps_u), ry + eps_v + t * (rh - 2 * eps_v)))
        else:
            d = mat.d or self.D
            aw, ah = rw - 2, rh - 2
            su, sv = (u1 - u0) * d, (v1 - v0) * d
            ku = min(1.0, aw / su) if su > 0 else 1.0
            kv = min(1.0, ah / sv) if sv > 0 else 1.0
            su, sv = su * ku, sv * kv
            offu = (u0 * d * 0.73 + v0 * d * 0.31) % max(1e-6, aw - su) if aw - su > 0.5 else 0.0
            offv = (v1 * d * 0.57 + u0 * d * 0.19) % max(1e-6, ah - sv) if ah - sv > 0.5 else 0.0
            offu, offv = round(offu), round(offv)
            for (u, v) in uv:
                out.append((rx + 1 + offu + (u - u0) * d * ku, ry + 1 + offv + (v1 - v) * d * kv))
        return out

    # ------------------------------------------------------------ primitives
    def poly(self, pts, mat, face=None, bounds=None, double=False):
        """pts: CCW from outside, local coords. UV is computed in local space, then transformed."""
        uv = self._uv(pts, mat, face, bounds)
        wp = [self._T(p) for p in pts]
        if newell(wp) is None:
            return
        self.faces.append((wp, uv))
        if double:
            self.faces.append((wp[::-1], uv[::-1]))

    def quad_split(self, pts, mat, face, nu, nv):
        """Split an (assumed planar, parallelogram) quad into nu x nv tiles for tile-mode repetition."""
        p0, p1, p2, p3 = [np.asarray(p, float) for p in pts]
        for i in range(nu):
            for j in range(nv):
                def P(a, b):
                    top = p0 + (p3 - p0) * a
                    bot = p1 + (p2 - p1) * a
                    return tuple(top + (bot - top) * b)
                a0, a1, b0, b1 = i / nu, (i + 1) / nu, j / nv, (j + 1) / nv
                self.poly([P(a0, b0), P(a0, b1), P(a1, b1), P(a1, b0)], mat, face)

    def face(self, pts, mat, face):
        if mat is None:
            return
        if mat.mode == 'tile':
            uv = self._project(pts, face)
            us, vs = [a for a, _ in uv], [b for _, b in uv]
            rx, ry, rw, rh = self.reg(mat.region)
            d = mat.d or self.D
            nu = max(1, math.ceil((max(us) - min(us)) * d / (rw - 2) - 1e-6))
            nv = max(1, math.ceil((max(vs) - min(vs)) * d / (rh - 2) - 1e-6))
            if nu > 1 or nv > 1:
                # pts order for box faces: (top-left-ish, bottom, ...) -> split generic
                self.quad_split(pts, mat, face, nu, nv)
                return
        self.poly(pts, mat, face)

    def box(self, x0, y0, z0, x1, y1, z1, mat, skip='', **over):
        """Axis aligned box. mat: default M; over: per-face overrides n/s/e/w/u/d (None = omit)."""
        x0, x1 = min(x0, x1), max(x0, x1)
        y0, y1 = min(y0, y1), max(y0, y1)
        z0, z1 = min(z0, z1), max(z0, z1)
        c = [(x1 if i & 1 else x0, y1 if i & 2 else y0, z1 if i & 4 else z0) for i in range(8)]
        for f, idx in HEX_FACES.items():
            if f in skip:
                continue
            m = over.get(f, mat)
            if m is None:
                continue
            pts = [c[i] for i in idx]
            if newell(pts) is None:
                continue
            self.face(pts, m, f)

    def hexa(self, c, mat, skip='', **over):
        """General 8-corner solid; c[i] with i = xbit + 2*ybit + 4*zbit (like a box)."""
        for f, idx in HEX_FACES.items():
            if f in skip:
                continue
            m = over.get(f, mat)
            if m is None:
                continue
            pts = [c[i] for i in idx]
            # drop collapsed edges -> triangle
            uniq = []
            for p in pts:
                if not uniq or np.linalg.norm(np.subtract(p, uniq[-1])) > 1e-9:
                    uniq.append(p)
            if len(uniq) > 1 and np.linalg.norm(np.subtract(uniq[0], uniq[-1])) < 1e-9:
                uniq.pop()
            if len(uniq) < 3 or newell(uniq) is None:
                continue
            self.poly(uniq, m, None if m.mode == 'fit' else None)

    def _axis_pt(self, axis, a, b, h):
        if axis == 'z':
            return (a, b, h)
        if axis == 'y':
            return (b, h, a)
        return (h, a, b)

    def prism(self, prof, axis, h0, h1, side, cap1=None, cap0=None, wrap=False):
        """Extrude convex profile (CCW seen from +axis; profile coords (a,b): z->(x,y), y->(z,x), x->(y,z))."""
        n = len(prof)
        P0 = [self._axis_pt(axis, a, b, h0) for a, b in prof]
        P1 = [self._axis_pt(axis, a, b, h1) for a, b in prof]
        for i in range(n):
            j = (i + 1) % n
            q = [P0[i], P0[j], P1[j], P1[i]]
            if side is None:
                continue
            if wrap:
                rx, ry, rw, rh = self.reg(side.region)
                # wrap strip: u along circumference, v along axis (axis up -> image up)
                u0, u1 = rx + rw * i / n, rx + rw * (i + 1) / n
                uv = [(u0, ry + rh), (u1, ry + rh), (u1, ry), (u0, ry)]
                wp = [self._T(p) for p in q]
                if newell(wp) is not None:
                    self.faces.append((wp, uv))
            else:
                self.poly(q, side)

        def cap(pts, m):
            if m is None:
                return
            n_ = newell(pts)
            f = dom_face(n_)
            uv = self._project(pts, f)
            us, vs = [a for a, _ in uv], [b for _, b in uv]
            bnd = (min(us), max(us), min(vs), max(vs))
            k = 1
            while k + 1 < len(pts):
                if k + 2 < len(pts):
                    self.poly([pts[0], pts[k], pts[k + 1], pts[k + 2]], m, f, bnd)
                    k += 2
                else:
                    self.poly([pts[0], pts[k], pts[k + 1]], m, f, bnd)
                    k += 1
        cap(P1, cap1)
        cap(P0[::-1], cap0)

    def cyl(self, ca, cb, r, axis, h0, h1, n, side, cap1=None, cap0=None, wrap=True, phase=None):
        phase = (math.pi / n) if phase is None else phase
        prof = [(ca + r * math.cos(phase + 2 * math.pi * i / n), cb + r * math.sin(phase + 2 * math.pi * i / n)) for i in range(n)]
        self.prism(prof, axis, h0, h1, side, cap1, cap0, wrap)

    def cbox(self, x0, y0, z0, x1, y1, z1, c, axis, side, cap1=None, cap0=None):
        """Box chamfered along the 4 edges parallel to `axis`."""
        if axis == 'z':
            a0, a1, b0, b1, h0, h1 = x0, x1, y0, y1, z0, z1
        elif axis == 'y':
            a0, a1, b0, b1, h0, h1 = z0, z1, x0, x1, y0, y1
        else:
            a0, a1, b0, b1, h0, h1 = y0, y1, z0, z1, x0, x1
        prof = [(a0 + c, b0), (a1 - c, b0), (a1, b0 + c), (a1, b1 - c), (a1 - c, b1), (a0 + c, b1), (a0, b1 - c), (a0, b0 + c)]
        self.prism(prof, axis, h0, h1, side, cap1, cap0)

    # ------------------------------------------------------------ output
    def stats(self):
        pts = [p for f, _ in self.faces for p in f]
        a = np.array(pts)
        return a.min(0), a.max(0), len(self.faces)

    def to_obj(self, header=''):
        vmap, tmap, nmap = {}, {}, {}
        vl, tl, nl, fl = [], [], [], []

        def fmt(x, nd):
            s = ('%.' + str(nd) + 'f') % x
            s = s.rstrip('0').rstrip('.') if '.' in s else s
            return '0' if s in ('-0', '') else s

        def idx(mp, lst, key, line):
            if key not in mp:
                mp[key] = len(lst) + 1
                lst.append(line)
            return mp[key]

        for pts, uvs in self.faces:
            n = newell(pts)
            nk = tuple(fmt(c, 4) for c in n)
            ni = idx(nmap, nl, nk, 'vn ' + ' '.join(nk))
            refs = []
            for p, t in zip(pts, uvs):
                vk = tuple(fmt(c / 16.0, 5) for c in p)
                vi = idx(vmap, vl, vk, 'v ' + ' '.join(vk))
                tk = (fmt(t[0] / self.W, 5), fmt(1.0 - t[1] / self.H, 5))
                ti = idx(tmap, tl, tk, 'vt ' + ' '.join(tk))
                refs.append('%d/%d/%d' % (vi, ti, ni))
            fl.append('f ' + ' '.join(refs))
        out = ['# Signed & Sealed - %s (generated by tools/modelgen, do not edit by hand)' % self.name]
        if header:
            out.append('# ' + header)
        out += ['mtllib %s.mtl' % self.atlas, 'o %s' % self.name]
        out += vl + tl + nl + ['usemtl %s' % self.atlas] + fl
        return '\n'.join(out) + '\n'
