---
name: kyant-liquid-glass
description: "Use when implementing, migrating, debugging, or reviewing Liquid Glass / 液态玻璃 / 毛玻璃 UI on Android with Jetpack Compose and Kyant Backdrop (`io.github.kyant0:backdrop`): drawBackdrop/layerBackdrop/backdrop sampling, blur/vibrancy/lens refraction, Highlight/Shadow/InnerShadow, Capsule/RoundedRectangle shapes, press/drag lens motion, glass bottom bars, top bars, buttons, search bars, sheets, dialogs, menus, filter chips, and API 24–32 fallbacks. For iOS 27 component measurements read `apple-ios-27-design`; for HIG design/motion/contrast rules only read `liquid-glass` (never emit SwiftUI code). This skill replaces JUEMING-006/skill-liquid-glass for Android-only projects pinned to backdrop 2.0.2."
license: Apache-2.0
metadata:
  pinned-library: "io.github.kyant0:backdrop:2.0.2"
  adapted-from: "https://github.com/JUEMING-006/skill-liquid-glass (Apache-2.0), adapted for Android-only Compose and backdrop 2.0.2"
  adapted-date: "2026-12-23"
---

# Kyant Liquid Glass（Android Compose · backdrop 2.0.2）

专为 **Android 原生 Jetpack Compose + `io.github.kyant0:backdrop:2.0.2`** 整理的实现路由与已核对契约。上游 Kyant 库本身只提供低层玻璃原语，不附带高层组件，因此组合控件以本 Skill 的 `snippets/` 为改造蓝本。

## 版本基线（硬性，不采用 snippets/guides 内的旧版本号）

- 依赖：`implementation("io.github.kyant0:backdrop:2.0.2")`（Maven Central 正式版，Apache-2.0，minSdk 21）。`shapes`（`io.github.kyant0:shapes:1.2.1`）为传递依赖，无需单独引旧版 `capsule` artifact。
- 项目工具链：Kotlin `2.5.0`、AGP `9.5.3`、JDK 21、`compileSdk` 37（minorApiLevel 2，即本机 `android-37.2`）。`backdrop-android:2.0.2` 声明的 `org.jetbrains.compose.*:1.13.0` 在 Android 下桥接到 `androidx.compose.*:1.13.0`，纯 Android 工程**不要**为了它改用 `org.jetbrains.compose` 插件；确保 `androidx.compose` 版本至少对齐到 `1.13.0`。
- `minSdk` 可以低至 24（本工程定为 24）：RenderEffect blur 需 Android 12（API 31）+；`lens()` 内部检查 `isRuntimeShaderSupported()`（API 33+），低于 33 **自动静默跳过**，不会崩溃。

## 已核对的 `backdrop:2.0.2` 签名（target-source-verified）

`Modifier.drawBackdrop` 参数顺序/名称（位置或命名参数都以此为准）：

```kotlin
fun Modifier.drawBackdrop(
    backdrop: Backdrop,
    shape: () -> Shape,
    effects: BackdropEffectScope.() -> Unit,
    highlight: (() -> Highlight?)? = DefaultHighlight,
    shadow: (() -> Shadow?)? = DefaultShadow,
    innerShadow: (() -> InnerShadow?)? = null,
    layerBlock: (GraphicsLayerScope.() -> Unit)? = null,
    exportedBackdrop: LayerBackdrop? = null,
    onDrawBehind: (DrawScope.() -> Unit)? = null,
    onDrawBackdrop: DrawScope.(drawBackdrop: DrawScope.() -> Unit) -> Unit = DefaultOnDrawBackdrop,
    onDrawSurface: (DrawScope.() -> Unit)? = null,
    onDrawFront: (DrawScope.() -> Unit)? = null
): Modifier
```

`lens` 精确签名（包 `top` 不是 miuix，而是 `com.kyant.backdrop.effects.lens`）：

```kotlin
fun BackdropEffectScope.lens(
    refractionHeight: Float,
    refractionAmount: Float,
    depthEffect: Boolean = false,
    chromaticAberration: Boolean = false
)
```

- `lens` 支持的 shape：`RoundedRectangularShape`（Kyant 的 `com.kyant.shapes.RoundedRectangle` / `Capsule`）、`AbsoluteRoundedCornerShape`、`CornerBasedShape`（含 `RoundedCornerShape`）。其他自定义 shape 会抛异常。`refractionHeight <= 0f` 或 `refractionAmount <= 0f` 直接跳过。
- 苹果官方 iOS 27 Kit 玻璃样式中 `chromaticAberration` 为 `0`（关闭色散）；默认保持 `false`，只有用户明确要求彩虹色散边缘时才打开。
- **effects 调用顺序必须是：`colorFilter` / `vibrancy()` ⇒ `blur()` ⇒ `lens()`**。`vibrancy()` 等价于 `colorControls(saturation = 1.5f)`。

## Backdrop 采集与防崩溃规则（写代码前必查）

| API | 包名 | 作用与边界 |
|---|---|---|
| `rememberLayerBackdrop()` / `Modifier.layerBackdrop(backdrop)` | `com.kyant.backdrop.backdrops.*` | 录制一块内容子树供前景玻璃采样；`rememberLayerBackdrop(onDraw = { drawContent() })` 默认就画内容 |
| `rememberCanvasBackdrop { ... }` | `com.kyant.backdrop.backdrops.rememberCanvasBackdrop` | 静态/自定义 Canvas 背景源，适合信息流静态玻璃卡片或氛围渐变底，不需要逐帧录制 UI |
| `rememberCombinedBackdrop(b1, b2)` | `com.kyant.backdrop.backdrops.rememberCombinedBackdrop` | 合并多个 backdrop（例如「壁纸背景层 + 滚动内容层」）供底栏/顶栏同时采样 |
| `exportedBackdrop` | `drawBackdrop` 参数 | 玻璃组件对外导出自己的 `LayerBackdrop` 时传递；不要让同一玻璃既采样某 `LayerBackdrop` 又把自己录进同一个 `LayerBackdrop` |

强制铁律：
1. **采样层与玻璃层分离**：`Modifier.layerBackdrop(backdrop)` 挂在被采样的内容子树上；采样该 `backdrop` 的玻璃控件绘制在它的外部（或兄弟层/顶层 Overlay 宿主），绝不能把自己录进自己（`Recording currently in progress` / 递归采样）。
2. **一份 Backdrop 不跨同时组合的两个宿主共享**：`HorizontalPager` 相邻页、`HorizontalPager` 与全局共享栏不要同时向不同 `layerBackdrop` 写入同一个实例。多来源场景用 `rememberCombinedBackdrop`。
3. **禁玻璃叠玻璃（No glass on glass）**：玻璃卡片内部的小标签、按钮、计数角标**不要**再套一层实时 `drawBackdrop` 模糊折射；改用半透色填充（alpha 0.06–0.14）+ 细描边/内高光，视觉上像玻璃的一部分，性能与可读性都更好。同级并排玻璃需要采样一致时用同一个 `LayerBackdrop`。
4. **视频 `SurfaceView`（Media3）保护**：不要在包含正在播放视频 `SurfaceView` 的大容器上长期挂 `graphicsLayer`/`layerBlock` 缩放位移或 backdrop 模糊；视频区域外圈用不透明底，玻璃控制条浮在视频上层采样分离的 Overlay Backdrop 或降级为半透明填充。播放页按压动效只作用于按钮自身。
5. **弹窗与底部弹层是独立窗口**：系统 `Dialog` / `Popup` 默认看不到 App 窗口后面的内容。要真玻璃效果就用应用内 Overlay 宿主（放在根 Box 最上层）绘制，或降低弹层通透度、提高模糊与底色 Alpha 保证文字可读；嵌套菜单同样处理。

## 组件选型与 `snippets/` 改造契约

`snippets/` 来自 Apache-2.0 的 `JUEMING-006/skill-liquid-glass` 及其派生的 Kyant Catalog（含官方 `LiquidButton`、`LiquidBottomTabs` 等），`LICENSE` 与 `NOTICE` 已附在同目录。它们是**参考蓝本，禁止原样整文件复制进工程**：

复制/改写任何 snippet 时必须执行：
1. 包名统一改为 `com.yiyu.app.ui.liquidglass`（或就近所属模块包名）；修正 snippet 间互相引用 `com.kyant.backdrop.catalog.components.*` / `catalog.utils.*` 的 import 为本地实际包名。部分 snippet 缺 `package` 声明或文件头带 BOM，重写时清理干净。
2. **去掉 Material3 依赖**：部分 snippet 引了 `androidx.compose.material3.Text` / `MaterialTheme`（如 `GlassFilterChip.kt`）。本项目不使用 Material3 UI 组件，一律改为 `androidx.compose.foundation.text.BasicText`（`TextStyle` 显式传颜色与字号）和应用自有 `LiquidGlassTheme` token。
3. 不要引入 `backdrops/`、`effects/` 的源码副本（Skill 已刻意不包含它们）——`blur`、`lens`、`vibrancy`、`Highlight`、`Shadow` 全部从 `io.github.kyant0:backdrop:2.0.2` 官方坐标 import。不要用库内部 `internal` 类。
4. **明确排除的能力**：不做「自定义液态玻璃软键盘（拼音/英文 IME）」、锁屏界面、鼠标放大镜；移动端输入一律用系统软键盘（Edge-to-Edge + IME Insets 处理）。
5. 文本大量存在的菜单、对话框、底部弹层使用 Regular（较柔润/高 Alpha）玻璃，不要过透导致白字压白字；小图标圆钮与选中透镜可用 Clear/高透玻璃。

## 路由表（按需读取，不要一次全读）

| 需求 | 打开 |
|---|---|
| 搭建依赖与 Gradle 配置 | `guides/build-config.md`（**版本号一律以本 SKILL.md 顶部 2.0.2 / Kotlin 2.5.0 / AGP 9.5.3 为准**，忽略文中的 2.0.0 / 2.4.10 / 1.11.1 数字） |
| 快速跑通第一块玻璃与按压交互 | `guides/quick-start.md`、 `snippets/LiquidButton.kt` |
| 底栏胶囊、滑块透镜、4 Tab 导航 | `snippets/LiquidBottomTabs.kt`、`snippets/LiquidBottomTab.kt`、`templates/glass-bottom-bar.kt`（均见 `snippets/`） |
| 顶栏、渐进模糊、搜索框 | `snippets/LiquidTopBar.kt`、`snippets/ProgressiveBlur.kt`、`snippets/LiquidSearchBar.kt`、`snippets/templates/glass-top-bar.kt` |
| 筛选 Chip、分段小标签、开关、滑块 | `snippets/GlassFilterChip.kt`、`snippets/LiquidTitleChip.kt`、`snippets/LiquidToggle.kt`、`snippets/LiquidSlider.kt` |
| 对话框、底部弹层、下拉/弹出菜单 | `snippets/LiquidDialog.kt`、`snippets/LiquidBottomSheet.kt`、`snippets/LiquidPopupMenu.kt`、`snippets/LiquidMenuButton.kt`（遵循上方「独立窗口」规则） |
| 按压高光、拖拽弹性动画工具 | `snippets/InteractiveHighlight.kt`、`snippets/DampedDragAnimation.kt`、`snippets/DragGestureInspector.kt`、`snippets/utils/` |
| 按压回弹参数与手感调试 | `guides/press-effects.md` |
| 性能、常见坑与崩溃排查 | `guides/best-practices.md`、`guides/troubleshooting.md` |
| 完整组合框架模板 | `snippets/templates/glass-app-framework.kt`、`snippets/templates/interactive-glass.kt` |

## iOS 27 参数与设计规则配合（本项目约定）

- 精确组件尺寸、圆角、浅深色值、材质参数：查用户级 Skill `apple-ios-27-design`（苹果官方 iOS 27 UI Kit 脚本实测数值），`pt` 在 Android Compose 中按 `dp` / `sp` 1:1 映射。
- HIG 分层原则、动效曲线、实测对比度、iOS 27 更新说明：查用户级 Skill `liquid-glass` 下的 `references/02-hig-principles.md`、`04-motion-and-interaction.md`、`05-accessibility.md`、`09-whats-new-ios27.md`。**禁止**使用该 Skill 输出 SwiftUI 代码（它只服务于设计参考）。
- 若 HIG「内容卡片不用玻璃」与本项目用户已确认的「全 Glass 悬浮卡片原型」冲突：**用户确认的原型布局优先**（卡片保留玻璃质感，但滚动列表卡片按 `DESIGN.md` 走轻量渲染/静态背景采样），其余「不叠玻璃、对比度、可访问性降级」规则严格执行。

## 许可证与归属

本 Skill 为对 `JUEMING-006/skill-liquid-glass`（Apache-2.0）及 Kyant AndroidLiquidGlass（Apache-2.0）的改编，改动包括：重写 SKILL.md 路由与版本基线、剔除库内部源码副本及自定义键盘/锁屏代码、新增 2.0.2 契约与改造契约。原 `LICENSE` 与 `NOTICE` 已保留在目录内；将代码片段复制进应用源码时保留文件中的 Apache-2.0 版权头。
