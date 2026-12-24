import os, subprocess, time

ROOT = r"C:\3.Personal\huJrs\logo-preview\nameS2"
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
      <filter id="{p}-shadow" x="-30%" y="-30%" width="160%" height="175%">
        <feDropShadow dx="0" dy="22" stdDeviation="24" flood-color="#0B1020" flood-opacity=".25"/>
      </filter>
      <filter id="{p}-fgShadow" x="-20%" y="-20%" width="140%" height="150%">
        <feDropShadow dx="0" dy="8" stdDeviation="10" flood-color="#000000" flood-opacity=".28"/>
      </filter>
    </defs>
    '''


S2_BASE = "M268,182 L808,166 C838,165 856,188 848,216 L732,812 C725,838 704,852 676,850 L206,826 C178,824 164,802 170,776 L242,210 C245,192 254,182 268,182 Z"


def shell(p, symbol):
    return f'''
      <path d="{S2_BASE}" fill="url(#{p}-dark)" stroke-linejoin="round"/>
      <path d="{S2_BASE}" fill="none" stroke="#FFFFFF" stroke-opacity=".22" stroke-width="4" stroke-linejoin="round"/>
      <path d="M268,182 L808,166" stroke="#FFFFFF" stroke-opacity=".36" stroke-width="4" stroke-linecap="round"/>
      <g filter="url(#{p}-fgShadow)">{symbol}</g>'''


def wrap_full(p, inner_body):
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="1024" height="1024">{base_defs(p)}<g filter="url(#{p}-shadow)">{inner_body}</g></svg>'


# 0: Original S2 reference
def s0(p):
    sym = '''
      <path d="M284,372 L414,510 L284,648 L244,608 L334,510 L244,412 Z" fill="#F5F7FB"/>
      <path d="M740,372 L610,510 L740,648 L780,608 L690,510 L780,412 Z" fill="url(#P-red)"/>
      <rect x="500" y="384" width="24" height="252" rx="6" transform="rotate(12 512 510)" fill="#FF4B3A"/>
    '''.replace("#P-red", f"#{p}-red")
    return sym, "纯 S2 · 原名保留对照", "不改图标只换名", "保留原来的 > | < 决胜交锋，应用名另选。"


# 1: 主场 — H pillars + crossbar made of opposing chevrons and coral center score bar
def s1(p):
    sym = f'''
      <path d="M312,296 L384,288 L344,722 L272,730 Z" fill="url(#{p}-white)"/>
      <path d="M644,288 L716,280 L676,714 L604,722 Z" fill="url(#{p}-white)"/>
      <path d="M348,466 L468,464 L500,506 L468,548 L348,558 Z" fill="url(#{p}-white)"/>
      <path d="M680,450 L560,452 L528,502 L560,544 L680,536 Z" fill="url(#{p}-white)"/>
      <path d="M508,472 L524,471 L520,544 L504,545 Z" fill="url(#{p}-red)"/>
    '''
    return sym, "主场", "HomeCourt · H 对阵标", "首字母 H：左右立柱撑出 H，横杠就是 S2 的对撞箭头，中间珊瑚比分线点睛。"


# 2: 竞界 — Sharp geometric J + S2 mini chevron accent
def s2(p):
    sym = f'''
      <path d="M622,312 L590,600 Q576,704 476,712 L424,714 Q356,716 348,650" fill="none" stroke="url(#{p}-white)" stroke-width="78" stroke-linecap="butt" stroke-linejoin="miter"/>
      <path d="M356,298 L492,364 L356,430 L396,364 Z" fill="url(#{p}-red)"/>
    '''
    return sym, "竞界", "JingJie · 无界切 J", "竞界首字母 J：平切硬折角斜体 J 配 S2 珊瑚箭头，呼应小米无界几何感。"


# 3: 看台 — Open stepped tier lines (not solid blocks) + court line
def s3(p):
    sym = f'''
      <g fill="none" stroke="url(#{p}-white)" stroke-width="38" stroke-linejoin="miter" stroke-linecap="butt">
        <path d="M436,680 L374,680 L374,592 L312,592 L312,504 L250,504"/>
        <path d="M588,680 L650,680 L650,592 L712,592 L712,504 L774,504"/>
      </g>
      <rect x="499" y="376" width="28" height="316" rx="5" transform="rotate(-4 513 534)" fill="url(#{p}-red)"/>
    '''
    return sym, "看台", "Kantai · 阶梯对望", "左右镂空台阶线向球场对望，中间珊瑚红球场线；像球场看台阶梯，去掉实体底座更轻盈。"


# 4: 击地 — Tactical bounce-pass route + exact angle arrowhead + floor dashed line
def s4(p):
    import math
    ang = math.degrees(math.atan2(382 - 616, 726 - 480))
    sym = f'''
      <path d="M282,738 L748,708" stroke="#FF4B3A" stroke-width="16" stroke-linecap="round" stroke-dasharray="28 20"/>
      <circle cx="290" cy="334" r="34" fill="#FF4B3A"/>
      <path d="M292,336 L480,616 L726,382" fill="none" stroke="url(#{p}-white)" stroke-width="60" stroke-linejoin="miter" stroke-miterlimit="10" stroke-linecap="round"/>
      <g transform="translate(726 382) rotate({ang:.2f})"><path d="M-8,-52 L80,0 L-8,52 L14,0 Z" fill="url(#{p}-white)"/></g>
      <circle cx="480" cy="616" r="18" fill="#FF4B3A"/>
    '''
    return sym, "击地", "BouncePass · 击地战术", "战术板上的击地传球路线：起点球 → 地面弹点 → 折线冲刺箭头，篮球黑话专属。"


# 5: 球局 — Geometric Q (ring + diagonal slash)
def s5(p):
    sym = f'''
      <circle cx="492" cy="492" r="176" fill="none" stroke="url(#{p}-white)" stroke-width="72"/>
      <path d="M536,556 L704,724" stroke="url(#{p}-red)" stroke-width="72" stroke-linecap="butt"/>
      <path d="M548,568 L692,712" stroke="#FFFFFF" stroke-opacity=".22" stroke-width="6"/>
    '''
    return sym, "球局", "QiuJu · 圆局 Q 标", "球局首字母 Q：利落圆环配一道斜切红尾，斜尾同时是 S2 的速度斜线。"


# 6: 攻势 — Twin wedge chevrons driving forward
def s6(p):
    sym = f'''
      <path d="M256,348 L488,506 L256,664 L338,506 Z" fill="url(#{p}-white)"/>
      <path d="M496,334 L738,506 L496,678 L578,506 Z" fill="url(#{p}-red)"/>
    '''
    return sym, "攻势", "Offense · 双箭推进", "S2 箭头的进攻化延伸：白红两道楔形箭簇同向压上，强调进攻节奏与火力。"


builders = [
    ("ref", s0, "虎JRs（对照）"),
    ("homecourt", s1, "主场"),
    ("jingjie", s2, "竞界"),
    ("kantai", s3, "看台"),
    ("jidi", s4, "击地"),
    ("qiuju", s5, "球局"),
    ("gongshi", s6, "攻势"),
]

items = []
for i, (slug, fn, name_label) in enumerate(builders):
    p = f"n_{slug}"
    sym, title, tag, desc = fn(p)
    body = base_defs(p) + f'<g filter="url(#{p}-shadow)">{shell(p, sym)}</g>'
    full_svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="1024" height="1024">{body}</svg>'
    inline_svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024">{body}</svg>'
    with open(os.path.join(ROOT, "masters", f"{slug}.svg"), "w", encoding="utf-8") as f:
        f.write(full_svg)
    items.append((slug, title, tag, desc, name_label, body, inline_svg))


def chrome_shot(html_path, out_png, w, h):
    prof = f"C:/Users/scrip/AppData/Local/Temp/chrome_name_{int(time.time()*1000000) % 1000000000}"
    url = "file:///" + html_path.replace("\\", "/")
    cmd = [CHROME, "--headless", "--disable-gpu", "--hide-scrollbars", "--no-sandbox", f"--user-data-dir={prof}", f"--window-size={w},{h}", f"--screenshot={out_png}", url]
    subprocess.run(cmd, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=50)


for slug, title, tag, desc, name_label, body, inline_svg in items:
    hp = os.path.join(ROOT, "masters", f"r-{slug}.html")
    with open(hp, "w", encoding="utf-8") as f:
        f.write(f'<!doctype html><html><head><meta charset="utf-8"><style>html,body{{margin:0;padding:0;background:transparent;overflow:hidden}}svg{{display:block;width:1024px;height:1024px}}</style></head><body><svg viewBox="0 0 1024 1024">{body}</svg></body></html>')
    chrome_shot(hp, f"{ROOT_F}/masters/{slug}.png", 1024, 1024)
    os.remove(hp)

# Overview image (top row 6 named combos, bottom row: ref + launcher strip simulation)
cards6 = ""
for slug, title, tag, desc, name_label, body, inline_svg in items[1:]:
    cards6 += f"""
    <div class="c">
      <div class="ic">{inline_svg}</div>
      <div class="m">
        <div class="n">「{name_label}」</div>
        <div class="s">{title} · {tag}</div>
        <div class="d">{desc}</div>
      </div>
    </div>"""

ref_svg = items[0][6]
launcher_cells = "".join(f'<div class="app">{b[6]}<span>{b[4]}</span></div>' for b in items[1:])

ov_html = f"""<!doctype html><html><head><meta charset="utf-8"><style>
*{{box-sizing:border-box}}
body{{margin:0;padding:28px;width:1580px;background:#F1F4F8;font-family:-apple-system,'PingFang SC','Microsoft YaHei',sans-serif;color:#121620}}
h1{{margin:0 0 6px;font-size:28px;letter-spacing:-.3px}}
.sub{{font-size:14px;color:#667080;margin-bottom:20px}}
.grid6{{display:grid;grid-template-columns:repeat(3,1fr);gap:18px}}
.c{{background:#fff;border-radius:24px;padding:20px;display:flex;gap:20px;align-items:center;box-shadow:0 8px 22px rgba(20,30,55,.05)}}
.ic{{width:170px;height:170px;flex-shrink:0}}
.ic svg{{width:100%;height:100%;display:block}}
.n{{font-size:26px;font-weight:800;margin-bottom:4px}}
.s{{font-size:14px;color:#F04436;font-weight:700;margin-bottom:8px}}
.d{{font-size:13.5px;line-height:1.6;color:#58606E}}
.bottom{{display:grid;grid-template-columns:360px 1fr;gap:18px;margin-top:18px}}
.ref-card{{background:#fff;border-radius:24px;padding:18px;display:flex;align-items:center;gap:16px;box-shadow:0 8px 22px rgba(20,30,55,.05)}}
.ref-card .ic{{width:130px;height:130px}}
.ref-t{{font-size:18px;font-weight:700}}
.ref-s{{font-size:12px;color:#667080;line-height:1.5;margin-top:6px}}
.launcher{{background:linear-gradient(135deg,#E7EDF8,#F6EFE9);border-radius:24px;padding:18px 20px;box-shadow:0 8px 22px rgba(20,30,55,.05)}}
.lt{{font-size:14px;font-weight:600;color:#3A4352;margin-bottom:14px}}
.apps{{display:flex;justify-content:space-around;align-items:flex-start}}
.app{{display:flex;flex-direction:column;align-items:center;gap:9px;font-size:14px;font-weight:600;color:#1A202C}}
.app svg{{width:88px;height:88px}}
</style></head><body>
<h1>S2 延伸：换一个新名字 + 名字融合图标</h1>
<div class="sub">保留 S2 曜石斜切多边形底与对撞语言，图标用「首字母几何 / 名字画面意象」呼应新名字（不在小图标里硬塞汉字）。</div>
<div class="grid6">{cards6}</div>
<div class="bottom">
  <div class="ref-card"><div class="ic">{ref_svg}</div><div><div class="ref-t">纯 S2 对照</div><div class="ref-s">喜欢纯 S2 的话也可以只改中文应用名，不动图标。</div></div></div>
  <div class="launcher"><div class="lt">六个新中文名放在图标正下方（手机桌面真实阅读顺序）</div><div class="apps">{launcher_cells}</div></div>
</div>
</body></html>"""

ov_path = os.path.join(ROOT, "overview.html")
with open(ov_path, "w", encoding="utf-8") as f:
    f.write(ov_html)
chrome_shot(ov_path, f"{ROOT_F}/name-s2-overview.png", 1580, 795)

# Interactive page with dark wallpaper comparison too
full_cards = ""
for slug, title, tag, desc, name_label, body, inline_svg in items:
    full_cards += f"""
    <section class="card" id="c-{slug}">
      <div class="top-c"><div class="big">{inline_svg}</div><div><h2>{title}</h2><div class="tag">{tag}</div><p>{desc}</p><label><input type="radio" name="pick" onclick="sel('{slug}')"> 选这个组合</label></div></div>
      <div class="wall-l">{inline_svg}<span>图标名：{name_label}</span></div>
      <div class="wall-d">{inline_svg}<span>图标名：{name_label}</span></div>
    </section>"""
page = f"""<!doctype html><html lang="zh-CN"><head><meta charset="utf-8"><title>虎JRs 新名字与 S2 融合方案</title><style>
*{{box-sizing:border-box}}body{{margin:0;padding:28px;background:#EEF2F7;font-family:-apple-system,'PingFang SC','Microsoft YaHei',sans-serif;color:#131720}}
h1{{max-width:1340px;margin:0 auto 8px}}.sub{{max-width:1340px;margin:0 auto 22px;color:#5C6472;font-size:14px}}
.grid{{max-width:1340px;margin:0 auto;display:grid;grid-template-columns:repeat(3,1fr);gap:20px}}
.card{{background:#fff;border-radius:24px;padding:20px;border:2px solid transparent;box-shadow:0 8px 22px rgba(0,0,0,.05)}}
.card.on{{border-color:#F04436}}
.top-c{{display:flex;gap:16px;align-items:center}}.big{{width:132px;height:132px;flex-shrink:0}}.big svg{{width:100%;height:100%}}
h2{{margin:0 0 4px;font-size:21px}}.tag{{font-size:13px;color:#F04436;font-weight:600}}p{{font-size:13px;line-height:1.6;color:#5A6270;margin:8px 0 10px}}
label{{font-size:12.5px;background:#F3F5F8;padding:7px 11px;border-radius:10px;cursor:pointer;font-weight:600}}input{{accent-color:#F04436}}
.wall-l,.wall-d{{margin-top:10px;border-radius:14px;padding:14px;display:flex;align-items:center;justify-content:center;gap:12px;font-size:13px;font-weight:600}}
.wall-l{{background:linear-gradient(135deg,#E6EDF8,#F8F0EA);color:#1B2230}}.wall-d{{background:#141922;color:#EDF0F7}}
.wall-l svg,.wall-d svg{{width:50px;height:50px}}
</style></head><body>
<h1>S2 延伸 · 新名字 + 图标融合候选</h1>
<div class="sub">点击「选这个组合」标记偏好；下方卡片模拟图标名在浅色与深色壁纸上的显示。</div>
<div class="grid">{full_cards}</div>
<script>function sel(k){{document.querySelectorAll('.card').forEach(c=>c.classList.toggle('on',c.id==='c-'+k));}}</script>
</body></html>"""
with open(os.path.join(ROOT, "index.html"), "w", encoding="utf-8") as f:
    f.write(page)

print("name+icon candidates generated OK")
