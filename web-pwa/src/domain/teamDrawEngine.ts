import type {
  GuestParticipant,
  MatchSummary,
  MatchTeam,
  Player,
  PlayerRankPosition,
  RankingCategory,
} from '../types/models';

export interface DrawParticipant {
  key: string;
  name: string;
  stars: number;
  isGuest: boolean;
}

export interface DrawResult {
  teams: MatchTeam[];
  reserves: string[];
}

export interface IncompleteTeamInfo {
  totalConfirmed: number;
  completeTeams: number;
  remainder: number;
  missingForNextTeam: number;
  nextTeamCount: number;
  isExactMultiple: boolean;
  canDrawWithoutGuests: boolean;
}

const PLAYERS_PER_TEAM = 5;
const OPTIMIZATION_RESTARTS = 28;
const MAX_LOCAL_SEARCH_PASSES = 40;

function shuffle<T>(arr: T[]): T[] {
  const copy = [...arr];
  for (let i = copy.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [copy[i], copy[j]] = [copy[j], copy[i]];
  }
  return copy;
}

export const TeamDrawEngine = {
  PLAYERS_PER_TEAM,

  analyzeTeamCompletion(totalConfirmed: number): IncompleteTeamInfo {
    const safeTotal = Math.max(0, totalConfirmed);
    const completeTeams = Math.floor(safeTotal / PLAYERS_PER_TEAM);
    const remainder = safeTotal % PLAYERS_PER_TEAM;
    const missingForNextTeam = remainder === 0 ? 0 : PLAYERS_PER_TEAM - remainder;
    const nextTeamCount = remainder === 0 ? completeTeams : completeTeams + 1;
    return {
      totalConfirmed: safeTotal,
      completeTeams,
      remainder,
      missingForNextTeam,
      nextTeamCount,
      isExactMultiple: safeTotal > 0 && remainder === 0,
      canDrawWithoutGuests: completeTeams >= 1,
    };
  },

  pairKey(keyA: string, keyB: string): string {
    return keyA <= keyB ? `${keyA}|${keyB}` : `${keyB}|${keyA}`;
  },

  extractTeamPairs(teams: MatchTeam[]): Set<string> {
    const pairs = new Set<string>();
    for (const team of teams) {
      const members = team.memberKeys;
      for (let i = 0; i < members.length; i++) {
        for (let j = i + 1; j < members.length; j++) {
          pairs.add(this.pairKey(members[i], members[j]));
        }
      }
    }
    return pairs;
  },

  recordTeamsInHistory(currentHistory: Record<string, number>, teams: MatchTeam[]): Record<string, number> {
    const updated = { ...currentHistory };
    for (const pair of this.extractTeamPairs(teams)) {
      updated[pair] = (updated[pair] ?? 0) + 1;
    }
    return updated;
  },

  maxTeamAverageSpread(
    teams: MatchTeam[],
    playersById: Map<number, Player>,
    guestsById: Map<string, GuestParticipant>
  ): number {
    if (teams.length < 2) return 0;
    const averages: number[] = [];
    for (const team of teams) {
      if (team.memberKeys.length === 0) continue;
      let total = 0;
      for (const key of team.memberKeys) {
        if (key.startsWith('P:')) {
          total += playersById.get(Number(key.slice(2)))?.stars ?? 0;
        } else if (key.startsWith('G:')) {
          total += guestsById.get(key.slice(2))?.stars ?? 0;
        }
      }
      averages.push(total / team.memberKeys.length);
    }
    if (averages.length < 2) return 0;
    return Math.max(...averages) - Math.min(...averages);
  },

  generateBalancedTeams(
    confirmedPlayers: Player[],
    guests: GuestParticipant[],
    pairHistory: Record<string, number> = {},
    recentTeams: MatchTeam[] = [],
    recentReserves: Set<string> = new Set()
  ): DrawResult {
    const participants: DrawParticipant[] = [
      ...confirmedPlayers.map((p) => ({
        key: `P:${p.id}`,
        name: p.name,
        stars: p.stars,
        isGuest: false,
      })),
      ...guests.map((g) => ({
        key: `G:${g.id}`,
        name: g.name,
        stars: g.stars,
        isGuest: true,
      })),
    ];

    const teamCount = Math.floor(participants.length / PLAYERS_PER_TEAM);
    if (teamCount <= 0) {
      return { teams: [], reserves: participants.map((p) => p.key) };
    }

    const activeCount = teamCount * PLAYERS_PER_TEAM;
    let prioritized: DrawParticipant[];
    if (participants.length > activeCount && recentReserves.size > 0) {
      const prevRes = shuffle(participants.filter((p) => recentReserves.has(p.key)));
      const others = shuffle(participants.filter((p) => !recentReserves.has(p.key)));
      prioritized = [...prevRes, ...others];
    } else {
      prioritized = shuffle(participants);
    }

    const activePool = prioritized.slice(0, activeCount);
    const reservePool = prioritized.slice(activeCount).map((p) => p.key);

    if (teamCount === 1) {
      return {
        teams: [
          {
            id: 'team_1',
            name: 'Time A',
            memberKeys: activePool.map((p) => p.key),
            wins: 0,
            draws: 0,
            losses: 0,
          },
        ],
        reserves: reservePool,
      };
    }

    const targetSum = activePool.reduce((acc, p) => acc + p.stars, 0) / teamCount;
    const recentPairs = this.extractTeamPairs(recentTeams);
    const recentTeamSets = recentTeams
      .map((t) => new Set(t.memberKeys))
      .filter((s) => s.size >= 3);

    let minActivePairCount = Number.MAX_SAFE_INTEGER;
    const hasHistory = Object.keys(pairHistory).length > 0;
    if (hasHistory) {
      for (let i = 0; i < activePool.length && minActivePairCount > 0; i++) {
        for (let j = i + 1; j < activePool.length; j++) {
          const c = pairHistory[this.pairKey(activePool[i].key, activePool[j].key)] ?? 0;
          if (c < minActivePairCount) minActivePairCount = c;
          if (minActivePairCount === 0) break;
        }
      }
    }
    if (minActivePairCount === Number.MAX_SAFE_INTEGER) minActivePairCount = 0;

    const evaluateCost = (buckets: DrawParticipant[][], sums: number[]): number => {
      let minSum = Infinity;
      let maxSum = -Infinity;
      let variance = 0;
      for (const s of sums) {
        if (s < minSum) minSum = s;
        if (s > maxSum) maxSum = s;
        const d = s - targetSum;
        variance += d * d;
      }
      const maxDiff = maxSum - minSum;
      const balanceCost =
        maxDiff <= 1.0
          ? variance * 8.0
          : variance * 45.0 + (maxDiff - 1.0) * (maxDiff - 1.0) * 420.0;

      let historyCost = 0;
      let recentCost = 0;

      for (let t = 0; t < buckets.length; t++) {
        const team = buckets[t];
        for (let i = 0; i < PLAYERS_PER_TEAM; i++) {
          for (let j = i + 1; j < PLAYERS_PER_TEAM; j++) {
            const pk = this.pairKey(team[i].key, team[j].key);
            const relCount = Math.max(0, (pairHistory[pk] ?? 0) - minActivePairCount);
            if (relCount > 0) {
              historyCost += relCount * relCount * 4.5 + relCount * 2.5;
            }
            if (recentPairs.has(pk)) {
              recentCost += 18.0;
            }
          }
        }
        for (const oldSet of recentTeamSets) {
          let overlap = 0;
          for (let s = 0; s < PLAYERS_PER_TEAM; s++) {
            if (oldSet.has(team[s].key)) overlap++;
          }
          if (overlap >= 3) {
            recentCost += (overlap - 2) * 28.0;
          }
        }
      }
      return balanceCost + historyCost + recentCost;
    };

    let bestBuckets: DrawParticipant[][] | null = null;
    let bestCost = Infinity;

    for (let restart = 0; restart < OPTIMIZATION_RESTARTS; restart++) {
      const startOrder = shuffle(activePool);
      const buckets: DrawParticipant[][] = Array.from({ length: teamCount }, (_, t) =>
        startOrder.slice(t * PLAYERS_PER_TEAM, (t + 1) * PLAYERS_PER_TEAM)
      );
      const sums = buckets.map((b) => b.reduce((acc, p) => acc + p.stars, 0));
      let currentCost = evaluateCost(buckets, sums);

      for (let pass = 0; pass < MAX_LOCAL_SEARCH_PASSES; pass++) {
        let improved = false;
        for (let a = 0; a < teamCount; a++) {
          for (let b = a + 1; b < teamCount; b++) {
            for (let ia = 0; ia < PLAYERS_PER_TEAM; ia++) {
              for (let ib = 0; ib < PLAYERS_PER_TEAM; ib++) {
                const pa = buckets[a][ia];
                const pb = buckets[b][ib];
                buckets[a][ia] = pb;
                buckets[b][ib] = pa;
                const oldA = sums[a];
                const oldB = sums[b];
                sums[a] = oldA - pa.stars + pb.stars;
                sums[b] = oldB - pb.stars + pa.stars;

                const candidateCost = evaluateCost(buckets, sums);
                if (candidateCost + 1e-6 < currentCost) {
                  currentCost = candidateCost;
                  improved = true;
                } else {
                  buckets[a][ia] = pa;
                  buckets[b][ib] = pb;
                  sums[a] = oldA;
                  sums[b] = oldB;
                }
              }
            }
          }
        }
        if (!improved) break;
      }

      const jittered = currentCost + Math.random() * 1e-4;
      if (jittered < bestCost) {
        bestCost = jittered;
        bestBuckets = buckets.map((b) => [...b]);
      }
    }

    const finalBuckets = shuffle(bestBuckets ?? []);
    const letters = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ';
    const teams: MatchTeam[] = finalBuckets.map((roster, idx) => ({
      id: `team_${idx + 1}`,
      name: idx < letters.length ? `Time ${letters[idx]}` : `Time ${idx + 1}`,
      memberKeys: roster.map((p) => p.key),
      wins: 0,
      draws: 0,
      losses: 0,
    }));

    return { teams, reserves: reservePool };
  },

  valueForCategory(player: Player, category: RankingCategory): number {
    switch (category) {
      case 'GOALS':
        return player.goals;
      case 'ASSISTS':
        return player.assists;
      case 'WINS':
        return player.wins;
      case 'DRAWS':
        return player.draws;
      case 'LOSSES':
        return player.losses;
    }
  },

  rankingForCategory(players: Player[], category: RankingCategory): Array<{ position: number; player: Player }> {
    const sorted = [...players].sort((a, b) => {
      const diff = this.valueForCategory(b, category) - this.valueForCategory(a, category);
      if (diff !== 0) return diff;
      return a.name.toLowerCase().localeCompare(b.name.toLowerCase(), 'pt-BR');
    });
    let currentPos = 1;
    let prevValue: number | null = null;
    return sorted.map((player, index) => {
      const val = this.valueForCategory(player, category);
      if (prevValue !== null && val < prevValue) {
        currentPos = index + 1;
      }
      prevValue = val;
      return { position: currentPos, player };
    });
  },

  playerAllPositions(players: Player[], playerId: number): PlayerRankPosition[] {
    const cats: RankingCategory[] = ['GOALS', 'ASSISTS', 'WINS', 'DRAWS', 'LOSSES'];
    return cats.map((category) => {
      const ranked = this.rankingForCategory(players, category);
      const found = ranked.find((r) => r.player.id === playerId);
      return {
        category,
        value: found ? this.valueForCategory(found.player, category) : 0,
        position: found ? found.position : players.length,
        totalPlayers: players.length,
      };
    });
  },

  teamGoalsInRound(
    team: MatchTeam,
    playerGoals: Record<number, number>,
    guestGoals: Record<string, number> = {}
  ): number {
    return team.memberKeys.reduce((acc, key) => {
      if (key.startsWith('P:')) {
        return acc + (playerGoals[Number(key.slice(2))] ?? 0);
      }
      if (key.startsWith('G:')) {
        return acc + (guestGoals[key.slice(2)] ?? 0);
      }
      return acc;
    }, 0);
  },

  teamAproveitamentoPercent(team: MatchTeam): number {
    const games = team.wins + team.draws + team.losses;
    if (games <= 0) return 0;
    const pts = team.wins * 3 + team.draws;
    return Math.round((pts / (games * 3)) * 100);
  },

  winningTeamOfRound(summary: MatchSummary): MatchTeam | null {
    if (summary.teams.length === 0) return null;
    const hasAnyResult = summary.teams.some((t) => t.wins > 0 || t.draws > 0 || t.losses > 0);
    if (!hasAnyResult && !summary.finalized) return null;
    return [...summary.teams].sort((a, b) => {
      const ptsDiff = b.wins * 3 + b.draws - (a.wins * 3 + a.draws);
      if (ptsDiff !== 0) return ptsDiff;
      if (b.wins !== a.wins) return b.wins - a.wins;
      if (a.losses !== b.losses) return a.losses - b.losses;
      return (
        this.teamGoalsInRound(b, summary.playerGoals, summary.guestGoals) -
        this.teamGoalsInRound(a, summary.playerGoals, summary.guestGoals)
      );
    })[0];
  },

  playerTeamInRound(summary: MatchSummary, playerId: number): MatchTeam | null {
    const key = `P:${playerId}`;
    return summary.teams.find((t) => t.memberKeys.includes(key)) ?? null;
  },

  guestTeamInRound(summary: MatchSummary, guestId: string): MatchTeam | null {
    const key = `G:${guestId}`;
    return summary.teams.find((t) => t.memberKeys.includes(key)) ?? null;
  },
};
