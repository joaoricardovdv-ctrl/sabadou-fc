package com.example.domain

import com.example.data.model.GuestParticipant
import com.example.data.model.MatchSummary
import com.example.data.model.MatchTeam
import com.example.data.model.Player
import com.example.data.model.PlayerRankPosition
import com.example.data.model.RankingCategory
import kotlin.math.roundToInt
import kotlin.random.Random

data class DrawParticipant(
    val key: String, // "P:<id>" or "G:<id>"
    val name: String,
    val stars: Float,
    val isGuest: Boolean
)

data class DrawResult(
    val teams: List<MatchTeam>,
    val reserves: List<String>
)

data class IncompleteTeamInfo(
    val totalConfirmed: Int,
    val completeTeams: Int,
    val remainder: Int,
    val missingForNextTeam: Int,
    val nextTeamCount: Int
) {
    val isExactMultiple: Boolean get() = totalConfirmed > 0 && remainder == 0
    val canDrawWithoutGuests: Boolean get() = completeTeams >= 1
}

object TeamDrawEngine {

    const val PLAYERS_PER_TEAM = 5

    fun analyzeTeamCompletion(totalConfirmed: Int): IncompleteTeamInfo {
        val safeTotal = totalConfirmed.coerceAtLeast(0)
        val complete = safeTotal / PLAYERS_PER_TEAM
        val rem = safeTotal % PLAYERS_PER_TEAM
        val missing = if (rem == 0) 0 else PLAYERS_PER_TEAM - rem
        val nextTeams = if (rem == 0) complete else complete + 1
        return IncompleteTeamInfo(
            totalConfirmed = safeTotal,
            completeTeams = complete,
            remainder = rem,
            missingForNextTeam = missing,
            nextTeamCount = nextTeams
        )
    }
    private const val OPTIMIZATION_RESTARTS = 28
    private const val MAX_LOCAL_SEARCH_PASSES = 40

    fun pairKey(keyA: String, keyB: String): String {
        return if (keyA <= keyB) "$keyA|$keyB" else "$keyB|$keyA"
    }

    fun extractTeamPairs(teams: List<MatchTeam>): Set<String> {
        val pairs = mutableSetOf<String>()
        teams.forEach { team ->
            val members = team.memberKeys
            for (i in members.indices) {
                for (j in i + 1 until members.size) {
                    pairs.add(pairKey(members[i], members[j]))
                }
            }
        }
        return pairs
    }

    fun recordTeamsInHistory(
        currentHistory: Map<String, Int>,
        teams: List<MatchTeam>
    ): Map<String, Int> {
        val updated = currentHistory.toMutableMap()
        extractTeamPairs(teams).forEach { pair ->
            updated[pair] = (updated[pair] ?: 0) + 1
        }
        return updated
    }

    fun maxTeamAverageSpread(
        teams: List<MatchTeam>,
        playersById: Map<Long, Player>,
        guestsById: Map<String, GuestParticipant>
    ): Double {
        if (teams.size < 2) return 0.0
        val averages = teams.mapNotNull { team ->
            if (team.memberKeys.isEmpty()) return@mapNotNull null
            val total = team.memberKeys.sumOf { key ->
                when {
                    key.startsWith("P:") -> {
                        key.removePrefix("P:").toLongOrNull()?.let { playersById[it]?.stars?.toDouble() } ?: 0.0
                    }
                    key.startsWith("G:") -> {
                        guestsById[key.removePrefix("G:")]?.stars?.toDouble() ?: 0.0
                    }
                    else -> 0.0
                }
            }
            total / team.memberKeys.size.toDouble()
        }
        if (averages.size < 2) return 0.0
        return (averages.maxOrNull() ?: 0.0) - (averages.minOrNull() ?: 0.0)
    }

    /**
     * Generates tightly balanced teams of 5 while actively maximizing teammate variety across
     * the season and preventing repeated teams/cores between consecutive draws or re-rolls.
     */
    fun generateBalancedTeams(
        confirmedPlayers: List<Player>,
        guests: List<GuestParticipant>,
        pairHistory: Map<String, Int> = emptyMap(),
        recentTeams: List<MatchTeam> = emptyList(),
        recentReserves: Set<String> = emptySet(),
        random: Random = Random.Default
    ): DrawResult {
        val participants = buildList {
            confirmedPlayers.forEach {
                add(DrawParticipant("P:${it.id}", it.name, it.stars, isGuest = false))
            }
            guests.forEach {
                add(DrawParticipant("G:${it.id}", it.name, it.stars, isGuest = true))
            }
        }

        val teamCount = participants.size / PLAYERS_PER_TEAM
        if (teamCount <= 0) {
            return DrawResult(
                teams = emptyList(),
                reserves = participants.map { it.key }
            )
        }

        val activeCount = teamCount * PLAYERS_PER_TEAM
        // Prioritize participants who were reserves in the previous draw so nobody sits out twice in a row
        val prioritized = if (participants.size > activeCount && recentReserves.isNotEmpty()) {
            val previousReserves = participants.filter { it.key in recentReserves }.shuffled(random)
            val others = participants.filter { it.key !in recentReserves }.shuffled(random)
            previousReserves + others
        } else {
            participants.shuffled(random)
        }

        val activePool = prioritized.take(activeCount)
        val reservePool = prioritized.drop(activeCount).map { it.key }

        if (teamCount == 1) {
            return DrawResult(
                teams = listOf(
                    MatchTeam(
                        id = "team_1",
                        name = "Time A",
                        memberKeys = activePool.map { it.key }
                    )
                ),
                reserves = reservePool
            )
        }

        val targetSum = activePool.sumOf { it.stars.toDouble() } / teamCount.toDouble()
        val recentPairs = extractTeamPairs(recentTeams)
        val recentTeamSets = recentTeams
            .map { it.memberKeys.toSet() }
            .filter { it.size >= 3 }

        // Normalize pair counts against the minimum count among current active pairs so
        // history penalties stay bounded even after years of weekly rounds.
        var minActivePairCount = Int.MAX_VALUE
        if (pairHistory.isNotEmpty()) {
            for (i in activePool.indices) {
                val ki = activePool[i].key
                for (j in i + 1 until activePool.size) {
                    val c = pairHistory[pairKey(ki, activePool[j].key)] ?: 0
                    if (c < minActivePairCount) minActivePairCount = c
                    if (minActivePairCount == 0) break
                }
                if (minActivePairCount == 0) break
            }
        }
        if (minActivePairCount == Int.MAX_VALUE) minActivePairCount = 0

        var bestBuckets: List<List<DrawParticipant>>? = null
        var bestCost = Double.POSITIVE_INFINITY

        repeat(OPTIMIZATION_RESTARTS) {
            val startOrder = activePool.shuffled(random)
            val buckets = Array(teamCount) { t ->
                Array(PLAYERS_PER_TEAM) { slot ->
                    startOrder[t * PLAYERS_PER_TEAM + slot]
                }
            }
            val sums = DoubleArray(teamCount) { t ->
                var s = 0.0
                for (slot in 0 until PLAYERS_PER_TEAM) {
                    s += buckets[t][slot].stars.toDouble()
                }
                s
            }

            var currentCost = evaluatePartitionCost(
                buckets = buckets,
                sums = sums,
                targetSum = targetSum,
                pairHistory = pairHistory,
                minActivePairCount = minActivePairCount,
                recentPairs = recentPairs,
                recentTeamSets = recentTeamSets
            )

            for (pass in 0 until MAX_LOCAL_SEARCH_PASSES) {
                var improved = false
                for (a in 0 until teamCount) {
                    for (b in a + 1 until teamCount) {
                        for (ia in 0 until PLAYERS_PER_TEAM) {
                            for (ib in 0 until PLAYERS_PER_TEAM) {
                                val pa = buckets[a][ia]
                                val pb = buckets[b][ib]
                                buckets[a][ia] = pb
                                buckets[b][ib] = pa
                                val oldSumA = sums[a]
                                val oldSumB = sums[b]
                                sums[a] = oldSumA - pa.stars + pb.stars
                                sums[b] = oldSumB - pb.stars + pa.stars

                                val candidateCost = evaluatePartitionCost(
                                    buckets = buckets,
                                    sums = sums,
                                    targetSum = targetSum,
                                    pairHistory = pairHistory,
                                    minActivePairCount = minActivePairCount,
                                    recentPairs = recentPairs,
                                    recentTeamSets = recentTeamSets
                                )
                                if (candidateCost + 1e-6 < currentCost) {
                                    currentCost = candidateCost
                                    improved = true
                                } else {
                                    buckets[a][ia] = pa
                                    buckets[b][ib] = pb
                                    sums[a] = oldSumA
                                    sums[b] = oldSumB
                                }
                            }
                        }
                    }
                }
                if (!improved) break
            }

            // Tiny random tie-breaker among equal-cost optimal partitions so identical ties vary too
            val jitteredCost = currentCost + random.nextDouble(0.0, 1e-4)
            if (jitteredCost < bestCost) {
                bestCost = jitteredCost
                bestBuckets = buckets.map { it.toList() }
            }
        }

        val finalBuckets = (bestBuckets ?: emptyList()).shuffled(random)
        val teamNames = ('A'..'Z').map { "Time $it" }
        val teams = finalBuckets.mapIndexed { idx, roster ->
            val label = teamNames.getOrElse(idx) { "Time ${idx + 1}" }
            MatchTeam(
                id = "team_${idx + 1}",
                name = label,
                memberKeys = roster.map { it.key }
            )
        }

        return DrawResult(teams = teams, reserves = reservePool)
    }

    private fun evaluatePartitionCost(
        buckets: Array<Array<DrawParticipant>>,
        sums: DoubleArray,
        targetSum: Double,
        pairHistory: Map<String, Int>,
        minActivePairCount: Int,
        recentPairs: Set<String>,
        recentTeamSets: List<Set<String>>
    ): Double {
        var minSum = Double.POSITIVE_INFINITY
        var maxSum = Double.NEGATIVE_INFINITY
        var variance = 0.0
        for (sum in sums) {
            if (sum < minSum) minSum = sum
            if (sum > maxSum) maxSum = sum
            val diff = sum - targetSum
            variance += diff * diff
        }
        val maxDiff = maxSum - minSum
        // Allow <= 1.0 total star diff (<= 0.20 stars per player) gently so every star tier can mix freely;
        // enforce a steep wall beyond 1.0 total stars so teams always remain tightly balanced.
        val balanceCost = if (maxDiff <= 1.0) {
            variance * 8.0
        } else {
            val excess = maxDiff - 1.0
            variance * 45.0 + excess * excess * 420.0
        }

        var historyCost = 0.0
        var recentCost = 0.0

        for (t in buckets.indices) {
            val team = buckets[t]
            for (i in 0 until PLAYERS_PER_TEAM) {
                val ki = team[i].key
                for (j in i + 1 until PLAYERS_PER_TEAM) {
                    val pk = pairKey(ki, team[j].key)
                    val relCount = ((pairHistory[pk] ?: 0) - minActivePairCount).coerceAtLeast(0)
                    if (relCount > 0) {
                        historyCost += relCount * relCount * 4.5 + relCount * 2.5
                    }
                    if (pk in recentPairs) {
                        recentCost += 18.0
                    }
                }
            }

            if (recentTeamSets.isNotEmpty()) {
                for (oldSet in recentTeamSets) {
                    var overlap = 0
                    for (slot in 0 until PLAYERS_PER_TEAM) {
                        if (team[slot].key in oldSet) overlap++
                    }
                    if (overlap >= 3) {
                        recentCost += (overlap - 2) * 28.0
                    }
                }
            }
        }

        return balanceCost + historyCost + recentCost
    }

    fun rankingForCategory(
        players: List<Player>,
        category: RankingCategory
    ): List<Pair<Int, Player>> {
        val sorted = players.sortedWith(
            compareByDescending<Player> { valueForCategory(it, category) }
                .thenBy { it.name.lowercase() }
        )
        var currentPosition = 1
        var previousValue: Int? = null
        return sorted.mapIndexed { index, player ->
            val value = valueForCategory(player, category)
            val prev = previousValue
            if (prev != null && value < prev) {
                currentPosition = index + 1
            }
            previousValue = value
            currentPosition to player
        }
    }

    fun playerAllPositions(
        players: List<Player>,
        playerId: Long
    ): List<PlayerRankPosition> {
        return RankingCategory.entries.map { category ->
            val ranked = rankingForCategory(players, category)
            val entry = ranked.firstOrNull { it.second.id == playerId }
            val value = entry?.second?.let { valueForCategory(it, category) } ?: 0
            val position = entry?.first ?: players.size
            PlayerRankPosition(
                category = category,
                value = value,
                position = position,
                totalPlayers = players.size
            )
        }
    }

    fun valueForCategory(player: Player, category: RankingCategory): Int {
        return when (category) {
            RankingCategory.GOALS -> player.goals
            RankingCategory.ASSISTS -> player.assists
            RankingCategory.WINS -> player.wins
            RankingCategory.DRAWS -> player.draws
            RankingCategory.LOSSES -> player.losses
        }
    }

    fun teamGoalsInRound(
        team: MatchTeam,
        playerGoals: Map<Long, Int>,
        guestGoals: Map<String, Int> = emptyMap()
    ): Int {
        return team.memberKeys.sumOf { key ->
            when {
                key.startsWith("P:") -> {
                    key.removePrefix("P:").toLongOrNull()?.let { playerGoals[it] ?: 0 } ?: 0
                }
                key.startsWith("G:") -> {
                    guestGoals[key.removePrefix("G:")] ?: 0
                }
                else -> 0
            }
        }
    }

    fun teamAproveitamentoPercent(team: MatchTeam): Int {
        val games = team.wins + team.draws + team.losses
        if (games <= 0) return 0
        val earnedPoints = team.wins * 3 + team.draws
        return ((earnedPoints.toDouble() / (games * 3.0)) * 100.0).roundToInt()
    }

    fun winningTeamOfRound(summary: MatchSummary): MatchTeam? {
        if (summary.teams.isEmpty()) return null
        val hasAnyResult = summary.teams.any { it.wins > 0 || it.draws > 0 || it.losses > 0 }
        if (!hasAnyResult && !summary.finalized) return null
        return summary.teams.sortedWith(
            compareByDescending<MatchTeam> { it.wins * 3 + it.draws }
                .thenByDescending { it.wins }
                .thenBy { it.losses }
                .thenByDescending { teamGoalsInRound(it, summary.playerGoals, summary.guestGoals) }
        ).firstOrNull()
    }

    fun playerTeamInRound(summary: MatchSummary, playerId: Long): MatchTeam? {
        val key = "P:$playerId"
        return summary.teams.firstOrNull { key in it.memberKeys }
    }

    fun guestTeamInRound(summary: MatchSummary, guestId: String): MatchTeam? {
        val key = "G:$guestId"
        return summary.teams.firstOrNull { key in it.memberKeys }
    }
}
