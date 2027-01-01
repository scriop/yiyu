# -*- coding: utf-8 -*-
import os, sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import build_tradesim as bt

render_phone = bt.render_phone
OUT = bt.OUT
EXTRA_CSS = bt.EXTRA_CSS + "\n.bottom-scrim{display:none;}"

def ds_card(title, body, sub_items=None):
    return f'''
    <div class="glass-card" style="border-radius:26px;padding:15px 16px;">
      <div style="font-size:17px;line-height:22px;font-weight:600;color:#10141F;">{title}</div>
      <div style="font-size:14px;line-height:21px;color:#10141F;margin-top:8px;">{body}</div>
    </div>'''

# 11 数据来源页 上半（卡 1–3 完整）
s11 = bt.sub_top("数据来源") + f'''
<div class="page" style="top:100px;display:flex;flex-direction:column;gap:12px;">
  {ds_card("社区与文字直播", "信息流、板块列表、帖子正文、分页回复与楼中楼、搜索及「篮球资讯」官方板块的球队资讯来自虎扑公开网页与接口；文字直播采用虎扑中文实录（按虎扑比赛日赛程定位实录页）。球员中文名映射参考虎扑统计页与阵容页公开名单。内容版权与商标归虎扑及原作者。")}
  {ds_card("赛程比分与胜率模型", "NBA 赛程比分优先结合 ESPN 公开赛程比分补全，CBA、足球、电竞等来自虎扑公开赛程；赛前模型预测（predictor）与实时/回放胜率（winprobability）来自 ESPN。模型概率仅供参考，不构成结果承诺；未提供时不展示赛前模型。")}
  {ds_card("球队、球员与热区数据", "积分排名（含赛区 13 列）、球员与球队场均榜单、逐场日志、伤停与伤病速览、赛后技术统计来自 ESPN 公开接口；虎扑补充中文名与合同明细，并提供 14 区投篮热区、球员基础/进阶与生涯极值、队史与退役球衣公开数据；散点图坐标来自 ESPN。")}
</div>
'''
render_phone(s11, os.path.join(OUT, "11_数据来源页_上半_社区比赛与球员_1440x3200.png"), EXTRA_CSS)

# 12 数据来源页 下半（卡 4–6 完整 + 更新后 Footer 全部入镜）
s12 = bt.sub_top("数据来源") + f'''
<div class="page" style="top:100px;display:flex;flex-direction:column;gap:11px;">
  {ds_card("交易流言与机器翻译", "官方交易达成记录与 Shams Charania 爆料来自 ESPN 公开交易与专栏接口；英文机器翻译调用 MyMemory 公开翻译接口，译文本地缓存节省配额，仅供参考（球员名优先用虎扑词典）。")}
  {ds_card("交易模拟（薪资与选秀资产）", "按需读取 SalarySwish（salaryswish.com）公开球队台账并缓存：标准/双向人数与薪资、死钱与帽占、工资帽/奢侈税/一土二土空间、硬帽状态、交易特例余额与到期日、未来 7 年选秀权及保护/互换/条件说明。规则公式参考 2023 CBA 公开条款与 Fanspo 公开规则手册（三档匹配、帽下空间、硬帽与禁聚合、Stepien 规则）。模拟结果仅供娱乐参考，以官方公告为准。")}
  {ds_card("版本更新与本机数据", "应用内检查更新匿名只读 Gitee 公开仓库 scrip_shr/release 的版本清单与安装包（不读取个人令牌或 Cookie）。收藏、关注、最近浏览、搜索历史、屏蔽词、阅读位置与备份文件均存于本机私有目录，不上传服务器。")}
  <div style="text-align:center;font-size:12px;line-height:17px;color:#616975;padding:0 10px;margin-top:2px;">一域为非官方第三方客户端，与虎扑、ESPN、MyMemory、SalarySwish、Fanspo 均无隶属、合作或背书关系。</div>
</div>
'''
render_phone(s12, os.path.join(OUT, "12_数据来源页_下半_交易模拟翻译与本地_1440x3200.png"), EXTRA_CSS)

# 13 交易模拟资产更新频率选择弹窗（背景用 05b 列表）
def opt_row(title, sub, selected, last=False):
    bd = "" if last else "border-bottom:0.5px solid rgba(16,20,31,0.07);"
    tick = '<span style="color:#C11010;font-size:17px;font-weight:700;">✓</span>' if selected else ''
    return f'''
    <div style="min-height:52px;padding:7px 0;display:flex;align-items:center;{bd}">
      <div style="flex:1;min-width:0;">
        <div style="font-size:15px;line-height:21px;font-weight:{600 if selected else 500};color:{'#C11010' if selected else '#10141F'};">{title}</div>
        <div style="font-size:11px;line-height:15px;color:#616975;margin-top:1px;">{sub}</div>
      </div>
      <div style="width:24px;text-align:center;flex:none;margin-left:8px;">{tick}</div>
    </div>'''

s13 = bt.s5b + f'''
<div style="position:absolute;inset:0;background:rgba(41,41,58,0.24);z-index:40;"></div>
<div style="position:absolute;left:36px;width:312px;top:222px;border-radius:34px;background:#FAFBFD;border:0.5px solid #CFD8E4;box-shadow:0 16px 40px rgba(16,24,40,0.18);padding:14px;z-index:50;box-sizing:border-box;">
  <div style="padding:6px 8px 0;">
    <div style="font-size:17px;line-height:22px;font-weight:600;color:#10141F;">薪资与选秀资产更新频率</div>
    <div style="font-size:12px;line-height:18px;color:#5A6069;margin-top:6px;">指本地缓存有效间隔，只在打开交易模拟或换队时检查，不会在后台定时唤醒联网。</div>
  </div>
  <div style="padding:8px 8px 0;margin-top:4px;">
    {opt_row("每次进入都刷新", "先显缓存再后台拉新替换，网络最勤快", False)}
    {opt_row("每 6 小时", "交易截止日密集期推荐", False)}
    {opt_row("每 12 小时（默认）", "兼顾新鲜度与省流省电", True)}
    {opt_row("每 24 小时", "每天最多自动拉取一次，最省电", False, True)}
  </div>
  <div style="margin-top:10px;height:44px;border-radius:22px;background:rgba(118,118,128,0.12);color:#10141F;font-size:16px;font-weight:500;display:flex;align-items:center;justify-content:center;">关闭</div>
</div>
'''
render_phone(s13, os.path.join(OUT, "13_交易模拟数据更新频率弹窗_1440x3200.png"), EXTRA_CSS)
print("SOURCES AND REFRESH 3 IMAGES RENDERED")
