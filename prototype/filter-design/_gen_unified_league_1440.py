import sys, os
sys.path.insert(0, 'C:/3.Personal/huJrs/prototype')
from render_phone import render_phone

OUT = 'C:/3.Personal/huJrs/prototype/phone-1440'
BRAND_LOGO = 'file:///C:/3.Personal/huJrs/prototype/p12-design/assets/ic_brand_logo.png'

EXTRA_CSS = """
.sub-top { position: absolute; left: 0; right: 0; top: 0; height: 100px; z-index: 10; background: linear-gradient(180deg, rgba(242,242,247,0.96) 78%, rgba(242,242,247,0)); }
.sub-bar { margin-top: 24px; height: 56px; display: flex; align-items: center; justify-content: center; position: relative; padding: 0 16px; }
.sub-back { position: absolute; left: 16px; width: 44px; height: 44px; border-radius: 22px; background: #F9FAFD; border: 1px solid #C4D0E2; display: flex; align-items: center; justify-content: center; }
.sub-title { font-size: 17px; line-height: 22px; font-weight: 600; color: #10141F; }
.content { position: absolute; left: 16px; right: 16px; top: 100px; bottom: 0; display: flex; flex-direction: column; gap: 16px; }
.cap { font-size: 13px; line-height: 18px; font-weight: 600; color: #5A6069; height: 24px; display: flex; align-items: center; padding-left: 4px; }
.mrow { height: 50px; display: flex; align-items: center; padding: 0 16px; font-size: 16px; line-height: 22px; color: #10141F; }
.mrow .d { color: #5A6069; margin-right: 4px; font-size: 15px; }
.mrow .ch { color: #616975; font-size: 15px; margin-left: 4px; }
.hair { height: 0.5px; background: rgba(80,90,110,0.14); margin-left: 16px; }
.footer { font-size: 12px; line-height: 16px; color: #616975; padding: 6px 4px 0; }
.sw { width: 52px; height: 30px; border-radius: 15px; position: relative; flex: none; }

.ck { width: 24px; height: 24px; border-radius: 12px; display: inline-flex; align-items: center; justify-content: center; color: #fff; font-size: 13px; margin-right: 10px; flex: none; }
.up { width: 32px; text-align: center; font-size: 15px; }
.red-check { font-size: 16px; color: #C11010; font-weight: 700; }
.sheet { position: absolute; left: 8px; right: 8px; bottom: 8px; z-index: 40; background: #F7F8FB; border-radius: 34px; padding: 10px 14px 14px; border: 0.5px solid #D6DDE8; box-shadow: 0 -10px 32px rgba(15,23,42,0.16); }
.scrim-dim { position: absolute; inset: 0; background: rgba(15,20,30,0.23); z-index: 30; }
"""

def sub_top(title, right=''):
    r = f'<span style="position:absolute;right:16px;height:44px;display:flex;align-items:center;color:#C11010;font-size:15px;font-weight:600">{right}</span>' if right else ''
    return f'<div class="sub-top"><div class="sub-bar"><div class="sub-back"><svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#10141F" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M14.5 5l-7 7 7 7"/></svg></div><span class="sub-title">{title}</span>{r}</div></div>'

def hair(): return '<div class="hair"></div>'

def mrow(title, detail='', last=False, title_size=16):
    d = f'<span class="d">{detail}</span>' if detail else ''
    return f'<div class="mrow" style="font-size:{title_size}px"><span style="flex:1">{title}</span>{d}<span class="ch">›</span></div>' + ('' if last else hair())

def sw(on):
    bg = '#E81313' if on else 'rgba(120,120,128,0.22)'
    pos = 'right:2px' if on else 'left:2px'
    return f'<div class="sw" style="background:{bg}"><span style="position:absolute;{pos};top:2px;width:26px;height:26px;border-radius:13px;background:#fff;box-shadow:0 1px 3px rgba(0,0,0,0.15)"></span></div>'

brand_card = f'''<div class="glass-card26" style="padding:14px 16px;display:flex;align-items:center;gap:12px">
  <img src="{BRAND_LOGO}" style="width:52px;height:52px;border-radius:12px;object-fit:contain">
  <div style="flex:1"><div style="font-size:20px;line-height:25px;font-weight:700">一域</div><div style="font-size:13px;line-height:18px;color:#5A6069;margin-top:3px">OneField · 不止于比赛</div></div>
  <div style="font-size:15px;color:#5A6069">v1.0.6</div>
</div>'''

filter_group_2 = f'''<div><div class="cap">内容展示筛选</div><div class="glass-card26">
  {mrow('首页顶栏展示', '6 个频道', False, 17)}
  {mrow('联赛显示', '全部联赛', True, 17)}
</div></div>'''

update_group = f'''<div><div class="cap">版本与更新</div><div class="glass-card26">
  <div class="mrow"><span style="flex:1">检查更新</span><span class="ch">›</span></div>
  {hair()}
  <div class="mrow"><span style="flex:1">自动检查更新</span>{sw(True)}</div>
</div><div class="footer">安装包下载自 Gitee 发布仓库；检测与下载不读取账号 Cookie。</div></div>'''

legal_group = f'''<div><div class="cap">信息与条款</div><div class="glass-card26">
  {mrow('数据来源', '', False, 17)}
  {mrow('用户协议', '', False, 17)}
  {mrow('免责声明', '', False, 17)}
  {mrow('隐私政策', '', False, 17)}
  {mrow('开放源代码许可', '', True, 17)}
</div></div>'''

about_html = sub_top('关于') + f'<div class="content" style="top:98px;gap:18px">{brand_card}{filter_group_2}{update_group}{legal_group}</div>'

# 联赛显示二级页（演示勾选：NBA、英超、德甲、欧冠开；西甲、意甲关；默认启动英超）
l_rows = [
    ('NBA', True, False, False, True),
    ('英超', True, True, True, True),
    ('德甲', True, False, True, True),
    ('欧冠', True, False, True, True),
    ('西甲', False, False, False, False),
    ('意甲', False, False, False, False),
]
l_html_rows = []
for i, (lb, vis, dft, u, d) in enumerate(l_rows):
    if i: l_html_rows.append(hair())
    ck_bg = '#E81313' if vis else '#FFFFFF'
    ck_bd = '#E81313' if vis else '#616975'
    arr = (f'<span class="up" style="color:{"#5A6069" if u else "#C4CAD3"}">↑</span><span class="up" style="color:{"#5A6069" if d else "#C4CAD3"}">↓</span>' if vis else '<span style="width:64px"></span>')
    tag = '<span style="font-size:12px;color:#616975;margin-right:6px">默认</span>' if dft else ''
    l_html_rows.append(f'<div class="mrow" style="padding:0 12px"><span class="ck" style="background:{ck_bg};border:1.5px solid {ck_bd}">{"✓" if vis else ""}</span><span style="flex:1;color:{"#10141F" if vis else "#616975"}">{lb}</span>{tag}{arr}</div>')

def_group = f'''<div><div class="cap">数据页默认联赛</div><div class="glass-card26">
  <div class="mrow"><span style="flex:1">启动数据页时选中</span><span class="d">英超</span><span class="ch">›</span></div>
</div><div class="footer">切底栏再回数据页保持当前浏览联赛；冷启动进入数据页选中此项。</div></div>'''

other_group = f'''<div><div class="cap">比赛页其它赛事显示</div><div class="glass-card26">
  <div class="mrow"><span style="flex:1">CBA 比赛</span>{sw(True)}</div>
  {hair()}
  <div class="mrow"><span style="flex:1">其它赛事</span>{sw(False)}</div>
</div><div class="footer">其它赛事指电竞、中超等未单独列出的联赛；两项只作用于比赛列表。</div></div>'''

league_set_content = f'<div class="content" style="top:96px;gap:12px"><div><div class="cap">联赛显示（顶栏与比赛列表同步）</div><div class="glass-card26">{"".join(l_html_rows)}</div><div class="footer">上方勾选同时作用于数据页顶栏胶囊和比赛列表；至少保留 1 个联赛。</div></div>{def_group}{other_group}</div>'

# 面板态（复用 2 的背景 + 默认联赛单选面板）
base_content = league_set_content
sheet_overlay = f'''<div class="scrim-dim"></div>
<div class="sheet">
  <div class="grab" style="width:36px;height:5px;border-radius:3px;background:#C7CDD6;margin:0 auto 8px"></div>
  <div style="text-align:center;font-size:17px;font-weight:600">默认启动联赛</div>
  <div style="text-align:center;font-size:12px;color:#5A6069;margin:3px 0 10px">仅列出当前已勾选的联赛</div>
  <div class="glass-card26">
    <div class="mrow"><span style="flex:1">NBA</span></div>{hair()}
    <div class="mrow"><span style="flex:1;color:#C11010;font-weight:600">英超</span><span class="red-check">✓</span></div>{hair()}
    <div class="mrow"><span style="flex:1">德甲</span></div>{hair()}
    <div class="mrow"><span style="flex:1">欧冠</span></div>
  </div>
  <div class="btn-row" style="margin-top:10px"><div style="flex:1;height:46px;border-radius:23px;background:#F9FAFD;border:1px solid #C4D0E2;color:#C11010;font-weight:600;display:flex;align-items:center;justify-content:center;font-size:15px">取消</div></div>
</div>'''

files = [
    ('A_关于页两行内容筛选_1440x3200.png', about_html),
    ('B_联赛显示二级页_1440x3200.png', sub_top('联赛显示', '恢复默认') + league_set_content),
    ('C_联赛显示默认联赛面板_1440x3200.png', sub_top('联赛显示', '恢复默认') + base_content + sheet_overlay),
]
from PIL import Image
for fn, h in files:
    p = os.path.join(OUT, fn)
    render_phone(h, p, EXTRA_CSS)
    print(fn, Image.open(p).size)
