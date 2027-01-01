import os, sys, json
sys.path.insert(0, r"C:/3.Personal/huJrs/.kimi-code/skills/yiyu-design-render/scripts")
from render_phone import render_phone

OUT = r"C:/3.Personal/huJrs/prototype/tier1-design"

EXTRA = """
.bottom-scrim{display:none;}
.text2{color:#5A6069;}
"""
AD = "#C11010"

BACK_SVG = '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#10141F" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="m14 6-6 6 6 6"/></svg>'
CHEV_SVG = '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="#8E95A2" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="m9 5 7 7-7 7"/></svg>'
SEARCH_SVG = '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#5A6069" stroke-width="2" stroke-linecap="round"><circle cx="11" cy="11" r="6.5"/><path d="m16 16 4 4"/></svg>'
LIGHT_SVG = '<svg width="11" height="11" viewBox="0 0 24 24" fill="none" stroke="#C9972B" stroke-width="2"><path d="M9 18h6M10 21h4M12 3a6 6 0 0 0-3.5 10.9V17h7v-3.1A6 6 0 0 0 12 3Z"/></svg>'
CHAT_SVG = '<svg width="11" height="11" viewBox="0 0 24 24" fill="none" stroke="#8E95A2" stroke-width="2"><path d="M21 12a8 8 0 0 1-11.6 7.1L4 20l1-5A8 8 0 1 1 21 12Z"/></svg>'

def sub_top(title):
    return f'''
    <div style="position:absolute;left:0;right:0;top:24px;height:56px;padding:0 16px;display:flex;align-items:center;z-index:30;">
      <div class="rbtn">{BACK_SVG}</div>
      <div style="position:absolute;left:76px;right:76px;text-align:center;font-size:17px;line-height:22px;font-weight:600;color:#10141F;white-space:nowrap;">{title}</div>
    </div>'''

# ---------- 01 搜索「浓眉」别名直达 ----------
threads = json.load(open(r'C:/3.Personal/huJrs/prototype/tier1-design/ad_threads.json', encoding='utf-8'))
t1_title, t1_l, t1_r = threads[5][0].strip(), threads[5][1], threads[5][2]  # 勇士浓眉交易超长文全解读！
t2_title, t2_l, t2_r = threads[2][0].strip(), threads[2][1], threads[2][2]

def feed_card(title, l, r, src):
    return f'''
    <div class="glass-card" style="border-radius:20px;padding:13px 14px;">
      <div style="font-size:14px;line-height:20px;font-weight:600;color:#10141F;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical;overflow:hidden;">{title}</div>
      <div style="display:flex;align-items:center;gap:12px;margin-top:8px;font-size:11px;color:#5A6069;">
        <span style="display:inline-flex;align-items:center;gap:4px;">{LIGHT_SVG}{l}</span>
        <span style="display:inline-flex;align-items:center;gap:4px;">{CHAT_SVG}{r}</span>
        <span style="color:#8E95A2;">{src}</span>
      </div>
    </div>'''

seg = '''<div style="height:40px;border-radius:20px;background:rgba(118,118,128,0.12);padding:3px;display:flex;gap:3px;">
  <div style="flex:1;border-radius:17px;background:#F9FAFD;color:#C11010;font-weight:600;font-size:13px;display:flex;align-items:center;justify-content:center;box-shadow:0 1px 3px rgba(16,24,32,0.06);">全部</div>
  <div style="flex:1;border-radius:17px;color:#10141F;font-weight:500;font-size:13px;display:flex;align-items:center;justify-content:center;">球队·球员</div>
  <div style="flex:1;border-radius:17px;color:#10141F;font-weight:500;font-size:13px;display:flex;align-items:center;justify-content:center;">帖子</div>
</div>'''

s1_html = f'''
<div style="position:absolute;left:0;right:0;top:24px;height:64px;padding:0 12px;display:flex;align-items:center;gap:8px;z-index:30;">
  <div class="rbtn">{BACK_SVG}</div>
  <div style="flex:1;min-width:0;height:44px;border-radius:22px;background:rgba(249,250,253,0.96);border:1px solid #C4D0E2;padding:0 14px;display:flex;align-items:center;gap:8px;">
    {SEARCH_SVG}
    <span style="font-size:17px;font-weight:500;color:#10141F;">浓眉</span>
  </div>
  <div style="flex:none;font-size:16px;font-weight:500;color:#C11010;padding:0 4px;">搜索</div>
</div>
<div style="position:absolute;left:16px;right:16px;top:104px;">
  {seg}
  <div style="font-size:13px;font-weight:600;color:#5A6069;margin:14px 0 6px 4px;">球员</div>
  <div class="glass-card26" style="overflow:hidden;">
    <div style="min-height:68px;padding:0 16px;display:flex;align-items:center;">
      <img src="assets/ad_davis.png" style="width:44px;height:44px;border-radius:22px;object-fit:cover;object-position:top center;background:#EEF1F6;flex:none;" />
      <div style="width:12px;flex:none;"></div>
      <div style="flex:1;min-width:0;">
        <div style="font-size:16px;line-height:22px;font-weight:500;color:#10141F;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">安东尼·戴维斯</div>
        <div style="font-size:12px;line-height:18px;margin-top:2px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;"><span style="color:#C11010;font-weight:600;">外号「浓眉」</span><span style="color:#5A6069;"> · 勇士 · 场均 24.2 分</span></div>
      </div>
      <div style="margin-left:8px;flex:none;">{CHEV_SVG}</div>
    </div>
  </div>
  <div style="font-size:13px;font-weight:600;color:#5A6069;margin:14px 0 6px 4px;">帖子</div>
  <div style="display:flex;flex-direction:column;gap:12px;">
    {feed_card(t1_title, t1_l, t1_r, '步行街')}
    {feed_card(t2_title, t2_l, t2_r, '篮球资讯')}
  </div>
  <div style="margin-top:16px;text-align:center;font-size:11px;line-height:16px;color:#8E95A2;">外号匹配仅用于球员直达 · 同一球员自动去重</div>
</div>'''
render_phone(s1_html, os.path.join(OUT, "01_绰号搜索直达_1440x3200.png"), EXTRA)

# ---------- 02 数据清理中心底部入口卡 ----------
def switch_on():
    return '<div style="width:44px;height:26px;border-radius:13px;background:#C11010;position:relative;flex:none;"><div style="position:absolute;left:20px;top:2px;width:22px;height:22px;border-radius:11px;background:#FFFFFF;"></div></div>'

def check_dot():
    return '<div style="width:22px;height:22px;border-radius:11px;background:#C11010;display:flex;align-items:center;justify-content:center;color:#FFF;font-size:12px;flex:none;">✓</div>'

def safe_row(name, size, last=False):
    bd = '' if last else 'border-bottom:0.5px solid rgba(16,20,31,0.07);'
    return f'<div style="height:44px;display:flex;align-items:center;padding:0 16px;{bd}"><div style="margin-right:10px;">{check_dot()}</div><span style="font-size:14px;color:#10141F;">{name}</span><span style="margin-left:auto;font-size:13px;color:#5A6069;margin-right:12px;">{size}</span>{switch_on()}</div>'

def empty_circle():
    return '<div style="width:22px;height:22px;border-radius:11px;border:1.5px solid rgba(142,149,162,0.5);flex:none;"></div>'

def caution_row(name, sub, size, last=False):
    bd = '' if last else 'border-bottom:0.5px solid rgba(16,20,31,0.07);'
    return f'<div style="min-height:60px;display:flex;align-items:center;padding:10px 16px;{bd}"><div style="margin-right:12px;">{empty_circle()}</div><div style="flex:1;min-width:0;"><div style="font-size:14px;font-weight:500;color:#10141F;">{name}</div><div style="font-size:11.5px;color:#8E95A2;margin-top:2px;">{sub}</div></div><span style="font-size:13px;color:#5A6069;margin-left:8px;flex:none;">{size}</span></div>'

TAB_ICONS = [
    '<path d="M3.5 10.2 12 3.4l8.5 6.8v9.1a1.7 1.7 0 0 1-1.7 1.7H5.2a1.7 1.7 0 0 1-1.7-1.7Z"/>',
    '<path d="M7 4h10v5.5a5 5 0 0 1-10 0Z" fill="none"/><path d="M12 14.5V19m-4 1.5h8" fill="none"/>',
    '<path d="M4 20h16M7.5 16.5v-5m4.5 5V7m4.5 9.5V4" fill="none"/>',
    '<rect x="4" y="4" width="6" height="6" rx="2"/><rect x="14" y="4" width="6" height="6" rx="2"/><rect x="4" y="14" width="6" height="6" rx="2"/><rect x="14" y="14" width="6" height="6" rx="2"/>',
    '<circle cx="12" cy="8" r="3.6"/><path d="M4.8 20c.8-3.5 3.6-5.4 7.2-5.4s6.4 1.9 7.2 5.4" fill="none"/>',
]
def bottom_bar(active_idx):
    cells = []
    for i, lb in enumerate(["首页", "比赛", "数据", "专区", "我的"]):
        on = i == active_idx
        col = "#C11010" if on else "#10141F"
        bg = "background:#F9FAFD;box-shadow:0 0 0 0.5px #E2E7F0;" if on else ""
        ic = TAB_ICONS[i].replace(' fill="none"', '')
        fa = 'fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round"'
        cells.append(f'<div style="flex:1;height:50px;margin:4px;border-radius:25px;display:flex;flex-direction:column;align-items:center;justify-content:center;gap:3px;color:{col};{bg}"><svg width="20" height="20" viewBox="0 0 24 24" {fa}>{ic}</svg><span style="font-size:10.5px;line-height:13px;font-weight:{600 if on else 500};">{lb}</span></div>')
    return f'<div style="position:absolute;left:16px;right:16px;bottom:20px;height:62px;border-radius:31px;background:rgba(249,250,253,0.97);border:0.5px solid #C4D0E2;box-shadow:0 2px 8px rgba(30,40,60,0.06);display:flex;align-items:center;z-index:25;">{"".join(cells)}</div>'

def me_group(caption, rows_html):
    return f'<div style="margin-bottom:14px;"><div style="font-size:13px;line-height:18px;font-weight:600;color:#5A6069;margin:0 0 8px 4px;">{caption}</div><div style="display:flex;flex-direction:column;gap:8px;">{rows_html}</div></div>'

def me_row_card(title, detail, highlight=False):
    det = f'<span style="font-size:17px;color:#5A6069;margin-left:8px;white-space:nowrap;">{detail}</span>' if detail else ''
    ring = 'outline:1.5px solid #C11010;outline-offset:2px;' if highlight else ''
    return f'''<div class="glass-card" style="border-radius:20px;{ring}">
      <div style="height:52px;padding:0 16px;display:flex;align-items:center;">
        <span style="font-size:17px;line-height:22px;color:#10141F;flex:1;min-width:0;">{title}</span>{det}<div style="margin-left:6px;flex:none;">{CHEV_SVG}</div>
      </div>
    </div>'''

s2_html = f'''
<div style="position:absolute;left:0;right:0;top:24px;height:56px;padding:0 16px;display:flex;align-items:center;">
  <span style="font-size:24px;font-weight:700;color:#10141F;">我的</span>
</div>
<div style="position:absolute;left:16px;right:16px;top:92px;">
  {me_group("外观与展示", me_row_card("外观与液态玻璃", "浅色玻璃") + me_row_card("首页顶栏展示", "2 个频道"))}
  {me_group("数据与存储", me_row_card("本地备份与恢复", "", True) + me_row_card("数据清理中心", "管理本地缓存")) + '<div style="margin:-6px 0 14px 4px;font-size:11px;line-height:16px;color:#8E95A2;">红框仅标注新增入口位置，实机无描边；两张卡各自独立一镜到底展开</div>'}
  {me_group("关于", me_row_card("关于", "") + '<div style="text-align:center;font-size:13px;color:#8E95A2;margin-top:12px;">一域 · 不止于比赛</div>')}
</div>
''' + bottom_bar(4)
render_phone(s2_html, os.path.join(OUT, "02_我的页备份入口一镜到底_1440x3200.png"), EXTRA)

# ---------- 03 本地备份与恢复主页 ----------
def kv_row(k, v, last=False):
    bd = '' if last else 'border-bottom:0.5px solid rgba(16,20,31,0.07);'
    return f'<div style="height:40px;display:flex;align-items:center;{bd}"><span style="font-size:14px;color:#10141F;">{k}</span><span style="margin-left:auto;font-size:13px;color:#5A6069;">{v}</span></div>'

def primary_btn(text):
    return f'<div style="height:44px;border-radius:22px;background:#C11010;color:#FFFFFF;font-size:15px;font-weight:600;display:flex;align-items:center;justify-content:center;">{text}</div>'

def secondary_btn(text):
    return f'<div style="height:44px;border-radius:22px;background:rgba(118,118,128,0.12);color:#10141F;font-size:15px;font-weight:500;display:flex;align-items:center;justify-content:center;">{text}</div>'

page_inner = f'''
<div class="glass-card" style="padding:14px 16px;border-radius:20px;">
  <div style="font-size:13px;line-height:20px;color:#5A6069;">把关注、收藏与偏好打包成一个本地文件，可保存到系统目录或发送给另一台手机，全程不上传服务器。</div>
</div>
<div class="glass-card" style="padding:14px 16px;border-radius:20px;">
  <div style="font-size:15px;line-height:20px;font-weight:600;margin-bottom:6px;">将备份的内容</div>
  {kv_row("关注球队与球员", "1 队 · 2 人")}
  {kv_row("我的收藏与最近浏览", "12 帖 · 66 项")}
  {kv_row("搜索历史与标题屏蔽词", "本机全部")}
  {kv_row("开赛 / 完赛 / 交易提醒", "恢复后自动重排")}
  {kv_row("外观主题与联赛显示", "含液态玻璃设置", True)}
</div>
<div class="glass-card" style="padding:14px 16px;border-radius:20px;">
  <div style="font-size:15px;font-weight:600;margin-bottom:5px;">导出备份</div>
  <div style="font-size:12px;line-height:18px;color:#5A6069;margin-bottom:12px;">生成带日期命名的 .json 文件，保存位置由你选择。</div>
  {primary_btn("导出备份文件")}
</div>
<div class="glass-card" style="padding:14px 16px;border-radius:20px;">
  <div style="font-size:15px;font-weight:600;margin-bottom:5px;">从备份恢复</div>
  <div style="font-size:12px;line-height:18px;color:#5A6069;margin-bottom:12px;">选择此前导出的 .json 文件，先预览内容再确认写入。</div>
  {secondary_btn("选择备份文件 (.json)")}
</div>
<div style="font-size:11px;line-height:16px;color:#8E95A2;padding:0 4px;">首次启动免责同意状态、安装包与相册已存图片不包含在备份内。</div>
'''
s3_html = sub_top("本地备份与恢复") + f'<div style="position:absolute;left:16px;right:16px;top:98px;display:flex;flex-direction:column;gap:12px;">{page_inner}</div>'
render_phone(s3_html, os.path.join(OUT, "03_本地备份恢复页_1440x3200.png"), EXTRA)

# ---------- 04 导入预览确认弹窗 ----------
def radio_row(title, sub, on, last=False):
    mb = '' if last else 'margin-bottom:8px;'
    ring = '<div style="width:20px;height:20px;border-radius:10px;background:#C11010;display:flex;align-items:center;justify-content:center;flex:none;"><div style="width:8px;height:8px;border-radius:4px;background:#FFF;"></div></div>' if on else '<div style="width:20px;height:20px;border-radius:10px;border:1.5px solid #B8C2CF;background:#FFF;flex:none;"></div>'
    return f'<div style="{mb}border:1px solid #D8DFE8;border-radius:16px;padding:10px 12px;display:flex;align-items:center;background:rgba(255,255,255,0.9);"><div style="margin-right:10px;">{ring}</div><div style="flex:1;min-width:0;"><div style="font-size:14px;font-weight:600;color:#10141F;">{title}</div><div style="font-size:11.5px;line-height:16px;color:#5A6069;margin-top:2px;">{sub}</div></div></div>'

dialog_html = '''
<div style="position:absolute;left:0;right:0;top:0;bottom:0;background:rgba(20,24,34,0.28);z-index:35;"></div>
<div style="position:absolute;left:32px;right:32px;top:188px;background:#FAFBFD;border-radius:28px;box-shadow:0 20px 48px rgba(16,24,40,0.22);padding:20px;z-index:40;">
  <div style="font-size:17px;line-height:22px;font-weight:600;color:#10141F;">确认恢复备份？</div>
  <div style="background:rgba(118,118,128,0.09);border-radius:16px;padding:10px 12px;margin-top:12px;">
    <div style="display:flex;justify-content:space-between;font-size:12px;line-height:20px;"><span style="color:#5A6069;">备份时间</span><span style="color:#10141F;font-weight:500;">2026-12-31 20:15</span></div>
    <div style="display:flex;justify-content:space-between;font-size:12px;line-height:20px;"><span style="color:#5A6069;">App 版本</span><span style="color:#10141F;font-weight:500;">v1.1.1</span></div>
    <div style="display:flex;justify-content:space-between;font-size:12px;line-height:20px;"><span style="color:#5A6069;">文件内容</span><span style="color:#10141F;font-weight:500;">关注 1队·2人 · 收藏 12帖</span></div>
  </div>
  <div style="font-size:13px;font-weight:600;color:#10141F;margin:14px 0 8px;">恢复方式</div>
  ''' + radio_row("合并去重（推荐）", "保留本机现有数据，重复项自动合并", True) + radio_row("完全覆盖", "清空对应列表后写入备份内容", False, True) + '''
  <div style="display:flex;gap:10px;margin-top:18px;">
    <div style="flex:1;height:44px;border-radius:22px;background:rgba(118,118,128,0.12);color:#10141F;font-size:15px;font-weight:500;display:flex;align-items:center;justify-content:center;">取消</div>
    <div style="flex:1;height:44px;border-radius:22px;background:#C11010;color:#FFFFFF;font-size:15px;font-weight:600;display:flex;align-items:center;justify-content:center;">确认恢复</div>
  </div>
</div>'''
s4_html = s3_html + dialog_html
render_phone(s4_html, os.path.join(OUT, "04_导入预览确认弹窗_1440x3200.png"), EXTRA)

# ---------- 05 桌面长按快捷方式示意 ----------
def sc_row(svg, label, last=False):
    bd = '' if last else 'border-bottom:0.5px solid rgba(16,20,31,0.07);'
    return f'<div style="height:52px;padding:0 16px;display:flex;align-items:center;gap:12px;{bd}"><div style="width:22px;display:flex;align-items:center;justify-content:center;flex:none;">{svg}</div><span style="font-size:15px;font-weight:500;color:#10141F;">{label}</span></div>'

ic_cal = '<svg width="21" height="21" viewBox="0 0 24 24" fill="none" stroke="#C11010" stroke-width="1.9" stroke-linecap="round"><rect x="4" y="5" width="16" height="15" rx="3"/><path d="M8 3v4M16 3v4M4 10h16"/></svg>'
ic_sch = '<svg width="21" height="21" viewBox="0 0 24 24" fill="none" stroke="#C11010" stroke-width="2" stroke-linecap="round"><circle cx="11" cy="11" r="6.5"/><path d="m16 16 4 4"/></svg>'
ic_tr = '<svg width="21" height="21" viewBox="0 0 24 24" fill="none" stroke="#C11010" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M4 8h15l-4-4M20 16H5l4 4"/></svg>'
ic_inj = '<svg width="21" height="21" viewBox="0 0 24 24" fill="none" stroke="#C11010" stroke-width="2.4" stroke-linecap="round"><path d="M12 5v14M5 12h14"/></svg>'

def dummy_icon(label, color):
    return f'<div style="width:64px;display:flex;flex-direction:column;align-items:center;gap:5px;"><div style="width:56px;height:56px;border-radius:14px;background:{color};opacity:0.85;box-shadow:0 4px 10px rgba(30,40,80,0.10);"></div><span style="font-size:10px;color:#3A4150;">{label}</span></div>'

s5_wallpaper = '''
<div style="position:absolute;left:0;right:0;top:0;bottom:0;z-index:0;background:linear-gradient(160deg,#CFE0F5 0%,#E8DDF2 38%,#F7E5E6 68%,#D9EFE7 100%);"></div>
<div style="position:absolute;left:16px;right:16px;top:62px;display:flex;justify-content:space-around;z-index:5;">
  <div style="width:68px;display:flex;flex-direction:column;align-items:center;gap:6px;">
    <img src="assets/logo.png" style="width:68px;height:68px;border-radius:17px;box-shadow:0 8px 22px rgba(30,40,70,0.24);transform:scale(1.04);" />
    <span style="font-size:11px;font-weight:600;color:#2A3140;">一域</span>
  </div>
''' + dummy_icon("相册", "#F5B9C4") + dummy_icon("地图", "#A8D8B9") + dummy_icon("设置", "#BFC9D8") + '''
</div>
<div style="position:absolute;left:16px;right:16px;top:440px;display:flex;justify-content:space-around;z-index:5;">
''' + dummy_icon("浏览器", "#9CC2EE") + dummy_icon("时钟", "#F6D7A8") + dummy_icon("笔记", "#D8BFF0") + dummy_icon("天气", "#A9D9EE") + '''
</div>
<div style="position:absolute;left:68px;top:166px;width:248px;background:rgba(252,253,255,0.96);border-radius:26px;border:1px solid rgba(255,255,255,0.95);box-shadow:0 18px 44px rgba(20,30,60,0.20);overflow:hidden;z-index:20;">
''' + sc_row(ic_cal, "比赛与赛程") + sc_row(ic_sch, "搜索球员") + sc_row(ic_tr, "交易与流言") + sc_row(ic_inj, "伤病速览", True) + '''
</div>
<div style="position:absolute;left:20px;right:20px;bottom:88px;z-index:20;background:rgba(255,255,255,0.76);border:1px solid rgba(255,255,255,0.95);border-radius:20px;padding:14px 16px;text-align:center;">
  <div style="font-size:13px;font-weight:600;color:#10131A;">长按桌面「一域」图标呼出快捷菜单</div>
  <div style="font-size:11.5px;line-height:17px;color:#5A6069;margin-top:5px;">菜单外观由系统桌面（Launcher）渲染，此处以液态玻璃风格示意内容与图标。</div>
</div>'''
# z-index for home bar is 60 already; wallpaper z0 fine
render_phone(s5_wallpaper, os.path.join(OUT, "05_桌面长按快捷方式示意_1440x3200.png"), EXTRA)
print("ALL 5 TIER1 IMAGES RENDERED")
