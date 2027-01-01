import os, sys, json, math, subprocess
from PIL import Image

sys.path.insert(0, r"C:/3.Personal/huJrs/.kimi-code/skills/yiyu-design-render/scripts")
from render_phone import render_phone, tabbar

OUT = r"C:/3.Personal/huJrs/prototype/nba-standings-design"
ASSETS = os.path.join(OUT, "assets")
os.makedirs(ASSETS, exist_ok=True)

def curl_get(url, ua):
    r = subprocess.run(["curl", "-sL", "-m", "15", "-A", ua, url], capture_output=True)
    return r.stdout

raw = curl_get(
    "https://site.web.api.espn.com/apis/v2/sports/basketball/nba/standings?region=us&lang=en&contentorigin=espn&season=2027&seasontype=2&level=3",
    "okhttp/4.12.0",
)
data = json.loads(raw.decode("utf-8"))
open(os.path.join(OUT, "raw_standings_2027.json"), "wb").write(raw)

DIV_CN = {
    "Atlantic": "大西洋", "AT": "大西洋",
    "Central": "中央", "CE": "中央",
    "Southeast": "东南", "SE": "东南",
    "Northwest": "西北", "NW": "西北",
    "Pacific": "太平洋", "PA": "太平洋",
    "Southwest": "西南", "SW": "西南",
}

def st_map(e):
    m = {}
    for s in e.get("stats", []):
        m[s.get("name")] = s
    return m

def sval(m, key):
    v = m.get(key, {}).get("displayValue")
    if v is None: return ""
    return str(v).strip()

def sdouble(m, key):
    v = m.get(key, {}).get("value")
    try: return float(v)
    except Exception: return 0.0

def fmt_gb(gb):
    if gb <= 0: return "-"
    return str(int(round(gb))) if abs(gb - round(gb)) < 1e-6 else f"{gb:.1f}"

def avg_diff(goal_diff, played):
    if played <= 0: return "—"
    r = round(goal_diff / played * 10.0) / 10.0
    if abs(r) < 0.05: r = 0.0
    return f"+{r:.1f}" if r > 0 else f"{r:.1f}"

all_rows = []
div_buckets = []
for conf in data["children"]:
    cabbr = conf.get("abbreviation", "")
    conf_cn = "东部" if cabbr == "East" else "西部"
    for div in conf.get("children", []):
        dname = div.get("name", "")
        d_cn = DIV_CN.get(div.get("abbreviation"), DIV_CN.get(dname, dname))
        d_rows = []
        for e in div.get("standings", {}).get("entries", []):
            t = e.get("team", {})
            m = st_map(e)
            abbr = t.get("abbreviation", "")
            logos = t.get("logos") or []
            logo_url = logos[0].get("href") if logos else f"https://a.espncdn.com/i/teamlogos/basketball/500/{abbr.lower()}.png"
            logo_url = logo_url.replace("http://", "https://")
            logo_file = f"assets/logo_{abbr.lower()}.png"
            lp = os.path.join(OUT, logo_file)
            if not os.path.exists(lp):
                content = curl_get(logo_url, "Mozilla/5.0")
                open(lp, "wb").write(content)
            try:
                im = Image.open(lp).convert("RGBA")
                im.thumbnail((96, 96), Image.LANCZOS)
                im.save(lp, "PNG")
            except Exception:
                Image.new("RGBA", (96, 96), (220, 224, 232, 255)).save(lp, "PNG")
            wp = m.get("winPercent", {}).get("value")
            w = int(float(m.get("wins", {}).get("value") or 0))
            l = int(float(m.get("losses", {}).get("value") or 0))
            played = w + l
            wr = float(wp) if wp is not None else (w / (w + l) if w + l else 0.0)
            gd = int(float(m.get("pointDifferential", {}).get("value") or 0))
            ppg = sval(m, "avgPointsFor") or "—"
            opp = sval(m, "avgPointsAgainst") or "—"
            # ESPN team short Chinese names map
            row = {
                "id": t.get("id"), "abbr": abbr, "nameEn": t.get("shortDisplayName") or t.get("displayName"),
                "conf": conf_cn, "div": d_cn, "w": w, "l": l, "wr": wr,
                "pct": f"{wr*100:.1f}%", "home": sval(m, "Home") or "—", "road": sval(m, "Road") or "—",
                "divRec": sval(m, "vs. Div.") or "—", "confRec": sval(m, "vs. Conf.") or "—",
                "ppg": ppg, "opp": opp, "diff": avg_diff(gd, played),
                "streak": sval(m, "streak") or "—", "l10": sval(m, "Last Ten Games") or "—",
                "logo": logo_file,
            }
            d_rows.append(row)
        d_rows.sort(key=lambda r: (-r["wr"], -r["w"], r["l"], r["abbr"]))
        lw, ll = d_rows[0]["w"], d_rows[0]["l"]
        for idx, r in enumerate(d_rows):
            r["rank"] = idx + 1
            gb = ((lw - r["w"]) + (r["l"] - ll)) / 2.0
            r["gb"] = fmt_gb(gb)
            all_rows.append(r)
        div_buckets.append({"conf": conf_cn, "div": d_cn, "rows": d_rows})

CN_NAME = {
    "BOS": "凯尔特人", "NYK": "尼克斯", "MIA": "热火", "DET": "活塞", "ORL": "魔术", "CLE": "骑士",
    "ATL": "老鹰", "PHI": "76人", "IND": "步行者", "CHA": "黄蜂", "TOR": "猛龙", "CHI": "公牛",
    "MIL": "雄鹿", "BKN": "篮网", "WAS": "奇才", "OKC": "雷霆", "DEN": "掘金", "MIN": "森林狼",
    "LAL": "湖人", "GSW": "勇士", "HOU": "火箭", "SAS": "马刺", "DAL": "独行侠", "PHX": "太阳",
    "MEM": "灰熊", "LAC": "快船", "POR": "开拓者", "SAC": "国王", "NOP": "鹈鹕", "UTA": "爵士",
}
CN_BY_ESPN_ID = {
    "1":"老鹰","2":"凯尔特人","3":"鹈鹕","4":"公牛","5":"骑士","6":"独行侠","7":"掘金","8":"活塞","9":"勇士","10":"火箭",
    "11":"步行者","12":"快船","13":"湖人","14":"热火","15":"雄鹿","16":"森林狼","17":"篮网","18":"尼克斯","19":"魔术","20":"76人",
    "21":"太阳","22":"开拓者","23":"国王","24":"马刺","25":"雷霆","26":"爵士","27":"奇才","28":"猛龙","29":"灰熊","30":"黄蜂",
}
for r in all_rows:
    r["nameCn"] = CN_BY_ESPN_ID.get(str(r["id"]), r["nameEn"])

def rank_group(rows):
    rows = sorted(rows, key=lambda r: (-r["wr"], -r["w"], r["l"], r["abbr"]))
    out = []
    lw, ll = rows[0]["w"], rows[0]["l"]
    for i, r in enumerate(rows):
        r2 = dict(r)
        r2["rank"] = i + 1
        r2["gb"] = fmt_gb(((lw - r2["w"]) + (r2["l"] - ll)) / 2.0)
        out.append(r2)
    return out

east = rank_group([r for r in all_rows if r["conf"] == "东部"])
west = rank_group([r for r in all_rows if r["conf"] == "西部"])
league = rank_group(all_rows)
atl_div = div_buckets[0]

COLS = [
    ("胜", "w"), ("负", "l"), ("胜率", "pct"), ("胜差", "gb"),
    ("主场", "home"), ("客场", "road"), ("赛区内", "divRec"), ("联盟内", "confRec"),
    ("得分", "ppg"), ("失分", "opp"), ("净胜", "diff"), ("走势", "streak"), ("近10场", "l10"),
]

EXTRA_CSS = """
.bottom-scrim{z-index:25;}
.tabbar{z-index:30;}
.ch-bar{margin:0;height:44px;position:absolute;left:16px;right:16px;top:84px;}
.scroll-hint-fade{position:absolute;right:0;top:0;bottom:0;width:34px;background:linear-gradient(90deg,rgba(255,255,255,0),rgba(255,255,255,0.98) 85%);pointer-events:none;}
.tcell{height:44px;display:flex;align-items:center;justify-content:center;font-size:12px;font-variant-numeric:tabular-nums;white-space:nowrap;flex:none;color:#10141F;}
.thead{font-size:11px;color:#7A808B;font-weight:500;}
"""

TROPHY_SVG = '<svg width="20" height="20" viewBox="0 0 24 24"><path fill="#D93025" d="M6 3h12v2h3v4a4 4 0 0 1-4 4h-.3A6 6 0 0 1 13 16.8V19h4v2H7v-2h4v-2.2A6 6 0 0 1 7.3 13H7a4 4 0 0 1-4-4V5h3V3zm-1 4v2a2 2 0 0 0 2 2V7H5zm14 0h-2v4a2 2 0 0 0 2-2V7z"/></svg>'
REFRESH_SVG = '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="#10141F" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="M20 11a8 8 0 1 0-2.3 6.3"/><path d="M20 4v7h-7"/></svg>'
CHEV = '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#8E949E" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="m9 5 7 7-7 7"/></svg>'

def top_chrome():
    chans = "".join(f'<div class="ch-cell{" on" if i==0 else ""}">{c}</div>' for i, c in enumerate(["NBA", "英超", "西甲", "德甲", "意甲", "欧冠"]))
    return f'''
    <div style="position:absolute;left:0;right:0;top:24px;height:56px;padding:0 16px;display:flex;align-items:center;justify-content:space-between;">
      <span style="font-size:24px;font-weight:700;">数据</span>
      <div class="rbtn">{REFRESH_SVG}</div>
    </div>
    <div class="ch-bar">{chans}</div>
    '''

def seg_html(on_idx):
    labels = ["总榜", "东西部", "赛区"]
    cells = []
    for i, lb in enumerate(labels):
        on = (i == on_idx)
        st = 'background:#F9FAFD;color:#C11010;font-weight:600;border:1px solid #C4D0E2;box-shadow:0 1px 3px rgba(16,24,32,0.08);' if on else 'color:#10141F;font-weight:500;border:1px solid transparent;'
        cells.append(f'<div style="flex:1;border-radius:15px;display:flex;align-items:center;justify-content:center;font-size:13px;{st}">{lb}</div>')
    return f'<div style="height:36px;background:rgba(118,118,128,0.12);border-radius:18px;padding:3px;display:flex;gap:2px;">{"".join(cells)}</div>'

def label_dropdown_row():
    return f'''
    <div style="height:44px;padding:0 4px;display:flex;align-items:center;justify-content:space-between;">
      <span style="font-size:16px;line-height:21px;font-weight:600;color:#10141F;">球队排名</span>
      <div style="height:38px;border-radius:19px;background:#F9FAFD;border:1px solid #C4D0E2;padding:0 10px;display:flex;align-items:center;gap:4px;">
        <span style="font-size:13px;font-weight:600;color:#10141F;font-variant-numeric:tabular-nums;">2026-27</span>
        <span style="font-size:11px;color:#7A808B;">▾</span>
      </div>
    </div>'''

east_top = east[0]["nameCn"]
west_top = west[0]["nameCn"]
sim_card = f'''
<div class="glass-card" style="height:64px;padding:0 16px;display:flex;align-items:center;">
  <div style="width:36px;height:36px;border-radius:10px;background:#FFFFFF;display:flex;align-items:center;justify-content:center;flex:none;">{TROPHY_SVG}</div>
  <div style="width:14px;flex:none;"></div>
  <div style="flex:1;min-width:0;">
    <div style="display:flex;align-items:center;gap:8px;white-space:nowrap;">
      <span style="font-size:15px;font-weight:600;color:#10141F;">季后赛模拟对阵</span>
      <span style="font-size:11px;color:#C11010;font-weight:500;">附加赛 · 首轮推演</span>
    </div>
    <div style="font-size:11.5px;color:#5A6069;margin-top:3px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">当前第 1：东 · {east_top} / 西 · {west_top}</div>
  </div>
  <div style="flex:none;">{CHEV}</div>
</div>'''

def cell_color(val_key, idx):
    if val_key == "diff":
        return ""  # handled inline
    if val_key in ("w", "pct"):
        return "font-weight:600;color:#10141F;"
    if val_key in ("l", "gb"):
        return "color:#4A505B;"
    if val_key == "streak":
        return "font-weight:600;color:#10141F;"
    return "color:#10141F;"

def table_rows_html(rows, col_start, col_count, bar_mode="conf", row_h=48):
    html = []
    for r in rows:
        if bar_mode == "conf":
            bar = "#C11010" if 1 <= r["rank"] <= 6 else ("#C9972B" if 7 <= r["rank"] <= 10 else "transparent")
        else:
            bar = "transparent"
        rank_bold = "font-weight:600;color:#10141F;" if (bar_mode != "none" and r["rank"] <= 6) or r["rank"] <= 3 else "color:#4A505B;"
        cells = []
        for h, k in COLS[col_start:col_start + col_count]:
            val = r[k]
            extra = cell_color(k, col_start)
            if k == "diff":
                if str(val).startswith("+"):
                    extra = "color:#178A4C;"
                elif str(val).startswith("-") and val != "-0.0":
                    extra = "color:#D93025;"
            cells.append(f'<div class="tcell" style="width:42px;{extra}">{val}</div>')
        html.append(f'''
        <div style="height:{row_h}px;display:flex;align-items:center;border-top:0.5px solid rgba(16,20,31,0.06);">
          <div style="width:131px;flex:none;display:flex;align-items:center;">
            <div style="width:3px;height:16px;border-radius:2px;background:{bar};flex:none;"></div>
            <div style="width:6px;flex:none;"></div>
            <div style="width:24px;text-align:center;font-size:12px;font-variant-numeric:tabular-nums;flex:none;{rank_bold}">{r["rank"]}</div>
            <img src="{r["logo"]}" style="width:24px;height:24px;object-fit:contain;flex:none;" />
            <div style="width:6px;flex:none;"></div>
            <div style="width:68px;font-size:13px;font-weight:500;color:#10141F;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">{r["nameCn"]}</div>
          </div>
          <div style="width:195px;flex:none;overflow:hidden;"><div style="display:flex;align-items:center;width:max-content;">{"".join(cells)}</div></div>
        </div>''')
    return "".join(html)

def table_header_html(col_start, col_count):
    cells = "".join(f'<div class="tcell thead" style="width:42px;">{h}</div>' for h, _ in COLS[col_start:col_start + col_count])
    return f'''
    <div style="height:30px;display:flex;align-items:center;border-bottom:0.5px solid #D8DFE8;">
      <div style="width:131px;flex:none;display:flex;align-items:center;">
        <div style="width:9px;flex:none;"></div>
        <div style="width:24px;text-align:center;" class="tcell thead">#</div>
        <div style="width:30px;flex:none;"></div>
        <div style="font-size:11px;color:#7A808B;">球队</div>
      </div>
      <div style="width:195px;flex:none;overflow:hidden;"><div style="display:flex;align-items:center;width:max-content;">{cells}</div></div>
    </div>'''

def conf_card(title, rows, col_start=0, col_count=6, bar_mode="conf", row_h=48, note=None, tag=None, fade=True):
    tag_html = f'<span style="font-size:11px;color:#5A6069;background:rgba(118,118,128,0.10);border-radius:6px;padding:2px 7px;font-weight:500;">{tag}</span>' if tag else ''
    note_html = f'<div style="font-size:11px;color:#7A808B;margin-top:7px;line-height:15px;">{note}</div>' if note else ''
    return f'''
    <div class="glass-card" style="padding:12px;position:relative;">
      <div style="display:flex;align-items:center;justify-content:space-between;height:24px;margin-bottom:4px;">
        <span style="font-size:15px;font-weight:600;color:#10141F;">{title}</span>{tag_html}
      </div>
      <div style="position:relative;overflow:hidden;">
        {table_header_html(col_start, col_count)}
        {table_rows_html(rows, col_start, col_count, bar_mode, row_h)}
        {'<div class="scroll-hint-fade"></div>' if fade else ''}
      </div>
      {note_html}
    </div>'''

def page_shell(inner_html, seg_idx=1, include_chrome=True, top_offset=136):
    body = ""
    if include_chrome:
        body += label_dropdown_row() + sim_card + seg_html(seg_idx)
    body += f'<div style="margin-top:10px;height:456px;overflow:hidden;">{inner_html}</div>'
    return top_chrome() + f'<div style="position:absolute;left:16px;right:16px;top:{top_offset}px;display:flex;flex-direction:column;">{body}</div>' + tabbar(2)

# 01 东西部默认左半
c1 = conf_card("东部联盟", east[:6], col_start=0, col_count=5, bar_mode="conf", row_h=48,
               note="可左右滑动查看全部 13 列 · 点击球队进入球队详情") + f'<div style="height:12px;"></div>' + conf_card("西部联盟", west[:3], col_start=0, col_count=5, bar_mode="conf", row_h=48)
render_phone(page_shell(c1, seg_idx=1), os.path.join(OUT, "01_东西部_默认左半列_1440x3200.png"), EXTRA_CSS)

# 02 13列全览 + 右半横滑位置
r0 = east[0]
sample_chips = []
for h, k in COLS:
    sample_chips.append(f'''<div style="width:42px;height:48px;border-radius:10px;background:rgba(118,118,128,0.08);display:flex;flex-direction:column;align-items:center;justify-content:center;flex:none;">
      <span style="font-size:10.5px;color:#5A6069;">{h}</span>
      <span style="font-size:11px;font-weight:600;color:#10141F;margin-top:3px;font-variant-numeric:tabular-nums;">{r0[k]}</span>
    </div>''')
chips_rows = '<div style="display:flex;gap:4px;">' + "".join(sample_chips[:7]) + '</div><div style="height:7px;"></div><div style="display:flex;gap:4px;">' + "".join(sample_chips[7:]) + '</div>'
overview_card = f'''
<div class="glass-card" style="padding:12px;">
  <div style="display:flex;align-items:center;justify-content:space-between;height:22px;margin-bottom:10px;">
    <span style="font-size:15px;font-weight:600;">13 列顺序速览</span>
    <span style="font-size:11px;color:#7A808B;">示例：东部第 1 · {r0["nameCn"]}</span>
  </div>
  {chips_rows}
</div>'''
# 右端横滑窗口：固定球队列 + 从得分(index 8)起到近10场(index 12)共 5 列宽210px，略超195，放 offset=8 前 4.5 列 -> 用 col_start=8, col_count=5 超出卡片隐藏由 overflow 处理（父层已 overflow:hidden 且 fade）
c2 = overview_card + '<div style="height:10px;"></div>' + conf_card("东部联盟 · 横滑后露出", east[:4], col_start=6, col_count=6, bar_mode="conf", row_h=44, note="赛区内＝分赛区战绩 · 联盟内＝联盟内战绩", fade=True)
# 限制第二张卡行高/内边距防超出，或只放 3 行即可
render_phone(page_shell(c2, seg_idx=1), os.path.join(OUT, "02_13列全览与右半横滑_1440x3200.png"), EXTRA_CSS)

# 03 总榜
c3 = conf_card("全联盟 30 队 · 按胜率排序", league[:7], col_start=0, col_count=5, bar_mode="none", row_h=48,
               note="胜差相对全联盟第 1 名计算 · 左右滑看 13 列 · 上下滚动看满 30 队", tag="不分东西部")
render_phone(page_shell(c3, seg_idx=0), os.path.join(OUT, "03_总榜_30队总排名_1440x3200.png"), EXTRA_CSS)

# 04 赛区
div_cards = []
for b in div_buckets[:2]:
    div_cards.append(conf_card(f'{b["div"]}赛区', b["rows"], col_start=0, col_count=5, bar_mode="none", row_h=40,
                               tag=b["conf"], fade=False, note="名次与胜差按本赛区内战绩计算"))
c4 = ('<div style="display:flex;flex-direction:column;gap:10px;">' + div_cards[0] + div_cards[1] + '</div>')
render_phone(page_shell(c4, seg_idx=2), os.path.join(OUT, "04_赛区_六大赛区_1440x3200.png"), EXTRA_CSS)

# 05 赛季下拉展开
seasons = [f"{y-1}-{str(y%100).zfill(2)}" for y in range(2027, 2017, -1)]
menu_items = []
for i, s in enumerate(seasons):
    sel = (i == 0)
    ck = '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="#10141F" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"><path d="m5 12 5 5 9-10"/></svg>' if sel else ""
    menu_items.append(f'<div style="height:42px;display:flex;align-items:center;gap:6px;padding:0 2px;"><div style="width:14px;display:flex;align-items:center;justify-content:center;flex:none;">{ck}</div><span style="font-size:14px;color:#10141F;font-weight:500;font-variant-numeric:tabular-nums;">{s}</span></div>')
popup = f'''
<div style="position:absolute;left:252px;top:186px;width:116px;height:360px;overflow:hidden;background:rgba(255,255,255,0.98);border:0.5px solid #D0D8E4;border-radius:32px;box-shadow:0 10px 28px rgba(16,24,40,0.14);padding:10px 8px;box-sizing:border-box;z-index:40;">
  {"".join(menu_items)}
  <div style="position:absolute;left:0;right:0;bottom:0;height:30px;background:linear-gradient(180deg,rgba(255,255,255,0),rgba(255,255,255,0.98) 85%);border-radius:0 0 32px 32px;"></div>
</div>'''
render_phone(page_shell(c1, seg_idx=1) + popup, os.path.join(OUT, "05_赛季下拉展开_1440x3200.png"), EXTRA_CSS)
print("DONE rendering 5 images")
