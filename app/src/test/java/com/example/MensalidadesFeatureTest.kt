package com.example

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SeedData
import com.example.data.model.AppDestination
import com.example.data.model.DuesConfig
import com.example.data.model.Player
import com.example.data.model.SessionRole
import com.example.data.model.UserSessionState
import com.example.domain.DuesEngine
import com.example.ui.HomePopupState
import com.example.ui.SabadouUiState
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MensalidadesScreen
import com.example.ui.theme.SabadouTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class MensalidadesFeatureTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleDuesPlayers(): List<Player> = listOf(
        Player(
            id = 1L,
            name = "Sostinho",
            stars = 3.5f,
            linkedEmail = "sostinho@gmail.com",
            paidUntilMonth = "2027-11",
            planType = DuesEngine.PLAN_ANUAL
        ),
        Player(
            id = 2L,
            name = "Arthur",
            stars = 3.5f,
            linkedEmail = "arthur@gmail.com",
            paidUntilMonth = "2027-02",
            planType = DuesEngine.PLAN_ADIANTADO
        ),
        Player(
            id = 3L,
            name = "Bruno Barbosa",
            stars = 3.5f,
            linkedEmail = "bruno.barbosa@gmail.com",
            paidUntilMonth = "2026-12",
            planType = DuesEngine.PLAN_MENSAL
        ),
        Player(
            id = 4L,
            name = "Macaxeira",
            stars = 3.5f,
            linkedEmail = "macaxeira@gmail.com",
            paidUntilMonth = "2026-11",
            planType = DuesEngine.PLAN_MENSAL,
            debtorBadge = "💸 Jogou devendo",
            whatsapp = "11988887777"
        ),
        Player(
            id = 5L,
            name = "Sanderson",
            stars = 3.5f,
            linkedEmail = "sanderson@gmail.com",
            paidUntilMonth = null,
            planType = DuesEngine.PLAN_MENSAL,
            debtorBadge = "🚨 Pendente"
        )
    )

    @Test
    fun `DuesEngine evaluates automatic monthly, multi-month and annual rollover accurately`() {
        val annualPlayer = Player(id = 1, name = "Anual", stars = 4f, paidUntilMonth = "2027-11", planType = "ANUAL")
        val advancePlayer = Player(id = 2, name = "Adiantado", stars = 4f, paidUntilMonth = "2027-02", planType = "ADIANTADO")
        val currentMonthPlayer = Player(id = 3, name = "Mensal", stars = 4f, paidUntilMonth = "2026-12", planType = "MENSAL")
        val pendingPlayer = Player(id = 4, name = "Pendente", stars = 4f, paidUntilMonth = "2026-11", planType = "MENSAL")
        val neverPaidPlayer = Player(id = 5, name = "Novo", stars = 4f, paidUntilMonth = null, planType = "MENSAL")

        // In 2026-12:
        val sAnnual = DuesEngine.evaluateStatus(annualPlayer, "2026-12")
        assertTrue(sAnnual.isPaid)
        assertEquals("Pago • Anual", sAnnual.statusBadge)

        val sAdv = DuesEngine.evaluateStatus(advancePlayer, "2026-12")
        assertTrue(sAdv.isPaid)
        assertEquals("Pago • +2 meses", sAdv.statusBadge)
        assertEquals(2, sAdv.extraMonthsAhead)

        val sCur = DuesEngine.evaluateStatus(currentMonthPlayer, "2026-12")
        assertTrue(sCur.isPaid)
        assertEquals("Pago • Mês atual", sCur.statusBadge)

        assertFalse(DuesEngine.evaluateStatus(pendingPlayer, "2026-12").isPaid)
        assertFalse(DuesEngine.evaluateStatus(neverPaidPlayer, "2026-12").isPaid)

        // Automatic month rollover to 2027-01 without Director touching anything:
        assertTrue(DuesEngine.evaluateStatus(annualPlayer, "2027-01").isPaid)
        assertEquals("Pago • Anual", DuesEngine.evaluateStatus(annualPlayer, "2027-01").statusBadge)
        assertEquals("Pago • +1 mês", DuesEngine.evaluateStatus(advancePlayer, "2027-01").statusBadge)
        assertFalse(DuesEngine.evaluateStatus(currentMonthPlayer, "2027-01").isPaid)

        // Rollover to 2027-03: advancePlayer paid until 2027-02 becomes pending automatically!
        assertFalse(DuesEngine.evaluateStatus(advancePlayer, "2027-03").isPaid)
        assertTrue(DuesEngine.evaluateStatus(annualPlayer, "2027-11").isPaid)
        assertFalse(DuesEngine.evaluateStatus(annualPlayer, "2027-12").isPaid)
    }

    @Test
    fun `DuesEngine builds billing message, WhatsApp URL and formatted group pending list`() {
        val config = DuesConfig(
            title = "MENSALIDADE SABADOU FC",
            description = "R$ 40 até dia 10",
            pixKey = "pix@sabadoufc.com.br",
            billingMessageTemplate = "Fala {nome}! Mensalidade de {mes} em aberto. Pix: {pix}"
        )
        val players = sampleDuesPlayers()
        val macaxeira = players[3]

        val msg = DuesEngine.renderBillingMessage(macaxeira, config, "2026-12")
        assertEquals("Fala Macaxeira! Mensalidade de Dezembro/2026 em aberto. Pix: pix@sabadoufc.com.br", msg)

        val waWithPhone = DuesEngine.buildWhatsappUrl(macaxeira.whatsapp, msg)
        assertTrue(waWithPhone.startsWith("https://wa.me/5511988887777?text="))

        val waWithoutPhone = DuesEngine.buildWhatsappUrl(null, msg)
        assertTrue(waWithoutPhone.startsWith("https://wa.me/?text="))

        val groupList = DuesEngine.buildPendingGroupListMessage(players, config, "2026-12")
        assertTrue(groupList.contains("Macaxeira — 💸 Jogou devendo"))
        assertTrue(groupList.contains("Sanderson — 🚨 Pendente"))
        assertTrue(groupList.contains("pix@sabadoufc.com.br"))
        assertFalse("Paid player should not appear in pending list", groupList.contains("Sostinho"))
    }

    @Test
    fun `SabadouUiState triggers PlayerDuesPending and DirectorDuesPending smart popups properly`() {
        val players = sampleDuesPlayers()

        // Pending Player sees PlayerDuesPending popup
        val pendingPlayerState = SabadouUiState(
            isReady = true,
            players = players,
            currentYearMonth = "2026-12",
            session = UserSessionState(role = SessionRole.PLAYER, loggedInPlayerId = 4L)
        )
        assertTrue(pendingPlayerState.isLoggedInPlayerDuesPending)
        val playerPopup = pendingPlayerState.activeHomePopup
        assertTrue(playerPopup is HomePopupState.PlayerDuesPending)
        assertEquals("💸 Jogou devendo", (playerPopup as HomePopupState.PlayerDuesPending).debtorBadge)

        // Paid Player sees no dues popup
        val paidPlayerState = pendingPlayerState.copy(
            session = UserSessionState(role = SessionRole.PLAYER, loggedInPlayerId = 1L)
        )
        assertFalse(paidPlayerState.isLoggedInPlayerDuesPending)
        assertEquals(HomePopupState.None, paidPlayerState.activeHomePopup)

        // Director sees DirectorDuesPending with 2 pending out of 5
        val directorState = SabadouUiState(
            isReady = true,
            players = players,
            currentYearMonth = "2026-12",
            session = UserSessionState(role = SessionRole.DIRECTOR)
        )
        val dirPopup = directorState.activeHomePopup
        assertTrue(dirPopup is HomePopupState.DirectorDuesPending)
        assertEquals(2, (dirPopup as HomePopupState.DirectorDuesPending).pendingCount)
        assertEquals(5, dirPopup.totalCount)
    }

    @Test
    fun `MensalidadesScreen Player view copies Pix key, filters players, and hides Director actions`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val players = sampleDuesPlayers()
        var lastMessage: String? = null

        val uiState = SabadouUiState(
            isReady = true,
            players = players,
            currentYearMonth = "2026-12",
            session = UserSessionState(role = SessionRole.PLAYER, loggedInPlayerId = 4L),
            duesConfig = SeedData.initialDuesConfig()
        )

        composeRule.setContent {
            SabadouTheme {
                MensalidadesScreen(
                    uiState = uiState,
                    onUpdateDuesConfig = { _, _, _, _ -> },
                    onMarkCurrentMonthPaid = {},
                    onMarkAdvanceMonthsPaid = { _, _ -> },
                    onMarkFullYearPaid = {},
                    onReopenPlayerDues = {},
                    onUpdateDebtorBadge = { _, _ -> },
                    onUpdateWhatsapp = { _, _ -> },
                    onShowMessage = { lastMessage = it }
                )
            }
        }
        composeRule.waitForIdle()

        // Hero Pix card is displayed and Director-only buttons are hidden for players
        composeRule.onNodeWithTag("dues_hero_card").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("edit_dues_config_button").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("copy_pending_list_button").fetchSemanticsNodes().size)

        // Tap 1-click Copy Pix
        composeRule.onNodeWithTag("copy_pix_button").performClick()
        composeRule.waitForIdle()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals("pix@sabadoufc.com.br", clipboard.primaryClip?.getItemAt(0)?.text?.toString())
        assertTrue(lastMessage?.contains("Chave Pix copiada") == true)

        // Filter to Pending and verify debtor badge is shown
        composeRule.onNodeWithTag("dues_filter_pending").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Macaxeira").assertIsDisplayed()
        composeRule.onNodeWithText("💸 Jogou devendo").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("dues_player_row_1").fetchSemanticsNodes().size)

        // Filter to Paid and verify plan tags
        composeRule.onNodeWithTag("dues_filter_paid").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Pago • Anual").assertIsDisplayed()
        composeRule.onNodeWithText("Pago • +2 meses").assertIsDisplayed()
        composeRule.onNodeWithText("Pago • Mês atual").assertIsDisplayed()
    }

    @Test
    fun `MensalidadesScreen Director view edits Pix config, copies group list, and updates player dues`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val players = sampleDuesPlayers()
        var savedConfigTitle: String? = null
        var savedConfigPix: String? = null
        var markedAdvance: Pair<Long, Int>? = null
        var savedBadge: Pair<Long, String?>? = null
        var savedWhatsapp: Pair<Long, String?>? = null

        val uiState = SabadouUiState(
            isReady = true,
            players = players,
            currentYearMonth = "2026-12",
            session = UserSessionState(role = SessionRole.DIRECTOR),
            duesConfig = SeedData.initialDuesConfig()
        )

        composeRule.setContent {
            SabadouTheme {
                MensalidadesScreen(
                    uiState = uiState,
                    onUpdateDuesConfig = { title, _, pix, _ ->
                        savedConfigTitle = title
                        savedConfigPix = pix
                    },
                    onMarkCurrentMonthPaid = {},
                    onMarkAdvanceMonthsPaid = { id, months -> markedAdvance = id to months },
                    onMarkFullYearPaid = {},
                    onReopenPlayerDues = {},
                    onUpdateDebtorBadge = { id, badge -> savedBadge = id to badge },
                    onUpdateWhatsapp = { id, phone -> savedWhatsapp = id to phone },
                    onShowMessage = {}
                )
            }
        }
        composeRule.waitForIdle()

        // 1. Copy pending list for group
        composeRule.onNodeWithTag("copy_pending_list_button").performClick()
        composeRule.waitForIdle()
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val copiedList = clipboard.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
        assertTrue(copiedList.contains("Macaxeira — 💸 Jogou devendo"))
        assertTrue(copiedList.contains("Sanderson — 🚨 Pendente"))

        // 2. Edit Pix / Config sheet
        composeRule.onNodeWithTag("edit_dues_config_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dues_config_title_input").performTextReplacement("CAIXA SABADOU 2027")
        composeRule.onNodeWithTag("dues_config_pix_input").performTextReplacement("novo@sabadoufc.com.br")
        composeRule.onNodeWithTag("save_dues_config_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("CAIXA SABADOU 2027", savedConfigTitle)
        assertEquals("novo@sabadoufc.com.br", savedConfigPix)

        // 3. Open pending player (Macaxeira, id=4) action sheet -> save badge, save whatsapp, pay 4 months advance
        composeRule.onNodeWithTag("dues_filter_pending").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dues_player_row_4").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dues_debtor_badge_input").performScrollTo().performTextReplacement("🔥 Deve 2 meses")
        composeRule.onNodeWithTag("save_debtor_badge_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(4L to "🔥 Deve 2 meses", savedBadge)

        composeRule.onNodeWithTag("dues_whatsapp_input").performScrollTo().performTextReplacement("21977776666")
        composeRule.onNodeWithTag("save_whatsapp_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(4L to "21977776666", savedWhatsapp)

        composeRule.onNodeWithTag("dues_advance_preset_4").performScrollTo().performClick()
        composeRule.onNodeWithTag("dues_action_pay_advance").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(4L to 4, markedAdvance)
    }

    @Test
    fun `HomeScreen shows pending dues banner and smart popup for Player and Director`() {
        val players = sampleDuesPlayers()
        var navigatedDest: AppDestination? = null
        var popupOpenedSig: String? = null

        val directorState = SabadouUiState(
            isReady = true,
            players = players,
            currentYearMonth = "2026-12",
            session = UserSessionState(role = SessionRole.DIRECTOR),
            duesConfig = SeedData.initialDuesConfig()
        )

        composeRule.setContent {
            SabadouTheme {
                HomeScreen(
                    uiState = directorState,
                    onNavigate = { navigatedDest = it },
                    onSaveHighlights = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onOpenPollFromPopup = {},
                    onDismissPollPopup = {},
                    onOpenTeamsFromPopup = {},
                    onDismissTeamsPopup = {},
                    onOpenDuesFromPopup = { popupOpenedSig = it },
                    onDismissDuesPopup = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("director_dues_home_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("home_smart_popup").assertIsDisplayed()
        composeRule.onNodeWithTag("popup_primary_action").performClick()
        composeRule.waitForIdle()
        assertEquals("DIRECTOR|2026-12", popupOpenedSig)

        composeRule.onNodeWithTag("director_dues_home_banner").performClick()
        composeRule.waitForIdle()
        assertEquals(AppDestination.DUES, navigatedDest)
    }

    @Test
    fun `MensalidadesScreen handles all 28 official mensalistas with search`() {
        val official28 = SeedData.initialPlayers()
        assertEquals(28, official28.size)

        val uiState = SabadouUiState(
            isReady = true,
            players = official28,
            currentYearMonth = "2026-12",
            session = UserSessionState(role = SessionRole.DIRECTOR),
            duesConfig = SeedData.initialDuesConfig()
        )

        composeRule.setContent {
            SabadouTheme {
                MensalidadesScreen(
                    uiState = uiState,
                    onUpdateDuesConfig = { _, _, _, _ -> },
                    onMarkCurrentMonthPaid = {},
                    onMarkAdvanceMonthsPaid = { _, _ -> },
                    onMarkFullYearPaid = {},
                    onReopenPlayerDues = {},
                    onUpdateDebtorBadge = { _, _ -> },
                    onUpdateWhatsapp = { _, _ -> },
                    onShowMessage = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mensalidades_list").performScrollToIndex(2)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Controle dos Mensalistas (28)", ignoreCase = true).assertIsDisplayed()
        composeRule.onNodeWithText("Todos (28)").assertIsDisplayed()
        composeRule.onNodeWithText("Pendentes (28)").assertIsDisplayed()

        // Search for "Sost" -> matches Sostinho (id=1) and Sostenes Pai (id=13)
        composeRule.onNodeWithTag("dues_search_input").performTextReplacement("Sost")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("mensalidades_list").performScrollToIndex(3)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Sostinho").assertIsDisplayed()
        composeRule.onNodeWithText("Sostenes Pai").assertIsDisplayed()
    }
}
