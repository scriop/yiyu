import os, subprocess, time

ROOT = r"C:\3.Personal\huJrs\logo-preview\sport"
ROOT_F = ROOT.replace("\\", "/")
os.makedirs(os.path.join(ROOT, "masters"), exist_ok=True)
EDGE = r"C:\Program Files\Google\Chrome\Application\chrome.exe"


def common_defs(p):
    return f'''
    <defs>
      <linearGradient id="{p}-red" x1="0.15" y1="0" x2="0.85" y2="1">
        <stop offset="0%" stop-color="#FF7A4D"/>
        <stop offset="45%" stop-color="#F43F36"/>
        <stop offset="100%" stop-color="#D91B26"/>
      </linearGradient>
      <linearGradient id="{p}-redSheen" x1="0" y1="0" x2="1" y2="1">
        <stop offset="0%" stop-color="#FFFFFF" stop-opacity=".55"/>
        <stop offset="40%" stop-color="#FFFFFF" stop-opacity=".08"/>
        <stop offset="100%" stop-color="#7A0808" stop-opacity=".22"/>
      </linearGradient>
      <linearGradient id="{p}-obsidian" x1="0.1" y1="0" x2="0.9" y2="1">
        <stop offset="0%" stop-color="#323844"/>
        <stop offset="45%" stop-color="#1B1F27"/>
        <stop offset="100%" stop-color="#0D0F14"/>
      </linearGradient>
      <linearGradient id="{p}-titanium" x1="0" y1="0" x2="0.8" y2="1">
        <stop offset="0%" stop-color="#FFFFFF"/>
        <stop offset="55%" stop-color="#F0F3F8"/>
        <stop offset="100%" stop-color="#DDE3ED"/>
      </linearGradient>
      <linearGradient id="{p}-whiteFg" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0%" stop-color="#FFFFFF"/>
        <stop offset="100%" stop-color="#E8ECF3"/>
      </linearGradient>
      <radialGradient id="{p}-redGlow" cx="50%" cy="50%" r="50%">
        <stop offset="0%" stop-color="#FF3B30" stop-opacity=".38"/>
        <stop offset="100%" stop-color="#FF3B30" stop-opacity="0"/>
      </radialGradient>
      <filter id="{p}-shadow" x="-30%" y="-30%" width="160%" height="170%">
        <feDropShadow dx="0" dy="26" stdDeviation="28" flood-color="#0B0E16" flood-opacity=".26"/>
      </filter>
      <filter id="{p}-fgDrop" x="-30%" y="-30%" width="160%" height="170%">
        <feDropShadow dx="0" dy="12" stdDeviation="14" flood-color="#000000" flood-opacity=".28"/>
      </filter>
    </defs>
    '''


# ---------- D: Three ascending claw blades (pure die-cut symbol, no tile) ----------
def concept_d():
    p = "sd"
    # Three tapered claw/speed wedges: sharp points, wide bases, ascending rhythm inside circle
    blades = [
        (232, 642, 306, 708, 452, 366),
        (350, 734, 430, 792, 586, 256),
        (470, 754, 550, 810, 652, 212),
    ]
    paths = []
    for x1, y1, x2, y2, tx, ty in blades:
        # slightly curved leading edge for organic claw sweep + straight trailing edge
        paths.append(f"M{x1},{y1} Q{(x1+tx)/2 - 12},{(y1+ty)/2 + 8} {tx},{ty} L{x2},{y2} Q{(x1+x2)/2},{(y1+y2)/2 + 4} {x1},{y1} Z")
    body = "".join(f'<path d="{d}"/>' for d in paths)
    svg = f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="1024" height="1024">
      {common_defs(p)}
      <g filter="url(#{p}-shadow)" stroke-linejoin="round">
        <g fill="url(#{p}-red)" stroke="url(#{p}-red)" stroke-width="10" stroke-linejoin="round">{body}</g>
        <g fill="url(#{p}-redSheen)" opacity=".42">{body}</g>
        <g fill="none" stroke="#FFFFFF" stroke-opacity=".32" stroke-width="2.5">{body}</g>
      </g>
    </svg>'''
    mono = f'<g fill="#1A1E28">{body}</g>'
    return svg, (mono, "200 175 520 680")


# ---------- E: Obsidian asymmetric hex shield + sharp geometric tiger stripes/brows ----------
def concept_e():
    p = "se"
    shield = "M236,192 L818,156 C846,154 868,174 872,202 L892,554 C894,622 864,686 812,726 L548,912 C526,928 498,928 476,912 L212,726 C160,686 130,622 132,554 L152,236 C156,210 176,194 204,194 Z"
    # Geometric fierce tiger-brow / eye chevrons + three slanted tiger-stripe slashes on forehead + angular nose-chevron
    stripes = [
        '<rect x="442" y="282" width="34" height="112" rx="6" transform="rotate(26 459 338)"/>',
        '<rect x="495" y="268" width="34" height="126" rx="6" transform="rotate(26 512 331)"/>',
        '<rect x="548" y="282" width="34" height="112" rx="6" transform="rotate(26 565 338)"/>',
    ]
    brows_white = f'''
      <path d="M266,452 L468,510 L452,548 L256,494 Z" fill="url(#{p}-whiteFg)"/>
      <path d="M758,452 L556,510 L572,548 L768,494 Z" fill="url(#{p}-whiteFg)"/>
    '''
    eyes_red = f'''
      <path d="M304,512 L446,552 L436,572 L296,534 Z" fill="url(#{p}-red)"/>
      <path d="M720,512 L578,552 L588,572 L728,534 Z" fill="url(#{p}-red)"/>
    '''
    nose_chev = f'<path d="M448,622 L512,658 L576,622 L558,664 L512,692 L466,664 Z" fill="url(#{p}-whiteFg)"/>'
    svg = f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="1024" height="1024">
      {common_defs(p)}
      <defs><clipPath id="{p}-shieldClip"><path d="{shield}"/></clipPath></defs>
      <g filter="url(#{p}-shadow)">
        <path d="{shield}" fill="url(#{p}-obsidian)" stroke-linejoin="round"/>
      </g>
      <g clip-path="url(#{p}-shieldClip)">
        <circle cx="240" cy="810" r="300" fill="url(#{p}-redGlow)"/>
      </g>
      <path d="{shield}" fill="none" stroke="#FFFFFF" stroke-opacity=".26" stroke-width="5" stroke-linejoin="round"/>
      <path d="M236,192 L818,156" stroke="#FFFFFF" stroke-opacity=".45" stroke-width="4" stroke-linecap="round"/>
      <g filter="url(#{p}-fgDrop)">
        <g fill="url(#{p}-red)">{''.join(stripes)}</g>
        {brows_white}
        {eyes_red}
        {nose_chev}
      </g>
    </svg>'''
    # clean monochrome: shield outline omitted, use bold tiger emblem (stripes + brows + chevron) solid dark
    mono = f'''<g fill="#1A1E28">{''.join(s.replace('transform="rotate(26 ', 'transform="rotate(26 ') for s in stripes)}<path d="M266,452 L468,510 L452,548 L256,494 Z"/><path d="M758,452 L556,510 L572,548 L768,494 Z"/><path d="M448,622 L512,658 L576,622 L558,664 L512,692 L466,664 Z"/></g>'''
    # For mono, stripes rects had default fill from group; ensure no nested override issues
    return svg, (mono, "220 240 580 500")


# ---------- F: Titanium dart silhouette + italic J with race-track cut ----------
def concept_f():
    p = "sf"
    # Forward-leaning skewed polygon badge (not a rounded rectangle): slanted top edge, angled cut corners
    dart = "M286,196 L856,182 C888,181 904,206 890,234 L728,816 C720,840 700,850 674,848 L176,820 C148,818 134,796 144,768 L256,226 C262,206 272,196 286,196 Z"
    j_path = "M612,326 V576 C612,674 552,734 470,734 C398,734 354,698 348,636"
    svg = f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="1024" height="1024">
      {common_defs(p)}
      <defs>
        <mask id="{p}-jcut" maskUnits="userSpaceOnUse" x="0" y="0" width="1024" height="1024">
          <rect width="1024" height="1024" fill="black"/>
          <path d="{j_path}" fill="none" stroke="white" stroke-width="102" stroke-linecap="round"/>
          <rect x="490" y="426" width="220" height="22" transform="rotate(-18 600 437)" fill="black"/>
        </mask>
      </defs>
      <g filter="url(#{p}-shadow)">
        <path d="{dart}" fill="url(#{p}-titanium)" stroke-linejoin="round"/>
        <path d="{dart}" fill="none" stroke="#FFFFFF" stroke-width="8" stroke-opacity=".95" stroke-linejoin="round"/>
        <path d="{dart}" fill="none" stroke="#AAB5C6" stroke-width="5" stroke-opacity=".85" stroke-linejoin="round"/>
      </g>
      <g filter="url(#{p}-fgDrop)" transform="rotate(9 512 530)">
        <rect x="260" y="270" width="460" height="520" fill="url(#{p}-red)" mask="url(#{p}-jcut)"/>
      </g>
    </svg>'''
    mono = f'''<defs><mask id="sf-monocut" maskUnits="userSpaceOnUse" x="0" y="0" width="1024" height="1024"><rect width="1024" height="1024" fill="black"/><path d="{j_path}" fill="none" stroke="white" stroke-width="102" stroke-linecap="round"/><rect x="490" y="426" width="220" height="22" transform="rotate(-18 600 437)" fill="black"/></mask></defs><g transform="rotate(9 512 530)"><rect x="260" y="270" width="460" height="520" fill="#1A1E28" mask="url(#sf-monocut)"/></g>'''
    return svg, (mono, "270 275 450 500")


items = [
    ("d", "方案 D · 三爪斜刃", "纯异形剪影 · 无底板", "三道前冲上升的速度爪刃，没有外框底板（最贴近小米无界直出观感）。圆润度仅保留刀刃微倒角，像猛兽抓痕更像运动速度标。", concept_d),
    ("e", "方案 E · 曜石战虎", "斜切六边形 · 凌厉虎眼纹章", "曜石碳黑斜切盾片底，内部是下压的锐利虎眉虎眼与三道虎纹尖刃，竞技队徽气质、硬朗冷峻，去掉了全部圆眼萌感。", concept_e),
    ("f", "方案 F · 极速 J 镖", "前倾飞镖形 · 粗斜体 J", "非对称前倾飞镖轮廓配钛白冷灰金属质感，内嵌 11° 前倾粗斜体 J 和赛道切口，现代运动品牌感、辨识直接。", concept_f),
]

built = []
for i, (key, title, sub, desc, fn) in enumerate(items):
    svg, (mono_markup, mono_vb) = fn()
    with open(os.path.join(ROOT, "masters", f"sport-{key}.svg"), "w", encoding="utf-8") as f:
        f.write(svg)
    mono_inline = f'<svg viewBox="{mono_vb}" xmlns="http://www.w3.org/2000/svg" style="width:46px;height:46px">{mono_markup}</svg>'
    # For D & F adaptive circle crop, show raw full 1024 scaled 1.0 (symbols designed inside 66% safe area)
    built.append((key, title, sub, desc, svg, svg, mono_inline))

for i, (key, title, sub, desc, svg, inline_svg, mono_inline) in enumerate(built):
    html_path = os.path.join(ROOT, "masters", f"render-{key}.html")
    with open(html_path, "w", encoding="utf-8") as f:
        f.write(f'<!doctype html><html><head><meta charset="utf-8"><style>html,body{{margin:0;padding:0;background:transparent;overflow:hidden;width:1024px;height:1024px}}svg{{display:block;width:1024px;height:1024px}}</style></head><body>{svg}</body></html>')
    out_png = f"{ROOT_F}/masters/sport-{key}.png"
    prof = f"C:/Users/scrip/AppData/Local/Temp/edge_sport_{key}_{int(time.time()*1000)}"
    cmd = [EDGE, "--headless", "--disable-gpu", "--hide-scrollbars", "--no-sandbox", f"--user-data-dir={prof}", "--default-background-color=00000000", "--force-device-scale-factor=1", "--window-size=1024,1024", f"--screenshot={out_png}", "file:///" + html_path.replace("\\", "/")]
    subprocess.run(cmd, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=50)

cards_html = ""
for key, title, sub, desc, svg, inline_svg, mono_inline in built:
    ladder = "".join(f'<div class="lad-item"><div class="lad-box" style="width:{s}px;height:{s}px">{inline_svg}</div><span>{s}px</span></div>' for s in [96, 64, 48, 36, 28])
    cards_html += f"""
    <section class="card" id="card-{key}">
      <div class="card-head">
        <div class="big-icon">{inline_svg}</div>
        <div>
          <h2>{title}</h2>
          <div class="sub">{sub}</div>
          <p class="desc">{desc}</p>
          <label class="pick-btn"><input type="radio" name="logo-pick" value="{key}" onclick="selectLogo('{key}')"> 选定为 App 图标</label>
        </div>
      </div>
      <div class="size-ladder">{ladder}</div>
      <div class="mask-row">
        <div class="mask-item"><div class="free-box">{inline_svg}</div><span>无界直出（原始异形）</span></div>
        <div class="mask-item"><div class="circle-box">{inline_svg}</div><span>圆形 Adaptive 遮罩参考</span></div>
        <div class="mask-item"><div class="mono-box">{mono_inline}</div><span>Android 单色剪影</span></div>
      </div>
    </section>"""

page = f"""<!doctype html>
<html lang="zh-CN"><head><meta charset="utf-8"><title>虎JRs 运动现代风 Logo 候选</title>
<style>
  * {{ box-sizing: border-box; }}
  body {{ margin: 0; padding: 24px; font-family: -apple-system, "PingFang SC", "Microsoft YaHei", sans-serif; background: #EFF2F6; color: #141824; }}
  .top {{ max-width: 1280px; margin: 0 auto 18px; }}
  .top h1 {{ margin: 0 0 6px; font-size: 26px; letter-spacing: -0.4px; }}
  .top p {{ margin: 0; color: #5B6270; font-size: 14px; line-height: 1.6; }}
  .grid {{ max-width: 1280px; margin: 0 auto; display: grid; grid-template-columns: repeat(3, 1fr); gap: 20px; }}
  .card {{ background: #FFFFFF; border-radius: 24px; padding: 20px; border: 2px solid transparent; box-shadow: 0 10px 30px rgba(25,35,65,.06); transition: border-color .2s; }}
  .card.selected {{ border-color: #F04444; }}
  .card-head {{ display: flex; gap: 14px; align-items: center; }}
  .big-icon {{ width: 122px; height: 122px; flex-shrink: 0; }}
  .big-icon svg {{ width: 100%; height: 100%; display: block; }}
  .card h2 {{ margin: 0 0 4px; font-size: 19px; }}
  .sub {{ font-size: 12.5px; font-weight: 700; color: #F04444; margin-bottom: 6px; }}
  .desc {{ font-size: 12px; line-height: 1.55; color: #5B6270; margin: 0 0 10px; }}
  .pick-btn {{ display: inline-flex; align-items: center; gap: 6px; font-size: 12px; font-weight: 600; color: #141824; cursor: pointer; background: #F4F6F9; padding: 6px 10px; border-radius: 10px; }}
  .pick-btn input {{ accent-color: #F04444; margin: 0; }}
  .size-ladder {{ display: flex; align-items: flex-end; justify-content: space-around; margin: 18px 0 14px; padding: 12px 6px 8px; border-radius: 16px; background: #F7F9FC; }}
  .lad-item {{ display: flex; flex-direction: column; align-items: center; gap: 5px; font-size: 11px; color: #7B828E; }}
  .lad-box svg {{ width: 100%; height: 100%; display: block; }}
  .mask-row {{ display: flex; justify-content: space-around; text-align: center; font-size: 11px; color: #6E7682; }}
  .mask-item {{ display: flex; flex-direction: column; align-items: center; gap: 7px; }}
  .free-box, .circle-box, .mono-box {{ width: 68px; height: 68px; position: relative; display: grid; place-items: center; }}
  .free-box svg {{ width: 100%; height: 100%; display: block; }}
  .circle-box {{ border-radius: 50%; overflow: hidden; background: #E6EAF1; }}
  .circle-box svg {{ width: 100%; height: 100%; display: block; }}
  .mono-box {{ border-radius: 18px; background: #E7E9EE; }}
  .mock-section {{ max-width: 1280px; margin: 20px auto 0; background: #fff; border-radius: 24px; padding: 20px 24px; box-shadow: 0 10px 30px rgba(25,35,65,.06); }}
  .mock-section h3 {{ margin: 0 0 6px; font-size: 15px; }}
  .mock-section p {{ margin: 0 0 14px; font-size: 12px; color: #6E7682; }}
  .wallpapers {{ display: grid; grid-template-columns: 1fr 1fr; gap: 20px; }}
  .wp {{ height: 224px; border-radius: 24px; position: relative; overflow: hidden; display: flex; align-items: flex-start; padding-top: 28px; justify-content: center; gap: 42px; }}
  .wp-light {{ background: linear-gradient(150deg, #E8EEF8, #F9F1EC 55%, #E4ECF6); border: 1px solid #E2E6EE; }}
  .wp-dark {{ background: radial-gradient(circle at 30% 20%, #26344C, #111418 70%); }}
  .home-app {{ display: flex; flex-direction: column; align-items: center; gap: 9px; font-size: 12px; position: relative; width: 68px; }}
  .wp-light .home-app {{ color: #1A1E28; }}
  .wp-dark .home-app {{ color: #E8ECF4; }}
  .home-app svg {{ width: 66px; height: 66px; display: block; }}
  .dock-pill {{ width: 72%; height: 62px; background: rgba(255,255,255,.36); border-radius: 28px; position: absolute; bottom: 14px; left: 14%; right: 14%; }}
  .dock-row {{ position: absolute; bottom: 24px; left: 0; right: 0; display: flex; justify-content: center; gap: 26px; }}
  .fake-ic {{ width: 40px; height: 40px; border-radius: 20px; background: linear-gradient(135deg,#8FA7C8,#58749E); opacity: .55; }}
  .fake-ic:nth-child(2) {{ background: linear-gradient(135deg,#7BD88F,#2E9E5B); border-radius: 10px; }}
  .fake-ic:nth-child(3) {{ width: 40px; background: linear-gradient(135deg,#F7B733,#FC4A1A); transform: rotate(45deg); border-radius: 8px; }}
  .fake-ic:nth-child(4) {{ background: linear-gradient(135deg,#A29BFE,#5A4FCF); border-radius: 12px; }}
</style></head>
<body>
  <div class="top">
    <h1>虎JRs · 运动现代 × 小米无界异形风格 Logo</h1>
    <p>参考小米「无界」的不规则异形轮廓（不统一套圆角矩形）与优雅几何比例，叠加体育品牌的速度、力量与锐利折线。上方展示无底板直出效果；底部同时模拟默认桌面遮罩场景供参考。</p>
  </div>
  <div class="grid">{cards_html}</div>
  <div class="mock-section">
    <h3>模拟手机桌面（按无界异形图标直接贴上壁纸的效果）</h3>
    <p>左侧浅壁纸 / 右侧深壁纸；注意方案 D 纯剪影在红珊瑚色阶下于浅色壁纸最醒目，深曜石方案 E 在深浅壁纸上对比都强。</p>
    <div class="wallpapers">
      <div class="wp wp-light">
        {''.join(f'<div class="home-app">{b[5]}<span>虎JRs</span></div>' for b in built)}
        <div class="dock-pill"></div>
        <div class="dock-row"><div class="fake-ic"></div><div class="fake-ic"></div><div class="fake-ic"></div><div class="fake-ic"></div></div>
      </div>
      <div class="wp wp-dark">
        {''.join(f'<div class="home-app">{b[5]}<span>虎JRs</span></div>' for b in built)}
        <div class="dock-pill" style="background:rgba(255,255,255,.10)"></div>
        <div class="dock-row"><div class="fake-ic"></div><div class="fake-ic"></div><div class="fake-ic"></div><div class="fake-ic"></div></div>
      </div>
    </div>
  </div>
<script>
function selectLogo(key) {{
  document.querySelectorAll('.card').forEach(c => c.classList.toggle('selected', c.id === 'card-' + key));
}}
</script>
</body></html>"""

with open(os.path.join(ROOT, "index.html"), "w", encoding="utf-8") as f:
    f.write(page)

sheet_png = f"{ROOT_F}/logo-sport-comparison.png"
prof = f"C:/Users/scrip/AppData/Local/Temp/edge_sport_sheet_{int(time.time()*1000)}"
cmd = [EDGE, "--headless", "--disable-gpu", "--hide-scrollbars", "--no-sandbox", f"--user-data-dir={prof}", "--force-device-scale-factor=1", "--window-size=1360,1060", f"--screenshot={sheet_png}", "file:///" + os.path.join(ROOT, "index.html").replace("\\", "/")]
subprocess.run(cmd, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=50)

for i in range(len(items)):
    rp = os.path.join(ROOT, "masters", f"render-{items[i][0]}.html")
    if os.path.exists(rp):
        os.remove(rp)
print("Sport logos generated OK")
