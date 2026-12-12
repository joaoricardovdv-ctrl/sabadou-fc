import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { SeedData } from '../data/seedData';
import { DuesEngine } from '../domain/duesEngine';
import { TeamDrawEngine } from '../domain/teamDrawEngine';
import { supabaseApi } from '../services/supabaseClient';
import type {
  AppDestination,
  AppThemeMode,
  ClubConfig,
  ClubHighlights,
  DuesConfig,
  GuestParticipant,
  HomePopupState,
  MatchSummary,
  MatchTeam,
  NotificationSettings,
  Player,
  RankingCategory,
  UserSessionState,
  WeeklyDrawState,
  WeeklyGuestHighlight,
} from '../types/models';
import {
  loadPairHistory,
  loadRecentReserves,
  loadRecentTeams,
  loadSession,
  savePairHistory,
  saveRecentReserves,
  saveRecentTeams,
  saveSession,
} from './storage';

const MAX_DIRECTOR_ATTEMPTS = 5;
const LOCKOUT_MS = 60_000;

function randomId(): string {
  return Math.random().toString(36).slice(2, 10);
}

export interface SaveHighlightsInput {
  roundLabel: string;
  teamPhotoFile: File | null;
  clearTeamPhoto: boolean;
  topScorerId: number | null;
  topScorerGuest: WeeklyGuestHighlight | null;
  topScorerPhotoFile: File | null;
  clearTopScorerPhoto: boolean;
  topAssistId: number | null;
  topAssistGuest: WeeklyGuestHighlight | null;
  topAssistPhotoFile: File | null;
  clearTopAssistPhoto: boolean;
  mvpId: number | null;
  mvpGuest: WeeklyGuestHighlight | null;
  mvpPhotoFile: File | null;
  clearMvpPhoto: boolean;
}

export function useSabadouStore() {
  const [isReady, setIsReady] = useState(false);
  const [isSyncing, setIsSyncing] = useState(false);
  const [syncError, setSyncError] = useState<string | null>(null);
  const [session, setSessionState] = useState<UserSessionState>(() => loadSession());
  const [players, setPlayers] = useState<Player[]>(() => SeedData.initialPlayers());
  const [highlights, setHighlights] = useState<ClubHighlights>(() => SeedData.initialHighlights());
  const [drawState, setDrawState] = useState<WeeklyDrawState>(() => SeedData.initialDrawState());
  const [matchSummary, setMatchSummary] = useState<MatchSummary>(() => SeedData.initialMatchSummary());
  const [clubConfig, setClubConfig] = useState<ClubConfig>(() => SeedData.initialClubConfig());
  const [duesConfig, setDuesConfig] = useState<DuesConfig>(() => SeedData.initialDuesConfig());
  const [currentDestination, setCurrentDestination] = useState<AppDestination>('HOME');
  const [pendingPlayerEmail, setPendingPlayerEmail] = useState<string | null>(null);
  const [authError, setAuthError] = useState<string | null>(null);
  const [toastMessage, setToastMessage] = useState<string | null>(null);
  const [lockoutRemainingSeconds, setLockoutRemainingSeconds] = useState(0);

  const currentYearMonth = useMemo(() => DuesEngine.currentYearMonth(), []);
  const toastTimerRef = useRef<number | null>(null);

  const showToast = useCallback((msg: string) => {
    setToastMessage(msg);
    if (toastTimerRef.current) window.clearTimeout(toastTimerRef.current);
    toastTimerRef.current = window.setTimeout(() => setToastMessage(null), 3600);
  }, []);

  const updateSession = useCallback((updater: (prev: UserSessionState) => UserSessionState) => {
    setSessionState((prev) => {
      const next = updater(prev);
      saveSession(next);
      return next;
    });
  }, []);

  // Apply theme attribute to document root
  useEffect(() => {
    document.documentElement.setAttribute('data-theme', session.themeMode);
    const metaTheme = document.querySelector('meta[name="theme-color"]');
    if (metaTheme) {
      metaTheme.setAttribute(
        'content',
        session.themeMode === 'DARK_GRAPHITE' ? '#181B20' : '#132054'
      );
    }
  }, [session.themeMode]);

  // Director lockout countdown
  useEffect(() => {
    const tick = () => {
      const rem = Math.max(0, Math.ceil((session.directorLockoutUntilMs - Date.now()) / 1000));
      setLockoutRemainingSeconds(rem);
    };
    tick();
    const id = window.setInterval(tick, 1000);
    return () => window.clearInterval(id);
  }, [session.directorLockoutUntilMs]);

  const refreshFromCloud = useCallback(async (silent = false) => {
    if (!silent) setIsSyncing(true);
    try {
      const [pRes, hRes, dRes, sRes, cRes, dcRes] = await Promise.all([
        supabaseApi.fetchPlayers(),
        supabaseApi.fetchHighlights().catch(() => null),
        supabaseApi.fetchDrawState().catch(() => null),
        supabaseApi.fetchMatchSummary().catch(() => null),
        supabaseApi.fetchClubConfig().catch(() => null),
        supabaseApi.fetchDuesConfig().catch(() => null),
      ]);

      let resolvedPlayers = pRes;
      if (resolvedPlayers.length === 0) {
        try {
          resolvedPlayers = await supabaseApi.insertPlayersBatch(SeedData.initialPlayers());
        } catch {
          resolvedPlayers = SeedData.initialPlayers();
        }
      }
      setPlayers(resolvedPlayers);
      if (hRes) setHighlights(hRes);
      if (dRes) setDrawState(dRes);
      if (sRes) setMatchSummary(sRes);
      if (cRes) setClubConfig(cRes);
      if (dcRes) setDuesConfig(dcRes);
      setSyncError(null);
    } catch (err) {
      const msg = err instanceof Error ? err.message : 'Erro ao sincronizar com o Supabase';
      setSyncError(msg);
    } finally {
      setIsReady(true);
      if (!silent) setIsSyncing(false);
    }
  }, []);

  useEffect(() => {
    refreshFromCloud(false);
    const interval = window.setInterval(() => refreshFromCloud(true), 25_000);
    return () => window.clearInterval(interval);
  }, [refreshFromCloud]);

  // Derived properties
  const loggedInPlayer = useMemo(
    () => (session.loggedInPlayerId ? players.find((p) => p.id === session.loggedInPlayerId) ?? null : null),
    [players, session.loggedInPlayerId]
  );

  const availableSlots = useMemo(() => players.filter((p) => !p.linkedEmail), [players]);

  const teams = useMemo(
    () =>
      drawState.stage === 'MATCH_DAY_PUBLISHED' && matchSummary.teams.length > 0
        ? matchSummary.teams
        : drawState.teams,
    [drawState.stage, drawState.teams, matchSummary.teams]
  );

  const allKnownGuests = useMemo(() => {
    const map = new Map<string, GuestParticipant>();
    for (const g of [...drawState.guests, ...matchSummary.guestSnapshot]) {
      if (!map.has(g.id)) map.set(g.id, g);
    }
    return Array.from(map.values());
  }, [drawState.guests, matchSummary.guestSnapshot]);

  const pollSignature = `${highlights.roundLabel}|${drawState.pollQuestion}`;
  const teamsSignature = `${highlights.roundLabel}|${teams
    .map((t) => `${t.id}:${t.name}:${t.memberKeys.join('+')}`)
    .join(',')}`;

  const pendingDuesPlayers = useMemo(
    () => players.filter((p) => !DuesEngine.evaluateStatus(p, currentYearMonth).isPaid),
    [players, currentYearMonth]
  );

  const isLoggedInPlayerDuesPending = useMemo(() => {
    if (!loggedInPlayer) return false;
    return !DuesEngine.evaluateStatus(loggedInPlayer, currentYearMonth).isPaid;
  }, [loggedInPlayer, currentYearMonth]);

  const duesPopupSignature = `${session.role}|${currentYearMonth}`;

  const activeHomePopup: HomePopupState = useMemo(() => {
    if (session.role === 'PLAYER') {
      if (!loggedInPlayer) return { type: 'NONE' };
      const hasVoted = Object.prototype.hasOwnProperty.call(drawState.votes, loggedInPlayer.id);
      if (
        drawState.stage === 'POLL_OPEN' &&
        !hasVoted &&
        session.dismissedPollSignature !== pollSignature
      ) {
        const confirmedCount =
          Object.values(drawState.votes).filter(Boolean).length + drawState.guests.length;
        return {
          type: 'UNVOTED_POLL',
          signature: pollSignature,
          question: drawState.pollQuestion,
          confirmedCount,
        };
      }
      if (
        drawState.stage === 'MATCH_DAY_PUBLISHED' &&
        teams.length > 0 &&
        session.seenTeamsSignature !== teamsSignature
      ) {
        const myKey = `P:${loggedInPlayer.id}`;
        const myTeam = teams.find((t) => t.memberKeys.includes(myKey))?.name ?? null;
        return {
          type: 'TEAMS_DRAWN_UNSEEN',
          signature: teamsSignature,
          roundLabel: matchSummary.roundLabel,
          playerTeamName: myTeam,
          teamsCount: teams.length,
        };
      }
      if (
        isLoggedInPlayerDuesPending &&
        session.dismissedDuesPopupSignature !== duesPopupSignature
      ) {
        return {
          type: 'PLAYER_DUES_PENDING',
          signature: duesPopupSignature,
          monthLabel: DuesEngine.formatMonthFullPtBr(currentYearMonth),
          pixKey: duesConfig.pixKey,
          debtorBadge: loggedInPlayer.debtorBadge,
        };
      }
      return { type: 'NONE' };
    }
    if (session.role === 'DIRECTOR') {
      if (
        pendingDuesPlayers.length > 0 &&
        session.dismissedDuesPopupSignature !== duesPopupSignature
      ) {
        return {
          type: 'DIRECTOR_DUES_PENDING',
          signature: duesPopupSignature,
          monthLabel: DuesEngine.formatMonthFullPtBr(currentYearMonth),
          pendingCount: pendingDuesPlayers.length,
          totalCount: players.length,
        };
      }
    }
    return { type: 'NONE' };
  }, [
    session,
    loggedInPlayer,
    drawState,
    pollSignature,
    teams,
    teamsSignature,
    matchSummary.roundLabel,
    isLoggedInPlayerDuesPending,
    duesPopupSignature,
    currentYearMonth,
    duesConfig.pixKey,
    pendingDuesPlayers.length,
    players.length,
  ]);

  // --- AUTH ACTIONS ---

  const attemptDirectorLogin = useCallback(
    (password: string) => {
      if (session.directorLockoutUntilMs > Date.now()) {
        setAuthError('Acesso temporariamente bloqueado. Aguarde o contador zerar.');
        return;
      }
      if (password.trim() === clubConfig.masterPassword) {
        setAuthError(null);
        updateSession((prev) => ({
          ...prev,
          role: 'DIRECTOR',
          loggedInPlayerId: null,
          failedDirectorAttempts: 0,
          directorLockoutUntilMs: 0,
        }));
        setCurrentDestination('HOME');
        showToast('Bem-vindo ao Painel da Diretoria!');
      } else {
        const nextAttempts = session.failedDirectorAttempts + 1;
        const lockedUntil = nextAttempts >= MAX_DIRECTOR_ATTEMPTS ? Date.now() + LOCKOUT_MS : 0;
        updateSession((prev) => ({
          ...prev,
          failedDirectorAttempts: lockedUntil ? 0 : nextAttempts,
          directorLockoutUntilMs: lockedUntil,
        }));
        setAuthError(
          lockedUntil
            ? 'Muitas tentativas incorretas. Aguarde 60 segundos.'
            : `Senha incorreta (${nextAttempts}/${MAX_DIRECTOR_ATTEMPTS}).`
        );
      }
    },
    [session, clubConfig.masterPassword, updateSession, showToast]
  );

  const identifyPlayerByEmail = useCallback(
    (rawEmail: string) => {
      const email = rawEmail.trim().toLowerCase();
      if (!email || !email.includes('@')) {
        setAuthError('Digite um e-mail válido para entrar ou vincular sua vaga.');
        return;
      }
      setAuthError(null);
      const existing = players.find((p) => p.linkedEmail?.trim().toLowerCase() === email);
      if (existing) {
        updateSession((prev) => ({
          ...prev,
          role: 'PLAYER',
          loggedInPlayerId: existing.id,
        }));
        setPendingPlayerEmail(null);
        setCurrentDestination('HOME');
        showToast(`Bem-vindo de volta, ${existing.name}!`);
      } else {
        setPendingPlayerEmail(email);
      }
    },
    [players, updateSession, showToast]
  );

  const claimPlayerSlot = useCallback(
    async (playerId: number) => {
      if (!pendingPlayerEmail) return;
      setIsSyncing(true);
      try {
        await supabaseApi.patchPlayer(playerId, { email_vinculado: pendingPlayerEmail });
        const fresh = await supabaseApi.fetchPlayers();
        setPlayers(fresh);
        const claimed = fresh.find((p) => p.id === playerId);
        updateSession((prev) => ({
          ...prev,
          role: 'PLAYER',
          loggedInPlayerId: playerId,
        }));
        setPendingPlayerEmail(null);
        setCurrentDestination('HOME');
        showToast(`Vaga vinculada com sucesso! Bem-vindo, ${claimed?.name ?? 'Atleta'}!`);
      } catch (err) {
        setAuthError(err instanceof Error ? err.message : 'Erro ao vincular vaga.');
      } finally {
        setIsSyncing(false);
      }
    },
    [pendingPlayerEmail, updateSession, showToast]
  );

  const logout = useCallback(() => {
    updateSession((prev) => ({
      ...prev,
      role: 'NONE',
      loggedInPlayerId: null,
    }));
    setPendingPlayerEmail(null);
    setCurrentDestination('HOME');
  }, [updateSession]);

  // --- POPUP ACTIONS ---

  const openPollFromPopup = useCallback(() => {
    setCurrentDestination('DRAW_MATCH');
  }, []);

  const dismissPollPopup = useCallback(
    (sig: string) => {
      updateSession((prev) => ({ ...prev, dismissedPollSignature: sig }));
    },
    [updateSession]
  );

  const openTeamsFromPopup = useCallback(
    (sig: string) => {
      updateSession((prev) => ({ ...prev, seenTeamsSignature: sig }));
      setCurrentDestination('DRAW_MATCH');
    },
    [updateSession]
  );

  const dismissTeamsPopup = useCallback(
    (sig: string) => {
      updateSession((prev) => ({ ...prev, seenTeamsSignature: sig }));
    },
    [updateSession]
  );

  const openDuesFromPopup = useCallback(
    (sig: string) => {
      updateSession((prev) => ({ ...prev, dismissedDuesPopupSignature: sig }));
      setCurrentDestination('DUES');
    },
    [updateSession]
  );

  const dismissDuesPopup = useCallback(
    (sig: string) => {
      updateSession((prev) => ({ ...prev, dismissedDuesPopupSignature: sig }));
    },
    [updateSession]
  );

  // --- PLAYERS / ELENCO ---

  const createPlayer = useCallback(
    async (name: string, stars: number, photoFile: File | null) => {
      setIsSyncing(true);
      try {
        const photoUrl = photoFile
          ? await supabaseApi.uploadImage(photoFile, 'jogadores', `atleta_${Date.now()}`)
          : null;
        await supabaseApi.createPlayer(name, stars, photoUrl);
        setPlayers(await supabaseApi.fetchPlayers());
        showToast(`${name.trim()} adicionado ao elenco!`);
      } catch (err) {
        showToast(err instanceof Error ? err.message : 'Erro ao cadastrar atleta.');
      } finally {
        setIsSyncing(false);
      }
    },
    [showToast]
  );

  const updatePlayerProfile = useCallback(
    async (
      playerId: number,
      name: string,
      stars: number,
      photoFile: File | null,
      clearPhoto: boolean,
      unlinkEmail: boolean
    ) => {
      setIsSyncing(true);
      try {
        const fields: Record<string, unknown> = {
          nome: name.trim(),
          estrelas: stars,
        };
        if (clearPhoto) {
          fields.foto_url = null;
        } else if (photoFile) {
          fields.foto_url = await supabaseApi.uploadImage(photoFile, 'jogadores', `jogador_${playerId}`);
        }
        if (unlinkEmail) {
          fields.email_vinculado = null;
        }
        await supabaseApi.patchPlayer(playerId, fields);
        setPlayers(await supabaseApi.fetchPlayers());
        showToast('Perfil atualizado!');
      } catch (err) {
        showToast(err instanceof Error ? err.message : 'Erro ao atualizar atleta.');
      } finally {
        setIsSyncing(false);
      }
    },
    [showToast]
  );

  const adjustPlayerStat = useCallback(
    async (playerId: number, category: RankingCategory, delta: number) => {
      const player = players.find((p) => p.id === playerId);
      if (!player) return;
      const colMap: Record<RankingCategory, string> = {
        GOALS: 'gols',
        ASSISTS: 'assistencias',
        WINS: 'vitorias',
        DRAWS: 'empates',
        LOSSES: 'derrotas',
      };
      const nextVal = Math.max(0, TeamDrawEngine.valueForCategory(player, category) + delta);
      try {
        await supabaseApi.patchPlayer(playerId, { [colMap[category]]: nextVal });
        setPlayers(await supabaseApi.fetchPlayers());
      } catch (err) {
        showToast(err instanceof Error ? err.message : 'Erro ao atualizar estatística.');
      }
    },
    [players, showToast]
  );

  // --- HIGHLIGHTS ---

  const saveHighlights = useCallback(
    async (input: SaveHighlightsInput) => {
      setIsSyncing(true);
      try {
        const current = (await supabaseApi.fetchHighlights()) ?? highlights;
        const teamUrl = input.teamPhotoFile
          ? await supabaseApi.uploadImage(input.teamPhotoFile, 'destaques', 'time_semana')
          : null;
        const scorerUrl = input.topScorerPhotoFile
          ? await supabaseApi.uploadImage(input.topScorerPhotoFile, 'destaques', 'artilheiro')
          : null;
        const assistUrl = input.topAssistPhotoFile
          ? await supabaseApi.uploadImage(input.topAssistPhotoFile, 'destaques', 'assistencia')
          : null;
        const mvpUrl = input.mvpPhotoFile
          ? await supabaseApi.uploadImage(input.mvpPhotoFile, 'destaques', 'craque')
          : null;

        const updated: ClubHighlights = {
          ...current,
          roundLabel: input.roundLabel.trim() || current.roundLabel,
          teamOfTheWeekPhotoUrl: input.clearTeamPhoto
            ? null
            : teamUrl ?? current.teamOfTheWeekPhotoUrl,
          topScorerOfDayId: input.topScorerGuest ? null : input.topScorerId,
          topScorerPhotoUrl: input.clearTopScorerPhoto
            ? null
            : scorerUrl ?? current.topScorerPhotoUrl,
          topAssistOfDayId: input.topAssistGuest ? null : input.topAssistId,
          topAssistPhotoUrl: input.clearTopAssistPhoto
            ? null
            : assistUrl ?? current.topAssistPhotoUrl,
          mvpOfDayId: input.mvpGuest ? null : input.mvpId,
          mvpPhotoUrl: input.clearMvpPhoto ? null : mvpUrl ?? current.mvpPhotoUrl,
        };
        await supabaseApi.upsertHighlights(updated);
        setHighlights(updated);

        const curSummary = (await supabaseApi.fetchMatchSummary()) ?? matchSummary;
        const updatedSummary: MatchSummary = {
          ...curSummary,
          roundLabel: updated.roundLabel,
          topScorerGuest: input.topScorerGuest,
          topAssistGuest: input.topAssistGuest,
          mvpGuest: input.mvpGuest,
        };
        await supabaseApi.upsertMatchSummary(updatedSummary);
        setMatchSummary(updatedSummary);
        showToast('Destaques da semana salvos com sucesso!');
      } catch (err) {
        showToast(err instanceof Error ? err.message : 'Erro ao salvar destaques.');
      } finally {
        setIsSyncing(false);
      }
    },
    [highlights, matchSummary, showToast]
  );

  // --- DRAW & POLL ---

  const releasePoll = useCallback(
    async (question: string, yesLabel: string, noLabel: string) => {
      setIsSyncing(true);
      try {
        const newDraw: WeeklyDrawState = {
          id: 1,
          stage: 'POLL_OPEN',
          pollQuestion: question.trim() || 'Sabadou às 16h — Quem vai?',
          yesButtonText: yesLabel.trim() || 'Sim',
          noButtonText: noLabel.trim() || 'Não',
          votes: {},
          guests: [],
          teams: [],
          reserves: [],
        };
        const freshSummary: MatchSummary = {
          id: 1,
          sorteioId: 1,
          roundLabel: highlights.roundLabel,
          teams: [],
          playerGoals: {},
          playerAssists: {},
          guestGoals: {},
          guestAssists: {},
          guestSnapshot: [],
          topScorerGuest: matchSummary.topScorerGuest,
          topAssistGuest: matchSummary.topAssistGuest,
          mvpGuest: matchSummary.mvpGuest,
          finalized: false,
        };
        await supabaseApi.upsertDrawState(newDraw);
        await supabaseApi.upsertMatchSummary(freshSummary);
        setDrawState(newDraw);
        setMatchSummary(freshSummary);
        showToast('Enquete liberada para os jogadores!');
      } catch (err) {
        showToast(err instanceof Error ? err.message : 'Erro ao liberar enquete.');
      } finally {
        setIsSyncing(false);
      }
    },
    [highlights.roundLabel, matchSummary, showToast]
  );

  const castVote = useCallback(
    async (playerId: number, going: boolean) => {
      setIsSyncing(true);
      try {
        const current = (await supabaseApi.fetchDrawState()) ?? drawState;
        if (current.stage !== 'POLL_OPEN') return;
        const updated: WeeklyDrawState = {
          ...current,
          votes: { ...current.votes, [playerId]: going },
        };
        await supabaseApi.upsertDrawState(updated);
        setDrawState(updated);
        showToast(going ? 'Presença confirmada! Bora pro jogo!' : 'Ausência registrada.');
      } catch (err) {
        showToast(err instanceof Error ? err.message : 'Erro ao registrar voto.');
      } finally {
        setIsSyncing(false);
      }
    },
    [drawState, showToast]
  );

  const addGuest = useCallback(
    async (name: string, stars: number) => {
      setIsSyncing(true);
      try {
        const current = (await supabaseApi.fetchDrawState()) ?? drawState;
        const updated: WeeklyDrawState = {
          ...current,
          guests: [
            ...current.guests,
            {
              id: randomId(),
              name: name.trim() || `Convidado ${current.guests.length + 1}`,
              stars: Math.min(5, Math.max(1, stars)),
            },
          ],
        };
        await supabaseApi.upsertDrawState(updated);
        setDrawState(updated);
        showToast('Convidado adicionado à lista!');
      } catch (err) {
        showToast(err instanceof Error ? err.message : 'Erro ao adicionar convidado.');
      } finally {
        setIsSyncing(false);
      }
    },
    [drawState, showToast]
  );

  const removeGuest = useCallback(
    async (guestId: string) => {
      setIsSyncing(true);
      try {
        const current = (await supabaseApi.fetchDrawState()) ?? drawState;
        const updated: WeeklyDrawState = {
          ...current,
          guests: current.guests.filter((g) => g.id !== guestId),
        };
        await supabaseApi.upsertDrawState(updated);
        setDrawState(updated);
      } catch (err) {
        showToast(err instanceof Error ? err.message : 'Erro ao remover convidado.');
      } finally {
        setIsSyncing(false);
      }
    },
    [drawState, showToast]
  );

  const generateDraftTeams = useCallback(async () => {
    setIsSyncing(true);
    try {
      const freshPlayers = await supabaseApi.fetchPlayers();
      setPlayers(freshPlayers);
      const current = (await supabaseApi.fetchDrawState()) ?? drawState;
      const confirmed = freshPlayers.filter((p) => current.votes[p.id] === true);
      const pairHistory = loadPairHistory();
      const recentTeams = [
        ...loadRecentTeams(),
        ...(current.stage === 'DRAFT_TEAMS' ? current.teams : []),
      ];
      const recentReserves = new Set(
        current.stage === 'DRAFT_TEAMS' && current.reserves.length > 0
          ? current.reserves
          : loadRecentReserves()
      );
      const result = TeamDrawEngine.generateBalancedTeams(
        confirmed,
        current.guests,
        pairHistory,
        recentTeams,
        recentReserves
      );
      const updated: WeeklyDrawState = {
        ...current,
        stage: 'DRAFT_TEAMS',
        teams: result.teams,
        reserves: result.reserves,
      };
      await supabaseApi.upsertDrawState(updated);
      setDrawState(updated);
      showToast('Times sorteados com equilíbrio otimizado!');
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'Erro ao sortear times.');
    } finally {
      setIsSyncing(false);
    }
  }, [drawState, showToast]);

  const addGuestsAndGenerateDraftTeams = useCallback(
    async (newGuests: Array<{ name: string; stars: number }>) => {
      setIsSyncing(true);
      try {
        const freshPlayers = await supabaseApi.fetchPlayers();
        setPlayers(freshPlayers);
        const current = (await supabaseApi.fetchDrawState()) ?? drawState;
        const created: GuestParticipant[] = newGuests.map((g, idx) => ({
          id: randomId(),
          name: g.name.trim() || `Convidado ${current.guests.length + idx + 1}`,
          stars: Math.min(5, Math.max(1, g.stars)),
        }));
        const allGuests = [...current.guests, ...created];
        const confirmed = freshPlayers.filter((p) => current.votes[p.id] === true);
        const result = TeamDrawEngine.generateBalancedTeams(
          confirmed,
          allGuests,
          loadPairHistory(),
          loadRecentTeams(),
          new Set(loadRecentReserves())
        );
        const updated: WeeklyDrawState = {
          ...current,
          stage: 'DRAFT_TEAMS',
          guests: allGuests,
          teams: result.teams,
          reserves: result.reserves,
        };
        await supabaseApi.upsertDrawState(updated);
        setDrawState(updated);
        showToast(`${created.length} convidado(s) adicionado(s) e times sorteados!`);
      } catch (err) {
        showToast(err instanceof Error ? err.message : 'Erro ao adicionar convidados e sortear.');
      } finally {
        setIsSyncing(false);
      }
    },
    [drawState, showToast]
  );

  const backToPoll = useCallback(async () => {
    setIsSyncing(true);
    try {
      const current = (await supabaseApi.fetchDrawState()) ?? drawState;
      const updated: WeeklyDrawState = { ...current, stage: 'POLL_OPEN' };
      await supabaseApi.upsertDrawState(updated);
      setDrawState(updated);
    } finally {
      setIsSyncing(false);
    }
  }, [drawState]);

  const renameDraftTeam = useCallback(
    async (teamId: string, newName: string) => {
      const current = (await supabaseApi.fetchDrawState()) ?? drawState;
      const updated: WeeklyDrawState = {
        ...current,
        teams: current.teams.map((t) =>
          t.id === teamId ? { ...t, name: newName.trim() || t.name } : t
        ),
      };
      await supabaseApi.upsertDrawState(updated);
      setDrawState(updated);
    },
    [drawState]
  );

  const moveMember = useCallback(
    async (memberKey: string, targetTeamId: string | null) => {
      const current = (await supabaseApi.fetchDrawState()) ?? drawState;
      const nextTeams = current.teams.map((t) => ({
        ...t,
        memberKeys: t.memberKeys.filter((k) => k !== memberKey),
      }));
      const nextReserves = current.reserves.filter((k) => k !== memberKey);
      if (!targetTeamId) {
        nextReserves.push(memberKey);
      } else {
        const target = nextTeams.find((t) => t.id === targetTeamId);
        if (target) target.memberKeys.push(memberKey);
        else nextReserves.push(memberKey);
      }
      const updated: WeeklyDrawState = {
        ...current,
        teams: nextTeams,
        reserves: nextReserves,
      };
      await supabaseApi.upsertDrawState(updated);
      setDrawState(updated);
    },
    [drawState]
  );

  const publishTeams = useCallback(async () => {
    setIsSyncing(true);
    try {
      const currentDraw = (await supabaseApi.fetchDrawState()) ?? drawState;
      if (currentDraw.teams.length === 0) return;
      const updatedDraw: WeeklyDrawState = { ...currentDraw, stage: 'MATCH_DAY_PUBLISHED' };
      const updatedSummary: MatchSummary = {
        id: 1,
        sorteioId: 1,
        roundLabel: highlights.roundLabel,
        teams: updatedDraw.teams,
        playerGoals: {},
        playerAssists: {},
        guestGoals: {},
        guestAssists: {},
        guestSnapshot: updatedDraw.guests,
        topScorerGuest: matchSummary.topScorerGuest,
        topAssistGuest: matchSummary.topAssistGuest,
        mvpGuest: matchSummary.mvpGuest,
        finalized: false,
      };
      await supabaseApi.upsertDrawState(updatedDraw);
      await supabaseApi.upsertMatchSummary(updatedSummary);
      setDrawState(updatedDraw);
      setMatchSummary(updatedSummary);

      // Update annual teammate variety history
      const nextHistory = TeamDrawEngine.recordTeamsInHistory(loadPairHistory(), updatedDraw.teams);
      savePairHistory(nextHistory);
      saveRecentTeams(updatedDraw.teams);
      saveRecentReserves(updatedDraw.reserves);
      showToast('Times publicados para toda a pelada!');
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'Erro ao publicar times.');
    } finally {
      setIsSyncing(false);
    }
  }, [drawState, highlights.roundLabel, matchSummary, showToast]);

  const saveSummaryDraft = useCallback(
    async (
      updatedTeams: MatchTeam[],
      playerGoals: Record<number, number>,
      playerAssists: Record<number, number>,
      guestGoals: Record<string, number>,
      guestAssists: Record<string, number>
    ) => {
      setIsSyncing(true);
      try {
        const curSummary = (await supabaseApi.fetchMatchSummary()) ?? matchSummary;
        const guestSnapshot =
          drawState.guests.length > 0 ? drawState.guests : curSummary.guestSnapshot;
        const nextSummary: MatchSummary = {
          ...curSummary,
          teams: updatedTeams,
          playerGoals,
          playerAssists,
          guestGoals,
          guestAssists,
          guestSnapshot,
        };
        const nextDraw: WeeklyDrawState = { ...drawState, teams: updatedTeams };
        await supabaseApi.upsertMatchSummary(nextSummary);
        await supabaseApi.upsertDrawState(nextDraw);
        setMatchSummary(nextSummary);
        setDrawState(nextDraw);
        showToast('Rascunho da súmula salvo!');
      } catch (err) {
        showToast(err instanceof Error ? err.message : 'Erro ao salvar rascunho.');
      } finally {
        setIsSyncing(false);
      }
    },
    [drawState, matchSummary, showToast]
  );

  const finalizeSummary = useCallback(
    async (
      updatedTeams: MatchTeam[],
      playerGoals: Record<number, number>,
      playerAssists: Record<number, number>,
      guestGoals: Record<string, number>,
      guestAssists: Record<string, number>
    ) => {
      setIsSyncing(true);
      try {
        const curSummary = (await supabaseApi.fetchMatchSummary()) ?? matchSummary;
        if (curSummary.finalized) {
          showToast('Esta súmula já foi publicada.');
          return;
        }
        const freshPlayers = await supabaseApi.fetchPlayers();
        const byId = new Map<number, Player>(freshPlayers.map((p) => [p.id, { ...p }]));
        const touched = new Set<number>();

        // Accumulate cumulative stats ONLY for registered mensalistas (P:<id>)
        for (const team of updatedTeams) {
          for (const key of team.memberKeys) {
            if (key.startsWith('P:')) {
              const pId = Number(key.slice(2));
              const pl = byId.get(pId);
              if (pl && (team.wins > 0 || team.draws > 0 || team.losses > 0)) {
                pl.wins += team.wins;
                pl.draws += team.draws;
                pl.losses += team.losses;
                touched.add(pId);
              }
            }
          }
        }
        for (const [idStr, g] of Object.entries(playerGoals)) {
          const pId = Number(idStr);
          const pl = byId.get(pId);
          if (pl && g > 0) {
            pl.goals += g;
            touched.add(pId);
          }
        }
        for (const [idStr, a] of Object.entries(playerAssists)) {
          const pId = Number(idStr);
          const pl = byId.get(pId);
          if (pl && a > 0) {
            pl.assists += a;
            touched.add(pId);
          }
        }

        await Promise.all(
          Array.from(touched).map((pId) => {
            const pl = byId.get(pId)!;
            return supabaseApi.patchPlayer(pId, {
              gols: pl.goals,
              assistencias: pl.assists,
              vitorias: pl.wins,
              empates: pl.draws,
              derrotas: pl.losses,
            });
          })
        );

        // Compute weekly top scorer & top assist across BOTH mensalistas AND guests
        const guestMap = new Map<string, GuestParticipant>(
          [...drawState.guests, ...curSummary.guestSnapshot].map((g) => [g.id, g])
        );

        let bestRegScorer: [number, number] | null = null;
        for (const [idStr, g] of Object.entries(playerGoals)) {
          if (g > 0 && (!bestRegScorer || g > bestRegScorer[1])) bestRegScorer = [Number(idStr), g];
        }
        let bestGuestScorer: [string, number] | null = null;
        for (const [gId, g] of Object.entries(guestGoals)) {
          if (g > 0 && (!bestGuestScorer || g > bestGuestScorer[1])) bestGuestScorer = [gId, g];
        }

        let resolvedScorerId: number | null = highlights.topScorerOfDayId;
        let resolvedScorerGuest: WeeklyGuestHighlight | null = null;
        if (bestGuestScorer && (!bestRegScorer || bestGuestScorer[1] > bestRegScorer[1])) {
          const gObj = guestMap.get(bestGuestScorer[0]);
          resolvedScorerId = null;
          resolvedScorerGuest = {
            guestId: bestGuestScorer[0],
            name: gObj?.name ?? 'Convidado',
            stars: gObj?.stars ?? 3.0,
            goalsInRound: bestGuestScorer[1],
            assistsInRound: guestAssists[bestGuestScorer[0]] ?? 0,
          };
        } else if (bestRegScorer) {
          resolvedScorerId = bestRegScorer[0];
          resolvedScorerGuest = null;
        }

        let bestRegAssist: [number, number] | null = null;
        for (const [idStr, a] of Object.entries(playerAssists)) {
          if (a > 0 && (!bestRegAssist || a > bestRegAssist[1])) bestRegAssist = [Number(idStr), a];
        }
        let bestGuestAssist: [string, number] | null = null;
        for (const [gId, a] of Object.entries(guestAssists)) {
          if (a > 0 && (!bestGuestAssist || a > bestGuestAssist[1])) bestGuestAssist = [gId, a];
        }

        let resolvedAssistId: number | null = highlights.topAssistOfDayId;
        let resolvedAssistGuest: WeeklyGuestHighlight | null = null;
        if (bestGuestAssist && (!bestRegAssist || bestGuestAssist[1] > bestRegAssist[1])) {
          const gObj = guestMap.get(bestGuestAssist[0]);
          resolvedAssistId = null;
          resolvedAssistGuest = {
            guestId: bestGuestAssist[0],
            name: gObj?.name ?? 'Convidado',
            stars: gObj?.stars ?? 3.0,
            goalsInRound: guestGoals[bestGuestAssist[0]] ?? 0,
            assistsInRound: bestGuestAssist[1],
          };
        } else if (bestRegAssist) {
          resolvedAssistId = bestRegAssist[0];
          resolvedAssistGuest = null;
        }

        const nextHighlights: ClubHighlights = {
          ...highlights,
          topScorerOfDayId: resolvedScorerId,
          topAssistOfDayId: resolvedAssistId,
        };
        const nextSummary: MatchSummary = {
          ...curSummary,
          teams: updatedTeams,
          playerGoals,
          playerAssists,
          guestGoals,
          guestAssists,
          guestSnapshot: drawState.guests.length > 0 ? drawState.guests : curSummary.guestSnapshot,
          topScorerGuest: resolvedScorerGuest,
          topAssistGuest: resolvedAssistGuest,
          finalized: true,
        };

        await supabaseApi.upsertHighlights(nextHighlights);
        await supabaseApi.upsertMatchSummary(nextSummary);
        await supabaseApi.upsertDrawState({ ...drawState, teams: updatedTeams });

        setPlayers(await supabaseApi.fetchPlayers());
        setHighlights(nextHighlights);
        setMatchSummary(nextSummary);
        setDrawState((prev) => ({ ...prev, teams: updatedTeams }));
        showToast('Súmula publicada e rankings atualizados!');
      } catch (err) {
        showToast(err instanceof Error ? err.message : 'Erro ao finalizar súmula.');
      } finally {
        setIsSyncing(false);
      }
    },
    [drawState, highlights, matchSummary, showToast]
  );

  const resetWeeklyCycle = useCallback(async () => {
    setIsSyncing(true);
    try {
      const freshDraw: WeeklyDrawState = {
        ...SeedData.initialDrawState(),
        stage: 'AWAITING_RELEASE',
      };
      await supabaseApi.upsertDrawState(freshDraw);
      setDrawState(freshDraw);
      showToast('Ciclo semanal reiniciado! Pronto para a próxima pelada.');
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'Erro ao iniciar nova semana.');
    } finally {
      setIsSyncing(false);
    }
  }, [showToast]);

  // --- MENSALIDADES ---

  const updateDuesConfig = useCallback(
    async (title: string, description: string, pixKey: string, billingMessageTemplate: string) => {
      setIsSyncing(true);
      try {
        const updated: DuesConfig = {
          id: 1,
          title: title.trim() || duesConfig.title,
          description: description.trim(),
          pixKey: pixKey.trim(),
          billingMessageTemplate:
            billingMessageTemplate.trim() || duesConfig.billingMessageTemplate,
        };
        await supabaseApi.upsertDuesConfig(updated);
        setDuesConfig(updated);
        showToast('Aviso e Chave Pix atualizados!');
      } catch (err) {
        showToast(err instanceof Error ? err.message : 'Erro ao salvar configuração de Pix.');
      } finally {
        setIsSyncing(false);
      }
    },
    [duesConfig, showToast]
  );

  const markCurrentMonthPaid = useCallback(
    async (playerId: number) => {
      setIsSyncing(true);
      try {
        await supabaseApi.patchPlayer(playerId, {
          pago_ate_mes: currentYearMonth,
          tipo_plano: DuesEngine.PLAN_MENSAL,
          badge_devedor: null,
        });
        setPlayers(await supabaseApi.fetchPlayers());
        showToast('Mês atual marcado como pago!');
      } finally {
        setIsSyncing(false);
      }
    },
    [currentYearMonth, showToast]
  );

  const markAdvanceMonthsPaid = useCallback(
    async (playerId: number, months: number) => {
      setIsSyncing(true);
      try {
        const paidUntil = DuesEngine.computePaidUntilForAdvanceMonths(currentYearMonth, months);
        await supabaseApi.patchPlayer(playerId, {
          pago_ate_mes: paidUntil,
          tipo_plano: months >= 12 ? DuesEngine.PLAN_ANUAL : DuesEngine.PLAN_ADIANTADO,
          badge_devedor: null,
        });
        setPlayers(await supabaseApi.fetchPlayers());
        showToast(`Pagamento adiantado salvo até ${DuesEngine.formatMonthShortPtBr(paidUntil)}!`);
      } finally {
        setIsSyncing(false);
      }
    },
    [currentYearMonth, showToast]
  );

  const markFullYearPaid = useCallback(
    async (playerId: number) => {
      setIsSyncing(true);
      try {
        const paidUntil = DuesEngine.computePaidUntilForFullYear(currentYearMonth);
        await supabaseApi.patchPlayer(playerId, {
          pago_ate_mes: paidUntil,
          tipo_plano: DuesEngine.PLAN_ANUAL,
          badge_devedor: null,
        });
        setPlayers(await supabaseApi.fetchPlayers());
        showToast(`Ano inteiro quitado até ${DuesEngine.formatMonthShortPtBr(paidUntil)}!`);
      } finally {
        setIsSyncing(false);
      }
    },
    [currentYearMonth, showToast]
  );

  const reopenPlayerDues = useCallback(
    async (playerId: number) => {
      setIsSyncing(true);
      try {
        await supabaseApi.patchPlayer(playerId, {
          pago_ate_mes: null,
          tipo_plano: DuesEngine.PLAN_MENSAL,
        });
        setPlayers(await supabaseApi.fetchPlayers());
        showToast('Mensalidade reaberta como pendente.');
      } finally {
        setIsSyncing(false);
      }
    },
    [showToast]
  );

  const updateDebtorBadge = useCallback(
    async (playerId: number, badge: string | null) => {
      setIsSyncing(true);
      try {
        await supabaseApi.patchPlayer(playerId, {
          badge_devedor: badge?.trim() ? badge.trim() : null,
        });
        setPlayers(await supabaseApi.fetchPlayers());
        showToast(badge?.trim() ? 'Selo aplicado ao atleta!' : 'Selo removido.');
      } finally {
        setIsSyncing(false);
      }
    },
    [showToast]
  );

  const updatePlayerWhatsapp = useCallback(
    async (playerId: number, whatsapp: string | null) => {
      setIsSyncing(true);
      try {
        await supabaseApi.patchPlayer(playerId, {
          whatsapp: whatsapp?.trim() ? whatsapp.trim() : null,
        });
        setPlayers(await supabaseApi.fetchPlayers());
        showToast('WhatsApp do atleta salvo!');
      } finally {
        setIsSyncing(false);
      }
    },
    [showToast]
  );

  // --- SETTINGS ---

  const setThemeMode = useCallback(
    (mode: AppThemeMode) => {
      updateSession((prev) => ({ ...prev, themeMode: mode }));
    },
    [updateSession]
  );

  const updateNotifications = useCallback(
    (notifications: NotificationSettings) => {
      updateSession((prev) => ({ ...prev, notifications }));
    },
    [updateSession]
  );

  const updateClubCrest = useCallback(
    async (file: File | null) => {
      setIsSyncing(true);
      try {
        const uploadedUrl = file
          ? await supabaseApi.uploadImage(file, 'identidade', 'escudo')
          : null;
        const updated: ClubConfig = { ...clubConfig, customCrestUrl: uploadedUrl };
        await supabaseApi.upsertClubConfig(updated);
        setClubConfig(updated);
        showToast(file ? 'Escudo personalizado atualizado!' : 'Escudo padrão restaurado!');
      } catch (err) {
        showToast(err instanceof Error ? err.message : 'Erro ao atualizar escudo.');
      } finally {
        setIsSyncing(false);
      }
    },
    [clubConfig, showToast]
  );

  const changeMasterPassword = useCallback(
    async (currentPwd: string, newPwd: string): Promise<boolean> => {
      if (currentPwd.trim() !== clubConfig.masterPassword) {
        showToast('Senha atual incorreta.');
        return false;
      }
      if (newPwd.trim().length < 4) {
        showToast('A nova senha deve ter pelo menos 4 caracteres.');
        return false;
      }
      setIsSyncing(true);
      try {
        const updated: ClubConfig = { ...clubConfig, masterPassword: newPwd.trim() };
        await supabaseApi.upsertClubConfig(updated);
        setClubConfig(updated);
        showToast('Senha da diretoria alterada com sucesso!');
        return true;
      } finally {
        setIsSyncing(false);
      }
    },
    [clubConfig, showToast]
  );

  return {
    isReady,
    isSyncing,
    syncError,
    session,
    players,
    highlights,
    drawState,
    matchSummary,
    clubConfig,
    duesConfig,
    currentYearMonth,
    currentDestination,
    setCurrentDestination,
    pendingPlayerEmail,
    setPendingPlayerEmail,
    authError,
    setAuthError,
    toastMessage,
    showToast,
    lockoutRemainingSeconds,
    loggedInPlayer,
    availableSlots,
    teams,
    allKnownGuests,
    pendingDuesPlayers,
    isLoggedInPlayerDuesPending,
    activeHomePopup,
    refreshFromCloud,
    attemptDirectorLogin,
    identifyPlayerByEmail,
    claimPlayerSlot,
    logout,
    openPollFromPopup,
    dismissPollPopup,
    openTeamsFromPopup,
    dismissTeamsPopup,
    openDuesFromPopup,
    dismissDuesPopup,
    createPlayer,
    updatePlayerProfile,
    adjustPlayerStat,
    saveHighlights,
    releasePoll,
    castVote,
    addGuest,
    removeGuest,
    generateDraftTeams,
    addGuestsAndGenerateDraftTeams,
    backToPoll,
    renameDraftTeam,
    moveMember,
    publishTeams,
    saveSummaryDraft,
    finalizeSummary,
    resetWeeklyCycle,
    updateDuesConfig,
    markCurrentMonthPaid,
    markAdvanceMonthsPaid,
    markFullYearPaid,
    reopenPlayerDues,
    updateDebtorBadge,
    updatePlayerWhatsapp,
    setThemeMode,
    updateNotifications,
    updateClubCrest,
    changeMasterPassword,
  };
}

export type SabadouStore = ReturnType<typeof useSabadouStore>;
