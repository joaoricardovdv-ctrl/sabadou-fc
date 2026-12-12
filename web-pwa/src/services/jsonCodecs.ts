import type { GuestParticipant, MatchTeam, WeeklyGuestHighlight } from '../types/models';

export const KEY_GUESTS_META = '_guests_meta';
export const KEY_HL_SCORER = '_hl_scorer';
export const KEY_HL_ASSIST = '_hl_assist';
export const KEY_HL_MVP = '_hl_mvp';

export function decodeBoolMap(obj: Record<string, unknown> | null | undefined): Record<number, boolean> {
  const result: Record<number, boolean> = {};
  if (!obj || typeof obj !== 'object') return result;
  for (const [k, v] of Object.entries(obj)) {
    const id = Number(k);
    if (Number.isInteger(id) && id > 0) {
      result[id] = Boolean(v);
    }
  }
  return result;
}

export function encodeBoolMap(map: Record<number, boolean>): Record<string, boolean> {
  const out: Record<string, boolean> = {};
  for (const [k, v] of Object.entries(map)) {
    out[String(k)] = Boolean(v);
  }
  return out;
}

export function decodeIntMap(obj: Record<string, unknown> | null | undefined): Record<number, number> {
  const result: Record<number, number> = {};
  if (!obj || typeof obj !== 'object') return result;
  for (const [k, v] of Object.entries(obj)) {
    if (/^\d+$/.test(k)) {
      const id = Number(k);
      const val = Number(v);
      if (Number.isFinite(val)) result[id] = Math.max(0, Math.trunc(val));
    }
  }
  return result;
}

export function decodeGuestIntMap(obj: Record<string, unknown> | null | undefined): Record<string, number> {
  const result: Record<string, number> = {};
  if (!obj || typeof obj !== 'object') return result;
  for (const [k, v] of Object.entries(obj)) {
    if (k.startsWith('G:')) {
      const guestId = k.slice(2);
      const val = Number(v);
      if (guestId && Number.isFinite(val)) {
        result[guestId] = Math.max(0, Math.trunc(val));
      }
    }
  }
  return result;
}

export function encodeRoundStats(params: {
  playerStats: Record<number, number>;
  guestStats: Record<string, number>;
  guestSnapshot?: GuestParticipant[];
  topScorerGuest?: WeeklyGuestHighlight | null;
  topAssistGuest?: WeeklyGuestHighlight | null;
  mvpGuest?: WeeklyGuestHighlight | null;
}): Record<string, unknown> {
  const out: Record<string, unknown> = {};
  for (const [k, v] of Object.entries(params.playerStats)) {
    out[String(k)] = Math.max(0, Math.trunc(v));
  }
  for (const [guestId, val] of Object.entries(params.guestStats)) {
    if (guestId && val > 0) {
      out[`G:${guestId}`] = Math.trunc(val);
    }
  }
  if (params.guestSnapshot && params.guestSnapshot.length > 0) {
    out[KEY_GUESTS_META] = params.guestSnapshot.map((g) => ({
      id: g.id,
      name: g.name,
      stars: g.stars,
    }));
  }
  if (params.topScorerGuest) out[KEY_HL_SCORER] = params.topScorerGuest;
  if (params.topAssistGuest) out[KEY_HL_ASSIST] = params.topAssistGuest;
  if (params.mvpGuest) out[KEY_HL_MVP] = params.mvpGuest;
  return out;
}

export function decodeGuestHighlight(raw: unknown): WeeklyGuestHighlight | null {
  if (!raw || typeof raw !== 'object') return null;
  const obj = raw as Record<string, unknown>;
  const guestId = typeof obj.guestId === 'string' ? obj.guestId : '';
  const name = typeof obj.name === 'string' ? obj.name : '';
  if (!guestId || !name) return null;
  return {
    guestId,
    name,
    stars: typeof obj.stars === 'number' ? obj.stars : 3.0,
    goalsInRound: typeof obj.goalsInRound === 'number' ? obj.goalsInRound : 0,
    assistsInRound: typeof obj.assistsInRound === 'number' ? obj.assistsInRound : 0,
  };
}

export function decodeGuests(raw: unknown): GuestParticipant[] {
  if (!Array.isArray(raw)) return [];
  return raw
    .filter((item): item is Record<string, unknown> => Boolean(item && typeof item === 'object'))
    .map((obj) => ({
      id: String(obj.id ?? ''),
      name: String(obj.name ?? ''),
      stars: Number(obj.stars ?? 3.0) || 3.0,
    }))
    .filter((g) => g.id.length > 0);
}

export function decodeTeams(raw: unknown): MatchTeam[] {
  if (!Array.isArray(raw)) return [];
  return raw
    .filter((item): item is Record<string, unknown> => Boolean(item && typeof item === 'object'))
    .map((obj) => ({
      id: String(obj.id ?? ''),
      name: String(obj.name ?? ''),
      memberKeys: Array.isArray(obj.memberKeys)
        ? obj.memberKeys.map((k) => String(k)).filter(Boolean)
        : [],
      wins: Number(obj.wins ?? 0) || 0,
      draws: Number(obj.draws ?? 0) || 0,
      losses: Number(obj.losses ?? 0) || 0,
    }))
    .filter((t) => t.id.length > 0);
}

export function decodeStringList(raw: unknown): string[] {
  if (!Array.isArray(raw)) return [];
  return raw.map((x) => String(x)).filter(Boolean);
}
