# -*- coding: utf-8 -*-
import os
import sys
import importlib.util

HERE = os.path.dirname(os.path.abspath(__file__))
spec = importlib.util.spec_from_file_location("gen_tier2", os.path.join(HERE, "gen_tier2.py"))
g = importlib.util.module_from_spec(spec)
spec.loader.exec_module(g)

ACCENT = g.ACCENT
INK = g.INK
T2 = g.T2
T3 = g.T3
EXTRA_CSS = g.EXTRA_CSS
ic = g.ic
sub_top = g.sub_top
hair = g.hair if hasattr(g, "hair") else None

BACK = '<path d="M14.5 5.5 8 12l6.5 6.5"/>'
CHEV = g.CHEV
SHARE = g.SHARE
REFRESH = g.REFRESH
FILTER_IC = '<path d="M4 6h16M7 12h10m-7 6h4"/>'
BOOKMARK_IC = '<path d="M7 4.5h10a1 1 0 0 1 1 1V20l-6-3.5L6 20V5.5a1 1 0 0 1 1-1Z"/>'
TROPHY_RED = '<svg width="21" height="21" viewBox="0 0 24 24" fill="none" stroke="#C11010" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M8 4h8v5a4 4 0 0 1-8 0V4Z"/><path d="M8 6H4.5v1.5A3.5 3.5 0 0 0 8 11M16 6h3.5v1.5A3.5 3.5 0 0 1 16 11M12 13v4m-4 3h8m-6-3h4v3h-4z"/></svg>'
TROPHY_GREY_BG = "rgba(255,255,255,1)"

EAST = g.EAST
WEST = g.WEST
CN_TEAM = g.CN_TEAM
TOP3P = g.TOP3P
CN_P = g.CN_P
CN_P_TEAM = g.CN_P_TEAM
seed = g.seed
team_logo_img = g.team_logo_img

def s01_white_logo():
    leagues = ["NBA", "英超", "西甲", "德甲", "意甲", "欧冠"]
    lg_html = '<div style="display:flex;gap:7px;margin:2px 16px 12px;">' + "".join(
        f'<div class="cap{" on" if i==0 else ""}" style="flex:1;padding:0 4px;">{l}</div>' for i, l in enumerate(leagues)
    ) + '</div>'
    east_rows = ""
    for i, e in enumerate(EAST[:6]):
        wp = round(e["w"] / (e["w"] + e["l"]) * 100)
        east_rows += f'''<div style="display:flex;align-items:center;height:42px;padding:0 12px 0 14px;position:relative;">
          <span style="position:absolute;left:0;top:8px;bottom:8px;width:3px;border-radius:2px;background:{ACCENT};"></span>
          <span style="width:22px;font-size:12px;color:{T2};font-weight:600;">{seed(e)}</span>
          {team_logo_img(e, 24)}
          <span style="margin-left:7px;font-size:13px;font-weight:600;color:{INK};flex:1;">{CN_TEAM[e["name"]]}</span>
          <span style="width:30px;text-align:right;font-size:12.5px;color:{T2};font-variant-numeric:tabular-nums;">{int(e["w"])}</span>
          <span style="width:30px;text-align:right;font-size:12.5px;color:{T2};font-variant-numeric:tabular-nums;">{int(e["l"])}</span>
          <span style="width:44px;text-align:right;font-size:12px;color:{T2};font-variant-numeric:tabular-nums;">{wp}%</span>
        </div>''' + ('<div class="hl" style="margin-left:40px;"></div>' if i < 5 else "")

    entry = f'''<div class="g20" style="margin:0 16px 10px;padding:12px;display:flex;align-items:center;">
      <div style="width:36px;height:36px;border-radius:10px;background:#FFFFFF;display:flex;align-items:center;justify-content:center;margin-right:16px;flex:none;">{TROPHY_RED}</div>
      <div style="flex:1;min-width:0;">
        <div style="display:flex;align-items:center;white-space:nowrap;"><span style="font-size:15px;font-weight:600;color:{INK};">季后赛模拟对阵</span><span style="font-size:11px;color:{ACCENT};margin-left:7px;">附加赛 · 首轮推演</span></div>
        <div class="ell" style="font-size:11.5px;color:{T3};margin-top:2px;">当前第 1：东 · 凯尔特人 / 西 · 马刺</div>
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
    {g.tabbar(2)}
    '''
    return html

def tbd_pair_row(own, label, tbd_left=False):
    # 确定队 own 在一侧（tbd_left=False 表示 own 在左、待定席位在右）；待定侧画灰色胶囊，不放队徽
    own_side = f'''<div style="flex:1;display:flex;align-items:center;min-width:0;">
        <span style="width:16px;font-size:11px;color:{T3};font-weight:600;flex:none;">{seed(own)}</span>
        <span class="ell" style="font-size:13px;color:{INK};font-weight:500;">{CN_TEAM[own["name"]]}</span>
        <span style="margin-left:5px;display:flex;">{team_logo_img(own, 22)}</span>
      </div>'''
    tbd_side = f'''<div style="flex:1;display:flex;align-items:center;justify-content:flex-end;min-width:0;">
        <div style="height:26px;min-width:54px;padding:0 10px;border-radius:13px;background:rgba(120,120,128,0.10);color:{T3};font-size:12px;font-weight:600;display:flex;align-items:center;justify-content:center;">待定</div>
      </div>'''
    return f'''<div style="height:40px;display:flex;align-items:center;justify-content:space-between;">
      {tbd_side if tbd_left else own_side}
      <div style="width:56px;display:flex;justify-content:center;flex:none;"><span style="font-size:10.5px;color:{ACCENT};background:rgba(193,16,16,0.07);padding:2px 7px;border-radius:8px;font-weight:600;">{label}</span></div>
      {own_side if tbd_left else tbd_side}
    </div>'''

def normal_pair_row(a, b, label):
    return g.matchup_row(a, b, label, compact=False)

def s02_tbd():
    by_e = {seed(e): e for e in EAST}
    by_w = {seed(e): e for e in WEST}
    # 上半区 1v8席(待定)、4v5；下半区 3v6、2v7席(待定)
    e_fr = (
        tbd_pair_row(by_e[1], "1 vs 8") + normal_pair_row(by_e[4], by_e[5], "4 vs 5")
        + '<div style="height:4px;"></div>'
        + normal_pair_row(by_e[3], by_e[6], "3 vs 6") + tbd_pair_row(by_e[2], "2 vs 7")
    )
    w_play = g.matchup_row(by_w[7], by_w[8], "7 vs 8") + g.matchup_row(by_w[9], by_w[10], "9 vs 10")
    return sub_top("季后赛模拟对阵", f'<div class="rbtn2">{ic(SHARE, 19)}</div>') + f'''
    <div class="page">
      <div class="g20" style="padding:6px 14px 8px;margin-bottom:10px;">
        <div style="min-height:44px;display:flex;align-items:center;justify-content:space-between;">
          <span style="font-size:14.5px;font-weight:500;">计入附加赛</span>
          <div class="sw"><i></i></div>
        </div>
        <div style="font-size:11px;color:{T3};margin-top:1px;">附加赛未决出前，7、8 号种子席位显示「待定」</div>
      </div>

      <div class="g20" style="padding:11px 13px;margin-bottom:12px;">
        <div style="display:flex;justify-content:space-between;align-items:center;height:22px;margin-bottom:8px;">
          <span style="font-size:15px;font-weight:600;">东部联盟</span>
          <span style="font-size:11px;color:{T3};">1–6 直通 · 7–10 附加赛</span>
        </div>
        <div style="background:rgba(120,120,128,0.07);border-radius:14px;padding:8px 10px;margin-bottom:10px;">
          <div style="font-size:11px;font-weight:600;color:{T2};margin-bottom:3px;">附加赛（第 7–10 名）</div>
          {g.matchup_row(by_e[7], by_e[8], "7 vs 8")}{g.matchup_row(by_e[9], by_e[10], "9 vs 10")}
          <div style="font-size:10px;line-height:14px;color:{T3};margin-top:5px;">7/8 胜者直通；负者与 9/10 胜者争夺第 8 席位</div>
        </div>
        <div style="font-size:11.5px;font-weight:600;color:{T2};margin:2px 0 4px;">首轮模拟对阵<span style="font-weight:400;color:{T3};margin-left:6px;">席位确认后自动填入球队</span></div>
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
      <div class="foot">第 7、8 种子席位在附加赛结束确认前统一显示「待定」（不画具体队徽）；1–6 号直通球队首轮位置照常显示。</div>
    </div>'''

def poster_tbd_row(own, label, own_left=True):
    logo_left = f'{team_logo_img(own, 18)}<span style="color:#10141F;font-weight:600;margin-left:4px;">{CN_TEAM[own["name"]]}</span>'
    lcell = f'<div style="flex:1;display:flex;align-items:center;"><span style="color:#6B7280;width:12px;font-size:9px;">{seed(own)}</span>{logo_left}</div>'
    tcell = f'<div style="flex:1;display:flex;align-items:center;justify-content:flex-end;"><div style="height:17px;min-width:38px;padding:0 7px;border-radius:8.5px;background:rgba(120,120,128,0.10);color:#8A9099;font-size:9.5px;font-weight:600;display:flex;align-items:center;justify-content:center;">待定</div></div>'
    return f'<div style="display:flex;align-items:center;height:23px;font-size:10px;">{lcell}<span style="width:44px;text-align:center;font-size:8.5px;color:#C11010;font-weight:700;">{label}</span>{tcell}</div>'

def poster_team_row(a, b, label):
    return f'''<div style="display:flex;align-items:center;height:23px;font-size:10px;">
      <div style="flex:1;display:flex;align-items:center;"><span style="color:#6B7280;width:12px;font-size:9px;">{seed(a)}</span>{team_logo_img(a, 18)}<span style="color:#10141F;font-weight:600;margin-left:4px;">{CN_TEAM[a["name"]]}</span></div>
      <span style="width:44px;text-align:center;font-size:8.5px;color:#C11010;font-weight:700;">{label}</span>
      <div style="flex:1;display:flex;align-items:center;justify-content:flex-end;"><span style="color:#10141F;font-weight:600;margin-right:4px;">{CN_TEAM[b["name"]]}</span>{team_logo_img(b, 18)}<span style="color:#6B7280;width:12px;text-align:right;font-size:9px;">{seed(b)}</span></div>
    </div>'''

def poster_conf_tbd(title, teams):
    by = {seed(e): e for e in teams}
    s = '<div style="background:#F5F6F8;border-radius:10px;padding:7px 10px 7px;margin-bottom:7px;">'
    s += f'<div style="font-size:11.5px;font-weight:800;color:#10141F;margin-bottom:4px;">{title}</div>'
    s += '<div style="font-size:8.5px;color:#6B7280;font-weight:600;margin-bottom:1px;">附加赛</div>'
    s += poster_team_row(by[7], by[8], "7 vs 8") + poster_team_row(by[9], by[10], "9 vs 10")
    s += '<div style="height:0.5px;background:#E3E7EE;margin:4px 0 4px;"></div>'
    s += '<div style="font-size:8.5px;color:#6B7280;font-weight:600;margin-bottom:1px;">首轮（7、8 号种子待附加赛确认）</div>'
    s += poster_tbd_row(by[1], "1 vs 8") + poster_team_row(by[4], by[5], "4 vs 5") + poster_team_row(by[3], by[6], "3 vs 6") + poster_tbd_row(by[2], "2 vs 7")
    s += '</div>'
    return s

def s03_poster_logo():
    poster = f'''<div style="width:314px;background:#FFFFFF;border-radius:14px;border:0.5px solid #D7DEE9;box-shadow:0 6px 22px rgba(16,24,32,0.08);padding:12px 12px 10px;">
      <div style="display:flex;justify-content:space-between;align-items:center;">
        <span style="background:#FBEAEA;color:#C11010;font-size:10px;font-weight:800;padding:3px 8px;border-radius:9px;">季后赛模拟对阵</span>
        <span style="font-size:9px;color:#6B7280;">12月30日 · 按当前排名</span>
      </div>
      <div style="font-size:8.5px;color:#6B7280;margin:7px 0 7px;line-height:12px;">规则：7/8 胜者直通，负者与 9/10 胜者争第 8 席。未确认种子显示待定。</div>
      {poster_conf_tbd("东部联盟", EAST)}
      {poster_conf_tbd("西部联盟", WEST)}
      <div style="display:flex;justify-content:space-between;align-items:center;margin-top:2px;font-size:9px;color:#6B7280;">
        <span style="font-weight:800;color:#10141F;">一域 OneField</span><span>模拟推演仅供参考</span>
      </div>
    </div>'''
    return sub_top("模拟对阵海报") + f'''
    <div style="position:absolute;left:0;right:0;top:96px;bottom:96px;display:flex;flex-direction:column;align-items:center;justify-content:center;">
      {poster}
      <div style="font-size:11px;color:{T3};margin-top:9px;">球队行与 App 对阵卡一致带真实队徽 · 点保存/分享成功后自动返回上一页</div>
    </div>
    <div style="position:absolute;left:16px;right:16px;bottom:28px;height:48px;display:flex;gap:10px;z-index:25;">
      <div style="flex:1;border-radius:24px;background:#F9FAFD;border:1px solid #C4D0E2;display:flex;align-items:center;justify-content:center;font-size:15px;font-weight:600;color:{INK};">保存图片</div>
      <div style="flex:1;border-radius:24px;background:#C11010;display:flex;align-items:center;justify-content:center;font-size:15px;font-weight:600;color:#FFFFFF;">分享图片</div>
    </div>'''

def s04_slide_caps():
    # 单行横滑胶囊：当前可见 4 颗完整胶囊不露半颗，右侧小「滑动提示」渐隐
    chips = [
        ("得分", False, 56),
        ("场均三分", True, 80),
        ("投篮命中率", False, 96),
        ("三分命中率", False, 86),
    ]
    ch_html = ""
    for lb, on, w in chips:
        ch_html += f'<div class="cap{" on" if on else ""}" style="width:{w}px;height:32px;padding:0 6px;font-size:12.5px;">{lb}</div>'
    bar = f'''<div style="position:relative;margin-bottom:10px;height:34px;">
      <div style="display:flex;align-items:center;gap:8px;overflow:hidden;height:34px;">{ch_html}</div>
      <div style="position:absolute;right:0;top:0;bottom:0;width:28px;background:linear-gradient(90deg,rgba(242,242,247,0),#F2F2F7 85%);pointer-events:none;"></div>
    </div>'''
    rows_html = ""
    for i, p in enumerate(TOP3P[:8]):
        rank_color = ACCENT if i < 3 else T2
        rows_html += f'<div style="height:45px;display:flex;align-items:center;">'
        rows_html += f'<span style="width:22px;font-size:12.5px;font-weight:{700 if i < 3 else 500};color:{rank_color};flex:none;">{i+1}</span>'
        rows_html += f'<img src="assets/av_{p["id"]}.png" style="width:30px;height:30px;border-radius:15px;object-fit:cover;margin-left:2px;margin-right:8px;flex:none;background:#E9EDF4;"/>'
        rows_html += f'<div style="flex:1;min-width:0;"><div class="ell" style="font-size:13px;font-weight:600;color:{INK};line-height:16px;">{CN_P[p["name"]]}</div><div class="ell" style="font-size:10px;color:{T3};line-height:13px;">{CN_P_TEAM.get(p["team"], p["team"])}</div></div>'
        rows_html += f'<span style="width:48px;text-align:right;font-size:11px;color:{T3};font-variant-numeric:tabular-nums;">{p.get("gp", "—")}</span>'
        rows_html += f'<span style="width:64px;text-align:right;font-size:14px;font-weight:700;color:{INK};font-variant-numeric:tabular-nums;">{p["val"]}</span>'
        rows_html += '</div>'
        if i < 7:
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
      <div style="display:flex;align-items:center;margin-bottom:8px;">
        <span style="font-size:15px;font-weight:600;">球员单赛季场均数据</span>
        <span style="margin-left:auto;font-size:11.5px;color:{T3};margin-right:8px;">前 20 名</span>
        <div style="width:36px;height:36px;border-radius:18px;background:#F9FAFD;border:1px solid #C4D0E2;display:flex;align-items:center;justify-content:center;">{ic(SHARE, 18, T2)}</div>
      </div>
      {bar}
      <div class="g20" style="padding:10px 12px 12px;">
        <div style="display:flex;align-items:center;height:26px;font-size:11px;color:{T3};">
          <span style="width:22px;">#</span>
          <span style="margin-left:40px;flex:1;">球员 / 球队</span>
          <span style="width:48px;text-align:right;">出场</span>
          <span style="width:64px;text-align:right;font-weight:600;color:{ACCENT};">场均三分</span>
        </div>
        <div class="hl" style="margin-bottom:2px;"></div>
        {rows_html}
      </div>
      <div class="foot">筛选条为单行横滑（共 10 项，左右滑动切换、右缘渐隐提示），只占一行高度。<br/>点最右分享圆钮生成当前指标 Top 10 海报。</div>
    </div>
    {g.tabbar(2)}
    '''
    return html

def s06_topbar_order():
    # 上下两块真实 384dp 宽场景对比：比赛顶栏 [分享, 筛选] 与 帖子详情顶栏 [分享, 书签]
    def bar_scene(title, center, right_btns, sub_content):
        return f'''<div class="g20" style="overflow:hidden;margin-bottom:12px;">
          <div style="height:24px;background:rgba(118,118,128,0.12);font-size:10.5px;color:{T2};display:flex;align-items:center;padding:0 12px;">{title}</div>
          <div style="height:56px;padding:0 16px;display:flex;align-items:center;justify-content:space-between;background:#F2F2F7;">
            {center}
            <div style="display:flex;gap:10px;align-items:center;">{right_btns}</div>
          </div>
          {sub_content}
        </div>'''

    rb_share = f'<div class="rbtn2">{ic(SHARE, 19)}</div>'
    rb_filter = f'''<div style="position:relative;"><div class="rbtn2">{ic(FILTER_IC, 19)}</div><div style="position:absolute;top:7px;right:7px;width:8px;height:8px;border-radius:4px;background:{ACCENT};border:1.5px solid #F9FAFD;"></div></div>'''
    rb_bm = f'<div class="rbtn2">{ic(BOOKMARK_IC, 19, INK)}</div>'

    match_sub = '<div style="background:#F2F2F7;padding:8px 16px 14px;display:flex;gap:8px;">' + "".join(
        f'<div class="cap{" on" if i==2 else ""}" style="flex:1;padding:0 4px;font-size:11px;">周{"一二三四五"[i]} {24+i}</div>' for i in range(5)
    ) + '</div>'

    thread_sub = '''<div style="background:#F2F2F7;padding:10px 16px 14px;">
      <div class="g20" style="padding:12px;"><div style="font-size:14px;font-weight:600;">【战术复盘】从第四节换防细节看湖人赢球原因</div><div style="font-size:11px;color:#8A9099;margin-top:4px;">楼主 · 湖人专区</div></div>
    </div>'''

    html = f'''
    <div style="margin-top:30px;padding:0 18px;">
      <div style="font-size:20px;font-weight:800;">右上角双按钮统一：分享在左</div>
      <div style="font-size:12px;color:{T3};margin-top:4px;line-height:18px;">全工程核对结果：需换顺序的只有下面这两处（其余带分享的界面已经是分享在左）。</div>

      <div style="font-size:12.5px;font-weight:700;color:{ACCENT};margin:14px 2px 8px;">① 比赛主 Tab 顶栏（原为 筛选→分享，改为 分享→筛选）</div>
      {bar_scene("比赛页右上角", '<span style="font-size:23px;font-weight:700;">比赛</span>', rb_share + rb_filter, match_sub)}

      <div style="font-size:12.5px;font-weight:700;color:{ACCENT};margin:12px 2px 8px;">② 帖子详情右上角（原为 收藏→分享，改为 分享→收藏）</div>
      {bar_scene("帖子详情右上角（保留原 onClick 回调）", '<span style="font-size:16px;font-weight:600;">湖人专区</span>', rb_share + rb_bm, thread_sub)}

      <div style="margin-top:6px;padding:12px 14px;" class="g20">
        <div style="font-size:13.5px;font-weight:600;margin-bottom:6px;">已符合「分享在左」、保持不动的界面</div>
        <div style="font-size:12px;color:{T2};line-height:22px;">· 比赛详情：[分享] → [铃铛提醒]<br/>· 球员详情：[分享] → [刷新]<br/>· 球队详情：[分享] → [刷新]<br/>· 无分享的按钮组（铃铛/筛选等）不动</div>
      </div>
    </div>
    '''
    return html

if __name__ == "__main__":
    from PIL import Image
    screens = [
        ("01b_季后赛模拟_数据页入口_白底图标_1440x3200.png", s01_white_logo, ".bottom-scrim{display:none;}"),
        ("02b_季后赛模拟_对阵页_首轮待定_1440x3200.png", s02_tbd, ".bottom-scrim{display:none;}"),
        ("03b_季后赛模拟_对阵海报_带队徽待定_1440x3200.png", s03_poster_logo, ".bottom-scrim{display:none;}"),
        ("04b_球员榜指标扩充_单行滑动胶囊_1440x3200.png", s04_slide_caps, ".bottom-scrim{display:none;}"),
        ("06_顶栏双按钮_分享在左_对比示意_1440x3200.png", s06_topbar_order, ".bottom-scrim{display:none;}"),
    ]
    for fname, fn, css in screens:
        out = os.path.join(HERE, fname)
        g.render_phone(fn(), out, EXTRA_CSS + "\n" + css)
        print("OK", fname, Image.open(out).size)
