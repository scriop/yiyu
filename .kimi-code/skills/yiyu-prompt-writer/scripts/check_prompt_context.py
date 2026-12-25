#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Pre-prompt workspace & concurrency inspector for Kimi Code on Windows. Read-only."""
import argparse
import glob
import json
import os
import re
import subprocess
import sys
import time

sys.stdout.reconfigure(encoding="utf-8", errors="replace")

SKIP_DIRS = {".git", ".gradle", "build", ".reference", ".verification", ".idea", ".kotlin", "node_modules"}
SRC_EXTS = (".kt", ".kts", ".xml", ".toml", ".properties", ".gradle")


def norm_path(p: str) -> str:
    return os.path.normcase(os.path.normpath(p.strip().replace("/", "\\")))


def read_tail(path: str, max_bytes: int = 65536) -> list:
    out = []
    try:
        size = os.path.getsize(path)
        with open(path, "rb") as f:
            f.seek(max(0, size - max_bytes))
            raw = f.read().decode("utf-8", errors="ignore")
        for ln in raw.splitlines():
            ln = ln.strip()
            if not ln.startswith("{"):
                continue
            try:
                out.append(json.loads(ln))
            except Exception:
                continue
    except Exception:
        pass
    return out


def last_user_text(records: list) -> str:
    text = ""
    for r in records:
        if r.get("type") == "context.append_message":
            msg = r.get("message") or {}
            if msg.get("role") == "user":
                c = msg.get("content")
                if isinstance(c, str):
                    text = c
                elif isinstance(c, list):
                    parts = [x.get("text", "") for x in c if isinstance(x, dict) and x.get("type") == "text"]
                    if parts:
                        text = " ".join(parts)
    return " ".join(text.split())[:90]


def _msg_text(r: dict) -> str:
    msg = r.get("message") or {}
    c = msg.get("content")
    if isinstance(c, str):
        return c
    if isinstance(c, list):
        return " ".join(x.get("text", "") for x in c if isinstance(x, dict))
    return ""


def analyze_wire(records: list, age_min: float):
    # Locate last completed/prompt boundary; system notifications after it do NOT count as a running turn.
    last_done = -1
    for i, r in enumerate(records):
        if r.get("type") in ("prompt.completed", "turn.ended"):
            last_done = i
    after = records[last_done + 1:] if last_done >= 0 else records
    turn_started = False
    last_real_user = ""
    for r in after:
        t = r.get("type")
        if t == "llm.request":
            turn_started = True
        elif t == "context.append_loop_event" and (r.get("event") or {}).get("type") in ("step.begin", "tool.call"):
            turn_started = True
        elif t == "context.append_message" and (r.get("message") or {}).get("role") == "user":
            txt = _msg_text(r)
            if txt and not txt.lstrip().startswith("<system-reminder>"):
                turn_started = True
    # real user preview from whole tail (ignoring pure system-reminder injections)
    for r in records:
        if r.get("type") == "context.append_message" and (r.get("message") or {}).get("role") == "user":
            txt = " ".join(_msg_text(r).split())
            if txt and not txt.startswith("<system-reminder>"):
                last_real_user = txt[:90]
    last_type = str(records[-1].get("type", "")) if records else ""
    if not turn_started:
        activity = "IDLE"
    elif age_min <= 2.5:
        activity = "ACTIVE_NOW"
    elif age_min <= 15:
        activity = "MAYBE_RUNNING"
    else:
        activity = "STALLED"
    # files touched in the currently-running segment (or last segment if idle)
    seg = after if turn_started else records[max(0, last_done - 60):max(0, last_done)]
    touched = set()
    for r in seg:
        if r.get("type") != "context.append_loop_event":
            continue
        ev = r.get("event") or {}
        if ev.get("type") != "tool.call" or ev.get("name") not in ("Edit", "Write"):
            continue
        args = ev.get("args")
        p = args.get("path") if isinstance(args, dict) else None
        if not p and isinstance(args, str):
            m = re.search(r'"path"\s*:\s*"([^"]+)"', args)
            p = m.group(1) if m else None
        if p:
            touched.add(str(p).replace("\\", "/").lower())
    return activity, last_type, last_real_user, sorted(touched)


def check_sessions(project_root: str):
    base = os.path.join(os.path.expanduser("~"), ".kimi-code", "sessions")
    now = time.time()
    root_n = norm_path(project_root)
    rows = []
    for state in glob.glob(os.path.join(base, "*", "session_*", "state.json")):
        try:
            meta = json.load(open(state, encoding="utf-8"))
        except Exception:
            continue
        cwd = str(meta.get("cwd", ""))
        if not cwd:
            continue
        is_same = norm_path(cwd) == root_n
        sdir = os.path.dirname(state)
        wires = glob.glob(os.path.join(sdir, "agents", "*", "wire.jsonl"))
        if not wires:
            continue
        newest = max(wires, key=lambda p: os.path.getmtime(p))
        age_min = (now - os.path.getmtime(newest)) / 60.0
        recs = read_tail(newest, 131072)
        activity, last_type, user_preview, touched = analyze_wire(recs, age_min)
        if is_same or activity in ("ACTIVE_NOW", "MAYBE_RUNNING"):
            rows.append({
                "same_project": is_same,
                "sid": os.path.basename(sdir),
                "title": str(meta.get("title", ""))[:36],
                "age_min": round(age_min, 1),
                "last_event": last_type,
                "activity": activity if is_same else "OTHER_PROJ:" + activity,
                "last_user": user_preview,
                "touched": touched,
            })
    rows.sort(key=lambda x: (not x["same_project"], x["age_min"]))
    return rows


def check_java_processes(project_root: str):
    out = []
    try:
        ps = "Get-CimInstance Win32_Process -Filter \"Name='java.exe' or Name='javaw.exe'\" | Select-Object ProcessId,CommandLine | ConvertTo-Json -Compress"
        r = subprocess.run(["powershell", "-NoProfile", "-Command", ps], capture_output=True, text=True, timeout=20)
        if r.returncode == 0 and r.stdout.strip():
            data = json.loads(r.stdout.strip())
            items = data if isinstance(data, list) else [data]
            for it in items:
                cmd = str(it.get("CommandLine") or "")
                low = cmd.lower()
                if "gradle" not in low and "kotlin" not in low:
                    continue
                is_proj = project_root.lower() in low
                is_wrapper = "gradlewrappermain" in low
                snippet = ""
                if is_wrapper:
                    idx = low.find("gradlewrappermain")
                    snippet = cmd[idx:idx + 150]
                else:
                    snippet = cmd[:100]
                out.append({"pid": it.get("ProcessId"), "in_project": is_proj, "wrapper": is_wrapper, "snippet": snippet})
    except Exception as e:
        out.append({"error": str(e)[:80]})
    return out


def check_recent_files(project_root: str):
    now = time.time()
    src_recent, build_recent = [], []
    build_dir = os.path.join(project_root, "app", "build")
    for dp, dns, fns in os.walk(project_root):
        dns[:] = [d for d in dns if d not in SKIP_DIRS]
        for f in fns:
            p = os.path.join(dp, f)
            try:
                mt = os.path.getmtime(p)
            except OSError:
                continue
            age = (now - mt) / 60.0
            rel = os.path.relpath(p, project_root).replace("\\", "/")
            if age <= 15 and (f.endswith(SRC_EXTS) or f.endswith(".md")):
                src_recent.append((mt, age, rel))
            if build_dir in p and age <= 5:
                build_recent.append((mt, rel))
    src_recent.sort(reverse=True)
    build_recent.sort(reverse=True)
    return src_recent, build_recent


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--root", default=os.getcwd())
    ap.add_argument("--targets", nargs="*", default=[])
    ap.add_argument("--exclude", nargs="*", default=[], help="session id prefixes to exclude (pass current session prefix)")
    args = ap.parse_args()
    root = os.path.abspath(args.root)
    print(f"=== ROOT: {root} ===")

    sessions = check_sessions(root)
    excl = args.exclude
    same = [s for s in sessions if s["same_project"] and not any(s["sid"].startswith(e) for e in excl)]
    print("\n=== SESSIONS FOR THIS PROJECT (most recent first) ===")
    for s in same[:8]:
        print(f"[{s['activity']}] {s['sid'][:20]} title={s['title']!r} wire_age={s['age_min']}m last_event={s['last_event']}")
        print(f"    last_user: {s['last_user']}")
    others_active = [s for s in sessions if not s["same_project"] and "ACTIVE" in s["activity"]]
    print(f"Other-project active sessions count (info only): {len(others_active)}")

    active_touched = set()
    for s in same:
        if s["activity"] in ("ACTIVE_NOW", "MAYBE_RUNNING"):
            for t in s["touched"]:
                active_touched.add(t)

    src_recent, build_recent = check_recent_files(root)
    print(f"\n=== RECENT SOURCE/CONFIG MODIFICATIONS (last 15 min): {len(src_recent)} ===")
    for mt, age, rel in src_recent[:15]:
        print(f"  {age:5.1f}m ago  {rel}")
    newest_build_age = f"{(time.time() - build_recent[0][0]) / 60.0:.1f}m ago" if build_recent else "none in 5m"
    print(f"Recent build outputs (last 5m): {len(build_recent)} files (newest: {newest_build_age})")

    procs = check_java_processes(root)
    proj_procs = [p for p in procs if p.get("in_project") or p.get("wrapper")]
    print(f"\n=== JAVA/GRADLE PROCESSES related to project/gradle wrapper: {len(proj_procs)} ===")
    for p in proj_procs[:8]:
        print(f"  pid={p.get('pid')} in_proj={p.get('in_project')} wrapper={p.get('wrapper')} :: {p.get('snippet')}")

    if args.targets:
        print("\n=== OVERLAP CHECK WITH PLANNED TARGETS ===")
        recent_set = {r[2].lower() for r in src_recent}
        overlap_active, overlap_recent = [], []
        for t in args.targets:
            tl = t.replace("\\", "/").lower()
            bn = os.path.basename(tl)
            hit_act = any(x.endswith(tl) or os.path.basename(x) == bn for x in active_touched)
            hit_rec = any(x.endswith(tl) or os.path.basename(x) == bn for x in recent_set)
            if hit_act:
                overlap_active.append(t)
            if hit_rec:
                overlap_recent.append(t)
        print("Overlap with ACTIVE session touched files:", overlap_active)
        print("Overlap with files modified in last 15m:", overlap_recent)
    print("\n=== DONE ===")


if __name__ == "__main__":
    main()
