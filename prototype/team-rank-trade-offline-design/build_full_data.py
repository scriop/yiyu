import os
import sys
import json
import subprocess
from PIL import Image

sys.path.insert(0, r"C:/3.Personal/huJrs/.kimi-code/skills/yiyu-design-render/scripts")
from render_phone import BASE_CSS, STATUS_BAR, HOME_BAR, tabbar

OUT = r"C:/3.Personal/huJrs/prototype/team-rank-trade-offline-design/full-data-page"
ROOT = r"C:/3.Personal/huJrs"
CHROME = r"C:/Program Files/Google/Chrome/Application/chrome.exe"
SCALE = 3.75
W_PX = 1440
H_DP = 3200 / 3.75  # 853.3333

CN = {
    "ATL": "老鹰", "BOS": "凯尔特人", "NO": "鹈鹕", "CHI": "公牛", "CLE": "骑士", "DAL": "独行侠",
    "DEN": "掘金", "DET": "活塞", "GS": "勇士", "HOU": "火箭", "IND": "步行者", "LAC": "快船",
    "LAL": "湖人", "MIA": "热火", "MIL": "雄鹿", "MIN": "森林狼", "BKN": "篮网", "NY": "尼克斯",
    "ORL": "魔术", "PHI": "76人", "PHX": "太阳", "POR": "开拓者", "SAC": "国王", "SA": "马刺",
    "OKC": "雷霆", "UTAH": "爵士", "WSH": "奇才", "TOR": "猛龙", "MEM": "灰熊", "CHA": "黄蜂",
}


def logo_img(path, size=24):
    return f'<img src="{path}" style="width:{size}px;height:{size}px;border-radius:50%;object-fit:contain;flex:none;background:#fff;" />'


def load_conferences():
    d = json.load(open(os.path.join(ROOT, "prototype/nba-standings-design/raw_standings_2027.json"), encoding="utf-8"))
    conf_rows = {}
    for conf in d["children"]:
        cabbr = conf.get("abbreviation", "")
        conf_cn = "东部联盟" if cabbr == "East" else "西部联盟"
        rows = []
        for div in conf.get("children", []):
            for e in div.get("standings", {}).get("entries", []):
                t = e.get("team", {})
                abbr = t.get("abbreviation", "")
                sm = {s["name"]: s for s in e.get("stats", []) if "name" in s}

                def fv(k, default=0.0):
                    try:
                        return float(sm.get(k, {}).get("value", default))
                    except Exception:
                        return default

                def dv(k, default="—"):
                    v = sm.get(k, {}).get("displayValue")
                    return str(v) if v is not None and str(v).strip() != "" else default

                w = int(fv("wins"))
                l = int(fv("losses"))
                wp = fv("winPercent", w / (w + l) if w + l else 0.0)
                rows.append({
                    "abbr": abbr, "cn": CN.get(abbr, abbr), "logo": f"assets/logo_{abbr.lower()}.png",
                    "w": w, "l": l, "pct": wp, "wr_txt": f"{wp:.3f}".lstrip("0") if wp < 1 else "1.000",
                    "home": dv("Home"), "away": dv("Road"), "strk": dv("streak"), "l10": dv("Last Ten Games"),
                })
        rows.sort(key=lambda r: (-round(r["pct"], 6), -r["w"], r["l"]))
        lw, ll = rows[0]["w"], rows[0]["l"]
        for i, r in enumerate(rows):
            r["rank"] = i + 1
            gb = ((lw - r["w"]) + (r["l"] - ll)) / 2.0
            if gb <= 0:
                r["gb"] = "-"
            elif abs(gb - round(gb)) < 1e-6:
                r["gb"] = str(int(round(gb)))
            else:
                r["gb"] = f"{gb:.1f}"
            # 13 列扩展列（除 rank 外的右侧 13 列）
            r["cols13"] = [str(r["w"]), str(r["l"]), r["wr_txt"], r["gb"], r["home"], r["away"], "—", "—", "—", "—", "—", r["strk"], r["l10"]]
        conf_rows[conf_cn] = rows
    return conf_rows


CONF = load_conferences()


def render_html_to_png(html, out_png, win_h_dp, transparent=False):
    html_path = out_png + ".html"
    doc = f"<!DOCTYPE html><html lang='zh-CN'><head><meta charset='UTF-8'><style>{BASE_CSS}\nhtml,body{{background:{'transparent' if transparent else '#F2F2F7'};}}</style></head><body>{html}</body></html>"
    open(html_path, "w", encoding="utf-8").write(doc)
    cmd = [
        CHROME, "--headless=new", "--disable-gpu", "--no-sandbox", "--hide-scrollbars",
        "--allow-file-access-from-files", "--virtual-time-budget=6000",
        f"--force-device-scale-factor={SCALE}",
        f"--window-size=384,{int(round(win_h_dp))}",
    ]
    if transparent:
        cmd.append("--default-background-color=00000000")
    cmd += [f"--screenshot={out_png}", "file:///" + html_path.replace("\\", "/")]
    subprocess.run(cmd, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=90)
    im = Image.open(out_png).convert("RGBA")
    return im


STAND_EXTRA = """
.stand-card{background:rgba(255,255,255,0.97);border:0.5px solid #CFD8E4;border-radius:20px;padding:12px;width:352px;}
.stand-card td{height:48px;font-size:12px;text-align:center;font-variant-numeric:tabular-nums;white-space:nowrap;color:#10141F;}
.stand-card th{height:30px;font-size:11px;font-weight:500;color:#616975;text-align:center;white-space:nowrap;}
"""

# 球队榜 12 列定义（复用 build_design 里的逻辑）
BYTEAM_JSON = json.load(open(os.path.join(ROOT, "app/src/test/resources/fixtures/byteam_lakers_sample.json"), encoding="utf-8"))
CAT_NAMES = {}
for c in BYTEAM_JSON["categories"]:
    ns = c.get("names") or []
    if ns and c["name"] not in CAT_NAMES:
        CAT_NAMES[c["name"]] = ns

BROWS = []
for t in BYTEAM_JSON["teams"]:
    abbr = t["team"].get("abbreviation", "")
    m = {}
    filled = set()
    for tc in t.get("categories", []):
        cn = tc.get("name", "")
        if not cn or cn in filled or tc.get("splitId", "0") == "900":
            continue
        ns = CAT_NAMES.get(cn)
        vals = tc.get("values") or []
        if not ns or len(vals) != len(ns):
            continue
        for k, v in zip(ns, vals):
            try:
                m[k] = float(v)
            except Exception:
                pass
        filled.add(cn)
    pts = m.get("avgPoints")
    diff = m.get("avgPointsDifferential")
    pa = (pts - diff) if pts is not None and diff is not None else None
    BROWS.append({
        "abbr": abbr, "cn": CN.get(abbr, abbr), "logo": f"assets/logo_{abbr.lower()}.png",
        "pts": pts, "pa": pa, "diff": diff, "fg": m.get("fieldGoalPct"), "tp": m.get("threePointFieldGoalPct"),
        "ft": m.get("freeThrowPct"), "reb": m.get("avgRebounds"), "ast": m.get("avgAssists"),
        "stl": m.get("avgSteals"), "blk": m.get("avgBlocks"), "to": m.get("avgTurnovers"), "gp": int(m.get("gamesPlayed") or 0),
    })

B_COLS = [
    ("得分", "pts", "num"), ("失分", "pa", "num"), ("净胜", "diff", "signed"), ("投篮", "fg", "pct"),
    ("三分", "tp", "pct"), ("罚球", "ft", "pct"), ("篮板", "reb", "num"), ("助攻", "ast", "num"),
    ("抢断", "stl", "num"), ("盖帽", "blk", "num"), ("失误", "to", "num"), ("场次", "gp", "int"),
]


def fmt_b(v, kind):
    if v is None:
        return "—"
    if kind == "pct":
        return f"{v:.1f}%"
    if kind == "signed":
        s = f"{v:+.1f}"
        return "+0.0" if s == "-0.0" else s
    if kind == "int":
        return str(int(v))
    return f"{v:.1f}"


def standing_card(title, rows):
    col_headers = ["胜", "负", "胜率", "胜差", "主场", "客场", "赛区内", "联盟内", "得分", "失分", "净胜", "走势", "近10场"]
    ths = "".join(f'<th style="width:42px;">{h}</th>' for h in col_headers)
    body_rows = ""
    for r in rows:
        if r["rank"] == 7:
            body_rows += '<tr><td colspan="14" style="height:24px;text-align:left;font-size:11px;color:#616975;background:rgba(16,24,32,0.03);"><div style="display:flex;align-items:center;height:24px;"><span style="width:9px;display:inline-block;"></span>附加赛区（第 7–10 名）</div></td></tr>'
        if r["rank"] == 11:
            body_rows += '<tr><td colspan="14" style="height:24px;text-align:left;font-size:11px;color:#616975;border-top:0.5px solid rgba(16,24,32,0.08);"><div style="display:flex;align-items:center;height:24px;"><span style="width:9px;display:inline-block;"></span>附加赛资格线以下</div></td></tr>'
        bar = "#C11010" if r["rank"] <= 6 else ("#C98A00" if r["rank"] <= 10 else "transparent")
        left = (
            f'<div style="width:131px;display:flex;align-items:center;flex:none;height:48px;">'
            f'<span style="width:3px;height:16px;border-radius:2px;background:{bar};margin-left:0;display:inline-block;"></span>'
            f'<span style="width:6px;flex:none;"></span>'
            f'<span style="width:24px;text-align:center;font-size:12px;color:{"#10141F" if r["rank"] <= 6 else "#616975"};font-weight:{"700" if r["rank"] <= 6 else "500"};font-variant-numeric:tabular-nums;">{r["rank"]}</span>'
            f'{logo_img(r["logo"], 24)}<span style="width:6px;flex:none;"></span>'
            f'<span style="width:68px;font-size:12px;font-weight:500;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;" class="ell">{r["cn"]}</span></div>'
        )
        tds = "".join(f'<div style="width:42px;text-align:center;font-size:12px;font-variant-numeric:tabular-nums;color:#10141F;height:48px;line-height:48px;flex:none;">{v}</div>' for v in r["cols13"])
        body_rows += (
            f'<div style="display:flex;align-items:center;height:48px;border-top:0.5px solid rgba(16,24,32,0.06);">'
            + left + f'<div style="width:197px;overflow:hidden;flex:none;display:flex;">{tds}</div></div>'
        )
    th_left = (
        '<div style="width:131px;display:flex;align-items:center;height:30px;flex:none;">'
        '<span style="width:9px;flex:none;"></span><span style="width:24px;text-align:center;font-size:11px;color:#616975;">#</span>'
        '<span style="width:30px;flex:none;"></span><span style="width:68px;font-size:11px;color:#616975;">球队</span></div>'
    )
    ths_divs = "".join(f'<div style="width:42px;text-align:center;font-size:11px;color:#616975;height:30px;line-height:30px;flex:none;">{h}</div>' for h in col_headers)
    head_row = (
        '<div style="display:flex;align-items:center;height:30px;margin-top:8px;">'
        + th_left + f'<div style="width:197px;overflow:hidden;flex:none;display:flex;">{ths_divs}</div></div>'
    )
    return (
        '<div class="stand-card">'
        f'<div style="height:28px;display:flex;align-items:center;justify-content:space-between;"><span style="font-size:15px;font-weight:600;">{title}</span></div>'
        + head_row + body_rows
        + '<div style="font-size:11px;line-height:16px;color:#616975;margin-top:8px;">走势 W=连胜、L=连败 · 赛区内/联盟内为对应战绩范围 · 左右滑动查看全部 13 列</div></div>'
    )


def build_blocks():
    blocks = []  # list of (html, exact_height_dp)

    def add(h, height_dp):
        blocks.append((h, height_dp))

    # 1. ld_nba_stand_cap 44
    add(
        '<div style="height:44px;padding:0 4px;display:flex;align-items:center;justify-content:space-between;">'
        '<span style="font-size:16px;line-height:21px;font-weight:600;">球队排名</span>'
        '<div style="height:32px;border-radius:16px;background:#F9FAFD;border:1px solid #C4D0E2;padding:0 10px;display:flex;align-items:center;gap:4px;font-size:13px;font-weight:600;">2026-27<span style="font-size:11px;color:#616975;font-weight:400;">▾</span></div></div>',
        44,
    )
    # 2. playoff sim entry 64
    east1 = CONF["东部联盟"][0]["cn"]
    west1 = CONF["西部联盟"][0]["cn"]
    trophy = '<svg width="20" height="20" viewBox="0 0 24 24" fill="#D93025"><path d="M7 3h10v3h3v3c0 2.5-2 4.3-4.4 4.6A5.5 5.5 0 0 1 13 17v2h4v2H7v-2h4v-2a5.5 5.5 0 0 1-2.6-3.4C6 13.3 4 11.5 4 9V6h3V3zm-1 5v1c0 1.2.7 2.2 1.8 2.6C7.3 9.6 7 7.8 7 6H6zm12 0h-1c0 1.8-.3 3.6-.8 3.6C17.3 11.2 18 10.2 18 9V8z"/></svg>'
    add(
        '<div class="glass-card" style="height:64px;padding:0 16px;display:flex;align-items:center;">'
        '<div style="width:36px;height:36px;border-radius:10px;background:#FFFFFF;display:flex;align-items:center;justify-content:center;flex:none;border:0.5px solid #EDF0F5;">' + trophy + '</div>'
        '<div style="margin-left:14px;flex:1;min-width:0;">'
        '<div style="display:flex;align-items:center;gap:6px;"><span style="font-size:15px;font-weight:600;">季后赛模拟对阵</span><span style="font-size:11px;color:#C11010;font-weight:500;">附加赛 · 首轮推演</span></div>'
        f'<div style="font-size:11px;line-height:16px;color:#616975;margin-top:2px;">当前第 1：东 · {east1} / 西 · {west1}</div></div>'
        '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#616975" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 5l7 7-7 7"/></svg></div>',
        64,
    )
    # 3. ld_nba_stand_view_seg 38
    add(
        '<div style="height:38px;border-radius:19px;background:rgba(120,120,128,0.11);padding:3px;display:flex;gap:3px;">'
        '<div style="flex:1;display:flex;align-items:center;justify-content:center;font-size:13px;">总榜</div>'
        '<div style="flex:1;display:flex;align-items:center;justify-content:center;font-size:13px;font-weight:600;color:#C11010;background:#F9FAFD;border-radius:16px;border:1px solid #C4D0E2;">东西部</div>'
        '<div style="flex:1;display:flex;align-items:center;justify-content:center;font-size:13px;">赛区</div></div>',
        38,
    )
    # 4. east + west full cards
    east_html = standing_card("东部联盟", CONF["东部联盟"])
    west_html = standing_card("西部联盟", CONF["西部联盟"])
    # 计算 stand_card 精确高度：padding 12*2 + title 28 + head 30+mt8 + 15*48 + 2*24(附加标签) + note(mt8 + 16*2? 文案单行或两行估算)
    # 注意 note 文案约 40 字，在 328-24 宽下 11px 每行约 28 字会折 2 行 = 32px 高！用固定单行文案避免高度估算误差：不拆行，估算 2 行 32px
    # 更准确：直接用 Chrome 实测每个 block 高度！下面改用 JS-free 固定块高度 + 预渲染测量法。
    blocks_tmp = []
    return blocks_tmp


# 用精确固定高度重写 east/west 卡：note 固定单行文本（或给定固定高度容器）保证 Python 高度精确
def standing_card_exact(title, rows):
    col_headers = ["胜", "负", "胜率", "胜差", "主场", "客场", "赛区内", "联盟内", "得分", "失分", "净胜", "走势", "近10场"]
    body_rows = ""
    for r in rows:
        if r["rank"] == 7:
            body_rows += '<div style="height:24px;display:flex;align-items:center;font-size:11px;color:#616975;background:rgba(16,24,32,0.03);"><span style="display:inline-block;width:9px;"></span>附加赛区（第 7–10 名）</div>'
        if r["rank"] == 11:
            body_rows += '<div style="height:24px;display:flex;align-items:center;font-size:11px;color:#616975;border-top:0.5px solid rgba(16,24,32,0.08);"><span style="display:inline-block;width:9px;"></span>附加赛资格线以下</div>'
        bar = "#C11010" if r["rank"] <= 6 else ("#C98A00" if r["rank"] <= 10 else "transparent")
        left = (
            f'<div style="width:131px;display:flex;align-items:center;flex:none;height:48px;">'
            f'<span style="width:3px;height:16px;border-radius:2px;background:{bar};display:inline-block;"></span>'
            f'<span style="width:6px;flex:none;"></span>'
            f'<span style="width:24px;text-align:center;font-size:12px;color:{"#10141F" if r["rank"] <= 6 else "#616975"};font-weight:{"700" if r["rank"] <= 6 else "500"};font-variant-numeric:tabular-nums;">{r["rank"]}</span>'
            f'{logo_img(r["logo"], 24)}<span style="width:6px;flex:none;"></span>'
            f'<span style="width:68px;font-size:12px;font-weight:500;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">{r["cn"]}</span></div>'
        )
        tds = "".join(f'<div style="width:42px;text-align:center;font-size:12px;font-variant-numeric:tabular-nums;color:#10141F;height:48px;line-height:48px;flex:none;">{v}</div>' for v in r["cols13"])
        body_rows += f'<div style="display:flex;align-items:center;height:48px;border-top:0.5px solid rgba(16,24,32,0.06);">{left}<div style="width:197px;overflow:hidden;flex:none;display:flex;">{tds}</div></div>'
    th_left = (
        '<div style="width:131px;display:flex;align-items:center;height:30px;flex:none;">'
        '<span style="width:9px;flex:none;"></span><span style="width:24px;text-align:center;font-size:11px;color:#616975;">#</span>'
        '<span style="width:30px;flex:none;"></span><span style="width:68px;font-size:11px;color:#616975;">球队</span></div>'
    )
    ths_divs = "".join(f'<div style="width:42px;text-align:center;font-size:11px;color:#616975;height:30px;line-height:30px;flex:none;">{h}</div>' for h in col_headers)
    head_row = f'<div style="display:flex;align-items:center;height:30px;margin-top:6px;">{th_left}<div style="width:197px;overflow:hidden;flex:none;display:flex;">{ths_divs}</div></div>'
    # 高度精确：12*2 pad + 24 title + 6+30 head + (15*48 + 2*24) body + 6+18 note = 24+24+36+768+24 = 876
    return (
        '<div class="stand-card" style="height:876px;overflow:hidden;position:relative;">'
        f'<div style="height:24px;display:flex;align-items:center;font-size:15px;font-weight:600;">{title}</div>'
        + head_row + body_rows
        + '<div style="height:18px;line-height:18px;font-size:11px;color:#616975;margin-top:6px;white-space:nowrap;">左右滑动查看全部 13 列 · 色条为季后赛/附加赛分区</div>' + '<div style="position:absolute;right:0;top:0;bottom:0;width:26px;background:linear-gradient(90deg,rgba(255,255,255,0),rgba(255,255,255,0.96) 90%);pointer-events:none;"></div></div>'
    )


def team_board_filter():
    return (
        '<div style="height:44px;display:flex;align-items:center;justify-content:space-between;">'
        '<div style="height:32px;border-radius:16px;background:#F9FAFD;border:1px solid #C4D0E2;padding:0 10px;display:flex;align-items:center;gap:4px;font-size:13px;font-weight:600;">2026-27<span style="font-size:11px;color:#616975;font-weight:400;">▾</span></div>'
        '<div style="height:32px;width:176px;border-radius:16px;background:rgba(120,120,128,0.12);padding:2px;display:flex;">'
        '<div style="flex:1;border-radius:14px;background:#F9FAFD;border:1px solid #E0E5EE;color:#C11010;font-size:12px;font-weight:600;display:flex;align-items:center;justify-content:center;">常规赛</div>'
        '<div style="flex:1;color:#616975;font-size:12px;display:flex;align-items:center;justify-content:center;">季后赛</div></div></div>',
        44,
    )


def team_board_card(sort_key="pts"):
    rows_sorted = sorted([r for r in BROWS if r.get(sort_key) is not None], key=lambda r: -r[sort_key])
    inner_right_w = len(B_COLS) * 51
    head_cells = []
    for label, k, kind in B_COLS:
        active = k == sort_key
        head_cells.append(
            f'<div style="width:51px;text-align:center;font-size:11px;height:34px;line-height:34px;flex:none;color:{"#C11010" if active else "#616975"};font-weight:{"600" if active else "500"};">{label + " ↓" if active else label}</div>'
        )
    th_left = (
        '<div style="width:128px;display:flex;align-items:center;height:34px;flex:none;">'
        '<span style="width:20px;text-align:center;font-size:11px;color:#616975;">#</span>'
        '<span style="width:38px;flex:none;"></span><span style="font-size:11px;color:#616975;">球队</span></div>'
    )
    head = f'<div style="display:flex;align-items:center;height:34px;">{th_left}<div style="width:204px;overflow:hidden;flex:none;display:flex;">{"".join(head_cells)}</div></div>'
    body_rows = ""
    for idx, r in enumerate(rows_sorted):
        cells = "".join(
            f'<div style="width:51px;text-align:center;height:40px;line-height:40px;font-size:12px;font-variant-numeric:tabular-nums;color:#10141F;flex:none;font-weight:{"700" if k == sort_key else "500"};">{fmt_b(r.get(k), "int" if kind == "int" else kind)}</div>'
            for _, k, kind in B_COLS
        )
        bg = "background:rgba(16,24,32,0.04);" if idx % 2 == 1 else ""
        body_rows += (
            f'<div style="height:40px;display:flex;align-items:center;border-top:0.5px solid rgba(16,24,32,0.06);{bg}">'
            f'<div style="width:128px;display:flex;align-items:center;flex:none;height:40px;">'
            f'<span style="width:20px;text-align:center;font-size:12px;color:{"#10141F" if idx < 3 else "#616975"};font-weight:{"600" if idx < 3 else "400"};font-variant-numeric:tabular-nums;">{idx + 1}</span>'
            f'<span style="width:6px;flex:none;"></span>{logo_img(r["logo"], 24)}<span style="width:8px;flex:none;"></span>'
            f'<span style="width:70px;font-size:12px;font-weight:{"600" if idx < 3 else "500"};white-space:nowrap;">{r["cn"]}</span></div>'
            f'<div style="width:204px;overflow:hidden;flex:none;display:flex;">{cells}</div></div>'
        )
    # 高度：12*2 pad + 28 title + 34 head + (0.5+40)*30 rows + 8 + 16 note = 24+28+34+1215+24 = 1325
    card_h = 24 + 28 + 34 + 30 * 41 - 30 * 0.5 + 24  # border-top 画在盒内不改高度 -> 30*40 精确
    card_h = 24 + 28 + 34 + 30 * 40 + 24
    html = (
        f'<div class="glass-card" style="width:352px;height:{card_h}px;padding:0 10px;overflow:hidden;position:relative;">'
        f'<div style="height:28px;display:flex;align-items:center;justify-content:space-between;padding-top:6px;"><span style="font-size:14px;font-weight:600;">球队场均数据 · 共 30 队</span><span style="font-size:11px;color:#616975;">点表头切换排序</span></div>'
        + head + body_rows
        + '<div style="height:24px;display:flex;align-items:center;font-size:11px;color:#616975;">场均数据 · 左右滑动查看全部 12 列</div>'
        + '<div style="position:absolute;right:0;top:0;bottom:24px;width:22px;background:linear-gradient(90deg,rgba(255,255,255,0),rgba(255,255,255,0.98) 90%);pointer-events:none;"></div>'
        + "</div>"
    )
    return html, card_h


def assemble_flow():
    items = []  # (top_dp_from_page_start, html, height)
    # 页面坐标：状态栏 24 起算，列表 contentPadding.top = 144dp（statusTop24 + 120）
    y = 144
    blocks = []

    def push(html, h):
        nonlocal y
        blocks.append((y, html, h))
        y += h + 10  # spacedBy(10.dp)

    push(
        '<div style="height:44px;padding:0 4px;display:flex;align-items:center;justify-content:space-between;">'
        '<span style="font-size:16px;line-height:21px;font-weight:600;">球队排名</span>'
        '<div style="height:32px;border-radius:16px;background:#F9FAFD;border:1px solid #C4D0E2;padding:0 10px;display:flex;align-items:center;gap:4px;font-size:13px;font-weight:600;">2026-27<span style="font-size:11px;color:#616975;font-weight:400;">▾</span></div></div>',
        44,
    )
    east1 = CONF["东部联盟"][0]["cn"]
    west1 = CONF["西部联盟"][0]["cn"]
    trophy = '<svg width="20" height="20" viewBox="0 0 24 24" fill="#D93025"><path d="M7 3h10v3h3v3c0 2.5-2 4.3-4.4 4.6A5.5 5.5 0 0 1 13 17v2h4v2H7v-2h4v-2a5.5 5.5 0 0 1-2.6-3.4C6 13.3 4 11.5 4 9V6h3V3zm-1 5v1c0 1.2.7 2.2 1.8 2.6C7.3 9.6 7 7.8 7 6H6zm12 0h-1c0 1.8-.3 3.6-.8 3.6C17.3 11.2 18 10.2 18 9V8z"/></svg>'
    push(
        '<div class="glass-card" style="height:64px;padding:0 16px;display:flex;align-items:center;">'
        '<div style="width:36px;height:36px;border-radius:10px;background:#FFFFFF;display:flex;align-items:center;justify-content:center;flex:none;border:0.5px solid #EDF0F5;">' + trophy + '</div>'
        '<div style="margin-left:14px;flex:1;min-width:0;">'
        '<div style="display:flex;align-items:center;gap:6px;"><span style="font-size:15px;font-weight:600;">季后赛模拟对阵</span><span style="font-size:11px;color:#C11010;font-weight:500;">附加赛 · 首轮推演</span></div>'
        f'<div style="font-size:11px;line-height:16px;color:#616975;margin-top:2px;">当前第 1：东 · {east1} / 西 · {west1}</div></div>'
        '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#616975" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 5l7 7-7 7"/></svg></div>',
        64,
    )
    push(
        '<div style="height:38px;border-radius:19px;background:rgba(120,120,128,0.11);padding:3px;display:flex;gap:3px;">'
        '<div style="flex:1;display:flex;align-items:center;justify-content:center;font-size:13px;">总榜</div>'
        '<div style="flex:1;display:flex;align-items:center;justify-content:center;font-size:13px;font-weight:600;color:#C11010;background:#F9FAFD;border-radius:16px;border:1px solid #C4D0E2;">东西部</div>'
        '<div style="flex:1;display:flex;align-items:center;justify-content:center;font-size:13px;">赛区</div></div>',
        38,
    )
    east_html = standing_card_exact("东部联盟", CONF["东部联盟"])
    push(east_html, 876)
    west_html = standing_card_exact("西部联盟", CONF["西部联盟"])
    push(west_html, 876)
    west_top = blocks[-1][0]
    west_bottom = blocks[-1][0] + blocks[-1][2]

    # 新增分段 item ld_board_type_seg
    seg_html = (
        '<div style="height:44px;border-radius:22px;background:rgba(118,118,128,0.14);padding:3px;display:flex;">'
        '<div style="flex:1;border-radius:19px;display:flex;align-items:center;justify-content:center;font-size:14px;font-weight:500;">球员榜</div>'
        '<div style="flex:1;border-radius:19px;background:#F9FAFD;color:#10141F;font-size:14px;font-weight:600;display:flex;align-items:center;justify-content:center;box-shadow:0 1px 3px rgba(16,24,32,0.10);">球队榜</div></div>'
    )
    seg_top = y
    push(seg_html, 44)
    f_html, f_h = team_board_filter()
    push(f_html, f_h)
    tb_html, tb_h = team_board_card("pts")
    push(tb_html, tb_h)

    # 去掉最后一个 item 多出的 10dp gap，加底部 40dp 留白
    total_h = blocks[-1][0] + blocks[-1][2] + 110
    return blocks, total_h, seg_top, west_top, west_bottom


BLOCKS, TOTAL_H, SEG_TOP, WEST_TOP, WEST_BOTTOM = assemble_flow()

# 1) 渲染未加固定顶栏/底栏的完整滚动内容（顶部 0..144dp 区域铺 #F2F2F7，供屏 1 顶栏下方自然衔接）
content_divs = "".join(f'<div style="position:absolute;left:16px;top:{top}px;width:352px;">{html}</div>' for top, html, _ in BLOCKS)
raw_content_html = (
    f'<div style="position:relative;width:384px;height:{TOTAL_H}px;background:#F2F2F7;overflow:hidden;">'
    + content_divs + "</div>"
)
raw_im = render_html_to_png(raw_content_html, os.path.join(OUT, "_raw_flow.png"), TOTAL_H)
raw_im = raw_im.crop((0, 0, W_PX, int(round(TOTAL_H * SCALE))))

# 2) 顶部固定 chrome 覆盖层（含状态栏、标题行、联赛胶囊条、下方渐变衰减遮罩，透明背景）
top_overlay_html = (
    '<div style="position:relative;width:384px;height:148px;pointer-events:none;">'
    '<div style="position:absolute;left:0;right:0;top:0;height:148px;background:linear-gradient(180deg,#F2F2F7 0px,#F2F2F7 122px,rgba(242,242,247,0.92) 130px,rgba(242,242,247,0) 148px);"></div>'
    + STATUS_BAR.replace('class="sb"', 'class="sb" style="position:absolute;"')
    + '<div style="position:absolute;left:0;right:0;top:24px;height:56px;padding:0 16px;display:flex;align-items:center;justify-content:space-between;">'
    '<span style="font-size:24px;line-height:30px;font-weight:700;">数据</span>'
    '<div style="width:44px;height:44px;border-radius:22px;background:#F9FAFD;border:1px solid #C4D0E2;display:flex;align-items:center;justify-content:center;">'
    '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="#10141F" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="M20 11a8 8 0 1 0-2.3 6.3"/><path d="M20 4v7h-7"/></svg></div></div>'
    '<div class="ch-bar" style="position:absolute;left:16px;right:16px;top:84px;margin:0;height:44px;background:rgba(118,118,128,0.14);border:1px solid rgba(196,208,226,0.55);border-radius:22px;padding:4px;display:flex;">'
    '<div class="ch-cell on" style="background:#F9FAFD;color:#C11010;font-weight:600;border-radius:18px;flex:1;display:flex;align-items:center;justify-content:center;font-size:14px;">NBA</div>'
    + "".join(f'<div class="ch-cell" style="flex:1;display:flex;align-items:center;justify-content:center;font-size:14px;font-weight:500;color:#10141F;">{l}</div>' for l in ["英超", "西甲", "德甲", "意甲", "欧冠"])
    + "</div></div>"
)
top_im = render_html_to_png(top_overlay_html, os.path.join(OUT, "_top_overlay.png"), 148, transparent=True).crop((0, 0, W_PX, 148 * SCALE.__int__() if False else int(round(148 * SCALE))))

# 3) 底部悬浮 tabbar + 渐隐遮罩 + home-bar（透明背景）
bot_h_dp = 130
bot_html = (
    f'<div style="position:relative;width:384px;height:{bot_h_dp}px;">'
    '<div style="position:absolute;left:0;right:0;bottom:0;height:90px;background:linear-gradient(180deg,rgba(242,242,247,0),rgba(242,242,247,0.85) 55%,#F2F2F7);"></div>'
    + tabbar(2).replace('class="tabbar"', 'style="position:absolute;left:16px;right:16px;bottom:20px;height:62px;" class="tabbar"')
    + HOME_BAR + "</div>"
)
bot_im = render_html_to_png(bot_html, os.path.join(OUT, "_bot_overlay.png"), bot_h_dp, transparent=True).crop((0, 0, W_PX, int(round(bot_h_dp * SCALE))))

bot_top_in_screen = int(round(853.333333 * SCALE)) - bot_im.size[1]

# 三个连续真机滚动位置
# 第1屏：s1 = 0 顶部未滚动
# 第2屏：让「球员榜/球队榜」分段出现在屏幕 y=236dp 处（上方露出西部联盟最后 4 行 + 表尾说明，证明在排名下方）
s1 = 0.0
s2 = max(0.0, SEG_TOP - 236.0)
# 第3屏：滑到最底，整页末尾留白正好落在底栏上方，不遮最后一行
last_tb_top = BLOCKS[-1][0]
row17_top = last_tb_top + 68 + 16 * 40  # 标题28+padding6+表头34 = 68，第17行是偏移16*40
s3 = row17_top - 146.0

screen_defs = [
    ("01_完整数据页_第1屏_顶部与东部排名_1440x3200.png", s1),
    ("02_完整数据页_第2屏_西部尾部与球队榜衔接_1440x3200.png", s2),
    ("03_完整数据页_第3屏_球队榜滑到底部完整收尾_1440x3200.png", s3),
]

for fname, s in screen_defs:
    top_px = int(round(s * SCALE))
    crop_h = int(round(853.333333 * SCALE))
    canvas = Image.new("RGBA", (W_PX, crop_h), (242, 242, 247, 255))
    src_top = top_px
    src_bot = min(raw_im.size[1], top_px + crop_h)
    if src_top < src_bot:
        canvas.paste(raw_im.crop((0, src_top, W_PX, src_bot)), (0, 0))
    canvas.alpha_composite(top_im, (0, 0))
    canvas.alpha_composite(bot_im, (0, bot_top_in_screen))
    out = canvas.convert("RGB")
    assert out.size == (1440, 3200), out.size
    out.save(os.path.join(OUT, fname), "PNG")

# 4) 整页完整长图（顶部状态栏+顶栏只画一次在最上方，底部不画悬浮 tabbar 只画自然收尾）
long_top_pad = int(round(144 * SCALE))
long_total_h = long_top_pad + raw_im.size[1] - int(round(144 * SCALE)) + int(round(20 * SCALE))
# 直接拼：0..144 放 top_im（透明部分补底色），144..TOTAL_H 放 raw_im 的 144 以后部分
long_canvas = Image.new("RGBA", (W_PX, raw_im.size[1]), (242, 242, 247, 255))
long_canvas.paste(raw_im, (0, 0))
long_canvas.alpha_composite(top_im.crop((0, 0, W_PX, int(round(132 * SCALE)))), (0, 0))
long_out = long_canvas.convert("RGB")
assert long_out.size[0] == 1440
long_out.save(os.path.join(OUT, "04_完整数据页_球队榜整页长图_1440宽.png"), "PNG")

# 清理中间 raw 文件（保留 html 方便调试则删掉 png 即可）
for tmp in ["_raw_flow.png", "_top_overlay.png", "_bot_overlay.png"]:
    p = os.path.join(OUT, tmp)
    if os.path.exists(p):
        os.remove(p)

print("TOTAL_H dp:", round(TOTAL_H, 1), "s2:", round(s2, 1), "s3:", round(s3, 1), "long px:", long_out.size)
