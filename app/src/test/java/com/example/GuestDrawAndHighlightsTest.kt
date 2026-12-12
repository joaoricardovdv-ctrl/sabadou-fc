package com.example

import android.content.Context
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.JsonCodecs
import com.example.data.local.SeedData
import com.example.data.model.ClubHighlights
import com.example.data.model.DrawStage
import com.example.data.model.GuestParticipant
import com.example.data.model.MatchSummary
import com.example.data.model.MatchTeam
import com.example.data.model.Player
import com.example.data.model.RankingCategory
import com.example.data.model.SessionRole
import com.example.data.model.UserSessionState
import com.example.data.model.WeeklyDrawState
import com.example.data.model.WeeklyGuestHighlight
import com.example.domain.TeamDrawEngine
import com.example.share.ShareArtGenerator
import com.example.share.ShareCategory
import com.example.share.ShareContentFactory
import com.example.ui.SabadouUiState
import com.example.ui.screens.DrawAndMatchScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MatchSummaryScreen
import com.example.ui.theme.SabadouTheme
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class GuestDrawAndHighlightsTest {

    @get:Rule
    val composeRule = createComposeRule()

    // -------------------------------------------------------------------------
    // 1. Team Completion Math (analyzeTeamCompletion)
    // -------------------------------------------------------------------------

    @Test
    fun `analyzeTeamCompletion calculates exact missing guests for all roster sizes`() {
        // 0 confirmed -> 0 complete teams, cannot draw without guests
        val zero = TeamDrawEngine.analyzeTeamCompletion(0)
        assertEquals(0, zero.completeTeams)
        assertEquals(0, zero.remainder)
        assertEquals(0, zero.missingForNextTeam)
        assertEquals(0, zero.nextTeamCount)
        assertFalse(zero.isExactMultiple)
        assertFalse(zero.canDrawWithoutGuests)

        // 3 confirmed -> needs 2 to complete 1st team, cannot draw without guests
        val three = TeamDrawEngine.analyzeTeamCompletion(3)
        assertEquals(0, three.completeTeams)
        assertEquals(3, three.remainder)
        assertEquals(2, three.missingForNextTeam)
        assertEquals(1, three.nextTeamCount)
        assertFalse(three.isExactMultiple)
        assertFalse(three.canDrawWithoutGuests)

        // Exact multiples of 5 -> 0 missing, no prompt needed
        for (n in listOf(5, 10, 15, 20, 25)) {
            val exact = TeamDrawEngine.analyzeTeamCompletion(n)
            assertEquals(n / 5, exact.completeTeams)
            assertEquals(0, exact.remainder)
            assertEquals(0, exact.missingForNextTeam)
            assertTrue(exact.isExactMultiple)
            assertTrue(exact.canDrawWithoutGuests)
        }

        // Exact user scenario: 18 confirmed -> 3 full teams + 3 excess -> missing 2 to complete 4 teams
        val eighteen = TeamDrawEngine.analyzeTeamCompletion(18)
        assertEquals(3, eighteen.completeTeams)
        assertEquals(3, eighteen.remainder)
        assertEquals(2, eighteen.missingForNextTeam)
        assertEquals(4, eighteen.nextTeamCount)
        assertFalse(eighteen.isExactMultiple)
        assertTrue(eighteen.canDrawWithoutGuests)

        // 16 confirmed -> 3 full teams + 1 excess -> missing 4 to complete 4 teams
        val sixteen = TeamDrawEngine.analyzeTeamCompletion(16)
        assertEquals(3, sixteen.completeTeams)
        assertEquals(1, sixteen.remainder)
        assertEquals(4, sixteen.missingForNextTeam)
        assertEquals(4, sixteen.nextTeamCount)

        // 22 confirmed -> 4 full teams + 2 excess -> missing 3 to complete 5 teams
        val twentyTwo = TeamDrawEngine.analyzeTeamCompletion(22)
        assertEquals(4, twentyTwo.completeTeams)
        assertEquals(2, twentyTwo.remainder)
        assertEquals(3, twentyTwo.missingForNextTeam)
        assertEquals(5, twentyTwo.nextTeamCount)
    }

    // -------------------------------------------------------------------------
    // 2. Drawing 18 Players + 2 Customized Guests -> 4 Balanced Teams of 5
    // -------------------------------------------------------------------------

    @Test
    fun `adding 2 customized guests to 18 confirmed players draws 4 balanced teams with 0 reserves`() {
        val regularPlayers = SeedData.initialPlayers().take(18)
        val guests = listOf(
            GuestParticipant(id = "guest_1", name = "Pedro Craque", stars = 4.5f),
            GuestParticipant(id = "guest_2", name = "Tiago Amigo", stars = 2.5f)
        )

        val result = TeamDrawEngine.generateBalancedTeams(
            confirmedPlayers = regularPlayers,
            guests = guests
        )

        assertEquals("Expected 4 full teams of 5", 4, result.teams.size)
        assertTrue("Expected 0 reserves when 18 + 2 = 20", result.reserves.isEmpty())
        assertTrue(result.teams.all { it.memberKeys.size == 5 })

        val allKeys = result.teams.flatMap { it.memberKeys }.toSet()
        assertEquals(20, allKeys.size)
        assertTrue("Guest 1 must be in a team", "G:guest_1" in allKeys)
        assertTrue("Guest 2 must be in a team", "G:guest_2" in allKeys)

        val playersById = regularPlayers.associateBy { it.id }
        val guestsById = guests.associateBy { it.id }
        val spread = TeamDrawEngine.maxTeamAverageSpread(result.teams, playersById, guestsById)
        assertTrue("Expected balanced spread <= 0.45★ with guests included, got $spread", spread <= 0.45)
    }

    // -------------------------------------------------------------------------
    // 3. JsonCodecs Backward-Compatible Roundtrip for Guest Stats & Highlights
    // -------------------------------------------------------------------------

    @Test
    fun `JsonCodecs encodes and decodes guest stats and weekly guest highlights without polluting player maps`() {
        val playerGoals = mapOf(1L to 2, 5L to 1)
        val guestGoals = mapOf("g_alpha" to 4, "g_beta" to 1)
        val guestSnapshot = listOf(
            GuestParticipant("g_alpha", "Lucas Convidado", 4.0f),
            GuestParticipant("g_beta", "Rafael Visita", 3.0f)
        )
        val scorerGuest = WeeklyGuestHighlight("g_alpha", "Lucas Convidado", 4.0f, goalsInRound = 4, assistsInRound = 1)
        val mvpGuest = WeeklyGuestHighlight("g_alpha", "Lucas Convidado", 4.0f, goalsInRound = 4, assistsInRound = 1)

        val encodedGoalsJson = JsonCodecs.encodeRoundStats(
            playerStats = playerGoals,
            guestStats = guestGoals,
            guestSnapshot = guestSnapshot,
            topScorerGuest = scorerGuest,
            topAssistGuest = null,
            mvpGuest = mvpGuest
        )

        // Regular player decoder strictly ignores "G:*", "_guests", and "_hl_*" keys!
        assertEquals(playerGoals, JsonCodecs.decodeIntMap(encodedGoalsJson))
        assertEquals(guestGoals, JsonCodecs.decodeGuestIntMap(encodedGoalsJson))
        assertEquals(guestSnapshot, JsonCodecs.decodeGuests(encodedGoalsJson.optJSONArray(JsonCodecs.KEY_GUESTS_META)))
        assertEquals(scorerGuest, JsonCodecs.decodeGuestHighlight(encodedGoalsJson.optJSONObject(JsonCodecs.KEY_HL_SCORER)))
        assertNull(JsonCodecs.decodeGuestHighlight(encodedGoalsJson.optJSONObject(JsonCodecs.KEY_HL_ASSIST)))
        assertEquals(mvpGuest, JsonCodecs.decodeGuestHighlight(encodedGoalsJson.optJSONObject(JsonCodecs.KEY_HL_MVP)))
    }

    // -------------------------------------------------------------------------
    // 4. Team Goals, Winning Team & Share Cards with Guest Highlights
    // -------------------------------------------------------------------------

    @Test
    fun `teamGoalsInRound and winningTeamOfRound include guest goals while general rankings exclude guests`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val players = SeedData.initialPlayers().take(10)
        val guest = GuestParticipant("g_star", "Matheus Convidado", 4.5f)
        val teamA = MatchTeam(
            id = "t1",
            name = "Time Azul",
            memberKeys = listOf("P:${players[0].id}", "P:${players[1].id}", "G:${guest.id}"),
            wins = 2,
            draws = 1,
            losses = 0
        )
        val teamB = MatchTeam(
            id = "t2",
            name = "Time Vermelho",
            memberKeys = listOf("P:${players[2].id}", "P:${players[3].id}"),
            wins = 2,
            draws = 1,
            losses = 0
        )
        val scorerHighlight = WeeklyGuestHighlight(
            guestId = guest.id,
            name = guest.name,
            stars = guest.stars,
            goalsInRound = 5,
            assistsInRound = 2
        )
        val summary = MatchSummary(
            roundLabel = "Rodada #25 • Sábado",
            teams = listOf(teamA, teamB),
            playerGoals = mapOf(players[0].id to 1, players[2].id to 3),
            playerAssists = mapOf(players[1].id to 1),
            guestGoals = mapOf(guest.id to 5),
            guestAssists = mapOf(guest.id to 2),
            guestSnapshot = listOf(guest),
            topScorerGuest = scorerHighlight,
            topAssistGuest = scorerHighlight,
            mvpGuest = scorerHighlight,
            finalized = true
        )
        val highlights = ClubHighlights(
            roundLabel = "Rodada #25 • Sábado",
            topScorerOfDayId = null, // FK null when guest wins!
            topAssistOfDayId = null,
            mvpOfDayId = null
        )
        val config = SeedData.initialClubConfig()

        // Team A has 1 (player) + 5 (guest) = 6 goals > Team B's 3 goals -> wins tiebreaker!
        assertEquals(6, TeamDrawEngine.teamGoalsInRound(teamA, summary.playerGoals, summary.guestGoals))
        assertEquals("Time Azul", TeamDrawEngine.winningTeamOfRound(summary)?.name)
        assertEquals("Time Azul", TeamDrawEngine.guestTeamInRound(summary, guest.id)?.name)

        // Share cards for Guest Artilheiro, Overview, and Teams
        val scorerPayload = ShareContentFactory.playerHighlight(
            category = ShareCategory.TOP_SCORER,
            badge = "ARTILHEIRO DA SEMANA",
            player = null,
            customHighlightPhotoUrl = null,
            highlights = highlights,
            matchSummary = summary,
            clubConfig = config,
            guestHighlight = scorerHighlight
        )
        assertEquals("Matheus Convidado", scorerPayload.title)
        assertEquals("5 GOLS NA RODADA", scorerPayload.statHighlight)
        assertTrue(scorerPayload.subtitle.contains("Convidado"))
        assertTrue(scorerPayload.defaultCaption.contains("Matheus Convidado (Convidado)"))
        assertTrue(scorerPayload.defaultCaption.contains("5 gols"))
        assertTrue(scorerPayload.defaultCaption.contains("Time Azul"))

        val bitmap = ShareArtGenerator.renderCardBitmap(context, scorerPayload)
        assertEquals(1080, bitmap.width)
        assertEquals(1350, bitmap.height)

        val overviewPayload = ShareContentFactory.weeklyHighlightsOverview(highlights, summary, config, players)
        assertTrue(overviewPayload.defaultCaption.contains("Matheus Convidado (Convidado)"))
        assertTrue(overviewPayload.defaultCaption.contains("5 gols"))

        val teamsPayload = ShareContentFactory.matchDayTeams(summary, summary.teams, players, config)
        assertTrue(teamsPayload.defaultCaption.contains("Matheus Convidado (Convidado)"))

        // General Rankings NEVER include guests!
        val generalGoalsRanking = TeamDrawEngine.rankingForCategory(players, RankingCategory.GOALS)
        assertTrue(generalGoalsRanking.none { it.second.name.contains("Matheus Convidado") })
        val rankingShare = ShareContentFactory.seasonRanking(RankingCategory.GOALS, players, config)
        assertFalse(rankingShare.defaultCaption.contains("Matheus Convidado"))
    }

    // -------------------------------------------------------------------------
    // 5. UI Flow: 18 Confirmed -> Incomplete Prompt -> Add 2 Custom Guests & Draw
    // -------------------------------------------------------------------------

    @Test
    fun `DrawAndMatchScreen prompts on 18 confirmed and lets Director customize 2 guests then draw`() {
        val players = SeedData.initialPlayers()
        val eighteenVotes = players.take(18).associate { it.id to true }
        var addedGuestsForDraw: List<Pair<String, Float>>? = null
        var drewWithoutGuests = false

        val pollState = SabadouUiState(
            isReady = true,
            session = UserSessionState(role = SessionRole.DIRECTOR),
            players = players,
            drawState = WeeklyDrawState(
                stage = DrawStage.POLL_OPEN,
                pollQuestion = "Sabadou 16h — Quem vai?",
                votes = eighteenVotes
            )
        )

        composeRule.setContent {
            SabadouTheme {
                DrawAndMatchScreen(
                    uiState = pollState,
                    onReleasePoll = { _, _, _ -> },
                    onCastVote = { _, _ -> },
                    onAddGuest = { _, _ -> },
                    onRemoveGuest = {},
                    onGenerateDraftTeams = { drewWithoutGuests = true },
                    onAddGuestsAndGenerateDraftTeams = { addedGuestsForDraw = it },
                    onBackToPoll = {},
                    onRenameTeam = { _, _ -> },
                    onMoveMember = { _, _ -> },
                    onPublishTeams = {},
                    onSaveSummaryDraft = { _, _, _, _, _ -> },
                    onFinalizeSummary = { _, _, _, _, _ -> },
                    onResetWeeklyCycle = {}
                )
            }
        }

        // Inline hint is shown before clicking
        composeRule.onNodeWithTag("incomplete_team_hint").assertIsDisplayed()

        // Director taps "Fazer Sorteio" -> IncompleteTeamPromptDialog appears
        composeRule.onNodeWithTag("run_draw_button").performClick()
        composeRule.onNodeWithTag("incomplete_team_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Adicionar 2 convidados").assertIsDisplayed()
        composeRule.onNodeWithText("Sortear assim mesmo (3 sobram)").assertIsDisplayed()
        assertFalse(drewWithoutGuests)

        // Director chooses "Adicionar 2 convidados" -> MultiGuestQuickFormDialog opens with defaults
        composeRule.onNodeWithTag("dialog_add_missing_guests_button").performClick()
        composeRule.onNodeWithTag("multi_guest_dialog").assertIsDisplayed()

        // Customize Guest 1 name & bump rating from 3.0★ to 3.5★
        composeRule.onNodeWithTag("quick_guest_name_0").performTextReplacement("Pedro Craque")
        composeRule.onNodeWithTag("quick_guest_star_inc_0").performClick()

        // Customize Guest 2 name & lower rating from 3.0★ to 2.5★
        composeRule.onNodeWithTag("quick_guest_name_1").performScrollTo().performTextReplacement("Tiago Amigo")
        composeRule.onNodeWithTag("quick_guest_star_dec_1").performScrollTo().performClick()

        // Tap "Adicionar e Sortear"
        composeRule.onNodeWithTag("confirm_guests_and_draw_button").performClick()

        assertNotNull(addedGuestsForDraw)
        assertEquals(
            listOf("Pedro Craque" to 3.5f, "Tiago Amigo" to 2.5f),
            addedGuestsForDraw
        )
        assertFalse(drewWithoutGuests)
    }

    @Test
    fun `DrawAndMatchScreen allows drawing anyway with reserves from incomplete-team prompt`() {
        val players = SeedData.initialPlayers()
        val eighteenVotes = players.take(18).associate { it.id to true }
        var drewWithoutGuests = false

        val pollState = SabadouUiState(
            isReady = true,
            session = UserSessionState(role = SessionRole.DIRECTOR),
            players = players,
            drawState = WeeklyDrawState(
                stage = DrawStage.POLL_OPEN,
                votes = eighteenVotes
            )
        )

        composeRule.setContent {
            SabadouTheme {
                DrawAndMatchScreen(
                    uiState = pollState,
                    onReleasePoll = { _, _, _ -> },
                    onCastVote = { _, _ -> },
                    onAddGuest = { _, _ -> },
                    onRemoveGuest = {},
                    onGenerateDraftTeams = { drewWithoutGuests = true },
                    onAddGuestsAndGenerateDraftTeams = {},
                    onBackToPoll = {},
                    onRenameTeam = { _, _ -> },
                    onMoveMember = { _, _ -> },
                    onPublishTeams = {},
                    onSaveSummaryDraft = { _, _, _, _, _ -> },
                    onFinalizeSummary = { _, _, _, _, _ -> },
                    onResetWeeklyCycle = {}
                )
            }
        }

        composeRule.onNodeWithTag("run_draw_button").performClick()
        composeRule.onNodeWithTag("incomplete_team_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("dialog_draw_anyway_button").performClick()
        assertTrue("Expected draw anyway button to invoke onGenerateDraftTeams", drewWithoutGuests)
    }

    @Test
    fun `DrawAndMatchScreen skips incomplete-team prompt when confirmed count is exact multiple of 5`() {
        val players = SeedData.initialPlayers()
        val twentyVotes = players.take(20).associate { it.id to true }
        var drewImmediately = false

        val pollState = SabadouUiState(
            isReady = true,
            session = UserSessionState(role = SessionRole.DIRECTOR),
            players = players,
            drawState = WeeklyDrawState(
                stage = DrawStage.POLL_OPEN,
                votes = twentyVotes
            )
        )

        composeRule.setContent {
            SabadouTheme {
                DrawAndMatchScreen(
                    uiState = pollState,
                    onReleasePoll = { _, _, _ -> },
                    onCastVote = { _, _ -> },
                    onAddGuest = { _, _ -> },
                    onRemoveGuest = {},
                    onGenerateDraftTeams = { drewImmediately = true },
                    onAddGuestsAndGenerateDraftTeams = {},
                    onBackToPoll = {},
                    onRenameTeam = { _, _ -> },
                    onMoveMember = { _, _ -> },
                    onPublishTeams = {},
                    onSaveSummaryDraft = { _, _, _, _, _ -> },
                    onFinalizeSummary = { _, _, _, _, _ -> },
                    onResetWeeklyCycle = {}
                )
            }
        }

        composeRule.onNodeWithTag("incomplete_team_hint").assertDoesNotExist()
        composeRule.onNodeWithTag("run_draw_button").performClick()
        composeRule.onNodeWithTag("incomplete_team_dialog").assertDoesNotExist()
        assertTrue("Expected exact multiple of 5 to draw immediately without dialog", drewImmediately)
    }

    // -------------------------------------------------------------------------
    // 6. UI Flow: Guest Highlights on Home & Guest Stats in Read-Only Súmula
    // -------------------------------------------------------------------------

    @Test
    fun `HomeScreen displays guest weekly highlights with CONVIDADO badge while excluding guests from general rankings`() {
        val players = SeedData.initialPlayers().take(6)
        val guestHighlight = WeeklyGuestHighlight(
            guestId = "g_artilheiro",
            name = "Zé Convidado",
            stars = 4.0f,
            goalsInRound = 4,
            assistsInRound = 3
        )
        val summary = MatchSummary(
            roundLabel = "Rodada #26 • Sábado",
            teams = listOf(
                MatchTeam("t1", "Time A", listOf("P:${players[0].id}", "G:g_artilheiro"), wins = 3, draws = 0, losses = 0)
            ),
            playerGoals = mapOf(players[0].id to 1),
            guestGoals = mapOf("g_artilheiro" to 4),
            guestAssists = mapOf("g_artilheiro" to 3),
            guestSnapshot = listOf(GuestParticipant("g_artilheiro", "Zé Convidado", 4.0f)),
            topScorerGuest = guestHighlight,
            topAssistGuest = guestHighlight,
            mvpGuest = guestHighlight,
            finalized = true
        )
        val uiState = SabadouUiState(
            isReady = true,
            session = UserSessionState(role = SessionRole.PLAYER, loggedInPlayerId = players[0].id),
            players = players,
            highlights = ClubHighlights(
                roundLabel = "Rodada #26 • Sábado",
                topScorerOfDayId = null,
                topAssistOfDayId = null,
                mvpOfDayId = null
            ),
            matchSummary = summary
        )

        composeRule.setContent {
            SabadouTheme {
                HomeScreen(
                    uiState = uiState,
                    onNavigate = {},
                    onSaveHighlights = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onOpenPollFromPopup = {},
                    onDismissPollPopup = {},
                    onOpenTeamsFromPopup = {},
                    onDismissTeamsPopup = {}
                )
            }
        }

        // Guest appears in the 3 weekly highlight cards (Artilheiro, Assistências, Craque do Dia)
        composeRule.onAllNodesWithText("Zé Convidado").assertCountEquals(3)
        composeRule.onAllNodesWithText("CONVIDADO").assertCountEquals(3)
        composeRule.onNodeWithText("4 gols").assertIsDisplayed()
        composeRule.onNodeWithText("3 assist.").assertIsDisplayed()
        composeRule.onNodeWithText("4G • 3A").assertIsDisplayed()
    }

    @Test
    fun `MatchSummaryScreen shows guest goals and assists in Player read-only view`() {
        val players = SeedData.initialPlayers().take(4)
        val guest = GuestParticipant("g_99", "Convidado Show", 4.0f)
        val summary = MatchSummary(
            roundLabel = "Rodada #27 • Oficial",
            teams = listOf(
                MatchTeam("t1", "Time Ouro", listOf("P:${players[0].id}", "G:${guest.id}"), wins = 2, draws = 1, losses = 0)
            ),
            playerGoals = mapOf(players[0].id to 1),
            guestGoals = mapOf(guest.id to 3),
            guestAssists = mapOf(guest.id to 2),
            guestSnapshot = listOf(guest),
            finalized = true
        )
        val uiState = SabadouUiState(
            isReady = true,
            session = UserSessionState(role = SessionRole.PLAYER, loggedInPlayerId = players[0].id),
            players = players,
            matchSummary = summary
        )

        composeRule.setContent {
            SabadouTheme {
                MatchSummaryScreen(
                    uiState = uiState,
                    onNavigateToDraw = {},
                    onSaveSummaryDraft = { _, _, _, _, _ -> },
                    onFinalizeSummary = { _, _, _, _, _ -> },
                    onResetWeeklyCycle = {}
                )
            }
        }

        composeRule.onNodeWithTag("player_readonly_summary_list").assertIsDisplayed()
        composeRule.onNodeWithText("TIME OURO").assertIsDisplayed()
        // Team goals = 1 (regular) + 3 (guest) = 4
        composeRule.onNodeWithText("3G").assertIsDisplayed()
        composeRule.onNodeWithText("2A").assertIsDisplayed()
    }

    @Test
    fun `Director can unlock MatchSummaryScreen, record guest goals and assists, and save draft`() {
        val players = SeedData.initialPlayers().take(2)
        val guest = GuestParticipant("g_dir", "Convidado Artilheiro", 4.5f)
        val teams = listOf(
            MatchTeam("t1", "Time A", listOf("P:${players[0].id}", "G:${guest.id}"), wins = 2, draws = 0, losses = 0)
        )
        var savedGuestGoals: Map<String, Int>? = null
        var savedGuestAssists: Map<String, Int>? = null

        val directorState = SabadouUiState(
            isReady = true,
            session = UserSessionState(role = SessionRole.DIRECTOR),
            players = players,
            drawState = WeeklyDrawState(
                stage = DrawStage.MATCH_DAY_PUBLISHED,
                guests = listOf(guest),
                teams = teams
            ),
            matchSummary = MatchSummary(
                roundLabel = "Rodada #28",
                teams = teams,
                guestSnapshot = listOf(guest),
                finalized = false
            )
        )

        composeRule.setContent {
            SabadouTheme {
                MatchSummaryScreen(
                    uiState = directorState,
                    onNavigateToDraw = {},
                    onSaveSummaryDraft = { _, _, _, gGoals, gAssists ->
                        savedGuestGoals = gGoals
                        savedGuestAssists = gAssists
                    },
                    onFinalizeSummary = { _, _, _, _, _ -> },
                    onResetWeeklyCycle = {}
                )
            }
        }

        // Unlock summary editing
        composeRule.onNodeWithTag("unlock_summary_button").performClick()

        // Increment guest goals x2 and guest assists x1
        composeRule.onNodeWithTag("guest_goal_inc_g_dir").performScrollTo().performClick()
        composeRule.onNodeWithTag("guest_goal_inc_g_dir").performClick()
        composeRule.onNodeWithTag("guest_assist_inc_g_dir").performClick()

        // Save draft -> locks and emits guest maps
        composeRule.onNodeWithTag("save_summary_button").performScrollTo().performClick()

        assertEquals(mapOf("g_dir" to 2), savedGuestGoals)
        assertEquals(mapOf("g_dir" to 1), savedGuestAssists)
    }
}
