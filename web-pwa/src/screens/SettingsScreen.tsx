import React, { useMemo, useState } from 'react';
import {
  Bell,
  Camera,
  Download,
  KeyRound,
  LogOut,
  Palette,
  RotateCcw,
  Share2,
  Smartphone,
} from 'lucide-react';
import { ClubCrestLogo, PlayerAvatar, SectionHeader, StarRatingBadge } from '../components/ClubComponents';
import { TeamDrawEngine } from '../domain/teamDrawEngine';
import { ShareContentFactory, type ShareContentPayload } from '../share/shareModels';
import type { SabadouStore } from '../state/useSabadouStore';
import { RANKING_CATEGORIES, type AppThemeMode } from '../types/models';

export interface BeforeInstallPromptEvent extends Event {
  prompt: () => Promise<void>;
  userChoice: Promise<{ outcome: 'accepted' | 'dismissed'; platform: string }>;
}

interface SettingsScreenProps {
  store: SabadouStore;
  onShare: (payload: ShareContentPayload) => void;
  installPrompt: BeforeInstallPromptEvent | null;
  onTriggerInstall: () => void;
}

export const SettingsScreen: React.FC<SettingsScreenProps> = ({
  store,
  onShare,
  installPrompt,
  onTriggerInstall,
}) => {
  const isDirector = store.session.role === 'DIRECTOR';
  const [currentPwd, setCurrentPwd] = useState('');
  const [newPwd, setNewPwd] = useState('');

  const myPositions = useMemo(() => {
    if (!store.loggedInPlayer) return [];
    return TeamDrawEngine.playerAllPositions(store.players, store.loggedInPlayer.id);
  }, [store.players, store.loggedInPlayer]);

  const themeOptions: Array<{ mode: AppThemeMode; title: string; subtitle: string; swatch: string }> = [
    {
      mode: 'CLASSIC_SABADOU',
      title: 'Clássico Sabadou',
      subtitle: 'Azul marinho esportivo + vermelho oficial',
      swatch: '#132054',
    },
    {
      mode: 'DARK_GRAPHITE',
      title: 'Escuro Grafite',
      subtitle: 'Grafite OLED de alto contraste',
      swatch: '#181B20',
    },
    {
      mode: 'LIGHT',
      title: 'Claro Clean',
      subtitle: 'Fundo claro para uso sob sol forte',
      swatch: '#F4F6FA',
    },
  ];

  const isStandalone =
    window.matchMedia('(display-mode: standalone)').matches ||
    (window.navigator as Navigator & { standalone?: boolean }).standalone === true;

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <SectionHeader
        title="CONFIGURAÇÕES"
        subtitle={isDirector ? 'Painel da Diretoria • Personalização & Segurança' : 'Perfil, Tema e Notificações'}
      />

      {/* Player Personal Performance Card */}
      {!isDirector && store.loggedInPlayer && (
        <div className="sport-card" style={{ padding: 16, display: 'flex', flexDirection: 'column', gap: 12 }}>
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 10 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
              <PlayerAvatar
                name={store.loggedInPlayer.name}
                photoUrl={store.loggedInPlayer.photoUrl}
                size={52}
              />
              <div>
                <h3 className="font-display" style={{ margin: 0, fontSize: 24 }}>
                  {store.loggedInPlayer.name.toUpperCase()}
                </h3>
                <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginTop: 2 }}>
                  <StarRatingBadge stars={store.loggedInPlayer.stars} />
                  <span style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
                    {store.loggedInPlayer.linkedEmail}
                  </span>
                </div>
              </div>
            </div>
            <button
              className="btn btn-primary btn-sm"
              onClick={() =>
                onShare(
                  ShareContentFactory.myStats(
                    store.loggedInPlayer!,
                    store.players,
                    store.clubConfig
                  )
                )
              }
            >
              <Share2 size={15} /> Compartilhar
            </button>
          </div>

          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(5, minmax(0, 1fr))', gap: 6 }}>
            {myPositions.map((pos) => (
              <div
                key={pos.category}
                className="sport-card-elevated"
                style={{ padding: '8px 4px', textAlign: 'center' }}
              >
                <div style={{ fontSize: 10.5, color: 'var(--text-secondary)', fontWeight: 700 }}>
                  {RANKING_CATEGORIES[pos.category].title.slice(0, 6)}
                </div>
                <div className="font-display" style={{ fontSize: 22, lineHeight: 1.1 }}>
                  {pos.value}
                </div>
                <div style={{ fontSize: 10.5, color: 'var(--star-gold)', fontWeight: 700 }}>
                  {pos.position}º
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* PWA Install Card */}
      <div className="sport-card" style={{ padding: 16, display: 'flex', flexDirection: 'column', gap: 10 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
          <Smartphone size={18} color="var(--positive-green)" />
          <h3 className="font-display" style={{ margin: 0, fontSize: 22 }}>
            INSTALAR COMO APLICATIVO (PWA)
          </h3>
        </div>
        {isStandalone ? (
          <p style={{ margin: 0, fontSize: 13.5, color: 'var(--positive-green)', fontWeight: 700 }}>
            ✓ O Sabadou FC já está instalado na sua tela inicial!
          </p>
        ) : installPrompt ? (
          <>
            <p style={{ margin: 0, fontSize: 13, color: 'var(--text-secondary)' }}>
              Instale o Sabadou FC no seu celular ou computador para abrir em tela cheia com ícone oficial.
            </p>
            <button className="btn btn-green" onClick={onTriggerInstall}>
              <Download size={17} /> Instalar Sabadou FC na Tela Inicial
            </button>
          </>
        ) : (
          <p style={{ margin: 0, fontSize: 13, color: 'var(--text-secondary)', lineHeight: 1.5 }}>
            <strong>No iPhone (Safari):</strong> toque no botão <strong>Compartilhar</strong> e depois em{' '}
            <strong>Adicionar à Tela de Início</strong>.<br />
            <strong>No Android / Desktop (Chrome/Edge):</strong> abra o menu do navegador e toque em{' '}
            <strong>Instalar aplicativo</strong>.
          </p>
        )}
      </div>

      {/* Theme Selector */}
      <div className="sport-card" style={{ padding: 16, display: 'flex', flexDirection: 'column', gap: 10 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
          <Palette size={18} color="var(--accent-red)" />
          <h3 className="font-display" style={{ margin: 0, fontSize: 22 }}>
            TEMA VISUAL
          </h3>
        </div>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
          {themeOptions.map((opt) => {
            const active = store.session.themeMode === opt.mode;
            return (
              <button
                key={opt.mode}
                className="sport-card-elevated"
                onClick={() => store.setThemeMode(opt.mode)}
                style={{
                  padding: '10px 12px',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'space-between',
                  textAlign: 'left',
                  borderColor: active ? 'var(--accent-red)' : 'var(--border-subtle)',
                  borderWidth: active ? 2 : 1,
                }}
              >
                <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                  <span
                    style={{
                      width: 24,
                      height: 24,
                      borderRadius: '50%',
                      background: opt.swatch,
                      border: '2px solid var(--border-subtle)',
                    }}
                  />
                  <div>
                    <div style={{ fontWeight: 700, fontSize: 14 }}>{opt.title}</div>
                    <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>{opt.subtitle}</div>
                  </div>
                </div>
                {active && <span className="badge badge-red">Ativo</span>}
              </button>
            );
          })}
        </div>
      </div>

      {/* Notifications */}
      <div className="sport-card" style={{ padding: 16, display: 'flex', flexDirection: 'column', gap: 10 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
          <Bell size={18} color="var(--star-gold)" />
          <h3 className="font-display" style={{ margin: 0, fontSize: 22 }}>
            ALERTAS E NOTIFICAÇÕES
          </h3>
        </div>
        <ToggleRow
          label="Aviso de Enquete Aberta"
          checked={store.session.notifications.notifyPollOpened}
          onChange={(v) =>
            store.updateNotifications({ ...store.session.notifications, notifyPollOpened: v })
          }
        />
        <ToggleRow
          label="Aviso de Times Publicados"
          checked={store.session.notifications.notifyTeamsPublished}
          onChange={(v) =>
            store.updateNotifications({ ...store.session.notifications, notifyTeamsPublished: v })
          }
        />
        <ToggleRow
          label="Aviso de Súmula Pós-Rodada"
          checked={store.session.notifications.notifyPostRoundSummary}
          onChange={(v) =>
            store.updateNotifications({ ...store.session.notifications, notifyPostRoundSummary: v })
          }
        />
      </div>

      {/* Director Identity & Master Password */}
      {isDirector && (
        <>
          <div className="sport-card" style={{ padding: 16, display: 'flex', flexDirection: 'column', gap: 12 }}>
            <h3 className="font-display" style={{ margin: 0, fontSize: 22 }}>
              IDENTIDADE DO CLUBE (ESCUDO)
            </h3>
            <div style={{ display: 'flex', alignItems: 'center', gap: 14, flexWrap: 'wrap' }}>
              <ClubCrestLogo customCrestUrl={store.clubConfig.customCrestUrl} size={64} />
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                <label className="btn btn-secondary btn-sm" style={{ cursor: 'pointer' }}>
                  <Camera size={15} /> Trocar Escudo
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
                    disabled={store.isSyncing}
                    onClick={() => store.updateClubCrest(null)}
                  >
                    <RotateCcw size={14} /> Restaurar Padrão
                  </button>
                )}
              </div>
            </div>
          </div>

          <form
            className="sport-card"
            style={{ padding: 16, display: 'flex', flexDirection: 'column', gap: 12 }}
            onSubmit={async (e) => {
              e.preventDefault();
              const ok = await store.changeMasterPassword(currentPwd, newPwd);
              if (ok) {
                setCurrentPwd('');
                setNewPwd('');
              }
            }}
          >
            <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
              <KeyRound size={18} color="var(--accent-red)" />
              <h3 className="font-display" style={{ margin: 0, fontSize: 22 }}>
                SENHA MESTRA DA DIRETORIA
              </h3>
            </div>
            <div>
              <label className="field-label">Senha Atual</label>
              <input
                className="input"
                type="password"
                required
                value={currentPwd}
                onChange={(e) => setCurrentPwd(e.target.value)}
              />
            </div>
            <div>
              <label className="field-label">Nova Senha (mín. 4 caracteres)</label>
              <input
                className="input"
                type="password"
                required
                minLength={4}
                value={newPwd}
                onChange={(e) => setNewPwd(e.target.value)}
              />
            </div>
            <button type="submit" className="btn btn-primary" disabled={store.isSyncing}>
              Alterar Senha da Diretoria
            </button>
          </form>
        </>
      )}

      {/* Logout */}
      <button className="btn btn-outline" style={{ width: '100%', color: '#FF6B77' }} onClick={store.logout}>
        <LogOut size={17} /> Sair da Conta
      </button>
    </div>
  );
};

const ToggleRow: React.FC<{
  label: string;
  checked: boolean;
  onChange: (val: boolean) => void;
}> = ({ label, checked, onChange }) => (
  <label
    className="sport-card-elevated"
    style={{
      padding: '10px 12px',
      display: 'flex',
      alignItems: 'center',
      justifyContent: 'space-between',
      cursor: 'pointer',
    }}
  >
    <span style={{ fontSize: 13.5, fontWeight: 600 }}>{label}</span>
    <input
      type="checkbox"
      checked={checked}
      onChange={(e) => onChange(e.target.checked)}
      style={{ width: 18, height: 18, accentColor: 'var(--accent-red)' }}
    />
  </label>
);
