"""Builds every Signed & Sealed office block model + texture atlas.

Usage:  python tools/modelgen/build_all.py [module ...] [--preview DIR] [--no-write]
Each module in tools/modelgen/blocks exposes ATLAS, R (regions), paint() -> Canvas, build() -> {model: Mesh}
and optionally RENDER_TYPE / ATLAS_SIZE.
"""
import importlib
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

from ssgen import out  # noqa: E402

MODULES = ['computer', 'printer', 'shredder', 'scanner', 'mailbox', 'id_reader', 'ticket_gate',
           'archive_shelf', 'filing_cabinet', 'shutter_window', 'alarm', 'inspector_desk',
           'parcel_locker', 'newsstand', 'queue_terminal', 'queue_display']


def main(argv):
    preview = None
    write = True
    mods = []
    i = 0
    while i < len(argv):
        a = argv[i]
        if a == '--preview':
            preview = argv[i + 1]; i += 2; continue
        if a == '--no-write':
            write = False; i += 1; continue
        mods.append(a); i += 1
    mods = mods or MODULES
    report = []
    for name in mods:
        mod = importlib.import_module('blocks.' + name)
        canvas = mod.paint()
        meshes = mod.build()
        rt = getattr(mod, 'RENDER_TYPE', None)
        if write:
            out.write_png('textures/block/%s.png' % mod.ATLAS, canvas)
            out.write_text('models/block/%s.mtl' % mod.ATLAS, out.mtl(mod.ATLAS))
        if preview:
            os.makedirs(preview, exist_ok=True)
            canvas.save(os.path.join(preview, mod.ATLAS + '.png'))
        for mname, mesh in meshes.items():
            text = mesh.to_obj()
            mn, mx, nf = mesh.stats()
            bmin, bmax = getattr(mod, 'BOUNDS', ((0, 0, 0), (16, 16, 16)))
            ok = all(mn[k] >= bmin[k] - 1e-6 and mx[k] <= bmax[k] + 1e-6 for k in range(3))
            report.append('%-24s %6.1f KB %5d faces  min=(%5.2f %5.2f %5.2f) max=(%5.2f %5.2f %5.2f) %s' % (
                mname, len(text.encode()) / 1024, nf, *mn, *mx, 'OK' if ok else 'OUT OF BOUNDS!'))
            if write:
                out.write_text('models/block/%s.obj' % mname, text)
                out.write_model_json(mname, mod.ATLAS, rt)
            if preview:
                with open(os.path.join(preview, mname + '.obj'), 'w', newline='\n') as f:
                    f.write(text)
                with open(os.path.join(preview, mname + '.atlas'), 'w') as f:
                    f.write(mod.ATLAS)
        if hasattr(mod, 'check'):
            for line in mod.check(meshes):
                report.append('   check: ' + line)
    print('\n'.join(report))


if __name__ == '__main__':
    main(sys.argv[1:])
