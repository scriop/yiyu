#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Backfill OneField release importance tags into Gitee release archive, latest.json and online Releases.
Default mode is dry-run (read-only). Pass --yes to write remote release repo metadata and Release notes.
"""

import argparse
import json
import os
import pathlib
import re
import shutil
import subprocess
import sys
import tempfile
import urllib.error
import urllib.parse
import urllib.request

TAG_MAJOR = "【重大更新 · 强烈建议升级】"
TAG_REC = "【推荐更新 · 建议升级】"
TAG_MINOR = "【常规维护 · 按需更新】"
VALID_TAGS = {TAG_MAJOR, TAG_REC, TAG_MINOR}

TAG_BY_VERSION = {
    "1.1.2": TAG_REC,
    "1.1.1": TAG_REC,
    "1.1.0": TAG_REC,
    "1.0.10": TAG_REC,
    "1.0.9": TAG_REC,
    "1.0.8": TAG_MAJOR,
    "1.0.7": TAG_REC,
    "1.0.6": TAG_MAJOR,
    "1.0.5": TAG_REC,
    "1.0.4": TAG_REC,
    "1.0.3": TAG_MAJOR,
    "1.0.2": TAG_REC,
    "1.0.1": TAG_MAJOR,
}

REPO_CLONE_URL = "https://gitee.com/scrip_shr/release.git"
API_BASE = "https://gitee.com/api/v5/repos/scrip_shr/release"


def upsert_tag_in_body(text: str, tag: str) -> str:
    norm = (text or "").replace("\r\n", "\n").replace("\r", "\n")
    lines = norm.split("\n")
    idx = -1
    for i, line in enumerate(lines):
        s = line.strip()
        if s == "" or s.startswith(">"):
            continue
        idx = i
        break
    if idx < 0:
        if lines == [""]:
            lines = []
        lines.append(tag)
    elif lines[idx].strip() in VALID_TAGS:
        lines[idx] = tag
    else:
        lines.insert(idx, tag)
    return "\n".join(lines)


def transform_archive_readme(text: str, log=None):
    log = log or (lambda msg: None)
    norm = text.replace("\r\n", "\n").replace("\r", "\n")
    lines = norm.split("\n")
    ver_m = re.search(r"(?m)^>\s*最新版本[：:]\s*([^\s]+)", norm)
    if not ver_m:
        raise RuntimeError("档案文档缺少 `> 最新版本：` 头")
    cur_ver = ver_m.group(1)

    latest_idx = next(i for i, l in enumerate(lines) if re.match(r"^>\s*最新版本[：:]", l))
    header_end = latest_idx + 1
    while header_end < len(lines) and lines[header_end].lstrip().startswith(">"):
        header_end += 1

    hist_head_idx = next(i for i, l in enumerate(lines) if l.strip() == "## 历史版本更新日志")
    sep_idx = hist_head_idx - 1
    while sep_idx > header_end and lines[sep_idx].strip() == "":
        sep_idx -= 1
    if lines[sep_idx].strip() != "---":
        sep_idx = hist_head_idx

    previews = []
    cur_body = "\n".join(lines[header_end:sep_idx])
    if cur_ver in TAG_BY_VERSION:
        new_cur = upsert_tag_in_body(cur_body, TAG_BY_VERSION[cur_ver])
        previews.append(("README 当前段", cur_ver, new_cur.split("\n")[:3], new_cur != cur_body))
    else:
        new_cur = cur_body
        log(f"[SKIP] 未在映射表版本 README 当前段: {cur_ver}")

    after_head_start = hist_head_idx + 1
    blk_starts = []
    for i in range(after_head_start, len(lines)):
        m = re.match(r"^### v([0-9]+\.[0-9]+\.[0-9]+)\s*$", lines[i])
        if m:
            blk_starts.append((i, m.group(1)))

    pieces = []
    pieces.extend(lines[0:header_end])
    pieces.extend(new_cur.split("\n"))
    pieces.extend(lines[sep_idx:after_head_start])
    if blk_starts:
        first_b = blk_starts[0][0]
        pieces.extend(lines[after_head_start:first_b])
        for bi, (b_start, ver) in enumerate(blk_starts):
            b_end = blk_starts[bi + 1][0] if bi + 1 < len(blk_starts) else len(lines)
            header_line = lines[b_start]
            pieces.append(header_line)
            body_str = "\n".join(lines[b_start + 1:b_end])
            if ver in TAG_BY_VERSION:
                new_body = upsert_tag_in_body(body_str, TAG_BY_VERSION[ver])
                pieces.extend(new_body.split("\n"))
                previews.append((f"README 历史 ### v{ver}", ver, new_body.split("\n")[:5], new_body != body_str))
            else:
                pieces.extend(body_str.split("\n"))
                log(f"[SKIP] 未在映射表版本 {ver}")
    else:
        pieces.extend(lines[after_head_start:])
    return "\n".join(pieces), previews, cur_ver


def replace_latest_notes_json(raw: str, log=None):
    log = log or (lambda msg: None)
    obj = json.loads(raw)
    apps = obj.get("apps") or {}
    one = apps.get("onefield")
    if not isinstance(one, dict):
        log("[SKIP] latest.json 无 apps.onefield")
        return raw, None, None, False
    ver = str(one.get("versionName") or "")
    if ver not in TAG_BY_VERSION:
        log(f"[SKIP] 未在映射表版本 latest.json: {ver}")
        return raw, ver, one.get("notes"), False

    m = re.search(r'"onefield"\s*:\s*\{', raw)
    if not m:
        raise RuntimeError("latest.json 找不到 onefield 键原文")
    nm = re.compile(r'"notes"\s*:\s*').search(raw, m.end())
    if not nm:
        raise RuntimeError("latest.json 找不到 onefield.notes 原文")
    val_start = nm.end()
    decoder = json.JSONDecoder()
    old_notes, val_end = decoder.raw_decode(raw, val_start)
    old_notes = old_notes or ""
    new_notes = upsert_tag_in_body(old_notes, TAG_BY_VERSION[ver])
    new_json_str = json.dumps(new_notes, ensure_ascii=False)
    out = raw[:val_start] + new_json_str + raw[val_end:]
    # sanity: parsed object must only change onefield.notes
    check = json.loads(out)
    check["apps"]["onefield"]["notes"] = old_notes
    assert check == obj, "替换后非 notes 字段发生变化"
    preview = new_notes.split("\n")[:4]
    return out, ver, preview, (new_notes != old_notes)


def git_run(args, cwd=None, check=False, timeout=120):
    env = dict(os.environ, GIT_TERMINAL_PROMPT="0", GCM_INTERACTIVE="never")
    r = subprocess.run(args, cwd=cwd, capture_output=True, env=env, timeout=timeout)
    return r.returncode, r.stdout.decode("utf-8", errors="replace"), r.stderr.decode("utf-8", errors="replace")


def get_token_in_memory():
    tok = (os.environ.get("GITEE_TOKEN") or "").strip()
    if tok:
        return tok
    env = dict(os.environ, GIT_TERMINAL_PROMPT="0", GCM_INTERACTIVE="never")
    p = subprocess.run(
        ["git", "credential", "fill"],
        input="protocol=https\nhost=gitee.com\n\n",
        capture_output=True,
        text=True,
        env=env,
        timeout=20,
    )
    if p.returncode != 0:
        err = (p.stderr or "").replace(tok, "***")
        raise RuntimeError("git credential fill 获取凭据失败: " + err[:200])
    for line in (p.stdout or "").splitlines():
        if line.startswith("password="):
            val = line[len("password="):].strip()
            if val:
                return val
    raise RuntimeError("凭据中无 password 字段")


def api_request_json(method: str, path_or_url: str, token: str = None, payload=None):
    url = path_or_url if path_or_url.startswith("https://") else API_BASE + path_or_url
    q = {}
    if token:
        q["access_token"] = token
    if q:
        url += ("&" if "?" in url else "?") + urllib.parse.urlencode(q)
    data = None
    headers = {"Accept": "application/json", "User-Agent": "OneField-Release-Importance-Tool"}
    if payload is not None:
        data = json.dumps(payload, ensure_ascii=False).encode("utf-8")
        headers["Content-Type"] = "application/json; charset=utf-8"
    req = urllib.request.Request(url, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=30) as resp:
            body = resp.read().decode("utf-8", errors="replace")
            return resp.status, json.loads(body) if body.strip() else {}
    except urllib.error.HTTPError as e:
        body = e.read().decode("utf-8", errors="replace")
        if token:
            body = body.replace(token, "***")
        return e.code, body


def shallow_clone(dest: str):
    rc, out, err = git_run(["git", "clone", "--depth", "1", REPO_CLONE_URL, dest], timeout=120)
    if rc != 0:
        raise RuntimeError("浅克隆 release 仓库失败: " + err[:300])


def apply_files_to_repo(repo_dir: str):
    root = pathlib.Path(repo_dir)
    mds = list(root.glob("OneField-README-*.md"))
    if len(mds) != 1:
        raise RuntimeError(f"预期恰好 1 个 OneField-README-*.md，实际 {len(mds)} 个，停止")
    md = mds[0]
    old_md = md.read_text(encoding="utf-8")
    new_md, previews, cur_ver = transform_archive_readme(old_md, log=print)
    lj_path = root / "latest.json"
    old_lj = lj_path.read_text(encoding="utf-8")
    new_lj, lj_ver, lj_prev, lj_changed = replace_latest_notes_json(old_lj, log=print)

    if new_md != old_md:
        md.write_bytes(new_md.encode("utf-8"))
    if new_lj != old_lj:
        lj_path.write_bytes(new_lj.encode("utf-8"))
    rel_md_name = md.name
    return {
        "md_name": rel_md_name,
        "md_changed": new_md != old_md,
        "lj_changed": new_lj != old_lj,
        "lj_ver": lj_ver,
        "lj_prev": lj_prev,
        "previews": previews,
        "md_changed": new_md != old_md,
    }


def collect_online_releases(token=None):
    releases = []
    for page in range(1, 11):
        q = f"?per_page=100&page={page}"
        code, data = api_request_json("GET", API_BASE + "/releases" + q, token=token)
        if code != 200 or not isinstance(data, list):
            return releases, code, data
        releases.extend(data)
        if len(data) < 100:
            break
    return releases, 200, None


def update_online_releases(token: str, dry_run: bool):
    releases, code, err = collect_online_releases(token=token)
    if code != 200:
        print(f"[WARN] 读取线上 Releases 失败 HTTP {code}: {str(err)[:200]}（若为 403/429 限流，跳过线上 Release 标签回填，不影响文档与 latest.json）")
        return 0, 1
    one_rels = [r for r in releases if str(r.get("tag_name") or "").startswith("onefield/")]
    print(f"线上现存 onefield/ Release 共 {len(one_rels)} 条")
    ok_cnt = 0
    fail_cnt = 0
    for rel in one_rels:
        tag_name = rel.get("tag_name") or ""
        ver = tag_name.rsplit("/", 1)[-1].lstrip("vV")
        body = rel.get("body") or ""
        if ver not in TAG_BY_VERSION:
            print(f"  [SKIP] 未在映射表版本 Release: {tag_name}（映射外的历史版本不动）")
            continue
        new_body = upsert_tag_in_body(body, TAG_BY_VERSION[ver])
        if new_body == body:
            print(f"  [OK] Release {tag_name} 标签已正确，无需变更")
            ok_cnt += 1
            continue
        first3 = new_body.split("\n")[:3]
        if dry_run:
            print(f"  [DRY-RUN] 将更新 Release {tag_name} (id={rel.get('id')})，新正文首 3 行: {first3}")
            ok_cnt += 1
            continue
        code_p, resp = api_request_json(
            "PATCH",
            API_BASE + f"/releases/{rel.get('id')}",
            token=token,
            payload={"tag_name": tag_name, "name": rel.get("name"), "body": new_body},
        )
        if code_p in (200, 201):
            print(f"  [OK] 已 PATCH Release {tag_name} (id={rel.get('id')})")
            ok_cnt += 1
        elif code_p in (403, 429):
            print(f"  [WARN] 限流(HTTP {code_p})跳过 Release {tag_name}，不回滚文档 push；如需补标可稍后重跑本脚本")
            fail_cnt += 1
        else:
            print(f"  [ERROR] PATCH Release {tag_name} 失败 HTTP {code_p}: {str(resp)[:200]}")
            fail_cnt += 1
    return ok_cnt, fail_cnt


def self_test():
    t1 = "> 更新时间：2026-12-31 17:17\n\n**新增**\n- A\n"
    u1 = upsert_tag_in_body(t1, TAG_REC)
    lines1 = u1.split("\n")
    assert lines1[0] == "> 更新时间：2026-12-31 17:17"
    assert TAG_REC in lines1
    assert lines1.index(TAG_REC) < lines1.index("**新增**")
    assert "**新增**\n- A" in u1
    assert upsert_tag_in_body(u1, TAG_REC) == u1

    t2 = "\n\n【重大更新 · 强烈建议升级】\n**新增**\n- B"
    u2 = upsert_tag_in_body(t2, TAG_REC)
    assert u2.count("【") == 1 and TAG_REC in u2 and "【重大更新" not in u2
    assert upsert_tag_in_body(u2, TAG_REC) == u2

    assert "9.9.9" not in TAG_BY_VERSION
    assert len(TAG_BY_VERSION) == 13

    sample_readme = (
        "# OneField 更新日志\n\n> 最新版本：1.1.2\n> 最近更新：2027-01-01\n\n**新增**\n- x\n\n---\n\n## 历史版本更新日志\n\n"
        "### v1.1.1\n> 更新时间：2026-12-31\n\n**新增**\n- y\n\n### v9.9.9\n> 更新时间：2025-01-01\n\n**修复**\n- keep\n"
    )
    r1, _, _ = transform_archive_readme(sample_readme)
    r2, _, _ = transform_archive_readme(r1)
    assert r1 == r2, "README 二次转换非幂等"
    assert "### v9.9.9\n> 更新时间：2025-01-01\n\n**修复**\n- keep" in r1, "映射外历史段或更新时间引用行被改动"
    assert "> 最新版本：1.1.2\n> 最近更新：2027-01-01" in r1

    lj = '{"schemaVersion": 1, "apps": {"mystock": {"versionName": "1.1.4", "notes": "keep"}, "onefield": {"versionName": "1.1.2", "tag": "onefield/v1.1.2", "sha256": "abc123", "notes": "**新增**\\n- hi"}}}'
    lj1, ver, _, _ = replace_latest_notes_json(lj)
    obj1 = json.loads(lj1)
    assert obj1["apps"]["mystock"]["notes"] == "keep"
    assert obj1["apps"]["onefield"]["sha256"] == "abc123"
    assert obj1["apps"]["onefield"]["tag"] == "onefield/v1.1.2"
    assert obj1["apps"]["onefield"]["notes"].split("\n")[0] == TAG_REC
    lj2, _, _, ch2 = replace_latest_notes_json(lj1)
    assert not ch2 and lj1 == lj2
    print("[SELF-TEST] 全部通过（幂等 / 引用行保留 / 映射外跳过 / latest.json 只改 notes 且不重复插入）")
    return 0


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--self-test", action="store_true")
    parser.add_argument("--dry-run", action="store_true")
    parser.add_argument("--yes", action="store_true")
    args = parser.parse_args()

    if args.self_test:
        return self_test()

    dry_run = not args.yes or args.dry_run

    if dry_run:
        print("=== [DRY-RUN] 只读预览模式（不 push、不 PATCH）===")
        tmp = tempfile.mkdtemp(prefix="onefield_tag_dry_")
        try:
            shallow_clone(tmp)
            info = apply_files_to_repo(tmp)
            print(f"档案文档: {info['md_name']}（MyStock 等其它 App 文档完全不动）")
            changed_versions = []
            for label, ver, prev, changed in info["previews"]:
                flag = "变更" if changed else "已符合"
                print(f"  [{flag}] {label}: 预览前 3 行 = {prev}")
                if changed:
                    changed_versions.append(ver)
            print(f"README 本次将变更 {len(changed_versions)} 段，版本号列表: {changed_versions}")
            print(f"latest.json onefield (versionName={info['lj_ver']}) 将变更: {info['lj_changed']}，notes 前 3 行预览: {(info['lj_prev'] or [])[:3]}")
            print("开始只读获取线上 Releases 预览（匿名 GET）...")
            update_online_releases(None, dry_run=True)
        finally:
            shutil.rmtree(tmp, ignore_errors=True)
        print("=== [DRY-RUN] 完成，未做任何远端写入 ===")
        return 0

    print("=== [--yes] 授权写入模式：先推档案文档与 latest.json，再 PATCH 线上 Release ===")
    token = get_token_in_memory()

    # Step 1: README + latest.json git push (max 2 attempts for non-fast-forward only)
    pushed = False
    last_err = ""
    for attempt in (1, 2):
        tmp = tempfile.mkdtemp(prefix="onefield_tag_push_")
        try:
            shallow_clone(tmp)
            info = apply_files_to_repo(tmp)
            if not info["md_changed"] and not info["lj_changed"]:
                print("档案文档与 latest.json 已无变更（已符合目标标签），跳过 git commit/push")
                pushed = True
                break
            rc_add, _, err_add = git_run(["git", "add", "--", info["md_name"], "latest.json"], cwd=tmp)
            if rc_add != 0:
                raise RuntimeError("git add 失败: " + err_add[:200])
            rc_ci, out_ci, err_ci = git_run(
                ["git", "commit", "-m", "docs: tag release importance levels for OneField history"],
                cwd=tmp,
            )
            if rc_ci != 0:
                if "nothing to commit" in (out_ci + err_ci).lower():
                    pushed = True
                    break
                raise RuntimeError("git commit 失败: " + (out_ci + err_ci)[:300])
            rc_p, out_p, err_p = git_run(["git", "push", "origin", "HEAD:main"], cwd=tmp, timeout=120)
            if rc_p == 0:
                pushed = True
                print(f"档案文档与 latest.json 已原子提交并 push 成功（第 {attempt} 次尝试）")
                break
            last_err = (err_p or out_p).replace(token, "***")[:300]
            low = last_err.lower()
            if attempt == 1 and ("non-fast-forward" in low or "rejected" in low or "fetch first" in low):
                print("远端并发提交导致 non-fast-forward，准备全新浅克隆重放一次...")
                continue
            break
        finally:
            shutil.rmtree(tmp, ignore_errors=True)
    if not pushed:
        print(f"[ERROR] 档案文档 push 失败，未执行任何 Release PATCH: {last_err}")
        return 1

    ok_cnt, fail_cnt = update_online_releases(token, dry_run=False)
    print(f"=== [--yes] 完成：线上 Release 正常/已符合 {ok_cnt} 条，跳过或失败 {fail_cnt} 条（详见上方日志，未删任何 Release/附件） ===")
    return 0 if fail_cnt == 0 else 2


if __name__ == "__main__":
    sys.exit(main())
