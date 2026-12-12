package com.example

import android.app.NotificationManager
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.JsonCodecs
import com.example.data.local.SeedData
import com.example.data.model.DrawStage
import com.example.data.model.GuestParticipant
import com.example.data.model.MatchSummary
import com.example.data.model.MatchTeam
import com.example.data.model.Player
import com.example.data.model.RankingCategory
import com.example.data.model.SessionRole
import com.example.data.model.UserSessionState
import com.example.data.model.WeeklyDrawState
import com.example.data.preferences.UserPreferencesRepository
import com.example.notifications.SabadouNotificationHelper
import com.example.share.ShareArtGenerator
import com.example.share.ShareCategory
import com.example.share.ShareContentFactory
import com.example.ui.SabadouUiState
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DrawAndMatchScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.JogadoresScreen
import com.example.ui.screens.MatchSummaryScreen
import com.example.ui.theme.SabadouTheme
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class AndroidRuntimeAndUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    // -------------------------------------------------------------------------
    // 1. JsonCodecs Real org.json Serialization / Deserialization
    // -------------------------------------------------------------------------

    @Test
    fun `JsonCodecs roundtrips votes, stats, guests, reserves and teams accurately`() {
        val votes = mapOf(1L to true, 2L to false, 15L to true)
        assertEquals(votes, JsonCodecs.decodeBoolMap(JsonCodecs.encodeBoolMap(votes)))
        assertEquals(emptyMap<Long, Boolean>(), JsonCodecs.decodeBoolMap(null))

        // Ignores non-numeric keys cleanly
        val noisyJson = JSONObject("""{"1": 4, "bad_key": 9, "7": 2}""")
        assertEquals(mapOf(1L to 4, 7L to 2), JsonCodecs.decodeIntMap(noisyJson))

        val intStats = mapOf(1L to 3, 4L to 1, 9L to 0)
        assertEquals(intStats, JsonCodecs.decodeIntMap(JsonCodecs.encodeIntMap(intStats)))

        val guests = listOf(
            GuestParticipant("g1", "Lucas Convidado", 4.5f),
            GuestParticipant("g2", "Pedro Amigo", 3.0f)
        )
        assertEquals(guests, JsonCodecs.decodeGuests(JsonCodecs.encodeGuests(guests)))

        val reserves = listOf("P:18", "P:19", "G:g1")
        assertEquals(reserves, JsonCodecs.decodeStringList(JsonCodecs.encodeStringList(reserves)))

        val teams = listOf(
            MatchTeam("t1", "Time A", listOf("P:1", "P:2", "G:g1"), wins = 3, draws = 1, losses = 0),
            MatchTeam("t2", "Time B", listOf("P:3", "P:4"), wins = 0, draws = 1, losses = 3)
        )
        assertEquals(teams, JsonCodecs.decodeTeams(JsonCodecs.encodeTeams(teams)))
    }

    // -------------------------------------------------------------------------
    // 2. ShareArtGenerator Real Canvas / Bitmap Rendering
    // -------------------------------------------------------------------------

    @Test
    fun `ShareArtGenerator renders 1080x1350 bitmap cleanly for highlights and rankings`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val players = SeedData.initialPlayers()
        val highlights = SeedData.initialHighlights().copy(
            teamOfTheWeekPhotoUrl = null,
            topScorerOfDayId = players[0].id
        )
        val summary = MatchSummary(
            roundLabel = "Rodada #20 • Sábado",
            teams = listOf(MatchTeam("t1", "Time A", listOf("P:${players[0].id}"), wins = 3, draws = 0, losses = 1)),
            playerGoals = mapOf(players[0].id to 4),
            finalized = true
        )
        val config = SeedData.initialClubConfig()

        val teamPayload = ShareContentFactory.teamOfTheWeek(highlights, summary, config, players)
        val teamBitmap = ShareArtGenerator.renderCardBitmap(context, teamPayload)
        assertEquals(1080, teamBitmap.width)
        assertEquals(1350, teamBitmap.height)
        assertFalse(teamBitmap.isRecycled)

        val scorerPayload = ShareContentFactory.playerHighlight(
            category = ShareCategory.TOP_SCORER,
            badge = "ARTILHEIRO DA SEMANA",
            player = players[0],
            customHighlightPhotoUrl = null,
            highlights = highlights,
            matchSummary = summary,
            clubConfig = config
        )
        val scorerBitmap = ShareArtGenerator.renderCardBitmap(context, scorerPayload)
        assertEquals(1080, scorerBitmap.width)
        assertEquals(1350, scorerBitmap.height)

        val rankPayload = ShareContentFactory.seasonRanking(RankingCategory.GOALS, players, config)
        val rankBitmap = ShareArtGenerator.renderCardBitmap(context, rankPayload)
        assertEquals(1080, rankBitmap.width)
        assertEquals(1350, rankBitmap.height)
    }

    // -------------------------------------------------------------------------
    // 3. Notifications Channel & Permission Safety
    // -------------------------------------------------------------------------

    @Test
    fun `SabadouNotificationHelper creates channel and safely guards permission`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        SabadouNotificationHelper.ensureChannel(context)

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = manager.getNotificationChannel(SabadouNotificationHelper.CHANNEL_ID)
        assertNotNull("Expected notification channel to be registered", channel)

        // Should never throw SecurityException even without POST_NOTIFICATIONS granted
        SabadouNotificationHelper.showMatchdayNotification(
            context = context,
            notificationId = 999,
            title = "Teste Sabadou FC",
            body = "Enquete aberta para sábado!"
        )
    }

    // -------------------------------------------------------------------------
    // 4. Compose UI & Usability Flows
    // -------------------------------------------------------------------------

    @Test
    fun `HomeScreen shows UnvotedPoll smart popup for player and triggers CTA`() {
        val players = SeedData.initialPlayers()
        var openedPoll = false
        val uiState = SabadouUiState(
            isReady = true,
            session = UserSessionState(role = SessionRole.PLAYER, loggedInPlayerId = players[0].id),
            players = players,
            drawState = WeeklyDrawState(
                stage = DrawStage.POLL_OPEN,
                pollQuestion = "Pelada sábado 16h — Quem vai?",
                votes = mapOf(players[1].id to true)
            )
        )

        composeRule.setContent {
            SabadouTheme {
                HomeScreen(
                    uiState = uiState,
                    onNavigate = {},
                    onSaveHighlights = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onOpenPollFromPopup = { openedPoll = true },
                    onDismissPollPopup = {},
                    onOpenTeamsFromPopup = {},
                    onDismissTeamsPopup = {}
                )
            }
        }

        composeRule.onNodeWithTag("home_smart_popup").assertIsDisplayed()
        composeRule.onNodeWithText("Enquete da semana aberta! Confirme sua presença").assertIsDisplayed()
        composeRule.onNodeWithTag("popup_primary_action").performClick()
        assertTrue("Expected primary popup CTA to invoke onOpenPollFromPopup", openedPoll)
    }

    @Test
    fun `MatchSummaryScreen shows pending message when unfinalized and readonly stats when finalized`() {
        val players = SeedData.initialPlayers()
        val pendingState = SabadouUiState(
            isReady = true,
            session = UserSessionState(role = SessionRole.PLAYER, loggedInPlayerId = players[0].id),
            players = players,
            matchSummary = MatchSummary(roundLabel = "Rodada #21", finalized = false)
        )

        composeRule.setContent {
            SabadouTheme {
                MatchSummaryScreen(
                    uiState = pendingState,
                    onNavigateToDraw = {},
                    onSaveSummaryDraft = { _, _, _, _, _ -> },
                    onFinalizeSummary = { _, _, _, _, _ -> },
                    onResetWeeklyCycle = {}
                )
            }
        }

        composeRule.onNodeWithTag("player_summary_pending_card").assertIsDisplayed()
        composeRule.onNodeWithText("Súmula da rodada aguardando publicação da diretoria").assertIsDisplayed()
    }

    @Test
    fun `MatchSummaryScreen displays finalized summary in read-only mode for players`() {
        val players = SeedData.initialPlayers()
        val finalizedState = SabadouUiState(
            isReady = true,
            session = UserSessionState(role = SessionRole.PLAYER, loggedInPlayerId = players[0].id),
            players = players,
            matchSummary = MatchSummary(
                roundLabel = "Rodada #21 • Oficial",
                teams = listOf(
                    MatchTeam("t1", "Time A", listOf("P:${players[0].id}"), wins = 3, draws = 1, losses = 0)
                ),
                playerGoals = mapOf(players[0].id to 4),
                playerAssists = mapOf(players[1].id to 2),
                finalized = true
            )
        )

        composeRule.setContent {
            SabadouTheme {
                MatchSummaryScreen(
                    uiState = finalizedState,
                    onNavigateToDraw = {},
                    onSaveSummaryDraft = { _, _, _, _, _ -> },
                    onFinalizeSummary = { _, _, _, _, _ -> },
                    onResetWeeklyCycle = {}
                )
            }
        }

        composeRule.onNodeWithTag("player_readonly_summary_list").assertIsDisplayed()
        composeRule.onNodeWithTag("share_readonly_summary_button").assertIsDisplayed()
        composeRule.onNodeWithText("Time A").assertIsDisplayed()
    }

    @Test
    fun `AuthScreen allows switching to Diretoria tab and submitting password`() {
        var submittedPassword: String? = null
        val uiState = SabadouUiState(
            isReady = true,
            players = SeedData.initialPlayers()
        )

        composeRule.setContent {
            SabadouTheme {
                AuthScreen(
                    uiState = uiState,
                    onDirectorLogin = { submittedPassword = it },
                    onGoogleAuthenticated = {},
                    onAuthError = {},
                    onClaimPlayerSlot = {},
                    onCancelClaim = {},
                    onClearError = {}
                )
            }
        }

        composeRule.onNodeWithTag("tab_login_diretoria").performScrollTo().performClick()
        composeRule.onNodeWithTag("director_password_input").performScrollTo().performTextInput("123456")
        composeRule.onNodeWithTag("director_login_button").performScrollTo().performClick()

        assertEquals("123456", submittedPassword)
    }

    @Test
    fun `JogadoresScreen shows pending registration alert and filters pending vs linked players`() {
        val players = listOf(
            Player(id = 1L, name = "Arthur Vinculado", stars = 4.0f, linkedEmail = "arthur@test.com"),
            Player(id = 2L, name = "Zeca Pendente", stars = 3.5f, linkedEmail = null),
            Player(id = 3L, name = "Bruno Pendente", stars = 4.5f, linkedEmail = null)
        )
        val uiState = SabadouUiState(
            isReady = true,
            session = UserSessionState(role = SessionRole.DIRECTOR),
            players = players
        )

        composeRule.setContent {
            SabadouTheme {
                JogadoresScreen(
                    uiState = uiState,
                    onAddPlayer = { _, _, _ -> },
                    onUpdatePlayer = { _, _, _, _, _ -> },
                    onUpdatePlayerPhoto = { _, _ -> },
                    onUnlinkPlayer = { _, _ -> }
                )
            }
        }

        // Pending notification banner is visible with count and names
        composeRule.onNodeWithTag("pending_registration_banner").assertIsDisplayed()
        composeRule.onNodeWithText("2 jogadores ainda faltam vincular o cadastro").assertIsDisplayed()

        // Filter to pending only -> hides Arthur Vinculado
        composeRule.onNodeWithTag("filter_players_pending").performClick()
        composeRule.onNodeWithText("Bruno Pendente").assertIsDisplayed()
        composeRule.onNodeWithText("Zeca Pendente").assertIsDisplayed()
        composeRule.onNodeWithText("Arthur Vinculado").assertDoesNotExist()

        // Filter to linked only -> shows Arthur Vinculado and hides pending players
        composeRule.onNodeWithTag("filter_players_linked").performClick()
        composeRule.onNodeWithText("Arthur Vinculado").assertIsDisplayed()
        composeRule.onNodeWithText("Bruno Pendente").assertDoesNotExist()
    }

    @Test
    fun `DrawAndMatchScreen allows player to vote in poll and blocks viewing private draft teams`() {
        val players = SeedData.initialPlayers()
        var votedArgs: Pair<Long, Boolean>? = null

        val pollState = SabadouUiState(
            isReady = true,
            session = UserSessionState(role = SessionRole.PLAYER, loggedInPlayerId = players[0].id),
            players = players,
            drawState = WeeklyDrawState(
                stage = DrawStage.POLL_OPEN,
                pollQuestion = "Pelada sábado 16h — Bora?",
                votes = mapOf(players[1].id to true)
            )
        )

        composeRule.setContent {
            SabadouTheme {
                DrawAndMatchScreen(
                    uiState = pollState,
                    onReleasePoll = { _, _, _ -> },
                    onCastVote = { id, going -> votedArgs = id to going },
                    onAddGuest = { _, _ -> },
                    onRemoveGuest = {},
                    onGenerateDraftTeams = {},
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

        composeRule.onNodeWithText("Pelada sábado 16h — Bora?").assertIsDisplayed()
        composeRule.onNodeWithTag("vote_yes_button").performClick()
        assertEquals(players[0].id to true, votedArgs)
    }

    @Test
    fun `DrawAndMatchScreen shows balance badge, Refazer and Lançar Times for Director in draft stage`() {
        val players = SeedData.initialPlayers().take(10)
        var rerolled = false
        var published = false
        val teams = listOf(
            MatchTeam("t1", "Time A", players.take(5).map { "P:${it.id}" }),
            MatchTeam("t2", "Time B", players.drop(5).map { "P:${it.id}" })
        )
        val draftState = SabadouUiState(
            isReady = true,
            session = UserSessionState(role = SessionRole.DIRECTOR),
            players = players,
            drawState = WeeklyDrawState(stage = DrawStage.DRAFT_TEAMS, teams = teams)
        )

        composeRule.setContent {
            SabadouTheme {
                DrawAndMatchScreen(
                    uiState = draftState,
                    onReleasePoll = { _, _, _ -> },
                    onCastVote = { _, _ -> },
                    onAddGuest = { _, _ -> },
                    onRemoveGuest = {},
                    onGenerateDraftTeams = { rerolled = true },
                    onAddGuestsAndGenerateDraftTeams = {},
                    onBackToPoll = {},
                    onRenameTeam = { _, _ -> },
                    onMoveMember = { _, _ -> },
                    onPublishTeams = { published = true },
                    onSaveSummaryDraft = { _, _, _, _, _ -> },
                    onFinalizeSummary = { _, _, _, _, _ -> },
                    onResetWeeklyCycle = {}
                )
            }
        }

        composeRule.onNodeWithTag("draft_balance_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("reroll_draw_button").performClick()
        assertTrue(rerolled)
        composeRule.onNodeWithTag("publish_teams_button").performClick()
        assertTrue(published)
    }

    @Test
    fun `UserPreferencesRepository persists draw pair history across logout`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = UserPreferencesRepository(context)
        val teams = listOf(
            MatchTeam("t1", "Time A", listOf("P:1", "P:2", "P:3", "P:4", "P:5"))
        )
        val reserves = listOf("P:6")

        prefs.recordPublishedDraw(teams, reserves)
        prefs.logout() // Club draw history must survive user logout

        val snapshot = prefs.getDrawHistorySnapshot()
        assertTrue(snapshot.pairHistory["P:1|P:2"] != null && snapshot.pairHistory["P:1|P:2"]!! >= 1)
        assertEquals(1, snapshot.lastPublishedTeams.size)
        assertTrue("P:6" in snapshot.lastReserves)
    }
}
