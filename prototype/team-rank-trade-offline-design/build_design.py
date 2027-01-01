import os
import sys
import json

sys.path.insert(0, r"C:/3.Personal/huJrs/.kimi-code/skills/yiyu-design-render/scripts")
from render_phone import render_phone, tabbar

OUT = r"C:/3.Personal/huJrs/prototype/team-rank-trade-offline-design"
ROOT = r"C:/3.Personal/huJrs"

CN = {
    "ATL": "老鹰", "BOS": "凯尔特人", "NO": "鹈鹕", "CHI": "公牛", "CLE": "骑士", "DAL": "独行侠",
    "DEN": "掘金", "DET": "活塞", "GS": "勇士", "HOU": "火箭", "IND": "步行者", "LAC": "快船",
    "LAL": "湖人", "MIA": "热火", "MIL": "雄鹿", "MIN": "森林狼", "BKN": "篮网", "NY": "尼克斯",
    "ORL": "魔术", "PHI": "76人", "PHX": "太阳", "POR": "开拓者", "SAC": "国王", "SA": "马刺",
    "OKC": "雷霆", "UTAH": "爵士", "WSH": "奇才", "TOR": "猛龙", "MEM": "灰熊", "CHA": "黄蜂",
}


def load_byteam_rows():
    d = json.load(open(os.path.join(ROOT, "app/src/test/resources/fixtures/byteam_lakers_sample.json"), encoding="utf-8"))
    cat_names = {}
    for c in d["categories"]:
        ns = c.get("names") or []
        if ns and c["name"] not in cat_names:
            cat_names[c["name"]] = ns
    rows = []
    for t in d["teams"]:
        abbr = t["team"].get("abbreviation", "")
        m = {}
        filled = set()
        for tc in t.get("categories", []):
            cn = tc.get("name", "")
            if not cn or cn in filled or tc.get("splitId", "0") == "900":
                continue
            ns = cat_names.get(cn)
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
        rows.append({
            "id": t["team"]["id"], "abbr": abbr, "cn": CN.get(abbr, t["team"].get("shortDisplayName", "")),
            "logo": f"assets/logo_{abbr.lower()}.png",
            "pts": pts, "pa": pa, "diff": diff, "fg": m.get("fieldGoalPct"), "tp": m.get("threePointFieldGoalPct"),
            "ft": m.get("freeThrowPct"), "reb": m.get("avgRebounds"), "ast": m.get("avgAssists"),
            "stl": m.get("avgSteals"), "blk": m.get("avgBlocks"), "to": m.get("avgTurnovers"),
            "gp": int(m.get("gamesPlayed") or 0),
        })
    return rows


ROWS = load_byteam_rows()

EXTRA_CSS = r"""
.ch-bar{margin:0;height:44px;position:absolute;left:16px;right:16px;top:84px;}
.sub-top{position:absolute;left:0;right:0;top:24px;height:56px;padding:0 16px;display:flex;align-items:center;justify-content:space-between;z-index:30;background:linear-gradient(180deg,rgba(242,242,247,0.98) 0%,rgba(242,242,247,0.95) 75%,rgba(242,242,247,0) 100%);}
.sub-title{position:absolute;left:50%;transform:translateX(-50%);font-size:17px;line-height:22px;font-weight:600;color:#10141F;white-space:nowrap;}
.ell{white-space:nowrap;overflow:hidden;text-overflow:ellipsis;}
.seg-track{height:44px;border-radius:22px;background:rgba(118,118,128,0.14);padding:3px;display:flex;align-items:center;}
.seg-opt{flex:1;height:38px;border-radius:19px;display:flex;align-items:center;justify-content:center;font-size:14px;font-weight:500;color:#10141F;}
.seg-opt.on{background:#F9FAFD;color:#10141F;font-weight:600;box-shadow:0 1px 3px rgba(16,24,32,0.10);}
.drop-cap{height:32px;border-radius:16px;background:#F9FAFD;border:1px solid #C4D0E2;padding:0 10px;display:inline-flex;align-items:center;gap:4px;font-size:13px;font-weight:600;color:#10141F;}
.mini-seg{height:32px;border-radius:16px;background:rgba(120,120,128,0.12);padding:2px;display:flex;align-items:center;}
.mini-seg span{height:28px;padding:0 12px;border-radius:14px;display:inline-flex;align-items:center;justify-content:center;font-size:12px;font-weight:500;color:#616975;}
.mini-seg span.on{background:#F9FAFD;color:#C11010;font-weight:600;box-shadow:0 1px 2px rgba(16,24,32,0.08);border:0.5px solid #E0E5EE;}
.tcell{height:38px;display:flex;align-items:center;justify-content:center;font-size:12px;font-variant-numeric:tabular-nums;white-space:nowrap;flex:none;color:#10141F;}
.thead{height:34px;display:flex;align-items:center;justify-content:center;font-size:11px;font-weight:500;color:#616975;white-space:nowrap;flex:none;}
.fade-r{position:absolute;right:0;top:0;bottom:0;width:22px;background:linear-gradient(90deg,rgba(255,255,255,0),rgba(255,255,255,0.98) 90%);pointer-events:none;}
.trk-cap{height:34px;border-radius:17px;display:inline-flex;align-items:center;gap:5px;padding:0 11px;font-size:13px;font-weight:500;white-space:nowrap;flex:none;}
.trk-cap.on{background:#F9FAFD;border:1px solid #C4D0E2;color:#C11010;font-weight:600;}
.trk-cap.off{background:rgba(120,120,128,0.11);color:#10141F;}
.hair{height:0.5px;background:rgba(16,24,32,0.10);}
"""

DARK_CSS = r"""
html,body{background:#111418 !important;color:#F2F4F8 !important;}
.screen{background:#111418 !important;}
.sb{color:#F2F4F8 !important;}
.glass-card{background:rgba(26,29,34,0.97) !important;border-color:#353D49 !important;}
.glass-card26{background:rgba(26,29,34,0.97) !important;border-color:#353D49 !important;}
.sub-top{background:linear-gradient(180deg,rgba(17,20,24,0.98) 0%,rgba(17,20,24,0.95) 75%,rgba(17,20,24,0) 100%) !important;}
.sub-title{color:#F2F4F8 !important;}
.ch-bar{background:rgba(118,118,128,0.22) !important;border-color:rgba(255,255,255,0.10) !important;}
.ch-cell{color:#E4E8EF !important;}
.ch-cell.on{background:#3C3C42 !important;color:#F58989 !important;box-shadow:none !important;}
.rbtn{background:#24272D !important;border-color:rgba(255,255,255,0.20) !important;}
.tabbar{background:rgba(28,31,37,0.96) !important;border-color:#353D49 !important;}
.tab{color:#A8B1BE !important;}
.tab.on{background:#2E323B !important;color:#F58989 !important;box-shadow:none !important;}
.bottom-scrim{display:none !important;}
.home-bar{background:rgba(255,255,255,0.38) !important;}
"""

IC_BACK = '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="{c}" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M15 5l-7 7 7 7"/></svg>'
IC_REFRESH = '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="{c}" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="M20 11a8 8 0 1 0-2.3 6.3"/><path d="M20 4v7h-7"/></svg>'
IC_BELL = '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="{c}" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9"/><path d="M13.7 21a2 2 0 0 1-3.4 0"/></svg>'
IC_FILTER = '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="{c}" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M4 5h16l-6 7v5l-4 2v-7L4 5z"/></svg>'
IC_SHARE = '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="{c}" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><circle cx="18" cy="5" r="3"/><circle cx="6" cy="12" r="3"/><circle cx="18" cy="19" r="3"/><path d="M8.6 13.5l6.8 4M15.4 6.5l-6.8 4"/></svg>'
IC_SWAP = '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="{c}" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="M7 16V4m0 0L3 8m4-4l4 4M17 8v12m0 0l4-4m-4 4l-4-4"/></svg>'
IC_SEARCH = '<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="{c}" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="7"/><path d="M20 20l-3.5-3.5"/></svg>'
IC_CAL = '<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="#C11010" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="5" width="18" height="16" rx="3"/><path d="M16 3v4M8 3v4M3 11h18"/></svg>'
IC_CHEV = '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="{c}" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="M9 5l7 7-7 7"/></svg>'
IC_WIFI_OFF = '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="{c}" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M2 2l20 20M8.5 16.5a5 5 0 0 1 7 0M5 12.8a11 11 0 0 1 4.1-2.4M12 20h.01M1 9a16 16 0 0 1 5.3-3.7M10.7 4.1A16 16 0 0 1 23 9"/></svg>'
IC_SWAP_SOLID = '<svg width="20" height="20" viewBox="0 0 24 24" fill="#D93025"><path d="M4 7h13V3.5L22 8.5 17 13.5V10H4V7zm16 10H7v3.5L2 15.5l5-5V14h13v3z"/></svg>'


def rbtn(icon_html):
    return f'<div class="rbtn">{icon_html}</div>'


def main_header(title, icons_html):
    return (
        f'<div style="position:absolute;left:0;right:0;top:24px;height:56px;padding:0 16px;display:flex;align-items:center;justify-content:space-between;z-index:20;">'
        f'<span style="font-size:24px;line-height:30px;font-weight:700;">{title}</span>'
        f'<div class="icon-row">{icons_html}</div></div>'
    )


def ch_bar(labels, on_idx=0):
    cells = "".join(f'<div class="ch-cell{" on" if i == on_idx else ""}">{l}</div>' for i, l in enumerate(labels))
    return f'<div class="ch-bar">{cells}</div>'


def sub_top(title, right_icons, dark=False):
    c = "#F2F4F8" if dark else "#10141F"
    tcol = "" if not dark else ' style="color:#F2F4F8;"'
    t = f'<span class="sub-title"{tcol}>{title}</span>'
    return (
        f'<div class="sub-top">'
        f'{rbtn(IC_BACK.format(c=c))}{t}'
        f'<div class="icon-row">{right_icons}</div></div>'
    )


def logo_img(path, size=24):
    return f'<img src="{path}" style="width:{size}px;height:{size}px;border-radius:50%;object-fit:contain;flex:none;background:#fff;" />'


def fmt_stat(v, kind):
    if v is None:
        return "—"
    if kind == "pct":
        return f"{v:.1f}%"
    if kind == "signed":
        s = f"{v:+.1f}"
        return "+0.0" if s == "-0.0" else s
    return f"{v:.1f}"


COLS_A = [
    ("得分", "pts", "num"), ("失分", "pa", "num"), ("净胜", "diff", "signed"), ("投篮", "fg", "pct"),
    ("三分", "tp", "pct"), ("罚球", "ft", "pct"), ("篮板", "reb", "num"), ("助攻", "ast", "num"),
    ("抢断", "stl", "num"), ("盖帽", "blk", "num"), ("失误", "to", "num"), ("场次", "gp", "int"),
]


def team_list_seg(active=1):
    return (
        '<div class="seg-track">'
        f'<div class="seg-opt{" on" if active == 0 else ""}">球员榜</div>'
        f'<div class="seg-opt{" on" if active == 1 else ""}">球队榜</div>'
        "</div>"
    )


def team_filter_row(year="2026-27", post=False):
    return (
        '<div style="height:38px;display:flex;align-items:center;justify-content:space-between;">'
        '<div style="height:44px;display:flex;align-items:center;">'
        f'<div class="drop-cap">{year}<span style="font-size:11px;color:#616975;font-weight:400;">▾</span></div></div>'
        f'<div class="mini-seg"><span class="{"" if post else "on"}">常规赛</span><span class="{"on" if post else ""}">季后赛</span></div>'
        "</div>"
    )


def render_team_table(sort_key="pts", scroll_idx=0, sort_arrow="↓"):
    rows_sorted = sorted([r for r in ROWS if r.get(sort_key) is not None], key=lambda r: -r[sort_key])
    right_w = 4 * 51
    inner_right_w = len(COLS_A) * 51
    offset_px = -scroll_idx * 51

    head_cells = []
    for ci, (label, k, kind) in enumerate(COLS_A):
        active = k == sort_key
        col = "#C11010" if active else "#616975"
        fw = "600" if active else "500"
        txt = f"{label} {sort_arrow}" if active else label
        head_cells.append(f'<div class="thead" style="width:51px;color:{col};font-weight:{fw};">{txt}</div>')

    body_html = ""
    for idx, r in enumerate(rows_sorted[:11]):
        c_main = "#10141F"
        name_w = "600" if idx < 3 else "500"
        rank_col = "#10141F" if idx < 3 else "#616975"
        cells = []
        for label, k, kind in COLS_A:
            val = fmt_stat(r.get(k), "int" if kind == "int" else kind)
            is_sort = k == sort_key
            fw = "700" if is_sort else "500"
            cells.append(f'<div class="tcell" style="width:51px;font-weight:{fw};">{val}</div>')
        div_bg = "rgba(16,24,32,0.06)" if idx % 2 == 1 else "transparent"
        body_html += (
            f'<div style="height:38px;display:flex;align-items:center;background:{div_bg};border-top:0.5px solid rgba(16,24,32,0.06);">'
            f'<div style="width:128px;display:flex;align-items:center;flex:none;padding-left:2px;">'
            f'<span style="width:20px;font-size:12px;color:{rank_col};font-weight:{name_w};font-variant-numeric:tabular-nums;text-align:center;">{idx + 1}</span>'
            f'<span style="width:6px;flex:none;"></span>{logo_img(r["logo"], 24)}<span style="width:8px;flex:none;"></span>'
            f'<span class="ell" style="width:70px;font-size:12px;font-weight:{name_w};color:{c_main};">{r["cn"]}</span></div>'
            f'<div style="width:204px;height:38px;overflow:hidden;position:relative;flex:none;">'
            f'<div style="position:absolute;left:{offset_px}px;top:0;height:38px;display:flex;width:{inner_right_w}px;">{"".join(cells)}</div>'
            f"</div></div>"
        )

    # header row with matching left/right split
    head_html = (
        f'<div style="height:34px;display:flex;align-items:center;background:transparent;">'
        f'<div style="width:128px;display:flex;align-items:center;flex:none;padding-left:2px;">'
        f'<span style="width:20px;text-align:center;font-size:11px;color:#616975;font-weight:500;">#</span>'
        f'<span style="width:38px;flex:none;"></span><span style="font-size:11px;color:#616975;font-weight:500;">球队</span></div>'
        f'<div style="width:204px;height:34px;overflow:hidden;position:relative;flex:none;">'
        f'<div style="position:absolute;left:{offset_px}px;top:0;height:34px;display:flex;width:{inner_right_w}px;">{"".join(head_cells)}</div>'
        f"</div></div>"
    )

    return (
        '<div class="glass-card" style="width:352px;padding:0 10px;position:relative;overflow:hidden;">'
        + head_html + body_html
        + '<div style="height:26px;display:flex;align-items:center;padding-left:2px;font-size:11px;color:#616975;">共 30 队 · 随页面下滑浏览完整榜单</div>'
        + '<div class="fade-r" style="top:0;bottom:26px;"></div>'
        + "</div>"
    )


def data_team_screen(sort_key, scroll_idx, fname, cap_note):
    icons = rbtn(IC_REFRESH.format(c="#10141F"))
    cap = team_list_seg(1)
    filt = team_filter_row()
    caption_row = (
        '<div style="height:24px;display:flex;align-items:center;justify-content:space-between;padding:0 4px;">'
        f'<span style="font-size:13px;font-weight:600;color:#616975;">{cap_note}</span>'
        '<span style="font-size:11px;color:#7A808B;">点击表头可切换排序指标</span></div>'
    )
    body = (
        main_header("数据", icons)
        + ch_bar(["NBA", "英超", "西甲", "德甲", "意甲", "欧冠"], 0)
        + '<div style="position:absolute;left:16px;right:16px;top:138px;display:flex;flex-direction:column;gap:8px;">'
        + cap + filt + caption_row + render_team_table(sort_key, scroll_idx)
        + "</div>"
    )
    render_phone(body + tabbar(2), os.path.join(OUT, fname), EXTRA_CSS)


# 03 方案 B：单指标精简表（复用现有球员榜行宽与横滑指标胶囊）
def render_scheme_b():
    sorted_rows = sorted([r for r in ROWS if r.get("tp") is not None], key=lambda r: -r["tp"])
    metrics = [("场均得分", False), ("场均失分", False), ("净胜分", False), ("三分命中率", True), ("投篮命中率", False), ("罚球命中率", False), ("场均篮板", False)]
    chips = "".join(
        f'<div style="height:32px;border-radius:16px;padding:0 12px;display:inline-flex;align-items:center;flex:none;font-size:13px;font-weight:{"600" if on else "500"};color:{"#C11010" if on else "#10141F"};background:{"#F9FAFD" if on else "rgba(120,120,128,0.10)"};border:{"1px solid #C4D0E2" if on else "0.5px solid transparent"};">{lb}</div>'
        for lb, on in metrics
    )
    chip_row = (
        '<div style="height:44px;display:flex;align-items:center;position:relative;">'
        f'<div style="display:flex;gap:6px;overflow:hidden;">{chips}</div>'
        '<div class="fade-r"></div></div>'
    )
    head = (
        '<div style="height:34px;display:flex;align-items:center;border-bottom:0.5px solid rgba(16,24,32,0.08);">'
        '<span style="width:24px;font-size:11px;color:#616975;text-align:center;">#</span>'
        '<span style="width:44px;flex:none;"></span><span style="width:108px;font-size:11px;color:#616975;">球队</span>'
        '<div style="flex:1;display:flex;font-size:11px;color:#616975;">'
        '<span style="flex:1;text-align:center;">出场</span><span style="flex:1;text-align:center;">三分命中率</span></div></div>'
    )
    body_rows = ""
    for i, r in enumerate(sorted_rows[:11]):
        body_rows += (
            f'<div style="height:36px;display:flex;align-items:center;{"background:rgba(16,24,32,0.025);" if i % 2 == 1 else ""}">'
            f'<span style="width:24px;font-size:12px;color:{"#10141F" if i < 3 else "#616975"};font-weight:{"600" if i < 3 else "400"};text-align:center;font-variant-numeric:tabular-nums;">{i + 1}</span>'
            f'<div style="width:44px;display:flex;align-items:center;padding-left:4px;flex:none;">{logo_img(r["logo"], 28)}</div>'
            f'<span class="ell" style="width:108px;font-size:13px;font-weight:500;color:#10141F;">{r["cn"]}</span>'
            f'<div style="flex:1;display:flex;font-variant-numeric:tabular-nums;">'
            f'<span style="flex:1;text-align:center;font-size:13px;color:#616975;">{r["gp"]}</span>'
            f'<span style="flex:1;text-align:center;font-size:14px;font-weight:600;color:#C11010;">{r["tp"]:.1f}%</span></div></div>'
        )
    card = f'<div class="glass-card" style="width:352px;padding:0 12px;">{head}{body_rows}</div>'
    html_body = (
        main_header("数据", rbtn(IC_REFRESH.format(c="#10141F")))
        + ch_bar(["NBA", "英超", "西甲", "德甲", "意甲", "欧冠"], 0)
        + '<div style="position:absolute;left:16px;right:16px;top:138px;display:flex;flex-direction:column;gap:8px;">'
        + team_list_seg(1)
        + team_filter_row()
        + chip_row
        + card
        + '<div style="font-size:11px;color:#616975;padding:0 4px;">列宽与现有球员榜一致 · 横向指标胶囊点选排序</div>'
        + "</div>"
    )
    render_phone(html_body + tabbar(2), os.path.join(OUT, "03_球队榜方案B_指标胶囊精简表_1440x3200.png"), EXTRA_CSS)


# ---------------- 交易页组件 ----------------
def trade_top(dark=False):
    c = "#F2F4F8" if dark else "#10141F"
    right = (
        '<div style="position:relative;">'
        + rbtn(IC_BELL.format(c=c))
        + '<div style="position:absolute;top:5px;right:5px;width:6px;height:6px;border-radius:3px;background:#C11010;"></div></div>'
        + rbtn(IC_FILTER.format(c=c))
    )
    return sub_top("交易与流言", right, dark)


def seg3(active=0):
    labels = ["全部", "交易达成", "流言爆料"]
    return '<div class="seg-track">' + "".join(
        f'<div class="seg-opt{" on" if i == active else ""}">{l}</div>' for i, l in enumerate(labels)
    ) + "</div>"


def sim_entry_card():
    return (
        '<div class="glass-card" style="height:64px;padding:0 16px;display:flex;align-items:center;gap:12px;">'
        '<div style="width:36px;height:36px;border-radius:10px;background:#FFFFFF;display:flex;align-items:center;justify-content:center;flex:none;">'
        + IC_SWAP_SOLID + "</div>"
        '<div style="flex:1;min-width:0;"><div class="ell" style="font-size:15px;line-height:20px;font-weight:600;">交易模拟</div>'
        '<div class="ell" style="font-size:12px;line-height:16px;color:#616975;margin-top:2px;">NBA 薪资匹配与选秀规则校验</div></div>'
        + IC_CHEV.format(c="#616975") + "</div>"
    )


def deadline_bar():
    return (
        '<div class="glass-card" style="height:50px;padding:0 14px;display:flex;align-items:center;justify-content:space-between;">'
        '<div style="display:flex;align-items:center;gap:8px;">' + IC_CAL
        + '<span style="font-size:14px;font-weight:600;color:#10141F;">交易截止日 · 2月12日</span></div>'
        '<div style="display:flex;align-items:baseline;gap:3px;font-variant-numeric:tabular-nums;">'
        '<span style="font-size:12px;color:#616975;">还剩</span>'
        '<span style="font-size:17px;font-weight:700;color:#C11010;">42</span>'
        '<span style="font-size:12px;font-weight:600;color:#C11010;">天</span></div></div>'
    )


def team_quick_strip(selected_abbrs=(), all_on=True, follow_on=False):
    order = [
        ("", "全部", ""), ("FOLLOW", "关注", ""),
        ("LAL", "湖人", "lal"), ("BOS", "凯尔特人", "bos"), ("GS", "勇士", "gs"), ("HOU", "火箭", "hou"),
        ("DEN", "掘金", "den"), ("OKC", "雷霆", "okc"), ("NY", "尼克斯", "ny"), ("MIL", "雄鹿", "mil"),
    ]
    chips = []
    for abbr, label, lg in order:
        if abbr == "":
            on = all_on
        elif abbr == "FOLLOW":
            on = follow_on
        else:
            on = abbr in selected_abbrs
        icon = f'<img src="assets/logo_{lg}.png" style="width:18px;height:18px;border-radius:50%;object-fit:contain;" />' if lg else ""
        chips.append(f'<div class="trk-cap {"on" if on else "off"}">{icon}<span>{label}</span></div>')
    return (
        '<div style="height:44px;display:flex;align-items:center;position:relative;">'
        f'<div style="display:flex;gap:7px;overflow:hidden;">{"".join(chips)}</div>'
        '<div class="fade-r"></div></div>'
    )


def trade_two_way_card(time_txt, a_name, a_logo, a_assets, b_name, b_logo, b_assets, label="交易达成", sub_tag=""):
    tag_html = f'<span style="font-size:11px;color:#616975;margin-left:6px;">{sub_tag}</span>' if sub_tag else ""
    left_rows = "".join(
        f'<div class="ell" style="font-size:13px;line-height:18px;font-weight:{"500" if i == 0 and not "签" in a else "400"};color:{"#10141F" if "签" not in a else "#616975"};margin-top:{0 if i == 0 else 2}px;">{a}</div>'
        for i, a in enumerate(a_assets)
    )
    right_rows = "".join(
        f'<div class="ell" style="font-size:13px;line-height:18px;font-weight:{"500" if i == 0 and not "签" in b else "400"};color:{"#10141F" if "签" not in b else "#616975"};margin-top:{0 if i == 0 else 2}px;text-align:right;">{b}</div>'
        for i, b in enumerate(b_assets)
    )
    return (
        '<div class="glass-card" style="padding:12px;">'
        f'<div style="display:flex;align-items:center;justify-content:space-between;">'
        f'<div><span style="font-size:13px;line-height:18px;font-weight:600;color:#C11010;">{label}</span>{tag_html}</div>'
        f'<span style="font-size:12px;color:#616975;">{time_txt}</span></div>'
        '<div style="display:flex;align-items:flex-start;margin-top:8px;">'
        f'<div style="flex:1;min-width:0;"><div style="display:flex;align-items:center;gap:6px;min-height:24px;">{logo_img(a_logo, 24)}'
        f'<span style="font-size:15px;font-weight:600;">{a_name}</span><span style="font-size:11px;color:#616975;">得到</span></div>'
        f'<div style="margin-top:5px;">{left_rows}</div></div>'
        '<div style="width:40px;height:44px;display:flex;align-items:center;justify-content:center;flex:none;">'
        '<div style="width:28px;height:28px;border-radius:14px;background:rgba(120,120,128,0.10);display:flex;align-items:center;justify-content:center;">'
        '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#C11010" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 8h15m0 0l-4-4m4 4l-4 4M20 16H5m0 0l4-4m-4 4l4 4"/></svg>'
        "</div></div>"
        f'<div style="flex:1;min-width:0;display:flex;flex-direction:column;align-items:flex-end;"><div style="display:flex;align-items:center;justify-content:flex-end;gap:6px;min-height:24px;">'
        f'<span style="font-size:11px;color:#616975;">得到</span><span style="font-size:15px;font-weight:600;">{b_name}</span>{logo_img(b_logo, 24)}</div>'
        f'<div style="margin-top:5px;width:100%;">{right_rows}</div></div>'
        "</div>"
        '<div class="hair" style="margin-top:10px;"></div>'
        '<div style="height:36px;display:flex;align-items:center;">'
        '<span style="font-size:12px;color:#616975;flex:1;">英文原文</span>'
        '<span style="font-size:13px;font-weight:500;color:#C11010;margin-right:12px;">展开</span>'
        '<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="#616975" stroke-width="1.8"><circle cx="18" cy="5" r="2.5"/><circle cx="6" cy="12" r="2.5"/><circle cx="18" cy="19" r="2.5"/><path d="M8.2 10.8l7.6-4.5M8.2 13.2l7.6 4.5"/></svg>'
        "</div></div>"
    )


def shams_card(time_txt, team_logos, body, raw=False):
    imgs = "".join(f'<img src="{lg}" style="width:18px;height:18px;border-radius:50%;margin-left:{-5 if i else 0}px;border:1.5px solid #fff;" />' for i, lg in enumerate(team_logos))
    return (
        '<div class="glass-card" style="padding:12px;">'
        '<div style="display:flex;align-items:center;justify-content:space-between;">'
        '<div style="display:flex;align-items:center;">'
        '<span style="font-size:13px;font-weight:600;color:#C11010;margin-right:6px;">Shams 爆料</span>' + imgs + "</div>"
        f'<span style="font-size:12px;color:#616975;">{time_txt}</span></div>'
        f'<div style="font-size:13px;line-height:19px;color:#10141F;margin-top:8px;">{body}</div>'
        '<div class="hair" style="margin-top:10px;"></div>'
        f'<div style="height:32px;display:flex;align-items:center;font-size:12px;">'
        f'<span style="color:{"#10141F" if raw else "#616975"};">{"英文原文" if raw else "机器翻译"}</span>'
        '<span style="color:#C11010;font-weight:500;margin-left:14px;">查看原文</span>'
        '<span style="flex:1;"></span><span style="color:#616975;">原帖 ↗</span></div></div>'
    )


def summary_card():
    return (
        '<div class="glass-card" style="padding:12px 14px;">'
        '<div style="display:flex;align-items:center;">'
        + logo_img("assets/logo_lal.png", 28)
        + '<span style="font-size:15px;font-weight:600;margin-left:8px;flex:1;min-width:0;" class="ell">湖人 · 交易动态汇总</span>'
        '<div style="height:32px;border-radius:16px;background:#F9FAFD;border:1px solid #C4D0E2;padding:0 11px;display:inline-flex;align-items:center;font-size:12px;font-weight:600;color:#C11010;flex:none;">生成海报</div></div>'
        '<div style="margin-top:9px;font-size:12px;color:#10141F;font-weight:500;">交易达成 2 笔 · Shams 爆料 2 条 · 官方变动 0 条</div>'
        '<div style="margin-top:3px;font-size:11px;color:#616975;">统计当前已加载列表 · 可在漏斗开启官方签约记录</div></div>'
    )


def render_trade_screens():
    # 04 默认全部态
    t1 = trade_two_way_card(
        "2025年2月", "湖人", "assets/logo_lal.png", ["东契奇、克勒贝尔", "马基夫·莫里斯"],
        "独行侠", "assets/logo_dal.png", ["戴维斯、克里斯蒂", "2029 首轮签 ×1"], sub_tag="官方已核对",
    )
    s1 = shams_card(
        "02月02日", ["assets/logo_lal.png", "assets/logo_dal.png"],
        "湖人、独行侠与爵士达成重磅三方交易：东契奇前往洛杉矶联手詹姆斯，戴维斯转投达拉斯。",
    )
    col04 = (
        seg3(0) + sim_entry_card() + deadline_bar() + team_quick_strip() + t1 + s1
    )
    html04 = trade_top() + f'<div style="position:absolute;left:16px;right:16px;top:100px;display:flex;flex-direction:column;gap:10px;">{col04}</div>'
    render_phone(html04, os.path.join(OUT, "04_交易页_截止倒计时与按队快切_全部态_1440x3200.png"), EXTRA_CSS)

    # 05 湖人选中态
    lal_t1 = trade_two_way_card(
        "2025年2月", "湖人", "assets/logo_lal.png", ["卢卡·东契奇", "克勒贝尔、莫里斯"],
        "独行侠", "assets/logo_dal.png", ["安东尼·戴维斯", "克里斯蒂、2029首轮"], sub_tag="Shams 确认",
    )
    lal_s1 = shams_card(
        "2025年2月", ["assets/logo_lal.png"],
        "湖人管理层持续评估阵容深度与内线补强方案，球队薪资匹配空间与选秀资产成为讨论焦点。",
    )
    col05 = (
        seg3(0) + deadline_bar() + team_quick_strip(selected_abbrs=("LAL",), all_on=False) + summary_card()
        + lal_t1 + lal_s1
    )
    # 05 省略交易模拟卡以保持首屏汇总卡可见? 保持页面位置一致不隐藏模块更真实：交易模拟卡保留会导致下方裁半 -> 保留模块并让第二张卡自然在屏幕下方延续（实机可滚动），但 Skill 要求底部卡不被裁半。
    # 这里 05 保留全部模块，把下方第二张卡换成「查看汇总海报」无需——改为：05 展示从汇总卡往下滚了一点的状态？不，保留固定顶部三件套+汇总卡+1张完整交易卡+底部小注，干净不裁半。
    col05_clean = (
        seg3(0) + sim_entry_card() + deadline_bar() + team_quick_strip(selected_abbrs=("LAL",), all_on=False)
        + summary_card() + lal_t1
    )
    html05 = (
        trade_top()
        + f'<div style="position:absolute;left:16px;right:16px;top:100px;display:flex;flex-direction:column;gap:9px;">{col05_clean}</div>'
    )
    render_phone(html05, os.path.join(OUT, "05_交易页_湖人追踪汇总卡_单队视角_1440x3200.png"), EXTRA_CSS)


# ---------------- 06 汇总海报预览 ----------------
def build_poster_html(scale_w=340):
    W = 1080
    scale = scale_w / W

    TEAM_CN_BY_LG = {"lal": "湖人", "dal": "独行侠", "bkn": "篮网"}

    def trade_block(top, date_txt, a_key, a_name, a_assets, b_key, b_name, b_assets, last=False):
        local_head_cy = 88
        local_asset_top = 140
        rows_n = max(len(a_assets), len(b_assets))
        rows_html = ""
        for i in range(rows_n):
            a_txt = a_assets[i] if i < len(a_assets) else ""
            b_txt = b_assets[i] if i < len(b_assets) else ""
            is_pick_a = ("签" in a_txt or "选秀" in a_txt)
            is_pick_b = ("签" in b_txt or "选秀" in b_txt)
            fs_a = 32 if is_pick_a else 38
            fs_b = 32 if is_pick_b else 38
            cy = local_asset_top + i * 50
            a_html = f'<div style="position:absolute;left:80px;top:{cy - 24}px;width:390px;text-align:left;font-size:{fs_a}px;font-weight:{500 if is_pick_a else 600};color:{"#616975" if is_pick_a else "#10141F"};line-height:48px;" class="ell">{a_txt}</div>'
            b_html = f'<div style="position:absolute;left:610px;top:{cy - 24}px;width:390px;text-align:right;font-size:{fs_b}px;font-weight:{500 if is_pick_b else 600};color:{"#616975" if is_pick_b else "#10141F"};line-height:48px;" class="ell">{b_txt}</div>'
            rows_html += a_html + b_html
        h = local_asset_top + rows_n * 50 + 22
        return h, (
            f'<div style="position:absolute;left:0;top:{top}px;width:1080px;height:{h}px;">'
            f'<div style="position:absolute;left:80px;top:8px;font-size:25px;color:#616975;">{date_txt}</div>'
            f'<div style="position:absolute;right:80px;top:8px;font-size:25px;color:#C11010;font-weight:600;">交易达成</div>'
            f'<img src="assets/logo_{a_key}.png" style="position:absolute;left:80px;top:{local_head_cy - 32}px;width:64px;height:64px;border-radius:50%;object-fit:contain;background:#fff;" />'
            f'<div style="position:absolute;left:158px;top:{local_head_cy - 26}px;font-size:36px;font-weight:700;line-height:52px;color:#10141F;">{a_name} <span style="font-size:26px;font-weight:400;color:#616975;">得到</span></div>'
            f'<img src="assets/logo_{b_key}.png" style="position:absolute;left:936px;top:{local_head_cy - 32}px;width:64px;height:64px;border-radius:50%;object-fit:contain;background:#fff;" />'
            f'<div style="position:absolute;right:158px;top:{local_head_cy - 26}px;font-size:36px;font-weight:700;line-height:52px;color:#10141F;"><span style="font-size:26px;font-weight:400;color:#616975;">得到 </span>{b_name}</div>'
            f'<div style="position:absolute;left:508px;top:{local_head_cy - 32}px;width:64px;height:64px;border-radius:32px;background:#F3F4F8;display:flex;align-items:center;justify-content:center;">'
            '<svg width="32" height="32" viewBox="0 0 24 24" fill="none" stroke="#C11010" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="M4 8h15m0 0l-4-4m4 4l-4 4M20 16H5m0 0l4-4m-4 4l4 4"/></svg></div>'
            + rows_html
            + ("" if last else f'<div style="position:absolute;left:80px;top:{h - 2}px;width:920px;height:2px;background:#E5E8EF;"></div>')
            + "</div>"
        )

    b1_top = 426
    b1_h, b1 = trade_block(b1_top, "2025年2月2日", "lal", "湖人", ["卢卡·东契奇", "克勒贝尔、莫里斯"], "dal", "独行侠", ["安东尼·戴维斯", "克里斯蒂", "2029 首轮签 ×1"], last=False)
    b2_top = b1_top + b1_h + 20
    b2_h, b2 = trade_block(b2_top, "2024年12月30日", "lal", "湖人", ["芬尼-史密斯", "米尔顿"], "bkn", "篮网", ["拉塞尔、刘易斯", "次轮签 ×3"], last=True)

    rumor_title_y = b2_top + b2_h + 22
    rumor1_top = rumor_title_y + 48
    rumor2_top = rumor1_top + 118
    note_y = rumor2_top + 112
    footer_y = note_y + 52
    H = footer_y + 132

    inner = f"""
    <div style="position:absolute;left:36px;top:36px;width:1008px;height:{H - 72}px;border-radius:56px;background:#FFFFFF;border:2px solid #E1E6EF;"></div>
    <div style="position:absolute;left:80px;top:66px;font-size:40px;font-weight:700;color:#10141F;">湖人 · 交易动态汇总</div>
    <div style="position:absolute;right:80px;top:76px;font-size:27px;color:#616975;">交易截止窗口追踪</div>
    <img src="assets/logo_lal.png" style="position:absolute;left:80px;top:128px;width:76px;height:76px;border-radius:50%;object-fit:contain;background:#fff;" />
    <div style="position:absolute;left:172px;top:138px;font-size:44px;font-weight:700;color:#10141F;">洛杉矶湖人</div>
    <div style="position:absolute;left:172px;top:194px;font-size:25px;color:#616975;">交易达成与 Shams 爆料摘要</div>
    <div style="position:absolute;right:80px;top:152px;font-size:28px;color:#C11010;font-weight:600;">距截止 42 天</div>

    <div style="position:absolute;left:80px;top:232px;width:920px;height:2px;background:#E5E8EF;"></div>

    <div style="position:absolute;left:80px;top:252px;width:306px;">
      <div style="font-size:50px;font-weight:700;color:#C11010;line-height:62px;">2 <span style="font-size:26px;font-weight:500;color:#10141F;">笔</span></div>
      <div style="font-size:25px;color:#616975;margin-top:4px;">交易达成</div></div>
    <div style="position:absolute;left:387px;top:252px;width:306px;">
      <div style="font-size:50px;font-weight:700;color:#10141F;line-height:62px;">2 <span style="font-size:26px;font-weight:500;color:#10141F;">条</span></div>
      <div style="font-size:25px;color:#616975;margin-top:4px;">Shams 爆料</div></div>
    <div style="position:absolute;left:694px;top:252px;width:306px;">
      <div style="font-size:50px;font-weight:700;color:#10141F;line-height:62px;">42 <span style="font-size:26px;font-weight:500;color:#10141F;">天</span></div>
      <div style="font-size:25px;color:#616975;margin-top:4px;">距 2月12日 交易截止</div></div>

    <div style="position:absolute;left:80px;top:390px;width:920px;height:2px;background:#E5E8EF;"></div>

    {b1}
    {b2}

    <div style="position:absolute;left:80px;top:{rumor_title_y}px;font-size:30px;font-weight:700;color:#10141F;">相关流言与爆料</div>
    <div style="position:absolute;right:80px;top:{rumor_title_y + 4}px;font-size:23px;color:#616975;">Shams Charania · 译文摘要</div>

    <div style="position:absolute;left:80px;top:{rumor1_top}px;width:920px;font-size:33px;line-height:46px;color:#10141F;">
      <span style="color:#C11010;font-weight:700;">· </span>湖人、独行侠与爵士达成三方交易，东契奇前往洛杉矶，戴维斯转投达拉斯。
    </div>
    <div style="position:absolute;left:80px;top:{rumor2_top}px;width:920px;font-size:33px;line-height:46px;color:#10141F;">
      <span style="color:#C11010;font-weight:700;">· </span>湖人持续评估阵容深度与侧翼补强方案，薪资匹配空间与选秀资产组合成为关注焦点。
    </div>

    <div style="position:absolute;left:80px;top:{note_y}px;width:920px;font-size:24px;color:#616975;">机器翻译仅供参考 · 以官方公告为准 · 三方交易仅展示主双方筹码</div>

    <div style="position:absolute;left:80px;top:{footer_y}px;width:920px;height:2px;background:#E5E8EF;"></div>
    <img src="assets/brand.png" style="position:absolute;left:80px;top:{footer_y + 26}px;width:64px;height:64px;border-radius:14px;" />
    <div style="position:absolute;left:160px;top:{footer_y + 26}px;font-size:34px;font-weight:700;color:#10141F;line-height:40px;">一域 <span style="font-size:26px;font-weight:500;color:#616975;">OneField</span></div>
    <div style="position:absolute;left:160px;top:{footer_y + 70}px;font-size:23px;color:#616975;">不止于比赛</div>
    <div style="position:absolute;right:80px;top:{footer_y + 44}px;font-size:24px;color:#616975;">非官方第三方客户端</div>
    """

    disp_h = round(H * scale)
    poster = (
        f'<div style="position:relative;width:{scale_w}px;height:{disp_h}px;overflow:hidden;border-radius:18px;box-shadow:0 4px 20px rgba(20,28,45,0.08);">'
        f'<div style="position:absolute;left:0;top:0;width:1080px;height:{H}px;background:#F2F2F7;transform:scale({scale});transform-origin:0 0;">'
        + inner + "</div></div>"
    )
    bottom_bar = (
        '<div style="position:absolute;left:16px;right:16px;bottom:34px;display:flex;gap:10px;">'
        '<div style="flex:1;height:48px;border-radius:24px;background:rgba(118,118,128,0.12);display:flex;align-items:center;justify-content:center;font-size:17px;font-weight:500;color:#10141F;">保存图片</div>'
        '<div style="flex:1;height:48px;border-radius:24px;background:#E81313;display:flex;align-items:center;justify-content:center;font-size:17px;font-weight:600;color:#FFFFFF;">分享图片</div></div>'
    )
    cap = f'<div style="text-align:center;font-size:11px;color:#616975;margin-top:10px;">1080 × {H} · 本地生成 · 色板跟随当前深浅主题</div>'
    mid = f'<div style="position:absolute;left:0;right:0;top:104px;display:flex;flex-direction:column;align-items:center;">{poster}{cap}</div>'
    html06 = sub_top("交易汇总海报", '<div style="width:44px;height:44px;flex:none;"></div>') + mid + bottom_bar
    render_phone(html06, os.path.join(OUT, "06_湖人交易汇总海报_预览_1440x3200.png"), EXTRA_CSS + ".bottom-scrim{display:none;}")


# ---------------- 07 / 08 离线缓存轻提示 ----------------
def offline_pill(dark=False):
    icon_c = "#F58989" if dark else "#C11010"
    bg = "#24272D" if dark else "#F9FAFD"
    ring = "rgba(255,255,255,0.20)" if dark else "#C4D0E2"
    t1 = "#F2F4F8" if dark else "#10141F"
    t3 = "#A8B1BE" if dark else "#616975"
    return (
        f'<div style="position:absolute;left:50%;transform:translateX(-50%);bottom:92px;height:36px;border-radius:18px;background:{bg};border:1px solid {ring};box-shadow:0 3px 12px rgba(15,23,42,0.10);display:flex;align-items:center;padding:0 6px 0 12px;z-index:25;white-space:nowrap;">'
        + IC_WIFI_OFF.format(c=icon_c)
        + f'<span style="font-size:12px;font-weight:500;color:{t1};margin-left:6px;font-variant-numeric:tabular-nums;">离线模式 · 缓存更新于 <span style="font-weight:400;color:{t3};">10:42</span></span>'
        + f'<div style="width:0.5px;height:14px;background:{ring};margin:0 8px;"></div>'
        + f'<span style="font-size:12px;font-weight:600;color:{icon_c};padding-right:6px;">重试</span></div>'
    )


def render_offline_screens():
    # 07 浅色比赛页
    icons = rbtn(IC_SHARE.format(c="#10141F")) + rbtn(IC_FILTER.format(c="#10141F"))
    days = [("周三", "30"), ("周四", "31"), ("周五", "1"), ("周六", "2"), ("周日", "3"), ("周一", "4"), ("周二", "5")]
    date_cells = "".join(
        f'<div class="ch-cell" style="flex-direction:column;gap:0;font-size:11px;line-height:13px;{"background:#F9FAFD;color:#C11010;font-weight:600;box-shadow:0 1px 3px rgba(16,24,32,0.08);" if i == 2 else ""}border-radius:16px;margin:1px 0;"><span style="font-size:10px;font-weight:400;">{d}</span><span style="font-size:14px;line-height:17px;">{n}</span></div>'
        for i, (d, n) in enumerate(days)
    )
    dbar = f'<div class="ch-bar">{date_cells}</div>'
    sport_chips = (
        '<div style="display:flex;gap:8px;padding:0 16px;height:44px;align-items:center;">'
        '<div style="height:32px;border-radius:16px;background:#F9FAFD;border:1px solid #C4D0E2;color:#C11010;font-weight:600;font-size:13px;padding:0 12px;display:flex;align-items:center;">全部</div>'
        '<div style="height:32px;border-radius:16px;background:#F9FAFD;border:1px solid #C4D0E2;font-size:13px;padding:0 12px;display:flex;align-items:center;">篮球</div>'
        '<div style="height:32px;border-radius:16px;background:#F9FAFD;border:1px solid #C4D0E2;font-size:13px;padding:0 12px;display:flex;align-items:center;">足球</div>'
        '<div style="height:32px;border-radius:16px;background:#F9FAFD;border:1px solid #C4D0E2;font-size:13px;padding:0 12px;display:flex;align-items:center;">电竞</div>'
        '<div style="flex:1;"></div>'
        '<div style="height:30px;border-radius:15px;background:rgba(255,255,255,0.8);font-size:12px;color:#616975;padding:0 10px;display:flex;align-items:center;">隐藏已完赛</div></div>'
    )

    def mcard(lg1, n1, rec1, lg2, n2, rec2, s1, s2, st, st_col, prob, prob_label="实时胜率参考"):
        return f"""
        <div class="glass-card" style="margin:0 16px;padding:12px 14px;border-radius:20px;">
          <div style="display:flex;align-items:center;">
            <div style="width:108px;flex:none;display:flex;flex-direction:column;align-items:center;">
              <div style="display:flex;align-items:center;gap:5px;">{logo_img(lg1, 24)}<span style="font-size:14px;font-weight:600;">{n1}</span></div>
              <span style="font-size:11px;color:#616975;margin-top:5px;">{rec1}</span></div>
            <div style="flex:1;display:flex;flex-direction:column;align-items:center;">
              <div style="font-size:12px;font-weight:600;color:{st_col};">{st}</div>
              <div style="font-size:26px;line-height:36px;font-weight:700;font-variant-numeric:tabular-nums;margin-top:2px;">{s1}<span style="color:#7A808B;margin:0 2px;">:</span>{s2}</div>
            </div>
            <div style="width:108px;flex:none;display:flex;flex-direction:column;align-items:center;">
              <div style="display:flex;align-items:center;gap:5px;"><span style="font-size:14px;font-weight:600;">{n2}</span>{logo_img(lg2, 24)}</div>
              <span style="font-size:11px;color:#616975;margin-top:5px;">{rec2}</span></div>
          </div>
          <div style="margin-top:10px;height:46px;border-radius:12px;background:rgba(120,120,128,0.08);padding:7px 10px;">
            <div style="display:flex;justify-content:space-between;font-size:11px;line-height:14px;"><span style="color:#C11010;font-weight:600;">{prob[0]}%</span><span style="color:#616975;">{prob_label}</span><span style="font-weight:600;">{100 - prob[0]}%</span></div>
            <div style="margin-top:5px;height:5px;border-radius:3px;background:#DDE3EC;overflow:hidden;"><div style="width:{prob[0]}%;height:5px;background:#F04444;"></div></div>
          </div>
        </div>"""

    grp = '<div style="padding:8px 20px 8px;font-size:13px;font-weight:600;color:#616975;">NBA常规赛</div>'
    cards = (
        mcard("assets/logo_lal.png", "湖人", "西4 · 22胜11负", "assets/logo_bos.png", "凯尔特人", "东1 · 26胜7负", "112", "108", "已结束 · 全场", "#616975", (38,), "赛前模型预测")
        + '<div style="height:10px;"></div>'
        + mcard("assets/logo_gs.png", "勇士", "西6 · 20胜13负", "assets/logo_den.png", "掘金", "西2 · 24胜10负", "98", "101", "Q4 03:24", "#C11010", (44,))
    )
    html07 = (
        main_header("比赛", icons) + dbar
        + f'<div style="position:absolute;left:0;right:0;top:144px;">{sport_chips}{grp}{cards}</div>'
        + offline_pill(False) + tabbar(1)
    )
    render_phone(html07, os.path.join(OUT, "07_离线缓存轻提示_浅色比赛页_1440x3200.png"), EXTRA_CSS)

    # 08 深色首页
    icons_d = rbtn(IC_SWAP.format(c="#F2F4F8")) + rbtn(IC_SEARCH.format(c="#F2F4F8"))
    feed_cards = ""
    samples = [
        ("assets/logo_lal.png", "湖人专区 · 湖人国度", "深度复盘：东契奇加盟湖人后的高位挡拆体系与防守轮转变化", "2.1w", "486"),
        ("assets/logo_bos.png", "凯尔特人专区", "绿军本赛季客场背靠背攻防效率统计与轮换阵容观察", "8,420", "213"),
    ]
    for lg, bd, title, lights, reps in samples:
        feed_cards += f"""
        <div class="glass-card" style="margin:0 16px;padding:12px;border-radius:16px;">
          <div style="display:flex;gap:12px;">
            <div style="flex:1;min-width:0;">
              <div style="font-size:14px;line-height:21px;font-weight:600;color:#F2F4F8;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden;">{title}</div>
              <div style="margin-top:10px;display:flex;align-items:center;font-size:12px;color:#A8B1BE;">
                <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="#D9A62E" stroke-width="2"><path d="M9 18h6M10 21h4M12 3a6 6 0 0 0-3.5 10.8c.6.5 1 1.2 1 2.2h5c0-1 .4-1.7 1-2.2A6 6 0 0 0 12 3z"/></svg><span style="margin-left:3px;">{lights}</span>
                <svg style="margin-left:12px;" width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="#A8B1BE" stroke-width="2"><path d="M21 12a8 8 0 0 1-8 8H5l-2 2V12a8 8 0 0 1 8-8h2a8 8 0 0 1 8 8z"/></svg><span style="margin-left:3px;">{reps}</span>
                <span style="margin-left:auto;font-size:11px;" class="ell">{bd}</span>
              </div>
            </div>
            <div style="width:92px;height:70px;border-radius:10px;background:#232832;flex:none;display:flex;align-items:center;justify-content:center;">{logo_img(lg, 48)}</div>
          </div>
        </div>"""
    html08 = (
        main_header("首页", icons_d)
        + ch_bar(["推荐", "热帖", "步行街", "篮球", "电竞", "数码"], 0)
        + f'<div style="position:absolute;left:0;right:0;top:140px;display:flex;flex-direction:column;gap:12px;">{feed_cards}</div>'
        + offline_pill(True) + tabbar(0)
    )
    render_phone(html08, os.path.join(OUT, "08_离线缓存轻提示_深色首页_1440x3200.png"), EXTRA_CSS + DARK_CSS)


data_team_screen("diff", 0, "01_球队榜方案A_多列宽表_净胜排序_1440x3200.png", "球队场均数据 · 按净胜分排序")
data_team_screen("tp", 3, "02_球队榜方案A_右滑更多列与三分排序_1440x3200.png", "球队场均数据 · 按三分命中率排序")
render_scheme_b()
render_trade_screens()
build_poster_html(340)
render_offline_screens()
print("DONE")
