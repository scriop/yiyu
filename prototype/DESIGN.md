# 虎JRs 设计规格（Apple Liquid Glass 方向）

对应交互原型：`index.html`（纯离线，无外部图片依赖）。预览图位于 `screenshots/`。

## 1. 技术与构建基线（已核实）

- 应用包名：`com.hujrs.app`（纯 Android 工程，Jetpack Compose，不做 CMP/KMP）。
- UI 模糊折射库：`io.github.kyant0:backdrop:2.0.2`（Maven Central 已发布正式版，Apache-2.0，minSdk 21）。
  - `backdrop:2.0.2` 传递依赖 `io.github.kyant0:shapes:1.2.1`，圆角类为 `com.kyant.shapes.RoundedRectangle` / `com.kyant.shapes.Capsule`（属 CornerBasedShape，满足 `lens` 要求），不再需要旧版 `capsule` 依赖。
  - `backdrop-android` 的 `org.jetbrains.compose.*:1.13.0` 依赖是薄桥接层，Android 下最终解析到 `androidx.compose.*:1.13.0`（已核验 AAR 无重复类）。
- 工具链对齐：Kotlin `2.5.0`、AGP `9.5.3`、`compileSdk` 37（minorApiLevel 2，本机已装 `android-37.2`）、JDK 21（本机已装）、`minSdk 24`（可在 24 起步）。Compose 编译器插件与 Kotlin 2.5.0 对齐，Compose BOM 至少覆盖 `androidx.compose.ui:ui:1.13.0`。

## 2. 核心设计概念：全 Glass 视觉，分层渲染

极致液态玻璃的美感来自「玻璃下有东西可折射」。纯灰白底 + 玻璃卡片会变成发闷的白塑料，所以：

- **氛围底画布**：不是纯白，而是柔和的极光 mesh（珊瑚红/天空蓝/紫罗兰/青绿低饱和光团叠在浅色 `#EEF1F7` / 深色 `#080B12` 底上），让玻璃边缘和透镜有色彩可折射，同时正文区域保持干净、文字对比度足够。
- **主题色只做强调**：默认虎扑珊瑚红 `#F04444`，可切换苹果蓝 `#0A84FF` / 极光紫 `#7D4DFF` / 翡翠绿 `#00A67D` / 琥珀橙 `#E68A00`。选中态、直播状态、主按钮、滑块透镜使用主题色，大面积表面保持中性玻璃，避免画面脏。

### 三层玻璃材质

| 层级 | 用途 | 视觉参数 | Kyant `drawBackdrop` 建议（参数已按官方示例核对） |
|---|---|---|---|
| **L1 内容悬浮卡** | 信息流卡片、主贴卡、回复卡、比分牌卡、分组卡 | `RoundedRectangle(26.dp)` 圆角；模糊半径中等；底色 Alpha 浅 0.58 / 深 0.58；1px 上亮下柔边缘；柔和投影 | 静态氛围画布采样 + `vibrancy()` + `blur(4..10dp)`（或预模糊背景直绘），不做每卡实时 Lens |
| **L2 悬浮栏体** | 底栏胶囊、顶栏搜索/返回圆钮、频道条、分段控件、底部操作栏 | `Capsule()` 胶囊；强模糊 + 高饱和；高透填充（Alpha 0.40）；双侧内高光 | `vibrancy()`、`blur(6..12dp)`、`lens(12dp, 24dp)` |
| **L3 选中透镜滑块** | 底栏选中胶囊、频道选中胶囊、分段控件指示器 | 近全透 Clear Glass；强边缘折射与内高光；弹簧位移动画（阻尼比 ~0.7，略过冲回弹） | `vibrancy()`、低 blur + `lens(12..16dp, 24..32dp)`，置于栏体玻璃外侧但同层级绘制，避免嵌套采样自身 |

已核对的官方示例写法（`LiquidButton.kt` / `LiquidBottomTabs.kt`）：

```kotlin
Modifier.drawBackdrop(
    backdrop = backdrop, // rememberLayerBackdrop() 或 rememberBackdrop() 产物
    shape = { Capsule() }, // 或 RoundedRectangle(26.dp)
    effects = {
        vibrancy()
        blur(2f.dp.toPx())
        lens(12f.dp.toPx(), 24f.dp.toPx())
    }
)
```

**Backdrop 层级铁律（防崩溃）**：
- `Modifier.layerBackdrop(backdrop)` 只能挂在被采样的内容子树上；使用该 `backdrop` 的玻璃控件必须画在录制层之外或采样别的 Backdrop，绝不能既在被采样子树内又用同一个 `LayerBackdrop` 采样自己（会触发 `Recording currently in progress`）。
- 每个屏幕/作用域一份 Backdrop 实例，不在多个同时组合的页面之间共享同一个 `LayerBackdrop`。
- `layerBlock` 里的按压位移/形变只施加在玻璃自身绘制层（参考官方 `LiquidButton` 的 `pressProgress` + `tanh` 形变），不要给整张列表容器长期挂 `graphicsLayer`（尤其是包含视频 `SurfaceView` 的页面，避免 SurfaceControl 位移/缩放事务崩溃）。

### 性能分级策略（全 Glass 外观，但不牺牲滚动帧率）

1. **实时折射玻璃（L2/L3）只给 chrome**：底栏 + 滑块透镜、顶栏胶囊按钮、分段控件透镜、底部弹层/对话框、液态开关/滑块。同屏保持少量实时 Lens 节点。
2. **滚动内容卡（L1）走轻量玻璃材质**：滚动列表一屏有 6–10 张卡，若每张都实时抓屏做 Lens 会导致 GPU overdraw 严重。L1 视觉保留玻璃色感、边缘高光、圆角与投影，绘制上采样静态/预模糊的氛围底色（或直接画半透渐变 + 内描边高光），不逐卡抓实时屏幕像素。
3. **降级矩阵**：
   - Android 13+（API 33+）：完整 blur + vibrancy + lens 折射。
   - Android 12–12L（API 31–32）：RenderEffect blur 可用，不支持 RuntimeShader lens 的部分能力，退回「blur + 高光描边」并提高底色 Alpha。
   - API 24–30 或用户在设置里关闭玻璃效果：退回高 Alpha 半透明/纯色表面 + 细描边，保证可读性（本机测试机为 Android 17 / API 37，完整支持全部效果）。

## 3. 尺寸、字体与间距 Token

- 页面左右边距：`14.dp`（卡片间距 `12.dp`）；分组卡内边距 `16.dp`；主贴卡内边距 `18.dp`。
- 圆角体系：内容卡 `26.dp`（`RoundedRectangle`），封面缩略图 `18.dp`，小标签 `8.dp` 或全胶囊；按钮/底栏/搜索框用 `Capsule()`。最小触控目标 `44.dp`（原型图标圆钮 38dp 视觉上属于紧凑展示，Android 落地外包 `sizeIn(minWidth=44.dp, minHeight=44.dp)` 热区）。
- 字号（中文无衬线，跟随系统字体缩放）：
  - 页面大标题 `32sp Bold`（滚动后收缩为居中 `15sp` 透镜标题胶囊）
  - 二级页标题 `17sp SemiBold`
  - 信息流标题 `17sp Bold`，摘要 `13.5sp / 1.52`（最多 2 行）
  - 正文 `16sp / 1.72`（阅读字号可调）
  - 比分大数字 `38sp ExtraBold`（`fontFeatureSettings = "tnum"` 等宽数字），卡片比分 `17sp Bold tnum`
- 颜色角色：浅色 `--text-1 #10141F`、`--text-2 rgba(20,27,45,.64)`、`--text-3 rgba(20,27,45,.43)`；深色 `#F4F6FC` / `66%` / `44%`。未读角标统一 `#FF3B30`，不随主题色乱变。

## 4. 信息架构与页面范围（P0–P2，无评分模块）

底栏固定 4 个两字 Tab：**首页 / 专区 / 比赛 / 我的**。使用类型化路由栈（Navigation 3 `NavDisplay` + `NavKey`，按已安装的 `navigation-3` 官方 Skill 规范实施）+ 单一状态栈权威；主 Tab 切换不压入路由栈；二级页右滑推入，返回键/边缘滑动手势退出，系统返回手势与预测返回兼容（Edge-to-Edge 按 `edge-to-edge` Skill 规范，targetSdk 35+，导航栏/状态栏透明、状态栏图标随深浅主题变化）。

### 页面清单与交互要点

1. **首页（P0）**：大标题 + 搜索圆钮 + 发帖圆钮；频道玻璃胶囊条（推荐/热帖/步行街/篮球/电竞/数码，支持自定义）；信息流玻璃卡（标签、标题、摘要、单图/三图/无图、作者、回复与点亮数）；下拉刷新、缓存秒开、骨架屏、分页、关键词过滤；点已选中 Tab 回顶并刷新。
2. **专区（P1）**：搜索玻璃胶囊实时过滤；常用专区四列渐变图标矩阵；分组 Inset Glass Card（`0.5dp` 发丝分割线）；二级专区帖子流带「加入/已加入专区」、推荐/最新/精华胶囊切换。
3. **比赛（P2 范围中移除打分）**：日期条（5 天）+ 项目筛选胶囊（全部/篮球/足球/电竞）；联赛分组卡（球队徽标、队名、比分、直播脉冲/未开始时间/已结束）。
4. **比赛详情（P2）**：比分牌 Hero 玻璃卡（队标、大比分、节次/局分表）+ 玻璃分段控件。
   - NBA：数据统计（球员得分/篮板/助攻/投篮表）、文字实录（按节次事件流时间轴，直播自动滚到最新）、相关资讯。
   - 非 NBA（足球/电竞/CBA 等）：显示公开赛程与比分事实 + 相关战报讨论帖列表；**不把评分树评论包装成比赛统计**。
5. **帖子详情（P0）**：主贴图文保序（虎扑表情替换）、投票卡（选项选择→投票→百分比条动画）、回复排序（推荐/最新/只看楼主）、回复卡点亮/回复/楼中楼展开；底部悬浮回复输入胶囊 + 点亮/收藏/分享按钮；回复与分享走液态玻璃底部弹层。
6. **搜索（P1）**：玻璃搜索胶囊 + 取消；热门搜索标签、历史搜索、输入防抖实时出结果（帖子 + 专区）。
7. **我的（P1）**：已登录资料卡 / 未登录引导卡；四宫格消息入口（回复我、点亮、关注、私信，带未读红点）；我的社区（发帖回帖、收藏、本地浏览历史）；个性化与工具（外观与液态玻璃、关键词/黑名单过滤、局域网同步、关于与免责声明）。
8. **登录 / 个人主页 / 私信（P1–P2）**：WebView 官方登录页接管本机 Cookie；用户资料与统计卡、发帖/回帖列表；消息通知列表 + 私信会话列表 + 聊天页（对方半透明磨砂气泡、己方主题色高光气泡、悬浮输入条与圆形发送钮）。
9. **发帖编辑器（P1–P2）**：底部弹层或全屏编辑器；选择专区胶囊、标题、正文、图片选择预览、投票开关、草稿自动保存。
10. **外观与玻璃设置（P1）**：浅色/深色玻璃切换、5 套主题色、模糊半径与通透度调节、壁纸/动效开关、阅读字号、默认排序、屏幕刷新率等扩展项。

## 5. 数据接口边界与开源合规

- **不克隆 Huzai 代码**：工程、UI、状态管理全部新写。仅在对接虎扑协议时参考 Huzai 的公开接口参数与字段位置（URL、查询参数、Header、HTML/JSON 结构），在自己的 `data/` 层重新实现并配单元测试（JUnit + 本地 fixture 样本）。
  - 赛程：`match-api.hupu.com/.../getScheduleListByTagForH5`（匿名 GET 可用；支持 nba、lol、lpl、nba/cba、epl 等 businessId 及聚合 `commonhotsports`；国际足球走 `m.hupu.com/soccer/schedule` Next.js SSR）。
  - NBA 纯数据/文字实录：`nba.hupu.com` 老版 SSR HTML 页（数据统计约 38KB、文字实录约 114KB，非 JSON API）。
  - 信息流/帖子/专区/账号：bbs 与 m.hupu.com 公开页面/接口与 Cookie 会话。
- **GPL-3.0 边界**：由于解析逻辑参考自 GPL-3.0 的 Huzai，衍生工程应按 **GPL-3.0 开源** 并保留许可证与版权声明，禁止商业用途、上架收费。与虎扑官方无关的免责声明保留在首次启动与关于页。
- **Kyant 示例组件复用**：官方 `LiquidButton` / `LiquidToggle` / `LiquidSlider` / `LiquidBottomTabs` 为 Apache-2.0，可在 `ui/liquidglass/` 内改造复用（连同 `InteractiveHighlight`、`DampedDragAnimation` 等工具类），需保留 Apache-2.0 版权头与 NOTICE。原库只提供效果原语、不附带高级组件，因此开关、分段控件、底部弹层需要在示例基础上自行封装。


## 6. 补充：iOS 27 专用 Skill 与 iOS 26→27 数值修正（2026-12-23 增补）

已在**项目级 Skill 目录** `.kimi-code/skills/` 安装/整理并生效（仅对本项目生效，随 Git 仓库提交；项目根已通过 `git init` 建立 `.git`）：
- `apple-ios-27-design`（苹果官方 iOS 27 UI Kit 实测组件数值，MIT，原样安装）
- `liquid-glass`（heyparsadev，iOS 26/27 HIG 与实测对比度参考，MIT，原样安装；仅取设计文档，不输出 SwiftUI）
- `kyant-liquid-glass`（改编自 `JUEMING-006/skill-liquid-glass`，Apache-2.0；修正为 `backdrop:2.0.2` 基线，剔除库内部源码副本、Material3 依赖与自定义软键盘代码）

结合官方 iOS 27 Kit 实测数值，对前文「原型版视觉参数」的开发期微调项（布局不变，只调材质细节，后续实现时对照执行）：
1. **iOS 27 默认玻璃比 iOS 26 更不透、扩散更强**：前文 L1 浅色 Alpha 0.58 可保持作为「清透档」；App 内玻璃设置由二元开关升级为 **iOS 27 式透明度档位滑块**（超清 Ultra Clear → 清透 → 默认 → 柔润 → 全着色），并保证最不透档在亮背景下文字对比度依然达标。
2. **边缘高光更像 iOS 27**：浅色 Kit 玻璃外圈是**浅灰细环**（约 `#D9D9D9` / `#DBDBDB`，`0.5` 宽度）+ 两侧/上下内阴影高光，而不是重黑描边或强彩虹边；`lens()` 的 `chromaticAberration` 保持默认 `false`（iOS 27 Kit 中色散值为 0）。
3. **胶囊底栏与选中透镜**：苹果 iOS 27 官方 Tab Bar 胶囊本体高约 `62dp`、外层左右留白约 `21dp`（我们原型为 `68dp`/16dp，属于视觉近似，可在 62–66dp 区间微调）；`Tabs - No Search` 为单胶囊四 Tab（对应我们的 4 Tab 布局，不加搜索 Tab 符合 iOS 27 官方 `Tabs - No Search` 形态）；Tab 项内图标区 `28dp` 高、标签紧挨下方（约 1–2dp 间距），选中透镜胶囊左右各比 Tab 项多延伸约 `4dp`。
4. **圆角平滑**：iOS 27 Kit 玻璃圆角带连续平滑（smoothing 0.6 近似），在 Android 使用 `com.kyant.shapes.RoundedRectangle(radius)` 与 `Capsule()` 本身就是平滑连续曲率，直接对应。
5. **玻璃不叠玻璃（HIG 强制建议，Android 同样受益）**：L1 玻璃卡片内部的标签、分类胶囊、统计按钮不再各自跑 backdrop blur，而使用半透明填充 + 细内描边；需要玻璃质感的按钮/图标应放在玻璃容器外或顶部 chrome 层。


## 7. 原型按 iOS 27 Skill 规范修订与 ESPN 胜率模块（2026-12-23 第二轮）

### 7.1 已应用到原型的官方 iOS 27 UI Kit 实测值

依据项目级 Skill `apple-ios-27-design`（`references/` 中 `toolbars-values.md`、`tab-bars.md`、`segmented-controls.md`、`lists.md`、`text-styles.md`、`materials.md`）与 `liquid-glass`（`references/09-whats-new-ios27.md`、`04-motion-and-interaction.md`、`05-accessibility.md`），原型已替换以下样式（布局结构保持不变）：

- **材质**：外圈浅灰细环（`#DBDBDB` 系 0.5px）+ 更亮的顶部高光 + iOS 27 WWDC26 新增的「暗化下边缘」（`inset 0 -1.3px` 微暗线）以强化层次；色散 `chromatic = 0`。顶栏/按钮走 Regular Small 玻璃质感，分组容器圆角统一为 **26dp**（对应官方 Grouped Table View `corners 26 smoothing0.6 style1`）。
- **顶栏**：标准按钮由 38dp 升级为官方 **44×44dp**，双按钮胶囊组高 **44dp**（内图标盒 36dp、无中间竖分隔线，对齐官方 `104×44` 双按钮组比例），左右外边距 **16dp**。顶部加入官方 `Scroll Edge Effect/Top - Soft` 对应的柔化渐变层（画在列表之上、顶栏之下，z 层独立），让状态栏时间与电池在彩色图片滑过时始终清晰。
- **底栏**：胶囊高 **62dp**（外左右留白 20dp）、Tab 项高 **54dp**、选中胶囊透镜宽 = `项宽 + 8dp`（左右各外扩 4dp，采用官方中性半透明填充色 `rgba(120,120,128,0.15/0.30)` 而非死白块）；未选中图标文字用玻璃主标签色（浅 `#1A1A1A` / 深 `#EDEDED`），图标与文字间距约 2dp，标签 `11sp`。
- **分段控件（Large）**：轨道高 **48dp**、`padding: 2dp`、段间距 `4dp`、段高 **44dp**、字号 `13.3sp`（字距 `-0.4px`）。透镜宽度与位移按实际按钮 `offsetWidth` / `offsetLeft` 计算（兼容 4 段与 2 段）。
- **列表**：默认行高 **52dp**、图标与文字间距 **16dp**、左右内边距 **16dp**；分割线改为左缩进 `66px` 起始、与标题文字左对齐（不再从图标下方贯穿）；双行副标题行上下内边距 9dp。字号采用官方 LargeTitle **34/41**、Title2 **22/28**、Headline **17/23(22)**、Body/Callout、Footnote **13/18**，字距归 0。
- **底部弹层**：抓手尺寸改为官方实测 **60×4dp**（半径 2dp）。
- **动效与无障碍**：透镜与分段滑块过渡改为约 `0.4s`、低回弹曲线（对应 HIG `response: 0.4, dampingFraction: 0.75` 的收敛手感）；支持 `prefers-reduced-motion: reduce`（去掉弹性过冲与直播脉冲闪烁，对应 Reduce Motion / Reduce Bright Effects）。

### 7.2 ESPN 胜率功能调研与实测结论（接口已实测可达）

本机实测 `https://site.api.espn.com/apis/site/v2/sports/<sport>/<league>/...` 匿名 GET 可直接访问（HTTP 200）：

| 用途 | 端点与字段（已实测） | 可用范围 |
|---|---|---|
| 赛程比分 | `.../scoreboard?dates=YYYYMMDD`（参数生效，例：NBA 12/24 平安夜无比赛 `events=[]`，12/25 圣诞大战 5 场） | NBA、英超（`basketball/nba`、`soccer/eng.1` 等） |
| 实时胜率序列 | `.../summary?event=<eventId>` → 顶层 `winprobability` 数组：`{homeWinPercentage (0..1), tiePercentage, playId}`（实测一场全场 477 条） | **NBA（篮球）有**；英超实测长度为 **0** |
| 胜率点→时钟/比分/事件映射 | 同 `summary` 响应中的 `plays`：按 `playId == plays[].id` 关联，读取 `period.number`、`clock.displayValue`（形如 `"12:00"` 或 `"29.5"` 秒字符串，两种格式都要解析）、`awayScore`、`homeScore`、`text` | NBA |
| 赛前预测分 `predictor` | 实测新版接口 scoreboard、summary 中 `predictor` 均返回 `null`（含 12/25 圣诞大战未开赛比赛） | 不可用，不作为数据源 |
| 赛前赔率隐含概率 | `summary.pickcenter[0].moneyline`（NBA：`home.close.odds` / `away.close.odds`，如 `-305` / `+248`）；英超用 `homeTeamOdds.moneyLine`、`drawOdds.moneyLine`、`awayTeamOdds.moneyLine`（如 `+120 / +250 / +225`） | NBA 与英超均有 |

**概率换算公式（美式 Moneyline 去水归一化）**：
- 原始隐含概率：赔率为正 `p = 100 / (odds + 100)`；赔率为负 `p = |odds| / (|odds| + 100)`。
- 去水归一化：各项 `p_i / Σp`（NBA 两项、足球主/平/客三项），保证展示总和为 100%。原型实测结果：湖人 `-305` / 76人 `+248` → **湖人 72.4% / 76人 27.6%**；维拉 `+120` / 平 `+250` / 利兹联 `+225` → **主 43% / 平 27% / 客 30%**（整数展示强制凑整为 100）。

**数据解析注意（原型中已踩到并修正的坑）**：
1. `winprobability` 数组里部分末尾 `playId` 在 `plays` 列表中不存在；且数组顺序可能有轻微乱序——必须按映射后的比赛时间排序并去重，再手动补齐终点 `(48.0 分钟, 终场胜率 100/0, 精确终场比分)`，否则曲线会画出回头折线或终点比分对不上。
2. 样本比赛（勇士 118:128 独行侠，`eventId=401910171`）真实数据前中期主队落后、第四节大比分落后，原型默认展示光标定位在第一节剩余 `2:50`（比分 24:25、胜率 44.2%/55.8%）的胶着时刻，用户拖动滑块或点击「跳至终场」可回放完整真实走势。原型数据已固化为本地 `prototype/espn-data.js`（约 26KB，纯离线可演示）。

### 7.3 正式工程集成规则（虎扑赛程 + ESPN 胜率）

1. **场次匹配**：虎扑赛程队名为中文（湖人/勇士），ESPN 为英文（Los Angeles Lakers）。不要依赖 `team.abbreviation` 字符串硬匹配（实测勇士缩写 ESPN 返回的是 `GS` 而非 `GSW`）——用本地固定映射表把中英文球队名称归一到统一 `teamKey`（NBA 30 队维护一张小表），再辅以开赛时间窗口（±15 分钟）匹配 `scoreboard` 的 `eventId` 与主客队方向（`homeAway`）。匹配失败时隐藏胜率模块，不影响虎扑赛程和比分主功能。
2. **性能与流量**：实测本地访问 ESPN scoreboard 延迟约 2.3–3.1s，summary 延迟约 2.5–7s，终场 summary 体积约 **500KB**（含大量新闻、视频、阵容文本）。正式实现：超时设 12–15s 并放后台 IO 协程；只解析/持久化需要的字段（`winprobability`、`plays` 的精简字段、赔率数值），不缓存整份 500KB JSON；进行中 15–20s 轮询、未开赛赛前几分钟到几十分钟缓存、已结束长期本地缓存。
3. **合规与展示红线**：
   - 卡片明确标注 `ESPN` 来源与口径（`实时模型胜率` 或 `赛前赔率隐含概率（去水）`），附「仅供参考」说明；概率颜色不是唯一信号（同时有百分比数字、左右/位置标识）。
   - **禁止**展示或跳转 ESPN `moneyline` / `pickcenter` 里的任何博彩公司外链（DraftKings 等 `link` 字段直接丢弃），不展示博彩公司 Logo 或名称，只做纯数字概率换算。
   - 请求失败/超时/字段为空时优雅隐藏胜率卡，不弹打断式错误框。

## 8. 检查更新与发版约定（对齐本机全局规范）

按 `C:\Users\scrip\.agents\AGENTS.md`（全局 Android 发布规范）与 `app-release-publish` Skill：
- 禁用 Huzai 原版更新逻辑。本应用使用共享 Gitee 仓库 `scrip_shr/release` 发布，建议固定 `<app-id>` 前缀为 **`hujrs/`**（该前缀已在全局登记表中作为示例列出，正式首发前确认无冲突登记），`<AppName>` 用无空格 ASCII **`HuJRs`**（APK 命名如 `HuJRs-1.0.0-release.apk`）。
- 客户端检查更新匿名分页请求 `GET /api/v5/repos/scrip_shr/release/releases?per_page=100&page=N`，过滤 `tag_name.startsWith("hujrs/")`、排除 `-beta` 与 `prerelease=true`（生产通道），按分段数字比较版本（正式版高于同号 Beta）；禁止使用 `/releases/latest`。匿名限流或网络失败静默处理，绝不阻塞启动。


## 9. 高密度首页与横向对阵比赛卡（2026-12-23 第三轮修订）

参考了 Huzai 仓库自带截图 `home_phone.jpg`、`score_schedule.jpg` 及其 `FeedItem` / `MatchCard` 代码中的排版比例，卡片外观材质继续用 iOS 27 Liquid Glass，只改内部排版结构与密度。

### 9.1 首页（及专区/搜索/个人主页共用的）紧凑信息流卡 `feedCardHtml`

- 外层：悬浮玻璃卡，圆角 `18dp`，内边距 `12dp`，卡片垂直间距 `8dp`，页面左右留白沿用 `14–16dp`（原型为 `16dp`）。
- 横向 `Row` 布局，左右内容间距 `12dp`：
  - **左侧文字列**（`weight(1f)`，最小宽度约束防溢出）：
    - **标题**：`15sp` SemiBold，行高 `21sp`（iOS 27 对应 Headline 量级），最多 **2 行** `Ellipsis`；如需 `热议`/`精华` 标签，以小号内联胶囊放在标题首行开头（不单独占一整行高度）。
    - **摘要**（有值时显示）：`13sp` 常规灰字，行高 `18sp`，**最多 1 行**省略，距标题 `3dp`。
    - **Meta 行**（吸底对齐）：金色点亮图标（`14dp`）+ 点亮数（`12sp` 等宽数字）、间距 `12dp`、评论图标（`14dp`）+ 回复数（`12sp`）、间距 `12dp`、板块或作者名（`12sp` 灰色，单行省略）。距上方内容固定约 `8dp`。
  - **右侧缩略图**（有封面时显示）：固定 **`100×76dp`**，圆角 **`10dp`**，`ContentScale.Crop`。**正式工程务必加载 CDN 缩略图尺寸参数（约 320px 宽）而不是原图**（Huzai 实测原图 155KB → 缩略图约 15KB）。
- **高度规则（Huzai 实测教训）**：有图卡的左侧文字列设 `heightIn(min = 76.dp)` + 弹性吸底，让 meta 行与缩略图底部对齐；**无图卡不设最小高度**，保持自然紧凑高度，不在标题与 meta 之间塞空白。
- 原型在 ~390dp 宽屏的一屏可视列表区内可露出约 **4～5 条**帖子（原先大卡片只能露出约 1.5 条）。

### 9.2 比赛页横向对阵卡（Huzai MatchCard 结构 + 内嵌 ESPN 胜率）

- 由「联赛大容器卡包多行」改为 **每场独立一张悬浮玻璃卡**（圆角 `20dp`，内边距 `14dp`，卡间距 `10dp`），上方配简洁分组小标题（如 `NBA 常规赛 / 圣诞大战   3场`）。顶部日期条与运动筛选胶囊保持用户已确认的原样。
- **球队对阵行**（垂直居中 `Row`）：
  - **左球队槽**（`weight(1f)` 靠左）：圆形队标 **`32dp`** + 间距 `8dp` + 队名（`15sp`，胜方 Bold，单行省略，左对齐）。
  - **中间信息区**（水平留白 `12dp`，限宽约 `88–118dp`，居中，绝不换行）：
    - 第一行：已开赛/已结束显示比分 `主 : 客`（`20sp` Bold，等宽数字，单行自适应缩放 `AutoFitScore` 思路）；未开赛显示开赛时刻 `HH:mm`（`16sp` SemiBold 灰）。
    - 第二行状态：开赛时刻已放中间时不重复时间，仅显示状态（`未开始`）；进行中标 `第X节 M:SS`（带小圆点、主题色）；已结束可写 `HH:mm · 已结束`（或仅 `已结束`，统一规则：中间有比分时状态行用 `HH:mm · 已结束`）。仅「进行中/回放中」用主题色，未开始与已结束均弱化灰。
  - **右球队槽**（`weight(1f)` 靠右镜像）：队名（右对齐，单行省略）+ 间距 `8dp` + 圆形 `32dp` 队标在最右。
- **赛事说明行**：球队行下方 `10dp` 处一行赛事名/轮次说明（`12sp` 灰色，单行省略，如 `NBA 圣诞大战`、`英格兰足球超级联赛 · 第 18 轮`）。
- **ESPN 胜率内嵌块**（替代 Huzai 原选手评分卡的位置）：
  - 位于卡片底部，内边距 `10dp 11dp`，圆角 `14dp`，背景用 `var(--inner-fill)` 半透明填充（**不叠第二层 backdrop 玻璃**，遵守玻璃不叠玻璃）。
  - 篮球（赛中/回放）：首行左 `实时胜率参考 · ESPN` 右 `赛中模型`（`11sp` 灰），第二行左主队百分比（主题色）右客队百分比（蓝），下方 `5dp` 高双色胜率条（左红右蓝，与数值左右位置严格一致）。
  - 赛前 NBA：标签改为 `赛前胜率参考（去水隐含） · ESPN`，右侧 `未开赛`。
  - 足球赛前：三项文字居中均分 `主 43% / 平 27% / 客 30%` + 三色 5dp 比例条。
  - **未匹配到 ESPN 胜率**的比赛（如普通 CBA/其他场次）：不渲染胜率内嵌块，只保留对阵行与赛事说明行，自然降级不留白框。
- 整卡点击进比赛详情，卡内不放重复的次级小按钮（符合 iOS「一行一个点击目标」原则）。
