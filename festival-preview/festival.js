const LOOP_MS = 4000;

function svgSantaHat() {
  return `<svg viewBox="0 0 44 36" width="100%" height="100%">
    <path d="M8,25 C9,12 22,3 38,6 C32,11 30,18 33,25 Z" fill="#E3302E" stroke="#B81D1D" stroke-width="1"/>
    <path d="M22,10 C27,9 33,8 38,6 C32,11 30,18 33,25 L24,25 C24,18 23,14 22,10 Z" fill="#8F1414" opacity=".35"/>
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

function svgCrown() {
  return `<svg viewBox="0 0 24 18" width="100%" height="100%">
    <defs><linearGradient id="cg" x1="0" y1="0" x2="0" y2="1"><stop offset="0%" stop-color="#FFE49A"/><stop offset="100%" stop-color="#D89B28"/></linearGradient></defs>
    <path d="M3,14 L1.5,4.5 L7,8.5 L12,2.5 L17,8.5 L22.5,4.5 L21,14 Z" fill="url(#cg)" stroke="#A87512" stroke-width="1" stroke-linejoin="round"/>
    <rect x="3" y="14" width="18" height="3" rx="1.4" fill="#C98A00" stroke="#A87512" stroke-width=".6"/>
    <circle cx="12" cy="2.5" r="1.5" fill="#FFE49A" stroke="#A87512" stroke-width=".6"/>
  </svg>`;
}

function svgSnowTop(dark) {
  const fill = dark ? 'rgba(230,240,252,0.94)' : '#FFFFFF';
  const stroke = dark ? 'rgba(160,195,235,0.32)' : 'rgba(150,182,222,0.42)';
  return `<svg viewBox="0 0 360 12" preserveAspectRatio="none" width="100%" height="12">
    <path d="M0,0 L360,0 L360,4 C342,4 338,10 320,9 C300,8 296,5 274,6 C252,7 248,11 228,10 C208,9 204,6 182,7 C160,8 156,11 136,10 C114,9 110,5 90,6 C68,7 62,10 42,9 C22,8 14,6 0,7 Z" fill="${fill}"/>
    <path d="M0,7 C14,6 22,8 42,9 C62,10 68,7 90,6 C110,5 114,9 136,10 C156,11 160,8 182,7 C204,6 208,9 228,10 C248,11 252,7 274,6 C296,5 300,8 320,9 C338,10 342,4 360,4" fill="none" stroke="${stroke}" stroke-width="1"/>
  </svg>`;
}

function svgSnowBottom() {
  return `<div style="transform:scaleY(-1);height:9px;opacity:.78">${svgSnowTop(false)}</div>`;
}

function svgKnotTop() {
  return `<div style="position:absolute;left:50%;top:0;transform:translateX(-50%);width:34px;height:12px">
    <svg viewBox="0 0 34 13" width="34" height="12">
      <polygon points="17,1 24,6.5 17,12 10,6.5" fill="#D9232E" stroke="#E6B84C" stroke-width="1.3"/>
      <polygon points="17,4 20.3,6.5 17,9 13.7,6.5" fill="none" stroke="#F7D78B" stroke-width=".9"/>
      <path d="M9.5,6.5 L4,4.5 M9.5,6.5 L4,8.5 M24.5,6.5 L30,4.5 M24.5,6.5 L30,8.5" stroke="#E6B84C" stroke-width="1.2" stroke-linecap="round"/>
    </svg></div>`;
}

function svgCornerBrackets() {
  const p = `<svg viewBox="0 0 20 14" width="20" height="13"><path d="M1.5,12 L1.5,6 Q1.5,1.5 6,1.5 L17,1.5" fill="none" stroke="#D9A441" stroke-opacity=".7" stroke-width="1.5" stroke-linecap="round"/><circle cx="17" cy="1.5" r="1.2" fill="#D9A441" opacity=".8"/></svg>`;
  return `<div style="position:absolute;left:4px;top:1px">${p}</div><div style="position:absolute;right:4px;top:1px;transform:scaleX(-1)">${p}</div>`;
}

function svgSpringWaveBottom() {
  return `<svg viewBox="0 0 360 10" preserveAspectRatio="none" width="100%" height="8" style="position:absolute;bottom:1px;left:0">
    <path d="M0,6 Q15,1 30,6 T60,6 T90,6 T120,6 T150,6 T180,6 T210,6 T240,6 T270,6 T300,6 T330,6 T360,6" fill="none" stroke="#E6B84C" stroke-opacity=".4" stroke-width="1.2"/>
  </svg>`;
}

function svgNYTab() {
  return `<div style="position:absolute;left:50%;top:0;transform:translateX(-50%);width:42px;height:12px;border-radius:0 0 5px 5px;background:linear-gradient(135deg,#F7DF9B,#D89B28);display:flex;align-items:center;justify-content:center;gap:2px;box-shadow:0 1px 2px rgba(120,80,10,.2)">
    <svg width="7" height="7" viewBox="-5 -5 10 10"><path d="M0,-4.5 L1,-1 L4.5,0 L1,1 L0,4.5 L-1,1 L-4.5,0 L-1,-1 Z" fill="#7A4E08"/></svg>
    <span style="font-size:8px;line-height:10px;font-weight:800;color:#6B4306;letter-spacing:.3px">2027</span>
  </div>`;
}

function svgNYBottomGlow() {
  return `<div style="position:absolute;bottom:0;left:10%;right:10%;height:2px;border-radius:2px;background:linear-gradient(90deg,transparent,rgba(230,180,80,.55),transparent)"></div>`;
}

function chipIcon(theme) {
  if (theme === 'xmas') {
    return `<svg viewBox="0 0 16 16"><path d="M8,1 L12,6 L9.5,6 L13,10.5 L3,10.5 L6.5,6 L4,6 Z" fill="#2BA36B"/><rect x="7" y="10.5" width="2" height="3" rx=".5" fill="#9B5A2E"/><circle cx="8" cy="3.2" r="1" fill="#FF5B52"/><circle cx="6.4" cy="8.5" r=".8" fill="#FFD166"/><circle cx="9.6" cy="8.5" r=".8" fill="#FFD166"/></svg>`;
  }
  if (theme === 'spring') {
    return `<svg viewBox="0 0 16 16" style="overflow:visible"><g data-sway style="transform-origin:8px 1px"><line x1="8" y1="0" x2="8" y2="3" stroke="#D9A441" stroke-width="1.2"/><rect x="5" y="2.5" width="6" height="1.6" rx=".6" fill="#D9A441"/><ellipse cx="8" cy="7.4" rx="4.4" ry="3.9" fill="#E5342D"/><path d="M6,4 Q5,7.4 6,10.8 M10,4 Q11,7.4 10,10.8" stroke="#B81D1D" stroke-width=".7" fill="none"/><rect x="5.4" y="10.7" width="5.2" height="1.4" rx=".5" fill="#D9A441"/><path d="M7,12.1 L6.6,15 M9,12.1 L9.4,15" stroke="#E5342D" stroke-width=".9" stroke-linecap="round"/></g></svg>`;
  }
  return `<svg viewBox="-8 -8 16 16"><path d="M0,-7 L1.6,-1.6 L7,0 L1.6,1.6 L0,7 L-1.6,1.6 L-7,0 L-1.6,-1.6 Z" fill="#E0A838"/><circle cx="4.5" cy="-4.5" r="1" fill="#F3C969"/></svg>`;
}

const FEST_META = {
  none: { label: '', chipCls: '', group: 'NBA常规赛' },
  xmas: { label: '圣诞大战', chipCls: 'chip-xmas', group: 'NBA常规赛' },
  spring: { label: '新春贺岁', chipCls: 'chip-spring', group: 'NBA常规赛' },
  ny: { label: '元旦', chipCls: 'chip-ny', group: 'NBA常规赛' },
};

function ringGradient(theme) {
  if (theme === 'xmas') return 'linear-gradient(115deg, rgba(227,48,46,.45), rgba(255,255,255,.65) 34%, rgba(30,142,90,.42) 72%, rgba(232,185,78,.48))';
  if (theme === 'spring') return 'linear-gradient(120deg, rgba(217,35,46,.62), rgba(230,184,76,.68) 50%, rgba(217,35,46,.45))';
  if (theme === 'ny') return 'linear-gradient(120deg, rgba(217,164,65,.62), rgba(255,236,190,.8) 45%, rgba(217,164,65,.42))';
  return '';
}

function washGradient(theme, dark) {
  if (theme === 'xmas') return dark ? 'radial-gradient(120% 75% at 50% 0%, rgba(46,180,114,.09), transparent 68%)' : 'radial-gradient(120% 75% at 50% 0%, rgba(30,142,90,.055), transparent 68%)';
  if (theme === 'spring') return dark ? 'radial-gradient(120% 75% at 50% 0%, rgba(235,58,62,.1), transparent 68%)' : 'radial-gradient(120% 75% at 50% 0%, rgba(217,35,46,.06), transparent 68%)';
  if (theme === 'ny') return dark ? 'radial-gradient(120% 75% at 50% 0%, rgba(230,180,80,.09), transparent 68%)' : 'radial-gradient(120% 75% at 50% 0%, rgba(217,164,65,.08), transparent 68%)';
  return '';
}

function badgeOrnament(theme, side) {
  const suffix = side === 'home' ? 'home' : 'away';
  if (theme === 'xmas') return `<div class="born hat-${suffix}">${svgSantaHat()}</div>`;
  if (theme === 'spring') return `<div class="born fu-${suffix}">${svgFuSeal()}</div>`;
  if (theme === 'ny') return `<div class="born crown-${suffix}">${svgCrown()}</div>`;
  return '';
}

function topOrnament(theme, dark) {
  if (theme === 'xmas') return `<div class="fx-top">${svgSnowTop(dark)}</div>`;
  if (theme === 'spring') return `<div class="fx-top">${svgCornerBrackets()}${svgKnotTop()}</div>`;
  if (theme === 'ny') {
    const st = `<svg viewBox="-6 -6 12 12" width="9" height="9" style="position:absolute;top:4px"><path d="M0,-5 L1,-1 L5,0 L1,1 L0,5 L-1,1 L-5,0 L-1,-1 Z" fill="#D9A441" opacity=".85"/></svg>`;
    return `<div class="fx-top">${svgNYTab()}</div><div style="position:absolute;inset:0;pointer-events:none"><span style="position:absolute;left:40px;top:4px">${st.replace('position:absolute;top:4px','')}</span><span style="position:absolute;right:40px;top:4px">${st.replace('position:absolute;top:4px','')}</span></div>`;
  }
  return '';
}

function bottomOrnament(theme, level) {
  if (level !== 'rich') return '';
  if (theme === 'xmas') return `<div class="fx-bottom">${svgSnowBottom()}</div>`;
  if (theme === 'spring') return `<div class="fx-bottom">${svgSpringWaveBottom()}</div>`;
  if (theme === 'ny') return `<div class="fx-bottom">${svgNYBottomGlow()}</div>`;
  return '';
}

function cardHtml(m, theme, level, dark) {
  const clsL = m.homeWin ? 'win' : '';
  const clsR = m.awayWin ? 'win' : '';
  const scoreCls = m.started ? '' : 'pre';
  const statusHtml = m.live
    ? `<span class="mc-dot"></span>${m.status}`
    : m.status;
  let wpHtml = '';
  if (m.wp) {
    const hp = m.wp.hp, ap = (1000 - Math.round(hp * 10)) / 10;
    const apStr = Number.isInteger(ap) ? ap : ap.toFixed(1);
    wpHtml = `<div class="wp">
      <div class="wp-head"><span>${m.wp.title}</span><span>仅供参考</span></div>
      <div class="wp-vals"><span style="color:var(--accent)">${m.home} ${m.wp.hpText}%</span><span style="color:var(--blue)">${m.away} ${apStr}%</span></div>
      <div class="wp-bar"><div class="wp-bar-h" style="width:${hp}%"></div></div>
    </div>`;
  }
  const showFx = theme !== 'none';
  const showWash = showFx && level !== 'low';
  const showRing = showFx;
  return `<article class="mc" data-fest="${theme}" data-level="${level}" data-dark="${dark ? 1 : 0}" data-seed="${m.seed || 1}">
    ${showFx ? `<canvas class="fx-canvas"></canvas>` : ''}
    ${showWash ? `<div class="fx-wash" style="background:${washGradient(theme, dark)}"></div>` : ''}
    ${bottomOrnament(theme, level)}
    ${topOrnament(theme, dark)}
    <div class="mc-content">
      <div class="mc-teams">
        <div class="mc-side left">
          <div class="mc-team-row">
            <div class="mb-badge"><img class="team-logo" src="logos/${m.hLogo}.png">${badgeOrnament(theme, 'home')}</div>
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
            <div class="mb-badge"><img class="team-logo" src="logos/${m.aLogo}.png">${badgeOrnament(theme, 'away')}</div>
          </div>
          <div class="mc-record-box">${m.aRec || ''}</div>
        </div>
      </div>
      ${wpHtml}
    </div>
    ${showRing ? `<div class="fx-ring" style="background:${ringGradient(theme)}"></div>` : ''}
  </article>`;
}

function groupHeaderHtml(theme, leagueText) {
  const meta = FEST_META[theme] || FEST_META.none;
  const chip = theme !== 'none'
    ? `<span class="fest-chip ${meta.chipCls}">${chipIcon(theme)}${meta.label}</span>` : '';
  return `<div class="grp-row"><span class="grp-title">${leagueText || meta.group}</span>${chip}</div>`;
}

function mulberry32(a) {
  return function () {
    let t = a += 0x6D2B79F5;
    t = Math.imul(t ^ (t >>> 15), t | 1);
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

function getCardParts(cardEl) {
  if (cardEl._fxParts) return cardEl._fxParts;
  const canvas = cardEl.querySelector('.fx-canvas');
  const parts = { canvas, theme: cardEl.dataset.fest, level: cardEl.dataset.level, dark: cardEl.dataset.dark === '1', seed: Number(cardEl.dataset.seed || 1), flakes: [], W: 0, H: 0 };
  if (canvas) {
    const dpr = window.devicePixelRatio || 1;
    const r = canvas.getBoundingClientRect();
    parts.W = r.width; parts.H = r.height;
    canvas.width = Math.round(r.width * dpr); canvas.height = Math.round(r.height * dpr);
    const ctx = canvas.getContext('2d');
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    const rnd = mulberry32(parts.seed * 131 + (parts.theme.length * 17));
    const isRich = parts.level === 'rich';
    const N = parts.theme === 'xmas' ? (isRich ? 32 : 20) : (parts.theme === 'spring' ? (isRich ? 28 : 16) : (isRich ? 26 : 15));
    for (let i = 0; i < N; i++) {
      parts.flakes.push({
        fx: rnd(), fy: rnd(),
        cycles: rnd() > 0.72 ? 2 : 1,
        r: 1.4 + rnd() * 1.7,
        amp: 4 + rnd() * 7,
        phase: rnd() * Math.PI * 2,
        swayMul: rnd() > 0.5 ? 1 : 2,
        kind: rnd() < 0.22 ? 'crystal' : (rnd() < 0.4 ? 'blue' : 'dot'),
        alpha: 0.3 + rnd() * 0.45,
        rot: rnd() * Math.PI,
      });
    }
  }
  cardEl._fxParts = parts;
  return parts;
}

function drawStar4(ctx, x, y, r) {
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

window.drawAll = function (tMs) {
  
  const u = ((tMs % LOOP_MS) + LOOP_MS) % LOOP_MS / LOOP_MS;
  document.querySelectorAll('.mc').forEach((cardEl, idx) => {
    const p = getCardParts(cardEl);
    if (!p.canvas || p.level === 'low') return;
    const ctx = p.canvas.getContext('2d');
    ctx.clearRect(0, 0, p.W, p.H);
    const tau = Math.PI * 2;
    const dark = p.dark;
    for (const f of p.flakes) {
      if (p.theme === 'xmas') {
        const prog = (f.fy + u * f.cycles) % 1;
        const y = prog * (p.H + 12) - 6;
        const x = f.fx * p.W + Math.sin(u * tau * f.swayMul + f.phase) * f.amp;
        if (dark) {
          ctx.fillStyle = `rgba(255,255,255,${f.alpha + 0.12})`;
          ctx.beginPath(); ctx.arc(x, y, f.r, 0, tau); ctx.fill();
        } else if (f.kind === 'blue') {
          ctx.fillStyle = `rgba(125,178,242,${f.alpha + 0.14})`;
          ctx.beginPath(); ctx.arc(x, y, f.r, 0, tau); ctx.fill();
        } else {
          ctx.fillStyle = `rgba(255,255,255,0.95)`;
          ctx.strokeStyle = `rgba(125,168,224,${f.alpha + 0.2})`;
          ctx.lineWidth = 1;
          ctx.beginPath(); ctx.arc(x, y, f.r + 0.4, 0, tau); ctx.fill(); ctx.stroke();
        }
        if (f.kind === 'crystal') {
          ctx.strokeStyle = dark ? 'rgba(230,242,255,.68)' : 'rgba(118,165,226,.68)';
          ctx.lineWidth = 1;
          for (let k = 0; k < 3; k++) {
            const a = k * Math.PI / 3 + u * tau;
            ctx.beginPath();
            ctx.moveTo(x - Math.cos(a) * 5.2, y - Math.sin(a) * 5.2);
            ctx.lineTo(x + Math.cos(a) * 5.2, y + Math.sin(a) * 5.2);
            ctx.stroke();
          }
        }
      } else if (p.theme === 'spring') {
        const prog = (f.fy - u * f.cycles + 10) % 1;
        const y = prog * (p.H + 12) - 6;
        const x = f.fx * p.W + Math.sin(u * tau * f.swayMul + f.phase) * f.amp * 0.7;
        const tw = 0.55 + 0.45 * Math.sin(u * tau * 4 + f.phase);
        if (f.kind === 'dot') {
          ctx.fillStyle = dark ? `rgba(240,196,100,${f.alpha * tw + 0.16})` : `rgba(205,146,20,${f.alpha * tw + 0.16})`;
          ctx.beginPath(); ctx.arc(x, y, f.r * 0.9, 0, tau); ctx.fill();
        } else {
          ctx.save();
          ctx.translate(x, y);
          ctx.rotate(u * tau + f.rot);
          ctx.fillStyle = dark ? `rgba(240,88,76,${f.alpha * 0.65})` : `rgba(217,35,46,${f.alpha * 0.45})`;
          ctx.fillRect(-f.r, -f.r * 0.65, f.r * 2, f.r * 1.3);
          ctx.restore();
        }
      } else if (p.theme === 'ny') {
        const prog = (f.fy + u * (f.cycles === 2 ? 1 : 1)) % 1;
        const y = p.H - (prog * (p.H + 14) - 7);
        const x = f.fx * p.W + Math.sin(u * tau * f.swayMul + f.phase) * 5;
        const tw = 0.5 + 0.5 * Math.sin(u * tau * 6 + f.phase);
        ctx.fillStyle = dark ? `rgba(246,208,118,${0.25 + 0.55 * tw})` : `rgba(212,154,36,${0.22 + 0.5 * tw})`;
        drawStar4(ctx, x, y, (1.8 + f.r * 1.1) * (0.6 + 0.45 * tw));
      }
    }
  });
  document.querySelectorAll('[data-sway]').forEach((el) => {
    const deg = Math.sin(u * Math.PI * 2 * 2) * 6.5;
    el.style.transform = `rotate(${deg.toFixed(2)}deg)`;
  });
};
