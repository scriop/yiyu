---
name: yiyu-repo-sync
description: "一域 ONEFIELD（yiyu）仓库同步与源码提交约定：本项目的源代码只同步到 GitHub 远端 origin（https://github.com/scriop/yiyu.git），不同步到 Gitee 代码仓库，也不把源码推入 Gitee 的 APK 发布仓库 scrip_shr/release。Use whenever committing, pushing, adding/changing git remotes, syncing code, uploading source code, or releasing source for this project; triggers on 'commit', 'push', '推送', '提交代码', '同步 GitHub', '同步 Gitee', '上传代码', '配置远端'."
license: GPL-3.0
metadata:
  project: "一域 ONEFIELD (com.yiyu.app)"
  defined-date: "2026-12-24"
  source-remote: "https://github.com/scriop/yiyu.git"
---

# 一域 ONEFIELD 源码仓库同步规则（项目级 Skill）

## 核心约定（用户 2026-12-24 明确指定）
1. **源码只同步 GitHub**：本项目代码仓库唯一同步目标是 GitHub 远端 `origin` → **`https://github.com/scriop/yiyu.git`**（本地分支 `main`）。
   - **禁止**为本项目添加、配置或推送到 Gitee 上的代码仓库（如 `gitee.com/scrip_shr/yiyu`、`onefield` 等）；也不把 Gitee 设为第二 push URL（`git remote set-url --add origin` 禁止乱加）。
   - 本约定长期有效，直到用户再次明确指示「改为同步 Gitee」或「双推」。用户改口时，以用户当次明确指令执行，并同步修改本 Skill 与根 `AGENTS.md`。
2. **源码推送与 APK 发版通道严格分开**：
   - Gitee `https://gitee.com/scrip_shr/release` 是 **APK 安装包、Release 条目、更新日志文档与 `latest.json` 专用仓库**，按全局 `app-release-publish` 流程操作；**严禁**向该仓库推送应用源码、源码目录或源码 ZIP。
   - 给应用写「检查更新」逻辑时，继续走全局发布规范从 `release` 仓库读取版本信息，与源码托管在 GitHub 互不冲突，不要擅自把更新源改成 GitHub Releases（除非用户明确要求改）。

## 执行规则（commit / push / 配置远端时）
- **先确认用户当次意图范围**：
  - 用户只说「配置远端 / 先别推送」→ **只改 `git remote` 配置**，绝不执行 `git add`、`git commit` 或 `git push`。
  - 未经用户明确要求，不主动执行 `git commit` / `git push`。用户授权推送时，默认推 `git push origin main`（首次推送可加 `-u`：`git push -u origin main`）。
- **推送前必做安全检查**：
  1. 跑 `git remote -v` 确认目标是 `github.com/scriop/yiyu.git`，不是 Gitee，也不是 `scrip_shr/release`。
  2. 跑 `git status --short` 和检查 `.gitignore` 生效：`.reference/`（第三方参考源码）、`.tmp-research/`、`.verification/`、`local.properties`、`*.jks`、`*.keystore`、`keystore.properties`、`key.properties`、`.gradle/`、`build/` 绝不入库。如需把 `logo-preview/`、`festival-preview/` 等大体量预览素材排除，先征得用户同意再改 `.gitignore`。
  3. 对待提交文件快速扫一遍常见密钥/token 特征（如私钥头、`ghp_` 等），不在命令行回显任何 token 明文。
- **远端历史保护**：禁止默认使用 `git push --force` / `--force-with-lease` 覆盖远端历史，除非用户明确点名要求强制推送并知晓风险。
- **凭据处理**：本机通过 Git Credential Manager（GCM）管理 GitHub HTTPS 凭据，不在命令行参数里明文写密码或 token。首次 push 若 GCM 未存 GitHub 凭据，可能需要用户在弹出的浏览器窗口完成一次 GitHub 登录授权；无交互环境无法完成授权时如实告知用户，不要反复重试卡住。
- 完成后如实报告：实际执行的 git 命令、当前 HEAD commit、远端与推送结果；未推送就如实说未推送。
