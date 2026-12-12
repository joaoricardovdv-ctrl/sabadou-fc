import React, { useMemo, useState } from 'react';
import {
  CheckCircle2,
  ClipboardList,
  Copy,
  Edit3,
  Mail,
  MessageCircle,
  RotateCcw,
  Search,
  Tag,
  X,
} from 'lucide-react';
import { ClubCrestLogo, PlayerAvatar, SectionHeader } from '../components/ClubComponents';
import { DuesEngine } from '../domain/duesEngine';
import type { SabadouStore } from '../state/useSabadouStore';
import type { Player } from '../types/models';

type DuesFilter = 'ALL' | 'PENDING' | 'PAID';

export const MensalidadesScreen: React.FC<{ store: SabadouStore }> = ({ store }) => {
  const isDirector = store.session.role === 'DIRECTOR';
  const currentYm = store.currentYearMonth;
  const monthFullLabel = DuesEngine.formatMonthFullPtBr(currentYm);

  const [filter, setFilter] = useState<DuesFilter>('ALL');
  const [search, setSearch] = useState('');
  const [showEditConfig, setShowEditConfig] = useState(false);
  const [selectedPlayerId, setSelectedPlayerId] = useState<number | null>(null);

  const evaluated = useMemo(
    () =>
      [...store.players]
        .sort((a, b) => a.name.toLowerCase().localeCompare(b.name.toLowerCase(), 'pt-BR'))
        .map((player) => ({ player, status: DuesEngine.evaluateStatus(player, currentYm) })),
    [store.players, currentYm]
  );

  const paidCount = useMemo(() => evaluated.filter((e) => e.status.isPaid).length, [evaluated]);
  const pendingCount = evaluated.length - paidCount;

  const visible = useMemo(() => {
    const q = search.trim().toLowerCase();
    return evaluated.filter(({ player, status }) => {
      if (filter === 'PENDING' && status.isPaid) return false;
      if (filter === 'PAID' && !status.isPaid) return false;
      if (
        q &&
        !player.name.toLowerCase().includes(q) &&
        !(player.debtorBadge?.toLowerCase().includes(q))
      ) {
        return false;
      }
      return true;
    });
  }, [evaluated, filter, search]);

  const selectedPlayer = useMemo(
    () => (selectedPlayerId ? store.players.find((p) => p.id === selectedPlayerId) ?? null : null),
    [selectedPlayerId, store.players]
  );

  const copyText = async (text: string, msg: string) => {
    try {
      await navigator.clipboard.writeText(text);
      store.showToast(msg);
    } catch {
      store.showToast('Não foi possível copiar automaticamente.');
    }
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      {/* 1. HERO PIX CARD */}
      <div
        className="sport-card"
        style={{
          padding: 18,
          background: 'linear-gradient(135deg, #132054 0%, #192866 65%, #2B1633 100%)',
          borderColor: 'rgba(225,29,46,0.45)',
        }}
      >
        <div style={{ display: 'flex', alignItems: 'center', gap: 12, marginBottom: 12 }}>
          <ClubCrestLogo customCrestUrl={store.clubConfig.customCrestUrl} size={50} />
          <div style={{ flex: 1 }}>
            <span className="badge badge-red">{monthFullLabel}</span>
            <h2 className="font-display" style={{ margin: '4px 0 0', fontSize: 28, color: '#FFFFFF' }}>
              {store.duesConfig.title}
            </h2>
          </div>
          {isDirector && (
            <button
              className="btn btn-secondary btn-sm"
              onClick={() => setShowEditConfig(true)}
            >
              <Edit3 size={14} /> Editar Pix
            </button>
          )}
        </div>

        <p style={{ margin: '0 0 14px', fontSize: 13.5, lineHeight: 1.5, color: '#D9E2F5' }}>
          {store.duesConfig.description}
        </p>

        <div
          style={{
            background: 'rgba(11,19,51,0.72)',
            border: '1px solid rgba(148,167,206,0.28)',
            borderRadius: 12,
            padding: '12px 14px',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            gap: 10,
            flexWrap: 'wrap',
          }}
        >
          <div>
            <div style={{ fontSize: 11, fontWeight: 700, color: '#94A7CE', textTransform: 'uppercase' }}>
              Chave Pix Oficial
            </div>
            <div style={{ fontSize: 15, fontWeight: 800, color: '#FFFFFF', wordBreak: 'break-all' }}>
              {store.duesConfig.pixKey}
            </div>
          </div>
          <button
            className="btn btn-primary btn-sm"
            onClick={() =>
              copyText(store.duesConfig.pixKey, `Chave Pix copiada: ${store.duesConfig.pixKey}`)
            }
          >
            <Copy size={14} /> Copiar Chave Pix
          </button>
        </div>
      </div>

      {/* 2. OVERVIEW METRICS + COPY GROUP PENDING LIST */}
      <div className="sport-card" style={{ padding: 14, display: 'flex', flexDirection: 'column', gap: 12 }}>
        <div className="grid-3">
          <div className="sport-card-elevated" style={{ padding: 10, textAlign: 'center' }}>
            <div style={{ fontSize: 11, fontWeight: 700, color: 'var(--positive-green)' }}>PAGOS</div>
            <div className="font-display" style={{ fontSize: 28, color: 'var(--positive-green)' }}>
              {paidCount}
            </div>
          </div>
          <div className="sport-card-elevated" style={{ padding: 10, textAlign: 'center' }}>
            <div style={{ fontSize: 11, fontWeight: 700, color: 'var(--accent-red)' }}>PENDENTES</div>
            <div className="font-display" style={{ fontSize: 28, color: 'var(--accent-red)' }}>
              {pendingCount}
            </div>
          </div>
          <div className="sport-card-elevated" style={{ padding: 10, textAlign: 'center' }}>
            <div style={{ fontSize: 11, fontWeight: 700, color: 'var(--star-gold)' }}>QUITAÇÃO</div>
            <div className="font-display" style={{ fontSize: 28, color: 'var(--star-gold)' }}>
              {evaluated.length > 0 ? Math.round((paidCount / evaluated.length) * 100) : 0}%
            </div>
          </div>
        </div>

        {isDirector && (
          <button
            className="btn btn-secondary"
            style={{ width: '100%' }}
            onClick={() => {
              const msg = DuesEngine.buildPendingGroupListMessage(
                store.players,
                store.duesConfig,
                currentYm
              );
              copyText(msg, 'Lista de pendentes copiada para colar no grupo!');
            }}
          >
            <ClipboardList size={16} /> Copiar Lista de Pendentes p/ Grupo
          </button>
        )}
      </div>

      {/* 3. HEADER + SEARCH + FILTERS */}
      <SectionHeader
        title={`Controle dos Mensalistas (${evaluated.length})`}
        subtitle={
          isDirector
            ? 'Toque em um atleta para dar baixa, aplicar selo ou cobrar'
            : `Status atualizado automaticamente em ${monthFullLabel}`
        }
      />

      <div style={{ position: 'relative' }}>
        <Search
          size={17}
          color="var(--text-secondary)"
          style={{ position: 'absolute', left: 13, top: 13 }}
        />
        <input
          className="input"
          style={{ paddingLeft: 40 }}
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
          Todos ({evaluated.length})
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

      {/* 4. PLAYERS LIST */}
      <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
        {visible.map(({ player, status }) => {
          const isMe = store.loggedInPlayer?.id === player.id;
          return (
            <div
              key={player.id}
              className="sport-card"
              onClick={() => {
                if (isDirector) setSelectedPlayerId(player.id);
              }}
              style={{
                padding: '12px 14px',
                display: 'flex',
                alignItems: 'center',
                gap: 12,
                cursor: isDirector ? 'pointer' : 'default',
                background: isMe ? 'var(--highlight-row)' : 'var(--card-bg)',
              }}
            >
              <PlayerAvatar name={player.name} photoUrl={player.photoUrl} size={44} />
              <div style={{ flex: 1, minWidth: 0 }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: 6, flexWrap: 'wrap' }}>
                  <span style={{ fontWeight: 700, fontSize: 15 }}>{player.name}</span>
                  {isMe && <span className="badge badge-red">Você</span>}
                  {!status.isPaid && player.debtorBadge && (
                    <span className="badge badge-red">{player.debtorBadge}</span>
                  )}
                </div>
                <div style={{ fontSize: 12, color: 'var(--text-secondary)', marginTop: 3 }}>
                  {status.detailSubtitle}
                </div>
              </div>
              <span className={`badge ${status.isPaid ? 'badge-green' : 'badge-amber'}`}>
                {status.statusBadge}
              </span>
            </div>
          );
        })}
      </div>

      {showEditConfig && (
        <EditDuesConfigModal store={store} onClose={() => setShowEditConfig(false)} />
      )}

      {selectedPlayer && (
        <PlayerDuesActionModal
          store={store}
          player={selectedPlayer}
          onClose={() => setSelectedPlayerId(null)}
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
  const [desc, setDesc] = useState(store.duesConfig.description);
  const [pix, setPix] = useState(store.duesConfig.pixKey);
  const [template, setTemplate] = useState(store.duesConfig.billingMessageTemplate);

  return (
    <div className="overlay" onClick={onClose}>
      <div className="modal-card" onClick={(e) => e.stopPropagation()}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
          <h3 className="font-display" style={{ margin: 0, fontSize: 26 }}>
            EDITAR AVISO E CHAVE PIX
          </h3>
          <button className="icon-btn" onClick={onClose}>
            <X size={20} />
          </button>
        </div>
        <form
          onSubmit={async (e) => {
            e.preventDefault();
            await store.updateDuesConfig(title, desc, pix, template);
            onClose();
          }}
          style={{ display: 'flex', flexDirection: 'column', gap: 12 }}
        >
          <div>
            <label className="field-label">Título do Card</label>
            <input className="input" value={title} onChange={(e) => setTitle(e.target.value)} />
          </div>
          <div>
            <label className="field-label">Descrição (valor, vencimento, regras)</label>
            <textarea className="textarea" value={desc} onChange={(e) => setDesc(e.target.value)} />
          </div>
          <div>
            <label className="field-label">Chave Pix</label>
            <input className="input" value={pix} onChange={(e) => setPix(e.target.value)} />
          </div>
          <div>
            <label className="field-label">
              Modelo de cobrança ({'{nome}'}, {'{mes}'}, {'{pix}'})
            </label>
            <textarea
              className="textarea"
              value={template}
              onChange={(e) => setTemplate(e.target.value)}
            />
          </div>
          <button type="submit" className="btn btn-primary" disabled={store.isSyncing}>
            Salvar Configurações
          </button>
        </form>
      </div>
    </div>
  );
};

const PlayerDuesActionModal: React.FC<{
  store: SabadouStore;
  player: Player;
  onClose: () => void;
}> = ({ store, player, onClose }) => {
  const status = DuesEngine.evaluateStatus(player, store.currentYearMonth);
  const [advanceMonths, setAdvanceMonths] = useState(3);
  const [badgeInput, setBadgeInput] = useState(player.debtorBadge ?? '');
  const [whatsappInput, setWhatsappInput] = useState(player.whatsapp ?? '');
  const [billingText, setBillingText] = useState(() =>
    DuesEngine.renderBillingMessage(player, store.duesConfig, store.currentYearMonth)
  );

  return (
    <div className="overlay" onClick={onClose}>
      <div className="modal-card" onClick={(e) => e.stopPropagation()}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 14 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <PlayerAvatar name={player.name} photoUrl={player.photoUrl} size={46} />
            <div>
              <h3 className="font-display" style={{ margin: 0, fontSize: 24 }}>
                {player.name}
              </h3>
              <span className={`badge ${status.isPaid ? 'badge-green' : 'badge-amber'}`}>
                {status.statusBadge}
              </span>
            </div>
          </div>
          <button className="icon-btn" onClick={onClose}>
            <X size={20} />
          </button>
        </div>

        {/* 1. Payment actions */}
        <div className="sport-card-elevated" style={{ padding: 12, marginBottom: 14, display: 'flex', flexDirection: 'column', gap: 10 }}>
          <div className="field-label" style={{ marginBottom: 0 }}>
            Baixa de Pagamento
          </div>
          <div className="grid-2">
            <button
              className="btn btn-green btn-sm"
              disabled={store.isSyncing}
              onClick={async () => {
                await store.markCurrentMonthPaid(player.id);
                onClose();
              }}
            >
              <CheckCircle2 size={15} /> Mês Atual Pago
            </button>
            <button
              className="btn btn-primary btn-sm"
              disabled={store.isSyncing}
              onClick={async () => {
                await store.markFullYearPaid(player.id);
                onClose();
              }}
            >
              Ano Inteiro (12m)
            </button>
          </div>

          <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
            {[2, 3, 4, 6].map((m) => (
              <button
                key={m}
                className={`chip ${advanceMonths === m ? 'active' : ''}`}
                onClick={() => setAdvanceMonths(m)}
              >
                {m} meses
              </button>
            ))}
            <button
              className="btn btn-secondary btn-sm"
              style={{ flex: 1 }}
              disabled={store.isSyncing}
              onClick={async () => {
                await store.markAdvanceMonthsPaid(player.id, advanceMonths);
                onClose();
              }}
            >
              Pagar {advanceMonths}m Adiantado
            </button>
          </div>

          {status.isPaid && (
            <button
              className="btn btn-outline btn-sm"
              disabled={store.isSyncing}
              onClick={async () => {
                await store.reopenPlayerDues(player.id);
                onClose();
              }}
            >
              <RotateCcw size={14} /> Reabrir Pendência
            </button>
          )}
        </div>

        {/* 2. Debtor Badge */}
        <div className="sport-card-elevated" style={{ padding: 12, marginBottom: 14, display: 'flex', flexDirection: 'column', gap: 8 }}>
          <div className="field-label" style={{ marginBottom: 0 }}>
            <Tag size={12} style={{ verticalAlign: 'middle' }} /> Selo / Emoji de Devedor
          </div>
          <div className="chip-row">
            {DuesEngine.DEBTOR_BADGE_PRESETS.map((preset) => (
              <button
                key={preset}
                className={`chip ${badgeInput === preset ? 'active' : ''}`}
                onClick={() => setBadgeInput(preset)}
              >
                {preset}
              </button>
            ))}
          </div>
          <div style={{ display: 'flex', gap: 8 }}>
            <input
              className="input"
              placeholder="Ex: 💸 Jogou devendo"
              value={badgeInput}
              onChange={(e) => setBadgeInput(e.target.value)}
            />
            <button
              className="btn btn-primary btn-sm"
              onClick={() => store.updateDebtorBadge(player.id, badgeInput)}
            >
              Salvar
            </button>
            {player.debtorBadge && (
              <button
                className="btn btn-outline btn-sm"
                onClick={() => {
                  setBadgeInput('');
                  store.updateDebtorBadge(player.id, null);
                }}
              >
                Limpar
              </button>
            )}
          </div>
        </div>

        {/* 3. Billing via WhatsApp / Email */}
        <div className="sport-card-elevated" style={{ padding: 12, display: 'flex', flexDirection: 'column', gap: 10 }}>
          <div className="field-label" style={{ marginBottom: 0 }}>
            Cobrança Individual
          </div>
          <div style={{ display: 'flex', gap: 8 }}>
            <input
              className="input"
              placeholder="WhatsApp com DDD (ex: 11999998888)"
              value={whatsappInput}
              onChange={(e) => setWhatsappInput(e.target.value)}
            />
            <button
              className="btn btn-secondary btn-sm"
              onClick={() => store.updatePlayerWhatsapp(player.id, whatsappInput)}
            >
              Salvar Nº
            </button>
          </div>
          <textarea
            className="textarea"
            rows={3}
            value={billingText}
            onChange={(e) => setBillingText(e.target.value)}
          />
          <div className="grid-2">
            <a
              href={DuesEngine.buildWhatsappUrl(whatsappInput, billingText)}
              target="_blank"
              rel="noopener noreferrer"
              className="btn btn-green btn-sm"
              style={{ textDecoration: 'none' }}
            >
              <MessageCircle size={15} /> WhatsApp
            </a>
            {player.linkedEmail ? (
              <a
                href={DuesEngine.buildEmailUrl(
                  player.linkedEmail,
                  store.duesConfig,
                  billingText,
                  store.currentYearMonth
                )}
                className="btn btn-secondary btn-sm"
                style={{ textDecoration: 'none' }}
              >
                <Mail size={15} /> E-mail
              </a>
            ) : (
              <button
                className="btn btn-secondary btn-sm"
                onClick={async () => {
                  await navigator.clipboard.writeText(billingText);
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
