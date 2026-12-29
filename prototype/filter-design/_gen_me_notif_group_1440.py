import sys, os
sys.path.insert(0, 'C:/3.Personal/huJrs/prototype')
import render_phone as rp
from render_phone import render_phone

OUT = 'C:/3.Personal/huJrs/prototype/phone-1440'
BRAND_LOGO = 'file:///C:/3.Personal/huJrs/prototype/p12-design/assets/ic_brand_logo.png'

rp.STATUS_BAR = '''<div style="position:absolute;left:0;right:0;top:0;height:32px;padding:5px 24px 0 26px;display:flex;justify-content:space-between;align-items:center;font-size:14px;font-weight:600;color:#10141F;z-index:60">
  <div style="display:flex;align-items:center;gap:8px"><span style="font-size:15px;font-weight:500">7:54</span><span style="font-size:11px;color:#5A6069">↓</span></div>
  <div style="display:flex;align-items:center;gap:6px;font-size:12px;font-weight:500"><span>5G</span><span>▰</span><span style="width:18px;height:11px;border-radius:3px;background:#10141F;display:inline-block"></span></div>
</div>
<div style="position:absolute;top:5px;left:50%;transform:translateX(-50%);width:16px;height:16px;border-radius:8px;background:#000;z-index:61"></div>'''

EXTRA_CSS = """
.gc { font-size: 13px; line-height: 18px; font-weight: 600; color: #5A6069; height: 32px; padding: 6px 4px 0; display: flex; align-items: center; box-sizing: border-box; }
.grp { display: flex; flex-direction: column; }
.card26 { background: rgba(255,255,255,0.97); border: 0.5px solid #CFD8E4; border-radius: 26px; }
.mrow { height: 52px; display: flex; align-items: center; padding: 0 16px; font-size: 17px; line-height: 22px; font-weight: 400; color: #10141F; }
.mrow .dt { color: #5A6069; font-size: 17px; line-height: 22px; margin-right: 8px; white-space: nowrap; }
.hl { height: 0.5px; background: #E8ECF1; margin-left: 16px; }
.sf { font-size: 12px; line-height: 16px; color: #616975; padding: 6px 4px 4px; }
"""

CHEV = '<span style="color:#616975;width:16px;display:inline-flex;justify-content:center;flex:none"><svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#616975" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M9.5 5l7 7-7 7"/></svg></span>'

def row(title, detail='', div=False):
    d = f'<span class="dt">{detail}</span>' if detail else ''
    return f'<div class="mrow"><span style="flex:1">{title}</span>{d}{CHEV}</div>' + ('<div class="hl"></div>' if div else '')

def sw_row(title, on, div=False):
    bg = '#E81313' if on else 'rgba(120,120,128,0.22)'
    pos = 'right:2px' if on else 'left:2px'
    return f'<div class="mrow"><div style="flex:1">{title}</div><div style="width:52px;height:30px;border-radius:15px;background:{bg};position:relative;margin-left:8px;flex:none"><div style="position:absolute;{pos};top:2px;width:26px;height:26px;border-radius:13px;background:#fff;box-shadow:0 1px 3px rgba(0,0,0,0.15)"></div></div></div>' + ('<div class="hl"></div>' if div else '')

brand = f'''<div class="card26" style="padding:14px 16px;display:flex;align-items:center">
  <img src="{BRAND_LOGO}" style="width:44px;height:44px;border-radius:11px">
  <span style="width:12px"></span>
  <div style="flex:1;font-size:17px;line-height:22px;font-weight:600">一域</div>
  <div style="font-size:15px;line-height:20px;color:#5A6069">v1.0.7-beta.14</div>
</div>'''
g1 = f'<div class="grp"><div class="gc">浏览与收藏</div><div class="card26">{row("我的收藏", "未收藏", False)}</div></div>'
g2 = f'<div class="grp"><div class="gc">比赛与赛程</div><div class="card26">{row("我的关注", "未添加", True)}{row("联赛显示", "全部联赛", True)}{row("使用偏好", "", False)}</div></div>'
g3 = f'<div class="grp"><div class="gc">通知与提醒</div><div class="card26">{row("本地通知权限", "未开启", True)}{row("已设开赛提醒", "0 场", True)}{row("默认提前提醒", "15 分钟", False)}</div></div>'
g4 = f'<div class="grp"><div class="gc">外观与展示</div><div class="card26">{row("外观与液态玻璃", "浅色玻璃", True)}{row("首页顶栏展示", "6 个频道", False)}</div></div>'
g5 = f'''<div class="grp"><div class="gc">关于</div><div class="card26">{row("关于", "", False)}</div>
  <div style="text-align:center;padding-top:14px;font-size:13px;line-height:18px;color:#616975">一域 · 不止于比赛</div></div>'''

top_bar = f'<div style="position:absolute;top:32px;left:0;right:0;height:56px;display:flex;align-items:center;padding:0 16px;z-index:10"><span class="topbar-title">我的</span></div>'
# 一级页首帧：列表从 y=108 开始自然往下排
top_scrim = '<div style="position:absolute;left:0;right:0;top:0;height:108px;z-index:9;background:linear-gradient(180deg,rgba(242,242,247,0.97) 80%,rgba(242,242,247,0))"></div>'
me_first = top_bar + top_scrim + f'<div class="sub-list" style="position:absolute;left:16px;right:16px;top:108px;display:flex;flex-direction:column;gap:18px">{brand}{g1}{g2}{g3}{g4}{g5}</div>'

# 一级页滑到底：底栏胶囊顶在 y=853.33-20-62=771.33dp；底部留白使页脚底在约 735dp（距底栏顶 36dp 呼吸间距）
# 计算整列自然总高：108 + 72 + 18 + 84 + 18 + 188 + 18 + 188 + 18 + 136 + 18 + 116 = 982dp（含页脚）
# 往上滚 offset = 982 - 742 = 240dp → 列表顶在 108 - 240 = -132dp
me_scrolled_inner = f'<div style="position:absolute;left:16px;right:16px;top:{108-240}px;display:flex;flex-direction:column;gap:18px">{brand}{g1}{g2}{g3}{g4}{g5}</div>'
me_bottom = top_bar + top_scrim + me_scrolled_inner

# 瘦身后使用偏好（2 组）
sub_top = '''<div style="position:absolute;left:0;right:0;top:0;height:108px;z-index:10;background:linear-gradient(180deg,rgba(242,242,247,0.97) 80%,rgba(242,242,247,0))">
  <div style="margin-top:32px;height:56px;display:flex;align-items:center;justify-content:center;position:relative">
    <div style="position:absolute;left:16px;width:44px;height:44px;border-radius:22px;background:#F9FAFD;border:1px solid #C4D0E2;display:flex;align-items:center;justify-content:center">
      <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#10141F" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M14.5 5l-7 7 7 7"/></svg>
    </div><span style="font-size:17px;line-height:22px;font-weight:600">使用偏好</span>
  </div></div>'''
u1 = f'<div class="grp"><div class="gc">启动与比赛</div><div class="card26">{row("启动时打开", "首页", True)}{row("比赛页默认赛事", "全部赛事", False)}</div></div>'
u2 = f'''<div class="grp"><div class="gc">筛选与首页赛程</div><div class="card26">
  {sw_row("启动时自动应用球队筛选", True, True)}
  {sw_row("当天无赛程跳到最近比赛日", False, True)}
  {sw_row("首页显示关注球队赛程", True, False)}
</div><div class="sf">关闭自动应用后，已选球队仍保留，可在比赛页随时恢复筛选；「首页显示关注球队赛程」与比赛页筛选互不影响。</div></div>'''
usage_html = sub_top + f'<div style="position:absolute;left:16px;right:16px;top:108px;display:flex;flex-direction:column;gap:18px">{u1}{u2}</div>'

from PIL import Image
for fn, h in [
    ('新我的页_首屏_顺序定稿_1440x3200.png', me_first + rp.tabbar(4)),
    ('新我的页_滑到底_顺序定稿_1440x3200.png', me_bottom + rp.tabbar(4)),
    ('新使用偏好_两组_1440x3200.png', usage_html),
]:
    p = os.path.join(OUT, fn)
    render_phone(h, p, EXTRA_CSS)
    print(fn.encode('unicode_escape').decode(), Image.open(p).size)
