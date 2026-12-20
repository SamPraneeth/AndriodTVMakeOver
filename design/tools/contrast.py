import json, sys, re, pathlib
from PIL import Image
d = pathlib.Path(sys.argv[1])
def lum(c):
    def ch(v):
        v /= 255; return v/12.92 if v <= 0.03928 else ((v+0.055)/1.055)**2.4
    r, g, b = c[:3]; return 0.2126*ch(r)+0.7152*ch(g)+0.0722*ch(b)
def ratio(a, b):
    la, lb = sorted([lum(a), lum(b)], reverse=True); return (la+0.05)/(lb+0.05)
summary = {}
for j in sorted(x for x in d.glob('*.json') if x.stem != 'summary'):
    runs = json.loads(j.read_text()); img = Image.open(d/(j.stem+'-notext.png')).convert('RGB'); px = img.load()
    worst = []
    for r in runs:
        m = re.findall(r'[\d.]+', r['c']); tc = tuple(int(float(v)) for v in m[:3])
        x0, y0 = max(0,int(r['x'])), max(0,int(r['y'])); x1, y1 = min(1919,int(r['x']+r['w'])), min(1079,int(r['y']+r['h']))
        vals = []
        for y in range(y0, y1+1, 2):
            for x in range(x0, x1+1, 2): vals.append(px[x, y])
        if not vals: continue
        # worst case: background pixel giving the lowest contrast (98th percentile to skip stray edges)
        rs = sorted(ratio(tc, v) for v in vals)
        k = rs[int(len(rs)*0.02)]
        large = r['fs'] >= 24 and r['fw'] >= 700 or r['fs'] >= 32
        worst.append((round(k,2), r['t'], r['fs'], large))
    worst.sort()
    fails = [w for w in worst if w[0] < (3 if w[3] else 4.5)]
    summary[j.stem] = dict(min=worst[0], fails=fails, n=len(worst))
    print(j.stem, 'texts', len(worst), 'lowest', worst[:3], 'fails', len(fails))
    for f in fails: print('   FAIL', f)
json.dump(summary, open(d/'summary.json','w'), indent=1)
