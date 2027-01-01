import os, sys, json, subprocess, shutil, re
from PIL import Image

sys.stdout.reconfigure(encoding='utf-8', errors='replace')
ROOT = r"C:/3.Personal/huJrs/prototype/promo"
ASSETS = os.path.join(ROOT, "assets")
os.makedirs(ASSETS, exist_ok=True)
UA = "okhttp/4.12.0"

def curl_raw(url, ua=UA, referer=None):
    cmd = ["curl", "-sL", "--max-time", "30", "--retry", "2", "-A", ua]
    if referer: cmd += ["-e", referer]
    cmd.append(url)
    return subprocess.run(cmd, capture_output=True).stdout.decode("utf-8", errors="replace")

def json_get(url, ua=UA, referer=None):
    for _ in range(3):
        raw = curl_raw(url, ua, referer)
        try:
            return json.loads(raw)
        except Exception:
            continue
    raise RuntimeError("json fetch failed: " + url)

def download_img(url, fname):
    if not url: return None
    url = url.replace("http://", "https://")
    p = os.path.join(ASSETS, fname)
    subprocess.run(["curl", "-sL", "-m", "15", "-A", "Mozilla/5.0", url, "-o", p], capture_output=True)
    try:
        im = Image.open(p).convert("RGBA")
        if max(im.size) > 360:
            im.thumbnail((360, 360), Image.LANCZOS)
        im.save(p, "PNG")
        return fname
    except Exception as e:
        if os.path.exists(p): os.remove(p)
        print("img fail:", fname, url, e)
        return None

CN_BY_ESPN_ID = {
    "1":"老鹰","2":"凯尔特人","3":"鹈鹕","4":"公牛","5":"骑士","6":"独行侠","7":"掘金","8":"活塞","9":"勇士","10":"火箭",
    "11":"步行者","12":"快船","13":"湖人","14":"热火","15":"雄鹿","16":"森林狼","17":"篮网","18":"尼克斯","19":"魔术","20":"76人",
    "21":"太阳","22":"开拓者","23":"国王","24":"马刺","25":"雷霆","26":"爵士","27":"奇才","28":"猛龙","29":"灰熊","30":"黄蜂",
}

# 1. Copy verified team logos from standings design dir
src_logo_dir = r"C:/3.Personal/huJrs/prototype/nba-standings-design/assets"
st_raw = json.load(open(r"C:/3.Personal/huJrs/prototype/nba-standings-design/raw_standings_2027.json", encoding="utf-8"))
logo_by_id = {}
for c in st_raw["children"]:
    for d in c["children"]:
        for e in d["standings"]["entries"]:
            tid = str(e["team"]["id"])
            abbr = e["team"]["abbreviation"].lower()
            src = os.path.join(src_logo_dir, f"logo_{abbr}.png")
            dst_name = f"logo_{tid}.png"
            if os.path.exists(src):
                shutil.copy(src, os.path.join(ASSETS, dst_name))
                logo_by_id[tid] = f"assets/{dst_name}"
shutil.copy(r"C:/3.Personal/huJrs/app/src/main/res/drawable-nodpi/ic_brand_logo.png", os.path.join(ASSETS, "logo.png"))

out = {"logo_by_id": logo_by_id, "cn_by_id": CN_BY_ESPN_ID}

# 2. Upcoming scoreboard 2026-12-31
def parse_board(dates):
    d = json_get(f"https://site.web.api.espn.com/apis/site/v2/sports/basketball/nba/scoreboard?dates={dates}&limit=50")
    games = []
    for e in d.get("events", []):
        comp = e["competitions"][0]
        st = comp.get("status", {}).get("type", {})
        home = next((t for t in comp["competitors"] if t["homeAway"] == "home"), {})
        away = next((t for t in comp["competitors"] if t["homeAway"] == "away"), {})
        games.append({
            "id": e["id"], "date_iso": e.get("date"), "state": st.get("state"),
            "short_detail": st.get("shortDetail"), "status": st.get("description"),
            "home_id": str(home["team"]["id"]), "away_id": str(away["team"]["id"]),
            "home_score": home.get("score", "0"), "away_score": away.get("score", "0"),
            "status_note": st.get("detail", ""),
        })
    return games

upcoming = parse_board("20261231")
finished = parse_board("20261230")
out["upcoming"] = upcoming
out["finished"] = finished
print("upcoming count:", len(upcoming), "finished count:", len(finished))

# pick a finished game with decent score & fetch summary for winprobability and last plays
pick = None
for g in finished:
    if g["home_score"] and g["away_score"] and abs(int(g["home_score"]) - int(g["away_score"])) <= 8:
        pick = g
        break
if not pick and finished: pick = finished[0]
if pick:
    sraw = curl_raw(f"https://site.web.api.espn.com/apis/site/v2/sports/basketball/nba/summary?event={pick['id']}")
    s = json_get(f"https://site.web.api.espn.com/apis/site/v2/sports/basketball/nba/summary?event={pick['id']}")
    wp = s.get("winprobability") or []
    out["detail_game"] = pick
    out["detail_wp"] = [round(w.get("homeWinPercentage", 0.5)*100, 1) for w in wp if isinstance(w.get("homeWinPercentage"), (int, float))][-30:] or [52.0, 56.0, 61.0, 58.0, 64.0]
    plays = (s.get("plays") or [])[-8:]
    out["detail_plays"] = [
        {"text": p.get("text", ""), "clock": p.get("clock", {}).get("displayValue", ""), "period": p.get("period", {}).get("number", 4),
         "away_score": p.get("awayScore"), "home_score": p.get("homeScore")}
        for p in plays
    ]
    # standings/records for teams in detail
    box = s.get("boxscore", {}).get("teams", [])
    out["detail_notes"] = [t.get("statistics", [])[:4] for t in box] if box else []

# 3. Player real stats: Wembanyama via Spurs roster (team 24), SGA via OKC roster (team 25)
players = []
for team_id, want_names in [("24", ["Victor Wembanyama"]), ("25", ["Shai Gilgeous-Alexander"])]:
    rd = json_get(f"https://site.web.api.espn.com/apis/site/v2/sports/basketball/nba/teams/{team_id}/roster")
    flat = []
    def walk(o):
        if isinstance(o, dict):
            if "fullName" in o and "jersey" in o and "id" in o: flat.append(o)
            for v in o.values(): walk(v)
        elif isinstance(o, list):
            for x in o: walk(x)
    walk(rd)
    for a in flat:
        if a["fullName"] in want_names:
            pid = str(a["id"])
            hs = download_img((a.get("headshot") or {}).get("href") or f"https://a.espncdn.com/i/headshots/nba/players/full/{pid}.png", f"player_{pid}.png")
            st_raw = curl_raw(f"https://site.web.api.espn.com/apis/common/v3/sports/basketball/nba/athletes/{pid}/stats?seasontype=2")
            st = json_get(f"https://site.web.api.espn.com/apis/common/v3/sports/basketball/nba/athletes/{pid}/stats?seasontype=2")
            avg = {}
            season_lbl = "2026-27"
            cats = st.get("stats", {}).get("categories") or st.get("categories") or []
            if isinstance(cats, list):
                for cat in cats:
                    names = cat.get("names") or []
                    vals = cat.get("totals") or cat.get("values") or []
                    if isinstance(vals, list) and vals and isinstance(vals[0], list):
                        vals = vals[0]
                    for n, v in zip(names, vals):
                        avg[n] = str(v)
                    # check labels vs names
                    labels = cat.get("labels") or []
                    for l, v in zip(labels, vals):
                        avg.setdefault(l, str(v))
            # print keys if avg empty
            if not avg:
                print("stats structure keys:", list(st.keys()), str(st)[:400])
            players.append({
                "id": pid, "name_en": a["fullName"], "jersey": str(a.get("jersey", "")),
                "pos": (a.get("position") or {}).get("abbreviation", "F"),
                "team_id": team_id, "headshot": f"assets/{hs}" if hs else None,
                "avg_raw": avg,
            })
out["players"] = players
for p in players:
    print("player:", p["name_en"], p["jersey"], p["headshot"], "avg keys sample:", list(p["avg_raw"].items())[:12])

# 4. Hupu hot threads from bbs home HTML
h = curl_raw("https://bbs.hupu.com/", ua="Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/131.0.0.0 Safari/537.36", referer="https://bbs.hupu.com/")
idx = h.find("window.$$data")
threads = []
if idx >= 0:
    eq = h.find("=", idx)
    start = h.find("{", eq)
    # balanced braces
    depth = 0; in_s = False; esc = False; end = None
    for i in range(start, len(h)):
        c = h[i]
        if esc: esc = False; continue
        if c == "\\" and in_s: esc = True; continue
        if c == '"': in_s = not in_s; continue
        if not in_s:
            if c == "{": depth += 1
            elif c == "}":
                depth -= 1
                if depth == 0: end = i + 1; break
    if end:
        try:
            dd = json.loads(h[start:end])
            def find_threads(o):
                if isinstance(o, list):
                    if len(o) >= 5 and isinstance(o[0], dict) and ("title" in o[0]) and ("tid" in o[0] or "id" in o[0]):
                        for it in o:
                            threads.append(it)
                        return True
                    for v in o:
                        if find_threads(v): return True
                elif isinstance(o, dict):
                    for v in o.values():
                        if find_threads(v): return True
                return False
            find_threads(dd)
        except Exception as e:
            print("dollar parse err:", e)
clean_threads = []
for t in threads[:40]:
    title = re.sub(r"<[^>]+>", "", str(t.get("title") or "")).strip()
    tid = str(t.get("tid") or t.get("id") or "")
    if not title or not tid or tid in [x["tid"] for x in clean_threads]: continue
    def gi(*keys):
        for k in keys:
            v = t.get(k)
            try:
                if v is not None and str(v) != "" and str(v) != "None": return int(float(str(v)))
            except Exception: pass
        return 0
    pic = t.get("picture") or t.get("img") or ""
    clean_threads.append({
        "tid": tid, "title": title,
        "lights": gi("recNum", "lights", "lightNum"),
        "replies": gi("replyNum", "replies", "reply", "replyCount"),
        "author": re.sub(r"<[^>]+>", "", str(t.get("author") or t.get("nickname") or t.get("authorName") or "JR"))[:10],
        "board": re.sub(r"<[^>]+>", "", str(t.get("fidName") or t.get("boardName") or t.get("topicName") or "步行街")),
        "thumb": str(pic) if str(pic).startswith("http") else "",
    })
out["hupu_threads"] = clean_threads[:12]
print("hupu threads got:", len(clean_threads))
for t in out["hupu_threads"][:5]:
    print("  thread:", t["title"][:28], t["lights"], t["replies"], t["board"])

# 5. ESPN NBA news (for trade/rumor style cards or news cards)
nraw = curl_raw("https://site.web.api.espn.com/apis/site/v2/sports/basketball/nba/news?limit=12")
try:
    nd = json.loads(nraw)
    news = []
    for a in (nd.get("articles") or [])[:10]:
        imgs = a.get("images") or []
        img = download_img(imgs[0].get("url") if imgs else None, f"news_{a.get('id', len(news))}.png") if imgs else None
        news.append({"headline": a.get("headline", ""), "desc": a.get("description", ""), "published": a.get("published", ""), "img": f"assets/{img}" if img else None})
    out["espn_news"] = news
    print("news got:", len(news), news[0]["headline"][:50] if news else None)
except Exception as e:
    print("news err:", e, nraw[:120])
    out["espn_news"] = []

json.dump(out, open(os.path.join(ROOT, "data.json"), "w", encoding="utf-8"), ensure_ascii=False, indent=1)
print("DATA SAVED")
