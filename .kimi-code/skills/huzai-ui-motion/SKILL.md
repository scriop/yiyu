---
name: huzai-ui-motion
description: "Huzai（虎扑第三方客户端）UI 排版与动效规范参考（从本地只读源码 .reference/Huzai/ 逐文件实测整理）：Ledger 冷调中性色阶、信息流/比赛卡/底栏/频道排序条精确尺寸字号与行高、Huzai 盖入式二级页转场（280ms）、预测性返回（120ms 收尾 + NonCancellable 回弹）、Initial-pass 即按即缩按压反馈（0.90 MediumBouncy/High）、主 Tab 视差切换与频道滑切（260/120/180ms）、进度条 tween(500)、Toast/Dialog/HalfSheet 动效参数。Use when designing, implementing, reviewing, or aligning UI density, list card layout, touch press feedback, page transitions, tab animations, and progress motion in 一域 ONEFIELD."
license: GPL-3.0
metadata:
  source-reference: ".reference/Huzai/ (https://github.com/Kanezikiiu/Huzai, GPL-3.0, 本地只读，不入 app/src)"
  adopted-date: "2026-12-24"
  scope: "UI metrics, typography rhythm, touch press feedback, transitions & motion specs (not API parsers)"
---

# Huzai UI 与动效规范（一域 ONEFIELD 项目级 Skill）

本 Skill 把 `.reference/Huzai/`（GPL-3.0）的 UI 排版与动效数值提炼成可执行的设计/动效规范。**只参考数值、比例与交互思路，严禁把 Huzai 源码文件放进 `app/src` 或当工程底座**；Huzai 源码路径相对项目根 `.reference/Huzai/app/src/main/java/com/java/myapplication/`（下文简称 `HZ/`）。

## 不可违背的优先级与冲突裁决（先读这段）

1. **项目硬红线最高**：严禁评分/打分模块与任何打分字段（Huzai 的「评分」Tab、`score_tree`、`scoreItemInfo`、`PlayerScoreCard` 一律不引入）；严禁任何赔率/盘口/去水数据；不克隆 Huzai 代码。
2. **用户已确认的「液态玻璃 + 纯色中性底」方向优先**：底层玻璃库与材质 API 仍按 `kyant-liquid-glass` skill（`io.github.kyant0:backdrop:2.0.2`）。本 Skill 中的 Huzai `MaterialTheme.colorScheme`/`Surface`/M3 `PullToRefreshBox` 只对应到本项目的 `LiquidTheme.colors`、自研玻璃/纯色卡组件与自研下拉刷新（`PullRefresh.kt`），**严禁因参考 Huzai 往项目引入 Material3 页面壳或组件**。
3. **本项目已定稿且用户明确认可的 chrome 参数不推翻**（详见 `AGENTS.md`）：
   - 底栏玻璃透镜结构（`GlassBottomBar` 高 `62dp`、槽高 `54dp`、标签 `11sp`、透镜宽严格 `itemWPx`、`graphicsLayer` 平移、透镜不叠 `blur`）不改成 Huzai 原始 `64/56dp`；本 Skill 提供的是 5 槽下仍符合节奏的信息排布规则。
   - 比赛卡 `20.dp` 圆角 `glassCard`、卡内**不重复显示赛事行 `leagueIntro`**、比分槽 `widthIn(88.dp, 112.dp)`、队标用方/圆角自适应展示 ESPN 透明底队徽（**不套 Huzai `CircleShape` 硬裁**，否则会切掉 ESPN 队徽四角）均保持项目定稿。
   - 底栏/频道条/分段控件的 `liquidLensDrag` 透镜手势栏**严禁再叠本 Skill 的卡片/chip 按压缩放 `pointerInput`**，避免干扰透镜拖动。
4. **本 Skill 主导的范围（必须按它执行）**：信息流卡片尺寸/字号/间距节奏、列表条目间距、普通卡片与非透镜小按钮的按压反馈、二级页转场时长与视差规则、数据比例条过渡动效、下拉回顶防闪与加载更多防连发节奏。具体「Huzai 原值 vs 本项目采纳定稿」见下表与 `references/`。

## 本项目采纳定稿速查表（编码直接用这张表）

### UI 与排版（详见 `references/ui-spec.md`）
| 项目 | Huzai 原值 | 本项目采纳定稿 |
|---|---|---|
| 页面/卡面底色 | 浅 `#F7F9FC` / `#FFFFFF`；深 `#111418` / `#1A1D22` | 完全一致（`colors.bgBase` 已是这两个值） |
| 信息流卡 | 圆角 `16dp`、`padding(12.dp)`、图文间距 `12dp` | 圆角 **`16.dp`**（把旧 `18.dp` 改回 16）、`padding(12.dp)`、间距 `12.dp`（`glassCard(16.dp)`） |
| 信息流标题 | `15sp SemiBold`、`lineHeight 21.sp`、`maxLines=2` | **`15sp` / `SemiBold` / `21.sp`**（把旧 20sp 行高改 21sp） |
| 信息流摘要 | `13sp` 次要灰、`lineHeight 18.sp`、前间距 `4.dp`、`maxLines=1` | `13sp`（`colors.text2`）/ `18.sp` / 前间距 **`4.dp`**（旧 3dp 改 4） |
| 信息流文本列/缩略图 | 有图列 `heightIn(min=76.dp)` + `weight` 吸底；无图固定间隔 `8.dp`；图 **`100×76.dp` 圆角 `10.dp`** | 保持一致（`100×76.dp` / `10.dp` 圆角已是 Huzai 值） |
| 信息流 Meta 行 | 项间距 `12.dp`、图标 `14.dp`+间距 `4.dp`、文字 `12sp` 灰；点亮仅图标金（`#F5B301`），数字文字也是灰；**作者名优先、缺失回退专区名** | 文字统一 **`colors.text2` 或 `text3` 灰**（点亮数字文字不要金色，只图标 `colors.gold`）；右侧文字 **`authorName?.takeIf{it.isNotBlank()} ?: boardName`** |
| 信息流列表间距 | `Arrangement.spacedBy(12.dp)`、左右 `16.dp` | **`spacedBy(12.dp)`**（把首页 `HomeScreen` 的 `8.dp` 改为 `12.dp`） |
| 比赛卡内部 | `padding(14.dp)`、队标 `32.dp`、队名与队标距 `8.dp`、队名 `15sp`（胜 Bold）、比分 `20sp` 自适应不换行、状态 `11sp`（仅直播主色，其余灰） | 沿用现有 `MatchHorizontalCard`（上述项已一致）；状态色确认非直播一律用灰 |
| 底栏单项内容 | 垂直列 `Column` 间距 `2.dp`、图标 `22dp`、文字 `12sp`；本项目底栏保持高 62/槽高 54、文字 `11sp` | 保持项目 `GlassBottomBar` 参数，只把 `tabs` 改为定稿 5 项 |

### 动效（详见 `references/motion-spec.md`）
| 场景 | Huzai 原值 | 本项目采纳定稿 |
|---|---|---|
| 二级页推入（盖入） | `tween(280)`（默认 `FastOutSlowInEasing`）、上层 `100% → 0` 全宽滑入、下层静止 | **`tween(280, easing = FastOutSlowInEasing)`**、上层 `initialOffsetX = { it }`、下层 `EnterTransition.None`（去掉旧 340ms 自定义曲线） |
| 二级页返回（退场） | `tween(280)`、上层 `0 → 100%` 滑出、下层静止无视差 | **`tween(280, FastOutSlowInEasing)`**，pop 下层去掉 `-0.12f` 视差改 `EnterTransition.None` |
| 预测性返回松手收尾 | 跟手 `1 - event.progress`；提交后 `tween(120)`；取消 `NonCancellable { progress.snapTo(1f) }` | `predictivePopTransitionSpec` 用 **`tween(120, easing = FastOutSlowInEasing)`**（下层仍 `EnterTransition.None`）；Nav3 自管跟手与回弹 |
| 点击底栏切 Tab（非跟手拖动） | Huzai 主 Tab `tween(280)` 视差+淡切 | 保留 `HorizontalPager` 跟手横滑；点击时 `pagerState.animateScrollToPage(index, tween<Float>(280, easing = FastOutSlowInEasing))`（`motionReduced` 仍 `scrollToPage` 直跳） |
| 小件/chip/胶囊按钮按压 | **按下 `0.90f`**、`spring(DampingRatioMediumBouncy, StiffnessHigh)`、Initial pass 立即捕获、无 ripple | 非透镜按钮/chip 统一挂 **`pressScaleFeedback(0.90f)`** |
| 大卡片按压（信息流/比赛/球队球员卡等） | Huzai 大卡片走系统 ripple 无缩；本项目卡片 `indication = null` 无反馈 | 大卡片最外层 modifier 首位挂 **`pressScaleFeedback(0.97f)`**（项目适配值，缩卡片整体底+内容） |
| 数据比例条过渡 | `tween(500, easing = FastOutSlowInEasing)`（球员/统计条 550ms 亦属同档） | 胜率条、两队数据对比双比例条统一 **`tween(500, FastOutSlowInEasing)`** 平滑变化 |
| 减少动态效果 | Huzai 部分支持；项目全局 `motionReduced`/`reduceMotion` | `motionReduced = true` 时**所有按压缩放、进度条动画、转场动画全部关闭**直接到位 |
| 重选已选中底栏 Tab | Huzai 首页/比赛重选发刷新信号 | **按项目最新规则：只在首页（索引 0）触发回顶 `homeVm.selectChannel(...)`，严禁比赛 Tab 重选强制刷新** |

## 参考资料索引
- `references/ui-spec.md`：Ledger 中性色阶与深色强调色收敛、信息流/比赛卡/底栏/分段排序条/按钮/空态/骨架全部实测尺寸、回顶防闪与分页滞回加载技巧。
- `references/motion-spec.md`：所有动画的出处文件与精确 `tween`/`spring` 参数、`DampedDragAnimation` 弹簧值、手势管线与防卡死护栏。

## 交付检查
- 改 UI 排版或动效前先查本 Skill 对应表格；不要凭感觉写 `tween(300)`、`spring(0.5)` 等未对齐数值。
- 不破坏「玻璃不叠玻璃」与「列表流内按钮不采样 `chromeBackdrop`」规则；新增非采样按钮外观仍守 `AGENTS.md` 的 `solidGlassButton`/`tintedGlassButton` 边缘规范（按压缩放 Modifier 只负责 `graphicsLayer` 缩放，不改按钮底色/描边）。
- 改动涉及本 Skill 已列明约定变化时，同步更新项目根 `AGENTS.md` 对应条款，避免后续会话把数值改回旧值。
