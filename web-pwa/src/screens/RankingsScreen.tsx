import React, { useMemo, useState } from 'react';
import { Minus, Plus, Share2, Trophy } from 'lucide-react';
import { PlayerAvatar, SectionHeader, StarRatingBadge } from '../components/ClubComponents';
import { TeamDrawEngine } from '../domain/teamDrawEngine';
import { ShareContentFactory, type ShareContentPayload } from '../share/shareModels';
import { SharePreviewModal } from '../share/SharePreviewModal';
import type { SabadouStore } from '../state/useSabadouStore';
import { RANKING_CATEGORIES, type RankingCategory } from '../types/models';

export const RankingsScreen: React.FC<{
  store: SabadouStore;
  category: RankingCategory;
}> = ({ store, category }) => {
  const isDirector = store.session.role === 'DIRECTOR';
  const meta = RANKING_CATEGORIES[category];
  const [sharePayload, setSharePayload] = useState<ShareContentPayload | null>(null);

  const ranked = useMemo(
    () => TeamDrawEngine.rankingForCategory(store.players, category),
    [store.players, category]
  );

  const podium = ranked.slice(0, 3);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <SectionHeader
        title={`Ranking de ${meta.title}`}
        subtitle={`${store.players.length} mensalistas • Temporada oficial`}
        trailing={
          <button
            className="btn btn-primary btn-sm"
            onClick={() =>
              setSharePayload(
                ShareContentFactory.seasonRanking(category, store.players, store.clubConfig)
              )
            }
          >
            <Share2 size={14} /> Compartilhar
          </button>
        }
      />

      {/* TOP 3 PODIUM */}
      {podium.length > 0 && (
        <div className="grid-3">
          {podium.map(({ position, player }, idx) => {
            const val = TeamDrawEngine.valueForCategory(player, category);
            const medal = idx === 0 ? '🥇' : idx === 1 ? '🥈' : '🥉';
            return (
              <div
                key={player.id}
                className="sport-card"
                style={{
                  padding: '14px 10px',
                  textAlign: 'center',
                  display: 'flex',
                  flexDirection: 'column',
                  alignItems: 'center',
                  gap: 6,
                  borderColor: idx === 0 ? 'var(--star-gold)' : 'var(--border-subtle)',
                }}
              >
                <span style={{ fontSize: 20 }}>{medal}</span>
                <PlayerAvatar name={player.name} photoUrl={player.photoUrl} size={48} />
                <div
                  style={{
                    fontWeight: 700,
                    fontSize: 13,
                    whiteSpace: 'nowrap',
                    overflow: 'hidden',
                    textOverflow: 'ellipsis',
                    maxWidth: '100%',
                  }}
                >
                  {player.name}
                </div>
                <div className="font-display" style={{ fontSize: 26, color: 'var(--star-gold)' }}>
                  {val}
                </div>
                <div style={{ fontSize: 11, color: 'var(--text-secondary)' }}>
                  {position}º • {val === 1 ? meta.shortUnit : meta.pluralUnit}
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* FULL TABLE */}
      <div className="sport-card">
        {ranked.map(({ position, player }, idx) => {
          const val = TeamDrawEngine.valueForCategory(player, category);
          const isMe = store.loggedInPlayer?.id === player.id;
          return (
            <div
              key={player.id}
              style={{
                display: 'flex',
                alignItems: 'center',
                gap: 12,
                padding: '12px 14px',
                background: isMe ? 'var(--highlight-row)' : 'transparent',
                borderBottom: idx < ranked.length - 1 ? '1px solid var(--border-subtle)' : 'none',
              }}
            >
              <div
                className="font-display"
                style={{
                  width: 30,
                  textAlign: 'center',
                  fontSize: 20,
                  fontWeight: 700,
                  color: position <= 3 ? 'var(--star-gold)' : 'var(--text-secondary)',
                }}
              >
                {position}º
              </div>
              <PlayerAvatar name={player.name} photoUrl={player.photoUrl} size={40} />
              <div style={{ flex: 1, minWidth: 0 }}>
                <div style={{ fontWeight: 700, fontSize: 14.5, display: 'flex', alignItems: 'center', gap: 6 }}>
                  <span style={{ overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                    {player.name}
                  </span>
                  {isMe && <span className="badge badge-red">Você</span>}
                </div>
                <div style={{ marginTop: 2 }}>
                  <StarRatingBadge stars={player.stars} />
                </div>
              </div>

              {isDirector ? (
                <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                  <button
                    className="icon-btn"
                    style={{
                      width: 34,
                      height: 34,
                      background: 'var(--card-elevated)',
                      border: '1px solid var(--border-subtle)',
                    }}
                    onClick={() => store.adjustPlayerStat(player.id, category, -1)}
                    aria-label="Diminuir"
                  >
                    <Minus size={15} />
                  </button>
                  <span
                    className="font-display"
                    style={{ minWidth: 32, textAlign: 'center', fontSize: 24, fontWeight: 700 }}
                  >
                    {val}
                  </span>
                  <button
                    className="icon-btn"
                    style={{ width: 34, height: 34, background: 'var(--accent-red)', color: '#FFFFFF' }}
                    onClick={() => store.adjustPlayerStat(player.id, category, 1)}
                    aria-label="Aumentar"
                  >
                    <Plus size={15} />
                  </button>
                </div>
              ) : (
                <div style={{ textAlign: 'right' }}>
                  <div className="font-display" style={{ fontSize: 24, fontWeight: 700 }}>
                    {val}
                  </div>
                  <div style={{ fontSize: 11, color: 'var(--text-secondary)' }}>
                    {val === 1 ? meta.shortUnit : meta.pluralUnit}
                  </div>
                </div>
              )}
            </div>
          );
        })}

        {ranked.length === 0 && (
          <div style={{ padding: 28, textAlign: 'center', color: 'var(--text-secondary)' }}>
            <Trophy size={32} />
            <p style={{ margin: '8px 0 0' }}>Nenhum atleta cadastrado.</p>
          </div>
        )}
      </div>

      <SharePreviewModal
        payload={sharePayload}
        onClose={() => setSharePayload(null)}
        onNotify={store.showToast}
      />
    </div>
  );
};
