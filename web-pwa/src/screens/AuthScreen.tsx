import React, { useState } from 'react';
import {
  ArrowLeft,
  Eye,
  EyeOff,
  Lock,
  Mail,
  Shield,
  UserCheck,
  Users,
} from 'lucide-react';
import { ClubCrestLogo, PlayerAvatar, StarRatingBadge } from '../components/ClubComponents';
import type { SabadouStore } from '../state/useSabadouStore';
import type { Player } from '../types/models';

export const AuthScreen: React.FC<{ store: SabadouStore }> = ({ store }) => {
  const [tab, setTab] = useState<'PLAYER' | 'DIRECTOR'>('PLAYER');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPwd, setShowPwd] = useState(false);
  const [claimSearch, setClaimSearch] = useState('');
  const [confirmClaimPlayer, setConfirmClaimPlayer] = useState<Player | null>(null);

  // Step 2: Claim available player slot from the 28 mensalistas
  if (store.pendingPlayerEmail) {
    const filteredSlots = store.availableSlots.filter((p) =>
      p.name.toLowerCase().includes(claimSearch.trim().toLowerCase())
    );
    return (
      <div
        style={{
          minHeight: '100dvh',
          background: 'linear-gradient(180deg, #132054 0%, #0B1333 65%, #070D24 100%)',
          padding: '20px 16px 40px',
          display: 'flex',
          justifyContent: 'center',
        }}
      >
        <div style={{ width: '100%', maxWidth: 540, display: 'flex', flexDirection: 'column', gap: 14 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <button
              className="icon-btn"
              onClick={() => store.setPendingPlayerEmail(null)}
              aria-label="Voltar"
              style={{ color: '#FFFFFF' }}
            >
              <ArrowLeft size={22} />
            </button>
            <div>
              <h1 className="font-display" style={{ margin: 0, fontSize: 28, color: '#FFFFFF' }}>
                REIVINDICAR VAGA
              </h1>
              <div style={{ fontSize: 13, color: '#94A7CE' }}>
                Conectado como {store.pendingPlayerEmail}
              </div>
            </div>
          </div>

          <div className="sport-card" style={{ padding: 14 }}>
            <p style={{ margin: 0, fontSize: 13.5, lineHeight: 1.45, color: 'var(--text-primary)' }}>
              Selecione seu nome na lista de vagas livres cadastradas pela diretoria. Nos próximos
              acessos com este e-mail você entrará direto na Home.
            </p>
          </div>

          <input
            className="input"
            placeholder="Buscar seu nome na lista..."
            value={claimSearch}
            onChange={(e) => setClaimSearch(e.target.value)}
          />

          {filteredSlots.length === 0 ? (
            <div className="sport-card" style={{ padding: 24, textAlign: 'center' }}>
              <Users size={36} color="var(--text-secondary)" />
              <p style={{ margin: '10px 0 0', color: 'var(--text-secondary)' }}>
                Nenhuma vaga livre encontrada. Peça à diretoria para liberar ou cadastrar seu nome.
              </p>
            </div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              {filteredSlots.map((p) => (
                <button
                  key={p.id}
                  className="sport-card"
                  onClick={() => setConfirmClaimPlayer(p)}
                  style={{
                    width: '100%',
                    padding: '12px 14px',
                    display: 'flex',
                    alignItems: 'center',
                    gap: 12,
                    textAlign: 'left',
                  }}
                >
                  <PlayerAvatar name={p.name} photoUrl={p.photoUrl} size={44} />
                  <div style={{ flex: 1 }}>
                    <div style={{ fontWeight: 700, fontSize: 15, color: 'var(--text-primary)' }}>
                      {p.name}
                    </div>
                    <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
                      Vaga livre • Toque para vincular
                    </div>
                  </div>
                  <StarRatingBadge stars={p.stars} />
                </button>
              ))}
            </div>
          )}
        </div>

        {confirmClaimPlayer && (
          <div className="overlay" onClick={() => setConfirmClaimPlayer(null)}>
            <div className="modal-card" onClick={(e) => e.stopPropagation()}>
              <h3 className="font-display" style={{ margin: '0 0 8px', fontSize: 24 }}>
                CONFIRMAR VÍNCULO
              </h3>
              <p style={{ margin: '0 0 18px', fontSize: 14, color: 'var(--text-secondary)' }}>
                Vincular o e-mail <strong>{store.pendingPlayerEmail}</strong> ao atleta{' '}
                <strong>{confirmClaimPlayer.name}</strong>?
              </p>
              <div className="grid-2">
                <button
                  className="btn btn-outline"
                  onClick={() => setConfirmClaimPlayer(null)}
                >
                  Cancelar
                </button>
                <button
                  className="btn btn-primary"
                  disabled={store.isSyncing}
                  onClick={() => {
                    const id = confirmClaimPlayer.id;
                    setConfirmClaimPlayer(null);
                    store.claimPlayerSlot(id);
                  }}
                >
                  Confirmar
                </button>
              </div>
            </div>
          </div>
        )}
      </div>
    );
  }

  return (
    <div
      style={{
        minHeight: '100dvh',
        background: 'linear-gradient(180deg, #132054 0%, #0B1333 65%, #070D24 100%)',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        padding: '24px 16px',
      }}
    >
      <div style={{ width: '100%', maxWidth: 440, display: 'flex', flexDirection: 'column', gap: 20 }}>
        <div style={{ textAlign: 'center', display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 10 }}>
          <ClubCrestLogo customCrestUrl={store.clubConfig.customCrestUrl} size={96} />
          <div>
            <h1
              className="font-display"
              style={{ margin: 0, fontSize: 38, color: '#FFFFFF', lineHeight: 1 }}
            >
              SABADOU FC
            </h1>
            <p style={{ margin: '6px 0 0', fontSize: 13.5, color: '#94A7CE' }}>
              {store.clubConfig.clubName} • Portal Oficial
            </p>
          </div>
        </div>

        <div className="sport-card" style={{ padding: 20 }}>
          {/* Role tabs */}
          <div
            className="grid-2"
            style={{
              background: 'var(--input-bg)',
              padding: 4,
              borderRadius: 12,
              marginBottom: 18,
              border: '1px solid var(--border-subtle)',
            }}
          >
            <button
              className="btn btn-sm"
              style={{
                background: tab === 'PLAYER' ? 'var(--accent-red)' : 'transparent',
                color: tab === 'PLAYER' ? '#FFFFFF' : 'var(--text-secondary)',
              }}
              onClick={() => {
                setTab('PLAYER');
                store.setAuthError(null);
              }}
            >
              <UserCheck size={16} /> Jogador
            </button>
            <button
              className="btn btn-sm"
              style={{
                background: tab === 'DIRECTOR' ? 'var(--accent-red)' : 'transparent',
                color: tab === 'DIRECTOR' ? '#FFFFFF' : 'var(--text-secondary)',
              }}
              onClick={() => {
                setTab('DIRECTOR');
                store.setAuthError(null);
              }}
            >
              <Shield size={16} /> Diretoria
            </button>
          </div>

          {tab === 'PLAYER' ? (
            <form
              onSubmit={(e) => {
                e.preventDefault();
                store.identifyPlayerByEmail(email);
              }}
              style={{ display: 'flex', flexDirection: 'column', gap: 14 }}
            >
              <div>
                <label className="field-label">Seu e-mail de jogador</label>
                <div style={{ position: 'relative' }}>
                  <Mail
                    size={17}
                    color="var(--text-secondary)"
                    style={{ position: 'absolute', left: 13, top: 13 }}
                  />
                  <input
                    type="email"
                    className="input"
                    style={{ paddingLeft: 40 }}
                    placeholder="seuemail@gmail.com"
                    value={email}
                    onChange={(e) => {
                      setEmail(e.target.value);
                      store.setAuthError(null);
                    }}
                    required
                  />
                </div>
                <p style={{ margin: '6px 0 0', fontSize: 12, color: 'var(--text-secondary)' }}>
                  Se for seu primeiro acesso, você escolherá seu nome entre os{' '}
                  {store.players.length} mensalistas cadastrados pela diretoria.
                </p>
              </div>

              {store.authError && (
                <div className="badge badge-red" style={{ padding: '8px 12px', borderRadius: 10 }}>
                  {store.authError}
                </div>
              )}

              <button type="submit" className="btn btn-primary" style={{ width: '100%' }}>
                Entrar como Jogador
              </button>
            </form>
          ) : (
            <form
              onSubmit={(e) => {
                e.preventDefault();
                store.attemptDirectorLogin(password);
              }}
              style={{ display: 'flex', flexDirection: 'column', gap: 14 }}
            >
              <div>
                <label className="field-label">Senha da Diretoria</label>
                <div style={{ position: 'relative' }}>
                  <Lock
                    size={17}
                    color="var(--text-secondary)"
                    style={{ position: 'absolute', left: 13, top: 13 }}
                  />
                  <input
                    type={showPwd ? 'text' : 'password'}
                    className="input"
                    style={{ paddingLeft: 40, paddingRight: 44 }}
                    placeholder="Digite a senha mestra"
                    value={password}
                    onChange={(e) => {
                      setPassword(e.target.value);
                      store.setAuthError(null);
                    }}
                    disabled={store.lockoutRemainingSeconds > 0}
                    required
                  />
                  <button
                    type="button"
                    onClick={() => setShowPwd((v) => !v)}
                    aria-label="Mostrar senha"
                    style={{
                      position: 'absolute',
                      right: 10,
                      top: 8,
                      padding: 4,
                      color: 'var(--text-secondary)',
                    }}
                  >
                    {showPwd ? <EyeOff size={18} /> : <Eye size={18} />}
                  </button>
                </div>
              </div>

              {store.lockoutRemainingSeconds > 0 && (
                <div className="badge badge-amber" style={{ padding: '8px 12px', borderRadius: 10 }}>
                  Bloqueado por {store.lockoutRemainingSeconds}s
                </div>
              )}

              {store.authError && (
                <div className="badge badge-red" style={{ padding: '8px 12px', borderRadius: 10 }}>
                  {store.authError}
                </div>
              )}

              <button
                type="submit"
                className="btn btn-primary"
                style={{ width: '100%' }}
                disabled={store.lockoutRemainingSeconds > 0}
              >
                Acessar Painel da Diretoria
              </button>
            </form>
          )}
        </div>
      </div>
    </div>
  );
};
