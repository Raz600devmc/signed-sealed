"""Writes generated assets into every loader project (forge-proj / neo-proj / fabric-proj if present)."""
import json
import os
from collections import OrderedDict

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..', '..'))
PROJECTS = [
    ('forge-proj', 'forge:obj'),
    ('neo-proj', 'neoforge:obj'),
    ('fabric-proj', None),  # Fabric has no OBJ loader in vanilla; only textures are synced if the project exists
]


def asset_dirs():
    for proj, loader in PROJECTS:
        d = os.path.join(ROOT, proj, 'src', 'main', 'resources', 'assets', 'signedsealed')
        if os.path.isdir(d):
            yield proj, loader, d


def write_text(rel, text):
    for proj, loader, d in asset_dirs():
        if loader is None and rel.startswith('models'):
            continue
        p = os.path.join(d, rel)
        os.makedirs(os.path.dirname(p), exist_ok=True)
        with open(p, 'w', encoding='utf-8', newline='\n') as f:
            f.write(text)


def write_png(rel, canvas):
    for proj, loader, d in asset_dirs():
        p = os.path.join(d, rel)
        os.makedirs(os.path.dirname(p), exist_ok=True)
        canvas.save(p)


def mtl(atlas):
    return 'newmtl %s\nKd 1.0 1.0 1.0\nmap_Kd signedsealed:block/%s\n' % (atlas, atlas)


def write_model_json(name, atlas, render_type=None):
    """Keeps the hand-tuned `display` transforms of the existing wrapper, swaps texture/particle."""
    for proj, loader, d in asset_dirs():
        if loader is None:
            continue
        p = os.path.join(d, 'models', 'block', name + '.json')
        old = {}
        if os.path.exists(p):
            with open(p, encoding='utf-8') as f:
                old = json.load(f, object_pairs_hook=OrderedDict)
        j = OrderedDict()
        j['loader'] = loader
        j['model'] = 'signedsealed:models/block/%s.obj' % name
        j['flip_v'] = True
        j['automatic_culling'] = False
        j['shade_quads'] = True
        if render_type:
            j['render_type'] = render_type
        j['textures'] = OrderedDict([('particle', 'signedsealed:block/%s' % atlas)])
        if 'display' in old:
            j['display'] = old['display']
        with open(p, 'w', encoding='utf-8', newline='\n') as f:
            json.dump(j, f, indent=2)
            f.write('\n')
