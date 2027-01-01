#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""OneField read-only pre-release check tool (Python 3.9+ stdlib only).

Read-only checks before publishing a formal release:
  - log_sync: build.gradle releaseVersionName vs BUILT_IN_VERSION_LOGS first entry
  - forbidden_scan: project banned tokens with LogicAndLegalTest/BatchCacheLogRemindStandingTest parity
  - signature / apk_package: apksigner cert digest and aapt badging checks
  - manifest_json: anonymous read-only Gitee raw latest.json check
  - security: .gitignore and git tracking guard for key.properties

Never modifies project files, never contacts remote write endpoints, never sends tokens/Cookies.
"""

import argparse
import copy
import json
import os
import pathlib
import re
import subprocess
import sys
import tempfile
import urllib.error
import urllib.request
from typing import Any, Dict, List, Optional, Tuple

EXPECTED_CERT_SHA256 = "259b405f17495f7ff9c15495130303e2281b9528fcc4e018c4e60e26d39c1482"
EXPECTED_PACKAGE = "com.yiyu.app"
LATEST_JSON_URL = "https://gitee.com/scrip_shr/release/raw/main/latest.json"
USER_AGENT = "okhttp/4.12.0"
VALID_LEVELS = {"major", "recommended", "minor"}

GRADLE_REL = "app/build.gradle.kts"
VERSION_LOG_REL = "app/src/main/java/com/yiyu/app/data/VersionLogLogic.kt"
LEGAL_COPY_REL = "app/src/main/java/com/yiyu/app/ui/legal/LegalCopy.kt"
GRADLE_DEFAULT_REL_PATH = "app/build.gradle.kts"

# 8-word project source ban list (parity with BatchCacheLogRemindStandingTest.forbiddenWords()).
BANNED_TOKENS: List[str] = [
    "评" + "分",
    "打" + "分",
    "赔" + "率",
    "盘" + "口",
    "Money" + "line",
    "mate" + "rial3",
    "Material" + "Theme",
    "re" + "cycle(",
]

# LogicAndLegalTest legal body ban tokens (applied to LegalCopy.kt which is exempt from general list).
LEGAL_BANNED_TOKENS: List[str] = [
    "赔" + "率",
    "Money" + "line",
    "去" + "水",
    "投注" + "建议",
]

# Negative-guard lines in test sources legitimately mention banned tokens as assertion targets.
_TEST_GUARD_LINE_PATTERNS = (
    re.compile(r"\bassertFalse\s*\("),
    re.compile(r"^\s*for\s*\("),
    re.compile(r"^\s*(?:val|var)\s+(?:forbidden|badWords|bannedWords|banned)\w*\s*="),
)


def compare_versions(a: str, b: str) -> int:
    """Semantic version compare: strip prefix/v, numeric dot segments, stable > beta, beta by number."""

    def parts(raw: str) -> Tuple[List[int], Optional[int]]:
        s = (raw or "").strip().split("/")[-1]
        if s.startswith(("v", "V")):
            s = s[1:]
        if "-beta." in s:
            base_s, beta_s = s.split("-beta.", 1)
            beta_n: Optional[int] = int(re.match(r"\d+", beta_s).group(0)) if re.match(r"\d+", beta_s) else 0
        else:
            base_s = s.split("-", 1)[0]
            beta_n = None
        nums = []
        for seg in base_s.split("."):
            m = re.match(r"\d+", seg.strip())
            nums.append(int(m.group(0)) if m else 0)
        return nums, beta_n

    na, ba = parts(a)
    nb, bb = parts(b)
    n = max(len(na), len(nb))
    for i in range(n):
        x = na[i] if i < len(na) else 0
        y = nb[i] if i < len(nb) else 0
        if x != y:
            return 1 if x > y else -1
    if ba is None and bb is not None:
        return 1
    if ba is not None and bb is None:
        return -1
    if ba is not None and bb is not None and ba != bb:
        return 1 if ba > bb else -1
    return 0


def extract_gradle_release(text: str) -> Tuple[Optional[int], Optional[str]]:
    code_m = re.search(
        r"(?m)^[ \t]*(?:const[ \t]+)?val[ \t]+releaseVersionCode(?:[ \t]*:[ \t]*Int)?[ \t]*=[ \t]*(\d+)\b",
        text,
    )
    name_m = re.search(
        r'(?m)^[ \t]*(?:const[ \t]+)?val[ \t]+releaseVersionName(?:[ \t]*:[ \t]*String)?[ \t]*=[ \t]*"([^"]+)"',
        text,
    )
    code = int(code_m.group(1)) if code_m else None
    name = name_m.group(1).strip() if name_m else None
    return code, name


def _find_matching_paren(text: str, open_idx: int) -> int:
    depth = 0
    i = open_idx
    n = len(text)
    in_str = False
    in_triple = False
    while i < n:
        if in_triple:
            if text.startswith('"""', i):
                in_triple = False
                i += 3
                continue
            i += 1
            continue
        if in_str:
            ch = text[i]
            if ch == "\\":
                i += 2
                continue
            if ch == '"':
                in_str = False
            i += 1
            continue
        ch = text[i]
        if text.startswith('"""', i):
            in_triple = True
            i += 3
            continue
        if ch == '"':
            in_str = True
        elif text.startswith("//", i):
            nl = text.find("\n", i)
            i = n if nl < 0 else nl
            continue
        elif text.startswith("/*", i):
            end = text.find("*/", i + 2)
            i = n if end < 0 else end + 2
            continue
        elif ch == "(":
            depth += 1
        elif ch == ")":
            depth -= 1
            if depth == 0:
                return i
        i += 1
    return -1


def parse_first_version_log_entry(text: str) -> Dict[str, Optional[str]]:
    """Parse the first AppVersionLogEntry inside BUILT_IN_VERSION_LOGS (named or positional version)."""
    res: Dict[str, Optional[str]] = {"found": False, "version": None, "level": None, "headline": None}
    list_m = re.search(r"\bBUILT_IN_VERSION_LOGS\b(?:\s*:[^=]*)?\s*=\s*(?:listOf|mutableListOf)\s*\(", text)
    if not list_m:
        return res
    entry_idx = text.find("AppVersionLogEntry", list_m.end())
    if entry_idx < 0:
        return res
    open_idx = text.find("(", entry_idx)
    if open_idx < 0:
        return res
    close_idx = _find_matching_paren(text, open_idx)
    if close_idx < 0:
        return res
    inner = text[open_idx + 1:close_idx]
    res["found"] = True

    ver_named = re.search(r'(?:^|[\s,])version\s*=\s*"((?:\\.|[^"\\])*)"', inner)
    if ver_named:
        res["version"] = ver_named.group(1)
    else:
        pos_m = re.match(r'^\s*"((?:\\.|[^"\\])*)"', inner)
        if pos_m:
            res["version"] = pos_m.group(1)

    lvl_m = re.search(r'(?<![A-Za-z0-9_])level\s*=\s*"([^"]*)"', inner)
    if lvl_m:
        res["level"] = lvl_m.group(1)
    hl_m = re.search(r'(?<![A-Za-z0-9_])headline\s*=\s*"((?:\\.|[^"\\])*)"', inner)
    if hl_m:
        res["headline"] = hl_m.group(1)
    return res


def evaluate_log_sync(gradle_text: str, vlog_text: str) -> Tuple[str, str]:
    code, name = extract_gradle_release(gradle_text)
    if code is None or name is None:
        return "FAIL", "未能从 app/build.gradle.kts 解析 releaseVersionCode/releaseVersionName；请检查基线定义格式"
    entry = parse_first_version_log_entry(vlog_text)
    if not entry["found"]:
        return "FAIL", "VersionLogLogic.kt 未找到 BUILT_IN_VERSION_LOGS 的 AppVersionLogEntry 首条"
    ev = (entry["version"] or "").strip()
    if ev.startswith("v"):
        ev = ev[1:]
    problems = []
    if ev != name.strip():
        problems.append("首条 version=%r 与 releaseVersionName=%r 不一致（需同步 BUILT_IN_VERSION_LOGS 顶部条目）" % (entry["version"], name))
    lvl = entry["level"]
    if lvl is None:
        problems.append("首条未显式写 level（默认参数不计入预检通过条件）")
    elif lvl not in VALID_LEVELS:
        problems.append("首条 level=%r 非法（仅允许 major/recommended/minor）" % lvl
                        )
    hl = entry["headline"]
    if hl is None or not hl.strip():
        problems.append("首条 headline 缺失或为空白")
    if problems:
        return "FAIL", "；".join(problems)
    return "OK", "releaseVersionName=%s (code=%d)，离线日志首条 version=%s level=%s headline 已同步" % (
        name, code, ev, entry["level"],
    )


def is_test_guard_line(line: str) -> bool:
    return any(p.search(line) for p in _TEST_GUARD_LINE_PATTERNS)


def scan_forbidden_lines(rel_path: str, text: str, is_test: bool, legal_rel: bool = False) -> List[Tuple[str, int, str]]:
    """Return list of (relpath, 1-based line_no, masked_token_label). Never returns raw banned text."""
    hits: List[Tuple[str, int, str]] = []
    for lineno, line in enumerate(text.splitlines(), 1):
        if legal_rel:
            for w in LEGAL_BANNED_TOKENS:
                if w in line:
                    hits.append((rel_path, lineno, "法律禁词#" + str(LEGAL_BANNED_TOKENS.index(w) + 1)))
            continue
        if is_test and is_test_guard_line(line):
            continue
        for w in BANNED_TOKENS:
            if w in line:
                hits.append((rel_path, lineno, "禁词#" + str(BANNED_TOKENS.index(w) + 1)))
    return hits


def validate_latest_json(obj: Any) -> Tuple[bool, str]:
    if not isinstance(obj, dict):
        return False, "latest.json 顶层不是 JSON 对象"
    if obj.get("schemaVersion") != 1 or isinstance(obj.get("schemaVersion"), bool):
        return False, "latest.json schemaVersion != 1"
    apps = obj.get("apps")
    if not isinstance(apps, dict):
        return False, "latest.json apps 不是对象"
    if "onefield" not in apps or not isinstance(apps["onefield"], dict):
        return False, "latest.json apps 缺少 onefield 键或格式错误"
    entry = apps["onefield"]
    sha = entry.get("sha256")
    if not isinstance(sha, str) or not re.fullmatch(r"[0-9a-fA-F]{64}", sha):
        return False, "apps.onefield.sha256 不是 64 位十六进制"
    apk_url = entry.get("apkUrl")
    if not isinstance(apk_url, str) or not apk_url.startswith("https://gitee.com/"):
        return False, "apps.onefield.apkUrl 不是 https://gitee.com/ 开头的 HTTPS 链接"
    apk_name = entry.get("apkName")
    if not isinstance(apk_name, str) or not apk_name or not apk_name.endswith(".apk") or "/" in apk_name or "\\" in apk_name:
        return False, "apps.onefield.apkName 为空、非 .apk 结尾或含路径分隔符"
    vn = entry.get("versionName")
    if not isinstance(vn, str) or not vn.strip():
        return False, "apps.onefield.versionName 为空或缺失"
    return True, "ok"


def normalize_cert_sha256(raw: str) -> str:
    return re.sub(r"[^0-9a-fA-F]", "", raw or "").lower()


def extract_cert_digest(apksigner_output: str) -> Optional[str]:
    m = re.search(r"certificate\s+SHA-256\s+digest:\s*([0-9A-Fa-f:]+)", apksigner_output, re.IGNORECASE)
    if not m:
        return None
    return normalize_cert_sha256(m.group(1))


def format_key_properties_hint() -> str:
    return "请检查本机签名配置与证书指纹（安全模板提示，绝不读取或打印配置文件原文）"


def compute_exit_code(items: List[Dict[str, Any]]) -> int:
    return 1 if any(it.get("status") == "FAIL" for it in items) else 0


def check_apk_fields(
    pkg: str,
    code_str: str,
    vname: str,
    expect_version: Optional[str],
    release_code: int,
) -> Tuple[str, str]:
    code: Optional[int] = None
    try:
        code = int(code_str)
    except (TypeError, ValueError):
        code = None
    problems = []
    if pkg != EXPECTED_PACKAGE:
        problems.append("包名=%r 期望 %s" % (pkg, EXPECTED_PACKAGE))
    if not vname:
        problems.append("包内 versionName 为空")
    elif expect_version is not None and vname != expect_version:
        problems.append("包内 versionName=%s 与 --expect-version=%s 不一致" % (vname, expect_version))
    if code is None or code <= 0:
        problems.append("versionCode=%r 非正整数" % code_str)
    elif code < release_code:
        problems.append("versionCode=%d 小于 releaseVersionCode=%d" % (code, release_code))
    if problems:
        return "FAIL", "；".join(problems) + "（检查构建任务是否为 assembleRelease 或本地 Beta 基线递增）"
    extra = "，--expect-version 严格匹配通过" if expect_version is not None else ""
    return "OK", "包名 %s，versionName=%s，versionCode=%d（>= releaseVersionCode=%d%s）" % (
        pkg, vname, code, release_code, extra,
    )


def parse_sdk_dir(root: pathlib.Path) -> Optional[pathlib.Path]:
    env_sdk = os.environ.get("ANDROID_HOME", "").strip()
    if env_sdk:
        return pathlib.Path(env_sdk)
    lp = root / "local.properties"
    if not lp.is_file():
        return None
    try:
        text = lp.read_text(encoding="utf-8", errors="replace")
    except OSError:
        return None
    for line in text.splitlines():
        m = re.match(r"^\s*sdk\.dir\s*=\s*(.+?)\s*$", line)
        if m:
            raw = m.group(1).replace("\\:", ":").replace("\\\\", "\\")
            p = pathlib.Path(os.path.expanduser(raw))
            if not p.is_absolute():
                p = (root / p).resolve()
            return p
    return None


def _version_dir_key(name: str) -> List[int]:
    return [int(x) for x in re.findall(r"\d+", name)] or [0]


def find_build_tool(root: pathlib.Path, exe_name: str) -> Optional[pathlib.Path]:
    sdk = parse_sdk_dir(root)
    if sdk is None:
        return None
    bt = sdk / "build-tools"
    if not bt.is_dir():
        return None
    dirs = sorted(
        [d for d in bt.iterdir() if d.is_dir()],
        key=lambda d: _version_dir_key(d.name),
        reverse=True,
    )
    for d in dirs:
        cand = d / exe_name
        if cand.is_file():
            return cand
    return None


def run_subprocess(args: List[str], cwd: Optional[pathlib.Path], timeout: int) -> subprocess.CompletedProcess:
    return subprocess.run(
        args,
        cwd=str(cwd) if cwd is not None else None,
        timeout=timeout,
        encoding="utf-8",
        errors="replace",
        capture_output=True,
        shell=False,
    )


def find_default_apk(root: pathlib.Path, explicit: Optional[str]) -> Tuple[Optional[pathlib.Path], bool]:
    if explicit:
        p = pathlib.Path(explicit)
        if not p.is_absolute():
            p = (pathlib.Path.cwd() / p).resolve()
        return (p if p.is_file() else None), False
    for rel in ("app/build/outputs/apk/release/app-release.apk", "app/build/outputs/apk/debug/app-debug.apk"):
        p = root / rel
        if p.is_file():
            return p, False
    return None, False


def run_log_sync_check(root: pathlib.Path) -> Dict[str, str]:
    gp = root / GRADLE_REL
    vp = root / VERSION_LOG_REL
    if not gp.is_file() or not vp.is_file():
        return {"id": "log_sync", "status": "FAIL", "detail": "缺少 app/build.gradle.kts 或 VersionLogLogic.kt"}
    st, detail = evaluate_log_sync(
        gp.read_text(encoding="utf-8", errors="replace"),
        vp.read_text(encoding="utf-8", errors="replace"),
    )
    if st == "FAIL":
        detail += "；请先同步离线日志或版本基线后再发版"
    return {"id": "log_sync", "status": st, "detail": detail}


def run_forbidden_scan_check(root: pathlib.Path) -> Dict[str, str]:
    main_root = root / "app/src/main"
    test_root = root / "app/src/test/java"
    hits: List[Tuple[str, int, str]] = []
    scanned = 0
    for base, is_test in ((main_root, False), (test_root, True)):
        if not base.is_dir():
            continue
        for p in sorted(base.rglob("*")):
            if not p.is_file() or p.suffix not in (".kt", ".java"):
                continue
            rel = p.relative_to(root).as_posix()
            is_legal = rel.endswith("ui/legal/LegalCopy.kt")
            text = p.read_text(encoding="utf-8", errors="replace")
            scanned += 1
            hits.extend(scan_forbidden_lines(rel, text, is_test, legal_rel=is_legal))
    if hits:
        preview = "、".join("%s:%d(%s)" % (r, ln, lbl) for r, ln, lbl in hits[:10])
        more = " 等共 %d 处" % len(hits) if len(hits) > 10 else "（共 %d 处）" % len(hits)
        return {
            "id": "forbidden_scan",
            "status": "FAIL",
            "detail": "发现禁用词命中：%s%s；请移除或改为合规表述后重跑" % (preview, more),
        }
    return {
        "id": "forbidden_scan",
        "status": "OK",
        "detail": "扫描 %d 个 Kotlin/Java 源文件无禁用词命中（豁免法律文件走法律 4 词专项与测试负向断言行）" % scanned,
    }


def run_signature_check(root: pathlib.Path, apk: Optional[pathlib.Path]) -> Dict[str, str]:
    if apk is None:
        return {"id": "signature", "status": "SKIP", "detail": "未找到 APK，签名未检"}
    exe_name = "apksigner.bat" if os.name == "nt" else "apksigner"
    tool = find_build_tool(root, exe_name)
    if tool is None:
        return {"id": "signature", "status": "FAIL", "detail": "未找到 %s，请在 Android SDK 安装 build-tools" % exe_name}
    try:
        r = run_subprocess([str(tool), "verify", "--print-certs", str(apk)], cwd=root, timeout=30)
    except (OSError, subprocess.TimeoutExpired) as e:
        return {"id": "signature", "status": "FAIL", "detail": "apksigner 执行异常/超时（%s）；请检查 SDK build-tools 可用性" % type(e).__name__}
    if r.returncode != 0:
        return {"id": "signature", "status": "FAIL", "detail": "apksigner verify 返回非 0（rc=%d）；%s" % (r.returncode, format_key_properties_hint())}
    digest = extract_cert_digest(r.stdout)
    if digest is None:
        return {"id": "signature", "status": "FAIL", "detail": "未能从 apksigner 输出提取证书 SHA-256；请检查 APK 是否已签名"}
    if digest != EXPECTED_CERT_SHA256:
        return {"id": "signature", "status": "FAIL", "detail": "证书 SHA-256 不匹配线上（前缀 %s… 期望 %s…）；%s" % (digest[:12], EXPECTED_CERT_SHA256[:12], format_key_properties_hint())}
    return {"id": "signature", "status": "OK", "detail": "证书 SHA-256 与线上指纹一致（前缀 %s…）" % digest[:16]}


def parse_aapt_badging(out: str) -> Tuple[str, str, str]:
    for line in out.splitlines():
        if line.startswith("package:"):
            name_m = re.search(r"\bname='([^']*)'", line)
            code_m = re.search(r"\bversionCode='([^']*)'", line)
            vn_m = re.search(r"\bversionName='([^']*)'", line)
            return (
                name_m.group(1) if name_m else "",
                code_m.group(1) if code_m else "",
                vn_m.group(1) if vn_m else "",
            )
    return "", "", ""


def run_apk_package_check(root: pathlib.Path, apk: Optional[pathlib.Path], expect_version: Optional[str]) -> Dict[str, str]:
    gp = root / GRADLE_REL
    rel_code, rel_name = (None, None)
    if gp.is_file():
        rel_code, rel_name = extract_gradle_release(gp.read_text(encoding="utf-8", errors="replace"))
    if apk is None:
        return {"id": "apk_package", "status": "SKIP", "detail": "未找到 APK，包名与包内版本未检"}
    if rel_code is None:
        return {"id": "apk_package", "status": "FAIL", "detail": "无法从 build.gradle.kts 读取 releaseVersionCode"}
    exe_name = "aapt.exe" if os.name == "nt" else "aapt"
    tool = find_build_tool(root, exe_name)
    if tool is None:
        tool = find_build_tool(root, "aapt")
    if tool is None:
        return {"id": "apk_package", "status": "FAIL", "detail": "未找到 aapt，请在 Android SDK 安装 build-tools"}
    try:
        r = run_subprocess([str(tool), "dump", "badging", str(apk)], cwd=root, timeout=30)
    except (OSError, subprocess.TimeoutExpired) as e:
        return {"id": "apk_package", "status": "FAIL", "detail": "aapt 执行异常/超时（%s）" % type(e).__name__}
    if r.returncode != 0:
        return {"id": "apk_package", "status": "FAIL", "detail": "aapt dump badging 失败（rc=%d）" % r.returncode}
    pkg, code_s, vn = parse_aapt_badging(r.stdout)
    st, detail = check_apk_fields(pkg, code_s, vn, expect_version, rel_code)
    if rel_name:
        detail += "（本地 releaseVersionName=%s）" % rel_name
    return {"id": "apk_package", "status": st, "detail": detail}


def fetch_latest_json(timeout: int = 12) -> Tuple[Any, Optional[str]]:
    req = urllib.request.Request(LATEST_JSON_URL, headers={"User-Agent": USER_AGENT}, method="GET")
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            code = resp.getcode()
            if code != 200:
                return None, "HTTP %s" % code
            raw = resp.read().decode("utf-8", "replace")
    except urllib.error.HTTPError as e:
        return None, "HTTP %s" % e.code
    except (urllib.error.URLError, TimeoutError, OSError) as e:
        return None, type(e).__name__
    try:
        return json.loads(raw), None
    except json.JSONDecodeError:
        return "INVALID_JSON", None


def evaluate_manifest_object(obj: Any, local_version: str, allow_same: bool) -> Tuple[str, str]:
    ok, msg = validate_latest_json(obj)
    if not ok:
        return "FAIL", "远端 latest.json 字段非法：%s（修复发布仓库清单格式）" % msg
    remote_v = obj["apps"]["onefield"]["versionName"].strip()
    cmp_res = compare_versions(local_version, remote_v)
    note = "；latest.json 无 versionCode 时仅比对 versionName（远端 %s vs 本地 releaseVersionName %s）" % (remote_v, local_version)
    if obj["apps"]["onefield"].get("versionCode") is not None:
        note = "；按 versionName 比对（远端 %s vs 本地 %s）" % (remote_v, local_version)
    if cmp_res < 0:
        return "FAIL", "本地版本比线上 latest.json 旧，疑似漏递增 releaseVersionName" + note + "；请递增版本基线后再发"
    if cmp_res == 0:
        if allow_same:
            return "OK", "本地与远端同为 %s（--allow-same-version 重发同版本模式）" % local_version + note
        return "WARN", "本地 releaseVersionName 与线上相同（%s）：若为重发同版本请加 --allow-same-version，否则请递增版本号" % local_version
    return "OK", "本地 releaseVersionName（%s）高于线上 latest.json（%s），属于正常待发状态" % (local_version, remote_v)


def run_manifest_check(root: pathlib.Path, offline: bool, strict_remote: bool, allow_same: bool) -> Dict[str, str]:
    if offline:
        return {"id": "manifest_json", "status": "SKIP", "detail": "按 --offline 跳过远端 latest.json 网络检查"}
    gp = root / GRADLE_REL
    rel_name = None
    if gp.is_file():
        _, rel_name = extract_gradle_release(gp.read_text(encoding="utf-8", errors="replace"))
    if not rel_name:
        return {"id": "manifest_json", "status": "FAIL", "detail": "无法从 build.gradle.kts 读取 releaseVersionName"}
    obj, err = fetch_latest_json(timeout=12)
    if err is not None:
        st = "FAIL" if strict_remote else "WARN"
        hint = "（--strict-remote 已将网络失败升级为阻塞）" if strict_remote else "（离线/限流默认告警不阻塞，可加 --strict-remote 收紧）"
        return {"id": "manifest_json", "status": st, "detail": "远端 latest.json 获取失败：%s %s" % (err, hint)}
    if obj == "INVALID_JSON":
        return {"id": "manifest_json", "status": "FAIL", "detail": "远端 latest.json 返回内容不是合法 JSON（字段/格式非法）"}
    st, detail = evaluate_manifest_object(obj, rel_name, allow_same)
    return {"id": "manifest_json", "status": st, "detail": detail}


def run_security_check(root: pathlib.Path) -> Dict[str, str]:
    gi = root / ".gitignore"
    gi_text = gi.read_text(encoding="utf-8", errors="replace") if gi.is_file() else ""
    gi_lines = {l.strip() for l in gi_text.splitlines() if l.strip() and not l.strip().startswith("#")}
    missing_rules = []
    if not any("*.keystore" in l for l in gi_lines):
        missing_rules.append("*.keystore")
    if not any("*.jks" in l for l in gi_lines):
        missing_rules.append("*.jks")
    if not any("key.properties" in l for l in gi_lines):
        missing_rules.append("key.properties")
    if missing_rules:
        return {
            "id": "security",
            "status": "FAIL",
            "detail": ".gitignore 未覆盖规则 %s；请先补齐忽略规则" % ", ".join(missing_rules),
        }
    try:
        r = run_subprocess(["git", "ls-files", "--error-unmatch", "key.properties"], cwd=root, timeout=15)
    except (OSError, subprocess.TimeoutExpired) as e:
        return {"id": "security", "status": "WARN", "detail": "git 不可用，未能核实 key.properties 跟踪状态（%s）" % type(e).__name__}
    if r.returncode == 0:
        return {
            "id": "security",
            "status": "FAIL",
            "detail": "key.properties 已被 Git 跟踪，存在密钥入库风险；请 git rm --cached 移出跟踪并确认仅本机保存。" + format_key_properties_hint(),
        }
    return {"id": "security", "status": "OK", "detail": ".gitignore 覆盖密钥文件且 key.properties 未被 Git 跟踪"}


def run_all_checks(args: argparse.Namespace, root: pathlib.Path) -> List[Dict[str, str]]:
    apk, _ = find_default_apk(root, args.apk)
    items = [
        run_log_sync_check(root),
        run_forbidden_scan_check(root),
        run_signature_check(root, apk),
        run_apk_package_check(root, apk, args.expect_version),
        run_manifest_check(root, args.offline, args.strict_remote, args.allow_same_version),
        run_security_check(root),
    ]
    return items, apk


def run_self_test() -> int:
    # Pure offline assertions; only this script's own source file is read (for literal ban check).
    try:
        assert compare_versions("1.0.10", "1.0.9") > 0
        assert compare_versions("1.1.0", "1.1.0-beta.5") > 0
        assert compare_versions("1.1.0-beta.10", "1.1.0-beta.9") > 0
        assert compare_versions("v1.0.5", "1.0.5") == 0
        assert compare_versions("onefield/v1.2.0", "1.1.9") > 0

        gtext = "val releaseVersionCode =  176 // baseline\nval releaseVersionName: String = \"1.2.0\" // next\n"
        assert extract_gradle_release(gtext) == (176, "1.2.0")

        named_entry = (
            'val BUILT_IN_VERSION_LOGS: List<AppVersionLogEntry> = listOf(\n'
            '    AppVersionLogEntry(\n        version = "1.2.0",\n        date = "2027-01-01",\n'
            '        groups = listOf("新增" to listOf("x(1)")), // paren in string )\n'
            '        level = "major",\n        headline = "测试亮点",\n    ),\n'
            '    AppVersionLogEntry(version = "1.1.9", date = "2026-12-31", groups = listOf()),\n)\n'
        )
        e1 = parse_first_version_log_entry(named_entry)
        assert e1 == {"found": True, "version": "1.2.0", "level": "major", "headline": "测试亮点"}, e1
        assert evaluate_log_sync("val releaseVersionCode = 1\nval releaseVersionName = \"1.2.0\"", named_entry)[0] == "OK"

        pos_entry = (
            'val BUILT_IN_VERSION_LOGS = listOf(\n'
            '  AppVersionLogEntry("1.2.0", "2027-01-01", listOf("修复" to listOf("a")), level = "recommended", headline = "亮点二"),\n'
            ')\n'
        )
        e2 = parse_first_version_log_entry(pos_entry)
        assert e2["version"] == "1.2.0" and e2["level"] == "recommended" and e2["headline"] == "亮点二", e2

        default_only_entry = pos_entry.replace('level = "recommended", ', "").replace('level = "recommended"', "")
        assert parse_first_version_log_entry(default_only_entry)["level"] is None
        assert evaluate_log_sync("val releaseVersionCode=1\nval releaseVersionName=\"1.2.0\"", default_only_entry)[0] == "FAIL"
        bad_lvl = named_entry.replace('level = "major"', 'level = "critical"')
        assert evaluate_log_sync("val releaseVersionCode=1\nval releaseVersionName=\"1.2.0\"", bad_lvl)[0] == "FAIL"
        blank_hl = named_entry.replace('headline = "测试亮点"', 'headline = "   "')
        assert evaluate_log_sync("val releaseVersionCode=1\nval releaseVersionName=\"1.2.0\"", blank_hl)[0] == "FAIL"
        mismatch = evaluate_log_sync("val releaseVersionCode=1\nval releaseVersionName=\"1.2.1\"", named_entry)
        assert mismatch[0] == "FAIL"

        good_lj = {
            "schemaVersion": 1,
            "apps": {
                "onefield": {
                    "versionName": "1.1.2",
                    "sha256": "a" * 64,
                    "apkUrl": "https://gitee.com/scrip_shr/release/releases/download/onefield/v1.1.2/a.apk",
                    "apkName": "OneField-1.1.2-release.apk",
                }
            },
        }
        assert validate_latest_json(good_lj)[0] is True
        for mut in (
            lambda d: d["apps"]["onefield"].update({"apkUrl": "https://evil.example.com/a.apk"}),
            lambda d: d["apps"]["onefield"].update({"sha256": "abc123"}),
            lambda d: d["apps"]["onefield"].update({"apkName": "../evil.apk"}),
            lambda d: d["apps"].pop("onefield"),
        ):
            d = copy.deepcopy(good_lj)
            mut(d)
            assert validate_latest_json(d)[0] is False
        assert evaluate_manifest_object(good_lj, "1.1.1", False)[0] == "FAIL"
        assert evaluate_manifest_object(good_lj, "1.1.2", False)[0] == "WARN"
        assert evaluate_manifest_object(good_lj, "1.1.2", True)[0] == "OK"
        assert evaluate_manifest_object(good_lj, "1.1.3", False)[0] == "OK"

        assert BANNED_TOKENS and LEGAL_BANNED_TOKENS
        own_text = pathlib.Path(__file__).read_text(encoding="utf-8")
        for w in BANNED_TOKENS + LEGAL_BANNED_TOKENS:
            assert w not in own_text, "self script contains a banned literal"
        assert own_text.encode("utf-8")[:3] != b"\xef\xbb\xbf"
        assert b"\r\n" not in pathlib.Path(__file__).read_bytes()

        colon_upper = ":".join(EXPECTED_CERT_SHA256[i:i + 2].upper() for i in range(0, 64, 2))
        assert normalize_cert_sha256(colon_upper) == EXPECTED_CERT_SHA256
        assert extract_cert_digest("Signer #1 certificate SHA-256 digest: " + colon_upper + "\n") == EXPECTED_CERT_SHA256

        assert compute_exit_code([{"status": "OK"}]) == 0
        assert compute_exit_code([{"status": "OK"}, {"status": "WARN"}, {"status": "SKIP"}]) == 0
        assert compute_exit_code([{"status": "WARN"}, {"status": "FAIL"}]) == 1

        hint = format_key_properties_hint()
        dummy_pw = "dummySecretShouldNeverAppear123"
        assert dummy_pw not in hint and "storePassword" not in hint

        ok_st, _ = check_apk_fields("com.yiyu.app", "170", "1.1.4-beta.3", "1.1.4-beta.3", 165)
        assert ok_st == "OK"
        assert check_apk_fields("com.yiyu.app", "170", "1.1.4-beta.4", "1.1.4-beta.3", 165)[0] == "FAIL"
        assert check_apk_fields("com.other.app", "170", "1.1.4", None, 165)[0] == "FAIL"
        assert check_apk_fields("com.yiyu.app", "160", "1.1.3", None, 165)[0] == "FAIL"

        # Guard-line skip vs real hit detection (construct banned word via concatenation, no literal in file).
        w0 = "评" + "分"
        sample_test = "val forbidden = listOf(\"" + w0 + "\")\nassertFalse(s.contains(\"" + w0 + "\"))\nval label = \"" + w0 + "\"\n"
        t_hits = scan_forbidden_lines("T.kt", sample_test, is_test=True)
        assert len(t_hits) == 1 and t_hits[0][1] == 3, t_hits
        sample_legal = "\"法律禁词检查 " + ("赔" + "率") + "\"\n"
        l_hits = scan_forbidden_lines("LegalCopy.kt", sample_legal, is_test=False, legal_rel=True)
        assert len(l_hits) == 1, l_hits

        # temp dir smoke for pure path helpers (self-cleaning, no external commands)
        with tempfile.TemporaryDirectory() as td:
            assert pathlib.Path(td).is_dir()
    except AssertionError as e:
        print("self-test FAIL: %s" % e)
        return 1
    except Exception as e:
        print("self-test ERROR: %s: %s" % (type(e).__name__, e))
        return 1
    print("self-test OK")
    return 0


def build_arg_parser() -> argparse.ArgumentParser:
    p = argparse.ArgumentParser(description="OneField 发版前只读体检（纯标准库，不改文件不发布）")
    p.add_argument("--self-test", action="store_true", help="纯离线内存自检，不碰项目文件/网络/外部命令")
    p.add_argument("--apk", default=None, help="指定待检 APK 路径（默认依次找 release/debug 产物）")
    p.add_argument("--root", default=None, help="仓库根目录（默认脚本上级目录）")
    p.add_argument("--expect-version", default=None, help="要求包内 versionName 严格等于该值（如 Beta 版本）")
    p.add_argument("--offline", action="store_true", help="跳过远端 latest.json 网络检查（标 SKIP）")
    p.add_argument("--allow-same-version", action="store_true", help="远端已是同版本号时不告警（重发场景）")
    p.add_argument("--strict-remote", action="store_true", help="远端网络失败从 WARN 升级为 FAIL")
    p.add_argument("--json", action="store_true", help="仅输出 JSON 结果")
    return p


def main(argv: Optional[List[str]] = None) -> int:
    if hasattr(sys.stdout, "reconfigure"):
        try:
            sys.stdout.reconfigure(encoding="utf-8", errors="replace")
        except Exception:
            pass
    args = build_arg_parser().parse_args(argv)
    if args.self_test:
        return run_self_test()

    root = pathlib.Path(args.root).resolve() if args.root else pathlib.Path(__file__).resolve().parents[1]
    try:
        items, apk = run_all_checks(args, root)
        _, rel_name = extract_gradle_release(
            (root / GRADLE_REL).read_text(encoding="utf-8", errors="replace")
        ) if (root / GRADLE_REL).is_file() else (None, None)
    except Exception as e:
        items = [{"id": "internal", "status": "FAIL", "detail": "预检内部异常：%s（未做任何写操作）" % type(e).__name__}]
        apk = None
        rel_name = None

    ok = compute_exit_code(items) == 0
    payload = {
        "ok": ok,
        "items": [{"id": it["id"], "status": it["status"], "detail": it["detail"]} for it in items],
        "targetVersion": rel_name,
        "apkPath": str(apk) if apk is not None else None,
    }
    if args.json:
        print(json.dumps(payload, ensure_ascii=False))
        return 0 if ok else 1

    print("=== 一域 OneField 发版前只读体检 ===")
    print("目标版本 releaseVersionName=%s | APK=%s" % (rel_name or "未解析", str(apk) if apk else "未找到"))
    for it in items:
        print("[%s] %s: %s" % (it["status"], it["id"], it["detail"]))
    fails = sum(1 for it in items if it["status"] == "FAIL")
    warns = sum(1 for it in items if it["status"] == "WARN")
    skips = sum(1 for it in items if it["status"] == "SKIP")
    if apk is None:
        print("提醒：未找到 APK，签名与包内版本未检")
    if not ok:
        print("结果：存在 %d 项阻塞（FAIL），请修复后再执行发布流程" % fails)
    else:
        print("结果：全部通过（WARN %d 项，SKIP %d 项；未因告警阻塞）" % (warns, skips))
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())
