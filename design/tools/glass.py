"""Glass look for Sam's TV home screen. Same content and v2 fixes, restyled as frosted
panels floating over a full-bleed movie backdrop. Writes .dc.html canvas boards and
standalone HTML. Original art only (gradients and simple shapes)."""
import json, random, pathlib, sys

OUT = pathlib.Path(sys.argv[1] if len(sys.argv) > 1 else '/home/user/glass/project')
STATIC = pathlib.Path(sys.argv[2] if len(sys.argv) > 2 else '/home/user/glass/static')
OUT.mkdir(parents=True, exist_ok=True); STATIC.mkdir(parents=True, exist_ok=True)

EO = 'cubic-bezier(.23,1,.32,1)'
CSS = f"""body{{margin:0;font-family:'Inter',system-ui,sans-serif;-webkit-font-smoothing:antialiased}}
button,a{{font:inherit;color:inherit;background:none;border:0;padding:0;cursor:pointer;text-align:left;text-decoration:none}}
.g{{background:rgba(14,18,30,.67);-webkit-backdrop-filter:blur(36px) saturate(150%);backdrop-filter:blur(36px) saturate(150%);border:1px solid rgba(255,255,255,.16);box-shadow:inset 0 1px 0 rgba(255,255,255,.28),inset 0 -1px 0 rgba(255,255,255,.05),0 24px 60px -20px rgba(0,0,0,.55);position:relative;overflow:hidden}}
.g::before{{content:'';position:absolute;inset:0;border-radius:inherit;background:linear-gradient(140deg,rgba(255,255,255,.14) 0%,rgba(255,255,255,0) 38%);pointer-events:none}}
.gl{{background:rgba(22,28,44,.64);-webkit-backdrop-filter:blur(24px);backdrop-filter:blur(24px);border:1px solid rgba(255,255,255,.18);box-shadow:inset 0 1px 0 rgba(255,255,255,.25)}}
.f{{position:relative;overflow:hidden;transition:transform 220ms {EO},box-shadow 220ms {EO}}}
.f::after{{content:'';position:absolute;inset:-2px;border-radius:inherit;background:linear-gradient(105deg,rgba(255,255,255,0) 30%,rgba(255,255,255,.38) 50%,rgba(255,255,255,0) 70%);transform:translateX(-130%);pointer-events:none}}
.f:hover,.f:focus-visible,.f.on{{transform:translateY(-8px) scale(1.06);box-shadow:0 0 0 4px #0B1220,0 0 0 8px #FFFFFF,0 28px 60px -12px rgba(0,0,0,.6),0 0 48px rgba(190,215,255,.45);outline:none;z-index:3}}
.f:hover::after,.f:focus-visible::after{{transform:translateX(130%);transition:transform 700ms {EO}}}
.px{{transition:transform 320ms {EO}}}
.f:hover .px,.f:focus-visible .px,.f.on .px{{transform:scale(1.08) translate(-5px,-4px)}}
.r{{transition:background-color 160ms ease-out,box-shadow 160ms ease-out,transform 160ms {EO}}}
.r:hover,.r:focus-visible,.r.on{{background:rgba(255,255,255,.16);box-shadow:0 0 0 4px #0B1220,0 0 0 8px #FFFFFF,0 0 32px rgba(190,215,255,.35);transform:translateY(-2px) scale(1.02);outline:none}}
.n{{transition:box-shadow 160ms ease-out}}
.n:hover,.n:focus-visible{{box-shadow:0 0 0 4px #FFFFFF;outline:none}}
.cyc{{animation:cyc 12s infinite}}
.cyc::after{{animation:sw 12s infinite;animation-delay:inherit}}
@keyframes cyc{{0%{{transform:none;box-shadow:0 12px 30px -10px rgba(0,0,0,.5);animation-timing-function:{EO}}}1.8%,15%{{transform:translateY(-8px) scale(1.06);box-shadow:0 0 0 4px #0B1220,0 0 0 8px #FFFFFF,0 28px 60px -12px rgba(0,0,0,.6),0 0 48px rgba(190,215,255,.45)}}15%{{animation-timing-function:ease-out}}16.5%,100%{{transform:none;box-shadow:0 12px 30px -10px rgba(0,0,0,.5)}}}}
@keyframes sw{{0%{{transform:translateX(-130%);animation-timing-function:{EO}}}6%,100%{{transform:translateX(130%)}}}}
.cr{{animation:cr 6s infinite}}
@keyframes cr{{0%{{background:transparent;box-shadow:none;transform:none;animation-timing-function:{EO}}}3.6%,30%{{background:rgba(255,255,255,.16);box-shadow:0 0 0 4px #0B1220,0 0 0 8px #FFFFFF,0 0 32px rgba(190,215,255,.35);transform:translateY(-2px) scale(1.02)}}30%{{animation-timing-function:ease-out}}32.6%,100%{{background:transparent;box-shadow:none;transform:none}}}}
.rtf{{opacity:0;transition:opacity 160ms ease-out}}
.f:hover .rtf,.f:focus-visible .rtf,.f.on .rtf{{opacity:1}}
.cyc .rtf{{animation:rtv 12s infinite;animation-delay:inherit}}
@keyframes rtv{{0%{{opacity:0}}1.8%,15%{{opacity:1}}16.5%,100%{{opacity:0}}}}
.qz{{transition:transform 220ms {EO}}}
.qz:hover,.qz:focus-visible,.qz.on{{transform:scale(1.9);z-index:6}}
.pin{{position:absolute;width:44px;height:44px;border-radius:50%;background:#FFB020;color:#17152E;font-weight:800;font-size:22px;display:flex;align-items:center;justify-content:center;box-shadow:0 0 0 4px #fff,0 6px 14px rgba(0,0,0,.3);z-index:9}}
.solid .g,.solid .gl{{-webkit-backdrop-filter:none;backdrop-filter:none;background:#1A2133}}
.solid .gl{{background:#2A3247}}
@media (prefers-reduced-transparency:reduce){{.g,.gl{{-webkit-backdrop-filter:none;backdrop-filter:none;background:#1A2133}}.gl{{background:#2A3247}}}}
@media (prefers-reduced-motion:reduce){{.f,.r,.n,.px,.cyc,.cr,.cyc::after{{transition:none;animation:none}}.f:hover,.f:focus-visible,.f.on,.r:hover,.r:focus-visible,.r.on{{transform:none}}.f::after{{display:none}}.qz:hover,.qz.on{{transform:none}}.f:hover .px,.f.on .px{{transform:none}}}}"""
FONT = '<link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700;800&display=swap" rel="stylesheet">'

T1, T2 = '#FFFFFF', '#E3E8F0'   # primary and secondary text on glass

P = {
 'home': '<path d="M3 11l9-7 9 7v9a1 1 0 0 1-1 1h-5v-6h-6v6H4a1 1 0 0 1-1-1z"/>',
 'search': '<circle cx="11" cy="11" r="7"/><path d="M20 20l-4-4"/>',
 'film': '<rect x="3" y="4" width="18" height="16" rx="2"/><path d="M7 4v16M17 4v16M3 9h4M3 15h4M17 9h4M17 15h4"/>',
 'bookmark': '<path d="M6 3h12v18l-6-4-6 4z"/>',
 'input': '<rect x="3" y="8" width="18" height="12" rx="2"/><path d="M12 2v8M8.5 6.5L12 10l3.5-3.5"/>',
 'grid': '<rect x="4" y="4" width="7" height="7" rx="1.5"/><rect x="13" y="4" width="7" height="7" rx="1.5"/><rect x="4" y="13" width="7" height="7" rx="1.5"/><rect x="13" y="13" width="7" height="7" rx="1.5"/>',
 'sliders': '<path d="M4 6h10M18 6h2M4 12h4M12 12h8M4 18h12"/><circle cx="16" cy="6" r="2"/><circle cx="10" cy="12" r="2"/><circle cx="18" cy="18" r="2"/>',
 'mic': '<rect x="9" y="3" width="6" height="11" rx="3"/><path d="M5 11a7 7 0 0 0 14 0M12 18v3"/>',
 'plus': '<path d="M12 5v14M5 12h14"/>',
 'back': '<path d="M15 5l-7 7 7 7"/>',
 'down': '<path d="M6 9l6 6 6-6"/>',
 'ext': '<path d="M14 4h6v6M20 4l-9 9M18 14v5a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1h5"/>',
 'wifi': '<path d="M2 9a15 15 0 0 1 20 0M5 12.5a10 10 0 0 1 14 0M8.5 16a5 5 0 0 1 7 0"/><circle cx="12" cy="19.5" r=".8"/>',
 'chip': '<rect x="6" y="6" width="12" height="12" rx="2"/><path d="M9 2v4M15 2v4M9 18v4M15 18v4M2 9h4M2 15h4M18 9h4M18 15h4"/>',
 'lock': '<rect x="5" y="11" width="14" height="10" rx="2"/><path d="M8 11V7a4 4 0 0 1 8 0v4"/>',
 'check': '<circle cx="12" cy="12" r="9"/><path d="M8 12.5l2.8 2.8L16 10"/>',
 'circle': '<circle cx="12" cy="12" r="9"/>',
 'picture': '<rect x="3" y="5" width="18" height="12" rx="2"/><path d="M8 21h8M12 17v4"/>',
 'sound': '<path d="M4 9v6h4l5 4V5L8 9z"/><path d="M16.5 8.5a5 5 0 0 1 0 7M19 6a8.5 8.5 0 0 1 0 12"/>',
 'undo': '<path d="M9 14L4 9l5-5"/><path d="M4 9h11a5 5 0 0 1 0 10h-3"/>',
}
def ic(name, size=28, color='currentColor', sw=2.2, label=None):
    if name == 'play':
        return f'<svg viewBox="0 0 24 24" width="{size}" height="{size}" aria-hidden="true" style="flex-shrink: 0"><path d="M8 5l11 7-11 7z" fill="{color}"/></svg>'
    a = f'role="img" aria-label="{label}"' if label else 'aria-hidden="true"'
    return f'<svg viewBox="0 0 24 24" width="{size}" height="{size}" fill="none" stroke="{color}" stroke-width="{sw}" stroke-linecap="round" stroke-linejoin="round" {a} style="flex-shrink: 0">{P[name]}</svg>'

APPS = {'N': ('Netflix', '#F3D3DF'), 'P': ('Prime Video', '#D3E4FA'), 'Y': ('YouTube', '#FFD9D6'), 'S': ('Spotify', '#D5F1DE'), 'D': ('Disney+', '#E2E3FA'), 'X': ('Plex', '#FBEFD2')}
def appicon(k, size=44, radius=13, fs=20, ring=None):
    name, bg = APPS[k]
    sh = f'; box-shadow: {ring}' if ring else ''
    return f'<span role="img" aria-label="{name}" style="width: {size}px; height: {size}px; border-radius: {radius}px; background: {bg}; color: #17152E; font-size: {fs}px; font-weight: 800; display: flex; align-items: center; justify-content: center; flex-shrink: 0{sh}">{k}</span>'

POSTERS = [
 dict(rt='88%', t='Paper Kites', a='N', r='7.9', bg='linear-gradient(160deg,#FF9A8B,#FF6A88 55%,#B83B5E)', shape='<circle cx="125" cy="70" r="36" fill="#FFE3D3"/><path d="M40 150 L75 100 L110 150 L75 210Z" fill="rgba(255,255,255,0.6)"/>'),
 dict(rt='91%', t='Night Shift', a='P', r='8.1', bg='linear-gradient(160deg,#4B3B8F,#211A4A 60%,#0F0C26)', shape='<circle cx="130" cy="60" r="20" fill="#F6E7A8"/><path d="M0 270V190h25v-38h30v50h22v-75h33v62h25v-25h45v106Z" fill="#0B0920"/>'),
 dict(rt=None, t='Glasshouse', a='Y', r='7.6', bg='linear-gradient(160deg,#7FE0C3,#2E9C83 60%,#11594B)', shape='<circle cx="90" cy="125" r="66" fill="rgba(207,247,234,0.45)"/><path d="M90 72 C140 112 125 178 90 202 C55 178 40 112 90 72Z" fill="#1B6E5C"/>'),
 dict(rt='72%', t='Salt & Ember', a='N', r='7.4', bg='linear-gradient(160deg,#FFC371,#FF5F6D 55%,#6E1E4B)', shape='<circle cx="90" cy="148" r="50" fill="#FFE9B0"/><path d="M0 200 Q45 175 90 200 T180 200 V270 H0Z" fill="#5A1238"/>'),
 dict(rt='90%', t='Quiet Orbit', a='P', r='8.0', bg='linear-gradient(160deg,#A1C4FD,#5B7FE0 55%,#26306E)', shape='<circle cx="90" cy="115" r="42" fill="rgba(255,255,255,0.88)"/><path d="M15 130 Q90 90 165 130 Q90 155 15 130Z" fill="rgba(255,255,255,0.4)"/>'),
 dict(rt='95%', t='Harbor Lights', a='N', r='8.3', bg='linear-gradient(160deg,#2B1E5C,#A2386A)', shape='<circle cx="120" cy="80" r="30" fill="#FFC7B4"/><path d="M0 210 Q60 185 120 205 T180 200 V270 H0Z" fill="#44103A"/>'),
]

def qr_svg(size):
    rnd = random.Random(7); n = 25; cells = [[0]*n for _ in range(n)]
    def finder(x, y):
        for i in range(7):
            for j in range(7):
                cells[y+i][x+j] = 1 if (i in (0,6) or j in (0,6) or (2<=i<=4 and 2<=j<=4)) else 0
    for y in range(n):
        for x in range(n):
            cells[y][x] = 1 if rnd.random() < 0.48 else 0
    for (x, y) in [(0,0),(18,0),(0,18)]:
        for i in range(-1, 8):
            for j in range(-1, 8):
                if 0 <= y+i < n and 0 <= x+j < n: cells[y+i][x+j] = 0
        finder(x, y)
    d = ''.join(f'M{x+2} {y+2}h1v1h-1z' for y in range(n) for x in range(n) if cells[y][x])
    return f'<svg viewBox="0 0 29 29" width="{size}" height="{size}" role="img" aria-label="QR code for the IMDb page" style="display: block; shape-rendering: crispEdges"><rect width="29" height="29" fill="#FFFFFF"/><path d="{d}" fill="#17152E"/></svg>'

# ---------- backdrops (original art) ----------
def bg_tide(uid, blur=0, dim=0.0):
    rnd = random.Random(3)
    stars = ''.join(f'<circle cx="{rnd.randint(0,1920)}" cy="{rnd.randint(0,300)}" r="{rnd.choice([1.2,1.6,2])}" fill="#FFFFFF" opacity="{rnd.choice([.35,.5,.7])}"/>' for _ in range(70))
    f = f'filter: blur({blur}px); transform: scale(1.06);' if blur else ''
    d = f'<div aria-hidden="true" style="position: absolute; inset: 0; background: rgba(5,9,18,{dim})"></div>' if dim else ''
    return f'''<svg viewBox="0 0 1920 1080" width="1920" height="1080" aria-hidden="true" preserveAspectRatio="xMidYMid slice" style="position: absolute; inset: 0; display: block; {f}">
<defs>
<linearGradient id="sky{uid}" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#0A1A30"/><stop offset=".3" stop-color="#1E4560"/><stop offset=".45" stop-color="#7A6684"/><stop offset=".52" stop-color="#E89C76"/></linearGradient>
<radialGradient id="glow{uid}" cx="0.5" cy="0.5" r="0.5"><stop offset="0" stop-color="#FFD9A8" stop-opacity=".7"/><stop offset="1" stop-color="#FFD9A8" stop-opacity="0"/></radialGradient>
<linearGradient id="sea{uid}" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#2C4A5C"/><stop offset="1" stop-color="#06141D"/></linearGradient>
<linearGradient id="beam{uid}" x1="0" y1="0" x2="1" y2="0"><stop offset="0" stop-color="#FFE9C2" stop-opacity="0"/><stop offset="1" stop-color="#FFE9C2" stop-opacity=".38"/></linearGradient>
</defs>
<rect width="1920" height="1080" fill="url(#sky{uid})"/>
{stars}
<circle cx="1120" cy="540" r="300" fill="url(#glow{uid})"/>
<circle cx="1120" cy="520" r="54" fill="#FFE2BC"/>
<path d="M0 560 H1920 V1080 H0Z" fill="url(#sea{uid})"/>
<path d="M1010 578 h220 M1040 604 h160 M1066 634 h108 M1086 668 h68" stroke="#FFD9A8" stroke-width="5" stroke-linecap="round" opacity=".5"/>
<path d="M1196 566 Q1236 522 1284 528 Q1336 532 1372 566 Z" fill="#071019"/>
<path d="M1264 530 h30 l-5 -196 h-20 Z" fill="#0C1A26"/>
<rect x="1266" y="314" width="26" height="22" rx="4" fill="#FFE2A6"/>
<path d="M1266 324 L560 170 L560 470 Z" fill="url(#beam{uid})"/>
<path d="M1560 566 L1620 470 L1720 430 L1920 410 V1080 H1500 Z" fill="#06101A"/>
<path d="M0 860 Q480 820 960 860 T1920 850 V1080 H0Z" fill="#041019" opacity=".7"/>
</svg>{d}'''

def bg_aura(dim=0.0):
    d = f'<div aria-hidden="true" style="position: absolute; inset: 0; background: rgba(5,9,18,{dim})"></div>' if dim else ''
    return f'''<div aria-hidden="true" style="position: absolute; inset: 0; background: #0A1220"></div>
<div aria-hidden="true" style="position: absolute; left: -200px; top: -260px; width: 1100px; height: 900px; border-radius: 50%; background: radial-gradient(closest-side, rgba(46,128,140,.85), rgba(46,128,140,0))"></div>
<div aria-hidden="true" style="position: absolute; left: 900px; top: 260px; width: 1200px; height: 1000px; border-radius: 50%; background: radial-gradient(closest-side, rgba(70,62,170,.8), rgba(70,62,170,0))"></div>
<div aria-hidden="true" style="position: absolute; left: 260px; top: 560px; width: 900px; height: 700px; border-radius: 50%; background: radial-gradient(closest-side, rgba(204,122,76,.55), rgba(204,122,76,0))"></div>{d}'''

# ---------- shared chrome ----------
RAIL = [('home','Home'),('search','Search'),('film','Movies and shows'),('bookmark','Watchlist'),('input','Inputs'),('grid','Apps'),('sliders','Settings')]
def rail(active):
    items = []
    for key, label in RAIL:
        if label == active:
            items.append(f'<a href="#" aria-label="{label}" aria-current="page" class="n" style="position: relative; width: 72px; height: 72px; border-radius: 24px; display: flex; align-items: center; justify-content: center; background: rgba(255,255,255,.22); color: #FFFFFF"><span aria-hidden="true" style="position: absolute; left: -16px; top: 20px; width: 6px; height: 32px; border-radius: 3px; background: #FFFFFF"></span>{ic(key, 34, sw=2.4)}</a>')
        else:
            items.append(f'<a href="#" aria-label="{label}" class="n" style="width: 72px; height: 72px; border-radius: 24px; display: flex; align-items: center; justify-content: center; color: {T2}">{ic(key, 32)}</a>')
    return f'''<nav aria-label="Main" class="g" style="position: absolute; left: 48px; top: 232px; width: 104px; box-sizing: border-box; padding: 16px; border-radius: 40px; display: flex; flex-direction: column; align-items: center; gap: 10px; z-index: 4">
{chr(10).join(items)}
</nav>'''

def status():
    return f'''<div class="gl" style="display: flex; align-items: center; gap: 18px; height: 64px; padding: 0 26px; border-radius: 999px; color: {T1}; font-size: 26px; font-weight: 600; white-space: nowrap">
{ic('wifi', 26, label='Wi-Fi connected')}<span>8:42 PM</span></div>'''

def meta(*parts, color=T2, fs=28):
    return f'<span style="display: flex; gap: 22px; font-size: {fs}px; font-weight: 500; color: {color}; white-space: nowrap">' + ''.join(f'<span>{p}</span>' for p in parts) + '</span>'

def chip_rating(r, fs=24):
    return f'<span style="padding: 5px 14px; border-radius: 999px; background: #FFC94D; color: #2A1A00; font-size: {fs}px; font-weight: 800; white-space: nowrap">IMDb ★ {r}</span>'

# Our own marks for each rating source (original shapes, not the sites' logos)
def mark(kind, size=28):
    if kind == 'imdb':   # a plain star
        return f'<svg viewBox="0 0 24 24" width="{size}" height="{size}" aria-hidden="true" style="flex-shrink: 0"><path d="M12 2.8l2.7 5.6 6.1.8-4.5 4.2 1.1 6.1L12 16.6l-5.4 2.9 1.1-6.1-4.5-4.2 6.1-.8z" fill="#FFD27A"/></svg>'
    if kind == 'rtc':    # a ring that fills to the critics percent
        return f'<svg viewBox="0 0 24 24" width="{size}" height="{size}" aria-hidden="true" style="flex-shrink: 0"><circle cx="12" cy="12" r="8.5" fill="none" stroke="rgba(255,255,255,.25)" stroke-width="3.4"/><circle cx="12" cy="12" r="8.5" fill="none" stroke="#FF9E8F" stroke-width="3.4" stroke-linecap="round" stroke-dasharray="50 54" transform="rotate(-90 12 12)"/></svg>'
    if kind == 'mc':     # three rising bars
        return f'<svg viewBox="0 0 24 24" width="{size}" height="{size}" aria-hidden="true" style="flex-shrink: 0"><rect x="3.5" y="13" width="4.4" height="8" rx="1.4" fill="#9BE3A8"/><rect x="9.8" y="8.5" width="4.4" height="12.5" rx="1.4" fill="#9BE3A8"/><rect x="16.1" y="3.5" width="4.4" height="17.5" rx="1.4" fill="#9BE3A8"/></svg>'
RNAME = {'imdb': 'IMDb', 'rtc': 'Rotten Tomatoes', 'mc': 'Metacritic'}
LONG_TIDE = [('imdb', '8.4'), ('rtc', '94%'), ('mc', '82')]
def badge(kind, val):
    lab = RNAME[kind]
    return f'<span role="img" aria-label="{lab} {val}" style="display: inline-flex; align-items: center; gap: 10px; height: 50px; box-sizing: border-box; padding: 0 18px 0 12px; border-radius: 999px; background: rgba(22,28,44,.72); border: 1px solid rgba(255,255,255,.16); white-space: nowrap">{mark(kind)}<span style="font-size: 24px; font-weight: 600; color: #E3E8F0">{lab}</span><span style="font-size: 28px; font-weight: 700; color: #FFFFFF">{val}</span></span>'
def ratings(items, mt=0):
    return f'<div role="group" aria-label="Ratings" style="display: flex; flex-wrap: wrap; gap: 12px; margin-top: {mt}px">' + ''.join(badge(k, v) for k, v in items) + '</div>'

def watch_on():
    def b(k, label):
        return f'<button class="f gl" aria-label="{label} on {APPS[k][0]}" style="display: flex; align-items: center; gap: 12px; height: 64px; padding: 0 22px 0 10px; border-radius: 999px; color: #FFFFFF; font-size: 26px; font-weight: 600">{appicon(k, 44, 14, 20)}{label}</button>'
    return f'<div style="display: flex; align-items: center; gap: 16px"><span style="font-size: 26px; font-weight: 600; color: {T2}; white-space: nowrap; margin-right: 4px">Watch on</span>{b("N", "Included")}{b("P", "Rent")}</div>'

def screen(backdrop, inner, pins):
    return f'''<div style="width: 1920px; height: 1080px; position: relative; overflow: hidden; background: #081322; color: {T1}">
{backdrop}
{inner}
{pins}
</div>'''

def pins(lst):
    return '\n'.join(f'<div class="pin" style="left: {x}px; top: {y}px">{q}</div>' for q, x, y in lst)

def band(title, notes):
    items = []
    for b, h, body in notes:
        is_q = b.startswith('Q'); is_g = b.startswith('G')
        bg, fg = ('#FFB020', '#17152E') if is_q else (('#BFE7F2', '#0B2A33') if is_g else ('#D3DDFF', '#1B2B6B'))
        items.append(f'<div style="display: flex; gap: 14px"><span style="min-width: 44px; height: 36px; padding: 0 8px; box-sizing: border-box; flex-shrink: 0; border-radius: 999px; background: {bg}; color: {fg}; font-size: 18px; font-weight: 800; display: flex; align-items: center; justify-content: center">{b}</span><div><div style="font-size: 22px; font-weight: 700; color: #FFFFFF">{h}</div><div style="margin-top: 4px; font-size: 20px; line-height: 1.4; color: #C9D2DE">{body}</div></div></div>')
    return f'''<section aria-label="Design notes" style="box-sizing: border-box; height: 420px; padding: 36px 96px; background: #0D1320; border-top: 1px solid #222B3D">
<div style="display: flex; align-items: baseline; justify-content: space-between; margin-bottom: 22px">
<h2 style="margin: 0; font-size: 32px; font-weight: 700; color: #FFFFFF">{title}</h2>
<span style="font-size: 20px; color: #A9B4C4">Glass version, built on version 2. Q is your question, R a review point, G a glass note. Sample titles and icons.</span>
</div>
<div style="display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 22px 32px">
{chr(10).join(items)}
</div>
</section>'''

def label(t, mt=0):
    return f'<div style="font-size: 26px; font-weight: 600; color: {T2}; margin-top: {mt}px">{t}</div>'

def poster(p, i, w=168, h=252, cyc=True, title=True):
    rtf = f'<span class="rtf" style="position: absolute; left: 12px; bottom: 58px; display: flex; align-items: center; gap: 6px; padding: 4px 12px 4px 8px; border-radius: 999px; background: rgba(11,18,32,.82); color: #FFFFFF; font-size: 24px; font-weight: 700" aria-label="Rotten Tomatoes {p["rt"]}">{mark("rtc", 24)}{p["rt"]}</span>' if p.get('rt') else ''
    cls = 'f cyc' if cyc else 'f'
    t = f'<div style="margin-top: 14px; font-size: 26px; font-weight: 600; color: #FFFFFF; white-space: nowrap; overflow: hidden; text-overflow: ellipsis">{p["t"]}</div>' if title else ''
    return f'''<div style="width: {w}px; flex-shrink: 0">
<button class="{cls}" aria-label="{p["t"]}, on {APPS[p["a"]][0]}" style="display: block; width: {w}px; height: {h}px; border-radius: 26px; background: {p["bg"]}; animation-delay: {i*2}s; box-shadow: 0 12px 30px -10px rgba(0,0,0,.5); outline: 1px solid rgba(255,255,255,.22); outline-offset: -1px">
<svg class="px" viewBox="0 0 180 270" width="{w}" height="{h}" aria-hidden="true" style="display: block">{p["shape"]}</svg>
<span style="position: absolute; left: {w-58}px; top: 12px">{appicon(p["a"], 44, 14, 20, "0 0 0 2px rgba(255,255,255,0.9), 0 4px 10px rgba(0,0,0,0.25)")}</span>
{rtf}
<span style="position: absolute; left: 12px; bottom: 12px; display: flex; align-items: center; gap: 6px; padding: 4px 12px 4px 8px; border-radius: 999px; background: rgba(11,18,32,.82); color: #FFFFFF; font-size: 24px; font-weight: 700" aria-label="IMDb {p["r"]}">{mark("imdb", 24)}{p["r"]}</span>
</button>{t}
</div>'''

LEFT_SCRIM = '<div aria-hidden="true" style="position: absolute; inset: 0; background: linear-gradient(90deg, rgba(5,9,18,.9) 0%, rgba(5,9,18,.8) 34%, rgba(5,9,18,.35) 50%, rgba(5,9,18,0) 62%)"></div>'
BOTTOM_SCRIM = '<div aria-hidden="true" style="position: absolute; left: 0; right: 0; bottom: 0; height: 480px; background: linear-gradient(0deg, rgba(5,9,18,.94) 0%, rgba(5,9,18,.78) 55%, rgba(5,9,18,0) 100%)"></div>'

# ---------------- screens ----------------
def home(cont=True):
    search_pill = f'<button class="f gl" style="height: 64px; padding: 0 28px; border-radius: 999px; color: #FFFFFF; font-size: 26px; font-weight: 600; display: flex; align-items: center; gap: 12px">{ic("mic", 28)}Search</button>'
    CONT = f'''<section aria-label="Continue watching" class="g" style="position: absolute; left: 1336px; top: 214px; width: 488px; height: 330px; box-sizing: border-box; border-radius: 36px; padding: 32px 36px; display: flex; flex-direction: column">
{label("Continue")}
<h2 style="margin: 6px 0 0; font-size: 38px; font-weight: 700; letter-spacing: -0.01em">Night Shift</h2>
<div style="display: flex; align-items: center; gap: 14px; margin-top: 14px">{appicon("P", 48, 14, 22)}<span style="font-size: 28px; color: {T2}">18 min left</span></div>
<div aria-hidden="true" style="margin-top: 22px; height: 8px; border-radius: 4px; background: rgba(255,255,255,.18)"><div style="width: 64%; height: 8px; border-radius: 4px; background: #FFFFFF"></div></div>
<div style="margin-top: auto; display: flex"><button class="f" style="height: 64px; padding: 0 32px; border-radius: 999px; background: #FFFFFF; color: #0B1220; font-size: 26px; font-weight: 700; display: flex; align-items: center; gap: 10px">{ic("play", 24)}Resume</button></div>
</section>'''
    inner = f'''{LEFT_SCRIM}{BOTTOM_SCRIM}
{rail("Home")}
<header style="position: absolute; left: 208px; right: 96px; top: 56px; display: flex; align-items: center; justify-content: space-between">
<h1 style="margin: 0; font-size: 40px; font-weight: 700; letter-spacing: -0.02em">Good evening, Sam</h1>
<div style="display: flex; gap: 20px">{search_pill}{status()}</div>
</header>
<section aria-label="Tonight's pick" style="position: absolute; left: 208px; top: 196px; width: 900px">
{label("Tonight's pick, top-rated")}
<h2 style="margin: 6px 0 0; font-size: 96px; font-weight: 700; letter-spacing: -0.035em; line-height: 1.02">The Long Tide</h2>
<div style="display: flex; align-items: center; gap: 22px; margin-top: 18px">{meta("2024", "Drama", "2h 11m")}</div>
{ratings(LONG_TIDE, 18)}
<div style="margin-top: 26px">{watch_on()}</div>
</section>
{CONT if cont else ""}
<section aria-label="Drama and sci-fi for you" style="position: absolute; left: 208px; right: 96px; top: 640px">
<div style="display: flex; align-items: baseline; gap: 24px"><h2 style="margin: 0; font-size: 32px; font-weight: 700">Drama and sci-fi for you</h2><span style="font-size: 24px; color: {T2}">Genres you chose, sorted by IMDb rating</span></div>
<div style="display: flex; gap: 44px; padding: 26px 0 0 4px">
{chr(10).join(poster(p, i) for i, p in enumerate(POSTERS))}
</div>
</section>
<div class="gl" style="position: absolute; right: 96px; top: 626px; display: flex; align-items: center; gap: 10px; height: 60px; padding: 0 24px 0 18px; border-radius: 999px; font-size: 24px; font-weight: 600; color: #FFFFFF; white-space: nowrap">{ic("down", 28)}Your apps, inputs and Trending</div>'''
    pn = pins([('1', 84, 168), ('3', 26, 412), ('7', 1366, 34), ('5', 1004, 404), ('4', 760, 498), ('2', 1318, 624)])
    notes = [
     ('G1', 'The movie is the background', 'Tonight\'s pick fills the screen. Panels are frosted glass floating over it, so the menu feels lighter than solid cards.'),
     ('R7', 'Calmer Home', 'Just Tonight\'s pick, Continue and one row. Apps, inputs and Trending sit one press down.'),
     ('R6', 'Honest picks', 'The row uses genres you choose, sorted by IMDb ratings, with TMDB posters. IMDb has no personal picks.'),
     ('R9', 'Continue card', 'Shows only when an app shares progress, with its icon and time left. Board 1b shows Home without it.'),
     ('R5', 'One focus at a time', 'Only the moving poster has a ring. It lifts, glows and a light passes across it. The rail marks Home with a fill.'),
     ('G2', 'Readable over the picture', 'A dark wash sits behind text on the left and bottom, so white text stays above 4.5:1 whatever the picture.'),
     ('Q4', 'Where to watch', 'App icons sit inside each poster. OK on a Watch on button opens that app.'),
     ('Q5', 'Three rating sources', 'IMDb, Rotten Tomatoes and Metacritic under the title, with our own marks. Posters show IMDb, and Rotten Tomatoes while focused.'),
    ]
    if not cont:
        pn = pins([('1', 84, 168), ('3', 26, 412), ('7', 1366, 34), ('5', 1004, 404), ('4', 760, 498), ('2', 1318, 624)])
        notes = [
         ('R9', 'Nothing to continue', 'This is how Home looks most days. With no Continue card, the movie picture fills the right side, so the screen still feels complete.'),
         ('R9', 'When it appears', 'The Continue card slides in only when an app shares what you were watching and how much is left. Many apps don\'t.'),
         ('R7', 'Calmer Home', 'Tonight\'s pick and one row. Apps, inputs and Trending sit one press down.'),
         ('Q5', 'Three rating sources', 'IMDb, Rotten Tomatoes and Metacritic under the title, each with our own small mark. Posters show the IMDb score only.'),
         ('R5', 'One focus at a time', 'Only the moving poster has a ring. Its Rotten Tomatoes score appears while it has focus, when there is one.'),
         ('G2', 'Readable over the picture', 'A dark wash sits behind text on the left and bottom, so white text stays above 4.5:1 whatever the picture.'),
         ('G6', 'Blurred once', 'Each movie picture is blurred once when it loads, not live, and fades in when Tonight\'s pick changes.'),
         ('Q4', 'Where to watch', 'App icons sit inside each poster. OK on a Watch on button opens that app.'),
        ]
        return screen(bg_tide('e'), inner, pn), notes, '1b · Home, nothing to continue (glass)'
    return screen(bg_tide('h'), inner, pn), notes, '1 · Home (glass)'

def homemore():
    tiles = ''.join(f'<button class="f g" style="width: 236px; height: 150px; border-radius: 30px; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 12px; text-align: center; color: #FFFFFF">{appicon(k, 60, 18, 26)}<span style="font-size: 24px; font-weight: 600">{APPS[k][0]}</span></button>' for k in ['Y','N','P','S','D','X'])
    inputs = [('HDMI 1','PlayStation 5',True),('HDMI 2','Cable box',False),('HDMI 3','Nothing plugged in',False),('Live TV','Antenna',False)]
    itiles = ''.join(f'<button class="f g{" on" if on else ""}" style="width: 380px; height: 124px; box-sizing: border-box; padding: 0 26px; border-radius: 30px; display: flex; align-items: center; gap: 20px; color: #FFFFFF"><span style="width: 64px; height: 64px; border-radius: 20px; background: rgba(255,255,255,.16); display: flex; align-items: center; justify-content: center">{ic("input", 32)}</span><span><span style="display: block; font-size: 28px; font-weight: 700">{a}</span><span style="display: block; font-size: 24px; color: {T2}">{b}</span></span></button>' for a,b,on in inputs)
    trend = [('Harbor Lights','Drama','8.3','N','linear-gradient(135deg,#2B1E5C,#A2386A)','95%'),('The Fifth Bell','Mystery','7.8','P','linear-gradient(135deg,#1E5C57,#7FE0C3)','86%'),('Low Season','Comedy','8.0','Y','linear-gradient(135deg,#FF9A8B,#FFC371)','90%')]
    trows = ''.join(f'<button class="r g" style="display: flex; align-items: center; gap: 18px; height: 104px; box-sizing: border-box; padding: 0 20px; border-radius: 28px; color: #FFFFFF"><span aria-hidden="true" style="width: 64px; height: 64px; border-radius: 50%; flex-shrink: 0; background: {g}"></span><span style="flex: 1; min-width: 0"><span style="display: block; font-size: 26px; font-weight: 700; white-space: nowrap">{t}</span><span style="display: block; font-size: 24px; color: {T2}">{gn}, IMDb {r}</span></span>{appicon(a, 44, 13, 20)}</button>' for t,gn,r,a,g,rt in trend)
    h2 = 'margin: 0 0 28px; font-size: 32px; font-weight: 700'
    inner = f'''{rail("Home")}
<main style="position: absolute; left: 208px; right: 96px; top: 56px; display: flex; flex-direction: column; gap: 34px">
<div style="display: flex; align-items: center; justify-content: space-between"><div><h1 style="margin: 0; font-size: 44px; font-weight: 700; letter-spacing: -0.02em">Home</h1><p style="margin: 6px 0 0; font-size: 28px; color: {T2}">One press down from the first row</p></div>{status()}</div>
<section aria-label="Your apps"><h2 style="{h2}">Your apps</h2><div style="display: flex; gap: 28px">{tiles}</div></section>
<section aria-label="Inputs"><h2 style="{h2}">Inputs</h2><div style="display: flex; gap: 28px">{itiles}</div></section>
<section aria-label="Trending on IMDb"><div style="display: flex; align-items: baseline; gap: 24px; margin-bottom: 18px"><h2 style="margin: 0; font-size: 32px; font-weight: 700">Trending on IMDb</h2><span style="font-size: 24px; color: {T2}">Same for everyone, not personal</span></div><div style="display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 28px">{trows}</div></section>
</main>'''
    pn = pins([('3', 30, 412), ('2', 186, 230), ('4', 470, 260), ('5', 186, 790)])
    notes = [
     ('R8', 'HDMI inputs', 'Your HDMI ports and Live TV sit on Home, one press below the first row. HDMI 1 has focus.'),
     ('R7', 'Pushed lower', 'Your apps and Trending moved here, off the first view, so Home starts calm.'),
     ('G3', 'The picture steps back', 'Scrolling down blurs and darkens the backdrop, so the glass tiles read clearly. The blur is one still picture, made once.'),
     ('Q2', 'Only your apps', 'Tiles show the apps you keep. Extras are handled on the Apps screen checklist.'),
     ('Q4', 'Apps keep their look', 'Each app opens in its own design. Only its tile here matches ours.'),
     ('Q5', 'Trending is labeled', 'Trending uses IMDb ratings and says it isn\'t personal.'),
     ('R5', 'One focus at a time', 'HDMI 1 is the only thing with a ring. The rail marks Home with a fill.'),
     ('R8', 'Check on the real TV', 'Input names come from the TV\'s own labels. Switching HDMI from our app gets tested on your TCL first.'),
    ]
    return screen(bg_tide('m', blur=40, dim=.45), inner, pn), notes, '2 · Home, scrolled down (glass)'

def search():
    keys = list('abcdefghijklmnopqrstuvwxyz') + ['-', "'"]
    kst = 'height: 66px; border-radius: 18px; background: rgba(255,255,255,.10); color: #FFFFFF; font-weight: 600; text-align: center'
    kh = ''.join(f'<button class="r" style="width: 74px; {kst}; font-size: 28px">{k}</button>' for k in keys)
    kh += f'<button class="r" style="width: 242px; {kst}; font-size: 26px">Space</button>'
    kh += f'<button class="r" aria-label="Delete" style="width: 158px; {kst}; display: flex; align-items: center; justify-content: center">{ic("back", 28)}</button>'
    kh += f'<button class="r" style="width: 158px; {kst}; font-size: 26px">Clear</button>'
    res = [('Tidewater','Movie, 2019, ★ 6.9','linear-gradient(135deg,#1E5C57,#7FE0C3)'),('Mara Ellison','Actor in The Long Tide','linear-gradient(135deg,#FFE3D3,#FFC7B4)')]
    rr = ''.join(f'<button class="r" style="display: flex; align-items: center; gap: 16px; height: 84px; padding: 0 14px; border-radius: 22px; color: #FFFFFF"><span aria-hidden="true" style="width: 56px; height: 56px; border-radius: 50%; flex-shrink: 0; background: {g}"></span><span><span style="display: block; font-size: 26px; font-weight: 700">{t}</span><span style="display: block; font-size: 24px; color: {T2}">{s}</span></span></button>' for t,s,g in res)
    inner = f'''{rail("Search")}
<main style="position: absolute; left: 208px; right: 96px; top: 56px; display: flex; flex-direction: column; gap: 30px">
<div style="display: flex; align-items: center; gap: 28px">
<div class="g" style="flex: 1; display: flex; align-items: center; gap: 18px; height: 92px; box-sizing: border-box; padding: 0 14px 0 34px; border-radius: 999px">
{ic("search", 36)}
<span style="flex: 1; font-size: 36px; font-weight: 700">long tide<span aria-hidden="true" style="display: inline-block; width: 3px; height: 38px; margin-left: 4px; vertical-align: -6px; background: #FFFFFF"></span></span>
<span style="font-size: 24px; color: {T2}">Hold mic to speak</span>
<button class="f" aria-label="Search by voice" style="width: 64px; height: 64px; border-radius: 50%; background: #FFFFFF; color: #0B1220; display: flex; align-items: center; justify-content: center">{ic("mic", 30)}</button>
</div>
{status()}
</div>
<div style="display: flex; gap: 32px">
<div class="g" style="width: 640px; flex-shrink: 0; box-sizing: border-box; padding: 26px; border-radius: 36px; display: flex; flex-direction: column; gap: 20px">
<div role="group" aria-label="Keyboard" style="display: flex; flex-wrap: wrap; gap: 10px; width: 578px">{kh}</div>
<div>{label("More results")}<div style="margin-top: 6px">{rr}</div></div>
</div>
<section aria-label="The Long Tide" class="g" style="flex: 1; min-width: 0; align-self: flex-start; box-sizing: border-box; border-radius: 36px; padding: 36px; display: flex; gap: 36px">
<div style="width: 230px; flex-shrink: 0; display: flex; flex-direction: column; gap: 20px">
<svg viewBox="0 0 230 345" width="230" height="345" role="img" aria-label="Poster" style="display: block; border-radius: 24px"><defs><linearGradient id="psg" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#14304A"/><stop offset=".7" stop-color="#C98468"/></linearGradient></defs><rect width="230" height="345" rx="24" fill="url(#psg)"/><circle cx="120" cy="226" r="34" fill="#FFE2BC"/><path d="M0 240 H230 V345 H0Z" fill="#0E2633"/><path d="M160 240 L176 150 h14 l4 90Z" fill="#06101A"/><rect x="174" y="140" width="18" height="12" rx="3" fill="#FFE2A6"/></svg>
<button class="gl qz" style="display: flex; align-items: center; gap: 14px; border-radius: 22px; padding: 12px; transform-origin: left top; color: #FFFFFF"><span style="border-radius: 10px; overflow: hidden; flex-shrink: 0">{qr_svg(96)}</span><span style="font-size: 24px; line-height: 1.25">IMDb on your phone. OK makes it bigger</span></button>
</div>
<div style="flex: 1; min-width: 0">
<h2 style="margin: 0; font-size: 52px; font-weight: 700; letter-spacing: -0.02em">The Long Tide</h2>
<div style="display: flex; align-items: center; gap: 22px; margin-top: 14px">{meta("2024", "Drama", "2h 11m")}</div>
{ratings(LONG_TIDE, 16)}
<p style="margin: 18px 0 0; font-size: 28px; line-height: 1.45; color: {T2}">A keeper's daughter comes home to save her father's lighthouse.</p>
<div style="margin-top: 22px">{watch_on()}</div>
<div style="margin-top: 26px; display: flex"><button class="f on" style="height: 80px; padding: 0 40px; border-radius: 999px; background: #FFFFFF; color: #0B1220; font-size: 30px; font-weight: 700; display: flex; align-items: center; gap: 14px">{ic("play", 30)}Open in Netflix</button></div>
</div>
</section>
</div>
</main>'''
    pn = pins([('3', 30, 412), ('7', 186, 80), ('5', 1790, 380), ('4', 1590, 790)])
    notes = [
     ('R8', 'On-screen keyboard', 'Type with the remote\'s arrows, or hold the mic button and speak.'),
     ('Q7', 'Results in place', 'The best match opens as a glass card here, with rating, plot and where to watch.'),
     ('R6', 'A bigger QR code', 'The code is small from the sofa, so OK on it makes it almost twice as big. Hover it here to see.'),
     ('Q4', 'Honest button', 'Open in Netflix is the biggest button. It says Open, not Play, because some apps only open to their home, not the exact movie.'),
     ('G3', 'Picture blurred behind', 'While you type, the backdrop is a soft blur, so letters and results stand out on the glass.'),
     ('Q5', 'Ratings from several sites', 'IMDb, Rotten Tomatoes critics and audience, and Metacritic. Poster and where to watch from TMDB.'),
     ('R5', 'One focus at a time', 'Open in Netflix has the ring: a dark gap and a white ring, so it shows on a white button.'),
     ('R1', 'Bigger text', 'Keys 28 px, plot 28 px, labels 24 px and up.'),
    ]
    return screen(bg_tide('s', blur=48, dim=.4), inner, pn), notes, '3 · Search (glass)'

def details():
    cast = [('Mara Ellison','Ada','#FFE3D3'),('Theo Brandt','Jonah','#D3E4FA'),('June Okafor','Ruth','#D5F1DE'),('Ravi Menon','Dev','#F6E7A8'),('Lena Ruiz','Mae','#E7DAFB')]
    ch = ''.join(f'<button class="r" style="width: 150px; align-self: flex-start; padding: 10px 4px 12px; border-radius: 24px; text-align: center; color: #FFFFFF"><span aria-hidden="true" style="display: flex; width: 92px; height: 92px; margin: 0 auto 10px; border-radius: 50%; background: {bg}; color: #2D0A24; font-size: 30px; font-weight: 700; align-items: center; justify-content: center">{"".join(w[0] for w in n.split())}</span><span style="display: block; font-size: 24px; font-weight: 700; line-height: 1.25">{n}</span><span style="display: block; font-size: 24px; color: {T2}">{r}</span></button>' for n,r,bg in cast)
    wr = ''.join(f'<button class="r" style="display: flex; align-items: center; gap: 18px; width: 100%; box-sizing: border-box; height: 88px; padding: 0 16px; border-radius: 24px; color: #FFFFFF">{appicon(k, 60, 18, 26)}<span style="font-size: 28px; font-weight: 600">{t}</span></button>' for k,t in [('N','Included with your plan'),('P','Rent or buy')])
    ghost = 'height: 68px; box-sizing: border-box; justify-content: center; border-radius: 999px; font-size: 26px; font-weight: 600; display: flex; align-items: center; gap: 12px; color: #FFFFFF'
    inner = f'''{LEFT_SCRIM}{BOTTOM_SCRIM}
{rail("Movies and shows")}
<section aria-label="The Long Tide" style="position: absolute; left: 208px; top: 56px; width: 1220px">
<a href="#" class="f gl" style="display: inline-flex; align-items: center; gap: 8px; height: 56px; padding: 0 22px 0 14px; border-radius: 999px; font-size: 26px; font-weight: 600">{ic("back", 26, sw=2.6)}Back</a>
<h1 style="margin: 28px 0 0; font-size: 96px; font-weight: 700; letter-spacing: -0.035em; line-height: 1">The Long Tide</h1>
<div style="display: flex; align-items: center; gap: 18px; margin-top: 20px"><span style="padding: 4px 14px; border-radius: 999px; border: 2px solid rgba(255,255,255,.6); font-size: 24px; font-weight: 700">PG-13</span>{meta("2024", "Drama", "2h 11m")}</div>
{ratings(LONG_TIDE, 16)}
<p style="margin: 16px 0 0; max-width: 820px; font-size: 28px; line-height: 1.45; color: {T2}">A keeper's daughter comes home to save her father's lighthouse. Quiet, warm and a little funny.</p>
<div style="display: flex; align-items: center; gap: 18px; margin-top: 24px">
<button class="f on" style="height: 84px; padding: 0 44px; border-radius: 999px; background: #FFFFFF; color: #0B1220; font-size: 32px; font-weight: 700; display: flex; align-items: center; gap: 14px">{ic("play", 32)}Open in Netflix</button>
<button class="f gl" style="width: 168px; {ghost}">Trailer</button>
<button class="f gl" style="width: 236px; {ghost}">{ic("plus", 26)}Watchlist</button>
</div>
</section>
<button class="g qz" style="position: absolute; right: 96px; top: 56px; display: flex; align-items: center; gap: 16px; border-radius: 24px; padding: 14px 24px 14px 14px; transform-origin: right top; color: #FFFFFF"><span style="border-radius: 12px; overflow: hidden; flex-shrink: 0">{qr_svg(132)}</span><span style="font-size: 24px; line-height: 1.3">IMDb page<br>on your phone<br><span style="color: #E3E8F0">OK makes it bigger</span></span></button>
<div style="position: absolute; left: 208px; right: 96px; bottom: 48px; display: flex; gap: 32px">
<section aria-label="Cast" class="g" style="flex: 1; min-width: 0; box-sizing: border-box; border-radius: 36px; padding: 24px 28px"><h2 style="margin: 0 0 8px 6px; font-size: 30px; font-weight: 700">Cast</h2><div style="display: flex; gap: 12px">{ch}</div></section>
<section aria-label="Where to watch" class="g" style="width: 520px; flex-shrink: 0; box-sizing: border-box; border-radius: 36px; padding: 24px 28px"><h2 style="margin: 0 0 8px 6px; font-size: 30px; font-weight: 700">Where to watch</h2>{wr}</section>
</div>'''
    pn = pins([('3', 30, 412), ('7', 1490, 36), ('5', 1006, 318), ('4', 1036, 520)])
    notes = [
     ('Q7', 'The full view', 'OK on a poster or search result opens this page. The movie\'s picture fills the whole screen behind it.'),
     ('R6', 'A bigger QR code', 'The code is now larger, and OK on it makes it almost twice the size, about 12 cm wide on your TV. Hover it here to see.'),
     ('Q4', 'Open in Netflix', 'The biggest button, solid white. It says Open because some apps only open to their home, not the exact movie. Where a link is sure, it says Play.'),
     ('Q5', 'Three rating sources', 'IMDb, Rotten Tomatoes and Metacritic from the OMDb service, each with our own mark. A score is hidden when OMDb has none.'),
     ('R5', 'One focus at a time', 'Open in Netflix has the ring: a dark gap and a white ring, so it shows on a white button.'),
     ('G2', 'Readable over the picture', 'Text on the picture sits on a dark wash. Cast and Where to watch sit on glass with a strong tint.'),
     ('Q3', 'Back is one press', 'Back returns to where you were, with focus on the same poster.'),
     ('Q6', 'Light on memory', 'The backdrop is one still picture. A trailer plays only when you press Trailer.'),
    ]
    return screen(bg_tide('d'), inner, pn), notes, '4 · Movie details (glass)'

def apps():
    tile = 'width: 164px; height: 150px; border-radius: 30px; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 12px; text-align: center; color: #FFFFFF'
    tiles = ''.join(f'<button class="f g" style="{tile}">{appicon(k, 60, 18, 26)}<span style="font-size: 24px; font-weight: 600">{APPS[k][0]}</span></button>' for k in ['Y','N','P','S','D','X'])
    tiles += f'<button class="f g" style="{tile}"><span aria-hidden="true" style="width: 60px; height: 60px; border-radius: 18px; background: #E9DDFB; color: #17152E; font-size: 24px; font-weight: 800; display: flex; align-items: center; justify-content: center">Ph</span><span style="font-size: 24px; font-weight: 600">Photos</span></button>'
    tiles += f'<button class="f" style="{tile}; box-sizing: border-box; border: 2px dashed rgba(255,255,255,.45); color: {T2}">{ic("plus", 40)}<span style="font-size: 24px; font-weight: 600">Add app</span></button>'
    def step(done, lbl):
        return f'<span style="display: flex; align-items: center; gap: 8px; white-space: nowrap">{ic("check" if done else "circle", 28, "#9FF0D4" if done else "#C9D2DE")}<span style="color: {"#FFFFFF" if done else "#C9D2DE"}">{lbl}</span></span>'
    arrow = '<span aria-hidden="true" style="color: #9AA6B8">›</span>'
    rows = [('Free live TV app','Yes recorded',[True,True,False],False),('Ad screensaver','Needs your yes',[True,False,False],True),('Shopping channel','Turned off',[True,True,True],False)]
    rh = ''
    for name, st, s, on in rows:
        if st == 'Needs your yes':
            pill = f'<button class="f{" on" if on else ""}" aria-label="{name}: needs your yes" style="width: 230px; flex-shrink: 0; text-align: center; height: 52px; border-radius: 999px; background: #FFC94D; color: #2A1A00; font-size: 24px; font-weight: 700; white-space: nowrap">{st}</button>'
        else:
            pill = f'<span style="padding: 6px 16px; border-radius: 999px; background: rgba(159,240,212,.2); color: #C9F7E6; font-size: 24px; font-weight: 700; white-space: nowrap">{st}</span>'
        mac = ''
        if st == 'Yes recorded':
            mac = f'''<div style="margin-top: 12px; padding: 12px 16px; border-radius: 18px; background: rgba(8,12,22,.6); border: 1px solid rgba(255,255,255,.14)"><div style="font-size: 24px; font-weight: 600; color: {T2}">Next, run this on your Mac:</div><div style="margin-top: 4px; font-family: ui-monospace, Menlo, monospace; font-size: 24px; color: #FFFFFF; word-break: normal">adb shell pm disable-user --user 0 tv.sample.freelive</div></div>'''
        rh += f'''<div style="padding: 14px 18px; border-bottom: 1px solid rgba(255,255,255,.12)">
<div style="display: flex; align-items: center; justify-content: space-between; gap: 16px"><span style="font-size: 28px; font-weight: 700; white-space: nowrap">{name}</span>{pill}</div>
<div style="display: flex; align-items: center; gap: 14px; margin-top: 10px; font-size: 24px; font-weight: 600">{step(s[0], "Safe")}{arrow}{step(s[1], "Your yes")}{arrow}{step(s[2], "Off via your Mac")}</div>{mac}
</div>'''
    rh += f'''<div style="padding: 14px 18px"><div style="display: flex; align-items: center; justify-content: space-between; gap: 16px"><span style="font-size: 28px; font-weight: 700">Core system apps</span><span style="padding: 6px 16px; border-radius: 999px; background: rgba(255,255,255,.16); font-size: 24px; font-weight: 700">Locked</span></div><div style="display: flex; align-items: center; gap: 10px; margin-top: 10px; font-size: 24px; color: #C9D2DE">{ic("lock", 26, "#C9D2DE")}The TV needs these to run</div></div>'''
    inner = f'''{rail("Apps")}
<main style="position: absolute; left: 208px; right: 96px; top: 56px; display: flex; flex-direction: column; gap: 30px">
<div style="display: flex; align-items: center; justify-content: space-between"><div><h1 style="margin: 0; font-size: 44px; font-weight: 700; letter-spacing: -0.02em">Apps</h1><p style="margin: 6px 0 0; font-size: 28px; color: {T2}">Your apps first. Extras go only with your yes.</p></div>{status()}</div>
<div style="display: flex; gap: 40px">
<section aria-label="Your apps" style="width: 730px; flex-shrink: 0">
{label("Your apps")}
<div style="display: flex; flex-wrap: wrap; gap: 24px; width: 730px; margin-top: 14px">{tiles}</div>
<div class="g" style="margin-top: 28px; display: flex; gap: 16px; align-items: center; padding: 22px 26px; border-radius: 28px">{ic("ext", 32)}<p style="margin: 0; font-size: 26px; line-height: 1.4; color: {T2}">Each app opens in its own design. Only its tile here matches ours.</p></div>
</section>
<section aria-label="Extras on this TV" class="g" style="flex: 1; min-width: 0; align-self: flex-start; box-sizing: border-box; border-radius: 36px; padding: 30px 26px">
<h2 style="margin: 0 18px; font-size: 34px; font-weight: 700">Extras on this TV</h2>
<p style="margin: 6px 18px 12px; font-size: 24px; color: {T2}">Found by a scan from your Mac. Each step waits for you.</p>
{rh}
<p style="margin: 10px 18px 0; font-size: 24px; line-height: 1.4; color: {T2}">Updates or a factory reset can bring extras back. They show up here again.</p>
</section>
</div>
</main>'''
    pn = pins([('3', 30, 412), ('4', 186, 228), ('2', 1330, 210), ('6', 1382, 210)])
    notes = [
     ('R3', 'A checklist, not switches', 'Each extra shows its steps: checked safe, your yes, then turned off from your Mac with ADB.'),
     ('R3', 'Extras can come back', 'Updates or a factory reset can bring some back. They show up here again to review.'),
     ('Q2', 'Your yes for each one', 'Nothing is turned off until you say yes to that app.'),
     ('Q2', 'Locked stays locked', 'Core system apps are never offered, since the TV needs them.'),
     ('G4', 'A calm backdrop', 'With no movie to show, the glass sits on soft colour light, so the frosting still has something to blur.'),
     ('R3', 'Your yes, then the Mac step', 'Pressing Needs your yes records your yes. The row then shows the one command to run on your Mac. The app name is a sample.'),
     ('R5', 'One focus at a time', 'The Needs your yes button on Ad screensaver has the ring. The rail marks Apps with a fill.'),
     ('Q6', 'Less running in the background', 'Extras that start on their own stop once turned off, which frees memory.'),
    ]
    return screen(bg_aura(), inner, pn), notes, '5 · Apps and bloatware (glass)'

def settings():
    tiles = ''.join(f'<button class="f g" style="width: 392px; display: flex; align-items: center; gap: 18px; height: 92px; box-sizing: border-box; padding: 0 24px; border-radius: 28px; color: #FFFFFF">{ic(i, 34)}<span style="flex: 1; font-size: 28px; font-weight: 600">{t}</span><span style="color: {T2}">{ic("ext", 26)}</span></button>' for i,t in [('picture','Picture'),('sound','Sound'),('wifi','Wi-Fi'),('input','Inputs')])
    card = 'box-sizing: border-box; border-radius: 32px; padding: 24px 28px'
    seg = '<div role="group" aria-label="Animation speed" style="display: flex; gap: 8px; height: 72px; padding: 6px; box-sizing: border-box; border-radius: 999px; background: rgba(255,255,255,.10); margin-top: 16px">' + \
        f'<button class="r" style="width: 238px; border-radius: 999px; text-align: center; font-size: 26px; font-weight: 600; color: {T2}">Off</button>' + \
        '<button class="f on" aria-pressed="true" style="width: 238px; border-radius: 999px; text-align: center; font-size: 26px; font-weight: 700; background: #FFFFFF; color: #0B1220">Fast</button>' + \
        f'<button class="r" style="width: 238px; border-radius: 999px; text-align: center; font-size: 26px; font-weight: 600; color: {T2}">Normal</button></div>'
    def tog(t, on):
        tr, kn, kc = ('#FFFFFF', '34px', '#0B1220') if on else ('rgba(255,255,255,.22)', '4px', '#FFFFFF')
        return f'<button class="r" role="switch" aria-checked="{"true" if on else "false"}" style="display: flex; align-items: center; gap: 16px; width: 100%; box-sizing: border-box; height: 66px; padding: 0 12px; border-radius: 20px; color: #FFFFFF"><span style="flex: 1; font-size: 26px; font-weight: 600">{t}</span><span aria-hidden="true" style="width: 68px; height: 38px; border-radius: 999px; background: {tr}; position: relative; flex-shrink: 0"><span style="position: absolute; top: 4px; left: {kn}; width: 30px; height: 30px; border-radius: 50%; background: {kc}"></span></span></button>'
    h2 = 'margin: 0; font-size: 28px; font-weight: 700'
    inner = f'''{rail("Settings")}
<main style="position: absolute; left: 208px; right: 96px; top: 56px; display: flex; flex-direction: column; gap: 28px">
<div style="display: flex; align-items: center; justify-content: space-between"><div><h1 style="margin: 0; font-size: 44px; font-weight: 700; letter-spacing: -0.02em">Settings</h1><p style="margin: 6px 0 0; font-size: 28px; color: {T2}">Smooth, light and easy to undo.</p></div>{status()}</div>
<div style="display: flex; gap: 32px">
<div style="width: 800px; flex-shrink: 0">
<section aria-label="Android settings" style="margin-bottom: 24px"><h2 style="margin: 0 0 14px; font-size: 30px; font-weight: 700">Android settings</h2><div style="display: flex; flex-wrap: wrap; gap: 16px; width: 800px">{tiles}</div></section>
<section aria-label="Animation speed" class="g" style="{card}; width: 800px; margin-bottom: 24px">
<div style="display: flex; align-items: center; justify-content: space-between; gap: 16px"><h2 style="{h2}">Animation speed</h2><span style="padding: 5px 14px; border-radius: 999px; background: #FFC94D; color: #2A1A00; font-size: 24px; font-weight: 700">Needs one-time setup</span></div>
<p style="margin: 6px 0 0; font-size: 24px; color: {T2}">Set up once from your Mac, then change it here.</p>
{seg}
</section>
<section aria-label="Home screen" class="g" style="{card}; width: 800px"><h2 style="margin: 0 0 6px; font-size: 28px; font-weight: 700">Home screen</h2>{tog("Autoplay trailers", False)}{tog("Keep posters saved for speed", True)}</section>
</div>
<div style="flex: 1; min-width: 0">
<section aria-label="Memory in use" class="g" style="margin-bottom: 20px; border-radius: 36px; padding: 26px 30px; display: flex; align-items: center; gap: 28px">
<div style="position: relative; width: 170px; height: 170px; flex-shrink: 0"><svg viewBox="0 0 170 170" width="170" height="170" role="img" aria-label="48 percent of memory in use"><circle cx="85" cy="85" r="70" fill="none" stroke="rgba(255,255,255,0.16)" stroke-width="20"/><circle cx="85" cy="85" r="70" fill="none" stroke="#FFFFFF" stroke-width="20" stroke-linecap="round" stroke-dasharray="211 440" transform="rotate(-90 85 85)"/></svg><div style="position: absolute; inset: 0; display: flex; align-items: center; justify-content: center; font-size: 42px; font-weight: 700">48%</div></div>
<div><h2 style="margin: 0; font-size: 30px; font-weight: 700">Memory in use</h2><p style="margin: 6px 0 0; font-size: 24px; line-height: 1.4; color: {T2}">Whole TV, live reading. Sample shown.</p></div>
</section>
<section aria-label="About memory" class="g" style="{card}; margin-bottom: 20px; display: flex; gap: 16px; align-items: flex-start">{ic("chip", 34)}<div><h2 style="{h2}">We can't add memory</h2><p style="margin: 6px 0 0; font-size: 26px; line-height: 1.4; color: {T2}">It's fixed. We make room by turning extras off.</p></div></section>
<section aria-label="Go back to Google TV" class="g" style="{card}"><div style="display: flex; gap: 16px; align-items: flex-start">{ic("undo", 34)}<div style="flex: 1; min-width: 0"><h2 style="{h2}">Go back to Google TV home</h2><p style="margin: 6px 0 0; font-size: 24px; line-height: 1.4; color: {T2}">Our app can't switch Google's home back on by itself. Scan for the one Mac command, or press to show it here.</p><button class="f gl" style="margin-top: 14px; height: 62px; padding: 0 26px; border-radius: 999px; color: #FFFFFF; font-size: 26px; font-weight: 700">Show the Mac step</button></div><button class="gl qz" aria-label="QR code for the steps" style="flex-shrink: 0; border-radius: 14px; padding: 8px; transform-origin: right bottom"><span style="display: block; border-radius: 8px; overflow: hidden">{qr_svg(112)}</span></button></div></section>
</div>
</div>
</main>'''
    pn = pins([('3', 30, 412), ('6', 1790, 196), ('6', 186, 486), ('2', 1790, 440)])
    notes = [
     ('R4', 'Only what\'s real', 'Total memory stays. The background-app limit and per-app bars are gone, since Android can\'t keep or show them.'),
     ('R4', 'One-time setup', 'Animation speed works after a one-time permission from your Mac. The label says so.'),
     ('R8', 'Android settings', 'Picture, Sound, Wi-Fi and Inputs open Android\'s own pages. Each gets checked on your TCL first.'),
     ('R2', 'A way back that works', 'An app can\'t turn Google\'s home back on, so this card shows the one Mac command, on screen or by QR code on your phone.'),
     ('Q6', 'Can\'t add memory', 'Your TV\'s memory is fixed. We free it up instead.'),
     ('G5', 'Glass, made light', 'Each backdrop is blurred once and reused, not live. If it still stutters on your 55-inch TV, the screens switch to solid panels.'),
     ('R5', 'One focus at a time', 'Fast has the ring. The rail marks Settings with a fill.'),
     ('R1', 'Bigger text', 'Settings names 28 px, descriptions 24 to 26 px.'),
    ]
    return screen(bg_aura(dim=.15), inner, pn), notes, '6 · Settings (glass)'

def motion():
    demo = ''.join(poster(p, i, 150, 225, True, False) for i, p in enumerate(POSTERS))
    rows = ''.join(f'<button class="cr" style="display: flex; align-items: center; gap: 16px; width: 100%; box-sizing: border-box; height: 78px; padding: 0 14px; border-radius: 22px; animation-delay: {i*2}s; color: #FFFFFF"><span aria-hidden="true" style="width: 52px; height: 52px; border-radius: 50%; flex-shrink: 0; background: {g}"></span><span style="width: 250px; font-size: 26px; font-weight: 600">{t}</span>{appicon(a, 40, 12, 18)}</button>' for i,(t,a,g) in enumerate([('Harbor Lights','N','linear-gradient(135deg,#2B1E5C,#A2386A)'),('The Fifth Bell','P','linear-gradient(135deg,#1E5C57,#7FE0C3)'),('Low Season','Y','linear-gradient(135deg,#FF9A8B,#FFC371)')]))
    def card(title, rest, focused, note, extra=''):
        return f'<div class="g{extra}" style="width: 268px; box-sizing: border-box; border-radius: 30px; padding: 22px 24px"><h3 style="margin: 0; font-size: 24px; font-weight: 700">{title}</h3><div style="display: flex; justify-content: space-around; align-items: center; height: 170px; margin-top: 10px">{rest}{focused}</div><div style="display: flex; justify-content: space-around; font-size: 18px; font-weight: 600; color: #C9D2DE"><span>Rest</span><span>Focus</span></div><p style="margin: 10px 0 0; font-size: 20px; line-height: 1.4; color: {T2}">{note}</p></div>'
    pst = lambda cls: f'<button class="{cls}" aria-label="Poster" style="width: 84px; height: 126px; border-radius: 18px; background: linear-gradient(160deg,#FF9A8B,#B83B5E); outline: 1px solid rgba(255,255,255,.22); outline-offset: -1px"></button>'
    tile = lambda cls: f'<button class="{cls} g" aria-label="App tile" style="width: 96px; height: 84px; border-radius: 22px; display: flex; align-items: center; justify-content: center">{appicon("N", 40, 12, 18)}</button>'
    btn = lambda cls, t: f'<button class="{cls}" style="height: 54px; padding: 0 18px; border-radius: 999px; background: #FFFFFF; color: #0B1220; font-size: 20px; font-weight: 700">{t}</button>'
    rowb = lambda cls: f'<button class="{cls}" aria-label="List row" style="width: 104px; height: 60px; border-radius: 18px; background: rgba(255,255,255,.08); display: flex; align-items: center; justify-content: center"><span aria-hidden="true" style="width: 36px; height: 36px; border-radius: 50%; background: linear-gradient(135deg,#1E5C57,#7FE0C3)"></span></button>'
    cur = f'<span style="position: relative; width: 64px; height: 64px; border-radius: 22px; display: flex; align-items: center; justify-content: center; background: rgba(255,255,255,.22)"><span aria-hidden="true" style="position: absolute; left: -16px; top: 16px; width: 6px; height: 32px; border-radius: 3px; background: #FFFFFF"></span>{ic("home", 32, sw=2.4)}</span>'
    foc = f'<span style="width: 64px; height: 64px; border-radius: 22px; display: flex; align-items: center; justify-content: center; color: {T2}; box-shadow: 0 0 0 4px #FFFFFF">{ic("search", 32)}</span>'
    sample = lambda solid: f'<div class="{"solid" if solid else ""}" style="width: 104px; height: 126px; position: relative; border-radius: 22px; overflow: hidden; background: linear-gradient(160deg,#E0936E,#1B3A52)"><div class="g" style="position: absolute; left: 10px; right: 10px; bottom: 10px; height: 60px; border-radius: 14px; display: flex; align-items: center; justify-content: center; font-size: 18px; font-weight: 700">Aa</div></div>'
    cards = card('Poster', pst('f'), pst('f on'), 'Lifts, glows, light passes over, art shifts a little.') + card('Glass tile', tile('f'), tile('f on'), 'Same three signals as posters.') + card('Button', btn('f', 'Rest'), btn('f on', 'Focus'), 'Dark gap keeps the ring visible on white.') + card('List row', rowb('r'), rowb('r on'), 'Brightens, ring, grows 1.02×.') + \
        f'<div class="g" style="width: 268px; box-sizing: border-box; border-radius: 30px; padding: 22px 24px"><h3 style="margin: 0; font-size: 24px; font-weight: 700">Page vs focus</h3><div style="display: flex; justify-content: space-around; align-items: center; height: 170px; margin-top: 10px">{cur}{foc}</div><div style="display: flex; justify-content: space-around; font-size: 18px; font-weight: 600; color: #C9D2DE"><span>This page</span><span>Focus</span></div><p style="margin: 10px 0 0; font-size: 20px; line-height: 1.4; color: {T2}">Page is a fill and bar, never a ring.</p></div>' + \
        f'<div class="g" style="width: 268px; box-sizing: border-box; border-radius: 30px; padding: 22px 24px"><h3 style="margin: 0; font-size: 24px; font-weight: 700">Less see-through</h3><div style="display: flex; justify-content: space-around; align-items: center; height: 170px; margin-top: 10px">{sample(False)}{sample(True)}</div><div style="display: flex; justify-content: space-around; font-size: 18px; font-weight: 600; color: #C9D2DE"><span>Glass</span><span>Solid</span></div><p style="margin: 10px 0 0; font-size: 20px; line-height: 1.4; color: {T2}">Solid panels if the TV is slow or you turn see-through off.</p></div>'
    toks = [('Focus in','220 ms','Ease-out (0.23, 1, 0.32, 1): quick start, soft landing.'),('Light pass','700 ms, once','Runs once when focus lands, never loops on the TV.'),('Lift','8 px up, 1.06×','With a soft white glow. List rows lift 2 px, 1.02×.'),('One ring','Dark gap + white','4 px dark gap, then 4 px white, so it shows on white buttons too. Never more than one.'),('Page change','250 ms','Fade plus a 12 px slide in the direction you pressed.'),('Held arrow','No easing','Holding an arrow jumps focus with no lift or light pass.'),('Reduce motion','Ring only','No lift, no light pass, no art shift.'),('Blur once','400 ms fade','Each backdrop is blurred once when it loads and reused. A new one fades in. Checked on your 55-inch TV.')]
    th = ''.join(f'<div class="g" style="border-radius: 26px; padding: 18px 22px"><div style="font-size: 20px; font-weight: 600; color: #C9D2DE">{l}</div><div style="margin-top: 4px; font-size: 26px; font-weight: 700">{v}</div><div style="margin-top: 4px; font-size: 20px; line-height: 1.4; color: {T2}">{d}</div></div>' for l,v,d in toks)
    return f'''<div style="width: 1920px; height: 1500px; position: relative; overflow: hidden; box-sizing: border-box; padding: 72px 96px; background: #0A1220; color: #FFFFFF">
<div aria-hidden="true" style="position: absolute; inset: 0">{bg_aura(dim=.1)}</div>
<div style="position: relative">
<h1 style="margin: 0; font-size: 52px; font-weight: 700; letter-spacing: -0.02em">7 · Focus and motion (glass)</h1>
<p style="margin: 10px 0 0; max-width: 1500px; font-size: 26px; line-height: 1.45; color: {T2}">On a TV, “hover” is wherever the remote's focus sits. One thing has focus at a time. It lifts toward you, gets a ring (a dark gap, then white) and a soft glow, and a band of light passes across it once. Poster art shifts slightly for depth. Hover any card here to try it.</p>
<section aria-label="Live demo" class="g" style="margin-top: 32px; border-radius: 36px; padding: 28px 40px 40px; display: flex; gap: 56px">
<div style="flex: 1; min-width: 0"><h2 style="margin: 0; font-size: 28px; font-weight: 700">Live: focus moving along a row</h2><p style="margin: 4px 0 30px; font-size: 22px; color: {T2}">Plays by itself here. On the TV, each press of Right moves it one step.</p><div style="display: flex; gap: 30px; padding-left: 8px">{demo}</div></div>
<div style="width: 470px; flex-shrink: 0"><h2 style="margin: 0; font-size: 28px; font-weight: 700">Live: a list</h2><p style="margin: 4px 0 16px; font-size: 22px; color: {T2}">Rows brighten and ring, and grow only a touch.</p>{rows}</div>
</section>
<section aria-label="Each focus style" style="margin-top: 28px; display: flex; flex-wrap: wrap; gap: 24px">{cards}</section>
<section aria-label="Timing" style="margin-top: 28px; display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 20px 24px">{th}</section>
</div>
</div>'''

SCREENS = [('HomeGlass', home), ('HomeEmptyGlass', lambda: home(False)), ('HomeMoreGlass', homemore), ('SearchGlass', search), ('DetailsGlass', details), ('AppsGlass', apps), ('SettingsGlass', settings)]
TITLES = {'HomeGlass': '1 · Home (glass)', 'HomeEmptyGlass': '1b · Home, nothing to continue (glass)', 'HomeMoreGlass': '2 · Home, scrolled down (glass)', 'SearchGlass': '3 · Search (glass)', 'DetailsGlass': '4 · Movie details (glass)', 'AppsGlass': '5 · Apps and bloatware (glass)', 'SettingsGlass': '6 · Settings (glass)', 'MotionGlass': '7 · Focus and motion (glass)'}

def board(scr, notes, title):
    return f'<div style="width: 1920px; height: 1500px; position: relative; overflow: hidden; background: #0D1320">\n{scr}\n{band(title, notes)}\n</div>'

def write_dc(name, title, body, h=1500):
    s = f'''<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<title>{title}</title>
<script src="./support.js"></script>
</head>
<body>
<x-dc>
<helmet>
{FONT}
<style>
{CSS}
</style>
</helmet>
{body}
</x-dc>
<script type="text/x-dc" data-dc-script data-props='{{"$preview":{{"width":1920,"height":{h}}}}}'>
class Component extends DCLogic {{
  renderVals() {{
    return {{}};
  }}
}}
</script>
</body>
</html>
'''
    (OUT/f'{name}.dc.html').write_text(s)

def write_static(fname, title, body, w=1920):
    s = f'''<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width={w}">
<title>{title}</title>
{FONT}
<style>
{CSS}
</style>
</head>
<body>
{body}
</body>
</html>
'''
    (STATIC/fname).write_text(s)

if __name__ == '__main__':
    for name, fn in SCREENS:
        scr, notes, title = fn()
        write_dc(name, title, board(scr, notes, title))
        write_static(f'{name}.html', title, board(scr, notes, title))
        write_static(f'{name}-screen.html', title, scr)
    m = motion()
    write_dc('MotionGlass', TITLES['MotionGlass'], m)
    write_static('MotionGlass.html', TITLES['MotionGlass'], m)
    print('written', OUT, STATIC)
