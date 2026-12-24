import os, subprocess, time
from PIL import Image

ROOT = r"C:\3.Personal\huJrs\logo-preview\onefield-ball"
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
      <linearGradient id="{p}-white" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0%" stop-color="#FFFFFF"/>
        <stop offset="100%" stop-color="#EAEEF6"/>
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
      <radialGradient id="{p}-wball" cx="0.32" cy="0.26" r="0.85">
        <stop offset="0%" stop-color="#FFFFFF"/>
        <stop offset="65%" stop-color="#EEF1F7"/>
        <stop offset="100%" stop-color="#D8DEEA"/>
      </radialGradient>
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


def chev_l(p):
    return f'<path d="M232,436 L352,552 L232,668" fill="none" stroke="url(#{p}-white)" stroke-width="54" stroke-linejoin="miter" stroke-miterlimit="6" stroke-linecap="butt"/>'.replace(f"#{p}-white", f"{p}-white")


def ball(p, cx, cy, r, red_ball=True, uid="b"):
    fill = f"url(#{p}-ball)" if red_ball else f"url(#{p}-wball)"
    seam = "#3B0D12" if red_ball else "#232A36"
    sw = r * 0.085
    # Seam paths relative to circle radius
    def pt(xu, yu):
        return f"{cx + xu * r:.1f},{cy + yu * r:.1f}"
    seams = f'''
      <g clip-path="url(#{p}-clip-{uid})" fill="none" stroke="{seam}" stroke-width="{sw:.1f}" stroke-linecap="round" opacity=".92">
        <path d="{pt(0,-1)} C{pt(-0.14,-0.4)[0:]}" fill="none"/>
      </g>'''
    # Explicit clean seam geometry with simple scaled coordinates
    seams = f'''
      <g clip-path="url(#{p}-clip-{uid})" fill="none" stroke="{seam}" stroke-width="{sw:.1f}" stroke-linecap="round" opacity=".9">
        <line x1="{cx}" y1="{cy-r}" x2="{cx}" y2="{cy+r}"/>
        <path d="M{cx-r:.1f},{cy:.1f} Q{cx:.1f},{cy-r*0.22:.1f} {cx+r:.1f},{cy:.1f}"/>
        <path d="M{cx-r*0.78:.1f},{cy-r*0.62:.1f} Q{cx-r*0.36:.1f},{cy:.1f} {cx-r*0.78:.1f},{cy+r*0.62:.1f}"/>
        <path d="M{cx+r*0.78:.1f},{cy-r*0.62:.1f} Q{cx+r*0.36:.1f},{cy:.1f} {cx+r*0.78:.1f},{cy+r*0.62:.1f}"/>
      </g>'''
    return f'''
      <defs><clipPath id="{p}-clip-{uid}"><circle cx="{cx}" cy="{cy}" r="{r}"/></clipPath></defs>
      <circle cx="{cx}" cy="{cy}" r="{r}" fill="{fill}"/>
      {seams}
      <circle cx="{cx}" cy="{cy}" r="{r}" fill="none" stroke="#FFFFFF" stroke-opacity="{'.38' if red_ball else '.8'}" stroke-width="{max(3.0, r*0.03):.1f}"/>
      <ellipse cx="{cx-r*0.34:.1f}" cy="{cy-r*0.52:.1f}" rx="{r*0.3:.1f}" ry="{r*0.13:.1f}" transform="rotate(-28 {cx-r*0.34:.1f} {cy-r*0.52:.1f})" fill="#FFFFFF" opacity=".28"/>
    '''


def arrow_stroke(p, d, color):
    return f'<path d="{d}" fill="none" stroke="{color}" stroke-width="54" stroke-linejoin="miter" stroke-miterlimit="6" stroke-linecap="butt"/>'


# V1: Red Yi bar top + white opposing arrows framing red basketball
def v1(p, mono=False):
    bar = f'<path d="M214,306 L810,276 L816,344 L220,374 Z" fill="{("#000000" if mono else f"url(#{p}-red)")}"/>'
    cl = arrow_stroke(p, "M260,448 L352,552 L260,656", "#000000" if mono else f"url(#{p}-white)")
    cr = arrow_stroke(p, "M732,448 L640,552 L732,656", "#000000" if mono else f"url(#{p}-white)")
    if mono:
        b = f'<circle cx="496" cy="552" r="86" fill="#000000"/>'
    else:
        b = ball(p, 496, 552, 86, red_ball=True, uid="v1")
    return bar + cl + b + cr


# V2: Red Yi bar + S2 white/red arrows with white-seamed basketball center
def v2(p, mono=False):
    bar = f'<path d="M214,306 L810,276 L816,344 L220,374 Z" fill="{("#000000" if mono else f"url(#{p}-red)")}"/>'
    cl = arrow_stroke(p, "M260,448 L352,552 L260,656", "#000000" if mono else f"url(#{p}-white)")
    cr = arrow_stroke(p, "M732,448 L640,552 L732,656", "#000000" if mono else f"url(#{p}-red)")
    if mono:
        b = f'<circle cx="496" cy="552" r="86" fill="#000000"/>'
    else:
        b = ball(p, 496, 552, 86, red_ball=False, uid="v2")
    return bar + cl + b + cr


# V3: Curved red arc (YI parabola) + larger hero basketball + crisp short side chevrons
def v3(p, mono=False):
    bar = f'<path d="M196,352 C366,266 654,266 828,340 L818,404 C650,330 372,330 206,416 Z" fill="{("#000000" if mono else f"url(#{p}-red)")}"/>'
    cl = arrow_stroke(p, "M256,460 L338,558 L256,656", "#000000" if mono else f"url(#{p}-white)")
    cr = arrow_stroke(p, "M736,460 L654,558 L736,656", "#000000" if mono else f"url(#{p}-white)")
    b = f'<circle cx="496" cy="558" r="94" fill="#000000"/>' if mono else ball(p, 496, 558, 94, red_ball=True, uid="v3")
    return bar + cl + b + cr


builders = [("v1", v1, "V1 · 白箭争球（推荐）", "上红「一」 + 白对撞箭夹珊瑚红篮球"),
            ("v2", v2, "V2 · S2 原色争球", "保留 S2 左白右红箭 + 白球深缝"),
            ("v3", v3, "V3 · 弧线一横", "抛物线弧「一」 + 更大主球")]

bundles = []
bg_rendered = False
for key, fn, title, sub in builders:
    p = f"lb_{key}"
    defs_p = defs(p)
    symbol_color = fn(p, mono=False)
    symbol_mono = fn(p, mono=True)

    # 1. Full legacy master icon (1024)
    legacy_svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="1024" height="1024">{defs_p}<g filter="url(#{p}-shadow)">{shell_base(p)}</g><g filter="url(#{p}-symShadow)">{symbol_color}</g></svg>'
    # 2. Round legacy icon (circle bg + symbol)
    round_svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="1024" height="1024">{defs_p}<circle cx="512" cy="512" r="512" fill="url(#{p}-bg)"/><g>{symbol_color}</g></svg>'
    # 3. Adaptive foreground (108 viewBox, symbol scaled into ~62dp safe area)
    fg_inner = f'<g transform="translate(54 54) scale(0.098) translate(-512 -505)">{symbol_color}</g>'
    fg_svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" width="432" height="432">{defs_p}{fg_inner}</svg>'
    # 4. Monochrome foreground (108 viewBox, black alpha mask)
    mono_inner = f'<g transform="translate(54 54) scale(0.098) translate(-512 -505)">{symbol_mono}</g>'
    mono_svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" width="432" height="432">{mono_inner}</svg>'
    # 5. Adaptive background (108 viewBox)
    bg_svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" width="432" height="432">{defs_p}<rect width="108" height="108" fill="url(#{p}-bg)"/></svg>'

    # Save masters PNG at high res then downscale with PIL
    mdir = os.path.join(ROOT, "masters", key)
    os.makedirs(mdir, exist_ok=True)
    with open(os.path.join(ROOT, "masters", f"{key}.svg"), "w", encoding="utf-8") as f:
        f.write(legacy_svg)

    hires = {
        "legacy": (legacy_svg, 1024, "1024 1024"),
        "round": (round_svg, 1024, "1024 1024"),
        "fg": (fg_svg, 432, "432 432"),
        "mono": (mono_svg, 432, "432 432"),
        "bg": (bg_svg, 432, "432 432"),
    }
    rendered_paths = {}
    for kind, (svg, size, _) in hires.items():
        hp = os.path.join(mdir, f"_{kind}.html")
        with open(hp, "w", encoding="utf-8") as f:
            f.write(f'<!doctype html><html><head><meta charset="utf-8"><style>html,body{{margin:0;padding:0;background:transparent;overflow:hidden}}svg{{display:block;width:{size}px;height:{size}px}}</style></head><body>{svg}</body></html>')
        out_p = os.path.join(mdir, f"_{kind}.png")
        prof = f"C:/Users/scrip/AppData/Local/Temp/chrome_lb_{key}_{kind}_{int(time.time()*1000000) % 1000000000}"
        cmd = [CHROME, "--headless", "--disable-gpu", "--hide-scrollbars", "--no-sandbox", f"--user-data-dir={prof}", "--default-background-color=00000000", f"--window-size={size},{size}", f"--screenshot={out_p}", "file:///" + hp.replace("\\", "/")]
        subprocess.run(cmd, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=50)
        os.remove(hp)
        rendered_paths[kind] = out_p

    # Android-ready density bundle under logo-preview
    bdir = os.path.join(ROOT, "android", key)
    os.makedirs(bdir, exist_ok=True)
    dens_layers = {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}
    dens_launcher = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
    for dpi, px in dens_layers.items():
        dpath = os.path.join(bdir, f"mipmap-{dpi}")
        os.makedirs(dpath, exist_ok=True)
        for src_k, name in [("fg", "ic_launcher_foreground.png"), ("mono", "ic_launcher_monochrome.png")]:
            Image.open(rendered_paths[src_k]).resize((px, px), Image.LANCZOS).save(os.path.join(dpath, name))
        if not bg_rendered:
            # background shared visually (use each variant's folder once)
            pass
        Image.open(rendered_paths["bg"]).resize((px, px), Image.LANCZOS).save(os.path.join(dpath, "ic_launcher_background.png"))
    for dpi, px in dens_launcher.items():
        dpath = os.path.join(bdir, f"mipmap-{dpi}")
        os.makedirs(dpath, exist_ok=True)
        Image.open(rendered_paths["legacy"]).resize((px, px), Image.LANCZOS).save(os.path.join(dpath, "ic_launcher.png"))
        Image.open(rendered_paths["round"]).resize((px, px), Image.LANCZOS).save(os.path.join(dpath, "ic_launcher_round.png"))

    # Adaptive icon XML (v26+ with monochrome)
    for folder in ["mipmap-anydpi-v26"]:
        dpath = os.path.join(bdir, folder)
        os.makedirs(dpath, exist_ok=True)
        xml = '''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@mipmap/ic_launcher_background" />
    <foreground android:drawable="@mipmap/ic_launcher_foreground" />
    <monochrome android:drawable="@mipmap/ic_launcher_monochrome" />
</adaptive-icon>
'''
        with open(os.path.join(dpath, "ic_launcher.xml"), "w", encoding="utf-8") as f:
            f.write(xml)
        with open(os.path.join(dpath, "ic_launcher_round.xml"), "w", encoding="utf-8") as f:
            f.write(xml)

    # Brand logo PNG for in-app About / Splash (512x512 full legacy artwork)
    Image.open(rendered_paths["legacy"]).resize((512, 512), Image.LANCZOS).save(os.path.join(ROOT, "masters", f"{key}-brand-512.png"))
    bundles.append((key, title, sub, legacy_svg, defs_p, shell_base(p), symbol_color))


# Render preview comparison HTML (opaque sheet)
cards = ""
for key, title, sub, legacy_svg, defs_p, sb, sym in bundles:
    lad = "".join(f'<div class="l"><div class="lb" style="width:{s}px;height:{s}px"><svg viewBox="0 0 1024 1024">{defs_p}{sb}{sym}</svg></div><span>{s}px</span></div>' for s in [64, 48, 36, 28])
    # adaptive circle preview using actual fg & bg SVG with circle mask
    adp_svg = f'<svg viewBox="0 0 108 108" width="68" height="68">{defs_p}<rect width="108" height="108" fill="url(#{key=="v1" and "lb_v1" or (key=="v2" and "lb_v2" or "lb_v3")}-bg)"/><g transform="translate(54 54) scale(0.098) translate(-512 -505)">{sym}</g></svg>'
    cards += f'''
    <div class="card">
      <div class="big">{legacy_svg.replace('width="1024" height="1024"', 'style="width:100%;height:100%"')}</div>
      <div class="info"><h2>{title}</h2><div class="s">{sub}</div>
        <div class="lad-row">{lad}<div class="adp"><div class="adpc">{adp_svg}</div><span>圆形遮罩实测</span></div></div>
      </div>
    </div>'''

cards2 = ""
for key, title, sub, legacy_svg, _, _, _ in bundles:
    svg_clean = legacy_svg.replace('width="1024" height="1024"', 'style="width:100%;height:100%"')
    cards2 += f'<div class="app">{svg_clean}<span>一域</span></div>'

page = f"""<!doctype html><html><head><meta charset="utf-8"><style>
*{{box-sizing:border-box}}body{{margin:0;padding:26px;width:1540px;background:#EEF2F7;font-family:-apple-system,'PingFang SC',sans-serif;color:#131720}}
h1{{margin:0 0 6px;font-size:28px}}.sub{{font-size:14px;color:#646E7E;margin-bottom:20px}}
.g{{display:grid;grid-template-columns:repeat(3,1fr);gap:20px}}
.card{{background:#fff;border-radius:24px;padding:22px;box-shadow:0 8px 22px rgba(0,0,0,.05);text-align:center}}
.big{{width:240px;height:240px;margin:0 auto 14px}}
h2{{margin:0 0 4px;font-size:22px}}.s{{font-size:14px;color:#F04436;font-weight:600}}
.lad-row{{margin-top:18px;display:flex;align-items:flex-end;justify-content:space-between}}
.l{{display:flex;flex-direction:column;align-items:center;font-size:11px;color:#8A92A0;gap:4px}}.lb svg{{width:100%;height:100%;display:block}}
.adp{{display:flex;flex-direction:column;align-items:center;font-size:10px;color:#6E7682;gap:4px}}
.adpc{{width:60px;height:60px;border-radius:50%;overflow:hidden}}
.desk{{margin-top:22px;background:#fff;border-radius:24px;padding:20px 26px}}
.desk h3{{margin:0 0 14px;font-size:15px}}.strips{{display:grid;grid-template-columns:1fr 1fr;gap:20px}}
.strip{{border-radius:18px;padding:18px;display:flex;justify-content:space-around}}
.strip.l{{background:linear-gradient(135deg,#E6EDF8,#F8F0EA)}}.strip.d{{background:#111418;color:#EDF0F7}}
.app{{display:flex;flex-direction:column;align-items:center;gap:7px;font-size:12px;font-weight:600}}.app svg{{width:68px;height:68px}}
</style></head><body>
<h1>L2 + 篮球元素 三变体对比</h1>
<div class="sub">全部沿用你选定的 L2（上方红「一」横 + 下方 S2 对撞箭头），篮球放在两支箭中间组成“对撞争球”。右侧附真实 Adaptive 圆形遮罩缩放效果。</div>
<div class="g">{cards}</div>
<div class="desk"><h3>「一域」桌面标签效果（左浅壁纸 / 右深壁纸）</h3><div class="strips"><div class="strip l">{cards2}</div><div class="strip d">{cards2}</div></div></div>
</body></html>"""

pp = os.path.join(ROOT, "overview.html")
with open(pp, "w", encoding="utf-8") as f:
    f.write(page)
out_sheet = f"{ROOT_F}/l2-basketball-variants.png"
prof = f"C:/Users/scrip/AppData/Local/Temp/chrome_sheet_lb_{int(time.time()*1000)}"
cmd = [CHROME, "--headless", "--disable-gpu", "--hide-scrollbars", "--no-sandbox", f"--user-data-dir={prof}", f"--window-size=1540,1050", f"--screenshot={out_sheet}", "file:///" + pp.replace("\\", "/")]
subprocess.run(cmd, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=50)
print("variants and android bundles generated OK")
