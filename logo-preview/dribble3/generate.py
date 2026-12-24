import os, subprocess, time, math
from PIL import Image

ROOT = r"C:\3.Personal\huJrs\logo-preview\dribble3"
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


def chevron(p, tx, ty, angle, direction, stroke=52, a=68, b=50, mono=False):
    sgn = 1 if direction == "right" else -1
    pts_local = [(-a * sgn, -b), (a * sgn, 0), (-a * sgn, b)]
    rad = math.radians(angle)
    rot = [(x * math.cos(rad) - y * math.sin(rad), x * math.sin(rad) + y * math.cos(rad)) for x, y in pts_local]
    xs = [pt[0] for pt in rot]
    ys = [pt[1] for pt in rot]
    ox = tx - (min(xs) + max(xs)) / 2
    oy = ty - (min(ys) + max(ys)) / 2
    d = "M" + " L".join(f"{x + ox:.1f},{y + oy:.1f}" for x, y in rot)
    col = "#000000" if mono else f"url(#{p}-white)"
    return f'<path d="{d}" fill="none" stroke="{col}" stroke-width="{stroke}" stroke-linejoin="miter" stroke-miterlimit="6" stroke-linecap="butt"/>'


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


def bar_red(p, mono=False):
    return f'<path d="{V1_BAR}" fill="{("#000000" if mono else f"url(#{p}-red)")}"/>'


# R1-R4 with authentic V1 chevron proportions (narrow & tall like original > <)
def r2(p, mono=False):
    a1 = chevron(p, 352, 448, 28, "right", stroke=50, a=42, b=76, mono=mono)
    a2 = chevron(p, 300, 570, 28, "right", stroke=46, a=38, b=68, mono=mono)
    b = ball(p, 596, 664, 110, mono=mono, uid="r2")
    return bar_red(p, mono) + a1 + a2 + b, "R2 · 双手同向拍球（推荐）", "两支白箭一前一后在左上方同向朝右下拍球，绝无双眼对称"


def r1(p, mono=False):
    a1 = chevron(p, 318, 448, 18, "right", stroke=54, a=44, b=82, mono=mono)
    a2 = chevron(p, 672, 534, 32, "right", stroke=44, a=36, b=62, mono=mono)
    b = ball(p, 570, 670, 106, mono=mono, uid="r1")
    return bar_red(p, mono) + a1 + a2 + b, "R1 · 大小错位拍球", "左箭大偏高、右箭小偏低，球落在右下方打破中轴"


def r3(p, mono=False):
    a1 = chevron(p, 306, 544, 14, "right", stroke=50, a=42, b=74, mono=mono)
    a2 = chevron(p, 668, 434, -20, "left", stroke=50, a=42, b=72, mono=mono)
    b = ball(p, 416, 666, 106, mono=mono, uid="r3")
    return bar_red(p, mono) + a1 + a2 + b, "R3 · 一高一低错层", "左箭偏低、右箭偏高，篮球靠左下不对中"


def r4(p, mono=False):
    a1 = chevron(p, 334, 430, 8, "right", stroke=48, a=42, b=68, mono=mono)
    a2 = chevron(p, 334, 564, 8, "right", stroke=48, a=42, b=68, mono=mono)
    b = ball(p, 644, 650, 110, mono=mono, uid="r4")
    return bar_red(p, mono) + a1 + a2 + b, "R4 · 双箭左侧推球", "两支白箭在左侧上下同向朝右，篮球在右下方被推送"


builders = [("r1", r1), ("r2", r2), ("r3", r3), ("r4", r4)]

bundles = []
for key, fn in builders:
    p = f"d3_{key}"
    defs_p = defs(p)
    sc_body, title, sub = fn(p, mono=False)
    sm_body, _, _ = fn(p, mono=True)

    legacy_svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="1024" height="1024">{defs_p}<g filter="url(#{p}-shadow)">{shell_base(p)}</g><g filter="url(#{p}-symShadow)">{sc_body}</g></svg>'
    round_svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="1024" height="1024">{defs_p}<circle cx="512" cy="512" r="512" fill="url(#{p}-bg)"/><g>{sc_body}</g></svg>'
    fg_svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" width="432" height="432">{defs_p}<g transform="translate(54 54) scale(0.098) translate(-512 -505)">{sc_body}</g></svg>'
    mono_svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" width="432" height="432"><g transform="translate(54 54) scale(0.098) translate(-512 -505)">{sm_body}</g></svg>'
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
        prof = f"C:/Users/scrip/AppData/Local/Temp/chrome_d3_{key}_{kind}_{int(time.time()*1000000) % 1000000000}"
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
    adp_inline = f'<svg viewBox="0 0 108 108" style="width:100%;height:100%;display:block">{defs_p}<rect width="108" height="108" fill="url(#{p}-bg)"/><g transform="translate(54 54) scale(0.098) translate(-512 -505)">{sc_body}</g></svg>'
    bundles.append((key, title, sub, inline_full, adp_inline))

# 2x2 grid large icons
cards = ""
for key, title, sub, inline_full, adp_inline in bundles:
    cards += f"""
    <div class="card">
      <div class="leftic">{inline_full}</div>
      <div class="rightm">
        <h2>{title}</h2>
        <div class="s">{sub}</div>
        <div class="smrow">
          <div class="s48">{inline_full}</div>
          <div class="s32">{inline_full}</div>
          <div class="adpbox">{adp_inline}</div>
        </div>
      </div>
    </div>"""

page = f"""<!doctype html><html><head><meta charset="utf-8"><style>
*{{box-sizing:border-box}}
body{{margin:0;padding:26px;width:1380px;background:#F0F3F7;font-family:-apple-system,'PingFang SC','Microsoft YaHei',sans-serif;color:#121722}}
h1{{margin:0 0 6px;font-size:28px}}.sub{{font-size:14px;color:#646E7E;margin-bottom:20px}}
.g{{display:grid;grid-template-columns:1fr 1fr;gap:20px}}
.card{{background:#fff;border-radius:24px;padding:22px;display:flex;align-items:center;gap:22px;box-shadow:0 8px 22px rgba(0,0,0,.05)}}
.leftic{{width:220px;height:220px;flex-shrink:0}}
.leftic svg{{width:100%;height:100%;display:block}}
h2{{font-size:22px;margin:0 0 6px}}.s{{font-size:14px;color:#F04436;font-weight:600;line-height:1.5}}
.smrow{{display:flex;align-items:flex-end;gap:12px;margin-top:18px}}
.s48,.s32{{}}.s48{{width:48px;height:48px}}.s32{{width:32px;height:32px}}
.s48 svg,.s32 svg{{width:100%;height:100%;display:block}}
.adpbox{{width:52px;height:52px;border-radius:50%;overflow:hidden;margin-left:8px}}
</style></head><body>
<h1>V1 元素全保留 · 打破对称轴避开人脸联想</h1>
<div class="sub">顶部红「一」横、两支白箭、下方篮球都在，但不再左右对称夹中轴（小图依次为 48px、32px 与圆形遮罩）。</div>
<div class="g">{cards}</div>
</body></html>"""

pp = os.path.join(ROOT, "overview.html")
with open(pp, "w", encoding="utf-8") as f:
    f.write(page)
prof = f"C:/Users/scrip/AppData/Local/Temp/chrome_d3_sheet_{int(time.time()*1000)}"
cmd = [CHROME, "--headless", "--disable-gpu", "--hide-scrollbars", "--no-sandbox", f"--user-data-dir={prof}", f"--window-size=1380,700", f"--screenshot={ROOT_F}/dribble3-options.png", "file:///" + pp.replace("\\", "/")]
subprocess.run(cmd, check=True, timeout=60, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
print("dribble3 generated OK")
