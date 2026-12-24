(() => {
  const $ = (s, root = document) => root.querySelector(s);
  const $$ = (s, root = document) => Array.from(root.querySelectorAll(s));
  const icon = (name, cls = '') => `<svg class="${cls}" viewBox="0 0 24 24"><use href="#i-${name}"/></svg>`;
  const app = $('#app');
  const host = $('#screen-host');
  const tabbarLayer = $('#tabbar-layer');
  const sheetLayer = $('#sheet-layer');

  const state = {
    theme: 'light',
    accent: '#f04444',
    accentRgb: '240, 68, 68',
    blur: 26,
    alpha: 58,
    motion: true,
    loggedIn: true,
    currentRoot: 'home',
    homeChannel: 0,
    zoneSearch: '',
    matchDate: 2,
    matchSport: 'all',
    matchSeg: 'winprob',
    wpIndex: 0,
    pollChoice: null,
    pollVoted: false,
    subStack: []
  };
  const rootScreens = {};
  const rootScroll = {};
  let uid = 100;

  function hexToRgb(hex) {
    const n = parseInt(hex.slice(1), 16);
    return `${(n >> 16) & 255}, ${(n >> 8) & 255}, ${n & 255}`;
  }

  function applyAppearance() {
    app.classList.toggle('dark', state.theme === 'dark');
    app.classList.toggle('no-motion', !state.motion);
    document.documentElement.style.setProperty('--accent', state.accent);
    document.documentElement.style.setProperty('--accent-rgb', state.accentRgb);
    app.style.setProperty('--blur-amt', state.blur + 'px');
    const base = state.alpha / 100;
    if (state.theme === 'light') {
      app.style.setProperty('--l1-bg', `rgba(255, 255, 255, ${base})`);
      app.style.setProperty('--l2-bg', `rgba(250, 251, 255, ${Math.max(0.2, base - 0.16)})`);
      app.style.setProperty('--l3-bg', `rgba(255, 255, 255, ${Math.min(0.92, base + 0.14)})`);
      document.documentElement.style.setProperty('--orb-op', '0.62');
    } else {
      app.style.setProperty('--l1-bg', `rgba(28, 32, 46, ${Math.min(0.88, base + 0.06)})`);
      app.style.setProperty('--l2-bg', `rgba(38, 43, 62, ${Math.max(0.22, base - 0.14)})`);
      app.style.setProperty('--l3-bg', `rgba(54, 60, 82, ${Math.min(0.9, base + 0.14)})`);
    }
    $$('#panel-theme-seg button').forEach(b => b.classList.toggle('active', b.dataset.theme === state.theme));
    $$('#accent-swatches .swatch').forEach(s => s.classList.toggle('active', s.dataset.color === state.accent));
    $('#glass-blur').value = state.blur;
    $('#blur-label').textContent = state.blur + 'px';
    $('#glass-alpha').value = Math.round(base * 100);
    $('#alpha-label').textContent = state.alpha < 50 ? '极透' : state.alpha > 70 ? '柔润' : '标准';
    $('#toggle-motion').classList.toggle('on', state.motion);
    $('#toggle-login').classList.toggle('on', state.loggedIn);
  }

  // ---------- Local SVG artwork (zero network dependency) ----------
  function artSvg(kind = 'court', ratio = '300 190') {
    const id = 'g' + (++uid);
    if (kind === 'court') {
      return `<svg viewBox="0 0 300 190" preserveAspectRatio="xMidYMid slice">
        <defs><linearGradient id="${id}" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#ff8a4c"/><stop offset=".55" stop-color="#e8462e"/><stop offset="1" stop-color="#5b1f7a"/></linearGradient></defs>
        <rect width="300" height="190" fill="url(#${id})"/>
        <circle cx="225" cy="42" r="90" fill="#fff" opacity=".1"/>
        <g fill="none" stroke="rgba(255,255,255,.55)" stroke-width="2.5">
          <path d="M0 150 Q150 70 300 145"/><circle cx="92" cy="128" r="46"/><path d="M250 0 L190 190M275 0 L215 190" opacity=".4"/>
        </g>
        <circle cx="92" cy="128" r="18" fill="none" stroke="#fff" stroke-width="4"/>
        <text x="18" y="34" fill="rgba(255,255,255,.85)" font-size="13" font-weight="700" font-family="sans-serif" letter-spacing="2">LAKERS NATION</text>
      </svg>`;
    }
    if (kind === 'pitch') {
      return `<svg viewBox="0 0 300 190" preserveAspectRatio="xMidYMid slice">
        <defs><linearGradient id="${id}" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#0c3b6e"/><stop offset=".5" stop-color="#0e8a6d"/><stop offset="1" stop-color="#083a34"/></linearGradient></defs>
        <rect width="300" height="190" fill="url(#${id})"/>
        <g stroke="rgba(255,255,255,.35)" stroke-width="2" fill="none">
          <rect x="28" y="24" width="244" height="142" rx="4"/><line x1="150" y1="24" x2="150" y2="166"/><circle cx="150" cy="95" r="34"/>
          <rect x="28" y="55" width="46" height="80"/><rect x="226" y="55" width="46" height="80"/>
        </g>
        <circle cx="206" cy="118" r="11" fill="#fff" opacity=".92"/>
      </svg>`;
    }
    if (kind === 'esports') {
      return `<svg viewBox="0 0 300 190" preserveAspectRatio="xMidYMid slice">
        <defs><linearGradient id="${id}" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#16113a"/><stop offset=".6" stop-color="#3d1d78"/><stop offset="1" stop-color="#0b6e99"/></linearGradient></defs>
        <rect width="300" height="190" fill="url(#${id})"/>
        <g fill="none" stroke="#5ee7ff" opacity=".55"><circle cx="155" cy="95" r="62" stroke-width="1.5"/><circle cx="155" cy="95" r="40" stroke-dasharray="6 6" stroke-width="2"/><path d="M155 12v166M30 95h250" opacity=".35"/></g>
        <path d="M110 118 L138 64 L156 98 L174 58 L202 118 Z" fill="none" stroke="#c48bff" stroke-width="5" stroke-linejoin="round"/>
        <circle cx="155" cy="95" r="6" fill="#5ee7ff"/>
      </svg>`;
    }
    if (kind === 'street') {
      return `<svg viewBox="0 0 300 190" preserveAspectRatio="xMidYMid slice">
        <defs><linearGradient id="${id}" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#ffcf6b"/><stop offset=".45" stop-color="#ff7e5f"/><stop offset="1" stop-color="#7638a8"/></linearGradient></defs>
        <rect width="300" height="190" fill="url(#${id})"/>
        <circle cx="218" cy="72" r="38" fill="#fff3c4" opacity=".9"/>
        <path d="M0 140 L55 98 L110 128 L168 86 L235 132 L300 96 V190 H0 Z" fill="rgba(60,20,80,.42)"/>
        <path d="M0 162 Q95 130 180 156 T300 145 V190 H0 Z" fill="rgba(40,12,62,.55)"/>
      </svg>`;
    }
    if (kind === 'tech') {
      return `<svg viewBox="0 0 300 190" preserveAspectRatio="xMidYMid slice">
        <defs><linearGradient id="${id}" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#1b263b"/><stop offset="1" stop-color="#3a506b"/></linearGradient></defs>
        <rect width="300" height="190" fill="url(#${id})"/>
        <rect x="78" y="34" width="144" height="90" rx="10" fill="#0f172a" stroke="#5eead4" stroke-width="2"/>
        <rect x="94" y="48" width="66" height="44" rx="6" fill="none" stroke="#38bdf8" stroke-width="2"/>
        <g stroke="#94a3b8" stroke-width="3" stroke-linecap="round"><line x1="170" y1="54" x2="206" y2="54"/><line x1="170" y1="66" x2="200" y2="66"/><line x1="170" y1="78" x2="204" y2="78"/></g>
        <rect x="60" y="130" width="180" height="10" rx="5" fill="#94a3b8"/>
      </svg>`;
    }
    return `<svg viewBox="0 0 300 190" preserveAspectRatio="xMidYMid slice">
      <defs><linearGradient id="${id}" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#ff7b54"/><stop offset="1" stop-color="#c9184a"/></linearGradient></defs>
      <rect width="300" height="190" fill="url(#${id})"/>
      <circle cx="90" cy="108" r="46" fill="none" stroke="rgba(255,255,255,.7)" stroke-width="3"/>
      <path d="M44 108h92M90 62v92M57 75q33 33 0 66M123 75q-33 33 0 66" fill="none" stroke="rgba(255,255,255,.55)" stroke-width="2"/>
    </svg>`;
  }

  const threadData = [
    {
      id: 't1', board: '湖人专区', author: '紫金助教团', tags: [['hot', '热议']], art: 'court', cover: 'single',
      title: '【赛后】老詹这记追身大帽直接点燃主场！第四节防守强度真不一样',
      excerpt: '第三节末段那一波 12:0 的反击太关键了，全队退防速度和护筐轮转完全上了一个档次，今天替补席的贡献也不能忽视……',
      replies: 2841, lights: 12600
    },
    {
      id: 't2', board: '篮球讨论', author: '战术板老张', tags: [['essence', '精华']], art: 'hoop', cover: 'triple',
      title: '理性讨论：这赛季目前最流畅的团队篮球，无球掩护和二次传导太舒服了',
      excerpt: '把最近十场的进攻回合拉出来看， average possession 的传球次数明显上去了，不再是简单的一五号位挡拆硬解……',
      replies: 932, lights: 3412
    },
    {
      id: 't3', board: '步行街', author: '球场晚风', tags: [], art: 'street', cover: 'single',
      title: '踢完球回家路上随手拍到的晚霞，踢球的人才懂这一刻有多舒服',
      excerpt: '周末约了场七人制，踢满全场进了一个世界波，洗完澡出来看到天边的云，一周的班味瞬间没了。',
      replies: 864, lights: 5120
    },
    {
      id: 't4', board: 'NBA 讨论区', author: '冠军预测员', tags: [['hot', '投票']], art: 'hoop', cover: 'none',
      title: '【投票】如果季后赛明天开打，你最看好哪支球队笑到最后？',
      excerpt: '只看当前阵容健康度和轮换深度，不考虑情怀加成，大家理性投票、楼下摆数据说话。',
      replies: 1520, lights: 980, poll: true
    },
    {
      id: 't5', board: '英雄联盟', author: '峡谷显微镜', tags: [['sport', '电竞']], art: 'esports', cover: 'single',
      title: '半决赛复盘：第三局 BP 先手出打野到底亏不亏？下路优先级被严重低估了',
      excerpt: '看完三局完整 BP，红色方在第二手 Ban 人上的博弈其实早有伏笔，逐帧拆解一下教练组的选择……',
      replies: 1954, lights: 4200
    },
    {
      id: 't6', board: '数码硬件', author: '装机老中医', tags: [], art: 'tech', cover: 'none',
      title: '预算八千想兼顾 3A 游戏和视频剪辑，这套配置单还有哪些坑？',
      excerpt: '显卡和 CPU 都定好了，主要纠结主板供电和内存频率，电源需不需要直接留余量上 850W？求各位大佬指点。',
      replies: 328, lights: 415
    }
  ];

  const boardData = {
    favs: [
      { name: '湖人专区', abbr: '湖', c1: '#f5a623', c2: '#5b2c90' },
      { name: '步行街', abbr: '街', c1: '#ff6a5e', c2: '#d92d20' },
      { name: '英雄联盟', abbr: '英', c1: '#0aa1dd', c2: '#16437a' },
      { name: '勇士专区', abbr: '勇', c1: '#2f7de1', c2: '#f5b942' }
    ],
    groups: [
      { title: '篮球', items: [
        { name: '湖人专区', desc: '今日新帖 4.2万 · 124.6万人关注', abbr: '湖', c1: '#f5a623', c2: '#6a329f' },
        { name: '勇士专区', desc: '今日新帖 2.8万 · 98.3万人关注', abbr: '勇', c1: '#2f7de1', c2: '#f5b942' },
        { name: '凯尔特人专区', desc: '今日新帖 1.1万 · 41.2万人关注', abbr: '凯', c1: '#1f8a56', c2: '#0b4f2e' },
        { name: 'CBA 专区', desc: '今日新帖 1.9万 · 76.5万人关注', abbr: 'C', c1: '#e0483e', c2: '#8c1d18' }
      ]},
      { title: '足球', items: [
        { name: '国际足球', desc: '今日新帖 5.6万 · 210.4万人关注', abbr: '足', c1: '#17a974', c2: '#075e45' },
        { name: '英超专区', desc: '今日新帖 3.3万 · 156.8万人关注', abbr: '英', c1: '#5b2c90', c2: '#260e42' },
        { name: '皇马专区', desc: '今日新帖 2.1万 · 112.0万人关注', abbr: '皇', c1: '#d4a437', c2: '#7d5c0e' },
        { name: '曼联专区', desc: '今日新帖 2.6万 · 134.2万人关注', abbr: '曼', c1: '#e03131', c2: '#8c1414' }
      ]},
      { title: '电竞与兴趣', items: [
        { name: '英雄联盟', desc: '今日新帖 6.8万 · 320.5万人关注', abbr: 'LOL', c1: '#0aa1dd', c2: '#16437a' },
        { name: '王者荣耀', desc: '今日新帖 4.5万 · 256.1万人关注', abbr: '王', c1: '#d9a441', c2: '#8a5a10' },
        { name: 'CS2 专区', desc: '今日新帖 1.4万 · 68.9万人关注', abbr: 'CS', c1: '#ff9f1c', c2: '#b84a00' },
        { name: '数码硬件', desc: '今日新帖 1.2万 · 89.0万人关注', abbr: '数', c1: '#3a506b', c2: '#1b263b' },
        { name: '汽车', desc: '今日新帖 2.4万 · 118.3万人关注', abbr: '车', c1: '#4cc9f0', c2: '#1d4ed8' },
        { name: '影视娱乐', desc: '今日新帖 1.8万 · 94.6万人关注', abbr: '影', c1: '#b5179e', c2: '#560bad' }
      ]}
    ]
  };


  const matchGroups = [
    {
      sport: 'basket', league: 'NBA 常规赛 / 圣诞大战', badge: 'NBA · ESPN 胜率',
      matches: [
        { id: 'nba-gsw-dal', kind: 'nba-replay', home: '勇士', homeAbbr: 'GSW', hc: '#1D428A', homeColor2: '#FFC72C', away: '独行侠', awayAbbr: 'DAL', ac: '#00538C', status: 'live', stateText: '回放样本' },
        { id: 'nba-lal-phi-pre', kind: 'nba-pre', home: '湖人', homeAbbr: 'LAL', hc: '#552583', homeColor2: '#FDBB30', away: '76人', awayAbbr: 'PHI', ac: '#006BB6', status: 'up', stateText: '未开始' },
        { id: 'nba-bos-ny', kind: 'other', home: '凯尔特人', homeAbbr: 'BOS', hc: '#007A33', homeColor2: '#BA9653', away: '尼克斯', awayAbbr: 'NYK', ac: '#006BB6', hs: 112, as: 118, status: 'done', stateText: '已结束', time: '10:30' }
      ]
    },
    {
      sport: 'football', league: '英超 · 第 18 轮', badge: '英超',
      matches: [
        { id: 'epl-avl-lee-pre', kind: 'soccer-pre', home: '阿斯顿维拉', homeAbbr: 'AVL', hc: '#670E36', homeColor2: '#95B8D1', away: '利兹联', awayAbbr: 'LEE', ac: '#1D4ED8', status: 'up', stateText: '未开始' },
        { id: 'epl-ars-che', kind: 'other', home: '阿森纳', homeAbbr: 'ARS', hc: '#EF0107', away: '切尔西', awayAbbr: 'CHE', ac: '#034694', hs: 2, as: 1, status: 'done', stateText: '已结束', time: '03:00' }
      ]
    },
    {
      sport: 'esport', league: '英雄联盟 · LPL 春季赛', badge: 'LPL',
      matches: [
        { id: 'lpl-blg-tes', kind: 'other', home: 'BLG', homeAbbr: 'BLG', hc: '#EC2C6B', away: 'TES', awayAbbr: 'TES', ac: '#D4A437', hs: 2, as: 1, status: 'done', stateText: 'BO3 已结束', time: '19:00' }
      ]
    }
  ];

  function espnData() { return window.ESPN_DEMO_DATA; }

  function fmtClock(cl) {
    const s = String(cl);
    if (s.includes(':')) return s;
    const v = Math.max(0, Math.floor(parseFloat(s) || 0));
    return Math.floor(v / 60) + ':' + String(v % 60).padStart(2, '0');
  }

  function clockTextOf(g, pt) {
    if (pt[0] >= 47.99) return '比赛结束 · 回放终场';
    return `第${pt[4]}节 ${fmtClock(pt[5])}`;
  }

  function findMatch(id) {
    for (const g of matchGroups) for (const m of g.matches) if (m.id === id) return m;
    return matchGroups[0].matches[0];
  }

  function statusHtml(m) {
    if (m.status === 'live') return `<span class="live-badge"><span class="pulse-dot"></span>直播中</span><br/>${m.stateText.replace('第四节 ', '')}`;
    return `${m.stateText}<br/><span style="opacity:.75">${m.time}</span>`;
  }

  function scoreHtml(m, val) {
    if (val === null || val === undefined) return `<span class="mr-score muted">-</span>`;
    return `<span class="mr-score">${val}</span>`;
  }


  function feedCardHtml(t, idx = 0) {
    const hasImg = t.cover && t.cover !== 'none';
    const tag = t.tags && t.tags.length ? `<span class="feed-tag-inline ${t.tags[0][0]}">${t.tags[0][1]}</span>` : '';
    const fmtNum = n => n >= 10000 ? (n / 10000).toFixed(1).replace(/\.0$/, '') + 'w' : n;
    return `<article class="feed-card glass-l1 pressable" data-action="push" data-route="thread" data-id="${t.id}">
      <div class="fc-text ${hasImg ? 'with-img' : ''}">
        <h3 class="fc-title">${tag}${t.title}</h3>
        ${t.excerpt ? `<p class="fc-desc">${t.excerpt}</p>` : ''}
        <div class="fc-meta">
          <span class="meta-item meta-gold">${icon('light')}<b>${fmtNum(t.lights)}</b></span>
          <span class="meta-item">${icon('chat')}<b>${fmtNum(t.replies)}</b></span>
          <span class="meta-board">${t.board}</span>
        </div>
      </div>
      ${hasImg ? `<div class="fc-thumb">${artSvg(t.art)}</div>` : ''}
    </article>`;
  }

  function boardRowItemHtml(b) {
    return `<div class="inset-row" data-action="push" data-route="board" data-name="${b.name}">
      <div class="row-icon" style="background:linear-gradient(135deg,${b.c1},${b.c2});font-size:12px;font-weight:800">${b.abbr}</div>
      <div class="row-main"><div class="row-title">${b.name}</div><div class="row-sub">${b.desc}</div></div>
      <div class="row-right">${icon('chevron', 'chev')}</div>
    </div>`;
  }

  function boardRowsHtml(groups) {
    return groups.map(g => {
      const items = g.items.filter(b => !state.zoneSearch || b.name.toLowerCase().includes(state.zoneSearch.toLowerCase()));
      if (!items.length) return '';
      return `${g.title ? `<div class="group-caption">${g.title}</div>` : ''}<div class="inset-card glass-l1">${items.map(boardRowItemHtml).join('')}</div>`;
    }).join('') || `<div class="empty-tip">没有找到「${state.zoneSearch}」相关专区</div>`;
  }



  const MATCH_INTROS = {
    'nba-gsw-dal': 'NBA 常规赛 · 赛后全场回放样本',
    'nba-lal-phi-pre': 'NBA 圣诞大战',
    'nba-bos-ny': 'NBA 常规赛',
    'epl-avl-lee-pre': '英格兰足球超级联赛 · 第 18 轮',
    'epl-ars-che': '英格兰足球超级联赛 · 第 18 轮',
    'lpl-blg-tes': '英雄联盟职业联赛 · LPL 春季赛'
  };

  function matchWpInsetHtml(m, ED) {
    if (!ED) return '';
    if (m.kind === 'nba-replay') {
      const g = ED.replayGame, pt = g.points[state.wpIndex];
      const hp = Math.round(pt[1]), ap = 100 - hp;
      return `<div class="mc-wp">
        <div class="mc-wp-head"><span>实时胜率参考 · ESPN</span><span>赛中模型</span></div>
        <div class="mc-wp-vals"><span style="color:var(--accent)">${g.homeName} ${hp}%</span><span style="color:#0a84ff">${g.awayName} ${ap}%</span></div>
        <div class="mc-wp-bar"><div class="mc-wp-bar-h" style="width:${hp}%"></div></div>
      </div>`;
    }
    if (m.kind === 'nba-pre') {
      const pg = ED.preGameNba;
      return `<div class="mc-wp">
        <div class="mc-wp-head"><span>赛前胜率参考（去水隐含） · ESPN</span><span>未开赛</span></div>
        <div class="mc-wp-vals"><span style="color:var(--accent)">${pg.homeName} ${pg.homePct}%</span><span style="color:#0a84ff">${pg.awayName} ${pg.awayPct}%</span></div>
        <div class="mc-wp-bar"><div class="mc-wp-bar-h" style="width:${pg.homePct}%"></div></div>
      </div>`;
    }
    if (m.kind === 'soccer-pre') {
      const sp = ED.preGameSoccer;
      return `<div class="mc-wp">
        <div class="mc-wp-head"><span>赛前胜率参考（主/平/客） · ESPN</span><span>未开赛</span></div>
        <div class="mc-wp-three">
          <span style="color:var(--accent)">主 ${sp.homePct}%</span>
          <span style="color:var(--text-2)">平 ${sp.drawPct}%</span>
          <span style="color:#0a84ff">客 ${sp.awayPct}%</span>
        </div>
        <div class="wp-bar3" style="margin-top:0;height:5px"><div style="width:${sp.homePct}%;background:var(--accent)"></div><div style="width:${sp.drawPct}%;background:rgba(120,128,150,.35)"></div><div style="width:${sp.awayPct}%;background:#0a84ff"></div></div>
      </div>`;
    }
    return '';
  }

  function matchGroupsHtml() {
    const map = { all: null, basket: 'basket', football: 'football', esport: 'esport' };
    const key = map[state.matchSport];
    const groups = matchGroups.filter(g => !key || g.sport === key);
    const ED = espnData();
    return groups.map(g => `
      <div class="match-group-cap"><span>${g.league}</span><span>${g.matches.length} 场</span></div>
      ${g.matches.map(m => {
        let hs = m.hs, as = m.as, centerMain = '', statusLine = '', isLive = m.status === 'live';
        if (m.kind === 'nba-replay' && ED) {
          const g2 = ED.replayGame, pt = g2.points[state.wpIndex] || g2.points[0];
          hs = pt[3]; as = pt[2];
          centerMain = `${hs} : ${as}`;
          statusLine = pt[0] >= 47.99 ? '回放 · 已结束' : `第${pt[4]}节 ${fmtClock(pt[5])}`;
          isLive = pt[0] < 47.99;
        } else if (m.kind === 'nba-pre' && ED) {
          const t = ED.preGameNba.timeLabel.split(' ')[1];
          centerMain = t;
          statusLine = '未开始';
        } else if (m.kind === 'soccer-pre' && ED) {
          const t = ED.preGameSoccer.timeLabel.split(' ')[1];
          centerMain = t;
          statusLine = '未开始';
        } else if (hs !== null && hs !== undefined && as !== null && as !== undefined) {
          centerMain = `${hs} : ${as}`;
          const tm = m.time ? `${m.time} · ` : '';
          statusLine = `${tm}${m.stateText.replace(/^BO3\s*/, '')}`;
        } else {
          centerMain = m.time || '待定';
          statusLine = m.stateText;
        }
        const homeWin = hs !== null && hs !== undefined && as !== null && as !== undefined && hs > as;
        const awayWin = hs !== null && hs !== undefined && as !== null && as !== undefined && as > hs;

        return `<article class="match-card-hz glass-l1 pressable" data-action="push" data-route="matchDetail" data-id="${m.id}">
          <div class="mc-teams-row">
            <div class="mc-team left">
              <span class="mc-logo" style="background:linear-gradient(135deg,${m.hc},${m.homeColor2 || m.hc})">${m.homeAbbr.slice(0, 3)}</span>
              <span class="mc-name ${homeWin ? 'win' : ''}">${m.home}</span>
            </div>
            <div class="mc-center">
              <div class="mc-score ${m.status === 'up' ? 'pre' : ''}">${centerMain}</div>
              <div class="mc-status ${isLive ? 'live' : ''}">${isLive ? '<span class="mc-live-dot"></span>' : ''}${statusLine}</div>
            </div>
            <div class="mc-team right">
              <span class="mc-name ${awayWin ? 'win' : ''}">${m.away}</span>
              <span class="mc-logo" style="background:linear-gradient(135deg,${m.ac},${m.awayColor2 || m.ac})">${m.awayAbbr.slice(0, 3)}</span>
            </div>
          </div>
          <div class="mc-intro">${MATCH_INTROS[m.id] || g.league}</div>
          ${matchWpInsetHtml(m, ED)}
        </article>`;
      }).join('')}`).join('');
  }

  // ---------- Root Screens ----------
  function buildHome() {
    const channels = ['推荐', '热帖', '步行街', '篮球', '电竞', '数码'];
    const ordered = state.homeChannel === 1 ? [...threadData].sort((a, b) => b.lights - a.lights) : threadData;
    const filterMap = [null, null, '步行街', ['湖人专区', '篮球讨论', 'NBA 讨论区'], ['英雄联盟'], ['数码硬件']];
    const f = filterMap[state.homeChannel];
    const list = f ? ordered.filter(t => Array.isArray(f) ? f.includes(t.board) : t.board === f) : ordered;
    const feed = list.length ? list.map((t, i) => feedCardHtml(t, i)).join('') : `<div class="empty-tip">该频道演示列表为空，点击「推荐」查看全部</div>`;
    return `
      <div class="topbar-large" id="home-topbar">
        <div class="tb-title-block"><div class="tb-kicker">虎扑社区第三方客户端</div><div class="tb-title">首页</div></div>
        <div class="title-fade-pill glass-lens">首页</div>
        <div class="tb-actions">
          <button class="icon-circle glass-l2 pressable" data-action="push" data-route="search" aria-label="搜索">${icon('search')}</button>
          <button class="icon-circle glass-l2 pressable" data-action="compose" aria-label="发帖">${icon('plus')}</button>
        </div>
      </div>
      <div class="channel-strip glass-l2" style="position:absolute;top:124px">
        <div class="channel-scroll" id="channel-scroll">
          <div class="channel-lens glass-lens" id="channel-lens"></div>
          ${channels.map((c, i) => `<button class="channel-btn ${i === state.homeChannel ? 'active' : ''}" data-action="home-channel" data-idx="${i}">${c}</button>`).join('')}
        </div>
      </div>
      <div class="screen-scroll" style="padding-top:180px" data-scroll-owner>
        <div class="section-label"><span>为你推荐</span><span class="more" data-action="toast" data-msg="长按卡片可快速屏蔽关键词（规划中）">筛选 ${icon('sliders', '')}</span></div>
        ${feed}
      </div>`;
  }

  function buildZone() {
    return `
      <div class="topbar-large">
        <div class="tb-title-block"><div class="tb-kicker">找到同好</div><div class="tb-title">专区</div></div>
        <div class="title-fade-pill glass-lens">专区</div>
        <div class="tb-actions">
          <button class="icon-circle glass-l2 pressable" data-action="toast" data-msg="编辑我的专区：支持长按排序与移除">${icon('sliders')}</button>
          <button class="icon-circle glass-l2 pressable" data-action="compose" aria-label="发帖">${icon('plus')}</button>
        </div>
      </div>
      <div class="screen-scroll" data-scroll-owner>
        <div class="search-pill glass-l2">
          ${icon('search')}
          <input id="zone-search" data-input="zone-search" placeholder="搜索专区名称，如：湖人 / LPL" value="${state.zoneSearch}" />
        </div>
        <div class="group-caption">我的常用专区</div>
        <div class="fav-grid glass-l1">
          ${boardData.favs.map(b => `<div class="fav-item pressable" data-action="push" data-route="board" data-name="${b.name}"><div class="fav-ico" style="background:linear-gradient(135deg,${b.c1},${b.c2})">${b.abbr}</div><span>${b.name.replace('专区', '')}</span></div>`).join('')}
        </div>
        <div id="zone-groups">${boardRowsHtml(boardData.groups)}</div>
      </div>`;
  }

  function buildMatch() {
    const dates = [['周一', '12/21'], ['周二', '12/22'], ['今天', '12/23'], ['周四', '12/24'], ['周五', '12/25']];
    const sports = [['all', '全部'], ['basket', '篮球'], ['football', '足球'], ['esport', '电竞']];
    return `
      <div class="topbar-large">
        <div class="tb-title-block"><div class="tb-kicker">赛程 · 比分 · 技术统计</div><div class="tb-title">比赛</div></div>
        <div class="title-fade-pill glass-lens">比赛</div>
        <div class="tb-actions">
          <button class="icon-circle glass-l2 pressable" data-action="toast" data-msg="已是最新赛程（本地缓存 + 10 分钟 TTL）">${icon('refresh')}</button>
          <button class="icon-circle glass-l2 pressable" data-action="push" data-route="search" aria-label="搜索比赛">${icon('search')}</button>
        </div>
      </div>
      <div class="screen-scroll" data-scroll-owner>
        <div class="date-strip glass-l1">
          ${dates.map((d, i) => `<div class="date-cell pressable ${i === state.matchDate ? 'active' : ''}" data-action="match-date" data-idx="${i}"><div class="dow">${d[0]}</div><div class="dnum">${d[1].split('/')[1]}</div></div>`).join('')}
        </div>
        <div class="chip-scroll">
          ${sports.map(([k, label]) => `<button class="glass-chip pressable ${state.matchSport === k ? 'active' : ''}" data-action="match-sport" data-sport="${k}">${label}</button>`).join('')}
        </div>
        <div id="match-groups">${matchGroupsHtml()}</div>
      </div>`;
  }

  function buildMe() {
    const msgIcons = [
      { icon: 'chat', label: '回复我', bg: 'linear-gradient(135deg,#4facfe,#0061ff)', badge: 12, act: 'toast', msg: '消息中心：回复我的通知列表（复用通知接口）' },
      { icon: 'light', label: '点亮', bg: 'linear-gradient(135deg,#ffb340,#ff7b00)', badge: 5, act: 'toast', msg: '消息中心：点亮提醒（5 条未读）' },
      { icon: 'person', label: '关注', bg: 'linear-gradient(135deg,#34c759,#0e8a43)', badge: 0, act: 'toast', msg: '暂无新增关注提醒' },
      { icon: 'send', label: '私信', bg: 'linear-gradient(135deg,#bf5af2,#5e5ce6)', badge: 3, act: 'push', route: 'messages' }
    ];
    return `
      <div class="topbar-large">
        <div class="tb-title-block"><div class="tb-kicker">账号与个性化</div><div class="tb-title">我的</div></div>
        <div class="title-fade-pill glass-lens">我的</div>
        <div class="tb-actions">
          <button class="icon-circle glass-l2 pressable" data-action="push" data-route="appearance" aria-label="设置">${icon('sliders')}</button>
        </div>
      </div>
      <div class="screen-scroll" data-scroll-owner>
        ${state.loggedIn ? `
          <div class="profile-card glass-l1 pressable" data-action="push" data-route="user">
            <div class="profile-avatar" style="background:linear-gradient(135deg,${state.accent},#6a5cff)">JRs</div>
            <div style="flex:1">
              <div class="profile-name">篮球不说谎</div>
              <div class="profile-sub">声望 2,480 · 注册 3,102 天</div>
              <span class="badge-pill">虎扑资深 JRs</span>
            </div>
            <div class="row-right">${icon('chevron', 'chev')}</div>
          </div>` : `
          <div class="profile-card glass-l1 pressable" data-action="login-sheet">
            <div class="profile-avatar" style="background:linear-gradient(135deg,#9aa5b8,#5c667a)">游</div>
            <div style="flex:1">
              <div class="profile-name">登录虎扑账号</div>
              <div class="profile-sub">使用官方网页登录，Cookie 仅保存在本机</div>
            </div>
            <div class="row-right">登录</div>
          </div>`}
        <div class="msg-grid glass-l1">
          ${msgIcons.map(m => `<div class="msg-cell pressable" data-action="${m.act}" ${m.route ? `data-route="${m.route}"` : ''} ${m.msg ? `data-msg="${m.msg}"` : ''}>
            <div class="msg-ico" style="background:${m.bg}">${icon(m.icon)}${m.badge ? `<span class="msg-badge">${m.badge}</span>` : ''}</div>
            <span>${m.label}</span>
          </div>`).join('')}
        </div>
        <div class="group-caption">我的社区</div>
        <div class="inset-card glass-l1">
          <div class="inset-row" data-action="push" data-route="user"><div class="row-icon" style="background:linear-gradient(135deg,#ff7b54,#d92d20)">${icon('edit')}</div><div class="row-main"><div class="row-title">我的发帖与回帖</div></div><div class="row-right">128${icon('chevron', 'chev')}</div></div>
          <div class="inset-row" data-action="toast" data-msg="我的收藏列表：复用收藏接口"><div class="row-icon" style="background:linear-gradient(135deg,#ffd60a,#ff9f0a)">${icon('star')}</div><div class="row-main"><div class="row-title">我的收藏</div></div><div class="row-right">${icon('chevron', 'chev')}</div></div>
          <div class="inset-row" data-action="toast" data-msg="浏览历史：本地 Room 数据库记录最近 500 条"><div class="row-icon" style="background:linear-gradient(135deg,#5e5ce6,#3634a3)">${icon('clock')}</div><div class="row-main"><div class="row-title">浏览历史</div></div><div class="row-right">已存本地${icon('chevron', 'chev')}</div></div>
        </div>
        <div class="group-caption">个性化与工具</div>
        <div class="inset-card glass-l1">
          <div class="inset-row" data-action="push" data-route="appearance"><div class="row-icon" style="background:linear-gradient(135deg,#64d2ff,#0a84ff)">${icon('sparkles')}</div><div class="row-main"><div class="row-title">外观与液态玻璃</div><div class="row-sub">深浅色、主题色、玻璃通透度与折射</div></div><div class="row-right">${state.theme === 'dark' ? '深色' : '浅色'}${icon('chevron', 'chev')}</div></div>
          <div class="inset-row" data-action="toast" data-msg="关键词过滤与黑名单设置（纯文本规则列表）"><div class="row-icon" style="background:linear-gradient(135deg,#ff6482,#ff375f)">${icon('shield')}</div><div class="row-main"><div class="row-title">信息流过滤</div><div class="row-sub">已屏蔽 6 个关键词 · 3 个用户</div></div><div class="row-right">${icon('chevron', 'chev')}</div></div>
          <div class="inset-row" data-action="toast" data-msg="局域网同步：与另一台设备互传过滤词、收藏专区和偏好"><div class="row-icon" style="background:linear-gradient(135deg,#30d158,#0f8a3e)">${icon('sync')}</div><div class="row-main"><div class="row-title">局域网数据同步</div></div><div class="row-right">${icon('chevron', 'chev')}</div></div>
          <div class="inset-row" data-action="about-sheet"><div class="row-icon" style="background:linear-gradient(135deg,#8e8e93,#48484a)">${icon('info')}</div><div class="row-main"><div class="row-title">关于虎JRs</div><div class="row-sub">非官方第三方客户端 · GPL-3.0 开源</div></div><div class="row-right">v0.1.0${icon('chevron', 'chev')}</div></div>
        </div>
      </div>`;
  }

  // ---------- Sub Screens ----------
  const repliesSeed = [
    { user: '洛城灯光', c1: '#f5a623', c2: '#b85d00', floor: 2, text: '第四节那波防守轮转真的泪目，这才是我们想看的季后赛级别对抗！', lights: 892, subs: [['詹密不吹牛', '而且今天失误控制得特别好，一个回合都没乱。'], ['湾区小学生', '客场球迷表示确实防得漂亮，心服口服。']] },
    { user: '看球二十年', c1: '#0aa1dd', c2: '#16437a', floor: 3, text: '有一说一，裁判最后两分钟那两次尺度值得商榷，不然早就花了。', lights: 231, subs: [] },
    { user: 'StatMuse_CN', c1: '#30d158', c2: '#0f6e33', floor: 4, text: '贴一组数据：本场当他主防时，对手篮下命中率只有 41%，比赛季平均低了 17 个百分点。', lights: 640, subs: [['数据不会骗人', '这个正负值含金量很高了。']] },
    { user: '金州拉面馆', c1: '#7d4dff', c2: '#3d1d78', floor: 5, text: '输得心服口服，今天对面球星成色确实高一档，回去继续练吧。', lights: 518, subs: [] }
  ];

  function subBar(title, rightHtml = '') {
    return `<div class="nav-pill-bar">
      <button class="icon-circle glass-l2 pressable" data-action="pop" aria-label="返回">${icon('back')}</button>
      <div class="glass-top-group glass-l2" style="flex:1;justify-content:center"><span class="compact-title">${title}</span></div>
      ${rightHtml || `<div style="width:38px"></div>`}
    </div>`;
  }

  function buildThread(params = {}) {
    const t = threadData.find(x => x.id === params.id) || threadData.find(x => x.id === 't4');
    const showPoll = !!t.poll || params.forcePoll;
    const pollOpts = [
      { label: '东部 · 凯尔特人', pct: 24 },
      { label: '西部 · 湖人', pct: 38 },
      { label: '西部 · 雷霆', pct: 26 },
      { label: '东部 · 其他球队', pct: 12 }
    ];
    const replies = repliesSeed.map((r, i) => `
      <div class="reply-card glass-l1">
        <div class="reply-head">
          <div class="reply-avatar" style="background:linear-gradient(135deg,${r.c1},${r.c2})">${r.user.slice(0, 1)}</div>
          <div><div class="reply-user">${r.user}</div><div style="font-size:11px;color:var(--text-3)">${i === 0 ? '12 分钟前' : (i + 1) * 18 + ' 分钟前'} · 来自 Android</div></div>
          <span class="reply-floor">${r.floor} 楼</span>
        </div>
        <p class="reply-text">${r.text}</p>
        <div class="reply-actions">
          <button class="mini-action" data-action="reply-to" data-user="${r.user}">${icon('chat')}回复</button>
          <button class="mini-action light-btn" data-action="light">亮 ${icon('light')}<span>${r.lights}</span></button>
        </div>
        ${r.subs.length ? `<div class="sub-replies">
            ${r.subs.map(s => `<div class="sub-reply-item"><b>${s[0]}</b>：${s[1]}</div>`).join('')}
          </div>` : ''}
        ${i === 0 ? `<button class="expand-sub" data-action="expand-sub" data-open="0">展开更多楼中楼对话 ›</button><div class="sub-replies" id="extra-sub" style="display:none"><div class="sub-reply-item"><b>湖人总冠军</b>：补充一个细节，暂停回来那个边线球战术也设计得很妙。</div></div>` : ''}
      </div>`).join('');

    return `
      ${subBar(t.board, `<div class="glass-top-group glass-l2"><button class="icon-circle pressable" data-action="share-sheet">${icon('share')}</button><span class="vsep"></span><button class="icon-circle pressable" data-action="toast" data-msg="更多操作：收藏 / 屏蔽作者 / 举报">${icon('more')}</button></div>`)}
      <div class="screen-scroll sub-page" style="padding-bottom:96px" data-scroll-owner>
        <div class="detail-hero glass-l1">
          <div class="author-row">
            <div class="avatar" style="background:linear-gradient(135deg,#f5a623,#d92d20)">${t.author.slice(0, 1)}</div>
            <div><div class="author-name">${t.author}</div><div class="author-meta">楼主 · 今天 09:12 · 发布于 ${t.board}</div></div>
            <button class="follow-btn ${params.followed ? 'followed' : ''}" data-action="follow">${params.followed ? '已关注' : '+ 关注'}</button>
          </div>
          <h1 class="article-title">${t.title}</h1>
          <div class="article-body">
            <p>${t.excerpt}</p>
          </div>
          ${showPoll ? `<div class="poll-card" id="poll-card" style="padding:14px;background:var(--inner-fill);border-radius:20px;border:.5px solid var(--hairline);margin:4px 0 14px">
            <div class="poll-head"><span>冠军归属预测</span><span style="font-size:11px;font-weight:500;color:var(--text-3)">单选 · 12,482 人已投</span></div>
            ${pollOpts.map((o, i) => `<div class="poll-opt" data-action="poll-select" data-idx="${i}" data-pct="${o.pct}" style="padding:9px 12px;margin-bottom:6px;font-size:13px"><div class="poll-fill"></div><span>${o.label}</span><span class="poll-pct" style="opacity:0">${o.pct}%</span></div>`).join('')}
            <button class="poll-btn" id="poll-submit" data-action="poll-vote" style="height:38px;font-size:13px;margin-top:2px">投票</button>
          </div>` : ''}
          <div class="article-body">
            <p>开场对面明显想掐转换，第一节前六分钟我们退防落位很慢，被连续打了三个追身三分。暂停之后调整了两个点：一是持球人提前出球，二是弱侧底角回收保护篮板<span class="emoji-inline">doge</span>。</p>
            <div class="post-media">${artSvg(t.art === 'none' ? 'court' : t.art, '300 165')}</div>
            <p>最值得夸的是第四节最后三分钟，连续三个回合防成 24 秒，主场声浪一起来感觉完全不一样<span class="emoji-inline">亮</span>。大家觉得今天赢球的第一功臣是谁？欢迎楼下理性讨论。</p>
          </div>
          <div class="feed-meta" style="margin-top:14px;padding-top:12px;border-top:.5px solid var(--hairline)"><span>阅读 48.2万</span><span>点亮 ${t.lights}</span><span>回复 ${t.replies}</span><span>收藏 892</span></div>
        </div>
        <div class="section-label" style="padding-top:6px">
          <span>全部回复（${t.replies}）</span>
          <div class="chip-scroll" style="padding:0;gap:4px">
            <span class="glass-chip active" style="padding:5px 10px;font-size:11px">推荐</span>
            <span class="glass-chip" style="padding:5px 10px;font-size:11px" data-action="toast" data-msg="切换回复排序：最新 / 最热 / 只看楼主">最新</span>
            <span class="glass-chip" style="padding:5px 10px;font-size:11px" data-action="toast" data-msg="已开启「只看楼主」（演示）">只看楼主</span>
          </div>
        </div>
        ${replies}
      </div>
      <div class="bottom-action-bar glass-l2">
        <div class="reply-input-pill pressable" data-action="reply-sheet">说点啥，JRs 都在看…</div>
        <button class="bar-icon-btn light-btn pressable" data-action="light-bar" title="点亮主贴">${icon('light')}</button>
        <button class="bar-icon-btn pressable" data-action="bookmark" title="收藏">${icon('star')}</button>
        <button class="bar-icon-btn pressable" data-action="share-sheet" title="分享">${icon('share')}</button>
      </div>`;
  }

  function buildBoard(params = {}) {
    const name = params.name || '湖人专区';
    return `
      ${subBar(name, `<button class="icon-circle glass-l2 pressable" data-action="compose">${icon('edit')}</button>`)}
      <div class="screen-scroll sub-page" data-scroll-owner>
        <div class="detail-hero glass-l1" style="padding:16px">
          <div style="display:flex;align-items:center;gap:12px">
            <div class="fav-ico" style="background:linear-gradient(135deg,${state.accent},#6a5cff)">${name.slice(0, 1)}</div>
            <div style="flex:1"><div style="font-size:18px;font-weight:750">${name}</div><div style="font-size:12px;color:var(--text-3);margin-top:3px">124.6万人关注 · 今日新帖 4.2万</div></div>
            <button class="follow-btn ${params.joined ? 'followed' : ''}" data-action="board-join">${params.joined ? '已加入' : '+ 加入专区'}</button>
          </div>
        </div>
        <div class="chip-scroll">
          <span class="glass-chip active">推荐</span><span class="glass-chip" data-action="toast" data-msg="最新发布帖子流">最新</span><span class="glass-chip" data-action="toast" data-msg="精华帖筛选">精华</span><span class="glass-chip" data-action="toast" data-msg="置顶与公告列表">置顶</span>
        </div>
        ${threadData.slice(0, 4).map((t, i) => feedCardHtml({ ...t, board: name }, i)).join('')}
      </div>`;
  }


  const WP_DIM = { W: 340, H: 150, PL: 26, PR: 8, PT: 16, PB: 24 };

  function wpCoords(idx) {
    const ED = espnData();
    const pts = ED.replayGame.points;
    const { W, PL, PR, PT, PB } = WP_DIM;
    const PW = W - PL - PR, PH = H_CONST() - PT - PB;
    const p = pts[idx];
    const x = PL + (Math.min(48, p[0]) / 48) * PW;
    const yh = PT + (1 - p[1] / 100) * PH;
    const ya = PT + (p[1] / 100) * PH;
    return { x, yh, ya };
  }

  function H_CONST() { return WP_DIM.H; }

  function nearestIdxForMinute(min) {
    const pts = espnData().replayGame.points;
    let lo = 0, hi = pts.length - 1;
    while (lo < hi) {
      const mid = (lo + hi) >> 1;
      if (pts[mid][0] < min) lo = mid + 1; else hi = mid;
    }
    if (lo > 0 && Math.abs(pts[lo - 1][0] - min) < Math.abs(pts[lo][0] - min)) return lo - 1;
    return lo;
  }

  function runningQuartersHtml(g, pt) {
    const per = Math.min(4, pt[4]);
    let prevH = 0, prevA = 0;
    const cols = [];
    for (let q = 1; q <= 4; q++) {
      const fin = g.quarters[q - 1];
      if (q < per) {
        cols.push([fin[0], fin[1]]);
        prevH += fin[0]; prevA += fin[1];
      } else if (q === per) {
        cols.push([Math.max(0, pt[3] - prevH), Math.max(0, pt[2] - prevA)]);
      } else {
        cols.push(['—', '—']);
      }
    }
    return `<div class="quarter-table" id="sb-quarter-table">
      <div class="qt-head">球队</div><div class="qt-head">1节</div><div class="qt-head">2节</div><div class="qt-head">3节</div><div class="qt-head">4节</div><div class="qt-head">总分</div>
      <div style="font-weight:600;color:var(--text-1)">${g.homeName}</div>${cols.map(c => `<div>${c[0]}</div>`).join('')}<div class="qt-total">${pt[3]}</div>
      <div style="font-weight:600;color:var(--text-1)">${g.awayName}</div>${cols.map(c => `<div>${c[1]}</div>`).join('')}<div class="qt-total">${pt[2]}</div>
    </div>`;
  }

  function sbWpSummaryHtml(mode) {
    const ED = espnData();
    if (mode === 'replay') {
      const pt = ED.replayGame.points[state.wpIndex];
      const hp = pt[1].toFixed(1), ap = (100 - pt[1]).toFixed(1);
      return `<div class="sb-wp-summary">
        <div class="sb-wp-line"><span style="color:var(--accent)" id="sb-wp-home">${ED.replayGame.homeName} ${hp}%</span><span id="sb-wp-away">${ED.replayGame.awayName} ${ap}%</span></div>
        <div class="wp-bar"><div class="wp-bar-home" id="sb-wp-bar-home" style="width:${pt[1]}%"></div><div class="wp-bar-mid"></div></div>
      </div>`;
    }
    if (mode === 'preNba') {
      const pg = ED.preGameNba;
      return `<div class="sb-wp-summary">
        <div class="sb-wp-line"><span style="color:var(--accent)">${pg.homeName}赛前 ${pg.homePct}%</span><span>${pg.awayName}赛前 ${pg.awayPct}%</span></div>
        <div class="wp-bar"><div class="wp-bar-home" style="width:${pg.homePct}%"></div><div class="wp-bar-mid"></div></div>
      </div>`;
    }
    if (mode === 'preSoccer') {
      const sp = ED.preGameSoccer;
      return `<div class="sb-wp-summary">
        <div class="sb-wp-line"><span style="color:var(--accent)">主胜 ${sp.homePct}% · 平 ${sp.drawPct}%</span><span>客胜 ${sp.awayPct}%</span></div>
        <div class="wp-bar3"><div style="width:${sp.homePct}%;background:var(--accent)"></div><div style="width:${sp.drawPct}%;background:rgba(120,128,150,.35)"></div><div style="width:${sp.awayPct}%;background:#0a84ff"></div></div>
      </div>`;
    }
    return '';
  }

  function wpMoments(g) {
    const pts = g.points, n = pts.length;
    const candidates = [];
    for (let i = 0; i < n - 36; i += 4) {
      const j = i + 32;
      candidates.push({ i, j, delta: pts[j][1] - pts[i][1] });
    }
    candidates.sort((a, b) => Math.abs(b.delta) - Math.abs(a.delta));
    const chosen = [];
    for (const c of candidates) {
      if (c.j < 20 || c.i > n - 20) continue;
      if (chosen.some(x => Math.abs(x.j - c.j) < 50)) continue;
      chosen.push(c);
      if (chosen.length >= 2) break;
    }
    chosen.sort((a, b) => a.j - b.j);
    const clutchIdx = nearestIdxForMinute(43.0);
    const items = chosen.map(c => {
      const who = c.delta >= 0 ? g.homeName : g.awayName;
      const label = `${who} ${c.delta >= 0 ? '+' : ''}${c.delta.toFixed(0)}%`;
      return { idx: c.j, label, sub: `Q${pts[c.j][4]}` };
    });
    items.push({ idx: clutchIdx, label: '末节决胜时刻', sub: `Q${pts[clutchIdx][4]}` });
    return items;
  }

  function wpReplayCardHtml(g) {
    const pts = g.points;
    const { W, H, PL, PR, PT, PB } = WP_DIM;
    const PW = W - PL - PR, PH = H - PT - PB;
    const gid = 'wpg' + (++uid);
    const xOf = m => PL + (Math.min(48, m) / 48) * PW;
    const yOf = hp => PT + (1 - hp / 100) * PH;
    const d = pts.map((p, i) => `${i ? 'L' : 'M'}${xOf(p[0]).toFixed(1)},${yOf(p[1]).toFixed(1)}`).join(' ');
    const area = `${d} L${xOf(pts[pts.length - 1][0]).toFixed(1)},${PT + PH} L${PL},${PT + PH} Z`;
    const pt = pts[state.wpIndex] || pts[0];
    const { x, yh, ya } = wpCoords(state.wpIndex);
    const moments = wpMoments(g);
    const gridY = [100, 75, 50, 25, 0];

    return `<div class="wp-card glass-l1">
      <div class="wp-head"><span class="wp-title">实时胜率走势</span><div class="wp-src"><span class="wp-mode-tag">历史全场回放</span><span class="wp-src-badge">ESPN</span></div></div>
      <div class="wp-nums">
        <div><div class="wp-pct" id="wp-home-pct" style="color:var(--accent)">${pt[1].toFixed(1)}%</div><div class="wp-team-cap"><i class="wp-dot" style="background:var(--accent)"></i>${g.homeName}（主）</div></div>
        <div class="wp-nums right" style="margin-bottom:0"><div><div class="wp-pct" id="wp-away-pct" style="color:#0a84ff">${(100 - pt[1]).toFixed(1)}%</div><div class="wp-team-cap">${g.awayName}（客）<i class="wp-dot" style="background:#0a84ff"></i></div></div></div>
      </div>
      <div class="wp-bar"><div class="wp-bar-home" id="wp-bar-home" style="width:${pt[1]}%"></div><div class="wp-bar-mid"></div></div>
      <div class="wp-chart-wrap" id="wp-chart-wrap">
        <svg viewBox="0 0 ${W} ${H}" preserveAspectRatio="none" id="wp-svg">
          <defs><linearGradient id="${gid}" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" style="stop-color:var(--accent);stop-opacity:.24"/><stop offset="100%" style="stop-color:var(--accent);stop-opacity:.01"/></linearGradient></defs>
          ${gridY.map(v => `<line x1="${PL}" x2="${W - PR}" y1="${yOf(v)}" y2="${yOf(v)}" stroke="${v === 50 ? 'rgba(110,120,145,.45)' : 'rgba(110,120,145,.14)'}" stroke-width="${v === 50 ? 1.2 : 1}" stroke-dasharray="${v === 50 ? '4 4' : ''}" vector-effect="non-scaling-stroke"/>`).join('')}
          ${[12, 24, 36].map(m => `<line x1="${xOf(m)}" x2="${xOf(m)}" y1="${PT}" y2="${PT + PH}" stroke="rgba(110,120,145,.18)" stroke-width="1" stroke-dasharray="2 3" vector-effect="non-scaling-stroke"/>`).join('')}
          <path d="${area}" fill="url(#${gid})"/>
          <path d="${d}" fill="none" stroke="var(--accent)" stroke-width="2.4" stroke-linejoin="round" stroke-linecap="round" vector-effect="non-scaling-stroke"/>
          <text x="${PL - 4}" y="${yOf(100) + 3}" text-anchor="end" font-size="9" fill="currentColor" opacity=".42">100</text>
          <text x="${PL - 4}" y="${yOf(50) + 3}" text-anchor="end" font-size="9" fill="currentColor" opacity=".42">50</text>
          <text x="${PL - 4}" y="${yOf(0) + 3}" text-anchor="end" font-size="9" fill="currentColor" opacity=".42">0</text>
          ${[0, 12, 24, 36, 48].map(m => `<text x="${xOf(m)}" y="${H - 6}" text-anchor="middle" font-size="9" fill="currentColor" opacity=".45">${m}分</text>`).join('')}
          <line id="wp-cur-line" x1="${x}" x2="${x}" y1="${PT}" y2="${PT + PH}" stroke="var(--text-1)" stroke-width="1.2" opacity=".55" vector-effect="non-scaling-stroke"/>
          <circle id="wp-cur-home" cx="${x}" cy="${yh}" r="4.5" fill="var(--accent)" stroke="#fff" stroke-width="2"/>
          <circle id="wp-cur-away" cx="${x}" cy="${ya}" r="4" fill="#0a84ff" stroke="#fff" stroke-width="2"/>
        </svg>
      </div>
      <div class="wp-slider-row">
        <input type="range" id="wp-slider" min="0" max="1000" value="${Math.round(state.wpIndex / (pts.length - 1) * 1000)}" data-input="wp-slider" aria-label="拖动查看比赛任意时刻胜率" />
        <div class="wp-time-labels"><span>首节 12:00</span><span class="wp-clock-now" id="wp-clock-now">${clockTextOf(g, pt)}</span><span style="color:var(--accent);cursor:pointer" data-action="wp-jump-end">跳至终场 ›</span></div>
      </div>
      <div class="wp-moments">
        ${moments.map(mm => `<button class="wp-moment-chip ${Math.abs(mm.idx - state.wpIndex) < 6 ? 'active' : ''}" data-action="wp-jump" data-idx="${mm.idx}">${mm.sub} · ${mm.label}</button>`).join('')}
      </div>
      <div class="wp-event-box">
        <div class="wp-event-meta" id="wp-event-meta">${g.awayName} ${pt[2]} - ${pt[3]} ${g.homeName} · 主胜 ${pt[1].toFixed(1)}%</div>
        <div id="wp-event-text" style="font-size:12px;line-height:16px">${pt[6]}</div>
        <div class="wp-event-sub" id="wp-event-clock-sub">ESPN play-by-play 原始记录 · 对应比赛时钟 ${pt[0] >= 47.99 ? '0:00' : fmtClock(pt[5])}</div>
      </div>
      <div class="wp-foot">数据来自 ESPN 公开赛况接口（event ${g.eventId}，共 ${pts.length} 个有效回合采样点）。拖动滑块或在曲线上左右滑动，可同步回看当时的比分、节次与胜率变化。胜率模型仅供参考。</div>
    </div>`;
  }

  function pregameWpCardsHtml(mode) {
    const ED = espnData();
    if (mode === 'preNba') {
      const pg = ED.preGameNba;
      return `<div class="wp-card glass-l1">
        <div class="wp-head"><span class="wp-title">赛前胜率参考</span><div class="wp-src"><span class="wp-mode-tag">未开赛</span><span class="wp-src-badge">ESPN</span></div></div>
        <div class="wp-nums">
          <div><div class="wp-pct" style="color:var(--accent)">${pg.homePct}%</div><div class="wp-team-cap"><i class="wp-dot" style="background:var(--accent)"></i>${pg.homeName}（主）</div></div>
          <div class="wp-nums right" style="margin-bottom:0"><div><div class="wp-pct" style="color:#0a84ff">${pg.awayPct}%</div><div class="wp-team-cap">${pg.awayName}（客）<i class="wp-dot" style="background:#0a84ff"></i></div></div></div>
        </div>
        <div class="wp-bar"><div class="wp-bar-home" style="width:${pg.homePct}%"></div><div class="wp-bar-mid"></div></div>
        <div class="wp-event-box" style="margin-top:16px">
          <div style="font-size:13px;font-weight:600;margin-bottom:6px">赛前市场预期换算过程</div>
          <div style="font-size:12px;line-height:20px;color:var(--text-2)">ESPN 赛前公开赔率：${pg.homeName} <b>${pg.homeOdds}</b> · ${pg.awayName} <b>${pg.awayOdds}</b><br/>将美式 Moneyline 转为隐含概率（1/(赔率+100)），再按双方概率之和归一化去除水位，得到上方主 ${pg.homePct}% / 客 ${pg.awayPct}%。</div>
        </div>
        <div class="wp-foot">说明：实测当前 ESPN 接口的 BPI predictor 字段已返回 null，因此赛前概率采用赔率去水换算并明确标注口径。不含任何投注链接或导流。开赛时间（北京时间）：${pg.timeLabel}。</div>
      </div>`;
    }
    if (mode === 'preSoccer') {
      const sp = ED.preGameSoccer;
      return `<div class="wp-card glass-l1">
        <div class="wp-head"><span class="wp-title">赛前胜率参考</span><div class="wp-src"><span class="wp-mode-tag">未开赛</span><span class="wp-src-badge">ESPN</span></div></div>
        <div class="wp-three-labels">
          <div><div class="wp-pct" style="color:var(--accent)">${sp.homePct}%</div><div class="wp-team-cap">主胜 · ${sp.homeName}</div></div>
          <div><div class="wp-pct" style="color:var(--text-2)">${sp.drawPct}%</div><div class="wp-team-cap" style="justify-content:center">平局</div></div>
          <div><div class="wp-pct" style="color:#0a84ff">${sp.awayPct}%</div><div class="wp-team-cap" style="justify-content:flex-end">客胜 · ${sp.awayName}</div></div>
        </div>
        <div class="wp-bar3"><div style="width:${sp.homePct}%;background:var(--accent)"></div><div style="width:${sp.drawPct}%;background:rgba(120,128,150,.35)"></div><div style="width:${sp.awayPct}%;background:#0a84ff"></div></div>
        <div class="wp-event-box" style="margin-top:14px">
          <div style="font-size:12.5px;line-height:20px;color:var(--text-2)">赛前赔率：主 ${sp.homeOdds} / 平 ${sp.drawOdds} / 客 ${sp.awayOdds}（三向去水归一化）。<br/>实测英超 summary 的 winprobability 为空，故足球目前展示赛前预期概率，不伪造赛中胜率曲线。</div>
        </div>
        <div class="wp-foot">开赛时间（北京时间）：${sp.timeLabel} · 概率仅供观赛参考。</div>
      </div>`;
    }
    return '';
  }

  function matchModeOf(m) {
    if (m.kind === 'nba-replay') return 'replay';
    if (m.kind === 'nba-pre') return 'preNba';
    if (m.kind === 'soccer-pre') return 'preSoccer';
    return 'other';
  }

  function matchSegContent(m) {
    const mode = matchModeOf(m);
    if (mode === 'replay') {
      if (state.matchSeg === 'winprob') return wpReplayCardHtml(espnData().replayGame);
      if (state.matchSeg === 'stats') return oldStatsTableHtml();
      if (state.matchSeg === 'live') return oldLiveTimelineHtml();
      return threadData.slice(0, 3).map((t, i) => feedCardHtml(t, i)).join('');
    }
    if (mode === 'preNba' || mode === 'preSoccer') {
      if (state.matchSeg === 'winprob') return pregameWpCardsHtml(mode);
      return threadData.slice(0, 2).map((t, i) => feedCardHtml({ ...t, board: '赛前讨论' }, i)).join('');
    }
    if (state.matchSeg !== 'info') {
      return threadData.slice(0, 2).map((t, i) => feedCardHtml({ ...t, title: (m.home + ' ' + (m.hs ?? '') + ' : ' + (m.as ?? '') + ' ' + m.away + '：赛后战报与热点讨论'), board: '赛后讨论' }, i)).join('');
    }
    return `<div class="stat-table-card glass-l1" style="overflow:visible">
      <div style="font-size:14px;font-weight:700;margin-bottom:10px">场次信息</div>
      ${[['赛事阶段', m.id.startsWith('lpl') ? 'BO3' : '常规赛'], ['开赛时间', '12月23日 ' + (m.time || '20:00')], ['当前状态', m.stateText], ['比分数据', (m.hs ?? '—') + ' : ' + (m.as ?? '—')]].map(r => `<div style="display:flex;justify-content:space-between;padding:10px 0;border-bottom:.5px solid var(--hairline);font-size:13px"><span style="color:var(--text-3)">${r[0]}</span><span style="font-weight:600">${r[1]}</span></div>`).join('')}
      <div style="margin-top:12px;padding:12px;border-radius:14px;background:var(--inner-fill);font-size:12px;line-height:1.65;color:var(--text-2)">该场次未匹配到 ESPN 胜率数据，展示赛程比分事实并关联相关战报讨论帖。</div>
    </div>`;
  }

  function oldStatsTableHtml() {
    const rows1 = [['勒布朗·詹姆斯', '29', '8', '11', '12/21'], ['安东尼·戴维斯', '27', '14', '3', '10/18'], ['奥斯汀·里夫斯', '19', '4', '7', '7/15'], ['八村塁', '14', '6', '1', '5/9'], ['丹吉洛·拉塞尔', '12', '2', '5', '4/11']];
    const rows2 = [['斯蒂芬·库里', '34', '5', '8', '11/24'], ['德雷蒙德·格林', '9', '9', '10', '4/7'], ['安德鲁·威金斯', '18', '5', '2', '7/16'], ['巴迪·希尔德', '13', '3', '1', '5/12']];
    const table = (title, rows) => `<div style="font-size:13px;font-weight:700;margin:8px 0 4px">${title}</div><table class="stat-table"><thead><tr><th>球员</th><th>得分</th><th>篮板</th><th>助攻</th><th>投篮</th></tr></thead><tbody>${rows.map(r => `<tr><td class="name-cell">${r[0]}</td><td style="font-weight:700;color:var(--text-1)">${r[1]}</td><td>${r[2]}</td><td>${r[3]}</td><td>${r[4]}</td></tr>`).join('')}</tbody></table>`;
    return `<div class="stat-table-card glass-l1">${table('湖人 · 球员数据（演示样本）', rows1)}<div style="height:10px"></div>${table('勇士 · 球员数据（演示样本）', rows2)}</div>`;
  }

  function oldLiveTimelineHtml() {
    const events = [
      ['08:24', '右侧45度三分命中（+3）', '外线进攻回应'],
      ['08:41', '突破抛投命中（+2）', '进攻回合'],
      ['09:12', '请求暂停（暂停后战术布置）', '暂停'],
      ['10:05', '抢下进攻篮板并补篮得手', '二次进攻 +2'],
      ['10:48', '助攻空接扣篮', '精彩配合'],
      ['11:20', '传球失误，挑战球权成功', '球权转换']
    ];
    return `<div class="timeline-card glass-l1">${events.map(e => `<div class="tl-item"><div class="tl-clock">${e[0]}</div><div><div class="tl-text">${e[1]}</div><div class="tl-score">${e[2]}</div></div></div>`).join('')}</div>`;
  }

  function buildMatchDetail(params = {}) {
    const m = findMatch(params.id || 'nba-gsw-dal');
    const mode = matchModeOf(m);
    const ED = espnData();
    const g = ED.replayGame;
    const pg = ED.preGameNba;
    const sp = ED.preGameSoccer;

    let tabs, home, away, scoreTxt, badgeTxt, quarterHtml = '';
    if (mode === 'replay') {
      tabs = [['winprob', '胜率走势'], ['stats', '数据统计'], ['live', '文字实录'], ['news', '相关资讯']];
      const pt = g.points[state.wpIndex];
      home = { name: g.homeName, abbr: g.homeAbbr, c1: '#1D428A', c2: '#FFC72C' };
      away = { name: g.awayName, abbr: g.awayAbbr, c1: '#00538C', c2: '#7BAFD4' };
      scoreTxt = `${pt[3]} : ${pt[2]}`;
      badgeTxt = clockTextOf(g, pt);
      quarterHtml = runningQuartersHtml(g, pt);
    } else if (mode === 'preNba') {
      tabs = [['winprob', '赛前胜率'], ['news', '相关资讯']];
      home = { name: pg.homeName, abbr: pg.homeAbbr, c1: '#552583', c2: '#FDBB30' };
      away = { name: pg.awayName, abbr: pg.awayAbbr, c1: '#006BB6', c2: '#ED174C' };
      scoreTxt = 'VS'; badgeTxt = pg.timeLabel + ' 开赛';
    } else if (mode === 'preSoccer') {
      tabs = [['winprob', '赛前胜率'], ['news', '相关讨论']];
      home = { name: sp.homeName, abbr: 'AVL', c1: '#670E36', c2: '#95B8D1' };
      away = { name: sp.awayName, abbr: 'LEE', c1: '#1D4ED8', c2: '#60A5FA' };
      scoreTxt = 'VS'; badgeTxt = sp.timeLabel + ' 开赛';
    } else {
      tabs = [['info', '比赛信息'], ['news', '相关讨论']];
      home = { name: m.home, abbr: m.homeAbbr, c1: m.hc, c2: m.homeColor2 || m.hc };
      away = { name: m.away, abbr: m.awayAbbr, c1: m.ac, c2: m.awayColor2 || m.ac };
      scoreTxt = `${m.hs ?? '—'} : ${m.as ?? '—'}`;
      badgeTxt = m.stateText;
    }

    if (!tabs.some(t => t[0] === state.matchSeg)) state.matchSeg = tabs[0][0];
    const leagueLabel = mode === 'replay' ? 'NBA 常规赛 · 历史全场回放样本' : mode === 'preNba' ? 'NBA 圣诞大战 · 赛前' : mode === 'preSoccer' ? '英超联赛 · 赛前' : (m.id.startsWith('lpl') ? '英雄联盟职业联赛' : '职业联赛常规赛');

    return `
      ${subBar(home.name + ' vs ' + away.name, `<button class="icon-circle glass-l2 pressable" data-action="share-sheet">${icon('share')}</button>`)}
      <div class="screen-scroll sub-page" data-scroll-owner>
        <div class="scoreboard-card glass-l1">
          <div class="sb-league-line"><span style="font-weight:600;color:var(--text-1)">${leagueLabel}</span></div>
          <div class="sb-teams-row">
            <div class="sb-team"><div class="sb-logo" style="background:linear-gradient(135deg,${home.c1},${home.c2})">${home.abbr}</div><span>${home.name}</span></div>
            <div class="sb-score-box"><div class="sb-big-score" id="sb-big-score">${scoreTxt}</div><div class="sb-period" id="sb-period-badge">${badgeTxt}</div></div>
            <div class="sb-team"><div class="sb-logo" style="background:linear-gradient(135deg,${away.c1},${away.c2})">${away.abbr}</div><span>${away.name}</span></div>
          </div>
          ${quarterHtml}
          ${sbWpSummaryHtml(mode)}
        </div>
        <div class="seg-glass glass-l1" id="match-seg" style="grid-template-columns:repeat(${tabs.length},1fr)">
          <div class="seg-lens glass-lens" id="match-seg-lens" style="width:80px"></div>
          ${tabs.map(([k, label]) => `<button class="${state.matchSeg === k ? 'active' : ''}" data-action="match-seg" data-seg="${k}">${label}</button>`).join('')}
        </div>
        <div id="match-seg-content">${matchSegContent(m)}</div>
      </div>`;
  }

  function updateWpPosition(idx) {
    const ED = espnData();
    if (!ED) return;
    const g = ED.replayGame, pts = g.points;
    idx = Math.max(0, Math.min(pts.length - 1, idx));
    state.wpIndex = idx;
    const pt = pts[idx], hp = pt[1];
    const { x, yh, ya } = wpCoords(idx);

    const setTxt = (id, t) => { const e = document.getElementById(id); if (e) e.textContent = t; };
    setTxt('wp-home-pct', hp.toFixed(1) + '%');
    setTxt('wp-away-pct', (100 - hp).toFixed(1) + '%');
    const bar = document.getElementById('wp-bar-home');
    if (bar) bar.style.width = hp + '%';
    const curLine = document.getElementById('wp-cur-line');
    if (curLine) { curLine.setAttribute('x1', x); curLine.setAttribute('x2', x); }
    const cH = document.getElementById('wp-cur-home');
    if (cH) { cH.setAttribute('cx', x); cH.setAttribute('cy', yh); }
    const cA = document.getElementById('wp-cur-away');
    if (cA) { cA.setAttribute('cx', x); cA.setAttribute('cy', ya); }
    const sl = document.getElementById('wp-slider');
    if (sl) sl.value = Math.round(idx / (pts.length - 1) * 1000);
    const clock = clockTextOf(g, pt);
    setTxt('wp-clock-now', clock);
    setTxt('wp-event-meta', `${g.awayName} ${pt[2]} - ${pt[3]} ${g.homeName} · 主胜 ${hp.toFixed(1)}%`);
    setTxt('wp-event-text', pt[6]);
    setTxt('wp-event-clock-sub', `ESPN play-by-play 原始记录 · 对应比赛时钟 ${pt[0] >= 47.99 ? '0:00' : fmtClock(pt[5])}`);

    setTxt('sb-big-score', `${pt[3]} : ${pt[2]}`);
    setTxt('sb-period-badge', clock);
    const qt = document.getElementById('sb-quarter-table');
    if (qt) {
      const wrap = document.createElement('div');
      wrap.innerHTML = runningQuartersHtml(g, pt);
      qt.replaceWith(wrap.firstElementChild);
    }
    setTxt('sb-wp-home', `${g.homeName} ${hp.toFixed(1)}%`);
    setTxt('sb-wp-away', `${g.awayName} ${(100 - hp).toFixed(1)}%`);
    const sbBar = document.getElementById('sb-wp-bar-home');
    if (sbBar) sbBar.style.width = hp + '%';

    document.querySelectorAll('.wp-moment-chip').forEach(ch => {
      ch.classList.toggle('active', Math.abs(Number(ch.dataset.idx) - idx) < 6);
    });
  }

  function bindWpChart(container) {
    if (!container || !container.querySelector) return;
    const wrap = container.querySelector('#wp-chart-wrap');
    if (!wrap || wrap.dataset.bound) return;
    wrap.dataset.bound = '1';
    const scrub = (clientX) => {
      const svg = wrap.querySelector('svg');
      const r = svg.getBoundingClientRect();
      if (!r.width) return;
      const { PL, PR, W } = WP_DIM;
      const pxLocal = ((clientX - r.left) / r.width) * W;
      const frac = Math.max(0, Math.min(1, (pxLocal - PL) / (W - PL - PR)));
      updateWpPosition(nearestIdxForMinute(frac * 48));
    };
    wrap.addEventListener('pointerdown', e => {
      wrap.setPointerCapture(e.pointerId);
      scrub(e.clientX);
    });
    wrap.addEventListener('pointermove', e => {
      if (e.buttons || e.pressure > 0) scrub(e.clientX);
    });
  }

  function bindScreenWidgets(el) {
    if (!el) return;
    bindWpChart(el);
    requestAnimationFrame(() => { positionSegLens(); });
  }

  function searchResultsHtml(q) {
    const query = q.trim();
    if (!query) {
      const hot = ['湖人', '詹姆斯', '库里', '欧冠', 'LPL 转会', '快船', '英超', '显卡'];
      return `<div class="group-caption">大家都在搜</div>
        <div class="inset-card glass-l1" style="padding:14px 16px;display:flex;flex-wrap:wrap;gap:8px">
          ${hot.map((w, i) => `<button class="glass-chip pressable" style="${i < 2 ? 'color:var(--accent);border-color:rgba(var(--accent-rgb),.3)' : ''}" data-action="search-tag" data-q="${w}">${i < 2 ? icon('flame', '') : ''}${w}</button>`).join('')}
        </div>
        <div class="group-caption">历史搜索</div>
        <div class="inset-card glass-l1">
          <div class="inset-row" data-action="search-tag" data-q="湖人"><div class="row-icon" style="background:var(--inner-fill);color:var(--text-2)">${icon('clock')}</div><div class="row-main"><div class="row-title">湖人 第三节 防守</div></div><div class="row-right">${icon('close', 'chev')}</div></div>
          <div class="inset-row" data-action="search-tag" data-q="LPL"><div class="row-icon" style="background:var(--inner-fill);color:var(--text-2)">${icon('clock')}</div><div class="row-main"><div class="row-title">LPL 季后赛</div></div><div class="row-right">${icon('close', 'chev')}</div></div>
        </div>`;
    }
    const matchedT = threadData.filter(t => (t.title + t.excerpt + t.board).toLowerCase().includes(query.toLowerCase()) || query === '湖人' && t.board.includes('湖人'));
    const matchedB = [];
    boardData.groups.forEach(g => g.items.forEach(b => { if (b.name.toLowerCase().includes(query.toLowerCase())) matchedB.push(b); }));
    return `${matchedB.length ? `<div class="group-caption">相关专区</div><div class="inset-card glass-l1">${matchedB.map(boardRowItemHtml).join('')}</div>` : ''}
      <div class="group-caption">相关帖子（${matchedT.length}）</div>
      ${matchedT.length ? matchedT.map((t, i) => feedCardHtml(t, i)).join('') : `<div class="empty-tip">没有找到「${query}」相关内容</div>`}`;
  }

  function buildSearch() {
    return `
      <div class="nav-pill-bar">
        <button class="icon-circle glass-l2 pressable" data-action="pop">${icon('back')}</button>
        <div class="search-pill glass-l2" style="margin-bottom:0;flex:1;height:46px">${icon('search')}<input id="search-input" data-input="global-search" placeholder="搜索帖子、专区、用户…" /></div>
        <button class="glass-top-group glass-l2 pressable" style="height:40px;padding:0 14px;font-size:14px;font-weight:600" data-action="pop">取消</button>
      </div>
      <div class="screen-scroll sub-page" data-scroll-owner>
        <div id="search-results">${searchResultsHtml('')}</div>
      </div>`;
  }

  const chatSeed = [
    { me: false, text: '兄弟，晚上那场湖人球看吗？我整理了上半场战术图' },
    { me: false, text: '詹姆斯今天那几个传球视野真的绝了[doge]' },
    { me: true, text: '看！刚下班，第一节是不是就已经拉开分差了？' },
    { me: false, text: '第一节领先 8 分，库里手感也热得离谱' },
    { me: true, text: '发我看看数据表，我第三节回来围观' }
  ];

  function buildMessages() {
    const convos = [
      { name: '洛城老球迷', last: '第一节领先 8 分，库里手感也热得离谱', time: '09:36', unread: 2, c1: '#f5a623', c2: '#b85d00' },
      { name: '装机交流群·阿伟', last: '那个电源牌子我买过，质量确实稳', time: '昨天', unread: 1, c1: '#3a506b', c2: '#1b263b' },
      { name: '步行街巡查员', last: '你举报的评论已经处理啦，感谢反馈', time: '周一', unread: 0, c1: '#30d158', c2: '#0f6e33' }
    ];
    return `
      ${subBar('消息与私信', `<button class="icon-circle glass-l2 pressable" data-action="toast" data-msg="全部标记为已读（演示）">${icon('check')}</button>`)}
      <div class="screen-scroll sub-page" data-scroll-owner>
        <div class="inset-card glass-l1">
          <div class="inset-row" data-action="toast" data-msg="打开「评论与回复我的」通知列表"><div class="row-icon" style="background:linear-gradient(135deg,#4facfe,#0061ff)">${icon('chat')}</div><div class="row-main"><div class="row-title">回复我的</div></div><div class="row-right"><span class="msg-badge" style="position:static">12</span>${icon('chevron', 'chev')}</div></div>
          <div class="inset-row" data-action="toast" data-msg="打开「点亮通知」列表"><div class="row-icon" style="background:linear-gradient(135deg,#ffb340,#ff7b00)">${icon('light')}</div><div class="row-main"><div class="row-title">收到的点亮</div></div><div class="row-right"><span class="msg-badge" style="position:static">5</span>${icon('chevron', 'chev')}</div></div>
        </div>
        <div class="group-caption">私信会话</div>
        <div class="inset-card glass-l1">
          ${convos.map(c => `<div class="inset-row" data-action="push" data-route="chat" data-name="${c.name}">
            <div class="avatar" style="width:44px;height:44px;background:linear-gradient(135deg,${c.c1},${c.c2})">${c.name.slice(0, 1)}</div>
            <div class="row-main"><div class="row-title">${c.name}</div><div class="row-sub" style="white-space:nowrap;overflow:hidden;text-overflow:ellipsis;max-width:195px">${c.last}</div></div>
            <div style="display:flex;flex-direction:column;align-items:flex-end;gap:5px"><span style="font-size:11px;color:var(--text-3)">${c.time}</span>${c.unread ? `<span class="msg-badge" style="position:static">${c.unread}</span>` : ''}</div>
          </div>`).join('')}
        </div>
      </div>`;
  }

  function buildChat(params = {}) {
    const name = params.name || '洛城老球迷';
    return `
      ${subBar(name, `<button class="icon-circle glass-l2 pressable" data-action="push" data-route="user">${icon('person')}</button>`)}
      <div class="screen-scroll sub-page" id="chat-scroll" style="padding-bottom:96px" data-scroll-owner>
        <div style="text-align:center;font-size:11px;color:var(--text-3);margin:6px 0 14px">私信内容仅保存在本机缓存 · 今天 09:30</div>
        <div class="chat-list" id="chat-list">
          ${chatSeed.map(b => chatBubbleHtml(b.me, b.text)).join('')}
        </div>
      </div>
      <div class="bottom-action-bar glass-l2">
        <button class="bar-icon-btn" data-action="toast" data-msg="选择相册图片发送私信">${icon('image')}</button>
        <input class="chat-input-pill" id="chat-input" placeholder="输入私信内容…" />
        <button class="send-circle pressable" data-action="send-chat">${icon('send')}</button>
      </div>`;
  }

  function chatBubbleHtml(me, text) {
    return `<div class="bubble-row ${me ? 'me' : 'other'}">
      <div class="bubble-avatar" style="background:${me ? `linear-gradient(135deg,${state.accent},#6a5cff)` : 'linear-gradient(135deg,#f5a623,#b85d00)'}">${me ? '我' : '洛'}</div>
      <div class="bubble">${text}</div>
    </div>`;
  }

  function buildAppearance() {
    const colors = [['#f04444', '虎扑红'], ['#0a84ff', '苹果蓝'], ['#7d4dff', '极光紫'], ['#00a67d', '翡翠绿'], ['#e68a00', '琥珀橙']];
    return `
      ${subBar('外观与液态玻璃', `<button class="icon-circle glass-l2 pressable" data-action="toast" data-msg="已恢复默认玻璃参数">${icon('refresh')}</button>`)}
      <div class="screen-scroll sub-page" data-scroll-owner>
        <div class="group-caption">外观模式</div>
        <div class="inset-card glass-l1" style="padding:12px">
          <div class="seg-glass glass-l2" style="margin-bottom:0">
            <button class="${state.theme === 'light' ? 'active' : ''}" style="color:${state.theme === 'light' ? 'var(--accent)' : 'var(--text-2)'}" data-action="theme-set" data-theme="light">浅色玻璃</button>
            <button class="${state.theme === 'dark' ? 'active' : ''}" style="color:${state.theme === 'dark' ? 'var(--accent)' : 'var(--text-2)'}" data-action="theme-set" data-theme="dark">深色玻璃</button>
          </div>
        </div>
        <div class="group-caption">主题强调色</div>
        <div class="swatch-row inset-card glass-l1" style="display:flex;margin-bottom:14px">
          ${colors.map(([c]) => `<button class="token-swatch ${state.accent === c ? 'active' : ''}" style="--c:${c}" data-action="accent-set" data-color="${c}"></button>`).join('')}
        </div>
        <div class="group-caption">玻璃材质调节</div>
        <div class="inset-card glass-l1" style="padding:14px 16px">
          <div style="display:flex;justify-content:space-between;font-size:14px;font-weight:600"><span>背景模糊半径</span><b id="inpage-blur-label" style="color:var(--accent)">${state.blur}px</b></div>
          <input type="range" min="12" max="44" value="${state.blur}" data-input="blur-amt" style="margin:8px 0 14px;accent-color:var(--accent)" />
          <div style="display:flex;justify-content:space-between;font-size:14px;font-weight:600"><span>玻璃底色通透度</span><b id="inpage-alpha-label" style="color:var(--accent)">${state.alpha}%</b></div>
          <input type="range" min="35" max="85" value="${state.alpha}" data-input="alpha-amt" style="margin:8px 0 6px;accent-color:var(--accent)" />
          <div style="font-size:11.5px;color:var(--text-3);line-height:1.5">数值越低越接近 iOS 的 Clear Glass，背景色彩折射越明显；阅读吃力时建议调至 58%–70%。</div>
        </div>
        <div class="group-caption">动态与交互</div>
        <div class="inset-card glass-l1">
          <div class="inset-row"><div class="row-main"><div class="row-title">氛围壁纸缓慢流动</div><div class="row-sub">让玻璃卡片始终有光影可折射</div></div><button class="liquid-switch ${state.motion ? 'on' : ''}" data-action="toggle-motion-inapp"></button></div>
          <div class="inset-row"><div class="row-main"><div class="row-title">按压液态回弹</div><div class="row-sub">按钮与卡片触控时产生弹簧缩放反馈</div></div><button class="liquid-switch on" data-action="switch-self"></button></div>
          <div class="inset-row"><div class="row-main"><div class="row-title">滚动时收起顶栏透镜标题</div></div><button class="liquid-switch on" data-action="switch-self"></button></div>
        </div>
        <div class="group-caption">Android 落地材质分层</div>
        <div class="inset-card glass-l1" style="padding:16px;font-size:12.5px;line-height:1.75;color:var(--text-2)">
          <div style="font-weight:700;color:var(--text-1);margin-bottom:4px">L1 悬浮内容卡片</div>圆角 26dp 连续曲率 · 中等模糊 · 边缘 1px 渐变高光
          <div style="font-weight:700;color:var(--text-1);margin:10px 0 4px">L2 顶栏 / 底栏 / 操作栏</div>胶囊形 · 强模糊 + 高饱和 · 实时 Lens 折射
          <div style="font-weight:700;color:var(--text-1);margin:10px 0 4px">L3 选中滑块透镜</div>高透 Clear Glass · 色散边缘 · 阻尼弹簧位移
        </div>
      </div>`;
  }

  function buildUser() {
    return `
      ${subBar('个人主页', `<button class="icon-circle glass-l2 pressable" data-action="share-sheet">${icon('share')}</button>`)}
      <div class="screen-scroll sub-page" data-scroll-owner>
        <div class="detail-hero glass-l1">
          <div style="display:flex;gap:14px;align-items:center">
            <div class="profile-avatar" style="background:linear-gradient(135deg,#f5a623,#d92d20)">紫</div>
            <div style="flex:1"><div class="profile-name">紫金助教团</div><div class="profile-sub">声望 8,420 · 入驻 2,105 天</div></div>
            <button class="follow-btn" data-action="follow">+ 关注</button>
          </div>
          <div style="display:grid;grid-template-columns:repeat(4,1fr);text-align:center;margin-top:16px;padding-top:14px;border-top:.5px solid var(--hairline)">
            ${[['328', '发帖'], ['5,612', '回帖'], ['12.4w', '获点亮'], ['1,204', '被关注']].map(x => `<div><div style="font-size:18px;font-weight:750;font-variant-numeric:tabular-nums">${x[0]}</div><div style="font-size:11px;color:var(--text-3);margin-top:2px">${x[1]}</div></div>`).join('')}
          </div>
        </div>
        <div class="chip-scroll"><span class="glass-chip active">发帖</span><span class="glass-chip" data-action="toast" data-msg="切换「回帖 / 推荐 / 收藏」列表">回帖</span><span class="glass-chip" data-action="toast" data-msg="切换「推荐」列表">推荐</span></div>
        ${threadData.slice(0, 3).map((t, i) => feedCardHtml(t, i)).join('')}
      </div>`;
  }

  // ---------- Screen Factory & Router ----------
  function buildScreenHtml(name, params = {}) {
    switch (name) {
      case 'home': return buildHome();
      case 'zone': return buildZone();
      case 'match': return buildMatch();
      case 'me': return buildMe();
      case 'thread': return buildThread(params);
      case 'board': return buildBoard(params);
      case 'matchDetail': return buildMatchDetail(params);
      case 'search': return buildSearch();
      case 'messages': return buildMessages();
      case 'chat': return buildChat(params);
      case 'appearance': return buildAppearance();
      case 'user': return buildUser(params);
      default: return buildHome();
    }
  }

  function attachScrollObserver(el) {
    const sc = $('[data-scroll-owner]', el);
    if (!sc) return;
    sc.addEventListener('scroll', () => {
      el.classList.toggle('scrolled', sc.scrollTop > 28);
    }, { passive: true });
  }

  function createScreenEl(name, params = {}) {
    const el = document.createElement('div');
    el.className = 'screen';
    el.dataset.screenName = name;
    el.innerHTML = buildScreenHtml(name, params);
    attachScrollObserver(el);
    bindScreenWidgets(el);
    return el;
  }

  const rootNodes = {};
  const ROOTS = ['home', 'zone', 'match', 'me'];
  function ensureRootNode(name) {
    if (!rootNodes[name]) rootNodes[name] = createScreenEl(name);
    return rootNodes[name];
  }

  function clearSubsImmediate() {
    state.subStack.forEach(item => item.el.remove());
    state.subStack = [];
  }

  function currentTopEl() {
    if (state.subStack.length) return state.subStack[state.subStack.length - 1].el;
    return ensureRootNode(state.currentRoot);
  }

  function switchTab(tab) {
    closeSheet();
    clearSubsImmediate();
    host.innerHTML = '';
    const node = ensureRootNode(tab);
    node.classList.remove('push-exit', 'pop-exit', 'push-enter');
    node.style.pointerEvents = '';
    node.style.animation = '';
    node.removeAttribute('inert');
    node.removeAttribute('aria-hidden');
    host.appendChild(node);
    state.currentRoot = tab;
    tabbarLayer.classList.remove('hidden');
    $$('.tab-item').forEach(b => b.classList.toggle('active', b.dataset.tab === tab));
    positionTabLens();
    updateInspector(tab);
  }

  function push(route, params = {}) {
    const under = currentTopEl();
    under.classList.remove('pop-enter');
    under.classList.add('push-exit');
    under.style.pointerEvents = 'none';
    under.setAttribute('inert', '');
    under.setAttribute('aria-hidden', 'true');
    const el = createScreenEl(route, params);
    el.classList.add('push-enter');
    host.appendChild(el);
    setTimeout(() => el.classList.remove('push-enter'), 360);
    state.subStack.push({ name: route, params, el });
    tabbarLayer.classList.add('hidden');
    updateInspector(route, params);
    if (route === 'search') setTimeout(() => $('#search-input', el)?.focus(), 380);
  }

  function pop() {
    if (sheetLayer.classList.contains('open')) { closeSheet(); return; }
    if (!state.subStack.length) return;
    const top = state.subStack.pop();
    top.el.style.pointerEvents = 'none';
    top.el.classList.remove('push-enter');
    top.el.classList.add('pop-exit');
    setTimeout(() => top.el.remove(), 350);

    const under = state.subStack.length ? state.subStack[state.subStack.length - 1].el : ensureRootNode(state.currentRoot);
    under.classList.remove('push-exit');
    under.style.pointerEvents = '';
    under.removeAttribute('inert');
    under.removeAttribute('aria-hidden');
    under.style.animation = 'none';
    void under.offsetWidth;
    under.style.animation = 'popIn .32s cubic-bezier(.22,.9,.24,1)';
    setTimeout(() => {
      if (!state.subStack.length || state.subStack[state.subStack.length - 1].el === under) {
        under.style.animation = '';
      }
    }, 360);
    if (!state.subStack.length) {
      tabbarLayer.classList.remove('hidden');
      if (state.currentRoot === 'match') refreshScreenEl(ensureRootNode('match'), 'match');
    }
    const nextName = state.subStack.length ? state.subStack[state.subStack.length - 1].name : state.currentRoot;
    const nextParams = state.subStack.length ? state.subStack[state.subStack.length - 1].params : {};
    updateInspector(nextName, nextParams);
  }

  function openFromPanel(route, extraParams) {
    closeSheet();
    if (ROOTS.includes(route)) { switchTab(route); return; }
    clearSubsImmediate();
    host.innerHTML = '';
    const rootEl = ensureRootNode(state.currentRoot);
    host.appendChild(rootEl);
    tabbarLayer.classList.add('hidden');
    let params = {};
    if (route === 'thread') params = { id: 't4' };
    if (route === 'matchDetail') { state.matchSeg = 'winprob'; params = { id: 'nba-gsw-dal' }; }
    Object.assign(params, extraParams || {});
    push(route, params);
    rootEl.classList.add('push-exit');
    rootEl.style.pointerEvents = 'none';
    // Mark pushed item's underlying explicitly so pop restores cleanly
    state.subStack[state.subStack.length - 1].fromRoot = true;
  }

  function refreshScreenEl(el, name, params = {}) {
    const sc = $('[data-scroll-owner]', el);
    const top = sc ? sc.scrollTop : 0;
    el.innerHTML = buildScreenHtml(name, params);
    attachScrollObserver(el);
    bindScreenWidgets(el);
    const nsc = $('[data-scroll-owner]', el);
    if (nsc) nsc.scrollTop = top;
  }

  function refreshCurrent() {
    if (state.subStack.length) {
      const top = state.subStack[state.subStack.length - 1];
      refreshScreenEl(top.el, top.name, top.params);
    } else {
      const node = ensureRootNode(state.currentRoot);
      refreshScreenEl(node, state.currentRoot);
    }
  }


  function positionTabLens() {
    const active = $('.tab-item.active');
    const lens = $('#tab-lens');
    if (!active || !lens) return;
    lens.style.width = (active.offsetWidth + 8) + 'px';
    lens.style.transform = `translateX(${active.offsetLeft - 4}px)`;
  }

  function positionSegLens() {
    const bar = $('#match-seg');
    if (!bar) return;
    const active = $('button.active', bar) || $('button', bar);
    const lens = $('#match-seg-lens');
    if (!active || !lens) return;
    lens.style.width = active.offsetWidth + 'px';
    lens.style.transform = `translateX(${active.offsetLeft - 2}px)`;
  }

  function positionChannelLens() {
    const active = $('#channel-scroll .channel-btn.active');
    const lens = $('#channel-lens');
    const wrap = $('#channel-scroll');
    if (!active || !lens || !wrap) return;
    lens.style.width = active.offsetWidth + 'px';
    lens.style.transform = `translateX(${active.offsetLeft - 4}px)`;
  }

  // ---------- Inspector Specs ----------
  const INSPECT = {
    home: {
      title: '首页 · 紧凑信息流',
      desc: '参考虎扑/Huzai 信息流密度：左侧两行标题 + 一行摘要 + 点亮/评论/板块 meta，右侧 100×76 小缩略图；无图帖子不撑空高。外层仍用 iOS 27 液态玻璃材质。',
      tips: ['对比一屏可看到的帖子数量（约 4～5 条）', '点击顶部频道胶囊（推荐 / 热帖 / 步行街…）筛选', '点击任意紧凑卡片进入帖子详情', '点右上角「+」打开发帖玻璃弹层'],
      tokens: [['卡片内边距', '12dp'], ['卡片圆角 / 间距', '18dp / 8dp'], ['标题字号', '15sp SemiBold / 21 行高 · 2行'], ['缩略图', '100×76dp · R10'], ['摘要', '13sp · 单行'], ['meta 行', '12sp · 金色点亮图标']],
      note: 'Android 落地：有图卡文字列 heightIn(min=76.dp) 让 meta 与缩略图底对齐；无图卡不套最小高度。图片加载 CDN 缩略图（小尺寸参数），避免列表拉原图。'
    },
    zone: {
      title: '专区 · 板块聚合',
      desc: '上方是我的常用专区玻璃图标矩阵，下方采用苹果 Inset Grouped 风格把同类板块收进单张悬浮玻璃卡，用发丝分割线分隔。',
      tips: ['在顶部搜索框输入「湖人」「LPL」实时过滤', '点击任意专区行进入该专区帖子流', '点击右上角「+」快速在该板块发帖'],
      tokens: [['常用图标容器', '50dp / R17'], ['分组卡圆角', '26dp'], ['行高 / 内边距', '60dp / 13×16dp'], ['分割线', '0.5dp hairline'], ['搜索胶囊', '44dp 全胶囊']],
      note: '专区列表属于静态配置数据，非常适合分组 Inset Glass Card；图标本身用高饱和渐变 + 内高光，保证在模糊背景上清晰可辨。'
    },
    match: {
      title: '比赛 · 横向对阵 + 胜率',
      desc: '改为 Huzai MatchCard 横向对阵结构：两队分置左右（圆形队标在两侧镜像对称），中间放比分与时间状态，下方保留赛事说明并内嵌 ESPN 胜率条。',
      tips: ['对比左右镜像的球队槽位与中间比分列', '看左侧回放场次的实时胜率条随状态变化', '点击「湖人 vs 76人」查看赛前胜率卡详情', '点击无胜率的凯尔特人卡片看降级形态'],
      tokens: [['比赛卡内边距 / 圆角', '14dp / 20dp'], ['队标尺寸', '32dp 圆形'], ['队名字号', '15sp（胜方加粗）'], ['中间比分', '20sp Bold 单行'], ['状态行', '11sp（进行中主题色）'], ['胜率内嵌块', '14dp 圆角 · 半透明填充']],
      note: '严格遵循「玻璃不叠玻璃」：卡片本身是玻璃，内部胜率块只用 var(--inner-fill) 半透明填充，不再跑第二次 backdrop blur。'
    },
    me: {
      title: '我的 · 个人中心',
      desc: '个人资料卡 + 四宫格未读消息玻璃卡 + 两组 iOS 分组功能卡。红点角标在玻璃表面保持高对比度。',
      tips: ['点击「私信」（紫色纸飞机图标）进入会话列表', '点击「外观与液态玻璃」调节材质参数', '在左侧控制面板关闭「模拟已登录账号」查看未登录态'],
      tokens: [['头像尺寸', '64dp（主页卡）'], ['消息图标容器', '44dp / R15'], ['角标颜色', '#FF3B30 系统红'], ['分组标题', '12sp Medium']],
      note: '登录采用官方 WebView Cookie 接管，凭据仅存本机；与「关于」页一起明确标注非官方第三方客户端。'
    },
    thread: {
      title: '帖子详情 · 互动与楼中楼',
      desc: '主贴、投票、楼层回复分别作为独立悬浮玻璃卡片；底部悬浮操作条承载输入胶囊与点亮/收藏/分享。',
      tips: ['在投票卡选择选项后点「投票」，百分比条会展开', '点击任意回复右侧「亮 💡」按钮加亮', '点击底部「说点啥」弹出液态玻璃回复框', '点击作者右侧「+ 关注」切换关注状态'],
      tokens: [['正文字号', '16sp / 1.72 行高'], ['主贴内边距', '18dp'], ['回复卡内边距', '14×15dp'], ['操作底栏', '58dp / 全胶囊'], ['底部避让', '96dp']],
      note: '正文保留虎扑 HTML 图文保序解析与表情替换（纯 Compose 渲染）；视频帖保留 Media3 内核并悬浮玻璃控制条。'
    },
    board: {
      title: '专区帖子流',
      desc: '从专区列表或常用图标点入的二级页面，顶部显示专区信息与加入按钮，下方复用信息流玻璃卡。',
      tips: ['点击「+ 加入专区」切换加入状态', '点击卡片进入帖子详情', '按 Esc 或左上角返回键回到专区列表'],
      tokens: [['二级顶栏按钮', '38dp 圆 · L2'], ['分区胶囊间距', '8dp'], ['信息流复用', '与首页同一 FeedCard']],
      note: '所有二级页面共享同一套返回路由栈与右滑推入/视差缩放转场，不使用全局 Overlay 计数器。'
    },
    matchDetail: {
      title: '比赛详情 · 胜率联动',
      desc: '比分牌 Hero 卡新增常驻胜率速览条；首段默认「胜率走势」展示真实 ESPN 胜率曲线、关键时刻胶囊和可拖动时间轴，比分牌与胜率实时同步。',
      tips: ['拖动胜率图下方的滑块，观察大比分、节次、节次得分表和胜率同步变化', '直接在曲线图上按住左右滑动查看任意回合', '点击关键时刻胶囊跳转波段，或点「跳至终场」核对真实终场比分', '切换到「数据统计 / 文字实录」时胜率速览条仍常驻比分牌'],
      tokens: [['分段控件', 'Large 48dp 高'], ['滑块透镜', '44dp 高 · 2dp 边距'], ['胜率曲线高', '150dp'], ['来源标识', 'ESPN 角标 + 免责小注']],
      note: 'Android 落地：Compose Canvas 自绘胜率曲线（仅一条 Path + 网格），拖动只更新光标与数值状态，不重新触发 Backdrop 采样。'
    },
    search: {
      title: '全局搜索',
      desc: '返回圆钮 + 玻璃搜索胶囊 + 取消按钮组成轻量悬浮顶栏，内容区提供热搜标签与历史搜索。',
      tips: ['在输入框输入「湖人」「LPL」「预算」实时过滤', '点击热搜标签快速填入并搜索', '点击搜索结果卡片进入帖子详情'],
      tokens: [['搜索框高度', '46dp'], ['搜索热词胶囊', '34dp'], ['输入法避让', 'WindowInsets.ime']],
      note: '搜索请求带防抖（300ms）与请求取消（协程 Job 取消），避免快速输入时旧响应覆盖新结果。'
    },
    messages: {
      title: '消息与私信',
      desc: '通知入口与私信会话分组展示，未读数以高对比系统红胶囊呈现。',
      tips: ['点击「洛城老球迷」会话进入聊天页', '点击右上角对勾可模拟全部已读'],
      tokens: [['会话头像', '44dp 圆形'], ['未读角标', '18dp 高胶囊'], ['时间字号', '11sp Footnote']],
      note: '消息未读角标复用消息中心接口，仅在进入「我的」或切回前台时按策略刷新。'
    },
    chat: {
      title: '私信聊天',
      desc: '聊天页是液态玻璃最出彩的场景之一：对方消息是半透明磨砂气泡，自己的消息是主题色高光玻璃气泡，悬浮于氛围光背景上。',
      tips: ['在底部输入框输入任意文字，按回车或发送键发出消息', '观察新气泡弹出与列表自动滚到底部'],
      tokens: [['气泡最大宽度', '76%'], ['气泡圆角', '22dp（尾角 7dp）'], ['输入胶囊', '42dp 高'], ['发送按钮', '42dp 主题色圆钮']],
      note: '消息气泡使用普通半透明渐变即可，无需每条气泡都跑 backdrop blur——聊天列表滑动帧率优先。'
    },
    appearance: {
      title: '外观与液态玻璃材质',
      desc: '集中管理浅色/深色玻璃、主题强调色、模糊半径与通透度，以及动态壁纸开关。',
      tips: ['直接拖动模糊半径滑块感受实时变化', '切换 5 种主题色观察全局透镜与按钮联动', '开启/关闭左侧「模拟已登录」查看「我的」页差异'],
      tokens: [['模糊半径范围', '12–44px'], ['通透度范围', '35%–85%'], ['L1 默认填充', '58% Alpha'], ['L2 默认填充', '42% Alpha']],
      note: 'Android 13+ 支持完整 blur + lens 折射；API 31–32 仅 blur；更低版本或关闭特效时退回高 Alpha 纯色半透明表面。'
    },
    user: {
      title: '用户个人主页',
      desc: '头像资料与四格数据统计整合在一张玻璃资料卡内，下方用分段胶囊区分发帖与回帖。',
      tips: ['点击右上角分享查看玻璃分享弹层', '点击「+ 关注」切换关注状态'],
      tokens: [['资料头像', '64dp'], ['统计数字', '18sp Tabular Nums'], ['资料卡圆角', '26dp']],
      note: '个人主页数据包含发帖/回帖/推荐/收藏列表（按登录权限展示「收藏」入口）。'
    }
  };

  function updateInspector(route, params = {}) {
    const info = INSPECT[route] || INSPECT.home;
    $('#insp-title').textContent = info.title;
    $('#insp-desc').textContent = info.desc;
    $('#insp-tips').innerHTML = info.tips.map(t => `<li>${t}</li>`).join('');
    $('#insp-tokens').innerHTML = info.tokens.map(t => `<div class="token-line"><span>${t[0]}</span><b>${t[1]}</b></div>`).join('');
    $('#insp-note').textContent = info.note;

    $$('#panel-nav-root .nav-item').forEach(b => b.classList.toggle('active', b.dataset.nav === route));
    $$('#panel-nav-sub .nav-item').forEach(b => b.classList.toggle('active', b.dataset.nav === route));
    const sel = $('#mobile-page-select');
    if (sel && Array.from(sel.options).some(o => o.value === route)) sel.value = route;
  }

  // ---------- Sheets & Toast ----------
  let toastTimer = null;
  function showToast(msg) {
    const hostEl = $('#toast-layer');
    hostEl.innerHTML = `<div class="toast-pill">${msg}</div>`;
    const pill = $('.toast-pill', hostEl);
    requestAnimationFrame(() => pill.classList.add('show'));
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => {
      pill.classList.remove('show');
      setTimeout(() => { if (hostEl.contains(pill)) hostEl.innerHTML = ''; }, 350);
    }, 2100);
  }

  function openSheet(innerHtml) {
    sheetLayer.innerHTML = `<div class="sheet-scrim" data-action="close-sheet"></div><div class="sheet-panel"><div class="sheet-grabber"></div>${innerHtml}</div>`;
    sheetLayer.classList.add('open');
  }

  function closeSheet() {
    if (!sheetLayer.classList.contains('open')) return;
    sheetLayer.classList.remove('open');
    setTimeout(() => { if (!sheetLayer.classList.contains('open')) sheetLayer.innerHTML = ''; }, 400);
  }

  function openComposerSheet() {
    openSheet(`
      <div class="sheet-title">发布新帖</div>
      <div class="chip-scroll" style="padding-bottom:10px">
        <button class="glass-chip active" data-action="sheet-chip">湖人专区</button>
        <button class="glass-chip" data-action="sheet-chip">步行街</button>
        <button class="glass-chip" data-action="sheet-chip">篮球讨论</button>
      </div>
      <div class="field-box"><input placeholder="填写一个吸引人的标题…" /></div>
      <div class="field-box"><textarea placeholder="分享你的观点、战报或见闻…（支持表情、图片、投票）"></textarea></div>
      <div style="display:flex;align-items:center;gap:14px;margin:6px 2px 4px">
        <button class="bar-icon-btn" data-action="toast" data-msg="添加图片 / 动图（Coil 预览）">${icon('image')}</button>
        <button class="bar-icon-btn" data-action="toast" data-msg="添加投票选项（最多 20 项）">${icon('sliders')}</button>
        <span style="font-size:12px;color:#687080;margin-left:auto">草稿自动保存</span>
      </div>
      <button class="primary-glass-btn" data-action="publish-sheet">发布帖子</button>`);
  }

  function openReplySheet(user = '') {
    openSheet(`
      <div class="sheet-title">${user ? '回复 @' + user : '发表回复'}</div>
      <div class="field-box"><textarea style="height:110px" placeholder="${user ? '回复 @' + user + '：' : '友善交流，理性讨论…'}" autofocus></textarea></div>
      <div style="display:flex;align-items:center;gap:10px;margin:4px 2px 8px;color:#687080;font-size:12px">
        <span style="background:rgba(255,176,32,.2);color:#b26a00;padding:3px 8px;border-radius:8px;font-weight:700">doge</span>
        <span style="background:rgba(255,176,32,.2);color:#b26a00;padding:3px 8px;border-radius:8px;font-weight:700">亮</span>
        <span style="background:rgba(255,176,32,.2);color:#b26a00;padding:3px 8px;border-radius:8px;font-weight:700">吃瓜</span>
        <span style="margin-left:auto">草稿已保存</span>
      </div>
      <button class="primary-glass-btn" data-action="publish-sheet" data-reply="1">发送回复</button>`);
  }

  function openShareSheet() {
    const items = [
      ['微信好友', '#07c160', 'chat'], ['生成海报', '#5e5ce6', 'image'], ['复制链接', '#0a84ff', 'share'], ['浏览器打开', '#8e8e93', 'search']
    ];
    openSheet(`
      <div class="sheet-title">分享</div>
      <div class="fav-grid" style="padding:6px 0 14px">
        ${items.map(i => `<div class="fav-item" data-action="share-done"><div class="fav-ico" style="background:${i[1]};color:#fff">${icon(i[2])}</div><span>${i[0]}</span></div>`).join('')}
      </div>`);
  }

  function openAboutSheet() {
    openSheet(`
      <div class="sheet-title">关于虎JRs</div>
      <p style="font-size:13.5px;line-height:1.75;color:inherit;opacity:.75">虎JRs（com.hujrs.app）是非官方虎扑社区第三方客户端，与虎扑官方无任何关联。所有内容版权归虎扑及原作者所有，禁止任何商业用途。</p>
      <div style="padding:12px 14px;border-radius:16px;background:rgba(120,130,160,.12);font-size:12.5px;line-height:1.7;margin:12px 0">
        <b>开源与致谢</b><br/>· UI：Kotlin + Jetpack Compose + Kyant Backdrop（Apache-2.0）<br/>· 数据接口研究参考 Huzai（GPL-3.0），衍生代码遵循 GPL-3.0 开源<br/>· 登录凭据仅保存在本机，无统计埋点 SDK
      </div>
      <button class="ghost-glass-btn" data-action="close-sheet">知道了</button>`);
  }

  function openLoginSheet() {
    openSheet(`
      <div class="sheet-title">虎扑账号登录</div>
      <div style="border-radius:22px;padding:20px 16px;background:rgba(255,255,255,.65);border:1px solid rgba(0,0,0,.06);text-align:center;margin-bottom:14px;color:#1b2233">
        <div style="width:44px;height:44px;border-radius:12px;margin:0 auto 10px;background:linear-gradient(135deg,#ff6b5e,#d92d20);display:grid;place-items:center;color:#fff;font-weight:800;font-size:20px">虎</div>
        <div style="font-weight:700;font-size:15px">官方 H5 登录页（WebView）</div>
        <div style="font-size:12px;color:#687080;margin-top:5px">bbs.hupu.com 官方登录 · 支持账号密码与扫码</div>
      </div>
      <p style="font-size:12px;line-height:1.65;color:inherit;opacity:.7">登录成功后自动提取本域 Cookie 完成会话接管，不经过任何第三方服务器。</p>
      <button class="primary-glass-btn" data-action="do-login">模拟登录成功</button>`);
  }

  function openMaterialDemoSheet() {
    openSheet(`
      <div class="sheet-title">液态玻璃底部弹层</div>
      <p style="font-size:13px;line-height:1.65;color:inherit;opacity:.72">用于发帖、回复、分享、筛选器与二次确认。背景磨砂压暗，弹层本身使用高通透折射材质。</p>
      <div class="inset-card" style="background:rgba(120,130,160,.1);border-radius:20px;padding:4px 14px;margin:14px 0">
        <div class="inset-row" style="padding-left:0;padding-right:0;border-color:rgba(120,130,160,.15)"><div class="row-main"><div class="row-title" style="color:inherit">开启进球震动反馈</div></div><button class="liquid-switch on" data-action="switch-self"></button></div>
        <div class="inset-row" style="padding-left:0;padding-right:0;border-color:rgba(120,130,160,.15)"><div class="row-main"><div class="row-title" style="color:inherit">自动播放赛程预告视频</div></div><button class="liquid-switch" data-action="switch-self"></button></div>
      </div>
      <button class="primary-glass-btn" data-action="close-sheet">完成</button>`);
  }

  // ---------- Global Event Delegation ----------
  app.addEventListener('click', e => {
    const el = e.target.closest('[data-action]');
    if (!el) return;
    const a = el.dataset.action;
    switch (a) {
      case 'pop': pop(); break;
      case 'push': {
        const route = el.dataset.route;
        const params = {};
        if (el.dataset.id) params.id = el.dataset.id;
        if (el.dataset.name) params.name = el.dataset.name;
        push(route, params);
        break;
      }
      case 'home-channel': {
        state.homeChannel = Number(el.dataset.idx);
        $$('#channel-scroll .channel-btn').forEach((b, i) => b.classList.toggle('active', i === state.homeChannel));
        positionChannelLens();
        const rootEl = ensureRootNode('home');
        const sc = $('[data-scroll-owner]', rootEl);
        const scrollY = sc ? sc.scrollTop : 0;
        refreshScreenEl(rootEl, 'home');
        positionChannelLens();
        const nsc = $('[data-scroll-owner]', rootEl);
        if (nsc) nsc.scrollTop = state.homeChannel > 1 ? 0 : scrollY;
        break;
      }
      case 'match-date': {
        state.matchDate = Number(el.dataset.idx);
        $$('.date-cell').forEach((d, i) => d.classList.toggle('active', i === state.matchDate));
        break;
      }
      case 'match-sport': {
        state.matchSport = el.dataset.sport;
        const scroller = el.closest('.screen-scroll');
        $$('.glass-chip', el.parentElement).forEach(c => c.classList.toggle('active', c === el));
        $('#match-groups', scroller).innerHTML = matchGroupsHtml();
        break;
      }
      case 'match-seg': {
        state.matchSeg = el.dataset.seg;
        const segBar = $('#match-seg');
        $$('button', segBar).forEach(b => b.classList.toggle('active', b === el));
        positionSegLens();
        const topSub = state.subStack[state.subStack.length - 1];
        const m = findMatch(topSub?.params?.id || 'nba-gsw-dal');
        $('#match-seg-content').innerHTML = matchSegContent(m);
        bindScreenWidgets($('#match-seg-content'));
        break;
      }
      case 'light-card': {
        const nowLit = !el.classList.contains('lit');
        el.classList.toggle('lit', nowLit);
        const b = $('b', el);
        if (b && !b.textContent.includes('w')) b.textContent = Math.max(0, Number(b.textContent) + (nowLit ? 1 : -1));
        break;
      }
      case 'light': {
        const nowLit = el.classList.toggle('lit');
        const s = $('span', el);
        if (s) s.textContent = Number(s.textContent) + (nowLit ? 1 : -1);
        break;
      }
      case 'light-bar':
        el.classList.toggle('lit');
        showToast(el.classList.contains('lit') ? '已点亮主贴' : '已取消点亮');
        break;
      case 'bookmark':
        el.classList.toggle('lit');
        showToast(el.classList.contains('lit') ? '已加入收藏' : '已取消收藏');
        break;
      case 'follow':
        el.classList.toggle('followed');
        el.textContent = el.classList.contains('followed') ? '已关注' : '+ 关注';
        break;
      case 'board-join':
        el.classList.toggle('followed');
        el.textContent = el.classList.contains('followed') ? '已加入' : '+ 加入专区';
        showToast(el.classList.contains('followed') ? '已加入专区，可在「我的专区」中找到' : '已移出常用专区');
        break;
      case 'poll-select':
        if (state.pollVoted) break;
        $$('#poll-card .poll-opt').forEach(o => o.classList.remove('chosen'));
        el.classList.add('chosen');
        state.pollChoice = Number(el.dataset.idx);
        break;
      case 'poll-vote': {
        if (state.pollChoice === null) { showToast('请先选择一个选项再投票'); break; }
        state.pollVoted = true;
        $$('#poll-card .poll-opt').forEach((opt, i) => {
          $('.poll-fill', opt).style.width = opt.dataset.pct + '%';
          $('.poll-pct', opt).style.opacity = '1';
          if (i === state.pollChoice) opt.style.borderColor = 'var(--accent)';
        });
        el.textContent = '已投票 · 查看结果中';
        el.disabled = true;
        showToast('投票成功！结果已实时更新');
        break;
      }
      case 'expand-sub': {
        const extra = $('#extra-sub');
        const open = extra.style.display !== 'none';
        extra.style.display = open ? 'none' : 'block';
        el.textContent = open ? '展开更多楼中楼对话 ›' : '收起楼中楼对话 ∧';
        break;
      }
      case 'search-tag': {
        const input = $('#search-input');
        if (input) input.value = el.dataset.q;
        $('#search-results').innerHTML = searchResultsHtml(el.dataset.q);
        break;
      }
      case 'theme-set':
        state.theme = el.dataset.theme;
        applyAppearance();
        refreshCurrent();
        break;
      case 'accent-set':
        state.accent = el.dataset.color;
        state.accentRgb = hexToRgb(state.accent);
        applyAppearance();
        refreshCurrent();
        break;
      case 'toggle-motion-inapp':
        state.motion = !state.motion;
        applyAppearance();
        el.classList.toggle('on', state.motion);
        break;
      case 'switch-self':
        el.classList.toggle('on');
        break;
      case 'sheet-chip':
        $$('.sheet-panel .glass-chip').forEach(c => c.classList.remove('active'));
        el.classList.add('active');
        break;
      case 'wp-jump': updateWpPosition(Number(el.dataset.idx)); break;
      case 'wp-jump-end': { const pts = espnData().replayGame.points; updateWpPosition(pts.length - 1); break; }
      case 'compose': openComposerSheet(); break;
      case 'reply-sheet': openReplySheet(); break;
      case 'reply-to': openReplySheet(el.dataset.user); break;
      case 'share-sheet': openShareSheet(); break;
      case 'about-sheet': openAboutSheet(); break;
      case 'login-sheet': openLoginSheet(); break;
      case 'close-sheet': closeSheet(); break;
      case 'publish-sheet':
        closeSheet();
        showToast(el.dataset.reply ? '回复已发送（原型演示）' : '帖子发布成功（原型演示）');
        break;
      case 'share-done':
        closeSheet();
        showToast('已调起分享（原型演示）');
        break;
      case 'do-login':
        state.loggedIn = true;
        applyAppearance();
        if (rootNodes.me) refreshScreenEl(rootNodes.me, 'me');
        closeSheet();
        showToast('登录成功，Cookie 已安全保存在本机');
        break;
      case 'send-chat': sendChatMessage(); break;
      case 'toast':
        showToast(el.dataset.msg || '演示提示');
        break;
    }
  });

  app.addEventListener('input', e => {
    const el = e.target.closest('[data-input]');
    if (!el) return;
    switch (el.dataset.input) {
      case 'zone-search':
        state.zoneSearch = el.value;
        $('#zone-groups').innerHTML = boardRowsHtml(boardData.groups);
        break;
      case 'global-search':
        $('#search-results').innerHTML = searchResultsHtml(el.value);
        break;
      case 'blur-amt':
        state.blur = Number(el.value);
        applyAppearance();
        $('#inpage-blur-label').textContent = state.blur + 'px';
        break;
      case 'alpha-amt':
        state.alpha = Number(el.value);
        applyAppearance();
        $('#inpage-alpha-label').textContent = state.alpha + '%';
        break;
      case 'wp-slider': {
        const frac = Number(el.value) / 1000;
        updateWpPosition(nearestIdxForMinute(frac * 48));
        break;
      }
    }
  });

  function sendChatMessage() {
    const input = $('#chat-input');
    if (!input || !input.value.trim()) return;
    const text = input.value.trim().replace(/[<>&"]/g, s => ({ '<': '&lt;', '>': '&gt;', '&': '&amp;', '"': '&quot;' }[s]));
    const list = $('#chat-list');
    list.insertAdjacentHTML('beforeend', chatBubbleHtml(true, text));
    input.value = '';
    const sc = $('#chat-scroll');
    requestAnimationFrame(() => { sc.scrollTo({ top: sc.scrollHeight, behavior: 'smooth' }); });
  }

  app.addEventListener('keydown', e => {
    if (e.key === 'Enter' && e.target.id === 'chat-input') { e.preventDefault(); sendChatMessage(); }
  });

  $$('#tabbar .tab-item').forEach(b => b.addEventListener('click', () => switchTab(b.dataset.tab)));

  // Left & Right showcase controls
  $$('#panel-nav-root .nav-item, #panel-nav-sub .nav-item').forEach(b => b.addEventListener('click', () => openFromPanel(b.dataset.nav)));
  $$('#panel-theme-seg button').forEach(b => b.addEventListener('click', () => {
    state.theme = b.dataset.theme;
    applyAppearance();
    const top = state.subStack.length ? state.subStack[state.subStack.length - 1] : null;
    if (top && top.name === 'appearance') refreshCurrent();
  }));
  $('#glass-blur').addEventListener('input', e => { state.blur = Number(e.target.value); applyAppearance(); });
  $('#glass-alpha').addEventListener('input', e => { state.alpha = Number(e.target.value); applyAppearance(); });
  $$('#accent-swatches .swatch').forEach(s => s.addEventListener('click', () => {
    state.accent = s.dataset.color; state.accentRgb = hexToRgb(state.accent);
    applyAppearance();
    const top = state.subStack.length ? state.subStack[state.subStack.length - 1] : null;
    if (top && top.name === 'appearance') refreshCurrent();
  }));
  $('#toggle-motion').addEventListener('click', () => { state.motion = !state.motion; applyAppearance(); });
  $('#toggle-login').addEventListener('click', () => {
    state.loggedIn = !state.loggedIn; applyAppearance();
    if (rootNodes.me) refreshScreenEl(rootNodes.me, 'me');
    if (state.currentRoot === 'me' && !state.subStack.length) refreshScreenEl(rootNodes.me, 'me');
    showToast(state.loggedIn ? '已切换为登录态演示' : '已切换为未登录态演示');
  });
  $('#btn-open-sheet').addEventListener('click', openMaterialDemoSheet);
  $('#mobile-theme-btn').addEventListener('click', () => {
    state.theme = state.theme === 'light' ? 'dark' : 'light';
    applyAppearance();
  });
  $('#mobile-page-select').addEventListener('change', e => openFromPanel(e.target.value));

  document.addEventListener('keydown', e => {
    if (e.key === 'Escape') { e.preventDefault(); pop(); return; }
    const tag = (e.target.tagName || '').toLowerCase();
    if (tag === 'input' || tag === 'textarea') return;
    const map = { '1': 'home', '2': 'zone', '3': 'match', '4': 'me' };
    if (map[e.key]) switchTab(map[e.key]);
  });

  function fitPhone() {
    const phone = $('#phone');
    if (window.innerWidth <= 820) { phone.style.zoom = ''; return; }
    const sideW = 286 + (window.innerWidth > 1180 ? 286 : 0);
    const availW = window.innerWidth - sideW - 36;
    const availH = window.innerHeight - 36;
    const scale = Math.max(0.55, Math.min(1, availW / 390, availH / 844));
    phone.style.zoom = scale;
  }
  window.addEventListener('resize', () => { fitPhone(); positionTabLens(); positionChannelLens(); });

  // Boot
  const qs = new URLSearchParams(location.search);
  if (qs.get('theme') === 'dark') state.theme = 'dark';
  applyAppearance();
  if (window.ESPN_DEMO_DATA) state.wpIndex = nearestIdxForMinute(9.17);
  const initPage = qs.get('page');
  if (initPage && initPage !== 'home') openFromPanel(initPage, qs.get('matchId') ? { id: qs.get('matchId') } : undefined);
  else switchTab(initPage || 'home');
  const sh = qs.get('sheet');
  if (sh === 'compose') openComposerSheet();
  else if (sh === 'material') openMaterialDemoSheet();
  else if (sh === 'login') openLoginSheet();
  fitPhone();
  setTimeout(() => { positionTabLens(); positionChannelLens(); }, 60);
})();
