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
.sub-list { position: absolute; left: 16px; right: 16px; top: 108px; display: flex; flex-direction: column; gap: 18px; }
.seg { display: flex; background: rgba(118,118,128,0.13); border-radius: 14px; height: 36px; padding: 2px; }
.seg div { flex: 1; border-radius: 12px; display: flex; align-items: center; justify-content: center; font-size: 13px; font-weight: 500; color: #10141F; }
.seg div.on { background: #F9FAFD; color: #C11010; font-weight: 600; box-shadow: 0 1px 3px rgba(0,0,0,0.08); }
"""

CHEV = '<span style="color:#616975;width:16px;display:inline-flex;justify-content:center;flex:none;margin-left:0"><svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#616975" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M9.5 5l7 7-7 7"/></svg></span>'

def row(title, detail='', div=False):
    d = f'<span class="dt">{detail}</span>' if detail else ''
    return f'<div class="mrow"><span style="flex:1">{title}</span>{d}{CHEV}</div>' + ('<div class="hl"></div>' if div else '')

def sw_row(title, on, sub='', div=False):
    bg = '#E81313' if on else 'rgba(120,120,128,0.22)'
    pos = 'right:2px' if on else 'left:2px'
    sub_html = f'<div style="font-size:12px;line-height:16px;color:#616975;margin-top:2px">{sub}</div>' if sub else ''
    h = '68px' if sub else '52px'
    return f'<div class="mrow" style="height:{h}"><div style="flex:1">{title}{sub_html}</div><div style="width:52px;height:30px;border-radius:15px;background:{bg};position:relative;margin-left:8px"><div style="position:absolute;{pos};top:2px;width:26px;height:26px;border-radius:13px;background:#fff;box-shadow:0 1px 3px rgba(0,0,0,0.15)"></div></div></div>' + ('<div class="hl"></div>' if div else '')

brand = f'''<div class="card26" style="padding:14px 16px;display:flex;align-items:center">
  <img src="{BRAND_LOGO}" style="width:44px;height:44px;border-radius:11px">
  <span style="width:12px"></span>
  <div style="flex:1;font-size:17px;line-height:22px;font-weight:600">一域</div>
  <div style="font-size:15px;line-height:20px;color:#5A6069">v1.0.7-beta.14</div>
</div>'''

# 整理后一级页：浏览与收藏 / 比赛与赛程(我的关注、联赛显示、使用偏好) / 外观与展示(外观液态玻璃、首页顶栏展示) / 关于(关于)
me_g1 = f'<div class="grp"><div class="gc">浏览与收藏</div><div class="card26">{row("我的收藏", "未收藏", False)}</div></div>'
me_g2 = f'<div class="grp"><div class="gc">比赛与赛程</div><div class="card26">{row("我的关注", "未添加", True)}{row("联赛显示", "全部联赛", True)}{row("使用偏好", "", False)}</div></div>'
me_g3 = f'<div class="grp"><div class="gc">外观与展示</div><div class="card26">{row("外观与液态玻璃", "浅色玻璃", True)}{row("首页顶栏展示", "6 个频道", False)}</div></div>'
me_g4 = f'''<div class="grp"><div class="gc">关于</div><div class="card26">{row("关于", "", False)}</div>
  <div style="text-align:center;padding-top:14px;font-size:13px;line-height:18px;color:#616975">一域 · 不止于比赛</div></div>'''

me_html = f'<div class="topbar" style="position:absolute;top:32px;left:0;right:0;height:56px;padding:0 16px;margin:0;z-index:10;background:linear-gradient(180deg,#F2F2F7 80%,rgba(242,242,247,0))"><span class="topbar-title">我的</span></div>' + \
          f'<div class="sub-list" style="top:108px">{brand}{me_g1}{me_g2}{me_g3}{me_g4}</div>'

# 瘦身后使用偏好二级页（移除首页内容组与重复的管理我的关注行）
def sub_top(title):
    return f'''<div style="position:absolute;left:0;right:0;top:0;height:108px;z-index:10;background:linear-gradient(180deg,rgba(242,242,247,0.97) 80%,rgba(242,242,247,0))">
      <div style="margin-top:32px;height:56px;display:flex;align-items:center;justify-content:center;position:relative">
        <div style="position:absolute;left:16px;width:44px;height:44px;border-radius:22px;background:#F9FAFD;border:1px solid #C4D0E2;display:flex;align-items:center;justify-content:center">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#10141F" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M14.5 5l-7 7 7 7"/></svg>
        </div>
        <span style="font-size:17px;line-height:22px;font-weight:600">{title}</span>
      </div></div>'''

u1 = f'''<div class="grp"><div class="gc">启动与比赛</div><div class="card26">{row("启动时打开", "首页", True)}{row("比赛页默认赛事", "全部赛事", False)}</div></div>'''
u2 = f'''<div class="grp"><div class="gc">比赛筛选</div><div class="card26">{sw_row("启动时自动应用球队筛选", True, '', True)}{sw_row("当天无赛程跳到最近比赛日", False, '', False)}</div><div class="sf">关闭自动应用后，已选球队仍保留，可在比赛页随时恢复筛选。</div></div>'''
u3 = f'''<div class="grp"><div class="gc">默认提前提醒时间</div><div class="card26" style="padding:10px 12px"><div class="seg"><div class="on">15 分钟</div><div>30 分钟</div><div>1 小时</div></div></div></div>'''
u4 = f'''<div class="grp"><div class="gc">通知与提醒</div><div class="card26">
  {row("本地通知权限", "未开启", True)}
  {row("已设开赛提醒", "0 场", True)}
  {sw_row("首页显示关注球队赛程", True, "在首页顶部展示已关注球队的相关赛程", False)}
</div><div class="sf">本机定时通知不使用推送服务器；若系统限制后台运行可能影响准时送达。</div></div>'''

usage_html = sub_top('使用偏好') + f'<div class="sub-list">{u1}{u2}{u3}{u4}</div>'

from PIL import Image
for fn, h in [('我的页重新分类方案_1440x3200.png', me_html + rp.tabbar(4)), ('使用偏好瘦身后_1440x3200.png', usage_html)]:
    p = os.path.join(OUT, fn)
    render_phone(h, p, EXTRA_CSS)
    print(fn.encode('unicode_escape').decode(), Image.open(p).size)
