# 一域 ONEFIELD 下一大版本规格：ABC 软件功能包 + iOS 27 平衡统一 + 删节日开关

> 【2026-12-25 最新复核补丁（基于已发布的 1.0.3 代码，本节行号优先于下文旧行号）】
> - 当前仓库 `main` 与 `origin/main` 一致在提交 `4bf64fa feat: 一域 ONEFIELD 1.0.3 正式版`，`versionCode = 4`、`versionName = "1.0.3"`，工作区无未提交改动；本批严禁修改版本号。
> - 已落地的新功能（本批不要重复实现或改动其核心逻辑）：球员详情五模块重构与虎扑风投篮热区已落地，球员详情缓存前缀已升级为 `NBA_PLAYER_DETAIL_CACHE_PREFIX = "nba_player_detail_model_v3_"`（本批严禁改该缓存 key）；刚合入加时赛适配（`OvertimeAdaptationTest`），MatchDetailScreen 有少量加时相关代码改动，保留勿覆盖。ABC 包、iOS 按压/弹窗/透镜统一、删节日开关经 grep 核实均未实现，可完整实施。
> - 最新定位锚点（先用 Grep/Read 确认，不要只信数字）：
>   · `AppRoot.kt`：`fun AppRoot(repo: AppRepository)` 在约 109 行（追加默认参数 externalMatchRoute 到该函数参数末尾）；更新 notice 的 `android.widget.Toast.makeText` 在 139 行；首启弹窗 `DisclaimerOverlay` 在约 384–450 行；`entry<MainShellRoute>` 内 `MainShell(...)` 调用块（传新增回调处）在其上方约 212–227 行；`AppRoot` 根布局末尾有 `UpdateDialogHost(...)`（在其附近、首启免责同意后层级挂 `LiquidToastHost`）。
>   · `MainShell.kt`：`fun MainShell` 在约 70 行；`rememberPagerState(initialPage = 0, ...)` 在约 86 行；`festivalEnabled = settings.festivalCards` 在 **184 行**（删除此行实参）；`HomeContent(...)` 在约 173–178 行；`MeContent(...)` 在约 211 行附近；`MatchScreen` 在 UI 文件中实际函数名是 `MatchContent`（`MatchScreen.kt:93`），`HomeScreen` 中实际函数名是 `HomeContent`（`HomeScreen.kt:51`）——不要搜错函数名。
>   · `MatchDetailScreen.kt`（因加时适配行号偏移）：日历按钮 `ACTION_INSERT` 在 **194 行**（所在 `rightAction` 约 182–210 行）、日历 `Toast.makeText` 在 **202 行**；`glassCard(18.dp)` 在 **1323 行**；伤停 `positionAbbr` 的 `fontSize = 10.sp` 在 **2301 行**。
>   · `CommonUi.kt`：信息流 tag 标签 `fontSize = 10.sp` 在 **160 行**（「精华」硬编码 `#E68A00`/`#C97700` 在约 149/157 行）；注意 `CommonUi.kt:304` 还有一处 `val fontSize = if (size >= 50.dp) 15.sp else 10.sp`，那是 `MatchTeamBadge` 队徽小尺寸回退缩写字母的**图形内嵌字号**，为避免 20dp 小徽标 3 字母溢出**保留不改**（UI 正文小字只改其余 3 处）。
>   · `PlayerDetailScreen.kt`：`fun PlayerDetailScreen` 在约 194 行，文本 `"●"` 在 **687 行**（先 Read 周边确认用途再决定是否改小圆 Box，不硬套）。

> 本文件为开发会话的完整规格附件。文中标注的行号是参考位置，开工时必须先用 Read/Grep 定位磁盘最新文件局部修改，严禁整文件覆盖并发改动。
> 原型文件：`prototype/feature-redesign/ios-settings.html`（「使用偏好」主大页与两个纯文字 ✓ 单选子页——**以此为准**）；`prototype/feature-redesign/remind-menu.html`（底部玻璃面板与权限 Alert 的材质、Overlay 与圆角参考，**面板内部按钮以本文件「48dp 胶囊按钮组」为准**）；`prototype/feature-redesign/index.html` **仅**参考 `me`、`match-filter`、`home-fav` 三屏（该文件中 `prefs-top`/`prefs-bottom` 是已废弃的胶囊网格方案，严禁照做）。
>
> 硬性红线：
> - 本任务只写代码与测试验收：严禁修改 `versionCode`/`versionName`，不打包上传、不发 Release、不动 Gitee，未经用户明确要求不 `git commit`/`git push`。
> - 严禁任何赔率/盘口数据；所有新增 UI 文案与 LegalCopy 新插入句子严禁含「赔率」「Moneyline」「去水」「投注建议」。无评分模块、不用 material3（底部面板与弹窗用 `androidx.compose.ui.window.Dialog` 自研）、不引新第三方依赖、不加 `RECEIVE_BOOT_COMPLETED` 开机自启权限、不加精确闹钟权限（`SCHEDULE_EXACT_ALARM`/`USE_EXACT_ALARM`）。
> - 严禁修改顶栏模糊组件 `UnifiedTopChrome` / `TopSoftScrim` 的参数或自绘模糊顶栏；所有弹窗 Overlay 只用纯色半透明遮罩，**严禁叠加 blur**。
> - 字体统一整数 sp、显式整数 lineHeight、`letterSpacing = 0.sp` + `LiquidLineHeightStyle`；主卡圆角 `26.dp`、次卡/横幅 `20.dp`；开关沿用 `GlassSwitch`、分段切换沿用 `LargeSegmentedControl`；不修改底栏/频道/分段透镜手势（`liquidLensDrag`）。

---

## 1. 任务 A：使用偏好、启动落地页、比赛默认显示（SettingsStore / 路由 / 页面）

### 1.1 SettingsStore.kt 新增字段
`AppSettings` 末尾追加默认参数，**必须同时修改 `read()` 和 `update()` 里的 `prefs.edit()` put 链**（该类是手动逐字段 put，漏改 update 会导致改其它设置时新字段落盘丢失），SharedPreferences 文件名 `"hujrs_settings"` 不变：

| 字段 | 类型与默认值 | 白名单 / SharedPreferences key 名 |
|---|---|---|
| `startupTab` | `String = "home"` | `"startupTab"`，合法值 `home/match/data/zone/me/last`（对应首页 0、比赛 1、数据 2、专区 3、我的 4、`last` 上次离开的页面） |
| `lastMainTab` | `String = "home"` | `"lastMainTab"`，合法值 `home/match/data/zone/me` |
| `matchDefaultSport` | `String = "all"` | `"matchDefaultSport"`，合法值 `all/remember/basket/football/esport` |
| `lastMatchSport` | `String = "all"` | `"lastMatchSport"`，合法值 `all/basket/football/esport` |
| `autoApplyTeamFilter` | `Boolean = true` | `"autoApplyTeamFilter"` |
| `autoNearestMatchDay` | `Boolean = false` | `"autoNearestMatchDay"` |
| `remindLeadMinutes` | `Int = 15` | `"remindLeadMinutes"`，仅允许 `15/30/60` |
| `homeFavSchedule` | `Boolean = true` | `"homeFavSchedule"` |
| `matchRemindersJson` | `String = ""` | `"matchRemindersJson"`（存已设提醒 JSON 数组） |
| `recentPlayersJson` | `String = ""` | `"recentPlayersJson"` |
| `recentTeamsJson` | `String = ""` | `"recentTeamsJson"` |

- 顶层或 companion 纯函数供单测调用：`normalizeStartupTab(raw: String?): String`、`normalizeMatchDefaultSport(raw: String?): String`、`normalizeLeadMinutes(v: Int): Int`（非法一律回默认值 `"home"` / `"all"` / `15`）。
- setter：`setStartupTab`、`setLastMainTab`、`setMatchDefaultSport`、`setLastMatchSport`、`setAutoApplyTeamFilter`、`setAutoNearestMatchDay`、`setRemindLeadMinutes`、`setHomeFavSchedule`、`setMatchRemindersJson`（前三个字符串 setter 内部过白名单）。
- 最近浏览：`@Serializable data class RecentEntry(val id: String = "", val name: String = "", val logoUrl: String? = null)`；纯函数 `upsertRecent(list: List<RecentEntry>, item: RecentEntry, max: Int = 8): List<RecentEntry>`（同 `id` 去重提到最前、新项插最前、超过 `max` 截断，空 `id` 忽略）。JSON 用 `Json { ignoreUnknownKeys = true }` 序列化/反序列化（解析异常返回空列表）。方法：`recentPlayers()`、`recentTeams()`、`recordRecentPlayer(id: String, name: String)`、`recordRecentTeam(id: String, name: String, logoUrl: String?)`、`clearRecentPlayers()`、`clearRecentTeams()`（写入走 `update` 持久化到对应 json 字段）。
- 记录时机：`TeamDetailViewModel` 初始化或加载时调 `recordRecentTeam(espnTeamId, nameCn, logoUrl)`（`nameCn` 非空时记）；`PlayerDetailViewModel` 在详情加载成功拿到 `d.profile` 后调 `recordRecentPlayer(athleteId, displayName(profile.nameEn).ifBlank { profile.nameEn })`（无详情失败不记）。

### 1.2 新路由与接线
- `ui/navigation/Routes.kt` 新增三个 `@Serializable` 路由：
  - `data object UsagePrefsRoute : NavKey`
  - `data class UsageOptionRoute(val kind: String) : NavKey`（`kind` 仅取 `"startupTab"` / `"matchSport"`）
  - `data object MatchRemindersRoute : NavKey`
- `AppRoot.kt` 注册 `entry<UsagePrefsRoute>`、`entry<UsageOptionRoute>`、`entry<MatchRemindersRoute>`，全部走现有 `NavDisplay` 标准二级页转场参数（不要自定义新转场），`onBack = pop`，内部跳转 `backStack.add(...)`，提醒列表跳比赛用 `{ r -> backStack.add(r) }`。
- `MeScreen.kt` 的 `MeContent` 参数**末尾追加**带默认值参数（原参数顺序不动）：
  `onOpenUsagePrefs: () -> Unit = {}`、`onOpenTeamRoute: (TeamDetailRoute) -> Unit = {}`（`MainShell` 同样末尾追加透传并在 `AppRoot` `MainShell(...)` 调用处传 `{ r -> backStack.add(r) }`；球员跳转直接复用 `MainShell` 已有的 `onOpenPlayer: (String) -> Unit`）。

### 1.3 「我的」页（MeScreen.kt 的 MeContent）
1. 品牌头卡 `brand_header` 保持不动。
2. 品牌头卡后插入最近浏览模块（仅当最近球队或最近球员任一非空时显示）：`GroupCaption("最近浏览")` + 一张 `glassCard(26.dp).padding(16.dp)` 卡：
   - 卡顶行左侧灰字「最近打开」或「球队/球员」分行标签、右上小字「清空」（外层热区 ≥44dp，点击调 `clearRecentPlayers()` + `clearRecentTeams()`）。
   - 「球队」标签（12/16 `text2`）下一行横向可换行胶囊（`FlowRow`，间距 `8.dp`，每个胶囊外层 `heightIn(min = 44.dp)` 保证热区）：`solidGlassButton()`（默认 Capsule）胶囊高 `34.dp`，内放 `20.dp` 队徽 `AsyncImage`（失败回退 `colors.innerFill` 首字块）+ 队名 `13sp`；点击调 `onOpenTeamRoute(TeamDetailRoute(e.id, e.name, e.logoUrl))`。
   - 「球员」标签下一行类似胶囊：`22.dp` 圆形头像 + `e.name`（中文名超 6 字可单行 Ellipsis 限宽 120dp）；点击调 `onOpenPlayerId`/`onOpenPlayer(e.id)`。
3. 「偏好设置」组卡 `settings_card` 改为 **3 行 `MeRow`**（沿用现有 `MeRow` 样式与分割线）：
   - 行 1 原 `外观与液态玻璃`（副标 `深浅色、主题色与玻璃效果`，`iconPath = AppIcons.Sparkles`，`onClick = onOpenAppearance`，`showDivider = true`）
   - 行 2 新增 `使用偏好`（副标 `启动页、默认赛事与开赛提醒`，`iconPath = AppIcons.Clock`，`onClick = onOpenUsagePrefs`，`showDivider = true`）
   - 行 3 原 `关于与免责声明`（副标 `非官方声明、隐私政策与 GPL-3.0`，`iconPath = AppIcons.Info`，`onClick = onOpenAbout`，`showDivider = false`）
   - 其余品牌页脚保留（页脚若写死 `v1.0.0` 顺手改为读 `BuildConfig.VERSION_NAME`，若本来就动态则不动）。

### 1.4 统一「使用偏好」页（新建 `ui/screens/UsagePrefsScreens.kt`）
全部复用 `SubPageScaffold(title = ..., onBack = onBack)`、`glassCard(26.dp)`、`GroupCaption`、`SectionFooter`、`GlassSwitch`、`LargeSegmentedControl`、`AppIcon`。根列表 `LazyColumn(contentPadding = pad, verticalArrangement = Arrangement.spacedBy(18.dp))`（组标题紧贴卡顶、组间距 18dp 由外层控制或组内封装 Column：组内 GroupCaption 下直接放卡，Footer 距卡 7dp）。严格按 `ios-settings.html` 机位 1 共 4 组：

- **组 1「启动与比赛」**：一张卡 2 行纯文字导航行 `navRow`（行高 `52.dp`，水平 padding `16.dp`，左标题 `17/22` `text1`，右侧值 `17/22` `text2` + 间距 `6.dp` + `AppIcons.Chevron` 16dp `colors.text3`；行间 `0.5.dp` hairline 从 `left = 16.dp` 起到右；行 modifier 用 `liquidRowPress(shape = RoundedCornerShape(0.dp), role = Role.Button)` 或圆角裁切的整行点击，热区即 52dp）：
  - 「启动时打开」右侧值映射：`home→首页`、`match→比赛`、`data→数据`、`zone→专区`、`me→我的`、`last→上次离开的页面`；点击 `onOpenStartupPicker()`。
  - 「比赛页默认赛事」右侧值映射：`all→全部赛事`、`remember→记住上次选择`、`basket→篮球`、`football→足球`、`esport→电竞`；点击 `onOpenSportPicker()`。
- **组 2「比赛筛选」**：一张卡 2 行标准开关行（行高 `52.dp`，左 `17/22` `text1` 无图标盒，右 `GlassSwitch`，行 modifier 沿用现有 `.heightIn(min = 64.dp)`？为对齐本页 52 规格用 `.heightIn(min = 52.dp)` 并在行上 `.toggleable(value, interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Switch, onValueChange = ...)` 防父行二次翻转，分隔线从 `16.dp` 起）：
  - 「启动时自动应用球队筛选」绑 `settings.autoApplyTeamFilter` → `setAutoApplyTeamFilter`；
  - 「当天无赛程跳到最近比赛日」绑 `settings.autoNearestMatchDay` → `setAutoNearestMatchDay`。
  - 卡下 `SectionFooter("关闭自动应用后，已选球队仍保留，可在比赛页随时恢复筛选。")`。
- **组 3「默认提前提醒时间」**：一张 `glassCard(26.dp)` 卡 `padding(horizontal = 12.dp, vertical = 10.dp)`，内直接放 `LargeSegmentedControl(options = listOf("15 分钟", "30 分钟", "1 小时"), selectedIndex = listOf(15,30,60).indexOf(settings.remindLeadMinutes).coerceAtLeast(0), onSelected = { i -> settingsStore.setRemindLeadMinutes(listOf(15,30,60)[i]) }, modifier = Modifier.fillMaxWidth(), backdrop = LocalContentBackdrop.current, reduceMotion = motionReduced)`（不改 `LargeSegmentedControl` 组件源码）。
- **组 4「通知与提醒」**：一张卡 3 行：
  - 「本地通知权限」navRow：右侧值用 `NotificationManagerCompat.from(context).areNotificationsEnabled()`（进入组合与生命周期 `ON_RESUME` 时刷新状态 `remember` 变量）为 true 显示 `"已开启"`，false 显示 `"未开启"`；点击：未开启则请求权限/跳系统通知设置，已开启跳 `Settings.ACTION_APP_NOTIFICATION_SETTINGS`（`putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)`，`runCatching` 兜底）。点击行用透明热区整行（52dp）即可。
  - 「已设开赛提醒」navRow：右侧值 `"${有效提醒数} 场"`（有效数来自提醒管理器 prune 后的列表 size；进入 `ON_RESUME` 或读 `settings.matchRemindersJson` Flow 派生实时更新）；点击 `onOpenReminders()`。
  - 「首页显示关注球队赛程」开关行（绑 `homeFavSchedule`）。
  - Footer：`"本机定时通知不使用推送服务器；若系统限制后台运行可能影响准时送达。设备重启后闹钟将在下次打开应用时恢复调度。"`

### 1.5 `UsageOptionScreen(kind: String, settingsStore, onBack)`
纯文字 ✓ 单选列表页（`ios-settings.html` 机位 2）：
- `kind == "startupTab"`：顶栏标题 `"启动时打开"`，6 行 `(显示名 to 存储值)`：`"首页" to "home"`、`"比赛" to "match"`、`"数据" to "data"`、`"专区" to "zone"`、`"我的" to "me"`、`"上次离开的页面" to "last"`；Footer：`"选择「上次离开的页面」时，冷启动会恢复上次退出应用时所在的底栏页面；其余选项固定从所选页面启动。"` 选中判断 `settings.startupTab == value`，点击调 `setStartupTab(value)` 后 `onBack()`。
- `kind == "matchSport"`：顶栏标题 `"比赛页默认赛事"`，5 行：`"全部赛事" to "all"`、`"记住上次选择" to "remember"`、`"篮球" to "basket"`、`"足球" to "football"`、`"电竞" to "esport"`；Footer：`"「全部赛事」为每次默认全部；「记住上次选择」会沿用你在比赛页手动切换的运动筛选。"` 点击调 `setMatchDefaultSport(value)` 后 `onBack()`。
- 每行 `52.dp` 高、水平 `16.dp`、左文字 `17/22` `text1` `weight(1f)`、仅选中行画右侧 `AppIcon(AppIcons.Check, colors.accent, size = 18.dp, strokeWidth = 2.4f)`（未选中行右侧保留 `18.dp` 空占位或不占宽均可，只要文字不跳；推荐统一右侧 `24.dp` 槽居中放或空，行文字左缘不变）；行间分割线从 `16.dp` 起；行用 `Role.RadioButton` 语义点击 modifier。

### 1.6 MainShell 启动 Tab（MainShell.kt 现第 86 行）
- 纯函数 `resolveStartupPageIndex(startupTab: String, lastMainTab: String): Int`：把 `home/match/data/zone/me` 映射 `0..4`；`startupTab == "last"` 时按 `lastMainTab` 映射 `0..4`；非法回 `0`。
- `val pagerState = rememberPagerState(initialPage = remember { resolveStartupPageIndex(settingsStore.settings.value.startupTab, settingsStore.settings.value.lastMainTab) }, pageCount = { 5 })`（只取创建快照，之后改设置不把当前页拉走）。
- 持久化上次 Tab：在 `LaunchedEffect(pagerState)` 中 `snapshotFlow { pagerState.settledPage to pagerState.isScrollInProgress }.distinctUntilChanged().collect { (page, scrolling) -> if (!scrolling && page in 0..4) { val key = listOf("home","match","data","zone","me")[page]; if (settingsStore.settings.value.lastMainTab != key) settingsStore.setLastMainTab(key) } }`。
- 若 `MainShell` 同时受深链 externalMatchRoute 跳转影响，Tab 初始逻辑保持独立不冲突即可。

---

## 2. 任务 A 续：比赛页默认赛事、筛选暂停/恢复、无赛程跳最近比赛日

### 2.1 MatchViewModel（AppViewModels.kt 238–404 行附近）
- `MatchUiState` 增加 `val teamFilterPaused: Boolean = false`。
- ViewModel 增加私有 `savedTeamKeys: Set<String>` 初始为 `settingsStore.settings.value.matchTeamFilter`。
- `_ui` 初值（在属性初始化器里读取一次 `val initS = repo.settingsStore.settings.value` 或用局部 helper 计算）：`filterTeamKeys = if (initS.autoApplyTeamFilter) initS.matchTeamFilter else emptySet()`，`teamFilterPaused = !initS.autoApplyTeamFilter && initS.matchTeamFilter.isNotEmpty()`，`sportFilter = resolveInitialSportFilter(initS)`（写纯 JVM 函数 `sportFilterForKey(key: String): MatchSportFilter` 与 `resolveDefaultSport(defaultKey: String, lastKey: String): MatchSportFilter`：`all→ALL, basket→BASKET, football→FOOTBALL, esport→ESPORT`；`defaultKey=="remember"` 时用 `sportFilterForKey(lastKey)`，否则用 `sportFilterForKey(defaultKey)`）。
- `init` 中收集 `settings`：更新 `savedTeamKeys = s.matchTeamFilter`；当 `!_ui.value.teamFilterPaused` 时计算 `effective = if (s.autoApplyTeamFilter) s.matchTeamFilter else emptySet()` 并同步到 `_ui.filterTeamKeys`（若 `!s.autoApplyTeamFilter && savedTeamKeys.isNotEmpty()` 则 `teamFilterPaused = true`）；若外部手动保存了新的 `s.matchTeamFilter` 且当前处于暂停但本次变化是用户在筛选页操作（可用对比上一次 settings 的 `matchTeamFilter` 是否改变判断）：**当 `s.matchTeamFilter` 相比上次收集值发生变化时，解除暂停并应用新筛选**（设 `teamFilterPaused = false`、`filterTeamKeys = if (s.autoApplyTeamFilter) s.matchTeamFilter else s.matchTeamFilter`——注意手动在筛选页勾选后应立即在赛程页看到所选球队，所以手动改动场景直接 `filterTeamKeys = s.matchTeamFilter` 恢复生效最直觉；冷启动未变化时才受 `autoApplyTeamFilter` 控制）。用简单清晰逻辑实现并加注释说明。
- `setSportFilter(filter)` 除更新 `_ui` 与 `loadEspnForVisible` 外，调 `repo.settingsStore.setLastMatchSport(...)` 把枚举写回小写键（`ALL→"all", BASKET→"basket", FOOTBALL→"football", ESPORT→"esport"`）。
- 新增 `pauseTeamFilter()`（仅设 `_ui.teamFilterPaused = true` 且 `_ui.filterTeamKeys = emptySet()`，**不动 `SettingsStore.matchTeamFilter`**）与 `resumeTeamFilter()`（设 `filterTeamKeys = savedTeamKeys`、`teamFilterPaused = false`）；`clearTeamFilter()` 保持清空 `SettingsStore.matchTeamFilter` 并同时置 `_ui.teamFilterPaused = false`（原 `settings.collect` 会把 `filterTeamKeys` 同步为空）。
- 无赛程自动跳最近比赛日：写纯 JVM 函数 `autoNearestDayTarget(autoEnabled: Boolean, isInitialAutoCheck: Boolean, currentDay: String, nearestDay: String?): String?`——仅当 `autoEnabled && isInitialAutoCheck && nearestDay != null && nearestDay != currentDay` 返回 `nearestDay` 否则 `null`。VM 中只在**首次 `load` 成功返回列表后**和用户**刚把开关从 false 切为 true**时执行一次该检查（用一个私有 `initialNearestChecked = false` 标记首次触发一次即可；开关打开时也可触发一次）。**用户手动 `selectDay(day)` 时不自动跳走**（防止用户想看空白日却被拽走）。触发时调用现有 `selectDay(nearest)`。

### 2.2 MatchScreen.kt 筛选横幅（现第 174–210 行 `item(key = "match_team_filter_banner")`）
- 显示条件改为 `ui.filterTeamKeys.isNotEmpty() || (ui.teamFilterPaused && savedCount > 0)`（`savedCount` 从 VM 暴露只读 `savedTeamFilterCount: Int` 或放入 `MatchUiState` 的 `savedFilterCount` 字段，避免 UI 直接读私有变量——建议直接在 `MatchUiState` 增加 `savedTeamFilterCount: Int = 0` 由 VM 同步维护最干净）。
- 容器改为 `glassCard(20.dp)`（顺手把原 `glassCard(18.dp)` 清理为 20dp）左右 padding `14.dp`、垂直 padding 适度；整行主区域点击进 `onOpenFilter`（调整筛选），右侧按钮独立热区：
  - **生效态**：左 accent 小圆点 + 文案 `"已筛选 ${ui.filterTeamKeys.size} 支球队"`（13/18 `text2`）；右侧放「暂停」小胶囊（`solidGlassButton` 高 `30.dp` 外层热区 ≥44dp，文字 `12/16` `accent`）点击 `vm.pauseTeamFilter()`，以及保留右侧次要「清除」小字按钮（`accent` 或 `text2`，热区 ≥44dp，点击 `vm.clearTeamFilter()`，注意子按钮点击不要冒泡触发行 onOpenFilter，用独立 `clickable` 即可 Compose 子级优先消费）。如果三个并排挤，把「清除」放进点「调整」进筛选页里，横幅只保留「暂停」按钮——**采用这种简洁方案：生效态横幅显示左「已筛选 N 支球队 · 点此调整」+ 右侧「暂停」胶囊，横幅右侧不再放「清除」小字**（清除功能在筛选页已有 `vm.setSelected(emptySet())` 清空钮），避免横幅拥挤；暂停态与空态里的清除入口保留。
  - **暂停态**：左图标/灰点 + 文案 `"球队筛选已暂停（保留 ${ui.savedTeamFilterCount} 支）"` + 副行或同行小字 `"显示全部赛程"`；右侧 `tintedGlassButton` accent 胶囊「恢复筛选」（点击 `vm.resumeTeamFilter()`，热区 ≥44dp）；暂停态不再放清除按钮（保留列表空态原有清除按钮）。
  - 检查空态判断 `MatchScreen.kt:241` 原 `"所选日期没有符合已选球队筛选的比赛"` 只在非暂停 `filterTeamKeys.isNotEmpty()` 时出现（暂停时 `filterTeamKeys` 为空自然走普通赛程判断，逻辑自洽）。

---

## 3. 任务 B：最近浏览与首页关注球队赛程横卡（横卡部分）

- `HomeScreen.kt` 的 `HomeContent` 参数末尾加可选参数 `favHeader: (@Composable () -> Unit)? = null`（默认 `null` 不影响其它调用）；在 `HomeContent` 内部 `LazyColumn` 第一个 item 之前插 `if (favHeader != null) { item(key = "home_fav_strip", contentType = "fav_strip") { favHeader() } }`（先 Read `HomeScreen.kt` 现有 `LazyColumn` 的 items 列表，确保 key 不冲突且保留其原有 `contentPadding` 与频道吸顶逻辑）。
- `MainShell.kt` 首页分支（现 `HomeContent(...)` 173–178 行）：
  - 订阅 `val matchUi by matchVm.ui.collectAsStateWithLifecycle()`（`matchVm` 在 `MainShell` 已创建），根据 `settings.homeFavSchedule && settings.matchTeamFilter.isNotEmpty()` 计算横卡数据（纯 JVM 函数 `selectFavStripMatches(all: List<MatchItem>, keys: Set<String>, nowMs: Long, limit: Int = 6): List<MatchItem>`：先按 `MatchFilterLogic.matchesTeamFilter(m, keys)` 过滤；优先取 `status != MatchStatus.FINISHED && startTimeMs >= nowMs - 3 * 3600_000L` 的未开赛/直播场次按 `startTimeMs` 升序取前 `limit`；若结果为空则取全部命中场次按 `startTimeMs` 降序取最多 3 场再升序展示）。
  - 仅当 `settings.homeFavSchedule` 且 `stripMatches.isNotEmpty()` 时给 `favHeader` 传 composable lambda；否则传 `null`。
  - 横卡 UI（按 `index.html` `home-fav` 场景）：`GroupCaption` 行左侧 `"关注球队赛程"`、右侧 accent 小字 `"管理筛选"`（热区 ≥44dp，点击调 `onOpenMatchFilter`）；下方横向 `Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp))`，每张卡固定宽 `174.dp`、padding `10~12.dp`、`glassCard(20.dp)`：
    - 第一行左右两队中文短名+20dp 队徽（用 `MatchTeamBadge` 组件大小 20dp 或 `AsyncImage`）；
    - 第二行左比分/时间（已开赛或比分非空用 `${home.score}:${away.score}` 否则用 `formatClock` 得 `HH:mm`），右侧状态标签（LIVE 显示 `"直播中"` accent 色，未开赛显示 `"未开始"` `text3`，已结束补 `"已结束"`）。
    - 点击小卡调 `MainShell` 已有的 `onOpenMatch(MatchDetailRoute.from(m, matchUi.espnMap[m.matchId]))`（`MatchDetailRoute.from` 已在 `Routes.kt` 存在，`MainShell` 里 `MatchContent` 也是用同样方式跳转的话先 Read 保持一致）。

---

## 4. 任务 C：本机定时通知开赛提醒（单入口合并 + 原生玻璃面板/Alert）

### 4.1 Manifest、图标与资源
- `app/src/main/AndroidManifest.xml`：加 `<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />`；在 `<application>` 内加 `<receiver android:name=".remind.MatchReminderReceiver" android:exported="false" />`。严禁加精确闹钟与开机权限。
- `AppIcons.kt` 的 `AppIcons` object 内新增：`val Bell = "M18 8a6 6 0 0 0-12 0c0 7-3 8-3 8h18s-3-1-3-8 M10 19.5a2.2 2.2 0 0 0 4 0"`（沿用字符串 pathData + `AppIcon` 机制）。
- 新建 `app/src/main/res/drawable/ic_notification_small.xml`：24dp Vector、单色 `fillColor="#FFFFFFFF"` 的白色铃铛/球拍剪影（简单干净实心铃铛 path），**严禁**直接拿彩色 `ic_brand_logo` 当 `setSmallIcon`（会变全白方块）。

### 4.2 提醒管理器与接收器（新建包 `app/src/main/java/com/yiyu/app/remind/`）
1. `MatchReminderManager.kt`：
   - 纯 JVM 函数（配 JUnit）：
     - `triggerAtMs(startTimeMs: Long, leadMinutes: Int, nowMs: Long): Long?`：若 `startTimeMs <= nowMs`（已开赛/已过期）返回 `null`；否则计算理想触发 `startTimeMs - leadMinutes * 60_000L`，若理想触发已早于当前 `nowMs`（距开赛不足提前分钟）则返回 `nowMs`（立即调度，让系统尽快发出）；否则返回理想触发时间。
     - `isImmediateTrigger(startTimeMs: Long, leadMinutes: Int, nowMs: Long): Boolean`：距开赛不足提前分钟但尚未开赛。
     - `activeReminders(items: List<MatchReminderItem>, nowMs: Long): List<MatchReminderItem>`：过滤掉 `startTimeMs <= nowMs` 的过期项并按 `startTimeMs` 升序。
     - `reminderIdOf(route: MatchDetailRoute): String`：`route.eventId ?: "${route.startTimeMs}_${route.homeName}"`。
   - `schedule(context: Context, store: SettingsStore, item: MatchReminderItem)`：
     - 用 `AlarmManager.setWindow(AlarmManager.RTC_WAKEUP, item.triggerAtMs, 60_000L, pendingIntent)`（非精确窗口闹钟，免 `SCHEDULE_EXACT_ALARM` 权限；`AlarmManager` 通过 `context.getSystemService(Context.ALARM_SERVICE) as AlarmManager` 获取，`runCatching` 防 ROM 异常）。
     - `Intent(context, MatchReminderReceiver::class.java)` 设 `action = ACTION_MATCH_REMIND`（常量 `"com.yiyu.app.action.MATCH_REMIND"`）、`data = Uri.parse("onefield://remind/${item.id}")`（**唯一 data 防不同比赛 PendingIntent 互相覆盖**），`putExtra("reminder_id", item.id)`、`putExtra("title", "${item.homeName} vs ${item.awayName}")`、把 `routeJson` 与通知正文需要的信息也放进 extras（或存 `routeJson` 由接收器解析 `MatchDetailRoute` 生成文案 `“${home} vs ${away} 即将开赛”` 与 `“开赛前 ${lead} 分钟提醒 · 点击查看比赛数据”`）。
     - `PendingIntent.getBroadcast(context, item.id.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)`。
     - 把 `item` 合入 `store` 的 `matchRemindersJson` 列表（同 `id` 替换旧的）持久化。
   - `cancel(context: Context, store: SettingsStore, id: String)`：用相同 action、`data = Uri.parse("onefield://remind/$id")` 与 requestCode 构造 PendingIntent 调 `alarmManager.cancel(pi)` 并 `pi.cancel()`，从 `matchRemindersJson` 列表移除该 `id`。
   - `rescheduleAllOnAppStart(context: Context, store: SettingsStore)`：过滤出未过期提醒，对每条重新执行 `schedule`（幂等覆盖），并在 `AppRoot` 里 `LaunchedEffect(settings.disclaimerAccepted)` 首启免责已同意后触发一次（设备重启后系统清空闹钟，App 下次打开自动恢复，无需开机权限）。
2. `MatchReminderReceiver.kt`（继承 `BroadcastReceiver`）：
   - `onReceive` 同步处理（不访问网络）：读取 extras 与 `routeJson`；构建通知 `NotificationCompat.Builder(context, CHANNEL_ID)`（项目已依赖 `androidx.core:core-ktx`）：
     - `setSmallIcon(R.drawable.ic_notification_small)`、`setColor(0xFFF04444.toInt())`、`setContentTitle(title)`、`setContentText(text)`、`setAutoCancel(true)`、`setCategory(NotificationCompat.CATEGORY_REMINDER)`、`setVisibility(NotificationCompat.VISIBILITY_PUBLIC)`、`setPriority(NotificationCompat.PRIORITY_HIGH)`。
     - `setContentIntent(PendingIntent.getActivity(context, itemId.hashCode(), Intent(context, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP; putExtra(EXTRA_ROUTE_JSON, routeJson) }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))`。
     - `NotificationManagerCompat.from(context).notify(id.hashCode(), builder.build())`：调用前用 `ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)`（API≥33）检查权限或 `runCatching` 兜底防 SecurityException。渠道 ID `"match_reminder"`、名称 `"开赛提醒"`。
   - 渠道初始化：写一个 `ensureChannel(context)` 函数在 `Application`/调度时或发送前检查 `NotificationManager.getNotificationChannel(CHANNEL_ID) == null` 时才创建 `NotificationChannel(CHANNEL_ID, "开赛提醒", NotificationManager.IMPORTANCE_HIGH)`（渠道已存在则**不重复修改其 importance/声音设置**，尊重用户在系统设置里的修改）。
   - 发送成功后把该 `reminder_id` 从 `SettingsStore.matchRemindersJson` 中移除（读取当前列表过滤 `id != reminderId` 写回）。

### 4.3 通知点击深链直达比赛详情
- `MatchDetailRoute` 已是 `@Serializable`。序列化用 `Json { ignoreUnknownKeys = true }.encodeToString(MatchDetailRoute.serializer(), route)`；反序列化 `decodeFromString<MatchDetailRoute>(str)`（`runCatching` 返回 null）。
- `MainActivity.kt`：
  - 增加 `private val externalMatchRoute = mutableStateOf<MatchDetailRoute?>(null)`。
  - `onCreate` 在 `setContent` 前先执行 `externalMatchRoute.value = parseRouteFromIntent(intent)`。
  - override `onNewIntent(intent: Intent)`（`MainActivity` 在 manifest 已是 `singleTask`）调 `super.onNewIntent(intent)`、`setIntent(intent)`、`externalMatchRoute.value = parseRouteFromIntent(intent)`（为 null 不改旧值或保持最新非空值）。
  - `setContent { AppRoot(repo = app.repository, externalMatchRoute = externalMatchRoute) }`。
- `AppRoot.kt` 的 `AppRoot` 函数参数末尾加默认参数 `externalMatchRoute: State<MatchDetailRoute?>? = null`（先确认 `AppRoot` 当前函数签名再追加）。内部 `LaunchedEffect(externalMatchRoute?.value, settings.disclaimerAccepted)`：当 `settings.disclaimerAccepted` 为 true 且 `externalMatchRoute?.value` 非空且 `backStack.lastOrNull() != r` 时 `backStack.add(r)`（未同意首启免责前不跳，同意后再触发；若 `r` 已在栈顶不重复压栈）。

### 4.4 比赛详情顶栏入口与底部面板 / 权限 Alert（UI 在 MatchDetailScreen.kt 或新文件 `ui/components/MatchReminderSheets.kt`）
- `MatchDetailScreen.kt` 现 `rightAction`（约 182–210 行）：仅 `match.status == MatchStatus.NOT_STARTED` 显示，图标改为 `AppIcons.Bell`，`contentDescription = "开赛提醒"`；把原 `ACTION_INSERT` 日历代码原样提取为局部函数 `openSystemCalendar()`（逻辑、时长、场馆名拼接与成功失败提示完全保留，成功失败提示改调第 6 节的 `LiquidToastBus.show(...)`）；点击铃铛设置 `var showReminderSheet by remember { mutableStateOf(false) }` 置 `true`。
- **比分牌下方不新增任何提醒大卡**，比赛前瞻/胜率卡直接接在比分牌下。已开启本机提醒（从 `settings.matchRemindersJson` 解析列表中是否有 `id == reminderIdOf(route)` 的有效项）时顶栏铃铛图标 tint 用 `colors.accent` 或在玻璃钮右上角叠 6dp accent 圆点（若 `TopBarIconButton` 不支持改 tint 就保持原 tint 只内部面板显示状态，不强改顶栏组件签名）。
- **底部提醒面板**：新建 `@Composable fun MatchReminderSheetDialog(...)`，用 `androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false))`：
  - 外层 `Box(Modifier.fillMaxSize())` 内第一层全屏 Overlay `Box(Modifier.fillMaxSize().background(if (colors.isDark) Color(0xFF121212).copy(alpha = 0.56f) else Color(0xFF29293A).copy(alpha = 0.23f)).clickable(interactionSource = ..., indication = null) { onDismiss() })`（纯颜色遮罩**无 blur**，点遮罩关闭）。
  - 面板放在 `Alignment.BottomCenter` 容器内 `Modifier.navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = 20.dp).fillMaxWidth()`：用 `glassCard(34.dp)` 圆角卡（或半透明玻璃背景圆角 34dp，避免在 Dialog 窗口内 backdrop 自采样闪烁——在 Dialog 新窗口里采样主窗口 `LocalContentBackdrop` 不可靠，**建议直接用 `glassCard(34.dp)` 半透明卡面不加实时模糊**，圆角 34、背景干净半透明实色）padding `14.dp`：
    - 标题块：左或居中均可（按 `remind-menu.html` 风格标题 17/22 Semibold、副标 `13/18` `text2`：`"${match.home.name} vs ${match.away.name} · M月d日 HH:mm"`，若已开启追加 ` · 已设 HH:mm 本机通知`）。
    - 提前时间切换：`LargeSegmentedControl(options = listOf("15 分钟","30 分钟","1 小时"), ...)`（默认高 48dp 不改组件源码）本地暂存 `selectedLead`（初值：已开启用已存提醒的 `leadMinutes`，未开启用 `settings.remindLeadMinutes`）；若当前比赛**已开启**提醒，切换分段立即重新 `schedule` 更新该场提醒的 `leadMinutes` 并同步 `settingsStore.setRemindLeadMinutes` 作新默认（或仅更新当前场，简单一致：切换同时更新当前场闹钟并把所选作为新默认写入 `remindLeadMinutes`）。
    - 按钮组用 **48dp 高 Capsule 胶囊按钮（间距 `10.dp`）**，不要硬边框（样式见第 5 节公共按钮）：
      - 未开启：第 1 个 Primary accent 实底白字「开启本机提醒」；第 2 个 Secondary 浅灰底 `text1`「写入系统日历」（点击 `openSystemCalendar()` 并关闭面板）；第 3 个 Secondary「取消」（关闭面板）。
      - 已开启：第 1 个改为浅灰底红字（`colors.accent` 字）「关闭本机提醒」（调 `cancel` 后关面板或刷新面板状态 Toast 提示「已关闭本机提醒」并关面板）；第 2、3 个不变。

### 4.5 权限流程与 iOS 原生 Alert（`MatchReminderPermissionDialog`）
- 点「开启本机提醒」时：
  1. 计算 `triggerAt = MatchReminderManager.triggerAtMs(match.startTimeMs, selectedLead, System.currentTimeMillis())`；若为 null（已开赛）Toast/轻提示「比赛已开始，无需设置提醒」；若距开赛不足提前分钟，开启成功后额外提示「距开赛不足 N 分钟，将尽快提醒」。
  2. 检查通知权限是否已允许：`areNotificationsEnabled()` 为 true 且（API < 33 或 `ContextCompat.checkSelfPermission(context, POST_NOTIFICATIONS) == PERMISSION_GRANTED`）。已允许 → 直接 `schedule` 写入存储、关闭面板并 `LiquidToastBus.show("已开启赛前 ${selectedLead} 分钟提醒")`。
  3. 未允许 → 打开自研权限 Alert（用 `rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted -> ... }` 处理系统授权结果：granted=true 自动执行第 2 步的 `schedule` 开启流程并关闭所有弹窗；granted=false 时用 `LiquidToastBus.show("未获得通知权限，可在系统设置中开启")`，若系统不再弹权限询问（`ActivityCompat.shouldShowRequestPermissionRationale` false）则下次按钮文案引导去设置页）。
- **权限 Alert 样式（严格对齐 iOS 27 kit）**：同样用透明全屏 `Dialog`（`usePlatformDefaultWidth = false`）：
  - Overlay 纯色 23% / 深色 56% **无 blur**，点 Overlay 或返回键关闭（仅关 Alert）。
  - 面板放在 `Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center)` 内 `Modifier.width(300.dp).offset(y = 27.dp).glassCard(34.dp).padding(14.dp)`（注意 `.glassCard` 内部不 clip，若背景透明层需裁剪用 `.clip(RoundedCornerShape(34.dp))` 放前面；背景要实而不透底可用 `background(colors.cardBg/l1Bg, RoundedCornerShape(34.dp))` 再叠加玻璃边——以文字清晰可读为准，面板不透明或高不透明度底）：
    - 标题**左对齐** `17/22 Semibold` `text1`「开启开赛提醒通知」；
    - 说明**左对齐** `15/20` `text2`「需要发送系统通知，才能在你设定的开赛前时间提醒。通知仅由本机定时触发，不收集任何信息。」（`marginTop = 10.dp`）；
    - 下方按钮行 `marginTop = 20.dp` 两个**并排等宽 `48.dp` 高 Capsule 按钮间距 `8.dp`**：左 Secondary「暂不开启」（`onDismiss`）、右 Primary accent 实底白字「开启通知」。

---

## 5. iOS 27 平衡统一 + 删除节日开关（D 批）

### 5.1 删除「节日卡片装饰」开关（彩蛋不设开关，始终自动启用）
- `SettingsAndAboutScreens.kt`：在 `glass_level_card` 内**删除** `motionReduced` Row 之后紧跟着的 hairline `Box` 与整个「节日卡片装饰」`Row`（当前文件 245–286 行），使「减少动态效果」成为该卡最后一行且底部无多余 hairline；底部 `foot_glass` 文案保持原样（不含节日描述）。
- `SettingsStore.kt`：删除 `AppSettings` 的 `festivalCards` 字段、`read()` 里的 `festivalCards = prefs.getBoolean(...)`、`update()` 里的 `.putBoolean("festivalCards", ...)`、`setFestivalCards` 函数（磁盘遗留旧 key 无害，无需写迁移代码）。
- `MainShell.kt:184`：删除 `festivalEnabled = settings.festivalCards,` 实参——保留 `MatchScreen` 与 `MatchHorizontalCard` 已有的 `festivalEnabled: Boolean = true` 默认参数与 `FestivalCalendar.themeForDay(beijingTodayKey)` 现有逻辑（当前北京时间口径）一行不动，使节日装饰默认始终自动生效。
- 全工程 grep `festivalCards` / `setFestivalCards` 确保 `app/src` 0 残留；同步更新 `AGENTS.md` 第 23 行（把「三行（motionReduced、festivalCards、autoCheckUpdate）」改为外观页 `motionReduced` 与关于页 `autoCheckUpdate` 等开关行统一 `.toggleable`）与第 117 行（删除 `festivalCards` 持久化和外观页开关描述，改为「不设用户开关、默认始终按当前北京时间自动启用节日装饰」）。

### 5.2 统一按压反馈（平衡方案：去水波纹、保留好手感）
在 `app/src/main/java/com/yiyu/app/ui/components/PressFeedback.kt` 新增两个公共 modifier（附可直接参考的实现逻辑）：

```kotlin
// 文字列表行/设置行/横幅专用：整行柔和浅色高亮，无 Material 水波纹
@Composable
fun Modifier.liquidRowPress(
    shape: Shape = RoundedCornerShape(12.dp),
    enabled: Boolean = true,
    role: Role = Role.Button,
    onClick: () -> Unit,
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val p by animateFloatAsState(if (pressed && enabled) 1f else 0f, tween(120), label = "rowPress")
    val dark = LiquidTheme.colors.isDark
    return this
        .clip(shape)
        .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = role, onClick = onClick)
        .drawWithContent {
            drawContent()
            if (p > 0f) drawRect(color = if (dark) Color.White else Color.Black, alpha = 0.045f * p)
        }
}

// 非透镜胶囊/实心按钮：按压轻降亮度，无波纹、不叠加缩放手感冲突
@Composable
fun Modifier.liquidButtonPress(enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val p by animateFloatAsState(if (pressed && enabled) 1f else 0f, tween(120), label = "btnPress")
    return this
        .graphicsLayer { val a = 1f - 0.14f * p; alpha = a }
        .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
}
```
（所需 import：`MutableInteractionSource`、`collectIsPressedAsState`、`tween`、`drawWithContent`、`clip`、`Role`、`Shape`、`RoundedCornerShape`、`dp` 等；`graphicsLayer alpha` 写清 `alpha = a` 在 lambda 内读取。）

替换原则（兼顾实际显示效果，不全盘推翻）：
- **纯文字列表行/设置行/筛选横幅/入口行**（如 `MeRow`、`UsagePrefsScreen` 的 `navRow`、球队筛选行、`MatchScreen` 横幅等原先裸 `.clickable` 无 indication 的）改用 `liquidRowPress`（注意行根若已有 `fillMaxWidth().glassCard` 则保持原卡片 modifier 在外层，`liquidRowPress` 放其外或内层 clip 不破坏圆角）。开关行的 `.toggleable` 保持已写 `indication = null` 即可。
- **已有 `pressScaleFeedback` 的卡片/chip/胶囊按钮**：**不叠加** `liquidRowPress` 背景遮罩，只给它们的 `.clickable` 补上 `interactionSource = remember { MutableInteractionSource() }` + `indication = null`（去掉水波纹但保留现有 0.90/0.98 缩放手感）。
- **`AccentTextButton`（`StateCards.kt:33`）与首启弹窗按钮**等原本写死 `indication = null` 又无缩放的按钮：改用 `liquidButtonPress`（按下轻降 alpha 14%，不再按了没反应）。
- **绝对不碰**：`GlassBottomBar`、`GlassChannelBar`、`LargeSegmentedControl`、`LiquidLensBarState` 透镜手势链、`GlassSwitch`/`LiquidSlider` 手势、下拉刷新 `PullRefresh`。先 grep `ui/screens/` 与 `ui/components/` 的 `.clickable(` 逐一分类替换，改完确保无遗留默认水波纹。

### 5.3 弹窗外壳统一（首启、更新、新权限弹窗）
- 新建 `ui/components/LiquidDialogShell.kt`（或放 `ui/liquidglass/` 合适包内）提供：
  - `LiquidDialogOverlayColor(dark: Boolean): Color`：浅 `Color(0xFF29293A).copy(alpha = 0.23f)`、深 `Color(0xFF121212).copy(alpha = 0.56f)`（与 UpdateDialog 现有 Overlay 色一致）。
  - `LiquidDialogPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit)`：`clip(RoundedCornerShape(34.dp))` + 液态玻璃或高不透明度柔和底（若用 `drawBackdrop` 必须 `LocalContentBackdrop.current` 非空，否则回退 `colors.l1Bg`；若跨窗口 Dialog 内用，直接纯色 `colors.l1Bg`/`Color(0xF5FFFFFF)` 浅与 `Color(0xF21A1D22)` 深底 + `0.5.dp` `colors.edgeRing` 细边 + 圆角 34dp，不用硬 `shadow(16.dp)` 黑投影，可给柔和 `shadow(8.dp, shape, ambientColor = Color.Black.copy(alpha=0.15f), spotColor = ...)` 或不加硬阴影）+ 内部 `Column` 承载内容。
  - `LiquidDialogButton(text: String, primary: Boolean, destructive: Boolean = false, onClick: () -> Unit, modifier: Modifier = Modifier)`：统一 `height(48.dp)` Capsule、`clickable` 用 `liquidButtonPress`（无波纹无硬边框）；`primary=true` 用 `colors.accent` 实底 + 白字 `15/20` Semibold；`primary=false && !destructive` 用浅灰填充（浅 `Color(0xFF767680).copy(alpha = 0.12f)`、深 `Color(0xFF767680).copy(alpha = 0.24f)`）+ `text1` 字 `15/20` Medium；`destructive` 用同一浅灰填充 + `colors.accent` 字。
- **首启弹窗 `AppRoot.DisclaimerOverlay`（`AppRoot.kt:384-450`）**：保留 `BackHandler` 退出与不点外关闭合规行为，改用公共面板壳（宽 `fillMaxWidth().widthIn(max = 340.dp)`，外层水平边距 24dp 居中，圆角 34dp，padding `22.dp`）；标题保留「使用前请阅读」`20/25 SemiBold`（平衡法律长文可读性，不用死磕 17sp），正文 `LegalCopy.FIRST_LAUNCH_BODY` 保持 `15/20` `text1` 不变；按钮 Row 改为两个**等宽 `weight(1f)`、间距 `10.dp`** 的公共胶囊按钮（「退出」用 Secondary、「同意并继续/同意」保留原按钮原文案用 Primary，先 Read 原按钮文字原样保留文案内容，不修改 LegalCopy）。Overlay 改用官方色值不叠 blur。
- **更新弹窗 `UpdateDialog.kt`**：
  - `UpdateDialogCardContent` 去掉实色 `Color(0xFFFFFFFF)`/`Color(0xFF1C1F24)` + `shadow(16.dp)` + 硬边框，改用公共 `LiquidDialogPanel`（圆角 34dp）承载原有标题/版本/滚动更新日志/下载进度条结构（内边距沿用或微调 20~22dp，保持长日志可读），所有底部按钮（忽略此版本/去下载/下载中取消/重试/安装）改用统一 `LiquidDialogButton`（等宽 `weight(1f)` 间距 10dp，主行动 primary、其余 secondary），删掉 `CapsuleTextButton` 旧的 0.5dp 边框与独立样式（或让 `CapsuleTextButton` 直接内部委托 `LiquidDialogButton` 保持调用最小改动——推荐后者更省 diff）。
  - `UpdateDialogOverlay` 第 148 行 `spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)` 改为**零超调临界阻尼** `spring(dampingRatio = 1f, stiffness = 460f, visibilityThreshold = 0.001f)`（同时卡片 `graphicsLayer` 的弹入缩放若是从 0.9 放大到 1，把初始值改为 `0.96f` 避免缩放跨度大，先 Read 190–215 行确认缩放初值再改）；Overlay 色值保持现有不动。

### 5.4 数据页 6 联赛改玻璃透镜分段
- `LeagueDataScreen.kt` 的 `item(key = "ld_league_seg")`（约 70–95 行）把里面 6 个药丸按钮 `Row` 直接替换为：
  `LargeSegmentedControl(options = LeagueTabs.map { it.first }, selectedIndex = vm.selectedLeague.coerceIn(0, LeagueTabs.lastIndex), onSelected = { vm.selectLeague(it) }, modifier = Modifier.fillMaxWidth(), backdrop = LocalContentBackdrop.current)`（`reduceMotion` 用组件默认 `LocalMotionReduced.current` 即可；不改 `LargeSegmentedControl` 内部尺寸源码）。item key `"ld_league_seg"` 保持不变；若 6 槽下文字截断需实机检查（每槽约 59dp 足够 2~3 字 14sp）。清理该文件不再使用的 `solidGlassButton`/`tintedGlassButton` import（先 grep 该文件其它地方是否还用再删 import）。

### 5.5 卡片圆角与骨架一致
- `glassCard(18.dp)` 全工程 3 处分别改：`StateCards.kt:90` `FeedSkeletonCard` → `glassCard(16.dp)`（对齐实卡 `CompactFeedCard` 的 `glassCard(cornerRadius = 16.dp)`）；`MatchScreen.kt:179` 筛选横幅 → `glassCard(20.dp)`；`MatchDetailScreen.kt:1301` → 先 Read 周边所属卡确认对应内容卡圆角，改 `20.dp`（若是次卡）。顺手核对 `MatchSkeletonCard` 等骨架卡圆角与对应实卡一致（实卡比赛卡若是 20dp 骨架也用 20dp）。改完 grep `glassCard(18.dp)` 应为 0 残留。

### 5.6 小字、文本符号、硬编码色清理
- `CommonUi.kt:149-162` 信息流标签：「精华」背景 `Color(0xFFE68A00).copy(alpha = 0.16f)` 改 `colors.gold.copy(alpha = 0.16f)`、文字 `Color(0xFFC97700)` 改 `colors.gold`（先确认 `LiquidTheme.colors.gold` 存在，存在才用），`fontSize = 10.sp, lineHeight = 12.sp` 改 `fontSize = 11.sp, lineHeight = 13.sp`（外层 Placeholder 高 20.sp、上下 2.sp 内边距剩 16sp 够放 13sp 行高；若真机截图贴边可去掉 Box 上下 2dp 仅保留 end=4dp padding）。
- `MatchDetailScreen.kt:2279` 伤停 `positionAbbr` 的 `10.sp`（先 Grep `fontSize = 10.sp` 按最新位置改）改为 `11.sp`（`lineHeight` 用 `13.sp` 或原 13.sp 不变），检查该行高度不被挤压或压相邻行。
- `ZoneScreen.kt:191` 附近 `"▲"/"▼"` 文本箭头删除，改 `AppIcon(pathData = AppIcons.Chevron, tint = colors.accent, size = 14.dp, modifier = Modifier.graphicsLayer { rotationZ = if (expanded) -90f else 90f })`（Chevron 原指向右，旋转 `90f` 顺时针朝下设为收起态、` -90f` 逆时针朝下设为展开态，逻辑：`expanded == true` 显示朝上 `-90f`，`expanded == false` 显示朝下 `90f`）。`AppIcon` 已确认有 `modifier` 参数。
- `PlayerDetailScreen.kt` 内残留文本 `"●"`（若仍存在且是图例圆点）改为小圆 `Box(Modifier.size(6.dp).background(colors.accent, CircleShape))`；先 Read 该处上下文（开发会话正在改此文件，若已被重构掉则不硬找）。全工程再 grep `"▲"|"▼"` 确保无文本三角残留。

### 5.7 小按钮 44dp 热区补漏
- 确定修 `TeamFilterScreen.kt:218-226`「全选本组」：把 `BasicText` 上窄 `vertical = 2.dp` 的 padding 点击改为外层透明热区 `Box(Modifier.heightIn(min = 44.dp).widthIn(min = 44.dp).clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, indication = null) { vm.setSelected(...) }, contentAlignment = Alignment.Center)`，保持文字字号颜色与在卡片右上角的视觉位置不大幅偏移（热区向上下自然延展，不要挤开行高导致整行被拉高太多——外层 Row 高度可保持居中允许热区略叠上下空白，必要时给 Row `heightIn(min = 44.dp)`）。
- 同样检查 `TeamFilterScreen` 内其它小文字按钮（如搜索框「清除」、全选/清空文字钮）与 `MatchScreen` 空态小文字动作，不足 44dp 的用透明 `Box` 补热区；视觉样式不变，内部 `.clickable` 不带波纹。

### 5.8 Toast 换轻量玻璃提示与 AccentTextButton 字号
- `StateCards.kt` `AccentTextButton` 的 `fontSize = 14.sp` 改 `15.sp`（`lineHeight = 20.sp` 不变），点击用 `liquidButtonPress` 替换原 `clickable(indication = null)`。
- 新建 `ui/components/LiquidToast.kt`：
  - `object LiquidToastBus { val current = MutableStateFlow<String?>(null); fun show(msg: String) { if (msg.isNotBlank()) current.value = msg } }`
  - `@Composable fun LiquidToastHost(modifier: Modifier = Modifier)`：内部收集 `current` 为 Compose state；`LaunchedEffect(msg)` 非空时 `delay(2200)` 后若仍是同一条消息则清空；用 `AnimatedVisibility(visible = msg != null, enter = fadeIn(tween(180)) + slideInVertically { it / 3 }, exit = fadeOut(tween(160)))` 在屏幕底部居中（距屏幕底约 `112.dp` 避开底栏/小白条，用 `navigationBarsPadding().padding(bottom = 96.dp)` 或调用方给定 padding）显示胶囊：`glassCard(20.dp).padding(horizontal = 16.dp, vertical = 10.dp)` + 外层小 `.clip(RoundedCornerShape(20.dp))` 防溢出，文字 `13/18` `colors.text1` 居中、`maxLines = 2`、`widthIn(max = 300.dp)`，外层挂 `.clickable(indication = null, interactionSource = remember{...}) {}` 防穿透误点下方按钮。挂到 `AppRoot` 根布局最上层（`UpdateDialogHost` 之后同级，但首启未同意前也可安全显示或不挂到弹窗上层遮挡免责——建议放在 `if (settings.disclaimerAccepted)` 块内最后层，避免遮挡首启弹窗）。
- 替换两处系统 Toast 为 `LiquidToastBus.show(...)`：`AppRoot.kt:139`（`updateController.notice`）与 `MatchDetailScreen.kt` 日历提示处；`MatchDetailScreen.kt` 若不再使用 `android.widget.Toast` 则清理 import（先 grep 该文件 `Toast` 确认）。

---

## 6. 测试、构建、真机验收与文档收尾

### 6.1 新增纯 JVM 单测（如 `FeatureBatchAndStyleTest.kt`）
1. `normalizeStartupTab`（`"zone"` 保留、`"bad"`→`"home"`、`null`→`"home"`）、`normalizeMatchDefaultSport`（`"remember"` 保留、`"hack"`→`"all"`）、`normalizeLeadMinutes`（30→30、45→15）。
2. `resolveDefaultSport("remember", "basket")` 返回 `MatchSportFilter.BASKET`；`resolveStartupPageIndex("last", "data") == 2`、`resolveStartupPageIndex("match", "home") == 1`。
3. `upsertRecent` 同 id 提最前不重复、超过 8 截断、空 id 忽略；`RecentEntry` JSON 往返与坏 JSON 容错回空列表。
4. `autoNearestDayTarget`：开关开且初次检查且目标不同才返回目标日；用户手动（`isInitialAutoCheck=false`）或开关关时返回 `null`（防手动切日期被拽走）。
5. `MatchReminderManager`：`triggerAtMs` 未来比赛返回 `start - lead*60000`；距开赛不足 lead（如剩 5 分钟设 15 分钟）返回 `nowMs`；已开赛返回 `null`；`activeReminders` 过滤过期并按时间正序；`reminderIdOf` 优先用 `eventId`。
6. `RecentEntry` 与 `MatchReminderItem` 的 `Json { ignoreUnknownKeys = true }` 序列化往返测试。
7. `LogicAndLegalTest` 全部通过（验证 `LegalCopy.PRIVACY_TEXT` 插入后仍含「虎扑」「Cookie」「统计」、`length > 120` 且不含禁用词；PRIVACY_TEXT 新增段落示例）：

在 `LegalCopy.PRIVACY_TEXT` 的末段（`"本应用不包含广告 SDK，不包含任何第三方统计或分析埋点 SDK…"` 那一段）**之前**插入一段（**原有所有句子一字不删不改**，保留「虎扑」「Cookie」「统计」字样）：
`"本地功能与权限说明：\n· 通知权限：仅在您主动开启某场比赛的本机提醒时申请并用于发送赛前本地通知提醒，通知由本机系统定时触发，不经过推送服务器，不收集或上传您的个人信息；您可随时在系统设置或「我的 → 使用偏好」中关闭。\n· 本地偏好与记录：启动页与赛事筛选偏好、最近浏览记录及已设提醒的比赛信息仅保存在本机私有存储中。\n\n" +`

### 6.2 构建与真机验收
- 构建：`./gradlew.bat testDebugUnitTest assembleDebug --no-daemon -Dkotlin.compiler.execution.strategy=in-process`，全部通过（执行前确认无其它 GradleWrapperMain 进程）。
- 真机 `adb -s a7692e6a`（不在线用模拟器 `RecipeAppTest`，保持原生 `1440x3200` 只设 `wm density 600`）逐项验证并截图（浅色与深色）：
  1. 节日彩蛋开关已删：「我的 → 外观与液态玻璃」中「液态玻璃与动效」卡只剩「玻璃通透度」滑块与「减少动态效果」一行开关（无「节日卡片装饰」行、底部无多余分割线），非节日期间比赛卡正常不装扮。
  2. 「我的」页：最近浏览记录球队/球员正确中文名、去重最新在前、点击胶囊直达对应详情、清空生效；偏好设置卡 3 行正常，进「使用偏好」4 组布局与 iOS 原生一致（开关 52dp 行、分段透镜三档、权限行状态随系统开关变化刷新）。
  3. 启动 Tab 设置：设「比赛」杀进程冷启动直接落在比赛 Tab（无先闪首页再跳走）；设「上次离开的页面」，切到「数据」Tab 后杀进程冷启动落在数据 Tab；设「我的/专区」同理验证；设置页改选项退出当前应用不立即把当前页拽走（杀进程后才按新默认）。
  4. 比赛页默认赛事：设「篮球」冷启动比赛页只显示篮球赛事；设「记住上次选择」手动切到「足球」后杀进程冷启动为足球筛选；设「全部赛事」回全部。
  5. 筛选暂停/恢复：选好 2~3 支球队筛选生效后，点横幅「暂停」→ 横幅变「球队筛选已暂停（保留 N 支）」且赛程显示全部，「清除」未被误触发；点「恢复筛选」立刻恢复所选球队；在筛选页重新勾选球队也会解除暂停。开「当天无赛程跳到最近比赛日」开关并触发自动跳一次后，**手动切到一个无比赛日期不会被强行拽走**。
  6. 最近浏览/首页横卡：开启「首页显示关注球队赛程」且有筛选球队时，首页顶部出现关注球队横卡，正好并排显示完整小卡、横滑看更多、点卡进对应比赛详情；关闭开关或清空筛选球队后横卡消失。
  7. 开赛提醒全流程：未开赛比赛详情右上为铃铛圆钮、比分牌下方**没有**新增提醒大卡、顶栏模糊与之前完全一致（无黑线无硬切）；点铃铛弹底部 34dp 圆角玻璃面板（Overlay 纯半透明 23% 无二次模糊、底部不压小白条、48dp 胶囊按钮整齐）→ 切提前时间 → 点「开启本机提醒」弹权限 Alert（确认宽 300、圆角 34、中心比屏幕中心偏下约 27dp、两按钮 48dp 等宽胶囊）→ 允许系统通知权限后自动开启并 Toast/玻璃提示成功 → 铃铛显示已开启标记，重开面板显示具体通知时间、切提前时间能更新闹钟；用 `adb shell dumpsys alarm | grep -i yiyu` 验证存在对应闹钟 PendingIntent；点「关闭本机提醒」后 `dumpsys alarm` 中该 PendingIntent 被取消；用 `adb shell am broadcast -a com.yiyu.app.action.MATCH_REMIND -n com.yiyu.app/.remind.MatchReminderReceiver` 模拟触发（带 extras 按代码实现传入）或等临近测试提醒触发后，下拉通知栏出现铃铛小图标通知（不是全白方块），点击通知直达对应比赛详情（App 后台 `singleTask` 热启动冷启动两种都测）。「写入系统日历」从面板进入日历确认页正常。
  8. 手感与弹窗统一：点「我的」设置行、筛选横幅、各纯文字列表行不再出现 Android 水波纹，而是整行柔和浅色高亮；点 `AccentTextButton` 与首启按钮有轻压反馈；底栏透镜滑动/点按手感与之前完全一致无回退；首启弹窗（清除数据测试后恢复或查预览）与更新弹窗外壳圆角玻璃风格统一、按钮等宽胶囊无波纹、弹入无 MediumBouncy 过冲弹跳；更新日志长文滚动清晰。
  9. 数据页 6 联赛透镜：6 个联赛按钮组变成与下方指标一致的玻璃透镜分段，6 个标签完整显示不截断，横滑/点按切换联赛正常加载对应积分榜、返回数据页状态保持；信息流骨架屏与实卡圆角一致无跳动；信息流「精华」标签与位置小字 11sp 清晰可读、专区「查看全部」箭头为矢量 Chevron 朝上/朝下方向正确；球队筛选「全选本组」等小按钮热区增大且文字位置未乱；更新检查 Toast（手动检查更新）变成底部玻璃轻提示而非系统黑 Toast。
  10. 所有卡片/按钮在浅色与深色、三键与手势导航下截图无重叠无截断，返回键与底部手势正常。
- 先 Read 最新 `AGENTS.md` 再局部更新文档（不整文件覆盖）：「我的」排版约定（最近浏览卡 + 使用偏好三行卡）、`GlassSwitch` 段开关行描述、节日装饰改为无开关默认自动启用、启动默认 Tab 与 `SettingsStore` 新 key 表、筛选暂停/恢复与默认赛事规则、首页关注赛程横卡、开赛提醒本地闹钟与通知深链/权限/隐私文案约定（不含精确闹钟与开机权限）、按压反馈去水波纹规范、公共弹窗壳圆角 34 与 48dp 胶囊按钮规范、数据页 6 联赛玻璃分段透镜。完成后汇报修改文件清单、单测与构建结果、真机/模拟器截图路径与清单、`dumpsys alarm` 验证输出摘要及已知系统限制（非精确闹钟分钟级延迟、ROM 后台限制说明）。
