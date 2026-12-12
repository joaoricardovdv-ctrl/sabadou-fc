import React, { useMemo, useState } from 'react';
import {
  CalendarCheck,
  CheckCircle2,
  ClipboardCopy,
  Copy,
  Edit3,
  Mail,
  MessageCircle,
  RotateCcw,
  Search,
  Sparkles,
  Wallet,
  X,
} from 'lucide-react';
import { PlayerAvatar, SectionHeader } from '../components/ClubComponents';
import { DuesEngine } from '../domain/duesEngine';
import type { SabadouStore } from '../state/useSabadouStore';
import type { Player } from '../types/models';

type DuesFilter = 'ALL' | 'PENDING' | 'PAID';

export const MensalidadesScreen: React.FC<{ store: SabadouStore }> = ({ store }) => {
  const isDirector = store.session.role === 'DIRECTOR';
  const [search, setSearch] = useState('');
  const [filter, setFilter] = useState<DuesFilter>('ALL');
  const [showPixModal, setShowPixModal] = useState(false);
  const [selectedPlayer, setSelectedPlayer] = useState<Player | null>(null);

  const monthFull = useMemo(
    () => DuesEngine.formatMonthFullPtBr(store.currentYearMonth),
    [store.currentYearMonth]
  );

  const evaluatedPlayers = useMemo(() => {
    return store.players.map((player) => ({
      player,
      status: DuesEngine.evaluateStatus(player, store.currentYearMonth),
    }));
  }, [store.players, store.currentYearMonth]);

  const paidCount = useMemo(
    () => evaluatedPlayers.filter((e) => e.status.isPaid).length,
    [evaluatedPlayers]
  );
  const pendingCount = evaluatedPlayers.length - paidCount;

  const filteredList = useMemo(() => {
    const q = search.trim().toLowerCase();
    return evaluatedPlayers
      .filter(({ player, status }) => {
        if (filter === 'PENDING' && status.isPaid) return false;
        if (filter === 'PAID' && !status.isPaid) return false;
        if (!q) return true;
        return player.name.toLowerCase().includes(q);
      })
      .sort((a, b) => {
        if (a.status.isPaid !== b.status.isPaid) return a.status.isPaid ? 1 : -1;
        return a.player.name.toLowerCase().localeCompare(b.player.name.toLowerCase(), 'pt-BR');
      });
  }, [evaluatedPlayers, filter, search]);

  const copyPix = async () => {
    try {
      await navigator.clipboard.writeText(store.duesConfig.pixKey);
      store.showToast('Chave Pix copiada! Cole no app do seu banco.');
    } catch {
      store.showToast('Não foi possível copiar automaticamente.');
    }
  };

  const copyGroupPendingList = async () => {
    const msg = DuesEngine.buildPendingGroupListMessage(
      store.players,
      store.duesConfig,
      store.currentYearMonth
    );
    try {
      await navigator.clipboard.writeText(msg);
      store.showToast('Lista de pendentes copiada! Cole no grupo do WhatsApp.');
    } catch {
      store.showToast('Não foi possível copiar automaticamente.');
    }
  };

  const liveSelectedPlayer = selectedPlayer
    ? store.players.find((p) => p.id === selectedPlayer.id) ?? selectedPlayer
    : null;

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <SectionHeader
        title="MENSALIDADES"
        subtitle={`Referência automática • ${monthFull}`}
      />

      {/* Club Pix Hero Card */}
      <div
        className="sport-card"
        style={{
          background: 'linear-gradient(135deg, #132054 0%, #1D2F78 65%, #3B1228 100%)',
          borderColor: 'rgba(225,29,46,0.55)',
          color: '#FFFFFF',
          padding: 18,
          display: 'flex',
          flexDirection: 'column',
          gap: 12,
        }}
      >
        <div style={{ display: 'flex', alignItems: 'flex-start', justifyContent: 'space-between', gap: 10 }}>
          <div>
            <span className="badge badge-red">
              <Wallet size={12} /> TESOURARIA OFICIAL
            </span>
            <h3 className="font-display" style={{ margin: '8px 0 4px', fontSize: 28, color: '#FFFFFF', lineHeight: 1.05 }}>
              {store.duesConfig.title}
            </h3>
          </div>
          {isDirector && (
            <button
              className="btn btn-secondary btn-sm"
              style={{ background: 'rgba(255,255,255,0.12)', color: '#FFFFFF', borderColor: 'rgba(255,255,255,0.2)' }}
              onClick={() => setShowPixModal(true)}
            >
              <Edit3 size={14} /> Editar Aviso / Pix
            </button>
          )}
        </div>

        <p style={{ margin: 0, fontSize: 13.5, color: '#D7E2F7', lineHeight: 1.45, whiteSpace: 'pre-line' }}>
          {store.duesConfig.description}
        </p>

        <div
          style={{
            background: 'rgba(11,19,51,0.58)',
            border: '1px solid rgba(255,255,255,0.18)',
            borderRadius: 12,
            padding: 12,
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            gap: 10,
            flexWrap: 'wrap',
          }}
        >
          <div style={{ minWidth: 0 }}>
            <div style={{ fontSize: 11, fontWeight: 700, color: '#94A7CE', textTransform: 'uppercase' }}>
              Chave Pix do Clube
            </div>
            <div style={{ fontSize: 15.5, fontWeight: 800, color: '#FFFFFF', wordBreak: 'break-all' }}>
              {store.duesConfig.pixKey}
            </div>
          </div>
          <button className="btn btn-primary btn-sm" onClick={copyPix}>
            <Copy size={15} /> Copiar Chave Pix
          </button>
        </div>
      </div>

      {/* Overview Stats + Group Copy */}
      <div className="grid-3">
        <div className="sport-card" style={{ padding: 12, textAlign: 'center' }}>
          <div style={{ fontSize: 11, color: 'var(--text-secondary)', fontWeight: 700 }}>EM DIA</div>
          <div className="font-display" style={{ fontSize: 28, color: 'var(--positive-green)' }}>
            {paidCount}
          </div>
        </div>
        <div className="sport-card" style={{ padding: 12, textAlign: 'center' }}>
          <div style={{ fontSize: 11, color: 'var(--text-secondary)', fontWeight: 700 }}>PENDENTES</div>
          <div className="font-display" style={{ fontSize: 28, color: 'var(--accent-red)' }}>
            {pendingCount}
          </div>
        </div>
        <div className="sport-card" style={{ padding: 12, textAlign: 'center' }}>
          <div style={{ fontSize: 11, color: 'var(--text-secondary)', fontWeight: 700 }}>ELENCO</div>
          <div className="font-display" style={{ fontSize: 28 }}>
            {store.players.length}
          </div>
        </div>
      </div>

      {isDirector && (
        <button className="btn btn-secondary" style={{ width: '100%' }} onClick={copyGroupPendingList}>
          <ClipboardCopy size={17} /> Copiar Lista de Pendentes para o Grupo
        </button>
      )}

      {/* Search & Filter Chips */}
      <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
        <div style={{ position: 'relative' }}>
          <Search
            size={16}
            color="var(--text-secondary)"
            style={{ position: 'absolute', left: 13, top: '50%', transform: 'translateY(-50%)' }}
          />
          <input
            className="input"
            style={{ paddingLeft: 38 }}
            placeholder="Buscar mensalista..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>

        <div className="chip-row">
          <button
            className={`chip ${filter === 'ALL' ? 'active' : ''}`}
            onClick={() => setFilter('ALL')}
          >
            Todos ({evaluatedPlayers.length})
          </button>
          <button
            className={`chip ${filter === 'PENDING' ? 'active' : ''}`}
            onClick={() => setFilter('PENDING')}
          >
            Pendentes ({pendingCount})
          </button>
          <button
            className={`chip ${filter === 'PAID' ? 'active' : ''}`}
            onClick={() => setFilter('PAID')}
          >
            Pagos ({paidCount})
          </button>
        </div>
      </div>

      {/* Players Dues List */}
      <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
        {filteredList.map(({ player, status }) => {
          const isMe = store.loggedInPlayer?.id === player.id;
          return (
            <div
              key={player.id}
              className="sport-card"
              onClick={() => {
                if (isDirector) setSelectedPlayer(player);
              }}
              style={{
                padding: 12,
                cursor: isDirector ? 'pointer' : 'default',
                background: isMe ? 'var(--highlight-row)' : 'var(--card-bg)',
                borderColor: !status.isPaid
                  ? 'rgba(225,29,46,0.42)'
                  : 'rgba(34,197,94,0.35)',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'space-between',
                gap: 10,
              }}
            >
              <div style={{ display: 'flex', alignItems: 'center', gap: 11, minWidth: 0 }}>
                <PlayerAvatar name={player.name} photoUrl={player.photoUrl} size={44} />
                <div style={{ minWidth: 0 }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 6, flexWrap: 'wrap' }}>
                    <strong style={{ fontSize: 15 }}>{player.name}</strong>
                    {isMe && <span className="badge badge-red">Você</span>}
                  </div>
                  <div style={{ fontSize: 12, color: 'var(--text-secondary)', marginTop: 2 }}>
                    {status.detailSubtitle}
                  </div>
                  {!status.isPaid && player.debtorBadge && (
                    <div style={{ marginTop: 5 }}>
                      <span className="badge badge-amber">{player.debtorBadge}</span>
                    </div>
                  )}
                </div>
              </div>

              <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'flex-end', gap: 5, flexShrink: 0 }}>
                <span className={`badge ${status.isPaid ? 'badge-green' : 'badge-red'}`}>
                  {status.isPaid ? <CheckCircle2 size={11} /> : null}
                  {status.statusBadge}
                </span>
                {isDirector && (
                  <span style={{ fontSize: 11, color: 'var(--text-secondary)' }}>Toque p/ gerenciar</span>
                )}
              </div>
            </div>
          );
        })}
      </div>

      {showPixModal && (
        <EditDuesConfigModal store={store} onClose={() => setShowPixModal(false)} />
      )}

      {liveSelectedPlayer && (
        <DirectorPlayerDuesModal
          store={store}
          player={liveSelectedPlayer}
          onClose={() => setSelectedPlayer(null)}
        />
      )}
    </div>
  );
};

const EditDuesConfigModal: React.FC<{ store: SabadouStore; onClose: () => void }> = ({
  store,
  onClose,
}) => {
  const [title, setTitle] = useState(store.duesConfig.title);
  const [description, setDescription] = useState(store.duesConfig.description);
  const [pixKey, setPixKey] = useState(store.duesConfig.pixKey);
  const [template, setTemplate] = useState(store.duesConfig.billingMessageTemplate);

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    await store.updateDuesConfig(title, description, pixKey, template);
    onClose();
  };

  return (
    <div className="overlay" onClick={onClose}>
      <form className="modal-card" onClick={(e) => e.stopPropagation()} onSubmit={handleSave}>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 14 }}>
          <h3 className="font-display" style={{ margin: 0, fontSize: 25 }}>
            EDITAR AVISO E CHAVE PIX
          </h3>
          <button type="button" className="icon-btn" onClick={onClose}>
            <X size={20} />
          </button>
        </div>

        <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          <div>
            <label className="field-label">Título do Cartão</label>
            <input className="input" value={title} onChange={(e) => setTitle(e.target.value)} />
          </div>
          <div>
            <label className="field-label">Descrição (Valor, Vencimento e Regras)</label>
            <textarea className="textarea" value={description} onChange={(e) => setDescription(e.target.value)} />
          </div>
          <div>
            <label className="field-label">Chave Pix</label>
            <input className="input" value={pixKey} onChange={(e) => setPixKey(e.target.value)} />
          </div>
          <div>
            <label className="field-label">Modelo da Mensagem de Cobrança</label>
            <textarea className="textarea" rows={4} value={template} onChange={(e) => setTemplate(e.target.value)} />
            <div style={{ fontSize: 11.5, color: 'var(--text-secondary)', marginTop: 4 }}>
              Variáveis automáticas: <code>{'{nome}'}</code>, <code>{'{mes}'}</code> e <code>{'{pix}'}</code>
            </div>
          </div>

          <div style={{ display: 'flex', gap: 10 }}>
            <button type="button" className="btn btn-secondary" style={{ flex: 1 }} onClick={onClose}>
              Cancelar
            </button>
            <button type="submit" className="btn btn-primary" style={{ flex: 1 }} disabled={store.isSyncing}>
              {store.isSyncing ? 'Salvando...' : 'Salvar'}
            </button>
          </div>
        </div>
      </form>
    </div>
  );
};

const DirectorPlayerDuesModal: React.FC<{
  store: SabadouStore;
  player: Player;
  onClose: () => void;
}> = ({ store, player, onClose }) => {
  const status = DuesEngine.evaluateStatus(player, store.currentYearMonth);
  const [advanceMonths, setAdvanceMonths] = useState(3);
  const [customBadge, setCustomBadge] = useState(player.debtorBadge ?? '');
  const [whatsappInput, setWhatsappInput] = useState(player.whatsapp ?? '');
  const [billingMessage, setBillingMessage] = useState(() =>
    DuesEngine.renderBillingMessage(player, store.duesConfig, store.currentYearMonth)
  );

  return (
    <div className="overlay" onClick={onClose}>
      <div className="modal-card" onClick={(e) => e.stopPropagation()}>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 12 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <PlayerAvatar name={player.name} photoUrl={player.photoUrl} size={46} />
            <div>
              <h3 className="font-display" style={{ margin: 0, fontSize: 24 }}>
                {player.name.toUpperCase()}
              </h3>
              <span className={`badge ${status.isPaid ? 'badge-green' : 'badge-red'}`}>
                {status.statusBadge} • {status.detailSubtitle}
              </span>
            </div>
          </div>
          <button className="icon-btn" onClick={onClose}>
            <X size={20} />
          </button>
        </div>

        {/* Baixa de Pagamento */}
        <div className="sport-card-elevated" style={{ padding: 12, marginBottom: 14, display: 'flex', flexDirection: 'column', gap: 10 }}>
          <div style={{ fontSize: 12, fontWeight: 800, color: 'var(--text-secondary)', textTransform: 'uppercase' }}>
            Dar Baixa na Mensalidade
          </div>
          <div className="grid-2">
            <button
              className="btn btn-green btn-sm"
              disabled={store.isSyncing}
              onClick={() => store.markCurrentMonthPaid(player.id)}
            >
              <CheckCircle2 size={15} /> Mês Atual Pago
            </button>
            <button
              className="btn btn-primary btn-sm"
              disabled={store.isSyncing}
              onClick={() => store.markFullYearPaid(player.id)}
            >
              <CalendarCheck size={15} /> Ano Inteiro (12m)
            </button>
          </div>

          <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            <select
              className="select"
              style={{ flex: 1, padding: '8px 10px' }}
              value={advanceMonths}
              onChange={(e) => setAdvanceMonths(Number(e.target.value))}
            >
              {[2, 3, 4, 5, 6, 9, 12].map((m) => (
                <option key={m} value={m}>
                  Adiantado: {m} meses (até{' '}
                  {DuesEngine.formatMonthShortPtBr(
                    DuesEngine.computePaidUntilForAdvanceMonths(store.currentYearMonth, m)
                  )}
                  )
                </option>
              ))}
            </select>
            <button
              className="btn btn-secondary btn-sm"
              disabled={store.isSyncing}
              onClick={() => store.markAdvanceMonthsPaid(player.id, advanceMonths)}
            >
              Aplicar
            </button>
          </div>

          {status.isPaid && (
            <button
              className="btn btn-outline btn-sm"
              disabled={store.isSyncing}
              onClick={() => store.reopenPlayerDues(player.id)}
            >
              <RotateCcw size={14} /> Reabrir Pendência
            </button>
          )}
        </div>

        {/* Selo / Emoji de Jogou Devendo */}
        <div className="sport-card-elevated" style={{ padding: 12, marginBottom: 14, display: 'flex', flexDirection: 'column', gap: 10 }}>
          <div style={{ fontSize: 12, fontWeight: 800, color: 'var(--text-secondary)', textTransform: 'uppercase' }}>
            <Sparkles size={13} style={{ verticalAlign: 'middle' }} /> Selo / Emoji de Pendência
          </div>
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6 }}>
            {DuesEngine.DEBTOR_BADGE_PRESETS.map((preset) => (
              <button
                key={preset}
                type="button"
                className={`chip ${customBadge === preset ? 'active' : ''}`}
                style={{ minHeight: 30, fontSize: 12, padding: '4px 10px' }}
                onClick={() => setCustomBadge(preset)}
              >
                {preset}
              </button>
            ))}
          </div>
          <div style={{ display: 'flex', gap: 8 }}>
            <input
              className="input"
              placeholder="Ou digite um emoji + tag..."
              value={customBadge}
              onChange={(e) => setCustomBadge(e.target.value)}
            />
            <button
              className="btn btn-secondary btn-sm"
              disabled={store.isSyncing}
              onClick={() => store.updateDebtorBadge(player.id, customBadge)}
            >
              Salvar
            </button>
            {player.debtorBadge && (
              <button
                className="btn btn-ghost btn-sm"
                disabled={store.isSyncing}
                onClick={() => {
                  setCustomBadge('');
                  store.updateDebtorBadge(player.id, null);
                }}
              >
                Limpar
              </button>
            )}
          </div>
        </div>

        {/* Cobrança em 1 Clique (WhatsApp & E-mail) */}
        <div className="sport-card-elevated" style={{ padding: 12, display: 'flex', flexDirection: 'column', gap: 10 }}>
          <div style={{ fontSize: 12, fontWeight: 800, color: 'var(--text-secondary)', textTransform: 'uppercase' }}>
            Cobrança em 1 Clique (WhatsApp & E-mail)
          </div>
          <div style={{ display: 'flex', gap: 8 }}>
            <input
              className="input"
              placeholder="WhatsApp com DDD (ex: 11999999999)"
              value={whatsappInput}
              onChange={(e) => setWhatsappInput(e.target.value)}
            />
            <button
              className="btn btn-secondary btn-sm"
              disabled={store.isSyncing}
              onClick={() => store.updatePlayerWhatsapp(player.id, whatsappInput)}
            >
              Salvar nº
            </button>
          </div>
          <textarea
            className="textarea"
            rows={4}
            value={billingMessage}
            onChange={(e) => setBillingMessage(e.target.value)}
          />
          <div className="grid-2">
            <a
              href={DuesEngine.buildWhatsappUrl(whatsappInput || player.whatsapp, billingMessage)}
              target="_blank"
              rel="noopener noreferrer"
              className="btn btn-green btn-sm"
              style={{ textDecoration: 'none' }}
            >
              <MessageCircle size={15} /> Cobrar no WhatsApp
            </a>
            {player.linkedEmail ? (
              <a
                href={DuesEngine.buildEmailUrl(
                  player.linkedEmail,
                  store.duesConfig,
                  billingMessage,
                  store.currentYearMonth
                )}
                className="btn btn-secondary btn-sm"
                style={{ textDecoration: 'none' }}
              >
                <Mail size={15} /> Enviar E-mail
              </a>
            ) : (
              <button
                className="btn btn-secondary btn-sm"
                onClick={async () => {
                  await navigator.clipboard.writeText(billingMessage);
                  store.showToast('Mensagem de cobrança copiada!');
                }}
              >
                <Copy size={15} /> Copiar Texto
              </button>
            )}
          </div>
        </div>
      </div>
    </div>
  );
};
