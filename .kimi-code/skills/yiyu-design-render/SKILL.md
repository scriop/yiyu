---
name: yiyu-design-render
description: "为一域 ONEFIELD（huJrs 项目）出 UI 设计图 / 原型图 / 效果图的标准渲染流程：用 HTML/CSS 精确排版 + 本机 Chrome 无头按用户真机（小米 15 Ultra，1440×3200 @600dpi，逻辑 384×853.33dp、倍率 3.75）1:1 像素截图，统一 App 主题色/卡片/胶囊 token、预下载真实头像队徽本地引用、flex 省略号防重叠，交付前必须 ReadMediaFile 逐张目检并用可点击的绝对路径链接交付。Use whenever the user asks to 出设计图 / 做设计图 / 画原型 / 出效果图 / 按我手机分辨率展示 / 重画效果图 in this project."
metadata:
  scope: "一域 ONEFIELD 设计原型渲染与自检规范（只管怎么把图画好画准，不存某一批业务需求）"
---

# 一域设计图标准渲染流程（yiyu-design-render）

本 Skill 提供项目统一的**真机像素级设计图**生成方式：HTML/CSS flex 排版 → Chrome headless 以 3.75 设备像素比截图 → Pillow 原样裁切 **1440×3200** PNG（不重采样）。**不要用 AI 生图模型画 UI，也不要随手用固定 390px/375px 宽画完拉伸**——用户明确要求按真机分辨率展示。

## 角色边界
- 只写 `prototype/<批次名>/` 下的生成脚本、HTML、下载的临时图片素材与 PNG。**不改 `app/` 业务代码、不跑 Gradle、不 git commit/push**（除非用户当次明确要求改代码）。
- 改设计迭代时：**改 Python 生成脚本再重跑**，不手 P 图。

## 第一步：先读真代码/真接口，样式与数据不凭空编
1. 读 `AGENTS.md` 与对应 Screen 的真实尺寸/颜色/圆角/字号/卡片结构（`SubPageScaffold` 标题居中 17sp SemiBold、返回圆钮在左，内容 top ≈ `statusBar(24) + 76 = 100dp`；主 Tab 大标题在左 + 右上玻璃圆钮）。
2. 数据要真实：能用 `curl` 拉接口的就拉真实数据（ESPN 请求头必须带 `User-Agent: okhttp/4.12.0`，禁止用 Chrome UA），避免编一堆假名字假比分；**脚本里不要用 Python `urlopen` 下载大响应不带硬超时**（慢拖流会卡死），拉 JSON/小图片用 `curl -s -m 15` 或 `urllib` 配短超时逐文件小图下载。
3. **头像、队徽、海报 logo 必须先下载到输出目录的 `assets/` 本地文件**，HTML 里用相对路径 `assets/xxx.png` 引用（脚本已开 `--allow-file-access-from-files`）。**不要直接写外网 http URL**：Chrome 截图超时预算内图片常未加载完，会拍出空白/裂图（这是别人效果图难看的头号原因）。

## 第二步：用统一脚本渲染（自带模板与组件）
脚本已内置于本 Skill：
`C:/3.Personal/huJrs/.kimi-code/skills/yiyu-design-render/scripts/render_phone.py`

用法（Python 3 + Pillow 本机已装；Chrome 路径脚本内已写死 `C:/Program Files/Google/Chrome/Application/chrome.exe`）：

    import sys
    sys.path.insert(0, r"C:/3.Personal/huJrs/.kimi-code/skills/yiyu-design-render/scripts")
    from render_phone import render_phone, tabbar

    # html_inner 放在 .screen（384×853.33）内部，脚本自动补状态栏
    html = '<div style="margin-top:24px;height:56px;display:flex;align-items:center;justify-content:space-between;padding:0 16px;"><span style="font-size:24px;font-weight:700;">标题</span><div class="rbtn">...</div></div>'
    # 底部有 tabbar() 或弹窗按钮时，传 extra_css 关闭默认底部渐隐遮罩防压按钮
    render_phone(html + tabbar(0), r"C:/3.Personal/huJrs/prototype/xxx/01_xxx_1440x3200.png", ".bottom-scrim{display:none;}")

`render_phone` 自带 `BASE_CSS`（直接复用，不要另起一套风格）：
- 全局背景 `#F2F2F7`、文字 `#10141F`、字体 `"Microsoft YaHei", "PingFang SC", -apple-system, sans-serif`（Windows 上微软雅黑渲染最稳）。
- `.glass-card`（20dp 白卡 `rgba(255,255,255,0.97)` + `0.5px solid #CFD8E4` 细环）与 `.glass-card26`（26dp）。
- `.rbtn`（44dp 奶白玻璃圆钮 `#F9FAFD` + `1px solid #C4D0E2`）。
- `.ch-bar` + `.ch-cell` / `.ch-cell.on`（选中为 `#F9FAFD` 奶白底 + 红字 `#C11010` + 轻落影；**自定义选中胶囊标准写法**：背景 `#F9FAFD`、边框 `1px solid #C4D0E2`、字色 `#C11010` SemiBold、圆角胶囊，**严禁红实底白字胶囊、严禁给选中胶囊染浅红底**）。
- `tabbar(active_idx)`（底部悬浮圆角胶囊底栏：0 首页 / 1 比赛 / 2 数据 / 3 专区 / 4 我的；二级页不挂 tabbar）。

常用补充 CSS（按需加进 `extra_css`）：
- 二级页顶栏：`.sub-top { position:absolute; left:0; right:0; top:24px; height:56px; padding:0 16px; display:flex; align-items:center; z-index:30; }` + 居中标题绝对定位 17px/22px 600 字重；内容容器 `.page { position:absolute; left:16px; right:16px; top:100px; }`。
- 开关：`44×26px` 圆角 13 轨道，开态底 `#C11010`、白色圆钮 `22×22` 偏移 `left:20px`。
- **自定义功能入口 logo 规范（项目硬性规范）**：白底无描边圆角方块 `width:36px;height:36px;border-radius:10px;background:#FFFFFF`（融在白卡上与专区 logo 一致），内部图形用固定深色如 `#C11010`（不写 `rgba(120,120,128,0.10)` 灰底盒）。

## 第三步：防文字重叠 / 防截断铁律（排版细节决定精致度）
1. **flex 列宽纪律**：图标/按钮/徽标加 `flex:none`（不可压缩）；正文弹性列写 `flex:1; min-width:0;`；单行文字写 `white-space:nowrap; overflow:hidden; text-overflow:ellipsis;`（三者缺一不可，`min-width:0` 才能让 flex 子项真正收缩省略而不撑爆挤压右侧）。
2. **多列数值对齐**：数值列固定 `width` 并右对齐、`font-variant-numeric:tabular-nums;`；比分/日期区分明，时刻用 `VS` 不置灰。
3. **弹窗/海报页完整入镜**：生成前算总高度（顶栏 100 + 各卡片高 + 间距 + 底部按钮高 ≤ 840），海报/卡片底绝不能被底部 home 条裁掉；有固定底部双按钮时加 `.bottom-scrim{display:none;}` 并在底部预留空间。
4. **不要人为加大块空白**，也不要三行臃肿胶囊堆一起（超过一行放不下的标签筛选优先单行横滑 + 右缘渐隐遮罩，渐隐层不做成假按钮）。
5. **标注类装饰要声明**：若图上画红框/「新增」标签帮助定位，旁边用一行 11px 灰字注明「红框/标签仅作位置标注，实机无」，或干脆用干净无标注图并在聊天文字里讲位置。

## 第四步：必须自己看图验收后再交付（不可跳过）
1. 每张 PNG 用 `ReadMediaFile` 打开逐张检查：尺寸是否恰为 `(1440, 3200)`、文字有无互相压住或超出色块、底部卡有没有被裁半、头像队徽有没有裂图空白、脚注有没有只剩一两个字挂在第二行的孤字换行。
2. 发现问题就改脚本重渲再看一次，确认干净后再发给用户——**绝不把没看过的图直接甩给用户**。

## 第五步：交付方式（确保用户在 Kimi Code 里能点开看原图）
- 用**绝对路径 Markdown 链接**交付（用户客户端里 `[文件名.png](C:/...)` 链接点击可预览大图；不要只写相对路径或失效链接）：
  `1. [01_xxx_1440x3200.png](C:/3.Personal/huJrs/prototype/xxx/01_xxx_1440x3200.png)`
- 正文按功能分组列出链接，并用简短要点说明布局/交互规则与「示意图 vs 实机将复用的现有组件」，等用户确认后再谈提示词或代码。
