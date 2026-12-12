import type { MatchTeam, UserSessionState } from '../types/models';

const SESSION_KEY = 'sabadou_fc_session_v1';
const PAIR_HISTORY_KEY = 'sabadou_fc_pair_history_v1';
const RECENT_TEAMS_KEY = 'sabadou_fc_recent_teams_v1';
const RECENT_RESERVES_KEY = 'sabadou_fc_recent_reserves_v1';

export const DEFAULT_SESSION: UserSessionState = {
  role: 'NONE',
  loggedInPlayerId: null,
  themeMode: 'CLASSIC_SABADOU',
  failedDirectorAttempts: 0,
  directorLockoutUntilMs: 0,
  notifications: {
    notifyPollOpened: true,
    notifyTeamsPublished: true,
    notifyPostRoundSummary: true,
    channelPush: true,
    channelEmail: false,
    channelWhatsapp: false,
    whatsappNumber: '',
  },
  seenTeamsSignature: '',
  dismissedPollSignature: '',
  dismissedDuesPopupSignature: '',
};

export function loadSession(): UserSessionState {
  try {
    const raw = localStorage.getItem(SESSION_KEY);
    if (!raw) return DEFAULT_SESSION;
    const parsed = JSON.parse(raw) as Partial<UserSessionState>;
    return {
      ...DEFAULT_SESSION,
      ...parsed,
      notifications: {
        ...DEFAULT_SESSION.notifications,
        ...(parsed.notifications ?? {}),
      },
    };
  } catch {
    return DEFAULT_SESSION;
  }
}

export function saveSession(session: UserSessionState): void {
  try {
    localStorage.setItem(SESSION_KEY, JSON.stringify(session));
  } catch {
    // ignore storage quota errors
  }
}

export function loadPairHistory(): Record<string, number> {
  try {
    const raw = localStorage.getItem(PAIR_HISTORY_KEY);
    return raw ? (JSON.parse(raw) as Record<string, number>) : {};
  } catch {
    return {};
  }
}

export function savePairHistory(history: Record<string, number>): void {
  try {
    localStorage.setItem(PAIR_HISTORY_KEY, JSON.stringify(history));
  } catch {
    // ignore
  }
}

export function loadRecentTeams(): MatchTeam[] {
  try {
    const raw = localStorage.getItem(RECENT_TEAMS_KEY);
    return raw ? (JSON.parse(raw) as MatchTeam[]) : [];
  } catch {
    return [];
  }
}

export function saveRecentTeams(teams: MatchTeam[]): void {
  try {
    localStorage.setItem(RECENT_TEAMS_KEY, JSON.stringify(teams));
  } catch {
    // ignore
  }
}

export function loadRecentReserves(): string[] {
  try {
    const raw = localStorage.getItem(RECENT_RESERVES_KEY);
    return raw ? (JSON.parse(raw) as string[]) : [];
  } catch {
    return [];
  }
}

export function saveRecentReserves(reserves: string[]): void {
  try {
    localStorage.setItem(RECENT_RESERVES_KEY, JSON.stringify(reserves));
  } catch {
    // ignore
  }
}
