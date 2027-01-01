import os, sys, shutil

sys.path.insert(0, r"C:/3.Personal/huJrs/.kimi-code/skills/yiyu-design-render/scripts")
from render_phone import render_phone

OUT = r"C:/3.Personal/huJrs/prototype/iter2-design"
A = os.path.join(OUT, "assets")
DONOR = r"C:/3.Personal/huJrs/app/src/main/res/drawable-nodpi"

EXTRA_CSS = """
.bottom-scrim { z-index:5; }
.sub-top { position:absolute; left:0; right:0; top:24px; height:56px; padding:0 16px; display:flex; align-items:center; justify-content:space-between; z-index:30; background:linear-gradient(180deg, rgba(242,242,247,0.98) 0%, rgba(242,242,247,0.95) 85%, rgba(242,242,247,0) 100%); }
.sub-top .st-title { position:absolute; left:108px; right:108px; text-align:center; font-size:17px; line-height:22px; font-weight:600; color:#10141F; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.page { position:absolute; left:16px; right:16px; top:98px; }
.cap { font-size:12px; line-height:18px; font-weight:600; color:#5A6069; margin:0 0 7px 2px; }
.ell { white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.inner { background:rgba(118,118,128,0.09); }
.hair { height:0.5px; background:rgba(16,20,31,0.08); }
.milk { background:#F9FAFD; border:1px solid #C4D0E2; }
.tnum { font-variant-numeric:tabular-nums; }
"""

def ic(path, size=20, color="#10141F", sw=1.8, fill="none"):
    return f'<svg width="{size}" height="{size}" viewBox="0 0 24 24" fill="{fill}" stroke="{color}" stroke-width="{sw}" stroke-linecap="round" stroke-linejoin="round" style="display:block;flex:none;">{path}</svg>'

BACK_IC = ic('<path d="M15 4.5 7.5 12l7.5 7.5"/>', 20, "#10141F", 2.0)
REFRESH_IC = ic('<path d="M20 11a8 8 0 1 0-2.3 6.3M20 5v6h-6"/>', 18, "#10141F", 1.8)
SHARE_IC = ic('<path d="M12 15V3.5m0 0L8.5 7M12 3.5 15.5 7M5 12.5v6A1.5 1.5 0 0 0 6.5 20h11a1.5 1.5 0 0 0 1.5-1.5v-6"/>', 19, "#10141F", 1.8)
SWAP_IC = ic('<path d="M4 8.5h15l-3.8-3.8M20 15.5H5l3.8 3.8"/>', 17, "#C11010", 2.0)

def rbtn(inner):
    return f'<div class="rbtn">{inner}</div>'

def sub_top(title, right_html=""):
    return f'''<div class="sub-top">
      {rbtn(BACK_IC)}
      <div class="st-title">{title}</div>
      <div style="min-width:44px;display:flex;justify-content:flex-end;flex:none;">{right_html}</div>
    </div>'''

ABBR_FILE = {'BOS':'nba_bos','LAL':'nba_lal'}

def logo_img(ab, size):
    stem = ABBR_FILE[ab]
    dst = os.path.join(A, f"{stem}.png")
    if not os.path.exists(dst):
        shutil.copy(os.path.join(DONOR, f"{stem}.png"), dst)
    return f'<img src="assets/{stem}.png" style="width:{size}px;height:{size}px;border-radius:{size//2}px;object-fit:contain;background:#fff;flex:none;">'

def hp_img(name, size):
    return f'<img src="assets/hp_{name}.png" style="width:{size}px;height:{size}px;border-radius:50%;object-fit:cover;flex:none;background:#E8EEF5;">'

def status_dot(kind):
    if kind == "ok":
        return '<div style="width:18px;height:18px;border-radius:9px;background:rgba(46,158,91,0.14);color:#2E9E5B;font-size:12px;font-weight:700;display:flex;align-items:center;justify-content:center;flex:none;">✓</div>'
    if kind == "warn":
        return '<div style="width:18px;height:18px;border-radius:9px;background:rgba(201,138,0,0.14);color:#C98A00;font-size:12px;font-weight:700;display:flex;align-items:center;justify-content:center;flex:none;">!</div>'
    return '<div style="width:18px;height:18px;border-radius:9px;background:rgba(193,16,16,0.12);color:#C11010;font-size:12px;font-weight:700;display:flex;align-items:center;justify-content:center;flex:none;">×</div>'

def check_row(kind, title, detail, last=False, compact=False):
    bd = "" if last else "border-bottom:0.5px solid rgba(16,20,31,0.07);"
    pad = "4px 0" if compact else "6px 0"
    col = "#C11010" if kind == "bad" else "#10141F"
    return f'''
    <div style="padding:{pad};display:flex;align-items:flex-start;gap:8px;{bd}">
      <div style="padding-top:2px;">{status_dot(kind)}</div>
      <div style="flex:1;min-width:0;">
        <div style="font-size:13px;line-height:18px;font-weight:600;color:{col};">{title}</div>
        <div style="font-size:11px;line-height:16px;color:#5A6069;margin-top:1px;">{detail}</div>
      </div>
    </div>'''

def mini_player_row(hp_name, name, sal, selected, last=False):
    bd = "" if last else "border-bottom:0.5px solid rgba(16,20,31,0.07);"
    box = ('<div style="width:18px;height:18px;border-radius:9px;background:#E81313;display:flex;align-items:center;justify-content:center;flex:none;">'
           '<span style="color:#fff;font-size:11px;font-weight:700;line-height:11px;">✓</span></div>') if selected else \
          '<div style="width:18px;height:18px;border-radius:9px;border:1.5px solid rgba(142,149,162,0.45);flex:none;box-sizing:border-box;"></div>'
    return f'''
    <div style="height:48px;display:flex;align-items:center;{bd}">
      {box}<div style="width:7px;flex:none;"></div>{hp_img(hp_name, 28)}
      <div style="flex:1;min-width:0;margin-left:7px;">
        <div style="font-size:12px;line-height:16px;font-weight:500;color:#10141F;" class="ell">{name}</div>
        <div style="font-size:11px;line-height:15px;color:#5A6069;" class="tnum">{sal}</div>
      </div>
    </div>'''

# 真实 SalarySwish 2026-27 数据：
# BOS: ROSTER CAP HIT $198,722,406, DEAD $0, HARD CAPPED: 1st Apron, Std 14/15
# LAL: ROSTER CAP HIT $198,241,542, DEAD $4,201,080 -> base $202,442,622, HARD CAPPED: 1st Apron, Std 15/15
# BOS 送 Hauser 10,848,215 + Pritchard 7,767,857 = 18,616,072; 得 LAL 送 Hardy 6,000,000 + Looney 2,449,421 = 8,449,421
# BOS post = 188,555,755 ($188.56M); LAL post = 212,609,273 ($212.61M); LAL 一土上限 = 8.45M，超 10.17M；LAL 超硬帽 3.59M

# ============================================================
# 05 交易模拟主页：规则未通过总览（真实触发双红叉）
# ============================================================
s5 = f'''
{sub_top("交易模拟", rbtn(SHARE_IC) + '<div style="width:10px;"></div>' + rbtn(REFRESH_IC))}
<div class="page">
  <div class="glass-card" style="border-radius:20px;padding:11px 14px 6px;">
    <div style="display:flex;justify-content:space-between;align-items:center;">
      <span style="font-size:16px;line-height:22px;font-weight:600;color:#10141F;">交易规则校验</span>
      <div style="height:24px;padding:0 9px;border-radius:12px;background:rgba(193,16,16,0.09);color:#C11010;font-size:11px;font-weight:600;display:inline-flex;align-items:center;">× 未通过 · 2 项受阻</div>
    </div>
    <div style="font-size:11px;line-height:15px;color:#616975;margin-top:3px;">两队按各自薪资档位与硬帽状态独立判定（共 8 项）</div>
    <div class="hair" style="margin-top:8px;"></div>
    {check_row('bad', '湖人薪资匹配未通过（一土 100% 档）', '送出 $8.45M 最多接回 $8.45M，实接 $18.62M（超 $10.17M）')}
    {check_row('bad', '湖人超出第一土豪线硬帽', '交易后 $212.61M 超既有硬帽线 $209.02M（超 $3.59M）')}
    {check_row('ok', '凯尔特人侧薪资匹配与硬帽通过', '送出 $18.62M 上限 $27.72M 实接 $8.45M；未超一土硬帽', True)}
    <div class="milk" style="margin:5px 0 6px;height:30px;border-radius:15px;display:flex;align-items:center;justify-content:center;font-size:12px;font-weight:500;color:#10141F;">展开全部 8 项规则明细</div>
  </div>

  <div class="glass-card" style="margin-top:10px;border-radius:20px;padding:10px 14px;">
    <div style="display:flex;align-items:center;">
      <div style="flex:1;min-width:0;">
        <div style="display:flex;align-items:center;gap:7px;">{logo_img('BOS', 26)}<span style="font-size:15px;font-weight:600;color:#10141F;">凯尔特人</span></div>
        <div style="font-size:12px;line-height:17px;color:#5A6069;margin-top:5px;" class="tnum">交易后约 <span style="color:#10141F;font-weight:600;">$188.56M</span></div>
        <div style="display:flex;gap:5px;margin-top:6px;">
          <div class="inner" style="height:23px;padding:0 7px;border-radius:11px;display:inline-flex;align-items:center;font-size:10px;color:#5A6069;white-space:nowrap;flex:none;">硬帽:一土</div>
          <div class="inner" style="height:23px;padding:0 7px;border-radius:11px;display:inline-flex;align-items:center;font-size:10px;color:#10141F;white-space:nowrap;flex:none;">$198.72M</div>
        </div>
      </div>
      <div style="width:36px;display:flex;justify-content:center;flex:none;"><div style="width:28px;height:28px;border-radius:14px;background:rgba(118,118,128,0.09);display:flex;align-items:center;justify-content:center;">{SWAP_IC}</div></div>
      <div style="flex:1;min-width:0;text-align:right;">
        <div style="display:flex;align-items:center;justify-content:flex-end;gap:7px;"><span style="font-size:15px;font-weight:600;color:#10141F;">湖人</span>{logo_img('LAL', 26)}</div>
        <div style="font-size:12px;line-height:17px;color:#C11010;margin-top:5px;" class="tnum">交易后 <span style="font-weight:700;">$212.61M</span></div>
        <div style="display:flex;gap:5px;margin-top:6px;justify-content:flex-end;">
          <div style="height:23px;padding:0 7px;border-radius:11px;background:rgba(193,16,16,0.08);display:inline-flex;align-items:center;font-size:10px;color:#C11010;white-space:nowrap;flex:none;">硬帽:一土</div>
          <div class="inner" style="height:23px;padding:0 7px;border-radius:11px;display:inline-flex;align-items:center;font-size:10px;color:#10141F;white-space:nowrap;flex:none;">$202.44M</div>
        </div>
      </div>
    </div>
    <div style="font-size:10px;line-height:15px;color:#616975;margin-top:7px;">点队名换队；点「基数」胶囊可手动覆盖薪资基数；硬帽状态自动读取。</div>
  </div>

  <div class="glass-card" style="margin-top:10px;border-radius:20px;padding:10px 12px 5px;">
    <div style="display:flex;">
      <div style="flex:1;min-width:0;padding-right:6px;">
        <div style="display:flex;justify-content:space-between;align-items:center;height:20px;padding:0 2px;"><span style="font-size:12px;font-weight:600;color:#10141F;">凯尔特人 送出</span><span style="font-size:11px;color:#616975;">归湖人</span></div>
        <div class="hair" style="margin:3px 0 1px;"></div>
        {mini_player_row('hauser', '萨姆·豪瑟', '$10.85M', True)}
        {mini_player_row('pritchard', '普理查德', '$7.77M', True, True)}
      </div>
      <div style="width:0.5px;background:rgba(16,20,31,0.09);margin:0 6px;"></div>
      <div style="flex:1;min-width:0;padding-left:6px;">
        <div style="display:flex;justify-content:space-between;align-items:center;height:20px;padding:0 2px;"><span style="font-size:12px;font-weight:600;color:#10141F;">湖人 送出</span><span style="font-size:11px;color:#616975;">归凯尔特人</span></div>
        <div class="hair" style="margin:3px 0 1px;"></div>
        {mini_player_row('hardy', '杰登·哈迪', '$6.00M', True)}
        {mini_player_row('looney', '凯文·卢尼', '$2.45M', True, True)}
      </div>
    </div>
  </div>
  <div style="margin:8px 4px 0;font-size:11px;line-height:16px;color:#616975;">下方可交易选秀权直接勾选，已送出或欠出的签已自动剔除。</div>
</div>
'''
render_phone(s5, os.path.join(OUT, "05_交易模拟主页_规则校验与选人_1440x3200.png"), EXTRA_CSS + "\n.bottom-scrim{display:none;}")

# ============================================================
# 05b 交易模拟下半页：8 项明细 + 自动可交易选秀权勾选列表
# ============================================================
def draft_pick_check_row(top, sub, checked, last=False):
    bd = "" if last else "border-bottom:0.5px solid rgba(16,20,31,0.07);"
    box = ('<div style="width:18px;height:18px;border-radius:9px;background:#E81313;display:flex;align-items:center;justify-content:center;flex:none;">'
           '<span style="color:#fff;font-size:11px;font-weight:700;line-height:11px;">✓</span></div>') if checked else \
          '<div style="width:18px;height:18px;border-radius:9px;border:1.5px solid rgba(142,149,162,0.45);flex:none;box-sizing:border-box;"></div>'
    return f'''
    <div style="height:42px;display:flex;align-items:center;gap:7px;{bd}">
      {box}
      <div style="flex:1;min-width:0;">
        <div style="font-size:12px;line-height:16px;font-weight:600;color:#10141F;">{top}</div>
        <div style="font-size:10px;line-height:14px;color:#5A6069;" class="ell">{sub}</div>
      </div>
    </div>'''

def draft_auto_card(title, sub, rows_html):
    return f'''
    <div class="glass-card" style="flex:1;min-width:0;border-radius:20px;padding:10px 11px 10px;box-sizing:border-box;">
      <div style="font-size:12px;line-height:17px;font-weight:600;color:#10141F;" class="ell">{title}</div>
      <div style="font-size:10px;line-height:15px;color:#616975;margin-top:1px;">{sub}</div>
      <div class="hair" style="margin:6px 0 0;"></div>
      {rows_html}
      <div class="milk" style="margin-top:7px;height:28px;border-radius:14px;display:flex;align-items:center;justify-content:center;font-size:11px;font-weight:600;color:#C11010;">+ 自定义补充选秀权</div>
    </div>'''

all_checks = (
    check_row('bad', '1. 湖人薪资匹配（一土 100% 档）', '送出 $8.45M 上限 $8.45M，实接 $18.62M（超 $10.17M）', compact=True)
    + check_row('bad', '2. 湖人既有硬帽线检查', '交易后 $212.61M 超一土硬帽 $209.02M（超 $3.59M）', compact=True)
    + check_row('ok', '3. 凯尔特人薪资匹配（超帽中档）', '送出 $18.62M 上限 $27.72M（+$9.1M 档），实接 $8.45M', compact=True)
    + check_row('ok', '4. 凯尔特人既有硬帽线检查', '交易后 $188.56M 低于一土硬帽 $209.02M（余 $20.46M）', compact=True)
    + check_row('ok', '5. 第二土豪线禁聚合检查', '两队交易后薪资均未超二土线 $221.69M，允许聚合', compact=True)
    + check_row('ok', '6. 交易窗口与 Stepien 首轮条款', '在 2027年2月12日 截止日前；本队首轮无连年断档', compact=True)
    + check_row('ok', '7. 标准合同人数检查（14–15 人）', '凯尔特人交易后 14 人、湖人 15 人，双向合同未动', compact=True)
    + check_row('warn', '8. 选秀权条件条款提示', '条件签/归属竞争签详情可在右侧条款说明查看', True, True)
)

s5b = f'''
{sub_top("交易模拟", rbtn(SHARE_IC))}
<div class="page" style="top:96px;">
  <div class="glass-card" style="border-radius:20px;padding:9px 14px 7px;">
    <div style="display:flex;justify-content:space-between;align-items:center;">
      <span style="font-size:15px;line-height:20px;font-weight:600;color:#10141F;">规则校验明细（8 项）</span>
      <span style="font-size:12px;font-weight:600;color:#C11010;">2 项受阻</span>
    </div>
    <div class="hair" style="margin-top:5px;"></div>
    {all_checks}
  </div>

  <div style="display:flex;gap:10px;margin-top:9px;">
    {draft_auto_card("凯尔特人送出的选秀权", "归湖人得到 · 已剔除欠出签", draft_pick_check_row("2028 首轮", "原快船签 · 前16保护", False) + draft_pick_check_row("2028 次轮", "原勇士签", False) + draft_pick_check_row("2030 首轮", "本队签", True, True))}
    {draft_auto_card("湖人送出的选秀权", "归凯尔特人得到 · 已剔除欠出签", draft_pick_check_row("2027 首轮", "本队签", False) + draft_pick_check_row("2028 首轮", "本队签", False) + draft_pick_check_row("2032 首轮", "本队签", True, True))}
  </div>

  <div class="glass-card" style="margin-top:8px;border-radius:20px;">
    <div style="height:50px;padding:0 14px;display:flex;align-items:center;">
      <div style="flex:1;min-width:0;">
        <div style="font-size:14px;line-height:20px;font-weight:500;color:#10141F;">薪资与选秀资产更新</div>
        <div style="font-size:10px;line-height:14px;color:#616975;">仅前台按需同步，不在后台定时唤醒</div>
      </div>
      <span style="font-size:14px;color:#5A6069;margin-left:8px;">每 12 小时</span>
      <div style="margin-left:6px;">{ic('<path d="M9 5.5 15.5 12 9 18.5"/>', 15, '#8E95A2', 2.0)}</div>
    </div>
  </div>

  <div class="glass-card" style="margin-top:8px;border-radius:20px;">
    <div style="height:46px;padding:0 14px;display:flex;align-items:center;justify-content:space-between;">
      <span style="font-size:13px;font-weight:600;color:#10141F;">校验口径与未建模项说明</span>
      <span style="font-size:12px;color:#C11010;font-weight:500;">展开说明</span>
    </div>
  </div>
</div>
'''
render_phone(s5b, os.path.join(OUT, "05b_交易模拟下半页_规则明细与选秀权_1440x3200.png"), EXTRA_CSS + "\n.bottom-scrim{display:none;}")

# ============================================================
# 06 交易模拟方案海报预览（未通过示例，选秀权并入各队得到列）
# ============================================================
def poster_asset_card(hp_name, name, sal):
    return f'''
    <div style="background:#F4F6F9;border-radius:12px;padding:7px 9px;display:flex;align-items:center;gap:7px;height:46px;box-sizing:border-box;">
      {hp_img(hp_name, 30)}
      <div style="flex:1;min-width:0;">
        <div style="font-size:12px;line-height:16px;font-weight:600;color:#10141F;" class="ell">{name}</div>
        <div style="font-size:10px;line-height:14px;color:#616975;" class="tnum">{sal}</div>
      </div>
    </div>'''

def poster_pick_card(top, badge, sub):
    return f'''
    <div style="background:#F4F6F9;border-radius:12px;padding:6px 9px;height:46px;box-sizing:border-box;">
      <div style="display:flex;align-items:center;justify-content:space-between;line-height:18px;">
        <span style="font-size:12px;line-height:18px;font-weight:700;color:#10141F;">{top}</span>
        <span style="font-size:9px;line-height:13px;color:#C11010;font-weight:600;padding:0 5px;border-radius:6px;background:#FFFFFF;">{badge}</span>
      </div>
      <div style="font-size:10px;line-height:14px;color:#616975;margin-top:2px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">{sub}</div>
    </div>'''

brand_logo = '<img src="assets/ic_brand_logo.png" style="width:20px;height:20px;border-radius:5px;flex:none;">'

poster06_inner = f'''
<div style="background:#FFFFFF;border-radius:16px;padding:12px 12px 10px;border:0.5px solid #E8ECF2;">
  <div style="display:flex;justify-content:space-between;align-items:center;">
    <div style="height:22px;border-radius:11px;background:#EEF1F6;padding:0 10px;display:inline-flex;align-items:center;font-size:11px;font-weight:600;color:#10141F;">交易模拟</div>
    <div style="height:22px;padding:0 8px;border-radius:11px;background:rgba(193,16,16,0.09);color:#C11010;font-size:10px;font-weight:700;display:inline-flex;align-items:center;">× 规则校验未通过</div>
  </div>
  <div style="display:flex;align-items:center;margin-top:10px;">
    <div style="flex:1;display:flex;align-items:center;gap:6px;min-width:0;">{logo_img('BOS', 28)}<span style="font-size:14px;font-weight:700;color:#10141F;">凯尔特人</span></div>
    <div style="width:34px;height:34px;border-radius:17px;background:#F4F6F9;display:flex;align-items:center;justify-content:center;flex:none;">{SWAP_IC}</div>
    <div style="flex:1;display:flex;align-items:center;justify-content:flex-end;gap:6px;min-width:0;"><span style="font-size:14px;font-weight:700;color:#10141F;">湖人</span>{logo_img('LAL', 28)}</div>
  </div>
  <div style="display:flex;justify-content:space-between;margin-top:4px;font-size:11px;color:#616975;">
    <span style="margin-left:2px;">凯尔特人得到</span><span style="margin-right:2px;">湖人得到</span>
  </div>
  <div style="display:grid;grid-template-columns:minmax(0,1fr) minmax(0,1fr);column-gap:10px;margin-top:6px;">
    <div style="display:flex;flex-direction:column;gap:6px;min-width:0;">
      {poster_asset_card('hardy', '杰登·哈迪', '$6.00M')}
      {poster_asset_card('looney', '凯文·卢尼', '$2.45M')}
      {poster_pick_card('2032 首轮', '首轮', '湖人送出 · 本队签')}
    </div>
    <div style="display:flex;flex-direction:column;gap:6px;min-width:0;">
      {poster_asset_card('hauser', '萨姆·豪瑟', '$10.85M')}
      {poster_asset_card('pritchard', '佩顿·普里查德', '$7.77M')}
      {poster_pick_card('2030 首轮', '首轮', '凯尔特人送出 · 本队签')}
    </div>
  </div>

  <div style="margin-top:10px;background:rgba(193,16,16,0.06);border-radius:14px;padding:9px 11px;border:0.5px solid rgba(193,16,16,0.14);">
    <div style="font-size:11px;font-weight:700;color:#C11010;line-height:16px;">未通过原因（湖人侧）</div>
    <div style="font-size:11px;line-height:17px;color:#10141F;margin-top:4px;">· 超一土 100% 匹配上限 $10.17M</div>
    <div style="font-size:11px;line-height:17px;color:#10141F;">· 超一土硬帽线 $209.02M 达 $3.59M</div>
  </div>

  <div style="margin-top:10px;background:#F4F6F9;border-radius:14px;padding:9px 12px;">
    <div style="display:flex;">
      <div style="flex:1;">
        <div style="font-size:10px;color:#616975;">凯尔特人薪资净变动</div>
        <div style="font-size:20px;line-height:25px;font-weight:800;color:#2E9E5B;margin-top:2px;" class="tnum">-$10.17M</div>
      </div>
      <div style="flex:1;text-align:right;">
        <div style="font-size:10px;color:#616975;">湖人薪资净变动</div>
        <div style="font-size:20px;line-height:25px;font-weight:800;color:#C11010;margin-top:2px;" class="tnum">+$10.17M</div>
      </div>
    </div>
    <div style="display:flex;margin-top:6px;font-size:10px;line-height:15px;color:#5A6069;">
      <div style="flex:1;"><div class="tnum">送出 $18.62M</div><div class="tnum">得到 $8.45M</div></div>
      <div style="flex:1;text-align:right;"><div class="tnum">送出 $8.45M</div><div class="tnum">得到 $18.62M</div></div>
    </div>
  </div>

  <div style="margin-top:8px;font-size:9px;line-height:14px;color:#616975;text-align:center;">球迷娱乐模拟 · 非官方交易 · 结果基于公开薪资快照估算</div>
  <div style="margin-top:7px;display:flex;align-items:center;gap:6px;">{brand_logo}<span style="font-size:11px;font-weight:700;color:#10141F;">一域 OneField · 不止于比赛</span></div>
</div>'''

poster06 = f'<div style="width:336px;background:#F2F2F7;border-radius:20px;border:0.5px solid #CFD8E4;box-shadow:0 10px 28px rgba(20,30,60,0.10);padding:10px;box-sizing:border-box;">{poster06_inner}</div>'

s6 = f'''
<div class="sub-top">
  {rbtn(BACK_IC)}
  <div class="st-title">交易模拟海报</div>
  <div style="min-width:44px;"></div>
</div>
<div style="position:absolute;top:86px;left:0;right:0;text-align:center;font-size:11px;line-height:16px;color:#616975;">本地生成 · 选秀权并入对应得到方列内 · 标明未通过原因</div>
<div style="position:absolute;top:106px;bottom:102px;left:0;right:0;display:flex;align-items:center;justify-content:center;">{poster06}</div>
<div style="position:absolute;left:28px;right:28px;bottom:36px;display:flex;gap:10px;z-index:20;">
  <div style="flex:1;height:48px;border-radius:24px;background:rgba(118,118,128,0.12);color:#10141F;font-size:17px;font-weight:500;display:flex;align-items:center;justify-content:center;">保存图片</div>
  <div style="flex:1;height:48px;border-radius:24px;background:#E81313;color:#FFFFFF;font-size:17px;font-weight:600;display:flex;align-items:center;justify-content:center;">分享图片</div>
</div>
'''
render_phone(s6, os.path.join(OUT, "06_交易模拟方案海报预览_1440x3200.png"), EXTRA_CSS + "\n.bottom-scrim{display:none;}")

# ============================================================
# 10 自定义补充选秀权面板（自动列表未覆盖的假设签才用）
# ============================================================
year_cells = "".join(
    '<div style="flex:1;height:32px;border-radius:16px;display:flex;align-items:center;justify-content:center;font-size:12px;font-weight:' +
    ('600;color:#C11010;background:#F9FAFD;border:1px solid #C4D0E2;' if y == 2028 else '500;color:#10141F;background:rgba(118,118,128,0.09);') +
    f'">{y}</div>' for y in [2027, 2028, 2029, 2030, 2031, 2032, 2033]
)
prot_cells = "".join(
    '<div style="height:30px;padding:0 10px;border-radius:15px;display:inline-flex;align-items:center;font-size:12px;font-weight:' +
    ('600;color:#C11010;background:#F9FAFD;border:1px solid #C4D0E2;' if t == "前8保护" else '500;color:#10141F;background:rgba(118,118,128,0.09);') +
    f'">{t}</div>' for t in ["无保护", "前4保护", "前8保护", "前10保护", "前14保护", "乐透保护"]
)
s10 = s5 + f'''
<div style="position:absolute;inset:0;background:rgba(41,41,58,0.26);z-index:40;"></div>
<div style="position:absolute;left:0;right:0;bottom:0;background:#FAFBFD;border-radius:30px;border-top:0.5px solid #CFD8E4;box-shadow:0 -10px 32px rgba(16,24,40,0.14);padding:0 16px 20px;z-index:50;box-sizing:border-box;">
  <div style="height:22px;display:flex;align-items:center;justify-content:center;"><div style="width:36px;height:5px;border-radius:3px;background:#C7C7CC;"></div></div>
  <div style="display:flex;justify-content:space-between;align-items:center;padding-bottom:9px;">
    <div>
      <div style="font-size:17px;line-height:22px;font-weight:600;color:#10141F;">自定义补充选秀权 · 凯尔特人送出</div>
      <div style="font-size:11px;line-height:16px;color:#616975;margin-top:2px;">仅用于补充假设条件签；常规持有签直接在页面勾选即可</div>
    </div>
    <div style="width:32px;height:32px;border-radius:16px;background:rgba(118,118,128,0.12);display:flex;align-items:center;justify-content:center;color:#5A6069;font-size:18px;flex:none;">×</div>
  </div>

  <div class="cap" style="margin-bottom:7px;">选秀年份（限未来 7 个选秀年内）</div>
  <div style="display:flex;gap:5px;">{year_cells}</div>

  <div style="display:flex;gap:12px;margin-top:11px;">
    <div style="flex:1;">
      <div class="cap" style="margin-bottom:6px;">轮次</div>
      <div class="inner" style="height:36px;border-radius:18px;padding:3px;display:flex;">
        <div style="flex:1;border-radius:15px;background:#F9FAFD;color:#C11010;font-size:13px;font-weight:600;display:flex;align-items:center;justify-content:center;border:0.5px solid #D5DCE6;">首轮</div>
        <div style="flex:1;border-radius:15px;color:#5A6069;font-size:13px;font-weight:500;display:flex;align-items:center;justify-content:center;">次轮</div>
      </div>
    </div>
    <div style="flex:1;">
      <div class="cap" style="margin-bottom:6px;">筹码方式</div>
      <div class="inner" style="height:36px;border-radius:18px;padding:3px;display:flex;">
        <div style="flex:1;border-radius:15px;background:#F9FAFD;color:#C11010;font-size:13px;font-weight:600;display:flex;align-items:center;justify-content:center;border:0.5px solid #D5DCE6;">选秀权</div>
        <div style="flex:1;border-radius:15px;color:#5A6069;font-size:13px;font-weight:500;display:flex;align-items:center;justify-content:center;">互换权</div>
      </div>
    </div>
  </div>

  <div style="margin-top:11px;display:flex;align-items:center;justify-content:space-between;height:36px;">
    <span style="font-size:13px;font-weight:600;color:#10141F;">签源原队（选秀权原属球队）</span>
    <div class="milk" style="height:30px;padding:0 10px;border-radius:15px;display:inline-flex;align-items:center;font-size:12px;color:#10141F;">{logo_img('BOS', 16)}<span style="margin-left:5px;">凯尔特人（本队）</span><span style="color:#8E95A2;margin-left:4px;">▾</span></div>
  </div>

  <div class="cap" style="margin:7px 0 7px;">保护条件</div>
  <div style="display:flex;flex-wrap:wrap;gap:6px;">{prot_cells}</div>

  <div style="display:flex;gap:10px;margin-top:13px;">
    <div style="flex:1;height:46px;border-radius:23px;background:rgba(118,118,128,0.12);color:#10141F;font-size:16px;font-weight:500;display:flex;align-items:center;justify-content:center;">取消</div>
    <div style="flex:1.4;height:46px;border-radius:23px;background:#E81313;color:#FFFFFF;font-size:16px;font-weight:600;display:flex;align-items:center;justify-content:center;">添加自定义选秀权</div>
  </div>
</div>
'''
render_phone(s10, os.path.join(OUT, "10_添加选秀权面板_1440x3200.png"), EXTRA_CSS + "\n.bottom-scrim{display:none;}")
print("TRADESIM AUTO-DATA 4 IMAGES RENDERED")
