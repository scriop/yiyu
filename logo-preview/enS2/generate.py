import os, subprocess, time, math

ROOT = r"C:\3.Personal\huJrs\logo-preview\enS2"
ROOT_F = ROOT.replace("\\", "/")
os.makedirs(os.path.join(ROOT, "masters"), exist_ok=True)
CHROME = r"C:\Program Files\Google\Chrome\Application\chrome.exe"


def base_defs(p):
    return f'''
    <defs>
      <linearGradient id="{p}-dark" x1="0.1" y1="0" x2="0.9" y2="1">
        <stop offset="0%" stop-color="#323945"/>
        <stop offset="48%" stop-color="#1B1F28"/>
        <stop offset="100%" stop-color="#0E1117"/>
      </linearGradient>
      <linearGradient id="{p}-red" x1="0.15" y1="0" x2="0.85" y2="1">
        <stop offset="0%" stop-color="#FF7050"/>
        <stop offset="50%" stop-color="#F04436"/>
        <stop offset="100%" stop-color="#D21D26"/>
      </linearGradient>
      <linearGradient id="{p}-white" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0%" stop-color="#FFFFFF"/>
        <stop offset="100%" stop-color="#ECEFF5"/>
      </linearGradient>
      <radialGradient id="{p}-ball" cx="0.32" cy="0.28" r="0.8">
        <stop offset="0%" stop-color="#FF805A"/>
        <stop offset="50%" stop-color="#F04436"/>
        <stop offset="100%" stop-color="#CB1D24"/>
      </radialGradient>
      <filter id="{p}-shadow" x="-30%" y="-30%" width="160%" height="175%">
        <feDropShadow dx="0" dy="22" stdDeviation="24" flood-color="#0B1020" flood-opacity=".25"/>
      </filter>
      <filter id="{p}-fgShadow" x="-20%" y="-20%" width="140%" height="150%">
        <feDropShadow dx="0" dy="8" stdDeviation="10" flood-color="#000000" flood-opacity=".28"/>
      </filter>
    </defs>
    '''


S2_BASE = "M268,182 L808,166 C838,165 856,188 848,216 L732,812 C725,838 704,852 676,850 L206,826 C178,824 164,802 170,776 L242,210 C245,192 254,182 268,182 Z"


def build(p, symbol):
    return f'''
      <path d="{S2_BASE}" fill="url(#{p}-dark)" stroke-linejoin="round"/>
      <path d="{S2_BASE}" fill="none" stroke="#FFFFFF" stroke-opacity=".22" stroke-width="4" stroke-linejoin="round"/>
      <path d="M268,182 L808,166" stroke="#FFFFFF" stroke-opacity=".36" stroke-width="4" stroke-linecap="round"/>
      <g filter="url(#{p}-fgShadow)">{symbol}</g>'''


def s_clutch(p):
    c = "M652,286 L352,310 L290,668 L632,646 L640,572 L372,594 L396,398 L644,378 Z"
    sym = f'''
      <path d="{c}" fill="url(#{p}-white)" stroke-linejoin="round"/>
      <path d="M770,418 L598,478 L770,538 L716,478 Z" fill="url(#{p}-red)" stroke-linejoin="round"/>
    '''
    return sym, "CLUTCH", "大心脏 · 绝杀时刻", "粗切角字母 C（代表 Clutch 紧握与关键时刻）咬住一支对撞箭头的几何组合。"


def s_rim(p):
    r_d = "M356,304 L572,288 C650,284 692,322 682,388 C676,432 644,458 602,466 L694,664 L602,674 L518,484 L428,490 L408,680 L324,688 Z M432,378 L428,438 L540,430 C580,428 596,412 598,390 C600,370 584,362 552,364 Z"
    sym = f'''
      <ellipse cx="516" cy="560" rx="244" ry="188" transform="rotate(-12 516 560)" fill="none" stroke="url(#{p}-red)" stroke-width="42"/>
      <path d="{r_d}" fill="url(#{p}-white)" fill-rule="evenodd" stroke-linejoin="round"/>
    '''
    return sym, "RIM", "篮筐 · 篮下终结", "字母 R（RIM 首字母）外圈环绕一枚倾斜的珊瑚色篮筐椭圆环，篮球属性直接。"


def s_drive(p):
    d_d = "M344,300 L544,286 C660,280 734,352 716,472 C698,598 608,678 492,688 L292,704 Z M420,382 L404,610 L486,604 C552,598 604,550 616,472 C628,404 588,374 532,378 Z"
    sym = f'''
      <path d="{d_d}" fill="url(#{p}-white)" fill-rule="evenodd" stroke-linejoin="round"/>
      <rect x="456" y="270" width="46" height="360" rx="6" transform="rotate(38 479 450)" fill="url(#{p}-red)"/>
    '''
    return sym, "DRIVE", "突破 · 持球冲击", "粗斜体字母 D 被一道珊瑚红突破斜刃切开，表达突破防线与冲击力。"


def s_ace(p):
    outer = "M512,262 L740,708 L650,708 L604,602 L420,602 L374,708 L284,708 Z"
    inner_hole = "M506,402 L446,528 L566,528 Z"
    sym = f'''
      <path d="{outer} {inner_hole}" fill="url(#{p}-white)" fill-rule="evenodd" stroke-linejoin="miter"/>
      <path d="M404,548 L620,548 L612,590 L396,590 Z" fill="url(#{p}-red)"/>
    '''
    return sym, "ACE", "王牌 · Ace 直得", "高锐角字母 A 配一道珊瑚比分横杠，简单、锋利、王牌气场，28px 都清晰。"


def s_sixth(p):
    path6 = "M602,324 L440,334 C384,338 356,372 350,430 L336,618 C332,674 364,696 418,694 L552,686 C612,682 638,652 642,598 L646,548 C650,498 620,476 570,478 L352,494"
    sym = f'''
      <path d="{path6}" fill="none" stroke="url(#{p}-white)" stroke-width="76" stroke-linejoin="miter" stroke-miterlimit="6" stroke-linecap="butt"/>
      <circle cx="494" cy="572" r="23" fill="url(#{p}-red)"/>
    '''
    return sym, "SIXTH", "第六人 · 球迷文化", "几何粗体数字 6（最佳第六人）内嵌一颗珊瑚球：致敬坐在屏幕前看球的 JRs。"


def s_pulse(p):
    base_line = "M230,532 L344,532 L402,404 L472,570 L566,344 L636,532 L794,532"
    red_peak = "M472,570 L566,344 L636,532"
    sym = f'''
      <path d="{base_line}" fill="none" stroke="url(#{p}-white)" stroke-width="54" stroke-linejoin="miter" stroke-miterlimit="8" stroke-linecap="butt"/>
      <path d="{red_peak}" fill="none" stroke="url(#{p}-red)" stroke-width="54" stroke-linejoin="miter" stroke-miterlimit="8" stroke-linecap="butt"/>
    '''
    return sym, "PULSE", "脉搏 · 比赛心跳", "心电图脉冲穿过中央珊瑚红主峰，象征比赛攻防心跳与社区实时热度。"


def chev_pts(cx, cy, w, h, t, ang):
    # right-pointing chevron > in local coords, then rotate by ang deg around (0,0) and translate (cx,cy)
    local = [(-w/2, -h), (w/2, 0), (-w/2, h), (-w/2 + t, h - t*0.55), (w/2 - t*0.9, 0), (-w/2 + t, -h + t*0.55)]
    # simpler canonical 4-point wedge chevron
    local = [(-w/2, -h), (w/2, 0), (-w/2, h), (-w/2 + t*1.15, 0)]
    rad = math.radians(ang)
    out = []
    for x, y in local:
        rx = x * math.cos(rad) - y * math.sin(rad)
        ry = x * math.sin(rad) + y * math.cos(rad)
        out.append(f"{cx + rx:.1f},{cy + ry:.1f}")
    return "M" + " L".join(out) + " Z"


def s_tipoff(p):
    sym = f'''
      <circle cx="512" cy="336" r="92" fill="url(#{p}-ball)"/>
      <g stroke="#3B0D12" stroke-width="12" stroke-linecap="round">
        <path d="M512,244 V428"/><path d="M420,336 H604"/>
      </g>
      <path d="M512,476 L790,702 L790,804 L512,578 L234,804 L234,702 Z" fill="url(#{p}-white)" stroke-linejoin="miter"/>
    '''
    return sym, "TIPOFF", "跳球 · 开场争球", "顶部是抛起的篮球，下方一枚有力的向上折角托向球底，像跳球时球员跃起的手势与争球动势。"


def s_ultra(p):
    u_d = "M314,290 L346,604 L512,752 L678,604 L710,284 L620,290 L590,566 L512,638 L434,566 L404,292 Z"
    sym = f'''
      <path d="{u_d}" fill="url(#{p}-white)" stroke-linejoin="miter"/>
      <path d="M330,420 L418,416 L422,456 L334,460 Z" fill="url(#{p}-red)"/>
      <path d="M606,414 L694,408 L690,448 L602,454 Z" fill="url(#{p}-red)"/>
    '''
    return sym, "ULTRA", "死忠 · 硬核看台", "尖角 U/V 盾形字母 U 配双红臂章条纹，代表硬核球迷文化（Ultras）与力量感。"


fns = [s_clutch, s_rim, s_drive, s_ace, s_sixth, s_pulse, s_tipoff, s_ultra]
slugs = ["clutch", "rim", "drive", "ace", "sixth", "pulse", "tipoff", "ultra"]

items_fixed = []
for i, fn in enumerate(fns):
    p = f"e_{slugs[i]}"
    sym, name, tag, desc = fn(p)
    inner = base_defs(p) + build(p, sym)
    full_svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="1024" height="1024">{inner}</svg>'
    inline_svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024">{inner}</svg>'
    with open(os.path.join(ROOT, "masters", f"{slugs[i]}.svg"), "w", encoding="utf-8") as f:
        f.write(full_svg)
    items_fixed.append((slugs[i], name, tag, desc, inline_svg))


def chrome_shot(html_path, out_png, w, h):
    prof = f"C:/Users/scrip/AppData/Local/Temp/chrome_en_{int(time.time()*1000000) % 1000000000}"
    url = "file:///" + html_path.replace("\\", "/")
    cmd = [CHROME, "--headless", "--disable-gpu", "--hide-scrollbars", "--no-sandbox", f"--user-data-dir={prof}", "--default-background-color=00000000", f"--window-size={w},{h}", f"--screenshot={out_png}", url]
    subprocess.run(cmd, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=50)


for slug, name, tag, desc, inline_svg in items_fixed:
    hp = os.path.join(ROOT, "masters", f"r-{slug}.html")
    with open(hp, "w", encoding="utf-8") as f:
        f.write(f'<!doctype html><html><head><meta charset="utf-8"><style>html,body{{margin:0;padding:0;background:transparent;overflow:hidden}}svg{{display:block;width:1024px;height:1024px}}</style></head><body>{inline_svg}</body></html>')
    chrome_shot(hp, f"{ROOT_F}/masters/{slug}.png", 1024, 1024)
    os.remove(hp)

# 4x2 overview
cards = ""
for slug, name, tag, desc, inline_svg in items_fixed:
    cards += f"""
    <div class="c">
      <div class="ic">{inline_svg}</div>
      <div class="m">
        <div class="n">{name}</div>
        <div class="s">{tag}</div>
        <div class="d">{desc}</div>
        <div class="sm"><div class="s48">{inline_svg}</div><div class="s32">{inline_svg}</div></div>
      </div>
    </div>"""

launcher = "".join(f'<div class="app">{b[4]}<span>{b[1]}</span></div>' for b in items_fixed)
ov_html = f"""<!doctype html><html><head><meta charset="utf-8"><style>
*{{box-sizing:border-box}}
body{{margin:0;padding:28px;width:1680px;background:#F1F4F8;font-family:-apple-system,'SF Pro Display','PingFang SC','Microsoft YaHei',sans-serif;color:#11151F}}
h1{{margin:0 0 6px;font-size:30px;letter-spacing:-.3px}}
.sub{{font-size:15px;color:#646E7E;margin-bottom:22px}}
.grid{{display:grid;grid-template-columns:repeat(4,1fr);gap:18px}}
.c{{background:#fff;border-radius:24px;padding:18px;box-shadow:0 8px 22px rgba(20,30,55,.05);display:flex;flex-direction:column;align-items:center;text-align:center}}
.ic{{width:210px;height:210px;margin-bottom:12px}} .ic svg{{width:100%;height:100%;display:block}}
.n{{font-size:28px;font-weight:850;letter-spacing:.6px}}
.s{{font-size:14px;color:#F04436;font-weight:700;margin:4px 0 8px}}
.d{{font-size:12.5px;line-height:1.55;color:#5B6472;min-height:58px}}
.sm{{display:flex;align-items:flex-end;justify-content:center;gap:12px;margin-top:10px}}
.s48{{width:48px;height:48px}} .s32{{width:32px;height:32px}} .s48 svg,.s32 svg{{width:100%;height:100%;display:block}}
.launcher{{margin-top:20px;background:linear-gradient(135deg,#E7EDF8,#F7EFE8);border-radius:24px;padding:18px 28px;box-shadow:0 8px 22px rgba(20,30,55,.05)}}
.lt{{font-size:14px;font-weight:700;color:#3A4352;margin-bottom:14px}}
.apps{{display:flex;justify-content:space-between}}
.app{{display:flex;flex-direction:column;align-items:center;gap:8px;font-size:13.5px;font-weight:700;letter-spacing:.4px}}
.app svg{{width:84px;height:84px}}
</style></head><body>
<h1>第二波：英文短名 × S2 融合 Logo（8 款）</h1>
<div class="sub">全部为 ≤6 字母运动圈词汇，图标下方英文标签一行完整显示不截断；保留 S2 曜石斜切底 + 白红对抗几何。</div>
<div class="grid">{cards}</div>
<div class="launcher"><div class="lt">图标下方英文标签模拟（桌面实际宽度一行排下）</div><div class="apps">{launcher}</div></div>
</body></html>"""

ov_path = os.path.join(ROOT, "overview.html")
with open(ov_path, "w", encoding="utf-8") as f:
    f.write(ov_html)
chrome_shot(ov_path, f"{ROOT_F}/en-s2-overview.png", 1680, 1400)

# Interactive full page with light/dark wallpaper
fc = ""
for slug, name, tag, desc, inline_svg in items_fixed:
    fc += f"""
    <section class="card" id="c-{slug}">
      <div class="tc"><div class="big">{inline_svg}</div><div><h2>{name}</h2><div class="tag">{tag}</div><p>{desc}</p><label><input type="radio" name="pick" onclick="sel('{slug}')"> 选这个</label></div></div>
      <div class="wl">{inline_svg}<span>{name}</span></div>
      <div class="wd">{inline_svg}<span>{name}</span></div>
    </section>"""
page = f"""<!doctype html><html lang="zh-CN"><head><meta charset="utf-8"><title>S2 英文短名 Logo 候选</title><style>
*{{box-sizing:border-box}}body{{margin:0;padding:26px;background:#EEF2F7;font-family:-apple-system,'SF Pro Display','PingFang SC',sans-serif;color:#131720}}
h1{{max-width:1360px;margin:0 auto 8px}}.sub{{max-width:1360px;margin:0 auto 20px;color:#5D6675;font-size:14px}}
.grid{{max-width:1360px;margin:0 auto;display:grid;grid-template-columns:repeat(4,1fr);gap:18px}}
.card{{background:#fff;border-radius:22px;padding:18px;border:2px solid transparent;box-shadow:0 8px 22px rgba(0,0,0,.05)}}
.card.on{{border-color:#F04436}}
.tc{{display:flex;gap:12px;align-items:center}}.big{{width:108px;height:108px;flex-shrink:0}}.big svg{{width:100%;height:100%}}
h2{{margin:0;font-size:23px;letter-spacing:.5px}}.tag{{font-size:12.5px;color:#F04436;font-weight:700}}p{{font-size:12px;line-height:1.55;color:#5A6270;margin:8px 0}}
label{{font-size:12px;background:#F3F5F8;padding:6px 10px;border-radius:9px;cursor:pointer;font-weight:600}}
.wl,.wd{{margin-top:10px;border-radius:12px;padding:12px;display:flex;align-items:center;justify-content:center;gap:10px;font-size:12px;font-weight:700;letter-spacing:.4px}}
.wl{{background:linear-gradient(135deg,#E6EDF8,#F8F0EA);color:#1B2230}}.wd{{background:#141922;color:#EDF0F7}}.wl svg,.wd svg{{width:44px;height:44px}}
</style></head><body>
<h1>第二波 · 英文短名 × S2 融合候选</h1>
<div class="sub">点击「选这个」标记偏好；下方模拟浅色/深色壁纸下英文标签显示。</div>
<div class="grid">{fc}</div>
<script>function sel(k){{document.querySelectorAll('.card').forEach(c=>c.classList.toggle('on',c.id==='c-'+k));}}</script>
</body></html>"""
with open(os.path.join(ROOT, "index.html"), "w", encoding="utf-8") as f:
    f.write(page)

print("English S2 wave 2 generated OK")
