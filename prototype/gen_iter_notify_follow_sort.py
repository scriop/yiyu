import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import render_phone as rp

ASSETS = "file:///C:/3.Personal/huJrs/prototype/p12-design/assets"
OUT_DIR = "C:/3.Personal/huJrs/prototype/phone-1440/iter-notify-follow-sort"

ACCENT = "#F04444"
ACCENT_TEXT = "#C11010"
ACCENT_FILL = "#E81313"
ACCENT_SOFT = "rgba(240,68,68,0.13)"
TEXT1 = "#10141F"
TEXT2 = "#5A6069"
TEXT3 = "#616975"
BG = "#F2F2F7"
INNER = "#F4F6F9"
HAIR = "#E8ECF1"
RING = "#CFD8E4"


def status_bar(clock: str, light_text: bool = False):
    c = "#FFFFFF" if light_text else "#10141F"
    sub = "rgba(255,255,255,0.75)" if light_text else "#5A6069"
    bat = "#FFFFFF" if light_text else "#10141F"
    return f'''<div style="position:absolute;left:0;right:0;top:0;height:32px;padding:5px 24px 0 26px;display:flex;justify-content:space-between;align-items:center;font-size:14px;font-weight:600;color:{c};z-index:60">
      <div style="display:flex;align-items:center;gap:8px"><span style="font-size:15px;font-weight:500">{clock}</span><span style="font-size:11px;color:{sub}">↓</span></div>
      <div style="display:flex;align-items:center;gap:6px;font-size:12px;font-weight:500"><span>5G</span><span>▰</span><span style="width:18px;height:11px;border-radius:3px;background:{bat};display:inline-block"></span></div>
    </div>
    <div style="position:absolute;top:5px;left:50%;transform:translateX(-50%);width:16px;height:16px;border-radius:8px;background:#000;z-index:61"></div>'''


COMMON_CSS = f"""
.text1 {{ color:{TEXT1}; }} .text2 {{ color:{TEXT2}; }} .text3 {{ color:{TEXT3}; }}
.card26 {{ background:rgba(255,255,255,0.96); border:0.5px solid {RING}; border-radius:26px; }}
.card20 {{ background:rgba(255,255,255,0.96); border:0.5px solid {RING}; border-radius:20px; }}
.gc {{ font-size:13px; line-height:18px; font-weight:600; color:{TEXT2}; height:32px; padding:6px 4px 0; display:flex; align-items:center; box-sizing:border-box; }}
.sf {{ font-size:12px; line-height:16px; color:{TEXT3}; padding:6px 4px 4px; }}
.hl {{ height:0.5px; background:{HAIR}; margin-left:16px; }}
.hl64 {{ height:0.5px; background:{HAIR}; margin-left:64px; }}
.mrow {{ height:52px; display:flex; align-items:center; padding:0 16px; font-size:17px; line-height:22px; font-weight:400; color:{TEXT1}; }}
.mrow .dt {{ color:{TEXT2}; font-size:17px; line-height:22px; margin-right:6px; white-space:nowrap; margin-left:8px; }}
.chev {{ color:{TEXT3}; display:inline-flex; flex:none; align-items:center; justify-content:center; }}
.rbtn {{ width:44px; height:44px; border-radius:22px; background:#F9FAFD; border:1px solid #C4D0E2; box-shadow:0 2px 4px rgba(35,42,54,0.08); display:inline-flex; align-items:center; justify-content:center; flex:none; }}
.sub-scrim {{ position:absolute; left:0; right:0; top:0; height:108px; z-index:20; pointer-events:none;
  background:linear-gradient(180deg, rgba(242,242,247,0.96) 0%, rgba(242,242,247,0.88) 72%, rgba(242,242,247,0) 100%); }}
.track36 {{ height:36px; border-radius:18px; background:rgba(118,118,128,0.14); border:1px solid rgba(196,208,226,0.55); padding:1px; display:flex; align-items:center; }}
.seg {{ height:32px; border-radius:16px; padding:0 11px; display:flex; align-items:center; justify-content:center; font-size:13px; line-height:18px; font-weight:400; color:{TEXT2}; white-space:nowrap; box-sizing:border-box; }}
.seg.on {{ background:#F9FAFD; color:{ACCENT_TEXT}; font-weight:600; border:1px solid #D5DCE6; box-shadow:0 1px 3px rgba(35,42,54,0.08); height:32px; margin:-0.5px 0; }}
.large-seg {{ height:44px; border-radius:22px; background:rgba(118,118,128,0.14); border:1px solid rgba(196,208,226,0.55); padding:4px; display:flex; }}
.ls {{ flex:1; border-radius:18px; display:flex; align-items:center; justify-content:center; font-size:14px; line-height:20px; font-weight:500; color:{TEXT1}; }}
.ls.on {{ background:#F9FAFD; color:{ACCENT_TEXT}; font-weight:600; box-shadow:0 0 0 1px rgba(196,208,226,0.55), 0 2px 5px rgba(35,42,54,0.07); }}
.sw {{ width:52px; height:30px; border-radius:15px; position:relative; flex:none; box-sizing:border-box; }}
.sw.off {{ background:rgba(120,120,120,0.20); }}
.sw.on {{ background:{ACCENT}; }}
.sw .thumb {{ position:absolute; top:2px; width:28px; height:26px; border-radius:13px; background:#FFFFFF; box-shadow:0 1px 3px rgba(0,0,0,0.22), 0 1px 1px rgba(0,0,0,0.1); }}
.sw.off .thumb {{ left:2px; }}
.sw.on .thumb {{ left:22px; }}
.btn-primary {{ height:50px; border-radius:25px; background:{ACCENT_FILL}; color:#FFFFFF; font-size:15px; line-height:20px; font-weight:600; display:flex; align-items:center; justify-content:center; }}
.btn-sec {{ height:48px; border-radius:24px; background:#F9FAFD; border:1px solid #C4D0E2; color:{TEXT1}; font-size:15px; line-height:20px; font-weight:500; display:flex; align-items:center; justify-content:center; box-shadow:0 2px 4px rgba(35,42,54,0.05); }}
.btn-sec.danger {{ color:{ACCENT_TEXT}; }}
.sheet {{ position:absolute; left:16px; right:16px; bottom:20px; z-index:50; background:#FBFCFE; border:0.5px solid #D5DCE6; border-radius:32px; box-shadow:0 8px 28px rgba(16,24,32,0.14); padding:0 14px 14px; }}
"""


def chevron_svg(size=16, color=TEXT3):
    return f'<svg width="{size}" height="{size}" viewBox="0 0 24 24" fill="none" stroke="{color}" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M9.5 5l7 7-7 7"/></svg>'


def back_btn():
    return f'''<div class="rbtn"><svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="{TEXT1}" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M14.5 5.5L8 12l6.5 6.5"/></svg></div>'''


def share_svg():
    return f'<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="{TEXT1}" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3.5v11"/><path d="M8.5 6.5L12 3l3.5 3.5"/><path d="M6 11H5.5A1.5 1.5 0 0 0 4 12.5v6A1.5 1.5 0 0 0 5.5 20h13a1.5 1.5 0 0 0 1.5-1.5v-6a1.5 1.5 0 0 0-1.5-1.5H18"/></svg>'


def bookmark_svg():
    return f'<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="{TEXT1}" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M6.5 4.5h11v15l-5.5-3.6-5.5 3.6z"/></svg>'


def bell_svg(color=TEXT1, fill="none"):
    return f'<svg width="20" height="20" viewBox="0 0 24 24" fill="{fill}" stroke="{color}" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M6 9.5a6 6 0 0 1 12 0c0 4 1.5 5.5 1.5 5.5H4.5S6 13.5 6 9.5z"/><path d="M10 18.5a2 2 0 0 0 4 0"/></svg>'


def subpage_topbar(title, right_html=""):
    return f'''<div class="sub-scrim"></div>
    <div style="position:absolute;top:32px;left:0;right:0;height:56px;z-index:25;display:flex;align-items:center;padding:0 16px;">
      {back_btn()}
      <div style="position:absolute;left:90px;right:90px;text-align:center;font-size:17px;line-height:22px;font-weight:600;color:{TEXT1};white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">{title}</div>
      <div style="margin-left:auto;display:flex;align-items:center;gap:10px;">{right_html}</div>
    </div>'''


def me_nav_row(title, detail="", show_div=True):
    d = f'<span class="dt">{detail}</span>' if detail else ''
    h = '<div class="hl"></div>' if show_div else ''
    return f'<div class="mrow"><span style="flex:1">{title}</span>{d}<span class="chev">{chevron_svg()}</span></div>{h}'


def group(caption, inner):
    return f'<div style="display:flex;flex-direction:column;"><div class="gc">{caption}</div><div class="card26">{inner}</div></div>'


def scoreboard_card(status_text, center_main, center_sub, home_sub="西部第3 · 22胜8负", away_sub="东部第1 · 25胜5负", home_score_gray=False, away_score_gray=False):
    # center_main: html for middle big text
    return f'''<div class="card26" style="padding:14px 16px 14px;">
      <div style="text-align:center;font-size:12px;line-height:16px;color:{TEXT3};">NBA常规赛</div>
      <div style="display:flex;align-items:center;justify-content:space-between;margin-top:12px;">
        <div style="width:96px;display:flex;flex-direction:column;align-items:center;">
          <img src="{ASSETS}/nba_lal.png" style="width:44px;height:44px;object-fit:contain;">
          <div style="margin-top:6px;font-size:15px;line-height:20px;font-weight:600;color:{TEXT1};">湖人</div>
          <div style="margin-top:2px;font-size:11px;line-height:13px;color:{TEXT3};white-space:nowrap;">{home_sub}</div>
        </div>
        <div style="flex:1;display:flex;flex-direction:column;align-items:center;padding:0 4px;">
          <div style="font-size:32px;line-height:38px;font-weight:700;color:{TEXT1};font-variant-numeric:tabular-nums;white-space:nowrap;letter-spacing:0;">{center_main}</div>
          <div style="margin-top:6px;font-size:13px;line-height:18px;font-weight:{'600' if '第' in status_text else '400'};color:{'#C11010' if '第' in status_text else TEXT2};white-space:nowrap;">{center_sub}</div>
        </div>
        <div style="width:96px;display:flex;flex-direction:column;align-items:center;">
          <img src="{ASSETS}/nba_bos.png" style="width:44px;height:44px;object-fit:contain;">
          <div style="margin-top:6px;font-size:15px;line-height:20px;font-weight:600;color:{TEXT1};">凯尔特人</div>
          <div style="margin-top:2px;font-size:11px;line-height:13px;color:{TEXT3};white-space:nowrap;">{away_sub}</div>
        </div>
      </div>
    </div>'''


def ls_tabs(active_idx):
    names = ["比赛前瞻", "球员数据", "文字直播"]
    return '<div class="large-seg">' + ''.join(
        f'<div class="ls{" on" if i == active_idx else ""}">{n}</div>' for i, n in enumerate(names)
    ) + '</div>'


def render(name, inner, clock="7:54", extra_css="", light_sb=False, light_home=False):
    rp.STATUS_BAR = status_bar(clock, light_text=light_sb)
    old_home = rp.HOME_BAR
    if light_home:
        rp.HOME_BAR = '<div class="home-bar" style="background:rgba(255,255,255,0.72)"></div>'
    out = os.path.join(OUT_DIR, f"{name}_1440x3200.png")
    rp.render_phone(inner, out, COMMON_CSS + "\n" + extra_css)
    rp.HOME_BAR = old_home
    print(out)


# ---------- 1. 未开赛比赛提醒面板（开赛 + 完赛） ----------
pregame_bg = f'''
<div style="position:absolute;left:16px;right:16px;top:108px;display:flex;flex-direction:column;gap:12px;">
  {scoreboard_card("", "09:00", "未开始")}
  {ls_tabs(0)}
  <div class="card26" style="padding:14px 16px;height:170px;">
    <div style="display:flex;justify-content:space-between;align-items:center;">
      <span style="font-size:15px;font-weight:600;">赛前模型预测</span>
      <span style="font-size:11px;color:{TEXT3};">仅供参考</span>
    </div>
    <div style="display:flex;justify-content:space-between;margin-top:10px;font-size:20px;font-weight:700;color:{ACCENT_TEXT};">
      <span>54.2%</span><span>45.8%</span>
    </div>
    <div style="height:6px;border-radius:3px;background:rgba(240,68,68,0.16);margin-top:10px;overflow:hidden;"><div style="width:54.2%;height:6px;background:{ACCENT};"></div></div>
  </div>
</div>
'''
sheet1 = f'''
<div style="position:absolute;inset:0;background:rgba(16,20,30,0.32);z-index:40;"></div>
<div class="sheet">
  <div style="height:28px;padding-top:8px;display:flex;justify-content:center;box-sizing:border-box;"><div style="width:36px;height:5px;border-radius:3px;background:#C7C7CC;"></div></div>
  <div style="padding:8px 8px 0;">
    <div style="font-size:17px;line-height:22px;font-weight:600;">比赛提醒</div>
    <div style="margin-top:10px;font-size:15px;line-height:22px;color:{TEXT2};white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">湖人 vs 凯尔特人 · 12月29日 09:00</div>
  </div>
  <div style="margin-top:18px;padding-left:4px;font-size:13px;line-height:18px;font-weight:600;color:{TEXT2};">开赛提醒</div>
  <div style="margin-top:8px;"><div class="large-seg"><div class="ls on">15 分钟</div><div class="ls">30 分钟</div><div class="ls">1 小时</div></div></div>
  <div class="btn-primary" style="margin-top:12px;">开启开赛提醒</div>
  <div style="margin-top:16px;background:{INNER};border-radius:20px;padding:12px 14px;display:flex;align-items:center;min-height:64px;box-sizing:border-box;">
    <div style="flex:1;padding-right:10px;">
      <div style="font-size:15px;line-height:20px;font-weight:500;color:{TEXT1};">完赛比分提醒</div>
      <div style="margin-top:3px;font-size:12px;line-height:16px;color:{TEXT3};">完赛自动推送比分 · 预计约 11:30</div>
    </div>
    <div class="sw off"><div class="thumb"></div></div>
  </div>
  <div class="btn-sec" style="margin-top:12px;">写入系统日历</div>
  <div class="btn-sec" style="margin-top:10px;height:44px;color:{TEXT2};">取消</div>
</div>
'''
render("01_比赛提醒面板_未开赛", pregame_bg + subpage_topbar(
    "湖人 vs 凯尔特人",
    f'<div class="rbtn">{share_svg()}</div><div class="rbtn">{bell_svg()}</div>'
) + sheet1, clock="8:45")


# ---------- 2. 进行中比赛提醒面板（完赛比分提醒已开启） ----------
live_bg = f'''
<div style="position:absolute;left:16px;right:16px;top:108px;display:flex;flex-direction:column;gap:12px;">
  {scoreboard_card("", '<span style="font-size:34px;line-height:41px;">102</span><span style="font-size:22px;color:#B0B7C3;margin:0 4px;">:</span><span style="font-size:34px;line-height:41px;">99</span>', "第4节 · 05:42", home_sub="西部第3", away_sub="东部第1")}
  {ls_tabs(0)}
  <div class="card26" style="padding:14px 16px;height:170px;">
    <div style="font-size:15px;font-weight:600;">胜率走势</div>
    <div style="margin-top:16px;height:60px;border-bottom:1px solid #E8ECF1;position:relative;">
      <svg width="288" height="60" viewBox="0 0 288 60" style="position:absolute;left:0;top:0;"><polyline fill="none" stroke="#F04444" stroke-width="2.2" points="0,48 30,44 60,30 95,36 130,20 165,26 200,14 235,18 288,8"/></svg>
    </div>
  </div>
</div>
'''
sheet2 = f'''
<div style="position:absolute;inset:0;background:rgba(16,20,30,0.32);z-index:40;"></div>
<div class="sheet">
  <div style="height:28px;padding-top:8px;display:flex;justify-content:center;box-sizing:border-box;"><div style="width:36px;height:5px;border-radius:3px;background:#C7C7CC;"></div></div>
  <div style="padding:8px 8px 0;">
    <div style="font-size:17px;line-height:22px;font-weight:600;">比赛提醒</div>
    <div style="margin-top:10px;font-size:15px;line-height:22px;color:{TEXT2};white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">湖人 102 - 99 凯尔特人 · 第4节 05:42</div>
  </div>
  <div style="margin-top:18px;background:{INNER};border-radius:20px;padding:12px 14px;display:flex;align-items:center;min-height:64px;box-sizing:border-box;">
    <div style="flex:1;padding-right:10px;">
      <div style="font-size:15px;line-height:20px;font-weight:500;color:{TEXT1};">完赛比分提醒</div>
      <div style="margin-top:3px;font-size:12px;line-height:16px;color:{TEXT3};">已开启 · 约 11:30 起自动检查比分</div>
    </div>
    <div class="sw on"><div class="thumb"></div></div>
  </div>
  <div style="padding:10px 8px 0;font-size:12px;line-height:16px;color:{TEXT3};">本机定时检查比分，若届时未结束（如加时）将每 30 分钟自动重查，完赛后立即推送最终比分通知。</div>
  <div class="btn-sec" style="margin-top:14px;">完成</div>
</div>
'''
render("02_比赛提醒面板_进行中", live_bg + subpage_topbar(
    "湖人 vs 凯尔特人",
    f'''<div class="rbtn">{share_svg()}</div>
    <div style="position:relative;"><div class="rbtn">{bell_svg(color=TEXT1)}</div>
    <div style="position:absolute;top:5px;right:5px;width:6px;height:6px;border-radius:3px;background:{ACCENT};"></div></div>'''
) + sheet2, clock="11:20")


# ---------- 3. 完赛比分普通系统通知（通知栏：折叠 + 展开） ----------
def composite_badge(home_png, away_png, box=58):
    return f'''<div style="position:relative;width:{box}px;height:{box}px;flex:none;">
      <div style="position:absolute;left:0;top:0;width:38px;height:38px;border-radius:19px;background:#FFFFFF;box-shadow:0 0 0 1px rgba(0,0,0,0.06);display:flex;align-items:center;justify-content:center;">
        <img src="{ASSETS}/{home_png}" style="width:30px;height:30px;object-fit:contain;"></div>
      <div style="position:absolute;right:0;bottom:0;width:38px;height:38px;border-radius:19px;background:#FFFFFF;box-shadow:0 0 0 1px rgba(0,0,0,0.08),0 2px 4px rgba(0,0,0,0.10);display:flex;align-items:center;justify-content:center;">
        <img src="{ASSETS}/{away_png}" style="width:30px;height:30px;object-fit:contain;"></div>
    </div>'''


notif_css = """
.bottom-scrim { display:none !important; }
"""
shade_html = f'''
<div style="position:absolute;inset:0;background:radial-gradient(circle at 78% 24%, #55677D 0%, transparent 48%), radial-gradient(circle at 20% 68%, #3E4C60 0%, transparent 52%), linear-gradient(180deg, #2B3442 0%, #3D4A5C 55%, #28313E 100%);z-index:0;"></div>
<div style="position:absolute;left:0;right:0;top:32px;bottom:0;background:rgba(18,23,32,0.30);z-index:1;"></div>
<div style="position:absolute;left:24px;right:24px;top:52px;z-index:5;color:#FFFFFF;display:flex;justify-content:space-between;align-items:flex-end;">
  <div>
    <div style="font-size:64px;line-height:68px;font-weight:300;letter-spacing:0;">11:38</div>
    <div style="font-size:14px;line-height:20px;color:rgba(255,255,255,0.86);margin-top:4px;">12月28日 周一 · 晴 4°C</div>
  </div>
  <div style="font-size:13px;color:rgba(255,255,255,0.8);padding-bottom:6px;">^</div>
</div>

<div style="position:absolute;left:14px;right:14px;top:182px;z-index:5;display:flex;flex-direction:column;gap:10px;">
  <!-- 展开态：勇士 vs 掘金（客队分高标题仍主队在前） -->
  <div style="background:rgba(248,249,252,0.95);border-radius:26px;padding:12px 16px 14px;box-shadow:0 4px 16px rgba(0,0,0,0.12);">
    <div style="display:flex;align-items:center;gap:6px;font-size:12px;line-height:16px;color:#5A6069;">
      <img src="{ASSETS}/ic_brand_logo.png" style="width:16px;height:16px;border-radius:4px;">
      <span style="font-weight:600;color:#2C323C;">一域</span>
      <span style="color:#8A919C;">·</span>
      <span>NBA常规赛</span>
      <span style="margin-left:auto;color:#8A919C;">11:34</span>
      <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="#8A919C" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M6 14.5l6-6 6 6"/></svg>
    </div>
    <div style="margin-top:10px;display:flex;align-items:center;gap:12px;">
      <div style="flex:1;">
        <div style="font-size:16px;line-height:22px;font-weight:600;color:#10141F;">掘金 121 - 108 勇士</div>
        <div style="margin-top:6px;font-size:13px;line-height:20px;color:#3A414D;font-variant-numeric:tabular-nums;white-space:nowrap;">掘金（主）：30 / 29 / 32 / 30<br>勇士（客）：25 / 28 / 24 / 31</div>
      </div>
      {composite_badge("nba_den.png", "nba_gsw.png")}
    </div>
    <div style="margin-top:10px;padding-top:8px;border-top:0.5px solid rgba(0,0,0,0.06);font-size:12px;line-height:16px;color:#7A828E;">点击查看技术统计与文字直播</div>
  </div>

  <!-- 折叠态 -->
  <div style="background:rgba(248,249,252,0.95);border-radius:26px;padding:12px 16px;box-shadow:0 4px 16px rgba(0,0,0,0.12);">
    <div style="display:flex;align-items:center;gap:6px;font-size:12px;line-height:16px;color:#5A6069;">
      <img src="{ASSETS}/ic_brand_logo.png" style="width:16px;height:16px;border-radius:4px;">
      <span style="font-weight:600;color:#2C323C;">一域</span>
      <span style="color:#8A919C;">·</span>
      <span>NBA常规赛</span>
      <span style="margin-left:auto;color:#8A919C;">刚刚</span>
      <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="#8A919C" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M6 9.5l6 6 6-6"/></svg>
    </div>
    <div style="margin-top:10px;display:flex;align-items:center;gap:12px;">
      <div style="flex:1;">
        <div style="font-size:16px;line-height:22px;font-weight:600;color:#10141F;">湖人 116 - 112 凯尔特人</div>
        <div style="margin-top:3px;font-size:14px;line-height:20px;color:#4D5562;">已完赛 · 点击查看技术统计</div>
      </div>
      {composite_badge("nba_lal.png", "nba_bos.png")}
    </div>
  </div>
</div>

<div style="position:absolute;left:36px;right:36px;bottom:44px;z-index:5;display:flex;justify-content:space-between;">
  <div style="width:52px;height:52px;border-radius:26px;background:rgba(255,255,255,0.16);display:flex;align-items:center;justify-content:center;">
    <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="#FFFFFF" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M8 3h8l-1 7H9L8 3z"/><path d="M9 10h6l-1 11h-4L9 10z"/></svg>
  </div>
  <div style="width:52px;height:52px;border-radius:26px;background:rgba(255,255,255,0.16);display:flex;align-items:center;justify-content:center;">
    <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="#FFFFFF" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M4 8h3l2-3h6l2 3h3v11H4V8z"/><circle cx="12" cy="13" r="3.5"/></svg>
  </div>
</div>
'''
render("03_完赛比分本机通知样式", shade_html, clock="11:38", extra_css=notif_css, light_sb=True, light_home=True)


# ---------- 4. 「我的」页：通知与提醒新增「已设完赛提醒」 ----------
me_html = f'''
<div style="position:absolute;top:32px;left:0;right:0;height:56px;display:flex;align-items:center;padding:0 16px;z-index:12;"><span class="topbar-title" style="font-size:24px;line-height:30px;font-weight:700;">我的</span></div>
<div style="position:absolute;left:0;right:0;top:0;height:108px;z-index:9;background:linear-gradient(180deg,rgba(242,242,247,0.97) 80%,rgba(242,242,247,0));"></div>
<div style="position:absolute;left:16px;right:16px;top:108px;display:flex;flex-direction:column;gap:18px;z-index:2;">
  <div class="card26" style="padding:14px 16px;display:flex;align-items:center;">
    <img src="{ASSETS}/ic_brand_logo.png" style="width:44px;height:44px;border-radius:11px;">
    <span style="width:12px"></span>
    <div style="flex:1;font-size:17px;line-height:22px;font-weight:600">一域</div>
    <div style="font-size:15px;line-height:20px;color:{TEXT2}">v1.0.7-beta.14</div>
  </div>
  {group("浏览与收藏", me_nav_row("我的收藏", "2 条", False))}
  {group("比赛与赛程",
      me_nav_row("我的关注", "1 队 · 2 人", True) +
      me_nav_row("联赛显示", "全部联赛", True) +
      me_nav_row("使用偏好", "", False)
  )}
  {group("通知与提醒",
      me_nav_row("本地通知权限", "已开启", True) +
      me_nav_row("已设开赛提醒", "2 场", True) +
      me_nav_row("已设完赛提醒", "1 场", True) +
      me_nav_row("默认提前提醒", "15 分钟", False)
  )}
</div>
{rp.tabbar(4)}
'''
render("04_我的页_通知与提醒分组", me_html, clock="7:54")


# ---------- 5. 已设完赛提醒二级页 ----------
def result_rem_row(home_away, sub, last=False):
    hl = "" if last else '<div class="hl"></div>'
    return f'''<div style="min-height:64px;display:flex;align-items:center;padding:10px 10px 10px 16px;box-sizing:border-box;">
      <div style="flex:1;padding-right:8px;">
        <div style="font-size:15px;line-height:20px;font-weight:500;color:{TEXT1};white-space:nowrap;">{home_away}</div>
        <div style="margin-top:3px;font-size:12px;line-height:16px;color:{TEXT3};white-space:nowrap;">{sub}</div>
      </div>
      <div style="min-width:56px;min-height:44px;display:flex;align-items:center;justify-content:center;">
        <div style="height:30px;border-radius:15px;background:#F9FAFD;border:1px solid #C4D0E2;padding:0 12px;display:flex;align-items:center;font-size:12px;line-height:16px;font-weight:500;color:{ACCENT_TEXT};box-sizing:border-box;">取消</div>
      </div>
    </div>{hl}'''


rem_list_html = f'''
<div style="position:absolute;left:16px;right:16px;top:108px;">
  <div class="card26">
    {result_rem_row("湖人 vs 凯尔特人", "12月29日 09:00 开赛 · 预计 11:30 后检查", False)}
    {result_rem_row("勇士 vs 掘金", "12月29日 11:00 开赛 · 预计 13:30 后检查", True)}
  </div>
  <div class="sf" style="margin-top:2px;">本机定时检查比分，完赛后自动推送最终比分通知；若届时未结束（如加时）将每 30 分钟重试。本机闹钟触发，可能因系统省电策略略有延迟。</div>
</div>
'''
render("05_已设完赛提醒二级页", rem_list_html + subpage_topbar("已设完赛提醒"), clock="7:54")


# ---------- 6. 球员数据：关注球员整行高亮 ----------
box_cols = [("MIN", "分钟", 38), ("PTS", "得分", 38), ("REB", "篮板", 38), ("AST", "助攻", 38), ("FG", "投篮", 48)]
players = [
    ("23", "詹姆斯", True, True, ["36", "32", "9", "8", "12/19"]),
    ("15", "里夫斯", True, False, ["35", "21", "4", "6", "7/16"]),
    ("77", "东契奇", True, True, ["38", "30", "11", "12", "10/21"]),
    ("8", "八村塁", True, False, ["29", "14", "5", "1", "5/10"]),
    ("5", "艾顿", True, False, ["28", "12", "13", "2", "6/9"]),
    ("7", "文森特", False, False, ["22", "8", "1", "3", "3/7"]),
    ("4", "克内克特", False, False, ["18", "6", "2", "0", "2/6"]),
    ("2", "范德比尔特", False, False, ["15", "2", "6", "1", "1/3"]),
]


def box_table():
    # 左固定列 118dp；右侧视口宽 = 328(card内宽) - 16(inner padding) - 118 = 194dp
    left_rows = ['<div style="height:34px;display:flex;align-items:center;"><span style="width:18px;font-size:11px;color:#616975;"></span><span style="flex:1;font-size:12px;font-weight:600;color:#616975;">球员</span></div>']
    right_header_cells = ''.join(
        f'<div style="width:{w}px;font-size:11px;font-weight:500;color:{TEXT3};text-align:center;flex:none;">{label}</div>'
        for _, label, w in box_cols
    )
    right_rows = [f'<div style="display:flex;align-items:center;height:34px;">{right_header_cells}</div>']

    for jersey, name, starter, hl, stats in players:
        # 左：32dp 高 pill（外包 34dp 固定槽）右直角圆左角，与右侧背景无缝相接
        lbg = "background:rgba(240,68,68,0.14);border-radius:8px 0 0 8px;" if hl else ""
        jcol = ACCENT_TEXT if hl else (TEXT1 if starter else TEXT2)
        ncol = ACCENT_TEXT if hl else (TEXT1 if starter else TEXT2)
        nw = "700" if (hl or starter) else "500"
        lname_color_style = f"font-weight:{nw};color:{ncol};"
        left_rows.append(f'''<div style="height:34px;width:118px;display:flex;align-items:center;">
          <div style="width:118px;height:32px;display:flex;align-items:center;{lbg}">
            <span style="width:18px;font-size:11px;color:{jcol};opacity:{1 if hl else 0.85};font-variant-numeric:tabular-nums;padding-left:0;box-sizing:border-box;">{jersey}</span>
            <span style="flex:1;font-size:12px;line-height:16px;white-space:nowrap;{lname_color_style}">{name}</span>
          </div>
        </div>''')

        rbg = "background:rgba(240,68,68,0.14);" if hl else ""
        cells = ""
        for idx, ((col_key, _, w), val) in enumerate(zip(box_cols, stats)):
            c = ACCENT_TEXT if col_key == "PTS" else (TEXT1 if starter else TEXT2)
            fw = "600" if (col_key == "PTS" or starter) else "400"
            cells += f'<div style="width:{w}px;font-size:12px;line-height:16px;font-weight:{fw};color:{c};text-align:center;font-variant-numeric:tabular-nums;flex:none;">{val}</div>'
        right_rows.append(f'<div style="height:34px;width:230px;display:flex;align-items:center;"><div style="height:32px;display:flex;align-items:center;{rbg}">{cells}</div></div>')

    # hairlines & totals below players
    sep = f'<div style="height:0.5px;background:{HAIR};margin:4px 0;"></div>'
    left_html = ''.join(left_rows) + sep + f'<div style="height:32px;display:flex;align-items:center;font-size:12px;font-weight:700;">总计</div>'
    total_cells = "".join(
        f'<div style="width:{w}px;font-size:12px;font-weight:700;text-align:center;flex:none;">{v}</div>'
        for (_, _, w), v in zip(box_cols, ["240", "116", "48", "28", "42/85"])
    )
    right_html = ''.join(right_rows) + sep + f'<div style="display:flex;align-items:center;height:32px;width:230px;">{total_cells}</div>'

    return f'''<div class="card20" style="padding:12px;">
      <div style="display:flex;align-items:center;margin-bottom:10px;">
        <img src="{ASSETS}/nba_lal.png" style="width:24px;height:24px;object-fit:contain;">
        <span style="width:8px;"></span>
        <span style="font-size:15px;line-height:20px;font-weight:700;">湖人</span>
        <span style="margin-left:auto;display:flex;align-items:center;gap:5px;">
          <span style="width:10px;height:10px;border-radius:3px;background:rgba(240,68,68,0.22);border:0.5px solid rgba(240,68,68,0.35);display:inline-block;"></span>
          <span style="font-size:11px;line-height:13px;color:{TEXT3};">已关注</span>
          <span style="width:6px;"></span>
          <span style="font-size:11px;line-height:13px;color:{TEXT3};">上场 8 人</span>
        </span>
      </div>
      <div style="background:{INNER};border-radius:14px;padding:8px;display:flex;align-items:flex-start;">
        <div style="width:118px;flex:none;">{left_html}</div>
        <div style="width:194px;overflow:hidden;">{right_html}</div>
      </div>
    </div>'''


box_screen = f'''
<div style="position:absolute;left:16px;right:16px;top:108px;display:flex;flex-direction:column;gap:12px;">
  {scoreboard_card("", '<span style="font-size:34px;line-height:41px;">116</span><span style="font-size:22px;color:#B0B7C3;margin:0 4px;">-</span><span style="font-size:34px;line-height:41px;color:#9AA1AC;">112</span>', "已完赛", home_sub="西部第3", away_sub="东部第1")}
  {ls_tabs(1)}
  {box_table()}
  <div style="padding:0 4px;font-size:12px;line-height:16px;color:{TEXT3};">左列球员固定，右侧数据可左右滑动；加粗为首发，主题色底为已关注球员。</div>
</div>
'''
render("06_球员数据_关注球员高亮", box_screen + subpage_topbar(
    "湖人 vs 凯尔特人", f'<div class="rbtn">{share_svg()}</div>'
), clock="12:05")


# ---------- 7 & 8. 帖子排序：正序 vs 亮评 ----------
REPLY_POOL = {
    "B": ("曼巴精神永存", "#1", "3小时前", "江苏", 86, "上半场两队防守强度都在线，就看下半场谁先掉链子了，这场球硬度够。", 4, "", False),
    "D": ("北岸花园常客", "#5", "3小时前", "北京", 19, "布朗今天几个中距离还是很稳的，继续保持这个节奏就行。", 8, "", False),
    "A": ("紫金王朝老粉", "#12", "2小时前", "上海", 352, "第三节末段那个超远三分直接把气势打回来了，这手感真是挡都挡不住。", 24, "", False),
    "C": ("理性看球JR", "#37", "1小时前", "广东", 486, "别光盯着命中率，今天湖人篮板球拼抢是真的积极，二次进攻得分差太多了。", 40, "查看 18 条回复 ›", False),
}
AV_BG = [("#EAEFF8", "#3D5A96"), ("#F8ECEC", "#9A4444"), ("#E8F3EE", "#2E7A5A"), ("#F3EEFA", "#6A4C93")]


def reply_item(key_idx, letter):
    name, floor, tstr, loc, lights, body, seed, foot, is_lz = REPLY_POOL[letter]
    bgc, fgc = AV_BG[seed % len(AV_BG)]
    first_radius = "26px 26px 0 0" if key_idx == 0 else "0"
    hl = "" if letter == "LAST" else '<div class="hl64"></div>'
    footer_html = f'<div style="margin-top:4px;height:36px;display:flex;align-items:center;font-size:14px;line-height:20px;font-weight:500;color:{ACCENT_TEXT};">{foot}</div>' if foot else ''
    return f'''<div style="border-radius:{first_radius};background:rgba(255,255,255,0.97);padding:12px 16px;box-sizing:border-box;">
      <div style="display:flex;align-items:center;">
        <div style="width:36px;height:36px;border-radius:18px;background:{bgc};color:{fgc};display:flex;align-items:center;justify-content:center;font-size:14px;font-weight:600;flex:none;">{name[0]}</div>
        <span style="margin-left:10px;font-size:15px;line-height:20px;font-weight:500;color:{TEXT1};">{name}</span>
        <span style="flex:1;"></span>
        <span style="font-size:12px;line-height:16px;color:{TEXT3};">{lights} 亮</span>
      </div>
      <div style="margin-left:46px;margin-top:2px;font-size:12px;line-height:16px;color:{TEXT3};">{tstr} · {loc} {floor}</div>
      <div style="margin-top:6px;font-size:15px;line-height:22px;color:{TEXT1};">{body}</div>
      {footer_html}
    </div>'''


def thread_screen(mode):
    is_hot = mode == "hot"
    seg_starter = '<div class="track36"><div class="seg on">全部回复</div><div class="seg">只看楼主</div></div>'
    if not is_hot:
        seg_sort = '<div class="track36"><div class="seg on">正序</div><div class="seg">亮评</div></div>'
        right_page = f'<span style="font-size:13px;line-height:18px;color:{TEXT2};">第 1 / 18 页 · 跳页</span>'
        row1_right = f'<div style="min-height:44px;display:flex;align-items:center;padding:0 6px;margin-right:-6px;">{right_page}</div>'
        row2_right = ''
    else:
        seg_sort = '<div class="track36"><div class="seg">正序</div><div class="seg on">亮评</div></div>'
        right_status = f'<span style="font-size:12px;line-height:16px;color:{TEXT3};">已汇总 80 / 342 条</span>'
        row1_right = ''
        row2_right = f'<div style="min-height:36px;display:flex;align-items:center;">{right_status}</div>'

    order = ["C", "A", "B", "D"] if is_hot else ["B", "D", "A", "C"]
    rows_html = '<div style="border-radius:26px;overflow:hidden;border:0.5px solid #CFD8E4;background:#FDFEFE;">'
    for i, l in enumerate(order):
        item_html = reply_item(i, l)
        rows_html += item_html
        if i < len(order) - 1:
            rows_html += '<div class="hl64" style="position:relative;"></div>'
    rows_html += '</div>'

    if is_hot:
        footer = '<div style="min-height:52px;display:flex;align-items:center;justify-content:center;"><div style="height:32px;border-radius:16px;background:#F9FAFD;border:1px solid #C4D0E2;padding:0 14px;display:flex;align-items:center;font-size:13px;line-height:18px;font-weight:500;color:#C11010;box-shadow:0 1px 3px rgba(35,42,54,0.06);">继续汇总后续分页</div></div>'
    else:
        footer = f'<div style="min-height:48px;display:flex;align-items:center;justify-content:center;font-size:14px;line-height:20px;font-weight:500;color:{ACCENT_TEXT};">加载更多</div>'

    content = f'''
    <div style="position:absolute;left:16px;right:16px;top:108px;">
      <div style="display:flex;flex-direction:column;">
        <div style="height:48px;display:flex;align-items:center;justify-content:space-between;">
          {seg_starter}
          {row1_right}
        </div>
        <div style="height:42px;display:flex;align-items:center;justify-content:space-between;">
          {seg_sort}
          {row2_right}
        </div>
      </div>
      <div style="margin-top:8px;">{rows_html}</div>
      {footer}
    </div>
    '''
    right = f'<div class="rbtn">{bookmark_svg()}</div><div class="rbtn">{share_svg()}</div>'
    return content + subpage_topbar("NBA专区", right)


render("07_帖子排序_正序默认", thread_screen("normal"), clock="10:15")
render("08_帖子排序_亮评模式", thread_screen("hot"), clock="10:15")

print("ALL DONE")
