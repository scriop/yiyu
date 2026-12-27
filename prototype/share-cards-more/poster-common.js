const PAL = {
  bg: '#F2F2F7', card: '#FFFFFF', ring: '#CFD8E4', ink: '#10141F', sub: '#616975',
  text2: '#5A6069', red: '#C11010', redDot: '#F04444', amber: '#8A5200', inner: '#F4F6F9',
  track: '#DEE4EE', hair: '#EAEFF5', pill: '#F1F3F7', pillInk: '#3E4653', brandInk: '#28303D',
  rowLine: '#E6EBF2', winBg: '#E8F5EC', winInk: '#1F7A45', loseBg: '#ECEFF4', loseInk: '#5A6069'
};
const SANS = '"PingFang SC","MiSans","Microsoft YaHei",sans-serif';
const IMGS = {};
const IMG_URLS = {
  brand: 'assets/ic_brand_logo.png',
  lebron: 'assets/player_lebron.png',
  curry: 'assets/player_curry.png',
  jokic: 'assets/player_jokic.png',
  lal: 'assets/nba_lal.png', gsw: 'assets/nba_gsw.png', den: 'assets/nba_den.png',
  bos: 'assets/nba_bos.png', phi: 'assets/nba_phi.png', mil: 'assets/nba_mil.png', hou: 'assets/nba_hou.png', nyk: 'assets/nba_nyk.png',
  liv: 'assets/epl_liv.png', ars: 'assets/epl_ars.png', mci: 'assets/epl_mci.png', che: 'assets/epl_che.png'
};

function loadAllImages(cb) {
  const keys = Object.keys(IMG_URLS);
  let n = 0;
  keys.forEach(k => {
    const im = new Image();
    im.onload = () => { if (++n === keys.length) cb(); };
    im.src = IMG_URLS[k];
    IMGS[k] = im;
  });
}

function rr(ctx, x, y, w, h, r, fill, stroke) {
  if (w <= 0 || h <= 0) return;
  const rad = Math.min(r, w / 2, h / 2);
  ctx.beginPath();
  ctx.moveTo(x + rad, y);
  ctx.arcTo(x + w, y, x + w, y + h, rad);
  ctx.arcTo(x + w, y + h, x, y + h, rad);
  ctx.arcTo(x, y + h, x, y, rad);
  ctx.arcTo(x, y, x + w, y, rad);
  ctx.closePath();
  if (fill) { ctx.fillStyle = fill; ctx.fill(); }
  if (stroke) { ctx.strokeStyle = stroke; ctx.lineWidth = 2; ctx.stroke(); }
}

function setFont(ctx, size, weight = 'normal') {
  ctx.font = `${weight} ${size}px ${SANS}`;
}

function fitFontSize(ctx, text, maxW, baseSize, minSize = 20, weight = 'normal') {
  let s = baseSize;
  while (s > minSize) {
    setFont(ctx, s, weight);
    if (ctx.measureText(text).width <= maxW) return s;
    s -= 1;
  }
  return minSize;
}

// textBaseline = 'middle' everywhere
function drawText(ctx, text, x, cy, size, color, weight = 'normal', align = 'left', maxW = 0) {
  const s = maxW > 0 ? fitFontSize(ctx, text, maxW, size, 20, weight) : size;
  setFont(ctx, s, weight);
  ctx.fillStyle = color;
  ctx.textAlign = align;
  ctx.textBaseline = 'middle';
  ctx.fillText(text, x, cy);
}

function drawFitImage(ctx, img, left, top, w, h) {
  if (!img || !img.naturalWidth) return;
  const sc = Math.min(w / img.naturalWidth, h / img.naturalHeight);
  const dw = img.naturalWidth * sc, dh = img.naturalHeight * sc;
  ctx.drawImage(img, left + (w - dw) / 2, top + (h - dh) / 2, dw, dh);
}

// Circular avatar cropped from headshot (center square based on height)
function drawCircleAvatar(ctx, img, cx, cy, r) {
  ctx.save();
  ctx.beginPath(); ctx.arc(cx, cy, r, 0, Math.PI * 2); ctx.closePath();
  ctx.fillStyle = '#FFFFFF'; ctx.fill();
  ctx.clip();
  if (img && img.naturalHeight > 0) {
    const scale = (r * 2) / img.naturalWidth;
    const dw = img.naturalWidth * scale, dh = img.naturalHeight * scale;
    ctx.drawImage(img, cx - dw / 2, cy - dh / 2, dw, dh);
  }
  ctx.restore();
  ctx.beginPath(); ctx.arc(cx, cy, r, 0, Math.PI * 2); ctx.closePath();
  ctx.strokeStyle = PAL.ring; ctx.lineWidth = 2; ctx.stroke();
}

function wrapLines(ctx, text, maxW, maxLines, size, weight = 'normal') {
  setFont(ctx, size, weight);
  const out = [];
  const paras = String(text).split(/[\r\n]+/);
  const punct = "，。！？；：、）】》”’…,.!?;:";
  for (let p = 0; p < paras.length; p++) {
    const line0 = paras[p];
    let cur = '';
    let i = 0;
    while (i < line0.length) {
      const ch = line0[i];
      const test = cur + ch;
      if (cur.length > 0 && ctx.measureText(test).width > maxW) {
        if (punct.includes(ch)) {
          // Kinsoku: attach closing punctuation to current line end, never start a new line with it
          cur = cur + ch;
          out.push(cur);
          cur = '';
          i++;
        } else {
          out.push(cur);
          cur = '';
        }
        if (out.length >= maxLines) break;
      } else {
        cur = test;
        i++;
      }
    }
    if (out.length >= maxLines) break;
    if (p < paras.length - 1 || cur.length > 0) {
      if (out.length < maxLines) {
        out.push(cur);
        cur = '';
      } else break;
    }
  }
  // Detect truncation by re-wrapping full text ignoring maxLines cap
  setFont(ctx, size, weight);
  const flat = String(text).replace(/\s+/g, '');
  const shown = out.join('').replace(/\s+/g, '');
  const isTruncated = shown.length < flat.length || (out.length > 0 && out.join('').length < String(text).length && out.length >= maxLines);
  if (isTruncated && out.length > 0) {
    let last = out[out.length - 1].replace(/[…]+$/, '');
    while (last.length > 0 && ctx.measureText(last + '…').width > maxW) last = last.slice(0, -1);
    out[out.length - 1] = last + '…';
  }
  return out.filter(l => l.length > 0);
}

function drawLeftLines(ctx, lines, left, topY, size, lineH, color, weight = 'normal') {
  lines.forEach((ln, i) => {
    drawText(ctx, ln, left, topY + size * 0.55 + i * lineH, size, color, weight, 'left');
  });
}

function pillWithText(ctx, left, top, h, text, textSize, bg, fg, maxW) {
  const s = maxW ? fitFontSize(ctx, text, maxW - 40, textSize, 20, 'bold') : textSize;
  setFont(ctx, s, 'bold');
  const w = Math.min(maxW || 9999, ctx.measureText(text).width + 48);
  rr(ctx, left, top, w, h, h / 2, bg, null);
  drawText(ctx, text, left + w / 2, top + h / 2, s, fg, 'bold', 'center');
  return w;
}

function drawBrandFooter(ctx, footerY, innerL, innerW) {
  ctx.fillStyle = PAL.hair;
  ctx.fillRect(innerL, footerY, innerW, 2);
  drawFitImage(ctx, IMGS.brand, innerL, footerY + 24, 44, 44);
  drawText(ctx, '一域 ONEFIELD', innerL + 60, footerY + 46, 30, PAL.brandInk, 'bold', 'left');
  drawText(ctx, '不止于比赛', innerL + innerW, footerY + 46, 26, PAL.sub, 'normal', 'right');
}

// Generic stack calculator matching Kotlin formula: startY is first section top; gap between sections fixed
function stackHeights(innerL, innerW, startY, heights, gap = 32) {
  const boxes = [];
  let y = startY;
  heights.forEach((h, idx) => {
    boxes.push({ x: innerL, y, w: innerW, h });
    y += h + (idx < heights.length - 1 ? gap : 0);
  });
  const lastBottom = boxes.length ? boxes[boxes.length - 1].y + boxes[boxes.length - 1].h : startY - gap;
  return { boxes, lastBottom };
}

function newCanvas(W, H) {
  const c = document.createElement('canvas');
  c.width = W; c.height = H;
  return c;
}

function paintBase(ctx, W, cardBottom) {
  ctx.fillStyle = PAL.bg; ctx.fillRect(0, 0, W, cardBottom + 36);
  rr(ctx, 36, 36, W - 72, cardBottom - 36, 56, PAL.card, PAL.ring);
}

// Pure height calculators per poster type (for JUnit mirror reference)
function calcSinglePlayerHeight() {
  // top:80..132 + gap 40 -> head 172..372 + gap 40 -> three 412..628 + gap 32 -> detail 660..848 -> footer 884
  return 80 + 52 + 40 + 200 + 40 + 216 + 32 + 188 + 36 + 76 + 28 + 36;
}
function calcSeasonPlayerHeight() {
  return 80 + 52 + 40 + 184 + 36 + 196 + 32 + 236 + 36 + 76 + 28 + 36;
}
function calcDailyHeight(nRows) {
  const listH = 32 + nRows * 116;
  return 80 + 52 + 20 + 40 + 28 + listH + 36 + 76 + 28 + 36;
}
function calcTeamSeasonHeight() {
  return 80 + 52 + 40 + 196 + 36 + 296 + 32 + 112 + 36 + 76 + 28 + 36;
}
function calcThreadHeight(titleLines, bodyLines) {
  // y=80 top row h52 + gap 32 -> title h (titleLines*64) + gap 24 -> meta h 36 + gap 28 -> body box (32 + bodyLines*54 + 28) + gap 32 -> interact 44 + gap 24 -> source 36 + gap 28
  const titleH = titleLines * 64;
  const bodyH = 32 + bodyLines * 54 + 28;
  const bodyTop = 80 + 52 + 32 + titleH + 24 + 36 + 28;
  const afterBody = bodyTop + bodyH;
  const sourceTop = afterBody + 32 + 44 + 24;
  const footerY = sourceTop + 36 + 28;
  const cardBottom = footerY + 76 + 28;
  return cardBottom + 36;
}
