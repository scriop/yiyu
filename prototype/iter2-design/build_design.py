import os, sys, json, math, shutil

sys.path.insert(0, r"C:/3.Personal/huJrs/.kimi-code/skills/yiyu-design-render/scripts")
from render_phone import render_phone, tabbar

OUT = r"C:/3.Personal/huJrs/prototype/iter2-design"
A = os.path.join(OUT, "assets")
DONOR = r"C:/3.Personal/huJrs/app/src/main/res/drawable-nodpi"

tp = json.load(open(os.path.join(OUT, "turning_points.json"), encoding="utf-8"))
mm = json.load(open(os.path.join(OUT, "match_meta.json"), encoding="utf-8"))
ss = json.load(open(os.path.join(OUT, "schedule_stats.json"), encoding="utf-8"))
ts = json.load(open(os.path.join(OUT, "top_scorers.json"), encoding="utf-8"))

EXTRA_CSS = """
.bottom-scrim { z-index:5; }
.sub-top { position:absolute; left:0; right:0; top:24px; height:56px; padding:0 16px; display:flex; align-items:center; justify-content:space-between; z-index:30; background:linear-gradient(180deg, rgba(242,242,247,0.98) 0%, rgba(242,242,247,0.94) 80%, rgba(242,242,247,0.0) 100%); }
.sub-top .st-title { position:absolute; left:108px; right:108px; text-align:center; font-size:17px; line-height:22px; font-weight:600; color:#10141F; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.page { position:absolute; left:16px; right:16px; top:100px; }
.cap { font-size:13px; line-height:18px; font-weight:600; color:#5A6069; margin:0 0 8px 4px; display:flex; justify-content:space-between; align-items:center; }
.ell { white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.inner { background:rgba(118,118,128,0.09); }
.hair { height:0.5px; background:rgba(16,20,31,0.08); }
.milk { background:#F9FAFD; border:1px solid #C4D0E2; }
.tnum { font-variant-numeric:tabular-nums; }
"""

def ic(path, size=20, color="#10141F", sw=1.8, fill="none"):
    return f'<svg width="{size}" height="{size}" viewBox="0 0 24 24" fill="{fill}" stroke="{color}" stroke-width="{sw}" stroke-linecap="round" stroke-linejoin="round" style="display:block;flex:none;">{path}</svg>'

BACK_IC = ic('<path d="M15 4.5 7.5 12l7.5 7.5"/>', 20, "#10141F", 2.0)
CHEV_IC = ic('<path d="M9 5.5 15.5 12 9 18.5"/>', 16, "#8E95A2", 2.0)
SHARE_IC = ic('<path d="M12 15V3.5m0 0L8.5 7M12 3.5 15.5 7M5 12.5v6A1.5 1.5 0 0 0 6.5 20h11a1.5 1.5 0 0 0 1.5-1.5v-6"/>', 19, "#10141F", 1.8)
SEARCH_IC = ic('<circle cx="10.8" cy="10.8" r="6.3"/><path d="m15.5 15.5 4.2 4.2"/>', 19, "#5A6069", 1.9)
SWAP_IC = ic('<path d="M4 8.5h15l-3.8-3.8M20 15.5H5l3.8 3.8"/>', 20, "#10141F", 1.8)
REFRESH_IC = ic('<path d="M20 11a8 8 0 1 0-2.3 6.3M20 5v6h-6"/>', 19, "#10141F", 1.8)
BELL_IC = ic('<path d="M18 9a6 6 0 0 0-12 0c0 6-2.5 7-2.5 7h17S18 15 18 9ZM10.5 20a1.8 1.8 0 0 0 3 0"/>', 19, "#10141F", 1.8)
BULB_IC = ic('<path d="M9 18h6m-5 3h4M8.5 14.5a5 5 0 1 1 7 0c-.8.7-1.5 1.5-1.5 3.5h-4c0-2-.7-2.8-1.5-3.5Z"/>', 14, "#C98A00", 1.7)
CHAT_IC = ic('<path d="M20 12a7.5 7.5 0 0 1-11.3 6.5L4 19.5l1.2-4.2A7.5 7.5 0 1 1 20 12Z"/>', 14, "#5A6069", 1.7)

def rbtn(inner):
    return f'<div class="rbtn">{inner}</div>'

def sub_top(title, right_html=""):
    return f'''<div class="sub-top">
      {rbtn(BACK_IC)}
      <div class="st-title">{title}</div>
      <div style="min-width:44px;display:flex;justify-content:flex-end;flex:none;">{right_html}</div>
    </div>'''

ABBR_FILE = {'ATL':'nba_atl','BKN':'nba_bkn','BOS':'nba_bos','CHA':'nba_cha','CHI':'nba_chi','CLE':'nba_cle','DAL':'nba_dal','DEN':'nba_den','DET':'nba_det','GS':'nba_gsw','GSW':'nba_gsw','HOU':'nba_hou','IND':'nba_ind','LAC':'nba_lac','LAL':'nba_lal','MEM':'nba_mem','MIA':'nba_mia','MIL':'nba_mil','MIN':'nba_min','NO':'nba_nop','NOP':'nba_nop','NY':'nba_nyk','NYK':'nba_nyk','OKC':'nba_okc','ORL':'nba_orl','PHI':'nba_phi','PHX':'nba_phx','POR':'nba_por','SA':'nba_sas','SAS':'nba_sas','SAC':'nba_sac','TOR':'nba_tor','UTA':'nba_uta','UTAH':'nba_uta','WSH':'nba_was','WAS':'nba_was'}

def logo_img(ab, size, radius=None):
    stem = ABBR_FILE.get(ab, "nba_bos")
    dst = os.path.join(A, f"{stem}.png")
    if not os.path.exists(dst):
        shutil.copy(os.path.join(DONOR, f"{stem}.png"), dst)
    r = size // 2 if radius is None else radius
    return f'<img src="assets/{stem}.png" style="width:{size}px;height:{size}px;border-radius:{r}px;object-fit:contain;background:#fff;flex:none;">'

def hp_img(name, size, circle=True):
    r = "50%" if circle else "10px"
    return f'<img src="assets/hp_{name}.png" style="width:{size}px;height:{size}px;border-radius:{r};object-fit:cover;flex:none;background:#E8EEF5;">'

def sw(on=True):
    bg = "#C11010" if on else "rgba(120,120,128,0.24)"
    left = 20 if on else 2
    return f'<div style="width:44px;height:26px;border-radius:13px;background:{bg};position:relative;flex:none;"><div style="position:absolute;left:{left}px;top:2px;width:22px;height:22px;border-radius:11px;background:#fff;box-shadow:0 1px 2px rgba(0,0,0,0.12);"></div></div>'

def seg_bar(options, active, h=40):
    cells = []
    for i, lb in enumerate(options):
        on = i == active
        st = "background:#F9FAFD;color:#C11010;font-weight:600;border:0.5px solid #D5DCE6;box-shadow:0 1px 3px rgba(16,24,32,0.08);" if on else "color:#5A6069;font-weight:500;"
        cells.append(f'<div style="flex:1;height:100%;border-radius:{h//2-3}px;display:flex;align-items:center;justify-content:center;font-size:14px;white-space:nowrap;{st}">{lb}</div>')
    return f'<div style="height:{h}px;background:rgba(118,118,128,0.13);border-radius:{h//2}px;padding:3px;display:flex;align-items:center;">{"".join(cells)}</div>'

# ============================================================
# 01 胜率曲线转折点标记
# ============================================================
_sd = json.load(open(os.path.join(A, "summary_401810314.json"), encoding="utf-8"))
_plays = {str(p["id"]): p for p in _sd["plays"]}
def _min_of(per, ck):
    parts = ck.split(":")
    sec = (int(parts[0]) * 60 + float(parts[1])) if len(parts) == 2 else float(ck)
    return (int(per) - 1) * 12 + (12 * 60 - sec) / 60.0
_raw_pts = {}
for _w in _sd["winprobability"]:
    _p = _plays.get(str(_w.get("playId", "")))
    if not _p: continue
    _m = round(_min_of(_p["period"]["number"], _p["clock"]["displayValue"]), 3)
    _raw_pts[_m] = round(float(_w["homeWinPercentage"]) * 100, 2)
_sorted_pts = sorted(_raw_pts.items())
curve = [(m, v) for m, v in _sorted_pts if m <= 48.0][::2]
if curve[-1][0] != _sorted_pts[-1][0]:
    curve.append(_sorted_pts[-1])
W_SVG, H_SVG = 324, 140
def cx(m): return 6 + (m / 48.0) * (W_SVG - 12)
def cy(wp): return 8 + ((100.0 - wp) / 100.0) * (H_SVG - 26)
pts = " ".join(f"{cx(m):.1f},{cy(v):.1f}" for m, v in curve)
area_d = f"M {cx(curve[0][0]):.1f},{H_SVG-16:.1f} L " + " L ".join(f"{cx(m):.1f},{cy(v):.1f}" for m, v in curve) + f" L {cx(curve[-1][0]):.1f},{H_SVG-16:.1f} Z"

runs = tp["runs"]
# turning point selected = index 1 (Q3 9-0 end at m=32.90, wp=21.6, score 88-94 -> 客 94 - 88 主, 爵士胜 22%)
sel_idx = 1
sel_r = runs[sel_idx]
sel_m = sel_r["mEnd"]
sel_wp = sel_r["wpAfter"]
sel_x = cx(sel_m)
sel_y = cy(sel_wp)

markers_svg = []
for i, r in enumerate(runs):
    x, y = cx(r["mEnd"]), cy(r["wpAfter"])
    if i == sel_idx:
        markers_svg.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="10" fill="rgba(193,16,16,0.14)"/><circle cx="{x:.1f}" cy="{y:.1f}" r="5.5" fill="#C11010" stroke="#FFFFFF" stroke-width="2"/>')
    else:
        markers_svg.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="4.5" fill="#FFFFFF" stroke="#C11010" stroke-width="2"/>')

svg_html = f'''<svg width="{W_SVG}" height="{H_SVG}" viewBox="0 0 {W_SVG} {H_SVG}" style="display:block;overflow:visible;">
  <defs><linearGradient id="wpg" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stop-color="#C11010" stop-opacity="0.16"/><stop offset="100%" stop-color="#C11010" stop-opacity="0.01"/></linearGradient></defs>
  <line x1="6" y1="{cy(50):.1f}" x2="{W_SVG-6}" y2="{cy(50):.1f}" stroke="#B8C2CF" stroke-width="1" stroke-dasharray="4 4"/>
  <text x="{W_SVG-8}" y="{cy(50)-4:.1f}" text-anchor="end" font-size="9.5" fill="#8E95A2">50%</text>
  <path d="{area_d}" fill="url(#wpg)"/>
  <polyline points="{pts}" fill="none" stroke="#C11010" stroke-width="2.2" stroke-linejoin="round" stroke-linecap="round"/>
  <line x1="{sel_x:.1f}" y1="6" x2="{sel_x:.1f}" y2="{H_SVG-16}" stroke="#C11010" stroke-width="1.2" stroke-dasharray="3 3" opacity="0.7"/>
  {"".join(markers_svg)}
</svg>'''

q_chips = "".join(
    f'<div style="flex:{w};height:32px;border-radius:16px;display:flex;align-items:center;justify-content:center;font-size:12px;'
    + ("background:#F9FAFD;color:#C11010;font-weight:600;border:1px solid #C4D0E2;" if on else "background:rgba(118,118,128,0.09);color:#10141F;font-weight:500;")
    + f'">{lb}</div>'
    for lb, on, w in [("Q1", False, 1), ("Q2", False, 1), ("Q3", True, 1), ("Q4 决胜时刻", False, 1.7)]
)

tp_labels = ["Q2 · 11-0", "Q3 · 9-0", "Q3末 · 8-0"]
tp_chips = "".join(
    f'<div style="flex:1;height:32px;border-radius:16px;display:flex;align-items:center;justify-content:center;font-size:12px;white-space:nowrap;'
    + ("background:#F9FAFD;color:#C11010;font-weight:600;border:1px solid #C4D0E2;box-shadow:0 1px 3px rgba(16,24,32,0.08);" if i == sel_idx else "background:rgba(118,118,128,0.09);color:#10141F;font-weight:500;")
    + f'">{lb}</div>'
    for i, lb in enumerate(tp_labels)
)

score_lines = mm["away"]["lines"]
home_lines = mm["home"]["lines"]
q_head = '<div style="flex:1;text-align:left;color:#616975;font-size:11px;">节次</div>' + "".join(f'<div style="width:36px;text-align:center;color:#616975;font-size:11px;">Q{i}</div>' for i in range(1, 5))
q_a = f'<div style="flex:1;font-size:11px;color:#5A6069;">凯尔特人</div>' + "".join(f'<div style="width:36px;text-align:center;font-size:11px;color:#10141F;" class="tnum">{v}</div>' for v in score_lines)
q_h = f'<div style="flex:1;font-size:11px;color:#5A6069;">爵士</div>' + "".join(f'<div style="width:36px;text-align:center;font-size:11px;color:#10141F;" class="tnum">{v}</div>' for v in home_lines)

s1 = f'''
{sub_top("凯尔特人 vs 爵士", rbtn(SHARE_IC) + '<div style="width:10px;"></div>' + rbtn(BELL_IC))}
<div class="page">
  <div class="glass-card" style="padding:12px 14px;border-radius:20px;">
    <div style="display:flex;align-items:center;">
      <div style="flex:1;display:flex;align-items:center;gap:6px;min-width:0;">{logo_img('BOS', 30)}<span style="font-size:14px;font-weight:600;" class="ell">凯尔特人</span></div>
      <div style="width:116px;text-align:center;flex:none;">
        <div style="font-size:28px;line-height:32px;font-weight:800;" class="tnum"><span style="color:#10141F;">129</span><span style="color:#A8B1BE;margin:0 4px;">:</span><span style="color:#A8B1BE;">119</span></div>
        <div style="font-size:11px;line-height:14px;color:#616975;margin-top:2px;">比赛结束 · 全场</div>
      </div>
      <div style="flex:1;display:flex;align-items:center;justify-content:flex-end;gap:6px;min-width:0;"><span style="font-size:14px;font-weight:600;">爵士</span>{logo_img('UTAH', 30)}</div>
    </div>
    <div class="hair" style="margin:9px 0 6px;"></div>
    <div style="display:flex;align-items:center;line-height:18px;">{q_head}</div>
    <div style="display:flex;align-items:center;line-height:18px;">{q_a}</div>
    <div style="display:flex;align-items:center;line-height:18px;">{q_h}</div>
  </div>

  <div style="margin-top:10px;">{seg_bar(["胜率走势", "球员数据", "文字直播"], 0, 40)}</div>

  <div class="glass-card" style="margin-top:10px;padding:12px 14px;border-radius:20px;">
    <div style="display:flex;justify-content:space-between;align-items:center;">
      <span style="font-size:17px;line-height:22px;font-weight:600;">胜率走势</span>
      <span style="font-size:11px;line-height:16px;color:#616975;">主队爵士胜率</span>
    </div>
    <div style="margin-top:6px;width:{W_SVG}px;height:{H_SVG}px;position:relative;">{svg_html}</div>
    <div style="display:flex;justify-content:space-between;font-size:11px;line-height:14px;color:#616975;padding:0 2px;margin-top:2px;" class="tnum"><span>0分</span><span>12分</span><span>24分</span><span>36分</span><span>48分</span></div>
    <div style="height:30px;display:flex;align-items:center;position:relative;margin-top:2px;">
      <div style="position:absolute;left:0;right:0;height:6px;border-radius:3px;background:rgba(118,118,128,0.16);"></div>
      <div style="position:absolute;left:0;height:6px;border-radius:3px;background:#C11010;width:{(sel_m/48.0)*100:.1f}%;"></div>
      <div style="position:absolute;left:{(sel_m/48.0)*100:.1f}%;transform:translateX(-50%);width:32px;height:22px;border-radius:11px;background:#fff;border:1px solid #D5DCE6;box-shadow:0 2px 5px rgba(16,24,32,0.14);"></div>
    </div>
    <div style="display:flex;justify-content:space-between;align-items:center;height:26px;">
      <span style="font-size:12px;color:#5A6069;" class="tnum">第 3 节 · 03:06</span>
      <span style="font-size:11px;color:#616975;">已定位转折点</span>
      <span style="font-size:12px;font-weight:600;color:#C11010;">跳至终场</span>
    </div>
    <div style="display:flex;gap:6px;margin-top:4px;">{q_chips}</div>
    <div class="hair" style="margin:10px 0 8px;"></div>
    <div style="display:flex;justify-content:space-between;align-items:center;">
      <span style="font-size:12px;font-weight:600;color:#5A6069;">转折点</span>
      <span style="font-size:11px;color:#616975;">点击胶囊或圆点跳转</span>
    </div>
    <div style="display:flex;gap:6px;margin-top:6px;">{tp_chips}</div>
    <div class="inner" style="border-radius:14px;padding:9px 12px;margin-top:10px;">
      <div style="font-size:13px;line-height:20px;font-weight:600;color:#C11010;" class="tnum">客 94 - 88 主 · 爵士胜 22%</div>
      <div style="font-size:11px;line-height:16px;color:#616975;margin-top:2px;">对应比赛时钟 03:06 · 凯尔特人 9-0 攻势结束</div>
    </div>
  </div>
  <div style="margin:8px 4px 0;font-size:12px;line-height:17px;color:#616975;">圆点与胶囊对应得分潮转折点，点击回放当时胜率；比分牌保持实时比分。</div>
</div>
'''
render_phone(s1, os.path.join(OUT, "01_胜率曲线转折点标记_1440x3200.png"), EXTRA_CSS + "\n.bottom-scrim{display:none;}")

# ============================================================
# 02 比分分享海报（带转折点模块）
# ============================================================
tp_rows_html = []
row_data = [
    ("Q2 09:03", "凯尔特人 11-0 攻击波", "46%→26%"),
    ("Q3 03:06", "凯尔特人 9-0 高潮", "45%→22%"),
    ("Q4 10:47", "凯尔特人 8-0 跨节攻势", "42%→20%"),
]
for i, (tm, txt, wpch) in enumerate(row_data):
    bd = "" if i == 2 else "border-bottom:0.5px solid rgba(16,20,31,0.07);"
    tp_rows_html.append(f'''
    <div style="height:36px;display:flex;align-items:center;{bd}">
      <div style="width:52px;height:21px;border-radius:8px;background:#FFFFFF;color:#C11010;font-size:10px;font-weight:700;display:flex;align-items:center;justify-content:center;flex:none;" class="tnum">{tm}</div>
      <div style="flex:1;min-width:0;margin-left:7px;font-size:12px;font-weight:600;color:#10141F;" class="ell">{txt}</div>
      <div style="width:62px;text-align:right;flex:none;margin-left:4px;font-size:11px;color:#616975;" class="tnum">{wpch}</div>
    </div>''')

brand_logo = '<img src="assets/ic_brand_logo.png" style="width:20px;height:20px;border-radius:5px;flex:none;">'

poster_html = f'''
<div style="width:336px;background:#F2F2F7;border-radius:20px;border:0.5px solid #CFD8E4;box-shadow:0 10px 28px rgba(20,30,60,0.10);padding:10px;box-sizing:border-box;">
  <div style="background:#FFFFFF;border-radius:16px;padding:12px 12px 10px;border:0.5px solid #E8ECF2;">
    <div style="display:flex;justify-content:space-between;align-items:center;">
      <div style="height:22px;border-radius:11px;background:#EEF1F6;padding:0 10px;display:inline-flex;align-items:center;font-size:11px;font-weight:600;color:#10141F;">NBA常规赛</div>
      <div style="height:22px;border-radius:11px;background:#EEF1F6;padding:0 10px;display:inline-flex;align-items:center;font-size:11px;font-weight:600;color:#616975;">已结束</div>
    </div>
    <div style="display:flex;align-items:center;margin-top:12px;">
      <div style="flex:1;display:flex;flex-direction:column;align-items:center;gap:4px;">
        {logo_img('BOS', 42)}<span style="font-size:13px;font-weight:700;color:#10141F;">凯尔特人</span><span style="font-size:10px;color:#616975;">客</span>
      </div>
      <div style="width:120px;text-align:center;flex:none;">
        <div style="font-size:32px;line-height:36px;font-weight:800;" class="tnum"><span style="color:#10141F;">129</span><span style="color:#A8B1BE;margin:0 4px;">:</span><span style="color:#A8B1BE;">119</span></div>
        <div style="font-size:10px;line-height:15px;color:#616975;margin-top:4px;">{mm['bjDate']} 北京时间</div>
      </div>
      <div style="flex:1;display:flex;flex-direction:column;align-items:center;gap:4px;">
        {logo_img('UTAH', 42)}<span style="font-size:13px;font-weight:700;color:#10141F;">爵士</span><span style="font-size:10px;color:#616975;">主</span>
      </div>
    </div>
    <div style="margin-top:14px;background:#F4F6F9;border-radius:14px;padding:9px 10px 6px;">
      <div style="display:flex;justify-content:space-between;align-items:center;">
        <span style="font-size:13px;font-weight:700;color:#10141F;">本场转折点</span>
        <div style="display:flex;align-items:center;"><span style="width:62px;text-align:right;font-size:10px;color:#616975;">爵士胜率</span></div>
      </div>
      <div style="margin-top:4px;">{"".join(tp_rows_html)}</div>
    </div>
    <div style="margin-top:10px;background:#F4F6F9;border-radius:14px;padding:9px 10px 8px;">
      <div style="display:flex;justify-content:space-between;align-items:center;">
        <span style="font-size:13px;font-weight:700;color:#10141F;">两队数据对比</span>
        <span style="font-size:10px;color:#616975;">左凯尔特人 · 右爵士</span>
      </div>
      <div style="display:flex;align-items:center;margin-top:6px;line-height:24px;">
        <span style="width:56px;font-size:14px;font-weight:700;color:#10141F;text-align:left;" class="tnum">51%</span>
        <span style="flex:1;text-align:center;font-size:11px;color:#5A6069;">投篮命中率</span>
        <span style="width:56px;font-size:14px;font-weight:600;color:#5A6069;text-align:right;" class="tnum">47%</span>
      </div>
      <div style="display:flex;align-items:center;line-height:24px;">
        <span style="width:56px;font-size:14px;font-weight:700;color:#10141F;text-align:left;" class="tnum">44</span>
        <span style="flex:1;text-align:center;font-size:11px;color:#5A6069;">总篮板</span>
        <span style="width:56px;font-size:14px;font-weight:600;color:#5A6069;text-align:right;" class="tnum">40</span>
      </div>
    </div>
    <div style="margin-top:10px;background:#F4F6F9;border-radius:14px;padding:9px 10px 10px;">
      <div style="display:flex;justify-content:space-between;align-items:center;">
        <span style="font-size:13px;font-weight:700;color:#10141F;">场次数据王</span>
        <span style="font-size:10px;color:#616975;">得分</span>
      </div>
      <div style="display:flex;align-items:center;margin-top:8px;">
        <div style="flex:1;display:flex;align-items:center;gap:6px;min-width:0;">
          <img src="assets/hp_box_home.png" style="width:32px;height:32px;border-radius:16px;object-fit:cover;flex:none;background:#E8EEF5;">
          <div style="min-width:0;"><div style="font-size:18px;font-weight:800;color:#C11010;" class="tnum">37</div></div>
        </div>
        <div style="width:36px;text-align:center;font-size:11px;color:#616975;flex:none;">爵士</div>
        <div style="flex:1;display:flex;align-items:center;justify-content:flex-end;gap:6px;min-width:0;">
          <div style="font-size:18px;font-weight:800;color:#10141F;" class="tnum">27</div>
          <img src="assets/hp_box_away.png" style="width:32px;height:32px;border-radius:16px;object-fit:cover;flex:none;background:#E8EEF5;">
        </div>
      </div>
      <div style="display:flex;align-items:center;margin-top:3px;font-size:10px;color:#616975;">
        <div style="flex:1;" class="ell">Keyonte George</div>
        <div style="width:36px;flex:none;"></div>
        <div style="flex:1;text-align:right;" class="ell">Derrick White</div>
      </div>
    </div>
    <div style="margin-top:10px;display:flex;align-items:center;justify-content:space-between;">
      <div style="display:flex;align-items:center;gap:6px;">{brand_logo}<span style="font-size:11px;font-weight:700;color:#10141F;">一域 OneField · 不止于比赛</span></div>
      <span style="font-size:9px;color:#616975;">非官方客户端</span>
    </div>
  </div>
</div>'''

s2 = f'''
<div class="sub-top">
  {rbtn(BACK_IC)}
  <div class="st-title">分享图片</div>
  <div style="min-width:44px;"></div>
</div>
<div style="position:absolute;top:86px;left:0;right:0;text-align:center;font-size:11px;line-height:16px;color:#616975;">比分分享海报 · 新增「本场转折点」模块</div>
<div style="position:absolute;top:108px;bottom:104px;left:0;right:0;display:flex;align-items:center;justify-content:center;">{poster_html}</div>
<div style="position:absolute;left:28px;right:28px;bottom:36px;display:flex;gap:10px;z-index:20;">
  <div style="flex:1;height:48px;border-radius:24px;background:rgba(118,118,128,0.12);color:#10141F;font-size:17px;font-weight:500;display:flex;align-items:center;justify-content:center;">保存图片</div>
  <div style="flex:1;height:48px;border-radius:24px;background:#E81313;color:#FFFFFF;font-size:17px;font-weight:600;display:flex;align-items:center;justify-content:center;">分享图片</div>
</div>
'''
render_phone(s2, os.path.join(OUT, "02_比分海报转折点模块_1440x3200.png"), EXTRA_CSS + "\n.bottom-scrim{display:none;}")

# ============================================================
# 03 首页「关注」频道
# ============================================================
fav_cards = []
for g in ss["favPick"][:2]:
    fav_cards.append(f'''
    <div class="glass-card" style="flex:1;padding:9px 11px;border-radius:20px;height:112px;box-sizing:border-box;">
      <div style="display:flex;align-items:center;height:23px;gap:6px;">{logo_img(g['awayAb'], 18)}<span style="font-size:13px;font-weight:500;" class="ell">{g['awayName']}</span><span style="margin-left:auto;font-size:11px;color:#616975;">客</span></div>
      <div style="display:flex;align-items:center;height:23px;gap:6px;">{logo_img(g['homeAb'], 18)}<span style="font-size:13px;font-weight:500;" class="ell">{g['homeName']}</span><span style="margin-left:auto;font-size:11px;color:#616975;">主</span></div>
      <div class="hair" style="margin:5px 0 5px;"></div>
      <div style="display:flex;align-items:center;justify-content:space-between;">
        <span style="font-size:14px;font-weight:700;color:#10141F;" class="tnum">{g['timeStr']}</span>
        <span style="font-size:11px;color:#5A6069;">{g['dayLabel']} · 未开赛</span>
      </div>
    </div>''')

def player_dyn_row(hp_name, name, sub, tag, tag_fg, tag_bg, last=False):
    bd = "" if last else "border-bottom:0.5px solid rgba(16,20,31,0.07);"
    return f'''
    <div style="height:55px;padding:0 14px;display:flex;align-items:center;{bd}">
      {hp_img(hp_name, 38)}
      <div style="flex:1;min-width:0;margin-left:10px;">
        <div style="font-size:14px;line-height:20px;font-weight:500;color:#10141F;" class="ell">{name}</div>
        <div style="font-size:11px;line-height:16px;color:#5A6069;margin-top:2px;" class="ell">{sub}</div>
      </div>
      <div style="margin-left:8px;height:22px;padding:0 8px;border-radius:11px;background:{tag_bg};color:{tag_fg};font-size:11px;font-weight:600;display:flex;align-items:center;flex:none;">{tag}</div>
    </div>'''

news_items = [
    ("LAL", "湖人", "1小时前", "[流言板]湖人未来5场对手：公牛、猛龙、奇才、凯尔特人、活塞", "news_bos_1.jpg", "11", "73", True),
    ("LAL", "湖人", "1小时前", "[流言板]东契奇28岁前已35次单场35+5+10+5三分，特雷-杨9次第二", "news_lal_0.jpg", "2", "4", False),
]
news_html = []
for ab, short, t, title, img, lk, rp, _ in news_items:
    news_html.append(f'''
    <div class="glass-card" style="border-radius:16px;padding:11px 12px;margin-top:10px;">
      <div style="display:flex;align-items:center;gap:4px;">
        {logo_img(ab, 14, 7)}
        <span style="font-size:11px;font-weight:600;color:#C11010;">{short}</span>
        <span style="font-size:11px;color:#616975;">· 虎扑篮球资讯</span>
        <span style="margin-left:auto;font-size:11px;color:#616975;flex:none;">{t}</span>
      </div>
      <div style="display:flex;align-items:flex-start;margin-top:6px;">
        <div style="flex:1;min-width:0;">
          <div style="font-size:14px;line-height:20px;font-weight:600;color:#10141F;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden;">{title}</div>
          <div style="display:flex;align-items:center;gap:5px;margin-top:7px;font-size:11px;color:#5A6069;">
            {BULB_IC}<span>{lk}</span><span style="width:5px;"></span>{CHAT_IC}<span>{rp}</span>
          </div>
        </div>
        <img src="assets/{img}" style="width:96px;height:72px;border-radius:10px;object-fit:cover;flex:none;margin-left:10px;background:#EEF1F6;">
      </div>
    </div>''')

s3 = f'''
<div style="position:absolute;left:0;right:0;top:24px;height:56px;padding:0 16px;display:flex;align-items:center;justify-content:space-between;z-index:10;">
  <span style="font-size:24px;line-height:30px;font-weight:700;">首页</span>
  <div style="display:flex;gap:10px;">{rbtn(SWAP_IC)}{rbtn(SEARCH_IC.replace('#5A6069', '#10141F'))}</div>
</div>
<div class="ch-bar" style="position:absolute;left:16px;right:16px;top:84px;margin:0;">
  <div class="ch-cell on">关注</div><div class="ch-cell">推荐</div><div class="ch-cell">热帖</div><div class="ch-cell">步行街</div><div class="ch-cell">篮球</div><div class="ch-cell">电竞</div>
</div>
<div style="position:absolute;left:16px;right:16px;top:144px;">
  <div style="display:flex;justify-content:space-between;align-items:center;padding:0 2px;margin-bottom:8px;height:22px;">
    <span style="font-size:15px;font-weight:600;color:#10141F;">关注球队赛程</span>
    <span style="font-size:12px;font-weight:500;color:#C11010;">编辑关注</span>
  </div>
  <div style="display:flex;gap:10px;">{"".join(fav_cards)}</div>

  <div style="display:flex;justify-content:space-between;align-items:center;padding:0 2px;margin:10px 0 7px;height:22px;">
    <span style="font-size:15px;font-weight:600;color:#10141F;">关注球员动态</span>
    <span style="font-size:12px;color:#616975;">3 人</span>
  </div>
  <div class="glass-card" style="border-radius:20px;">
    {player_dyn_row('white', '德里克·怀特', '下一场 1月3日 11:00 · 客战开拓者', '可出战', '#2E9E5B', 'rgba(46,158,91,0.10)')}
    {player_dyn_row('tatum', '杰森·塔图姆', '轮休调整观察 · 下一场 1月3日 11:00', '每日观察', '#C98A00', 'rgba(201,138,0,0.11)')}
    {player_dyn_row('kessler', '沃克·凯斯勒', '生病缺阵 · 恢复时间待定', '缺阵', '#C11010', 'rgba(193,16,16,0.08)', True)}
  </div>

  <div style="display:flex;justify-content:space-between;align-items:center;padding:0 2px;margin:10px 0 0;height:22px;">
    <span style="font-size:15px;font-weight:600;color:#10141F;">关注球队资讯</span>
    <span style="font-size:12px;color:#616975;">篮球资讯官方帖</span>
  </div>
  {news_html[0]}
  {news_html[1]}
</div>
''' + tabbar(0)
render_phone(s3, os.path.join(OUT, "03_首页关注频道_1440x3200.png"), EXTRA_CSS)

# ============================================================
# 04 我的收藏：本地搜索、板块筛选、排序
# ============================================================
s4 = f'''
{sub_top("我的收藏", '<div style="height:44px;padding:0 6px;display:flex;align-items:center;font-size:16px;font-weight:500;color:#10141F;">编辑</div>')}
<div class="page">
  <div class="inner" style="height:44px;border-radius:22px;padding:0 14px;display:flex;align-items:center;gap:8px;">
    {SEARCH_IC}
    <span style="font-size:14px;color:#616975;">搜索收藏标题或作者</span>
  </div>
  <div style="display:flex;align-items:center;gap:8px;margin-top:6px;height:44px;position:relative;">
    <div class="milk" style="height:32px;border-radius:16px;padding:0 13px;display:inline-flex;align-items:center;font-size:12px;font-weight:600;color:#C11010;flex:none;">全部 28</div>
    <div class="milk" style="height:32px;border-radius:16px;padding:0 12px;display:inline-flex;align-items:center;font-size:12px;font-weight:500;color:#10141F;flex:none;">篮球资讯 12</div>
    <div class="milk" style="height:32px;border-radius:16px;padding:0 12px;display:inline-flex;align-items:center;font-size:12px;font-weight:500;color:#10141F;flex:none;">步行街 11</div>
    <div class="milk" style="height:32px;border-radius:16px;padding:0 12px;display:inline-flex;align-items:center;font-size:12px;font-weight:500;color:#10141F;flex:none;">湖人专区 5</div>
    <div style="position:absolute;right:-16px;top:0;width:30px;height:44px;background:linear-gradient(90deg, rgba(242,242,247,0), #F2F2F7);pointer-events:none;"></div>
  </div>
  <div style="display:flex;justify-content:space-between;align-items:center;height:34px;margin-top:2px;">
    <span style="font-size:12px;color:#616975;">共 28 条收藏</span>
    <div style="height:30px;border-radius:15px;background:rgba(118,118,128,0.11);padding:2px;display:flex;align-items:center;box-sizing:border-box;">
      <div style="height:24px;padding:0 11px;border-radius:12px;background:#F9FAFD;color:#C11010;font-size:12px;font-weight:600;display:flex;align-items:center;box-shadow:0 1px 2px rgba(0,0,0,0.06);">最近收藏</div>
      <div style="height:24px;padding:0 11px;border-radius:12px;color:#10141F;font-size:12px;font-weight:500;display:flex;align-items:center;">点亮最多</div>
    </div>
  </div>
  <div style="margin-top:10px;display:flex;flex-direction:column;gap:10px;">
    <div class="glass-card" style="border-radius:20px;padding:12px;display:flex;gap:10px;align-items:flex-start;">
      <div style="flex:1;min-width:0;">
        <div style="font-size:15px;line-height:21px;font-weight:600;color:#10141F;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden;">[流言板]湖人未来5场对手：公牛、猛龙、奇才、凯尔特人、活塞</div>
        <div style="display:flex;align-items:center;gap:5px;margin-top:8px;font-size:11px;color:#5A6069;">
          {BULB_IC}<span>11</span><span style="width:4px;"></span>{CHAT_IC}<span>73</span><span style="margin-left:6px;color:#616975;">篮球资讯</span>
        </div>
      </div>
      <img src="assets/news_bos_1.jpg" style="width:84px;height:64px;border-radius:10px;object-fit:cover;flex:none;background:#EEF1F6;">
    </div>
    <div class="glass-card" style="border-radius:20px;padding:12px;display:flex;gap:10px;align-items:flex-start;">
      <div style="flex:1;min-width:0;">
        <div style="font-size:15px;line-height:21px;font-weight:600;color:#10141F;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden;">[流言板]东契奇28岁前已35次单场35+5+10+5三分，特雷-杨9次第二</div>
        <div style="display:flex;align-items:center;gap:5px;margin-top:8px;font-size:11px;color:#5A6069;">
          {BULB_IC}<span>2</span><span style="width:4px;"></span>{CHAT_IC}<span>4</span><span style="margin-left:6px;color:#616975;">篮球资讯</span>
        </div>
      </div>
      <img src="assets/news_lal_0.jpg" style="width:84px;height:64px;border-radius:10px;object-fit:cover;flex:none;background:#EEF1F6;">
    </div>
    <div class="glass-card" style="border-radius:20px;padding:12px;">
      <div style="font-size:15px;line-height:21px;font-weight:600;color:#10141F;">理性讨论：塔图姆这赛季关键球胜率这么高，凯尔特人是不是又进化了</div>
      <div style="display:flex;align-items:center;gap:5px;margin-top:8px;font-size:11px;color:#5A6069;">
        {BULB_IC}<span>486</span><span style="width:4px;"></span>{CHAT_IC}<span>203</span><span style="margin-left:6px;color:#616975;">步行街</span>
      </div>
    </div>
    <div class="glass-card" style="border-radius:20px;padding:12px;">
      <div style="font-size:15px;line-height:21px;font-weight:600;color:#10141F;">东契奇和里夫斯的后场组合上限到底在哪里？</div>
      <div style="display:flex;align-items:center;gap:5px;margin-top:8px;font-size:11px;color:#5A6069;">
        {BULB_IC}<span>89</span><span style="width:4px;"></span>{CHAT_IC}<span>64</span><span style="margin-left:6px;color:#616975;">湖人专区</span>
      </div>
    </div>
  </div>
  <div style="margin:10px 4px 0;font-size:12px;line-height:17px;color:#616975;">搜索、板块筛选与排序均在本地已收藏内容内完成，不消耗网络请求；不影响右上「编辑」批量管理。</div>
</div>
'''
render_phone(s4, os.path.join(OUT, "04_我的收藏搜索筛选排序_1440x3200.png"), EXTRA_CSS + "\n.bottom-scrim{display:none;}")


# ============================================================
# 05 薪资模拟器选人页
# ============================================================
def pick_row(hp_name, full_name, sal, selected):
    if selected:
        box = '<div style="width:18px;height:18px;border-radius:9px;background:#E81313;display:flex;align-items:center;justify-content:center;flex:none;"><span style="color:#fff;font-size:11px;font-weight:700;line-height:11px;">✓</span></div>'
    else:
        box = '<div style="width:18px;height:18px;border-radius:9px;border:1.5px solid rgba(142,149,162,0.45);flex:none;box-sizing:border-box;"></div>'
    return f'''
    <div style="height:50px;display:flex;align-items:center;">
      {box}
      <div style="width:7px;flex:none;"></div>
      {hp_img(hp_name, 28)}
      <div style="flex:1;min-width:0;margin-left:7px;">
        <div style="font-size:12px;line-height:16px;font-weight:500;color:#10141F;" class="ell">{full_name}</div>
        <div style="font-size:11px;line-height:15px;color:#5A6069;" class="tnum">{sal}</div>
      </div>
    </div>'''

bos_picks = [
    ('hauser', '萨姆·豪瑟', '$10.85M', True),
    ('pritchard', '佩顿·普里查德', '$7.77M', True),
    ('white', '德里克·怀特', '$30.35M', False),
    ('tatum', '杰森·塔图姆', '$58.46M', False),
]
lal_picks = [
    ('vanderbilt', '范德比尔特', '$12.43M', True),
    ('looney', '凯文·卢尼', '$8.00M', True),
    ('doncic', '卢卡·东契奇', '$49.50M', False),
    ('hardy', '杰登·哈迪', '$6.00M', False),
]

def draft_chip(top, sub):
    return f'''
    <div class="inner" style="flex:1;border-radius:10px;padding:5px 5px;box-sizing:border-box;position:relative;">
      <div style="font-size:11px;line-height:15px;font-weight:700;color:#10141F;text-align:center;white-space:nowrap;" class="tnum">{top}</div>
      <div style="font-size:10px;line-height:14px;color:#5A6069;text-align:center;margin-top:2px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">{sub}</div>
      <span style="position:absolute;right:2px;top:1px;font-size:11px;color:#8E95A2;line-height:12px;">×</span>
    </div>'''

def draft_card(title, sub, chips):
    return f'''
    <div class="glass-card" style="flex:1;border-radius:20px;padding:10px 11px;box-sizing:border-box;min-width:0;">
      <div style="font-size:13px;line-height:18px;font-weight:600;color:#10141F;" class="ell">{title}</div>
      <div style="font-size:11px;line-height:15px;color:#616975;margin-top:1px;">{sub}</div>
      <div style="display:flex;gap:5px;margin-top:8px;">{chips}</div>
      <div class="milk" style="margin-top:8px;height:28px;border-radius:14px;display:flex;align-items:center;justify-content:center;font-size:12px;font-weight:600;color:#C11010;">+ 添加选秀权</div>
    </div>'''

s5 = f'''
{sub_top("交易模拟", rbtn(SHARE_IC))}
<div class="page">
  <div class="inner" style="border-radius:14px;padding:8px 12px;">
    <div style="font-size:12px;line-height:16px;color:#5A6069;">球迷娱乐模拟 · 按已披露本赛季合同薪资估算</div>
    <div style="font-size:11px;line-height:16px;color:#616975;margin-top:2px;">仅算筹码薪资差额，不含交易特例与选秀签价值换算</div>
  </div>

  <div class="glass-card" style="margin-top:10px;border-radius:20px;padding:12px 14px;display:flex;align-items:center;">
    <div style="flex:1;display:flex;align-items:center;gap:9px;min-width:0;">
      {logo_img('BOS', 34)}
      <div style="min-width:0;"><div style="font-size:15px;font-weight:600;color:#10141F;" class="ell">凯尔特人</div><div style="font-size:11px;color:#616975;">点击更换球队</div></div>
    </div>
    <div style="width:40px;display:flex;justify-content:center;flex:none;"><div style="width:32px;height:32px;border-radius:16px;background:rgba(118,118,128,0.09);display:flex;align-items:center;justify-content:center;">{ic('<path d="M4 8.5h15l-3.8-3.8M20 15.5H5l3.8 3.8"/>', 17, '#C11010', 2.0)}</div></div>
    <div style="flex:1;display:flex;align-items:center;justify-content:flex-end;gap:9px;min-width:0;">
      <div style="min-width:0;text-align:right;"><div style="font-size:15px;font-weight:600;color:#10141F;">湖人</div><div style="font-size:11px;color:#616975;">点击更换球队</div></div>
      {logo_img('LAL', 34)}
    </div>
  </div>

  <div class="glass-card" style="margin-top:10px;border-radius:20px;padding:12px 14px;">
    <div style="display:flex;justify-content:space-between;align-items:center;">
      <span style="font-size:14px;font-weight:600;color:#10141F;">筹码薪资配对</span>
      <span style="font-size:11px;color:#616975;">已选 2 : 2 人</span>
    </div>
    <div style="display:flex;align-items:center;margin-top:10px;">
      <div style="flex:1;min-width:0;">
        <div style="font-size:11px;color:#5A6069;">凯尔特人送出</div>
        <div style="font-size:22px;line-height:28px;font-weight:800;color:#10141F;margin-top:2px;" class="tnum">$18.62M</div>
      </div>
      <div style="height:26px;padding:0 10px;border-radius:13px;background:rgba(118,118,128,0.10);font-size:11px;font-weight:600;color:#10141F;display:flex;align-items:center;flex:none;margin:0 6px;">差额 $1.81M</div>
      <div style="flex:1;min-width:0;text-align:right;">
        <div style="font-size:11px;color:#5A6069;">湖人送出</div>
        <div style="font-size:22px;line-height:28px;font-weight:800;color:#10141F;margin-top:2px;" class="tnum">$20.43M</div>
      </div>
    </div>
    <div class="hair" style="margin:10px 0 8px;"></div>
    <div style="display:flex;justify-content:space-between;align-items:center;line-height:20px;">
      <span style="font-size:12px;color:#5A6069;">凯尔特人薪资净变动</span>
      <span style="font-size:13px;font-weight:700;color:#C11010;" class="tnum">+$1.81M</span>
    </div>
    <div style="display:flex;justify-content:space-between;align-items:center;line-height:20px;margin-top:2px;">
      <span style="font-size:12px;color:#5A6069;">湖人薪资净变动</span>
      <span style="font-size:13px;font-weight:700;color:#2E9E5B;" class="tnum">-$1.81M</span>
    </div>
    <div style="font-size:11px;line-height:16px;color:#616975;margin-top:6px;">奢侈税线参考 $200.43M · 此处仅比较本次筹码差额</div>
  </div>

  <div class="glass-card" style="margin-top:10px;border-radius:20px;padding:12px 12px 6px;">
    <div style="display:flex;">
      <div style="flex:1;min-width:0;padding-right:6px;">
        <div style="display:flex;justify-content:space-between;align-items:center;height:22px;padding:0 2px;"><span style="font-size:13px;font-weight:600;color:#10141F;">凯尔特人</span><span style="font-size:11px;color:#616975;">已选 2 人</span></div>
        <div class="hair" style="margin:4px 0 2px;"></div>
        {"".join(pick_row(*p) for p in bos_picks)}
      </div>
      <div style="width:0.5px;background:rgba(16,20,31,0.09);margin:0 6px;"></div>
      <div style="flex:1;min-width:0;padding-left:6px;">
        <div style="display:flex;justify-content:space-between;align-items:center;height:22px;padding:0 2px;"><span style="font-size:13px;font-weight:600;color:#10141F;">湖人</span><span style="font-size:11px;color:#616975;">已选 2 人</span></div>
        <div class="hair" style="margin:4px 0 2px;"></div>
        {"".join(pick_row(*p) for p in lal_picks)}
      </div>
    </div>
  </div>

  <div style="display:flex;gap:10px;margin-top:10px;">
    {draft_card("凯尔特人送出选秀权", "湖人将得到 · 不计薪资", draft_chip("2028 首轮", "本队·前8") + draft_chip("2030 次轮", "本队签"))}
    {draft_card("湖人送出选秀权", "凯尔特人将得到", draft_chip("2029 首轮", "互换权") + draft_chip("2027 次轮", "本队签"))}
  </div>
  <div style="margin:8px 4px 0;font-size:11px;line-height:16px;color:#616975;">选秀权标签右上角 × 可删除；点右上角分享按钮生成「交易模拟」海报。</div>
</div>
'''
render_phone(s5, os.path.join(OUT, "05_交易模拟选人页_1440x3200.png"), EXTRA_CSS + "\n.bottom-scrim{display:none;}")

# ============================================================
# 06 交易模拟方案海报预览
# ============================================================
def poster_asset_card(hp_name, name, sal):
    return f'''
    <div style="background:#F4F6F9;border-radius:12px;padding:8px 9px;display:flex;align-items:center;gap:7px;height:48px;box-sizing:border-box;">
      {hp_img(hp_name, 32)}
      <div style="flex:1;min-width:0;">
        <div style="font-size:12px;line-height:16px;font-weight:600;color:#10141F;" class="ell">{name}</div>
        <div style="font-size:10px;line-height:14px;color:#616975;" class="tnum">{sal}</div>
      </div>
    </div>'''

poster06_inner = f'''
<div style="background:#FFFFFF;border-radius:16px;padding:12px 12px 10px;border:0.5px solid #E8ECF2;">
  <div style="display:flex;justify-content:space-between;align-items:center;">
    <div style="height:22px;border-radius:11px;background:#EEF1F6;padding:0 10px;display:inline-flex;align-items:center;font-size:11px;font-weight:600;color:#10141F;">交易模拟</div>
    <span style="font-size:10px;color:#616975;">2026-27 赛季</span>
  </div>
  <div style="display:flex;align-items:center;margin-top:12px;">
    <div style="flex:1;display:flex;align-items:center;gap:6px;min-width:0;">{logo_img('BOS', 28)}<span style="font-size:14px;font-weight:700;color:#10141F;">凯尔特人</span></div>
    <div style="width:34px;height:34px;border-radius:17px;background:#F4F6F9;display:flex;align-items:center;justify-content:center;flex:none;">{ic('<path d="M4 8.5h15l-3.8-3.8M20 15.5H5l3.8 3.8"/>', 16, '#C11010', 2.0)}</div>
    <div style="flex:1;display:flex;align-items:center;justify-content:flex-end;gap:6px;min-width:0;"><span style="font-size:14px;font-weight:700;color:#10141F;">湖人</span>{logo_img('LAL', 28)}</div>
  </div>
  <div style="display:flex;justify-content:space-between;margin-top:4px;font-size:11px;color:#616975;">
    <span style="margin-left:2px;">凯尔特人得到</span><span style="margin-right:2px;">湖人得到</span>
  </div>
  <div style="display:grid;grid-template-columns:1fr 1fr;column-gap:10px;margin-top:6px;">
    <div style="display:flex;flex-direction:column;gap:6px;">
      {poster_asset_card('vanderbilt', '范德比尔特', '$12.43M')}
      {poster_asset_card('looney', '凯文·卢尼', '$8.00M')}
    </div>
    <div style="display:flex;flex-direction:column;gap:6px;">
      {poster_asset_card('hauser', '萨姆·豪瑟', '$10.85M')}
      {poster_asset_card('pritchard', '佩顿·普里查德', '$7.77M')}
    </div>
  </div>
  <div style="margin-top:10px;background:#F4F6F9;border-radius:14px;padding:8px 11px 6px;">
    <div style="display:flex;justify-content:space-between;align-items:center;">
      <span style="font-size:12px;font-weight:700;color:#10141F;">选秀权流向</span>
      <span style="font-size:10px;color:#616975;">不计入薪资差额</span>
    </div>
    <div style="margin-top:4px;border-top:0.5px solid rgba(16,20,31,0.07);padding-top:5px;">
      <div style="font-size:11px;line-height:18px;color:#10141F;"><span style="color:#C11010;font-weight:700;">湖人 → 凯尔特人</span>：2029 首轮（互换权）、2027 次轮</div>
      <div style="font-size:11px;line-height:18px;color:#10141F;margin-top:2px;"><span style="color:#C11010;font-weight:700;">凯尔特人 → 湖人</span>：2028 首轮（前8保护）、2030 次轮</div>
    </div>
  </div>
  <div style="margin-top:10px;background:#F4F6F9;border-radius:14px;padding:10px 12px;">
    <div style="display:flex;">
      <div style="flex:1;">
        <div style="font-size:11px;color:#616975;">凯尔特人薪资净变动</div>
        <div style="font-size:22px;line-height:28px;font-weight:800;color:#C11010;margin-top:2px;" class="tnum">+$1.81M</div>
      </div>
      <div style="flex:1;text-align:right;">
        <div style="font-size:11px;color:#616975;">湖人薪资净变动</div>
        <div style="font-size:22px;line-height:28px;font-weight:800;color:#2E9E5B;margin-top:2px;" class="tnum">-$1.81M</div>
      </div>
    </div>
    <div style="display:flex;margin-top:6px;font-size:10px;line-height:15px;color:#5A6069;">
      <div style="flex:1;"><div class="tnum">送出 $18.62M</div><div class="tnum">得到 $20.43M</div></div>
      <div style="flex:1;text-align:right;"><div class="tnum">送出 $20.43M</div><div class="tnum">得到 $18.62M</div></div>
    </div>
    <div style="height:0.5px;background:rgba(16,20,31,0.08);margin:8px 0 6px;"></div>
    <div style="font-size:10px;color:#616975;">奢侈税线参考 $200.43M · 按已披露合同估算</div>
  </div>
  <div style="margin-top:10px;font-size:10px;line-height:15px;color:#616975;text-align:center;">球迷娱乐模拟 · 非官方交易方案 · 选秀权标签由手动配置</div>
  <div style="margin-top:9px;display:flex;align-items:center;gap:6px;">{brand_logo}<span style="font-size:11px;font-weight:700;color:#10141F;">一域 OneField · 不止于比赛</span></div>
</div>'''

poster06 = f'<div style="width:336px;background:#F2F2F7;border-radius:20px;border:0.5px solid #CFD8E4;box-shadow:0 10px 28px rgba(20,30,60,0.10);padding:10px;box-sizing:border-box;">{poster06_inner}</div>'

s6 = f'''
<div class="sub-top">
  {rbtn(BACK_IC)}
  <div class="st-title">交易模拟海报</div>
  <div style="min-width:44px;"></div>
</div>
<div style="position:absolute;top:86px;left:0;right:0;text-align:center;font-size:11px;line-height:16px;color:#616975;">本地生成 · 双栏对称排版 · 随筹码行数自适应高度</div>
<div style="position:absolute;top:108px;bottom:104px;left:0;right:0;display:flex;align-items:center;justify-content:center;">{poster06}</div>
<div style="position:absolute;left:28px;right:28px;bottom:36px;display:flex;gap:10px;z-index:20;">
  <div style="flex:1;height:48px;border-radius:24px;background:rgba(118,118,128,0.12);color:#10141F;font-size:17px;font-weight:500;display:flex;align-items:center;justify-content:center;">保存图片</div>
  <div style="flex:1;height:48px;border-radius:24px;background:#E81313;color:#FFFFFF;font-size:17px;font-weight:600;display:flex;align-items:center;justify-content:center;">分享图片</div>
</div>
'''
render_phone(s6, os.path.join(OUT, "06_交易模拟方案海报预览_1440x3200.png"), EXTRA_CSS + "\n.bottom-scrim{display:none;}")

# ============================================================
# 07 球队赛程 Tab「未来赛程强度」卡（真实 BOS 数据）
# ============================================================
tool_chips = "".join(
    f'<div style="height:30px;padding:0 14px;border-radius:15px;display:inline-flex;align-items:center;font-size:12px;font-weight:{"600" if i==0 else "500"};color:{"#C11010" if i==0 else "#10141F"};{"background:#F9FAFD;border:1px solid #C4D0E2;" if i==0 else "background:rgba(118,118,128,0.09);"}">{lb}</div>'
    for i, lb in enumerate(["全部", "主场", "客场"])
)
m_chips = "".join(
    f'<div style="height:28px;padding:0 11px;border-radius:14px;display:inline-flex;align-items:center;font-size:12px;font-weight:{"600" if m==1 else "500"};color:{"#C11010" if m==1 else "#5A6069"};{"background:#F9FAFD;border:1px solid #C4D0E2;" if m==1 else "background:transparent;"}">{m}月</div>'
    for m in [12, 1, 2, 3]
)

sched_rows = []
for i, g in enumerate(ss["next10"][:4]):
    bd = "" if i == 3 else "border-bottom:0.5px solid rgba(16,20,31,0.07);"
    sched_rows.append(f'''
    <div style="height:48px;padding:0 14px;display:flex;align-items:center;gap:10px;{bd}">
      <span style="width:44px;flex:none;font-size:14px;line-height:20px;font-weight:600;color:#10141F;" class="tnum">{g['mmdd']}</span>
      <div style="flex:1;min-width:0;display:flex;align-items:center;gap:8px;">
        {logo_img(g['oppAb'], 22)}
        <span style="font-size:14px;line-height:20px;font-weight:500;color:#10141F;" class="ell">{g['opp']}</span>
      </div>
      <div style="width:28px;height:21px;border-radius:6px;background:#0072E6;color:#fff;font-size:11px;font-weight:700;display:flex;align-items:center;justify-content:center;flex:none;">客</div>
      <div style="width:64px;text-align:right;flex:none;font-size:14px;line-height:20px;font-weight:600;color:#10141F;" class="tnum">{g['time']}</div>
    </div>''')

seg7 = seg_bar(["概览", "资讯", "赛程", "数据", "阵容", "薪资", "队史"], 2, 40).replace('font-size:14px', 'font-size:13px')

s7 = f'''
{sub_top("凯尔特人", rbtn(SHARE_IC) + '<div style="width:10px;"></div>' + rbtn(REFRESH_IC))}
<div style="position:absolute;left:16px;right:16px;top:86px;">{seg7}</div>
<div style="position:absolute;left:16px;right:16px;top:134px;background:#F2F2F7;padding-bottom:8px;z-index:5;">
  <div style="display:flex;align-items:center;justify-content:space-between;height:36px;">
    <div style="display:flex;gap:6px;">{tool_chips}</div>
    <div class="milk" style="height:30px;padding:0 12px;border-radius:15px;display:inline-flex;align-items:center;font-size:12px;font-weight:600;color:#C11010;">回到今天</div>
  </div>
  <div style="display:flex;gap:2px;margin-top:4px;height:32px;align-items:center;">{m_chips}</div>
</div>
<div style="position:absolute;left:16px;right:16px;top:224px;">
  <div class="glass-card" style="border-radius:20px;padding:12px 14px;">
    <div style="display:flex;justify-content:space-between;align-items:center;">
      <span style="font-size:15px;line-height:20px;font-weight:600;color:#10141F;">未来赛程强度</span>
      <span style="font-size:12px;color:#616975;">未来 10 场</span>
    </div>
    <div style="display:flex;margin-top:10px;">
      <div style="flex:1;text-align:center;"><div style="font-size:20px;line-height:26px;font-weight:700;color:#10141F;" class="tnum">{ss['avgPct']}%</div><div style="font-size:11px;line-height:16px;color:#616975;margin-top:3px;">对手平均胜率</div></div>
      <div style="flex:1;text-align:center;"><div style="font-size:20px;line-height:26px;font-weight:700;color:#10141F;" class="tnum">{ss['homeCount']}主 · {ss['awayCount']}客</div><div style="font-size:11px;line-height:16px;color:#616975;margin-top:3px;">主客场分布</div></div>
      <div style="flex:1;text-align:center;"><div style="font-size:20px;line-height:26px;font-weight:700;color:#C11010;" class="tnum">{ss['b2bCount']} 组</div><div style="font-size:11px;line-height:16px;color:#616975;margin-top:3px;">背靠背组数</div></div>
    </div>
    <div class="hair" style="margin:10px 0 8px;"></div>
    <div style="display:flex;align-items:center;height:26px;">
      <div style="height:20px;padding:0 7px;border-radius:6px;background:rgba(193,16,16,0.08);color:#C11010;font-size:11px;font-weight:600;display:inline-flex;align-items:center;flex:none;margin-right:8px;">背靠背</div>
      <span style="font-size:12px;color:#10141F;font-weight:500;" class="ell">1月2日 客场对爵士 → 1月3日 客场对开拓者</span>
    </div>
    <div style="font-size:11px;line-height:16px;color:#616975;margin-top:4px;">按当前赛程与对手胜率计算，背靠背按北京时间日期判定。</div>
  </div>

  <div style="display:flex;justify-content:space-between;align-items:center;margin:14px 4px 8px;height:20px;">
    <span style="font-size:13px;font-weight:600;color:#10141F;">2027年1月</span>
    <span style="font-size:12px;color:#616975;">15 场</span>
  </div>
  <div class="glass-card" style="border-radius:20px;">
    {"".join(sched_rows)}
  </div>
</div>
'''
render_phone(s7, os.path.join(OUT, "07_球队赛程未来强度卡_1440x3200.png"), EXTRA_CSS + "\n.bottom-scrim{display:none;}")

# ============================================================
# 08 提醒页：新增 Shams 爆料提醒与免打扰
# ============================================================
def me_small_row(title, detail, chev=True, last=False):
    bd = "" if last else "border-bottom:0.5px solid rgba(16,20,31,0.07);"
    det = f'<span style="font-size:16px;color:#5A6069;margin-left:8px;white-space:nowrap;">{detail}</span>' if detail else ''
    ch = CHEV_IC if chev else ''
    return f'<div style="height:52px;padding:0 16px;display:flex;align-items:center;{bd}"><span style="font-size:17px;color:#10141F;flex:1;min-width:0;" class="ell">{title}</span>{det}<div style="margin-left:6px;">{ch}</div></div>'

def hub_switch_row(title, sub, on, right_extra="", last=False):
    bd = "" if last else "border-bottom:0.5px solid rgba(16,20,31,0.07);"
    return f'''
    <div style="min-height:64px;padding:9px 16px;display:flex;align-items:center;box-sizing:border-box;{bd}">
      <div style="flex:1;min-width:0;padding-right:10px;">
        <div style="font-size:16px;line-height:22px;font-weight:500;color:#10141F;">{title}</div>
        <div style="font-size:11px;line-height:15px;color:#616975;margin-top:2px;">{sub}</div>
      </div>
      {right_extra}{sw(on)}
    </div>'''

s8_inner = f'''
<div class="page">
  <div class="cap">开赛提醒</div>
  <div style="display:flex;flex-direction:column;gap:8px;">
    <div class="glass-card" style="border-radius:20px;">{me_small_row("已设开赛提醒", "2 项", True)}</div>
    <div class="glass-card" style="border-radius:20px;">{me_small_row("默认提前提醒", "15 分钟", True)}</div>
  </div>

  <div class="cap" style="margin-top:16px;">完赛提醒</div>
  <div class="glass-card" style="border-radius:20px;">{me_small_row("已设完赛提醒", "1 项", True)}</div>

  <div class="cap" style="margin-top:16px;">交易与流言提醒</div>
  <div class="glass-card" style="border-radius:20px;">
    {hub_switch_row("交易达成通知", "官方交易与 Shams 确认交易 · 约 20 分钟检查一次", True)}
    {hub_switch_row("Shams 爆料提醒", "仅推 Shams 一手爆料（不含官方签约与裁减）", True)}
    <div style="height:56px;padding:0 16px;display:flex;align-items:center;">
      <span style="font-size:16px;color:#10141F;font-weight:500;">免打扰时段</span>
      <span style="margin-left:auto;font-size:15px;color:#5A6069;" class="tnum">23:00 – 08:00</span>
      <div style="margin-left:6px;">{CHEV_IC}</div>
    </div>
  </div>
  <div style="margin:8px 4px 0;font-size:12px;line-height:18px;color:#616975;">Shams 爆料提醒默认关闭，与交易达成复用同一次后台定时检查，不增加唤醒次数。免打扰只作用于 Shams 爆料（次日 08:00 汇总补发一条），不影响交易达成、开赛与完赛通知。</div>
</div>'''

s8 = sub_top("提醒") + s8_inner
render_phone(s8, os.path.join(OUT, "08_提醒页Shams爆料开关与免打扰_1440x3200.png"), EXTRA_CSS + "\n.bottom-scrim{display:none;}")

# ============================================================
# 09 免打扰时段设置弹窗（iOS 27 居中 300dp LiquidDialogPanel）
# ============================================================
dlg_row = lambda l, r, bd=True: f'<div style="height:44px;display:flex;align-items:center;justify-content:space-between;{"border-bottom:0.5px solid rgba(16,20,31,0.08);" if bd else ""}"><span style="font-size:14px;color:#10141F;">{l}</span><span style="font-size:14px;font-weight:600;color:#C11010;" class="tnum">{r}</span></div>'

s9 = s8 + f'''
<div style="position:absolute;inset:0;background:rgba(41,41,58,0.23);z-index:40;"></div>
<div style="position:absolute;left:42px;width:300px;top:260px;border-radius:34px;background:#FAFBFD;border:0.5px solid #CFD8E4;box-shadow:0 16px 40px rgba(16,24,40,0.18);padding:14px;z-index:50;box-sizing:border-box;">
  <div style="padding:8px 8px 0;">
    <div style="font-size:17px;line-height:22px;font-weight:600;color:#10141F;">Shams 免打扰时段</div>
    <div style="font-size:13px;line-height:19px;color:#5A6069;margin-top:8px;">时段内爆料照常进列表但不弹通知，结束后合并补发摘要。</div>
  </div>
  <div class="inner" style="border-radius:14px;padding:0 12px;margin:14px 8px 0;">
    {dlg_row("开始时间", "23:00")}
    {dlg_row("结束时间", "次日 08:00")}
    <div style="height:44px;display:flex;align-items:center;justify-content:space-between;"><span style="font-size:14px;color:#10141F;">开启免打扰</span>{sw(True)}</div>
  </div>
  <div style="display:flex;gap:8px;margin-top:20px;padding:0 0 2px;">
    <div style="flex:1;height:48px;border-radius:24px;background:rgba(118,118,128,0.12);color:#10141F;font-size:17px;font-weight:500;display:flex;align-items:center;justify-content:center;">取消</div>
    <div style="flex:1;height:48px;border-radius:24px;background:#E81313;color:#FFFFFF;font-size:17px;font-weight:600;display:flex;align-items:center;justify-content:center;">保存</div>
  </div>
</div>
'''
render_phone(s9, os.path.join(OUT, "09_免打扰时段设置弹窗_1440x3200.png"), EXTRA_CSS + "\n.bottom-scrim{display:none;}")

# ============================================================
# 10 添加选秀权底部面板（Fanspo/Spotrac 风格字段）
# ============================================================
s10 = s5 + f'''
<div style="position:absolute;inset:0;background:rgba(41,41,58,0.26);z-index:40;"></div>
<div style="position:absolute;left:0;right:0;bottom:0;background:#FAFBFD;border-radius:30px;border-top:0.5px solid #CFD8E4;box-shadow:0 -10px 32px rgba(16,24,40,0.14);padding:0 16px 22px;z-index:50;box-sizing:border-box;">
  <div style="height:24px;display:flex;align-items:center;justify-content:center;"><div style="width:36px;height:5px;border-radius:3px;background:#C7C7CC;"></div></div>
  <div style="display:flex;justify-content:space-between;align-items:center;padding-bottom:10px;">
    <div>
      <div style="font-size:17px;line-height:22px;font-weight:600;color:#10141F;">添加选秀权 · 凯尔特人送出</div>
      <div style="font-size:11px;line-height:16px;color:#616975;margin-top:2px;">添加后归入凯尔特人送出的筹码，湖人将得到</div>
    </div>
    <div style="width:32px;height:32px;border-radius:16px;background:rgba(118,118,128,0.12);display:flex;align-items:center;justify-content:center;color:#5A6069;font-size:18px;flex:none;">×</div>
  </div>

  <div class="cap" style="margin:2px 0 7px;">选秀年份</div>
  <div style="display:flex;gap:6px;">
    {"".join(f'<div style="flex:1;height:32px;border-radius:16px;display:flex;align-items:center;justify-content:center;font-size:13px;font-weight:{"600" if y==2028 else "500"};{"background:#F9FAFD;color:#C11010;border:1px solid #C4D0E2;" if y==2028 else "background:rgba(118,118,128,0.09);color:#10141F;"}">{y}</div>' for y in [2027, 2028, 2029, 2030, 2031, 2032])}
  </div>

  <div style="display:flex;gap:12px;margin-top:12px;">
    <div style="flex:1;">
      <div class="cap" style="margin-bottom:7px;">轮次</div>
      <div class="inner" style="height:36px;border-radius:18px;padding:3px;display:flex;">
        <div style="flex:1;border-radius:15px;background:#F9FAFD;color:#C11010;font-size:13px;font-weight:600;display:flex;align-items:center;justify-content:center;border:0.5px solid #D5DCE6;">首轮</div>
        <div style="flex:1;border-radius:15px;color:#5A6069;font-size:13px;font-weight:500;display:flex;align-items:center;justify-content:center;">次轮</div>
      </div>
    </div>
    <div style="flex:1;">
      <div class="cap" style="margin-bottom:7px;">筹码方式</div>
      <div class="inner" style="height:36px;border-radius:18px;padding:3px;display:flex;">
        <div style="flex:1;border-radius:15px;background:#F9FAFD;color:#C11010;font-size:13px;font-weight:600;display:flex;align-items:center;justify-content:center;border:0.5px solid #D5DCE6;">选秀权</div>
        <div style="flex:1;border-radius:15px;color:#5A6069;font-size:13px;font-weight:500;display:flex;align-items:center;justify-content:center;">互换权</div>
      </div>
    </div>
  </div>

  <div style="margin-top:12px;display:flex;align-items:center;justify-content:space-between;height:36px;">
    <span style="font-size:13px;font-weight:600;color:#10141F;">签源原队（选秀权原属球队）</span>
    <div class="milk" style="height:30px;padding:0 10px;border-radius:15px;display:inline-flex;align-items:center;font-size:12px;color:#10141F;">{logo_img('BOS', 16, 8)}<span style="margin-left:5px;">凯尔特人（本队）</span><span style="color:#8E95A2;margin-left:4px;">▾</span></div>
  </div>

  <div class="cap" style="margin:8px 0 7px;">保护条件（仅直接给选秀权时生效）</div>
  <div style="display:flex;flex-wrap:wrap;gap:6px;">
    {"".join(f'<div style="height:30px;padding:0 10px;border-radius:15px;display:inline-flex;align-items:center;font-size:12px;font-weight:{"600" if t=="前8保护" else "500"};{"background:#F9FAFD;color:#C11010;border:1px solid #C4D0E2;" if t=="前8保护" else "background:rgba(118,118,128,0.09);color:#10141F;"}">{t}</div>' for t in ["无保护", "前4保护", "前8保护", "前10保护", "前14保护", "乐透保护"])}
  </div>

  <div class="inner" style="margin-top:12px;border-radius:12px;padding:8px 10px;display:flex;justify-content:space-between;align-items:center;">
    <span style="font-size:12px;color:#5A6069;">预览标签</span>
    <span style="font-size:12px;font-weight:600;color:#10141F;">2028 首轮 · 本队签 · 前8保护</span>
  </div>

  <div style="display:flex;gap:10px;margin-top:12px;">
    <div style="flex:1;height:46px;border-radius:23px;background:rgba(118,118,128,0.12);color:#10141F;font-size:16px;font-weight:500;display:flex;align-items:center;justify-content:center;">取消</div>
    <div style="flex:1.4;height:46px;border-radius:23px;background:#E81313;color:#FFFFFF;font-size:16px;font-weight:600;display:flex;align-items:center;justify-content:center;">添加选秀权</div>
  </div>
</div>
'''
render_phone(s10, os.path.join(OUT, "10_添加选秀权面板_1440x3200.png"), EXTRA_CSS + "\n.bottom-scrim{display:none;}")

print("ALL 10 ITER2 IMAGES RENDERED")
