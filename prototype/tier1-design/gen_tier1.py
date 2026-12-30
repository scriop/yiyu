# -*- coding: utf-8 -*-
import os
import sys
import math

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
.sub-top { position:absolute; left:0; right:0; top:24px; height:56px; padding:0 16px; display:flex; align-items:center; z-index:30; background:rgba(242,242,247,0.94); }
.sub-title { position:absolute; left:56px; right:56px; text-align:center; font-size:17px; line-height:22px; font-weight:600; color:#10141F; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.page { position:absolute; left:16px; right:16px; top:100px; }
.cap-row { display:flex; align-items:center; gap:8px; }
.cap { height:32px; padding:0 12px; border-radius:16px; display:inline-flex; align-items:center; justify-content:center; font-size:12.5px; line-height:16px; font-weight:500; color:#10141F; background:rgba(255,255,255,0.6); border:1px solid rgba(196,208,226,0.75); white-space:nowrap; flex:none; }
.cap.on { background:#F9FAFD; color:#C11010; font-weight:600; border-color:#C4D0E2; box-shadow:0 1px 3px rgba(16,24,32,0.08); }
.seg { height:38px; background:rgba(118,118,128,0.14); border:1px solid rgba(196,208,226,0.45); border-radius:20px; padding:3px; display:flex; margin:0 0 10px; }
.seg-c { flex:1; border-radius:17px; display:flex; align-items:center; justify-content:center; font-size:13.5px; font-weight:500; color:#10141F; }
.seg-c.on { background:#F9FAFD; color:#C11010; font-weight:600; box-shadow:0 1px 3px rgba(16,24,32,0.1); }
.g20 { background:rgba(255,255,255,0.97); border:0.5px solid #CFD8E4; border-radius:20px; }
.g26 { background:rgba(255,255,255,0.97); border:0.5px solid #CFD8E4; border-radius:26px; }
.cap-h { font-size:12px; line-height:16px; color:#8A9099; margin:12px 4px 6px; font-weight:500; }
.foot { font-size:11.5px; line-height:17px; color:#8A9099; margin:8px 6px 0; }
.hl { height:0.5px; background:rgba(196,208,226,0.75); }
.ell { white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.sw { width:44px; height:26px; border-radius:13px; background:#D5DAE3; position:relative; flex:none; }
.sw.on { background:#C11010; }
.sw i { position:absolute; top:2px; left:2px; width:22px; height:22px; border-radius:11px; background:#fff; box-shadow:0 1px 3px rgba(0,0,0,0.18); }
.sw.on i { left:20px; }
.av { border-radius:50%; object-fit:cover; background:#E9EDF4; flex:none; }
.pill-status { height:24px; padding:0 8px; border-radius:12px; display:inline-flex; align-items:center; gap:4px; font-size:11px; line-height:14px; font-weight:600; white-space:nowrap; flex:none; }
"""

def ic(inner, size=20, color="currentColor", sw=1.8):
    return f'<svg width="{size}" height="{size}" viewBox="0 0 24 24" fill="none" stroke="{color}" stroke-width="{sw}" stroke-linecap="round" stroke-linejoin="round" style="flex:none">{inner}</svg>'

BACK = '<path d="M14.5 5.5 8 12l6.5 6.5"/>'
CHEV = '<path d="M9.5 6 15.5 12l-6 6"/>'
SHARE = '<path d="M12 15V3.5m0 0L7.8 7.7M12 3.5l4.2 4.2"/><path d="M6 11H5.2A1.7 1.7 0 0 0 3.5 12.7v6.1a1.7 1.7 0 0 0 1.7 1.7h13.6a1.7 1.7 0 0 0 1.7-1.7v-6.1a1.7 1.7 0 0 0-1.7-1.7H18"/>'
REFRESH = '<path d="M20 11a8 8 0 1 0-2.4 5.7"/><path d="M20 4v7h-7"/>'
SWAP = '<path d="M4 8h15m0 0-3.5-3.5M19 8l-3.5 3.5M20 16H5m0 0 3.5-3.5M5 16l3.5 3.5"/>'
SEARCH = '<circle cx="11" cy="11" r="6.5"/><path d="m16 16 4.5 4.5"/>'
MED = '<rect x="3.5" y="3.5" width="17" height="17" rx="5"/><path d="M12 8v8M8 12h8"/>'
SCALE_IC = '<path d="M12 4v16M5 8h14M7 8l-3 6h6L7 8Zm10 0-3 6h6l-3-6Z"/>'

def rbtn(svg):
    return f'<div class="rbtn">{svg}</div>'

def sub_top(title, right_html=""):
    return (f'<div class="sub-top">{rbtn(ic(BACK))}'
            f'<div class="sub-title">{title}</div>'
            f'<div style="margin-left:auto; display:flex; gap:10px;">{right_html}</div></div>')

def sw(on=True):
    return f'<div class="sw{" on" if on else ""}"><i></i></div>'

def row_kv(label, val, on=None, divider=True):
    right = f'<span class="ell" style="max-width:150px;color:{T2};font-size:14px;">{val}</span>'
    if on is not None:
        right = sw(on)
    if val and val.endswith("›"):
        right = f'<span class="ell" style="max-width:150px;color:{T2};font-size:14px;">{val}</span>'
    if divider:
        inner = f'{right}'
        return (f'<div style="padding:0 16px;"><div style="height:52px;display:flex;align-items:center;justify-content:space-between;">'
                f'<span style="font-size:15px;color:{INK};">{label}</span>{inner}</div><div class="hl" style="margin-left:0;"></div></div>')
    return (f'<div style="padding:0 16px;"><div style="height:52px;display:flex;align-items:center;justify-content:space-between;">'
            f'<span style="font-size:15px;color:{INK};">{label}</span>{right}</div></div>')

def kv_no_line(label, val=None, on=None):
    right = f'<span class="ell" style="max-width:160px;color:{T2};font-size:14px;display:flex;align-items:center;gap:4px;">{val}</span>'
    if on is not None:
        right = sw(on)
    return (f'<div style="height:52px;display:flex;align-items:center;justify-content:space-between;padding:0 16px;">'
            f'<span style="font-size:15px;color:{INK};white-space:nowrap;">{label}</span>{right}</div>')

def hair(ml=16):
    return f'<div class="hl" style="margin-left:{ml}px;"></div>'

# ---------------- Screen 01: 专区入口 ----------------
def s01():
    logo_gs = "assets/logo_gs.png"
    topic_rows = [("NBA", "NBA综合", "今日热度 12.8万"), ("LAL", "湖人", "今日热度 8.6万"), ("GSW", "勇士", "今日热度 6.4万"), ("HUPU", "篮球大本营", "今日热度 4.1万")]
    tr_html = ""
    for i, (k, nm, heat) in enumerate(topic_rows):
        badge = f'<div style="width:36px;height:36px;border-radius:10px;background:#EEF1F6;display:flex;align-items:center;justify-content:center;font-size:11px;font-weight:700;color:{T2};margin-right:12px;flex:none;">{nm[:1]}</div>'
        tr_html += (f'<div style="display:flex;align-items:center;padding:11px 16px;">{badge}'
                    f'<div style="flex:1;min-width:0;"><div class="ell" style="font-size:15px;font-weight:600;color:{INK};">{nm}</div>'
                    f'<div style="font-size:11.5px;color:{T3};margin-top:3px;">{heat}</div></div>'
                    f'<span style="color:{T3};">{ic(CHEV, 16)}</span></div>')
        if i < len(topic_rows) - 1:
            tr_html += hair(64)

    b1 = f'''<div style="display:flex;align-items:center;background:rgba(120,120,128,0.08);border-radius:16px;padding:11px 12px;">
      <div style="width:38px;height:38px;border-radius:11px;background:#F9FAFD;border:0.5px solid #D6DEEA;display:flex;align-items:center;justify-content:center;margin-right:10px;flex:none;">{ic(SWAP,20,ACCENT)}</div>
      <div style="flex:1;min-width:0;">
        <div style="display:flex;align-items:center;white-space:nowrap;"><span style="font-size:15px;font-weight:600;">交易与流言</span><span style="font-size:11px;color:{ACCENT};margin-left:8px;">已达成 · Shams 爆料</span></div>
        <div class="ell" style="font-size:12px;color:{T3};margin-top:3px;">交易达成：奇才 ⇄ 勇士</div>
      </div>
      <span style="color:{T3};margin-left:8px;">{ic(CHEV,16)}</span>
    </div>'''
    b2 = f'''<div style="display:flex;align-items:center;background:rgba(120,120,128,0.08);border-radius:16px;padding:11px 12px;box-shadow:0 0 0 1.5px rgba(193,16,16,0.22);">
      <div style="width:38px;height:38px;border-radius:11px;background:#F9FAFD;border:0.5px solid #D6DEEA;display:flex;align-items:center;justify-content:center;margin-right:10px;flex:none;">{ic(MED,20,ACCENT)}</div>
      <div style="flex:1;min-width:0;">
        <div style="display:flex;align-items:center;white-space:nowrap;"><span style="font-size:15px;font-weight:600;">伤病速览</span><span style="font-size:11px;color:{ACCENT};margin-left:8px;">全联盟 · 缺阵与观察</span></div>
        <div class="ell" style="font-size:12px;color:{T3};margin-top:3px;">库里（膝部缺阵）· 东契奇（每日观察）等 107 人</div>
      </div>
      <span style="color:{T3};margin-left:8px;">{ic(CHEV,16)}</span>
    </div>'''

    html = f'''
    <div style="margin-top:24px;height:56px;display:flex;align-items:center;justify-content:space-between;padding:0 16px;">
      <span style="font-size:24px;font-weight:700;">专区</span>
      <div class="rbtn">{ic(SEARCH, 19)}</div>
    </div>
    <div style="margin:0 16px 10px;height:36px;border-radius:18px;background:rgba(118,118,128,0.10);display:flex;align-items:center;padding:0 12px;color:{T3};font-size:13px;">
      <span style="margin-right:6px;display:flex;">{ic(SEARCH,15)}</span>搜索球队、专区板块
    </div>
    <div class="cap-h" style="margin-top:4px;display:flex;align-items:center;">NBA<span style="margin-left:8px;font-size:10px;color:{ACCENT};background:rgba(193,16,16,0.08);padding:1px 6px;border-radius:6px;font-weight:600;">固定第 1 组</span></div>
    <div style="margin:0 16px;" class="g26">
      <div style="padding:12px;display:flex;flex-direction:column;gap:8px;">{b1}{b2}</div>
      {hair(16)}
      {tr_html}
      {hair(16)}
      <div style="padding:13px 16px;font-size:13px;color:{ACCENT};font-weight:600;">查看全部 24 个板块</div>
    </div>
    <div class="foot" style="margin-top:10px;">注：第二条「伤病速览」为本批新增入口，外描红圈仅作位置标注，实机无红框。</div>
    '''
    html += tabbar(3)
    return html

# ---------------- Screen 02: 伤病速览主页 ----------------
def inj_player_row(name, pos, sub, status, aid, last=False):
    if status == "out":
        st_html = f'<div class="pill-status" style="color:#D93B3B;background:rgba(240,68,68,0.10);"><i style="width:5px;height:5px;border-radius:3px;background:#F04444;display:inline-block;"></i>缺阵</div>'
    else:
        st_html = f'<div class="pill-status" style="color:#B67B00;background:rgba(232,172,66,0.16);"><i style="width:5px;height:5px;border-radius:3px;background:#E0A832;display:inline-block;"></i>每日观察</div>'
    div = "" if last else hair(62)
    return f'''<div style="display:flex;align-items:center;padding:0 14px;height:58px;">
      <img class="av" src="assets/av_{aid}.png" style="width:40px;height:40px;margin-right:10px;"/>
      <div style="flex:1;min-width:0;padding-right:8px;">
        <div style="display:flex;align-items:baseline;"><span class="ell" style="font-size:14.5px;font-weight:600;color:{INK};max-width:110px;">{name}</span><span style="font-size:11px;color:{T3};margin-left:5px;flex:none;">{pos}</span></div>
        <div class="ell" style="font-size:11.5px;color:{T3};margin-top:3px;">{sub}</div>
      </div>
      {st_html}
    </div>{div}'''

def s02():
    gsw_rows = "".join([
        inj_player_row("库里", "G", "膝部 · 预计 1月2日 回归", "out", "3975"),
        inj_player_row("巴特勒", "F", "膝部 · 预计 1月15日 回归", "out", "6430"),
        inj_player_row("戴维斯", "F", "非伤病原因 · 预计 1月2日", "out", "6583"),
        inj_player_row("梅尔顿", "G", "膝部 · 预计 1月2日 回归", "out", "4066436"),
        inj_player_row("威尔·理查德", "G", "背部 · 预计 12月30日 回归", "day", "4897262", True),
    ])
    lal_rows = "".join([
        inj_player_row("东契奇", "G", "股四头肌 · 预计 12月29日 回归", "day", "3945274"),
        inj_player_row("卡梅隆·卡尔", "G", "髋部 · 预计 12月31日 回归", "out", "5113969", True),
    ])
    def team_card(logo, name, cnt, rows, followed=False):
        f_tag = f'<span style="font-size:10px;color:{ACCENT};background:rgba(193,16,16,0.08);padding:1px 6px;border-radius:6px;margin-left:6px;font-weight:600;">关注</span>' if followed else ""
        return f'''<div class="g20" style="margin-bottom:12px;">
          <div style="height:44px;padding:0 14px;display:flex;align-items:center;">
            <img src="{logo}" style="width:24px;height:24px;object-fit:contain;margin-right:8px;"/>
            <span style="font-size:15px;font-weight:600;color:{INK};">{name}</span>{f_tag}
            <span style="margin-left:auto;font-size:12px;color:{T3};">{cnt} 人</span>
          </div>
          {hair(14)}
          {rows}
        </div>'''

    html = sub_top("伤病速览", rbtn(ic(REFRESH, 18))) + f'''
    <div class="page">
      <div style="display:flex;justify-content:space-between;align-items:center;margin:0 2px 10px;">
        <span style="font-size:12px;color:{T2};">全联盟 107 人 · 29 队有伤停记录</span>
        <span style="font-size:12px;color:{T3};">更新于 08:40</span>
      </div>
      <div class="cap-row" style="margin-bottom:12px;">
        <div class="cap on">全部 107</div>
        <div class="cap">缺阵 87</div>
        <div class="cap">每日观察 20</div>
        <div class="cap" style="margin-left:auto;">只看关注</div>
      </div>
      {team_card("assets/logo_gs.png", "金州勇士", 5, gsw_rows, True)}
      {team_card("assets/logo_lal.png", "洛杉矶湖人", 2, lal_rows, True)}
      <div class="foot" style="margin-top:2px;">数据来自 ESPN 伤病报告 · 关注球队已置顶<br/>「非伤病原因」含交易待定等情况，以球队公告为准</div>
    </div>'''
    return html

# ---------------- Screen 03: PK 入口 + 换人选择面板 ----------------
def s03():
    def pick_row(name, team, aid, tag="", is_cur=False, last=False):
        right = (f'<span style="font-size:12px;color:{T3};padding:5px 10px;">当前球员</span>' if is_cur
                 else f'<span class="cap on" style="height:30px;font-size:12px;padding:0 12px;">选择</span>')
        div = "" if last else hair(58)
        return f'''<div style="height:52px;display:flex;align-items:center;padding:0 14px;">
          <img class="av" src="assets/av_{aid}.png" style="width:36px;height:36px;margin-right:10px;"/>
          <div style="flex:1;min-width:0;"><span class="ell" style="font-size:14.5px;font-weight:600;">{name}</span><span style="font-size:11.5px;color:{T3};margin-left:6px;">{team}</span>{tag}</div>
          {right}
        </div>{div}'''

    # 背景：东契奇详情数据 Tab，顶部露出入口卡
    html = sub_top("东契奇", rbtn(ic(SHARE, 18)) + rbtn(ic(REFRESH, 18))) + f'''
    <div class="page">
      <div class="seg" style="height:38px;"><div class="seg-c">概览</div><div class="seg-c on">数据</div><div class="seg-c">热图</div><div class="seg-c">生涯</div><div class="seg-c">薪资</div></div>
      <div class="g20" style="height:64px;display:flex;align-items:center;padding:0 14px;box-shadow:0 0 0 1.5px rgba(193,16,16,0.3);">
        <div style="width:38px;height:38px;border-radius:11px;background:rgba(120,120,128,0.08);display:flex;align-items:center;justify-content:center;margin-right:10px;">{ic(SCALE_IC,20,ACCENT)}</div>
        <div style="flex:1;"><div style="font-size:15px;font-weight:600;">与其他球员对比</div><div style="font-size:11.5px;color:{T3};margin-top:3px;">基础数据 · 投篮热图 · 合同薪资</div></div>
        <span style="color:{T3};">{ic(CHEV,16)}</span>
      </div>
    </div>
    <div style="position:absolute;inset:0;background:rgba(16,20,31,0.32);z-index:40;"></div>
    <div style="position:absolute;left:0;right:0;bottom:0;height:650px;background:#F7F8FB;border-radius:28px 28px 0 0;z-index:50;box-shadow:0 -6px 30px rgba(16,24,32,0.14);overflow:hidden;">
      <div style="width:36px;height:5px;border-radius:3px;background:rgba(120,120,128,0.3);margin:8px auto 4px;"></div>
      <div style="display:flex;align-items:center;justify-content:space-between;padding:6px 18px 2px;">
        <span style="font-size:17px;font-weight:600;">选择对比球员</span>
        <span style="font-size:14px;color:{T2};">取消</span>
      </div>
      <div style="padding:0 18px;font-size:12px;color:{T3};margin-bottom:10px;">与「东契奇」对比 · 点「换人」时替换对应一侧</div>
      <div style="margin:0 16px 12px;height:40px;border-radius:12px;background:rgba(120,120,128,0.10);display:flex;align-items:center;padding:0 12px;color:{T3};font-size:13px;">
        <span style="display:flex;margin-right:6px;">{ic(SEARCH,15)}</span>搜索球员中文 / 英文姓名
      </div>
      <div style="margin:0 16px;" class="g20">
        <div style="padding:8px 14px 4px;font-size:12px;color:{T3};">我关注的球员</div>
        {pick_row("库里", "勇士", "3975")}
        {pick_row("巴特勒", "勇士", "6430", last=True)}
      </div>
      <div style="margin:10px 16px 0;" class="g20">
        <div style="padding:8px 14px 4px;font-size:12px;color:{T3};">最近浏览</div>
        {pick_row("东契奇", "湖人", "3945274", is_cur=True)}
        {pick_row("戴维斯", "勇士", "6583")}
        {pick_row("八村塁", "掘金", "4066648", last=True)}
      </div>
    </div>
    {HOME_BAR}
    '''
    # render_phone 会再插一个 HOME_BAR，样式 fixed/absolute 一样重叠无妨（同位置）
    return html

# ---------------- PK 共用头部 ----------------
def pk_player_card(logo, name, sub, aid, side):
    pos = "left:0;" if side == "L" else "right:0;"
    return f'''<div class="g20" style="position:absolute;top:0;{pos}width:148px;height:138px;padding:10px 8px 9px;text-align:center;">
      <img class="av" src="assets/av_{aid}.png" style="width:48px;height:48px;margin:0 auto 5px;display:block;"/>
      <div class="ell" style="font-size:15px;line-height:20px;font-weight:600;color:{INK};">{name}</div>
      <div style="display:flex;align-items:center;justify-content:center;gap:3px;margin-top:1px;">
        <img src="{logo}" style="width:12px;height:12px;object-fit:contain;"/><span style="font-size:11px;color:{T3};">{sub}</span>
      </div>
      <div style="margin:6px auto 0;width:64px;height:24px;border-radius:12px;background:rgba(120,120,128,0.09);color:{ACCENT};font-size:11px;font-weight:600;display:flex;align-items:center;justify-content:center;">换人</div>
    </div>'''

def pk_base(tab_idx, filter_html):
    segs = ["数据", "热图", "薪资"]
    seg_html = "".join(f'<div class="seg-c{" on" if i==tab_idx else ""}">{s}</div>' for i, s in enumerate(segs))
    heads = (pk_player_card("assets/logo_lal.png", "东契奇", "湖人 · G", "3945274", "L")
             + f'<div style="position:absolute;left:156px;top:49px;width:40px;height:40px;border-radius:20px;background:#F9FAFD;border:1px solid {RING};box-shadow:0 2px 6px rgba(16,24,32,0.06);display:flex;align-items:center;justify-content:center;z-index:2;font-size:13px;font-weight:800;letter-spacing:0.3px;color:{ACCENT};">VS</div>'
             + pk_player_card("assets/logo_gs.png", "库里", "勇士 · G", "3975", "R"))
    return sub_top("球员对比", rbtn(ic(SHARE, 18))) + f'''
    <div class="page">
      <div class="seg">{seg_html}</div>
      {filter_html}
      <div style="position:relative;height:138px;margin-bottom:10px;">{heads}</div>
    '''

PK_SEASON_FILTER = f'''<div style="display:flex;align-items:center;gap:8px;margin-bottom:10px;">
  <div class="cap" style="height:30px;background:rgba(120,120,128,0.08);border-color:transparent;">2026-27 ▾</div>
  <div style="display:flex;background:rgba(118,118,128,0.12);border-radius:15px;padding:2px;height:32px;">
    <div style="padding:0 12px;display:flex;align-items:center;border-radius:13px;background:#F9FAFD;color:{ACCENT};font-size:12px;font-weight:600;">常规赛</div>
    <div style="padding:0 12px;display:flex;align-items:center;font-size:12px;color:{T2};">季后赛</div>
  </div>
</div>'''

def stat_compare_row(label, lv, rv, lwin, rwin, lfrac, rfrac, last=False):
    lw = 700 if lwin else 500
    rw = 700 if rwin else 500
    lc = INK if lwin else T2
    rc = INK if rwin else T2
    return f'''<div style="padding:5px 0 {'0' if last else '5px'};">
      <div style="display:flex;align-items:center;">
        <span style="width:76px;font-size:14px;font-weight:{lw};color:{lc};font-variant-numeric:tabular-nums;">{lv}</span>
        <span style="flex:1;text-align:center;font-size:12px;color:{T2};">{label}</span>
        <span style="width:76px;text-align:right;font-size:14px;font-weight:{rw};color:{rc};font-variant-numeric:tabular-nums;">{rv}</span>
      </div>
      <div style="display:flex;gap:4px;margin-top:5px;height:5px;">
        <div style="flex:1;background:rgba(120,120,128,0.10);border-radius:3px;display:flex;justify-content:flex-end;overflow:hidden;">
          <div style="width:{lfrac}%;background:#552583;height:100%;"></div>
        </div>
        <div style="flex:1;background:rgba(120,120,128,0.10);border-radius:3px;overflow:hidden;">
          <div style="width:{rfrac}%;background:#1D428A;height:100%;"></div>
        </div>
      </div>
    </div>'''

def s04():
    rows = [
        ("得分", "33.4", "29.8", True, False, 82, 73),
        ("篮板", "8.6", "4.4", True, False, 86, 44),
        ("助攻", "8.2", "5.7", True, False, 82, 57),
        ("抢断", "1.3", "1.3", False, False, 62, 62),
        ("盖帽", "0.4", "0.6", False, True, 35, 55),
        ("投篮命中率", "48.2%", "46.5%", True, False, 48.2, 46.5),
        ("三分命中率", "36.8%", "39.7%", False, True, 36.8, 39.7),
        ("罚球命中率", "79.5%", "92.1%", False, True, 79.5, 92.1),
    ]
    body = "".join(stat_compare_row(*r, last=(i == len(rows)-1)) for i, r in enumerate(rows))
    html = pk_base(0, PK_SEASON_FILTER) + f'''
      <div class="g20" style="padding:11px 14px 10px;">
        <div style="display:flex;align-items:center;justify-content:space-between;height:22px;margin-bottom:4px;">
          <span style="font-size:14.5px;font-weight:600;">基础数据对比</span>
          <span style="font-size:11px;color:{T3};">常规赛场均</span>
        </div>
        <div style="display:flex;align-items:center;padding:2px 0 4px;">
          <span style="width:76px;display:flex;align-items:center;gap:4px;font-size:11px;color:{T2};"><i style="width:8px;height:8px;border-radius:2px;background:#552583;display:inline-block;"></i>湖人</span>
          <span style="flex:1;text-align:center;font-size:10.5px;color:{T3};">左：东契奇 / 右：库里</span>
          <span style="width:76px;display:flex;align-items:center;justify-content:flex-end;gap:4px;font-size:11px;color:{T2};">勇士<i style="width:8px;height:8px;border-radius:2px;background:#1D428A;display:inline-block;"></i></span>
        </div>
        {body}
      </div>
      <div class="foot" style="margin-top:6px;">数值更高的一方加粗显示；比例条按各指标量程等比绘制。</div>
    </div>'''
    return html

# ---------------- 热图 SVG（13 大色块 + 白线球场） ----------------
HEAT_PATH_COMMANDS = [
    "c,375,80,129",
    "m,265,295;q,90,175,155,0;l,276,0;q,203,117,315,195",
    "m,485,295;q,377,340,264,295;l,315,195;q,367,220,435,195",
    "m,594,0;q,660,180,485,295;l,435,195;q,545,115,472,0",
    "m,690,0;q,697,200,650,251;l,575,208;q,630,110,594,0",
    "m,645,250;q,660,290,490,400;l,465,300;q,540,265,575,205",
    "m,500,390;q,360,430,245,390;l,285,300;q,375,335,460,300",
    "m,250,390;q,160,360,100,255;l,175,205;q,215,272,285,300",
    "m,100,255;q,50,145,65,0;l,155,0;q,120,110,175,205",
    "m,0,0;l,65,0;l,65,113;l,0,113",
    "m,210,610;l,0,610;l,0,113;l,65,113;q,80,320,275,400",
    "m,474,400;l,540,610;l,210,610;l,275,400;q,375,430,475,400",
    "m,750,113;l,750,610;l,540,610;l,474,400;q,665,325,685,113",
    "m,750,0;l,750,113;l,685,113;l,685,0",
]
HEAT_LABELS = [
    (380, 170, 24), (200, 90, 24), (380, 250, 24), (560, 90, 24), (650, 90, 24),
    (555, 300, 24), (375, 340, 24), (200, 300, 24), (100, 90, 24), (35, 50, 18),
    (135, 500, 24), (375, 575, 24), (660, 500, 24), (715, 50, 18),
]
HEAT_DIVS = [
    "448.2,186.2;433,195.2;416.1,202.3",
    "363.2,208.5;345.8,205.7;328.3,200.2;312.4,192.8;297,182.7",
    "268.4,152.7;259.2,136.8;252.3,119.7;247.9,101.9;246.1,83.6",
    "273.6,0.2;293.8,-20.2;318.7,-36.1;345.8,-45.7;375.2,-49;403.8,-45.8;431.6,-35.9;455.9,-20.5;476.6,0.5",
    "246.2,281.4;212.1,252.3;184.7,222.1",
    "147.5,22.8;155,0;275.8,0;260.3,29.4;250.9,56.6;247.3,82.8;249.3,107.4;257,130.9;270.5,153.5;289.9,174.9;314.8,194.9;266.8,291.4",
    "465.5,302.4;461.8,303.6",
    "417.5,314.3;391.2,317.1;364,317.2;336.9,314.7;310.2,309.7",
    "265.9,291.2;315,195;342.2,204.4;370.7,207.5;401.7,204.4;434.8,195.1;482.9,290.7",
    "594,0;603.2,29",
    "482.8,290.7;435.2,194.9;459.7,174.4;478.6,152.7;491.8,129.9;499.2,106.3;501,81.6;497.1,55.5;487.5,28.4;472.2,0.3;593.2,0",
    "647.3,249.5;598,221.2",
    "576.5,205.3;588.4,180.8;597.5,156;603.8,131.2;607.4,105.8;608.2,80.2;606.3,53.9;601.5,27.1;594,0.1;689.2,0",
    "645,250;646,253.9",
    "594.4,324.9;562.4,350.1;521.9,378.9",
    "473.1,332.3;465.3,299.9;500.4,280.7;530,258.8;554.7,233.8;575,205;644.3,249.6",
    "500,390;436.8,404.2;405.8,408.1;375.4,409.9;345.8,409.5;316.3,406.8;287.9,402;260.8,395.1",
    "275,322.5;285.2,300.1;307.2,307.6;329.7,313.1;351.9,316.4;373.5,317.5;395.1,316.5;417.2,313.1;438.9,307.6;460,300;499.7,389.3",
    "103.4,252.7;174.7,205.2;197.9,237.3;222.6,262.4;251.8,283.5;284.7,299.9;250.3,389.3",
    "79.5,199.5;70.7,162.9;64.7,124.2",
    "63.8,12.3;65.5,0;155,0.1;147.7,27.1;143.1,53.9;141.4,80.3;142.5,105.9;146.3,131.2;153.2,156.7;162.8,181.3;174.8,204.7;103.3,252.8",
    "0,0;65,0.6;64.6,113;0,112.8;0,0.8",
    "210,610;0,609.6;0,113.5;65,113.1;71.6,163.1;83.8,208.7;101.7,250.6;124.8,288;153.9,322;188.4,351.8;228.7,377.8;274.8,399.9;210.2,609.2",
    "474,400;539.3,610;210.1,609.6;275,400.1;325.6,411.3;375,415;425.3,411.2;474.8,400",
    "750,113;749.4,610;539.9,609.8;474.1,400;519.1,379.1;558.9,353.9;592.9,324.8;622.2,290.9;645.9,252.9;664.3,210.4;677.3,164.2;685.2,113;749.2,113",
    "750,0;749.4,113;685,112.6;685.2,0;749.2,0",
]

def _heat_path_d(raw):
    out = []
    for seg in raw.split(';'):
        seg = seg.strip()
        if not seg:
            continue
        op = seg[0]
        rest = seg[1:].strip().lstrip(',').strip()
        args = [float(x) for x in rest.split(',')] if rest else []
        if op == 'm':
            out.append(f'M {args[0]} {args[1]}')
        elif op == 'l':
            out.append(f'L {args[0]} {args[1]}')
        elif op == 'q':
            out.append(f'Q {args[0]} {args[1]} {args[2]} {args[3]}')
        elif op == 'c':
            cx, cy, r = args[0], args[1], args[2]
            out.append(f'M {cx-r} {cy} A {r} {r} 0 1 1 {cx+r} {cy} A {r} {r} 0 1 1 {cx-r} {cy} Z')
    return ' '.join(out)

def _arc_d(cx, cy, r, a0, a1, steps=64):
    pts = []
    for i in range(steps + 1):
        rad = math.radians(a0 + (a1 - a0) * i / steps)
        pts.append(f'{cx + r*math.cos(rad):.2f},{cy + r*math.sin(rad):.2f}')
    return 'M ' + ' L '.join(pts)

def heatmap_svg(uid, zones):
    cmap = {'1': '#FF782D', '2': '#FFD600', '3': '#46B6F5'}
    s = [f'<svg viewBox="0 0 750 616" style="width:100%;height:auto;display:block;">']
    s.append(f'<defs><clipPath id="hc_{uid}"><rect x="0" y="0" width="750" height="616"/></clipPath></defs>')
    s.append(f'<g clip-path="url(#hc_{uid})"><rect x="0" y="0" width="750" height="616" fill="#F1F2F6"/>')
    for idx, raw in enumerate(HEAT_PATH_COMMANDS):
        lv = zones[idx][0]
        s.append(f'<path d="{_heat_path_d(raw)}" fill="{cmap.get(lv, "#FFD600")}"/>')
    for div in HEAT_DIVS:
        s.append(f'<polyline points="{div}" fill="none" stroke="#FFFFFF" stroke-width="5" stroke-linecap="round" stroke-linejoin="round"/>')
    wl = 'stroke="#FFFFFF" stroke-width="6" stroke-linecap="round" stroke-linejoin="round" fill="none"'
    s.append('<rect x="3.5" y="3" width="742" height="610.5" stroke="#FFFFFF" stroke-width="6.5" fill="none"/>')
    s.append(f'<path d="M254.5,0 L254.5,278 L495,278 L495,0" {wl}/>')
    s.append(f'<path d="{_arc_d(375,278,93.5,0,180)}" {wl}/>')
    s.append(f'<path d="{_arc_d(375,81,58.5,25,155)}" {wl}/>')
    s.append(f'<circle cx="375" cy="81" r="21.5" {wl}/>')
    s.append(f'<path d="M322,54.5 L429,54.5" {wl}/>')
    s.append(f'<path d="M65.5,0 L65.5,113 M683.5,0 L683.5,113" {wl}/>')
    s.append(f'<path d="{_arc_d(374.5,103.35,309.0,181.79,-1.79)}" {wl}/>')
    s.append(f'<path d="{_arc_d(375,613,95.43,180,360)}" {wl}/>')
    for i, (lx, ly, fs) in enumerate(HEAT_LABELS):
        lv, fgp, fgm, fgs = zones[i]
        if not fgp and not fgs:
            continue
        tl = ''
        if i in (9, 13) and len(fgp) * fs * 0.62 > 48:
            tl = f' textLength="48" lengthAdjust="spacingAndGlyphs"'
        s.append(f'<text x="{lx}" y="{ly}" text-anchor="middle" font-size="{fs}" font-weight="700" fill="#24262B"{tl}>{fgp}</text>')
        s.append(f'<text x="{lx}" y="{ly+24}" text-anchor="middle" font-size="{fs}" font-weight="700" fill="#24262B">{fgm}/{fgs}</text>')
    s.append('</g></svg>')
    return ''.join(s)

LUKA_ZONES = [
    ('1','65.3%','77','118'), ('1','57.5%','23','40'), ('2','50.0%','26','52'), ('2','46.2%','18','39'),
    ('1','50.0%','6','12'), ('1','54.5%','6','11'), ('3','30.8%','4','13'), ('1','64.7%','11','17'),
    ('2','40.0%','4','10'), ('2','41.7%','5','12'), ('2','36.4%','56','154'), ('2','39.4%','28','71'),
    ('2','34.2%','26','76'), ('3','23.1%','3','13'),
]
CURRY_ZONES = [
    ('1','63.1%','41','65'), ('1','55.2%','16','29'), ('2','47.8%','12','25'), ('2','44.9%','13','29'),
    ('1','51.4%','7','14'), ('2','45.5%','5','11'), ('3','29.6%','8','27'), ('2','38.4%','10','26'),
    ('2','39.1%','5','13'), ('1','46.2%','6','13'), ('1','40.6%','64','158'), ('1','42.8%','61','143'),
    ('2','37.9%','44','116'), ('2','39.2%','11','28'),
]

def s05():
    legend = f'''<div style="display:flex;align-items:center;gap:12px;margin:-2px 2px 8px;font-size:11px;color:{T2};">
      <span style="display:flex;align-items:center;gap:4px;"><i style="width:9px;height:9px;border-radius:2px;background:#FF782D;display:inline-block;"></i>高于平均水平</span>
      <span style="display:flex;align-items:center;gap:4px;"><i style="width:9px;height:9px;border-radius:2px;background:#FFD600;display:inline-block;"></i>处于平均水平</span>
      <span style="display:flex;align-items:center;gap:4px;"><i style="width:9px;height:9px;border-radius:2px;background:#46B6F5;display:inline-block;"></i>低于平均水平</span>
    </div>'''
    html = pk_base(1, PK_SEASON_FILTER + legend)
    for idx, (logo, name, team, zones) in enumerate([("assets/logo_lal.png", "东契奇", "湖人", LUKA_ZONES), ("assets/logo_gs.png", "库里", "勇士", CURRY_ZONES)]):
        html += f'''<div class="g20" style="padding:9px 10px 8px;margin-bottom:10px;">
          <div style="display:flex;align-items:center;height:20px;margin-bottom:6px;">
            <img src="{logo}" style="width:16px;height:16px;object-fit:contain;margin-right:6px;"/>
            <span style="font-size:13px;font-weight:600;">{name} · {team}</span>
            <span style="margin-left:auto;font-size:10.5px;color:{T3};">官方热区 · 命中率 / 命中-出手</span>
          </div>
          {heatmap_svg("p" + str(idx), zones)}
        </div>'''
    html += '</div>'
    return html

def s06():
    rows = [
        ("2026-27", "$46.0M", "$59.6M", True),
        ("2027-28", "$48.6M", "$62.2M", False),
        ("2028-29", "$51.4M", "—", False),
        ("2029-30", "$54.0M", "—", False),
    ]
    rh = ""
    for idx, (yr, a, b, cur) in enumerate(rows):
        bg = "background:rgba(120,120,128,0.08);border-radius:12px;" if cur else ""
        last = "margin-bottom:2px;" if cur else f"border-bottom:{'0.5px solid rgba(196,208,226,0.7)' if idx < len(rows)-1 else 'none'};"
        rh += f'''<div style="height:46px;display:flex;align-items:center;{bg}padding:0 10px;{last}">
          <span style="flex:1;text-align:left;font-size:14px;font-weight:{600 if cur else 500};color:{INK};font-variant-numeric:tabular-nums;">{a}</span>
          <span style="width:76px;text-align:center;font-size:12px;color:{T3};">{yr}</span>
          <span style="flex:1;text-align:right;font-size:14px;font-weight:{600 if cur else 500};color:{INK};font-variant-numeric:tabular-nums;">{b}</span>
        </div>'''

    html = pk_base(2, "") + f'''
      <div class="g20" style="padding:14px 14px 12px;margin-bottom:12px;">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px;">
          <span style="font-size:14.5px;font-weight:600;">本赛季薪水</span>
          <span style="font-size:11px;color:{T3};">ESPN 合同页</span>
        </div>
        <div style="display:flex;align-items:stretch;">
          <div style="flex:1;text-align:left;">
            <div style="font-size:28px;line-height:34px;font-weight:700;color:{INK};font-variant-numeric:tabular-nums;">$46.0M</div>
            <div style="font-size:12px;color:{T3};margin-top:4px;">2026-27 赛季薪水</div>
            <div style="font-size:12px;color:{T2};margin-top:8px;">剩余合同 3 年</div>
          </div>
          <div style="width:0.5px;background:rgba(196,208,226,0.8);margin:0 14px;"></div>
          <div style="flex:1;text-align:right;">
            <div style="font-size:28px;line-height:34px;font-weight:700;color:{INK};font-variant-numeric:tabular-nums;">$59.6M</div>
            <div style="font-size:12px;color:{T3};margin-top:4px;">2026-27 赛季薪水</div>
            <div style="font-size:12px;color:{T2};margin-top:8px;">剩余合同 2 年</div>
          </div>
        </div>
      </div>
      <div class="g20" style="padding:12px 10px 8px;">
        <div style="display:flex;align-items:center;justify-content:space-between;padding:0 10px 8px;">
          <span style="font-size:14.5px;font-weight:600;">逐年薪资对照</span>
          <span style="font-size:11px;color:{T3};">单位：百万美元</span>
        </div>
        <div style="display:flex;align-items:center;padding:6px 10px 8px;color:{T3};font-size:11.5px;">
          <span style="flex:1;display:flex;align-items:center;gap:4px;"><img src="assets/logo_lal.png" style="width:15px;height:15px;object-fit:contain;"/>湖人</span>
          <span style="width:76px;text-align:center;">赛季</span>
          <span style="flex:1;display:flex;align-items:center;justify-content:flex-end;gap:4px;">勇士<img src="assets/logo_gs.png" style="width:15px;height:15px;object-fit:contain;"/></span>
        </div>
        {rh}
      </div>
      <div class="foot">沿用 App 薪资规范以 M 显示（1M = 100 万美元）；「—」表示该赛季合同未披露或尚未签约。</div>
    </div>'''
    return html

# ---------------- Screen 07: PK 分享海报预览 ----------------
def s07():
    rows = [
        ("得分", 33.4, 29.8, False), ("篮板", 8.6, 4.4, False), ("助攻", 8.2, 5.7, False), ("抢断", 1.3, 1.3, False),
        ("盖帽", 0.4, 0.6, False), ("投篮命中率", 48.2, 46.5, True), ("三分命中率", 36.8, 39.7, True), ("罚球命中率", 79.5, 92.1, True),
    ]
    B1 = "#552583"
    B2 = "#1D428A"
    MUT = "#A2AAB6"
    r_html = ""
    for lb, a, b, is_pct in rows:
        astr = f"{a:.1f}%" if is_pct else f"{a:.1f}"
        bstr = f"{b:.1f}%" if is_pct else f"{b:.1f}"
        if a > b:
            ca, cb, wa, wb = B1, MUT, 800, 500
        elif b > a:
            ca, cb, wa, wb = MUT, B2, 500, 800
        else:
            ca = cb = "#10141F"
            wa = wb = 600
        if is_pct:
            lf, rf = a, b
        else:
            mx = max(a, b) or 1.0
            lf, rf = a / mx * 100.0, b / mx * 100.0
        r_html += f'''<div style="padding:3px 0 2px;">
          <div style="display:flex;align-items:center;height:17px;">
            <span style="flex:1;font-size:11.5px;font-weight:{wa};color:{ca};font-variant-numeric:tabular-nums;">{astr}</span>
            <span style="width:88px;text-align:center;font-size:10px;color:#6B7280;">{lb}</span>
            <span style="flex:1;text-align:right;font-size:11.5px;font-weight:{wb};color:{cb};font-variant-numeric:tabular-nums;">{bstr}</span>
          </div>
          <div style="display:flex;gap:4px;height:4px;margin-top:2px;">
            <div style="flex:1;background:#E8ECF2;border-radius:2px;display:flex;justify-content:flex-end;overflow:hidden;"><div style="width:{lf}%;background:{B1};height:100%;"></div></div>
            <div style="flex:1;background:#E8ECF2;border-radius:2px;overflow:hidden;"><div style="width:{rf}%;background:{B2};height:100%;"></div></div>
          </div>
        </div>'''
    poster = f'''<div style="width:312px;background:#FFFFFF;border-radius:16px;border:0.5px solid #D7DEE9;box-shadow:0 8px 24px rgba(16,24,32,0.08);padding:14px 16px 12px;">
      <div style="display:flex;justify-content:space-between;align-items:center;">
        <span style="background:#FBEAEA;color:#C11010;font-size:10px;font-weight:700;padding:3px 9px;border-radius:10px;">球员对比</span>
        <span style="font-size:10px;color:#6B7280;">2026-27 常规赛</span>
      </div>
      <div style="display:flex;align-items:center;justify-content:space-between;margin-top:11px;padding:0 4px;">
        <div style="text-align:center;width:104px;">
          <img class="av" src="assets/av_3945274.png" style="width:54px;height:54px;margin:0 auto 4px;display:block;"/>
          <div style="font-size:13.5px;font-weight:800;color:{B1};">东契奇</div>
          <div style="display:flex;align-items:center;justify-content:center;gap:3px;font-size:10px;color:{B1};margin-top:2px;font-weight:600;"><img src="assets/logo_lal.png" style="width:11px;height:11px;"/>湖人</div>
        </div>
        <div style="width:34px;height:34px;border-radius:17px;background:#F9FAFD;border:1px solid #D7DEE9;display:flex;align-items:center;justify-content:center;font-size:12px;font-weight:800;color:#C11010;">VS</div>
        <div style="text-align:center;width:104px;">
          <img class="av" src="assets/av_3975.png" style="width:54px;height:54px;margin:0 auto 4px;display:block;"/>
          <div style="font-size:13.5px;font-weight:800;color:{B2};">库里</div>
          <div style="display:flex;align-items:center;justify-content:center;gap:3px;font-size:10px;color:{B2};margin-top:2px;font-weight:600;"><img src="assets/logo_gs.png" style="width:11px;height:11px;"/>勇士</div>
        </div>
      </div>
      <div style="background:#F7F8FA;border-radius:12px;padding:8px 12px 7px;margin-top:11px;">
        <div style="display:flex;padding-bottom:4px;border-bottom:0.5px solid #E5E7EB;font-size:10px;font-weight:700;">
          <span style="flex:1;color:{B1};">湖人</span><span style="width:88px;text-align:center;color:#6B7280;font-weight:500;">数据对比</span><span style="flex:1;text-align:right;color:{B2};">勇士</span>
        </div>
        {r_html}
      </div>
      <div style="background:#F7F8FA;border-radius:12px;padding:9px 12px;margin-top:8px;display:flex;align-items:center;">
        <span style="flex:1;font-size:12.5px;font-weight:700;color:{B1};">$46.0M</span>
        <span style="width:88px;text-align:center;font-size:10px;color:#6B7280;">本赛季薪水</span>
        <span style="flex:1;text-align:right;font-size:12.5px;font-weight:700;color:{B2};">$59.6M</span>
      </div>
      <div style="display:flex;justify-content:space-between;align-items:center;margin-top:9px;font-size:9.5px;color:#6B7280;">
        <span style="font-weight:700;color:#10141F;">一域 OneField</span><span>不止于比赛</span>
      </div>
    </div>'''
    return sub_top("球员对比海报") + f'''
    <div style="position:absolute;left:0;right:0;top:100px;bottom:104px;display:flex;flex-direction:column;align-items:center;justify-content:center;padding-bottom:8px;">
      {poster}
      <div style="font-size:11.5px;color:{T3};margin-top:10px;text-align:center;line-height:18px;">优势方用本队品牌色加粗 + 对方置灰，双比例条同步拉开差距<br/>深色模式由 posterColorsFor(dark) 自动切深底高对比色板</div>
    </div>
    <div style="position:absolute;left:16px;right:16px;bottom:28px;height:48px;display:flex;gap:10px;z-index:25;">
      <div style="flex:1;border-radius:24px;background:#F9FAFD;border:1px solid #C4D0E2;display:flex;align-items:center;justify-content:center;font-size:15px;font-weight:600;color:{INK};">保存图片</div>
      <div style="flex:1;border-radius:24px;background:#C11010;display:flex;align-items:center;justify-content:center;font-size:15px;font-weight:600;color:#FFFFFF;">分享图片</div>
    </div>'''

# ---------------- Screen 08: 使用偏好新增组 ----------------
def s08():
    html = sub_top("使用偏好") + f'''
    <div class="page">
      <div class="cap-h" style="margin-top:2px;">启动与比赛</div>
      <div class="g20">
        {kv_no_line("启动时打开", "首页 ›")}
        {hair()}
        {kv_no_line("比赛页默认赛事", "NBA ›")}
      </div>

      <div class="cap-h">筛选与首页赛程</div>
      <div class="g20">
        {kv_no_line("启动时自动应用球队筛选", on=False)}
        {hair()}
        {kv_no_line("当天无赛程跳到最近比赛日", on=True)}
        {hair()}
        {kv_no_line("首页显示关注球队赛程", on=True)}
      </div>
      <div class="foot">首页显示关注球队赛程与比赛页筛选互不影响。</div>

      <div class="cap-h" style="display:flex;align-items:center;">
        <span>内容与阅读</span>
        <span style="margin-left:8px;font-size:10px;color:{ACCENT};background:rgba(193,16,16,0.08);padding:1px 6px;border-radius:6px;font-weight:600;">新增组</span>
      </div>
      <div class="g20" style="box-shadow:0 0 0 1.5px rgba(193,16,16,0.22);">
        {kv_no_line("标题屏蔽词", "已设 3 个 ›")}
        {hair()}
        {kv_no_line("记录帖子阅读位置", on=True)}
      </div>
      <div class="foot">屏蔽词与阅读位置仅保存在本机，不登录不同步；屏蔽在首页、专区与搜索结果的帖子标题中生效。</div>
    </div>'''
    return html

# ---------------- Screen 09: 标题屏蔽词管理页 ----------------
def s09():
    words = ["裁判", "哨子", "饭圈"]
    rows = ""
    for i, w in enumerate(words):
        rows += f'''<div style="height:48px;display:flex;align-items:center;justify-content:space-between;padding:0 16px;">
          <span style="font-size:15px;font-weight:500;color:{INK};">{w}</span>
          <span style="font-size:13px;color:{T2};padding:10px 0 10px 14px;">删除</span>
        </div>''' + (hair() if i < len(words)-1 else "")
    recent = [
        "这裁判报告出来以后还有人说偏湖人吗",
        "今天的哨子尺度两边真的一样吗，逐球复盘",
    ]
    r_rows = ""
    for i, t in enumerate(recent):
        r_rows += f'''<div style="display:flex;align-items:center;padding:9px 14px;gap:8px;">
          <span class="ell" style="flex:1;font-size:13px;color:{T2};">{t}</span>
          <span class="cap" style="height:28px;font-size:11.5px;padding:0 10px;color:{ACCENT};">带入编辑</span>
        </div>''' + (hair() if i < len(recent)-1 else "")
    html = sub_top("标题屏蔽词", f'<div style="height:44px;display:flex;align-items:center;padding:0 4px;font-size:13px;color:{ACCENT};font-weight:500;">清空</div>') + f'''
    <div class="page">
      <div style="display:flex;align-items:center;gap:8px;margin-bottom:12px;">
        <div style="flex:1;height:44px;border-radius:14px;background:rgba(255,255,255,0.85);border:1px solid #C4D0E2;padding:0 14px;display:flex;align-items:center;font-size:14px;color:{INK};">
          <span style="flex:1;">裁判</span><span style="width:1.5px;height:18px;background:{ACCENT};"></span>
        </div>
        <div style="height:44px;padding:0 16px;border-radius:22px;background:#F9FAFD;border:1px solid #C4D0E2;display:flex;align-items:center;font-size:14px;font-weight:600;color:{ACCENT};">添加</div>
      </div>
      <div class="cap-h" style="margin-top:0;">已设屏蔽词（3 / 30）</div>
      <div class="g20">{rows}</div>
      <div class="cap-h">从最近浏览帖子带入</div>
      <div class="g20">{r_rows}</div>
      <div class="foot" style="margin-top:10px;">点「带入编辑」把帖子标题填进上方输入框，删减成想屏蔽的关键词后再点「添加」，不做自动分词。<br/><br/>生效规则：标题包含任一屏蔽词（忽略大小写）的帖子在首页、专区与搜索结果中隐藏；已收藏的帖子和帖子正文/回复不受影响。</div>
    </div>'''
    return html

# ---------------- Screen 10: 信息流屏蔽效果 ----------------
def s10():
    channels = ["推荐", "热帖", "步行街", "篮球", "电竞", "数码"]
    ch_html = "".join(
        f'<div class="ch-cell{" on" if i==0 else ""}">{c}</div>' for i, c in enumerate(channels)
    )
    cards = [
        ("湖人这场的末节防守轮转，到底问题出在哪", "湖人 · 328 回复 · 46 亮"),
        ("库里第三节连得 11 分，这手感太不讲理了", "勇士 · 214 回复 · 89 亮"),
        ("理性讨论：今年季后赛西部的上限在哪", "NBA综合 · 96 回复 · 18 亮"),
    ]
    c_html = ""
    for t, meta in cards:
        c_html += f'''<div class="glass-card" style="padding:12px 14px;margin-bottom:10px;">
          <div style="font-size:15px;line-height:20px;font-weight:600;color:{INK};">{t}</div>
          <div style="font-size:12px;color:{T3};margin-top:8px;">{meta}</div>
        </div>'''
    html = f'''
    <div style="margin-top:24px;height:56px;display:flex;align-items:center;justify-content:space-between;padding:0 16px;">
      <span style="font-size:24px;font-weight:700;">首页</span>
      <div style="display:flex;gap:10px;">{rbtn(ic(SWAP, 19))}{rbtn(ic(SEARCH, 19))}</div>
    </div>
    <div class="ch-bar">{ch_html}</div>
    <div style="padding:12px 16px 0;">
      {c_html}
      <div style="height:42px;border-radius:21px;background:rgba(255,255,255,0.55);border:0.5px dashed #C4D0E2;display:flex;align-items:center;justify-content:center;font-size:12px;color:{T3};">
        <span>已按屏蔽词隐藏 2 条帖子</span><span style="color:{ACCENT};font-weight:600;margin-left:8px;">临时显示</span>
      </div>
    </div>
    {tabbar(0)}
    '''
    return html

# ---------------- Screen 11: 最近浏览读至 P3 徽标 ----------------
def s11():
    rows = [
        ("理性分析：湖人这套阵容在季后赛能走多远，从攻防两端拆开聊", "湖人 · 12月30日 08:12", 3, True),
        ("库里第三节连得 11 分，这手感太不讲理了", "勇士 · 12月29日 23:40", 0, False),
        ("【战术板】挡拆后弱侧底角三分机会的成因与防守选择", "战术区 · 12月29日 21:05", 6, True),
    ]
    r_html = ""
    for i, (title, sub, pg, has_cover) in enumerate(rows):
        badge = f'<span style="flex:none;margin-left:6px;font-size:10.5px;line-height:14px;color:{ACCENT};background:rgba(193,16,16,0.08);padding:1px 6px;border-radius:6px;font-weight:600;">读至 P{pg}</span>' if pg >= 2 else ""
        cover = f'<div style="width:56px;height:40px;border-radius:8px;background:linear-gradient(135deg,#D9E2F0,#B8C7DE);margin-left:10px;flex:none;display:flex;align-items:center;justify-content:center;font-size:10px;color:#fff;font-weight:700;">配图</div>' if has_cover else ""
        r_html += f'''<div style="display:flex;align-items:center;padding:11px 16px;">
          <div style="flex:1;min-width:0;">
            <div style="font-size:14.5px;line-height:19px;font-weight:500;color:{INK};display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden;">{title}</div>
            <div style="display:flex;align-items:center;margin-top:4px;">
              <span class="ell" style="font-size:11.5px;color:{T3};min-width:0;flex:1;">{sub}</span>{badge}
            </div>
          </div>{cover}
        </div>''' + (hair(16) if i < len(rows)-1 else "")
    html = sub_top("最近浏览", f'<div style="height:44px;display:flex;align-items:center;padding:0 4px;font-size:13px;color:{ACCENT};">清空</div>') + f'''
    <div class="page">
      <div class="seg" style="height:38px;"><div class="seg-c">全部</div><div class="seg-c on">帖子</div><div class="seg-c">球队</div><div class="seg-c">球员</div></div>
      <div class="cap-h" style="margin-top:10px;">帖子浏览记录</div>
      <div class="g26">{r_html}</div>
      <div class="foot">阅读到第 2 页及以后显示「读至 P页码」，最多记忆最近阅读的 25 个帖子（超出淘汰最久未读）；封面与标题不受影响。</div>
    </div>'''
    return html

# ---------------- Screen 12: 帖子内继续上次提示（在 reply_control 内） ----------------
def s12():
    replies = []
    for i, (name, body, light) in enumerate([
        ("湖人总冠军123", "顶楼主，第三节那波联防调整确实是转折点，后面就把节奏压下来了。", 342),
        ("湾区小学生", "分析得挺细的，不过最后一节体力下降也很关键，看看下场怎么调整。", 128),
    ]):
        div = hair(64) if i == 0 else ""
        replies.append(f'''{div}<div style="padding:12px 16px;display:flex;align-items:flex-start;">
          <div class="av" style="width:36px;height:36px;margin-right:10px;display:flex;align-items:center;justify-content:center;background:#E8ECF3;color:{T2};font-weight:700;font-size:13px;">J</div>
          <div style="flex:1;min-width:0;">
            <div style="display:flex;justify-content:space-between;"><span style="font-size:13px;font-weight:600;color:{T2};">{name}</span><span style="font-size:11px;color:{T3};">#{i+1}</span></div>
            <div style="font-size:14.5px;line-height:21px;color:{INK};margin-top:4px;">{body}</div>
            <div style="font-size:11.5px;color:{T3};margin-top:6px;">亮 {light} · 回复</div>
          </div>
        </div>''')

    html = sub_top("帖子详情", rbtn(ic(SHARE, 18))) + f'''
    <div style="position:absolute;left:16px;right:16px;top:100px;">
      <div class="g20" style="padding:14px;">
        <div style="font-size:16px;line-height:22px;font-weight:600;color:{INK};">【战术复盘】从第四节换防细节看湖人赢球的真正原因</div>
        <div style="font-size:12px;color:{T3};margin-top:6px;">楼主 · 湖人专区 · 共 486 回复</div>
      </div>
      <div style="height:12px;"></div>
      <div style="display:flex;flex-direction:column;gap:8px;">
        <div class="g20" style="padding:8px 10px;display:flex;align-items:center;background:rgba(249,250,253,1);box-shadow:0 0 0 1px rgba(193,16,16,0.16);">
          <div style="width:28px;height:28px;border-radius:14px;background:rgba(193,16,16,0.09);display:flex;align-items:center;justify-content:center;font-size:13px;color:{ACCENT};font-weight:700;margin-right:8px;">↧</div>
          <span style="font-size:13px;color:{INK};font-weight:500;">上次读到第 3 页</span>
          <span style="font-size:11px;color:{T3};margin-left:6px;">（共 25 页）</span>
          <div style="margin-left:auto;display:flex;align-items:center;gap:10px;">
            <span style="font-size:12px;color:{T3};">忽略</span>
            <span style="height:30px;padding:0 12px;border-radius:15px;background:{ACCENT};color:#fff;font-size:12px;font-weight:600;display:flex;align-items:center;">继续</span>
          </div>
        </div>
        <div class="g20" style="padding:10px 12px;">
          <div style="display:flex;align-items:center;justify-content:space-between;">
            <div style="display:flex;background:rgba(118,118,128,0.12);border-radius:15px;padding:2px;height:32px;">
              <span style="padding:0 11px;display:flex;align-items:center;border-radius:13px;background:#F9FAFD;color:{ACCENT};font-size:12px;font-weight:600;">全部回复</span>
              <span style="padding:0 11px;display:flex;align-items:center;font-size:12px;color:{T2};">只看楼主</span>
            </div>
            <span style="font-size:12px;color:{T2};">第 1 / 25 页 · 跳页</span>
          </div>
        </div>
      </div>
      <div style="height:12px;"></div>
      <div class="g26" style="border-radius:26px;">{''.join(replies)}</div>
    </div>'''
    return html

SCREENS = [
    ("01_专区入口_伤病速览_1440x3200.png", s01, ".bottom-scrim{display:none;}"),
    ("02_伤病速览_主页面_1440x3200.png", s02, ""),
    ("03_球员对比_入口与选择面板_1440x3200.png", s03, ".bottom-scrim{display:none;}"),
    ("04_球员对比_数据_1440x3200.png", s04, ""),
    ("05_球员对比_热图_1440x3200.png", s05, ".bottom-scrim{display:none;}"),
    ("06_球员对比_薪资_1440x3200.png", s06, ""),
    ("07_球员对比_分享海报_1440x3200.png", s07, ".bottom-scrim{display:none;}"),
    ("08_使用偏好_新增内容与阅读组_1440x3200.png", s08, ""),
    ("09_标题屏蔽词_管理页_1440x3200.png", s09, ""),
    ("10_首页屏蔽效果_临时显示_1440x3200.png", s10, ".bottom-scrim{display:none;}"),
    ("11_最近浏览_读至页码徽标_1440x3200.png", s11, ""),
    ("12_帖子详情_继续上次第N页_1440x3200.png", s12, ""),
]

if __name__ == "__main__":
    for fname, fn, css in SCREENS:
        out = os.path.join(HERE, fname)
        render_phone(fn(), out, EXTRA_CSS + "\n" + css)
        print("OK", fname)
