import os, subprocess, time, math

ROOT = r"C:\3.Personal\huJrs\logo-preview\sports9"
ROOT_F = ROOT.replace("\\", "/")
os.makedirs(os.path.join(ROOT, "masters"), exist_ok=True)
CHROME = r"C:\Program Files\Google\Chrome\Application\chrome.exe"


def defs(p):
    return f'''
    <defs>
      <linearGradient id="{p}-red" x1="0.15" y1="0" x2="0.85" y2="1">
        <stop offset="0%" stop-color="#FF744D"/>
        <stop offset="50%" stop-color="#F04436"/>
        <stop offset="100%" stop-color="#D21D26"/>
      </linearGradient>
      <radialGradient id="{p}-ball" cx="0.32" cy="0.26" r="0.8">
        <stop offset="0%" stop-color="#FF8C5C"/>
        <stop offset="45%" stop-color="#F64832"/>
        <stop offset="100%" stop-color="#C71B22"/>
      </radialGradient>
      <linearGradient id="{p}-dark" x1="0.1" y1="0" x2="0.9" y2="1">
        <stop offset="0%" stop-color="#313845"/>
        <stop offset="50%" stop-color="#1A1E26"/>
        <stop offset="100%" stop-color="#0E1117"/>
      </linearGradient>
      <linearGradient id="{p}-turf" x1="0" y1="0" x2="1" y2="1">
        <stop offset="0%" stop-color="#2BB97E"/>
        <stop offset="55%" stop-color="#138C5D"/>
        <stop offset="100%" stop-color="#0A5D3F"/>
      </linearGradient>
      <linearGradient id="{p}-gold" x1="0" y1="0" x2="1" y2="1">
        <stop offset="0%" stop-color="#FFE7A3"/>
        <stop offset="55%" stop-color="#EEB85A"/>
        <stop offset="100%" stop-color="#C98A29"/>
      </linearGradient>
      <linearGradient id="{p}-sheen" x1="0" y1="0" x2="1" y2="1">
        <stop offset="0%" stop-color="#FFFFFF" stop-opacity=".42"/>
        <stop offset="45%" stop-color="#FFFFFF" stop-opacity=".06"/>
        <stop offset="100%" stop-color="#000000" stop-opacity=".10"/>
      </linearGradient>
      <filter id="{p}-shadow" x="-30%" y="-30%" width="160%" height="175%">
        <feDropShadow dx="0" dy="22" stdDeviation="24" flood-color="#0B1020" flood-opacity=".24"/>
      </filter>
    </defs>
    '''


def build_s1(p):
    # 熔岩篮球：动感倾斜球体与经典八瓣球缝
    s = f'''
      <g filter="url(#{p}-shadow)">
        <g transform="rotate(-17 512 516)">
          <circle cx="512" cy="516" r="308" fill="url(#{p}-ball)"/>
          <circle cx="512" cy="516" r="308" fill="url(#{p}-sheen)"/>
          <g fill="none" stroke="#3B0D12" stroke-width="23" stroke-linecap="round" opacity=".92">
            <path d="M512,208 V824"/>
            <path d="M204,516 H820"/>
            <path d="M260,339 Q378,516 260,693"/>
            <path d="M764,339 Q646,516 764,693"/>
          </g>
          <circle cx="512" cy="516" r="307" fill="none" stroke="#FFFFFF" stroke-opacity=".35" stroke-width="4"/>
          <ellipse cx="388" cy="300" rx="118" ry="54" transform="rotate(-28 388 300)" fill="#FFFFFF" opacity=".22"/>
        </g>
      </g>'''
    return s, "S1 · 熔岩篮球", "篮球 · Hupu 基因", "斜倾篮球球体与经典球缝，珊瑚熔岩红渐变球面，纯圆形球体轮廓直接贴桌面。"


def build_s2(p):
    # 决胜交锋：对冲箭头 + 比分刃
    outer = "M268,182 L808,166 C838,165 856,188 848,216 L732,812 C725,838 704,852 676,850 L206,826 C178,824 164,802 170,776 L242,210 C245,192 254,182 268,182 Z"
    s = f'''
      <g filter="url(#{p}-shadow)">
        <path d="{outer}" fill="url(#{p}-dark)" stroke-linejoin="round"/>
        <path d="{outer}" fill="none" stroke="#FFFFFF" stroke-opacity=".20" stroke-width="4" stroke-linejoin="round"/>
      </g>
      <path d="M284,372 L414,510 L284,648 L244,608 L334,510 L244,412 Z" fill="#F5F7FB"/>
      <path d="M740,372 L610,510 L740,648 L780,608 L690,510 L780,412 Z" fill="url(#{p}-red)"/>
      <rect x="500" y="384" width="24" height="252" rx="6" transform="rotate(12 512 510)" fill="#FF4B3A"/>'''
    return s, "S2 · 决胜交锋", "赛事 · 主客对阵", "白红对冲箭头与比分竖刃，主客对抗一目了然；斜切曜石多边底，兼容所有球类与电竞。"


def build_s3(p):
    # 空心入网：珊瑚背板环 + 深色圆框篮网线条，自然异形组合
    board = "M224,196 L790,158 L822,488 L256,526 Z M286,254 L306,460 L752,430 L732,222 Z"
    net = '''
      <path d="M362,538 L440,770 L494,784 L550,780 L600,752 L666,510" fill="none" stroke="#1D222B" stroke-width="22" stroke-linecap="round" stroke-linejoin="round"/>
      <path d="M456,532 L494,784 M570,524 L550,780 M426,664 L620,646" fill="none" stroke="#1D222B" stroke-width="18" stroke-linecap="round"/>
    '''
    s = f'''
      <g filter="url(#{p}-shadow)">
        <path d="{board}" fill="url(#{p}-red)" fill-rule="evenodd" stroke-linejoin="round"/>
        <path d="M224,196 L790,158" stroke="#FFFFFF" stroke-opacity=".4" stroke-width="5" stroke-linecap="round"/>
        <rect x="330" y="512" width="372" height="28" rx="8" transform="rotate(-4 516 526)" fill="#1D222B"/>
        {net}
      </g>'''
    return s, "S3 · 空心入网", "篮球 · 篮架与网", "珊瑚背板框 + 曜石篮网线条组成的开放式异形符号，致敬 Hoop 本源，线性利落。"


def build_s4(p):
    # 绿茵中圈：草坪纹理与战术白线切角斜板
    poly = "M268,180 L834,152 L854,176 L788,836 L766,856 L204,884 L170,856 L238,206 Z"
    s = f'''
      <defs><clipPath id="{p}-turfClip"><path d="{poly}"/></clipPath></defs>
      <g filter="url(#{p}-shadow)">
        <path d="{poly}" fill="url(#{p}-turf)" stroke-linejoin="round"/>
        <g clip-path="url(#{p}-turfClip)" fill="#FFFFFF" opacity=".06">
          <path d="M120,140 L210,130 L150,920 L60,920 Z"/>
          <path d="M300,130 L390,120 L330,930 L240,930 Z"/>
          <path d="M480,120 L570,110 L510,940 L420,940 Z"/>
          <path d="M660,110 L750,100 L690,950 L600,950 Z"/>
        </g>
      </g>
      <path d="M292,238 L788,212 L736,794 L240,824 Z" fill="none" stroke="#FFFFFF" stroke-opacity=".86" stroke-width="12" stroke-linejoin="round"/>
      <path d="M266,531 L762,503" stroke="#FFFFFF" stroke-opacity=".86" stroke-width="12"/>
      <g transform="rotate(-4 514 517)">
        <ellipse cx="514" cy="517" rx="112" ry="104" fill="none" stroke="#FFFFFF" stroke-opacity=".9" stroke-width="12"/>
        <circle cx="514" cy="517" r="12" fill="#FFFFFF"/>
      </g>
      <path d="{poly}" fill="none" stroke="#FFFFFF" stroke-opacity=".22" stroke-width="3" stroke-linejoin="round"/>'''
    return s, "S4 · 绿茵中圈", "足球 · 草坪战术场", "斜切草坪绿多边形配修剪草纹、球场中圈与中线白线，足球迷一眼看懂的运动战术板。"


def build_s5(p):
    # 极速飞翼：三道嵌套前冲速度翼
    s = f'''
      <g filter="url(#{p}-shadow)" transform="rotate(-14 512 512)" fill="none" stroke-linecap="butt" stroke-linejoin="miter" stroke-miterlimit="8">
        <path d="M250,342 L470,512 L250,682" stroke="url(#{p}-red)" stroke-width="78"/>
        <path d="M362,280 L588,512 L362,744" stroke="url(#{p}-red)" stroke-width="78"/>
        <path d="M474,218 L706,512 L474,806" stroke="url(#{p}-red)" stroke-width="78"/>
      </g>
      <g transform="rotate(-14 512 512)" fill="none" stroke="#FFFFFF" stroke-opacity=".28" stroke-width="5" stroke-linecap="butt" stroke-linejoin="miter">
        <path d="M250,342 L470,512 L250,682"/>
        <path d="M362,280 L588,512 L362,744"/>
        <path d="M474,218 L706,512 L474,806"/>
      </g>'''
    return s, "S5 · 极速飞翼", "速度 · 冲刺推进", "三层向外扩张的前冲折翼，整体上扬 14°，代表冲刺、推进与体育竞技速度，纯翼形剪影。"


def build_s6(p):
    # 冠军切面奖杯：多切面金属几何杯
    s = f'''
      <g filter="url(#{p}-shadow)" stroke-linejoin="round">
        <path d="M322,238 L222,238 L232,382 L348,466 L362,420 L286,352 L280,288 L322,288 Z" fill="#C88B2C"/>
        <path d="M702,238 L802,238 L792,382 L676,466 L662,420 L738,352 L744,288 L702,288 Z" fill="#B57A22"/>
        <path d="M300,200 L434,200 L464,524 L374,524 Z" fill="#E8B353"/>
        <path d="M434,200 L590,200 L560,524 L464,524 Z" fill="#FFE8A6"/>
        <path d="M590,200 L724,200 L650,524 L560,524 Z" fill="#CB8C2B"/>
        <rect x="300" y="192" width="424" height="20" fill="#FFE9B0"/>
        <path d="M468,524 L556,524 L572,694 L452,694 Z" fill="#D89B38"/>
        <path d="M498,524 L526,524 L532,694 L492,694 Z" fill="#F4CA73"/>
        <path d="M356,700 L668,700 L704,802 L320,802 Z" fill="#222731"/>
        <path d="M356,700 L668,700" stroke="#F3C66C" stroke-width="12"/>
      </g>'''
    return s, "S6 · 冠军切面", "荣誉 · 夺冠奖杯", "硬折面几何奖杯配香槟金三切面明暗与深灰底座，棱角分明，表达竞技荣誉与冠军气质。"


def build_s7(p):
    # 绝杀抛物线：投篮/射门战术轨迹与落点篮球
    s = f'''
      <g filter="url(#{p}-shadow)">
        <path d="M226,770 C268,468 508,280 746,350" fill="none" stroke="url(#{p}-red)" stroke-width="74" stroke-linecap="round"/>
        <path d="M232,754 C276,472 508,292 736,356" fill="none" stroke="#FFFFFF" stroke-opacity=".34" stroke-width="10" stroke-linecap="round"/>
        <g stroke="#F04436" stroke-width="22" stroke-linecap="round">
          <path d="M206,636 L246,602"/>
          <path d="M262,694 L306,660"/>
        </g>
        <circle cx="760" cy="350" r="114" fill="url(#{p}-ball)"/>
        <g fill="none" stroke="#3B0D12" stroke-width="13" stroke-linecap="round">
          <path d="M760,236 V464"/>
          <path d="M646,350 H874"/>
          <path d="M670,272 Q724,350 670,428"/>
          <path d="M850,272 Q796,350 850,428"/>
        </g>
        <ellipse cx="724" cy="292" rx="40" ry="20" transform="rotate(-24 724 292)" fill="#FFFFFF" opacity=".3"/>
      </g>'''
    return s, "S7 · 绝杀弧线", "进球 · 投篮轨迹", "教练战术板上的进球抛物线连接末端篮球，自由曲线加圆球的动态异形，充满运动想象。"


def build_s8(p):
    # 瞄准靶环：十字刻度 + 同心靶环 + 命中球心
    s = f'''
      <g filter="url(#{p}-shadow)">
        <g stroke="#1E232D" stroke-width="34" stroke-linecap="round">
          <path d="M512,146 V232"/>
          <path d="M512,792 V878"/>
          <path d="M146,512 H232"/>
          <path d="M792,512 H878"/>
        </g>
        <circle cx="512" cy="512" r="246" fill="none" stroke="#1E232D" stroke-width="56"/>
        <circle cx="512" cy="512" r="166" fill="none" stroke="#1E232D" stroke-opacity=".35" stroke-width="16"/>
        <circle cx="512" cy="512" r="98" fill="url(#{p}-ball)"/>
        <ellipse cx="480" cy="478" rx="32" ry="18" transform="rotate(-25 480 478)" fill="#FFFFFF" opacity=".38"/>
        <rect x="508" y="500" width="40" height="18" rx="4" transform="rotate(-45 512 512)" fill="#FFFFFF" opacity=".0"/>
      </g>'''
    return s, "S8 · 精准命中", "竞技 · 准星目标", "现代十字准星双环切中珊瑚球心，象征投篮准星、射门角度与竞技精准度，十字刻度异形外轮廓。"


def build_s9(p):
    # 终点方格旗：正弦波形扭曲格纹旗 + 一角珊瑚强调格
    cols, rows = 4, 3
    def pt(u, v):
        x = 356 - 38 * v + 516 * u
        y = (224 * (1 - v) + 566 * v) + math.sin(u * math.pi * 1.45) * 42 * u + u * 52
        return x, y
    quads = ""
    for j in range(rows):
        for i in range(cols):
            p1 = pt(i / cols, j / rows)
            p2 = pt((i + 1) / cols, j / rows)
            p3 = pt((i + 1) / cols, (j + 1) / rows)
            p4 = pt(i / cols, (j + 1) / rows)
            if i == cols - 1 and j == rows - 1:
                fill = "#F04436"
            else:
                fill = "#1D222C" if (i + j) % 2 == 0 else "#F8FAFD"
            quads += f'<path d="M{p1[0]:.1f},{p1[1]:.1f} L{p2[0]:.1f},{p2[1]:.1f} L{p3[0]:.1f},{p3[1]:.1f} L{p4[0]:.1f},{p4[1]:.1f} Z" fill="{fill}" stroke="{fill}" stroke-width="1.5"/>'
    s = f'''
      <g filter="url(#{p}-shadow)">
        <path d="M250,838 L358,208" stroke="#1D222C" stroke-width="28" stroke-linecap="round"/>
        <circle cx="358" cy="202" r="18" fill="#F04436"/>
        {quads}
      </g>'''
    return s, "S9 · 终点方格旗", "竞速 · 冠军终点", "自然波浪起伏的黑白方格旗（非矩形轮廓），右下角一枚珊瑚红方格点睛，象征比赛结束与冲线夺冠。"


builders = [build_s1, build_s2, build_s3, build_s4, build_s5, build_s6, build_s7, build_s8, build_s9]
items = []
for idx, fn in enumerate(builders, start=1):
    p = f"s9_{idx}"
    inner = defs(p) + fn(p)[0]
    _, title, tag, desc = fn(p)
    full_svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024" width="1024" height="1024">{inner}</svg>'
    inline_svg = f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 1024 1024">{inner}</svg>'
    mono_svg = f'<svg viewBox="130 130 764 764" style="filter:brightness(0) opacity(.92)">{inner}</svg>'
    with open(os.path.join(ROOT, "masters", f"{idx}-master.svg"), "w", encoding="utf-8") as f:
        f.write(full_svg)
    items.append((idx, title, tag, desc, inner, inline_svg, mono_svg))


def run_chrome(html_path, out_png, w, h):
    url = "file:///" + html_path.replace("\\", "/")
    prof = f"C:/Users/scrip/AppData/Local/Temp/chrome_s9_{int(time.time()*1000000) % 1000000000}"
    cmd = [CHROME, "--headless", "--disable-gpu", "--hide-scrollbars", "--no-sandbox",
           f"--user-data-dir={prof}", "--default-background-color=00000000",
           f"--window-size={w},{h}", f"--screenshot={out_png}", url]
    subprocess.run(cmd, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=50)


for idx, title, tag, desc, inner, inline_svg, mono_svg in items:
    html_path = os.path.join(ROOT, "masters", f"render-{idx}.html")
    with open(html_path, "w", encoding="utf-8") as f:
        f.write(f'<!doctype html><html><head><meta charset="utf-8"><style>html,body{{margin:0;padding:0;background:transparent;overflow:hidden;width:1024px;height:1024px}}svg{{display:block;width:1024px;height:1024px}}</style></head><body><svg viewBox="0 0 1024 1024">{inner}</svg></body></html>')
    out_png = f"{ROOT_F}/masters/{idx}-master.png"
    run_chrome(html_path, out_png, 1024, 1024)
    os.remove(html_path)

# Clean 3x3 overview image for direct display
ov_cards = ""
for idx, title, tag, desc, inner, inline_svg, mono_svg in items:
    ov_cards += f"""
    <div class="ov-card">
      <div class="ov-icon-wrap"><div class="ov-icon">{inline_svg}</div></div>
      <div class="ov-meta">
        <div class="ov-title">{title}</div>
        <div class="ov-tag">{tag}</div>
      </div>
      <div class="ov-small"><div class="ov-s48">{inline_svg}</div><div class="ov-s32">{inline_svg}</div></div>
    </div>"""

ov_html = f"""<!doctype html><html><head><meta charset="utf-8"><style>
*{{box-sizing:border-box}}
body{{margin:0;padding:30px;width:1620px;background:#F1F4F8;font-family:-apple-system,'PingFang SC','Microsoft YaHei',sans-serif;color:#121620}}
.head{{display:flex;justify-content:space-between;align-items:flex-end;margin-bottom:20px;padding:0 6px}}
.head h1{{margin:0;font-size:28px;letter-spacing:-.4px}}
.head span{{font-size:14px;color:#6A7280}}
.grid{{display:grid;grid-template-columns:repeat(3,1fr);gap:18px}}
.ov-card{{background:#FFFFFF;border-radius:24px;padding:18px 22px;display:grid;grid-template-columns:210px 1fr;grid-template-rows:auto auto;align-items:center;box-shadow:0 8px 24px rgba(20,30,55,.06)}}
.ov-icon-wrap{{grid-row:1 / span 2;width:196px;height:196px;border-radius:26px;background:linear-gradient(145deg,#F5F7FB,#EAEDF3);display:grid;place-items:center;margin-right:18px}}
.ov-icon{{width:172px;height:172px}}
.ov-icon svg{{width:100%;height:100%;display:block}}
.ov-title{{font-size:23px;font-weight:700;letter-spacing:-.2px;margin-bottom:6px}}
.ov-tag{{font-size:14px;color:#F04436;font-weight:600}}
.ov-small{{display:flex;align-items:flex-end;gap:12px;margin-top:10px}}
.ov-s48{{width:48px;height:48px}} .ov-s32{{width:32px;height:32px}}
.ov-s48 svg,.ov-s32 svg{{width:100%;height:100%;display:block}}
</style></head><body>
<div class="head"><h1>虎JRs · 纯运动现代风 Logo 九方案</h1><span>无统一圆角矩形底板 · 小米无界异形轮廓思路 · 小图 48px / 32px 预览</span></div>
<div class="grid">{ov_cards}</div>
</body></html>"""

ov_path = os.path.join(ROOT, "overview.html")
with open(ov_path, "w", encoding="utf-8") as f:
    f.write(ov_html)
run_chrome(ov_path, f"{ROOT_F}/sports9-overview.png", 1620, 1060)

# Interactive full comparison page
full_cards = ""
for idx, title, tag, desc, inner, inline_svg, mono_svg in items:
    ladder = "".join(f'<div class="lad"><div class="lb" style="width:{s}px;height:{s}px">{inline_svg}</div><span>{s}</span></div>' for s in [72, 48, 36, 28])
    full_cards += f"""
    <section class="card" id="card-{idx}">
      <div class="c-top">
        <div class="c-big" style="background:#F4F6FA">{inline_svg}</div>
        <div>
          <h2>{title}</h2><div class="tag">{tag}</div>
          <p>{desc}</p>
          <label><input type="radio" name="pick" onclick="sel({idx})"> 选这个</label>
        </div>
      </div>
      <div class="lad-row">{ladder}<div class="mono">{mono_svg}</div></div>
      <div class="bgs">
        <div class="bg-l">{inline_svg}<span>浅壁纸</span></div>
        <div class="bg-d">{inline_svg}<span>深壁纸</span></div>
      </div>
    </section>"""

light_row = "".join(f'<div class="app-ic">{b[5]}<span>S{b[0]}</span></div>' for b in items)
page = f"""<!doctype html><html lang="zh-CN"><head><meta charset="utf-8"><title>虎JRs 九款运动 Logo 对比</title><style>
*{{box-sizing:border-box}} body{{margin:0;padding:26px;background:#EEF2F7;font-family:-apple-system,'PingFang SC','Microsoft YaHei',sans-serif;color:#141824}}
h1{{max-width:1320px;margin:0 auto 8px;font-size:28px}} .sub{{max-width:1320px;margin:0 auto 22px;color:#606878;font-size:14px}}
.grid{{max-width:1320px;margin:0 auto;display:grid;grid-template-columns:repeat(3,1fr);gap:18px}}
.card{{background:#fff;border-radius:24px;padding:20px;border:2px solid transparent;box-shadow:0 8px 24px rgba(20,30,55,.05)}}
.card.on{{border-color:#F04436}}
.c-top{{display:flex;gap:16px;align-items:center}} .c-big{{width:134px;height:134px;border-radius:22px;padding:10px;flex-shrink:0}} .c-big svg{{width:100%;height:100%}}
h2{{margin:0 0 4px;font-size:20px}} .tag{{font-size:13px;color:#F04436;font-weight:600}} p{{font-size:13px;line-height:1.6;color:#5C6472;margin:8px 0 10px}}
label{{font-size:13px;font-weight:600;background:#F3F5F8;padding:7px 12px;border-radius:10px;cursor:pointer}} input{{accent-color:#F04436}}
.lad-row{{display:flex;align-items:flex-end;justify-content:space-around;background:#F8FAFC;border-radius:16px;padding:12px;margin:16px 0}}
.lad{{display:flex;flex-direction:column;align-items:center;font-size:11px;color:#8A92A0;gap:4px}} .lb svg{{width:100%;height:100%;display:block}}
.mono{{width:52px;height:52px;background:#E7EAF0;border-radius:14px;display:grid;place-items:center;padding:6px}} .mono svg{{width:100%;height:100%}}
.bgs{{display:grid;grid-template-columns:1fr 1fr;gap:10px}} .bg-l,.bg-d{{border-radius:14px;padding:12px;display:flex;align-items:center;justify-content:center;gap:8px;font-size:11px}}
.bg-l{{background:#E9EDF5;color:#333}} .bg-d{{background:#12161E;color:#E6EAF2}} .bg-l svg,.bg-d svg{{width:44px;height:44px}}
.desk{{max-width:1320px;margin:22px auto 0;background:#fff;border-radius:24px;padding:20px}}
.desk h3{{margin:0 0 12px;font-size:16px}} .strip{{border-radius:18px;padding:20px;display:flex;justify-content:space-around}}
.strip.l{{background:linear-gradient(135deg,#E8EEF8,#F8F2EE)}} .strip.d{{background:#12161E;color:#fff;margin-top:10px}}
.app-ic{{display:flex;flex-direction:column;align-items:center;gap:6px;font-size:12px}} .app-ic svg{{width:56px;height:56px}}
</style></head><body>
<h1>虎JRs · 九款纯运动现代风 Logo</h1>
<div class="sub">全部围绕体育元素（篮球/足球/对阵/速度/奖杯/投篮弧线/精准/终点旗），无虎纹卡通、无统一圆角矩形底板，异形自由轮廓。点击「选这个」可标记偏好。</div>
<div class="grid">{full_cards}</div>
<div class="desk"><h3>九枚图标同屏排在浅/深壁纸上的视觉对比（S1–S9 从左到右）</h3><div class="strip l">{light_row}</div><div class="strip d">{light_row}</div></div>
<script>function sel(i){{document.querySelectorAll('.card').forEach(c=>c.classList.toggle('on',c.id==='card-'+i));}}</script>
</body></html>"""
with open(os.path.join(ROOT, "index.html"), "w", encoding="utf-8") as f:
    f.write(page)

print("9 sport logo masters + overview + interactive page generated OK")
