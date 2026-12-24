# Huzai UI 规范实测明细

出处根目录（只读参考）：`.reference/Huzai/app/src/main/java/com/java/myapplication/`，下文简称 `HZ/`。所有数值直接摘自 Huzai Compose 源码字面量，括号内为源码文件与位置，便于核对。

## 1. 颜色与中性色阶（`HZ/ui/theme/Color.kt`、`Theme.kt`）

### Ledger 冷调中性色（深浅对称、不随强调色主题漂移）
| Token（Huzai 名） | 浅色 | 深色 | 项目对应 `LiquidGlassColors` |
|---|---|---|---|
| `LedgerBackground*` | `#F7F9FC` | `#111418` | `bgBase`（已一致） |
| `LedgerSurface*` | `#FFFFFF` | `#1A1D22` | 卡面底色基准（项目 `l1Bg` 为白/`#1A1D22` 带 alpha） |
| `LedgerOnSurface*` | `#191C20` | `#E1E2E8`（压暗防深色发白） | `text1`（项目浅 `#10141F`、深 `#F4F6FC` 已定稿，不强制改） |
| `LedgerOnSurfaceVariant*` | `#5A6069` | `#A6ACB6` | `text2`（项目已是 `#5A6069` / `#A6ACB6`） |
| `LedgerSurfaceContainerLow*` | `#F4F6F9` | `#15181D` | 内嵌块参考（项目 `innerFill` 浅 `#F4F6F9` / 深 `#24272D`） |
| `LedgerSurfaceContainerHigh*` | `#E8ECF1` | `#24272D` | 分段轨道/高一级内嵌参考 |
| `LedgerSurfaceContainerHighest*` | `#E1E5EB` | `#2C3037` | 按压/悬停内嵌参考（对应项目 `innerFillStrong` `#EFF2F7` / `#2C3037`） |
| `LedgerOutlineVariant*` | `#C9CDD6` | `#3A3F46` | 分割线/细边框参考（项目 `hairline` 偏淡，列表内按钮外环按 `AGENTS.md` `buttonRingLight`） |

### 深色强调色收敛 `deepenedForDark()`（`Theme.kt`）
- Huzai 发现 M3 `tone80` 深色调色板偏白粉彩「发白」，统一对 `primary/secondary/tertiary` 做 HSV 收敛：`saturation = (s * 1.15f).coerceIn(0.45f, 1f)`，`value = (v * 0.85f).coerceIn(0.35f, 1f)`（`Color.kt` / `Theme.kt:89`）。
- 项目适配：本项目 `AccentPresets` 走 `LiquidTheme.colors.accent` 自定色板，不套用 M3 `ColorScheme`，本规则仅作新增强调色时的调色参考（避免深色下把浅色 accent 直接原样提白成粉彩）。

### 语义色
- 点亮金：`#F5B301`（`FeedUi.kt:265` `META_LIGHT_GOLD`）——**只给点亮图标上色，计数数字与 meta 文字统一用次要灰（`onSurfaceVariant`）**。评论图标/数字同样次要灰。
- Huzai 账本语义红 `#E5484D`、绿 `#30A46C` 为通用色彩参考；本项目比分胜率主客色固定用 `colors.accent` 与 `colors.awayBlue`（`#0A84FF`），不混用。

## 2. 信息流卡片（`HZ/ui/components/FeedUi.kt:267` `FeedItem`、`MetaRow`）

结构：左文右图（无图时纯文字，**有图才给文本列最小高度 76dp**，无图不撑高）。

| 部位 | Huzai 实测参数 |
|---|---|
| 根容器 | `fillMaxWidth()` + `clip(RoundedCornerShape(16.dp))` + `background(surface)` + `clickable` + `padding(12.dp)`；`Row` `spacedBy(12.dp)`，默认垂直顶对齐 |
| 文本列 | `weight(1f)`；有图时额外 `heightIn(min = 76.dp)`，内部中部放 `Spacer(Modifier.weight(1f))` 把 meta 行吸到与缩略图底边齐平；无图时不加 76 下限、固定 `Spacer(8.dp)`（**禁止写 `Spacer(Modifier.weight(1f).height(8.dp))`**——`weight` 默认 `fill=true` 会把 `8.dp` 吞成剩余空间） |
| 标题 | `15.sp`、`FontWeight.SemiBold`、`lineHeight = 21.sp`、`maxLines = 2`、`TextOverflow.Ellipsis`、`onSurface` |
| 摘要（desc） | 非空才显示；标题后 `Spacer(4.dp)`；`13.sp`、`onSurfaceVariant`、`lineHeight = 18.sp`、`maxLines = 1` Ellipsis |
| 缩略图 | `width = 100.dp, height = 76.dp`（比例约 4:3）、`clip(RoundedCornerShape(10.dp))`、`ContentScale.Crop`，加载 CDN 缩略图（Huzai 用 `thumbnailUrl(cover, 320)` 小图省带宽） |
| Meta 行 | `Row` 项间距 `12.dp`；每项 `Row` 图标 `14.dp` + 图标与文字 `Spacer(4.dp)` + 文字；文字 `12.sp` `onSurfaceVariant` 单行 Ellipsis |
| Meta 内容顺序 | 点亮图标+数（图标金色 `#F5B301`，数字灰）→ 间距 12dp → 评论图标+数（灰）→ 间距 12dp → **作者名（`author.name` 非空优先，缺失回退 `topic.name` 专区名）** → 时间（可选；项目当前未放时间保持不放） |

### 与本项目当前 `CommonUi.kt` `CompactFeedCard` 的差异（需按 Skill 对齐项）
- 圆角现为 `glassCard(18.dp)` → 改为 **`glassCard(16.dp)`**。
- 标题行高现为 `20.sp` → 改为 **`21.sp`**（带精华/置顶 tag 的 `BasicText` 和无 tag 分支两处都改，tag 胶囊本身不动）。
- 摘要前间距现为 `3.dp` → 改为 **`4.dp`**。
- Meta 点亮数字文字现为 `colors.gold` → 改为 **`colors.text2`**（图标仍 `colors.gold`）；评论与其余 meta 文字统一 `colors.text2`（或沿用 `text3`，同卡内统一一种次要灰，推荐 `text2` 与 Huzai `onSurfaceVariant` 一致）。
- Meta 最右侧文本现为 `item.boardName` → 改为 **`item.authorName?.takeIf { it.isNotBlank() } ?: item.boardName`**（`FeedItem.authorName` 模型字段已存在且解析器已填值，无需改解析器）。
- 文本列排布：项目现在用 `Arrangement.SpaceBetween` + `Row` `padding(top = 8.dp)`。若希望严格与 Huzai 一致，可改为普通 `Column`（标题+摘要块 / `if (hasImg) Spacer(Modifier.weight(1f)) else Spacer(Modifier.height(8.dp))` / MetaRow），**注意不要再用 `Arrangement.SpaceBetween` 叠加固定 `top` padding 造成无图卡底部多留白**。改后真机检查有图 2 行标题与 1 行标题的 meta 均自然贴底不重叠。

### 信息流列表容器（`FeedUi.kt:499` `FeedList`）
- `contentPadding` 水平左右 `16.dp`（项目 `HomeScreen` 已是左右 `16.dp` ✓）。
- 条目间距 `verticalArrangement = Arrangement.spacedBy(12.dp)` → **项目 `HomeScreen` 列表当前是 `8.dp`，改为 `12.dp`**。
- 分页加载更多触发：Huzai 用「可见末项 index ≥ total - 5」+ `snapshotFlow` + `loadMoreArmed` 滞回布尔（进入阈值区且已 armed 才回调一次，离开阈值区才重新 arm），避免「加载完成 true→false 抖动连发请求」。本项目若做分页加载直接采用该滞回模式。

### 列表回顶防顶栏闪一下技巧（`FeedUi.kt:406`）
Huzai 在 `resetKey`（频道/排序切换）变化时用 `SideEffect` 在 apply changes 后、绘制前同步 `listState.requestScrollToItem(0)`，配合一帧遮挡（`LaunchedEffect` 内 `awaitFrame()` 后撤掉）防止「新内容先按旧滚动位置绘制一帧、下一帧才跳回顶部而在顶栏下闪一下」。项目首页/频道切换若出现类似闪动直接复用此思路（不需要时不必新加遮挡层）。

## 3. 比赛卡片（`HZ/ui/pages/ScorePageSchedule.kt:150` `MatchCard`、`TeamScore`）

| 部位 | Huzai 实测参数 | 项目适配说明 |
|---|---|---|
| 卡容器 | `clip(RoundedCornerShape(16.dp))` + `surface` + `padding(14.dp)` + `spacedBy(10.dp)` | 项目比赛卡 `20.dp` 圆角 `glassCard` 为用户定稿，保持 `20.dp` 与 `padding(14.dp)` |
| 左队槽 | `weight(1f)`，`Row` 队标 `32.dp` + `Spacer(8.dp)` + 队名 `15sp`（胜 `Bold` 否则 `Normal`），`maxLines=1` Ellipsis | 项目已一致；队标用项目 `MatchTeamBadge`（**不套 `CircleShape`** 保护 ESPN 方形透明 logo） |
| 右队槽 | 镜像 `weight(1f)`，名字在左（`textAlign = End`，`weight(1f, fill = false)`）+ `Spacer(8.dp)` + 队标在右 | 已一致 |
| 中间比分槽 | `padding(horizontal = 12.dp).widthIn(max = 132.dp)` | 项目 `widthIn(min = 88.dp, max = 112.dp)` 为用户定稿，保持不动 |
| 比分数字 | `AutoFitScore`（`maxFontSize = 20f`，宽度不够逐级缩字号、**不换行不裁切**） | 项目 `widthIn` 内 `20sp` 长比分降 `17sp` 规则已接近，保持不换行 Ellipsis |
| 未开赛比分位 | `14.sp`、`onSurfaceVariant` | 项目现为 `16.sp` SemiBold `text2`（定稿保留） |
| 状态行 | 比分下 `Spacer(2.dp)`，`11.sp`；**只有进行中用主题主色，未开始/已结束/取消一律次要灰** | 核对项目 `MatchHorizontalCard` 非直播状态保持 `colors.text3` 灰、LIVE 才 `colors.accent`（已符合） |
| 赛事行 `introduction` | `12.sp` 灰，`maxLines=1` | **项目用户明确决定卡内不重复显示赛事行，不引入此行**（`AGENTS.md` 红线） |
| 胜率内嵌块 | Huzai 比赛卡原生无胜率条 | 项目保留自有 `WinProbInset`（`innerFill` 14dp 圆角），不加任何打分/赔率内容 |

## 4. 底部悬浮 Tab 栏（`HZ/ui/glass/GlassBottomTabs.kt`、`GlassTab.kt`、`MainActivity.kt:380`）

### Huzai 原版数值（完整记录供参考）
- 外层可见 Row：`.height(64.dp).fillMaxWidth().padding(4.dp)`（槽高 `56.dp`），`drawBackdrop` 的 `effects`：`vibrancy()` + `blur(8.dp)` + `lens(24.dp, 24.dp)`（外层底栏常驻折射，按压时保持）；按压时整栏 `layerBlock` 整体放大 `1 + 16.dp/size.width`。
- 隐藏 Row（`tabsBackdrop`）：`.height(56.dp).padding(horizontal = 4.dp)` + `blur(8.dp)` + `lens(24*pc, 24*pc)` + `drawRect(containerColor)` + `colorFilter = ColorFilter.tint(accentColor)`，整行 `clearAndSetSemantics {}.alpha(0f)`。
- 透镜层：采样 `rememberCombinedBackdrop(backdrop, tabsBackdrop)`，`lens(10.dp*pc, 14.dp*pc, chromaticAberration = true)`、`Highlight.Default.copy(alpha = pc)`、`Shadow(alpha = pc)`、`InnerShadow(8.dp*pc, pc)`，`layerBlock` 内带速度果冻拉伸（`velocity/10` 系数分别限幅 `±0.2` / `∓0.25` 内），高 `56.dp`、`fillMaxWidth(1f / tabsCount)`，`graphicsLayer translationX = value * tabWidth`。
- 单项 `GlassTab`：`Column` `weight(1f).fillMaxHeight()`，`Arrangement.spacedBy(2.dp, CenterVertically)` + `padding(top = 4.dp)`，内部缩放 `LocalLiquidBottomTabScale = lerp(1f, 1.2f, pressProgress)`；图标 `22.dp` 带 `.offset(y = 2.dp)`、下方 `Spacer(2.dp)`、`Text` `12.sp` 带 `.offset(y = (-2).dp)`，图标与文字颜色统一 `onSurface`（Huzai 用「未选中线性图标 / 选中填充图标」区分选中，文字不变色）。
- 重选判定：手势位移 `< tabWidth * 0.25f` 且落点索引等于按下索引才触发 `onTabReselected`。
- 底栏整体显隐（进入二级页或滚动隐藏）：`tabProgress` 用 `spring(DampingRatioMediumBouncy, StiffnessMediumLow)` 驱动 `translationY = (栏高 + bottomPad + 键盘高 + 30.dp) * tabProgress` 滑出屏幕。

### 项目适配裁决
- 项目 `GlassBottomBar`（高 `62dp`、槽高 `54dp`、标签 `11sp`、透镜无 blur、折射 `lens` 定稿参数）是用户已验收结构，**不改这些材质/透镜尺寸**。
- 采纳的信息排布精神：底栏项目控制在 5 个两字短标签（首页 / 比赛 / 数据 / 专区 / 我的），图标沿用现有 `AppIcons`，槽宽由 `tabs.size` 均分自动收缩。

## 5. 顶栏渐进模糊（`HZ/ui/glass/ProgressiveBlur.kt`）
- Huzai 采用 `drawPlainBackdrop` + `blur(8.dp)` + `AlphaMask` shader；衰减曲线 `alpha = smoothstep(0, 0.7 * size.y, size.y - coord.y)`（即顶部 30% 满强度、下 70% 为衰减行程），默认 `tintIntensity = 0.85f`。
- 项目定稿 `TopSoftScrim` 已有 AGENTS 明确约定（渐变参数 `56→76.dp` / 首页 `104→120.dp`、状态栏 `0..statusTop` 不透明 `bgBase` 保护），保持项目定稿不动；仅记录 Huzai 原始 `0.7` 衰减行程作为对比。

## 6. 频道/排序分段条、Chip 与按钮（`HZ/ui/components/FeedUi.kt`）
- 二级排序/分段条（`FeedUi.kt:580` 起）：外框圆角 `20.dp`、内部选中滑块圆角 `17.dp`、内缩 `inset = 3.dp`、条高 `40.dp`、文字 `13.sp`；浅色外层底略压灰（黑 `7%` 或黑 `3%` 见源码）让白色选中胶囊拉开对比。项目自有 `LargeSegmentedControl` 定稿不动。
- 普通 chip（`FeedUi.kt:924` 起）：`padding(horizontal = 12.dp, vertical = 7.dp)`、字号 `13.sp`，按压走统一 `pressScale`（见 `motion-spec.md`）。
- 空态：`Column` `padding(vertical = 48.dp)` 居中，主提示 `15.sp SemiBold` + `Spacer(6.dp)` + 副说明 `13.sp onSurfaceVariant`。
- 骨架块：默认 `RoundedCornerShape(20.dp)`（`FeedUi.kt:1082`）。
