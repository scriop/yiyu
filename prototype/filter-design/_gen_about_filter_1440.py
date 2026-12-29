import sys, os
sys.path.insert(0, 'C:/3.Personal/huJrs/prototype')
from render_phone import render_phone, STATUS_BAR, HOME_BAR, tabbar

OUT = 'C:/3.Personal/huJrs/prototype/phone-1440'
BRAND_LOGO = 'file:///C:/3.Personal/huJrs/prototype/p12-design/assets/ic_brand_logo.png'

EXTRA_CSS = """
.sub-top { position: absolute; left: 0; right: 0; top: 0; height: 100px; z-index: 10; background: linear-gradient(180deg, rgba(242,242,247,0.96) 78%, rgba(242,242,247,0)); }
.sub-bar { margin-top: 24px; height: 56px; display: flex; align-items: center; justify-content: center; position: relative; padding: 0 16px; }
.sub-back { position: absolute; left: 16px; width: 44px; height: 44px; border-radius: 22px; background: #F9FAFD; border: 1px solid #C4D0E2; display: flex; align-items: center; justify-content: center; }
.sub-title { font-size: 17px; line-height: 22px; font-weight: 600; color: #10141F; }
.content { position: absolute; left: 16px; right: 16px; top: 100px; bottom: 0; overflow: hidden; display: flex; flex-direction: column; gap: 18px; }
.cap { font-size: 13px; line-height: 18px; font-weight: 600; color: #5A6069; height: 26px; display: flex; align-items: center; padding-left: 4px; }
.mrow { height: 52px; display: flex; align-items: center; padding: 0 16px; font-size: 17px; line-height: 22px; color: #10141F; }
.mrow .d { color: #5A6069; margin-right: 6px; }
.mrow .ch { color: #616975; font-size: 15px; margin-left: 4px; }
.hair { height: 0.5px; background: rgba(80,90,110,0.14); margin-left: 16px; }
.footer { font-size: 12px; line-height: 16px; color: #616975; padding: 8px 4px 0; }
.sw { width: 52px; height: 30px; border-radius: 15px; background: #E81313; position: relative; flex: none; }
.sw::after { content: ''; position: absolute; right: 2px; top: 2px; width: 26px; height: 26px; border-radius: 13px; background: #fff; box-shadow: 0 1px 3px rgba(0,0,0,0.15); }
.chk { font-size: 16px; color: #C11010; font-weight: 700; width: 20px; text-align: right; }
.up { width: 34px; text-align: center; color: #5A6069; font-size: 15px; }
"""

def sub_top(title):
    return f'<div class="sub-top"><div class="sub-bar"><div class="sub-back"><svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#10141F" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M14.5 5l-7 7 7 7"/></svg></div><span class="sub-title">{title}</span></div></div>'

def hair(): return '<div class="hair"></div>'

def mrow(title, detail='', last=False):
    d = f'<span class="d">{detail}</span>' if detail else ''
    return f'<div class="mrow"><span style="flex:1">{title}</span>{d}<span class="ch">›</span></div>' + ('' if last else hair())

brand_card = f'''<div class="glass-card26" style="padding:16px;display:flex;align-items:center;gap:12px">
  <img src="{BRAND_LOGO}" style="width:56px;height:56px;border-radius:13px;object-fit:contain">
  <div style="flex:1"><div style="font-size:20px;line-height:25px;font-weight:700">一域</div><div style="font-size:13px;line-height:18px;color:#5A6069;margin-top:3px">OneField · 不止于比赛</div></div>
  <div style="font-size:15px;color:#5A6069">v1.0.6</div>
</div>'''

filter_group = f'''<div><div class="cap">内容展示筛选</div><div class="glass-card26">
  {mrow('首页顶栏展示', '已自定义 · 5 项', False)}
  {mrow('数据页联赛展示', '6 个联赛', False)}
  {mrow('比赛列表联赛筛选', '全部联赛', True)}
</div><div class="footer">统一调整首页与数据页顶栏胶囊显示哪些内容，以及比赛列表默认展示的联赛。</div></div>'''

update_group = f'''<div><div class="cap">版本与更新</div><div class="glass-card26">
  <div class="mrow"><span style="flex:1">检查更新</span><span class="ch">›</span></div>
  {hair()}
  <div class="mrow"><span style="flex:1">自动检查更新</span><div class="sw"></div></div>
</div><div class="footer">安装包下载自 Gitee 发布仓库；检测与下载不读取账号 Cookie。</div></div>'''

legal_group = f'''<div><div class="cap">信息与条款</div><div class="glass-card26">
  {mrow('数据来源', '', False)}
  {mrow('用户协议', '', False)}
  {mrow('免责声明', '', False)}
  {mrow('隐私政策', '', False)}
  {mrow('开放源代码许可', '', True)}
</div></div>'''

about_html = sub_top('关于') + f'<div class="content">{brand_card}{filter_group}{update_group}{legal_group}</div>'

# 二级页：首页顶栏展示（勾选显隐 + ↑↓ 排序 + 默认启动频道区）
def opts_card(items):
    out = []
    for i, (lb, vis, is_def, can_u, can_d) in enumerate(items):
        ck_bg = '#E81313' if vis else 'transparent'
        ck_bd = '#E81313' if vis else 'rgba(97,105,117,0.6)'
        u_col = '#5A6069' if can_u else 'rgba(97,105,117,0.35)'
        d_col = '#5A6069' if can_d else 'rgba(97,105,117,0.35)'
        arr = f'<span class="up" style="color:{u_col}">↑</span><span class="up" style="color:{d_col}">↓</span>' if vis else '<span style="width:68px;display:inline-block"></span>'
        tag = '<span style="font-size:12px;color:#616975;margin-right:6px">默认</span>' if is_def else ''
        row = f'<div class="mrow" style="padding:0 12px"><span style="width:24px;height:24px;border-radius:12px;background:{ck_bg};border:1.5px solid {ck_bd};display:inline-flex;align-items:center;justify-content:center;color:#fff;font-size:13px;margin-right:10px">{"✓" if vis else ""}</span><span style="flex:1;color:{"#10141F" if vis else "#616975"}">{lb}</span>{tag}{arr}</div>'
        out.append(('' if i == 0 else hair()) + row)
    return '<div class="glass-card26">' + ''.join(out) + '</div>'

pref_list = opts_card([
    ('推荐', True, True, False, True),
    ('热帖', True, False, True, True),
    ('步行街', True, False, True, True),
    ('篮球', True, False, True, True),
    ('电竞', True, False, True, False),
    ('数码', False, False, False, False),
])
def_card = f'''<div><div class="cap">默认启动频道</div><div class="glass-card26">
  <div class="mrow"><span style="flex:1">推荐</span><span class="chk">✓</span></div>{hair()}
  <div class="mrow"><span style="flex:1">热帖</span></div>{hair()}
  <div class="mrow"><span style="flex:1">步行街</span></div>{hair()}
  <div class="mrow"><span style="flex:1">篮球</span></div>{hair()}
  <div class="mrow"><span style="flex:1">电竞</span></div>
</div><div class="footer">冷启动打开首页时默认选中此项；切换底栏再回首页保持当前浏览频道。</div></div>'''

home_pref_html = sub_top('首页顶栏展示') + f'''<div class="content" style="top:96px;gap:16px">
  <div><div class="cap">显示与顺序</div>{pref_list}<div class="footer">点击左侧圆圈显示或隐藏，至少保留 1 项；右侧箭头调整顶栏顺序。</div></div>
  {def_card}
</div>'''

# 把「我的 → 关于」入口路径标注? 纯界面图不加外部标注，保持原生截图质感
out1 = os.path.join(OUT, 'A_关于页加入内容展示筛选组_1440x3200.png')
out2 = os.path.join(OUT, 'B_二级页首页顶栏展示_1440x3200.png')
render_phone(about_html, out1, EXTRA_CSS)
render_phone(home_pref_html, out2, EXTRA_CSS)
from PIL import Image
for p in (out1, out2):
    print(os.path.basename(p), Image.open(p).size)
