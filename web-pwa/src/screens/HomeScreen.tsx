import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  Award,
  Calendar,
  Camera,
  Copy,
  Edit3,
  Share2,
  Sparkles,
  Target,
  Trophy,
  Upload,
  Wallet,
  X,
} from 'lucide-react';
import { PlayerAvatar, SectionHeader, StarRatingBadge } from '../components/ClubComponents';
import { DuesEngine } from '../domain/duesEngine';
import { TeamDrawEngine } from '../domain/teamDrawEngine';
import { ShareContentFactory, type ShareContentPayload } from '../share/shareModels';
import type { SabadouStore, SaveHighlightsInput } from '../state/useSabadouStore';
import type { HighlightDisplaySubject, WeeklyGuestHighlight } from '../types/models';

interface HomeScreenProps {
  store: SabadouStore;
  onShare: (payload: ShareContentPayload) => void;
}

export const HomeScreen: React.FC<HomeScreenProps> = ({ store, onShare }) => {
  const isDirector = store.session.role === 'DIRECTOR';
  const [showEditModal, setShowEditModal] = useState(false);

  const playersById = useMemo(
    () => new Map(store.players.map((p) => [p.id, p])),
    [store.players]
  );

  const winnerTeam = useMemo(
    () => TeamDrawEngine.winningTeamOfRound(store.matchSummary),
    [store.matchSummary]
  );

  const topScorer = useMemo(
    () =>
      ShareContentFactory.resolveHighlightSubject(
        store.highlights.topScorerOfDayId,
        store.matchSummary.topScorerGuest,
        playersById,
        store.matchSummary
      ),
    [store.highlights.topScorerOfDayId, store.matchSummary, playersById]
  );

  const topAssist = useMemo(
    () =>
      ShareContentFactory.resolveHighlightSubject(
        store.highlights.topAssistOfDayId,
        store.matchSummary.topAssistGuest,
        playersById,
        store.matchSummary
      ),
    [store.highlights.topAssistOfDayId, store.matchSummary, playersById]
  );

  const mvp = useMemo(
    () =>
      ShareContentFactory.resolveHighlightSubject(
        store.highlights.mvpOfDayId,
        store.matchSummary.mvpGuest,
        playersById,
        store.matchSummary
      ),
    [store.highlights.mvpOfDayId, store.matchSummary, playersById]
  );

  const copyPix = async () => {
    try {
      await navigator.clipboard.writeText(store.duesConfig.pixKey);
      store.showToast('Chave Pix copiada! Cole no app do seu banco.');
    } catch {
      store.showToast('Não foi possível copiar automaticamente.');
    }
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      {/* Smart Popups */}
      {store.activeHomePopup.type === 'UNVOTED_POLL' && (
        <div className="overlay">
          <div className="modal-card">
            <span className="badge badge-green">ENQUETE ABERTA</span>
            <h3 className="font-display" style={{ margin: '10px 0 6px', fontSize: 28 }}>
              HORA DE CONFIRMAR PRESENÇA!
            </h3>
            <p style={{ margin: '0 0 12px', color: 'var(--text-secondary)', fontSize: 14 }}>
              {store.activeHomePopup.question}
            </p>
            <div className="sport-card-elevated" style={{ padding: 12, marginBottom: 16, fontSize: 13.5 }}>
              Já temos <strong>{store.activeHomePopup.confirmedCount}</strong> atletas confirmados para a pelada.
            </div>
            <div style={{ display: 'flex', gap: 10 }}>
              <button
                className="btn btn-secondary"
                style={{ flex: 1 }}
                onClick={() => store.dismissPollPopup(store.activeHomePopup.type === 'UNVOTED_POLL' ? store.activeHomePopup.signature : '')}
              >
                Depois
              </button>
              <button className="btn btn-primary" style={{ flex: 1 }} onClick={store.openPollFromPopup}>
                Votar Agora
              </button>
            </div>
          </div>
        </div>
      )}

      {store.activeHomePopup.type === 'TEAMS_DRAWN_UNSEEN' && (
        <div className="overlay">
          <div className="modal-card">
            <span className="badge badge-gold">TIMES PUBLICADOS</span>
            <h3 className="font-display" style={{ margin: '10px 0 6px', fontSize: 28 }}>
              SAIU O SORTEIO DA RODADA!
            </h3>
            <p style={{ margin: '0 0 12px', color: 'var(--text-secondary)', fontSize: 14 }}>
              {store.activeHomePopup.roundLabel} • {store.activeHomePopup.teamsCount} equipes escaladas.
            </p>
            {store.activeHomePopup.playerTeamName && (
              <div className="sport-card-elevated" style={{ padding: 14, marginBottom: 16 }}>
                <div style={{ fontSize: 12, color: 'var(--text-secondary)', textTransform: 'uppercase', fontWeight: 700 }}>
                  Seu time nesta rodada
                </div>
                <div className="font-display" style={{ fontSize: 26, color: 'var(--star-gold)' }}>
                  {store.activeHomePopup.playerTeamName}
                </div>
              </div>
            )}
            <div style={{ display: 'flex', gap: 10 }}>
              <button
                className="btn btn-secondary"
                style={{ flex: 1 }}
                onClick={() => store.dismissTeamsPopup(store.activeHomePopup.type === 'TEAMS_DRAWN_UNSEEN' ? store.activeHomePopup.signature : '')}
              >
                Fechar
              </button>
              <button
                className="btn btn-primary"
                style={{ flex: 1 }}
                onClick={() => store.openTeamsFromPopup(store.activeHomePopup.type === 'TEAMS_DRAWN_UNSEEN' ? store.activeHomePopup.signature : '')}
              >
                Ver Escalação
              </button>
            </div>
          </div>
        </div>
      )}

      {store.activeHomePopup.type === 'PLAYER_DUES_PENDING' && (
        <div className="overlay">
          <div className="modal-card">
            <span className="badge badge-red">MENSALIDADE EM ABERTO</span>
            <h3 className="font-display" style={{ margin: '10px 0 6px', fontSize: 28 }}>
              MENSALIDADE DE {store.activeHomePopup.monthLabel.toUpperCase()}
            </h3>
            <p style={{ margin: '0 0 12px', color: 'var(--text-secondary)', fontSize: 14 }}>
              Sua mensalidade deste mês ainda consta como pendente. Você pode copiar a Chave Pix agora mesmo!
            </p>
            {store.activeHomePopup.debtorBadge && (
              <div className="badge badge-amber" style={{ marginBottom: 12 }}>
                {store.activeHomePopup.debtorBadge}
              </div>
            )}
            <div className="sport-card-elevated" style={{ padding: 12, marginBottom: 16, display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 10 }}>
              <div style={{ minWidth: 0 }}>
                <div style={{ fontSize: 11, color: 'var(--text-secondary)', fontWeight: 700 }}>CHAVE PIX</div>
                <div style={{ fontWeight: 700, fontSize: 14, overflow: 'hidden', textOverflow: 'ellipsis' }}>
                  {store.activeHomePopup.pixKey}
                </div>
              </div>
              <button className="btn btn-secondary btn-sm" onClick={copyPix}>
                <Copy size={15} /> Copiar
              </button>
            </div>
            <div style={{ display: 'flex', gap: 10 }}>
              <button
                className="btn btn-secondary"
                style={{ flex: 1 }}
                onClick={() => store.dismissDuesPopup(store.activeHomePopup.type === 'PLAYER_DUES_PENDING' ? store.activeHomePopup.signature : '')}
              >
                Lembrar Depois
              </button>
              <button
                className="btn btn-primary"
                style={{ flex: 1 }}
                onClick={() => store.openDuesFromPopup(store.activeHomePopup.type === 'PLAYER_DUES_PENDING' ? store.activeHomePopup.signature : '')}
              >
                Abrir Mensalidades
              </button>
            </div>
          </div>
        </div>
      )}

      {store.activeHomePopup.type === 'DIRECTOR_DUES_PENDING' && (
        <div className="overlay">
          <div className="modal-card">
            <span className="badge badge-amber">FINANCEIRO • DIRETORIA</span>
            <h3 className="font-display" style={{ margin: '10px 0 6px', fontSize: 28 }}>
              {store.activeHomePopup.pendingCount} MENSALIDADES PENDENTES
            </h3>
            <p style={{ margin: '0 0 16px', color: 'var(--text-secondary)', fontSize: 14 }}>
              Em <strong>{store.activeHomePopup.monthLabel}</strong>, {store.activeHomePopup.pendingCount} de{' '}
              {store.activeHomePopup.totalCount} atletas ainda estão em aberto. Deseja conferir a lista ou enviar cobrança?
            </p>
            <div style={{ display: 'flex', gap: 10 }}>
              <button
                className="btn btn-secondary"
                style={{ flex: 1 }}
                onClick={() => store.dismissDuesPopup(store.activeHomePopup.type === 'DIRECTOR_DUES_PENDING' ? store.activeHomePopup.signature : '')}
              >
                Agora Não
              </button>
              <button
                className="btn btn-primary"
                style={{ flex: 1 }}
                onClick={() => store.openDuesFromPopup(store.activeHomePopup.type === 'DIRECTOR_DUES_PENDING' ? store.activeHomePopup.signature : '')}
              >
                Gerenciar Mensalidades
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Persistent Dues Banner */}
      {!isDirector && store.isLoggedInPlayerDuesPending && (
        <div
          className="sport-card"
          style={{
            padding: 14,
            borderColor: 'rgba(225,29,46,0.55)',
            background: 'linear-gradient(135deg, rgba(225,29,46,0.16), var(--card-bg))',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            gap: 12,
            flexWrap: 'wrap',
          }}
        >
          <div style={{ display: 'flex', alignItems: 'center', gap: 10, minWidth: 0 }}>
            <Wallet size={22} color="var(--accent-red)" />
            <div>
              <div style={{ fontWeight: 700, fontSize: 14 }}>
                Mensalidade de {DuesEngine.formatMonthShortPtBr(store.currentYearMonth)} pendente
              </div>
              <div style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>
                {store.loggedInPlayer?.debtorBadge
                  ? `${store.loggedInPlayer.debtorBadge} • Copie o Pix em 1 toque`
                  : 'Abra Mensalidades para copiar o Pix do clube'}
              </div>
            </div>
          </div>
          <button className="btn btn-primary btn-sm" onClick={() => store.setCurrentDestination('DUES')}>
            Pagar via Pix
          </button>
        </div>
      )}

      {isDirector && store.pendingDuesPlayers.length > 0 && (
        <div
          className="sport-card"
          style={{
            padding: 14,
            borderColor: 'rgba(245,158,11,0.5)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            gap: 12,
            flexWrap: 'wrap',
          }}
        >
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <AlertTriangle size={20} color="var(--draw-amber)" />
            <div>
              <div style={{ fontWeight: 700, fontSize: 14 }}>
                {store.pendingDuesPlayers.length} jogadores com mensalidade pendente em{' '}
                {DuesEngine.formatMonthShortPtBr(store.currentYearMonth)}
              </div>
              <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
                Dê baixa ou envie cobrança em 1 clique pelo WhatsApp
              </div>
            </div>
          </div>
          <button className="btn btn-secondary btn-sm" onClick={() => store.setCurrentDestination('DUES')}>
            Ver Mensalidades
          </button>
        </div>
      )}

      {/* Header + Actions */}
      <SectionHeader
        title="RESUMO DA SEMANA"
        subtitle={store.highlights.roundLabel}
        trailing={
          <div style={{ display: 'flex', gap: 8 }}>
            <button
              className="btn btn-secondary btn-sm"
              onClick={() =>
                onShare(
                  ShareContentFactory.weeklyHighlightsOverview(
                    store.highlights,
                    store.matchSummary,
                    store.clubConfig,
                    store.players
                  )
                )
              }
            >
              <Share2 size={15} /> Resumo
            </button>
            {isDirector && (
              <button className="btn btn-primary btn-sm" onClick={() => setShowEditModal(true)}>
                <Edit3 size={15} /> Editar
              </button>
            )}
          </div>
        }
      />

      {/* Hero Card: Time da Semana */}
      <div className="sport-card">
        <div
          style={{
            position: 'relative',
            minHeight: 220,
            background: 'linear-gradient(135deg, #132054 0%, #1F3482 55%, #0D163D 100%)',
            display: 'flex',
            flexDirection: 'column',
            justifyContent: 'flex-end',
          }}
        >
          {store.highlights.teamOfTheWeekPhotoUrl ? (
            <img
              src={store.highlights.teamOfTheWeekPhotoUrl}
              alt="Time da Semana"
              style={{
                position: 'absolute',
                inset: 0,
                width: '100%',
                height: '100%',
                objectFit: 'cover',
              }}
            />
          ) : (
            <div
              style={{
                position: 'absolute',
                inset: 0,
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                opacity: 0.16,
              }}
            >
              <Trophy size={110} color="#FFFFFF" />
            </div>
          )}
          <div
            style={{
              position: 'absolute',
              inset: 0,
              background: 'linear-gradient(to top, rgba(11,19,51,0.95) 0%, rgba(11,19,51,0.35) 55%, rgba(11,19,51,0.2) 100%)',
            }}
          />

          <div
            style={{
              position: 'relative',
              zIndex: 2,
              padding: 18,
              display: 'flex',
              flexDirection: 'column',
              gap: 10,
            }}
          >
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 10 }}>
              <span className="badge badge-red">
                <Trophy size={12} /> TIME DA SEMANA
              </span>
              <button
                className="btn btn-secondary btn-sm"
                style={{ background: 'rgba(19,32,84,0.85)', color: '#FFFFFF', borderColor: 'rgba(255,255,255,0.2)' }}
                onClick={() =>
                  onShare(
                    ShareContentFactory.teamOfTheWeek(
                      store.highlights,
                      store.matchSummary,
                      store.clubConfig,
                      store.players
                    )
                  )
                }
              >
                <Share2 size={14} /> Compartilhar
              </button>
            </div>

            <div>
              <h3 className="font-display" style={{ margin: 0, fontSize: 32, color: '#FFFFFF', lineHeight: 1.05 }}>
                {winnerTeam ? winnerTeam.name.toUpperCase() : store.highlights.roundLabel.toUpperCase()}
              </h3>
              <div style={{ display: 'flex', alignItems: 'center', gap: 10, flexWrap: 'wrap', marginTop: 6 }}>
                <span style={{ fontSize: 13, color: '#CBD5EE', display: 'inline-flex', alignItems: 'center', gap: 5 }}>
                  <Calendar size={14} /> {store.highlights.roundLabel}
                </span>
                {winnerTeam && (
                  <span className="badge badge-green">
                    {winnerTeam.wins}V • {winnerTeam.draws}E • {winnerTeam.losses}D (
                    {TeamDrawEngine.teamAproveitamentoPercent(winnerTeam)}%)
                  </span>
                )}
              </div>
            </div>
          </div>
        </div>
      </div>

      {/* Individual Highlights (Weekly Round Stats Only!) */}
      <SectionHeader
        title="DESTAQUES DA RODADA"
        subtitle="Números exclusivos desta semana"
      />

      <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
        <HighlightCard
          badge="ARTILHEIRO DO DIA"
          icon={<Target size={16} color="var(--accent-red)" />}
          subject={topScorer}
          customPhotoUrl={store.highlights.topScorerPhotoUrl}
          statPill={
            topScorer
              ? `${topScorer.weeklyGoals} ${topScorer.weeklyGoals === 1 ? 'gol na rodada' : 'gols na rodada'}`
              : 'A definir'
          }
          onShare={() =>
            onShare(
              ShareContentFactory.playerHighlight({
                category: 'TOP_SCORER',
                badge: 'ARTILHEIRO DO DIA',
                player: store.highlights.topScorerOfDayId
                  ? playersById.get(store.highlights.topScorerOfDayId) ?? null
                  : null,
                guestHighlight: store.matchSummary.topScorerGuest,
                customHighlightPhotoUrl: store.highlights.topScorerPhotoUrl,
                highlights: store.highlights,
                matchSummary: store.matchSummary,
                clubConfig: store.clubConfig,
              })
            )
          }
        />

        <HighlightCard
          badge="ASSISTÊNCIAS DO DIA"
          icon={<Sparkles size={16} color="var(--positive-green)" />}
          subject={topAssist}
          customPhotoUrl={store.highlights.topAssistPhotoUrl}
          statPill={
            topAssist
              ? `${topAssist.weeklyAssists} ${topAssist.weeklyAssists === 1 ? 'assist. na rodada' : 'assist. na rodada'}`
              : 'A definir'
          }
          onShare={() =>
            onShare(
              ShareContentFactory.playerHighlight({
                category: 'TOP_ASSIST',
                badge: 'ASSISTÊNCIAS DO DIA',
                player: store.highlights.topAssistOfDayId
                  ? playersById.get(store.highlights.topAssistOfDayId) ?? null
                  : null,
                guestHighlight: store.matchSummary.topAssistGuest,
                customHighlightPhotoUrl: store.highlights.topAssistPhotoUrl,
                highlights: store.highlights,
                matchSummary: store.matchSummary,
                clubConfig: store.clubConfig,
              })
            )
          }
        />

        <HighlightCard
          badge="CRAQUE DO DIA (MVP)"
          icon={<Award size={16} color="var(--star-gold)" />}
          subject={mvp}
          customPhotoUrl={store.highlights.mvpPhotoUrl}
          statPill={
            mvp
              ? mvp.weeklyGoals > 0 || mvp.weeklyAssists > 0
                ? `${mvp.weeklyGoals}G • ${mvp.weeklyAssists}A na rodada`
                : 'Eleito o Craque da Semana'
              : 'A definir'
          }
          onShare={() =>
            onShare(
              ShareContentFactory.playerHighlight({
                category: 'MVP',
                badge: 'CRAQUE DO DIA',
                player: store.highlights.mvpOfDayId
                  ? playersById.get(store.highlights.mvpOfDayId) ?? null
                  : null,
                guestHighlight: store.matchSummary.mvpGuest,
                customHighlightPhotoUrl: store.highlights.mvpPhotoUrl,
                highlights: store.highlights,
                matchSummary: store.matchSummary,
                clubConfig: store.clubConfig,
              })
            )
          }
        />
      </div>

      {/* Quick Action Shortcuts */}
      <div className="grid-2">
        <button
          className="sport-card"
          style={{ padding: 14, textAlign: 'left', display: 'flex', flexDirection: 'column', gap: 4 }}
          onClick={() => store.setCurrentDestination('DRAW_MATCH')}
        >
          <span style={{ fontSize: 11.5, fontWeight: 700, color: 'var(--accent-red)', textTransform: 'uppercase' }}>
            Pelada da Semana
          </span>
          <span className="font-display" style={{ fontSize: 22 }}>
            SORTEIO & ENQUETE
          </span>
          <span style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
            {store.drawState.stage === 'POLL_OPEN'
              ? 'Enquete aberta para votação'
              : store.drawState.stage === 'MATCH_DAY_PUBLISHED'
                ? `${store.teams.length} times publicados`
                : 'Acompanhe os times da rodada'}
          </span>
        </button>

        <button
          className="sport-card"
          style={{ padding: 14, textAlign: 'left', display: 'flex', flexDirection: 'column', gap: 4 }}
          onClick={() => store.setCurrentDestination('MATCH_SUMMARY')}
        >
          <span style={{ fontSize: 11.5, fontWeight: 700, color: 'var(--positive-green)', textTransform: 'uppercase' }}>
            Rodada Oficial
          </span>
          <span className="font-display" style={{ fontSize: 22 }}>
            SÚMULA DA RODADA
          </span>
          <span style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
            {store.matchSummary.finalized
              ? 'Placar e gols já publicados'
              : 'Aguardando publicação oficial'}
          </span>
        </button>
      </div>

      {showEditModal && (
        <EditHighlightsModal store={store} onClose={() => setShowEditModal(false)} />
      )}
    </div>
  );
};

const HighlightCard: React.FC<{
  badge: string;
  icon: React.ReactNode;
  subject: HighlightDisplaySubject | null;
  customPhotoUrl: string | null;
  statPill: string;
  onShare: () => void;
}> = ({ badge, icon, subject, customPhotoUrl, statPill, onShare }) => (
  <div
    className="sport-card"
    style={{
      padding: 14,
      display: 'flex',
      alignItems: 'center',
      justifyContent: 'space-between',
      gap: 12,
    }}
  >
    <div style={{ display: 'flex', alignItems: 'center', gap: 12, minWidth: 0 }}>
      <PlayerAvatar
        name={subject?.name ?? '?'}
        photoUrl={customPhotoUrl ?? subject?.photoUrl}
        size={56}
      />
      <div style={{ minWidth: 0 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 6, marginBottom: 4 }}>
          {icon}
          <span style={{ fontSize: 11.5, fontWeight: 800, color: 'var(--text-secondary)', letterSpacing: '0.04em' }}>
            {badge}
          </span>
        </div>
        <div style={{ display: 'flex', alignItems: 'center', gap: 6, flexWrap: 'wrap' }}>
          <strong style={{ fontSize: 16.5, color: 'var(--text-primary)' }}>
            {subject?.name ?? 'A definir pela Diretoria'}
          </strong>
          {subject?.isGuest && <span className="badge badge-amber">Convidado</span>}
          {subject && <StarRatingBadge stars={subject.stars} />}
        </div>
        <div style={{ marginTop: 4, fontSize: 12.5, color: 'var(--positive-green)', fontWeight: 700 }}>
          {statPill}
        </div>
      </div>
    </div>

    <button
      className="icon-btn"
      onClick={onShare}
      aria-label={`Compartilhar ${badge}`}
      style={{
        background: 'var(--card-elevated)',
        border: '1px solid var(--border-subtle)',
        flexShrink: 0,
      }}
    >
      <Share2 size={17} />
    </button>
  </div>
);

const EditHighlightsModal: React.FC<{ store: SabadouStore; onClose: () => void }> = ({
  store,
  onClose,
}) => {
  const [roundLabel, setRoundLabel] = useState(store.highlights.roundLabel);
  const [teamPhotoFile, setTeamPhotoFile] = useState<File | null>(null);
  const [clearTeamPhoto, setClearTeamPhoto] = useState(false);

  const initialKey = (playerId: number | null, guest: WeeklyGuestHighlight | null): string => {
    if (guest) return `G:${guest.guestId}`;
    if (playerId !== null) return `P:${playerId}`;
    return '';
  };

  const [scorerKey, setScorerKey] = useState(() =>
    initialKey(store.highlights.topScorerOfDayId, store.matchSummary.topScorerGuest)
  );
  const [scorerPhotoFile, setScorerPhotoFile] = useState<File | null>(null);
  const [clearScorerPhoto, setClearScorerPhoto] = useState(false);

  const [assistKey, setAssistKey] = useState(() =>
    initialKey(store.highlights.topAssistOfDayId, store.matchSummary.topAssistGuest)
  );
  const [assistPhotoFile, setAssistPhotoFile] = useState<File | null>(null);
  const [clearAssistPhoto, setClearAssistPhoto] = useState(false);

  const [mvpKey, setMvpKey] = useState(() =>
    initialKey(store.highlights.mvpOfDayId, store.matchSummary.mvpGuest)
  );
  const [mvpPhotoFile, setMvpPhotoFile] = useState<File | null>(null);
  const [clearMvpPhoto, setClearMvpPhoto] = useState(false);

  const resolveSelection = (
    key: string
  ): { playerId: number | null; guest: WeeklyGuestHighlight | null } => {
    if (key.startsWith('P:')) return { playerId: Number(key.slice(2)), guest: null };
    if (key.startsWith('G:')) {
      const gId = key.slice(2);
      const found = store.allKnownGuests.find((g) => g.id === gId);
      const fallback =
        [store.matchSummary.topScorerGuest, store.matchSummary.topAssistGuest, store.matchSummary.mvpGuest].find(
          (g) => g?.guestId === gId
        ) ?? null;
      return {
        playerId: null,
        guest: {
          guestId: gId,
          name: found?.name ?? fallback?.name ?? 'Convidado',
          stars: found?.stars ?? fallback?.stars ?? 3.0,
          goalsInRound: store.matchSummary.guestGoals[gId] ?? fallback?.goalsInRound ?? 0,
          assistsInRound: store.matchSummary.guestAssists[gId] ?? fallback?.assistsInRound ?? 0,
        },
      };
    }
    return { playerId: null, guest: null };
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    const s = resolveSelection(scorerKey);
    const a = resolveSelection(assistKey);
    const m = resolveSelection(mvpKey);

    const input: SaveHighlightsInput = {
      roundLabel,
      teamPhotoFile,
      clearTeamPhoto,
      topScorerId: s.playerId,
      topScorerGuest: s.guest,
      topScorerPhotoFile: scorerPhotoFile,
      clearTopScorerPhoto: clearScorerPhoto,
      topAssistId: a.playerId,
      topAssistGuest: a.guest,
      topAssistPhotoFile: assistPhotoFile,
      clearTopAssistPhoto: clearAssistPhoto,
      mvpId: m.playerId,
      mvpGuest: m.guest,
      mvpPhotoFile,
      clearMvpPhoto,
    };
    await store.saveHighlights(input);
    onClose();
  };

  const renderSelectOptions = () => (
    <>
      <option value="">Nenhum / A definir</option>
      <optgroup label="Mensalistas Oficiais">
        {store.players.map((p) => (
          <option key={p.id} value={`P:${p.id}`}>
            {p.name}
          </option>
        ))}
      </optgroup>
      {store.allKnownGuests.length > 0 && (
        <optgroup label="Convidados da Rodada (não entram no geral)">
          {store.allKnownGuests.map((g) => (
            <option key={g.id} value={`G:${g.id}`}>
              {g.name} (Convidado)
            </option>
          ))}
        </optgroup>
      )}
    </>
  );

  return (
    <div className="overlay" onClick={onClose}>
      <form className="modal-card" onClick={(e) => e.stopPropagation()} onSubmit={handleSubmit}>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 14 }}>
          <h3 className="font-display" style={{ margin: 0, fontSize: 26 }}>
            EDITAR DESTAQUES DA SEMANA
          </h3>
          <button type="button" className="icon-btn" onClick={onClose}>
            <X size={20} />
          </button>
        </div>

        <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
          <div>
            <label className="field-label">Título da Rodada</label>
            <input className="input" value={roundLabel} onChange={(e) => setRoundLabel(e.target.value)} />
          </div>

          <PhotoPickerField
            label="Foto do Time da Semana"
            currentUrl={clearTeamPhoto ? null : store.highlights.teamOfTheWeekPhotoUrl}
            file={teamPhotoFile}
            onPick={(f) => {
              setTeamPhotoFile(f);
              setClearTeamPhoto(false);
            }}
            onClear={() => {
              setTeamPhotoFile(null);
              setClearTeamPhoto(true);
            }}
          />

          <div className="sport-card-elevated" style={{ padding: 12, display: 'flex', flexDirection: 'column', gap: 10 }}>
            <div>
              <label className="field-label">Artilheiro do Dia</label>
              <select className="select" value={scorerKey} onChange={(e) => setScorerKey(e.target.value)}>
                {renderSelectOptions()}
              </select>
            </div>
            <PhotoPickerField
              label="Foto destaque Artilheiro (opcional)"
              currentUrl={clearScorerPhoto ? null : store.highlights.topScorerPhotoUrl}
              file={scorerPhotoFile}
              onPick={(f) => {
                setScorerPhotoFile(f);
                setClearScorerPhoto(false);
              }}
              onClear={() => {
                setScorerPhotoFile(null);
                setClearScorerPhoto(true);
              }}
            />
          </div>

          <div className="sport-card-elevated" style={{ padding: 12, display: 'flex', flexDirection: 'column', gap: 10 }}>
            <div>
              <label className="field-label">Assistências do Dia</label>
              <select className="select" value={assistKey} onChange={(e) => setAssistKey(e.target.value)}>
                {renderSelectOptions()}
              </select>
            </div>
            <PhotoPickerField
              label="Foto destaque Assistências (opcional)"
              currentUrl={clearAssistPhoto ? null : store.highlights.topAssistPhotoUrl}
              file={assistPhotoFile}
              onPick={(f) => {
                setAssistPhotoFile(f);
                setClearAssistPhoto(false);
              }}
              onClear={() => {
                setAssistPhotoFile(null);
                setClearAssistPhoto(true);
              }}
            />
          </div>

          <div className="sport-card-elevated" style={{ padding: 12, display: 'flex', flexDirection: 'column', gap: 10 }}>
            <div>
              <label className="field-label">Craque do Dia (MVP)</label>
              <select className="select" value={mvpKey} onChange={(e) => setMvpKey(e.target.value)}>
                {renderSelectOptions()}
              </select>
            </div>
            <PhotoPickerField
              label="Foto destaque Craque (opcional)"
              currentUrl={clearMvpPhoto ? null : store.highlights.mvpPhotoUrl}
              file={mvpPhotoFile}
              onPick={(f) => {
                setMvpPhotoFile(f);
                setClearMvpPhoto(false);
              }}
              onClear={() => {
                setMvpPhotoFile(null);
                setClearMvpPhoto(true);
              }}
            />
          </div>

          <div style={{ display: 'flex', gap: 10, marginTop: 4 }}>
            <button type="button" className="btn btn-secondary" style={{ flex: 1 }} onClick={onClose}>
              Cancelar
            </button>
            <button type="submit" className="btn btn-primary" style={{ flex: 1 }} disabled={store.isSyncing}>
              <Upload size={16} /> {store.isSyncing ? 'Salvando...' : 'Salvar Destaques'}
            </button>
          </div>
        </div>
      </form>
    </div>
  );
};

const PhotoPickerField: React.FC<{
  label: string;
  currentUrl: string | null;
  file: File | null;
  onPick: (file: File) => void;
  onClear: () => void;
}> = ({ label, currentUrl, file, onPick, onClear }) => (
  <div>
    <label className="field-label">{label}</label>
    <div style={{ display: 'flex', alignItems: 'center', gap: 10, flexWrap: 'wrap' }}>
      <label className="btn btn-secondary btn-sm" style={{ cursor: 'pointer' }}>
        <Camera size={15} /> {file ? file.name.slice(0, 18) : 'Escolher Foto'}
        <input
          type="file"
          accept="image/*"
          style={{ display: 'none' }}
          onChange={(e) => {
            const f = e.target.files?.[0];
            if (f) onPick(f);
          }}
        />
      </label>
      {(currentUrl || file) && (
        <button type="button" className="btn btn-ghost btn-sm" onClick={onClear}>
          Remover Foto
        </button>
      )}
    </div>
  </div>
);
