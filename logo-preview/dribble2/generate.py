import os, subprocess, time, math
from PIL import Image

ROOT = r"C:\3.Personal\huJrs\logo-preview\dribble2"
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


def chevron(p, tx, ty, angle, direction, stroke=54, a=52, b=74, mono=False):
    # Local chevron pointing right: (-a,-b)->(a,0)->(-a,b); direction 'left' mirrors horizontally
    sgn = 1 if direction == "right" else -1
    pts_local = [(-a * sgn, -b), (a * sgn, 0), (-a * sgn, b)]
    rad = math.radians(angle)
    # rotate local pts to get span and translate so bbox center == (tx, ty)
    rot = [(x * math.cos(rad) - y * math.sin(rad), x * math.sin(rad) + y * math.cos(rad)) for x, y in pts_local]
    xs = [pt[0] for pt in rot]
    ys = [pt[1] for pt in rot]
    ox = tx - (min(xs) + max(xs)) / 2
    oy = ty - (min(ys) + max(ys)) / 2
    d = "M" + " L".join(f"{x + ox:.1f},{y + oy:.1f}" for x, y in rot)
    col = "#000000" if mono else f"url(#{p}-white)"
    pad = stroke * 0.62
    bbox = (min(xs) + ox - pad, min(ys) + oy - pad, max(xs) + ox + pad, max(ys) + oy + pad)
    return f'<path d="{d}" fill="none" stroke="{col}" stroke-width="{stroke}" stroke-linejoin="miter" stroke-miterlimit="6" stroke-linecap="butt"/>', bbox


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


CX = 494  # optical center of lower S2 polygon


def make_sym(p, angle, l_pos, r_pos, ball_c, stroke=52, a=48, b=68, mono=False):
    bar_fill = "#000000" if mono else f"url(#{p}-red)"
    bar = f'<path d="{V1_BAR}" fill="{bar_fill}"/>'
    cl, b1 = chevron(p, l_pos[0], l_pos[1], angle, "right", stroke=stroke, a=a, b=b, mono=mono)
    cr, b2 = chevron(p, r_pos[0], r_pos[1], -angle, "left", stroke=stroke, a=a, b=b, mono=mono)
    bx, by, br = ball_c
    b_svg = ball(p, bx, by, br, mono=mono, uid=p[-6:])
    print(f"{p} mono={mono} bbox L={tuple(round(v,1) for v in b1)} R={tuple(round(v,1) for v in b2)} ball=({bx-br:.1f},{by-br:.1f},{bx+br:.1f},{by+br:.1f})")
    return bar + cl + cr + b_svg


def q1(p, mono=False):
    # Hands tilted down toward ball shoulders below
    return make_sym(p, angle=30, l_pos=(350, 486), r_pos=(638, 486), ball_c=(CX, 664, 110), stroke=52, a=48, b=68, mono=mono)


def q2(p, mono=False):
    # Horizontal original V1 arrows above, ball directly below them
    return make_sym(p, angle=0, l_pos=(338, 464), r_pos=(650, 464), ball_c=(CX, 668, 110), stroke=52, a=48, b=64, mono=mono)


def q3(p, mono=False):
    # Subtle inward tilt (16 deg), natural dribble gesture
    return make_sym(p, angle=17, l_pos=(342, 470), r_pos=(646, 470), ball_c=(CX, 668, 110), stroke=52, a=50, b=68, mono=mono)


builders = [
    ("q1", q1, "Q1 · 双手斜向下拍（动感最强）"),
    ("q2", q2, "Q2 · 原水平双箭在球正上方（最直白）"),
    ("q3", q3, "Q3 · 微倾内扣（均衡自然）"),
]

bundles = []
for key, fn, title in builders:
    p = f"d2_{key}"
    defs_p = defs(p)
    sc = fn(p, mono=False)
    sm = fn(p, mono=True)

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
        prof = f"C:/Users/scrip/AppData/Local/Temp/chrome_d2_{key}_{kind}_{int(time.time()*1000000) % 1000000000}"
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
    lad = "".join(f'<div class="litem"><div class="lbw" style="width:{s}px;height:{s}px">{inline_full}</div><span>{s}px</span></div>' for s in [64, 48, 36, 28])
    cards += f"""
    <div class="card">
      <div class="bigwrap">{inline_full}</div>
      <h2>{title}</h2>
      <div class="rowwrap"><div class="lad">{lad}</div><div class="adpcol"><div class="adpbox">{adp_inline}</div><span>圆形遮罩</span></div></div>
    </div>"""

page = f"""<!doctype html><html><head><meta charset="utf-8"><style>
*{{box-sizing:border-box}}
body{{margin:0;padding:26px;width:1520px;background:#EEF2F7;font-family:-apple-system,'PingFang SC','Microsoft YaHei',sans-serif;color:#131720}}
h1{{margin:0 0 6px;font-size:28px}}.sub{{font-size:14px;color:#646E7E;margin-bottom:20px}}
.g{{display:grid;grid-template-columns:repeat(3,1fr);gap:20px}}
.card{{background:#fff;border-radius:24px;padding:22px;box-shadow:0 8px 22px rgba(0,0,0,.05);text-align:center}}
.bigwrap{{width:244px;height:244px;margin:0 auto 12px}}svg.art{{width:100%;height:100%;display:block}}
h2{{font-size:21px;margin:6px 0 4px}}
.rowwrap{{margin-top:16px;display:flex;align-items:flex-end;justify-content:space-between}}
.lad{{display:flex;align-items:flex-end;gap:14px}}.litem{{display:flex;flex-direction:column;align-items:center;font-size:11px;color:#8A92A0;gap:4px}}.lbw svg{{width:100% !important;height:100% !important;display:block}}
.adpcol{{display:flex;flex-direction:column;align-items:center;font-size:10px;color:#6E7682;gap:4px}}.adpbox{{width:60px;height:60px;border-radius:50%;overflow:hidden}}
.wall{{margin-top:20px;background:#fff;border-radius:22px;padding:18px 24px}}
.wall h3{{margin:0 0 12px;font-size:15px}}.tw{{display:grid;grid-template-columns:1fr 1fr;gap:18px}}
.w1,.w2{{border-radius:16px;padding:16px;display:flex;justify-content:space-around}}
.w1{{background:linear-gradient(135deg,#E6EDF8,#F8F0EA)}}.w2{{background:#111418;color:#EDF0F7}}
.ap{{display:flex;flex-direction:column;align-items:center;gap:6px;font-size:12px;font-weight:600}}.ap .ib{{width:66px;height:66px}}.ap .ib svg{{width:100% !important;height:100% !important;display:block}}
</style></head><body>
<h1>V1 原版保留 + 篮球挪到两支箭下方拍球</h1>
<div class="sub">顶部红「一」横与左右两支白色箭头全部保留，篮球放在两支箭下面，像两只手一起往下拍球。</div>
<div class="g">{cards}</div>
<div class="wall"><h3>桌面效果对比（从左到右依次是 Q1 / Q2 / Q3）</h3><div class="tw">
<div class="w1">{''.join(f'<div class="ap"><div class="ib">{b[2]}</div><span>一域</span></div>' for b in bundles)}</div>
<div class="w2">{''.join(f'<div class="ap"><div class="ib">{b[2]}</div><span>一域</span></div>' for b in bundles)}</div>
</div></div>
</body></html>"""

pp = os.path.join(ROOT, "overview.html")
with open(pp, "w", encoding="utf-8") as f:
    f.write(page)
prof = f"C:/Users/scrip/AppData/Local/Temp/chrome_d2_sheet_{int(time.time()*1000)}"
cmd = [CHROME, "--headless", "--disable-gpu", "--hide-scrollbars", "--no-sandbox", f"--user-data-dir={prof}", f"--window-size=1520,980", f"--screenshot={ROOT_F}/dribble2-options.png", "file:///" + pp.replace("\\", "/")]
subprocess.run(cmd, check=True, timeout=60, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
print("dribble2 generated OK")
