import type {
  ClubConfig,
  ClubHighlights,
  DuesConfig,
  MatchSummary,
  Player,
  WeeklyDrawState,
} from '../types/models';

const OFFICIAL_MENSALISTAS = [
  'Sostinho',
  'Arthur',
  'Bruno Barbosa',
  'Bruno Henrique',
  'Kadu',
  'Heytor',
  'Ricardo',
  'Marconi',
  'Marinho',
  'Murilo',
  'Gabriel',
  'Socó',
  'Sostenes Pai',
  'Wellington',
  'Andrezinho',
  'Brito',
  'Sorriso',
  'Henryque',
  'Otavio',
  'Raul',
  'Macaxeira',
  'Pedrinho',
  'Poli',
  'Rafael',
  'Sanderson',
  'Tarcísio',
  'Tony',
  'Will',
];

export const SeedData = {
  initialPlayers(): Player[] {
    return OFFICIAL_MENSALISTAS.map((name, idx) => ({
      id: idx + 1,
      name,
      stars: 3.5,
      linkedEmail: null,
      photoUrl: null,
      goals: 0,
      assists: 0,
      wins: 0,
      draws: 0,
      losses: 0,
      paidUntilMonth: null,
      planType: 'MENSAL',
      debtorBadge: null,
      whatsapp: null,
    }));
  },

  initialHighlights(): ClubHighlights {
    return {
      id: 1,
      roundLabel: 'Rodada #1 • Sábado',
      teamOfTheWeekPhotoUrl: null,
      topScorerOfDayId: null,
      topScorerPhotoUrl: null,
      topAssistOfDayId: null,
      topAssistPhotoUrl: null,
      mvpOfDayId: null,
      mvpPhotoUrl: null,
    };
  },

  initialDrawState(): WeeklyDrawState {
    return {
      id: 1,
      stage: 'AWAITING_RELEASE',
      pollQuestion: 'Sabadou às 16h — Quem vai?',
      yesButtonText: 'Sim',
      noButtonText: 'Não',
      votes: {},
      guests: [],
      teams: [],
      reserves: [],
    };
  },

  initialMatchSummary(): MatchSummary {
    return {
      id: 1,
      sorteioId: 1,
      roundLabel: 'Rodada #1 • Sábado',
      teams: [],
      playerGoals: {},
      playerAssists: {},
      guestGoals: {},
      guestAssists: {},
      guestSnapshot: [],
      topScorerGuest: null,
      topAssistGuest: null,
      mvpGuest: null,
      finalized: false,
    };
  },

  initialClubConfig(): ClubConfig {
    return {
      id: 1,
      clubName: 'Sabadou Football Club',
      customCrestUrl: null,
      masterPassword: '123456',
    };
  },

  initialDuesConfig(): DuesConfig {
    return {
      id: 1,
      title: 'MENSALIDADE SABADOU FC',
      description:
        'Valor: R$ 40,00 | Vencimento até dia 10 de cada mês. Envie o comprovante após o pagamento.',
      pixKey: 'pix@sabadoufc.com.br',
      billingMessageTemplate:
        'Fala {nome}! Passando para lembrar que a mensalidade de {mes} do Sabadou FC está em aberto. Chave Pix: {pix}',
    };
  },
};
