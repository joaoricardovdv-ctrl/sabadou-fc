import React, { useMemo, useState } from 'react';
import {
  Award,
  Camera,
  ChevronRight,
  Copy,
  Edit3,
  FileText,
  Handshake,
  Share2,
  Shuffle,
  Sparkles,
  Trash2,
  Trophy,
  Vote,
  Wallet,
  X,
} from 'lucide-react';
import { PlayerAvatar, SectionHeader, StarRatingBadge } from '../components/ClubComponents';
import { DuesEngine } from '../domain/duesEngine';
import { TeamDrawEngine } from '../domain/teamDrawEngine';
import { ShareContentFactory, type ShareContentPayload } from '../share/shareModels';
import { SharePreviewModal } from '../share/SharePreviewModal';
import type { SabadouStore } from '../state/useSabadouStore';
import type { HighlightDisplaySubject, WeeklyGuestHighlight } from '../types/models';

type CandidateOption = {
  value: string; // "" | "P:<id>" | "G:<id>"
  label: string;
  isGuest: boolean;
  playerId: number | null;
  guest: WeeklyGuestHighlight | null;
};

export const HomeScreen: React.FC<{ store: SabadouStore }> = ({ store }) => {
  const isDirector = store.session.role === 'DIRECTOR';
  const [sharePayload, setSharePayload] = useState<ShareContentPayload | null>(null);
  const [showEditModal, setShowEditModal] = useState(false);

  const playersById = useMemo(
    () => new Map(store.players.map((p) => [p.id, p])),
    [store.players]
  );

  const topScorerPlayer = store.highlights.topScorerOfDayId
    ? playersById.get(store.highlights.topScorerOfDayId) ?? null
    : null;
  const topAssistPlayer = store.highlights.topAssistOfDayId
    ? playersById.get(store.highlights.topAssistOfDayId) ?? null
    : null;
  const mvpPlayer = store.highlights.mvpOfDayId
    ? playersById.get(store.highlights.mvpOfDayId) ?? null
    : null;

  const topScorerSubject = useMemo(
    () =>
      ShareContentFactory.resolveHighlightSubject(
        store.highlights.topScorerOfDayId,
        store.matchSummary.topScorerGuest,
        playersById,
        store.matchSummary
      ),
    [store.highlights.topScorerOfDayId, store.matchSummary, playersById]
  );

  const topAssistSubject = useMemo(
    () =>
      ShareContentFactory.resolveHighlightSubject(
        store.highlights.topAssistOfDayId,
        store.matchSummary.topAssistGuest,
        playersById,
        store.matchSummary
      ),
    [store.highlights.topAssistOfDayId, store.matchSummary, playersById]
  );

  const mvpSubject = useMemo(
    () =>
      ShareContentFactory.resolveHighlightSubject(
        store.highlights.mvpOfDayId,
        store.matchSummary.mvpGuest,
        playersById,
        store.matchSummary
      ),
    [store.highlights.mvpOfDayId, store.matchSummary, playersById]
  );

  const winningTeam = useMemo(
    () => TeamDrawEngine.winningTeamOfRound(store.matchSummary),
    [store.matchSummary]
  );

  const copyPix = async () => {
    try {
      await navigator.clipboard.writeText(store.duesConfig.pixKey);
      store.showToast(`Chave Pix copiada: ${store.duesConfig.pixKey}`);
    } catch {
      store.showToast('Copie a chave Pix manualmente na aba Mensalidades.');
    }
  };

  const monthLabel = DuesEngine.formatMonthFullPtBr(store.currentYearMonth);
  const popup = store.activeHomePopup;

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      {/* 0. DUES ALERT BANNER */}
      {!isDirector && store.isLoggedInPlayerDuesPending && (
        <div
          className="sport-card"
          style={{
            padding: 14,
            borderColor: 'rgba(225,29,46,0.6)',
            background: 'linear-gradient(135deg, rgba(225,29,46,0.16), var(--card-bg))',
            display: 'flex',
            flexDirection: 'column',
            gap: 10,
          }}
        >
          <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 8 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
              <Wallet size={20} color="var(--accent-red)" />
              <div>
                <div style={{ fontWeight: 800, fontSize: 14 }}>
                  Mensalidade de {monthLabel} em aberto
                </div>
                <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
                  Chave Pix: {store.duesConfig.pixKey}
                </div>
              </div>
            </div>
            {store.loggedInPlayer?.debtorBadge && (
              <span className="badge badge-red">{store.loggedInPlayer.debtorBadge}</span>
            )}
          </div>
          <div className="grid-2">
            <button className="btn btn-primary btn-sm" onClick={copyPix}>
              <Copy size={14} /> Copiar Pix
            </button>
            <button
              className="btn btn-secondary btn-sm"
              onClick={() => store.setCurrentDestination('DUES')}
            >
              Ver Mensalidades <ChevronRight size={14} />
            </button>
          </div>
        </div>
      )}

      {isDirector && store.pendingDuesPlayers.length > 0 && (
        <button
          className="sport-card"
          onClick={() => store.setCurrentDestination('DUES')}
          style={{
            width: '100%',
            padding: '13px 16px',
            borderColor: 'rgba(245,158,11,0.55)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            textAlign: 'left',
          }}
        >
          <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
            <Wallet size={20} color="var(--draw-amber)" />
            <div>
              <div style={{ fontWeight: 700, fontSize: 14 }}>
                {store.pendingDuesPlayers.length} mensalista(s) pendente(s) em {monthLabel}
              </div>
              <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
                Toque para dar baixa, aplicar selos ou cobrar no WhatsApp
              </div>
            </div>
          </div>
          <ChevronRight size={18} color="var(--text-secondary)" />
        </button>
      )}

      {/* 1. HERO TIME DA SEMANA */}
      <div className="sport-card">
        <div
          style={{
            position: 'relative',
            minHeight: store.highlights.teamOfTheWeekPhotoUrl ? 230 : 170,
            background: 'linear-gradient(135deg, #132054 0%, #192866 60%, #0B1333 100%)',
            display: 'flex',
            flexDirection: 'column',
            justifyContent: 'flex-end',
            padding: 18,
          }}
        >
          {store.highlights.teamOfTheWeekPhotoUrl && (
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
          )}
          <div
            style={{
              position: 'absolute',
              inset: 0,
              background:
                'linear-gradient(180deg, rgba(11,19,51,0.28) 0%, rgba(11,19,51,0.88) 100%)',
            }}
          />

          <div
            style={{
              position: 'relative',
              zIndex: 2,
              display: 'flex',
              justifyContent: 'space-between',
              alignItems: 'flex-start',
              marginBottom: 'auto',
            }}
          >
            <span className="badge" style={{ background: '#E11D2E', color: '#FFFFFF' }}>
              <Trophy size={12} /> TIME DA SEMANA
            </span>
            <div style={{ display: 'flex', gap: 6 }}>
              <button
                className="icon-btn"
                style={{ background: 'rgba(11,19,51,0.65)', color: '#FFFFFF' }}
                aria-label="Compartilhar Time da Semana"
                onClick={() =>
                  setSharePayload(
                    ShareContentFactory.teamOfTheWeek(
                      store.highlights,
                      store.matchSummary,
                      store.clubConfig,
                      store.players
                    )
                  )
                }
              >
                <Share2 size={17} />
              </button>
              {isDirector && (
                <button
                  className="icon-btn"
                  style={{ background: 'rgba(11,19,51,0.65)', color: '#FFFFFF' }}
                  aria-label="Editar Destaques"
                  onClick={() => setShowEditModal(true)}
                >
                  <Edit3 size={17} />
                </button>
              )}
            </div>
          </div>

          <div style={{ position: 'relative', zIndex: 2, marginTop: 28 }}>
            <div style={{ fontSize: 12.5, fontWeight: 600, color: '#94A7CE' }}>
              {store.highlights.roundLabel}
            </div>
            <h2
              className="font-display"
              style={{ margin: '2px 0 6px', fontSize: 34, color: '#FFFFFF', lineHeight: 1 }}
            >
              {winningTeam ? winningTeam.name.toUpperCase() : 'ELENCO CAMPEÃO DA RODADA'}
            </h2>
            {winningTeam ? (
              <div style={{ display: 'flex', flexWrap: 'wrap', gap: 8, alignItems: 'center' }}>
                <span className="badge badge-green">{winningTeam.wins}V</span>
                <span className="badge badge-amber">{winningTeam.draws}E</span>
                <span className="badge badge-red">{winningTeam.losses}D</span>
                <span className="badge badge-gold">
                  {TeamDrawEngine.teamAproveitamentoPercent(winningTeam)}% aproveitamento
                </span>
              </div>
            ) : (
              <div style={{ fontSize: 12.5, color: '#D9E2F5' }}>
                {isDirector
                  ? 'Publique a súmula ou toque em editar para adicionar a foto do time campeão.'
                  : 'Aguardando publicação dos resultados da rodada.'}
              </div>
            )}
          </div>
        </div>
      </div>

      {/* 2. DESTAQUES DA SEMANA (EXCLUSIVO DA RODADA) */}
      <SectionHeader
        title="Destaques da Rodada"
        subtitle="Números exclusivos desta semana"
        trailing={
          <div style={{ display: 'flex', gap: 6 }}>
            <button
              className="btn btn-secondary btn-sm"
              onClick={() =>
                setSharePayload(
                  ShareContentFactory.weeklyHighlightsOverview(
                    store.highlights,
                    store.matchSummary,
                    store.clubConfig,
                    store.players
                  )
                )
              }
            >
              <Share2 size={14} /> Resumo
            </button>
            {isDirector && (
              <button className="btn btn-primary btn-sm" onClick={() => setShowEditModal(true)}>
                <Edit3 size={14} /> Editar
              </button>
            )}
          </div>
        }
      />

      <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
        <HighlightRowCard
          badge="ARTILHEIRO DA SEMANA"
          icon={<Trophy size={16} color="var(--star-gold)" />}
          subject={topScorerSubject}
          customPhotoUrl={store.highlights.topScorerPhotoUrl}
          statText={
            topScorerSubject
              ? `${topScorerSubject.weeklyGoals} ${topScorerSubject.weeklyGoals === 1 ? 'gol' : 'gols'} na rodada`
              : 'A definir'
          }
          onShare={() =>
            setSharePayload(
              ShareContentFactory.playerHighlight({
                category: 'TOP_SCORER',
                badge: 'ARTILHEIRO DA SEMANA',
                player: topScorerPlayer,
                customHighlightPhotoUrl: store.highlights.topScorerPhotoUrl,
                highlights: store.highlights,
                matchSummary: store.matchSummary,
                clubConfig: store.clubConfig,
                guestHighlight: store.matchSummary.topScorerGuest,
              })
            )
          }
        />

        <HighlightRowCard
          badge="LÍDER DE ASSISTÊNCIAS"
          icon={<Handshake size={16} color="var(--positive-green)" />}
          subject={topAssistSubject}
          customPhotoUrl={store.highlights.topAssistPhotoUrl}
          statText={
            topAssistSubject
              ? `${topAssistSubject.weeklyAssists} ${topAssistSubject.weeklyAssists === 1 ? 'assistência' : 'assistências'} na rodada`
              : 'A definir'
          }
          onShare={() =>
            setSharePayload(
              ShareContentFactory.playerHighlight({
                category: 'TOP_ASSIST',
                badge: 'LÍDER DE ASSISTÊNCIAS',
                player: topAssistPlayer,
                customHighlightPhotoUrl: store.highlights.topAssistPhotoUrl,
                highlights: store.highlights,
                matchSummary: store.matchSummary,
                clubConfig: store.clubConfig,
                guestHighlight: store.matchSummary.topAssistGuest,
              })
            )
          }
        />

        <HighlightRowCard
          badge="CRAQUE DA SEMANA"
          icon={<Sparkles size={16} color="var(--accent-red)" />}
          subject={mvpSubject}
          customPhotoUrl={store.highlights.mvpPhotoUrl}
          statText={
            mvpSubject
              ? mvpSubject.weeklyGoals > 0 || mvpSubject.weeklyAssists > 0
                ? `${mvpSubject.weeklyGoals}G • ${mvpSubject.weeklyAssists}A na rodada`
                : 'Eleito Craque do Dia'
              : 'A definir'
          }
          onShare={() =>
            setSharePayload(
              ShareContentFactory.playerHighlight({
                category: 'MVP',
                badge: 'CRAQUE DA SEMANA',
                player: mvpPlayer,
                customHighlightPhotoUrl: store.highlights.mvpPhotoUrl,
                highlights: store.highlights,
                matchSummary: store.matchSummary,
                clubConfig: store.clubConfig,
                guestHighlight: store.matchSummary.mvpGuest,
              })
            )
          }
        />
      </div>

      {/* 3. ACESSO RÁPIDO */}
      <SectionHeader title="Acesso Rápido" subtitle="Pelada da semana & gestão" />
      <div className="grid-2">
        <button
          className="sport-card"
          style={{ padding: 14, textAlign: 'left', display: 'flex', alignItems: 'center', gap: 12 }}
          onClick={() => store.setCurrentDestination('DRAW_MATCH')}
        >
          <Shuffle size={22} color="var(--accent-red)" />
          <div>
            <div style={{ fontWeight: 700, fontSize: 14 }}>Sorteio & Enquete</div>
            <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
              {store.drawState.stage === 'POLL_OPEN'
                ? 'Enquete aberta!'
                : store.drawState.stage === 'MATCH_DAY_PUBLISHED'
                  ? 'Times publicados'
                  : 'Ver rodada'}
            </div>
          </div>
        </button>

        <button
          className="sport-card"
          style={{ padding: 14, textAlign: 'left', display: 'flex', alignItems: 'center', gap: 12 }}
          onClick={() => store.setCurrentDestination('MATCH_SUMMARY')}
        >
          <FileText size={22} color="var(--positive-green)" />
          <div>
            <div style={{ fontWeight: 700, fontSize: 14 }}>Súmula Oficial</div>
            <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
              {store.matchSummary.finalized ? 'Rodada publicada' : 'Aguardando súmula'}
            </div>
          </div>
        </button>

        <button
          className="sport-card"
          style={{ padding: 14, textAlign: 'left', display: 'flex', alignItems: 'center', gap: 12 }}
          onClick={() => store.setCurrentDestination('GOALS')}
        >
          <Award size={22} color="var(--star-gold)" />
          <div>
            <div style={{ fontWeight: 700, fontSize: 14 }}>Rankings Gerais</div>
            <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
              Gols, assistências e vitórias
            </div>
          </div>
        </button>

        <button
          className="sport-card"
          style={{ padding: 14, textAlign: 'left', display: 'flex', alignItems: 'center', gap: 12 }}
          onClick={() => store.setCurrentDestination('DUES')}
        >
          <Wallet size={22} color="var(--draw-amber)" />
          <div>
            <div style={{ fontWeight: 700, fontSize: 14 }}>Mensalidades</div>
            <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
              Pix e controle mensal
            </div>
          </div>
        </button>
      </div>

      {/* SMART HOME POP-UP (Unvoted Poll / Teams Drawn Unseen / Dues Pending) */}
      {popup.type !== 'NONE' && (
        <div className="overlay">
          <div className="modal-card" style={{ maxWidth: 420 }}>
            {popup.type === 'UNVOTED_POLL' && (
              <>
                <span className="badge badge-red">
                  <Vote size={12} /> ENQUETE ABERTA
                </span>
                <h3 className="font-display" style={{ margin: '10px 0 6px', fontSize: 28 }}>
                  CONFIRME SUA PRESENÇA!
                </h3>
                <p style={{ margin: '0 0 8px', fontSize: 14, color: 'var(--text-primary)' }}>
                  Enquete da semana aberta! Confirme sua presença: <strong>{popup.question}</strong>
                </p>
                <p style={{ margin: '0 0 18px', fontSize: 12.5, color: 'var(--text-secondary)' }}>
                  {popup.confirmedCount} atleta(s) já confirmaram presença.
                </p>
                <div className="grid-2">
                  <button
                    className="btn btn-outline"
                    onClick={() => store.dismissPollPopup(popup.signature)}
                  >
                    Depois
                  </button>
                  <button className="btn btn-primary" onClick={store.openPollFromPopup}>
                    Votar agora
                  </button>
                </div>
              </>
            )}

            {popup.type === 'TEAMS_DRAWN_UNSEEN' && (
              <>
                <span className="badge badge-green">
                  <Shuffle size={12} /> TIMES SORTEADOS
                </span>
                <h3 className="font-display" style={{ margin: '10px 0 6px', fontSize: 28 }}>
                  OS TIMES JÁ SAÍRAM!
                </h3>
                <p style={{ margin: '0 0 8px', fontSize: 14 }}>
                  Os times da pelada já foram sorteados! Confira sua equipe ({popup.teamsCount}{' '}
                  equipes).
                </p>
                {popup.playerTeamName && (
                  <div className="badge badge-gold" style={{ marginBottom: 16 }}>
                    Você está escalado no {popup.playerTeamName}
                  </div>
                )}
                <div className="grid-2">
                  <button
                    className="btn btn-outline"
                    onClick={() => store.dismissTeamsPopup(popup.signature)}
                  >
                    Fechar
                  </button>
                  <button
                    className="btn btn-primary"
                    onClick={() => store.openTeamsFromPopup(popup.signature)}
                  >
                    Ver Times
                  </button>
                </div>
              </>
            )}

            {popup.type === 'PLAYER_DUES_PENDING' && (
              <>
                <span className="badge badge-red">
                  <Wallet size={12} /> MENSALIDADE EM ABERTO
                </span>
                <h3 className="font-display" style={{ margin: '10px 0 6px', fontSize: 28 }}>
                  {popup.monthLabel.toUpperCase()}
                </h3>
                <p style={{ margin: '0 0 10px', fontSize: 14 }}>
                  Sua mensalidade de <strong>{popup.monthLabel}</strong> ainda consta como pendente.
                </p>
                {popup.debtorBadge && (
                  <div className="badge badge-red" style={{ marginBottom: 12 }}>
                    {popup.debtorBadge}
                  </div>
                )}
                <div className="grid-2">
                  <button
                    className="btn btn-outline"
                    onClick={() => store.dismissDuesPopup(popup.signature)}
                  >
                    Depois
                  </button>
                  <button
                    className="btn btn-primary"
                    onClick={() => store.openDuesFromPopup(popup.signature)}
                  >
                    Ver Chave Pix
                  </button>
                </div>
              </>
            )}

            {popup.type === 'DIRECTOR_DUES_PENDING' && (
              <>
                <span className="badge badge-amber">
                  <Wallet size={12} /> GESTÃO DE MENSALIDADES
                </span>
                <h3 className="font-display" style={{ margin: '10px 0 6px', fontSize: 28 }}>
                  {popup.pendingCount} PENDENTE(S) EM {popup.monthLabel.toUpperCase()}
                </h3>
                <p style={{ margin: '0 0 18px', fontSize: 14, color: 'var(--text-secondary)' }}>
                  {popup.pendingCount} de {popup.totalCount} mensalistas ainda não quitaram o mês
                  atual.
                </p>
                <div className="grid-2">
                  <button
                    className="btn btn-outline"
                    onClick={() => store.dismissDuesPopup(popup.signature)}
                  >
                    Depois
                  </button>
                  <button
                    className="btn btn-primary"
                    onClick={() => store.openDuesFromPopup(popup.signature)}
                  >
                    Abrir Mensalidades
                  </button>
                </div>
              </>
            )}
          </div>
        </div>
      )}

      {/* DIRECTOR EDIT HIGHLIGHTS MODAL */}
      {showEditModal && (
        <EditHighlightsModal store={store} onClose={() => setShowEditModal(false)} />
      )}

      {/* SHARE PREVIEW MODAL */}
      <SharePreviewModal
        payload={sharePayload}
        onClose={() => setSharePayload(null)}
        onNotify={store.showToast}
      />
    </div>
  );
};

const HighlightRowCard: React.FC<{
  badge: string;
  icon: React.ReactNode;
  subject: HighlightDisplaySubject | null;
  customPhotoUrl: string | null;
  statText: string;
  onShare: () => void;
}> = ({ badge, icon, subject, customPhotoUrl, statText, onShare }) => {
  const displayPhoto = customPhotoUrl || subject?.photoUrl || null;

  return (
    <div
      className="sport-card"
      style={{ padding: 14, display: 'flex', alignItems: 'center', gap: 14 }}
    >
      <PlayerAvatar name={subject?.name ?? '?'} photoUrl={displayPhoto} size={58} />
      <div style={{ flex: 1, minWidth: 0 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 6, marginBottom: 3 }}>
          {icon}
          <span
            style={{
              fontSize: 11,
              fontWeight: 800,
              letterSpacing: '0.05em',
              color: 'var(--text-secondary)',
            }}
          >
            {badge}
          </span>
        </div>
        <div
          style={{
            fontWeight: 800,
            fontSize: 16.5,
            display: 'flex',
            alignItems: 'center',
            gap: 6,
            flexWrap: 'wrap',
          }}
        >
          <span>{subject?.name ?? 'A definir'}</span>
          {subject?.isGuest && <span className="badge badge-amber">Convidado</span>}
        </div>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginTop: 4 }}>
          <span style={{ fontSize: 13, fontWeight: 700, color: 'var(--star-gold)' }}>
            {statText}
          </span>
          {subject && <StarRatingBadge stars={subject.stars} />}
        </div>
      </div>
      <button
        className="icon-btn"
        style={{
          background: 'var(--card-elevated)',
          border: '1px solid var(--border-subtle)',
        }}
        onClick={onShare}
        aria-label={`Compartilhar ${badge}`}
      >
        <Share2 size={17} />
      </button>
    </div>
  );
};

const EditHighlightsModal: React.FC<{ store: SabadouStore; onClose: () => void }> = ({
  store,
  onClose,
}) => {
  const candidates = useMemo<CandidateOption[]>(() => {
    const opts: CandidateOption[] = [
      { value: '', label: 'Nenhum / A definir', isGuest: false, playerId: null, guest: null },
      ...store.players.map((p) => ({
        value: `P:${p.id}`,
        label: p.name,
        isGuest: false,
        playerId: p.id,
        guest: null,
      })),
    ];
    for (const g of store.allKnownGuests) {
      opts.push({
        value: `G:${g.id}`,
        label: `${g.name} (Convidado)`,
        isGuest: true,
        playerId: null,
        guest: {
          guestId: g.id,
          name: g.name,
          stars: g.stars,
          goalsInRound: store.matchSummary.guestGoals[g.id] ?? 0,
          assistsInRound: store.matchSummary.guestAssists[g.id] ?? 0,
        },
      });
    }
    return opts;
  }, [store.players, store.allKnownGuests, store.matchSummary]);

  const [roundLabel, setRoundLabel] = useState(store.highlights.roundLabel);
  const [scorerVal, setScorerVal] = useState(
    store.matchSummary.topScorerGuest
      ? `G:${store.matchSummary.topScorerGuest.guestId}`
      : store.highlights.topScorerOfDayId
        ? `P:${store.highlights.topScorerOfDayId}`
        : ''
  );
  const [assistVal, setAssistVal] = useState(
    store.matchSummary.topAssistGuest
      ? `G:${store.matchSummary.topAssistGuest.guestId}`
      : store.highlights.topAssistOfDayId
        ? `P:${store.highlights.topAssistOfDayId}`
        : ''
  );
  const [mvpVal, setMvpVal] = useState(
    store.matchSummary.mvpGuest
      ? `G:${store.matchSummary.mvpGuest.guestId}`
      : store.highlights.mvpOfDayId
        ? `P:${store.highlights.mvpOfDayId}`
        : ''
  );

  const [teamPhoto, setTeamPhoto] = useState<File | null>(null);
  const [clearTeamPhoto, setClearTeamPhoto] = useState(false);
  const [scorerPhoto, setScorerPhoto] = useState<File | null>(null);
  const [clearScorerPhoto, setClearScorerPhoto] = useState(false);
  const [assistPhoto, setAssistPhoto] = useState<File | null>(null);
  const [clearAssistPhoto, setClearAssistPhoto] = useState(false);
  const [mvpPhoto, setMvpPhoto] = useState<File | null>(null);
  const [clearMvpPhoto, setClearMvpPhoto] = useState(false);

  const resolveOption = (val: string) => candidates.find((c) => c.value === val);

  const handleSave = async (e: React.FormEvent) => {
    e.preventDefault();
    const sc = resolveOption(scorerVal);
    const as = resolveOption(assistVal);
    const mv = resolveOption(mvpVal);
    await store.saveHighlights({
      roundLabel,
      teamPhotoFile: teamPhoto,
      clearTeamPhoto,
      topScorerId: sc?.playerId ?? null,
      topScorerGuest: sc?.guest ?? null,
      topScorerPhotoFile: scorerPhoto,
      clearTopScorerPhoto: clearScorerPhoto,
      topAssistId: as?.playerId ?? null,
      topAssistGuest: as?.guest ?? null,
      topAssistPhotoFile: assistPhoto,
      clearTopAssistPhoto: clearAssistPhoto,
      mvpId: mv?.playerId ?? null,
      mvpGuest: mv?.guest ?? null,
      mvpPhotoFile: mvpPhoto,
      clearMvpPhoto: clearMvpPhoto,
    });
    onClose();
  };

  return (
    <div className="overlay" onClick={onClose}>
      <div className="modal-card" onClick={(e) => e.stopPropagation()}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 14 }}>
          <h3 className="font-display" style={{ margin: 0, fontSize: 26 }}>
            EDITAR DESTAQUES DA SEMANA
          </h3>
          <button className="icon-btn" onClick={onClose}>
            <X size={20} />
          </button>
        </div>

        <form onSubmit={handleSave} style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
          <div>
            <label className="field-label">Título da Rodada</label>
            <input
              className="input"
              value={roundLabel}
              onChange={(e) => setRoundLabel(e.target.value)}
            />
          </div>

          <PhotoPickerRow
            label="Foto do Time da Semana"
            file={teamPhoto}
            hasExisting={Boolean(store.highlights.teamOfTheWeekPhotoUrl) && !clearTeamPhoto}
            onPick={(f) => {
              setTeamPhoto(f);
              setClearTeamPhoto(false);
            }}
            onClear={() => {
              setTeamPhoto(null);
              setClearTeamPhoto(true);
            }}
          />

          <div>
            <label className="field-label">Artilheiro da Semana</label>
            <select className="select" value={scorerVal} onChange={(e) => setScorerVal(e.target.value)}>
              {candidates.map((c) => (
                <option key={c.value || 'none'} value={c.value}>
                  {c.label}
                </option>
              ))}
            </select>
            <div style={{ marginTop: 8 }}>
              <PhotoPickerRow
                label="Foto Artilheiro (opcional)"
                file={scorerPhoto}
                hasExisting={Boolean(store.highlights.topScorerPhotoUrl) && !clearScorerPhoto}
                onPick={(f) => {
                  setScorerPhoto(f);
                  setClearScorerPhoto(false);
                }}
                onClear={() => {
                  setScorerPhoto(null);
                  setClearScorerPhoto(true);
                }}
              />
            </div>
          </div>

          <div>
            <label className="field-label">Líder de Assistências</label>
            <select className="select" value={assistVal} onChange={(e) => setAssistVal(e.target.value)}>
              {candidates.map((c) => (
                <option key={c.value || 'none'} value={c.value}>
                  {c.label}
                </option>
              ))}
            </select>
            <div style={{ marginTop: 8 }}>
              <PhotoPickerRow
                label="Foto Assistências (opcional)"
                file={assistPhoto}
                hasExisting={Boolean(store.highlights.topAssistPhotoUrl) && !clearAssistPhoto}
                onPick={(f) => {
                  setAssistPhoto(f);
                  setClearAssistPhoto(false);
                }}
                onClear={() => {
                  setAssistPhoto(null);
                  setClearAssistPhoto(true);
                }}
              />
            </div>
          </div>

          <div>
            <label className="field-label">Craque da Semana (MVP)</label>
            <select className="select" value={mvpVal} onChange={(e) => setMvpVal(e.target.value)}>
              {candidates.map((c) => (
                <option key={c.value || 'none'} value={c.value}>
                  {c.label}
                </option>
              ))}
            </select>
            <div style={{ marginTop: 8 }}>
              <PhotoPickerRow
                label="Foto Craque (opcional)"
                file={mvpPhoto}
                hasExisting={Boolean(store.highlights.mvpPhotoUrl) && !clearMvpPhoto}
                onPick={(f) => {
                  setMvpPhoto(f);
                  setClearMvpPhoto(false);
                }}
                onClear={() => {
                  setMvpPhoto(null);
                  setClearMvpPhoto(true);
                }}
              />
            </div>
          </div>

          <button type="submit" className="btn btn-primary" disabled={store.isSyncing}>
            {store.isSyncing ? 'Salvando no Supabase...' : 'Salvar Destaques'}
          </button>
        </form>
      </div>
    </div>
  );
};

const PhotoPickerRow: React.FC<{
  label: string;
  file: File | null;
  hasExisting: boolean;
  onPick: (f: File) => void;
  onClear: () => void;
}> = ({ label, file, hasExisting, onPick, onClear }) => (
  <div
    style={{
      display: 'flex',
      alignItems: 'center',
      justifyContent: 'space-between',
      gap: 8,
      padding: '8px 12px',
      borderRadius: 12,
      background: 'var(--input-bg)',
      border: '1px solid var(--border-subtle)',
    }}
  >
    <span style={{ fontSize: 12.5, color: 'var(--text-secondary)', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
      {file ? `📷 ${file.name}` : hasExisting ? `${label} (salva)` : label}
    </span>
    <div style={{ display: 'flex', gap: 6, flexShrink: 0 }}>
      <label className="btn btn-secondary btn-sm" style={{ cursor: 'pointer' }}>
        <Camera size={14} /> Foto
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
      {(file || hasExisting) && (
        <button type="button" className="btn btn-outline btn-sm" onClick={onClear} aria-label="Remover foto">
          <Trash2 size={14} />
        </button>
      )}
    </div>
  </div>
);
