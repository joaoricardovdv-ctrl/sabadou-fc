import type {
  ClubConfig,
  ClubHighlights,
  DrawStage,
  DuesConfig,
  MatchSummary,
  Player,
  WeeklyDrawState,
} from '../types/models';
import {
  KEY_GUESTS_META,
  KEY_HL_ASSIST,
  KEY_HL_MVP,
  KEY_HL_SCORER,
  decodeBoolMap,
  decodeGuestHighlight,
  decodeGuestIntMap,
  decodeGuests,
  decodeIntMap,
  decodeStringList,
  decodeTeams,
  encodeBoolMap,
  encodeRoundStats,
} from './jsonCodecs';

const SUPABASE_URL = (
  import.meta.env.VITE_SUPABASE_URL || 'https://ucphycdgulafgytapssh.supabase.co'
).replace(/\/+$/, '');

const SUPABASE_KEY =
  import.meta.env.VITE_SUPABASE_PUBLISHABLE_KEY ||
  'sb_publishable_wIj0pNxyQWXKVTa-nFg9EQ_shI_HTaj';

export const TABLES = {
  JOGADORES: 'pelada_jogadores',
  DESTAQUES: 'pelada_destaques',
  SORTEIOS: 'pelada_sorteios',
  SUMULAS: 'pelada_sumulas',
  CONFIG: 'pelada_config',
  MENSALIDADE_CONFIG: 'pelada_mensalidade_config',
  BUCKET: 'pelada-imagens',
} as const;

export class SupabaseApiError extends Error {
  status: number;
  constructor(status: number, message: string) {
    super(message);
    this.status = status;
  }
}

function headers(prefer?: string, contentType = 'application/json; charset=utf-8'): HeadersInit {
  const h: Record<string, string> = {
    apikey: SUPABASE_KEY,
    Authorization: `Bearer ${SUPABASE_KEY}`,
  };
  if (contentType) h['Content-Type'] = contentType;
  if (prefer) h['Prefer'] = prefer;
  return h;
}

async function requestJson<T>(path: string, init: RequestInit = {}): Promise<T> {
  const res = await fetch(`${SUPABASE_URL}${path}`, init);
  const text = await res.text();
  if (!res.ok) {
    throw new SupabaseApiError(res.status, `Supabase HTTP ${res.status}: ${text}`);
  }
  if (!text) return undefined as T;
  return JSON.parse(text) as T;
}

function nullableStr(val: unknown): string | null {
  if (typeof val !== 'string') return null;
  const t = val.trim();
  return t.length > 0 ? t : null;
}

function nullableNum(val: unknown): number | null {
  if (val === null || val === undefined) return null;
  const n = Number(val);
  return Number.isFinite(n) && n > 0 ? n : null;
}

function parsePlayer(row: Record<string, unknown>): Player {
  return {
    id: Number(row.id),
    name: String(row.nome ?? ''),
    stars: Number(row.estrelas ?? 3.5) || 3.5,
    linkedEmail: nullableStr(row.email_vinculado),
    photoUrl: nullableStr(row.foto_url),
    goals: Number(row.gols ?? 0) || 0,
    assists: Number(row.assistencias ?? 0) || 0,
    wins: Number(row.vitorias ?? 0) || 0,
    draws: Number(row.empates ?? 0) || 0,
    losses: Number(row.derrotas ?? 0) || 0,
    paidUntilMonth: nullableStr(row.pago_ate_mes),
    planType: nullableStr(row.tipo_plano) ?? 'MENSAL',
    debtorBadge: nullableStr(row.badge_devedor),
    whatsapp: nullableStr(row.whatsapp),
  };
}

function parseHighlights(row: Record<string, unknown>): ClubHighlights {
  return {
    id: Number(row.id ?? 1),
    roundLabel: String(row.rodada_label ?? 'Rodada #1 • Sábado'),
    teamOfTheWeekPhotoUrl: nullableStr(row.foto_time_url),
    topScorerOfDayId: nullableNum(row.artilheiro_id),
    topScorerPhotoUrl: nullableStr(row.foto_artilheiro_url),
    topAssistOfDayId: nullableNum(row.assistencia_id),
    topAssistPhotoUrl: nullableStr(row.foto_assistencia_url),
    mvpOfDayId: nullableNum(row.craque_id),
    mvpPhotoUrl: nullableStr(row.foto_craque_url),
  };
}

const VALID_STAGES: DrawStage[] = [
  'AWAITING_RELEASE',
  'POLL_OPEN',
  'DRAFT_TEAMS',
  'MATCH_DAY_PUBLISHED',
];

function parseDrawState(row: Record<string, unknown>): WeeklyDrawState {
  const rawStage = String(row.etapa ?? 'AWAITING_RELEASE') as DrawStage;
  const stage: DrawStage = VALID_STAGES.includes(rawStage) ? rawStage : 'AWAITING_RELEASE';
  return {
    id: Number(row.id ?? 1),
    stage,
    pollQuestion: String(row.pergunta_enquete ?? 'Sabadou às 16h — Quem vai?'),
    yesButtonText: String(row.texto_sim ?? 'Sim'),
    noButtonText: String(row.texto_nao ?? 'Não'),
    votes: decodeBoolMap(row.votos_json as Record<string, unknown> | undefined),
    guests: decodeGuests(row.convidados_json),
    teams: decodeTeams(row.times_json),
    reserves: decodeStringList(row.reservas_json),
  };
}

function parseMatchSummary(row: Record<string, unknown>): MatchSummary {
  const goalsJson = (row.gols_jogadores_json ?? {}) as Record<string, unknown>;
  const assistsJson = (row.assistencias_jogadores_json ?? {}) as Record<string, unknown>;
  return {
    id: Number(row.id ?? 1),
    sorteioId: Number(row.sorteio_id ?? 1),
    roundLabel: String(row.rodada_label ?? 'Rodada #1 • Sábado'),
    teams: decodeTeams(row.times_placares_json),
    playerGoals: decodeIntMap(goalsJson),
    playerAssists: decodeIntMap(assistsJson),
    guestGoals: decodeGuestIntMap(goalsJson),
    guestAssists: decodeGuestIntMap(assistsJson),
    guestSnapshot: decodeGuests(goalsJson[KEY_GUESTS_META]),
    topScorerGuest: decodeGuestHighlight(goalsJson[KEY_HL_SCORER]),
    topAssistGuest: decodeGuestHighlight(goalsJson[KEY_HL_ASSIST]),
    mvpGuest: decodeGuestHighlight(goalsJson[KEY_HL_MVP]),
    finalized: Boolean(row.finalizada),
  };
}

function parseClubConfig(row: Record<string, unknown>): ClubConfig {
  return {
    id: Number(row.id ?? 1),
    clubName: String(row.nome_clube ?? 'Sabadou Football Club'),
    customCrestUrl: nullableStr(row.escudo_url),
    masterPassword: String(row.senha_diretoria ?? '123456'),
  };
}

function parseDuesConfig(row: Record<string, unknown>): DuesConfig {
  return {
    id: Number(row.id ?? 1),
    title: String(row.titulo ?? 'MENSALIDADE SABADOU FC'),
    description: String(
      row.descricao ??
        'Valor: R$ 40,00 | Vencimento até dia 10 de cada mês. Envie o comprovante após o pagamento.'
    ),
    pixKey: String(row.chave_pix ?? 'pix@sabadoufc.com.br'),
    billingMessageTemplate: String(
      row.mensagem_cobranca ??
        'Fala {nome}! Passando para lembrar que a mensalidade de {mes} do Sabadou FC está em aberto. Chave Pix: {pix}'
    ),
  };
}

async function compressFileToJpegBlob(file: File): Promise<Blob> {
  return new Promise((resolve, reject) => {
    const img = new Image();
    const url = URL.createObjectURL(file);
    img.onload = () => {
      URL.revokeObjectURL(url);
      const maxDim = 1280;
      let { width, height } = img;
      if (width > maxDim || height > maxDim) {
        const ratio = Math.min(maxDim / width, maxDim / height);
        width = Math.round(width * ratio);
        height = Math.round(height * ratio);
      }
      const canvas = document.createElement('canvas');
      canvas.width = width;
      canvas.height = height;
      const ctx = canvas.getContext('2d');
      if (!ctx) {
        resolve(file);
        return;
      }
      ctx.drawImage(img, 0, 0, width, height);
      canvas.toBlob(
        (blob) => {
          if (blob) resolve(blob);
          else resolve(file);
        },
        'image/jpeg',
        0.85
      );
    };
    img.onerror = () => {
      URL.revokeObjectURL(url);
      reject(new Error('Não foi possível ler a imagem selecionada.'));
    };
    img.src = url;
  });
}

export const supabaseApi = {
  async fetchPlayers(): Promise<Player[]> {
    const rows = await requestJson<Record<string, unknown>[]>(
      `/rest/v1/${TABLES.JOGADORES}?select=*&order=nome.asc`,
      { method: 'GET', headers: headers() }
    );
    return (rows ?? []).map(parsePlayer);
  },

  async insertPlayersBatch(players: Player[]): Promise<Player[]> {
    const payload = players.map((p) => ({
      ...(p.id > 0 ? { id: p.id } : {}),
      nome: p.name,
      estrelas: p.stars,
      email_vinculado: p.linkedEmail,
      foto_url: p.photoUrl,
      gols: p.goals,
      assistencias: p.assists,
      vitorias: p.wins,
      empates: p.draws,
      derrotas: p.losses,
    }));
    const rows = await requestJson<Record<string, unknown>[]>(
      `/rest/v1/${TABLES.JOGADORES}?on_conflict=id`,
      {
        method: 'POST',
        headers: headers('resolution=ignore-duplicates,return=representation'),
        body: JSON.stringify(payload),
      }
    );
    return (rows ?? []).map(parsePlayer);
  },

  async createPlayer(name: string, stars: number, photoUrl: string | null): Promise<Player> {
    const rows = await requestJson<Record<string, unknown>[]>(`/rest/v1/${TABLES.JOGADORES}`, {
      method: 'POST',
      headers: headers('return=representation'),
      body: JSON.stringify({
        nome: name.trim(),
        estrelas: stars,
        foto_url: photoUrl,
      }),
    });
    return parsePlayer(rows[0]);
  },

  async patchPlayer(playerId: number, fields: Record<string, unknown>): Promise<void> {
    await requestJson(`/rest/v1/${TABLES.JOGADORES}?id=eq.${playerId}`, {
      method: 'PATCH',
      headers: headers('return=minimal'),
      body: JSON.stringify(fields),
    });
  },

  async fetchHighlights(): Promise<ClubHighlights | null> {
    const rows = await requestJson<Record<string, unknown>[]>(
      `/rest/v1/${TABLES.DESTAQUES}?id=eq.1&select=*`,
      { method: 'GET', headers: headers() }
    );
    return rows && rows.length > 0 ? parseHighlights(rows[0]) : null;
  },

  async upsertHighlights(h: ClubHighlights): Promise<void> {
    await requestJson(`/rest/v1/${TABLES.DESTAQUES}?on_conflict=id`, {
      method: 'POST',
      headers: headers('resolution=merge-duplicates,return=minimal'),
      body: JSON.stringify({
        id: 1,
        rodada_label: h.roundLabel,
        foto_time_url: h.teamOfTheWeekPhotoUrl,
        artilheiro_id: h.topScorerOfDayId,
        foto_artilheiro_url: h.topScorerPhotoUrl,
        assistencia_id: h.topAssistOfDayId,
        foto_assistencia_url: h.topAssistPhotoUrl,
        craque_id: h.mvpOfDayId,
        foto_craque_url: h.mvpPhotoUrl,
      }),
    });
  },

  async fetchDrawState(): Promise<WeeklyDrawState | null> {
    const rows = await requestJson<Record<string, unknown>[]>(
      `/rest/v1/${TABLES.SORTEIOS}?id=eq.1&select=*`,
      { method: 'GET', headers: headers() }
    );
    return rows && rows.length > 0 ? parseDrawState(rows[0]) : null;
  },

  async upsertDrawState(draw: WeeklyDrawState): Promise<void> {
    await requestJson(`/rest/v1/${TABLES.SORTEIOS}?on_conflict=id`, {
      method: 'POST',
      headers: headers('resolution=merge-duplicates,return=minimal'),
      body: JSON.stringify({
        id: 1,
        etapa: draw.stage,
        pergunta_enquete: draw.pollQuestion,
        texto_sim: draw.yesButtonText,
        texto_nao: draw.noButtonText,
        votos_json: encodeBoolMap(draw.votes),
        convidados_json: draw.guests,
        times_json: draw.teams,
        reservas_json: draw.reserves,
      }),
    });
  },

  async fetchMatchSummary(): Promise<MatchSummary | null> {
    const rows = await requestJson<Record<string, unknown>[]>(
      `/rest/v1/${TABLES.SUMULAS}?id=eq.1&select=*`,
      { method: 'GET', headers: headers() }
    );
    return rows && rows.length > 0 ? parseMatchSummary(rows[0]) : null;
  },

  async upsertMatchSummary(summary: MatchSummary): Promise<void> {
    await requestJson(`/rest/v1/${TABLES.SUMULAS}?on_conflict=id`, {
      method: 'POST',
      headers: headers('resolution=merge-duplicates,return=minimal'),
      body: JSON.stringify({
        id: summary.id,
        sorteio_id: summary.sorteioId,
        rodada_label: summary.roundLabel,
        times_placares_json: summary.teams,
        gols_jogadores_json: encodeRoundStats({
          playerStats: summary.playerGoals,
          guestStats: summary.guestGoals,
          guestSnapshot: summary.guestSnapshot,
          topScorerGuest: summary.topScorerGuest,
          topAssistGuest: summary.topAssistGuest,
          mvpGuest: summary.mvpGuest,
        }),
        assistencias_jogadores_json: encodeRoundStats({
          playerStats: summary.playerAssists,
          guestStats: summary.guestAssists,
        }),
        finalizada: summary.finalized,
      }),
    });
  },

  async fetchClubConfig(): Promise<ClubConfig | null> {
    const rows = await requestJson<Record<string, unknown>[]>(
      `/rest/v1/${TABLES.CONFIG}?id=eq.1&select=*`,
      { method: 'GET', headers: headers() }
    );
    return rows && rows.length > 0 ? parseClubConfig(rows[0]) : null;
  },

  async upsertClubConfig(config: ClubConfig): Promise<void> {
    await requestJson(`/rest/v1/${TABLES.CONFIG}?on_conflict=id`, {
      method: 'POST',
      headers: headers('resolution=merge-duplicates,return=minimal'),
      body: JSON.stringify({
        id: 1,
        nome_clube: config.clubName,
        escudo_url: config.customCrestUrl,
        senha_diretoria: config.masterPassword,
      }),
    });
  },

  async fetchDuesConfig(): Promise<DuesConfig | null> {
    const rows = await requestJson<Record<string, unknown>[]>(
      `/rest/v1/${TABLES.MENSALIDADE_CONFIG}?id=eq.1&select=*`,
      { method: 'GET', headers: headers() }
    );
    return rows && rows.length > 0 ? parseDuesConfig(rows[0]) : null;
  },

  async upsertDuesConfig(config: DuesConfig): Promise<void> {
    await requestJson(`/rest/v1/${TABLES.MENSALIDADE_CONFIG}?on_conflict=id`, {
      method: 'POST',
      headers: headers('resolution=merge-duplicates,return=minimal'),
      body: JSON.stringify({
        id: 1,
        titulo: config.title,
        descricao: config.description,
        chave_pix: config.pixKey,
        mensagem_cobranca: config.billingMessageTemplate,
      }),
    });
  },

  async uploadImage(file: File, folder: string, prefix: string): Promise<string> {
    const blob = await compressFileToJpegBlob(file);
    const objectPath = `${folder}/${prefix}_${Date.now()}.jpg`;
    const res = await fetch(`${SUPABASE_URL}/storage/v1/object/${TABLES.BUCKET}/${objectPath}`, {
      method: 'POST',
      headers: {
        apikey: SUPABASE_KEY,
        Authorization: `Bearer ${SUPABASE_KEY}`,
        'Content-Type': 'image/jpeg',
        'x-upsert': 'true',
      },
      body: blob,
    });
    if (!res.ok) {
      const txt = await res.text();
      throw new SupabaseApiError(res.status, `Falha no upload (${res.status}): ${txt}`);
    }
    return `${SUPABASE_URL}/storage/v1/object/public/${TABLES.BUCKET}/${objectPath}`;
  },
};
