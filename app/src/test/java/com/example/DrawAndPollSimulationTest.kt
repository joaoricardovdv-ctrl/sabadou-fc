package com.example

import com.example.data.local.SeedData
import com.example.data.model.GuestParticipant
import com.example.data.model.MatchTeam
import com.example.data.model.Player
import com.example.domain.TeamDrawEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DrawAndPollSimulationTest {

    private fun drawSignature(teams: List<MatchTeam>): String =
        teams.map { it.memberKeys.sorted().joinToString(",") }
            .sorted()
            .joinToString("||")

    private fun allPlayerPairs(players: List<Player>): Set<String> {
        val pairs = mutableSetOf<String>()
        for (i in players.indices) {
            for (j in i + 1 until players.size) {
                pairs.add(TeamDrawEngine.pairKey("P:${players[i].id}", "P:${players[j].id}"))
            }
        }
        return pairs
    }

    private fun variedStarPool20(): List<Player> {
        val starLevels = listOf(
            5.0f, 4.5f, 4.5f, 4.5f, 4.0f, 4.0f, 4.0f, 4.0f, 3.5f, 3.5f,
            3.5f, 3.5f, 3.5f, 3.0f, 3.0f, 3.0f, 3.0f, 2.5f, 2.5f, 2.5f
        )
        return SeedData.initialPlayers().take(20).mapIndexed { idx, p ->
            p.copy(stars = starLevels[idx])
        }
    }

    @Test
    fun `52 week full-year simulation achieves 100 percent pair coverage with tight balance and zero repeats`() {
        val players = variedStarPool20()
        val playersById = players.associateBy { it.id }
        val expectedPairs = allPlayerPairs(players)
        val rng = Random(20260512)

        var history = emptyMap<String, Int>()
        var recentTeams = emptyList<MatchTeam>()
        val uniqueDraws = mutableSetOf<String>()
        var maxSpread = 0.0
        var weekAllPairsCovered = -1
        var consecutiveExactTeamRepeats = 0

        for (week in 1..52) {
            val result = TeamDrawEngine.generateBalancedTeams(
                confirmedPlayers = players,
                guests = emptyList(),
                pairHistory = history,
                recentTeams = recentTeams,
                random = rng
            )

            assertEquals(4, result.teams.size)
            assertTrue(result.reserves.isEmpty())
            assertTrue(result.teams.all { it.memberKeys.size == 5 })

            val sig = drawSignature(result.teams)
            assertTrue("Duplicate full draw occurred at week $week", uniqueDraws.add(sig))

            // Ensure no single exact 5-man team repeats in consecutive weeks
            val prevTeamSets = recentTeams.map { it.memberKeys.toSet() }.toSet()
            result.teams.forEach { team ->
                if (team.memberKeys.toSet() in prevTeamSets) {
                    consecutiveExactTeamRepeats++
                }
            }

            val spread = TeamDrawEngine.maxTeamAverageSpread(result.teams, playersById, emptyMap())
            if (spread > maxSpread) maxSpread = spread
            assertTrue("Week $week spread too high: $spread", spread <= 0.30 + 1e-9)

            history = TeamDrawEngine.recordTeamsInHistory(history, result.teams)
            recentTeams = result.teams

            if (weekAllPairsCovered == -1 && expectedPairs.all { (history[it] ?: 0) >= 1 }) {
                weekAllPairsCovered = week
            }
        }

        val neverPaired = expectedPairs.count { (history[it] ?: 0) == 0 }
        val minPairCount = expectedPairs.minOf { history[it] ?: 0 }
        val maxPairCount = expectedPairs.maxOf { history[it] ?: 0 }

        // Verify top-star pairs (5.0 & 4.5) and lower-star pairs (2.5 & 2.5) all played together!
        val topStars = players.filter { it.stars >= 4.5f }
        val lowStars = players.filter { it.stars <= 2.5f }
        for (i in topStars.indices) {
            for (j in i + 1 until topStars.size) {
                val pk = TeamDrawEngine.pairKey("P:${topStars[i].id}", "P:${topStars[j].id}")
                assertTrue("Top star pair $pk never played together!", (history[pk] ?: 0) >= 1)
            }
        }
        for (i in lowStars.indices) {
            for (j in i + 1 until lowStars.size) {
                val pk = TeamDrawEngine.pairKey("P:${lowStars[i].id}", "P:${lowStars[j].id}")
                assertTrue("Low star pair $pk never played together!", (history[pk] ?: 0) >= 1)
            }
        }

        println(
            "SIM_52W_RESULT: uniqueDraws=${uniqueDraws.size}/52, maxSpread=$maxSpread, " +
                "neverPaired=$neverPaired/190, weekAllCovered=$weekAllPairsCovered, " +
                "minPairCount=$minPairCount, maxPairCount=$maxPairCount, " +
                "consecutiveExactRepeats=$consecutiveExactTeamRepeats"
        )

        assertEquals("Every pair must play together at least once in a year", 0, neverPaired)
        assertTrue("Expected 100% coverage within half a year (<= 26 weeks), got $weekAllPairsCovered", weekAllPairsCovered in 1..26)
        assertTrue("Even rarest pair should play at least twice in 52 weeks, got $minPairCount", minPairCount >= 2)
        assertEquals("No exact 5-player team should repeat back-to-back", 0, consecutiveExactTeamRepeats)
        assertTrue("Max pair repetitions should stay fair (<= 18), got $maxPairCount", maxPairCount <= 18)
    }

    @Test
    fun `52 week variable attendance with guests covers 100 percent of pairs and rotates reserves fairly`() {
        val players = variedStarPool20()
        val playersById = players.associateBy { it.id }
        val expectedPairs = allPlayerPairs(players)
        val rng = Random(998877)

        var history = emptyMap<String, Int>()
        var recentTeams = emptyList<MatchTeam>()
        var recentReserves = emptySet<String>()
        var maxSpread = 0.0
        var backToBackReserveViolations = 0

        for (week in 1..52) {
            // Simulate realistic ~80% attendance (14 to 20 regulars) + 0 to 2 guests
            val attendanceCount = rng.nextInt(14, 21)
            val confirmed = players.shuffled(rng).take(attendanceCount)
            val guestCount = rng.nextInt(0, 3)
            val guests = List(guestCount) { idx ->
                GuestParticipant("g_${week}_$idx", "Convidado $idx", listOf(2.5f, 3.0f, 3.5f, 4.0f).random(rng))
            }
            val guestsById = guests.associateBy { it.id }

            val result = TeamDrawEngine.generateBalancedTeams(
                confirmedPlayers = confirmed,
                guests = guests,
                pairHistory = history,
                recentTeams = recentTeams,
                recentReserves = recentReserves,
                random = rng
            )

            val total = confirmed.size + guests.size
            assertEquals(total / 5, result.teams.size)
            assertEquals(total % 5, result.reserves.size)

            // Nobody who was reserve last week (and showed up this week) should be reserve again
            val activeConfirmedKeys = confirmed.map { "P:${it.id}" }.toSet()
            val returningReserves = recentReserves.intersect(activeConfirmedKeys)
            if (returningReserves.size <= result.teams.size * 5) {
                backToBackReserveViolations += result.reserves.count { it in returningReserves }
            }

            val spread = TeamDrawEngine.maxTeamAverageSpread(result.teams, playersById, guestsById)
            if (spread > maxSpread) maxSpread = spread
            assertTrue("Variable week $week spread too high: $spread", spread <= 0.40 + 1e-9)

            history = TeamDrawEngine.recordTeamsInHistory(history, result.teams)
            recentTeams = result.teams
            recentReserves = result.reserves.toSet()
        }

        val neverPaired = expectedPairs.count { (history[it] ?: 0) == 0 }
        println(
            "SIM_VARIABLE_52W: maxSpread=$maxSpread, neverPaired=$neverPaired/190, " +
                "backToBackReserves=$backToBackReserveViolations"
        )

        assertEquals("Even with variable attendance, all 190 pairs should play together within a year", 0, neverPaired)
        assertEquals("Returning reserves should never be benched twice in a row", 0, backToBackReserveViolations)
    }

    @Test
    fun `clicking Refazer 10 times consecutively produces fresh distinct balanced draws`() {
        val players = variedStarPool20()
        val playersById = players.associateBy { it.id }
        val rng = Random(4242)

        var previousTeams = emptyList<MatchTeam>()
        val signatures = mutableSetOf<String>()

        repeat(10) { attempt ->
            val result = TeamDrawEngine.generateBalancedTeams(
                confirmedPlayers = players,
                guests = emptyList(),
                recentTeams = previousTeams,
                random = rng
            )
            val sig = drawSignature(result.teams)
            if (previousTeams.isNotEmpty()) {
                assertNotEquals("Refazer #$attempt repeated the exact same draw!", drawSignature(previousTeams), sig)
            }
            signatures.add(sig)

            val spread = TeamDrawEngine.maxTeamAverageSpread(result.teams, playersById, emptyMap())
            assertTrue("Refazer #$attempt unbalanced: $spread", spread <= 0.30 + 1e-9)
            previousTeams = result.teams
        }

        assertEquals("All 10 Refazer drafts should be unique", 10, signatures.size)
    }

    @Test
    fun `draw engine works cleanly across 10, 15, 18, 20, 25 and 28 participants`() {
        val starsCycle = listOf(5.0f, 4.5f, 4.0f, 3.5f, 3.0f, 2.5f)
        val pool28 = SeedData.initialPlayers().mapIndexed { idx, p ->
            p.copy(stars = starsCycle[idx % starsCycle.size])
        }
        assertEquals(28, pool28.size)

        listOf(10, 15, 18, 20, 25, 28).forEach { count ->
            val slice = pool28.take(count)
            val byId = slice.associateBy { it.id }
            val result = TeamDrawEngine.generateBalancedTeams(slice, emptyList(), random = Random(count))

            assertEquals(count / 5, result.teams.size)
            assertEquals(count % 5, result.reserves.size)
            assertTrue(result.teams.all { it.memberKeys.size == 5 })

            val allKeys = result.teams.flatMap { it.memberKeys } + result.reserves
            assertEquals(count, allKeys.toSet().size)

            val spread = TeamDrawEngine.maxTeamAverageSpread(result.teams, byId, emptyMap())
            assertTrue("Count=$count spread=$spread exceeded 0.35", spread <= 0.35 + 1e-9)
        }
    }
}
