import React, { useMemo, useState } from 'react';
import {
  AlertCircle,
  Camera,
  CheckCircle2,
  Edit3,
  Plus,
  Search,
  Unlink,
  UserPlus,
  X,
} from 'lucide-react';
import { PlayerAvatar, SectionHeader, StarRatingBadge } from '../components/ClubComponents';
import type { SabadouStore } from '../state/useSabadouStore';
import type { Player } from '../types/models';

type RegistrationFilter = 'ALL' | 'UNLINKED' | 'LINKED';

export const JogadoresScreen: React.FC<{ store: SabadouStore }> = ({ store }) => {
  const [search, setSearch] = useState('');
  const [filter, setFilter] = useState<RegistrationFilter>('ALL');
  const [showAddModal, setShowAddModal] = useState(false);
  const [editingPlayer, setEditingPlayer] = useState<Player | null>(null);

  const unlinkedCount = useMemo(
    () => store.players.filter((p) => !p.linkedEmail).length,
    [store.players]
  );
  const linkedCount = store.players.length - unlinkedCount;

  const filteredPlayers = useMemo(() => {
    const q = search.trim().toLowerCase();
    return [...store.players]
      .filter((p) => {
        if (filter === 'UNLINKED' && p.linkedEmail) return false;
        if (filter === 'LINKED' && !p.linkedEmail) return false;
        if (!q) return true;
        return (
          p.name.toLowerCase().includes(q) ||
          (p.linkedEmail?.toLowerCase().includes(q) ?? false)
        );
      })
      .sort((a, b) => {
        const aUnlinked = a.linkedEmail ? 1 : 0;
        const bUnlinked = b.linkedEmail ? 1 : 0;
        if (aUnlinked !== bUnlinked) return aUnlinked - bUnlinked;
        return a.name.toLowerCase().localeCompare(b.name.toLowerCase(), 'pt-BR');
      });
  }, [store.players, filter, search]);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <SectionHeader
        title="ELENCO OFICIAL"
        subtitle={`${store.players.length} mensalistas • ${linkedCount} vinculados • ${unlinkedCount} faltam vincular`}
        trailing={
          <button className="btn btn-primary btn-sm" onClick={() => setShowAddModal(true)}>
            <UserPlus size={15} /> Novo Atleta
          </button>
        }
      />

      {unlinkedCount > 0 && (
        <div
          className="sport-card"
          style={{
            padding: 14,
            borderColor: 'rgba(245,158,11,0.55)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            gap: 10,
            flexWrap: 'wrap',
          }}
        >
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <AlertCircle size={20} color="var(--draw-amber)" />
            <div>
              <div style={{ fontWeight: 700, fontSize: 14 }}>
                {unlinkedCount} {unlinkedCount === 1 ? 'jogador ainda não vinculou' : 'jogadores ainda não vincularam'} o e-mail
              </div>
              <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
                Os pendentes de cadastro aparecem sempre no topo da lista.
              </div>
            </div>
          </div>
          {filter !== 'UNLINKED' && (
            <button className="btn btn-secondary btn-sm" onClick={() => setFilter('UNLINKED')}>
              Filtrar Pendentes
            </button>
          )}
        </div>
      )}

      {/* Search & Filters */}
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
            placeholder="Buscar jogador por nome ou e-mail..."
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
            Faltam Cadastro ({unlinkedCount})
          </button>
          <button
            className={`chip ${filter === 'LINKED' ? 'active' : ''}`}
            onClick={() => setFilter('LINKED')}
          >
            Vinculados ({linkedCount})
          </button>
        </div>
      </div>

      {/* Players List */}
      <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
        {filteredPlayers.map((player) => (
          <div
            key={player.id}
            className="sport-card"
            style={{
              padding: 12,
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'space-between',
              gap: 12,
              borderColor: !player.linkedEmail ? 'rgba(245,158,11,0.38)' : 'var(--border-subtle)',
            }}
          >
            <div style={{ display: 'flex', alignItems: 'center', gap: 12, minWidth: 0 }}>
              <PlayerAvatar name={player.name} photoUrl={player.photoUrl} size={46} />
              <div style={{ minWidth: 0 }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: 6, flexWrap: 'wrap' }}>
                  <strong style={{ fontSize: 15 }}>{player.name}</strong>
                  <StarRatingBadge stars={player.stars} />
                </div>
                <div style={{ marginTop: 4, display: 'flex', alignItems: 'center', gap: 6, flexWrap: 'wrap' }}>
                  {player.linkedEmail ? (
                    <span className="badge badge-green">
                      <CheckCircle2 size={11} /> {player.linkedEmail}
                    </span>
                  ) : (
                    <span className="badge badge-amber">Falta vincular cadastro</span>
                  )}
                </div>
                <div style={{ marginTop: 4, fontSize: 12, color: 'var(--text-secondary)' }}>
                  {player.goals}G • {player.assists}A • {player.wins}V / {player.draws}E / {player.losses}D
                </div>
              </div>
            </div>

            <button
              className="icon-btn"
              style={{ background: 'var(--card-elevated)', border: '1px solid var(--border-subtle)' }}
              onClick={() => setEditingPlayer(player)}
              aria-label={`Editar ${player.name}`}
            >
              <Edit3 size={17} />
            </button>
          </div>
        ))}

        {filteredPlayers.length === 0 && (
          <div className="sport-card" style={{ padding: 24, textAlign: 'center', color: 'var(--text-secondary)' }}>
            Nenhum jogador encontrado para este filtro.
          </div>
        )}
      </div>

      {showAddModal && <AddPlayerModal store={store} onClose={() => setShowAddModal(false)} />}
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
  const [photoFile, setPhotoFile] = useState<File | null>(null);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim()) return;
    await store.createPlayer(name, stars, photoFile);
    onClose();
  };

  return (
    <div className="overlay" onClick={onClose}>
      <form className="modal-card" onClick={(e) => e.stopPropagation()} onSubmit={handleSubmit}>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 14 }}>
          <h3 className="font-display" style={{ margin: 0, fontSize: 26 }}>
            NOVO ATLETA NO ELENCO
          </h3>
          <button type="button" className="icon-btn" onClick={onClose}>
            <X size={20} />
          </button>
        </div>

        <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
          <div>
            <label className="field-label">Nome do Jogador</label>
            <input
              className="input"
              required
              autoFocus
              placeholder="Ex: Juninho"
              value={name}
              onChange={(e) => setName(e.target.value)}
            />
          </div>

          <div>
            <label className="field-label">Nível Técnico: ★ {stars.toFixed(1)}</label>
            <input
              type="range"
              min={1}
              max={5}
              step={0.5}
              value={stars}
              onChange={(e) => setStars(Number(e.target.value))}
              style={{ width: '100%', accentColor: 'var(--accent-red)' }}
            />
          </div>

          <div>
            <label className="field-label">Foto de Perfil (opcional)</label>
            <label className="btn btn-secondary btn-sm" style={{ cursor: 'pointer' }}>
              <Camera size={15} /> {photoFile ? photoFile.name.slice(0, 22) : 'Enviar Foto'}
              <input
                type="file"
                accept="image/*"
                style={{ display: 'none' }}
                onChange={(e) => {
                  const f = e.target.files?.[0];
                  if (f) setPhotoFile(f);
                }}
              />
            </label>
          </div>

          <div style={{ display: 'flex', gap: 10 }}>
            <button type="button" className="btn btn-secondary" style={{ flex: 1 }} onClick={onClose}>
              Cancelar
            </button>
            <button type="submit" className="btn btn-primary" style={{ flex: 1 }} disabled={store.isSyncing}>
              <Plus size={16} /> {store.isSyncing ? 'Salvando...' : 'Cadastrar'}
            </button>
          </div>
        </div>
      </form>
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
  const [photoFile, setPhotoFile] = useState<File | null>(null);
  const [clearPhoto, setClearPhoto] = useState(false);
  const [unlinkEmail, setUnlinkEmail] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim()) return;
    await store.updatePlayerProfile(player.id, name, stars, photoFile, clearPhoto, unlinkEmail);
    onClose();
  };

  return (
    <div className="overlay" onClick={onClose}>
      <form className="modal-card" onClick={(e) => e.stopPropagation()} onSubmit={handleSubmit}>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 14 }}>
          <h3 className="font-display" style={{ margin: 0, fontSize: 26 }}>
            EDITAR ATLETA
          </h3>
          <button type="button" className="icon-btn" onClick={onClose}>
            <X size={20} />
          </button>
        </div>

        <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
            <PlayerAvatar
              name={name || player.name}
              photoUrl={clearPhoto ? null : player.photoUrl}
              size={56}
            />
            <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
              <label className="btn btn-secondary btn-sm" style={{ cursor: 'pointer' }}>
                <Camera size={15} /> {photoFile ? 'Nova foto pronta' : 'Alterar Foto'}
                <input
                  type="file"
                  accept="image/*"
                  style={{ display: 'none' }}
                  onChange={(e) => {
                    const f = e.target.files?.[0];
                    if (f) {
                      setPhotoFile(f);
                      setClearPhoto(false);
                    }
                  }}
                />
              </label>
              {(player.photoUrl || photoFile) && (
                <button
                  type="button"
                  className="btn btn-ghost btn-sm"
                  onClick={() => {
                    setPhotoFile(null);
                    setClearPhoto(true);
                  }}
                >
                  Remover
                </button>
              )}
            </div>
          </div>

          <div>
            <label className="field-label">Nome</label>
            <input className="input" required value={name} onChange={(e) => setName(e.target.value)} />
          </div>

          <div>
            <label className="field-label">Nível Técnico (Estrelas): ★ {stars.toFixed(1)}</label>
            <input
              type="range"
              min={1}
              max={5}
              step={0.5}
              value={stars}
              onChange={(e) => setStars(Number(e.target.value))}
              style={{ width: '100%', accentColor: 'var(--accent-red)' }}
            />
          </div>

          {player.linkedEmail && (
            <div className="sport-card-elevated" style={{ padding: 12, display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 8 }}>
              <div style={{ minWidth: 0 }}>
                <div style={{ fontSize: 11, color: 'var(--text-secondary)', fontWeight: 700 }}>E-MAIL VINCULADO</div>
                <div style={{ fontSize: 13.5, fontWeight: 600, overflow: 'hidden', textOverflow: 'ellipsis' }}>
                  {unlinkEmail ? 'Será desvinculado ao salvar' : player.linkedEmail}
                </div>
              </div>
              <button
                type="button"
                className="btn btn-outline btn-sm"
                onClick={() => setUnlinkEmail((v) => !v)}
              >
                <Unlink size={14} /> {unlinkEmail ? 'Desfazer' : 'Desvincular'}
              </button>
            </div>
          )}

          <div style={{ display: 'flex', gap: 10 }}>
            <button type="button" className="btn btn-secondary" style={{ flex: 1 }} onClick={onClose}>
              Cancelar
            </button>
            <button type="submit" className="btn btn-primary" style={{ flex: 1 }} disabled={store.isSyncing}>
              {store.isSyncing ? 'Salvando...' : 'Salvar Alterações'}
            </button>
          </div>
        </div>
      </form>
    </div>
  );
};
