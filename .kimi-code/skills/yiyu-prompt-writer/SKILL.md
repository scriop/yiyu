---
name: yiyu-prompt-writer
description: "为一域 ONEFIELD（huJrs 项目）生成给其他编码会话的交接提示词时的强制前置流程与质量规范：写提示词前必须先核对当前最新代码与 AGENTS.md（不凭记忆写行号/包名/缓存版本/组件签名）、检查同项目其他会话是否正在改代码或跑 Gradle（含并发文件重叠检查与系统提醒误报识别），先向用户汇报并发安全结论，再输出完整不截断的提示词。Use whenever the user asks to 写提示词 / 出提示词 / 更新提示词 / 生成下一批提示词 / 给编码会话写提示词 / 交接提示词 in this project (huJrs / 一域 ONEFIELD)."
license: MIT
metadata:
  scope: "一域 ONEFIELD 项目提示词生成工作流（只管提示词生成流程，不存具体某批需求内容）"
  created-date: "2026-12-25"
---

# 一域 ONEFIELD 提示词生成工作流（yiyu-prompt-writer）

当用户让你「写提示词 / 更新提示词 / 给编码会话写提示词 / 出第 N 批提示词」时，**必须**按本 Skill 四步执行。核心原则：**先看真代码和真并发状态，再动笔；不写已完成的功能、不写过时签名、不跟别的会话撞车。**

## 角色边界（默认只出提示词，不改业务代码）
- 用户在提示词任务中默认希望本会话做**分析与交接**，不希望我们直接改 `app/` 代码、跑会改文件的构建或碰 git 提交推送（除非用户当次明确让我们直接改）。检查阶段只允许只读命令（Read/Grep/只读 Bash/git status/接口探测 `curl`）与本 Skill 检查脚本的运行。
- 遵守项目 `AGENTS.md` 与 `yiyu-repo-sync` 红线：源码只对应 GitHub `origin`（`https://github.com/scriop/yiyu.git`）；Gitee `scrip_shr/release` 只放 APK 与发布元数据不放源码；无评分模块、无任何赔率数据。

## 第一步：读最新规则文档与项目真实代码（严禁凭记忆写死值）
1. **重读磁盘上的最新 `AGENTS.md`**（项目根；系统提示注入的副本可能已过期，并发会话经常更新它）。若涉及发版/更新/签名，同时 Read `C:\Users\scrip\.agents\AGENTS.md` 最新内容。重点确认：当前包名/`applicationId`（曾从 `com.hujrs.app` 改为 `com.yiyu.app`）、底栏 Tab 数量与顺序、`versionCode`/`versionName`、缓存键版本、各种硬性 UI/转场规范。
2. **核对之前提示词的落地情况**：用 `grep`/`Grep` 检查前几批提示词要求的关键类/字段/方法名在 `app/src/main` 中是否已存在（区分「全部落地」「部分落地」「还没做」），不要推荐已经做完的功能，也不要重复要求已实现的部分。
3. **读取本次要改的目标文件原文**（`Read`/`Grep`）：
   - 核对真实包名目录、类名、函数签名与参数类型（教训案例：`SubPageScaffold.rightAction` 曾被并发批次从 `LayerBackdrop` 改成 `Backdrop?`；只看旧摘要写类型会编译失败）。
   - 核对缓存 key 当前版本号（如 `summary_v5` 还是 `v6`），提示词里写「先 grep 当前缓存 key 再递增版本」或直接给核对到的最新版本，别写死旧数字。
   - 核对数据字段路径：优先看本地 fixture，必要时用真实 `curl` 带项目要求的请求头实测接口（例如 ESPN 必须带 `AppRepository.ESPN_UA` 即 `okhttp/4.12.0`，不能带 Chrome UA；严禁打印任何 token/密钥）。确认字段在 `value` 还是 `displayValue`、数组是分组 `children` 还是平铺 `entries`、分页与主客字段位置。
   - 确认当前依赖里有没有某库（如本项目**没有** `material3`、没有 `ktor`，不能写出引用它们的代码指令）。

## 第二步：跑并发检查脚本，看同项目其他会话在干什么
运行本 Skill 自带的**只读**检查脚本（把 `--root` 换成本项目根路径；第一遍先不带 `--exclude` 跑一遍找出本会话 session id）：

```bash
python "C:/3.Personal/huJrs/.kimi-code/skills/yiyu-prompt-writer/scripts/check_prompt_context.py" --root "C:/3.Personal/huJrs" --targets <本提示词计划要改的文件名或相对路径，空格分隔>
```

脚本会输出：
- 本项目所有会话（从 `~/.kimi-code/sessions/*/session_*/state.json` 的 `cwd` 精确匹配当前项目过滤，**别的项目如 `stock-kmp` 的活跃会话只计数、不算本项目冲突**）的活跃状态与 `last_user` 预览。靠 `last_user` 匹配当前用户的提问即可认出哪个是**本会话自己**；然后用 `--exclude <本会话sid前缀>` 再跑一次排除自己。
- 活跃判定逻辑（已按 Kimi Code 的 `wire.jsonl` 实测校准）：
  - 从最后一条 `prompt.completed` 或 `turn.ended` 回合结束标记往后看，是否存在**真正的任务开始**（`llm.request`、`step.begin`、`tool.call`，或**非 `<system-reminder>`/`<notification>` 的用户新消息**）。
  - **关键防误报**：单纯收到 `<system-reminder>`（AGENTS.md 变更提醒）或后台任务完成 `<notification>` 会刷新文件 mtime 和 `append_message`，但没有新 `step.begin`——这些会话是 `IDLE` 不是正在干活，脚本已处理此情况。`ACTIVE_NOW`（结束标记后已有新任务开始且 2.5 分钟内有写入）才算正在跑；`MAYBE_RUNNING`（2.5~15 分钟）结合源码 mtime 与 Gradle 进程判断；子代理目录 `agents/*/wire.jsonl` 最新文件也已纳入检测。
  - `touched` 重叠文件只统计该回合内 **`Edit` / `Write` 修改类工具**的 `path`（只 `Read`/`Grep` 过的文件不算在改）。
- 最近 15 分钟内修改过的源码/配置/文档文件列表、最近 5 分钟编译产物数量、当前 Java/Gradle 进程（注意 GradleDaemon 常驻不代表正在编译，重点看有没有 `GradleWrapperMain` 包装器进程和最近 build 目录变动）。
- 与我们计划修改的 `--targets` 的重叠文件（`Overlap with ACTIVE session touched files` 与 `Overlap with files modified in last 15m`）。

如需补充看哪个会话在改哪些文件，也可以用 `Read` 看对应会话 `state.json` 与 `wire.jsonl` 尾部（只读）。

## 第三步：先给用户讲清安全结论，再决定提示词怎么写
在给提示词**之前**，先用几句大白话向用户汇报三个结论（基于证据，不猜）：
1. **代码与前几批落地现状**：哪几批已落进代码、哪批没做、当前代码关键参数是什么。
2. **其他会话是否正在改本项目**：明确说「当前没有其它会话在改本项目」还是「会话 XXX 正在活跃修改（列出文件）/ 正在跑编译」。注意区分别的项目（如 MyStock）的活跃会话。
3. **下发建议**：
   - 无冲突 → 告诉用户现在可以安全下发，提示词照常写完整。
   - 有活跃会话正在改且目标文件重叠（如同时碰 `MatchDetailScreen.kt`、`AGENTS.md` 或都会跑 Gradle）→ 明确建议**等那边跑完再发**；如果用户希望照常给提示词（稍后手动发），就在提示词开头加「并发避让」段：写明发送前先确认其他会话已停手、不修改哪些正被别人改的文件/函数、只 `Read` 最新文件后插入、执行 Gradle 前先检查没有其它 Gradle 进程。

## 第四步：输出提示词的硬性质量规范
1. **直接给提示词，不擅自把需求存进 Skill**：除非用户明确说「把这次需求/提示词写进 Skill」，否则提示词直接放在聊天回复的单个 ```` ```text ```` 代码块里方便复制。绝不把「某一批业务需求」当成通用方法 Skill 写入 `.kimi-code/skills/`。
2. **长度防截断（铁律）**：单条回复中的提示词控制在 **约 4,500 汉字以内（理想 3,500~4,500 汉字）**，必须一次性完整结束（以完整段落或最后一条验收/文档要求收尾），绝不在代码块中途或一句话中间断掉。内容实在放不下时：优先压缩重复措辞、用「先 Read 某文件某函数并沿用其现有模式」代替长篇复述代码骨架；仍太长就先给最核心完整版并询问是否需要下一段补充，不要硬撑到截断。
3. **精确可执行**：
   - 给出具体文件路径（如 `app/src/main/java/com/yiyu/app/...`）、要改/新增的具体函数或类名、参数类型、字段名与 JSON 解析路径；
   - 新增 Model 字段给默认值避免破坏现有构造与测试；涉及 summary 等缓存 Model 变更时提醒同步更新 `SummaryCacheCodec`（或当前编解码器）以及所有「空结果丢弃守卫」（防止赛前只有部分数据被误判为空丢弃）和磁盘缓存版本 key；
   - 红线放最前面：无赔率、无评分、不用 Material3、`LegalCopy` 不动并跑 `LogicAndLegalTest`、不 commit/push、不发真实 Release、密钥/密码不打印不进 Git；
   - 给可测试的验收标准：新增纯函数/解析 JUnit 测试场景（含边界值、乱序主客数组按 id 判主客、缓存往返序列化）、构建命令、真机/模拟器（按最新 `AGENTS.md` 环境与配置）截图检查点与竞态/异常场景；
   - 末尾要求同步更新项目根 `AGENTS.md` 对应条款（提醒先 Read 最新文件做局部编辑，不整文件覆盖并发改动），以及完成后的汇报要求。
4. **提示词正文必须自包含（用户直接复制文本下发）**：用户每次都是直接复制 `text` 代码块正文给另一个会话。严禁把关键需求、设计参数、文案或验收标准写成「详见/先读 `prototype/.../RELEASE_SPEC.md` 或某外部规格文件」让执行会话去读；所有必须的规格、数值、文案、交互与验收标准都要完整写进提示词正文。仓库内源码路径与 `AGENTS.md` 可正常引用让执行会话 `Read` 核对最新签名。
5. 回复末尾按 Ponytail 约定附 1~2 行：本次未做/未检查什么（例如未改代码、未真机运行）以及用户必须知道的风险点。
