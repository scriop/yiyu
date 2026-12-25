# Huzai 动效规范实测明细

出处根目录：`.reference/Huzai/app/src/main/java/com/java/myapplication/`，下文简称 `HZ/`。
注意：Huzai 源码里 `tween(ms)` 未显式传 `easing` 时，Compose `tween` 的**默认 easing 就是 `FastOutSlowInEasing`**（`CubicBezierEasing(0.4, 0, 0.2, 1)`）。以下凡写 `tween(ms)` 者均等价于 `tween(ms, easing = FastOutSlowInEasing)`。

## 1. 页面与 Tab 转场

### 1.1 二级页盖入 / 盖出（Huzai 核心签名转场）
出处：`HZ/ui/pages/AboutPage.kt:114`、`CommonScorePage.kt:205`、`ThreadDetailPage.kt` 等几乎所有二级页（`grep "progress.value"` 可核对 30+ 处同一模式）。
- 状态：`val progress = remember { Animatable(0f) }`，`1f` = 页面完全就位，`0f` = 完全在屏幕右缘外。
- 进入：`progress.animateTo(1f, tween(280))`（**280ms，默认 `FastOutSlowInEasing`**）。
- 退出（点击返回/关闭）：`progress.animateTo(0f, tween(280))`，播完再回调卸载页面（`onClose()`），**不要先卸载再播动画**。
- 位移公式（根容器）：`Modifier.graphicsLayer { translationX = (1f - progress.value) * size.width }`（**100% 屏宽滑入盖在底层页上**）。
- 下层页面：**保持静止**（Huzai 下层不做 `-12%` 左视差、不做交叉淡化；上层卡需不透明底色覆盖下层）。仅弹窗/浮层类遮罩用 `Color.Black.copy(alpha = 0.25f * progress.value)`（如 `TeamFilter.kt:215`）。
- 特例：`LoginPage` 用 `alpha = progress.value`（纯淡入）；子评论/底部弹层页 `PlayerDetailSubCommentSheet` 用 `translationY = (1f - progress.value) * size.height`（自下而上）。
- 预测性返回手势（`PredictiveBackHandler`）：
  - 正在 `closing` 退场时吞掉手势事件（`events.collect { }`）防二次触发。
  - 正常手势：手指滑动时实时 `progress.snapTo(1f - event.progress)`。
  - 越过系统提交阈值松手：`progress.animateTo(0f, tween(120))`（**120ms 收尾退出**）再回调关闭。
  - 手势取消（`CancellationException`）：**必须在 `withContext(kotlinx.coroutines.NonCancellable)` 中执行 `progress.snapTo(1f)` 再 `throw e`**（Huzai 注释说明：普通 `animateTo(1f)` 回弹途中若再被手势取消，会永久停在 `0.99x` 导致页面残留几像素右移露出白边）。

**项目适配（Nav3 `AppRoot.kt`）**：
> **2026-12-25 重要变更**：下方旧的「Huzai 280ms 盖入、下层 `EnterTransition.None` 静止、预测返回 120ms」定稿映射**已被用户最新 iOS 27 NavigationStack 对称视差规范取代**。本节 1.1 上文仅保留 Huzai 原始出处存档，编码时**严禁**按旧映射把下层改回 `EnterTransition.None`。

- 项目用 Navigation 3 `NavDisplay` 而非每页自挂 `PredictiveBackHandler`，跟手位移与手势取消回弹交给 Nav3 运行时驱动 transitionSpec（不手写冲突的全局手势）。
- **当前有效定稿（iOS 27 对称视差，push 与 pop 下层严格互逆）**：
  - 统一 spec：`val spec = tween<androidx.compose.ui.unit.IntOffset>(durationMillis = 350, easing = CubicBezierEasing(0.32f, 0.72f, 0.0f, 1f))`（无超调减速曲线，防下层推出正偏移露底）。
  - `transitionSpec`（push）：`slideInHorizontally(initialOffsetX = { it }, animationSpec = spec)`（上层 `100%→0`）`togetherWith slideOutHorizontally(targetOffsetX = { (-it * 0.25f).toInt() }, animationSpec = spec)`（下层 `0→-25%`）。
  - `popTransitionSpec`（普通返回）：`slideInHorizontally(initialOffsetX = { (-it * 0.25f).toInt() }, animationSpec = spec)`（下层 `-25%→0`）`togetherWith slideOutHorizontally(targetOffsetX = { it }, animationSpec = spec)`（上层 `0→100%`）。
  - `predictivePopTransitionSpec`：`spec` 取 `tween<IntOffset>(durationMillis = 220, easing = FastOutSlowInEasing)`，下层同样 `slideInHorizontally(initialOffsetX = { (-it * 0.25f).toInt() }, animationSpec = spec)`（`-25%→0`）+ 上层 `slideOutHorizontally(targetOffsetX = { it }, animationSpec = spec)`（`0→100%`），下层绝不写死 `EnterTransition.None`。
  - `reduceMotion`（`motionReduced`）分支三个均保持 `EnterTransition.None togetherWith ExitTransition.None` 直接切换。
  - `sizeTransform = null` 保持不变；各顶层页面根容器保持不透明 `colors.bgBase` 防滑动时透出下层黑/白底。

### 1.2 主 Tab 切换（`MainActivity.kt:254`）与频道页切 Tab（`TabSwipe.kt`）
- 主 Tab（Huzai 主 Activity）：四页常驻组合，非当前页 `offset` 目标 = `+0.167f`（索引在当前页右边时）或 `-0.167f`（左边时），即 **±1/6 屏宽视差**，`alpha` 目标非选中 `0f` / 选中 `1f`；两者均 `animateFloatAsState(target, tween(280))`；选中页 `zIndex = 1f`；**只在动画进行中挂 `Modifier.graphicsLayer`**（落定后 `offset==0 && alpha==1` 时不挂 `graphicsLayer`，防止把视频 `SurfaceView` 推进 Surface 事务路径引发崩溃），并加 `.tapGuard()` 防止 `alpha=0` 后台页被误点穿透。
  - 项目适配（2026-12-25 更新，取代旧 280ms 连滚规则）：项目主壳用 `HorizontalPager`（手指横滑跟手，保留不改）。点击底栏切 Tab 时：**相邻槽（`|index - pagerState.currentPage| <= 1`）**用 `pagerState.animateScrollToPage(index, tween<Float>(260, easing = FastOutSlowInEasing))` 连续滑页；**跨多槽（`> 1`）**用 `pagerState.scrollToPage(index)` **瞬时直达不连滚闪过中间页**，同时底栏 `bottomLensState` 调 `requestBridge` 用 `spring(0.85f, 420f)` 桥接滑到新槽；`motionReduced` 直接 `scrollToPage(index)` 且关闭透镜桥接；重选 Tab 仍只对索引 0（首页）回顶，其余不刷新。
- 频道/内嵌 Tab 滑切（`HZ/ui/components/TabSwipe.kt:259`）常量：
  - `TAB_SLIDE_MS = 260`：方向性切换 `slideInHorizontally(tween(260)) { it } + fadeIn(tween(260))` togetherWith `slideOutHorizontally(tween(260)) { -it } + fadeOut(tween(260))`（反向时偏移取负）。
  - `TAB_FADE_MS = 120`：同位置或方向为 0 时纯淡入淡出 `fadeIn(tween(120)).togetherWith(fadeOut(tween(120)))`。
  - `TAB_SETTLE_MS = 180`：位移归位动画 `tween(180)`。
  - `TAB_PRELOAD_DELAY_MS = 320L`：预加载延迟。
  - 项目适配：主要供以后内嵌非 Pager 的频道切换参考；当前首页频道 `HorizontalPager` 跟手逻辑不动。

## 2. 按压反馈（`HZ/ui/components/FeedUi.kt:790`）

### Huzai 唯一小件按压定义
- `rememberPressScale(interaction: MutableInteractionSource)`：`pressed` 由 `interaction.collectIsPressedAsState()` 得出，`scale = if (pressed) 0.90f else 1f`，动画 **`spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh)`**（无显式 duration，弹簧即时跟手带轻微过冲回弹），无 ripple。
- `rememberInstantPressScale()`（可滚动容器内推荐）：用 `Modifier.pointerInput(Unit) { awaitEachGesture { awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial); pressed = true; waitForUpOrCancellation(pass = PointerEventPass.Initial); pressed = false } }` 在 **Initial pass** 直接捕获按下，解决 `LazyRow`/`LazyColumn` 中 `clickable` 的按压反馈被父级滚动手势判定推迟（「按住一会儿才缩」）的问题；`onClick` 仍由原组件自身的 `clickable` 处理。
- `Modifier.pressScale(scale)`：`this.graphicsLayer { scaleX = scale; scaleY = scale }`。

### 项目采纳定稿
- 项目自研 `Modifier.pressScaleFeedback(targetScale: Float = 0.90f, enabled: Boolean = true)`（`ui/components/PressFeedback.kt`）：
  - **2026-12-25 弹簧参数已更新（用户反馈原 0.5 阻尼弹簧过冲回弹显廉价）**：统一改为临界阻尼无过冲 **`spring(dampingRatio = 1f, stiffness = 520f, visibilityThreshold = 0.001f)`**，禁止改回 `DampingRatioMediumBouncy`。
  - 用 `pointerInput(active)`（含 `LocalMotionReduced`），Initial pass 监听 down 与 up/cancel 不消费任何事件（`requireUnconsumed = false`）。
  - `scale` 用 `animateFloatAsState` 配合上述无过冲弹簧，`State.value` 只在 `graphicsLayer` lambda 内读取。
  - 最外层（或返回链末尾）挂 `Modifier.graphicsLayer { val s = scale.value; scaleX = s; scaleY = s }`（注意 `animateFloatAsState` 的 `State` 在 `graphicsLayer` lambda 内读取以只触发 layer 重绘不重组）。
  - `enabled = false` 时直接不挂缩放 `pointerInput` 并保持 `1f`；在 `motionReduced` 页面把 `enabled` 传 `false` 或由内部读取 `LocalLiquidColors` 对应 reduce 状态关闭动画。
- 挂载位置与倍率：
  - 小件/非透镜胶囊按钮/chip（如比赛页非选中筛选 chip、筛选页 chip 等——若这些已是 `solidGlassButton`/`tintedGlassButton`，直接把 `pressScaleFeedback` 放在按钮 modifier 最外层）：**`0.90f`**。
  - 大卡片：`CompactFeedCard`、`MatchHorizontalCard` 根容器最外层（**在 `glassCard` 与 `padding` 之前**，保证卡片底色与描边跟着一起缩放）挂 **`0.98f`**（2026-12-25 起由 0.97 调整为 0.98，配合无过冲弹簧）。
  - **禁止挂载的位置**：底栏 `GlassBottomBar`、频道条 `GlassChannelBar`、分段控件 `LargeSegmentedControl` 的内部槽位/Row（它们走 `liquidLensDrag` 透镜手势，叠 pointerInput 会干扰透镜拖动）；底栏透镜自身放大由 `DampedDragAnimation`/`liquidLens` 已有弹簧负责。

## 3. 弹簧与阻尼参数总表（Huzai 实测出处）

> 注：本表为 **Huzai 源码实测原值**存档；其中「二级页盖入/盖出 280ms 下层静止」「预测返回 120ms」「主 Tab 切页 280ms 连滚」在本项目中已不作为采纳定稿（项目采纳值见上文 1.1/1.2 的 iOS 27 对称视差与跨槽瞬达+桥接定稿）。

### 普通 `tween` 参数
| 场景 | Huzai 数值 | 出处 |
|---|---|---|
| 二级页盖入/盖出 | `tween(280)` | `AboutPage.kt:121`、`CommonScorePage.kt:214` 等 |
| 预测性返回松手完成退出 | `tween(120)` | `AboutPage.kt:144`、`CommonScorePage.kt:232` |
| 主 Tab 位移/透明度 | `tween(280)`（offset ±0.167 屏宽、alpha 1↔0） | `MainActivity.kt:272` |
| 频道切页滑动+淡入淡出 / 纯淡切 / 归位 | `tween(260)` / `tween(120)` / `tween(180)` | `TabSwipe.kt:259` |
| 半屏弹层打开（`progress` 1→0） / 关闭（0→1） | 位移公式 `translationY = progress * size.height`（`progress` 0=就位、1=滑出屏底），打开 `tween(300, FastOutSlowInEasing)`、关闭 `tween(260, FastOutSlowInEasing)` | `HalfSheet.kt:67,107` |
| 数据比例条填充（左右胜率/占比条） | `tween(500, easing = FastOutSlowInEasing)`（部分长条 `tween(550, FastOutSlowInEasing)`） | `NbaStatsExtras.kt:353`、`PlayerDetailCards.kt:335` |
| 列表程序性滚动 | `listState.animateScrollBy(delta, tween(240, easing = FastOutSlowInEasing))`（或 `tween(460)` 长距动画见源码上下文） | `NbaStatsPage.kt:1011,1035` |
| Dialog 遮罩淡入 / 弹窗关闭与遮罩淡出 | `tween(180)` / `tween(150)` | `GlassDialog.kt:95,99` |
| Toast 透明度 | `tween(180)`（位置：屏幕中下方距底 `180.dp` 不压底栏） | `HuzaiToast.kt:107` |
| 图片查看器进入 / 控件显隐 | `tween(280)` / `fadeIn(tween(160))` + `fadeOut(tween(120))` | `ImageViewer.kt:124,289` |

### `spring` 参数（写法为 `spring(dampingRatio, stiffness)`，未写 `visibilityThreshold` 则用默认）
| 场景 | dampingRatio | stiffness | 目标/说明 | 出处 |
|---|---|---|---|---|
| 小件/chip/按钮按压缩放 | `DampingRatioMediumBouncy`（≈0.5） | `StiffnessHigh`（≈1500） | 按下 `0.90f`、松开 `1f` | `FeedUi.kt:795,824` |
| 排序/分段条滑块归位 | `0.72f` | `StiffnessMediumLow`（≈300） | `Animatable` 滑到选中索引 | `FeedUi.kt:588` |
| 底栏整体滑出/回归 | `DampingRatioMediumBouncy` | `StiffnessMediumLow` | 进入二级页 `1f` 隐藏、返回 `0f` 回归 | `MainActivity.kt:320` |
| Toast 缩放（1f ↔ 0.86f） | `DampingRatioMediumBouncy` | `StiffnessMediumLow` | 轻微过冲 Q 弹 | `HuzaiToast.kt:99` |
| Dialog 弹体入场 | `DampingRatioMediumBouncy` | `StiffnessMedium`（≈400） | `pop` 到 `1f` | `GlassDialog.kt:89` |
| 底栏拖动整栏横向微移归位 | `1f`（无过冲） | `300f`（`visibilityThreshold = 0.5f`） | 最大微移仅 `4.dp`（`EaseOut` 衰减） | `GlassBottomTabs.kt:159` |
| `DampedDragAnimation` 内部（Huzai 底栏透镜拖动） | 见右 | 见右 | value：`spring(1f, 1000f, threshold)` 与 `spring(0.5f, 300f, threshold*10)`；scale：`spring(1f, 1000f, 0.001f)` 与 `spring(0.6f, 250f, 0.001f)` / `spring(0.7f, 250f, 0.001f)` | `DampedDragAnimation.kt:31` |
| 玻璃透镜按压 `pressProgress`（`InteractiveHighlight`） | `0.5f` | `300f` | `pressProgress` 0↔1 弹簧 | `InteractiveHighlight.kt:27` |

项目适配：`liquidLensDrag` / `liquidLensGlass` 的按压弹簧（项目定稿 `spring(0.62, 380)` 等）属于已验收透镜手感，**不改成 Huzai 参数**；本表弹簧参数只用于非透镜的新增按压、弹层与内容反馈。

## 4. 动效降级与性能铁律
- 所有非必要动画（按压缩放、进度条过渡、页面转场）在 `motionReduced` / `reduceMotion` 为 `true` 时必须关闭或瞬跳。
- 缩放在 `Modifier.graphicsLayer { }` 块内读取动画 state，避免动画每帧触发整棵 Compose 子树重组（遵守 `jetpack-compose-performance`）。
- 常驻页面不要长期挂空闲 `graphicsLayer` 图层（尤其含播放器/视频区域）：需要动画时才挂，动画结束 `scale == 1f` 时 `graphicsLayer` 的矩阵本身为单位矩阵开销最小，但仍应避免无意义的 `alpha < 1f` 常驻离屏层。
- 页面/卡片在动画过程中不可被下层隐形页误触：自写动画容器需加 `zIndex` 与点击穿透守卫。
