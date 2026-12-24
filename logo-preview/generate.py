import math, os, subprocess, io

ROOT = r"C:\3.Personal\huJrs\logo-preview"
os.makedirs(os.path.join(ROOT, "masters"), exist_ok=True)
EDGE = r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"


def superellipse_path(cx, cy, hw, hh, n=4.6, steps=180):
    pts = []
    for i in range(steps):
        t = 2 * math.pi * i / steps
        ct, st = math.cos(t), math.sin(t)
        x = cx + hw * (1 if ct >= 0 else -1) * (abs(ct) ** (2.0 / n))
        y = cy + hh * (1 if st >= 0 else -1) * (abs(st) ** (2.0 / n))
        pts.append(f"{x:.1f},{y:.1f}")
    return "M" + " L".join(pts) + " Z"


SQ_PATH = superellipse_path(512, 512, 512, 512, 4.6)
TILE_SQ = superellipse_path(512, 512, 318, 318, 4.6)


def bg_elements(p):
    return f'''
      <rect x="-20" y="-20" width="1064" height="1064" fill="url(#{p}-bg)"/>
      <circle cx="230" cy="820" r="360" fill="url(#{p}-amber)"/>
      <circle cx="880" cy="210" r="340" fill="url(#{p}-crimson)"/>
      <ellipse cx="380" cy="140" rx="480" ry="220" fill="#FFFFFF" opacity=".18" filter="url(#{p}-blur40)"/>
    '''


def defs(p, clip_id, clip_shape_svg):
    return f'''
    <defs>
      <linearGradient id="{p}-bg" x1="0" y1="0" x2="1" y2="1">
        <stop offset="0%" stop-color="#FF6B5B"/>
        <stop offset="48%" stop-color="#F04444"/>
        <stop offset="100%" stop-color="#D42828"/>
      </linearGradient>
      <radialGradient id="{p}-amber" cx="50%" cy="50%" r="50%">
        <stop offset="0%" stop-color="#FFAD3B" stop-opacity=".85"/>
        <stop offset="100%" stop-color="#FFAD3B" stop-opacity="0"/>
      </radialGradient>
      <radialGradient id="{p}-crimson" cx="50%" cy="50%" r="50%">
        <stop offset="0%" stop-color="#B5122E" stop-opacity=".75"/>
        <stop offset="100%" stop-color="#B5122E" stop-opacity="0"/>
      </radialGradient>
      <linearGradient id="{p}-tileTint" x1="0" y1="0" x2="1" y2="1">
        <stop offset="0%" stop-color="#FFFFFF" stop-opacity=".36"/>
        <stop offset="55%" stop-color="#FFFFFF" stop-opacity=".16"/>
        <stop offset="100%" stop-color="#FFFFFF" stop-opacity=".24"/>
      </linearGradient>
      <linearGradient id="{p}-rim" x1="0" y1="0" x2="0.8" y2="1">
        <stop offset="0%" stop-color="#FFFFFF" stop-opacity=".95"/>
        <stop offset="45%" stop-color="#FFFFFF" stop-opacity=".30"/>
        <stop offset="100%" stop-color="#8C1212" stop-opacity=".28"/>
      </linearGradient>
      <linearGradient id="{p}-fg" x1="0" y1="0" x2="0" y2="1">
        <stop offset="0%" stop-color="#FFFFFF"/>
        <stop offset="100%" stop-color="#F4F5FA"/>
      </linearGradient>
      <filter id="{p}-blur40" x="-40%" y="-40%" width="180%" height="180%"><feGaussianBlur stdDeviation="40"/></filter>
      <filter id="{p}-lensBlur" x="-30%" y="-30%" width="160%" height="160%"><feGaussianBlur stdDeviation="18"/></filter>
      <filter id="{p}-fgShadow" x="-30%" y="-30%" width="160%" height="170%">
        <feDropShadow dx="0" dy="16" stdDeviation="20" flood-color="#7A0B0B" flood-opacity=".26"/>
      </filter>
      <clipPath id="{p}-outerClip"><path d="{SQ_PATH}"/></clipPath>
      <clipPath id="{p}-{clip_id}">{clip_shape_svg}</clipPath>
    </defs>
    '''


def glass_tile_overlay(p, clip_id, border_d):
    return f'''
      <g clip-path="url(#{p}-{clip_id})">
        <g transform="translate(512 512) scale(1.13) translate(-512 -512)" filter="url(#{p}-lensBlur)">
          {bg_elements(p)}
        </g>
        <rect x="120" y="120" width="784" height="784" fill="url(#{p}-tileTint)"/>
        <ellipse cx="430" cy="250" rx="290" ry="105" fill="#FFFFFF" opacity=".18" filter="url(#{p}-blur40)"/>
      </g>
      <path d="{border_d}" fill="none" stroke="url(#{p}-rim)" stroke-width="5"/>
      <path d="{border_d}" fill="none" stroke="#FFFFFF" stroke-opacity=".35" stroke-width="1.5"/>
    '''


def outer_shell(p, clip_inner_svg, clip_id, border_d, fg_inner_svg):
    return f'''<g clip-path="url(#{p}-outerClip)">
      {bg_elements(p)}
      {glass_tile_overlay(p, clip_id, border_d)}
      <g filter="url(#{p}-fgShadow)" fill="url(#{p}-fg)">{fg_inner_svg}</g>
      <path d="{SQ_PATH}" fill="none" stroke="#FFFFFF" stroke-opacity=".45" stroke-width="3"/>
    </g>'''


def concept_a():
    p = "ca"
    clip_id = "tileClip"
    clip_svg = f'<path d="{TILE_SQ}"/>'
    # Geometric tiger head silhouette via union of head dome & ears, with negative-space mask
    head_body = "M512,352 C404,352 314,378 274,428 C246,464 254,562 286,632 C326,716 424,776 512,790 C600,776 698,716 738,632 C770,562 778,464 750,428 C710,378 620,352 512,352 Z"
    ear_l = "M270,250 C312,236 386,272 404,322 C418,362 390,404 344,410 C296,416 256,392 252,346 C248,302 244,260 270,250 Z"
    ear_r = "M754,250 C712,236 638,272 620,322 C606,362 634,404 680,410 C728,416 768,392 772,346 C776,302 780,260 754,250 Z"
    mask_cuts = f'''
      <rect x="496" y="386" width="32" height="96" rx="16" fill="black"/>
      <g transform="rotate(20 414 428)"><rect x="398" y="392" width="32" height="78" rx="16" fill="black"/></g>
      <g transform="rotate(-20 610 428)"><rect x="594" y="392" width="32" height="78" rx="16" fill="black"/></g>
      <path d="M340,508 L442,522 L434,552 L334,536 Z" fill="black"/>
      <path d="M684,508 L582,522 L590,552 L690,536 Z" fill="black"/>
      <path d="M480,576 Q512,566 544,576 Q548,598 512,618 Q476,598 480,576 Z" fill="black"/>
      <path d="M294,594 L362,612" stroke="black" stroke-width="22" stroke-linecap="round"/>
      <path d="M304,636 L366,646" stroke="black" stroke-width="20" stroke-linecap="round"/>
      <path d="M730,594 L662,612" stroke="black" stroke-width="22" stroke-linecap="round"/>
      <path d="M720,636 L658,646" stroke="black" stroke-width="20" stroke-linecap="round"/>
      <path d="M478,650 Q512,672 546,650" fill="none" stroke="black" stroke-width="18" stroke-linecap="round"/>
      <path d="M336,302 Q366,316 350,346 Q322,338 336,302 Z" fill="black"/>
      <path d="M688,302 Q658,316 674,346 Q702,338 688,302 Z" fill="black"/>
    '''
    fg = f'''
      <defs>
        <mask id="{p}-tigermask" maskUnits="userSpaceOnUse" x="0" y="0" width="1024" height="1024">
          <rect width="1024" height="1024" fill="black"/>
          <path d="{head_body}" fill="white"/>
          <path d="{ear_l}" fill="white"/>
          <path d="{ear_r}" fill="white"/>
          {mask_cuts}
        </mask>
      </defs>
      <rect x="200" y="200" width="624" height="640" fill="url(#{p}-fg)" mask="url(#{p}-tigermask)"/>
    '''
    svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="1024" height="1024">{defs(p, clip_id, clip_svg)}{outer_shell(p, clip_svg, clip_id, TILE_SQ, fg)}</svg>'
    mono_fg = f'<rect x="200" y="200" width="624" height="640" fill="#1A1E28" mask="url(#{p}-monotigermask)"/>'
    mono_defs = f'''<defs><mask id="{p}-monotigermask" maskUnits="userSpaceOnUse" x="0" y="0" width="1024" height="1024"><rect width="1024" height="1024" fill="black"/><path d="{head_body}" fill="white"/><path d="{ear_l}" fill="white"/><path d="{ear_r}" fill="white"/>{mask_cuts}</mask></defs>'''
    return svg, (mono_defs + mono_fg, "220 220 600 600")


def concept_b():
    p = "cb"
    bubble_d = "M336,186 H688 C792,186 854,248 854,352 V596 C854,700 792,760 688,760 H446 C414,760 392,772 354,798 L286,844 C264,858 246,844 252,822 L266,758 C198,734 170,674 170,596 V352 C170,248 232,186 336,186 Z"
    clip_id = "bubbleClip"
    clip_svg = f'<path d="{bubble_d}"/>'
    paw = f'''
      <g transform="translate(0 20)">
        <ellipse cx="366" cy="466" rx="36" ry="48" transform="rotate(-25 366 466)"/>
        <ellipse cx="454" cy="402" rx="36" ry="50" transform="rotate(-9 454 402)"/>
        <ellipse cx="570" cy="402" rx="36" ry="50" transform="rotate(9 570 402)"/>
        <ellipse cx="658" cy="466" rx="36" ry="48" transform="rotate(25 658 466)"/>
        <path d="M512,512 C442,512 398,562 406,612 C414,662 458,674 512,664 C566,674 610,662 618,612 C626,562 582,512 512,512 Z"/>
      </g>
    '''
    svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="1024" height="1024">{defs(p, clip_id, clip_svg)}{outer_shell(p, clip_svg, clip_id, bubble_d, paw)}</svg>'
    mono_paw = paw.replace('transform="translate(0 20)"', 'transform="translate(-40 -4)"')
    return svg, (paw, "240 260 540 540")


def concept_c():
    p = "cc"
    clip_id = "tileClip"
    clip_svg = f'<path d="{TILE_SQ}"/>'
    j_path = "M648,350 V590 C648,692 582,752 488,752 C408,752 352,710 344,636"
    notches = '''
      <rect x="584" y="368" width="64" height="15" rx="7.5" transform="rotate(-28 616 375)" fill="black"/>
      <rect x="584" y="408" width="64" height="15" rx="7.5" transform="rotate(-28 616 415)" fill="black"/>
      <rect x="584" y="448" width="64" height="15" rx="7.5" transform="rotate(-28 616 455)" fill="black"/>
    '''
    fg = f'''
      <defs>
        <mask id="{p}-jmask" maskUnits="userSpaceOnUse" x="0" y="0" width="1024" height="1024">
          <rect width="1024" height="1024" fill="black"/>
          <path d="{j_path}" fill="none" stroke="white" stroke-width="96" stroke-linecap="round"/>
          {notches}
        </mask>
      </defs>
      <rect x="260" y="300" width="460" height="510" fill="url(#{p}-fg)" mask="url(#{p}-jmask)"/>
    '''
    mono = f'''<defs><mask id="{p}-jmask2" maskUnits="userSpaceOnUse" x="0" y="0" width="1024" height="1024"><rect width="1024" height="1024" fill="black"/><path d="{j_path}" fill="none" stroke="white" stroke-width="96" stroke-linecap="round"/>{notches.replace('fill="black"', 'fill="black"')}</mask></defs><rect x="260" y="300" width="460" height="510" fill="#1A1E28" mask="url(#{p}-jmask2)"/>'''
    svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="1024" height="1024">{defs(p, clip_id, clip_svg)}{outer_shell(p, clip_svg, clip_id, TILE_SQ, fg)}</svg>'
    return svg, (mono, "270 290 450 500")


concepts = [
    ("a", "方案 A · 几何虎面", "几何虎头剪影 + 三道虎纹负形", "一眼读出“虎”，符号感最强。白色实形抗模糊背景，小尺寸下三道额头虎纹与眼角依然清晰。", concept_a, "tiger"),
    ("b", "方案 B · 气泡虎爪", "液态玻璃对话气泡 + 虎爪印", "最贴合社区定位：玻璃气泡代表 JRs 交流讨论，里面一枚圆润虎爪印点出虎扑血统，圆润亲和。", concept_b, "paw"),
    ("c", "方案 C · J 字爪痕", "字母 J 主形 + 虎爪抓痕咬边", "J 代表 JRs，三道斜向抓痕直接咬在 J 的左侧笔画上，笔画主体不断裂，一体感和辨识度更强。", concept_c, "j"),
]

built = []
for key, title, sub, desc, fn, mk in concepts:
    svg, (mono_markup, mono_vb) = fn()
    with open(os.path.join(ROOT, "masters", f"concept-{key}.svg"), "w", encoding="utf-8") as f:
        f.write(svg)
    mono_inline = f'<svg viewBox="{mono_vb}" xmlns="http://www.w3.org/2000/svg" style="width:44px;height:44px">{mono_markup}</svg>'
    built.append((key, title, sub, desc, svg, svg, mono_inline))

for i, (key, title, sub, desc, svg, inline_svg, mono_inline) in enumerate(built):
    html_path = os.path.join(ROOT, "masters", f"render-{key}.html")
    with open(html_path, "w", encoding="utf-8") as f:
        f.write(f'<!doctype html><html><head><meta charset="utf-8"><style>html,body{{margin:0;padding:0;background:transparent;overflow:hidden;width:1024px;height:1024px}}svg{{display:block;width:1024px;height:1024px}}</style></head><body>{svg}</body></html>')
    out_png = os.path.join(ROOT, "masters", f"concept-{key}.png")
    cmd = [EDGE, "--headless", "--disable-gpu", "--hide-scrollbars", "--no-sandbox", f"--user-data-dir=C:/Users/scrip/AppData/Local/Temp/edge-lg-{key}-{i}", "--default-background-color=00000000", "--force-device-scale-factor=1", "--window-size=1024,1024", f"--screenshot={out_png}", "file:///" + html_path.replace("\\", "/")]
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
        <div class="mask-item"><div class="sq-box">{inline_svg}</div><span>圆角方形遮罩</span></div>
        <div class="mask-item"><div class="circle-box">{inline_svg}</div><span>圆形遮罩 (66%)</span></div>
        <div class="mask-item"><div class="mono-box">{mono_inline}</div><span>Android 单色图标</span></div>
      </div>
    </section>"""

page = f"""<!doctype html>
<html lang="zh-CN"><head><meta charset="utf-8"><title>虎JRs Logo 设计候选对比</title>
<style>
  * {{ box-sizing: border-box; }}
  body {{ margin: 0; padding: 24px; font-family: -apple-system, "PingFang SC", "Microsoft YaHei", sans-serif; background: #F2F4F8; color: #141824; }}
  .top {{ max-width: 1280px; margin: 0 auto 18px; }}
  .top h1 {{ margin: 0 0 6px; font-size: 26px; letter-spacing: -0.4px; }}
  .top p {{ margin: 0; color: #5B6270; font-size: 14px; }}
  .grid {{ max-width: 1280px; margin: 0 auto; display: grid; grid-template-columns: repeat(3, 1fr); gap: 20px; }}
  .card {{ background: #FFFFFF; border-radius: 26px; padding: 20px; border: 2px solid transparent; box-shadow: 0 10px 30px rgba(25,35,65,.06); transition: border-color .2s; }}
  .card.selected {{ border-color: #F04444; }}
  .card-head {{ display: flex; gap: 16px; align-items: flex-start; }}
  .big-icon {{ width: 132px; height: 132px; flex-shrink: 0; filter: drop-shadow(0 14px 24px rgba(210,40,40,.22)); }}
  .big-icon svg {{ width: 100%; height: 100%; display: block; }}
  .card h2 {{ margin: 2px 0 5px; font-size: 19px; }}
  .sub {{ font-size: 13px; font-weight: 600; color: #F04444; margin-bottom: 7px; }}
  .desc {{ font-size: 12.5px; line-height: 1.6; color: #5B6270; margin: 0 0 12px; }}
  .pick-btn {{ display: inline-flex; align-items: center; gap: 6px; font-size: 12.5px; font-weight: 600; color: #141824; cursor: pointer; background: #F4F6F9; padding: 7px 11px; border-radius: 11px; }}
  .pick-btn input {{ accent-color: #F04444; margin: 0; }}
  .size-ladder {{ display: flex; align-items: flex-end; justify-content: space-around; margin: 20px 0 16px; padding: 14px 8px 10px; border-radius: 18px; background: #F7F9FC; }}
  .lad-item {{ display: flex; flex-direction: column; align-items: center; gap: 6px; font-size: 11px; color: #7B828E; }}
  .lad-box svg {{ width: 100%; height: 100%; display: block; }}
  .mask-row {{ display: flex; justify-content: space-around; text-align: center; font-size: 11.5px; color: #6E7682; }}
  .mask-item {{ display: flex; flex-direction: column; align-items: center; gap: 8px; }}
  .sq-box, .circle-box, .mono-box {{ width: 68px; height: 68px; position: relative; overflow: hidden; display: grid; place-items: center; }}
  .sq-box {{ border-radius: 17px; }}
  .circle-box {{ border-radius: 50%; }}
  .sq-box svg, .circle-box svg {{ width: 100%; height: 100%; display: block; }}
  .mono-box {{ border-radius: 50%; background: #E7E9EE; }}
  .mono-box svg {{ fill: #1A1E28; }}
  .mono-box svg path[fill="#1A1E28"], .mono-box svg rect[fill="#1A1E28"] {{ fill: #1A1E28; }}
  .mock-section {{ max-width: 1280px; margin: 20px auto 0; background: #fff; border-radius: 26px; padding: 20px 24px; box-shadow: 0 10px 30px rgba(25,35,65,.06); }}
  .mock-section h3 {{ margin: 0 0 14px; font-size: 15px; }}
  .wallpapers {{ display: grid; grid-template-columns: 1fr 1fr; gap: 20px; }}
  .wp {{ height: 220px; border-radius: 24px; position: relative; overflow: hidden; display: flex; align-items: flex-start; padding-top: 30px; justify-content: center; gap: 34px; }}
  .wp-light {{ background: linear-gradient(150deg, #E8EEF8, #F9F1EC 55%, #E4ECF6); border: 1px solid #E2E6EE; }}
  .wp-dark {{ background: radial-gradient(circle at 30% 20%, #26344C, #111418 70%); }}
  .home-app {{ display: flex; flex-direction: column; align-items: center; gap: 8px; font-size: 12px; position: relative; width: 64px; }}
  .wp-light .home-app {{ color: #1A1E28; }}
  .wp-dark .home-app {{ color: #E8ECF4; }}
  .home-app svg {{ width: 60px; height: 60px; display: block; filter: drop-shadow(0 4px 8px rgba(0,0,0,.2)); }}
  .dock-pill {{ width: 68%; height: 66px; background: rgba(255,255,255,.38); border-radius: 28px; position: absolute; bottom: 14px; left: 16%; right: 16%; }}
  .dock-row {{ position: absolute; bottom: 25px; left: 0; right: 0; display: flex; justify-content: center; gap: 26px; }}
  .fake-ic {{ width: 44px; height: 44px; border-radius: 12px; background: linear-gradient(135deg,#8FA7C8,#58749E); opacity: .6; }}
  .fake-ic:nth-child(2) {{ background: linear-gradient(135deg,#7BD88F,#2E9E5B); }}
  .fake-ic:nth-child(4) {{ background: linear-gradient(135deg,#A29BFE,#5A4FCF); }}
</style></head>
<body>
  <div class="top">
    <h1>虎JRs · 液态玻璃 Logo 三方案</h1>
    <p>多层液态玻璃结构（珊瑚玻璃渐变底 + 中层模糊折射透镜 + 顶层高光实形符号）。可在交互页面勾选偏好。</p>
  </div>
  <div class="grid">{cards_html}</div>
  <div class="mock-section">
    <h3>模拟手机桌面效果（三枚并排仅作对比，正式只选一个）</h3>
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

sheet_png = os.path.join(ROOT, "logo-comparison.png")
cmd = [EDGE, "--headless", "--disable-gpu", "--hide-scrollbars", "--no-sandbox", "--user-data-dir=C:/Users/scrip/AppData/Local/Temp/edge_lg_sheet_fresh", "--force-device-scale-factor=1", "--window-size=1360,1060", f"--screenshot={sheet_png}", "file:///" + os.path.join(ROOT, "index.html").replace("\\", "/")]
subprocess.run(cmd, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=50)
print("Generated masters & preview sheet OK")
