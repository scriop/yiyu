import os, sys
sys.path.insert(0, r"C:/3.Personal/huJrs/.kimi-code/skills/yiyu-design-render/scripts")
from render_phone import render_phone

OUT = r"C:/3.Personal/huJrs/prototype/nba-standings-design"
EXTRA = ".bottom-scrim{display:none;}"

def cap(text, pad=12, font=13):
    return f'<div style="align-self:flex-start;display:inline-flex;align-items:center;height:36px;border-radius:18px;background:#F9FAFD;border:1px solid #C4D0E2;padding:0 {pad}px;box-sizing:border-box;"><span style="font-size:{font}px;font-weight:600;color:#10141F;font-variant-numeric:tabular-nums;white-space:nowrap;">{text}</span><span style="font-size:10px;color:#5A6069;margin-left:4px;">▾</span></div>'

def menu_old(w, label):
    return f'''<div style="width:{w}px;flex:none;background:#FFFFFF;border:1px solid #C4D0E2;border-radius:20px;box-shadow:0 4px 14px rgba(16,24,40,0.08);padding:6px;box-sizing:border-box;">
      <div style="height:36px;border-radius:12px;background:rgba(118,118,128,0.10);display:flex;align-items:center;padding:0 10px;"><div style="width:22px;color:#C11010;font-weight:700;font-size:13px;">✓</div><span style="font-size:14px;color:#C11010;font-weight:600;">{label}</span></div>
    </div>'''

def menu_new(w, label):
    return f'''<div style="width:{w}px;flex:none;background:#FFFFFF;border:0.5px solid #D0D8E4;border-radius:32px;box-shadow:0 4px 14px rgba(16,24,40,0.10);padding:8px;box-sizing:border-box;">
      <div style="height:38px;display:flex;align-items:center;gap:6px;padding:0 2px;"><div style="width:14px;display:flex;justify-content:center;"><svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="#10141F" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"><path d="m5 12 5 5 9-10"/></svg></div><span style="font-size:14px;color:#10141F;font-weight:500;">{label}</span></div>
    </div>'''

def row_compare(bad_label, good_label, cap_old, cap_new, m_old, m_new):
    return f'''
    <div style="margin-top:10px;">
      <div style="display:flex;align-items:center;gap:12px;">
        {m_old}
        <div style="display:flex;flex-direction:column;gap:4px;">
          <span style="font-size:11px;color:#D93025;font-weight:600;">现状 · {bad_label}</span>
          {cap_old}
        </div>
      </div>
      <div style="display:flex;align-items:center;gap:12px;margin-top:8px;">
        {m_new}
        <div style="display:flex;flex-direction:column;gap:4px;">
          <span style="font-size:11px;color:#178A4C;font-weight:600;">收窄 · {good_label}</span>
          {cap_new}
        </div>
      </div>
    </div>'''

top = '''
<div style="position:absolute;left:0;right:0;top:24px;height:52px;display:flex;align-items:center;justify-content:center;">
  <span style="font-size:17px;font-weight:600;">下拉收窄 + iOS 27 标准菜单选中样式</span>
</div>'''

c1 = f'''<div class="glass-card26" style="padding:12px 14px;">
  <div style="font-size:14.5px;font-weight:600;">1. 赛季下拉 ExtSeasonDropdown（5 处共用）</div>
  {row_compare("弹层 196dp / 胶囊 9 字", "弹层 116dp / 胶囊 7 字", cap("2026-2027", 12), cap("2026-27", 10), menu_old(196, "2026-2027"), menu_new(116, "2026-27"))}
</div>'''
c2 = f'''<div class="glass-card26" style="padding:12px 14px;margin-top:10px;">
  <div style="font-size:14.5px;font-weight:600;">2. 常规赛 / 季后赛下拉 StageLabelDropdown</div>
  {row_compare("弹层 160dp", "弹层 108dp", cap("常规赛", 12), cap("常规赛", 10), menu_old(160, "常规赛"), menu_new(108, "常规赛"))}
</div>'''
c3 = f'''<div class="glass-card26" style="padding:12px 14px;margin-top:10px;">
  <div style="font-size:14.5px;font-weight:600;">3. 球员生涯 / 赛季下拉 PlayerDetailScreen</div>
  {row_compare("弹层 216dp", "弹层 124dp", cap("生涯", 10), cap("生涯", 10), menu_old(216, "生涯"), menu_new(124, "生涯"))}
</div>'''
note = '<div style="font-size:11px;color:#5A6069;margin-top:8px;padding:0 4px;line-height:16px;">注：菜单仅示意 1 行（实机行高 42dp、超高内部滚动）。新弹层按 iOS 27 标准：仅深色勾 + 主色文字、无常驻灰底与红字，按下才出瞬时反馈。</div>'
html = top + f'<div style="position:absolute;left:16px;right:16px;top:82px;">{c1}{c2}{c3}{note}</div>'
render_phone(html, os.path.join(OUT, "07_三类下拉收窄前后对比_1440x3200.png"), EXTRA)
print("compare v3 done")
