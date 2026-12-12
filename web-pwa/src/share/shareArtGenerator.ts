import type { ShareContentPayload } from './shareModels';

function loadImage(src: string): Promise<HTMLImageElement | null> {
  return new Promise((resolve) => {
    const img = new Image();
    img.crossOrigin = 'anonymous';
    img.onload = () => resolve(img);
    img.onerror = () => resolve(null);
    img.src = src;
  });
}

function drawRoundRect(
  ctx: CanvasRenderingContext2D,
  x: number,
  y: number,
  w: number,
  h: number,
  r: number
) {
  ctx.beginPath();
  ctx.moveTo(x + r, y);
  ctx.arcTo(x + w, y, x + w, y + h, r);
  ctx.arcTo(x + w, y + h, x, y + h, r);
  ctx.arcTo(x, y + h, x, y, r);
  ctx.arcTo(x, y, x + w, y, r);
  ctx.closePath();
}

function ellipsize(ctx: CanvasRenderingContext2D, text: string, maxWidth: number): string {
  if (ctx.measureText(text).width <= maxWidth) return text;
  let out = text;
  while (out.length > 1 && ctx.measureText(`${out}…`).width > maxWidth) {
    out = out.slice(0, -1);
  }
  return `${out}…`;
}

export async function renderShareCardCanvas(payload: ShareContentPayload): Promise<HTMLCanvasElement> {
  const width = 1080;
  const height = 1350;
  const canvas = document.createElement('canvas');
  canvas.width = width;
  canvas.height = height;
  const ctx = canvas.getContext('2d')!;

  // 1. Background gradient + pitch geometry
  const grad = ctx.createLinearGradient(0, 0, 0, height);
  grad.addColorStop(0, '#132054');
  grad.addColorStop(0.55, '#0B1333');
  grad.addColorStop(1, '#070D24');
  ctx.fillStyle = grad;
  ctx.fillRect(0, 0, width, height);

  ctx.strokeStyle = 'rgba(255,255,255,0.09)';
  ctx.lineWidth = 3;
  ctx.strokeRect(44, 44, width - 88, height - 88);
  ctx.beginPath();
  ctx.arc(width / 2, height / 2, 170, 0, Math.PI * 2);
  ctx.stroke();
  ctx.beginPath();
  ctx.moveTo(44, height / 2);
  ctx.lineTo(width - 44, height / 2);
  ctx.stroke();

  // Top club red accent bar
  ctx.fillStyle = '#E11D2E';
  ctx.fillRect(0, 0, width, 14);

  // 2. Club Crest + Header
  const crestImg =
    (payload.customCrestUrl ? await loadImage(payload.customCrestUrl) : null) ??
    (await loadImage('/icons/sabadou-crest.png'));

  if (crestImg) {
    ctx.save();
    ctx.beginPath();
    ctx.arc(118, 114, 50, 0, Math.PI * 2);
    ctx.clip();
    ctx.drawImage(crestImg, 68, 64, 100, 100);
    ctx.restore();
    ctx.strokeStyle = 'rgba(255,255,255,0.35)';
    ctx.lineWidth = 3;
    ctx.beginPath();
    ctx.arc(118, 114, 50, 0, Math.PI * 2);
    ctx.stroke();
  }

  ctx.fillStyle = '#FFFFFF';
  ctx.font = '700 46px "Barlow Condensed", sans-serif';
  ctx.fillText('SABADOU FOOTBALL CLUB', 190, 108);

  ctx.fillStyle = '#94A7CE';
  ctx.font = '600 24px "Plus Jakarta Sans", sans-serif';
  ctx.fillText(ellipsize(ctx, payload.subtitle.toUpperCase(), width - 250), 190, 144);

  // 3. Badge pill
  const badgeText = payload.badge.toUpperCase();
  ctx.font = '700 30px "Barlow Condensed", sans-serif';
  const badgeW = ctx.measureText(badgeText).width + 52;
  ctx.fillStyle = '#E11D2E';
  drawRoundRect(ctx, 68, 198, badgeW, 54, 14);
  ctx.fill();
  ctx.fillStyle = '#FFFFFF';
  ctx.fillText(badgeText, 94, 236);

  // 4. Hero Photo
  let cursorY = 278;
  const heroImg = payload.heroPhotoUrl ? await loadImage(payload.heroPhotoUrl) : null;
  if (heroImg) {
    const heroH = payload.rows.length === 0 ? 580 : 430;
    const heroW = width - 136;
    ctx.save();
    drawRoundRect(ctx, 68, cursorY, heroW, heroH, 28);
    ctx.clip();
    const scale = Math.max(heroW / heroImg.width, heroH / heroImg.height);
    const drawW = heroImg.width * scale;
    const drawH = heroImg.height * scale;
    ctx.drawImage(heroImg, 68 + (heroW - drawW) / 2, cursorY + (heroH - drawH) / 2, drawW, drawH);

    const vig = ctx.createLinearGradient(0, cursorY + heroH - 190, 0, cursorY + heroH);
    vig.addColorStop(0, 'rgba(11,19,51,0)');
    vig.addColorStop(1, 'rgba(11,19,51,0.88)');
    ctx.fillStyle = vig;
    ctx.fillRect(68, cursorY, heroW, heroH);
    ctx.restore();

    ctx.strokeStyle = 'rgba(148,167,206,0.32)';
    ctx.lineWidth = 3;
    drawRoundRect(ctx, 68, cursorY, heroW, heroH, 28);
    ctx.stroke();

    cursorY += heroH + 46;
  } else {
    cursorY += 28;
  }

  // 5. Title + Stat Highlight
  ctx.fillStyle = '#FFFFFF';
  ctx.font = '700 68px "Barlow Condensed", sans-serif';
  ctx.fillText(ellipsize(ctx, payload.title, width - 136), 68, cursorY + 46);
  cursorY += 76;

  if (payload.statHighlight) {
    ctx.fillStyle = '#F5B700';
    ctx.font = '700 36px "Barlow Condensed", sans-serif';
    ctx.fillText(ellipsize(ctx, payload.statHighlight.toUpperCase(), width - 136), 68, cursorY + 28);
    cursorY += 60;
  } else {
    cursorY += 16;
  }

  // 6. Rows
  for (const row of payload.rows.slice(0, 5)) {
    if (cursorY + 86 >= height - 110) break;
    ctx.fillStyle = '#192866';
    drawRoundRect(ctx, 68, cursorY, width - 136, 84, 18);
    ctx.fill();
    ctx.strokeStyle = 'rgba(148,167,206,0.24)';
    ctx.lineWidth = 2;
    ctx.stroke();

    ctx.fillStyle = '#21347E';
    drawRoundRect(ctx, 84, cursorY + 14, 108, 56, 12);
    ctx.fill();

    ctx.fillStyle = '#F5B700';
    ctx.font = '700 30px "Barlow Condensed", sans-serif';
    ctx.textAlign = 'center';
    ctx.fillText(row.rankOrBadge, 138, cursorY + 53);

    ctx.textAlign = 'right';
    ctx.fillStyle = '#94A7CE';
    ctx.font = '700 32px "Barlow Condensed", sans-serif';
    const trailW = ctx.measureText(row.trailingValue).width;
    ctx.fillText(row.trailingValue, width - 92, cursorY + 53);

    ctx.textAlign = 'left';
    ctx.fillStyle = '#FFFFFF';
    ctx.font = '700 29px "Plus Jakarta Sans", sans-serif';
    const maxTitleW = width - 136 - 140 - trailW - 50;
    ctx.fillText(ellipsize(ctx, row.title, Math.max(120, maxTitleW)), 214, cursorY + 52);

    cursorY += 98;
  }

  // 7. Footer
  ctx.fillStyle = '#E11D2E';
  ctx.fillRect(68, height - 92, 64, 5);
  ctx.fillStyle = '#94A7CE';
  ctx.font = '600 22px "Plus Jakarta Sans", sans-serif';
  ctx.textAlign = 'left';
  ctx.fillText('SABADOU FOOTBALL CLUB • #SABADOUFC', 150, height - 82);

  return canvas;
}

export async function canvasToPngBlob(canvas: HTMLCanvasElement): Promise<Blob> {
  return new Promise((resolve, reject) => {
    canvas.toBlob((blob) => {
      if (blob) resolve(blob);
      else reject(new Error('Falha ao gerar imagem PNG.'));
    }, 'image/png');
  });
}

export async function shareOrDownloadCard(
  canvas: HTMLCanvasElement,
  payload: ShareContentPayload,
  caption: string
): Promise<'shared' | 'downloaded'> {
  const blob = await canvasToPngBlob(canvas);
  const fileName = `sabadou_fc_${payload.category.toLowerCase()}_${Date.now()}.png`;
  const file = new File([blob], fileName, { type: 'image/png' });

  if (navigator.share && navigator.canShare && navigator.canShare({ files: [file] })) {
    await navigator.share({
      title: `${payload.badge} • Sabadou FC`,
      text: caption,
      files: [file],
    });
    return 'shared';
  }

  // Fallback: copy caption & download PNG image cleanly
  try {
    await navigator.clipboard.writeText(caption);
  } catch {
    // ignore clipboard fallback failure
  }
  const url = URL.createObjectURL(blob);
  const link = document.createElement('a');
  link.href = url;
  link.download = fileName;
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  URL.revokeObjectURL(url);
  return 'downloaded';
}
