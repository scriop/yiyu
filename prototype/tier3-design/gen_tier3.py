# -*- coding: utf-8 -*-
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, r"C:/3.Personal/huJrs/.kimi-code/skills/yiyu-design-render/scripts")
from render_phone import render_phone, tabbar

ACCENT = "#C11010"
INK = "#10141F"
T2 = "#5A6069"
T3 = "#8A9099"
RING = "#C4D0E2"

CSS = """
.sub-top { position:absolute; left:0; right:0; top:24px; height:56px; padding:0 16px; display:flex; align-items:center; z-index:30; background:rgba(242,242,247,0.96); }
.sub-title { position:absolute; left:72px; right:72px; text-align:center; font-size:17px; line-height:22px; font-weight:600; color:#10141F; white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.rbtn2 { width:44px; height:44px; border-radius:22px; background:#F9FAFD; border:1px solid #C4D0E2; display:inline-flex; align-items:center; justify-content:center; flex:none; }
.g20 { background:rgba(255,255,255,0.97); border:0.5px solid #CFD8E4; border-radius:20px; }
.g26 { background:rgba(255,255,255,0.97); border:0.5px solid #CFD8E4; border-radius:26px; }
.ell { white-space:nowrap; overflow:hidden; text-overflow:ellipsis; }
.hl { height:0.5px; background:rgba(196,208,226,0.75); }
.cap { font-size:13px; font-weight:500; color:#8A9099; margin:12px 4px 6px; line-height:18px; }
.foot { font-size:11.5px; line-height:17px; color:#8A9099; margin:6px 6px 0; }
.sw { width:44px; height:26px; border-radius:13px; background:#C11010; position:relative; flex:none; }
.sw i { position:absolute; top:2px; left:20px; width:22px; height:22px; border-radius:11px; background:#fff; box-shadow:0 1px 3px rgba(0,0,0,0.18); }
.ck { width:22px; height:22px; border-radius:11px; background:#C11010; color:#fff; font-size:12px; font-weight:700; display:flex; align-items:center; justify-content:center; flex:none; }
.ck.off { background:transparent; border:1.5px solid #B8C2D0; }
.seg { height:44px; background:rgba(118,118,128,0.13); border-radius:22px; padding:4px; display:flex; }
.seg-c { flex:1; border-radius:18px; display:flex; align-items:center; justify-content:center; font-size:13px; font-weight:500; color:#5A6069; }
.seg-c.on { background:#F9FAFD; color:#C11010; font-weight:600; box-shadow:0 1px 3px rgba(16,24,32,0.08); }
"""

def ic(inner, size=20, color="currentColor", sw=1.8):
    return f'<svg width="{size}" height="{size}" viewBox="0 0 24 24" fill="none" stroke="{color}" stroke-width="{sw}" stroke-linecap="round" stroke-linejoin="round" style="flex:none">{inner}</svg>'

BACK = '<path d="M14.5 5.5 8 12l6.5 6.5"/>'
CHEV = '<path d="M9.5 6 15.5 12l-6 6"/>'

def sub_top(title, right=""):
    return f'<div class="sub-top"><div class="rbtn2">{ic(BACK)}</div><div class="sub-title">{title}</div><div style="margin-left:auto;">{right}</div></div>'

def nav_row(label, val="", divider=True, last=False, highlight=False):
    b = "" if last else f'<div class="hl" style="margin-left:16px;"></div>'
    bg = "background:rgba(193,16,16,0.05);border-radius:16px;" if highlight else ""
    return f'<div style="height:52px;display:flex;align-items:center;justify-content:space-between;padding:0 16px;{bg}"><span style="font-size:17px;color:{INK};">{label}</span><span style="display:flex;align-items:center;gap:5px;color:{T3};font-size:15px;">{f"<span>{val}</span>" if val else ""}{ic(CHEV, 15)}</span></div>{b}'

# 01 关于页
def s01():
    html = sub_top("关于") + f'''
    <div style="position:absolute;left:16px;right:16px;top:96px;">
      <div class="g26" style="padding:14px 16px;display:flex;align-items:center;margin-bottom:14px;">
        <img src="assets/brand_logo.png" style="width:52px;height:52px;border-radius:13px;margin-right:12px;flex:none;object-fit:contain;"/>
        <div style="flex:1;"><div style="font-size:19px;font-weight:700;">一域</div><div style="font-size:12.5px;color:{T2};margin-top:2px;">OneField · 不止于比赛</div></div>
        <span style="font-size:14px;color:{T2};">v1.1.0</span>
      </div>

      <div class="cap" style="margin-top:0;">版本与更新</div>
      <div class="g26">
        {nav_row("检查更新")}
        {nav_row("当前版本日志", "v1.1.0")}
        <div style="height:52px;display:flex;align-items:center;justify-content:space-between;padding:0 16px;"><span style="font-size:17px;color:{INK};">自动检查更新</span><div class="sw"><i></i></div></div>
      </div>
      <div class="foot">安装包下载自 Gitee 发布仓库；检测与下载不读取账号 Cookie。</div>

      <div class="cap">数据与存储</div>
      <div class="g26">
        {nav_row("数据清理中心", "管理本地缓存", last=True)}
      </div>
      <div class="foot">只清理网络与图片缓存；不删除收藏、关注、提醒与偏好设置。</div>

      <div class="cap">信息与条款</div>
      <div class="g26">
        {nav_row("数据来源")}
        {nav_row("用户协议")}
        {nav_row("免责声明")}
        {nav_row("隐私政策")}
        {nav_row("开放源代码许可", last=True)}
      </div>
      <div class="foot">一域为非官方第三方客户端，与虎扑、ESPN 均无隶属、合作或背书关系。</div>
    </div>
    '''
    return html

# 02 数据清理中心
def clean_row(title, sub, size, checked=True, last=False):
    b = "" if last else '<div class="hl" style="margin-left:46px;"></div>'
    return f'''<div style="min-height:58px;display:flex;align-items:center;padding:8px 14px;gap:10px;">
      <div class="ck{" off" if not checked else ""}">{"✓" if checked else ""}</div>
      <div style="flex:1;min-width:0;"><div class="ell" style="font-size:14px;font-weight:600;color:{INK};">{title}</div><div class="ell" style="font-size:11px;color:{T3};margin-top:2px;">{sub}</div></div>
      <span style="font-size:12px;color:{T2};font-variant-numeric:tabular-nums;flex:none;margin-left:6px;">{size}</span>
    </div>{b}'''

def s02():
    return sub_top("数据清理中心") + f'''
    <div style="position:absolute;left:16px;right:16px;top:100px;">
      <div class="g20" style="height:52px;padding:0 16px;display:flex;align-items:center;justify-content:space-between;">
        <span style="font-size:15px;font-weight:600;">本机缓存总占用</span>
        <span style="font-size:14px;color:{T2};font-variant-numeric:tabular-nums;">142.7 MB</span>
      </div>

      <div class="cap" style="display:flex;justify-content:space-between;"><span>放心清理</span><span style="font-weight:400;font-size:11px;">默认勾选</span></div>
      <div class="g20">
        {clean_row("图片缓存", "球员头像、球队 logo 与帖子图片", "64.8 MB", True)}
        {clean_row("比赛数据缓存", "赛程、实时比分与胜率模型数据", "38.2 MB", True)}
        {clean_row("球员与球队资料缓存", "详情、场均、热图与合同数据", "21.6 MB", True)}
        {clean_row("帖子与交易页面缓存", "帖子网页、专区列表与交易记录缓存", "3.8 MB", True, last=True)}
        <div style="padding:8px 14px 12px;">
          <div style="height:44px;border-radius:22px;background:#C11010;color:#fff;font-size:14px;font-weight:600;display:flex;align-items:center;justify-content:center;">清理所选 128.4 MB</div>
        </div>
      </div>

      <div class="cap" style="display:flex;justify-content:space-between;"><span>谨慎清理</span><span style="font-weight:400;font-size:11px;">默认不勾选</span></div>
      <div class="g20">
        {clean_row("机器翻译缓存", "已译中文缓存，重翻再耗配额", "4.1 MB", False)}
        {clean_row("海报临时分享文件", "分享临时 PNG，不含相册原图", "10.2 MB", False, last=True)}
        <div style="padding:8px 14px 12px;">
          <div style="height:44px;border-radius:22px;background:rgba(118,118,128,0.12);color:{INK};font-size:14px;font-weight:600;display:flex;align-items:center;justify-content:center;">清理谨慎项</div>
        </div>
      </div>

      <div style="margin:10px 4px 0;padding:10px 12px;border-radius:14px;background:rgba(46,158,91,0.08);font-size:11px;line-height:17px;color:#2B7A4B;">
        安全保障：所有清理项仅删除对应网络/图片缓存目录，绝不会删除我的收藏、最近浏览、关注、全部提醒设置、屏蔽词、阅读位置与外观偏好；点「谨慎清理」会先弹不可撤销确认框。
      </div>
    </div>'''

# 03 当前版本日志
def log_group(title, dot_color, items):
    li = "".join(f'<div style="font-size:13.5px;line-height:21px;color:{INK};margin-top:5px;padding-left:2px;">· {t}</div>' for t in items)
    return f'<div style="margin-top:12px;"><div style="display:flex;align-items:center;gap:6px;font-size:14px;font-weight:700;color:{INK};"><span style="width:7px;height:7px;border-radius:4px;background:{dot_color};display:inline-block;"></span>{title}</div>{li}</div>'

def s03():
    return sub_top("当前版本日志") + f'''
    <div style="position:absolute;left:16px;right:16px;top:100px;">
      <div class="seg" style="margin-bottom:12px;">
        <div class="seg-c on">当前版本</div>
        <div class="seg-c">全部历史版本</div>
      </div>
      <div class="g20" style="padding:14px 16px 16px;">
        <div style="display:flex;align-items:center;justify-content:space-between;">
          <span style="font-size:19px;font-weight:800;color:{ACCENT};">v1.1.0</span>
          <span style="font-size:12px;color:{T3};">2026-12-30 发布</span>
        </div>
        <div style="display:flex;align-items:center;gap:6px;margin-top:6px;">
          <span style="font-size:11px;color:{ACCENT};background:rgba(193,16,16,0.09);padding:2px 7px;border-radius:7px;font-weight:600;">当前安装版本</span>
          <span style="font-size:11px;color:{T3};">内置离线日志 · 无需联网</span>
        </div>
        {log_group("新增", "#C11010", [
            "季后赛模拟对阵：「数据」页 NBA 球队排名下方入口，支持计入附加赛（首轮第 7/8 位显示待定）、点击进球队详情与分享带队徽海报",
            "球员数据榜新增场均三分、投篮/三分/罚球命中率与上场时间，共 10 项指标",
            "球员榜 Top 10 分享海报：前三名红圆徽、圆头像、数据比例条",
        ])}
        {log_group("优化", "#2F6FED", [
            "球员榜筛选改为单行横滑胶囊，切换指标不改变横向滚动位置",
            "比赛与帖子顶栏「分享在左」统一，四处自定义入口图标统一规范",
            "海报保存成功或拉起分享后自动关闭预览退回上一页",
        ])}
        {log_group("修复", "#2E9E5B", [
            "修复帖子分享海报正文合并与截断：保留原帖段落换行、标题正文完整放全、海报高度自适应",
        ])}
      </div>
      <div class="foot">切换到「全部历史版本」可按 v1.0.10、v1.0.9… 倒序列出各版本完整「新增 / 优化 / 修复」分组。</div>
    </div>'''

# 04 两队数据对比扩充（活塞 115 vs 鹈鹕 97 真实 17 项，与 TeamStatsCompareCard 同款斜纹/实色条）
ROWS17 = [
    ("投篮命中率", "48%", "43%", "(38-80)", "(33-77)", True),
    ("三分命中率", "42%", "27%", "(15-36)", "(4-15)", True),
    ("罚球命中率", "86%", "64%", "(24-28)", "(27-42)", True),
    ("内线得分", "42", "54", "", "", False),
    ("快攻得分", "22", "16", "", "", False),
    ("总篮板", "39", "41", "", "", False),
    ("助攻", "28", "20", "", "", False),
    ("抢断", "11", "12", "", "", False),
    ("盖帽", "10", "2", "", "", False),
    ("进攻篮板", "7", "10", "", "", False),
    ("防守篮板", "32", "31", "", "", False),
    ("失误", "15", "19", "", "", False),
    ("失误失分", "12", "25", "", "", False),
    ("最大领先", "23", "5", "", "", False),
    ("交替领先", "8", "8", "", "", False),
    ("犯规", "30", "22", "", "", False),
    ("技术犯规", "3", "0", "", "", False),
]
HATCH_BG = "background:repeating-linear-gradient(45deg,#1D428A 0 1.2px,transparent 1.2px 4.2px);"

def s04():
    rows_html = ""
    for i, (lb, hv, av, hd, ad, isp) in enumerate(ROWS17):
        hvn, avn = float(hv.rstrip("%")), float(av.rstrip("%"))
        dot = '<span style="color:#C11010;font-size:8px;margin-left:2px;">●</span>' if i >= 9 else ""
        if isp:
            bar = f'''<div style="display:flex;gap:5px;height:6px;margin-top:3px;">
              <div style="flex:1;background:rgba(120,120,128,0.12);border-radius:3px;overflow:hidden;"><div style="{HATCH_BG}width:{hvn:.0f}%;height:100%;"></div></div>
              <div style="flex:1;background:rgba(120,120,128,0.12);border-radius:3px;display:flex;justify-content:flex-end;overflow:hidden;"><div style="width:{avn:.0f}%;background:#0A2240;height:100%;"></div></div>
            </div>'''
        else:
            share = hvn / (hvn + avn) * 100 if (hvn + avn) > 0 else 50
            bar = f'''<div style="display:flex;gap:5px;height:6px;margin-top:3px;">
              <div style="{HATCH_BG}width:calc({share:.1f}% - 2.5px);border-radius:3px;"></div>
              <div style="flex:1;background:#0A2240;border-radius:3px;"></div>
            </div>'''
        rows_html += f'''<div style="padding:2.5px 0;">
          <div style="display:flex;align-items:center;">
            <span style="flex:1;min-width:0;font-size:13.5px;font-weight:700;color:{INK};font-variant-numeric:tabular-nums;">{hv} <span style="font-size:9.5px;font-weight:400;color:{T3};">{hd}</span></span>
            <span style="width:84px;text-align:center;font-size:11px;color:{T2};flex:none;">{lb}{dot}</span>
            <span style="flex:1;min-width:0;text-align:right;font-size:13.5px;font-weight:700;color:{INK};font-variant-numeric:tabular-nums;"><span style="font-size:9.5px;font-weight:400;color:{T3};">{ad}</span> {av}</span>
          </div>
          {bar}
        </div>'''

    return sub_top("比赛详情") + f'''
    <div style="position:absolute;left:16px;right:16px;top:92px;">
      <div class="g20" style="padding:8px 16px;margin-bottom:10px;display:flex;align-items:center;justify-content:space-between;">
        <div style="display:flex;align-items:center;gap:6px;font-size:13px;font-weight:600;"><img src="assets/logo_8.png" style="width:22px;height:22px;object-fit:contain;"/>活塞</div>
        <div style="text-align:center;"><div style="font-size:20px;font-weight:800;line-height:23px;">115 : 97</div><div style="font-size:10px;color:{ACCENT};">已结束</div></div>
        <div style="display:flex;align-items:center;gap:6px;font-size:13px;font-weight:600;">鹈鹕<img src="assets/logo_3.png" style="width:22px;height:22px;object-fit:contain;"/></div>
      </div>
      <div class="g20" style="padding:10px 12px;">
        <div style="font-size:14.5px;font-weight:600;">两队数据对比</div>
        <div style="display:flex;justify-content:space-between;align-items:center;margin:7px 0 6px;height:22px;">
          <div style="display:flex;align-items:center;gap:5px;font-size:11.5px;color:{T2};"><img src="assets/logo_8.png" style="width:18px;height:18px;object-fit:contain;"/><span style="width:11px;height:11px;border-radius:3px;{HATCH_BG}border:0.5px solid #1D428A;"></span>活塞</div>
          <div style="display:flex;align-items:center;gap:5px;font-size:11.5px;color:{T2};">鹈鹕<span style="width:11px;height:11px;border-radius:3px;background:#0A2240;"></span><img src="assets/logo_3.png" style="width:18px;height:18px;object-fit:contain;"/></div>
        </div>
        <div style="height:0.5px;background:rgba(196,208,226,0.8);margin-bottom:2px;"></div>
        {rows_html}
        <div style="font-size:10.5px;color:{T3};margin-top:6px;">命中率按 100% 刻度显示，其余指标按两者数值比例绘制</div>
      </div>
      <div class="foot">标签旁 <span style="color:{ACCENT};">●</span> 为新增 8 项（实机无圆点，行距略收紧以同屏展示）；实机自然下滑，比赛海报同步 17 项。</div>
    </div>'''

if __name__ == "__main__":
    from PIL import Image
    out_dir = HERE
    for fname, fn, css in [
        ("01_关于页_版本日志与清理中心入口_1440x3200.png", s01, ".bottom-scrim{display:none;}"),
        ("02_数据清理中心_页面_1440x3200.png", s02, ".bottom-scrim{display:none;}"),
        ("03_当前版本日志_二级页_1440x3200.png", s03, ".bottom-scrim{display:none;}"),
        ("04_两队数据对比_扩充17项_1440x3200.png", s04, ".bottom-scrim{display:none;}"),
    ]:
        out = os.path.join(out_dir, fname)
        render_phone(fn(), out, CSS + "\n" + css)
        im = Image.open(out)
        print("OK", fname, im.size)
        im.close()
