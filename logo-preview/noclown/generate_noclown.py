import os, subprocess, time

ROOT = r"C:\3.Personal\huJrs\logo-preview\noclown"
ROOT_F = ROOT.replace("\\", "/")
CHROME = r"C:\Program Files\Google\Chrome\Application\chrome.exe"
os.makedirs(ROOT, exist_ok=True)

S2_BASE = "M268,182 L808,166 C838,165 856,188 848,216 L732,812 C725,838 704,852 676,850 L206,826 C178,824 164,802 170,776 L242,210 C245,192 254,182 268,182 Z"


def defs(p):
    return f'''
    <defs>
      <linearGradient id="{p}-dark" x1="0.1" y1="0" x2="0.9" y2="1">
        <stop offset="0%" stop-color="#2E3541"/>
        <stop offset="50%" stop-color="#1A1E26"/>
        <stop offset="100%" stop-color="#0D1016"/>
      </linearGradient>
      <linearGradient id="{p}-red" x1="0.1" y1="0" x2="0.9" y2="1">
        <stop offset="0%" stop-color="#FF7050"/>
        <stop offset="48%" stop-color="#F04436"/>
        <stop offset="100%" stop-color="#CE1B24"/>
      </linearGradient>
      <radialGradient id="{p}-ball" cx="0.32" cy="0.26" r="0.82">
        <stop offset="0%" stop-color="#FF8459"/>
        <stop offset="48%" stop-color="#F24934"/>
        <stop offset="100%" stop-color="#C71B22"/>
      </radialGradient>
      <linearGradient id="{p}-white" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0%" stop-color="#FFFFFF"/>
        <stop offset="100%" stop-color="#EBEFF6"/>
      </linearGradient>
      <filter id="{p}-shadow" x="-30%" y="-30%" width="160%" height="175%">
        <feDropShadow dx="0" dy="20" stdDeviation="22" flood-color="#0B1020" flood-opacity=".24"/>
      </filter>
      <filter id="{p}-symShadow" x="-20%" y="-20%" width="140%" height="150%">
        <feDropShadow dx="0" dy="10" stdDeviation="12" flood-color="#000000" flood-opacity=".28"/>
      </filter>
    </defs>
    '''


def base(p):
    return f'''
      <path d="{S2_BASE}" fill="url(#{p}-dark)" stroke-linejoin="round"/>
      <path d="{S2_BASE}" fill="none" stroke="#FFFFFF" stroke-opacity=".22" stroke-width="4" stroke-linejoin="round"/>
      <path d="M268,182 L808,166" stroke="#FFFFFF" stroke-opacity=".36" stroke-width="4" stroke-linecap="round"/>
    '''


def ball_with_seams(p, cx, cy, r, uid, red=True):
    fill = f"url(#{p}-ball)" if red else f"url(#{p}-white)"
    seam_col = "#3B0D12" if red else "#222833"
    sw = r * 0.078
    seams = f'''
      <g clip-path="url(#{p}-cp-{uid})" fill="none" stroke="{seam_col}" stroke-width="{sw:.1f}" stroke-linecap="round" opacity=".92">
        <path d="M{cx:.1f},{cy-r:.1f} C{cx-r*0.12:.1f},{cy-r*0.35:.1f} {cx-r*0.12:.1f},{cy+r*0.35:.1f} {cx:.1f},{cy+r:.1f}"/>
        <path d="M{cx-r:.1f},{cy:.1f} Q{cx:.1f},{cy-r*0.18:.1f} {cx+r:.1f},{cy:.1f}"/>
        <path d="M{cx-r*0.8:.1f},{cy-r*0.58:.1f} Q{cx-r*0.36:.1f},{cy:.1f} {cx-r*0.8:.1f},{cy+r*0.58:.1f}"/>
        <path d="M{cx+r*0.8:.1f},{cy-r*0.58:.1f} Q{cx+r*0.36:.1f},{cy:.1f} {cx+r*0.8:.1f},{cy+r*0.58:.1f}"/>
      </g>'''
    return f'''
      <defs><clipPath id="{p}-cp-{uid}"><circle cx="{cx}" cy="{cy}" r="{r}"/></clipPath></defs>
      <circle cx="{cx}" cy="{cy}" r="{r}" fill="{fill}"/>
      {seams}
      <circle cx="{cx}" cy="{cy}" r="{r}" fill="none" stroke="#FFFFFF" stroke-opacity="{'.35' if red else '.8'}" stroke-width="{max(3.0, r*0.025):.1f}"/>
      <ellipse cx="{cx-r*0.32:.1f}" cy="{cy-r*0.52:.1f}" rx="{r*0.26:.1f}" ry="{r*0.11:.1f}" transform="rotate(-26 {cx-r*0.32:.1f} {cy-r*0.52:.1f})" fill="#FFFFFF" opacity=".26"/>
    '''


# N1: Big red basketball + single white "一" blade slashing diagonally across it (NO side blocks)
def n1(p):
    b = ball_with_seams(p, 496, 516, 258, "n1b", red=True)
    blade = f'<path d="M166,596 L846,442 L856,514 L176,668 Z" fill="url(#{p}-white)"/>'
    sym = f'''
      <g>{b}</g>
      <g filter="url(#{p}-symShadow)">{blade}<path d="M174,602 L846,448" stroke="#FFFFFF" stroke-width="4" opacity=".7"/></g>
    '''
    return base(p) + f'<g filter="url(#{p}-symShadow)">{sym}</g>', "N1 · 锋刃切球", "篮球球面斜劈一道白色「一」字刀锋，只有球与一刀，零脸谱感"


# N2: Asymmetric diagonal drive — arrow shaft aimed precisely at ball center, 48px clean gap
def n2(p):
    import math
    ox, oy, bx, by = 332.0, 624.0, 656.0, 350.0
    dist = math.hypot(bx - ox, by - oy)
    ang = math.degrees(math.atan2(by - oy, bx - ox))
    tip_x = dist - 122 - 50  # stop 50px before ball surface
    head_base = tip_x - 82
    arrow_d = f"M-116,-36 L{head_base:.1f},-36 L{head_base:.1f},-88 L{tip_x:.1f},0 L{head_base:.1f},88 L{head_base:.1f},36 L-116,36 Z"
    arrow = f'<g transform="translate({ox} {oy}) rotate({ang:.2f})"><path d="{arrow_d}" fill="url(#{p}-white)" stroke-linejoin="miter"/></g>'
    b = ball_with_seams(p, bx, by, 122, "n2b", red=True)
    sym = arrow + f'<g>{b}</g>'
    return base(p) + f'<g filter="url(#{p}-symShadow)">{sym}</g>', "N2 · 突破弹道", "左下冲刺箭头沿准线指向右上方篮球，对角线传球轨迹打破对称"


# N3: Thin white hoop ring + red "一" straight across center (seams become arcs on sides only)
def n3(p):
    ring = f'<circle cx="504" cy="512" r="236" fill="none" stroke="url(#{p}-white)" stroke-width="34"/>'
    side_seams = f'''
      <g fill="none" stroke="url(#{p}-white)" stroke-width="22" stroke-linecap="round">
        <path d="M311,377 Q394,512 311,647"/>
        <path d="M697,377 Q614,512 697,647"/>
      </g>'''
    red_yi = f'<path d="M164,538 L844,486 L850,546 L170,598 Z" fill="url(#{p}-red)"/>'
    sym = ring + side_seams + f'<g filter="url(#{p}-symShadow)">{red_yi}<path d="M170,543 L842,491" stroke="#FFFFFF" stroke-opacity=".3" stroke-width="4"/></g>'
    return base(p) + f'<g filter="url(#{p}-symShadow)">{sym}</g>', "N3 · 球缝即一", "把篮球正中的球缝直接换成一根横穿圆界的红「一」，意象最凝练"


# N4: Asymmetric floating ball upper-left + bold white "一" blade below-right (off-axis, non-figurative)
def n4(p):
    b = ball_with_seams(p, 372, 372, 126, "n4b", red=True)
    blade = f'<path d="M206,630 L844,494 L852,568 L214,704 Z" fill="url(#{p}-white)"/>'
    accent = f'<path d="M556,344 L766,318 L771,368 L561,394 Z" fill="url(#{p}-red)"/>'
    sym = f'<g>{b}</g><g filter="url(#{p}-symShadow)">{blade}<path d="M214,636 L844,500" stroke="#FFFFFF" stroke-width="4" opacity=".6"/></g>{accent}'
    return base(p) + f'<g filter="url(#{p}-symShadow)">{sym}</g>', "N4 · 斜刃错拍", "篮球与「一」刀锋错位排布，配右上短红加速条，非对称非五官构图"


fns = [("n1", n1), ("n2", n2), ("n3", n3), ("n4", n4)]
items = []
for k, fn in fns:
    p = f"nc_{k}"
    d = defs(p)
    body, title, desc = fn(p)
    full = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="1024" height="1024">{d}{body}</svg>'
    inline = f'<svg viewBox="0 0 1024 1024">{d}{body}</svg>'
    with open(os.path.join(ROOT, f"{k}.svg"), "w", encoding="utf-8") as f:
        f.write(full)
    hp = os.path.join(ROOT, f"r-{k}.html")
    with open(hp, "w", encoding="utf-8") as f:
        f.write(f'<!doctype html><html><head><meta charset="utf-8"><style>html,body{{margin:0;padding:0;background:transparent;overflow:hidden}}svg{{display:block;width:1024px;height:1024px}}</style></head><body>{full}</body></html>')
    out = f"{ROOT_F}/{k}.png"
    prof = f"C:/Users/scrip/AppData/Local/Temp/chrome_nc_{k}_{int(time.time()*1000000) % 1000000000}"
    cmd = [CHROME, "--headless", "--disable-gpu", "--hide-scrollbars", "--no-sandbox", f"--user-data-dir={prof}", "--default-background-color=00000000", f"--window-size=1024,1024", f"--screenshot={out}", "file:///" + hp.replace("\\", "/")]
    subprocess.run(cmd, check=True, timeout=50, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    os.remove(hp)
    items.append((k, title, desc, inline))


# Clean 2x2 large-icon overview with 48px sample and clean name
cards = ""
for k, title, desc, inline in items:
    small = inline.replace("<svg ", '<svg style="width:100%;height:100%;display:block" ')
    cards += f'''
    <div class="card">
      <div class="ic">{small}</div>
      <div class="m">
        <div class="t">{title}</div>
        <div class="d">{desc}</div>
        <div class="sm"><div class="s48">{small}</div><div class="s32">{small}</div><span>48px / 32px</span></div>
      </div>
    </div>'''

ov = f"""<!doctype html><html><head><meta charset="utf-8"><style>
*{{box-sizing:border-box}}body{{margin:0;padding:28px;width:1360px;background:#F0F3F7;font-family:-apple-system,'PingFang SC','Microsoft YaHei',sans-serif;color:#121722}}
h1{{margin:0 0 6px;font-size:28px}}.sub{{font-size:14px;color:#667080;margin-bottom:22px}}
.g{{display:grid;grid-template-columns:1fr 1fr;gap:22px}}
.card{{background:#fff;border-radius:26px;padding:26px;display:flex;align-items:center;gap:28px;box-shadow:0 10px 26px rgba(20,30,55,.06)}}
.ic{{width:250px;height:250px;flex-shrink:0}}
.t{{font-size:26px;font-weight:800;margin-bottom:10px}}
.d{{font-size:15px;line-height:1.65;color:#555E6E}}
.sm{{display:flex;align-items:flex-end;gap:12px;margin-top:20px;color:#8A92A0;font-size:12px}}
.s48{{width:48px;height:48px}}.s32{{width:32px;height:32px}}
</style></head><body>
<h1>去脸谱感 · 一域（ONEFIELD）运动篮球 Logo 新方向</h1>
<div class="sub">打破「左右白块夹红圆球」的人脸五官布局，改为斜劈刀锋 / 斜线动势 / 球缝合一的纯运动几何。</div>
<div class="g">{cards}</div>
</body></html>"""
ovp = os.path.join(ROOT, "overview.html")
with open(ovp, "w", encoding="utf-8") as f:
    f.write(ov)

prof = f"C:/Users/scrip/AppData/Local/Temp/chrome_nc_ov_{int(time.time()*1000)}"
cmd = [CHROME, "--headless", "--disable-gpu", "--hide-scrollbars", "--no-sandbox", f"--user-data-dir={prof}", f"--window-size=1360,830", f"--screenshot={ROOT_F}/noclown-overview.png", "file:///" + ovp.replace("\\", "/")]
subprocess.run(cmd, check=True, timeout=50, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
print("no-clown candidates generated OK")
