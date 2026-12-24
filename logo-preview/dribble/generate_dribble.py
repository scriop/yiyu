import os, subprocess, time, math
from PIL import Image

ROOT = r"C:\3.Personal\huJrs\logo-preview\dribble"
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


def ball(p, cx, cy, r, mono=False, uid="b"):
    if mono:
        # Alpha-masked monochrome basketball: black circle with transparent seam channels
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
    fill = "#000000" if mono else f"url(#{p}-red)"
    return f'<path d="M210,314 L814,282 L820,350 L216,382 Z" fill="{fill}"/>'


# P1: Ball left, white hand chevron < on right pushing toward ball
def p1(p, mono=False):
    b = ball(p, 392, 564, 112, mono=mono, uid="p1")
    hand_fill = "#000000" if mono else f"url(#{p}-white)"
    hand = f'<path d="M698,432 L560,558 L698,684" fill="none" stroke="{hand_fill}" stroke-width="66" stroke-linejoin="miter" stroke-miterlimit="6" stroke-linecap="butt"/>'
    return bar_red(p, mono) + b + hand


# P2: White hand > on left pushing ball on right (mirror of P1 about cx=496)
def p2(p, mono=False):
    hand_fill = "#000000" if mono else f"url(#{p}-white)"
    hand = f'<path d="M326,432 L464,558 L326,684" fill="none" stroke="{hand_fill}" stroke-width="66" stroke-linejoin="miter" stroke-miterlimit="6" stroke-linecap="butt"/>'
    b = ball(p, 600, 564, 112, mono=mono, uid="p2")
    return bar_red(p, mono) + hand + b


# P3: Ball lower-left, white angled hand/arm from upper-right slapping down at ball top
def p3(p, mono=False):
    b = ball(p, 408, 592, 118, mono=mono, uid="p3")
    # Arrow aimed from origin (642, 396) toward target just above-right of ball surface
    ox, oy = 646.0, 392.0
    tx, ty = 518.0, 488.0  # target point just above/right of ball top-right shoulder
    dx, dy = tx - ox, ty - oy
    dist = math.hypot(dx, dy)
    ang = math.degrees(math.atan2(dy, dx))
    # Arrow in local coords with tip at x=dist
    tip = dist
    hb = tip - 92
    d = f"M-40,-40 L{hb:.1f},-40 L{hb:.1f},-96 L{tip:.1f},0 L{hb:.1f},96 L{hb:.1f},40 L-40,40 Z"
    fill = "#000000" if mono else f"url(#{p}-white)"
    hand = f'<g transform="translate({ox} {oy}) rotate({ang:.2f})"><path d="{d}" fill="{fill}" stroke-linejoin="miter"/></g>'
    return bar_red(p, mono) + b + hand


builders = [
    ("p1", p1, "P1 · 左球右拍", "球在左，右手从右往左推球"),
    ("p2", p2, "P2 · 左拍右球", "左手从左往右伸向球（镜像）"),
    ("p3", p3, "P3 · 斜上方拍球（动态）", "手从右上方斜拍向球顶，最有运球动作感"),
]

bundles = []
for key, fn, title, sub in builders:
    p = f"dr_{key}"
    defs_p = defs(p)
    symbol_color = fn(p, mono=False)
    symbol_mono = fn(p, mono=True)

    legacy_svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="1024" height="1024">{defs_p}<g filter="url(#{p}-shadow)">{shell_base(p)}</g><g filter="url(#{p}-symShadow)">{symbol_color}</g></svg>'
    round_svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="1024" height="1024">{defs_p}<circle cx="512" cy="512" r="512" fill="url(#{p}-bg)"/><g>{symbol_color}</g></svg>'
    fg_svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" width="432" height="432">{defs_p}<g transform="translate(54 54) scale(0.098) translate(-512 -505)">{symbol_color}</g></svg>'
    mono_svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" width="432" height="432">{mono_inner(symbol_mono)}</svg>' if False else f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" width="432" height="432"><g transform="translate(54 54) scale(0.098) translate(-512 -505)">{symbol_mono}</g></svg>'
    bg_svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" width="432" height="432">{defs_p}<rect width="108" height="108" fill="url(#{p}-bg)"/></svg>'

    mdir = os.path.join(ROOT, "masters", key)
    os.makedirs(mdir, exist_ok=True)
    with open(os.path.join(ROOT, "masters", f"{key}.svg"), "w", encoding="utf-8") as f:
        f.write(legacy_svg)

    hires = {"legacy": (legacy_svg, 1024), "round": (round_svg, 1024), "fg": (fg_svg, 432), "mono": (mono_svg, 432), "bg": (bg_svg, 432)}
    rpaths = {}
    for kind, (svg, size) in hires.items():
        hp = os.path.join(mdir, f"_{kind}.html")
        with open(hp, "w", encoding="utf-8") as f:
            f.write(f'<!doctype html><html><head><meta charset="utf-8"><style>html,body{{margin:0;padding:0;background:transparent;overflow:hidden}}svg{{display:block;width:{size}px;height:{size}px}}</style></head><body>{svg}</body></html>')
        out_p = os.path.join(mdir, f"_{kind}.png")
        prof = f"C:/Users/scrip/AppData/Local/Temp/chrome_dr_{key}_{kind}_{int(time.time()*1000000) % 1000000000}"
        cmd = [CHROME, "--headless", "--disable-gpu", "--hide-scrollbars", "--no-sandbox", f"--user-data-dir={prof}", "--default-background-color=00000000", f"--window-size={size},{size}", f"--screenshot={out_p}", "file:///" + hp.replace("\\", "/")]
        subprocess.run(cmd, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=50)
        os.remove(hp)
        rpaths[kind] = out_p

    bdir = os.path.join(ROOT, "android", key)
    os.makedirs(bdir, exist_ok=True)
    for dpi, px in {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}.items():
        dp = os.path.join(bdir, f"mipmap-{dpi}")
        os.makedirs(dp, exist_ok=True)
        for src_k, name in [("fg", "ic_launcher_foreground.png"), ("mono", "ic_launcher_monochrome.png"), ("bg", "ic_launcher_background.png")]:
            Image.open(rpaths[src_k]).resize((px, px), Image.LANCZOS).save(os.path.join(dp, name))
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
    for xname in ["ic_launcher.xml", "ic_launcher_round.xml"]:
        with open(os.path.join(adir, xname), "w", encoding="utf-8") as f:
            f.write(xml)
    # 1024 clean named copy & brand 512 PNG in bundle
    Image.open(rpaths["legacy"]).save(os.path.join(bdir, "icon-1024.png"))
    Image.open(rpaths["legacy"]).resize((512, 512), Image.LANCZOS).save(os.path.join(bdir, "ic_brand_logo.png"))

    # Inline svg with fixed explicit width/height via CSS class (avoid inline 100% overrides)
    inline_full = legacy_svg.replace('width="1024" height="1024"', 'class="art"')
    # Reuse same prefix defs (identical per variant) so ids consistent
    adp_inline = f'<svg viewBox="0 0 108 108" style="width:100%;height:100%;display:block">{defs_p}<rect width="108" height="108" fill="url(#{p}-bg)"/><g transform="translate(54 54) scale(0.098) translate(-512 -505)">{symbol_color}</g></svg>'
    bundles.append((key, title, sub, inline_full, adp_inline, defs_p, shell_base(p), symbol_color))

cards = ""
for key, title, sub, inline_full, adp_inline, defs_p, sb, sym in bundles:
    ladder = "".join(f'<div class="litem"><div class="lbw" style="width:{s}px;height:{s}px">{inline_full}</div><span>{s}px</span></div>' for s in [64, 48, 36, 28])
    cards += f"""
    <div class="card">
      <div class="bigwrap">{inline_full}</div>
      <h2>{title}</h2>
      <div class="subline">{sub}</div>
      <div class="rowwrap">
        <div class="lad">{ladder}</div>
        <div class="adpcol"><div class="adpbox">{adp_inline}</div><span>圆形遮罩</span></div>
      </div>
    </div>"""

page = f"""<!doctype html><html><head><meta charset="utf-8"><style>
*{{box-sizing:border-box}}
body{{margin:0;padding:26px;width:1520px;background:#EEF2F7;font-family:-apple-system,'PingFang SC','Microsoft YaHei',sans-serif;color:#131720}}
h1{{margin:0 0 6px;font-size:28px}}
.sub{{font-size:14px;color:#646E7E;margin-bottom:20px}}
.gridcards{{display:grid;grid-template-columns:repeat(3,1fr);gap:20px}}
.card{{background:#fff;border-radius:24px;padding:22px;box-shadow:0 8px 22px rgba(0,0,0,.05);text-align:center}}
.bigwrap{{width:240px;height:240px;margin:0 auto 14px}}
.card svg.art{{width:100%;height:100%;display:block}}
h2{{margin:0 0 4px;font-size:23px}}
.subline{{font-size:14px;color:#F04436;font-weight:600}}
.rowwrap{{margin-top:18px;display:flex;align-items:flex-end;justify-content:space-between}}
.lad{{display:flex;align-items:flex-end;gap:14px}}
.litem{{display:flex;flex-direction:column;align-items:center;font-size:11px;color:#8A92A0;gap:4px}}
.lbw{{}} .lbw svg{{width:100% !important;height:100% !important;display:block}}
.adpcol{{display:flex;flex-direction:column;align-items:center;font-size:10px;color:#6E7682;gap:4px}}
.adpbox{{width:60px;height:60px;border-radius:50%;overflow:hidden}}
.deskrow{{margin-top:20px;background:#fff;border-radius:24px;padding:20px 26px}}
.deskrow h3{{margin:0 0 14px;font-size:15px}}
.two{{display:grid;grid-template-columns:1fr 1fr;gap:20px}}
.wallA,.wallB{{border-radius:18px;padding:22px;display:flex;justify-content:space-around}}
.wallA{{background:linear-gradient(135deg,#E6EDF8,#F8F0EA)}}
.wallB{{background:#111418;color:#EDF0F7}}
.appdemo{{display:flex;flex-direction:column;align-items:center;gap:8px;font-size:13px;font-weight:600}}
.appdemo .icbox{{width:76px;height:76px}}
.appdemo .icbox svg{{width:100% !important;height:100% !important;display:block}}
</style></head><body>
<h1>L2 原结构 · 篮球挪到一侧拍球感（三排法）</h1>
<div class="sub">保留上方红「一」横与曜石斜切底；去掉两侧夹球，只留一支白色箭头当“拍球的手/手臂”朝向篮球，彻底去人脸感。</div>
<div class="gridcards">{cards}</div>
<div class="deskrow"><h3>「一域」图标放到深浅壁纸上的效果</h3><div class="two">
  <div class="wallA">{''.join(f'<div class="appdemo"><div class="icbox">{b[3]}</div><span>一域</span></div>' for b in bundles)}</div>
  <div class="wallB">{''.join(f'<div class="appdemo"><div class="icbox">{b[3]}</div><span>一域</span></div>' for b in bundles)}</div>
</div></div>
</body></html>"""

pp = os.path.join(ROOT, "overview.html")
with open(pp, "w", encoding="utf-8") as f:
    f.write(page)

prof = f"C:/Users/scrip/AppData/Local/Temp/chrome_dr_sheet_{int(time.time()*1000)}"
sheet = f"{ROOT_F}/dribble-options.png"
cmd = [CHROME, "--headless", "--disable-gpu", "--hide-scrollbars", "--no-sandbox", f"--user-data-dir={prof}", f"--window-size=1520,1060", f"--screenshot={sheet}", "file:///" + pp.replace("\\", "/")]
subprocess.run(cmd, check=True, timeout=60, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
print("dribble options & bundles generated OK")
