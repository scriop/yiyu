import subprocess, json, datetime, time
from zoneinfo import ZoneInfo

A = 'prototype/iter2-design/assets'

def curl_json(url, path, timeout=30):
    r = subprocess.run(['curl', '-s', '-m', str(timeout), '-H', 'User-Agent: okhttp/4.12.0', url, '-o', path])
    if r.returncode != 0:
        print('curl fail', r.returncode, url)
        return None
    try:
        return json.load(open(path, encoding='utf-8'))
    except Exception as e:
        print('json fail', path, e)
        return None

sch = curl_json('https://site.web.api.espn.com/apis/site/v2/sports/basketball/nba/teams/2/schedule', f'{A}/bos_schedule.json', 30)
st = curl_json('https://site.web.api.espn.com/apis/v2/sports/basketball/nba/standings?level=3', f'{A}/standings.json', 20)
print('sch loaded:', sch is not None, 'st loaded:', st is not None)
bj = ZoneInfo('Asia/Shanghai')
now_ms = int(time.time() * 1000)
print('now BJ:', datetime.datetime.fromtimestamp(now_ms / 1000, tz=bj).strftime('%Y-%m-%d %H:%M'))

abbr_cn = {'ATL': '老鹰', 'BOS': '凯尔特人', 'BKN': '篮网', 'CHA': '黄蜂', 'CHI': '公牛', 'CLE': '骑士', 'DAL': '独行侠', 'DEN': '掘金', 'DET': '活塞', 'GS': '勇士', 'GSW': '勇士', 'HOU': '火箭', 'IND': '步行者', 'LAC': '快船', 'LAL': '湖人', 'MEM': '灰熊', 'MIA': '热火', 'MIL': '雄鹿', 'MIN': '森林狼', 'NO': '鹈鹕', 'NOP': '鹈鹕', 'NY': '尼克斯', 'NYK': '尼克斯', 'OKC': '雷霆', 'ORL': '魔术', 'PHI': '76人', 'PHX': '太阳', 'POR': '开拓者', 'SA': '马刺', 'SAS': '马刺', 'SAC': '国王', 'TOR': '猛龙', 'UTA': '爵士', 'UTAH': '爵士', 'WSH': '奇才', 'WAS': '奇才'}

smap = {}
def add_entries(entries):
    for e in entries:
        tid = str(e['team']['id'])
        st_dict = {s['name']: s.get('value') for s in e.get('stats', [])}
        w = int(st_dict.get('wins') or 0)
        l = int(st_dict.get('losses') or 0)
        smap[tid] = (w, l, w / (w + l) if w + l > 0 else 0.5)

if st:
    for grp in st.get('children', []):
        if grp.get('standings', {}).get('entries'):
            add_entries(grp['standings']['entries'])
        for ch in grp.get('children', []):
            if ch.get('standings', {}).get('entries'):
                add_entries(ch['standings']['entries'])

events = []
if sch:
    for ev in sch.get('events', []):
        dt = datetime.datetime.fromisoformat(ev['date'].replace('Z', '+00:00')).astimezone(bj)
        c = ev['competitions'][0]
        home = next(x for x in c['competitors'] if x.get('homeAway') == 'home')
        away = next(x for x in c['competitors'] if x.get('homeAway') == 'away')
        st_type = ev.get('status', {}).get('type', {})
        events.append({
            'ts': int(dt.timestamp() * 1000), 'bj': dt.strftime('%m月%d日 %H:%M'),
            'completed': st_type.get('completed', False),
            'homeId': str(home['team']['id']), 'awayId': str(away['team']['id']),
            'homeAbbr': home['team'].get('abbreviation'), 'awayAbbr': away['team'].get('abbreviation'),
        })

print('bos events parsed:', len(events), 'smap size:', len(smap))

def cn_by_abbr(ab):
    return abbr_cn.get(ab, ab)

upcoming = [e for e in events if not e['completed'] and e['ts'] >= now_ms - 3600_000][:10]
game_details = []
pcts = []
prev_day = None
back2backs = []
for i, e in enumerate(upcoming):
    is_home = e['homeId'] == '2'
    opp_id = e['awayId'] if is_home else e['homeId']
    opp_ab = e['awayAbbr'] if is_home else e['homeAbbr']
    pct = smap.get(opp_id, (0, 0, 0.5))[2]
    pcts.append(pct)
    dt_bj = datetime.datetime.fromtimestamp(e['ts'] / 1000, tz=bj)
    game_details.append({
        'day': f'{dt_bj.month}月{dt_bj.day}日', 'time': dt_bj.strftime('%H:%M'),
        'mmdd': dt_bj.strftime('%m-%d'), 'isHome': is_home, 'opp': cn_by_abbr(opp_ab),
        'oppAb': opp_ab, 'oppId': opp_id,
    })
    if prev_day is not None and (dt_bj.date() - prev_day).days == 1:
        back2backs.append((i - 1, i))
    prev_day = dt_bj.date()

print('next10:', len(upcoming), 'avgPct:', round(sum(pcts) / len(pcts) * 100, 1) if pcts else None,
      'home:', sum(1 for g in game_details if g['isHome']), 'away:', sum(1 for g in game_details if not g['isHome']), 'b2b:', len(back2backs))

sb2 = curl_json('https://site.web.api.espn.com/apis/site/v2/sports/basketball/nba/scoreboard?dates=20270102&limit=50', f'{A}/scoreboard_0102.json', 20)
fav_pick = []
if sb2:
    for ev in sb2.get('events', []):
        c = ev['competitions'][0]
        home = next(x for x in c['competitors'] if x.get('homeAway') == 'home')
        away = next(x for x in c['competitors'] if x.get('homeAway') == 'away')
        dt = datetime.datetime.fromisoformat(ev['date'].replace('Z', '+00:00')).astimezone(bj)
        hab, aab = home['team'].get('abbreviation'), away['team'].get('abbreviation')
        print('0102:', aab, '@', hab, dt.strftime('%m月%d日 %H:%M'))
        fav_pick.append({
            'homeAb': hab, 'awayAb': aab, 'homeName': cn_by_abbr(hab), 'awayName': cn_by_abbr(aab),
            'dayLabel': f'{dt.month}月{dt.day}日', 'timeStr': dt.strftime('%H:%M'),
        })

# prefer two games involving followed teams (Celtics / Lakers / Knicks)
fav_final = []
for g in fav_pick:
    names = g['homeName'] + g['awayName']
    if ('凯尔特人' in names or '湖人' in names) and len(fav_final) < 2:
        fav_final.append(g)
if len(fav_final) < 2:
    fav_final = fav_pick[:2]
print('fav final:', [(g['awayName'], g['homeName'], g['dayLabel'], g['timeStr']) for g in fav_final])

b2b_pairs = []
for (i, j) in back2backs:
    a, b = game_details[i], game_details[j]
    b2b_pairs.append({
        'l1': f"{a['day']} {'主场' if a['isHome'] else '客场'} vs {a['opp']}",
        'l2': f"{b['day']} {'主场' if b['isHome'] else '客场'} vs {b['opp']}",
    })

json.dump({
    'next10': game_details, 'avgPct': round(sum(pcts) / len(pcts) * 100, 1) if pcts else 50.0,
    'homeCount': sum(1 for g in game_details if g['isHome']), 'awayCount': sum(1 for g in game_details if not g['isHome']),
    'b2bCount': len(back2backs), 'b2bPairs': b2b_pairs, 'favPick': fav_final,
}, open('prototype/iter2-design/schedule_stats.json', 'w'), ensure_ascii=False)

d = json.load(open(f'{A}/summary_401810314.json', encoding='utf-8'))
comp = d['header']['competitions'][0]
out = {}
for c in comp['competitors']:
    key = 'home' if c['homeAway'] == 'home' else 'away'
    out[key] = {
        'abbr': c['team']['abbreviation'], 'name': c['team']['displayName'],
        'score': c['score'], 'lines': [str(l.get('value', l.get('displayValue', '0'))) for l in c.get('linescores', [])],
        'record': (c.get('records') or [{}])[0].get('summary', ''),
        'logo': c['team'].get('logo', ''),
    }
out['date'] = comp.get('date')
dt_g = datetime.datetime.fromisoformat(comp['date'].replace('Z', '+00:00')).astimezone(bj)
out['bjDate'] = f"{dt_g.month}月{dt_g.day}日 {dt_g.strftime('%H:%M')}"
out['bjDateShort'] = f"{dt_g.month}月{dt_g.day}日"
ld = d.get('leaders', [])
pts_ld = []
for l in ld:
    if l.get('name') == 'points':
        tid = str(l.get('team', {}).get('id'))
        for ent in l.get('leaders', [])[:1]:
            ath = ent.get('athlete', {})
            pts_ld.append({'teamId': tid, 'name': ath.get('displayName'), 'id': str(ath.get('id')), 'val': ent.get('displayValue')})
out['ptsLeaders'] = pts_ld
print('match meta:', out['away']['score'], out['home']['score'], out['away']['lines'], out['home']['lines'], out['bjDate'], pts_ld)
json.dump(out, open('prototype/iter2-design/match_meta.json', 'w'), ensure_ascii=False)
