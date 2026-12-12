export type SessionRole = 'NONE' | 'DIRECTOR' | 'PLAYER';

export type DrawStage =
  | 'AWAITING_RELEASE'
  | 'POLL_OPEN'
  | 'DRAFT_TEAMS'
  | 'MATCH_DAY_PUBLISHED';

export type AppThemeMode = 'CLASSIC_SABADOU' | 'DARK_GRAPHITE' | 'LIGHT';

export type RankingCategory = 'GOALS' | 'ASSISTS' | 'WINS' | 'DRAWS' | 'LOSSES';

export interface RankingCategoryMeta {
  key: RankingCategory;
  title: string;
  shortUnit: string;
  pluralUnit: string;
}

export const RANKING_CATEGORIES: Record<RankingCategory, RankingCategoryMeta> = {
  GOALS: { key: 'GOALS', title: 'Artilharia', shortUnit: 'gol', pluralUnit: 'gols' },
  ASSISTS: { key: 'ASSISTS', title: 'Assistências', shortUnit: 'assist.', pluralUnit: 'assist.' },
  WINS: { key: 'WINS', title: 'Vitórias', shortUnit: 'vit.', pluralUnit: 'vitórias' },
  DRAWS: { key: 'DRAWS', title: 'Empates', shortUnit: 'emp.', pluralUnit: 'empates' },
  LOSSES: { key: 'LOSSES', title: 'Derrotas', shortUnit: 'der.', pluralUnit: 'derrotas' },
};

export type AppDestination =
  | 'HOME'
  | 'PLAYERS'
  | 'GOALS'
  | 'ASSISTS'
  | 'WINS'
  | 'LOSSES'
  | 'DRAWS'
  | 'DRAW_MATCH'
  | 'MATCH_SUMMARY'
  | 'DUES'
  | 'SETTINGS';

export const DESTINATION_LABELS: Record<AppDestination, string> = {
  HOME: 'Home',
  PLAYERS: 'Jogadores',
  GOALS: 'Artilharia',
  ASSISTS: 'Assistências',
  WINS: 'Vitórias',
  LOSSES: 'Derrotas',
  DRAWS: 'Empates',
  DRAW_MATCH: 'Sorteio',
  MATCH_SUMMARY: 'Súmula',
  DUES: 'Mensalidades',
  SETTINGS: 'Configurações',
};

export interface Player {
  id: number;
  name: string;
  stars: number;
  linkedEmail: string | null;
  photoUrl: string | null;
  goals: number;
  assists: number;
  wins: number;
  draws: number;
  losses: number;
  paidUntilMonth: string | null;
  planType: string;
  debtorBadge: string | null;
  whatsapp: string | null;
}

export interface ClubHighlights {
  id: number;
  roundLabel: string;
  teamOfTheWeekPhotoUrl: string | null;
  topScorerOfDayId: number | null;
  topScorerPhotoUrl: string | null;
  topAssistOfDayId: number | null;
  topAssistPhotoUrl: string | null;
  mvpOfDayId: number | null;
  mvpPhotoUrl: string | null;
}

export interface GuestParticipant {
  id: string;
  name: string;
  stars: number;
}

export interface MatchTeam {
  id: string;
  name: string;
  memberKeys: string[]; // "P:<playerId>" or "G:<guestId>"
  wins: number;
  draws: number;
  losses: number;
}

export interface WeeklyDrawState {
  id: number;
  stage: DrawStage;
  pollQuestion: string;
  yesButtonText: string;
  noButtonText: string;
  votes: Record<number, boolean>;
  guests: GuestParticipant[];
  teams: MatchTeam[];
  reserves: string[];
}

export interface WeeklyGuestHighlight {
  guestId: string;
  name: string;
  stars: number;
  goalsInRound: number;
  assistsInRound: number;
}

export interface HighlightDisplaySubject {
  name: string;
  photoUrl: string | null;
  stars: number;
  isGuest: boolean;
  playerId?: number;
  guestId?: string;
  weeklyGoals: number;
  weeklyAssists: number;
}

export interface MatchSummary {
  id: number;
  sorteioId: number;
  roundLabel: string;
  teams: MatchTeam[];
  playerGoals: Record<number, number>;
  playerAssists: Record<number, number>;
  guestGoals: Record<string, number>;
  guestAssists: Record<string, number>;
  guestSnapshot: GuestParticipant[];
  topScorerGuest: WeeklyGuestHighlight | null;
  topAssistGuest: WeeklyGuestHighlight | null;
  mvpGuest: WeeklyGuestHighlight | null;
  finalized: boolean;
}

export interface ClubConfig {
  id: number;
  clubName: string;
  customCrestUrl: string | null;
  masterPassword: string;
}

export interface DuesConfig {
  id: number;
  title: string;
  description: string;
  pixKey: string;
  billingMessageTemplate: string;
}

export interface PlayerRankPosition {
  category: RankingCategory;
  value: number;
  position: number;
  totalPlayers: number;
}

export interface NotificationSettings {
  notifyPollOpened: boolean;
  notifyTeamsPublished: boolean;
  notifyPostRoundSummary: boolean;
  channelPush: boolean;
  channelEmail: boolean;
  channelWhatsapp: boolean;
  whatsappNumber: string;
}

export interface UserSessionState {
  role: SessionRole;
  loggedInPlayerId: number | null;
  themeMode: AppThemeMode;
  failedDirectorAttempts: number;
  directorLockoutUntilMs: number;
  notifications: NotificationSettings;
  seenTeamsSignature: string;
  dismissedPollSignature: string;
  dismissedDuesPopupSignature: string;
}

export type HomePopupState =
  | { type: 'NONE' }
  | { type: 'UNVOTED_POLL'; signature: string; question: string; confirmedCount: number }
  | {
      type: 'TEAMS_DRAWN_UNSEEN';
      signature: string;
      roundLabel: string;
      playerTeamName: string | null;
      teamsCount: number;
    }
  | {
      type: 'PLAYER_DUES_PENDING';
      signature: string;
      monthLabel: string;
      pixKey: string;
      debtorBadge: string | null;
    }
  | {
      type: 'DIRECTOR_DUES_PENDING';
      signature: string;
      monthLabel: string;
      pendingCount: number;
      totalCount: number;
    };
