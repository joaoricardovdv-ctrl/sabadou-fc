import React, { useMemo, useState } from 'react';
import { AlertCircle, Camera, Edit3, Search, Trash2, Unlink, UserPlus, X } from 'lucide-react';
import { PlayerAvatar, SectionHeader, StarRatingBadge } from '../components/ClubComponents';
import type { SabadouStore } from '../state/useSabadouStore';
import type { Player } from '../types/models';

type RosterFilter = 'ALL' | 'UNLINKED' | 'LINKED';

export const JogadoresScreen: React.FC<{ store: SabadouStore }> = ({ store }) => {
  const [filter, setFilter] = useState<RosterFilter>('ALL');
  const [search, setSearch] = useState('');
  const [showAddModal, setShowAddModal] = useState(false);
  const [editingPlayer, setEditingPlayer] = useState<Player | null>(null);

  const activeCount = useMemo(
    () => store.players.filter((p) => Boolean(p.linkedEmail)).length,
    [store.players]
  );
  const waitingCount = store.players.length - activeCount;

  const visiblePlayers = useMemo(() => {
    const q = search.trim().toLowerCase();
    return [...store.players]
      .sort((a, b) => {
        // Put unlinked players first so Director spots pending registrations immediately
        const aUn = a.linkedEmail ? 1 : 0;
        const bUn = b.linkedEmail ? 1 : 0;
        if (aUn !== bUn) return aUn - bUn;
        return a.name.toLowerCase().localeCompare(b.name.toLowerCase(), 'pt-BR');
      })
      .filter((p) => {
        if (filter === 'UNLINKED' && p.linkedEmail) return false;
        if (filter === 'LINKED' && !p.linkedEmail) return false;
        if (q && !p.name.toLowerCase().includes(q) && !(p.linkedEmail?.toLowerCase().includes(q))) {
          return false;
        }
        return true;
      });
  }, [store.players, filter, search]);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
      <SectionHeader
        title="Elenco do Clube"
        subtitle={`${store.players.length} mensalistas • ${activeCount} vinculados • ${waitingCount} aguardando cadastro`}
        trailing={
          <button className="btn btn-primary btn-sm" onClick={() => setShowAddModal(true)}>
            <UserPlus size={15} /> Novo
          </button>
        }
      />

      {waitingCount > 0 && (
        <button
          className="sport-card"
          onClick={() => setFilter(filter === 'UNLINKED' ? 'ALL' : 'UNLINKED')}
          style={{
            width: '100%',
            padding: '12px 14px',
            borderColor: 'rgba(245,158,11,0.55)',
            display: 'flex',
            alignItems: 'center',
            gap: 10,
            textAlign: 'left',
          }}
        >
          <AlertCircle size={20} color="var(--draw-amber)" />
          <div style={{ flex: 1 }}>
            <div style={{ fontWeight: 700, fontSize: 13.5 }}>
              {waitingCount} atleta(s) ainda faltam vincular o e-mail
            </div>
            <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
              {filter === 'UNLINKED'
                ? 'Mostrando somente sem cadastro (toque para ver todos)'
                : 'Toque para filtrar quem falta se cadastrar'}
            </div>
          </div>
        </button>
      )}

      {/* Search + Filter Chips */}
      <div style={{ position: 'relative' }}>
        <Search
          size={17}
          color="var(--text-secondary)"
          style={{ position: 'absolute', left: 13, top: 13 }}
        />
        <input
          className="input"
          style={{ paddingLeft: 40 }}
          placeholder="Buscar atleta por nome ou e-mail..."
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
      </div>

      <div className="chip-row">
        <button
          className={`chip ${filter === 'ALL' ? 'active' : ''}`}
          onClick={() => setFilter('ALL')}
        >
          Todos ({store.players.length})
        </button>
        <button
          className={`chip ${filter === 'UNLINKED' ? 'active' : ''}`}
          onClick={() => setFilter('UNLINKED')}
        >
          Sem Cadastro ({waitingCount})
        </button>
        <button
          className={`chip ${filter === 'LINKED' ? 'active' : ''}`}
          onClick={() => setFilter('LINKED')}
        >
          Vinculados ({activeCount})
        </button>
      </div>

      {/* Players List */}
      <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
        {visiblePlayers.map((p) => (
          <div
            key={p.id}
            className="sport-card"
            style={{ padding: 12, display: 'flex', alignItems: 'center', gap: 12 }}
          >
            <PlayerAvatar name={p.name} photoUrl={p.photoUrl} size={46} />
            <div style={{ flex: 1, minWidth: 0 }}>
              <div style={{ fontWeight: 700, fontSize: 15, display: 'flex', alignItems: 'center', gap: 6, flexWrap: 'wrap' }}>
                <span>{p.name}</span>
                <StarRatingBadge stars={p.stars} />
              </div>
              <div style={{ fontSize: 12, color: 'var(--text-secondary)', marginTop: 3 }}>
                {p.linkedEmail ? (
                  <span style={{ color: 'var(--positive-green)' }}>✓ {p.linkedEmail}</span>
                ) : (
                  <span style={{ color: 'var(--draw-amber)' }}>⏳ Aguardando cadastro</span>
                )}
              </div>
              <div style={{ fontSize: 11.5, color: 'var(--text-secondary)', marginTop: 2 }}>
                {p.goals}G • {p.assists}A • {p.wins}V / {p.draws}E / {p.losses}D
              </div>
            </div>
            <button
              className="icon-btn"
              style={{
                background: 'var(--card-elevated)',
                border: '1px solid var(--border-subtle)',
              }}
              onClick={() => setEditingPlayer(p)}
              aria-label={`Editar ${p.name}`}
            >
              <Edit3 size={16} />
            </button>
          </div>
        ))}
      </div>

      {showAddModal && (
        <AddPlayerModal store={store} onClose={() => setShowAddModal(false)} />
      )}

      {editingPlayer && (
        <EditPlayerModal
          store={store}
          player={editingPlayer}
          onClose={() => setEditingPlayer(null)}
        />
      )}
    </div>
  );
};

const AddPlayerModal: React.FC<{ store: SabadouStore; onClose: () => void }> = ({
  store,
  onClose,
}) => {
  const [name, setName] = useState('');
  const [stars, setStars] = useState(3.5);
  const [photo, setPhoto] = useState<File | null>(null);

  return (
    <div className="overlay" onClick={onClose}>
      <div className="modal-card" onClick={(e) => e.stopPropagation()}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
          <h3 className="font-display" style={{ margin: 0, fontSize: 26 }}>
            NOVO MENSALISTA
          </h3>
          <button className="icon-btn" onClick={onClose}>
            <X size={20} />
          </button>
        </div>
        <form
          onSubmit={async (e) => {
            e.preventDefault();
            if (!name.trim()) return;
            await store.createPlayer(name, stars, photo);
            onClose();
          }}
          style={{ display: 'flex', flexDirection: 'column', gap: 14 }}
        >
          <div>
            <label className="field-label">Nome do atleta</label>
            <input
              className="input"
              placeholder="Ex: João Silva"
              value={name}
              onChange={(e) => setName(e.target.value)}
              required
            />
          </div>
          <div>
            <label className="field-label">Nível técnico: ★ {stars.toFixed(1)}</label>
            <input
              type="range"
              min={1}
              max={5}
              step={0.5}
              value={stars}
              onChange={(e) => setStars(Number(e.target.value))}
              style={{ width: '100%' }}
            />
          </div>
          <div>
            <label className="btn btn-secondary" style={{ width: '100%', cursor: 'pointer' }}>
              <Camera size={16} /> {photo ? `📷 ${photo.name}` : 'Selecionar foto (opcional)'}
              <input
                type="file"
                accept="image/*"
                style={{ display: 'none' }}
                onChange={(e) => setPhoto(e.target.files?.[0] ?? null)}
              />
            </label>
          </div>
          <button type="submit" className="btn btn-primary" disabled={store.isSyncing}>
            {store.isSyncing ? 'Salvando...' : 'Cadastrar Atleta'}
          </button>
        </form>
      </div>
    </div>
  );
};

const EditPlayerModal: React.FC<{
  store: SabadouStore;
  player: Player;
  onClose: () => void;
}> = ({ store, player, onClose }) => {
  const [name, setName] = useState(player.name);
  const [stars, setStars] = useState(player.stars);
  const [photo, setPhoto] = useState<File | null>(null);
  const [clearPhoto, setClearPhoto] = useState(false);
  const [unlinkEmail, setUnlinkEmail] = useState(false);

  return (
    <div className="overlay" onClick={onClose}>
      <div className="modal-card" onClick={(e) => e.stopPropagation()}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
          <h3 className="font-display" style={{ margin: 0, fontSize: 26 }}>
            EDITAR {player.name.toUpperCase()}
          </h3>
          <button className="icon-btn" onClick={onClose}>
            <X size={20} />
          </button>
        </div>
        <form
          onSubmit={async (e) => {
            e.preventDefault();
            if (!name.trim()) return;
            await store.updatePlayerProfile(player.id, name, stars, photo, clearPhoto, unlinkEmail);
            onClose();
          }}
          style={{ display: 'flex', flexDirection: 'column', gap: 14 }}
        >
          <div>
            <label className="field-label">Nome</label>
            <input className="input" value={name} onChange={(e) => setName(e.target.value)} required />
          </div>
          <div>
            <label className="field-label">Estrelas (Nível): ★ {stars.toFixed(1)}</label>
            <input
              type="range"
              min={1}
              max={5}
              step={0.5}
              value={stars}
              onChange={(e) => setStars(Number(e.target.value))}
              style={{ width: '100%' }}
            />
          </div>
          <div style={{ display: 'flex', gap: 8 }}>
            <label className="btn btn-secondary" style={{ flex: 1, cursor: 'pointer' }}>
              <Camera size={16} /> {photo ? photo.name : 'Alterar Foto'}
              <input
                type="file"
                accept="image/*"
                style={{ display: 'none' }}
                onChange={(e) => {
                  setPhoto(e.target.files?.[0] ?? null);
                  setClearPhoto(false);
                }}
              />
            </label>
            {(player.photoUrl || photo) && (
              <button
                type="button"
                className="btn btn-outline"
                onClick={() => {
                  setPhoto(null);
                  setClearPhoto(true);
                }}
              >
                <Trash2 size={16} />
              </button>
            )}
          </div>

          {player.linkedEmail && !unlinkEmail && (
            <button
              type="button"
              className="btn btn-outline"
              onClick={() => setUnlinkEmail(true)}
            >
              <Unlink size={16} /> Desvincular e-mail ({player.linkedEmail})
            </button>
          )}
          {unlinkEmail && (
            <div className="badge badge-amber" style={{ padding: '8px 12px', borderRadius: 10 }}>
              E-mail será desvinculado ao salvar.
            </div>
          )}

          <button type="submit" className="btn btn-primary" disabled={store.isSyncing}>
            {store.isSyncing ? 'Salvando...' : 'Salvar Alterações'}
          </button>
        </form>
      </div>
    </div>
  );
};
