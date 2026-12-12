import React, { useMemo } from 'react';
import { Minus, Plus, Share2, Trophy } from 'lucide-react';
import { PlayerAvatar, SectionHeader, StarRatingBadge } from '../components/ClubComponents';
import { TeamDrawEngine } from '../domain/teamDrawEngine';
import { ShareContentFactory, type ShareContentPayload } from '../share/shareModels';
import type { SabadouStore } from '../state/useSabadouStore';
import { RANKING_CATEGORIES, type RankingCategory } from '../types/models';

interface RankingsScreenProps {
  store: SabadouStore;
  category: RankingCategory;
  onShare: (payload: ShareContentPayload) => void;
}

export const RankingsScreen: React.FC<RankingsScreenProps> = ({ store, category, onShare }) => {
  const isDirector = store.session.role === 'DIRECTOR';
  const meta = RANKING_CATEGORIES[category];

  const ranked = useMemo(
    () => TeamDrawEngine.rankingForCategory(store.players, category),
    [store.players, category]
  );

  const podium = ranked.slice(0, 3);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <SectionHeader
        title={`RANKING • ${meta.title}`}
        subtitle={`Temporada oficial • ${store.players.length} mensalistas`}
        trailing={
          <button
            className="btn btn-primary btn-sm"
            onClick={() =>
              onShare(ShareContentFactory.seasonRanking(category, store.players, store.clubConfig))
            }
          >
            <Share2 size={15} /> Compartilhar
          </button>
        }
      />

      {/* Top 3 Podium */}
      {podium.length > 0 && (
        <div className="grid-3">
          {podium.map(({ position, player }, idx) => {
            const val = TeamDrawEngine.valueForCategory(player, category);
            const medalColor =
              idx === 0 ? '#FACC15' : idx === 1 ? '#CBD5E1' : '#F59E0B';
            return (
              <div
                key={player.id}
                className="sport-card"
                style={{
                  padding: '14px 10px',
                  display: 'flex',
                  flexDirection: 'column',
                  alignItems: 'center',
                  textAlign: 'center',
                  gap: 6,
                  borderColor: idx === 0 ? 'rgba(250,204,21,0.55)' : 'var(--border-subtle)',
                }}
              >
                <span
                  className="badge"
                  style={{
                    background: `${medalColor}22`,
                    color: medalColor,
                    border: `1px solid ${medalColor}66`,
                  }}
                >
                  <Trophy size={11} /> {position}º
                </span>
                <PlayerAvatar name={player.name} photoUrl={player.photoUrl} size={idx === 0 ? 54 : 46} />
                <div
                  style={{
                    fontWeight: 700,
                    fontSize: 13,
                    width: '100%',
                    overflow: 'hidden',
                    textOverflow: 'ellipsis',
                    whiteSpace: 'nowrap',
                  }}
                >
                  {player.name}
                </div>
                <div className="font-display" style={{ fontSize: 24, color: medalColor, lineHeight: 1 }}>
                  {val}
                </div>
                <span style={{ fontSize: 11, color: 'var(--text-secondary)' }}>
                  {val === 1 ? meta.shortUnit : meta.pluralUnit}
                </span>
              </div>
            );
          })}
        </div>
      )}

      {/* Full Table */}
      <div className="sport-card" style={{ padding: 6 }}>
        {ranked.map(({ position, player }, index) => {
          const val = TeamDrawEngine.valueForCategory(player, category);
          const isMe = store.loggedInPlayer?.id === player.id;
          return (
            <div
              key={player.id}
              style={{
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'space-between',
                gap: 10,
                padding: '10px 10px',
                borderRadius: 12,
                background: isMe ? 'var(--highlight-row)' : 'transparent',
                borderBottom: index < ranked.length - 1 ? '1px solid var(--border-subtle)' : 'none',
              }}
            >
              <div style={{ display: 'flex', alignItems: 'center', gap: 10, minWidth: 0 }}>
                <span
                  className="font-display"
                  style={{
                    width: 28,
                    textAlign: 'center',
                    fontSize: 19,
                    fontWeight: 800,
                    color: position <= 3 ? 'var(--star-gold)' : 'var(--text-secondary)',
                    flexShrink: 0,
                  }}
                >
                  {position}º
                </span>
                <PlayerAvatar name={player.name} photoUrl={player.photoUrl} size={38} />
                <div style={{ minWidth: 0 }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                    <span
                      style={{
                        fontWeight: 700,
                        fontSize: 14.5,
                        overflow: 'hidden',
                        textOverflow: 'ellipsis',
                        whiteSpace: 'nowrap',
                      }}
                    >
                      {player.name}
                    </span>
                    {isMe && <span className="badge badge-red">Você</span>}
                  </div>
                  <div style={{ marginTop: 2 }}>
                    <StarRatingBadge stars={player.stars} />
                  </div>
                </div>
              </div>

              <div style={{ display: 'flex', alignItems: 'center', gap: 6, flexShrink: 0 }}>
                {isDirector && (
                  <button
                    className="icon-btn"
                    style={{ width: 32, height: 32, background: 'var(--card-elevated)' }}
                    onClick={() => store.adjustPlayerStat(player.id, category, -1)}
                    aria-label={`Remover ${meta.shortUnit}`}
                  >
                    <Minus size={14} />
                  </button>
                )}
                <div style={{ minWidth: 52, textAlign: 'center' }}>
                  <div className="font-display" style={{ fontSize: 22, lineHeight: 1 }}>
                    {val}
                  </div>
                  <div style={{ fontSize: 10.5, color: 'var(--text-secondary)' }}>
                    {val === 1 ? meta.shortUnit : meta.pluralUnit}
                  </div>
                </div>
                {isDirector && (
                  <button
                    className="icon-btn"
                    style={{ width: 32, height: 32, background: 'var(--accent-red)', color: '#FFF' }}
                    onClick={() => store.adjustPlayerStat(player.id, category, 1)}
                    aria-label={`Adicionar ${meta.shortUnit}`}
                  >
                    <Plus size={14} />
                  </button>
                )}
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
};
