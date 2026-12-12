import React, { useEffect, useMemo, useState } from 'react';
import {
  AlertTriangle,
  ArrowLeft,
  Check,
  CheckCircle2,
  Dice5,
  Edit3,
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
import type { SabadouStore } from '../state/useSabadouStore';
import type { GuestParticipant, MatchTeam } from '../types/models';

interface DrawAndMatchScreenProps {
  store: SabadouStore;
  onShare: (payload: ShareContentPayload) => void;
}

export const DrawAndMatchScreen: React.FC<DrawAndMatchScreenProps> = ({ store, onShare }) => {
  const isDirector = store.session.role === 'DIRECTOR';
  const stage = store.drawState.stage;

  const [pollQuestion, setPollQuestion] = useState(store.drawState.pollQuestion);
  const [yesText, setYesText] = useState(store.drawState.yesButtonText);
  const [noText, setNoText] = useState(store.drawState.noButtonText);

  const [guestName, setGuestName] = useState('');
  const [guestStars, setGuestStars] = useState(3.0);

  const [showIncompleteModal, setShowIncompleteModal] = useState(false);
  const [showQuickGuestsModal, setShowQuickGuestsModal] = useState(false);
  const [quickGuests, setQuickGuests] = useState<Array<{ name: string; stars: number }>>([]);

  const [renamingTeam, setRenamingTeam] = useState<MatchTeam | null>(null);
  const [renameValue, setRenameValue] = useState('');
  const [movingKey, setMovingKey] = useState<string | null>(null);

  const playersById = useMemo(
    () => new Map(store.players.map((p) => [p.id, p])),
    [store.players]
  );

  const guestsById = useMemo(
    () => new Map(store.allKnownGuests.map((g) => [g.id, g])),
    [store.allKnownGuests]
  );

  const confirmedPlayers = useMemo(
    () => store.players.filter((p) => store.drawState.votes[p.id] === true),
    [store.players, store.drawState.votes]
  );

  const declinedPlayers = useMemo(
    () => store.players.filter((p) => store.drawState.votes[p.id] === false),
    [store.players, store.drawState.votes]
  );

  const totalConfirmed = confirmedPlayers.length + store.drawState.guests.length;
  const completion = useMemo(
    () => TeamDrawEngine.analyzeTeamCompletion(totalConfirmed),
    [totalConfirmed]
  );

  const stageStep =
    stage === 'AWAITING_RELEASE'
      ? 1
      : stage === 'POLL_OPEN'
        ? 2
        : stage === 'DRAFT_TEAMS'
          ? 3
          : 4;

  const handleDrawClick = () => {
    if (totalConfirmed === 0) {
      store.showToast('Nenhum jogador confirmado ainda.');
      return;
    }
    if (!completion.isExactMultiple) {
      setShowIncompleteModal(true);
    } else {
      store.generateDraftTeams();
    }
  };

  const openQuickGuestsFlow = () => {
    const missing = completion.missingForNextTeam || 1;
    const baseIdx = store.drawState.guests.length + 1;
    setQuickGuests(
      Array.from({ length: missing }, (_, i) => ({
        name: `Convidado ${baseIdx + i}`,
        stars: 3.0,
      }))
    );
    setShowIncompleteModal(false);
    setShowQuickGuestsModal(true);
  };

  const resolveMemberInfo = (key: string): { name: string; stars: number; photoUrl: string | null; isGuest: boolean } => {
    if (key.startsWith('P:')) {
      const p = playersById.get(Number(key.slice(2)));
      return { name: p?.name ?? 'Atleta', stars: p?.stars ?? 3, photoUrl: p?.photoUrl ?? null, isGuest: false };
    }
    const g = guestsById.get(key.slice(2));
    return { name: g?.name ?? 'Convidado', stars: g?.stars ?? 3, photoUrl: null, isGuest: true };
  };

  const spread = useMemo(
    () => TeamDrawEngine.maxTeamAverageSpread(store.drawState.teams, playersById, guestsById),
    [store.drawState.teams, playersById, guestsById]
  );

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <SectionHeader
        title="SORTEIO & PELADA"
        subtitle={`Etapa ${stageStep} de 4 • ${
          stage === 'AWAITING_RELEASE'
            ? 'Aguardando enquete'
            : stage === 'POLL_OPEN'
              ? 'Enquete aberta'
              : stage === 'DRAFT_TEAMS'
                ? 'Rascunho dos times'
                : 'Times publicados'
        }`}
      />

      {/* 4-Step Progress Bar */}
      <div className="sport-card" style={{ padding: 12 }}>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(4, 1fr)', gap: 6 }}>
          {['1. Liberar', '2. Enquete', '3. Rascunho', '4. Jogo'].map((label, idx) => {
            const active = stageStep === idx + 1;
            const done = stageStep > idx + 1;
            return (
              <div
                key={label}
                style={{
                  textAlign: 'center',
                  padding: '8px 4px',
                  borderRadius: 10,
                  fontSize: 12,
                  fontWeight: 700,
                  background: active
                    ? 'var(--accent-red)'
                    : done
                      ? 'rgba(34,197,94,0.2)'
                      : 'var(--card-elevated)',
                  color: active ? '#FFF' : done ? 'var(--positive-green)' : 'var(--text-secondary)',
                }}
              >
                {label}
              </div>
            );
          })}
        </div>
      </div>

      {/* STAGE 1: AWAITING RELEASE */}
      {stage === 'AWAITING_RELEASE' && (
        <div className="sport-card" style={{ padding: 18 }}>
          {isDirector ? (
            <form
              onSubmit={(e) => {
                e.preventDefault();
                store.releasePoll(pollQuestion, yesText, noText);
              }}
              style={{ display: 'flex', flexDirection: 'column', gap: 14 }}
            >
              <h3 className="font-display" style={{ margin: 0, fontSize: 26 }}>
                LIBERAR ENQUETE DA SEMANA
              </h3>
              <div>
                <label className="field-label">Pergunta da Enquete</label>
                <input
                  className="input"
                  value={pollQuestion}
                  onChange={(e) => setPollQuestion(e.target.value)}
                />
              </div>
              <div className="grid-2">
                <div>
                  <label className="field-label">Botão Confirmar</label>
                  <input className="input" value={yesText} onChange={(e) => setYesText(e.target.value)} />
                </div>
                <div>
                  <label className="field-label">Botão Ausência</label>
                  <input className="input" value={noText} onChange={(e) => setNoText(e.target.value)} />
                </div>
              </div>
              <button type="submit" className="btn btn-primary" disabled={store.isSyncing}>
                <Send size={17} /> {store.isSyncing ? 'Liberando...' : 'Abrir Enquete para Jogadores'}
              </button>
            </form>
          ) : (
            <div style={{ textAlign: 'center', padding: '16px 8px' }}>
              <Dice5 size={42} color="var(--text-secondary)" />
              <h3 className="font-display" style={{ margin: '10px 0 6px', fontSize: 24 }}>
                AGUARDANDO A ENQUETE DA SEMANA
              </h3>
              <p style={{ margin: 0, color: 'var(--text-secondary)', fontSize: 13.5 }}>
                Assim que a Diretoria abrir a lista da pelada, você receberá o aviso na tela inicial para confirmar presença.
              </p>
            </div>
          )}
        </div>
      )}

      {/* STAGE 2: POLL OPEN */}
      {stage === 'POLL_OPEN' && (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
          <div className="sport-card" style={{ padding: 18 }}>
            <span className="badge badge-green">ENQUETE ABERTA</span>
            <h3 className="font-display" style={{ margin: '8px 0 6px', fontSize: 28 }}>
              {store.drawState.pollQuestion}
            </h3>
            <p style={{ margin: '0 0 14px', fontSize: 13.5, color: 'var(--text-secondary)' }}>
              Confirmados: <strong>{totalConfirmed}</strong> ({confirmedPlayers.length} mensalistas +{' '}
              {store.drawState.guests.length} convidados) • Não vão: <strong>{declinedPlayers.length}</strong>
            </p>

            {!isDirector && store.loggedInPlayer && (
              <div className="grid-2">
                <button
                  className={`btn ${
                    store.drawState.votes[store.loggedInPlayer.id] === true ? 'btn-green' : 'btn-secondary'
                  }`}
                  disabled={store.isSyncing}
                  onClick={() => store.castVote(store.loggedInPlayer!.id, true)}
                >
                  <Check size={18} /> {store.drawState.yesButtonText}
                </button>
                <button
                  className={`btn ${
                    store.drawState.votes[store.loggedInPlayer.id] === false ? 'btn-primary' : 'btn-secondary'
                  }`}
                  disabled={store.isSyncing}
                  onClick={() => store.castVote(store.loggedInPlayer!.id, false)}
                >
                  <X size={18} /> {store.drawState.noButtonText}
                </button>
              </div>
            )}

            {isDirector && (
              <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                <div className="sport-card-elevated" style={{ padding: 12, fontSize: 13 }}>
                  {completion.isExactMultiple ? (
                    <span style={{ color: 'var(--positive-green)', fontWeight: 700 }}>
                      ✓ Número exato! {totalConfirmed} confirmados formam {completion.completeTeams} times completos de 5 jogadores.
                    </span>
                  ) : (
                    <span style={{ color: 'var(--draw-amber)', fontWeight: 700 }}>
                      ⚠️ {totalConfirmed} confirmados: faltam {completion.missingForNextTeam} jogador(es) para completar{' '}
                      {completion.nextTeamCount} time(s) de 5.
                    </span>
                  )}
                </div>
                <button
                  className="btn btn-primary"
                  style={{ width: '100%' }}
                  disabled={store.isSyncing || totalConfirmed === 0}
                  onClick={handleDrawClick}
                >
                  <Shuffle size={18} /> Sortear Times Equilibrados
                </button>
              </div>
            )}
          </div>

          {/* Director Guest Management */}
          {isDirector && (
            <div className="sport-card" style={{ padding: 16 }}>
              <h4 className="font-display" style={{ margin: '0 0 10px', fontSize: 21 }}>
                ADICIONAR CONVIDADO AVULSO
              </h4>
              <p style={{ margin: '0 0 12px', fontSize: 12.5, color: 'var(--text-secondary)' }}>
                Convidados entram no sorteio e podem vencer destaques do dia, mas seus dados não entram no ranking geral.
              </p>
              <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                <input
                  className="input"
                  placeholder="Nome do convidado (ex: Lucas Primo)"
                  value={guestName}
                  onChange={(e) => setGuestName(e.target.value)}
                />
                <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 10 }}>
                  <span style={{ fontSize: 13, fontWeight: 700 }}>Nível: ★ {guestStars.toFixed(1)}</span>
                  <input
                    type="range"
                    min={1}
                    max={5}
                    step={0.5}
                    value={guestStars}
                    onChange={(e) => setGuestStars(Number(e.target.value))}
                    style={{ flex: 1, accentColor: 'var(--accent-red)' }}
                  />
                  <button
                    className="btn btn-secondary btn-sm"
                    disabled={store.isSyncing}
                    onClick={async () => {
                      await store.addGuest(guestName, guestStars);
                      setGuestName('');
                      setGuestStars(3.0);
                    }}
                  >
                    <UserPlus size={15} /> Adicionar
                  </button>
                </div>
              </div>

              {store.drawState.guests.length > 0 && (
                <div style={{ marginTop: 12, display: 'flex', flexDirection: 'column', gap: 6 }}>
                  {store.drawState.guests.map((g) => (
                    <div
                      key={g.id}
                      className="sport-card-elevated"
                      style={{
                        padding: '8px 12px',
                        display: 'flex',
                        alignItems: 'center',
                        justifyContent: 'space-between',
                      }}
                    >
                      <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                        <strong>{g.name}</strong>
                        <span className="badge badge-amber">Convidado</span>
                        <StarRatingBadge stars={g.stars} />
                      </div>
                      <button
                        className="icon-btn"
                        style={{ width: 32, height: 32 }}
                        onClick={() => store.removeGuest(g.id)}
                      >
                        <Trash2 size={15} color="#FF6B77" />
                      </button>
                    </div>
                  ))}
                </div>
              )}
            </div>
          )}

          {/* Confirmed & Vote Override List */}
          <div className="sport-card" style={{ padding: 16 }}>
            <h4 className="font-display" style={{ margin: '0 0 10px', fontSize: 21 }}>
              LISTA DE PRESENÇA ({store.players.length} MENSALISTAS)
            </h4>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
              {store.players.map((p) => {
                const vote = store.drawState.votes[p.id];
                return (
                  <div
                    key={p.id}
                    className="sport-card-elevated"
                    style={{
                      padding: '8px 10px',
                      display: 'flex',
                      alignItems: 'center',
                      justifyContent: 'space-between',
                      gap: 10,
                    }}
                  >
                    <div style={{ display: 'flex', alignItems: 'center', gap: 10, minWidth: 0 }}>
                      <PlayerAvatar name={p.name} photoUrl={p.photoUrl} size={34} />
                      <div style={{ minWidth: 0 }}>
                        <div style={{ fontWeight: 700, fontSize: 13.5 }}>{p.name}</div>
                        <StarRatingBadge stars={p.stars} />
                      </div>
                    </div>

                    {isDirector ? (
                      <div style={{ display: 'flex', gap: 6 }}>
                        <button
                          className={`btn btn-sm ${vote === true ? 'btn-green' : 'btn-outline'}`}
                          style={{ minHeight: 32, padding: '4px 10px' }}
                          onClick={() => store.castVote(p.id, true)}
                        >
                          Sim
                        </button>
                        <button
                          className={`btn btn-sm ${vote === false ? 'btn-primary' : 'btn-outline'}`}
                          style={{ minHeight: 32, padding: '4px 10px' }}
                          onClick={() => store.castVote(p.id, false)}
                        >
                          Não
                        </button>
                      </div>
                    ) : (
                      <span
                        className={`badge ${
                          vote === true ? 'badge-green' : vote === false ? 'badge-red' : 'badge-amber'
                        }`}
                      >
                        {vote === true ? 'Confirmado' : vote === false ? 'Não vai' : 'Pendente'}
                      </span>
                    )}
                  </div>
                );
              })}
            </div>
          </div>
        </div>
      )}

      {/* STAGE 3: DRAFT TEAMS */}
      {stage === 'DRAFT_TEAMS' && (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
          {!isDirector ? (
            <div className="sport-card" style={{ padding: 22, textAlign: 'center' }}>
              <Shuffle size={40} color="var(--star-gold)" />
              <h3 className="font-display" style={{ margin: '10px 0 6px', fontSize: 26 }}>
                DIRETORIA DEFININDO OS TIMES
              </h3>
              <p style={{ margin: 0, color: 'var(--text-secondary)', fontSize: 13.5 }}>
                A enquete foi encerrada e os times equilibrados estão sendo revisados pela Diretoria. Em instantes serão publicados!
              </p>
            </div>
          ) : (
            <>
              <div className="sport-card" style={{ padding: 14, display: 'flex', flexDirection: 'column', gap: 10 }}>
                <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexWrap: 'wrap', gap: 8 }}>
                  <div>
                    <div style={{ fontWeight: 700, fontSize: 14 }}>
                      Equilíbrio Técnico (Diferença Máx. entre Médias)
                    </div>
                    <div style={{ fontSize: 12.5, color: 'var(--positive-green)', fontWeight: 700 }}>
                      Spread: {spread.toFixed(2)} ★ • {store.drawState.teams.length} times de 5 atletas
                    </div>
                  </div>
                  <div style={{ display: 'flex', gap: 8 }}>
                    <button className="btn btn-secondary btn-sm" onClick={store.backToPoll} disabled={store.isSyncing}>
                      <ArrowLeft size={15} /> Voltar à Enquete
                    </button>
                    <button className="btn btn-secondary btn-sm" onClick={store.generateDraftTeams} disabled={store.isSyncing}>
                      <RefreshCw size={15} /> Re-sortear
                    </button>
                  </div>
                </div>
                <button
                  className="btn btn-green"
                  style={{ width: '100%' }}
                  disabled={store.isSyncing || store.drawState.teams.length === 0}
                  onClick={store.publishTeams}
                >
                  <CheckCircle2 size={18} /> Publicar Times para Toda a Pelada
                </button>
              </div>

              {store.drawState.teams.map((team) => {
                const avg =
                  team.memberKeys.length > 0
                    ? team.memberKeys.reduce((acc, k) => acc + resolveMemberInfo(k).stars, 0) /
                      team.memberKeys.length
                    : 0;
                return (
                  <div key={team.id} className="sport-card" style={{ padding: 14 }}>
                    <div
                      style={{
                        display: 'flex',
                        alignItems: 'center',
                        justifyContent: 'space-between',
                        marginBottom: 10,
                      }}
                    >
                      <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                        <h4 className="font-display" style={{ margin: 0, fontSize: 23 }}>
                          {team.name}
                        </h4>
                        <span className="badge badge-gold">Média ★ {avg.toFixed(2)}</span>
                      </div>
                      <button
                        className="btn btn-ghost btn-sm"
                        onClick={() => {
                          setRenamingTeam(team);
                          setRenameValue(team.name);
                        }}
                      >
                        <Edit3 size={14} /> Renomear
                      </button>
                    </div>

                    <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
                      {team.memberKeys.map((key) => {
                        const info = resolveMemberInfo(key);
                        return (
                          <div
                            key={key}
                            className="sport-card-elevated"
                            style={{
                              padding: '8px 10px',
                              display: 'flex',
                              alignItems: 'center',
                              justifyContent: 'space-between',
                              gap: 8,
                            }}
                          >
                            <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                              <PlayerAvatar name={info.name} photoUrl={info.photoUrl} size={32} />
                              <span style={{ fontWeight: 700, fontSize: 13.5 }}>{info.name}</span>
                              {info.isGuest && <span className="badge badge-amber">Convidado</span>}
                              <StarRatingBadge stars={info.stars} />
                            </div>
                            <button
                              className="btn btn-outline btn-sm"
                              style={{ minHeight: 30, padding: '2px 10px' }}
                              onClick={() => setMovingKey(key)}
                            >
                              Mover
                            </button>
                          </div>
                        );
                      })}
                    </div>
                  </div>
                );
              })}

              {store.drawState.reserves.length > 0 && (
                <div className="sport-card" style={{ padding: 14, borderColor: 'rgba(245,158,11,0.45)' }}>
                  <h4 className="font-display" style={{ margin: '0 0 10px', fontSize: 21, color: 'var(--draw-amber)' }}>
                    RESERVAS / SOBRA ({store.drawState.reserves.length})
                  </h4>
                  <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
                    {store.drawState.reserves.map((key) => {
                      const info = resolveMemberInfo(key);
                      return (
                        <div
                          key={key}
                          className="sport-card-elevated"
                          style={{
                            padding: '8px 10px',
                            display: 'flex',
                            alignItems: 'center',
                            justifyContent: 'space-between',
                          }}
                        >
                          <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                            <PlayerAvatar name={info.name} photoUrl={info.photoUrl} size={32} />
                            <span style={{ fontWeight: 700, fontSize: 13.5 }}>{info.name}</span>
                            {info.isGuest && <span className="badge badge-amber">Convidado</span>}
                            <StarRatingBadge stars={info.stars} />
                          </div>
                          <button
                            className="btn btn-outline btn-sm"
                            style={{ minHeight: 30, padding: '2px 10px' }}
                            onClick={() => setMovingKey(key)}
                          >
                            Mover
                          </button>
                        </div>
                      );
                    })}
                  </div>
                </div>
              )}
            </>
          )}
        </div>
      )}

      {/* STAGE 4: MATCH DAY PUBLISHED */}
      {stage === 'MATCH_DAY_PUBLISHED' && (
        <StageFourMatchDayAndSummary store={store} onShare={onShare} mode="DRAW" />
      )}

      {/* Modal: Incomplete Team Warning */}
      {showIncompleteModal && (
        <div className="overlay" onClick={() => setShowIncompleteModal(false)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 10 }}>
              <AlertTriangle size={24} color="var(--draw-amber)" />
              <h3 className="font-display" style={{ margin: 0, fontSize: 26 }}>
                TIMES INCOMPLETOS ({totalConfirmed} CONFIRMADOS)
              </h3>
            </div>
            <p style={{ margin: '0 0 14px', fontSize: 14, color: 'var(--text-secondary)', lineHeight: 1.5 }}>
              Cada time tem <strong>5 jogadores</strong>. Com <strong>{totalConfirmed}</strong> atletas confirmados,{' '}
              <strong>
                faltam {completion.missingForNextTeam} jogador(es) para completar {completion.nextTeamCount} time(s)
              </strong>
              .
              {completion.canDrawWithoutGuests
                ? ` Se sortear agora, serão formados ${completion.completeTeams} time(s) e ${completion.remainder} atleta(s) ficarão de sobra/reserva.`
                : ' Adicione convidados para formar pelo menos 1 time completo.'}
            </p>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              <button className="btn btn-primary" onClick={openQuickGuestsFlow}>
                <UserPlus size={17} /> Adicionar {completion.missingForNextTeam} Convidado(s) e Sortear
              </button>
              {completion.canDrawWithoutGuests && (
                <button
                  className="btn btn-secondary"
                  onClick={() => {
                    setShowIncompleteModal(false);
                    store.generateDraftTeams();
                  }}
                >
                  <Shuffle size={17} /> Sortear Assim Mesmo ({completion.remainder} na Sobra)
                </button>
              )}
              <button className="btn btn-ghost" onClick={() => setShowIncompleteModal(false)}>
                Cancelar
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Modal: Quick Multi-Guest Customizer */}
      {showQuickGuestsModal && (
        <div className="overlay" onClick={() => setShowQuickGuestsModal(false)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()}>
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 12 }}>
              <h3 className="font-display" style={{ margin: 0, fontSize: 25 }}>
                PERSONALIZAR CONVIDADOS ({quickGuests.length})
              </h3>
              <button className="icon-btn" onClick={() => setShowQuickGuestsModal(false)}>
                <X size={20} />
              </button>
            </div>
            <p style={{ margin: '0 0 12px', fontSize: 12.5, color: 'var(--text-secondary)' }}>
              Defina o nome e as estrelas de cada convidado. Eles serão sorteados junto com o elenco, mas não entram nos rankings gerais.
            </p>

            <div style={{ display: 'flex', flexDirection: 'column', gap: 10, marginBottom: 16 }}>
              {quickGuests.map((g, idx) => (
                <div key={idx} className="sport-card-elevated" style={{ padding: 12, display: 'flex', flexDirection: 'column', gap: 8 }}>
                  <input
                    className="input"
                    value={g.name}
                    placeholder={`Convidado ${idx + 1}`}
                    onChange={(e) =>
                      setQuickGuests((prev) =>
                        prev.map((item, i) => (i === idx ? { ...item, name: e.target.value } : item))
                      )
                    }
                  />
                  <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                    <span style={{ fontSize: 12.5, fontWeight: 700, minWidth: 74 }}>
                      Nível: ★ {g.stars.toFixed(1)}
                    </span>
                    <input
                      type="range"
                      min={1}
                      max={5}
                      step={0.5}
                      value={g.stars}
                      onChange={(e) =>
                        setQuickGuests((prev) =>
                          prev.map((item, i) => (i === idx ? { ...item, stars: Number(e.target.value) } : item))
                        )
                      }
                      style={{ flex: 1, accentColor: 'var(--accent-red)' }}
                    />
                  </div>
                </div>
              ))}
            </div>

            <div style={{ display: 'flex', gap: 10 }}>
              <button className="btn btn-secondary" style={{ flex: 1 }} onClick={() => setShowQuickGuestsModal(false)}>
                Cancelar
              </button>
              <button
                className="btn btn-primary"
                style={{ flex: 1 }}
                disabled={store.isSyncing}
                onClick={async () => {
                  setShowQuickGuestsModal(false);
                  await store.addGuestsAndGenerateDraftTeams(quickGuests);
                }}
              >
                <Shuffle size={16} /> Confirmar e Sortear
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Rename Team Modal */}
      {renamingTeam && (
        <div className="overlay" onClick={() => setRenamingTeam(null)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()}>
            <h3 className="font-display" style={{ margin: '0 0 12px', fontSize: 24 }}>
              RENOMEAR EQUIPE
            </h3>
            <input
              className="input"
              autoFocus
              value={renameValue}
              onChange={(e) => setRenameValue(e.target.value)}
              style={{ marginBottom: 14 }}
            />
            <div style={{ display: 'flex', gap: 10 }}>
              <button className="btn btn-secondary" style={{ flex: 1 }} onClick={() => setRenamingTeam(null)}>
                Cancelar
              </button>
              <button
                className="btn btn-primary"
                style={{ flex: 1 }}
                onClick={async () => {
                  await store.renameDraftTeam(renamingTeam.id, renameValue);
                  setRenamingTeam(null);
                }}
              >
                Salvar Nome
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Move Member Modal */}
      {movingKey && (
        <div className="overlay" onClick={() => setMovingKey(null)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()}>
            <h3 className="font-display" style={{ margin: '0 0 8px', fontSize: 24 }}>
              MOVER {resolveMemberInfo(movingKey).name.toUpperCase()}
            </h3>
            <p style={{ margin: '0 0 12px', fontSize: 13, color: 'var(--text-secondary)' }}>
              Escolha o time de destino ou envie para a reserva:
            </p>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
              {store.drawState.teams.map((t) => (
                <button
                  key={t.id}
                  className="btn btn-secondary"
                  style={{ width: '100%', justifyContent: 'space-between' }}
                  onClick={async () => {
                    await store.moveMember(movingKey, t.id);
                    setMovingKey(null);
                  }}
                >
                  <span>{t.name}</span>
                  <span style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
                    {t.memberKeys.length} jogadores
                  </span>
                </button>
              ))}
              <button
                className="btn btn-outline"
                onClick={async () => {
                  await store.moveMember(movingKey, null);
                  setMovingKey(null);
                }}
              >
                Enviar para Reservas / Sobra
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

/**
 * Shared Stage 4 component used in both DrawAndMatchScreen and MatchSummaryScreen.
 */
export const StageFourMatchDayAndSummary: React.FC<{
  store: SabadouStore;
  onShare: (payload: ShareContentPayload) => void;
  mode: 'DRAW' | 'SUMMARY';
}> = ({ store, onShare, mode }) => {
  const isDirector = store.session.role === 'DIRECTOR';
  const isFinalized = store.matchSummary.finalized;
  const canEdit = isDirector && !isFinalized;

  const [teamsDraft, setTeamsDraft] = useState<MatchTeam[]>(store.teams);
  const [playerGoals, setPlayerGoals] = useState<Record<number, number>>(store.matchSummary.playerGoals);
  const [playerAssists, setPlayerAssists] = useState<Record<number, number>>(store.matchSummary.playerAssists);
  const [guestGoals, setGuestGoals] = useState<Record<string, number>>(store.matchSummary.guestGoals);
  const [guestAssists, setGuestAssists] = useState<Record<string, number>>(store.matchSummary.guestAssists);
  const [confirmFinalize, setConfirmFinalize] = useState(false);

  useEffect(() => {
    setTeamsDraft(store.teams);
    setPlayerGoals(store.matchSummary.playerGoals);
    setPlayerAssists(store.matchSummary.playerAssists);
    setGuestGoals(store.matchSummary.guestGoals);
    setGuestAssists(store.matchSummary.guestAssists);
  }, [store.teams, store.matchSummary]);

  const playersById = useMemo(
    () => new Map(store.players.map((p) => [p.id, p])),
    [store.players]
  );
  const guestsById = useMemo(
    () => new Map<string, GuestParticipant>(store.allKnownGuests.map((g) => [g.id, g])),
    [store.allKnownGuests]
  );

  const adjustTeamRecord = (teamId: string, field: 'wins' | 'draws' | 'losses', delta: number) => {
    setTeamsDraft((prev) =>
      prev.map((t) => (t.id === teamId ? { ...t, [field]: Math.max(0, t[field] + delta) } : t))
    );
  };

  const adjustMemberStat = (key: string, stat: 'goals' | 'assists', delta: number) => {
    if (key.startsWith('P:')) {
      const id = Number(key.slice(2));
      if (stat === 'goals') {
        setPlayerGoals((prev) => ({ ...prev, [id]: Math.max(0, (prev[id] ?? 0) + delta) }));
      } else {
        setPlayerAssists((prev) => ({ ...prev, [id]: Math.max(0, (prev[id] ?? 0) + delta) }));
      }
    } else if (key.startsWith('G:')) {
      const id = key.slice(2);
      if (stat === 'goals') {
        setGuestGoals((prev) => ({ ...prev, [id]: Math.max(0, (prev[id] ?? 0) + delta) }));
      } else {
        setGuestAssists((prev) => ({ ...prev, [id]: Math.max(0, (prev[id] ?? 0) + delta) }));
      }
    }
  };

  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
      <div
        className="sport-card"
        style={{
          padding: 14,
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          gap: 10,
          flexWrap: 'wrap',
        }}
      >
        <div>
          <span className={`badge ${isFinalized ? 'badge-green' : 'badge-gold'}`}>
            {isFinalized ? 'SÚMULA PUBLICADA' : 'DIA DE JOGO • EM ANDAMENTO'}
          </span>
          <h3 className="font-display" style={{ margin: '6px 0 0', fontSize: 24 }}>
            {store.matchSummary.roundLabel}
          </h3>
        </div>
        <button
          className="btn btn-primary btn-sm"
          onClick={() =>
            onShare(
              ShareContentFactory.matchDayTeams(
                store.matchSummary,
                teamsDraft,
                store.players,
                store.clubConfig,
                store.allKnownGuests
              )
            )
          }
        >
          <Share2 size={15} /> Compartilhar Times
        </button>
      </div>

      {teamsDraft.map((team) => {
        const teamGoals = TeamDrawEngine.teamGoalsInRound(team, playerGoals, guestGoals);
        const aprov = TeamDrawEngine.teamAproveitamentoPercent(team);
        return (
          <div key={team.id} className="sport-card" style={{ padding: 14 }}>
            <div
              style={{
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'space-between',
                gap: 8,
                flexWrap: 'wrap',
                marginBottom: 10,
              }}
            >
              <div>
                <h4 className="font-display" style={{ margin: 0, fontSize: 24 }}>
                  {team.name}
                </h4>
                <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
                  {team.wins}V • {team.draws}E • {team.losses}D • {teamGoals} gols • {aprov}% aprov.
                </div>
              </div>
              {canEdit && (
                <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                  <CounterPill
                    label="V"
                    value={team.wins}
                    color="var(--positive-green)"
                    onDec={() => adjustTeamRecord(team.id, 'wins', -1)}
                    onInc={() => adjustTeamRecord(team.id, 'wins', 1)}
                  />
                  <CounterPill
                    label="E"
                    value={team.draws}
                    color="var(--draw-amber)"
                    onDec={() => adjustTeamRecord(team.id, 'draws', -1)}
                    onInc={() => adjustTeamRecord(team.id, 'draws', 1)}
                  />
                  <CounterPill
                    label="D"
                    value={team.losses}
                    color="#FF6B77"
                    onDec={() => adjustTeamRecord(team.id, 'losses', -1)}
                    onInc={() => adjustTeamRecord(team.id, 'losses', 1)}
                  />
                </div>
              )}
            </div>

            <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
              {team.memberKeys.map((key) => {
                const isGuest = key.startsWith('G:');
                const p = !isGuest ? playersById.get(Number(key.slice(2))) : null;
                const g = isGuest ? guestsById.get(key.slice(2)) : null;
                const name = p?.name ?? g?.name ?? 'Atleta';
                const goals = isGuest ? guestGoals[key.slice(2)] ?? 0 : playerGoals[Number(key.slice(2))] ?? 0;
                const assists = isGuest ? guestAssists[key.slice(2)] ?? 0 : playerAssists[Number(key.slice(2))] ?? 0;

                return (
                  <div
                    key={key}
                    className="sport-card-elevated"
                    style={{
                      padding: '8px 10px',
                      display: 'flex',
                      alignItems: 'center',
                      justifyContent: 'space-between',
                      gap: 8,
                      flexWrap: 'wrap',
                    }}
                  >
                    <div style={{ display: 'flex', alignItems: 'center', gap: 8, minWidth: 0 }}>
                      <PlayerAvatar name={name} photoUrl={p?.photoUrl} size={34} />
                      <div style={{ minWidth: 0 }}>
                        <div style={{ display: 'flex', alignItems: 'center', gap: 6, flexWrap: 'wrap' }}>
                          <span style={{ fontWeight: 700, fontSize: 13.5 }}>{name}</span>
                          {isGuest && <span className="badge badge-amber">Convidado</span>}
                        </div>
                        {!canEdit && (
                          <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
                            {goals} {goals === 1 ? 'gol' : 'gols'} • {assists} assist.
                          </div>
                        )}
                      </div>
                    </div>

                    {canEdit ? (
                      <div style={{ display: 'flex', gap: 6 }}>
                        <CounterPill
                          label="G"
                          value={goals}
                          color="var(--positive-green)"
                          onDec={() => adjustMemberStat(key, 'goals', -1)}
                          onInc={() => adjustMemberStat(key, 'goals', 1)}
                        />
                        <CounterPill
                          label="A"
                          value={assists}
                          color="var(--star-gold)"
                          onDec={() => adjustMemberStat(key, 'assists', -1)}
                          onInc={() => adjustMemberStat(key, 'assists', 1)}
                        />
                      </div>
                    ) : (
                      <div style={{ display: 'flex', gap: 6 }}>
                        {goals > 0 && <span className="badge badge-green">⚽ {goals}</span>}
                        {assists > 0 && <span className="badge badge-gold">🎯 {assists}</span>}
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
          {canEdit ? (
            <>
              <div className="grid-2">
                <button
                  className="btn btn-secondary"
                  disabled={store.isSyncing}
                  onClick={() =>
                    store.saveSummaryDraft(
                      teamsDraft,
                      playerGoals,
                      playerAssists,
                      guestGoals,
                      guestAssists
                    )
                  }
                >
                  <Save size={16} /> Salvar Rascunho
                </button>
                <button
                  className="btn btn-green"
                  disabled={store.isSyncing}
                  onClick={() => setConfirmFinalize(true)}
                >
                  <CheckCircle2 size={16} /> Publicar Súmula
                </button>
              </div>
              <p style={{ margin: 0, fontSize: 12, color: 'var(--text-secondary)' }}>
                Ao publicar, os gols, assistências e vitórias/empates/derrotas dos mensalistas serão somados aos rankings gerais. Os convidados ficam apenas na súmula e nos destaques da semana.
              </p>
            </>
          ) : (
            <button
              className="btn btn-primary"
              disabled={store.isSyncing}
              onClick={store.resetWeeklyCycle}
            >
              <Users size={17} /> Iniciar Nova Semana (Resetar Ciclo)
            </button>
          )}
        </div>
      )}

      {mode === 'DRAW' && !isDirector && !isFinalized && (
        <div className="sport-card-elevated" style={{ padding: 12, fontSize: 12.5, color: 'var(--text-secondary)', textAlign: 'center' }}>
          A súmula oficial com gols e placares será exibida na aba <strong>Súmula</strong> assim que a Diretoria publicar.
        </div>
      )}

      {confirmFinalize && (
        <div className="overlay" onClick={() => setConfirmFinalize(false)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()}>
            <h3 className="font-display" style={{ margin: '0 0 8px', fontSize: 26 }}>
              PUBLICAR SÚMULA OFICIAL?
            </h3>
            <p style={{ margin: '0 0 16px', fontSize: 13.5, color: 'var(--text-secondary)' }}>
              Os números dos mensalistas serão somados automaticamente ao ranking da temporada e o artilheiro/assistências do dia serão atualizados na Home.
            </p>
            <div style={{ display: 'flex', gap: 10 }}>
              <button className="btn btn-secondary" style={{ flex: 1 }} onClick={() => setConfirmFinalize(false)}>
                Revisar
              </button>
              <button
                className="btn btn-green"
                style={{ flex: 1 }}
                disabled={store.isSyncing}
                onClick={async () => {
                  setConfirmFinalize(false);
                  await store.finalizeSummary(
                    teamsDraft,
                    playerGoals,
                    playerAssists,
                    guestGoals,
                    guestAssists
                  );
                }}
              >
                Confirmar e Publicar
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

const CounterPill: React.FC<{
  label: string;
  value: number;
  color: string;
  onDec: () => void;
  onInc: () => void;
}> = ({ label, value, color, onDec, onInc }) => (
  <div
    style={{
      display: 'inline-flex',
      alignItems: 'center',
      gap: 4,
      background: 'var(--card-bg)',
      border: '1px solid var(--border-subtle)',
      borderRadius: 10,
      padding: '3px 6px',
    }}
  >
    <span style={{ fontSize: 11, fontWeight: 800, color }}>{label}</span>
    <button
      type="button"
      onClick={onDec}
      style={{ width: 24, height: 24, display: 'inline-flex', alignItems: 'center', justifyContent: 'center' }}
    >
      <Minus size={12} />
    </button>
    <strong style={{ minWidth: 16, textAlign: 'center', fontSize: 13 }}>{value}</strong>
    <button
      type="button"
      onClick={onInc}
      style={{ width: 24, height: 24, display: 'inline-flex', alignItems: 'center', justifyContent: 'center' }}
    >
      <Plus size={12} />
    </button>
  </div>
);
