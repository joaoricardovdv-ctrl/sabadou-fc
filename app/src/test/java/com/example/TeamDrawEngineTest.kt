package com.example

import com.example.data.local.SeedData
import com.example.data.model.GuestParticipant
import com.example.data.model.RankingCategory
import com.example.domain.TeamDrawEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TeamDrawEngineTest {

    @Test
    fun `20 players form 4 balanced teams of 5 with 0 reserves`() {
        val starLevels = listOf(5.0f, 4.5f, 4.5f, 4.5f, 4.0f, 4.0f, 4.0f, 4.0f, 3.5f, 3.5f, 3.5f, 3.5f, 3.5f, 3.0f, 3.0f, 3.0f, 3.0f, 2.5f, 2.5f, 2.5f)
        val players = SeedData.initialPlayers().take(20).mapIndexed { idx, p ->
            p.copy(stars = starLevels[idx])
        }
        val result = TeamDrawEngine.generateBalancedTeams(players, emptyList())

        assertEquals(4, result.teams.size)
        assertTrue(result.reserves.isEmpty())
        assertTrue(result.teams.all { it.memberKeys.size == 5 })

        val avgs = result.teams.map { team ->
            team.memberKeys.sumOf { key ->
                val id = key.removePrefix("P:").toLong()
                players.first { it.id == id }.stars.toDouble()
            } / 5.0
        }
        val spread = (avgs.maxOrNull() ?: 0.0) - (avgs.minOrNull() ?: 0.0)
        assertTrue("Expected tight star balance, got spread=$spread", spread <= 0.4)
    }

    @Test
    fun `all 28 official mensalistas form 5 balanced teams of 5 and 3 reserves`() {
        val players = SeedData.initialPlayers()
        assertEquals(28, players.size)
        val result = TeamDrawEngine.generateBalancedTeams(players, emptyList())

        assertEquals(5, result.teams.size)
        assertEquals(3, result.reserves.size)
        assertTrue(result.teams.all { it.memberKeys.size == 5 })
    }

    @Test
    fun `16 players plus 2 guests form 3 teams of 5 and 3 reserves`() {
        val players = SeedData.initialPlayers().take(16)
        val guests = listOf(
            GuestParticipant("g1", "Convidado 1", 4.0f),
            GuestParticipant("g2", "Convidado 2", 3.0f)
        )
        val result = TeamDrawEngine.generateBalancedTeams(players, guests)

        assertEquals(3, result.teams.size)
        assertEquals(3, result.reserves.size)
        assertTrue(result.teams.all { it.memberKeys.size == 5 })
    }

    @Test
    fun `playerAllPositions computes accurate descending ranking positions`() {
        val players = SeedData.initialPlayers().mapIndexed { idx, p ->
            p.copy(goals = 28 - idx)
        }
        val positions = TeamDrawEngine.playerAllPositions(players, 1L)
        val goalsRank = positions.first { it.category == RankingCategory.GOALS }

        assertEquals(28, goalsRank.value)
        assertEquals(1, goalsRank.position)
    }
}
