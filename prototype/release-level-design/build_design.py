# -*- coding: utf-8 -*-
import os, sys

sys.path.insert(0, r"C:/3.Personal/huJrs/.kimi-code/skills/yiyu-design-render/scripts")
from render_phone import render_phone

OUT = r"C:/3.Personal/huJrs/prototype/release-level-design"
os.makedirs(OUT, exist_ok=True)

EXTRA_CSS = """
.sub-top { position:absolute; left:0; right:0; top:24px; height:56px; padding:0 16px; display:flex; align-items:center; z-index:30; }
.sub-top .st-title { position:absolute; left:96px; right:96px; text-align:center; font-size:17px; line-height:22px; font-weight:600; color:#10141F; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.back-btn { position:absolute; left:16px; top:6px; width:44px; height:44px; border-radius:22px; background:#F9FAFD; border:1px solid #C4D0E2; display:flex; align-items:center; justify-content:center; font-size:20px; color:#10141F; font-weight:400; }
.bottom-scrim { z-index:5; }
"""

def back_svg():
    return '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#10141F" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M15 4.5 7.5 12l7.5 7.5"/></svg>'

def bg_page():
    # 模拟底层「比赛」页面卡片轮廓（在遮罩下方）
    cards = []
    for i in range(4):
        top = 156 + i * 142
        cards.append(f'<div class="glass-card" style="position:absolute;left:16px;right:16px;top:{top}px;height:126px;border-radius:20px;padding:14px 16px;">'
                     f'<div style="height:14px;width:90px;border-radius:7px;background:rgba(118,118,128,0.14);"></div>'
                     f'<div style="display:flex;justify-content:space-between;margin-top:18px;"><div style="width:60px;height:26px;border-radius:13px;background:rgba(118,118,128,0.14);"></div><div style="width:44px;height:22px;border-radius:6px;background:rgba(118,118,128,0.10);"></div><div style="width:60px;height:26px;border-radius:13px;background:rgba(118,118,128,0.14);"></div></div>'
                     f'<div style="margin:16px auto 0;width:120px;height:10px;border-radius:5px;background:rgba(118,118,128,0.12);"></div>'
                     f'</div>')
    return (f'<div style="position:absolute;left:16px;top:34px;font-size:24px;font-weight:700;color:#10141F;">比赛</div>'
            f'<div style="position:absolute;left:16px;right:16px;top:84px;height:44px;border-radius:22px;background:rgba(118,118,128,0.12);"></div>'
            + "".join(cards))

# ============================================================
# 01 更新弹窗：重大更新态（MAJOR）
# ============================================================
notes_lines = [
    ("新增", True), ("· 上线「交易模拟」，自动同步薪资与选秀台账", False), ("· 内置 CBA 三档匹配、硬帽与禁聚合规则校验", False),
    ("优化", True), ("· 完善「关于 → 数据来源」全量来源说明", False),
    ("修复", True), ("· 修复部分球员基础/进阶数据空态问题", False),
]
notes_html = "".join(
    f'<div style="font-size:13px;line-height:20px;font-weight:{"600" if is_h else "400"};color:{"#10141F" if is_h else "#10141F"};margin-top:{0 if i==0 else (8 if is_h else 2)}px;">{t}</div>'
    for i, (t, is_h) in enumerate(notes_lines)
)

s1 = bg_page() + f'''
<div style="position:absolute;left:0;right:0;top:0;bottom:0;background:rgba(41,41,58,0.23);z-index:20;"></div>
<div style="position:absolute;left:42px;width:300px;top:142px;border-radius:34px;background:rgba(255,255,255,0.98);border:0.5px solid #CFD8E4;z-index:30;padding:14px;box-sizing:border-box;">
  <div style="padding:0 8px;">
    <div style="padding-top:8px;font-size:17px;line-height:22px;font-weight:600;color:#10141F;">发现新版本 v1.2.0</div>
    <div style="margin-top:8px;display:inline-flex;height:24px;padding:0 9px;border-radius:12px;background:#E81313;color:#FFFFFF;font-size:11px;line-height:24px;font-weight:600;letter-spacing:0;">重大更新 · 强烈建议升级</div>
    <div style="margin-top:8px;font-size:14px;line-height:20px;font-weight:600;color:#10141F;">交易模拟上线，支持 CBA 规则硬帽与选秀资产校验</div>
    <div style="margin-top:6px;font-size:13px;line-height:18px;color:#5A6069;">当前版本 v1.1.2</div>
    <div style="margin-top:10px;max-height:232px;overflow:hidden;position:relative;">
      {notes_html}
      <div style="position:absolute;left:0;right:0;bottom:0;height:30px;background:linear-gradient(180deg, rgba(255,255,255,0), rgba(255,255,255,0.96));"></div>
    </div>
    <div style="margin-top:14px;display:flex;gap:8px;padding-bottom:8px;">
      <div style="flex:1;height:44px;border-radius:22px;background:rgba(17,24,40,0.08);color:#10141F;font-size:15px;font-weight:500;display:flex;align-items:center;justify-content:center;">忽略此版本</div>
      <div style="flex:1;height:44px;border-radius:22px;background:#E81313;color:#FFFFFF;font-size:15px;font-weight:600;display:flex;align-items:center;justify-content:center;">去下载</div>
    </div>
  </div>
</div>
'''
render_phone(s1, os.path.join(OUT, "01_更新弹窗重大更新态_1440x3200.png"), EXTRA_CSS + "\n.bottom-scrim{display:none;}")

# ============================================================
# 02 版本日志页：三档建议程度胶囊 + 一句话亮点视觉层级
# ============================================================
def log_card(ver, date, level_kind, level_label, headline, bullets):
    if level_kind == "major":
        pill = '<div style="height:21px;padding:0 8px;border-radius:11px;background:#E81313;color:#FFFFFF;font-size:11px;font-weight:600;display:inline-flex;align-items:center;flex:none;">重大更新 · 强烈建议</div>'
    elif level_kind == "rec":
        pill = '<div style="height:21px;padding:0 8px;border-radius:11px;background:#F9FAFD;border:1px solid #C4D0E2;color:#C11010;font-size:11px;font-weight:600;display:inline-flex;align-items:center;flex:none;">建议更新</div>'
    else:
        pill = '<div style="height:21px;padding:0 8px;border-radius:11px;background:rgba(118,118,128,0.10);color:#616975;font-size:11px;font-weight:500;display:inline-flex;align-items:center;flex:none;">常规维护 · 按需更新</div>'
    hl = f'<div style="margin-top:7px;font-size:13px;line-height:18px;font-weight:600;color:#10141F;">{headline}</div>' if headline else ''
    items = "".join(f'<div style="font-size:12px;line-height:19px;color:#5A6069;margin-top:3px;">· {b}</div>' for b in bullets)
    return f'''
    <div class="glass-card" style="border-radius:20px;padding:13px 14px;">
      <div style="display:flex;justify-content:space-between;align-items:center;">
        <span style="font-size:16px;line-height:22px;font-weight:600;color:#C11010;">v{ver}</span>
        <span style="font-size:12px;color:#616975;">{date}</span>
      </div>
      <div style="margin-top:7px;display:flex;align-items:center;gap:6px;flex-wrap:wrap;">
        {pill}
      </div>
      {hl}
      <div style="margin-top:7px;">{items}</div>
    </div>'''

s2 = f'''
<div class="sub-top"><div class="back-btn">{back_svg()}</div><div class="st-title">当前版本日志</div></div>
<div style="position:absolute;left:16px;right:16px;top:86px;height:38px;background:rgba(118,118,128,0.12);border-radius:19px;padding:3px;display:flex;box-sizing:border-box;">
  <div style="flex:1;border-radius:16px;color:#5A6069;font-size:13px;display:flex;align-items:center;justify-content:center;">当前版本</div>
  <div style="flex:1;border-radius:16px;background:#F9FAFD;color:#C11010;font-size:13px;font-weight:600;display:flex;align-items:center;justify-content:center;border:0.5px solid #D5DCE6;box-shadow:0 1px 3px rgba(0,0,0,0.06);">全部历史版本</div>
</div>
<div style="position:absolute;left:16px;right:16px;top:134px;display:flex;flex-direction:column;gap:10px;">
  {log_card("1.2.0", "2027-01-05", "major", "", "交易模拟与 CBA 规则引擎上线", ["新增交易模拟、薪资与选秀资产台账同步", "新增重大更新提示与更新程度分级"])}
  {log_card("1.1.2", "2027-01-01", "rec", "", "外号直达与本地备份恢复", ["新增球员外号搜索、本地备份与恢复、桌面快捷方式"])}
  {log_card("1.1.1", "2026-12-31", "minor", "", "界面细节与小问题修正", ["微调赛季下拉宽度与菜单选中样式"])}
</div>
'''
render_phone(s2, os.path.join(OUT, "02_版本日志三档建议程度展示_1440x3200.png"), EXTRA_CSS + "\n.bottom-scrim{display:none;}")
print("RELEASE LEVEL 2 IMAGES RENDERED")
