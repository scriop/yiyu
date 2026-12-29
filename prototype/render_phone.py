"""
一域设计图真机渲染工具：固定按用户真机 25019PNF3C（小米 15 Ultra）1440x3200 @ 600dpi 渲染。
逻辑宽 = 1440 / 3.75 = 384dp；逻辑高 = 3200 / 3.75 = 853.3333dp；1dp/1sp 在 CSS 中按 1px 计，再乘 3.75 得到精确 1440x3200 PNG。
"""
import os
import subprocess
from PIL import Image

CHROME = r"C:/Program Files/Google/Chrome/Application/chrome.exe"
W_DP = 384
H_DP = 3200 / 3.75  # 853.3333...
SCALE = 3.75

BASE_CSS = """
* { box-sizing: border-box; margin: 0; padding: 0; -webkit-font-smoothing: antialiased; }
html, body { background: #F2F2F7; font-family: "Microsoft YaHei", "PingFang SC", -apple-system, sans-serif; color: #10141F; }
.screen { width: 384px; height: 853.333333px; position: relative; overflow: hidden; background: #F2F2F7; }
.sb { position: absolute; left: 0; right: 0; top: 0; height: 24px; padding: 4px 22px 0 26px; display: flex; justify-content: space-between; align-items: center; font-size: 11px; font-weight: 600; color: #10141F; z-index: 20; pointer-events: none; }
.sb.dark-ic { color: #10141F; }
.glass-card { background: rgba(255,255,255,0.97); border: 0.5px solid #CFD8E4; border-radius: 20px; }
.glass-card26 { background: rgba(255,255,255,0.97); border: 0.5px solid #CFD8E4; border-radius: 26px; }
.topbar { height: 56px; display: flex; align-items: center; justify-content: space-between; padding: 0 16px; }
.topbar-title { font-size: 24px; line-height: 30px; font-weight: 700; }
.icon-row { display: flex; gap: 10px; align-items: center; }
.rbtn { width: 44px; height: 44px; border-radius: 22px; background: #F9FAFD; border: 1px solid #C4D0E2; display: inline-flex; align-items: center; justify-content: center; flex: none; }
.ch-bar { background: rgba(118,118,128,0.14); border: 1px solid rgba(196,208,226,0.55); border-radius: 22px; height: 44px; padding: 4px; display: flex; margin: 4px 16px 0; }
.ch-cell { flex: 1; border-radius: 18px; display: flex; align-items: center; justify-content: center; font-size: 14px; font-weight: 500; color: #10141F; white-space: nowrap; }
.ch-cell.on { background: #F9FAFD; color: #C11010; font-weight: 600; box-shadow: 0 1px 3px rgba(16,24,32,0.08), 0 2px 8px rgba(16,24,32,0.04); }
.tabbar { position: absolute; left: 16px; right: 16px; bottom: 20px; height: 62px; border-radius: 31px; background: rgba(249,250,253,0.96); border: 0.5px solid #C4D0E2; box-shadow: 0 2px 8px rgba(30,40,60,0.06); display: flex; align-items: center; justify-content: space-around; z-index: 15; }
.tab { flex: 1; height: 54px; margin: 4px; border-radius: 27px; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 2px; font-size: 11px; line-height: 13px; color: #5A6069; }
.tab svg { width: 20px; height: 20px; }
.tab.on { color: #C11010; font-weight: 600; background: rgba(249,250,253,1); box-shadow: 0 0 0 0.5px #E2E7F0; }
.bottom-scrim { position: absolute; left: 0; right: 0; bottom: 0; height: 64px; background: linear-gradient(180deg, rgba(242,242,247,0), rgba(242,242,247,0.92) 78%, #F2F2F7); z-index: 5; pointer-events: none; }
.home-bar { position: absolute; bottom: 7px; left: 50%; transform: translateX(-50%); width: 120px; height: 5px; border-radius: 3px; background: rgba(30,35,45,0.32); z-index: 60; pointer-events: none; }
"""

STATUS_BAR = '<div class="sb"><span>22:45</span><span style="font-size:10px;letter-spacing:0.5px">5G ▂▄▆ 100%</span></div>'
HOME_BAR = '<div class="home-bar"></div>'

def tabbar(active_idx=0):
    icons = [
        '<path d="M3.5 10.2 12 3.4l8.5 6.8v9.1a1.7 1.7 0 0 1-1.7 1.7H5.2a1.7 1.7 0 0 1-1.7-1.7Z" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round"/>',
        '<path d="M7 4h10v5.5a5 5 0 0 1-10 0Z" fill="none" stroke="currentColor" stroke-width="1.8"/><path d="M12 14.5V19m-4 1.5h8" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/>',
        '<path d="M4 20h16 M7.5 16.5v-5m4.5 5V7m4.5 9.5V4" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/>',
        '<rect x="4" y="4" width="6" height="6" rx="2" fill="none" stroke="currentColor" stroke-width="1.8"/><rect x="14" y="4" width="6" height="6" rx="2" fill="none" stroke="currentColor" stroke-width="1.8"/><rect x="4" y="14" width="6" height="6" rx="2" fill="none" stroke="currentColor" stroke-width="1.8"/><rect x="14" y="14" width="6" height="6" rx="2" fill="none" stroke="currentColor" stroke-width="1.8"/>',
        '<circle cx="12" cy="8" r="3.6" fill="none" stroke="currentColor" stroke-width="1.8"/><path d="M4.8 20c.8-3.5 3.6-5.4 7.2-5.4s6.4 1.9 7.2 5.4" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/>',
    ]
    labels = ['首页', '比赛', '数据', '专区', '我的']
    cells = []
    for i, (lb, ic) in enumerate(zip(labels, icons)):
        cls = 'tab on' if i == active_idx else 'tab'
        cells.append(f'<div class="{cls}"><svg viewBox="0 0 24 24">{ic}</svg><span>{lb}</span></div>')
    return '<div class="tabbar">' + ''.join(cells) + '</div>'


def render_phone(html_inner: str, out_png: str, extra_css: str = ""):
    os.makedirs(os.path.dirname(os.path.abspath(out_png)), exist_ok=True)
    html_path = out_png[:-4] + ".html"
    doc = f"""<!DOCTYPE html><html lang="zh-CN"><head><meta charset="UTF-8"><style>{BASE_CSS}\n{extra_css}</style></head>
<body><div class="screen">{STATUS_BAR}{html_inner}<div class="bottom-scrim"></div>{HOME_BAR}</div></body></html>"""
    with open(html_path, "w", encoding="utf-8") as f:
        f.write(doc)

    tmp_png = out_png + ".raw.png"
    cmd = [
        CHROME, "--headless=new", "--disable-gpu", "--no-sandbox", "--hide-scrollbars",
        "--allow-file-access-from-files", "--virtual-time-budget=6000",
        f"--force-device-scale-factor={SCALE}",
        "--window-size=384,854",
        f"--screenshot={tmp_png}",
        "file:///" + html_path.replace("\\", "/"),
    ]
    subprocess.run(cmd, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=45)
    im = Image.open(tmp_png).convert("RGB")
    # 精确裁出顶部 1440x3200 真机分辨率（不做任何缩放重采样，保证 1:1 像素）
    if im.size[0] < 1440 or im.size[1] < 3200:
        raise RuntimeError(f"rendered size too small: {im.size}")
    im.crop((0, 0, 1440, 3200)).save(out_png)
    os.remove(tmp_png)
    return out_png
