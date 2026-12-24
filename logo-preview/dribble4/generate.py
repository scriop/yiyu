import os, subprocess, time, math
from PIL import Image

ROOT = r"C:\3.Personal\huJrs\logo-preview\dribble4"
ROOT_F = ROOT.replace("\\", "/")
CHROME = r"C:\Program Files\Google\Chrome\Application\chrome.exe"
os.makedirs(os.path.join(ROOT, "masters"), exist_ok=True)

S2_BASE = "M268,182 L808,166 C838,165 856,188 848,216 L732,812 C725,838 704,852 676,850 L206,826 C178,824 164,802 170,776 L242,210 C245,192 254,182 268,182 Z"
V1_BAR = "M214,306 L810,276 L816,344 L220,374 Z"


def defs(p):
    return f'''
    <defs>
      <linearGradient id="{p}-dark" x1="0.1" y1="0" x2="0.9" y2="1">
        <stop offset="0%" stop-color="#2F3642"/>
        <stop offset="50%" stop-color="#1B1F28"/>
        <stop offset="100%" stop-color="#0E1117"/>
      </linearGradient>
      <linearGradient id="{p}-bg" x1="0" y1="0" x2="1" y2="1">
        <stop offset="0%" stop-color="#2A303C"/>
        <stop offset="100%" stop-color="#12151C"/>
      </linearGradient>
      <linearGradient id="{p}-red" x1="0.1" y1="0" x2="0.9" y2="1">
        <stop offset="0%" stop-color="#FF7250"/>
        <stop offset="48%" stop-color="#F04436"/>
        <stop offset="100%" stop-color="#D21D26"/>
      </linearGradient>
      <radialGradient id="{p}-ball" cx="0.32" cy="0.28" r="0.8">
        <stop offset="0%" stop-color="#FF8A5E"/>
        <stop offset="48%" stop-color="#F04733"/>
        <stop offset="100%" stop-color="#C71D24"/>
      </radialGradient>
      <linearGradient id="{p}-white" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0%" stop-color="#FFFFFF"/>
        <stop offset="100%" stop-color="#EAEEF6"/>
      </linearGradient>
      <filter id="{p}-shadow" x="-30%" y="-30%" width="160%" height="175%">
        <feDropShadow dx="0" dy="20" stdDeviation="22" flood-color="#0B1020" flood-opacity=".24"/>
      </filter>
      <filter id="{p}-symShadow" x="-20%" y="-20%" width="140%" height="150%">
        <feDropShadow dx="0" dy="8" stdDeviation="10" flood-color="#000000" flood-opacity=".26"/>
      </filter>
    </defs>
    '''


def shell_base(p):
    return f'''
      <path d="{S2_BASE}" fill="url(#{p}-dark)" stroke-linejoin="round"/>
      <path d="{S2_BASE}" fill="none" stroke="#FFFFFF" stroke-opacity=".22" stroke-width="4" stroke-linejoin="round"/>
      <path d="M268,182 L808,166" stroke="#FFFFFF" stroke-opacity=".36" stroke-width="4" stroke-linecap="round"/>
    '''


def line_inter(p, v, q, u):
    # p + t*v == q + s*u
    den = v[0]*u[1] - v[1]*u[0]
    t = ((q[0]-p[0])*u[1] - (q[1]-p[1])*u[0]) / den
    return (p[0] + t*v[0], p[1] + t*v[1])


def chevron(p, cx, cy, angle, direction, stroke=48, band=34, mono=False, scale=1.0):
    # Exact uniform-thickness chevron band polygon in local coords, bounding box is exact vertices
    w, h = 112.0 * scale, 144.0 * scale
    A = (-w/2, -h/2)
    B = (w/2, 0.0)
    C = (-w/2, h/2)
    # Top arm direction A->B, inward normal into interior notch
    L = math.hypot(w, h/2)
    n1 = (-(h/2)/L * band, w/L * band)
    # Bottom arm C->B direction, inward normal into interior notch
    n2 = (-(h/2)/L * band, -w/L * band)
    E = line_inter((A[0]+n1[0], A[1]+n1[1]), (w, h/2), (C[0]+n2[0], C[1]+n2[1]), (w, -h/2))
    x_in = A[0] + band * 0.95
    F = line_inter((x_in, 0), (1, 0), (A[0]+n1[0], A[1]+n1[1]), (w, h/2))
    D = (F[0], -F[1])
    pts = [A, B, C, D, E, F]
    if direction == "left":
        pts = [(-x, y) for (x, y) in pts]
    rad = math.radians(angle)
    rot = [(x * math.cos(rad) - y * math.sin(rad), x * math.sin(rad) + y * math.cos(rad)) for x, y in pts]
    xs = [pt[0] for pt in rot]
    ys = [pt[1] for pt in rot]
    ox = cx - (min(xs) + max(xs)) / 2
    oy = cy - (min(ys) + max(ys)) / 2
    final_pts = [(x + ox, y + oy) for x, y in rot]
    pstr = " ".join(f"{x:.1f},{y:.1f}" for x, y in final_pts)
    col = "#000000" if mono else f"url(#{p}-white)"
    xs_f = [pt[0] for pt in final_pts]
    ys_f = [pt[1] for pt in final_pts]
    bb = (min(xs_f), min(ys_f), max(xs_f), max(ys_f))
    return f'<polygon points="{pstr}" fill="{col}" stroke-linejoin="miter"/>', bb


def ball(p, cx, cy, r, mono=False, uid="b"):
    if mono:
        return f'''
          <defs><mask id="{p}-bm-{uid}" maskUnits="userSpaceOnUse" x="0" y="0" width="1024" height="1024">
            <rect width="1024" height="1024" fill="black"/>
            <circle cx="{cx}" cy="{cy}" r="{r}" fill="white"/>
            <g stroke="black" stroke-width="{r*0.09:.1f}" fill="none" stroke-linecap="round">
              <line x1="{cx}" y1="{cy-r}" x2="{cx}" y2="{cy+r}"/>
              <path d="M{cx-r:.1f},{cy:.1f} Q{cx:.1f},{cy-r*0.2:.1f} {cx+r:.1f},{cy:.1f}"/>
            </g>
          </mask></defs>
          <rect x="{cx-r-4}" y="{cy-r-4}" width="{2*r+8}" height="{2*r+8}" fill="#000000" mask="url(#{p}-bm-{uid})"/>
        '''
    sw = r * 0.085
    seams = f'''
      <g clip-path="url(#{p}-clip-{uid})" fill="none" stroke="#3B0D12" stroke-width="{sw:.1f}" stroke-linecap="round" opacity=".92">
        <line x1="{cx}" y1="{cy-r}" x2="{cx}" y2="{cy+r}"/>
        <path d="M{cx-r:.1f},{cy:.1f} Q{cx:.1f},{cy-r*0.2:.1f} {cx+r:.1f},{cy:.1f}"/>
        <path d="M{cx-r*0.78:.1f},{cy-r*0.62:.1f} Q{cx-r*0.36:.1f},{cy:.1f} {cx-r*0.78:.1f},{cy+r*0.62:.1f}"/>
        <path d="M{cx+r*0.78:.1f},{cy-r*0.62:.1f} Q{cx+r*0.36:.1f},{cy:.1f} {cx+r*0.78:.1f},{cy+r*0.62:.1f}"/>
      </g>'''
    return f'''
      <defs><clipPath id="{p}-clip-{uid}"><circle cx="{cx}" cy="{cy}" r="{r}"/></clipPath></defs>
      <circle cx="{cx}" cy="{cy}" r="{r}" fill="url(#{p}-ball)"/>
      {seams}
      <circle cx="{cx}" cy="{cy}" r="{r}" fill="none" stroke="#FFFFFF" stroke-opacity=".38" stroke-width="{max(3.0, r*0.03):.1f}"/>
      <ellipse cx="{cx-r*0.34:.1f}" cy="{cy-r*0.52:.1f}" rx="{r*0.3:.1f}" ry="{r*0.13:.1f}" transform="rotate(-28 {cx-r*0.34:.1f} {cy-r*0.52:.1f})" fill="#FFFFFF" opacity=".28"/>
    '''


def make(p, angle, lc, rc, bc, band=32, scale=1.0, mono=False):
    bar_fill = "#000000" if mono else f"url(#{p}-red)"
    cl, lb = chevron(p, lc[0], lc[1], angle, "right", band=band, scale=scale, mono=mono)
    cr, rb = chevron(p, rc[0], rc[1], -angle, "left", band=band, scale=scale, mono=mono)
    b = ball(p, bc[0], bc[1], bc[2], mono, uid=p[-8:])
    bx0, by0, bx1, by1 = bc[0] - bc[2], bc[1] - bc[2], bc[0] + bc[2], bc[1] + bc[2]
    # Exact polygon non-overlap checks
    assert lb[1] >= 386, f"left arrow too close to red bar (bar bottom ~376): {lb}"
    assert rb[1] >= 386, f"right arrow too close to red bar: {rb}"
    assert lb[2] < rb[0] - 70, f"left and right arrows too close: {lb} vs {rb}"
    for nm, bb in [("L", lb), ("R", rb)]:
        sep_x = max(0.0, max(bb[0] - bx1, bx0 - bb[2]))
        sep_y = max(0.0, max(bb[1] - by1, by0 - bb[3]))
        dist = math.hypot(sep_x, sep_y)
        assert dist >= 24, f"{nm} arrow too close to ball: dist={dist:.1f}, bb={bb}, ball={(bx0,by0,bx1,by1)}"
    for bb in [lb, rb]:
        assert bb[0] >= 208 and bb[2] <= 758 and bb[3] <= 750, f"arrow out of safe interior: {bb}"
    assert by1 <= 784 and bx0 >= 260 and bx1 <= 680, f"ball out of safe interior: {(bx0,by0,bx1,by1)}"
    print(f"{p} mono={mono} OK: barGap={lb[1]-376:.0f}, ballGapY={by0-max(lb[3],rb[3]):.0f}, midXgap={rb[0]-lb[2]:.0f}")
    return f'<path d="{V1_BAR}" fill="{bar_fill}"/>' + cl + cr + b


def s1(p, mono=False):
    return make(p, angle=0, lc=(304, 476), rc=(688, 476), bc=(496, 672, 98), band=32, scale=1.0, mono=mono), "S1", ""


def s2(p, mono=False):
    return make(p, angle=14, lc=(310, 480), rc=(682, 480), bc=(496, 676, 98), band=32, scale=1.0, mono=mono), "S2", ""


def s3(p, mono=False):
    return make(p, angle=24, lc=(316, 480), rc=(676, 480), bc=(496, 678, 96), band=30, scale=0.96, mono=mono), "S3", ""


builders = [("s1", s1), ("s2", s2), ("s3", s3)]
bundles = []
for key, fn in builders:
    p = f"d4_{key}"
    defs_p = defs(p)
    sc, _, _ = fn(p, mono=False)
    sm, _, _ = fn(p, mono=True)

    legacy_svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="1024" height="1024">{defs_p}<g filter="url(#{p}-shadow)">{shell_base(p)}</g><g filter="url(#{p}-symShadow)">{sc}</g></svg>'
    round_svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="1024" height="1024">{defs_p}<circle cx="512" cy="512" r="512" fill="url(#{p}-bg)"/><g>{sc}</g></svg>'
    fg_svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" width="432" height="432">{defs_p}<g transform="translate(54 54) scale(0.098) translate(-512 -505)">{sc}</g></svg>'
    mono_svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" width="432" height="432"><g transform="translate(54 54) scale(0.098) translate(-512 -505)">{sm}</g></svg>'
    bg_svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" width="432" height="432">{defs_p}<rect width="108" height="108" fill="url(#{p}-bg)"/></svg>'

    mdir = os.path.join(ROOT, "masters", key)
    os.makedirs(mdir, exist_ok=True)
    with open(os.path.join(ROOT, "masters", f"{key}.svg"), "w", encoding="utf-8") as f:
        f.write(legacy_svg)

    rpaths = {}
    for kind, svg, size in [("legacy", legacy_svg, 1024), ("round", round_svg, 1024), ("fg", fg_svg, 432), ("mono", mono_svg, 432), ("bg", bg_svg, 432)]:
        hp = os.path.join(mdir, f"_{kind}.html")
        with open(hp, "w", encoding="utf-8") as f:
            f.write(f'<!doctype html><html><head><meta charset="utf-8"><style>html,body{{margin:0;padding:0;background:transparent;overflow:hidden}}svg{{display:block;width:{size}px;height:{size}px}}</style></head><body>{svg}</body></html>')
        out_p = os.path.join(mdir, f"_{kind}.png")
        prof = f"C:/Users/scrip/AppData/Local/Temp/chrome_d4_{key}_{kind}_{int(time.time()*1000000) % 1000000000}"
        cmd = [CHROME, "--headless", "--disable-gpu", "--hide-scrollbars", "--no-sandbox", f"--user-data-dir={prof}", "--default-background-color=00000000", f"--window-size={size},{size}", f"--screenshot={out_p}", "file:///" + hp.replace("\\", "/")]
        subprocess.run(cmd, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=50)
        os.remove(hp)
        rpaths[kind] = out_p

    bdir = os.path.join(ROOT, "android", key)
    os.makedirs(bdir, exist_ok=True)
    for dpi, px in {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}.items():
        dp = os.path.join(bdir, f"mipmap-{dpi}")
        os.makedirs(dp, exist_ok=True)
        for sk, name in [("fg", "ic_launcher_foreground.png"), ("mono", "ic_launcher_monochrome.png"), ("bg", "ic_launcher_background.png")]:
            Image.open(rpaths[sk]).resize((px, px), Image.LANCZOS).save(os.path.join(dp, name))
    for dpi, px in {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}.items():
        dp = os.path.join(bdir, f"mipmap-{dpi}")
        os.makedirs(dp, exist_ok=True)
        Image.open(rpaths["legacy"]).resize((px, px), Image.LANCZOS).save(os.path.join(dp, "ic_launcher.png"))
        Image.open(rpaths["round"]).resize((px, px), Image.LANCZOS).save(os.path.join(dp, "ic_launcher_round.png"))
    adir = os.path.join(bdir, "mipmap-anydpi-v26")
    os.makedirs(adir, exist_ok=True)
    xml = '''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@mipmap/ic_launcher_background" />
    <foreground android:drawable="@mipmap/ic_launcher_foreground" />
    <monochrome android:drawable="@mipmap/ic_launcher_monochrome" />
</adaptive-icon>
'''
    for xn in ["ic_launcher.xml", "ic_launcher_round.xml"]:
        with open(os.path.join(adir, xn), "w", encoding="utf-8") as f:
            f.write(xml)
    Image.open(rpaths["legacy"]).save(os.path.join(bdir, "icon-1024.png"))
    Image.open(rpaths["legacy"]).resize((512, 512), Image.LANCZOS).save(os.path.join(bdir, "ic_brand_logo.png"))

    inline_full = legacy_svg.replace('width="1024" height="1024"', 'class="art"')
    adp_inline = f'<svg viewBox="0 0 108 108" style="width:100%;height:100%;display:block">{defs_p}<rect width="108" height="108" fill="url(#{p}-bg)"/><g transform="translate(54 54) scale(0.098) translate(-512 -505)">{sc}</g></svg>'
    bundles.append((key, fn.__name__, inline_full, adp_inline))

titles = {"s1": "S1 · 水平双箭宽距（最直白）", "s2": "S2 · 微倾 14° 拍球（推荐）", "s3": "S3 · 内倾 24° 下压球"}
subs = {
    "s1": "两支 V1 水平白箭保持水平在上、彼此宽距，球在正下方",
    "s2": "左右白箭向内下微倾 14° 指向球肩，动作像双手拍球",
    "s3": "内倾角度稍大到 24°，手势更明显",
}
cards = ""
for key, _, inline_full, adp_inline in bundles:
    cards += f"""
    <div class="card">
      <div class="bw">{inline_full}</div>
      <h2>{titles[key]}</h2>
      <div class="sub2">{subs[key]}</div>
      <div class="rw">
        <div class="lad"><div class="lb48">{inline_full}</div><div class="lb32">{inline_full}</div><span>48/32px</span></div>
        <div class="adpc"><div class="adpb">{adp_inline}</div><span>圆遮罩</span></div>
      </div>
    </div>"""

page = f"""<!doctype html><html><head><meta charset="utf-8"><style>
*{{box-sizing:border-box}}
body{{margin:0;padding:26px;width:1520px;background:#EEF2F7;font-family:-apple-system,'PingFang SC','Microsoft YaHei',sans-serif;color:#131720}}
h1{{margin:0 0 6px;font-size:28px}}.sub{{font-size:14px;color:#646E7E;margin-bottom:20px}}
.g{{display:grid;grid-template-columns:repeat(3,1fr);gap:20px}}
.card{{background:#fff;border-radius:24px;padding:22px;text-align:center;box-shadow:0 8px 22px rgba(0,0,0,.05)}}
.bw{{width:250px;height:250px;margin:0 auto 12px}}svg.art{{width:100%;height:100%;display:block}}
h2{{font-size:21px;margin:4px 0 6px}}.sub2{{font-size:13px;color:#F04436;font-weight:600}}
.rw{{margin-top:16px;display:flex;align-items:flex-end;justify-content:space-between}}
.lad{{display:flex;align-items:flex-end;gap:12px;font-size:11px;color:#8A92A0}}
.lb48,.lb32{{}} .lb48{{width:48px;height:48px}}.lb32{{width:32px;height:32px}}
.lb48 svg,.lb32 svg{{width:100%;height:100%;display:block}}
.adpc{{display:flex;flex-direction:column;align-items:center;font-size:10px;color:#6E7682;gap:4px}}
.adpb{{width:58px;height:58px;border-radius:50%;overflow:hidden}}
</style></head><body>
<h1>V1 原版双白箭保留 · 球放两支箭下面拍球（防重叠版）</h1>
<div class="sub">几何断言已保证：两箭彼此分离、与上方红「一」和下方篮球都留有干净间距、不超出斜切黑底。</div>
<div class="g">{cards}</div>
</body></html>"""

pp = os.path.join(ROOT, "overview.html")
with open(pp, "w", encoding="utf-8") as f:
    f.write(page)
prof = f"C:/Users/scrip/AppData/Local/Temp/chrome_d4_sheet_{int(time.time()*1000)}"
cmd = [CHROME, "--headless", "--disable-gpu", "--hide-scrollbars", "--no-sandbox", f"--user-data-dir={prof}", f"--window-size=1520,600", f"--screenshot={ROOT_F}/dribble4-options.png", "file:///" + pp.replace("\\", "/")]
subprocess.run(cmd, check=True, timeout=60, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
print("dribble4 generated OK")
