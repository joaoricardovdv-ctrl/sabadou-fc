import React, { useEffect, useState } from 'react';
import { Copy, Download, Share2, X } from 'lucide-react';
import { renderShareCardCanvas, shareOrDownloadCard } from './shareArtGenerator';
import type { ShareContentPayload } from './shareModels';

interface SharePreviewModalProps {
  payload: ShareContentPayload | null;
  onClose: () => void;
  onNotify: (msg: string) => void;
}

export const SharePreviewModal: React.FC<SharePreviewModalProps> = ({
  payload,
  onClose,
  onNotify,
}) => {
  const [caption, setCaption] = useState('');
  const [previewUrl, setPreviewUrl] = useState<string | null>(null);
  const [canvasRef, setCanvasRef] = useState<HTMLCanvasElement | null>(null);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    if (!payload) return;
    setCaption(payload.defaultCaption);
    setPreviewUrl(null);
    let cancelled = false;
    renderShareCardCanvas(payload).then((canvas) => {
      if (cancelled) return;
      setCanvasRef(canvas);
      setPreviewUrl(canvas.toDataURL('image/png'));
    });
    return () => {
      cancelled = true;
    };
  }, [payload]);

  if (!payload) return null;

  const handleShare = async () => {
    if (!canvasRef) return;
    setBusy(true);
    try {
      const mode = await shareOrDownloadCard(canvasRef, payload, caption);
      if (mode === 'shared') {
        onNotify('Arte compartilhada com sucesso!');
      } else {
        onNotify('Arte PNG baixada e legenda copiada!');
      }
      onClose();
    } catch (err) {
      if ((err as Error).name !== 'AbortError') {
        onNotify('Arte salva! Cole a legenda no WhatsApp ou Instagram.');
      }
    } finally {
      setBusy(false);
    }
  };

  const handleDownloadOnly = () => {
    if (!previewUrl) return;
    const a = document.createElement('a');
    a.href = previewUrl;
    a.download = `sabadou_fc_${payload.category.toLowerCase()}.png`;
    a.click();
    onNotify('Imagem PNG salva no dispositivo!');
  };

  const handleCopyCaption = async () => {
    try {
      await navigator.clipboard.writeText(caption);
      onNotify('Legenda copiada para a área de transferência!');
    } catch {
      onNotify('Não foi possível copiar automaticamente.');
    }
  };

  return (
    <div className="overlay" onClick={onClose}>
      <div className="modal-card" onClick={(e) => e.stopPropagation()}>
        <div
          style={{
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            marginBottom: 14,
          }}
        >
          <div>
            <span className="badge badge-red">{payload.badge}</span>
            <h3 className="font-display" style={{ margin: '6px 0 0', fontSize: 24 }}>
              COMPARTILHAR ARTE OFICIAL
            </h3>
          </div>
          <button className="icon-btn" onClick={onClose} aria-label="Fechar">
            <X size={20} />
          </button>
        </div>

        <div
          style={{
            borderRadius: 14,
            overflow: 'hidden',
            border: '1px solid var(--border-subtle)',
            background: '#0B1333',
            marginBottom: 14,
            display: 'flex',
            justifyContent: 'center',
            minHeight: 260,
            alignItems: 'center',
          }}
        >
          {previewUrl ? (
            <img
              src={previewUrl}
              alt="Prévia da arte esportiva"
              style={{ width: '100%', maxHeight: 380, objectFit: 'contain', display: 'block' }}
            />
          ) : (
            <span style={{ color: 'var(--text-secondary)', fontSize: 13 }}>
              Gerando arte esportiva em alta resolução...
            </span>
          )}
        </div>

        <label className="field-label">Legenda pronta (editável)</label>
        <textarea
          className="textarea"
          rows={5}
          value={caption}
          onChange={(e) => setCaption(e.target.value)}
          style={{ marginBottom: 14 }}
        />

        <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          <button
            className="btn btn-primary"
            style={{ width: '100%' }}
            onClick={handleShare}
            disabled={busy || !canvasRef}
          >
            <Share2 size={18} />
            {busy ? 'Preparando...' : 'Compartilhar Arte + Legenda'}
          </button>
          <div className="grid-2">
            <button
              className="btn btn-secondary btn-sm"
              onClick={handleDownloadOnly}
              disabled={!previewUrl}
            >
              <Download size={16} /> Baixar PNG
            </button>
            <button className="btn btn-secondary btn-sm" onClick={handleCopyCaption}>
              <Copy size={16} /> Copiar Legenda
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};
