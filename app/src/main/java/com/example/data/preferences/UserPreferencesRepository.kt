package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.JsonCodecs
import com.example.data.model.MatchTeam
import com.example.data.model.NotificationSettings
import com.example.data.model.SessionRole
import com.example.data.model.UserSessionState
import com.example.domain.TeamDrawEngine
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException

private val Context.sabadouDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "sabadou_fc_prefs"
)

data class DrawHistorySnapshot(
    val pairHistory: Map<String, Int> = emptyMap(),
    val lastPublishedTeams: List<MatchTeam> = emptyList(),
    val lastReserves: Set<String> = emptySet()
)

/**
 * Armazenamento local mínimo (equivalente ao localStorage):
 * mantém apenas o perfil/ID logado, a preferência de tema, histórico local de duplas do sorteio
 * e controles locais de dispositivo.
 */
class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val ROLE = stringPreferencesKey("session_role")
        val PLAYER_ID = longPreferencesKey("logged_in_player_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FAILED_ATTEMPTS = intPreferencesKey("failed_director_attempts")
        val LOCKOUT_UNTIL_MS = longPreferencesKey("director_lockout_until_ms")

        val NOTIFY_POLL = booleanPreferencesKey("notify_poll_opened")
        val NOTIFY_TEAMS = booleanPreferencesKey("notify_teams_published")
        val NOTIFY_SUMMARY = booleanPreferencesKey("notify_post_round_summary")
        val CHANNEL_PUSH = booleanPreferencesKey("channel_push")
        val CHANNEL_EMAIL = booleanPreferencesKey("channel_email")
        val CHANNEL_WHATSAPP = booleanPreferencesKey("channel_whatsapp")
        val WHATSAPP_NUMBER = stringPreferencesKey("whatsapp_number")
        val SEEN_TEAMS_SIG = stringPreferencesKey("seen_teams_signature")
        val DISMISSED_POLL_SIG = stringPreferencesKey("dismissed_poll_signature")
        val DISMISSED_DUES_POPUP_SIG = stringPreferencesKey("dismissed_dues_popup_signature")
        val NOTIFIED_EVENT_SIG = stringPreferencesKey("notified_event_signature")
        val DRAW_PAIR_HISTORY_JSON = stringPreferencesKey("draw_pair_history_json")
        val LAST_PUBLISHED_TEAMS_JSON = stringPreferencesKey("last_published_teams_json")
        val LAST_RESERVES_JSON = stringPreferencesKey("last_reserves_json")
    }

    val sessionStateFlow: Flow<UserSessionState> = context.sabadouDataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs ->
        val role = runCatching {
            SessionRole.valueOf(prefs[Keys.ROLE] ?: SessionRole.NONE.name)
        }.getOrDefault(SessionRole.NONE)

        val theme = runCatching {
            AppThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: AppThemeMode.CLASSIC_SABADOU.name)
        }.getOrDefault(AppThemeMode.CLASSIC_SABADOU)

        val playerId = prefs[Keys.PLAYER_ID]?.takeIf { it > 0L }

        UserSessionState(
            role = role,
            loggedInPlayerId = playerId,
            themeMode = theme,
            failedDirectorAttempts = prefs[Keys.FAILED_ATTEMPTS] ?: 0,
            directorLockoutUntilMs = prefs[Keys.LOCKOUT_UNTIL_MS] ?: 0L,
            notifications = NotificationSettings(
                notifyPollOpened = prefs[Keys.NOTIFY_POLL] ?: true,
                notifyTeamsPublished = prefs[Keys.NOTIFY_TEAMS] ?: true,
                notifyPostRoundSummary = prefs[Keys.NOTIFY_SUMMARY] ?: true,
                channelPush = prefs[Keys.CHANNEL_PUSH] ?: true,
                channelEmail = prefs[Keys.CHANNEL_EMAIL] ?: false,
                channelWhatsapp = prefs[Keys.CHANNEL_WHATSAPP] ?: false,
                whatsappNumber = prefs[Keys.WHATSAPP_NUMBER] ?: ""
            ),
            seenTeamsSignature = prefs[Keys.SEEN_TEAMS_SIG] ?: "",
            dismissedPollSignature = prefs[Keys.DISMISSED_POLL_SIG] ?: "",
            dismissedDuesPopupSignature = prefs[Keys.DISMISSED_DUES_POPUP_SIG] ?: "",
            notifiedEventSignature = prefs[Keys.NOTIFIED_EVENT_SIG] ?: ""
        )
    }

    suspend fun loginAsDirector() {
        context.sabadouDataStore.edit { prefs ->
            prefs[Keys.ROLE] = SessionRole.DIRECTOR.name
            prefs.remove(Keys.PLAYER_ID)
            prefs[Keys.FAILED_ATTEMPTS] = 0
            prefs[Keys.LOCKOUT_UNTIL_MS] = 0L
        }
    }

    suspend fun loginAsPlayer(playerId: Long) {
        context.sabadouDataStore.edit { prefs ->
            prefs[Keys.ROLE] = SessionRole.PLAYER.name
            prefs[Keys.PLAYER_ID] = playerId
        }
    }

    suspend fun logout() {
        context.sabadouDataStore.edit { prefs ->
            prefs[Keys.ROLE] = SessionRole.NONE.name
            prefs.remove(Keys.PLAYER_ID)
            prefs.remove(Keys.SEEN_TEAMS_SIG)
            prefs.remove(Keys.DISMISSED_POLL_SIG)
            prefs.remove(Keys.DISMISSED_DUES_POPUP_SIG)
            prefs.remove(Keys.NOTIFIED_EVENT_SIG)
        }
    }

    suspend fun recordFailedDirectorAttempt(attempts: Int, lockoutUntilMs: Long) {
        context.sabadouDataStore.edit { prefs ->
            prefs[Keys.FAILED_ATTEMPTS] = attempts
            prefs[Keys.LOCKOUT_UNTIL_MS] = lockoutUntilMs
        }
    }

    suspend fun clearDirectorLockout() {
        context.sabadouDataStore.edit { prefs ->
            prefs[Keys.FAILED_ATTEMPTS] = 0
            prefs[Keys.LOCKOUT_UNTIL_MS] = 0L
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.sabadouDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun updateNotificationSettings(settings: NotificationSettings) {
        context.sabadouDataStore.edit { prefs ->
            prefs[Keys.NOTIFY_POLL] = settings.notifyPollOpened
            prefs[Keys.NOTIFY_TEAMS] = settings.notifyTeamsPublished
            prefs[Keys.NOTIFY_SUMMARY] = settings.notifyPostRoundSummary
            prefs[Keys.CHANNEL_PUSH] = settings.channelPush
            prefs[Keys.CHANNEL_EMAIL] = settings.channelEmail
            prefs[Keys.CHANNEL_WHATSAPP] = settings.channelWhatsapp
            prefs[Keys.WHATSAPP_NUMBER] = settings.whatsappNumber
        }
    }

    suspend fun markTeamsSeen(signature: String) {
        context.sabadouDataStore.edit { prefs ->
            prefs[Keys.SEEN_TEAMS_SIG] = signature
        }
    }

    suspend fun markPollDismissed(signature: String) {
        context.sabadouDataStore.edit { prefs ->
            prefs[Keys.DISMISSED_POLL_SIG] = signature
        }
    }

    suspend fun markDuesPopupDismissed(signature: String) {
        context.sabadouDataStore.edit { prefs ->
            prefs[Keys.DISMISSED_DUES_POPUP_SIG] = signature
        }
    }

    suspend fun markEventNotified(signature: String) {
        context.sabadouDataStore.edit { prefs ->
            prefs[Keys.NOTIFIED_EVENT_SIG] = signature
        }
    }

    suspend fun getDrawHistorySnapshot(): DrawHistorySnapshot {
        val prefs = context.sabadouDataStore.data
            .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
            .first()

        val history = decodePairHistory(prefs[Keys.DRAW_PAIR_HISTORY_JSON])
        val lastTeams = runCatching {
            prefs[Keys.LAST_PUBLISHED_TEAMS_JSON]?.takeIf { it.isNotBlank() }?.let {
                JsonCodecs.decodeTeams(JSONArray(it))
            }
        }.getOrNull().orEmpty()
        val lastReserves = runCatching {
            prefs[Keys.LAST_RESERVES_JSON]?.takeIf { it.isNotBlank() }?.let {
                JsonCodecs.decodeStringList(JSONArray(it)).toSet()
            }
        }.getOrNull().orEmpty()

        return DrawHistorySnapshot(
            pairHistory = history,
            lastPublishedTeams = lastTeams,
            lastReserves = lastReserves
        )
    }

    suspend fun recordPublishedDraw(teams: List<MatchTeam>, reserves: List<String>) {
        if (teams.isEmpty()) return
        context.sabadouDataStore.edit { prefs ->
            val current = decodePairHistory(prefs[Keys.DRAW_PAIR_HISTORY_JSON])
            val updated = TeamDrawEngine.recordTeamsInHistory(current, teams)
            prefs[Keys.DRAW_PAIR_HISTORY_JSON] = encodePairHistory(updated)
            prefs[Keys.LAST_PUBLISHED_TEAMS_JSON] = JsonCodecs.encodeTeams(teams).toString()
            prefs[Keys.LAST_RESERVES_JSON] = JsonCodecs.encodeStringList(reserves).toString()
        }
    }

    private fun decodePairHistory(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = mutableMapOf<String, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val count = obj.optInt(key, 0)
                if (count > 0) result[key] = count
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun encodePairHistory(history: Map<String, Int>): String {
        val obj = JSONObject()
        history.forEach { (k, v) -> if (v > 0) obj.put(k, v) }
        return obj.toString()
    }
}
