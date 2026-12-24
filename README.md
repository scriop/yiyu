# 一域 ONEFIELD

> 不止于比赛 —— 虎扑社区第三方 Android 客户端（非官方）

- **包名**：`com.yiyu.app`（`applicationId` 与 `namespace` 一致）
- **技术栈**：纯 Android + Kotlin + Jetpack Compose + Kyant Backdrop `2.0.2` 液态玻璃（不使用 CMP/KMP 或 Material3 页面壳）
- **开源协议**：本项目依据 [GPL-3.0](LICENSE) 开源发布（代码、UI 与状态管理为独立新写，虎扑接口的 URL、参数、请求头与字段位置参考了 GPL-3.0 开源项目 [Huzai](https://github.com/Kanezikiiu/Huzai)，在此保留鸣谢；部分玻璃交互参考蓝本遵循 Apache-2.0 并保留原版权头）

## 免责声明

一域是个人开发者独立制作的非官方第三方客户端，与虎扑官方没有隶属、合作或背书关系。帖子、图片、文字与队徽等内容来源于虎扑公开网页/接口与 ESPN 公开赛况接口，版权归虎扑、ESPN 及原始权利人所有。胜率与模型预测数据仅供观赛参考，应用不含任何盘口数据、博彩导流、广告或第三方统计埋点。本软件按 GPL-3.0 开源，开发者本人不以销售安装包为目的；请遵守虎扑平台服务条款与内容使用规则。

## 构建

环境要求：JDK 21、Android SDK（`compileSdk` 37 minor `2`，`minSdk 24`）。

```bash
./gradlew.bat testDebugUnitTest assembleRelease
```

本机 `key.properties` 与签名密钥已被 `.gitignore` 忽略；未配置正式签名文件时 `release` 构建回退 debug 签名（仅用于本机自测，不可直接用于正式渠道分发覆盖升级）。

## 源码同步约定

本项目源码唯一同步远端为 GitHub：[`scriop/yiyu`](https://github.com/scriop/yiyu)。安装包与更新日志若发布，与源码仓库分开管理。
