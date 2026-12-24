let __uid = 0;
const uid = (p) => `${p}_${++__uid}`;
const TAU = Math.PI * 2;
const LOOP_V2 = 4000;

/* ---------- SVG ornaments ---------- */
function svgSantaHat() {
  const g = uid('sh');
  return `<svg viewBox="0 0 44 36" width="100%" height="100%">
    <defs><linearGradient id="${g}" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stop-color="#FF5A4E"/><stop offset="100%" stop-color="#D42224"/></linearGradient></defs>
    <path d="M8,25 C9,12 22,3 38,6 C32,11 30,18 33,25 Z" fill="url(#${g})" stroke="#B81D1D" stroke-width="1"/>
    <path d="M22,10 C27,9 33,8 38,6 C32,11 30,18 33,25 L24,25 C24,18 23,14 22,10 Z" fill="#8F1414" opacity=".28"/>
    <rect x="4" y="23" width="32" height="9" rx="4.5" fill="#FFFFFF" stroke="#D5DCE8" stroke-width="1.2"/>
    <circle cx="38" cy="6" r="5" fill="#FFFFFF" stroke="#D5DCE8" stroke-width="1.2"/>
  </svg>`;
}

function svgFuSeal() {
  return `<svg viewBox="0 0 20 20" width="100%" height="100%">
    <circle cx="10" cy="10" r="9" fill="#D9232E" stroke="#F0C464" stroke-width="1.7"/>
    <text x="10" y="13.6" text-anchor="middle" font-size="9.6" font-weight="700" fill="#FBE3A6" font-family="'PingFang SC','Microsoft YaHei',sans-serif">福</text>
  </svg>`;
}

function svgPartyHat() {
  const g = uid('phg'), c = uid('phc');
  const cone = "M5,26 L17,3 Q18.5,0.5 20,3 L28,26 Z";
  return `<svg viewBox="0 0 32 35" width="100%" height="100%">
    <defs>
      <linearGradient id="${g}" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stop-color="#F8DC8A"/><stop offset="100%" stop-color="#E0AC3A"/></linearGradient>
      <clipPath id="${c}"><path d="${cone}"/></clipPath>
    </defs>
    <path d="${cone}" fill="url(#${g})"/>
    <g clip-path="url(#${c})">
      <path d="M0,14 L32,6 L32,11 L0,19 Z" fill="#2F7CF6"/>
      <path d="M0,22 L32,14 L32,18 L0,26 Z" fill="#2F7CF6" opacity=".9"/>
    </g>
    <path d="${cone}" fill="none" stroke="#B9871E" stroke-opacity=".6" stroke-width=".9"/>
    <rect x="3" y="24.5" width="27" height="6.5" rx="3.2" fill="#FFFFFF" stroke="#D5DCE8" stroke-width="1"/>
    <circle cx="18.5" cy="3.2" r="3.8" fill="#FFFFFF" stroke="#D5DCE8" stroke-width="1"/>
  </svg>`;
}

function svgPumpkin() {
  return `<svg viewBox="0 0 22 22" width="100%" height="100%">
    <path d="M10,4 C10,1.5 13,1.5 13.5,3 L12,5.5" fill="#4D9B47" stroke="#35732F" stroke-width=".8"/>
    <ellipse cx="7.5" cy="12" rx="5.5" ry="6.5" fill="#E87119"/>
    <ellipse cx="14.5" cy="12" rx="5.5" ry="6.5" fill="#E87119"/>
    <ellipse cx="11" cy="12" rx="5" ry="7" fill="#FF9230"/>
    <polygon points="6.8,9.5 9,12 5.5,12" fill="#FFE066"/>
    <polygon points="15.2,9.5 16.5,12 13,12" fill="#FFE066"/>
    <path d="M6.5,14 L8.5,15.6 L10,14.5 L11.8,15.6 L14.5,14 L14,16.6 L8,16.6 Z" fill="#FFE066"/>
  </svg>`;
}

function svgMooncake() {
  return `<svg viewBox="0 0 22 22" width="100%" height="100%">
    <circle cx="11" cy="11" r="9.4" fill="#E7AC47" stroke="#B9781B" stroke-width="1.3"/>
    <circle cx="11" cy="11" r="6.8" fill="none" stroke="#B9781B" stroke-width="1.2" stroke-dasharray="2.2 1.3"/>
    <circle cx="11" cy="11" r="3.4" fill="#F6CE75" stroke="#B9781B" stroke-width=".9"/>
    <circle cx="11" cy="11" r="1.1" fill="#B9781B"/>
  </svg>`;
}

/* ---------- Top edge & chip SVGs ---------- */
function svgSnowTop(dark) {
  const fill = dark ? 'rgba(230,240,252,0.94)' : '#FFFFFF';
  const stroke = dark ? 'rgba(160,195,235,0.32)' : 'rgba(150,182,222,0.42)';
  return `<svg viewBox="0 0 360 12" preserveAspectRatio="none" width="100%" height="12">
    <path d="M0,0 L360,0 L360,4 C342,4 338,10 320,9 C300,8 296,5 274,6 C252,7 248,11 228,10 C208,9 204,6 182,7 C160,8 156,11 136,10 C114,9 110,5 90,6 C68,7 62,10 42,9 C22,8 14,6 0,7 Z" fill="${fill}"/>
    <path d="M0,7 C14,6 22,8 42,9 C62,10 68,7 90,6 C110,5 114,9 136,10 C156,11 160,8 182,7 C204,6 208,9 228,10 C248,11 252,7 274,6 C296,5 300,8 320,9 C338,10 342,4 360,4" fill="none" stroke="${stroke}" stroke-width="1"/>
  </svg>`;
}

function burstSvgRays(cx, cy, rIn, rOut, colors, n, sw) {
  let s = '';
  for (let i = 0; i < n; i++) {
    const a = (i / n) * TAU - Math.PI / 2;
    const x1 = cx + Math.cos(a) * rIn, y1 = cy + Math.sin(a) * rIn;
    const x2 = cx + Math.cos(a) * rOut, y2 = cy + Math.sin(a) * rOut;
    s += `<line x1="${x1.toFixed(2)}" y1="${y1.toFixed(2)}" x2="${x2.toFixed(2)}" y2="${y2.toFixed(2)}" stroke="${colors[i % colors.length]}" stroke-width="${sw}" stroke-linecap="round"/>`;
  }
  return s;
}

function svgMiniFirework() {
  return `<div style="position:absolute;left:50%;top:0;transform:translateX(-50%);width:24px;height:13px">
    <svg viewBox="0 0 28 15" width="24" height="13">
      ${burstSvgRays(14, 8, 1.6, 6.4, ['#E6B84C', '#E5342D'], 10, 1.3)}
      <circle cx="14" cy="8" r="1.3" fill="#E5342D"/>
    </svg></div>`;
}

function svgCornerBrackets(color) {
  const p = `<svg viewBox="0 0 20 14" width="20" height="13"><path d="M1.5,12 L1.5,6 Q1.5,1.5 6,1.5 L17,1.5" fill="none" stroke="${color}" stroke-opacity=".7" stroke-width="1.5" stroke-linecap="round"/></svg>`;
  return `<div style="position:absolute;left:4px;top:1px">${p}</div><div style="position:absolute;right:4px;top:1px;transform:scaleX(-1)">${p}</div>`;
}

function svgNYConfettiTop() {
  const rnd = mulberry32(2027);
  const cols = ['#E6B84C', '#3B8BFF', '#F04444', '#F3CF7A'];
  let r = '';
  for (let i = 0; i < 40; i++) {
    const x = 6 + rnd() * 348, y = 0.6 + rnd() * 5.2;
    const w = 2.2 + rnd() * 1.8, h = 1.4 + rnd() * 1.2, a = rnd() * 90;
    r += `<rect x="${(x - w / 2).toFixed(1)}" y="${(y - h / 2).toFixed(1)}" width="${w.toFixed(1)}" height="${h.toFixed(1)}" rx=".4" fill="${cols[i % 4]}" opacity=".78" transform="rotate(${a.toFixed(0)} ${x.toFixed(1)} ${y.toFixed(1)})"/>`;
  }
  return `<div style="position:absolute;top:0;left:0;right:0;height:7px"><svg viewBox="0 0 360 7" preserveAspectRatio="none" width="100%" height="7">${r}</svg></div>`;
}

function svgBatTop(dark) {
  const col = dark ? '#B79CFF' : '#6B46C8';
  return `<div style="position:absolute;left:50%;top:0;transform:translateX(-50%);width:88px;height:13px">
    <svg viewBox="0 0 88 14" width="88" height="13">
      <path d="M23,1 L23.8,4.2 L27,5 L23.8,5.8 L23,9 L22.2,5.8 L19,5 L22.2,4.2 Z" fill="#9B7BF5" opacity=".65"/>
      <path d="M65,1 L65.8,4.2 L69,5 L65.8,5.8 L65,9 L64.2,5.8 L61,5 L64.2,4.2 Z" fill="#9B7BF5" opacity=".65"/>
      <path d="M44,4 L42.6,1 L41.6,3.2 C37.5,0.6 32.5,2.2 28.5,0.4 C30,5.2 33.5,8.5 38,8 L39.5,10 L41.6,9.2 L44,11 L46.4,9.2 L48.5,10 L50,8 C54.5,8.5 58,5.2 59.5,0.4 C55.5,2.2 50.5,0.6 46.4,3.2 L45.4,1 Z" fill="${col}" opacity=".88"/>
    </svg></div>`;
}

function svgMoonCloudTop() {
  return `<div style="position:absolute;left:50%;top:0;transform:translateX(-50%);width:32px;height:13px">
    <svg viewBox="0 0 32 14" width="32" height="13">
      <circle cx="16" cy="6.5" r="6.5" fill="#F4D27A" opacity=".25"/>
      <circle cx="16" cy="6.5" r="4.6" fill="#F4D27A" stroke="#D9A441" stroke-width=".8"/>
      <path d="M4,10.5 Q7,7.5 10,10.5 Q12,8.8 13.5,10.5 L13.5,12 L4,12 Z" fill="#C8D6F2" opacity=".85"/>
      <path d="M18.5,11 Q21,8.5 24,10.5 Q26.5,8.5 29,10.5 L29,12.5 L18.5,12.5 Z" fill="#DCE6F8" opacity=".9"/>
    </svg></div>`;
}

function chipIcon(theme) {
  if (theme === 'xmas') return `<svg viewBox="0 0 16 16"><path d="M8,1 L12,6 L9.5,6 L13,10.5 L3,10.5 L6.5,6 L4,6 Z" fill="#2BA36B"/><rect x="7" y="10.5" width="2" height="3" rx=".5" fill="#9B5A2E"/><circle cx="8" cy="3.2" r="1" fill="#FF5B52"/></svg>`;
  if (theme === 'spring') return `<svg viewBox="0 0 16 16">${burstSvgRays(8, 8, 1.5, 6.5, ['#D9A441', '#E5342D'], 10, 1.3)}<circle cx="8" cy="8" r="1.4" fill="#E5342D"/></svg>`;
  if (theme === 'ny') return `<svg viewBox="0 0 16 16"><path d="M2,13 L9,4 L13,8 L4,15 Z" fill="#E6B84C" stroke="#B9871E" stroke-width=".7"/><path d="M3,12 L5.2,12.2 M5.5,9.5 L7.8,9.8 M8,6.5 L10.5,6.8" stroke="#2F7CF6" stroke-width="1.1"/><circle cx="12" cy="2.5" r="1.1" fill="#F04444"/><circle cx="14" cy="5" r="1" fill="#2F7CF6"/><path d="M11,0.5 L11.8,1.5 M14.5,1.5 L13.5,2.5" stroke="#E6B84C" stroke-width="1.2" stroke-linecap="round"/></svg>`;
  if (theme === 'halloween') return `<svg viewBox="0 0 16 16"><g transform="scale(0.727)">${svgPumpkin().replace(/<svg[^>]*>|<\/svg>/g, '')}</g></svg>`;
  return `<svg viewBox="0 0 16 16"><circle cx="8.5" cy="7" r="4.6" fill="#F2C86B" stroke="#C98A00" stroke-width=".8"/><path d="M1.5,12.5 Q4,10 6.5,12 Q8.5,10.2 10.5,12 Q12.5,10.5 14.5,12.5 L14.5,14.5 L1.5,14.5 Z" fill="#9BB4E8" opacity=".85"/></svg>`;
}

const FEST_V2 = {
  xmas: { label: '圣诞大战', chipCls: 'chip-xmas' },
  spring: { label: '新春贺岁', chipCls: 'chip-spring' },
  ny: { label: '元旦快乐', chipCls: 'chip-ny' },
  halloween: { label: '万圣节', chipCls: 'chip-hw' },
  midautumn: { label: '中秋佳节', chipCls: 'chip-ma' },
};

function ringV2(theme) {
  switch (theme) {
    case 'xmas': return 'linear-gradient(115deg, rgba(227,48,46,.45), rgba(255,255,255,.65) 34%, rgba(30,142,90,.42) 72%, rgba(232,185,78,.48))';
    case 'spring': return 'linear-gradient(120deg, rgba(217,35,46,.62), rgba(230,184,76,.68) 50%, rgba(217,35,46,.45))';
    case 'ny': return 'linear-gradient(120deg, rgba(230,184,76,.62), rgba(59,139,255,.48) 48%, rgba(240,68,68,.38))';
    case 'halloween': return 'linear-gradient(120deg, rgba(242,130,34,.62), rgba(123,74,226,.5) 55%, rgba(242,130,34,.42))';
    case 'midautumn': return 'linear-gradient(120deg, rgba(59,91,169,.5), rgba(230,196,106,.68) 50%, rgba(59,91,169,.42))';
  }
  return '';
}

function washV2(theme, dark) {
  const k = dark ? 1.5 : 1;
  switch (theme) {
    case 'xmas': return `radial-gradient(120% 75% at 50% 0%, rgba(30,142,90,${0.05 * k}), transparent 68%)`;
    case 'spring': return `radial-gradient(120% 75% at 50% 0%, rgba(217,35,46,${0.06 * k}), transparent 68%)`;
    case 'ny': return `radial-gradient(120% 75% at 50% 0%, rgba(59,139,255,${0.045 * k}), transparent 68%)`;
    case 'halloween': return `radial-gradient(120% 75% at 50% 0%, rgba(123,74,226,${0.07 * k}), transparent 68%)`;
    case 'midautumn': return `radial-gradient(120% 75% at 50% 0%, rgba(59,91,169,${0.055 * k}), transparent 68%)`;
  }
  return '';
}

function badgeOrnV2(theme, side) {
  const suf = side === 'home' ? 'home' : 'away';
  switch (theme) {
    case 'xmas': return `<div class="born hat-${suf}">${svgSantaHat()}</div>`;
    case 'spring': return `<div class="born fu-${suf}">${svgFuSeal()}</div>`;
    case 'ny': return `<div class="born phat-${suf}">${svgPartyHat()}</div>`;
    case 'halloween': return `<div class="born fu-${suf}" style="width:16px;height:16px;top:17px">${svgPumpkin()}</div>`;
    case 'midautumn': return `<div class="born fu-${suf}" style="width:16px;height:16px;top:17px">${svgMooncake()}</div>`;
  }
  return '';
}

function topOrnV2(theme, dark) {
  switch (theme) {
    case 'xmas': return `<div class="fx-top">${svgSnowTop(dark)}</div>`;
    case 'spring': return `<div class="fx-top">${svgCornerBrackets('#D9A441')}${svgMiniFirework()}</div>`;
    case 'ny': return `<div class="fx-top">${svgNYConfettiTop()}</div>`;
    case 'halloween': return `<div class="fx-top">${svgCornerBrackets('#8B5CF6')}${svgBatTop(dark)}</div>`;
    case 'midautumn': return `<div class="fx-top">${svgMoonCloudTop()}</div>`;
  }
  return '';
}

function chipIconSafe(theme) {
  const s = chipIcon(theme);
  // chip icons render small svg strings; for pumpkin inner svg removal handled in caller
  return s;
}

function groupHeaderV2(theme, leagueText) {
  const m = FEST_V2[theme];
  const chip = m ? `<span class="fest-chip ${m.chipCls}">${chipIcon(theme)}${m.label}</span>` : '';
  return `<div class="grp-row"><span class="grp-title">${leagueText || 'NBA常规赛'}</span>${chip}</div>`;
}

function cardHtmlV2(m, theme, dark) {
  const clsL = m.homeWin ? 'win' : '';
  const clsR = m.awayWin ? 'win' : '';
  const scoreCls = m.started ? '' : 'pre';
  const statusHtml = m.live ? `<span class="mc-dot"></span>${m.status}` : m.status;
  let wpHtml = '';
  if (m.wp) {
    const hp = m.wp.hp;
    const apRaw = (1000 - Math.round(hp * 10)) / 10;
    const apStr = Number.isInteger(apRaw) ? apRaw : apRaw.toFixed(1);
    wpHtml = `<div class="wp">
      <div class="wp-head"><span>${m.wp.title}</span><span>仅供参考</span></div>
      <div class="wp-vals"><span style="color:var(--accent)">${m.home} ${m.wp.hpText}%</span><span style="color:var(--blue)">${m.away} ${apStr}%</span></div>
      <div class="wp-bar"><div class="wp-bar-h" style="width:${hp}%"></div></div>
    </div>`;
  }
  return `<article class="mc" data-fest="${theme}" data-level="std" data-dark="${dark ? 1 : 0}" data-seed="${m.seed || 1}">
    <canvas class="fx-canvas"></canvas>
    <div class="fx-wash" style="background:${washV2(theme, dark)}"></div>
    ${topOrnV2(theme, dark)}
    <div class="mc-content">
      <div class="mc-teams">
        <div class="mc-side left">
          <div class="mc-team-row">
            <div class="mb-badge"><img class="team-logo" src="logos/${m.hLogo}.png">${badgeOrnV2(theme, 'home')}</div>
            <span class="mc-name ${clsL}">${m.home}</span>
          </div>
          <div class="mc-record-box">${m.hRec || ''}</div>
        </div>
        <div class="mc-center">
          <div class="mc-score ${scoreCls}">${m.score}</div>
          ${m.series ? `<div class="mc-series">${m.series}</div>` : ''}
          <div class="mc-status ${m.live ? 'live' : ''}">${statusHtml}</div>
        </div>
        <div class="mc-side right">
          <div class="mc-team-row">
            <span class="mc-name ${clsR}">${m.away}</span>
            <div class="mb-badge"><img class="team-logo" src="logos/${m.aLogo}.png">${badgeOrnV2(theme, 'away')}</div>
          </div>
          <div class="mc-record-box">${m.aRec || ''}</div>
        </div>
      </div>
      ${wpHtml}
    </div>
    <canvas class="fx-canvas-over"></canvas>
    <div class="fx-ring" style="background:${ringV2(theme)}"></div>
  </article>`;
}

function mulberry32(a) {
  return function () {
    let t = a += 0x6D2B79F5;
    t = Math.imul(t ^ (t >>> 15), t | 1);
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

function drawStar4V2(ctx, x, y, r) {
  const s = r * 0.28;
  ctx.beginPath();
  ctx.moveTo(x, y - r);
  ctx.quadraticCurveTo(x + s * 0.4, y - s * 0.4, x + r, y);
  ctx.quadraticCurveTo(x + s * 0.4, y + s * 0.4, x, y + r);
  ctx.quadraticCurveTo(x - s * 0.4, y + s * 0.4, x - r, y);
  ctx.quadraticCurveTo(x - s * 0.4, y - s * 0.4, x, y - r);
  ctx.closePath();
  ctx.fill();
}

function setupCanvas(c) {
  const dpr = window.devicePixelRatio || 1;
  const r = c.getBoundingClientRect();
  c.width = Math.round(r.width * dpr); c.height = Math.round(r.height * dpr);
  const ctx = c.getContext('2d');
  ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
  return { ctx, W: r.width, H: r.height };
}

function getV2Parts(el) {
  if (el._v2) return el._v2;
  const under = el.querySelector('.fx-canvas');
  const over = el.querySelector('.fx-canvas-over');
  const u = under ? setupCanvas(under) : { ctx: null, W: 0, H: 0 };
  const o = over ? setupCanvas(over) : { ctx: null, W: 0, H: 0 };
  const theme = el.dataset.fest;
  const rnd = mulberry32(Number(el.dataset.seed || 1) * 977 + theme.length * 31);
  const N = 26;
  const items = [];
  for (let i = 0; i < N; i++) {
    items.push({
      fx: rnd(), fy: rnd(), r: 1.1 + rnd() * 1.5,
      amp: 4 + rnd() * 7, phase: rnd() * TAU,
      cycles: rnd() > 0.7 ? 2 : 1, swayMul: rnd() > 0.5 ? 1 : 2,
      colIdx: Math.floor(rnd() * 3), rot: rnd() * TAU,
      alpha: 0.25 + rnd() * 0.35,
      maxR: 20 + rnd() * 9,
    });
  }
  el._v2 = { theme, dark: el.dataset.dark === '1', under: u, over: o, items };
  return el._v2;
}

const SPARK_COLORS = ['#F2B950', '#E84438', '#FF7E5A'];
const NY_COLS = ['#E0A838', '#3B8BFF', '#F04444'];

window.drawAll = function (tMs) {
  const u = ((tMs % LOOP_V2) + LOOP_V2) % LOOP_V2 / LOOP_V2;
  document.querySelectorAll('.mc').forEach((el) => {
    const p = getV2Parts(el);
    const dark = p.dark;
    if (p.under.ctx) p.under.ctx.clearRect(0, 0, p.under.W, p.under.H);
    if (p.over.ctx) p.over.ctx.clearRect(0, 0, p.over.W, p.over.H);

    if (p.theme === 'xmas') {
      const ctx = p.under.ctx, W = p.under.W, H = p.under.H;
      for (const f of p.items) {
        const prog = (f.fy + u * f.cycles) % 1;
        const y = prog * (H + 12) - 6;
        const x = f.fx * W + Math.sin(u * TAU * f.swayMul + f.phase) * f.amp;
        if (dark) {
          ctx.fillStyle = `rgba(255,255,255,${f.alpha + 0.15})`;
          ctx.beginPath(); ctx.arc(x, y, f.r, 0, TAU); ctx.fill();
        } else if (f.colIdx === 1) {
          ctx.fillStyle = `rgba(125,178,242,${f.alpha + 0.14})`;
          ctx.beginPath(); ctx.arc(x, y, f.r, 0, TAU); ctx.fill();
        } else {
          ctx.fillStyle = 'rgba(255,255,255,.95)';
          ctx.strokeStyle = `rgba(125,168,224,${f.alpha + 0.2})`;
          ctx.lineWidth = 1;
          ctx.beginPath(); ctx.arc(x, y, f.r + 0.4, 0, TAU); ctx.fill(); ctx.stroke();
        }
        if (f.colIdx === 2) {
          ctx.strokeStyle = dark ? 'rgba(230,242,255,.6)' : 'rgba(118,165,226,.62)';
          ctx.lineWidth = 0.9;
          for (let k = 0; k < 3; k++) {
            const a = k * Math.PI / 3 + u * TAU;
            ctx.beginPath();
            ctx.moveTo(x - Math.cos(a) * 4.4, y - Math.sin(a) * 4.4);
            ctx.lineTo(x + Math.cos(a) * 4.4, y + Math.sin(a) * 4.2);
            ctx.stroke();
          }
        }
      }
    } else if (p.theme === 'spring') {
      // Fireworks on overlay canvas: 3 staggered bursts, each loop 2000ms (2 per 4s)
      const ctx = p.over.ctx, W = p.over.W, H = p.over.H;
      const spots = [
        [[0.09, 0.20], [0.91, 0.22]],
        [[0.90, 0.15], [0.10, 0.18]],
        [[0.23, 0.09], [0.77, 0.10]],
      ];
      for (let s = 0; s < 3; s++) {
        const phase = (u * 2 + s * 0.333) % 1;
        const dur = 0.62;
        if (phase > dur) continue;
        const prog = phase / dur;
        const ease = 1 - Math.pow(1 - prog, 2.5);
        const pos = spots[s][Math.floor(u * 2 + s * 0.333) % 2];
        const cx = pos[0] * W, cy = pos[1] * H;
        const R = (p.items[s * 5].maxR * 0.72 + 5) * ease;
        const alpha = (1 - prog) * (prog < 0.08 ? prog / 0.08 : 1);
        // expanding thin shockwave ring
        ctx.strokeStyle = '#F3C35A';
        ctx.globalAlpha = alpha * (dark ? 0.42 : 0.32);
        ctx.lineWidth = 1;
        ctx.beginPath(); ctx.arc(cx, cy, R * 0.88, 0, TAU); ctx.stroke();
        const rays = 16;
        for (let k = 0; k < rays; k++) {
          const a = (k / rays) * TAU + s * 0.4;
          // secondary short rays offset half-step
          const a2 = a + Math.PI / rays;
          ctx.strokeStyle = SPARK_COLORS[(k + s + 1) % 3];
          ctx.globalAlpha = alpha * (dark ? 0.5 : 0.4);
          ctx.lineWidth = 1;
          ctx.beginPath();
          ctx.moveTo(cx + Math.cos(a2) * R * 0.3, cy + Math.sin(a2) * R * 0.3);
          ctx.lineTo(cx + Math.cos(a2) * R * 0.68, cy + Math.sin(a2) * R * 0.68);
          ctx.stroke();

          ctx.strokeStyle = SPARK_COLORS[(k + s) % 3];
          ctx.globalAlpha = alpha * (dark ? 0.8 : 0.66);
          ctx.lineWidth = 1.3;
          ctx.beginPath();
          ctx.moveTo(cx + Math.cos(a) * R * 0.34, cy + Math.sin(a) * R * 0.34);
          ctx.lineTo(cx + Math.cos(a) * R, cy + Math.sin(a) * R);
          ctx.stroke();
          ctx.fillStyle = SPARK_COLORS[(k + s) % 3];
          ctx.globalAlpha = Math.min(1, alpha * (dark ? 0.9 : 0.8));
          ctx.beginPath();
          ctx.arc(cx + Math.cos(a) * (R + 1.2), cy + Math.sin(a) * (R + 1.2), 1.4, 0, TAU);
          ctx.fill();
        }
        if (prog < 0.25) {
          ctx.globalAlpha = (1 - prog / 0.25) * 0.4;
          ctx.fillStyle = '#FFD977';
          ctx.beginPath(); ctx.arc(cx, cy, R * 0.42, 0, TAU); ctx.fill();
        }
        ctx.globalAlpha = 1;
      }
      // gentle rising gold motes under content
      const bctx = p.under.ctx;
      for (let i = 0; i < 12; i++) {
        const f = p.items[i];
        const prog = (f.fy - u * f.cycles + 10) % 1;
        const y = prog * (H + 12) - 6;
        const x = f.fx * W + Math.sin(u * TAU * f.swayMul + f.phase) * 5;
        bctx.fillStyle = `rgba(220,168,52,${dark ? 0.4 : 0.28})`;
        bctx.beginPath(); bctx.arc(x, y, f.r * 0.85, 0, TAU); bctx.fill();
      }
    } else if (p.theme === 'ny') {
      const ctx = p.over.ctx, W = p.over.W, H = p.over.H;
      for (let i = 0; i < 18; i++) {
        const f = p.items[i];
        const prog = (f.fy + u * f.cycles) % 1;
        const y = prog * (H + 10) - 5;
        const x = f.fx * W + Math.sin(u * TAU * f.swayMul + f.phase) * f.amp;
        if (i % 5 === 0) {
          ctx.fillStyle = dark ? 'rgba(248,210,120,.65)' : 'rgba(214,160,40,.6)';
          drawStar4V2(ctx, x, y, 3.2);
        } else {
          ctx.save();
          ctx.translate(x, y);
          ctx.rotate(f.rot + u * TAU * 2);
          const sc = 0.45 + 0.55 * Math.abs(Math.cos(f.rot + u * TAU * 2));
          ctx.scale(1, sc);
          ctx.globalAlpha = 0.68;
          ctx.fillStyle = NY_COLS[f.colIdx];
          ctx.fillRect(-2.6, -1.6, 5.2, 3.2);
          ctx.restore();
          ctx.globalAlpha = 1;
        }
      }
    } else if (p.theme === 'halloween') {
      const ctx = p.over.ctx, W = p.over.W, H = p.over.H;
      // floating purple/orange sparks behind content
      const bctx = p.under.ctx;
      for (let i = 0; i < 14; i++) {
        const f = p.items[i];
        const prog = (f.fy - u * f.cycles + 10) % 1;
        const y = prog * (H + 12) - 6;
        const x = f.fx * W + Math.sin(u * TAU * f.swayMul + f.phase) * 6;
        bctx.fillStyle = f.colIdx === 0 ? `rgba(150,105,240,${dark ? 0.5 : 0.35})` : `rgba(242,130,34,${dark ? 0.5 : 0.38})`;
        bctx.beginPath(); bctx.arc(x, y, f.r, 0, TAU); bctx.fill();
      }
      // 2 little bats drifting across top band
      for (let b = 0; b < 2; b++) {
        const bx = (((u * (b === 0 ? 1 : 1) + b * 0.53) % 1) * (W + 40)) - 20;
        const by = 18 + b * 14 + Math.sin(u * TAU * 3 + b * 2) * 4;
        const flap = Math.sin(u * TAU * 14 + b * 1.7) * 2.2;
        ctx.save();
        ctx.translate(bx, by);
        ctx.globalAlpha = dark ? 0.42 : 0.32;
        ctx.fillStyle = dark ? '#C4B0FF' : '#6B46C8';
        ctx.beginPath();
        ctx.moveTo(0, 0);
        ctx.quadraticCurveTo(-3, -3 - flap, -6, -1.5 - flap);
        ctx.quadraticCurveTo(-4.5, 1.5, -2, 1.6);
        ctx.lineTo(0, 2.6);
        ctx.lineTo(2, 1.6);
        ctx.quadraticCurveTo(4.5, 1.5, 6, -1.5 - flap);
        ctx.quadraticCurveTo(3, -3 - flap, 0, 0);
        ctx.fill();
        ctx.restore();
        ctx.globalAlpha = 1;
      }
    } else if (p.theme === 'midautumn') {
      const ctx = p.over.ctx, W = p.over.W, H = p.over.H;
      for (let i = 0; i < 15; i++) {
        const f = p.items[i];
        const prog = (f.fy + u * f.cycles) % 1;
        const y = prog * (H + 10) - 5;
        const x = f.fx * W + Math.sin(u * TAU * f.swayMul + f.phase) * (f.amp + 4) + u * 18 % 20;
        ctx.save();
        ctx.translate(x, y);
        ctx.rotate(Math.sin(u * TAU * 2 + f.phase) * 0.9 + f.rot);
        ctx.globalAlpha = dark ? 0.55 : 0.52;
        ctx.fillStyle = i % 3 === 0 ? '#DDA132' : '#EBC36A';
        ctx.beginPath(); ctx.ellipse(0, 0, f.r * 1.5, f.r * 0.72, 0, 0, TAU); ctx.fill();
        ctx.restore();
        ctx.globalAlpha = 1;
      }
    }
  });
};
