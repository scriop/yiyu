import os, subprocess, time, math
from PIL import Image

ROOT = r"C:\3.Personal\huJrs\logo-preview\arrowHero"
ROOT_F = ROOT.replace("\\", "/")
CHROME = r"C:\Program Files\Google\Chrome\Application\chrome.exe"
os.makedirs(os.path.join(ROOT, "masters"), exist_ok=True)

S2_BASE = "M268,182 L808,166 C838,165 856,188 848,216 L732,812 C725,838 704,852 676,850 L206,826 C178,824 164,802 170,776 L242,210 C245,192 254,182 268,182 Z"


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
    den = v[0]*u[1] - v[1]*u[0]
    t = ((q[0]-p[0])*u[1] - (q[1]-p[1])*u[0]) / den
    return (p[0] + t*v[0], p[1] + t*v[1])


def chevron(p, cx, cy, angle, direction, band=72, w=210, h=310, color_kind="white", mono=False):
    A = (-w/2, -h/2)
    B = (w/2, 0.0)
    C = (-w/2, h/2)
    L = math.hypot(w, h/2)
    n1 = (-(h/2)/L * band, w/L * band)
    n2 = (-(h/2)/L * band, -w/L * band)
    E = line_inter((A[0]+n1[0], A[1]+n1[1]), (w, h/2), (C[0]+n2[0], C[1]+n2[1]), (w, -h/2))
    x_in = A[0] + band * 0.85
    F = line_inter((x_in, 0), (0, 1), (A[0]+n1[0], A[1]+n1[1]), (w, h/2))
    D = (F[0], -F[1])
    # Validity asserts on local geometry (non-self-intersecting clean band)
    assert E[0] > x_in + 8, f"chevron inner apex too far left: E={E}, x_in={x_in}"
    assert -h/2 + 12 < F[1] < -4, f"chevron inner F out of band range: {F}"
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
    col = "#000000" if mono else (f"url(#{p}-red)" if color_kind == "red" else f"url(#{p}-white)")
    xs_f = [pt[0] for pt in final_pts]
    ys_f = [pt[1] for pt in final_pts]
    return f'<polygon points="{pstr}" fill="{col}"/>', (min(xs_f), min(ys_f), max(xs_f), max(ys_f))


def ball_small(p, cx, cy, r, mono=False, uid="b"):
    if mono:
        return f'<circle cx="{cx}" cy="{cy}" r="{r}" fill="#000000"/>'
    # Mini basketball: simple dark cross seam line so even tiny ball reads as basketball (clean, not noisy)
    return f'''
      <circle cx="{cx}" cy="{cy}" r="{r}" fill="url(#{p}-ball)"/>
      <g stroke="#3B0D12" stroke-width="{r*0.11:.1f}" fill="none" stroke-linecap="round">
        <line x1="{cx}" y1="{cy-r*0.95:.1f}" x2="{cx}" y2="{cy+r*0.95:.1f}"/>
        <line x1="{cx-r*0.95:.1f}" y1="{cy}" x2="{cx+r*0.95:.1f}" y2="{cy}"/>
      </g>
      <circle cx="{cx-r*0.32:.1f}" cy="{cy-r*0.35:.1f}" r="{r*0.18:.1f}" fill="#FFFFFF" opacity=".35"/>
    '''


BAR_TOP = "M212,252 L812,224 L818,276 L218,304 Z"


def bar_top(p, mono=False):
    return f'<path d="{BAR_TOP}" fill="{("#000000" if mono else f"url(#{p}-red)")}"/>'


def wrap_symbol(p, parts, bboxes, ball_bb, mono=False):
    # Check no part overlaps red top bar (bar bottom ~304) and parts don't overlap each other unless intended
    assert all(b[1] >= 326 for b in bboxes), f"arrow touches top bar: {bboxes}"
    for b in bboxes:
        assert b[0] >= 200 and b[2] <= 774 and b[1] >= 320 and b[3] <= 690, f"arrow out of main body safe area: {b}"
    if ball_bb is not None:
        bx0, by0, bx1, by1 = ball_bb
        assert by1 <= 786, f"ball too low: {ball_bb}"
    return bar_top(p, mono) + "".join(parts)


def make_variant(p, spec, mono=False):
    parts, bbs = [], []
    for idx, sp in enumerate(spec["arrows"]):
        cx, cy, angle, direction, col = sp
        w, h, band = float(spec.get("w", 200)), float(spec.get("h", 300)), spec.get("band", 70)
        for _ in range(80):
            svg, bb = chevron(p, cx, cy, angle, direction, band=band*min(1.0, (w/200.0)), w=w, h=h, color_kind=col, mono=mono)
            ok = (bb[0] >= 206 and bb[2] <= 768 and bb[1] >= 326 and bb[3] <= 684)
            if ok:
                break
            if bb[0] < 206: cx += (206 - bb[0]) * 0.6 + 1
            if bb[2] > 768: cx -= (bb[2] - 768) * 0.6 + 1
            if bb[1] < 326: cy += (326 - bb[1]) * 0.6 + 1
            if bb[3] > 684: cy -= (bb[3] - 684) * 0.6 + 1
            w *= 0.98
            h *= 0.98
        parts.append(svg)
        bbs.append(bb)
    bx, by, br = spec["ball"]
    b_svg = ball_small(p, bx, by, br, mono=mono, uid=p[-6:])
    parts.append(b_svg)
    return wrap_symbol(p, parts, bbs, (bx-br, by-br, bx+br, by+br), mono)


specs = {
    "a1": ({"arrows": [(334, 494, 0, "right", "white"), (666, 494, 0, "left", "red")], "band": 70, "w": 202, "h": 304, "ball": (514, 736, 44)},
           "A1 · 白红巨箭 + 脚下小球（最贴 S2）"),
    "a2": ({"arrows": [(334, 494, 0, "right", "white"), (666, 494, 0, "left", "white")], "band": 70, "w": 202, "h": 304, "ball": (514, 736, 44)},
           "A2 · 双白巨箭 + 脚下红小球（箭头最纯）"),
    "a3": ({"arrows": [(326, 492, 8, "right", "white"), (552, 512, 8, "right", "white")], "band": 66, "w": 188, "h": 290, "ball": (686, 672, 46)},
           "A3 · 双人同向运球（无对视脸）"),
    "a4": ({"arrows": [(318, 484, -10, "right", "white"), (678, 484, 10, "left", "white")], "band": 68, "w": 196, "h": 292, "ball": (564, 720, 44)},
           "A4 · 外八跃动双巨箭 + 偏轴小球"),
}

builders = list(specs.items())
bundles = []
for key, (spec, title) in builders:
    p = f"ah_{key}"
    defs_p = defs(p)
    sc = make_variant(p, spec, mono=False)
    sm = make_variant(p, spec, mono=True)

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
        prof = f"C:/Users/scrip/AppData/Local/Temp/chrome_ah_{key}_{kind}_{int(time.time()*1000000) % 1000000000}"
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
    bundles.append((key, title, inline_full, adp_inline))

cards = ""
for key, title, inline_full, adp_inline in bundles:
    cards += f"""
    <div class="card">
      <div class="bw">{inline_full}</div>
      <h2>{title}</h2>
      <div class="rw">
        <div class="lad"><div class="lb48">{inline_full}</div><div class="lb32">{inline_full}</div><span>48 / 32px</span></div>
        <div class="adpc"><div class="adpb">{adp_inline}</div><span>圆遮罩</span></div>
      </div>
    </div>"""

page = f"""<!doctype html><html><head><meta charset="utf-8"><style>
*{{box-sizing:border-box}}
body{{margin:0;padding:26px;width:1380px;background:#EEF2F7;font-family:-apple-system,'PingFang SC','Microsoft YaHei',sans-serif;color:#131720}}
h1{{margin:0 0 6px;font-size:28px}}.sub{{font-size:14px;color:#646E7E;margin-bottom:20px}}
.g{{display:grid;grid-template-columns:1fr 1fr;gap:20px}}
.card{{background:#fff;border-radius:24px;padding:22px;display:flex;align-items:center;gap:24px;box-shadow:0 8px 22px rgba(0,0,0,.05)}}
.bw{{width:230px;height:230px;flex-shrink:0}}svg.art{{width:100%;height:100%;display:block}}
h2{{font-size:22px;margin:0 0 8px}}
.rw{{margin-top:16px;display:flex;align-items:flex-end;gap:22px}}
.lad{{display:flex;align-items:flex-end;gap:12px;font-size:11px;color:#8A92A0}}
.lb48{{width:48px;height:48px}}.lb32{{width:32px;height:32px}}
.lb48 svg,.lb32 svg{{width:100%;height:100%;display:block}}
.adpc{{display:flex;flex-direction:column;align-items:center;font-size:10px;color:#6E7682;gap:4px}}
.adpb{{width:58px;height:58px;border-radius:50%;overflow:hidden}}
</style></head><body>
<h1>箭头才是主体 · 篮球只作小装饰</h1>
<div class="sub">左右两支大箭头占据视觉中心（当两个打球的人），篮球缩小到箭头高度的约 1/3 以内放在脚下/身侧当小点缀；顶部红「一」压细上移。</div>
<div class="g">{cards}</div>
</body></html>"""

pp = os.path.join(ROOT, "overview.html")
with open(pp, "w", encoding="utf-8") as f:
    f.write(page)
prof = f"C:/Users/scrip/AppData/Local/Temp/chrome_ah_sheet_{int(time.time()*1000)}"
cmd = [CHROME, "--headless", "--disable-gpu", "--hide-scrollbars", "--no-sandbox", f"--user-data-dir={prof}", f"--window-size=1380,740", f"--screenshot={ROOT_F}/arrow-hero-options.png", "file:///" + pp.replace("\\", "/")]
subprocess.run(cmd, check=True, timeout=60, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
print("arrow-hero generated OK")
