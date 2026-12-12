import { TeamDrawEngine } from '../domain/teamDrawEngine';
import {
  RANKING_CATEGORIES,
  type ClubConfig,
  type ClubHighlights,
  type GuestParticipant,
  type HighlightDisplaySubject,
  type MatchSummary,
  type MatchTeam,
  type Player,
  type RankingCategory,
  type WeeklyGuestHighlight,
} from '../types/models';

export type ShareCategory =
  | 'TEAM_OF_THE_WEEK'
  | 'TOP_SCORER'
  | 'TOP_ASSIST'
  | 'MVP'
  | 'WEEKLY_HIGHLIGHTS'
  | 'SEASON_RANKING'
  | 'MY_STATS'
  | 'MATCH_DAY_TEAMS';

export interface ShareRowItem {
  rankOrBadge: string;
  title: string;
  trailingValue: string;
}

export interface ShareContentPayload {
  category: ShareCategory;
  badge: string;
  title: string;
  subtitle: string;
  heroPhotoUrl?: string | null;
  customCrestUrl?: string | null;
  statHighlight?: string | null;
  rows: ShareRowItem[];
  defaultCaption: string;
}

function displayNameWithTag(subject: HighlightDisplaySubject): string {
  return subject.isGuest ? `${subject.name} (Convidado)` : subject.name;
}

export const ShareContentFactory = {
  resolveHighlightSubject(
    playerId: number | null,
    guestHighlight: WeeklyGuestHighlight | null,
    playersById: Map<number, Player>,
    matchSummary: MatchSummary
  ): HighlightDisplaySubject | null {
    if (playerId !== null) {
      const player = playersById.get(playerId);
      if (!player) return null;
      return {
        name: player.name,
        photoUrl: player.photoUrl,
        stars: player.stars,
        isGuest: false,
        playerId: player.id,
        weeklyGoals: matchSummary.playerGoals[player.id] ?? 0,
        weeklyAssists: matchSummary.playerAssists[player.id] ?? 0,
      };
    }
    if (guestHighlight) {
      return {
        name: guestHighlight.name,
        photoUrl: null,
        stars: guestHighlight.stars,
        isGuest: true,
        guestId: guestHighlight.guestId,
        weeklyGoals: matchSummary.guestGoals[guestHighlight.guestId] ?? guestHighlight.goalsInRound,
        weeklyAssists:
          matchSummary.guestAssists[guestHighlight.guestId] ?? guestHighlight.assistsInRound,
      };
    }
    return null;
  },

  teamOfTheWeek(
    highlights: ClubHighlights,
    matchSummary: MatchSummary,
    clubConfig: ClubConfig,
    players: Player[]
  ): ShareContentPayload {
    const byId = new Map(players.map((p) => [p.id, p]));
    const winner = TeamDrawEngine.winningTeamOfRound(matchSummary);
    const scorer = this.resolveHighlightSubject(
      highlights.topScorerOfDayId,
      matchSummary.topScorerGuest,
      byId,
      matchSummary
    );
    const assist = this.resolveHighlightSubject(
      highlights.topAssistOfDayId,
      matchSummary.topAssistGuest,
      byId,
      matchSummary
    );
    const mvp = this.resolveHighlightSubject(
      highlights.mvpOfDayId,
      matchSummary.mvpGuest,
      byId,
      matchSummary
    );

    const winnerStats = winner
      ? `${winner.wins}V • ${winner.draws}E • ${winner.losses}D (${TeamDrawEngine.teamAproveitamentoPercent(winner)}%)`
      : null;

    const rows: ShareRowItem[] = [];
    if (winner) {
      rows.push({
        rankOrBadge: 'TIME',
        title: winner.name,
        trailingValue: `${winner.wins}V ${winner.draws}E ${winner.losses}D`,
      });
    }
    if (scorer) {
      rows.push({
        rankOrBadge: 'GOL',
        title: displayNameWithTag(scorer),
        trailingValue: `${scorer.weeklyGoals} ${scorer.weeklyGoals === 1 ? 'gol' : 'gols'}`,
      });
    }
    if (assist) {
      rows.push({
        rankOrBadge: 'ASS',
        title: displayNameWithTag(assist),
        trailingValue: `${assist.weeklyAssists} assist.`,
      });
    }
    if (mvp) {
      rows.push({
        rankOrBadge: 'MVP',
        title: displayNameWithTag(mvp),
        trailingValue:
          mvp.weeklyGoals > 0 || mvp.weeklyAssists > 0
            ? `${mvp.weeklyGoals}G • ${mvp.weeklyAssists}A`
            : 'Craque do Dia',
      });
    }

    const lines = ['🏆 TIME DA SEMANA • SABADOU FC', `📅 ${highlights.roundLabel}`];
    if (winner) {
      lines.push(`🥇 Equipe vencedora: ${winner.name}`);
      lines.push(
        `📊 Aproveitamento: ${winner.wins}V • ${winner.draws}E • ${winner.losses}D (${TeamDrawEngine.teamAproveitamentoPercent(winner)}%)`
      );
    }
    if (scorer || assist || mvp) {
      lines.push('');
      if (scorer) {
        lines.push(
          `⚽ Artilheiro da rodada: ${displayNameWithTag(scorer)} (${scorer.weeklyGoals} ${scorer.weeklyGoals === 1 ? 'gol' : 'gols'})`
        );
      }
      if (assist) {
        lines.push(
          `🎯 Assistências da rodada: ${displayNameWithTag(assist)} (${assist.weeklyAssists} assist.)`
        );
      }
      if (mvp) lines.push(`⭐ Craque do Dia: ${displayNameWithTag(mvp)}`);
    }
    lines.push('', 'Sabadou Football Club • A pelada oficial do sábado! #SabadouFC');

    return {
      category: 'TEAM_OF_THE_WEEK',
      badge: 'TIME DA SEMANA',
      title: winner?.name ?? highlights.roundLabel,
      subtitle: winner
        ? `${highlights.roundLabel} • ${clubConfig.clubName}`
        : clubConfig.clubName,
      heroPhotoUrl: highlights.teamOfTheWeekPhotoUrl,
      customCrestUrl: clubConfig.customCrestUrl,
      statHighlight: winnerStats ?? 'ELENCO DESTAQUE',
      rows,
      defaultCaption: lines.join('\n'),
    };
  },

  playerHighlight(params: {
    category: ShareCategory;
    badge: string;
    player: Player | null;
    customHighlightPhotoUrl: string | null;
    highlights: ClubHighlights;
    matchSummary: MatchSummary;
    clubConfig: ClubConfig;
    guestHighlight?: WeeklyGuestHighlight | null;
  }): ShareContentPayload {
    const {
      category,
      badge,
      player,
      customHighlightPhotoUrl,
      highlights,
      matchSummary,
      clubConfig,
      guestHighlight,
    } = params;

    const subject: HighlightDisplaySubject | null = player
      ? {
          name: player.name,
          photoUrl: player.photoUrl,
          stars: player.stars,
          isGuest: false,
          playerId: player.id,
          weeklyGoals: matchSummary.playerGoals[player.id] ?? 0,
          weeklyAssists: matchSummary.playerAssists[player.id] ?? 0,
        }
      : guestHighlight
        ? {
            name: guestHighlight.name,
            photoUrl: null,
            stars: guestHighlight.stars,
            isGuest: true,
            guestId: guestHighlight.guestId,
            weeklyGoals:
              matchSummary.guestGoals[guestHighlight.guestId] ?? guestHighlight.goalsInRound,
            weeklyAssists:
              matchSummary.guestAssists[guestHighlight.guestId] ?? guestHighlight.assistsInRound,
          }
        : null;

    const name = subject?.name ?? 'A definir';
    const g = subject?.weeklyGoals ?? 0;
    const a = subject?.weeklyAssists ?? 0;
    const team = subject?.playerId
      ? TeamDrawEngine.playerTeamInRound(matchSummary, subject.playerId)
      : subject?.guestId
        ? TeamDrawEngine.guestTeamInRound(matchSummary, subject.guestId)
        : null;

    const statHighlight =
      category === 'TOP_SCORER'
        ? `${g} ${g === 1 ? 'GOL NA RODADA' : 'GOLS NA RODADA'}`
        : category === 'TOP_ASSIST'
          ? `${a} ${a === 1 ? 'ASSISTÊNCIA NA RODADA' : 'ASSISTÊNCIAS NA RODADA'}`
          : g > 0 || a > 0
            ? `${g}G • ${a}A NA RODADA`
            : `CRAQUE DA RODADA • ★ ${(subject?.stars ?? 0).toFixed(1)}`;

    const rows: ShareRowItem[] = [];
    if (subject) {
      if (category === 'TOP_ASSIST') {
        rows.push({ rankOrBadge: 'ASS', title: 'Assistências na rodada', trailingValue: String(a) });
        rows.push({ rankOrBadge: 'GOLS', title: 'Gols na rodada', trailingValue: String(g) });
      } else {
        rows.push({ rankOrBadge: 'GOLS', title: 'Gols na rodada', trailingValue: String(g) });
        rows.push({ rankOrBadge: 'ASS', title: 'Assistências na rodada', trailingValue: String(a) });
      }
      if (team) {
        rows.push({
          rankOrBadge: 'TIME',
          title: team.name,
          trailingValue: `${team.wins}V ${team.draws}E ${team.losses}D`,
        });
      }
      if (subject.isGuest) {
        rows.push({ rankOrBadge: 'CONV', title: 'Participação', trailingValue: 'Convidado da rodada' });
      }
    }

    const emoji = category === 'TOP_SCORER' ? '⚽🔥' : category === 'TOP_ASSIST' ? '🎯👟' : '🏆⭐';
    const captionName = subject?.isGuest ? `${name} (Convidado)` : name;
    const lines = [`${emoji} ${badge} • SABADOU FC`, `📅 ${highlights.roundLabel}`, `👤 ${captionName}`];
    if (subject) {
      lines.push(
        `📊 Na rodada: ${g} ${g === 1 ? 'gol' : 'gols'} • ${a} ${a === 1 ? 'assistência' : 'assistências'}`
      );
      if (team) lines.push(`👕 ${team.name}: ${team.wins}V • ${team.draws}E • ${team.losses}D`);
    }
    lines.push('', 'Mais um sábado de resenha e futebol! #SabadouFC');

    return {
      category,
      badge,
      title: name,
      subtitle: subject?.isGuest
        ? `Convidado • ${highlights.roundLabel} • ${clubConfig.clubName}`
        : `${highlights.roundLabel} • ${clubConfig.clubName}`,
      heroPhotoUrl: customHighlightPhotoUrl ?? subject?.photoUrl,
      customCrestUrl: clubConfig.customCrestUrl,
      statHighlight,
      rows,
      defaultCaption: lines.join('\n'),
    };
  },

  weeklyHighlightsOverview(
    highlights: ClubHighlights,
    matchSummary: MatchSummary,
    clubConfig: ClubConfig,
    players: Player[]
  ): ShareContentPayload {
    const byId = new Map(players.map((p) => [p.id, p]));
    const winner = TeamDrawEngine.winningTeamOfRound(matchSummary);
    const scorer = this.resolveHighlightSubject(
      highlights.topScorerOfDayId,
      matchSummary.topScorerGuest,
      byId,
      matchSummary
    );
    const assist = this.resolveHighlightSubject(
      highlights.topAssistOfDayId,
      matchSummary.topAssistGuest,
      byId,
      matchSummary
    );
    const mvp = this.resolveHighlightSubject(
      highlights.mvpOfDayId,
      matchSummary.mvpGuest,
      byId,
      matchSummary
    );

    const rows: ShareRowItem[] = [];
    if (winner) {
      rows.push({
        rankOrBadge: 'TIME',
        title: winner.name,
        trailingValue: `${winner.wins}V ${winner.draws}E ${winner.losses}D`,
      });
    }
    rows.push({
      rankOrBadge: 'ART',
      title: scorer ? displayNameWithTag(scorer) : 'A definir',
      trailingValue: `${scorer?.weeklyGoals ?? 0} ${(scorer?.weeklyGoals ?? 0) === 1 ? 'gol' : 'gols'}`,
    });
    rows.push({
      rankOrBadge: 'ASS',
      title: assist ? displayNameWithTag(assist) : 'A definir',
      trailingValue: `${assist?.weeklyAssists ?? 0} assist.`,
    });
    rows.push({
      rankOrBadge: 'MVP',
      title: mvp ? displayNameWithTag(mvp) : 'A definir',
      trailingValue:
        mvp && (mvp.weeklyGoals > 0 || mvp.weeklyAssists > 0)
          ? `${mvp.weeklyGoals}G • ${mvp.weeklyAssists}A`
          : `★ ${(mvp?.stars ?? 0).toFixed(1)}`,
    });

    const lines = [
      '📣 DESTAQUES DA SEMANA • SABADOU FC',
      `📅 ${highlights.roundLabel}`,
      '',
    ];
    if (winner) {
      lines.push(`🏆 Time da Semana: ${winner.name} (${winner.wins}V • ${winner.draws}E • ${winner.losses}D)`);
    }
    lines.push(
      `⚽ Artilheiro da rodada: ${scorer ? displayNameWithTag(scorer) : 'A definir'} (${scorer?.weeklyGoals ?? 0} ${(scorer?.weeklyGoals ?? 0) === 1 ? 'gol' : 'gols'})`
    );
    lines.push(
      `🎯 Assistências da rodada: ${assist ? displayNameWithTag(assist) : 'A definir'} (${assist?.weeklyAssists ?? 0} assist.)`
    );
    lines.push(`⭐ Craque do Dia: ${mvp ? displayNameWithTag(mvp) : 'A definir'}`);
    lines.push('', 'Confira o resumo completo no app Sabadou FC! #SabadouFC');

    return {
      category: 'WEEKLY_HIGHLIGHTS',
      badge: 'DESTAQUES DA SEMANA',
      title: highlights.roundLabel,
      subtitle: clubConfig.clubName,
      heroPhotoUrl:
        highlights.teamOfTheWeekPhotoUrl ?? highlights.mvpPhotoUrl ?? highlights.topScorerPhotoUrl,
      customCrestUrl: clubConfig.customCrestUrl,
      statHighlight: winner
        ? `${winner.name}: ${winner.wins}V • ${winner.draws}E • ${winner.losses}D`
        : 'RESUMO DA RODADA',
      rows,
      defaultCaption: lines.join('\n'),
    };
  },

  seasonRanking(
    category: RankingCategory,
    players: Player[],
    clubConfig: ClubConfig
  ): ShareContentPayload {
    const meta = RANKING_CATEGORIES[category];
    const top5 = TeamDrawEngine.rankingForCategory(players, category).slice(0, 5);
    const rows: ShareRowItem[] = top5.map(({ position, player }) => {
      const v = TeamDrawEngine.valueForCategory(player, category);
      return {
        rankOrBadge: `${position}º`,
        title: player.name,
        trailingValue: `${v} ${v === 1 ? meta.shortUnit : meta.pluralUnit}`,
      };
    });
    const lines = [`📊 RANKING DE ${meta.title.toUpperCase()} • SABADOU FC`, ''];
    for (const { position, player } of top5) {
      const v = TeamDrawEngine.valueForCategory(player, category);
      const medal = position === 1 ? '🥇' : position === 2 ? '🥈' : position === 3 ? '🥉' : `${position}º`;
      lines.push(`${medal} ${player.name} — ${v} ${v === 1 ? meta.shortUnit : meta.pluralUnit}`);
    }
    lines.push('', 'Temporada oficial • #SabadouFC');

    return {
      category: 'SEASON_RANKING',
      badge: 'RANKING OFICIAL',
      title: meta.title,
      subtitle: `${clubConfig.clubName} • Temporada`,
      heroPhotoUrl: top5[0]?.player.photoUrl,
      customCrestUrl: clubConfig.customCrestUrl,
      statHighlight: `TOP ${top5.length} DA TEMPORADA`,
      rows,
      defaultCaption: lines.join('\n'),
    };
  },

  myStats(player: Player, allPlayers: Player[], clubConfig: ClubConfig): ShareContentPayload {
    const positions = TeamDrawEngine.playerAllPositions(allPlayers, player.id);
    const rows: ShareRowItem[] = positions.map((pos) => ({
      rankOrBadge: `${pos.position}º`,
      title: RANKING_CATEGORIES[pos.category].title,
      trailingValue: `${pos.value} ${RANKING_CATEGORIES[pos.category].shortUnit}`,
    }));
    const lines = [
      '⚡ MEU DESEMPENHO • SABADOU FC',
      `👤 ${player.name} (★ ${player.stars.toFixed(1)})`,
      '',
      ...positions.map(
        (pos) => `• ${RANKING_CATEGORIES[pos.category].title}: ${pos.value} (${pos.position}º lugar)`
      ),
      '',
      'Bora pra próxima pelada! #SabadouFC',
    ];
    return {
      category: 'MY_STATS',
      badge: 'MINHA TEMPORADA',
      title: player.name,
      subtitle: clubConfig.clubName,
      heroPhotoUrl: player.photoUrl,
      customCrestUrl: clubConfig.customCrestUrl,
      statHighlight: `${player.goals}G • ${player.assists}A • ${player.wins}V`,
      rows,
      defaultCaption: lines.join('\n'),
    };
  },

  matchDayTeams(
    matchSummary: MatchSummary,
    teams: MatchTeam[],
    players: Player[],
    clubConfig: ClubConfig,
    guests: GuestParticipant[] = []
  ): ShareContentPayload {
    const byId = new Map(players.map((p) => [p.id, p]));
    const guestsById = new Map([...matchSummary.guestSnapshot, ...guests].map((g) => [g.id, g]));
    const rows: ShareRowItem[] = teams.slice(0, 5).map((team) => {
      const previewNames = team.memberKeys
        .slice(0, 2)
        .map((k) => {
          if (k.startsWith('P:')) return byId.get(Number(k.slice(2)))?.name.split(' ')[0];
          if (k.startsWith('G:')) return guestsById.get(k.slice(2))?.name.split(' ')[0];
          return undefined;
        })
        .filter(Boolean)
        .join(', ');
      return {
        rankOrBadge: `${team.memberKeys.length} JOG`,
        title: previewNames ? `${team.name} (${previewNames}...)` : team.name,
        trailingValue: `${team.wins}V ${team.draws}E ${team.losses}D`,
      };
    });

    const lines = ['⚽ TIMES DA RODADA • SABADOU FC', `📅 ${matchSummary.roundLabel}`, ''];
    for (const team of teams) {
      lines.push(`👕 ${team.name} (${team.wins}V / ${team.draws}E / ${team.losses}D)`);
      const names = team.memberKeys
        .map((k) => {
          if (k.startsWith('P:')) return byId.get(Number(k.slice(2)))?.name;
          if (k.startsWith('G:')) return `${guestsById.get(k.slice(2))?.name ?? 'Convidado'} (Convidado)`;
          return undefined;
        })
        .filter(Boolean);
      if (names.length > 0) lines.push(`   ${names.join(' • ')}`);
    }
    lines.push('', 'Bom jogo a todos! #SabadouFC');

    return {
      category: 'MATCH_DAY_TEAMS',
      badge: matchSummary.finalized ? 'SÚMULA OFICIAL' : 'TIMES SORTEADOS',
      title: matchSummary.roundLabel,
      subtitle: clubConfig.clubName,
      heroPhotoUrl: null,
      customCrestUrl: clubConfig.customCrestUrl,
      statHighlight: `${teams.length} EQUIPES ESCALADAS`,
      rows,
      defaultCaption: lines.join('\n'),
    };
  },
};
