import React, { useEffect, useMemo, useState } from 'react';
import {
  AlertTriangle,
  ArrowLeft,
  ArrowLeftRight,
  Check,
  CheckCircle2,
  Edit3,
  Lock,
  Minus,
  Plus,
  RefreshCw,
  Save,
  Send,
  Share2,
  Shuffle,
  Trash2,
  UserPlus,
  Users,
  X,
} from 'lucide-react';
import { PlayerAvatar, SectionHeader, StarRatingBadge } from '../components/ClubComponents';
import { TeamDrawEngine } from '../domain/teamDrawEngine';
import { ShareContentFactory, type ShareContentPayload } from '../share/shareModels';
import { SharePreviewModal } from '../share/SharePreviewModal';
import type { SabadouStore } from '../state/useSabadouStore';
import type { DrawStage, MatchTeam } from '../types/models';

const STAGE_ORDER: DrawStage[] = [
  'AWAITING_RELEASE',
  'POLL_OPEN',
  'DRAFT_TEAMS',
  'MATCH_DAY_PUBLISHED',
];

const STAGE_LABELS = ['1. Liberação', '2. Enquete', '3. Rascunho', '4. Súmula'];

export const DrawAndMatchScreen: React.FC<{ store: SabadouStore }> = ({ store }) => {
  const isDirector = store.session.role === 'DIRECTOR';
  const stage = store.drawState.stage;
  const activeIdx = STAGE_ORDER.indexOf(stage);

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      {/* Stage Stepper */}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(4, minmax(0, 1fr))', gap: 6 }}>
        {STAGE_LABELS.map((label, idx) => {
          const isActive = idx === activeIdx;
          const isDone = idx < activeIdx;
          return (
            <div
              key={label}
              style={{
                textAlign: 'center',
                padding: '7px 4px',
                borderRadius: 8,
                fontSize: 11.5,
                fontWeight: 700,
                whiteSpace: 'nowrap',
                overflow: 'hidden',
                textOverflow: 'ellipsis',
                background: isActive
                  ? 'var(--accent-red)'
                  : isDone
                    ? 'rgba(34,197,94,0.2)'
                    : 'var(--card-bg)',
                color: isActive
                  ? '#FFFFFF'
                  : isDone
                    ? 'var(--positive-green)'
                    : 'var(--text-secondary)',
                border: `1px solid ${
                  isActive
                    ? 'var(--accent-red)'
                    : isDone
                      ? 'var(--positive-green)'
                      : 'var(--border-subtle)'
                }`,
              }}
            >
              {label}
            </div>
          );
        })}
      </div>

      {stage === 'AWAITING_RELEASE' && <StageOneAwaiting store={store} isDirector={isDirector} />}
      {stage === 'POLL_OPEN' && <StageTwoPollOpen store={store} isDirector={isDirector} />}
      {stage === 'DRAFT_TEAMS' && <StageThreeDraftTeams store={store} isDirector={isDirector} />}
      {stage === 'MATCH_DAY_PUBLISHED' && (
        <StageFourMatchDayAndSummary store={store} isDirector={isDirector} />
      )}
    </div>
  );
};

/* ---------------- STAGE 1: AWAITING RELEASE ---------------- */
const StageOneAwaiting: React.FC<{ store: SabadouStore; isDirector: boolean }> = ({
  store,
  isDirector,
}) => {
  const [question, setQuestion] = useState(store.drawState.pollQuestion);
  const [yesText, setYesText] = useState(store.drawState.yesButtonText);
  const [noText, setNoText] = useState(store.drawState.noButtonText);

  if (!isDirector) {
    return (
      <div className="sport-card" style={{ padding: 28, textAlign: 'center' }}>
        <Lock size={44} color="var(--draw-amber)" />
        <h3 className="font-display" style={{ margin: '12px 0 6px', fontSize: 28 }}>
          AGUARDANDO LIBERAÇÃO DA ENQUETE
        </h3>
        <p style={{ margin: 0, fontSize: 14, color: 'var(--text-secondary)' }}>
          Assim que a diretoria abrir a convocação da semana, você poderá confirmar sua presença
          aqui.
        </p>
      </div>
    );
  }

  return (
    <div className="sport-card" style={{ padding: 18, display: 'flex', flexDirection: 'column', gap: 14 }}>
      <SectionHeader
        title="Liberar Enquete da Semana"
        subtitle="Personalize a pergunta e os botões de confirmação"
      />
      <div>
        <label className="field-label">Pergunta da enquete</label>
        <input className="input" value={question} onChange={(e) => setQuestion(e.target.value)} />
      </div>
      <div className="grid-2">
        <div>
          <label className="field-label">Botão Confirmar</label>
          <input className="input" value={yesText} onChange={(e) => setYesText(e.target.value)} />
        </div>
        <div>
          <label className="field-label">Botão Não Vou</label>
          <input className="input" value={noText} onChange={(e) => setNoText(e.target.value)} />
        </div>
      </div>
      <button
        className="btn btn-primary"
        disabled={store.isSyncing}
        onClick={() => store.releasePoll(question, yesText, noText)}
      >
        <Send size={17} /> Liberar Enquete Agora
      </button>
    </div>
  );
};

/* ---------------- STAGE 2: POLL OPEN ---------------- */
const StageTwoPollOpen: React.FC<{ store: SabadouStore; isDirector: boolean }> = ({
  store,
  isDirector,
}) => {
  const [showAddGuest, setShowAddGuest] = useState(false);
  const [guestName, setGuestName] = useState('');
  const [guestStars, setGuestStars] = useState(3.5);
  const [showIncompleteModal, setShowIncompleteModal] = useState(false);
  const [showMultiGuestModal, setShowMultiGuestModal] = useState(false);
  const [multiGuests, setMultiGuests] = useState<Array<{ name: string; stars: number }>>([]);

  const confirmedPlayers = useMemo(
    () => store.players.filter((p) => store.drawState.votes[p.id] === true),
    [store.players, store.drawState.votes]
  );
  const declinedPlayers = useMemo(
    () => store.players.filter((p) => store.drawState.votes[p.id] === false),
    [store.players, store.drawState.votes]
  );
  const unvotedPlayers = useMemo(
    () =>
      store.players.filter(
        (p) => !Object.prototype.hasOwnProperty.call(store.drawState.votes, p.id)
      ),
    [store.players, store.drawState.votes]
  );

  const totalConfirmed = confirmedPlayers.length + store.drawState.guests.length;
  const completion = useMemo(
    () => TeamDrawEngine.analyzeTeamCompletion(totalConfirmed),
    [totalConfirmed]
  );

  const myPlayer = store.loggedInPlayer;
  const myVote = myPlayer ? store.drawState.votes[myPlayer.id] : undefined;

  const handleDrawClick = () => {
    if (totalConfirmed < 5 && completion.missingForNextTeam > 0) {
      setShowIncompleteModal(true);
      return;
    }
    if (!completion.isExactMultiple) {
      setShowIncompleteModal(true);
      return;
    }
    store.generateDraftTeams();
  };

  const openMultiGuestFlow = () => {
    const count = Math.max(1, completion.missingForNextTeam);
    const startIdx = store.drawState.guests.length + 1;
    setMultiGuests(
      Array.from({ length: count }, (_, i) => ({
        name: `Convidado ${startIdx + i}`,
        stars: 3.5,
      }))
    );
    setShowIncompleteModal(false);
    setShowMultiGuestModal(true);
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
      {/* Poll Card */}
      <div
        className="sport-card"
        style={{
          padding: 18,
          background: 'linear-gradient(135deg, #132054 0%, var(--card-bg) 100%)',
        }}
      >
        <span className="badge badge-green">ENQUETE ABERTA</span>
        <h3 className="font-display" style={{ margin: '8px 0 4px', fontSize: 30, color: '#FFFFFF' }}>
          {store.drawState.pollQuestion}
        </h3>
        <div style={{ display: 'flex', gap: 12, flexWrap: 'wrap', fontSize: 13, color: '#D9E2F5' }}>
          <span>✅ Confirmados: {totalConfirmed}</span>
          <span>❌ Não vão: {declinedPlayers.length}</span>
          <span>⏳ Pendentes: {unvotedPlayers.length}</span>
        </div>

        {/* Player voting buttons */}
        {!isDirector && myPlayer && (
          <div className="grid-2" style={{ marginTop: 14 }}>
            <button
              className="btn"
              style={{
                background: myVote === true ? 'var(--positive-green)' : 'rgba(255,255,255,0.1)',
                color: '#FFFFFF',
                border: myVote === true ? '2px solid #FFFFFF' : '1px solid rgba(255,255,255,0.2)',
              }}
              disabled={store.isSyncing}
              onClick={() => store.castVote(myPlayer.id, true)}
            >
              <Check size={17} /> {store.drawState.yesButtonText}
            </button>
            <button
              className="btn"
              style={{
                background: myVote === false ? 'var(--accent-red)' : 'rgba(255,255,255,0.1)',
                color: '#FFFFFF',
                border: myVote === false ? '2px solid #FFFFFF' : '1px solid rgba(255,255,255,0.2)',
              }}
              disabled={store.isSyncing}
              onClick={() => store.castVote(myPlayer.id, false)}
            >
              <X size={17} /> {store.drawState.noButtonText}
            </button>
          </div>
        )}
      </div>

      {/* Director controls */}
      {isDirector && (
        <div className="sport-card" style={{ padding: 14, display: 'flex', flexDirection: 'column', gap: 10 }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
            <div style={{ fontSize: 13, color: 'var(--text-secondary)' }}>
              {completion.isExactMultiple ? (
                <span style={{ color: 'var(--positive-green)', fontWeight: 700 }}>
                  ✓ {completion.completeTeams} time(s) completo(s) de 5 jogadores!
                </span>
              ) : (
                <span style={{ color: 'var(--draw-amber)', fontWeight: 700 }}>
                  Faltam {completion.missingForNextTeam} jogador(es) para completar{' '}
                  {completion.nextTeamCount} time(s) de 5
                </span>
              )}
            </div>
          </div>
          <div className="grid-2">
            <button className="btn btn-secondary" onClick={() => setShowAddGuest(true)}>
              <UserPlus size={16} /> + Convidado
            </button>
            <button
              className="btn btn-primary"
              disabled={store.isSyncing || totalConfirmed === 0}
              onClick={handleDrawClick}
            >
              <Shuffle size={16} /> Sortear Times
            </button>
          </div>
        </div>
      )}

      {/* Guests List */}
      {store.drawState.guests.length > 0 && (
        <div className="sport-card" style={{ padding: 14 }}>
          <SectionHeader
            title={`Convidados (${store.drawState.guests.length})`}
            subtitle="Entram no sorteio, não pontuam no ranking geral"
          />
          <div style={{ marginTop: 10, display: 'flex', flexDirection: 'column', gap: 8 }}>
            {store.drawState.guests.map((g) => (
              <div
                key={g.id}
                className="sport-card-elevated"
                style={{
                  padding: '9px 12px',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'space-between',
                }}
              >
                <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                  <span style={{ fontWeight: 700, fontSize: 14 }}>{g.name}</span>
                  <StarRatingBadge stars={g.stars} />
                </div>
                {isDirector && (
                  <button
                    className="icon-btn"
                    style={{ width: 32, height: 32 }}
                    onClick={() => store.removeGuest(g.id)}
                    aria-label="Remover convidado"
                  >
                    <Trash2 size={15} color="var(--accent-red)" />
                  </button>
                )}
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Confirmed Players */}
      <div className="sport-card" style={{ padding: 14 }}>
        <SectionHeader title={`Confirmados (${confirmedPlayers.length})`} />
        <div style={{ marginTop: 10, display: 'flex', flexDirection: 'column', gap: 8 }}>
          {confirmedPlayers.length === 0 ? (
            <div style={{ fontSize: 13, color: 'var(--text-secondary)', padding: '6px 0' }}>
              Nenhum mensalista confirmou ainda.
            </div>
          ) : (
            confirmedPlayers.map((p) => (
              <div
                key={p.id}
                style={{ display: 'flex', alignItems: 'center', gap: 10, padding: '4px 0' }}
              >
                <PlayerAvatar name={p.name} photoUrl={p.photoUrl} size={36} />
                <span style={{ flex: 1, fontWeight: 600, fontSize: 14 }}>{p.name}</span>
                <StarRatingBadge stars={p.stars} />
                {isDirector && (
                  <button
                    className="btn btn-outline btn-sm"
                    onClick={() => store.castVote(p.id, false)}
                  >
                    Tirar
                  </button>
                )}
              </div>
            ))
          )}
        </div>
      </div>

      {/* Director quick vote toggle for pending/declined players */}
      {isDirector && (unvotedPlayers.length > 0 || declinedPlayers.length > 0) && (
        <div className="sport-card" style={{ padding: 14 }}>
          <SectionHeader
            title={`Outros Mensalistas (${unvotedPlayers.length + declinedPlayers.length})`}
            subtitle="Diretoria pode confirmar ou marcar ausência manualmente"
          />
          <div style={{ marginTop: 10, display: 'flex', flexDirection: 'column', gap: 8 }}>
            {[...unvotedPlayers, ...declinedPlayers].map((p) => {
              const declined = store.drawState.votes[p.id] === false;
              return (
                <div key={p.id} style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                  <PlayerAvatar name={p.name} photoUrl={p.photoUrl} size={34} />
                  <div style={{ flex: 1, minWidth: 0 }}>
                    <div style={{ fontWeight: 600, fontSize: 13.5 }}>{p.name}</div>
                    <div style={{ fontSize: 11.5, color: 'var(--text-secondary)' }}>
                      {declined ? 'Marcou que não vai' : 'Ainda não votou'}
                    </div>
                  </div>
                  <button
                    className="btn btn-green btn-sm"
                    onClick={() => store.castVote(p.id, true)}
                  >
                    Confirmar
                  </button>
                </div>
              );
            })}
          </div>
        </div>
      )}

      {/* Add Single Guest Modal */}
      {showAddGuest && (
        <div className="overlay" onClick={() => setShowAddGuest(false)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()}>
            <h3 className="font-display" style={{ margin: '0 0 12px', fontSize: 26 }}>
              ADICIONAR CONVIDADO
            </h3>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
              <div>
                <label className="field-label">Nome do convidado</label>
                <input
                  className="input"
                  placeholder={`Convidado ${store.drawState.guests.length + 1}`}
                  value={guestName}
                  onChange={(e) => setGuestName(e.target.value)}
                />
              </div>
              <div>
                <label className="field-label">Nível (Estrelas): ★ {guestStars.toFixed(1)}</label>
                <input
                  type="range"
                  min={1}
                  max={5}
                  step={0.5}
                  value={guestStars}
                  onChange={(e) => setGuestStars(Number(e.target.value))}
                  style={{ width: '100%' }}
                />
              </div>
              <div className="grid-2">
                <button className="btn btn-outline" onClick={() => setShowAddGuest(false)}>
                  Cancelar
                </button>
                <button
                  className="btn btn-primary"
                  onClick={async () => {
                    await store.addGuest(guestName, guestStars);
                    setGuestName('');
                    setGuestStars(3.5);
                    setShowAddGuest(false);
                  }}
                >
                  Adicionar
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* Incomplete Team Warning Modal */}
      {showIncompleteModal && (
        <div className="overlay" onClick={() => setShowIncompleteModal(false)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 8 }}>
              <AlertTriangle size={24} color="var(--draw-amber)" />
              <h3 className="font-display" style={{ margin: 0, fontSize: 26 }}>
                TIMES INCOMPLETOS
              </h3>
            </div>
            <p style={{ margin: '0 0 16px', fontSize: 14, lineHeight: 1.5 }}>
              Temos <strong>{completion.totalConfirmed}</strong> jogador(es) confirmado(s). Faltam{' '}
              <strong>{completion.missingForNextTeam}</strong> jogador(es) para completar{' '}
              <strong>{completion.nextTeamCount}</strong> time(s) de 5.
              {completion.canDrawWithoutGuests
                ? ` Se sortear agora, teremos ${completion.completeTeams} time(s) e ${completion.remainder} de sobra.`
                : ' Adicione convidados para formar pelo menos 1 time completo.'}
            </p>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              <button className="btn btn-primary" onClick={openMultiGuestFlow}>
                <UserPlus size={16} /> Adicionar {completion.missingForNextTeam} Convidado(s) e Sortear
              </button>
              {completion.canDrawWithoutGuests && (
                <button
                  className="btn btn-secondary"
                  onClick={() => {
                    setShowIncompleteModal(false);
                    store.generateDraftTeams();
                  }}
                >
                  Sortear assim mesmo ({completion.remainder} na sobra)
                </button>
              )}
              <button className="btn btn-ghost" onClick={() => setShowIncompleteModal(false)}>
                Cancelar
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Multi-Guest Quick Modal */}
      {showMultiGuestModal && (
        <div className="overlay" onClick={() => setShowMultiGuestModal(false)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()}>
            <h3 className="font-display" style={{ margin: '0 0 6px', fontSize: 26 }}>
              PERSONALIZAR CONVIDADOS
            </h3>
            <p style={{ margin: '0 0 14px', fontSize: 13, color: 'var(--text-secondary)' }}>
              Defina nome e nível de cada convidado para completar os times de 5 e sortear agora:
            </p>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 12, marginBottom: 16 }}>
              {multiGuests.map((g, idx) => (
                <div key={idx} className="sport-card-elevated" style={{ padding: 12 }}>
                  <label className="field-label">Convidado #{idx + 1}</label>
                  <input
                    className="input"
                    value={g.name}
                    onChange={(e) => {
                      const next = [...multiGuests];
                      next[idx] = { ...next[idx], name: e.target.value };
                      setMultiGuests(next);
                    }}
                  />
                  <div
                    style={{
                      display: 'flex',
                      alignItems: 'center',
                      justifyContent: 'space-between',
                      marginTop: 8,
                    }}
                  >
                    <span style={{ fontSize: 12.5, fontWeight: 700 }}>
                      Nível: ★ {g.stars.toFixed(1)}
                    </span>
                    <input
                      type="range"
                      min={1}
                      max={5}
                      step={0.5}
                      value={g.stars}
                      onChange={(e) => {
                        const next = [...multiGuests];
                        next[idx] = { ...next[idx], stars: Number(e.target.value) };
                        setMultiGuests(next);
                      }}
                      style={{ width: '60%' }}
                    />
                  </div>
                </div>
              ))}
            </div>
            <div className="grid-2">
              <button className="btn btn-outline" onClick={() => setShowMultiGuestModal(false)}>
                Voltar
              </button>
              <button
                className="btn btn-primary"
                disabled={store.isSyncing}
                onClick={async () => {
                  setShowMultiGuestModal(false);
                  await store.addGuestsAndGenerateDraftTeams(multiGuests);
                }}
              >
                <Shuffle size={16} /> Salvar e Sortear
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

/* ---------------- STAGE 3: DRAFT TEAMS ---------------- */
const StageThreeDraftTeams: React.FC<{ store: SabadouStore; isDirector: boolean }> = ({
  store,
  isDirector,
}) => {
  const [renamingTeam, setRenamingTeam] = useState<MatchTeam | null>(null);
  const [newTeamName, setNewTeamName] = useState('');
  const [movingKey, setMovingKey] = useState<string | null>(null);

  const playersById = useMemo(
    () => new Map(store.players.map((p) => [p.id, p])),
    [store.players]
  );
  const guestsById = useMemo(
    () => new Map(store.allKnownGuests.map((g) => [g.id, g])),
    [store.allKnownGuests]
  );

  const spread = useMemo(
    () => TeamDrawEngine.maxTeamAverageSpread(store.drawState.teams, playersById, guestsById),
    [store.drawState.teams, playersById, guestsById]
  );

  const resolveMember = (key: string) => {
    if (key.startsWith('P:')) {
      const p = playersById.get(Number(key.slice(2)));
      return { name: p?.name ?? 'Atleta', stars: p?.stars ?? 3.5, photoUrl: p?.photoUrl, isGuest: false };
    }
    const g = guestsById.get(key.slice(2));
    return { name: g?.name ?? 'Convidado', stars: g?.stars ?? 3.5, photoUrl: null, isGuest: true };
  };

  if (!isDirector) {
    return (
      <div className="sport-card" style={{ padding: 28, textAlign: 'center' }}>
        <Shuffle size={44} color="var(--draw-amber)" />
        <h3 className="font-display" style={{ margin: '12px 0 6px', fontSize: 28 }}>
          DIRETORIA FINALIZANDO O SORTEIO
        </h3>
        <p style={{ margin: 0, fontSize: 14, color: 'var(--text-secondary)' }}>
          Os times estão sendo conferidos e serão publicados em instantes.
        </p>
      </div>
    );
  }

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
      <div className="sport-card" style={{ padding: 14, display: 'flex', flexDirection: 'column', gap: 10 }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 8 }}>
          <span className="badge badge-green">
            Equilíbrio: diferença máx. ★ {spread.toFixed(2)}
          </span>
          <button className="btn btn-ghost btn-sm" onClick={store.backToPoll}>
            <ArrowLeft size={14} /> Voltar à Enquete
          </button>
        </div>
        <div className="grid-2">
          <button
            className="btn btn-secondary"
            disabled={store.isSyncing}
            onClick={store.generateDraftTeams}
          >
            <RefreshCw size={16} /> Refazer Sorteio
          </button>
          <button
            className="btn btn-primary"
            disabled={store.isSyncing || store.drawState.teams.length === 0}
            onClick={store.publishTeams}
          >
            <CheckCircle2 size={16} /> Publicar Times
          </button>
        </div>
      </div>

      {store.drawState.teams.map((team) => {
        const avg =
          team.memberKeys.length > 0
            ? team.memberKeys.reduce((acc, k) => acc + resolveMember(k).stars, 0) /
              team.memberKeys.length
            : 0;
        return (
          <div key={team.id} className="sport-card" style={{ padding: 14 }}>
            <div
              style={{
                display: 'flex',
                justifyContent: 'space-between',
                alignItems: 'center',
                marginBottom: 10,
              }}
            >
              <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                <h3 className="font-display" style={{ margin: 0, fontSize: 24 }}>
                  {team.name}
                </h3>
                <StarRatingBadge stars={avg} />
              </div>
              <button
                className="btn btn-ghost btn-sm"
                onClick={() => {
                  setRenamingTeam(team);
                  setNewTeamName(team.name);
                }}
              >
                <Edit3 size={14} /> Renomear
              </button>
            </div>

            <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
              {team.memberKeys.map((key) => {
                const m = resolveMember(key);
                return (
                  <div
                    key={key}
                    className="sport-card-elevated"
                    style={{
                      padding: '8px 10px',
                      display: 'flex',
                      alignItems: 'center',
                      gap: 10,
                    }}
                  >
                    <PlayerAvatar name={m.name} photoUrl={m.photoUrl} size={34} />
                    <div style={{ flex: 1 }}>
                      <span style={{ fontWeight: 700, fontSize: 14 }}>{m.name}</span>
                      {m.isGuest && (
                        <span className="badge badge-amber" style={{ marginLeft: 6 }}>
                          Convidado
                        </span>
                      )}
                    </div>
                    <StarRatingBadge stars={m.stars} />
                    <button
                      className="icon-btn"
                      style={{ width: 32, height: 32 }}
                      onClick={() => setMovingKey(key)}
                      aria-label="Mover jogador"
                    >
                      <ArrowLeftRight size={15} />
                    </button>
                  </div>
                );
              })}
            </div>
          </div>
        );
      })}

      {store.drawState.reserves.length > 0 && (
        <div className="sport-card" style={{ padding: 14 }}>
          <SectionHeader
            title={`Sobra / Reservas (${store.drawState.reserves.length})`}
            subtitle="Prioridade automática no próximo sorteio"
          />
          <div style={{ marginTop: 10, display: 'flex', flexDirection: 'column', gap: 8 }}>
            {store.drawState.reserves.map((key) => {
              const m = resolveMember(key);
              return (
                <div
                  key={key}
                  className="sport-card-elevated"
                  style={{ padding: '8px 10px', display: 'flex', alignItems: 'center', gap: 10 }}
                >
                  <PlayerAvatar name={m.name} photoUrl={m.photoUrl} size={34} />
                  <span style={{ flex: 1, fontWeight: 700, fontSize: 14 }}>{m.name}</span>
                  <StarRatingBadge stars={m.stars} />
                  <button
                    className="icon-btn"
                    style={{ width: 32, height: 32 }}
                    onClick={() => setMovingKey(key)}
                  >
                    <ArrowLeftRight size={15} />
                  </button>
                </div>
              );
            })}
          </div>
        </div>
      )}

      {/* Rename Modal */}
      {renamingTeam && (
        <div className="overlay" onClick={() => setRenamingTeam(null)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()}>
            <h3 className="font-display" style={{ margin: '0 0 12px', fontSize: 24 }}>
              RENOMEAR EQUIPE
            </h3>
            <input
              className="input"
              value={newTeamName}
              onChange={(e) => setNewTeamName(e.target.value)}
              style={{ marginBottom: 14 }}
            />
            <div className="grid-2">
              <button className="btn btn-outline" onClick={() => setRenamingTeam(null)}>
                Cancelar
              </button>
              <button
                className="btn btn-primary"
                onClick={async () => {
                  await store.renameDraftTeam(renamingTeam.id, newTeamName);
                  setRenamingTeam(null);
                }}
              >
                Salvar
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Move Member Modal */}
      {movingKey && (
        <div className="overlay" onClick={() => setMovingKey(null)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()}>
            <h3 className="font-display" style={{ margin: '0 0 10px', fontSize: 24 }}>
              MOVER {resolveMember(movingKey).name.toUpperCase()}
            </h3>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
              {store.drawState.teams.map((t) => (
                <button
                  key={t.id}
                  className="btn btn-secondary"
                  onClick={async () => {
                    await store.moveMember(movingKey, t.id);
                    setMovingKey(null);
                  }}
                >
                  Mover para {t.name} ({t.memberKeys.length} jog.)
                </button>
              ))}
              <button
                className="btn btn-outline"
                onClick={async () => {
                  await store.moveMember(movingKey, null);
                  setMovingKey(null);
                }}
              >
                Mover para Sobra / Reservas
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

/* ---------------- STAGE 4: MATCH DAY & SUMMARY (SHARED WITH MATCH SUMMARY SCREEN) ---------------- */
export const StageFourMatchDayAndSummary: React.FC<{
  store: SabadouStore;
  isDirector: boolean;
}> = ({ store, isDirector }) => {
  const [localTeams, setLocalTeams] = useState<MatchTeam[]>(store.teams);
  const [pGoals, setPGoals] = useState<Record<number, number>>(store.matchSummary.playerGoals);
  const [pAssists, setPAssists] = useState<Record<number, number>>(
    store.matchSummary.playerAssists
  );
  const [gGoals, setGGoals] = useState<Record<string, number>>(store.matchSummary.guestGoals);
  const [gAssists, setGAssists] = useState<Record<string, number>>(
    store.matchSummary.guestAssists
  );
  const [sharePayload, setSharePayload] = useState<ShareContentPayload | null>(null);
  const [showFinalizeConfirm, setShowFinalizeConfirm] = useState(false);

  useEffect(() => {
    setLocalTeams(store.teams);
    setPGoals(store.matchSummary.playerGoals);
    setPAssists(store.matchSummary.playerAssists);
    setGGoals(store.matchSummary.guestGoals);
    setGAssists(store.matchSummary.guestAssists);
  }, [store.teams, store.matchSummary]);

  const playersById = useMemo(
    () => new Map(store.players.map((p) => [p.id, p])),
    [store.players]
  );
  const guestsById = useMemo(
    () => new Map(store.allKnownGuests.map((g) => [g.id, g])),
    [store.allKnownGuests]
  );

  const finalized = store.matchSummary.finalized;
  const canEdit = isDirector && !finalized;

  const adjustTeam = (teamId: string, field: 'wins' | 'draws' | 'losses', delta: number) => {
    setLocalTeams((prev) =>
      prev.map((t) => (t.id === teamId ? { ...t, [field]: Math.max(0, t[field] + delta) } : t))
    );
  };

  const adjustStat = (memberKey: string, stat: 'goals' | 'assists', delta: number) => {
    if (memberKey.startsWith('P:')) {
      const id = Number(memberKey.slice(2));
      if (stat === 'goals') {
        setPGoals((prev) => ({ ...prev, [id]: Math.max(0, (prev[id] ?? 0) + delta) }));
      } else {
        setPAssists((prev) => ({ ...prev, [id]: Math.max(0, (prev[id] ?? 0) + delta) }));
      }
    } else if (memberKey.startsWith('G:')) {
      const id = memberKey.slice(2);
      if (stat === 'goals') {
        setGGoals((prev) => ({ ...prev, [id]: Math.max(0, (prev[id] ?? 0) + delta) }));
      } else {
        setGAssists((prev) => ({ ...prev, [id]: Math.max(0, (prev[id] ?? 0) + delta) }));
      }
    }
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
      <SectionHeader
        title={finalized ? 'Súmula Publicada' : 'Times Publicados • Dia de Jogo'}
        subtitle={store.matchSummary.roundLabel}
        trailing={
          <button
            className="btn btn-secondary btn-sm"
            onClick={() =>
              setSharePayload(
                ShareContentFactory.matchDayTeams(
                  store.matchSummary,
                  localTeams,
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

      {localTeams.map((team) => {
        const teamGoals = TeamDrawEngine.teamGoalsInRound(team, pGoals, gGoals);
        return (
          <div key={team.id} className="sport-card" style={{ padding: 14 }}>
            <div
              style={{
                display: 'flex',
                justifyContent: 'space-between',
                alignItems: 'center',
                marginBottom: 10,
                flexWrap: 'wrap',
                gap: 8,
              }}
            >
              <div>
                <h3 className="font-display" style={{ margin: 0, fontSize: 24 }}>
                  {team.name}
                </h3>
                <span style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
                  {teamGoals} gol(s) na rodada • {TeamDrawEngine.teamAproveitamentoPercent(team)}%
                  aprov.
                </span>
              </div>
              <div style={{ display: 'flex', gap: 6 }}>
                <span className="badge badge-green">{team.wins}V</span>
                <span className="badge badge-amber">{team.draws}E</span>
                <span className="badge badge-red">{team.losses}D</span>
              </div>
            </div>

            {canEdit && (
              <div className="grid-3" style={{ marginBottom: 12 }}>
                {(
                  [
                    ['wins', 'Vitórias', 'var(--positive-green)'],
                    ['draws', 'Empates', 'var(--draw-amber)'],
                    ['losses', 'Derrotas', 'var(--accent-red)'],
                  ] as const
                ).map(([field, label, color]) => (
                  <div
                    key={field}
                    className="sport-card-elevated"
                    style={{ padding: 8, textAlign: 'center' }}
                  >
                    <div style={{ fontSize: 11, fontWeight: 700, color }}>{label}</div>
                    <div
                      style={{
                        display: 'flex',
                        alignItems: 'center',
                        justifyContent: 'center',
                        gap: 8,
                        marginTop: 4,
                      }}
                    >
                      <button
                        className="icon-btn"
                        style={{ width: 28, height: 28, background: 'var(--card-bg)' }}
                        onClick={() => adjustTeam(team.id, field, -1)}
                      >
                        <Minus size={13} />
                      </button>
                      <span className="font-display" style={{ fontSize: 20, fontWeight: 700 }}>
                        {team[field]}
                      </span>
                      <button
                        className="icon-btn"
                        style={{ width: 28, height: 28, background: color, color: '#FFFFFF' }}
                        onClick={() => adjustTeam(team.id, field, 1)}
                      >
                        <Plus size={13} />
                      </button>
                    </div>
                  </div>
                ))}
              </div>
            )}

            {/* Members + individual round goals/assists */}
            <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
              {team.memberKeys.map((key) => {
                const isGuest = key.startsWith('G:');
                const p = !isGuest ? playersById.get(Number(key.slice(2))) : undefined;
                const g = isGuest ? guestsById.get(key.slice(2)) : undefined;
                const name = p?.name ?? g?.name ?? 'Atleta';
                const goalsVal = isGuest ? gGoals[key.slice(2)] ?? 0 : pGoals[Number(key.slice(2))] ?? 0;
                const assistsVal = isGuest
                  ? gAssists[key.slice(2)] ?? 0
                  : pAssists[Number(key.slice(2))] ?? 0;
                return (
                  <div
                    key={key}
                    className="sport-card-elevated"
                    style={{
                      padding: '8px 10px',
                      display: 'flex',
                      alignItems: 'center',
                      gap: 10,
                      flexWrap: 'wrap',
                    }}
                  >
                    <PlayerAvatar name={name} photoUrl={p?.photoUrl} size={34} />
                    <div style={{ flex: 1, minWidth: 110 }}>
                      <div style={{ fontWeight: 700, fontSize: 13.5 }}>
                        {name}
                        {isGuest && (
                          <span className="badge badge-amber" style={{ marginLeft: 6 }}>
                            Convidado
                          </span>
                        )}
                      </div>
                    </div>

                    {canEdit ? (
                      <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
                        <MiniStepper
                          label="G"
                          value={goalsVal}
                          onChange={(d) => adjustStat(key, 'goals', d)}
                        />
                        <MiniStepper
                          label="A"
                          value={assistsVal}
                          onChange={(d) => adjustStat(key, 'assists', d)}
                        />
                      </div>
                    ) : (
                      <div style={{ display: 'flex', gap: 6 }}>
                        {goalsVal > 0 && <span className="badge badge-gold">⚽ {goalsVal}</span>}
                        {assistsVal > 0 && <span className="badge badge-green">🎯 {assistsVal}</span>}
                      </div>
                    )}
                  </div>
                );
              })}
            </div>
          </div>
        );
      })}

      {/* Director Actions */}
      {isDirector && (
        <div className="sport-card" style={{ padding: 14, display: 'flex', flexDirection: 'column', gap: 10 }}>
          {!finalized ? (
            <>
              <button
                className="btn btn-secondary"
                disabled={store.isSyncing}
                onClick={() =>
                  store.saveSummaryDraft(localTeams, pGoals, pAssists, gGoals, gAssists)
                }
              >
                <Save size={16} /> Salvar Rascunho da Súmula
              </button>
              <button
                className="btn btn-primary"
                disabled={store.isSyncing}
                onClick={() => setShowFinalizeConfirm(true)}
              >
                <CheckCircle2 size={16} /> Finalizar Súmula e Atualizar Rankings
              </button>
            </>
          ) : (
            <button
              className="btn btn-primary"
              disabled={store.isSyncing}
              onClick={store.resetWeeklyCycle}
            >
              <Users size={16} /> Iniciar Nova Semana (Zerar Enquete)
            </button>
          )}
        </div>
      )}

      {showFinalizeConfirm && (
        <div className="overlay" onClick={() => setShowFinalizeConfirm(false)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()}>
            <h3 className="font-display" style={{ margin: '0 0 8px', fontSize: 26 }}>
              PUBLICAR SÚMULA OFICIAL?
            </h3>
            <p style={{ margin: '0 0 18px', fontSize: 14, color: 'var(--text-secondary)' }}>
              Os gols, assistências e vitórias/empates/derrotas serão somados ao ranking geral dos
              mensalistas (convidados não entram no ranking geral, mas podem vencer os destaques da
              semana).
            </p>
            <div className="grid-2">
              <button className="btn btn-outline" onClick={() => setShowFinalizeConfirm(false)}>
                Cancelar
              </button>
              <button
                className="btn btn-primary"
                onClick={async () => {
                  setShowFinalizeConfirm(false);
                  await store.finalizeSummary(localTeams, pGoals, pAssists, gGoals, gAssists);
                }}
              >
                Confirmar e Publicar
              </button>
            </div>
          </div>
        </div>
      )}

      <SharePreviewModal
        payload={sharePayload}
        onClose={() => setSharePayload(null)}
        onNotify={store.showToast}
      />
    </div>
  );
};

const MiniStepper: React.FC<{
  label: string;
  value: number;
  onChange: (delta: number) => void;
}> = ({ label, value, onChange }) => (
  <div style={{ display: 'flex', alignItems: 'center', gap: 4 }}>
    <span style={{ fontSize: 11, fontWeight: 800, color: 'var(--text-secondary)' }}>{label}</span>
    <button
      className="icon-btn"
      style={{ width: 26, height: 26, background: 'var(--card-bg)' }}
      onClick={() => onChange(-1)}
    >
      <Minus size={12} />
    </button>
    <span style={{ minWidth: 16, textAlign: 'center', fontWeight: 800, fontSize: 13.5 }}>
      {value}
    </span>
    <button
      className="icon-btn"
      style={{ width: 26, height: 26, background: 'var(--accent-red)', color: '#FFFFFF' }}
      onClick={() => onChange(1)}
    >
      <Plus size={12} />
    </button>
  </div>
);
