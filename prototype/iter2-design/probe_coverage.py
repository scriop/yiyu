import subprocess, re, json, unicodedata, time
from concurrent.futures import ThreadPoolExecutor

UA_DESK = 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36'
UA_MOB = 'Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36'

def fetch(url, ua):
    r = subprocess.run(['curl', '-sL', '-m', '15', '-H', f'User-Agent: {ua}', '-H', 'Referer: https://nba.hupu.com/', url], capture_output=True)
    return r.stdout.decode('utf-8', errors='replace')

def en_key(s):
    s = unicodedata.normalize('NFD', s or '')
    out = []
    for ch in s:
        if unicodedata.category(ch) == 'Mn':
            continue
        if ch.isalnum():
            out.append(ch.lower())
    return ''.join(out)

RE_LINE = re.compile(r'^#\s*(\d{4})\s*-\s*(\d{2,4})\s*赛季\s+([\d.]+)\s*(亿|万)?美元')
CUR_YEAR = 2027

def hupu_cur_salary(html):
    m = re.search(r'<script id="__NEXT_DATA__"[^>]*>(.*?)</script>', html, re.S)
    if not m:
        return None, 'no_next_data'
    try:
        root = json.loads(m.group(1))
    except Exception:
        return None, 'bad_json'
    p = (root.get('props', {}).get('pageProps', {}) or {}).get('headerInfo', {}).get('player', {}) or {}
    details = p.get('contractDetails') or ''
    sal = p.get('salary')
    try:
        fallback = int(float(str(sal))) if sal is not None else 0
    except Exception:
        fallback = 0
    by_year = {}
    for raw in str(details).splitlines():
        line = raw.strip()
        if not line.startswith('#'):
            continue
        mm = RE_LINE.search(line)
        if not mm:
            continue
        y = int(mm.group(1)) + 1
        amt = float(mm.group(3))
        unit = mm.group(4)
        s = round(amt * 1e8 if unit == '亿' else amt * 1e4)
        if s > 0:
            by_year[y] = s
    if not by_year and fallback > 0:
        by_year[CUR_YEAR] = fallback
    return by_year.get(CUR_YEAR), ('ok' if by_year else 'empty_details')

for team_slug, key in [('celtics', 'BOS'), ('lakers', 'LAL')]:
    html = fetch(f'https://nba.hupu.com/players/{team_slug}', UA_DESK)
    links = {}
    # parse rows via simple regex for <td ...><p>(...)</p></td>
    for row in re.findall(r'<tr[^>]*>.*?</tr>', html, re.S):
        ma = re.search(r'<a[^>]*href="([^"]*/players/[^"]*-(\d+)\.html)"[^>]*>([^<]+)</a>', row)
        if not ma:
            continue
        ptxt = re.search(r'<p>(.*?)</p>', row, re.S)
        en_txt = re.sub(r'<[^>]+>', '', ptxt.group(1)).strip().strip('()').strip() if ptxt else ''
        k = en_key(en_txt) if en_txt else en_key(ma.group(1).split('/')[-1].rsplit('-', 1)[0])
        links.setdefault(k, ma.group(2))
    roster = json.load(open(f'prototype/iter2-design/assets/roster_{key}.json', encoding='utf-8'))['athletes']
    matched = 0
    tasks = []
    for a in roster:
        aid = str(a['id'])
        en = a.get('displayName') or ''
        espn_sal = 0
        for c in a.get('contracts', []):
            if c.get('season', {}).get('year') == CUR_YEAR and (c.get('salary') or 0) > 0:
                espn_sal = int(c['salary'])
                break
        gdc = links.get(en_key(en))
        if gdc:
            matched += 1
        tasks.append((aid, en, espn_sal, gdc))

    def one(t):
        aid, en, espn_s, gdc = t
        if not gdc:
            return (aid, en, espn_s, 0, 'no_gdc')
        html_p = fetch(f'https://games.mobileapi.hupu.com/1/8.2.10/nba/playerPage?player_id={gdc}&night=0&entrance=1', UA_MOB)
        hs, st = hupu_cur_salary(html_p)
        return (aid, en, espn_s, hs or 0, st)

    with ThreadPoolExecutor(max_workers=4) as ex:
        results = list(ex.map(one, tasks))

    espn_have = sum(1 for r in results if r[2] > 0)
    after_hupu = sum(1 for r in results if max(r[2], r[3]) > 0)
    espn_sum = sum(r[2] for r in results)
    merged_sum = sum(max(r[2], r[3]) for r in results)
    print(f'=== {key} roster={len(results)} hupuLinkMatched={matched} | ESPN有薪资={espn_have} -> +虎扑后={after_hupu} | ESPN总额=${espn_sum/1e6:.2f}M -> 合并=${merged_sum/1e6:.2f}M')
    for r in results:
        if r[2] <= 0 or r[3] <= 0:
            print('   miss-check:', r[1], 'espn=', r[2], 'hupu=', r[3], 'status=', r[4])
