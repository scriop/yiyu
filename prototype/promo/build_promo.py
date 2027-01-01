import os, sys, json, subprocess
from PIL import Image
from datetime import datetime, timezone, timedelta

sys.stdout.reconfigure(encoding='utf-8', errors='replace')
ROOT = r"C:/3.Personal/huJrs/prototype/promo"
D = json.load(open(os.path.join(ROOT, "data.json"), encoding="utf-8"))
CN = D["cn_by_id"]
LOGO = D["logo_by_id"]

# team W-L records from current standings
st = json.load(open(r"C:/3.Personal/huJrs/prototype/nba-standings-design/raw_standings_2027.json", encoding="utf-8"))
REC = {}
for c in st["children"]:
    for dv in c["children"]:
        for e in dv["standings"]["entries"]:
            m = {s["name"]: s.get("displayValue") for s in e["stats"]}
            tid = str(e["team"]["id"])
            REC[tid] = (int(float(m["wins"])), int(float(m["losses"])))

def tlogo(tid, size=26, radius=None):
    src = LOGO.get(str(tid))
    if not src: return ""
    rr = f"border-radius:{radius}px;" if radius else ""
    return f'<img src="{src}" style="width:{size}px;height:{size}px;object-fit:contain;flex:none;{rr}" />'

def pavatar(src, w, h, radius):
    return f'<div style="width:{w}px;height:{h}px;border-radius:{radius}px;overflow:hidden;background:#EEF1F6;flex:none;"><img src="{src}" style="width:100%;height:100%;object-fit:cover;object-position:top center;display:block;" /></div>'

# Clock conversion for upcoming games
def bj_hm(iso):
    dt = datetime.fromisoformat(iso.replace("Z", "+00:00")).astimezone(timezone(timedelta(hours=8)))
    return dt.strftime("%H:%M"), f"{dt.month}月{dt.day}日"

# ---------------- Mini screen components (inside 236x500 or 256x548) ----------------
TAB_ICONS = [
    '<path d="M3.5 10.2 12 3.4l8.5 6.8v9.1a1.7 1.7 0 0 1-1.7 1.7H5.2a1.7 1.7 0 0 1-1.7-1.7Z"/>',
    '<path d="M7 4h10v5.5a5 5 0 0 1-10 0ZM12 14.5V19m-4 1.5h8" fill="none"/>',
    '<path d="M4 20h16M7.5 16.5v-5m4.5 5V7m4.5 9.5V4" fill="none"/>',
    '<rect x="4" y="4" width="6" height="6" rx="1.5"/><rect x="14" y="4" width="6" height="6" rx="1.5"/><rect x="4" y="14" width="6" height="6" rx="1.5"/><rect x="14" y="14" width="6" height="6" rx="1.5"/>',
    '<circle cx="12" cy="8" r="3.6"/><path d="M4.8 20c.8-3.5 3.6-5.4 7.2-5.4s6.4 1.9 7.2 5.4" fill="none"/>',
]

def tabbar(active):
    labels = ["首页", "比赛", "数据", "专区", "我的"]
    cells = []
    for i, lb in enumerate(labels):
        on = (i == active)
        col = "#C11010" if on else "#5A6069"
        bg = "background:rgba(249,250,253,0.98);box-shadow:0 0 0 0.5px #E2E7F0;" if on else ""
        ic = TAB_ICONS[i]
        fill_attr = 'fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"' if 'fill="none"' in ic else 'fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round"'
        ic_clean = ic.replace(' fill="none"', '')
        cells.append(f'<div style="flex:1;height:42px;margin:3px;border-radius:21px;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:2px;color:{col};{bg}"><svg width="15" height="15" viewBox="0 0 24 24" {fill_attr}>{ic_clean}</svg><span style="font-size:8.5px;line-height:10px;font-weight:{600 if on else 500};">{lb}</span></div>')
    return f'<div style="position:absolute;left:8px;right:8px;bottom:10px;height:48px;border-radius:24px;background:rgba(249,250,253,0.88);border:0.6px solid #C4D0E2;box-shadow:0 4px 14px rgba(20,30,50,0.08);display:flex;align-items:center;z-index:20;">{"".join(cells)}</div>'

def screen_wrap(inner, active_tab=None, bg="#F2F2F7"):
    tb = tabbar(active_tab) if active_tab is not None else ""
    return f'<div style="width:100%;height:100%;background:{bg};position:relative;overflow:hidden;font-family:\'Microsoft YaHei\',sans-serif;">{inner}{tb}</div>'

def mini_status_light():
    # phone shell draws status bar text & island separately so nothing overlaps; content starts at top:38px
    return ""

def up_game_card(g, compact=False):
    hid, aid = g["home_id"], g["away_id"]
    hm, md = bj_hm(g["date_iso"])
    hr = REC.get(hid, (0, 0)); ar = REC.get(aid, (0, 0))
    # order: left away team? App card left 湖人(right?) screenshot earlier had 湖人 left 76人 right - either fine; put home left for 主客 consistency? Put away left @ home or home left - use home on left as主队视角 with 队名 small
    pad = "9px 10px" if not compact else "8px 9px"
    card_h = 78 if not compact else 70
    return f'''
    <div class="glass-card" style="border-radius:16px;padding:{pad};height:{card_h}px;margin-bottom:8px;">
      <div style="display:flex;justify-content:space-between;align-items:center;font-size:9px;color:#5F6572;margin-bottom:7px;">
        <span>NBA常规赛 · {md}</span>
        <span style="color:#8E95A2;">未开始</span>
      </div>
      <div style="display:flex;align-items:center;justify-content:space-between;">
        <div style="display:flex;align-items:center;gap:5px;width:82px;">
          {tlogo(hid, 24)}
          <div style="min-width:0;">
            <div style="font-size:11.5px;font-weight:600;color:#10141F;white-space:nowrap;">{CN[hid]}</div>
            <div style="font-size:8.5px;color:#8E95A2;margin-top:1px;">{hr[0]}胜{hr[1]}负</div>
          </div>
        </div>
        <div style="text-align:center;flex:none;">
          <div style="font-size:17px;font-weight:700;color:#10141F;font-variant-numeric:tabular-nums;letter-spacing:-0.3px;">{hm}</div>
          <div style="font-size:8.5px;color:#8E95A2;margin-top:1px;">北京时间</div>
        </div>
        <div style="display:flex;align-items:center;justify-content:flex-end;gap:5px;width:82px;">
          <div style="min-width:0;text-align:right;">
            <div style="font-size:11.5px;font-weight:600;color:#10141F;white-space:nowrap;">{CN[aid]}</div>
            <div style="font-size:8.5px;color:#8E95A2;margin-top:1px;">{ar[0]}胜{ar[1]}负</div>
          </div>
          {tlogo(aid, 24)}
        </div>
      </div>
    </div>'''

def screen_matches(pair_small=False):
    # pick 湖人@鹈鹕, 热火@雷霆, 尼克斯@太阳, 掘金@森林狼
    ids = ["401910232", "401910233", "401910234", "401910230"]
    games = [g for g in D["upcoming"] if g["id"] in ids]
    # order by time
    games.sort(key=lambda g: g["date_iso"])
    show_games = games[:3] if pair_small else games
    cards = "".join(up_game_card(g) for g in show_games)
    dates = [
        ("周一", "28", False), ("周二", "29", False), ("周三", "30", False), ("今天", "31", True), ("元旦", "1", False), ("周六", "2", False),
    ]
    date_cells = []
    for lab, dnum, on in dates:
        if on:
            date_cells.append(f'<div style="flex:1;height:44px;border-radius:22px;background:#F9FAFD;border:1px solid #C4D0E2;display:flex;flex-direction:column;align-items:center;justify-content:center;box-shadow:0 1px 3px rgba(0,0,0,0.05);"><span style="font-size:8.5px;color:#C11010;font-weight:600;">{lab}</span><span style="font-size:12px;color:#C11010;font-weight:700;margin-top:1px;">{dnum}</span></div>')
        else:
            date_cells.append(f'<div style="flex:1;display:flex;flex-direction:column;align-items:center;justify-content:center;color:#10141F;"><span style="font-size:8.5px;color:#5F6572;">{lab}</span><span style="font-size:12px;font-weight:600;margin-top:1px;">{dnum}</span></div>')
    sports = '<div style="display:flex;gap:6px;margin:8px 0 10px;">' + "".join(
        f'<div style="height:25px;padding:0 12px;border-radius:13px;display:flex;align-items:center;justify-content:center;font-size:10px;font-weight:{600 if on else 500};{"background:#F9FAFD;border:1px solid #C4D0E2;color:#C11010;" if on else "background:rgba(118,118,128,0.10);color:#10141F;"}">{s}</div>'
        for s, on in [("全部", False), ("篮球", True), ("足球", False), ("电竞", False)]
    ) + '</div>'
    inner = f'''
    <div style="position:absolute;top:38px;left:12px;right:12px;">
      <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:10px;">
        <span style="font-size:21px;font-weight:700;color:#10141F;">比赛</span>
        <div style="display:flex;gap:6px;">
          <div style="width:32px;height:32px;border-radius:16px;background:#F9FAFD;border:1px solid #C4D0E2;display:flex;align-items:center;justify-content:center;font-size:12px;color:#10141F;">▦</div>
        </div>
      </div>
      <div style="display:flex;background:rgba(118,118,128,0.08);border-radius:23px;padding:2px;margin-bottom:2px;">{"".join(date_cells)}</div>
      {sports}
      {cards}
      <div style="font-size:9px;color:#8E95A2;text-align:center;margin-top:4px;">赛程与战绩实时同步 · 仅在前台自动刷新</div>
    </div>'''
    return screen_wrap(inner, active_tab=1)

# Detail game (Suns 123-117 76ers)
DG = D["detail_game"]
def screen_detail():
    # wp_curve svg path
    curve = D.get("wp_curve") or [50, 55, 62, 58, 48, 55, 61, 70, 66, 80, 92, 100]
    W, H = 200, 62
    pts = []
    for i, v in enumerate(curve):
        x = i * W / max(1, len(curve) - 1)
        y = H - (v / 100.0) * (H - 8) - 4
        pts.append(f"{x:.1f},{y:.1f}")
    poly = " ".join(pts)
    area = f"0,{H} " + poly + f" {W},{H}"
    # last 4 meaningful plays from real data
    wanted = [
        ("Collin Gillespie makes free throw 2 of 2", "吉莱斯皮两罚全中"),
        ("Dominick Barlow makes 2-foot dunk (Dean Wade assists)", "巴洛扣篮得手"),
        ("Devin Booker makes free throw 2 of 2", "布克罚球命中"),
        ("End of Game", "全场比赛结束"),
    ]
    live_rows = []
    for raw_t, cn_t in wanted:
        found = next((p for p in reversed(D["detail_plays"]) if p["text"] == raw_t), None)
        if not found: continue
        last = (raw_t == "End of Game")
        score_txt = f'{found["away_score"]} : {found["home_score"]}' if found["home_score"] is not None else "—"
        clock_txt = "终场" if last else f'第{found["period"]}节 {float(found["clock"]):.1f}秒'
        live_rows.append(f'''
        <div style="display:flex;align-items:center;padding:7px 0;border-top:0.5px solid rgba(16,20,31,0.07);">
          <div style="width:60px;flex:none;font-size:8.5px;color:#8E95A2;line-height:12px;">{clock_txt}</div>
          <div style="flex:1;min-width:0;font-size:10px;color:{'#C11010' if last else '#10141F'};font-weight:{600 if last else 500};white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">{cn_t}</div>
          <div style="font-size:9.5px;font-weight:600;color:#5F6572;font-variant-numeric:tabular-nums;margin-left:4px;">{score_txt}</div>
        </div>''')
    inner = f'''
    <div style="position:absolute;top:38px;left:11px;right:11px;">
      <div style="height:34px;display:flex;align-items:center;justify-content:space-between;margin-bottom:6px;">
        <div style="width:28px;height:28px;border-radius:14px;background:#F9FAFD;border:1px solid #C4D0E2;display:flex;align-items:center;justify-content:center;font-size:13px;color:#10141F;">‹</div>
        <span style="font-size:13px;font-weight:600;">比赛详情</span>
        <div style="width:28px;height:28px;border-radius:14px;background:#F9FAFD;border:1px solid #C4D0E2;display:flex;align-items:center;justify-content:center;font-size:11px;">↗</div>
      </div>
      <div class="glass-card" style="border-radius:18px;padding:12px 10px 10px;text-align:center;">
        <div style="display:inline-block;font-size:9px;color:#5F6572;background:rgba(118,118,128,0.10);border-radius:8px;padding:2px 8px;">完赛 · NBA常规赛</div>
        <div style="display:flex;align-items:center;justify-content:space-between;margin-top:10px;">
          <div style="display:flex;flex-direction:column;align-items:center;width:64px;">{tlogo(DG["away_id"], 34)}<span style="font-size:11px;font-weight:600;margin-top:5px;">{CN[DG["away_id"]]}</span></div>
          <div style="font-size:26px;font-weight:800;font-variant-numeric:tabular-nums;letter-spacing:-0.5px;">{DG["away_score"]}<span style="color:#B8BEC8;font-weight:500;margin:0 5px;">:</span>{DG["home_score"]}</div>
          <div style="display:flex;flex-direction:column;align-items:center;width:64px;">{tlogo(DG["home_id"], 34)}<span style="font-size:11px;font-weight:600;margin-top:5px;">{CN[DG["home_id"]]}</span></div>
        </div>
      </div>
      <div class="glass-card" style="border-radius:18px;padding:10px;margin-top:9px;">
        <div style="display:flex;justify-content:space-between;align-items:center;">
          <span style="font-size:11px;font-weight:600;">ESPN 胜率走势</span>
          <span style="font-size:10px;font-weight:700;color:#C11010;">主队胜率 100%</span>
        </div>
        <svg width="100%" height="62" viewBox="0 0 200 62" preserveAspectRatio="none" style="margin-top:6px;display:block;">
          <line x1="0" y1="31" x2="200" y2="31" stroke="#D5DBE4" stroke-width="0.7" stroke-dasharray="3,3"/>
          <polygon points="{area}" fill="rgba(193,16,16,0.10)"/>
          <polyline points="{poly}" fill="none" stroke="#C11010" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
        </svg>
        <div style="display:flex;justify-content:space-between;font-size:8px;color:#8E95A2;margin-top:2px;"><span>首节</span><span>半场</span><span>三节</span><span>末节</span></div>
      </div>
      <div class="glass-card" style="border-radius:18px;padding:9px 10px 4px;margin-top:9px;">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:2px;">
          <span style="font-size:11px;font-weight:600;">文字直播</span>
          <span style="font-size:9px;color:#8E95A2;">按节筛选</span>
        </div>
        {"".join(live_rows)}
      </div>
    </div>'''
    return screen_wrap(inner, active_tab=None)

# League data / standings screen (uses real current standings from raw)
east_rows = []
for c in st["children"]:
    if c.get("abbreviation") == "East":
        all_e = []
        for dv in c["children"]:
            for e in dv["standings"]["entries"]:
                m = {s["name"]: s.get("displayValue") for s in e["stats"]}
                tid = str(e["team"]["id"])
                all_e.append({"id": tid, "w": int(float(m["wins"])), "l": int(float(m["losses"])), "wr": float(e["stats"][[s["name"] for s in e["stats"]].index("winPercent")]["value"]), "l10": m.get("Last Ten Games", "")})
        all_e.sort(key=lambda r: (-r["wr"], -r["w"]))
        for i, r in enumerate(all_e[:5]):
            east_rows.append((i + 1, r))

def screen_standings():
    rows_html = []
    for rk, r in east_rows:
        bar = "#C11010" if rk <= 6 else "transparent"
        rows_html.append(f'''
        <div style="height:34px;display:flex;align-items:center;border-top:0.5px solid rgba(16,20,31,0.06);">
          <div style="width:3px;height:13px;border-radius:2px;background:{bar};margin-right:6px;"></div>
          <span style="width:13px;font-size:10px;font-weight:600;color:#10141F;flex:none;">{rk}</span>
          {tlogo(r["id"], 20)}
          <span style="flex:1;min-width:0;margin-left:5px;font-size:11px;font-weight:600;color:#10141F;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">{CN[r["id"]]}</span>
          <span style="width:30px;flex:none;text-align:right;font-size:10.5px;color:#10141F;font-variant-numeric:tabular-nums;">{r["w"]}-{r["l"]}</span>
          <span style="width:36px;flex:none;text-align:right;font-size:10.5px;font-weight:600;color:#10141F;font-variant-numeric:tabular-nums;">{r["wr"]*100:.1f}%</span>
          <span style="width:28px;flex:none;text-align:right;font-size:9.5px;color:#5F6572;font-variant-numeric:tabular-nums;">{r["l10"]}</span>
        </div>''')
    inner = f'''
    <div style="position:absolute;top:38px;left:11px;right:11px;">
      <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;">
        <span style="font-size:21px;font-weight:700;">数据</span>
        <div style="width:30px;height:30px;border-radius:15px;background:#F9FAFD;border:1px solid #C4D0E2;display:flex;align-items:center;justify-content:center;font-size:12px;">⟳</div>
      </div>
      <div style="background:rgba(118,118,128,0.12);border-radius:16px;padding:3px;display:flex;height:30px;margin-bottom:10px;">
        {"".join(f'<div style="flex:1;border-radius:13px;display:flex;align-items:center;justify-content:center;font-size:9.5px;{"background:#F9FAFD;color:#C11010;font-weight:600;box-shadow:0 1px 3px rgba(0,0,0,0.07);" if i==0 else "color:#10141F;"}">{lb}</div>' for i, lb in enumerate(["NBA","英超","西甲","德甲","意甲"]))}
      </div>
      <div class="glass-card" style="border-radius:18px;padding:9px 10px;">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;">
          <span style="font-size:12px;font-weight:600;">球队排名</span>
          <div style="height:24px;padding:0 8px;border-radius:12px;background:#F9FAFD;border:1px solid #C4D0E2;display:flex;align-items:center;font-size:9.5px;font-weight:600;">2026-27 ▾</div>
        </div>
        <div style="display:flex;justify-content:space-between;font-size:9px;color:#8E95A2;padding-bottom:5px;">
          <span>东部联盟</span><div style="display:flex;"><span style="width:30px;text-align:right;white-space:nowrap;">胜-负</span><span style="width:36px;text-align:right;white-space:nowrap;">胜率</span><span style="width:28px;text-align:right;white-space:nowrap;">L10</span></div>
        </div>
        {"".join(rows_html)}
        <div style="font-size:8.5px;color:#8E95A2;margin-top:6px;">左右滑动查看更多 13 列指标 ›</div>
      </div>
      <div class="glass-card" style="border-radius:16px;padding:10px;margin-top:9px;display:flex;align-items:center;gap:9px;">
        <div style="width:30px;height:30px;border-radius:9px;background:#FFFFFF;display:flex;align-items:center;justify-content:center;flex:none;">
          <svg width="17" height="17" viewBox="0 0 24 24"><path fill="#D93025" d="M6 3h12v2h3v4a4 4 0 0 1-4 4h-.3A6 6 0 0 1 13 16.8V19h4v2H7v-2h4v-2.2A6 6 0 0 1 7.3 13H7a4 4 0 0 1-4-4V5h3V3z"/></svg>
        </div>
        <div style="flex:1;min-width:0;">
          <div style="font-size:11.5px;font-weight:600;">季后赛模拟对阵</div>
          <div style="font-size:9px;color:#5F6572;margin-top:2px;">附加赛 · 首轮推演</div>
        </div>
        <span style="color:#8E95A2;font-size:13px;">›</span>
      </div>

    </div>'''
    return screen_wrap(inner, active_tab=2)

# Player detail screen (Wembanyama / SGA)
def screen_player(p, cn_name, short_cn, tab_idx=1, mode="stat"):
    stats = p["season_stats"]
    pts = stats.get("avgPoints", "—")
    reb = stats.get("avgRebounds", "—")
    ast = stats.get("avgAssists", "—")
    blk = stats.get("avgBlocks", "—")
    stl = stats.get("avgSteals", "—")
    fg = stats.get("fieldGoalPct", "—")
    tp = stats.get("threePointFieldGoalPct", "—")
    tabs = ["概览", "数据", "热图", "生涯", "薪资"]
    tab_html = '<div style="background:rgba(118,118,128,0.11);border-radius:14px;padding:2px;display:flex;height:28px;">' + "".join(
        f'<div style="flex:1;border-radius:12px;display:flex;align-items:center;justify-content:center;font-size:9px;{"background:#F9FAFD;color:#C11010;font-weight:600;box-shadow:0 1px 2px rgba(0,0,0,0.07);" if i==tab_idx else "color:#10141F;"}">{lb}</div>' for i, lb in enumerate(tabs)
    ) + '</div>'
    filter_html = f'''
    <div style="display:flex;align-items:center;gap:7px;margin:8px 0;">
      <div style="height:25px;padding:0 9px;border-radius:13px;background:#F9FAFD;border:1px solid #C4D0E2;display:flex;align-items:center;font-size:10px;font-weight:600;">2026-27 <span style="color:#8E95A2;font-size:8px;margin-left:3px;">▾</span></div>
      <div style="flex:1;height:25px;background:rgba(118,118,128,0.11);border-radius:13px;padding:2px;display:flex;">
        <div style="flex:1;border-radius:11px;background:#F9FAFD;color:#C11010;font-size:9.5px;font-weight:600;display:flex;align-items:center;justify-content:center;">常规赛</div>
        <div style="flex:1;color:#10141F;font-size:9.5px;display:flex;align-items:center;justify-content:center;">季后赛</div>
      </div>
    </div>'''
    grid = f'''
    <div class="glass-card" style="border-radius:18px;padding:10px;margin-top:8px;">
      <div style="font-size:11px;font-weight:600;margin-bottom:8px;">本赛季场均 · {p["season_label"]}</div>
      <div style="display:flex;gap:6px;">
        <div style="flex:1;background:rgba(118,118,128,0.08);border-radius:12px;padding:8px 4px;text-align:center;"><div style="font-size:18px;font-weight:700;color:#C11010;">{pts}</div><div style="font-size:9px;color:#5F6572;margin-top:2px;">得分</div></div>
        <div style="flex:1;background:rgba(118,118,128,0.08);border-radius:12px;padding:8px 4px;text-align:center;"><div style="font-size:18px;font-weight:700;">{reb}</div><div style="font-size:9px;color:#5F6572;margin-top:2px;">篮板</div></div>
        <div style="flex:1;background:rgba(118,118,128,0.08);border-radius:12px;padding:8px 4px;text-align:center;"><div style="font-size:18px;font-weight:700;">{ast}</div><div style="font-size:9px;color:#5F6572;margin-top:2px;">助攻</div></div>
      </div>
      <div style="display:flex;gap:6px;margin-top:6px;">
        <div style="flex:1;background:rgba(118,118,128,0.08);border-radius:12px;padding:7px 4px;text-align:center;"><div style="font-size:16px;font-weight:700;">{blk}</div><div style="font-size:9px;color:#5F6572;margin-top:1px;">盖帽</div></div>
        <div style="flex:1;background:rgba(118,118,128,0.08);border-radius:12px;padding:7px 4px;text-align:center;"><div style="font-size:16px;font-weight:700;">{stl}</div><div style="font-size:9px;color:#5F6572;margin-top:1px;">抢断</div></div>
        <div style="flex:1;background:rgba(118,118,128,0.08);border-radius:12px;padding:7px 4px;text-align:center;"><div style="font-size:16px;font-weight:700;">{fg}%</div><div style="font-size:9px;color:#5F6572;margin-top:1px;">命中率</div></div>
      </div>
    </div>'''
    career = p["avg_raw"]
    cpts, creb, cast = career.get("avgPoints", "—"), career.get("avgRebounds", "—"), career.get("avgAssists", "—")
    extra = f'''
    <div class="glass-card" style="border-radius:16px;padding:10px;margin-top:8px;">
      <div style="display:flex;justify-content:space-between;font-size:10.5px;margin-bottom:6px;"><span style="font-weight:600;">投篮效率</span><span style="color:#8E95A2;font-size:9px;">本赛季</span></div>
      <div style="font-size:9.5px;color:#5F6572;margin-bottom:3px;">投篮命中率 <b style="color:#10141F;float:right;">{fg}%</b></div>
      <div style="height:5px;border-radius:3px;background:rgba(118,118,128,0.12);overflow:hidden;margin-bottom:7px;"><div style="width:{float(fg):.1f}%;height:100%;background:#C11010;border-radius:3px;"></div></div>
      <div style="font-size:9.5px;color:#5F6572;margin-bottom:3px;">三分命中率 <b style="color:#10141F;float:right;">{tp}%</b></div>
      <div style="height:5px;border-radius:3px;background:rgba(118,118,128,0.12);overflow:hidden;"><div style="width:{float(tp):.1f}%;height:100%;background:#2D7FF0;border-radius:3px;"></div></div>
    </div>
'''
    inner = f'''
    <div style="position:absolute;top:36px;left:11px;right:11px;">
      <div style="display:flex;align-items:center;height:30px;margin-bottom:8px;">
        <div style="width:26px;height:26px;border-radius:13px;background:#F9FAFD;border:1px solid #C4D0E2;display:flex;align-items:center;justify-content:center;font-size:12px;">‹</div>
        <div style="flex:1;text-align:center;font-size:12px;font-weight:600;">球员详情</div>
        <div style="width:26px;height:26px;border-radius:13px;background:#F9FAFD;border:1px solid #C4D0E2;display:flex;align-items:center;justify-content:center;font-size:10px;">↗</div>
      </div>
      <div class="glass-card" style="border-radius:20px;padding:11px;display:flex;align-items:center;gap:10px;">
        {pavatar(p["headshot"], 56, 56, 16)}
        <div style="flex:1;min-width:0;">
          <div style="font-size:14.5px;font-weight:700;color:#10141F;">{cn_name}</div>
          <div style="font-size:9px;color:#5F6572;margin-top:2px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">{p["name_en"]}</div>
          <div style="display:flex;gap:5px;margin-top:6px;">
            <span style="background:rgba(193,16,16,0.10);color:#C11010;border-radius:6px;font-size:9px;font-weight:600;padding:2px 6px;">#{p["jersey"]}</span>
            <span style="background:rgba(118,118,128,0.10);color:#10141F;border-radius:6px;font-size:9px;font-weight:500;padding:2px 6px;">{CN[p["team_id"]]} · {p["pos"]}</span>
          </div>
        </div>
      </div>
      <div style="margin-top:8px;">{tab_html}</div>
      {filter_html}
      {grid}
      {extra}
    </div>'''
    return screen_wrap(inner, active_tab=None)

# Home feed with real Hupu basketball threads
FEED_TITLES = [
    ("凯尔特人在12月取得13场全胜，队史1959年至今首次", "30", "161", "篮球资讯"),
    ("火箭连续不敌9人缺阵的雷霆、以及库里缺席的勇士", "28", "192", "步行街"),
    ("申京先假摔吃到技术犯规，随后单打巴锡抛投三不沾", "50", "223", "篮球"),
    ("勇士球迷谈追梦：我很难过，但那些闹腾的举动也让人厌倦了", "30", "132", "勇士专区"),
]
def screen_feed():
    cards = []
    for title, light, rep, src in FEED_TITLES[:3]:
        cards.append(f'''
        <div class="glass-card" style="border-radius:16px;padding:10px;margin-bottom:8px;">
          <div style="display:flex;align-items:center;gap:5px;margin-bottom:5px;">
            <div style="width:14px;height:14px;border-radius:4px;background:#C11010;color:#FFF;font-size:8px;display:flex;align-items:center;justify-content:center;font-weight:700;">虎</div>
            <span style="font-size:9px;color:#C11010;font-weight:600;">{src}</span>
            <span style="font-size:9px;color:#8E95A2;">· 篮球资讯</span>
          </div>
          <div style="font-size:11.5px;font-weight:600;line-height:16px;color:#10141F;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden;">{title}</div>
          <div style="display:flex;align-items:center;gap:12px;margin-top:7px;font-size:9px;color:#5F6572;">
            <span style="display:flex;align-items:center;gap:3px;"><span style="color:#C9972B;">●</span> {light} 点亮</span>
            <span>◔ {rep} 回复</span>
            <span style="margin-left:auto;color:#8E95A2;">热议中</span>
          </div>
        </div>''')
    chans = "".join(f'<div style="flex:none;height:25px;padding:0 10px;border-radius:13px;display:flex;align-items:center;font-size:9.5px;{"background:#F9FAFD;color:#C11010;font-weight:600;border:1px solid #C4D0E2;" if i==0 else "color:#10141F;background:rgba(118,118,128,0.08);"}">{c}</div>' for i, c in enumerate(["推荐", "热帖", "步行街", "篮球", "电竞", "数码"]))
    inner = f'''
    <div style="position:absolute;top:38px;left:11px;right:11px;">
      <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:8px;">
        <span style="font-size:21px;font-weight:700;">首页</span>
        <div style="width:30px;height:30px;border-radius:15px;background:#F9FAFD;border:1px solid #C4D0E2;display:flex;align-items:center;justify-content:center;font-size:12px;">⌕</div>
      </div>
      <div style="display:flex;gap:5px;overflow:hidden;margin-bottom:10px;">{chans}</div>
      {"".join(cards)}
    </div>'''
    return screen_wrap(inner, active_tab=0)

# Trade & rumors screen with real threads
def screen_rumors():
    items = [
        ("流言爆料", "Shams", "[流言板]Shams：奇才想拉3-4队进入浓眉交易，为追梦寻找新东家", "50", "278"),
        ("流言爆料", "记者爆料", "[流言板]约翰逊：追梦的下家咱们都心知肚明，他很渴望与詹姆斯打球", "50", "390"),
        ("战报速览", "球队新闻", "[流言板]凯尔特人在12月取得13场全胜，队史1959年至今首次", "30", "161"),
    ]
    cards = []
    for tag, src, title, l, r in items:
        clean_t = title.replace("[流言板]", "")
        cards.append(f'''
        <div class="glass-card" style="border-radius:18px;padding:11px;margin-bottom:9px;">
          <div style="display:flex;align-items:center;justify-content:space-between;margin-bottom:7px;">
            <span style="font-size:9px;font-weight:600;color:#C11010;background:rgba(193,16,16,0.09);border-radius:7px;padding:3px 7px;">{tag}</span>
            <span style="font-size:9px;color:#8E95A2;">来源：{src}</span>
          </div>
          <div style="font-size:11.5px;font-weight:600;line-height:17px;color:#10141F;display:-webkit-box;-webkit-line-clamp:3;-webkit-box-orient:vertical;overflow:hidden;">{clean_t}</div>
          <div style="display:flex;align-items:center;justify-content:space-between;margin-top:9px;font-size:9px;color:#5F6572;">
            <span>● {l}　◔ {r}</span>
            <span style="color:#C11010;font-weight:600;">查看原文 ›</span>
          </div>
        </div>''')
    seg = '<div style="background:rgba(118,118,128,0.11);border-radius:15px;padding:3px;display:flex;height:32px;margin-bottom:10px;">' + "".join(
        f'<div style="flex:1;border-radius:13px;display:flex;align-items:center;justify-content:center;font-size:9.5px;{"background:#F9FAFD;color:#C11010;font-weight:600;" if i==0 else "color:#10141F;"}">{lb}</div>' for i, lb in enumerate(["全部", "交易达成", "流言爆料"])
    ) + '</div>'
    inner = f'''
    <div style="position:absolute;top:36px;left:11px;right:11px;">
      <div style="display:flex;align-items:center;height:32px;margin-bottom:8px;">
        <div style="width:26px;height:26px;border-radius:13px;background:#F9FAFD;border:1px solid #C4D0E2;display:flex;align-items:center;justify-content:center;font-size:12px;">‹</div>
        <div style="flex:1;text-align:center;font-size:13px;font-weight:600;">交易与流言</div>
        <div style="width:26px;height:26px;border-radius:13px;background:#F9FAFD;border:1px solid #C4D0E2;display:flex;align-items:center;justify-content:center;font-size:11px;">↻</div>
      </div>
      {seg}
      <div style="font-size:9px;color:#5F6572;margin-bottom:8px;padding:0 2px;">权威记者消息聚合 · 支持查看原文</div>
      {"".join(cards)}
    </div>'''
    return screen_wrap(inner, active_tab=None)

# Me screen matching real app layout
def me_row(t, val="", arrow=True, line=True):
    bd = "border-bottom:0.5px solid rgba(16,20,31,0.07);" if line else ""
    ar_html = '<span style="color:#9AA1AC;">›</span>' if arrow else ""
    return f'<div style="height:31px;display:flex;align-items:center;padding:0 12px;{bd}"><span style="font-size:11px;color:#10141F;">{t}</span><div style="margin-left:auto;display:flex;align-items:center;gap:5px;font-size:10px;color:#5F6572;"><span>{val}</span>{ar_html}</div></div>'


def screen_me():
    inner = f'''
    <div style="position:absolute;top:38px;left:11px;right:11px;">
      <div style="font-size:20px;font-weight:700;margin-bottom:8px;">我的</div>
      <div class="glass-card" style="border-radius:20px;padding:9px 11px;display:flex;align-items:center;gap:9px;margin-bottom:4px;">
        <img src="assets/logo.png" style="width:30px;height:30px;border-radius:8px;object-fit:cover;" />
        <span style="font-size:12px;font-weight:600;flex:1;">一域</span>
        <span style="font-size:9.5px;color:#5F6572;">v1.1.0</span>
      </div>
      <div style="font-size:9px;color:#5F6572;margin:6px 0 3px 4px;">浏览与赛程</div>
      <div class="glass-card" style="border-radius:18px;overflow:hidden;">{me_row("我的关注", "未添加")}{me_row("使用偏好", "", False)}</div>
      <div style="font-size:9px;color:#5F6572;margin:6px 0 3px 4px;">外观与体验</div>
      <div class="glass-card" style="border-radius:18px;overflow:hidden;">{me_row("外观与液态玻璃", "浅色玻璃")}{me_row("通知与提醒", "", False)}</div>
      <div style="font-size:9px;color:#5F6572;margin:6px 0 3px 4px;">数据与关于</div>
      <div class="glass-card" style="border-radius:18px;overflow:hidden;">{me_row("数据清理中心", "管理本地缓存")}{me_row("关于", "", False)}</div>
    </div>'''
    return screen_wrap(inner, active_tab=4)

# Phone shell wrapper (bezel + dynamic island + status bar + home bar)
def phone(inner_html, screen_w=236, screen_h=500, hero=False):
    radius_out = 46 if not hero else 52
    radius_in = 39 if not hero else 45
    di_w, di_h = (66, 19) if not hero else (74, 21)
    w_cls = ""
    return f'''
    <div style="position:relative;width:{screen_w + 14}px;height:{screen_h + 14}px;border-radius:{radius_out}px;background:linear-gradient(145deg,#4A4E58 0%,#22252C 30%,#15171C 100%);padding:7px;box-shadow:0 24px 48px rgba(18,24,42,0.20),0 6px 14px rgba(18,24,42,0.10),inset 0 0 0 1.5px rgba(255,255,255,0.22);flex:none;">
      <div style="position:absolute;left:-2.5px;top:96px;width:3px;height:34px;border-radius:2px;background:#3A3E47;"></div>
      <div style="position:absolute;left:-2.5px;top:138px;width:3px;height:34px;border-radius:2px;background:#3A3E47;"></div>
      <div style="position:absolute;right:-2.5px;top:118px;width:3px;height:52px;border-radius:2px;background:#3A3E47;"></div>
      <div style="width:{screen_w}px;height:{screen_h}px;border-radius:{radius_in}px;overflow:hidden;position:relative;background:#F2F2F7;">
        <div style="position:absolute;left:0;right:0;top:0;height:32px;z-index:45;display:flex;align-items:center;justify-content:space-between;padding:2px 19px 0;font-size:10.5px;font-weight:600;color:#10141F;">
          <span>9:41</span>
          <span style="font-size:9px;letter-spacing:0.3px;">5G ▂▄▆</span>
        </div>
        <div style="position:absolute;top:7px;left:50%;transform:translateX(-50%);width:{di_w}px;height:{di_h}px;border-radius:{di_h//2}px;background:#0B0C10;z-index:50;display:flex;align-items:center;justify-content:flex-end;padding-right:7px;">
          <div style="width:7px;height:7px;border-radius:4px;background:#1A2030;"></div>
        </div>
        <div style="position:absolute;left:0;right:0;top:0;bottom:0;">{inner_html}</div>
        <div style="position:absolute;bottom:5px;left:50%;transform:translateX(-50%);width:78px;height:4px;border-radius:2px;background:rgba(20,25,35,0.30);z-index:60;"></div>
      </div>
    </div>'''

CSS = '''
* { box-sizing: border-box; margin: 0; padding: 0; -webkit-font-smoothing: antialiased; }
html, body { background: #F5F5F7; font-family: "Microsoft YaHei", "PingFang SC", -apple-system, sans-serif; color: #10131A; }
#poster { width: 560px; position: relative; overflow: hidden; background: #F5F5F7; }
.glass-card { background: rgba(255,255,255,0.96); border: 0.5px solid #D4DCE7; box-shadow: 0 1px 2px rgba(16,24,40,0.03); }
.glass-pill { display:inline-flex; align-items:center; background:rgba(255,255,255,0.72); border:1px solid rgba(255,255,255,0.95); box-shadow:0 4px 14px rgba(30,40,70,0.06); border-radius:999px; backdrop-filter: blur(16px); }
.orb { position:absolute; border-radius:50%; filter:blur(2px); pointer-events:none; z-index:0; }
.s-wrap { position:relative; z-index:2; padding: 0 22px; }
.eyebrow { display:inline-block; font-size:11px; font-weight:600; color:#C11010; background:rgba(255,255,255,0.75); border:1px solid rgba(255,255,255,0.95); border-radius:999px; padding:5px 12px; box-shadow:0 3px 10px rgba(30,40,70,0.05); }
h2.sec-title { font-size:30px; line-height:37px; font-weight:800; letter-spacing:-0.6px; color:#10131A; margin-top:12px; }
p.sec-sub { font-size:14px; line-height:22px; color:#5F6572; margin-top:8px; }
.pair-row { display:flex; gap:16px; justify-content:center; }
.cap-note { font-size:12px; color:#5F6572; text-align:center; margin-top:14px; }
'''

# Hero
p1_inner = phone(screen_matches(), 256, 548, hero=True)
hero = f'''
<div style="position:relative;height:960px;overflow:hidden;">
  <div class="orb" style="width:420px;height:420px;left:-120px;top:-60px;background:radial-gradient(circle,rgba(255,115,95,0.22),rgba(255,115,95,0));"></div>
  <div class="orb" style="width:420px;height:420px;right:-130px;top:80px;background:radial-gradient(circle,rgba(80,155,255,0.20),rgba(80,155,255,0));"></div>
  <div class="s-wrap" style="text-align:center;padding-top:48px;">
    <div style="display:flex;justify-content:center;margin-bottom:14px;">
      <img src="assets/logo.png" style="width:68px;height:68px;border-radius:17px;box-shadow:0 10px 24px rgba(20,25,40,0.18);" />
    </div>
    <div style="font-size:19px;font-weight:700;letter-spacing:1px;">一域 <span style="color:#8E95A2;font-weight:600;font-size:14px;letter-spacing:2.5px;margin-left:4px;">ONEFIELD</span></div>
    <div style="font-size:42px;font-weight:800;letter-spacing:-1px;line-height:50px;margin-top:14px;color:#10131A;">不止于比赛</div>
    <div style="font-size:15px;line-height:23px;color:#5F6572;margin-top:10px;">Liquid Glass 液态玻璃美学 × 专业篮球数据体验</div>
    <div style="margin-top:16px;display:flex;justify-content:center;gap:8px;">
      <span class="glass-pill" style="font-size:11px;color:#10131A;padding:5px 11px;">实时赛程与胜率</span>
      <span class="glass-pill" style="font-size:11px;color:#10131A;padding:5px 11px;">虎扑社区热帖</span>
      <span class="glass-pill" style="font-size:11px;color:#10131A;padding:5px 11px;">球员深度数据</span>
    </div>
    <div style="display:flex;justify-content:center;margin-top:30px;position:relative;">
      {p1_inner}
      <div class="glass-pill" style="position:absolute;left:-4px;top:96px;font-size:11px;font-weight:600;color:#10131A;padding:8px 11px;">⚡ 前台实时刷新</div>
      <div class="glass-pill" style="position:absolute;right:-4px;bottom:110px;font-size:11px;font-weight:600;color:#C11010;padding:8px 11px;">◈ 液态玻璃悬浮底栏</div>
    </div>
  </div>
</div>'''

# Section 1: 看球 · 比分与胜率
s1 = f'''
<div class="s-wrap" style="height:770px;padding-top:34px;">
  <span class="eyebrow">01 · 比赛与胜率</span>
  <h2 class="sec-title">每场较量，心中有数</h2>
  <p class="sec-sub">ESPN 胜率曲线与模型预测，文字直播同步赛事脉络；<br/>比分与状态只在前台刷新，省电不打扰。</p>
  <div class="pair-row" style="margin-top:22px;">
    {phone(screen_detail(), 236, 500)}
    {phone(screen_matches(True), 236, 500)}
  </div>
</div>'''

# Section 2: 数据与球员
p_wemby = next(p for p in D["players"] if p["id"] == "5104157")
p_sga = next(p for p in D["players"] if p["id"] == "4278073")
s2 = f'''
<div class="s-wrap" style="height:770px;padding-top:26px;">
  <span class="eyebrow">02 · 数据与球员</span>
  <h2 class="sec-title">把数据，看得更深一层</h2>
  <p class="sec-sub">多维排名横滑宽表、球员赛季场均与生涯数据对比；<br/>合同薪资与荣誉档案，一目了然。</p>
  <div class="pair-row" style="margin-top:22px;">
    {phone(screen_standings(), 236, 500)}
    {phone(screen_player(p_wemby, "文班亚马", "文班", tab_idx=1), 236, 500)}
  </div>
</div>'''

# Section 3: 社区与交易
s3 = f'''
<div class="s-wrap" style="height:770px;padding-top:26px;">
  <span class="eyebrow">03 · 社区与交易</span>
  <h2 class="sec-title">不止比分，更有声浪</h2>
  <p class="sec-sub">篮球资讯按队直达，热帖讨论一键沉浸阅读；<br/>权威记者交易流言聚合，支持查看原文与即时通知。</p>
  <div class="pair-row" style="margin-top:22px;">
    {phone(screen_feed(), 236, 500)}
    {phone(screen_rumors(), 236, 500)}
  </div>
</div>'''

# Section 4: 液态玻璃体验与「我的」（左手机 + 右特性玻璃卡组）
def fic(path_d):
    return f'<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#C11010" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="{path_d}"/></svg>'
feat_cards = [
    (fic("M12 3c3.5 4.5 7 8.2 7 12a7 7 0 1 1-14 0c0-3.8 3.5-7.5 7-12Z"), "液态玻璃外观", "浅色 / 深色玻璃，多种主题色随心切换"),
    (fic("M12 3v18M3 12h18M6 6l12 12M18 6 6 18"), "一镜到底动效", "卡片无缝展开进入详情，流畅跟手"),
    (fic("M4 7c0-1.7 3.6-3 8-3s8 1.3 8 3-3.6 3-8 3-8-1.3-8-3Zm0 0v10c0 1.7 3.6 3 8 3s8-1.3 8-3V7"), "本地缓存清理", "图片与数据独立缓存，空间一键管理"),
    (fic("M12 3 4.5 6v5.5c0 4.6 3.2 8 7.5 9.5 4.3-1.5 7.5-4.9 7.5-9.5V6L12 3Z"), "纯净非商业", "专注看球与讨论本身，无商业打扰"),
]
feat_html = "".join(f'''
<div style="background:rgba(255,255,255,0.78);border:1px solid rgba(255,255,255,0.95);border-radius:20px;padding:12px 12px;box-shadow:0 6px 18px rgba(30,40,70,0.06);margin-bottom:10px;">
  <div style="font-size:18px;color:#C11010;margin-bottom:5px;">{ic}</div>
  <div style="font-size:13px;font-weight:700;color:#10131A;">{t}</div>
  <div style="font-size:10.5px;line-height:16px;color:#5F6572;margin-top:4px;">{d}</div>
</div>''' for ic, t, d in feat_cards)

s4 = f'''
<div class="s-wrap" style="height:720px;padding-top:26px;">
  <span class="eyebrow">04 · 体验与细节</span>
  <h2 class="sec-title">好看，更好用</h2>
  <p class="sec-sub">把繁琐留给代码，把顺手留给你。</p>
  <div style="display:flex;gap:16px;margin-top:22px;align-items:flex-start;">
    {phone(screen_me(), 236, 500)}
    <div style="flex:1;padding-top:8px;">
      {feat_html}
    </div>
  </div>
</div>'''

footer = f'''
<div style="height:230px;position:relative;text-align:center;padding-top:30px;">
  <div style="width:472px;height:1px;background:linear-gradient(90deg,transparent,rgba(120,130,150,0.28),transparent);margin:0 auto 24px;"></div>
  <img src="assets/logo.png" style="width:46px;height:46px;border-radius:12px;box-shadow:0 6px 16px rgba(20,25,40,0.12);" />
  <div style="font-size:17px;font-weight:700;margin-top:10px;">一域 ONEFIELD</div>
  <div style="font-size:13px;color:#5F6572;margin-top:4px;">不止于比赛 · Android 第三方客户端</div>
  <div style="font-size:10.5px;line-height:17px;color:#8E95A2;margin-top:14px;padding:0 30px;">个人非商业项目，与虎扑、ESPN、NBA 及其球队官方均无隶属或授权关系。<br/>界面数据为真实公开数据示例，内容版权归原权利人所有。</div>
</div>'''

# Fix s2 second phone: use SGA for comparison diversity? keep Wemby left stats, put SGA on S2? Use SGA in S2 right or both? Use SGA in left? Let's put Wemby in S2 right and SGA nowhere? Better put SGA in S4? Keep Wemby only once; put SGA in S1? Fine with Wemby only, but we fetched SGA — swap S2 right to Wemby and add SGA as second? Actually pair-row has 2 phones: standings + player. Put SGA in player card? Wembanyama 31.7 pts + 12.5 reb is flashier. Keep Wemby.

heights = [960, 770, 770, 770, 720, 230]
TOTAL_H = sum(heights)
# verify CSS explicit heights sum matches: hero 960, s1 770, s2 770, s3 770, s4 720, footer 230 -> 4220
body = f'<!DOCTYPE html><html lang="zh-CN"><head><meta charset="UTF-8"><style>{CSS}</style></head><body><div id="poster" style="height:{TOTAL_H}px;">{hero}{s1}{s2}{s3}{s4}{footer}</div></body></html>'
html_path = os.path.join(ROOT, "promo.html")
open(html_path, "w", encoding="utf-8").write(body)

CHROME = r"C:/Program Files/Google/Chrome/Application/chrome.exe"
raw_png = os.path.join(ROOT, "_raw_promo.png")
cmd = [
    CHROME, "--headless=new", "--disable-gpu", "--no-sandbox", "--hide-scrollbars",
    "--allow-file-access-from-files", "--virtual-time-budget=8000",
    "--force-device-scale-factor=2",
    f"--window-size=560,{TOTAL_H}",
    f"--screenshot={raw_png}",
    "file:///" + html_path.replace("\\", "/"),
]
subprocess.run(cmd, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=90)
im = Image.open(raw_png).convert("RGB")
print("raw size:", im.size, "expected:", (1120, TOTAL_H * 2))
w, h = 1120, TOTAL_H * 2
if im.size[0] < w or im.size[1] < h:
    raise RuntimeError(f"too small {im.size}")
final = im.crop((0, 0, w, h))
out_png = os.path.join(ROOT, "一域ONEFIELD_宣传长图_iOS27_1120x" + str(h) + ".png")
final.save(out_png, optimize=True)
print("SAVED:", out_png, final.size)
# also save 3 native-resolution inspection crops (not deliverables unless needed)
H3 = h // 3
for idx in range(3):
    final.crop((0, idx * H3, w, (idx + 1) * H3 if idx < 2 else h)).save(os.path.join(ROOT, f"_check_{idx+1}.png"))
