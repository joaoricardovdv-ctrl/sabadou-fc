import React, { useState } from 'react';
import { ArrowLeft, CheckCircle2, Lock, Mail, Shield, Users } from 'lucide-react';
import { ClubCrestLogo, PlayerAvatar, StarRatingBadge } from '../components/ClubComponents';
import type { SabadouStore } from '../state/useSabadouStore';

export const AuthScreen: React.FC<{ store: SabadouStore }> = ({ store }) => {
  const [mode, setMode] = useState<'SELECT' | 'PLAYER' | 'DIRECTOR'>('SELECT');
  const [emailInput, setEmailInput] = useState('');
  const [passwordInput, setPasswordInput] = useState('');
  const [slotSearch, setSlotSearch] = useState('');

  const handleBack = () => {
    store.setAuthError(null);
    store.setPendingPlayerEmail(null);
    setMode('SELECT');
  };

  if (store.pendingPlayerEmail) {
    const filteredSlots = store.availableSlots.filter((p) =>
      p.name.toLowerCase().includes(slotSearch.trim().toLowerCase())
    );
    return (
      <div
        style={{
          minHeight: '100dvh',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          padding: 18,
          background: 'linear-gradient(160deg, #0B1333 0%, #132054 55%, #09102B 100%)',
        }}
      >
        <div className="sport-card" style={{ width: '100%', maxWidth: 480, padding: 22 }}>
          <button className="btn btn-ghost btn-sm" onClick={handleBack} style={{ marginBottom: 10, paddingLeft: 0 }}>
            <ArrowLeft size={16} /> Voltar
          </button>
          <div style={{ display: 'flex', alignItems: 'center', gap: 12, marginBottom: 14 }}>
            <ClubCrestLogo customCrestUrl={store.clubConfig.customCrestUrl} size={46} />
            <div>
              <h2 className="font-display" style={{ margin: 0, fontSize: 26 }}>
                VINCULE SUA VAGA
              </h2>
              <p style={{ margin: '2px 0 0', fontSize: 13, color: 'var(--text-secondary)' }}>
                E-mail: <strong style={{ color: 'var(--text-primary)' }}>{store.pendingPlayerEmail}</strong>
              </p>
            </div>
          </div>
          <p style={{ fontSize: 13.5, color: 'var(--text-secondary)', marginTop: 0 }}>
            Selecione seu nome na lista oficial do elenco para vincular seu e-mail e entrar automaticamente nos próximos acessos.
          </p>

          <input
            className="input"
            placeholder="Buscar seu nome..."
            value={slotSearch}
            onChange={(e) => setSlotSearch(e.target.value)}
            style={{ marginBottom: 12 }}
          />

          {store.authError && (
            <div className="badge badge-red" style={{ width: '100%', padding: '10px 12px', marginBottom: 12, borderRadius: 10 }}>
              {store.authError}
            </div>
          )}

          {filteredSlots.length === 0 ? (
            <div className="sport-card-elevated" style={{ padding: 16, textAlign: 'center', color: 'var(--text-secondary)', fontSize: 13.5 }}>
              Nenhuma vaga livre encontrada. Peça à Diretoria para cadastrar ou desvincular seu perfil.
            </div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: 8, maxHeight: 340, overflowY: 'auto' }}>
              {filteredSlots.map((player) => (
                <button
                  key={player.id}
                  className="sport-card-elevated"
                  disabled={store.isSyncing}
                  onClick={() => store.claimPlayerSlot(player.id)}
                  style={{
                    padding: '10px 12px',
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between',
                    gap: 10,
                    textAlign: 'left',
                    width: '100%',
                  }}
                >
                  <div style={{ display: 'flex', alignItems: 'center', gap: 10, minWidth: 0 }}>
                    <PlayerAvatar name={player.name} photoUrl={player.photoUrl} size={38} />
                    <div style={{ minWidth: 0 }}>
                      <div style={{ fontWeight: 700, fontSize: 14.5, color: 'var(--text-primary)' }}>{player.name}</div>
                      <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>Vaga livre • Clique para vincular</div>
                    </div>
                  </div>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexShrink: 0 }}>
                    <StarRatingBadge stars={player.stars} />
                    <CheckCircle2 size={18} color="var(--positive-green)" />
                  </div>
                </button>
              ))}
            </div>
          )}
        </div>
      </div>
    );
  }

  return (
    <div
      style={{
        minHeight: '100dvh',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        padding: 18,
        background: 'linear-gradient(160deg, #0B1333 0%, #132054 55%, #09102B 100%)',
      }}
    >
      <div className="sport-card" style={{ width: '100%', maxWidth: 440, padding: 26 }}>
        <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', textAlign: 'center', marginBottom: 22 }}>
          <ClubCrestLogo customCrestUrl={store.clubConfig.customCrestUrl} size={86} />
          <h1 className="font-display" style={{ margin: '14px 0 4px', fontSize: 34, lineHeight: 1, letterSpacing: '0.03em' }}>
            {store.clubConfig.clubName.toUpperCase()}
          </h1>
          <p style={{ margin: 0, fontSize: 13.5, color: 'var(--text-secondary)' }}>
            Gestão oficial da pelada de sábado • Web PWA
          </p>
        </div>

        {mode === 'SELECT' && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
            <button
              className="btn btn-primary"
              style={{ width: '100%', minHeight: 52, fontSize: 15.5 }}
              onClick={() => {
                store.setAuthError(null);
                setMode('PLAYER');
              }}
            >
              <Users size={20} /> Sou Jogador
            </button>

            <button
              className="btn btn-secondary"
              style={{ width: '100%', minHeight: 52, fontSize: 15.5 }}
              onClick={() => {
                store.setAuthError(null);
                setMode('DIRECTOR');
              }}
            >
              <Shield size={20} /> Sou da Diretoria
            </button>

            <p style={{ margin: '8px 0 0', textAlign: 'center', fontSize: 12, color: 'var(--text-secondary)' }}>
              Conectado em tempo real ao banco oficial do clube ({store.players.length} atletas no elenco)
            </p>
          </div>
        )}

        {mode === 'PLAYER' && (
          <form
            onSubmit={(e) => {
              e.preventDefault();
              store.identifyPlayerByEmail(emailInput);
            }}
            style={{ display: 'flex', flexDirection: 'column', gap: 14 }}
          >
            <button
              type="button"
              className="btn btn-ghost btn-sm"
              onClick={handleBack}
              style={{ alignSelf: 'flex-start', paddingLeft: 0 }}
            >
              <ArrowLeft size={16} /> Trocar perfil
            </button>
            <div>
              <label className="field-label">Seu E-mail</label>
              <div style={{ position: 'relative' }}>
                <input
                  className="input"
                  type="email"
                  autoFocus
                  required
                  placeholder="ex: seuemail@gmail.com"
                  value={emailInput}
                  onChange={(e) => setEmailInput(e.target.value)}
                />
              </div>
              <p style={{ margin: '6px 0 0', fontSize: 12, color: 'var(--text-secondary)' }}>
                Se for seu primeiro acesso, você escolherá seu nome na lista oficial do Sabadou FC.
              </p>
            </div>
            {store.authError && (
              <div className="badge badge-red" style={{ width: '100%', padding: '10px 12px', borderRadius: 10 }}>
                {store.authError}
              </div>
            )}
            <button type="submit" className="btn btn-primary" style={{ width: '100%', minHeight: 48 }}>
              <Mail size={18} /> Entrar como Jogador
            </button>
          </form>
        )}

        {mode === 'DIRECTOR' && (
          <form
            onSubmit={(e) => {
              e.preventDefault();
              store.attemptDirectorLogin(passwordInput);
            }}
            style={{ display: 'flex', flexDirection: 'column', gap: 14 }}
          >
            <button
              type="button"
              className="btn btn-ghost btn-sm"
              onClick={handleBack}
              style={{ alignSelf: 'flex-start', paddingLeft: 0 }}
            >
              <ArrowLeft size={16} /> Trocar perfil
            </button>
            <div>
              <label className="field-label">Senha da Diretoria</label>
              <input
                className="input"
                type="password"
                autoFocus
                required
                disabled={store.lockoutRemainingSeconds > 0}
                placeholder="Digite a senha mestra..."
                value={passwordInput}
                onChange={(e) => setPasswordInput(e.target.value)}
              />
            </div>
            {store.lockoutRemainingSeconds > 0 && (
              <div className="badge badge-amber" style={{ width: '100%', padding: '10px 12px', borderRadius: 10 }}>
                Bloqueado por segurança: aguarde {store.lockoutRemainingSeconds}s
              </div>
            )}
            {store.authError && (
              <div className="badge badge-red" style={{ width: '100%', padding: '10px 12px', borderRadius: 10 }}>
                {store.authError}
              </div>
            )}
            <button
              type="submit"
              className="btn btn-primary"
              style={{ width: '100%', minHeight: 48 }}
              disabled={store.lockoutRemainingSeconds > 0}
            >
              <Lock size={18} /> Acessar Painel da Diretoria
            </button>
          </form>
        )}
      </div>
    </div>
  );
};
