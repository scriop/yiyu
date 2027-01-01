import os, sys, json, shutil, subprocess
from PIL import Image

sys.stdout.reconfigure(encoding='utf-8', errors='replace')
ROOT = r"C:/3.Personal/huJrs/prototype/promo"
REAL = os.path.join(ROOT, "real")
SHOTS = os.path.join(ROOT, "shots")
os.makedirs(SHOTS, exist_ok=True)

# map chosen real screenshots into clean local names
MAP = {
    "home": "05_home_light.png",
    "detail": "06_detail_light.png",
    "stand": "07_data_light.png",
    "player": "11_curry_detail_main.png",
    "heat": "12_curry_heatmap.png",
    "trade": "08_trade_light.png",
    "thread": "09_thread_light.png",
    "me": "04_me_light.png",
}
for k, fn in MAP.items():
    src = os.path.join(REAL, fn)
    im = Image.open(src)
    assert im.size == (1440, 3200), (fn, im.size)
    shutil.copy(src, os.path.join(SHOTS, f"{k}.png"))

def phone(key, hero=False):
    # exact screenshot ratio 1440:3200 = 0.45
    w, h = (252, 560) if hero else (225, 500)
    out_w, out_h = w + 14, h + 14
    ro = 48 if hero else 44
    ri = 41 if hero else 37
    return f'''
    <div style="position:relative;width:{out_w}px;height:{out_h}px;border-radius:{ro}px;background:linear-gradient(145deg,#4B505B 0%,#23262E 28%,#14161B 100%);padding:7px;box-sizing:border-box;box-shadow:0 26px 52px rgba(18,24,42,0.20),0 6px 14px rgba(18,24,42,0.10),inset 0 0 0 1.5px rgba(255,255,255,0.22);flex:none;">
      <div style="position:absolute;left:-2.5px;top:96px;width:3px;height:32px;border-radius:2px;background:#3A3E47;"></div>
      <div style="position:absolute;left:-2.5px;top:136px;width:3px;height:32px;border-radius:2px;background:#3A3E47;"></div>
      <div style="position:absolute;right:-2.5px;top:118px;width:3px;height:50px;border-radius:2px;background:#3A3E47;"></div>
      <div style="width:{w}px;height:{h}px;border-radius:{ri}px;overflow:hidden;position:relative;background:#F2F2F7;">
        <img src="shots/{key}.png" style="width:{w}px;height:{h}px;display:block;" />
      </div>
    </div>'''

CSS = '''
* { box-sizing: border-box; margin: 0; padding: 0; -webkit-font-smoothing: antialiased; }
html, body { background: #F5F5F7; font-family: "Microsoft YaHei", "PingFang SC", -apple-system, sans-serif; color: #10131A; }
#poster { width: 560px; position: relative; overflow: hidden; background: #F5F5F7; }
.glass-pill { display:inline-flex; align-items:center; background:rgba(255,255,255,0.74); border:1px solid rgba(255,255,255,0.96); box-shadow:0 4px 14px rgba(30,40,70,0.06); border-radius:999px; }
.orb { position:absolute; border-radius:50%; pointer-events:none; z-index:0; }
.s-wrap { position:relative; z-index:2; padding: 0 32px; }
.eyebrow { display:inline-block; font-size:11px; font-weight:600; color:#C11010; background:rgba(255,255,255,0.78); border:1px solid rgba(255,255,255,0.96); border-radius:999px; padding:5px 12px; box-shadow:0 3px 10px rgba(30,40,70,0.05); }
h2.sec-title { font-size:29px; line-height:36px; font-weight:800; letter-spacing:-0.6px; color:#10131A; margin-top:10px; }
p.sec-sub { font-size:13.5px; line-height:21px; color:#5F6572; margin-top:7px; }
.pair-row { display:flex; gap:18px; justify-content:center; }
'''

# Hero 940px
hero = f'''
<div style="position:relative;height:940px;overflow:hidden;">
  <div class="orb" style="width:420px;height:420px;left:-130px;top:-70px;background:radial-gradient(circle,rgba(255,115,95,0.24),rgba(255,115,95,0) 70%);"></div>
  <div class="orb" style="width:420px;height:420px;right:-140px;top:90px;background:radial-gradient(circle,rgba(80,155,255,0.22),rgba(80,155,255,0) 70%);"></div>
  <div class="s-wrap" style="text-align:center;padding-top:44px;">
    <div style="display:flex;justify-content:center;margin-bottom:12px;">
      <img src="assets/logo.png" style="width:66px;height:66px;border-radius:16px;box-shadow:0 10px 24px rgba(20,25,40,0.18);" />
    </div>
    <div style="font-size:18px;font-weight:700;letter-spacing:1px;">一域 <span style="color:#8E95A2;font-weight:600;font-size:13px;letter-spacing:2.5px;margin-left:4px;">ONEFIELD</span></div>
    <div style="font-size:42px;font-weight:800;letter-spacing:-1px;line-height:50px;margin-top:12px;color:#10131A;">不止于比赛</div>
    <div style="font-size:14px;line-height:22px;color:#5F6572;margin-top:8px;">Liquid Glass 液态玻璃美学 × 专业篮球数据与社区</div>
    <div style="margin-top:14px;display:flex;justify-content:center;gap:8px;">
      <span class="glass-pill" style="font-size:11px;color:#10131A;padding:5px 11px;">实时赛程与胜率</span>
      <span class="glass-pill" style="font-size:11px;color:#10131A;padding:5px 11px;">官方投篮热区</span>
      <span class="glass-pill" style="font-size:11px;color:#10131A;padding:5px 11px;">交易流言聚合</span>
    </div>
    <div style="display:flex;justify-content:center;margin-top:26px;position:relative;">
      {phone("home", hero=True)}
      <div class="glass-pill" style="position:absolute;left:-16px;top:90px;font-size:11px;font-weight:600;color:#10131A;padding:8px 11px;">真机实拍界面</div>
      <div class="glass-pill" style="position:absolute;right:-16px;bottom:96px;font-size:11px;font-weight:600;color:#C11010;padding:8px 11px;">液态玻璃视觉</div>
    </div>
  </div>
</div>'''

s1 = f'''
<div class="s-wrap" style="height:720px;padding-top:28px;">
  <span class="eyebrow">01 · 比赛与数据</span>
  <h2 class="sec-title">从比分，看到比赛脉络</h2>
  <p class="sec-sub">ESPN 实时胜率走势还原比赛转折，多维球队排名一目了然。</p>
  <div class="pair-row" style="margin-top:20px;">
    {phone("detail")}
    {phone("stand")}
  </div>
</div>'''

s2 = f'''
<div class="s-wrap" style="height:720px;padding-top:22px;">
  <span class="eyebrow">02 · 球员与热区</span>
  <h2 class="sec-title">每一次出手，都有迹可循</h2>
  <p class="sec-sub">球员资料与赛季场均效率分布，搭配官方投篮热区图。</p>
  <div class="pair-row" style="margin-top:20px;">
    {phone("player")}
    {phone("heat")}
  </div>
</div>'''

s3 = f'''
<div class="s-wrap" style="height:720px;padding-top:22px;">
  <span class="eyebrow">03 · 社区与交易</span>
  <h2 class="sec-title">看球，也看 JRs 怎么说</h2>
  <p class="sec-sub">热帖长文与高清大图阅读，交易达成与 Shams 流言一站掌握。</p>
  <div class="pair-row" style="margin-top:20px;">
    {phone("thread")}
    {phone("trade")}
  </div>
</div>'''

def fic(path_d):
    return f'<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="#C11010" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="{path_d}"/></svg>'

feat_cards = [
    (fic("M12 3c3.5 4.5 7 8.2 7 12a7 7 0 1 1-14 0c0-3.8 3.5-7.5 7-12Z"), "浅色 / 深色玻璃", "五档通透度可调，主题色随心切换"),
    (fic("M4 8h16M4 16h16M8 4v16"), "一镜到底转场", "卡片无缝展开进入详情，滑动跟手"),
    (fic("M4 7c0-1.7 3.6-3 8-3s8 1.3 8 3-3.6 3-8 3-8-1.3-8-3Zm0 0v10c0 1.7 3.6 3 8 3s8-1.3 8-3V7"), "本地缓存与清理", "图片与数据独立缓存，空间一键管理"),
    (fic("M12 8v5l3 2M12 3a9 9 0 1 0 9 9"), "开赛与交易提醒", "本地精确提醒与日历，重要动态不错过"),
    (fic("M12 3 4.5 6v5.5c0 4.6 3.2 8 7.5 9.5 4.3-1.5 7.5-4.9 7.5-9.5V6L12 3Z"), "纯净非商业", "专注看球与讨论本身，无商业打扰"),
]
feat_html = "".join(f'''
<div style="background:rgba(255,255,255,0.80);border:1px solid rgba(255,255,255,0.96);border-radius:18px;padding:14px 13px;min-height:92px;box-shadow:0 5px 16px rgba(30,40,70,0.05);margin-bottom:10px;">
  <div style="display:flex;align-items:center;gap:7px;margin-bottom:4px;">{ic}<span style="font-size:12.5px;font-weight:700;color:#10131A;">{t}</span></div>
  <div style="font-size:11px;line-height:16px;color:#5F6572;margin-top:6px;">{d}</div>
</div>''' for ic, t, d in feat_cards)

s4 = f'''
<div class="s-wrap" style="height:700px;padding-top:22px;">
  <span class="eyebrow">04 · 体验与细节</span>
  <h2 class="sec-title">液态玻璃，通透顺手</h2>
  <p class="sec-sub">左图为浅色模式真机实拍，深色模式同样精致。</p>
  <div style="display:flex;gap:16px;margin-top:20px;align-items:flex-start;">
    {phone("me")}
    <div style="flex:1;padding-top:6px;">
      {feat_html}
    </div>
  </div>
</div>'''

footer = f'''
<div style="height:210px;position:relative;text-align:center;padding-top:24px;">
  <div style="width:480px;height:1px;background:linear-gradient(90deg,transparent,rgba(120,130,150,0.28),transparent);margin:0 auto 20px;"></div>
  <img src="assets/logo.png" style="width:44px;height:44px;border-radius:11px;box-shadow:0 6px 16px rgba(20,25,40,0.12);" />
  <div style="font-size:16px;font-weight:700;margin-top:8px;">一域 ONEFIELD</div>
  <div style="font-size:12px;color:#5F6572;margin-top:3px;">不止于比赛 · Android 第三方客户端</div>
  <div style="font-size:10px;line-height:16px;color:#8E95A2;margin-top:10px;padding:0 24px;">全部界面均为 App 真机实拍截图 · 个人非商业项目，与虎扑、ESPN、NBA 及球队官方无隶属或授权关系。</div>
</div>'''

TOTAL_H = 940 + 720 * 3 + 700 + 210
body = f'<!DOCTYPE html><html lang="zh-CN"><head><meta charset="UTF-8"><style>{CSS}</style></head><body><div id="poster" style="height:{TOTAL_H}px;">{hero}{s1}{s2}{s3}{s4}{footer}</div></body></html>'
html_path = os.path.join(ROOT, "promo_real.html")
open(html_path, "w", encoding="utf-8").write(body)

CHROME = r"C:/Program Files/Google/Chrome/Application/chrome.exe"
raw_png = os.path.join(ROOT, "_raw_real.png")
subprocess.run([
    CHROME, "--headless=new", "--disable-gpu", "--no-sandbox", "--hide-scrollbars",
    "--allow-file-access-from-files", "--virtual-time-budget=8000",
    "--force-device-scale-factor=2", f"--window-size=560,{TOTAL_H}", f"--screenshot={raw_png}",
    "file:///" + html_path.replace("\\", "/"),
], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=90)

im = Image.open(raw_png).convert("RGB")
w, h = 1120, TOTAL_H * 2
final = im.crop((0, 0, w, h))
out_png = os.path.join(ROOT, "一域ONEFIELD_真机截图宣传长图_1120x" + str(h) + ".png")
out_jpg = os.path.join(ROOT, "一域ONEFIELD_真机截图宣传长图_1120x" + str(h) + ".jpg")
final.save(out_png, optimize=True)
final.save(out_jpg, quality=93, optimize=True)
print("SAVED:", out_png, final.size, os.path.getsize(out_png)//1024, "KB")
# native check crops for top/mid/bottom
final.crop((0, 0, w, 1950)).save(os.path.join(ROOT, "_rcheck_1.png"))
final.crop((0, 1950, w, 3900)).save(os.path.join(ROOT, "_rcheck_2.png"))
final.crop((0, 3900, w, 5850)).save(os.path.join(ROOT, "_rcheck_3.png"))
final.crop((0, 5850, w, h)).save(os.path.join(ROOT, "_rcheck_4.png"))
