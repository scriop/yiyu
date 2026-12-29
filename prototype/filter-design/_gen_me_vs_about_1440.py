import sys, os
sys.path.insert(0, 'C:/3.Personal/huJrs/prototype')
import render_phone as rp
from render_phone import render_phone

OUT = 'C:/3.Personal/huJrs/prototype/phone-1440'
BRAND_LOGO = 'file:///C:/3.Personal/huJrs/prototype/p12-design/assets/ic_brand_logo.png'

# 覆盖状态栏为用户截图样式：7:54 + 右侧 5G/电池、顶部居中挖孔点、真机状态栏高约 32dp
rp.STATUS_BAR = '''<div style="position:absolute;left:0;right:0;top:0;height:32px;padding:5px 24px 0 26px;display:flex;justify-content:space-between;align-items:center;font-size:14px;font-weight:600;color:#10141F;z-index:60">
  <div style="display:flex;align-items:center;gap:8px"><span style="font-size:15px;font-weight:500">7:54</span><span style="font-size:11px;color:#5A6069">↓</span></div>
  <div style="display:flex;align-items:center;gap:6px;font-size:12px;font-weight:500"><span>5G</span><span>▰</span><span style="width:18px;height:11px;border-radius:3px;background:#10141F;display:inline-block"></span></div>
</div>
<div style="position:absolute;top:5px;left:50%;transform:translateX(-50%);width:16px;height:16px;border-radius:8px;background:#000;z-index:61"></div>'''

EXTRA_CSS = """
/* 严格对齐 MeScreen/AboutScreen 真实源码尺寸 */
.gc { font-size: 13px; line-height: 18px; font-weight: 600; color: #5A6069; height: 26px; padding: 6px 4px 0; display: flex; align-items: flex-start; box-sizing: border-box; }
.grp { display: flex; flex-direction: column; }
.card26 { background: rgba(255,255,255,0.97); border: 0.5px solid #CFD8E4; border-radius: 26px; }
.mrow { height: 52px; display: flex; align-items: center; padding: 0 16px; font-size: 17px; line-height: 22px; font-weight: 400; color: #10141F; }
.mrow .dt { color: #5A6069; font-size: 17px; line-height: 22px; margin-right: 8px; white-space: nowrap; }
.mrow .cv { color: #616975; font-size: 15px; line-height: 16px; width: 16px; text-align: center; flex: none; margin-left: 0; }
.hl { height: 0.5px; background: #E8ECF1; margin-left: 16px; }
.sf { font-size: 12px; line-height: 16px; color: #616975; padding: 6px 4px 4px; }
.sub-list { position: absolute; left: 16px; right: 16px; top: 108px; display: flex; flex-direction: column; gap: 18px; }
.sw-track { width: 52px; height: 30px; border-radius: 15px; background: #E81313; position: relative; flex: none; }
.sw-thumb { position: absolute; right: 2px; top: 2px; width: 28px; height: 26px; border-radius: 13px; background: #fff; box-shadow: 0 1px 3px rgba(0,0,0,0.16); }
"""

CHEV = '<span class="cv"><svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#616975" stroke-width="2.2" stroke-linecap="round" stroke-linejoin="round"><path d="M9.5 5l7 7-7 7"/></svg></span>'

def row(title, detail='', div=False):
    d = f'<span class="dt">{detail}</span>' if detail else ''
    return f'<div class="mrow"><span style="flex:1">{title}</span>{d}{CHEV}</div>' + ('<div class="hl"></div>' if div else '')

# 底栏完全按 GlassBottomBar 62dp、bottom 20dp
# MeScreen 一级页（按用户截图复刻：我的收藏 Detail=未收藏，关注=未添加，外观=浅色玻璃，版本 v1.0.7-beta.14）
def me_page(about_rows):
    brand = f'''<div class="card26" style="padding:14px 16px;display:flex;align-items:center">
      <img src="{BRAND_LOGO}" style="width:44px;height:44px;border-radius:11px">
      <span style="width:12px"></span>
      <div style="flex:1;font-size:17px;line-height:22px;font-weight:600">一域</div>
      <div style="font-size:15px;line-height:20px;color:#5A6069">v1.0.7-beta.14</div>
    </div>'''
    g1 = f'<div class="grp"><div class="gc">浏览与收藏</div><div class="card26">{row("我的收藏", "未收藏", False)}</div></div>'
    g2 = f'<div class="grp"><div class="gc">比赛与赛程</div><div class="card26">{row("我的关注", "未添加", True)}{row("使用偏好", "", False)}</div></div>'
    g3 = f'<div class="grp"><div class="gc">外观</div><div class="card26">{row("外观与液态玻璃", "浅色玻璃", False)}</div></div>'
    g4 = f'''<div class="grp"><div class="gc">关于</div><div class="card26">{about_rows}</div>
      <div style="text-align:center;padding-top:14px;font-size:13px;line-height:18px;color:#616975">一域 · 不止于比赛</div></div>'''
    return f'<div class="topbar" style="position:absolute;top:32px;left:0;right:0;height:56px;padding:0 16px;margin:0"><span class="topbar-title">我的</span></div>' + \
           f'<div class="sub-list" style="top:108px">{brand}{g1}{g2}{g3}{g4}</div>'

# 方案 1：直接在用户截图「我的」页底部的「关于」组里加两行（共 3 行）
me_html = me_page(row('关于', '', True) + row('首页顶栏展示', '6 个频道', True) + row('联赛显示', '全部联赛', False))

# 方案 2：放进点「关于 ›」后的二级「关于」页（严格按 AboutScreen 源码复刻）
def sub_top():
    return f'''<div style="position:absolute;left:0;right:0;top:0;height:108px;z-index:10;background:linear-gradient(180deg,rgba(242,242,247,0.97) 80%,rgba(242,242,247,0))">
      <div style="margin-top:32px;height:56px;display:flex;align-items:center;justify-content:center;position:relative">
        <div style="position:absolute;left:16px;width:44px;height:44px;border-radius:22px;background:#F9FAFD;border:1px solid #C4D0E2;display:flex;align-items:center;justify-content:center">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#10141F" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M14.5 5l-7 7 7 7"/></svg>
        </div>
        <span style="font-size:17px;line-height:22px;font-weight:600">关于</span>
      </div></div>'''

brand_about = f'''<div class="card26" style="padding:16px;display:flex;align-items:center">
  <img src="{BRAND_LOGO}" style="width:56px;height:56px;border-radius:13px">
  <span style="width:12px"></span>
  <div style="flex:1"><div style="font-size:20px;line-height:25px;font-weight:700">一域</div><div style="font-size:13px;line-height:18px;color:#5A6069;margin-top:3px">OneField · 不止于比赛</div></div>
  <div style="font-size:15px;line-height:20px;color:#5A6069">v1.0.7-beta.14</div>
</div>'''
filter_about = f'<div class="grp"><div class="gc">内容展示筛选</div><div class="card26">{row("首页顶栏展示", "6 个频道", True)}{row("联赛显示", "全部联赛", False)}</div></div>'
update_about = f'''<div class="grp"><div class="gc">版本与更新</div><div class="card26">
  {row('检查更新', '', True)}
  <div class="mrow"><span style="flex:1">自动检查更新</span><div class="sw-track"><div class="sw-thumb"></div></div></div>
</div><div class="sf">安装包下载自 Gitee 发布仓库；检测与下载不读取账号 Cookie。</div></div>'''
legal_about = f'''<div class="grp"><div class="gc">信息与条款</div><div class="card26">
  {row('数据来源', '', True)}{row('用户协议', '', True)}{row('免责声明', '', True)}{row('隐私政策', '', True)}{row('开放源代码许可', '', False)}
</div><div class="sf">一域为非官方第三方客户端，与虎扑、ESPN 均无隶属、合作或背书关系。</div></div>'''

about_html = sub_top() + f'<div class="sub-list">{brand_about}{filter_about}{update_about}{legal_about}</div>'

p1 = os.path.join(OUT, '对比1_放在我的页关于组_1440x3200.png')
p2 = os.path.join(OUT, '对比2_放在关于二级页_1440x3200.png')
render_phone(me_html + rp.tabbar(4), p1, EXTRA_CSS)
render_phone(about_html, p2, EXTRA_CSS)
from PIL import Image
for p in (p1, p2): print(os.path.basename(p).encode('unicode_escape').decode(), Image.open(p).size)
