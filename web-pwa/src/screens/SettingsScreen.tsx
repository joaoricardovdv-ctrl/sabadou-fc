import React, { useState } from 'react';
import {
  Bell,
  Camera,
  Check,
  Download,
  Lock,
  Palette,
  RotateCcw,
  Share2,
  Shield,
  Smartphone,
} from 'lucide-react';
import {
  ClubCrestLogo,
  PlayerAvatar,
  SectionHeader,
  StarRatingBadge,
} from '../components/ClubComponents';
import { TeamDrawEngine } from '../domain/teamDrawEngine';
import { ShareContentFactory, type ShareContentPayload } from '../share/shareModels';
import { SharePreviewModal } from '../share/SharePreviewModal';
import type { SabadouStore } from '../state/useSabadouStore';
import { RANKING_CATEGORIES, type AppThemeMode } from '../types/models';

const THEME_OPTIONS: Array<{ mode: AppThemeMode; label: string; subtitle: string; swatch: string }> = [
  {
    mode: 'CLASSIC_SABADOU',
    label: 'Clássico Sabadou',
    subtitle: 'Azul Marinho & Vermelho Clube',
    swatch: '#132054',
  },
  {
    mode: 'DARK_GRAPHITE',
    label: 'Modo Escuro',
    subtitle: 'Grafite Profissional',
    swatch: '#181B20',
  },
  {
    mode: 'LIGHT',
    label: 'Modo Claro',
    subtitle: 'Cinza Gelo & Marinho',
    swatch: '#F4F6FA',
  },
];

export const SettingsScreen: React.FC<{
  store: SabadouStore;
  canInstallPwa: boolean;
  onInstallPwa: () => void;
}> = ({ store, canInstallPwa, onInstallPwa }) => {
  const isDirector = store.session.role === 'DIRECTOR';
  const me = store.loggedInPlayer;
  const [sharePayload, setSharePayload] = useState<ShareContentPayload | null>(null);
  const [curPwd, setCurPwd] = useState('');
  const [newPwd, setNewPwd] = useState('');
  const [showPwdForm, setShowPwdForm] = useState(false);

  const notif = store.session.notifications;

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      {/* 1. PLAYER STATS CARD */}
      {!isDirector && me && (
        <>
          <SectionHeader
            title="Meu Desempenho"
            subtitle="Histórico individual & posições nos rankings"
            trailing={
              <button
                className="btn btn-primary btn-sm"
                onClick={() =>
                  setSharePayload(
                    ShareContentFactory.myStats(me, store.players, store.clubConfig)
                  )
                }
              >
                <Share2 size={14} /> Compartilhar
              </button>
            }
          />
          <div className="sport-card" style={{ padding: 16 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 14, marginBottom: 14 }}>
              <PlayerAvatar name={me.name} photoUrl={me.photoUrl} size={60} />
              <div>
                <div style={{ fontWeight: 800, fontSize: 18 }}>{me.name}</div>
                <div style={{ fontSize: 12.5, color: 'var(--text-secondary)', marginBottom: 6 }}>
                  {me.linkedEmail}
                </div>
                <StarRatingBadge stars={me.stars} compact={false} />
              </div>
            </div>
            <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8 }}>
              {TeamDrawEngine.playerAllPositions(store.players, me.id).map((pos) => (
                <div
                  key={pos.category}
                  className="sport-card-elevated"
                  style={{ padding: '8px 12px', minWidth: 100, flex: '1 1 100px' }}
                >
                  <div style={{ fontSize: 10.5, fontWeight: 700, color: 'var(--text-secondary)' }}>
                    {RANKING_CATEGORIES[pos.category].title.toUpperCase()}
                  </div>
                  <div style={{ display: 'flex', alignItems: 'baseline', gap: 6, marginTop: 2 }}>
                    <span className="font-display" style={{ fontSize: 24, fontWeight: 700 }}>
                      {pos.value}
                    </span>
                    <span style={{ fontSize: 12, color: 'var(--star-gold)', fontWeight: 700 }}>
                      {pos.position}º lugar
                    </span>
                  </div>
                </div>
              ))}
            </div>
          </div>
        </>
      )}

      {/* 2. PWA INSTALL CARD */}
      <SectionHeader
        title="Instalar Aplicativo (PWA)"
        subtitle="Acesse direto da tela inicial no Android, iOS ou Desktop"
      />
      <div className="sport-card" style={{ padding: 16, display: 'flex', flexDirection: 'column', gap: 10 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
          <Smartphone size={24} color="var(--accent-red)" />
          <div style={{ flex: 1 }}>
            <div style={{ fontWeight: 700, fontSize: 14.5 }}>Sabadou FC na Tela Inicial</div>
            <div style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>
              {canInstallPwa
                ? 'Seu navegador suporta instalação em 1 toque.'
                : 'No iPhone/iPad (Safari), toque em Compartilhar e depois "Adicionar à Tela de Início". No Chrome/Edge, use o menu "Instalar aplicativo".'}
            </div>
          </div>
        </div>
        {canInstallPwa && (
          <button className="btn btn-primary" onClick={onInstallPwa}>
            <Download size={16} /> Instalar Sabadou FC Agora
          </button>
        )}
      </div>

      {/* 3. THEME PICKER */}
      <SectionHeader
        title="Aparência do Aplicativo"
        subtitle="Escolha entre os 3 temas oficiais do clube"
      />
      <div className="sport-card" style={{ padding: 12, display: 'flex', flexDirection: 'column', gap: 8 }}>
        {THEME_OPTIONS.map((opt) => {
          const active = store.session.themeMode === opt.mode;
          return (
            <button
              key={opt.mode}
              className="sport-card-elevated"
              onClick={() => store.setThemeMode(opt.mode)}
              style={{
                padding: '12px 14px',
                display: 'flex',
                alignItems: 'center',
                gap: 12,
                textAlign: 'left',
                borderColor: active ? 'var(--accent-red)' : 'var(--border-subtle)',
              }}
            >
              <span
                style={{
                  width: 28,
                  height: 28,
                  borderRadius: '50%',
                  background: opt.swatch,
                  border: '2px solid var(--border-subtle)',
                  flexShrink: 0,
                }}
              />
              <div style={{ flex: 1 }}>
                <div style={{ fontWeight: 700, fontSize: 14.5, display: 'flex', alignItems: 'center', gap: 6 }}>
                  <Palette size={14} /> {opt.label}
                </div>
                <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>{opt.subtitle}</div>
              </div>
              {active && <Check size={18} color="var(--accent-red)" />}
            </button>
          );
        })}
      </div>

      {/* 4. NOTIFICATIONS */}
      <SectionHeader title="Alertas & Notificações" subtitle="Preferências de avisos da pelada" />
      <div className="sport-card" style={{ padding: 14, display: 'flex', flexDirection: 'column', gap: 12 }}>
        {(
          [
            ['notifyPollOpened', 'Aviso quando a enquete abrir'],
            ['notifyTeamsPublished', 'Aviso quando os times forem sorteados'],
            ['notifyPostRoundSummary', 'Resumo pós-rodada e destaques'],
          ] as const
        ).map(([key, label]) => (
          <label
            key={key}
            style={{
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'space-between',
              gap: 12,
              cursor: 'pointer',
            }}
          >
            <span style={{ display: 'flex', alignItems: 'center', gap: 10, fontSize: 14 }}>
              <Bell size={16} color="var(--text-secondary)" /> {label}
            </span>
            <input
              type="checkbox"
              checked={notif[key]}
              onChange={(e) =>
                store.updateNotifications({ ...notif, [key]: e.target.checked })
              }
              style={{ width: 18, height: 18, accentColor: '#E11D2E' }}
            />
          </label>
        ))}
      </div>

      {/* 5. DIRECTOR CLUB IDENTITY & SECURITY */}
      {isDirector && (
        <>
          <SectionHeader
            title="Identidade & Segurança (Diretoria)"
            subtitle="Escudo oficial e senha de acesso"
          />
          <div className="sport-card" style={{ padding: 16, display: 'flex', flexDirection: 'column', gap: 14 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 14 }}>
              <ClubCrestLogo customCrestUrl={store.clubConfig.customCrestUrl} size={64} />
              <div style={{ flex: 1, display: 'flex', flexDirection: 'column', gap: 8 }}>
                <label className="btn btn-secondary btn-sm" style={{ cursor: 'pointer' }}>
                  <Camera size={14} /> Trocar Escudo do Clube
                  <input
                    type="file"
                    accept="image/*"
                    style={{ display: 'none' }}
                    onChange={(e) => {
                      const f = e.target.files?.[0];
                      if (f) store.updateClubCrest(f);
                    }}
                  />
                </label>
                {store.clubConfig.customCrestUrl && (
                  <button
                    className="btn btn-outline btn-sm"
                    onClick={() => store.updateClubCrest(null)}
                  >
                    <RotateCcw size={14} /> Restaurar Escudo Padrão
                  </button>
                )}
              </div>
            </div>

            {!showPwdForm ? (
              <button className="btn btn-outline" onClick={() => setShowPwdForm(true)}>
                <Shield size={16} /> Alterar Senha da Diretoria
              </button>
            ) : (
              <form
                onSubmit={async (e) => {
                  e.preventDefault();
                  const ok = await store.changeMasterPassword(curPwd, newPwd);
                  if (ok) {
                    setCurPwd('');
                    setNewPwd('');
                    setShowPwdForm(false);
                  }
                }}
                style={{ display: 'flex', flexDirection: 'column', gap: 10 }}
              >
                <div>
                  <label className="field-label">Senha atual</label>
                  <input
                    type="password"
                    className="input"
                    value={curPwd}
                    onChange={(e) => setCurPwd(e.target.value)}
                    required
                  />
                </div>
                <div>
                  <label className="field-label">Nova senha (mín. 4 dígitos)</label>
                  <input
                    type="password"
                    className="input"
                    value={newPwd}
                    onChange={(e) => setNewPwd(e.target.value)}
                    required
                  />
                </div>
                <div className="grid-2">
                  <button
                    type="button"
                    className="btn btn-outline"
                    onClick={() => setShowPwdForm(false)}
                  >
                    Cancelar
                  </button>
                  <button type="submit" className="btn btn-primary" disabled={store.isSyncing}>
                    <Lock size={15} /> Atualizar Senha
                  </button>
                </div>
              </form>
            )}
          </div>
        </>
      )}

      <SharePreviewModal
        payload={sharePayload}
        onClose={() => setSharePayload(null)}
        onNotify={store.showToast}
      />
    </div>
  );
};
