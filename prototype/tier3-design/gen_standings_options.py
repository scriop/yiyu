# -*- coding: utf-8 -*-
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, r"C:/3.Personal/huJrs/.kimi-code/skills/yiyu-design-render/scripts")
from render_phone import render_phone

ACCENT = "#C11010"
INK = "#10141F"
T2 = "#5A6069"
T3 = "#8A9099"

CSS = """
.top-title { position:absolute; left:16px; top:26px; font-size:28px; font-weight:700; color:#10141F; line-height:34px; }
.top-act { position:absolute; right:16px; top:21px; width:44px; height:44px; border-radius:22px; background:#F9FAFD; border:1px solid #C4D0E2; display:flex; align-items:center; justify-content:center; }
.gchan { position:absolute; left:16px; right:16px; top:74px; height:44px; border-radius:22px; background:rgba(118,118,128,0.10); padding:4px; display:flex; }
.gchan-c { flex:1; border-radius:18px; display:flex; align-items:center; justify-content:center; font-size:13px; color:#5A6069; font-weight:500; }
.gchan-c.on { background:#F9FAFD; border:1px solid #C4D0E2; color:#C11010; font-weight:600; box-shadow:0 1px 3px rgba(16,24,32,0.06); }
.g20 { background:rgba(255,255,255,0.97); border:0.5px solid #CFD8E4; border-radius:20px; }
.ell { white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.pill { height:34px; padding:0 15px; border-radius:17px; display:inline-flex; align-items:center; justify-content:center; font-size:13px; font-weight:500; background:rgba(255,255,255,0.72); border:1px solid rgba(196,208,226,0.85); color:#5A6069; flex:none; }
.pill.on { background:#F9FAFD; border:1px solid #C4D0E2; color:#C11010; font-weight:600; box-shadow:0 1px 3px rgba(16,24,32,0.06); }
.foot { font-size:11px; line-height:16px; color:#8A9099; margin:6px 4px 0; }
"""


def ic(inner, size=20, color="currentColor", sw=1.8):
    return f'<svg width="{size}" height="{size}" viewBox="0 0 24 24" fill="none" stroke="{color}" stroke-width="{sw}" stroke-linecap="round" stroke-linejoin="round" style="flex:none">{inner}</svg>'


REFRESH = '<path d="M20 11a8 8 0 1 0-2.3 5.7"/><path d="M20 4v7h-7"/>'

CN_MAP = {"BOS": "凯尔特人", "PHI": "76人", "MIA": "热火", "DET": "活塞", "ATL": "老鹰", "ORL": "魔术"}
ROWS = json.load(open(os.path.join(HERE, "assets/std/east_top7.json"), encoding="utf-8"))[:6]
for r in ROWS:
    r["name"] = CN_MAP.get(r["ab"], r["name"])
    r["played"] = r["w"] + r["l"]
    avg_d = int(r["diff"]) / r["played"]
    r["avgDiff"] = (f"+{avg_d:.1f}" if avg_d >= 0 else f"{avg_d:.1f}")


def chrome(cap_right):
    chans = ["NBA", "英超", "西甲", "德甲", "意甲", "欧冠"]
    ch = "".join(f'<div class="gchan-c{" on" if i == 0 else ""}">{c}</div>' for i, c in enumerate(chans))
    return f'''
    <div class="top-title">数据</div>
    <div class="top-act">{ic(REFRESH, 20, T2, 2)}</div>
    <div class="gchan">{ch}</div>
    <div style="position:absolute;left:16px;right:16px;top:126px;">
      <div style="display:flex;justify-content:space-between;align-items:center;margin:0 4px;">
        <span style="font-size:15px;font-weight:600;color:{INK};">球队排名</span>
        <span style="font-size:11.5px;color:{T3};">{cap_right}</span>
      </div>
      <div style="margin:3px 4px 0;font-size:10.5px;color:{T3};">上方「季后赛模拟对阵」卡位置不变（原型略）</div>
    </div>'''


def streak_cell(st):
    if not st:
        return ""
    if st.startswith("W"):
        return f'<div style="font-size:9.5px;line-height:11px;color:{ACCENT};font-weight:500;">{st[1:]}连胜</div>'
    if st.startswith("L"):
        return f'<div style="font-size:9.5px;line-height:11px;color:{T3};">{st[1:]}连败</div>'
    return ""


def left_cell(r, w=118):
    bar = ACCENT if r["rank"] <= 6 else "transparent"
    return f'''<div style="width:{w}px;flex:none;display:flex;align-items:center;">
      <div style="width:3px;height:16px;border-radius:2px;background:{bar};margin-right:5px;flex:none;"></div>
      <span style="width:18px;font-size:12px;font-weight:{'700' if r['rank'] <= 6 else '500'};color:{INK if r['rank'] <= 6 else T2};flex:none;">{r['rank']}</span>
      <img src="{r['logo']}" style="width:21px;height:21px;object-fit:contain;margin-right:5px;flex:none;"/>
      <div style="width:64px;min-width:0;">
        <div class="ell" style="font-size:12px;font-weight:500;color:{INK};line-height:14px;">{r['name']}</div>
        {streak_cell(r['streak'])}
      </div>
    </div>'''


def left_head(w=118):
    return f'''<div style="width:{w}px;flex:none;display:flex;align-items:center;padding-left:8px;font-size:11px;color:{T3};box-sizing:border-box;">
      <span style="width:18px;">#</span><span style="width:21px;"></span><span style="margin-left:5px;">球队</span>
    </div>'''


def cols_row(vals, widths, fs=12):
    return "".join(
        f'<span style="width:{w}px;flex:none;text-align:center;font-size:{fs}px;font-weight:{700 if i == 2 else 500};color:{INK if i != 1 else T2};font-variant-numeric:tabular-nums;">{v}</span>'
        for i, (v, w) in enumerate(zip(vals, widths))
    )


# ---------- 方案 A ----------
def render_a_card(title, headers, widths, vals_fn, row_count=6, note="", compact=False):
    rh = 32 if compact else 38
    rows_html = ""
    for r in ROWS[:row_count]:
        body = left_cell(r) if not compact else left_cell_simple(r)
        rows_html += f'''<div style="height:{rh}px;display:flex;align-items:center;border-top:0.5px solid rgba(196,208,226,0.55);">
          {body}
          <div style="flex:1;display:flex;align-items:center;">{cols_row(vals_fn(r), widths)}</div>
        </div>'''
    hw = "".join(f'<span style="width:{w}px;flex:none;text-align:center;font-size:11px;color:{T3};">{h}</span>' for h, w in zip(headers, widths))
    return f'''
    <div class="g20" style="padding:8px 10px;margin-top:8px;">
      <div style="display:flex;justify-content:space-between;align-items:center;padding:0 2px 2px;">
        <span style="font-size:13.5px;font-weight:600;color:{INK};">{title}</span>
        <span style="font-size:10.5px;color:{T3};">{note}</span>
      </div>
      <div style="display:flex;align-items:center;height:22px;">
        {left_head(118)}
        <div style="flex:1;display:flex;">{hw}</div>
      </div>
      {rows_html}
    </div>'''


def left_cell_simple(r, w=118):
    bar = ACCENT if r["rank"] <= 6 else "transparent"
    return f'''<div style="width:{w}px;flex:none;display:flex;align-items:center;">
      <div style="width:3px;height:14px;border-radius:2px;background:{bar};margin-right:5px;flex:none;"></div>
      <span style="width:18px;font-size:12px;font-weight:700;color:{INK};flex:none;">{r['rank']}</span>
      <img src="{r['logo']}" style="width:19px;height:19px;object-fit:contain;margin-right:5px;flex:none;"/>
      <div style="width:64px;min-width:0;" class="ell"><span style="font-size:12px;font-weight:500;color:{INK};">{r['name']}</span></div>
    </div>'''


def s05():
    base = render_a_card(
        "东部联盟", ["胜", "负", "胜率", "胜差"], [44, 44, 56, 50],
        lambda r: [str(r["w"]), str(r["l"]), r["pct"], r["gb"]],
        row_count=6, note="当前选中「基础」",
    )
    ha = render_a_card(
        "切到「主客场」时（列预览）", ["主场", "客场", "近10场", "胜率"], [44, 44, 56, 50],
        lambda r: [r["home"], r["road"], r["l10"], r["pct"]],
        row_count=2, note="列预览", compact=True,
    )
    pts = render_a_card(
        "切到「得失分」时（列预览）", ["得分", "失分", "净胜", "胜率"], [44, 44, 56, 50],
        lambda r: [r["pf"], r["pa"], r["avgDiff"], r["pct"]],
        row_count=2, note="列预览", compact=True,
    )
    extra = f'''
    <div style="position:absolute;left:16px;right:16px;top:172px;">
      <div style="display:flex;gap:10px;">
        <span class="pill on">基础</span><span class="pill">主客场</span><span class="pill">得失分</span>
      </div>
      <div style="margin-left:4px;font-size:11px;color:{T3};margin-top:5px;">东西部两张表共用这一组列 · 记住上次选择（默认「基础」）</div>
      {base}
      {ha}
      {pts}
      <div class="foot">得分 / 失分 / 净胜均为场均值（净胜带正负号）。下方两卡仅示意表头与前 2 行，实机为完整 15 队卡。</div>
    </div>'''
    return chrome("切换胶囊查看主客场 / 得失分") + extra


# ---------- 方案 B ----------
def make_wide_clean(title, cols, vals_fn, note="", right_fade=False, w_each=42):
    widths = [w_each] * len(cols)
    rows_left = "".join(f'<div style="height:37px;border-top:0.5px solid rgba(196,208,226,0.55);display:flex;align-items:center;">{left_cell(r, 118)}</div>' for r in ROWS[:6])
    right_rows = ""
    for r in ROWS[:6]:
        right_rows += f'<div style="height:37px;border-top:0.5px solid rgba(196,208,226,0.55);display:flex;">{cols_row(vals_fn(r), widths)}</div>'
    hw = "".join(f'<span style="width:{w}px;flex:none;text-align:center;font-size:11px;color:{T3};">{h}</span>' for h, w in zip(cols, widths))
    total_w = sum(widths)
    fade = '<div style="position:absolute;right:0;top:0;bottom:0;width:28px;background:linear-gradient(to right,rgba(255,255,255,0),rgba(255,255,255,0.95));pointer-events:none;"></div>' if right_fade else ""
    return f'''
    <div class="g20" style="padding:8px 10px;margin-top:8px;">
      <div style="display:flex;justify-content:space-between;align-items:center;padding:0 2px 2px;">
        <span style="font-size:13.5px;font-weight:600;color:{INK};">{title}</span>
        <span style="font-size:10.5px;color:{ACCENT if right_fade else T3};">{note}</span>
      </div>
      <div style="display:flex;width:328px;">
        <div style="width:118px;flex:none;border-right:0.5px solid rgba(196,208,226,0.9);z-index:2;background:#FFFFFF;">
          <div style="height:22px;">{left_head(118)}</div>
          {rows_left}
        </div>
        <div style="width:210px;flex:none;position:relative;overflow:hidden;">
          <div style="width:{total_w}px;">
            <div style="height:22px;display:flex;align-items:center;">{hw}</div>
            {right_rows}
          </div>
          {fade}
        </div>
      </div>
    </div>'''


def s06():
    init_card = make_wide_clean(
        "东部联盟（最左状态）", ["胜", "负", "胜率", "胜差", "近10场"],
        lambda r: [str(r["w"]), str(r["l"]), r["pct"], r["gb"], r["l10"]],
        note="初始位置 · 右滑看更多 ›", right_fade=True,
    )
    end_card = make_wide_clean(
        "同一张表滑到底后", ["主场", "客场", "得分", "失分", "净胜"],
        lambda r: [r["home"], r["road"], r["pf"], r["pa"], r["avgDiff"]],
        note="已滑至最右端", right_fade=False,
    )
    extra = f'''
    <div style="position:absolute;left:16px;right:16px;top:172px;">
      <div style="font-size:11.5px;color:{T2};margin:0 2px;">左侧球队栏固定不动 · 右侧共 10 列横向滑动（下两卡为同一滑轨的最左与最右状态）</div>
      {init_card}
      {end_card}
      <div class="foot">10 列顺序：胜、负、胜率、胜差、近10场、主场、客场、得分、失分、净胜（后三项均场均）。表头同步横滑。</div>
    </div>'''
    return chrome("左右滑动表格查看更多列") + extra


if __name__ == "__main__":
    from PIL import Image
    for fname, fn in [
        ("04_球队排名扩充_方案A_分组胶囊切换_1440x3200.png", s05),
        ("05_球队排名扩充_方案B_横向滑动宽表_1440x3200.png", s06),
    ]:
        out = os.path.join(HERE, fname)
        render_phone(fn(), out, CSS + "\n.bottom-scrim{display:none;}")
        im = Image.open(out)
        print("OK", fname, im.size)
        im.close()
