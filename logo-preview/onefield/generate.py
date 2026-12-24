import os, subprocess, time

ROOT = r"C:\3.Personal\huJrs\logo-preview\onefield"
ROOT_F = ROOT.replace("\\", "/")
os.makedirs(os.path.join(ROOT, "masters"), exist_ok=True)
CHROME = r"C:\Program Files\Google\Chrome\Application\chrome.exe"


def defs(p):
    return f'''
    <defs>
      <linearGradient id="{p}-dark" x1="0.1" y1="0" x2="0.9" y2="1">
        <stop offset="0%" stop-color="#313843"/>
        <stop offset="48%" stop-color="#1B1F28"/>
        <stop offset="100%" stop-color="#0D1016"/>
      </linearGradient>
      <linearGradient id="{p}-red" x1="0.1" y1="0" x2="0.9" y2="1">
        <stop offset="0%" stop-color="#FF7250"/>
        <stop offset="48%" stop-color="#F04436"/>
        <stop offset="100%" stop-color="#D21D26"/>
      </linearGradient>
      <linearGradient id="{p}-white" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0%" stop-color="#FFFFFF"/>
        <stop offset="100%" stop-color="#EAEEF5"/>
      </linearGradient>
      <filter id="{p}-shadow" x="-30%" y="-30%" width="160%" height="175%">
        <feDropShadow dx="0" dy="22" stdDeviation="24" flood-color="#0B1020" flood-opacity=".24"/>
      </filter>
      <filter id="{p}-barShadow" x="-20%" y="-30%" width="140%" height="170%">
        <feDropShadow dx="0" dy="8" stdDeviation="10" flood-color="#000000" flood-opacity=".32"/>
      </filter>
    </defs>
    '''


S2_BASE = "M268,182 L808,166 C838,165 856,188 848,216 L732,812 C725,838 704,852 676,850 L206,826 C178,824 164,802 170,776 L242,210 C245,192 254,182 268,182 Z"


def base(p):
    return f'''
      <path d="{S2_BASE}" fill="url(#{p}-dark)" stroke-linejoin="round"/>
      <path d="{S2_BASE}" fill="none" stroke="#FFFFFF" stroke-opacity=".22" stroke-width="4" stroke-linejoin="round"/>
      <path d="M268,182 L808,166" stroke="#FFFFFF" stroke-opacity=".38" stroke-width="4" stroke-linecap="round"/>
    '''


def l1(p):
    ring = '<ellipse cx="484" cy="512" rx="214" ry="226" transform="rotate(-10 484 512)" fill="none" stroke="url(#P-white)" stroke-width="58"/>'.replace("P-white", f"{p}-white")
    bar = '<path d="M194,538 L860,478 L868,550 L202,610 Z" fill="url(#P-red)"/>'.replace("P-red", f"{p}-red")
    body = base(p) + f'''
      <g>{ring}</g>
      <g filter="url(#{p}-barShadow)">{bar}<path d="M200,543 L858,483" stroke="#FFFFFF" stroke-opacity=".34" stroke-width="4" stroke-linecap="round"/></g>
    '''
    return body, "L1 · 一域破界", "O 场域环 + 珊瑚「一」字破环而出", "白环既是字母 O（OneField）又是球场边界（域），一横代表汉字「一」，红“一”冲出环外，正是不止于比赛。"


def l2(p):
    ch_l = f'<path d="M244,452 L382,566 L244,680" fill="none" stroke="url(#{p}-white)" stroke-width="58" stroke-linejoin="miter" stroke-miterlimit="6" stroke-linecap="butt"/>'
    ch_r = f'<path d="M780,452 L642,566 L780,680" fill="none" stroke="url(#{p}-red)" stroke-width="58" stroke-linejoin="miter" stroke-miterlimit="6" stroke-linecap="butt"/>'
    bar = f'<path d="M220,308 L808,278 L814,348 L226,378 Z" fill="url(#{p}-red)"/>'
    body = base(p) + ch_l + ch_r + f'<g filter="url(#{p}-barShadow)">{bar}<path d="M224,313 L806,283" stroke="#FFFFFF" stroke-opacity=".34" stroke-width="4"/></g>'
    return body, "L2 · 一领对撞", "上置红「一」 + S2 原版白红对撞", "最忠实保留 S2 原味：上方一条超长的红“一”横统领全场，下方左右白红箭头纯粹对撞、不遮挡。"


def l3(p):
    o_d = "M188,304 L440,292 L404,718 L152,730 Z M250,376 L374,370 L350,636 L226,642 Z"
    f_d = "M518,292 L796,278 L786,348 L580,360 L568,450 L758,438 L748,508 L558,522 L542,698 L462,704 Z"
    body = base(p) + f'''
      <path d="{o_d}" fill="url(#{p}-white)" fill-rule="evenodd" stroke-linejoin="round"/>
      <path d="{f_d}" fill="url(#{p}-red)" stroke-linejoin="miter"/>
    '''
    return body, "L3 · OF 锋刃字标", "英文缩写 O + F 斜切硬几何", "ONEFIELD 的首字母 O 与 F 并排，白 O 场域环配珊瑚 F，深底留缝清晰读出 OF，运动字母牌感。"


def l4(p):
    frame = f'<path d="M700,276 L292,276 L292,724 L700,724" fill="none" stroke="url(#{p}-white)" stroke-width="58" stroke-linejoin="miter" stroke-linecap="butt"/>'
    bar = f'<path d="M424,542 L864,480 L870,544 L430,606 Z" fill="url(#{p}-red)"/>'
    body = base(p) + frame + f'<g filter="url(#{p}-barShadow)">{bar}<path d="M430,547 L862,485" stroke="#FFFFFF" stroke-opacity=".3" stroke-width="4"/></g>'
    return body, "L4 · 开域出界", "开放场域框 + 一横出界", "三边闭合、右侧敞开的场域边界线代表“域”，红“一”字从框内直穿开口射出界外，包豪斯式的极简破界。"


fns = [l1, l2, l3, l4]
keys = ["l1", "l2", "l3", "l4"]
items = []
for k, fn in zip(keys, fns):
    p = f"of_{k}"
    body, title, sub, desc = fn(p)
    inner = defs(p) + body
    full_svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="1024" height="1024">{inner}</svg>'
    inline_svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024">{inner}</svg>'
    mono_svg = f'<svg viewBox="130 130 764 764" style="filter:brightness(0) invert(1)">{inner}</svg>'
    mono_dark = f'<svg viewBox="130 130 764 764" style="filter:brightness(0)">{inner}</svg>'
    with open(os.path.join(ROOT, "masters", f"{k}.svg"), "w", encoding="utf-8") as f:
        f.write(full_svg)
    items.append((k, title, sub, desc, inline_svg, mono_svg, mono_dark))


def chrome_shot(html_path, out_png, w, h, transparent=True):
    prof = f"C:/Users/scrip/AppData/Local/Temp/chrome_of_{int(time.time()*1000000) % 1000000000}"
    url = "file:///" + html_path.replace("\\", "/")
    cmd = [CHROME, "--headless", "--disable-gpu", "--hide-scrollbars", "--no-sandbox", f"--user-data-dir={prof}", f"--window-size={w},{h}", f"--screenshot={out_png}"]
    if transparent:
        cmd.insert(-2, "--default-background-color=00000000")
    cmd.append(url)
    subprocess.run(cmd, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=50)


for k, title, sub, desc, inline_svg, _, _ in items:
    hp = os.path.join(ROOT, "masters", f"r-{k}.html")
    with open(hp, "w", encoding="utf-8") as f:
        f.write(f'<!doctype html><html><head><meta charset="utf-8"><style>html,body{{margin:0;padding:0;background:transparent;overflow:hidden}}svg{{display:block;width:1024px;height:1024px}}</style></head><body>{inline_svg}</body></html>')
    chrome_shot(hp, f"{ROOT_F}/masters/{k}.png", 1024, 1024, transparent=True)
    os.remove(hp)

cards = ""
for k, title, sub, desc, inline_svg, mono_svg, mono_dark in items:
    lad = "".join(f'<div class="lad"><div style="width:{s}px;height:{s}px">{inline_svg}</div><span>{s}px</span></div>' for s in [64, 48, 36, 28])
    cards += f"""
    <div class="card">
      <div class="c-left"><div class="big">{inline_svg}</div></div>
      <div class="c-right">
        <div class="title">{title}</div>
        <div class="sub2">{sub}</div>
        <div class="desc">{desc}</div>
        <div class="lock"><b>一域</b><span>ONEFIELD</span><i>不止于比赛</i></div>
        <div class="lad-row">{lad}<div class="mono">{mono_dark}</div></div>
      </div>
    </div>"""

# Brand lockup previews on real app neutral backgrounds (#F7F9FC light, #111418 dark)
splash_light = "".join(f'<div class="brand-mini"><div class="bm-ic">{it[4]}</div><b>一域</b><span>ONEFIELD</span><em>不止于比赛</em></div>' for it in items)
splash_dark = "".join(f'<div class="brand-mini dark-txt"><div class="bm-ic">{it[4]}</div><b>一域</b><span>ONEFIELD</span><em>不止于比赛</em></div>' for it in items)

ov_html = f"""<!doctype html><html><head><meta charset="utf-8"><style>
*{{box-sizing:border-box}}
body{{margin:0;padding:28px;width:1680px;background:#F1F4F8;font-family:-apple-system,'SF Pro Display','PingFang SC','Microsoft YaHei',sans-serif;color:#11151F}}
h1{{margin:0 0 6px;font-size:30px;letter-spacing:-.3px}}
.sub{{font-size:15px;color:#646E7E;margin-bottom:22px}}
.grid{{display:grid;grid-template-columns:1fr 1fr;gap:20px}}
.card{{background:#fff;border-radius:26px;padding:22px;display:flex;gap:24px;box-shadow:0 8px 22px rgba(20,30,55,.05)}}
.c-left{{width:236px;height:236px;flex-shrink:0}} .big,.big svg{{width:100%;height:100%;display:block}}
.title{{font-size:24px;font-weight:800;margin-bottom:4px}}
.sub2{{font-size:14px;color:#F04436;font-weight:700;margin-bottom:8px}}
.desc{{font-size:13px;line-height:1.6;color:#5B6472}}
.lock{{margin-top:12px;display:flex;align-items:baseline;gap:10px;background:#F7F9FC;border-radius:12px;padding:8px 12px}}
.lock b{{font-size:20px}} .lock span{{font-size:11px;letter-spacing:2px;font-weight:700;color:#F04436}} .lock i{{font-size:11px;font-style:normal;color:#6E7682;margin-left:auto}}
.lad-row{{margin-top:10px;display:flex;align-items:flex-end;justify-content:space-between}}
.lad{{display:flex;flex-direction:column;align-items:center;font-size:10px;color:#8A92A0;gap:3px}}
.lad svg{{width:100%;height:100%;display:block}}
.mono{{width:42px;height:42px;border-radius:11px;background:#E7EAF0;display:grid;place-items:center;padding:5px}} .mono svg{{width:100%;height:100%}}
.lockups{{margin-top:22px;display:grid;grid-template-columns:1fr 1fr;gap:20px}}
.lu{{border-radius:26px;padding:26px 22px 24px}}
.lu.l{{background:#F7F9FC;border:1px solid #E4E8F0}}
.lu.d{{background:#111418;color:#F4F6FC}}
.lu-t{{font-size:15px;font-weight:700;color:inherit;opacity:.8;margin-bottom:22px}}
.brand-row{{display:grid;grid-template-columns:repeat(4,1fr);text-align:center}}
.brand-mini{{display:flex;flex-direction:column;align-items:center}}
.bm-ic{{width:96px;height:96px;margin-bottom:12px}} .bm-ic svg{{width:100%;height:100%}}
.brand-mini b{{font-size:26px;letter-spacing:2px}}
.brand-mini span{{font-size:12px;letter-spacing:3px;font-weight:700;margin-top:4px;color:#F04436}}
.brand-mini em{{font-size:13px;font-style:normal;margin-top:10px;color:#5A6069}}
.dark-txt em{{color:#A6ACB6}}
</style></head><body>
<h1>「一域 ONEFIELD」专属 Logo 四方案</h1>
<div class="sub">Slogan：不止于比赛 · 沿用 S2 曜石斜切底，围绕汉字「一」、场域（O / 方框）与破界冲出展开。下方为图标 + 中英文名 + Slogan 在 App 实际底色上的组合效果。</div>
<div class="grid">{cards}</div>
<div class="lockups">
  <div class="lu l"><div class="lu-t">浅色应用底色 #F7F9FC · 品牌锁定组合（开屏 / 关于页）</div><div class="brand-row">{splash_light}</div></div>
  <div class="lu d"><div class="lu-t">深色应用底色 #111418 · 品牌锁定组合（开屏 / 关于页）</div><div class="brand-row">{splash_dark}</div></div>
</div>
</body></html>"""

ov_path = os.path.join(ROOT, "overview.html")
with open(ov_path, "w", encoding="utf-8") as f:
    f.write(ov_html)
chrome_shot(ov_path, f"{ROOT_F}/onefield-overview.png", 1680, 1040, transparent=False)

# Interactive html
ic = ""
for k, title, sub, desc, inline_svg, mono_svg, mono_dark in items:
    ic += f'<div class="c"><div class="b">{inline_svg}</div><h3>{title}</h3><div class="s">{sub}</div><p>{desc}</p><label><input type="radio" name="p" onclick="sel(\'{k}\')"> 选这款图标</label></div>'
page = f"""<!doctype html><html lang="zh-CN"><head><meta charset="utf-8"><title>一域 ONEFIELD Logo</title><style>
body{{margin:0;padding:30px;background:#EEF2F7;font-family:-apple-system,'PingFang SC',sans-serif;color:#131720}}.g{{display:grid;grid-template-columns:1fr 1fr;gap:20px;max-width:1200px;margin:0 auto}}
.c{{background:#fff;border-radius:22px;padding:22px;border:2px solid transparent;text-align:center}}.c.on{{border-color:#F04436}}
.b{{width:240px;height:240px;margin:0 auto 12px}}.b svg{{width:100%;height:100%}}.s{{color:#F04436;font-weight:600;font-size:14px}}p{{font-size:14px;color:#5C6472;line-height:1.6}}
label{{cursor:pointer;background:#F3F5F8;padding:8px 14px;border-radius:10px;font-size:13px;font-weight:600}}
</style></head><body><div class="g">{ic}</div><script>function sel(k){{document.querySelectorAll('.c').forEach((e,i)=>e.classList.toggle('on',['l1','l2','l3','l4'][i]===k))}}</script></body></html>"""
with open(os.path.join(ROOT, "index.html"), "w", encoding="utf-8") as f:
    f.write(page)
print("OneField logos generated OK")
