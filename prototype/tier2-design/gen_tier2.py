# -*- coding: utf-8 -*-
import os
import sys
import json

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, "..", ".."))
sys.path.insert(0, os.path.join(ROOT, "prototype"))
from render_phone import render_phone, tabbar, HOME_BAR

ACCENT = "#C11010"
INK = "#10141F"
T2 = "#5A6069"
T3 = "#8A9099"
RING = "#C4D0E2"

EXTRA_CSS = """
.sub-top { position:absolute; left:0; right:0; top:24px; height:56px; padding:0 16px; display:flex; align-items:center; z-index:30; background:rgba(242,242,247,0.95); }
.sub-title { position:absolute; left:64px; right:64px; text-align:center; font-size:17px; line-height:22px; font-weight:600; color:#10141F; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.page { position:absolute; left:16px; right:16px; top:100px; }
.cap { height:32px; padding:0 11px; border-radius:16px; display:inline-flex; align-items:center; justify-content:center; font-size:12px; line-height:16px; font-weight:500; color:#10141F; background:rgba(255,255,255,0.62); border:1px solid rgba(196,208,226,0.75); white-space:nowrap; flex:none; }
.cap.on { background:#F9FAFD; color:#C11010; font-weight:600; border-color:#C4D0E2; box-shadow:0 1px 3px rgba(16,24,32,0.08); }
.seg { height:48px; background:rgba(118,118,128,0.13); border-radius:24px; padding:4px; display:flex; }
.seg-c { flex:1; border-radius:20px; display:flex; align-items:center; justify-content:center; font-size:13.5px; font-weight:500; color:#5A6069; }
.seg-c.on { background:#F9FAFD; color:#C11010; font-weight:600; border:1px solid #C4D0E2; box-shadow:0 1px 3px rgba(16,24,32,0.08); }
.g20 { background:rgba(255,255,255,0.97); border:0.5px solid #CFD8E4; border-radius:20px; }
.g26 { background:rgba(255,255,255,0.97); border:0.5px solid #CFD8E4; border-radius:26px; }
.ell { white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.hl { height:0.5px; background:rgba(196,208,226,0.72); }
.cap-h { font-size:12px; line-height:16px; color:#8A9099; margin:10px 4px 6px; font-weight:500; }
.foot { font-size:11.5px; line-height:17px; color:#8A9099; margin:8px 6px 0; }
.rbtn2 { width:44px; height:44px; border-radius:22px; background:#F9FAFD; border:1px solid #C4D0E2; display:inline-flex; align-items:center; justify-content:center; flex:none; }
.sw { width:44px; height:26px; border-radius:13px; background:#C11010; position:relative; flex:none; }
.sw i { position:absolute; top:2px; left:20px; width:22px; height:22px; border-radius:11px; background:#fff; box-shadow:0 1px 3px rgba(0,0,0,0.18); }
"""

def ic(inner, size=20, color="currentColor", sw=1.8):
    return f'<svg width="{size}" height="{size}" viewBox="0 0 24 24" fill="none" stroke="{color}" stroke-width="{sw}" stroke-linecap="round" stroke-linejoin="round" style="flex:none">{inner}</svg>'

BACK = '<path d="M14.5 5.5 8 12l6.5 6.5"/>'
CHEV = '<path d="M9.5 6 15.5 12l-6 6"/>'
SHARE = '<path d="M12 15V3.5m0 0L7.8 7.7M12 3.5l4.2 4.2"/><path d="M6 11H5.2A1.7 1.7 0 0 0 3.5 12.7v6.1a1.7 1.7 0 0 0 1.7 1.7h13.6a1.7 1.7 0 0 0 1.7-1.7v-6.1a1.7 1.7 0 0 0-1.7-1.7H18"/>'
REFRESH = '<path d="M20 11a8 8 0 1 0-2.4 5.7"/><path d="M20 4v7h-7"/>'
TROPHY = '<path d="M8 4h8v5a4 4 0 0 1-8 0V4Z"/><path d="M8 6H4.5v1.5A3.5 3.5 0 0 0 8 11M16 6h3.5v1.5A3.5 3.5 0 0 1 16 11M12 13v4m-4 3h8m-6-3h4v3h-4z"/>'
BRACKET = '<path d="M4 5h5v5H4zM4 14h5v5H4zM15 9.5h5v5h-5zM9 7.5h3v9H9m6-4.5h3"/>'

def sub_top(title, right=""):
    return f'<div class="sub-top"><div class="rbtn2">{ic(BACK)}</div><div class="sub-title">{title}</div><div style="margin-left:auto;">{right}</div></div>'

STAND = json.load(open(os.path.join(HERE, "assets/standings.json"), encoding="utf-8"))
TOP3P = json.load(open(os.path.join(HERE, "assets/top3p.json"), encoding="utf-8"))

EAST = STAND["Eastern Conference"][:10]
WEST = STAND["Western Conference"][:10]

CN_TEAM = {
    "Boston Celtics": "凯尔特人", "Philadelphia 76ers": "76人", "Miami Heat": "热火", "Atlanta Hawks": "老鹰",
    "Detroit Pistons": "活塞", "Orlando Magic": "魔术", "New York Knicks": "尼克斯", "Cleveland Cavaliers": "骑士",
    "Indiana Pacers": "步行者", "Charlotte Hornets": "黄蜂", "San Antonio Spurs": "马刺", "Los Angeles Lakers": "湖人",
    "Houston Rockets": "火箭", "Minnesota Timberwolves": "森林狼", "Dallas Mavericks": "独行侠", "Memphis Grizzlies": "灰熊",
    "Denver Nuggets": "掘金", "Oklahoma City Thunder": "雷霆", "Portland Trail Blazers": "开拓者", "Phoenix Suns": "太阳",
}
CN_P = {
    "Stephen Curry": "库里", "Luka Doncic": "东契奇", "Desmond Bane": "贝恩", "Lauri Markkanen": "马尔卡宁",
    "Klay Thompson": "汤普森", "LaMelo Ball": "拉梅洛·鲍尔", "Duncan Robinson": "罗宾逊", "Tristan da Silva": "达席尔瓦",
    "Jamal Murray": "穆雷", "Jayson Tatum": "塔图姆",
}
CN_P_TEAM = {
    "Warriors": "勇士", "Lakers": "湖人", "Magic": "魔术", "Jazz": "爵士", "Heat": "热火",
    "Timberwolves": "森林狼", "Pistons": "活塞", "Nuggets": "掘金", "Celtics": "凯尔特人",
}

def seed(e):
    return int(float(e["seed"]))

def team_logo_img(e, size=22):
    return f'<img src="assets/logo_{e["id"]}.png" style="width:{size}px;height:{size}px;object-fit:contain;flex:none;"/>'

def matchup_row(a, b, label, compact=False):
    # symmetric pairing row: left seed+name+logo | center small pill | right logo+name+seed
    row_h = 36 if compact else 40
    fsz = 12.5 if compact else 13
    lgo = 20 if compact else 22
    return f'''<div style="height:{row_h}px;display:flex;align-items:center;justify-content:space-between;">
      <div style="flex:1;display:flex;align-items:center;min-width:0;">
        <span style="width:16px;font-size:11px;color:{T3};font-weight:600;flex:none;">{seed(a)}</span>
        <span class="ell" style="font-size:{fsz}px;color:{INK};font-weight:500;">{CN_TEAM[a["name"]]}</span>
        <span style="margin-left:5px;display:flex;">{team_logo_img(a, lgo)}</span>
      </div>
      <div style="width:52px;display:flex;justify-content:center;flex:none;"><span style="font-size:10.5px;color:{ACCENT};background:rgba(193,16,16,0.07);padding:2px 7px;border-radius:8px;font-weight:600;">{label}</span></div>
      <div style="flex:1;display:flex;align-items:center;justify-content:flex-end;min-width:0;">
        <span style="margin-right:5px;display:flex;">{team_logo_img(b, lgo)}</span>
        <span class="ell" style="font-size:{fsz}px;color:{INK};font-weight:500;">{CN_TEAM[b["name"]]}</span>
        <span style="width:16px;text-align:right;font-size:11px;color:{T3};font-weight:600;flex:none;">{seed(b)}</span>
      </div>
    </div>'''

def conf_module_rows(teams, compact=False):
    by_seed = {seed(e): e for e in teams}
    playin = matchup_row(by_seed[7], by_seed[8], "7 vs 8", compact) + matchup_row(by_seed[9], by_seed[10], "9 vs 10", compact)
    bracket_order = [(1, 8), (4, 5), (3, 6), (2, 7)]
    first_round = ""
    for i, (s1, s2) in enumerate(bracket_order):
        first_round += matchup_row(by_seed[s1], by_seed[s2], f"{s1} vs {s2}", compact)
        if i == 1:
            # subtle half-group breathing gap via tiny spacer div
            first_round += '<div style="height:4px;"></div>'
    return playin, first_round

def s01():
    leagues = ["NBA", "英超", "西甲", "德甲", "意甲", "欧冠"]
    lg_html = '<div style="display:flex;gap:7px;margin:2px 16px 12px;">' + "".join(
        f'<div class="cap{" on" if i==0 else ""}" style="flex:1;padding:0 4px;">{l}</div>' for i, l in enumerate(leagues)
    ) + '</div>'
    east_rows = ""
    for i, e in enumerate(EAST[:6]):
        bar_color = ACCENT if i < 6 else "#D8A72B"
        wp = round(e["w"] / (e["w"] + e["l"]) * 100)
        east_rows += f'''<div style="display:flex;align-items:center;height:42px;padding:0 12px 0 14px;position:relative;">
          <span style="position:absolute;left:0;top:8px;bottom:8px;width:3px;border-radius:2px;background:{bar_color};"></span>
          <span style="width:22px;font-size:12px;color:{T2};font-weight:600;">{seed(e)}</span>
          {team_logo_img(e, 24)}
          <span style="margin-left:7px;font-size:13px;font-weight:600;color:{INK};flex:1;">{CN_TEAM[e["name"]]}</span>
          <span style="width:30px;text-align:right;font-size:12.5px;color:{T2};font-variant-numeric:tabular-nums;">{int(e["w"])}</span>
          <span style="width:30px;text-align:right;font-size:12.5px;color:{T2};font-variant-numeric:tabular-nums;">{int(e["l"])}</span>
          <span style="width:44px;text-align:right;font-size:12px;color:{T2};font-variant-numeric:tabular-nums;">{wp}%</span>
        </div>''' + (f'<div class="hl" style="margin-left:40px;"></div>' if i < 5 else "")

    entry = f'''<div class="g20" style="margin:0 16px 10px;padding:12px;display:flex;align-items:center;">
      <div style="width:38px;height:38px;border-radius:11px;background:rgba(120,120,128,0.10);display:flex;align-items:center;justify-content:center;margin-right:11px;flex:none;">{ic(TROPHY, 21, ACCENT)}</div>
      <div style="flex:1;min-width:0;">
        <div style="display:flex;align-items:center;white-space:nowrap;"><span style="font-size:15px;font-weight:600;color:{INK};">季后赛模拟对阵</span><span style="font-size:11px;color:{ACCENT};margin-left:7px;">附加赛 · 首轮推演</span></div>
        <div class="ell" style="font-size:11.5px;color:{T3};margin-top:3px;">当前第 1：东 · 凯尔特人 / 西 · 马刺</div>
      </div>
      <span style="color:{T3};margin-left:8px;">{ic(CHEV, 16)}</span>
    </div>'''

    html = f'''
    <div style="margin-top:24px;height:56px;display:flex;align-items:center;justify-content:space-between;padding:0 16px;">
      <span style="font-size:24px;font-weight:700;">数据</span>
      <div class="rbtn2">{ic(REFRESH, 19)}</div>
    </div>
    {lg_html}
    <div style="display:flex;justify-content:space-between;align-items:baseline;margin:2px 18px 8px;">
      <span style="font-size:15px;font-weight:600;">球队排名</span>
      <span style="font-size:11px;color:{T3};">胜场 · 负场 · 胜率</span>
    </div>
    {entry}
    <div style="margin:0 16px;" class="g20">
      <div style="padding:11px 14px 6px;font-size:14px;font-weight:600;">东部联盟</div>
      <div style="display:flex;align-items:center;padding:4px 12px 6px 40px;font-size:10.5px;color:{T3};">
        <span style="flex:1;">球队</span><span style="width:30px;text-align:right;">胜</span><span style="width:30px;text-align:right;">负</span><span style="width:44px;text-align:right;">胜率</span>
      </div>
      {east_rows}
    </div>
    {tabbar(2)}
    '''
    return html

def s02():
    e_play, e_fr = conf_module_rows(EAST)
    w_play, _ = conf_module_rows(WEST)
    w_play, _ = conf_module_rows(WEST)
    html = sub_top("季后赛模拟对阵", f'<div class="rbtn2">{ic(SHARE, 19)}</div>') + f'''
    <div class="page">
      <div class="g20" style="padding:6px 14px 8px;margin-bottom:10px;">
        <div style="min-height:44px;display:flex;align-items:center;justify-content:space-between;">
          <span style="font-size:14.5px;font-weight:500;">计入附加赛</span>
          <div class="sw"><i></i></div>
        </div>
        <div style="font-size:11px;color:{T3};margin-top:1px;">按当前排名实时推演 · 点击球队查看详情</div>
      </div>

      <div class="g20" style="padding:11px 13px;margin-bottom:12px;">
        <div style="display:flex;justify-content:space-between;align-items:center;height:22px;margin-bottom:8px;">
          <span style="font-size:15px;font-weight:600;">东部联盟</span>
          <span style="font-size:11px;color:{T3};">1–6 直通 · 7–10 附加赛</span>
        </div>
        <div style="background:rgba(120,120,128,0.07);border-radius:14px;padding:8px 10px;margin-bottom:10px;">
          <div style="font-size:11px;font-weight:600;color:{T2};margin-bottom:3px;">附加赛（第 7–10 名）</div>
          {e_play}
          <div style="font-size:10px;line-height:14px;color:{T3};margin-top:5px;">7/8 胜者直通；负者与 9/10 胜者争夺第 8 席位</div>
        </div>
        <div style="font-size:11.5px;font-weight:600;color:{T2};margin:2px 0 4px;">首轮模拟对阵<span style="font-weight:400;color:{T3};margin-left:6px;">按当前种子直接配对</span></div>
        {e_fr}
      </div>

      <div class="g20" style="padding:11px 13px;">
        <div style="display:flex;justify-content:space-between;align-items:center;height:22px;margin-bottom:8px;">
          <span style="font-size:15px;font-weight:600;">西部联盟</span>
          <span style="font-size:11px;color:{T3};">1–6 直通 · 7–10 附加赛</span>
        </div>
        <div style="background:rgba(120,120,128,0.07);border-radius:14px;padding:8px 10px;">
          <div style="font-size:11px;font-weight:600;color:{T2};margin-bottom:3px;">附加赛（第 7–10 名）</div>
          {w_play}
          <div style="font-size:10px;line-height:14px;color:{T3};margin-top:5px;">7/8 胜者直通；负者与 9/10 胜者争夺第 8 席位</div>
        </div>
      </div>
      <div class="foot">首轮按当前 1–8 名种子直接配对（未预演附加赛胜负）；可下滑查看西部首轮。</div>
    </div>
    '''
    return html

def poster_conf_block(title, teams, dark=False):
    e_play, e_fr = conf_module_rows(teams, compact=True)
    bg = "#F5F6F9"
    ink = "#10141F"
    return f'''<div style="background:{bg};border-radius:10px;padding:7px 10px 6px;margin-bottom:8px;">
      <div style="display:flex;justify-content:space-between;align-items:center;font-size:11px;font-weight:700;color:{ink};margin-bottom:4px;">
        <span>{title}</span><span style="font-size:8.5px;font-weight:500;color:#6B7280;">附加赛 · 首轮配对</span>
      </div>
      {e_play}
      <div style="height:0.5px;background:#E3E7EE;margin:3px 0 5px;"></div>
      {e_fr}
    </div>'''

# Poster uses compact typography independent of screen row height
def poster_pair_row(a, b, label):
    return f'''<div style="display:flex;align-items:center;height:21px;font-size:10.5px;">
      <div style="flex:1;display:flex;align-items:center;"><span style="color:#6B7280;width:13px;font-size:9px;">{seed(a)}</span><span style="color:#10141F;font-weight:600;">{CN_TEAM[a["name"]]}</span></div>
      <span style="width:50px;text-align:center;font-size:8.5px;color:#C11010;font-weight:700;">{label}</span>
      <div style="flex:1;display:flex;align-items:center;justify-content:flex-end;"><span style="color:#10141F;font-weight:600;">{CN_TEAM[b["name"]]}</span><span style="color:#6B7280;width:13px;text-align:right;font-size:9px;">{seed(b)}</span></div>
    </div>'''

def poster_conf(title, teams):
    by_seed = {seed(e): e for e in teams}
    s = f'<div style="background:#F5F6F8;border-radius:10px;padding:7px 10px 7px;margin-bottom:7px;">'
    s += f'<div style="font-size:11.5px;font-weight:800;color:#10141F;margin-bottom:4px;">{title}</div>'
    s += f'<div style="font-size:8.5px;color:#6B7280;font-weight:600;margin-bottom:1px;">附加赛（首轮按当前 1–8 种子配对）</div>'
    s += poster_pair_row(by_seed[7], by_seed[8], "7 vs 8") + poster_pair_row(by_seed[9], by_seed[10], "9 vs 10")
    s += '<div style="height:0.5px;background:#E3E7EE;margin:4px 0 4px;"></div>'
    s += f'<div style="font-size:8.5px;color:#6B7280;font-weight:600;margin-bottom:1px;">首轮</div>'
    for i, (x, y) in enumerate([(1,8),(4,5),(3,6),(2,7)]):
        s += poster_pair_row(by_seed[x], by_seed[y], f"{x} vs {y}")
    s += '</div>'
    return s

def s03():
    poster = f'''<div style="width:310px;background:#FFFFFF;border-radius:14px;border:0.5px solid #D7DEE9;box-shadow:0 6px 22px rgba(16,24,32,0.08);padding:12px 12px 10px;">
      <div style="display:flex;justify-content:space-between;align-items:center;">
        <span style="background:#FBEAEA;color:#C11010;font-size:10px;font-weight:800;padding:3px 8px;border-radius:9px;">季后赛模拟对阵</span>
        <span style="font-size:9px;color:#6B7280;">12月30日 · 按当前排名</span>
      </div>
      <div style="font-size:8.5px;color:#6B7280;margin:7px 0 7px;line-height:12px;">附加赛规则：7/8 胜者直通季后赛，负者与 9/10 胜者争夺第 8 席位</div>
      {poster_conf("东部联盟", EAST)}
      {poster_conf("西部联盟", WEST)}
      <div style="display:flex;justify-content:space-between;align-items:center;margin-top:2px;font-size:9px;color:#6B7280;">
        <span style="font-weight:800;color:#10141F;">一域 OneField</span><span>模拟推演仅供参考</span>
      </div>
    </div>'''
    return sub_top("模拟对阵海报") + f'''
    <div style="position:absolute;left:0;right:0;top:96px;bottom:96px;display:flex;flex-direction:column;align-items:center;justify-content:center;">
      {poster}
      <div style="font-size:11px;color:{T3};margin-top:9px;">1080 宽高清绘制 · 关闭附加赛时对应区块自动收起不留空白</div>
    </div>
    <div style="position:absolute;left:16px;right:16px;bottom:28px;height:48px;display:flex;gap:10px;z-index:25;">
      <div style="flex:1;border-radius:24px;background:#F9FAFD;border:1px solid #C4D0E2;display:flex;align-items:center;justify-content:center;font-size:15px;font-weight:600;color:{INK};">保存图片</div>
      <div style="flex:1;border-radius:24px;background:#C11010;display:flex;align-items:center;justify-content:center;font-size:15px;font-weight:600;color:#FFFFFF;">分享图片</div>
    </div>'''


def s04():
    labels = ["得分", "篮板", "助攻", "抢断", "盖帽", "场均三分", "投篮命中率", "三分命中率", "罚球命中率", "上场时间"]
    cap_html = '<div style="display:flex;flex-wrap:wrap;gap:8px;margin:0 0 10px;">'
    for lb in labels:
        on = (lb == "场均三分")
        cap_html += f'<div class="cap{" on" if on else ""}" style="height:32px;padding:0 12px;font-size:12.5px;">{lb}</div>'
    cap_html += '</div>'

    rows_html = ""
    top10 = TOP3P[:10]
    for i, p in enumerate(top10[:7]):
        rank_color = ACCENT if i < 3 else T2
        rows_html += f'<div style="height:48px;display:flex;align-items:center;">'
        rows_html += f'<span style="width:22px;font-size:12.5px;font-weight:{700 if i < 3 else 500};color:{rank_color};flex:none;">{i+1}</span>'
        rows_html += f'<img src="assets/av_{p["id"]}.png" style="width:32px;height:32px;border-radius:16px;object-fit:cover;margin-left:2px;margin-right:8px;flex:none;background:#E9EDF4;"/>'
        rows_html += f'<div style="flex:1;min-width:0;"><div class="ell" style="font-size:13px;font-weight:600;color:{INK};line-height:17px;">{CN_P[p["name"]]}</div><div class="ell" style="font-size:10.5px;color:{T3};line-height:14px;margin-top:1px;">{CN_P_TEAM.get(p["team"], p["team"])}</div></div>'
        rows_html += f'<span style="width:48px;text-align:right;font-size:11.5px;color:{T3};font-variant-numeric:tabular-nums;">{p.get("gp", "—")}</span>'
        rows_html += f'<span style="width:64px;text-align:right;font-size:14.5px;font-weight:700;color:{INK};font-variant-numeric:tabular-nums;">{p["val"]}</span>'
        rows_html += '</div>'
        if i < 6:
            rows_html += '<div class="hl" style="margin-left:38px;"></div>'

    html = f'''
    <div style="margin-top:24px;height:56px;display:flex;align-items:center;justify-content:space-between;padding:0 16px;">
      <span style="font-size:24px;font-weight:700;">数据</span>
      <div class="rbtn2">{ic(REFRESH, 19)}</div>
    </div>
    <div style="display:flex;gap:7px;margin:2px 16px 12px;">
      <div class="cap on" style="flex:1;padding:0 4px;">NBA</div><div class="cap" style="flex:1;padding:0 4px;">英超</div><div class="cap" style="flex:1;padding:0 4px;">西甲</div><div class="cap" style="flex:1;padding:0 4px;">德甲</div><div class="cap" style="flex:1;padding:0 4px;">意甲</div><div class="cap" style="flex:1;padding:0 4px;">欧冠</div>
    </div>
    <div style="padding:0 16px;">
      <div style="display:flex;align-items:center;margin-bottom:10px;">
        <span style="font-size:15px;font-weight:600;">球员单赛季场均数据</span>
        <span style="margin-left:auto;font-size:11.5px;color:{T3};margin-right:8px;">前 20 名</span>
        <div style="width:36px;height:36px;border-radius:18px;background:#F9FAFD;border:1px solid #C4D0E2;display:flex;align-items:center;justify-content:center;">{ic(SHARE, 18, T2)}</div>
      </div>
      {cap_html}
      <div class="g20" style="padding:10px 12px 12px;">
        <div style="display:flex;align-items:center;height:26px;font-size:11px;color:{T3};">
          <span style="width:22px;">#</span>
          <span style="margin-left:42px;flex:1;">球员 / 球队</span>
          <span style="width:48px;text-align:right;">出场</span>
          <span style="width:64px;text-align:right;font-weight:600;color:{ACCENT};">场均三分</span>
        </div>
        <div class="hl" style="margin-bottom:2px;"></div>
        {rows_html}
      </div>
      <div class="foot" style="margin-top:8px;">统一流式胶囊单选；命中率指标数值自动带 % 显示。<br/>仅统计满足联盟出场资格线的球员。</div>
    </div>
    {tabbar(2)}
    '''
    return html

def s05():
    rows_html = ""
    for i, p in enumerate(TOP3P[:10]):
        r_bg = "#C11010" if i < 3 else "transparent"
        r_fg = "#FFFFFF" if i < 3 else "#5A6069"
        border = "0.5px solid #EEF1F5" if i < 9 else "none"
        rows_html += f'<div style="height:32px;display:flex;align-items:center;border-bottom:{border};">'
        rows_html += f'<div style="width:17px;height:17px;border-radius:8.5px;background:{r_bg};color:{r_fg};font-size:9.5px;font-weight:800;display:flex;align-items:center;justify-content:center;margin-right:8px;flex:none;">{i+1}</div>'
        rows_html += f'<img src="assets/av_{p["id"]}.png" style="width:25px;height:25px;border-radius:12.5px;object-fit:cover;margin-right:8px;flex:none;background:#E9EDF4;"/>'
        rows_html += f'<div style="flex:1;min-width:0;"><span style="font-size:11px;font-weight:700;color:#10141F;">{CN_P[p["name"]]}</span><span style="font-size:9px;color:#6B7280;margin-left:5px;">{CN_P_TEAM.get(p["team"], p["team"])}</span></div>'
        rows_html += f'<span style="font-size:13.5px;font-weight:800;color:#10141F;font-variant-numeric:tabular-nums;">{p["val"]}</span>'
        rows_html += '</div>'
    poster = f'''<div style="width:304px;background:#FFFFFF;border-radius:15px;border:0.5px solid #D7DEE9;box-shadow:0 8px 24px rgba(16,24,32,0.08);padding:14px 14px 11px;">
      <div style="display:flex;justify-content:space-between;align-items:center;">
        <span style="background:#FBEAEA;color:#C11010;font-size:10px;font-weight:800;padding:3px 9px;border-radius:10px;">场均三分榜</span>
        <span style="font-size:10px;color:#6B7280;">赛季场均 · Top 10</span>
      </div>
      <div style="font-size:9px;color:#6B7280;margin:8px 0 4px;">排名 · 球员与球队 · 场均三分命中数</div>
      <div style="background:#F7F8FA;border-radius:12px;padding:4px 10px 5px;">{rows_html}</div>
      <div style="font-size:8.5px;line-height:12px;color:#6B7280;margin-top:8px;">仅统计满足联盟出场资格线的球员 · 数值仅供参考</div>
      <div style="display:flex;justify-content:space-between;align-items:center;margin-top:7px;font-size:9.5px;color:#6B7280;">
        <span style="font-weight:800;color:#10141F;">一域 OneField</span><span>不止于比赛</span>
      </div>
    </div>'''
    return sub_top("榜单分享海报") + f'''
    <div style="position:absolute;left:0;right:0;top:96px;bottom:96px;display:flex;flex-direction:column;align-items:center;justify-content:center;">
      {poster}
      <div style="font-size:11px;color:{T3};margin-top:10px;">跟随当前选中的指标生成对应榜单（如得分榜 / 三分命中率榜）</div>
    </div>
    <div style="position:absolute;left:16px;right:16px;bottom:28px;height:48px;display:flex;gap:10px;z-index:25;">
      <div style="flex:1;border-radius:24px;background:#F9FAFD;border:1px solid #C4D0E2;display:flex;align-items:center;justify-content:center;font-size:15px;font-weight:600;color:{INK};">保存图片</div>
      <div style="flex:1;border-radius:24px;background:#C11010;display:flex;align-items:center;justify-content:center;font-size:15px;font-weight:600;color:#FFFFFF;">分享图片</div>
    </div>'''

SCREENS = [
    ("01_季后赛模拟_数据页入口_1440x3200.png", s01, ".bottom-scrim{display:none;}"),
    ("02_季后赛模拟_对阵页_1440x3200.png", s02, ".bottom-scrim{display:none;}"),
    ("03_季后赛模拟_对阵海报_1440x3200.png", s03, ".bottom-scrim{display:none;}"),
    ("04_球员榜指标扩充_页面_1440x3200.png", s04, ".bottom-scrim{display:none;}"),
    ("05_榜单Top10_分享海报_1440x3200.png", s05, ".bottom-scrim{display:none;}"),
]

if __name__ == "__main__":
    from PIL import Image
    for fname, fn, css in SCREENS:
        out = os.path.join(HERE, fname)
        render_phone(fn(), out, EXTRA_CSS + "\n" + css)
        print("OK", fname, Image.open(out).size)
