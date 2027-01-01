import os, sys
sys.path.insert(0, r"C:/3.Personal/huJrs/.kimi-code/skills/yiyu-design-render/scripts")
from render_phone import render_phone

OUT = r"C:/3.Personal/huJrs/prototype/nba-standings-design"

AVATAR_SVG = '''<svg width="{w}" height="{h}" viewBox="0 0 96 96" style="display:block;">
  <rect width="96" height="96" fill="#E8EEF5"/>
  <circle cx="48" cy="36" r="17" fill="#8E9BAE"/>
  <path d="M15,96 C15,73 28,61 48,61 C68,61 81,73 81,96 Z" fill="#8E9BAE"/>
  <path d="M39,61 L48,72 L57,61 L52.5,61 L48,66.5 L43.5,61 Z" fill="#E8EEF5"/>
</svg>'''

def av(w, h, radius, clip_circle=False):
    return f'<div style="width:{w}px;height:{h}px;border-radius:{radius}px;overflow:hidden;flex:none;">{AVATAR_SVG.format(w=w, h=h)}</div>'

def photo(path, w, h, radius):
    return f'<div style="width:{w}px;height:{h}px;border-radius:{radius}px;overflow:hidden;background:#EEF1F6;flex:none;"><img src="{path}" style="width:100%;height:100%;object-fit:cover;object-position:top center;display:block;"/></div>'

def gray_box(w, h, radius):
    return f'<div style="width:{w}px;height:{h}px;border-radius:{radius}px;background:rgba(118,118,128,0.14);flex:none;"></div>'

ARROW = '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#8E949E" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 12h15m-6-6 6 6-6 6"/></svg>'

top = '''
<div style="position:absolute;left:0;right:0;top:24px;height:56px;display:flex;align-items:center;justify-content:center;">
  <div style="position:absolute;left:16px;width:44px;height:44px;border-radius:22px;background:#F9FAFD;border:1px solid #C4D0E2;display:flex;align-items:center;justify-content:center;">
    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#10141F" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="m14 6-6 6 6 6"/></svg>
  </div>
  <span style="font-size:17px;font-weight:600;">默认头像与头像加载统一</span>
</div>'''

# Card 1: avatar showcase
card1 = f'''
<div class="glass-card26" style="padding:16px;">
  <div style="font-size:16px;font-weight:600;margin-bottom:12px;">默认头像样式</div>
  <div style="display:flex;align-items:flex-end;gap:18px;">
    <div style="display:flex;flex-direction:column;align-items:center;gap:6px;">{av(76,76,22)}<span style="font-size:11px;color:#7A808B;">详情 72dp</span></div>
    <div style="display:flex;flex-direction:column;align-items:center;gap:6px;">{av(56,56,14)}<span style="font-size:11px;color:#7A808B;">圆角款</span></div>
    <div style="display:flex;flex-direction:column;align-items:center;gap:6px;">{av(44,44,12)}<span style="font-size:11px;color:#7A808B;">阵容 44dp</span></div>
    <div style="display:flex;flex-direction:column;align-items:center;gap:6px;">
      <div style="width:44px;height:44px;border-radius:22px;background:#20232D;display:flex;align-items:center;justify-content:center;">{av(28,28,14)}</div>
      <span style="font-size:11px;color:#7A808B;">小尺寸深色底</span>
    </div>
  </div>
  <div style="font-size:11.5px;color:#7A808B;margin-top:12px;">自带浅灰蓝底 #E8EEF5 + 灰蓝运动剪影 #8E9BAE，圆形容器与圆角方形容器都能完整铺满，不镂空、不拉伸。</div>
</div>'''

# Card 2: Cavs real roster sample
def roster_row(img_html, name, sub, badge=None):
    b = f'<span style="font-size:10.5px;color:#C11010;background:rgba(193,16,16,0.08);border-radius:6px;padding:2px 6px;flex:none;">{badge}</span>' if badge else ''
    return f'''
    <div style="height:56px;display:flex;align-items:center;border-top:0.5px solid rgba(16,20,31,0.07);">
      {img_html}
      <div style="margin-left:10px;flex:1;min-width:0;">
        <div style="font-size:14px;font-weight:600;color:#10141F;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">{name}</div>
        <div style="font-size:11.5px;color:#5A6069;margin-top:2px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">{sub}</div>
      </div>
      {b}
    </div>'''

card2 = f'''
<div class="glass-card26" style="padding:14px 16px 8px;margin-top:12px;">
  <div style="font-size:16px;font-weight:600;">球队阵容示例（骑士真实数据）</div>
  {roster_row(photo("assets/cav_3992.png", 40, 40, 12), "詹姆斯·哈登", "#1 · 控球后卫")}
  {roster_row(photo("assets/cav_4066328.png", 40, 40, 12), "贾勒特·阿伦", "#31 · 中锋")}
  {roster_row(av(40, 40, 12), "哈利法·迪奥普", "#18 · ESPN 未收录官方照片", "默认头像兜底")}
</div>'''

# Card 3: before vs after two cases
case_a = f'''
<div style="display:flex;align-items:center;padding:10px 0;border-top:0.5px solid rgba(16,20,31,0.07);">
  <div style="flex:1;min-width:0;">
    <div style="font-size:13.5px;font-weight:600;color:#10141F;">多诺万·米切尔</div>
    <div style="font-size:11px;color:#7A808B;margin-top:2px;">URL 为空时回退拼 full/id.png</div>
  </div>
  {gray_box(40,40,12)}
  <div style="width:24px;display:flex;justify-content:center;">{ARROW}</div>
  {photo("assets/cav_3908809.png", 40, 40, 12)}
</div>'''
case_b = f'''
<div style="display:flex;align-items:center;padding:10px 0;border-top:0.5px solid rgba(16,20,31,0.07);">
  <div style="flex:1;min-width:0;">
    <div style="font-size:13.5px;font-weight:600;color:#10141F;">哈利法·迪奥普（#18）</div>
    <div style="font-size:11px;color:#7A808B;margin-top:2px;">拼出的 full/id.png 实测 404</div>
  </div>
  {gray_box(40,40,12)}
  <div style="width:24px;display:flex;justify-content:center;">{ARROW}</div>
  {av(40,40,12)}
</div>'''
card3 = f'''
<div class="glass-card26" style="padding:14px 16px 12px;margin-top:12px;">
  <div style="display:flex;align-items:center;justify-content:space-between;margin-bottom:8px;">
    <span style="font-size:16px;font-weight:600;">修复前 → 修复后</span>
    <span style="font-size:11px;color:#7A808B;">左灰框为原空白表现</span>
  </div>
  {case_a}
  {case_b}
  <div style="font-size:11px;color:#5A6069;line-height:17px;margin-top:6px;">统一头像 URL 规则与 Coils 缓存 key；所有球员头像 AsyncImage 补 placeholder / error / fallback 三态默认图。</div>
</div>'''.replace("Coils", "Coil")

html = top + f'<div style="position:absolute;left:16px;right:16px;top:96px;">{card1}{card2}{card3}</div>'
extra = ".bottom-scrim{display:none;}"
render_phone(html, os.path.join(OUT, "06_球员默认头像与修复对比_1440x3200.png"), extra)
print("avatar sheet done")
