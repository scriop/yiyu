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
T3 = "#616975"
GOLD = "#B88917"

CSS = """
.sub-top { position:absolute; left:0; right:0; top:24px; height:56px; padding:0 16px; display:flex; align-items:center; justify-content:space-between; z-index:30; background:rgba(242,242,247,0.97); }
.sub-title { font-size:17px; line-height:22px; font-weight:600; color:#10141F; }
.top-r { display:flex; gap:10px; align-items:center; }
.g16 { background:rgba(255,255,255,0.98); border:0.5px solid #CFD8E4; border-radius:16px; }
.g20 { background:rgba(255,255,255,0.97); border:0.5px solid #CFD8E4; border-radius:20px; }
.ell { white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.tabs7 { display:flex; gap:5px; align-items:center; height:44px; overflow:hidden; }
.tabs7.small { gap:4px; height:38px; }
.tabs7.small .tpill { font-size:12px; line-height:16px; padding:0 8px; height:30px; }
.tpill { flex:none; height:32px; border-radius:16px; padding:0 10px; display:flex; align-items:center; justify-content:center; font-size:13px; line-height:18px; font-weight:500; color:#10141F; background:rgba(120,120,128,0.09); box-sizing:border-box; }
.tpill.on { background:#F9FAFD; border:1px solid #C4D0E2; color:#C11010; font-weight:600; box-shadow:0 1px 3px rgba(16,24,32,0.07); }
.srow { display:flex; gap:8px; align-items:center; }
.spill { height:32px; border-radius:16px; padding:0 16px; display:inline-flex; align-items:center; justify-content:center; font-size:13px; font-weight:500; color:#10141F; background:rgba(120,120,128,0.09); flex:none; }
.spill.on { background:#F9FAFD; border:1px solid #C4D0E2; color:#C11010; font-weight:600; box-shadow:0 1px 3px rgba(16,24,32,0.07); }
.lens6 { height:44px; background:rgba(118,118,128,0.13); border-radius:22px; padding:4px; display:flex; position:relative; }
.lens6-c { flex:1; display:flex; align-items:center; justify-content:center; font-size:13px; font-weight:500; color:#5A6069; position:relative; z-index:2; }
.lens6-thumb { position:absolute; left:4px; top:4px; bottom:4px; width:calc((100% - 8px)/6); border-radius:18px; background:#F9FAFD; border:1px solid rgba(196,208,226,0.9); box-shadow:0 1px 4px rgba(16,24,32,0.08); z-index:1; }
"""


def ic(inner, size=20, color="currentColor", sw=1.8):
    return f'<svg width="{size}" height="{size}" viewBox="0 0 24 24" fill="none" stroke="{color}" stroke-width="{sw}" stroke-linecap="round" stroke-linejoin="round" style="flex:none">{inner}</svg>'


BACK = '<path d="M14.5 5.5 8 12l6.5 6.5"/>'
SHARE = '<path d="M12 15V3"/><path d="m8 7 4-4 4 4"/><path d="M5 12v7a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1v-7"/>'
REFRESH = '<path d="M20 11a8 8 0 1 0-2.3 5.7"/><path d="M20 4v7h-7"/>'
BULB = '<path d="M9 18h6"/><path d="M10 21h4"/><path d="M12 3a6 6 0 0 0-3.5 10.9c.6.5 1 1.1 1 1.6h5c0-.5.4-1.1 1-1.6A6 6 0 0 0 12 3z"/>'
CHAT = '<path d="M21 11.5a8.4 8.4 0 0 1-9 8.4 8.6 8.6 0 0 1-3.8-.9L3 20l1-4.9A8.4 8.4 0 0 1 12 3a8.4 8.4 0 0 1 9 8.5z"/>'
TABS7 = ["概览", "资讯", "赛程", "数据", "阵容", "薪资", "队史"]


def sub_top(title):
    return f'''<div class="sub-top">
      <div class="rbtn">{ic(BACK, 20)}</div>
      <div class="sub-title">{title}</div>
      <div class="top-r"><div class="rbtn">{ic(SHARE, 18)}</div><div class="rbtn">{ic(REFRESH, 18)}</div></div>
    </div>'''


def tabs7_html(active_idx, small=False):
    return f'<div class="tabs7{" small" if small else ""}">' + "".join(
        f'<span class="tpill{" on" if i == active_idx else ""}">{t}</span>' for i, t in enumerate(TABS7)
    ) + "</div>"


def srow_html(active_idx):
    opts = ["最新发布", "热门"]
    return '<div class="srow">' + "".join(
        f'<span class="spill{" on" if i == active_idx else ""}">{t}</span>' for i, t in enumerate(opts)
    ) + f'<span class="ell" style="flex:1;min-width:0;text-align:right;font-size:11px;line-height:15px;color:{T3};margin-left:4px;">按凯尔特人聚合</span></div>'


def news_card(it, team="凯尔特人"):
    cover = f'<img src="{it["localCover"]}" style="width:96px;height:72px;border-radius:10px;object-fit:cover;flex:none;background:rgba(120,120,128,0.10);margin-top:19px;"/>' if it.get("localCover") else ""
    return f'''<div class="g16" style="padding:11px 12px;margin-bottom:11px;display:flex;gap:11px;align-items:flex-start;">
      <div style="flex:1;min-width:0;">
        <div style="display:flex;align-items:center;gap:4px;height:15px;margin-bottom:4px;">
          <img src="assets/bos.png" style="width:13px;height:13px;object-fit:contain;flex:none;"/>
          <span style="font-size:11px;line-height:15px;font-weight:600;color:{ACCENT};flex:none;">{team}</span>
          <span class="ell" style="font-size:11px;line-height:15px;color:{T3};">· 虎扑篮球资讯</span>
        </div>
        <div style="font-size:15px;line-height:20px;font-weight:600;color:{INK};display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden;">{it["title"]}</div>
        <div class="ell" style="font-size:12px;line-height:17px;color:{T2};margin-top:3px;">{it["excerpt"]}</div>
        <div style="display:flex;align-items:center;gap:12px;margin-top:6px;">
          <span style="display:flex;align-items:center;gap:4px;flex:none;">{ic(BULB, 13, GOLD, 1.8)}<span style="font-size:12px;line-height:16px;color:{T2};font-variant-numeric:tabular-nums;">{it["lights"]}</span></span>
          <span style="display:flex;align-items:center;gap:4px;flex:none;">{ic(CHAT, 13, T2, 1.8)}<span style="font-size:12px;line-height:16px;color:{T2};font-variant-numeric:tabular-nums;">{it["replies"]}</span></span>
          <span style="flex:1;"></span>
          <span style="flex:none;font-size:12px;line-height:16px;color:{T3};">{it["time"]}</span>
        </div>
      </div>
      {cover}
    </div>'''


NEWS = json.load(open(os.path.join(HERE, "assets/news_posts.json"), encoding="utf-8"))


def s01():
    cards = "".join(news_card(x) for x in NEWS["new"]["items"][:7])
    return sub_top("凯尔特人") + f'''
    <div style="position:absolute;left:0;right:0;top:80px;height:56px;padding:0 16px;background:#F2F2F7;display:flex;align-items:center;">
      {tabs7_html(1)}
    </div>
    <div style="position:absolute;left:16px;right:16px;top:138px;">
      <div style="display:flex;align-items:center;padding:0 4px 7px;">
        <span style="font-size:11px;line-height:15px;color:{T3};">来源：虎扑「篮球资讯」官方新闻（仅限官方账号发布）</span>
      </div>
      {srow_html(0)}
    </div>
    <div style="position:absolute;left:16px;right:16px;top:212px;max-height:616px;overflow:hidden;">
      {cards}
    </div>'''


def s02():
    tabs_old6 = ["概览", "赛程", "数据", "阵容", "薪资", "队史"]
    lens_html = '<div class="lens6"><div class="lens6-thumb"></div>' + "".join(
        f'<div class="lens6-c" style="{"color:#C11010;font-weight:600;" if i == 0 else ""}">{t}</div>' for i, t in enumerate(tabs_old6)
    ) + "</div>"
    hot_cards = "".join(news_card(x) for x in NEWS["hot"]["items"][:3])
    return f'''
    <div style="position:absolute;left:16px;right:16px;top:26px;">
      <div style="font-size:20px;line-height:26px;font-weight:700;color:{INK};">球队资讯规则与热门预览</div>
      <div style="font-size:12px;line-height:17px;color:{T2};margin-top:3px;">NBA 30 队用新 7 胶囊，新闻取自官方篮球资讯板块</div>

      <div class="g20" style="margin-top:10px;padding:11px 12px;">
        <div style="font-size:13px;line-height:18px;font-weight:600;color:{INK};">① NBA 球队刚进详情页：默认仍选「概览」，落点不变</div>
        <div style="font-size:11px;line-height:16px;color:{T3};margin:2px 0 6px;">点「资讯」切到官方新闻列表，各页签独立记忆滚动位置</div>
        <div style="background:#F2F2F7;border-radius:14px;padding:4px 10px;">
          {tabs7_html(0, small=True)}
        </div>
        <div style="margin-top:8px;height:42px;border-radius:12px;background:rgba(120,120,128,0.08);display:flex;align-items:center;justify-content:center;font-size:12px;color:{T2};">
          下方原「概览」页所有卡片与内容完全不变（示意占位）
        </div>
      </div>

      <div class="g20" style="margin-top:10px;padding:11px 12px;">
        <div style="font-size:13px;line-height:18px;font-weight:600;color:{INK};">② 非 NBA 球队（如阿森纳）：保持原 6 页签不动</div>
        <div style="margin-top:8px;">{lens_html}</div>
      </div>

      <div class="g20" style="margin-top:10px;padding:11px 12px;">
        <div style="font-size:13px;line-height:18px;font-weight:600;color:{INK};">③ 资讯页切到「热门」排序（真实热门官方新闻）</div>
        <div style="margin-top:8px;margin-bottom:10px;">{srow_html(1)}</div>
        {hot_cards}
      </div>
    </div>'''


if __name__ == "__main__":
    from PIL import Image
    for fname, fn in [
        ("01_球队详情_资讯页签_默认最新发布_1440x3200.png", s01),
        ("02_球队资讯规则与热门预览_1440x3200.png", s02),
    ]:
        out = os.path.join(HERE, fname)
        render_phone(fn(), out, CSS + "\n.bottom-scrim{display:none;}")
        im = Image.open(out)
        print("OK", fname, im.size)
        im.close()
