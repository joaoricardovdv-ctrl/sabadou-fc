import React, { useMemo, useState } from 'react';
import { FileText, Handshake, Hourglass, Share2, Shuffle, Trophy } from 'lucide-react';
import { PlayerAvatar, SectionHeader } from '../components/ClubComponents';
import { TeamDrawEngine } from '../domain/teamDrawEngine';
import { ShareContentFactory, type ShareContentPayload } from '../share/shareModels';
import { SharePreviewModal } from '../share/SharePreviewModal';
import type { SabadouStore } from '../state/useSabadouStore';
import { StageFourMatchDayAndSummary } from './DrawAndMatchScreen';

export const MatchSummaryScreen: React.FC<{ store: SabadouStore }> = ({ store }) => {
  const isDirector = store.session.role === 'DIRECTOR';
  const [sharePayload, setSharePayload] = useState<ShareContentPayload | null>(null);

  const playersById = useMemo(
    () => new Map(store.players.map((p) => [p.id, p])),
    [store.players]
  );
  const guestsById = useMemo(
    () => new Map(store.allKnownGuests.map((g) => [g.id, g])),
    [store.allKnownGuests]
  );

  // Director view: full Stage 4 editor or button to go to Sorteio
  if (isDirector) {
    if (store.drawState.stage === 'MATCH_DAY_PUBLISHED' || store.matchSummary.teams.length > 0) {
      return <StageFourMatchDayAndSummary store={store} isDirector={true} />;
    }
    return (
      <div className="sport-card" style={{ padding: 28, textAlign: 'center' }}>
        <FileText size={48} color="var(--accent-red)" />
        <h2 className="font-display" style={{ margin: '12px 0 8px', fontSize: 28 }}>
          SÚMULA DA RODADA
        </h2>
        <p style={{ margin: '0 0 18px', fontSize: 14, color: 'var(--text-secondary)' }}>
          Conclua a enquete e publique os times na aba Sorteio para liberar o lançamento de
          vitórias, empates, derrotas, gols e assistências.
        </p>
        <button
          className="btn btn-primary"
          onClick={() => store.setCurrentDestination('DRAW_MATCH')}
        >
          <Shuffle size={17} /> Ir para Sorteio
        </button>
      </div>
    );
  }

  // Player view: 100% Read-Only official summary
  const summary = store.matchSummary;
  if (!summary.finalized) {
    return (
      <div className="sport-card" style={{ padding: 28, textAlign: 'center' }}>
        <Hourglass size={48} color="var(--draw-amber)" />
        <div style={{ marginTop: 10 }}>
          <span className="badge badge-amber">SÚMULA DA RODADA</span>
        </div>
        <h2 className="font-display" style={{ margin: '12px 0 8px', fontSize: 28 }}>
          Súmula da rodada aguardando publicação da diretoria
        </h2>
        <p style={{ margin: 0, fontSize: 14, color: 'var(--text-secondary)', lineHeight: 1.5 }}>
          Assim que a diretoria finalizar os lançamentos da pelada, o placar dos times, gols e
          assistências da semana ficarão disponíveis aqui.
        </p>
      </div>
    );
  }

  const scorersList = [
    ...Object.entries(summary.playerGoals)
      .filter(([, g]) => g > 0)
      .map(([id, count]) => ({
        key: `P:${id}`,
        name: playersById.get(Number(id))?.name ?? 'Atleta',
        photoUrl: playersById.get(Number(id))?.photoUrl ?? null,
        isGuest: false,
        count,
      })),
    ...Object.entries(summary.guestGoals)
      .filter(([, g]) => g > 0)
      .map(([id, count]) => ({
        key: `G:${id}`,
        name: guestsById.get(id)?.name ?? 'Convidado',
        photoUrl: null,
        isGuest: true,
        count,
      })),
  ].sort((a, b) => b.count - a.count);

  const assistsList = [
    ...Object.entries(summary.playerAssists)
      .filter(([, a]) => a > 0)
      .map(([id, count]) => ({
        key: `P:${id}`,
        name: playersById.get(Number(id))?.name ?? 'Atleta',
        photoUrl: playersById.get(Number(id))?.photoUrl ?? null,
        isGuest: false,
        count,
      })),
    ...Object.entries(summary.guestAssists)
      .filter(([, a]) => a > 0)
      .map(([id, count]) => ({
        key: `G:${id}`,
        name: guestsById.get(id)?.name ?? 'Convidado',
        photoUrl: null,
        isGuest: true,
        count,
      })),
  ].sort((a, b) => b.count - a.count);

  const winner = TeamDrawEngine.winningTeamOfRound(summary);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <SectionHeader
        title="Súmula Oficial da Semana"
        subtitle={`${summary.roundLabel} • Somente leitura`}
        trailing={
          <button
            className="btn btn-primary btn-sm"
            onClick={() =>
              setSharePayload(
                ShareContentFactory.matchDayTeams(
                  summary,
                  summary.teams,
                  store.players,
                  store.clubConfig,
                  store.allKnownGuests
                )
              )
            }
          >
            <Share2 size={14} /> Compartilhar
          </button>
        }
      />

      {/* Teams performance */}
      <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
        {summary.teams.map((team) => {
          const isWinner = winner?.id === team.id;
          const goals = TeamDrawEngine.teamGoalsInRound(team, summary.playerGoals, summary.guestGoals);
          return (
            <div
              key={team.id}
              className="sport-card"
              style={{
                padding: 14,
                borderColor: isWinner ? 'var(--star-gold)' : 'var(--border-subtle)',
              }}
            >
              <div
                style={{
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'center',
                  gap: 8,
                  flexWrap: 'wrap',
                }}
              >
                <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                  {isWinner && <Trophy size={18} color="var(--star-gold)" />}
                  <h3 className="font-display" style={{ margin: 0, fontSize: 24 }}>
                    {team.name}
                  </h3>
                  {isWinner && <span className="badge badge-gold">Campeão</span>}
                </div>
                <div style={{ display: 'flex', gap: 6 }}>
                  <span className="badge badge-green">{team.wins}V</span>
                  <span className="badge badge-amber">{team.draws}E</span>
                  <span className="badge badge-red">{team.losses}D</span>
                  <span className="badge badge-gold">⚽ {goals}</span>
                </div>
              </div>
              <div style={{ marginTop: 8, fontSize: 12.5, color: 'var(--text-secondary)' }}>
                {team.memberKeys
                  .map((k) =>
                    k.startsWith('P:')
                      ? playersById.get(Number(k.slice(2)))?.name ?? 'Atleta'
                      : `${guestsById.get(k.slice(2))?.name ?? 'Convidado'} (Conv.)`
                  )
                  .join(' • ')}
              </div>
            </div>
          );
        })}
      </div>

      {/* Scorers of the week */}
      <div className="sport-card" style={{ padding: 14 }}>
        <SectionHeader title={`Gols da Rodada (${scorersList.length})`} />
        <div style={{ marginTop: 10, display: 'flex', flexDirection: 'column', gap: 8 }}>
          {scorersList.length === 0 ? (
            <span style={{ fontSize: 13, color: 'var(--text-secondary)' }}>
              Nenhum gol registrado nesta rodada.
            </span>
          ) : (
            scorersList.map((item) => (
              <div key={item.key} style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                <PlayerAvatar name={item.name} photoUrl={item.photoUrl} size={36} />
                <div style={{ flex: 1 }}>
                  <span style={{ fontWeight: 700, fontSize: 14 }}>{item.name}</span>
                  {item.isGuest && (
                    <span className="badge badge-amber" style={{ marginLeft: 6 }}>
                      Convidado
                    </span>
                  )}
                </div>
                <span className="badge badge-gold">
                  ⚽ {item.count} {item.count === 1 ? 'gol' : 'gols'}
                </span>
              </div>
            ))
          )}
        </div>
      </div>

      {/* Assists of the week */}
      <div className="sport-card" style={{ padding: 14 }}>
        <SectionHeader title={`Assistências da Rodada (${assistsList.length})`} />
        <div style={{ marginTop: 10, display: 'flex', flexDirection: 'column', gap: 8 }}>
          {assistsList.length === 0 ? (
            <span style={{ fontSize: 13, color: 'var(--text-secondary)' }}>
              Nenhuma assistência registrada nesta rodada.
            </span>
          ) : (
            assistsList.map((item) => (
              <div key={item.key} style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                <PlayerAvatar name={item.name} photoUrl={item.photoUrl} size={36} />
                <div style={{ flex: 1 }}>
                  <span style={{ fontWeight: 700, fontSize: 14 }}>{item.name}</span>
                  {item.isGuest && (
                    <span className="badge badge-amber" style={{ marginLeft: 6 }}>
                      Convidado
                    </span>
                  )}
                </div>
                <span className="badge badge-green">
                  <Handshake size={12} /> {item.count}
                </span>
              </div>
            ))
          )}
        </div>
      </div>

      <SharePreviewModal
        payload={sharePayload}
        onClose={() => setSharePayload(null)}
        onNotify={store.showToast}
      />
    </div>
  );
};
