package com.example.share

import com.example.data.model.ClubConfig
import com.example.data.model.ClubHighlights
import com.example.data.model.GuestParticipant
import com.example.data.model.HighlightDisplaySubject
import com.example.data.model.MatchSummary
import com.example.data.model.MatchTeam
import com.example.data.model.Player
import com.example.data.model.RankingCategory
import com.example.data.model.WeeklyGuestHighlight
import com.example.domain.TeamDrawEngine
import java.util.Locale

enum class ShareCategory {
    TEAM_OF_THE_WEEK,
    TOP_SCORER,
    TOP_ASSIST,
    MVP,
    WEEKLY_HIGHLIGHTS,
    SEASON_RANKING,
    MY_STATS,
    MATCH_DAY_TEAMS
}

data class ShareRowItem(
    val rankOrBadge: String,
    val title: String,
    val trailingValue: String
)

data class ShareContentPayload(
    val category: ShareCategory,
    val badge: String,
    val title: String,
    val subtitle: String,
    val heroPhotoUrl: String? = null,
    val customCrestUrl: String? = null,
    val statHighlight: String? = null,
    val rows: List<ShareRowItem> = emptyList(),
    val defaultCaption: String
)

object ShareContentFactory {

    fun resolveHighlightSubject(
        playerId: Long?,
        guestHighlight: WeeklyGuestHighlight?,
        playersById: Map<Long, Player>,
        matchSummary: MatchSummary
    ): HighlightDisplaySubject? {
        if (playerId != null) {
            val player = playersById[playerId] ?: return null
            return HighlightDisplaySubject(
                name = player.name,
                photoUrl = player.photoUrl,
                stars = player.stars,
                isGuest = false,
                playerId = player.id,
                weeklyGoals = matchSummary.playerGoals[player.id] ?: 0,
                weeklyAssists = matchSummary.playerAssists[player.id] ?: 0
            )
        }
        if (guestHighlight != null) {
            return HighlightDisplaySubject(
                name = guestHighlight.name,
                photoUrl = null,
                stars = guestHighlight.stars,
                isGuest = true,
                guestId = guestHighlight.guestId,
                weeklyGoals = matchSummary.guestGoals[guestHighlight.guestId] ?: guestHighlight.goalsInRound,
                weeklyAssists = matchSummary.guestAssists[guestHighlight.guestId] ?: guestHighlight.assistsInRound
            )
        }
        return null
    }

    private fun displayNameWithTag(subject: HighlightDisplaySubject): String =
        if (subject.isGuest) "${subject.name} (Convidado)" else subject.name

    fun teamOfTheWeek(
        highlights: ClubHighlights,
        matchSummary: MatchSummary,
        clubConfig: ClubConfig,
        players: List<Player>
    ): ShareContentPayload {
        val byId = players.associateBy { it.id }
        val winner = TeamDrawEngine.winningTeamOfRound(matchSummary)
        val scorer = resolveHighlightSubject(
            highlights.topScorerOfDayId,
            matchSummary.topScorerGuest,
            byId,
            matchSummary
        )
        val assist = resolveHighlightSubject(
            highlights.topAssistOfDayId,
            matchSummary.topAssistGuest,
            byId,
            matchSummary
        )
        val mvp = resolveHighlightSubject(
            highlights.mvpOfDayId,
            matchSummary.mvpGuest,
            byId,
            matchSummary
        )

        val winnerStatsText = winner?.let {
            val pct = TeamDrawEngine.teamAproveitamentoPercent(it)
            "${it.wins}V • ${it.draws}E • ${it.losses}D ($pct%)"
        }

        val rows = buildList {
            winner?.let {
                add(ShareRowItem("TIME", it.name, "${it.wins}V ${it.draws}E ${it.losses}D"))
            }
            scorer?.let {
                val unit = if (it.weeklyGoals == 1) "gol" else "gols"
                add(ShareRowItem("GOL", displayNameWithTag(it), "${it.weeklyGoals} $unit"))
            }
            assist?.let {
                add(ShareRowItem("ASS", displayNameWithTag(it), "${it.weeklyAssists} assist."))
            }
            mvp?.let {
                val trail = if (it.weeklyGoals > 0 || it.weeklyAssists > 0) {
                    "${it.weeklyGoals}G • ${it.weeklyAssists}A"
                } else {
                    "Craque do Dia"
                }
                add(ShareRowItem("MVP", displayNameWithTag(it), trail))
            }
        }
        val caption = buildString {
            appendLine("🏆 TIME DA SEMANA • SABADOU FC")
            appendLine("📅 ${highlights.roundLabel}")
            if (winner != null) {
                val pct = TeamDrawEngine.teamAproveitamentoPercent(winner)
                appendLine("🥇 Equipe vencedora: ${winner.name}")
                appendLine("📊 Aproveitamento: ${winner.wins}V • ${winner.draws}E • ${winner.losses}D ($pct%)")
            }
            if (scorer != null || assist != null || mvp != null) {
                appendLine()
                scorer?.let {
                    val unit = if (it.weeklyGoals == 1) "gol" else "gols"
                    appendLine("⚽ Artilheiro da rodada: ${displayNameWithTag(it)} (${it.weeklyGoals} $unit)")
                }
                assist?.let {
                    appendLine("🎯 Assistências da rodada: ${displayNameWithTag(it)} (${it.weeklyAssists} assist.)")
                }
                mvp?.let { appendLine("⭐ Craque do Dia: ${displayNameWithTag(it)}") }
            }
            appendLine()
            append("Sabadou Football Club • A pelada oficial do sábado! #SabadouFC")
        }
        return ShareContentPayload(
            category = ShareCategory.TEAM_OF_THE_WEEK,
            badge = "TIME DA SEMANA",
            title = winner?.name ?: highlights.roundLabel,
            subtitle = if (winner != null) "${highlights.roundLabel} • ${clubConfig.clubName}" else clubConfig.clubName,
            heroPhotoUrl = highlights.teamOfTheWeekPhotoUrl,
            customCrestUrl = clubConfig.customCrestUrl,
            statHighlight = winnerStatsText ?: "ELENCO DESTAQUE",
            rows = rows,
            defaultCaption = caption
        )
    }

    fun playerHighlight(
        category: ShareCategory,
        badge: String,
        player: Player?,
        customHighlightPhotoUrl: String?,
        highlights: ClubHighlights,
        matchSummary: MatchSummary,
        clubConfig: ClubConfig,
        guestHighlight: WeeklyGuestHighlight? = null
    ): ShareContentPayload {
        val subject: HighlightDisplaySubject? = when {
            player != null -> HighlightDisplaySubject(
                name = player.name,
                photoUrl = player.photoUrl,
                stars = player.stars,
                isGuest = false,
                playerId = player.id,
                weeklyGoals = matchSummary.playerGoals[player.id] ?: 0,
                weeklyAssists = matchSummary.playerAssists[player.id] ?: 0
            )
            guestHighlight != null -> HighlightDisplaySubject(
                name = guestHighlight.name,
                photoUrl = null,
                stars = guestHighlight.stars,
                isGuest = true,
                guestId = guestHighlight.guestId,
                weeklyGoals = matchSummary.guestGoals[guestHighlight.guestId] ?: guestHighlight.goalsInRound,
                weeklyAssists = matchSummary.guestAssists[guestHighlight.guestId] ?: guestHighlight.assistsInRound
            )
            else -> null
        }

        val subjectName = subject?.name ?: "A definir"
        val weeklyGoals = subject?.weeklyGoals ?: 0
        val weeklyAssists = subject?.weeklyAssists ?: 0
        val subjectTeam = when {
            subject?.playerId != null -> TeamDrawEngine.playerTeamInRound(matchSummary, subject.playerId)
            subject?.guestId != null -> TeamDrawEngine.guestTeamInRound(matchSummary, subject.guestId)
            else -> null
        }

        val statHighlight = when (category) {
            ShareCategory.TOP_SCORER -> {
                val unit = if (weeklyGoals == 1) "GOL NA RODADA" else "GOLS NA RODADA"
                "$weeklyGoals $unit"
            }
            ShareCategory.TOP_ASSIST -> {
                val unit = if (weeklyAssists == 1) "ASSISTÊNCIA NA RODADA" else "ASSISTÊNCIAS NA RODADA"
                "$weeklyAssists $unit"
            }
            ShareCategory.MVP -> {
                if (weeklyGoals > 0 || weeklyAssists > 0) {
                    "${weeklyGoals}G • ${weeklyAssists}A NA RODADA"
                } else {
                    "CRAQUE DA RODADA • ★ ${String.format(Locale.US, "%.1f", subject?.stars ?: 0f)}"
                }
            }
            else -> highlights.roundLabel
        }
        val rows = if (subject != null) {
            buildList {
                when (category) {
                    ShareCategory.TOP_ASSIST -> {
                        add(ShareRowItem("ASS", "Assistências na rodada", "$weeklyAssists"))
                        add(ShareRowItem("GOLS", "Gols na rodada", "$weeklyGoals"))
                    }
                    else -> {
                        add(ShareRowItem("GOLS", "Gols na rodada", "$weeklyGoals"))
                        add(ShareRowItem("ASS", "Assistências na rodada", "$weeklyAssists"))
                    }
                }
                subjectTeam?.let { team ->
                    add(
                        ShareRowItem(
                            "TIME",
                            team.name,
                            "${team.wins}V ${team.draws}E ${team.losses}D"
                        )
                    )
                }
                if (subject.isGuest) {
                    add(ShareRowItem("CONV", "Participação", "Convidado da rodada"))
                }
            }
        } else emptyList()

        val emoji = when (category) {
            ShareCategory.TOP_SCORER -> "⚽🔥"
            ShareCategory.TOP_ASSIST -> "🎯👟"
            else -> "🏆⭐"
        }
        val captionName = if (subject?.isGuest == true) "$subjectName (Convidado)" else subjectName
        val caption = buildString {
            appendLine("$emoji $badge • SABADOU FC")
            appendLine("📅 ${highlights.roundLabel}")
            appendLine("👤 $captionName")
            if (subject != null) {
                val gUnit = if (weeklyGoals == 1) "gol" else "gols"
                val aUnit = if (weeklyAssists == 1) "assistência" else "assistências"
                appendLine("📊 Na rodada: $weeklyGoals $gUnit • $weeklyAssists $aUnit")
                subjectTeam?.let { team ->
                    appendLine("👕 ${team.name}: ${team.wins}V • ${team.draws}E • ${team.losses}D")
                }
            }
            appendLine()
            append("Mais um sábado de resenha e futebol! #SabadouFC")
        }

        val subtitleText = if (subject?.isGuest == true) {
            "Convidado • ${highlights.roundLabel} • ${clubConfig.clubName}"
        } else {
            "${highlights.roundLabel} • ${clubConfig.clubName}"
        }

        return ShareContentPayload(
            category = category,
            badge = badge,
            title = subjectName,
            subtitle = subtitleText,
            heroPhotoUrl = customHighlightPhotoUrl ?: subject?.photoUrl,
            customCrestUrl = clubConfig.customCrestUrl,
            statHighlight = statHighlight,
            rows = rows,
            defaultCaption = caption
        )
    }

    fun weeklyHighlightsOverview(
        highlights: ClubHighlights,
        matchSummary: MatchSummary,
        clubConfig: ClubConfig,
        players: List<Player>
    ): ShareContentPayload {
        val byId = players.associateBy { it.id }
        val winner = TeamDrawEngine.winningTeamOfRound(matchSummary)
        val scorer = resolveHighlightSubject(
            highlights.topScorerOfDayId,
            matchSummary.topScorerGuest,
            byId,
            matchSummary
        )
        val assist = resolveHighlightSubject(
            highlights.topAssistOfDayId,
            matchSummary.topAssistGuest,
            byId,
            matchSummary
        )
        val mvp = resolveHighlightSubject(
            highlights.mvpOfDayId,
            matchSummary.mvpGuest,
            byId,
            matchSummary
        )

        val scorerGoals = scorer?.weeklyGoals ?: 0
        val assistCount = assist?.weeklyAssists ?: 0
        val mvpGoals = mvp?.weeklyGoals ?: 0
        val mvpAssists = mvp?.weeklyAssists ?: 0

        val rows = buildList {
            winner?.let {
                add(ShareRowItem("TIME", it.name, "${it.wins}V ${it.draws}E ${it.losses}D"))
            }
            add(
                ShareRowItem(
                    "ART",
                    scorer?.let { displayNameWithTag(it) } ?: "A definir",
                    "$scorerGoals ${if (scorerGoals == 1) "gol" else "gols"}"
                )
            )
            add(
                ShareRowItem(
                    "ASS",
                    assist?.let { displayNameWithTag(it) } ?: "A definir",
                    "$assistCount assist."
                )
            )
            add(
                ShareRowItem(
                    "MVP",
                    mvp?.let { displayNameWithTag(it) } ?: "A definir",
                    if (mvpGoals > 0 || mvpAssists > 0) "${mvpGoals}G • ${mvpAssists}A" else "★ ${String.format(Locale.US, "%.1f", mvp?.stars ?: 0f)}"
                )
            )
        }
        val caption = buildString {
            appendLine("📣 DESTAQUES DA SEMANA • SABADOU FC")
            appendLine("📅 ${highlights.roundLabel}")
            appendLine()
            winner?.let {
                appendLine("🏆 Time da Semana: ${it.name} (${it.wins}V • ${it.draws}E • ${it.losses}D)")
            }
            appendLine("⚽ Artilheiro da rodada: ${scorer?.let { displayNameWithTag(it) } ?: "A definir"} ($scorerGoals ${if (scorerGoals == 1) "gol" else "gols"})")
            appendLine("🎯 Assistências da rodada: ${assist?.let { displayNameWithTag(it) } ?: "A definir"} ($assistCount assist.)")
            appendLine("⭐ Craque do Dia: ${mvp?.let { displayNameWithTag(it) } ?: "A definir"}")
            appendLine()
            append("Confira o resumo completo no app Sabadou FC! #SabadouFC")
        }
        return ShareContentPayload(
            category = ShareCategory.WEEKLY_HIGHLIGHTS,
            badge = "DESTAQUES DA SEMANA",
            title = highlights.roundLabel,
            subtitle = clubConfig.clubName,
            heroPhotoUrl = highlights.teamOfTheWeekPhotoUrl
                ?: highlights.mvpPhotoUrl
                ?: highlights.topScorerPhotoUrl,
            customCrestUrl = clubConfig.customCrestUrl,
            statHighlight = winner?.let { "${it.name}: ${it.wins}V • ${it.draws}E • ${it.losses}D" } ?: "RESUMO DA RODADA",
            rows = rows,
            defaultCaption = caption
        )
    }

    fun seasonRanking(
        category: RankingCategory,
        players: List<Player>,
        clubConfig: ClubConfig
    ): ShareContentPayload {
        val top5 = TeamDrawEngine.rankingForCategory(players, category).take(5)
        val rows = top5.map { (pos, p) ->
            val v = TeamDrawEngine.valueForCategory(p, category)
            val unit = if (v == 1) category.shortUnit else category.pluralUnit
            ShareRowItem("${pos}º", p.name, "$v $unit")
        }
        val caption = buildString {
            appendLine("📊 RANKING DE ${category.title.uppercase()} • SABADOU FC")
            appendLine()
            top5.forEach { (pos, p) ->
                val v = TeamDrawEngine.valueForCategory(p, category)
                val unit = if (v == 1) category.shortUnit else category.pluralUnit
                val medal = when (pos) {
                    1 -> "🥇"
                    2 -> "🥈"
                    3 -> "🥉"
                    else -> "${pos}º"
                }
                appendLine("$medal ${p.name} — $v $unit")
            }
            appendLine()
            append("Temporada oficial • #SabadouFC")
        }
        return ShareContentPayload(
            category = ShareCategory.SEASON_RANKING,
            badge = "RANKING OFICIAL",
            title = category.title,
            subtitle = "${clubConfig.clubName} • Temporada",
            heroPhotoUrl = top5.firstOrNull()?.second?.photoUrl,
            customCrestUrl = clubConfig.customCrestUrl,
            statHighlight = "TOP ${top5.size} DA TEMPORADA",
            rows = rows,
            defaultCaption = caption
        )
    }

    fun myStats(
        player: Player,
        allPlayers: List<Player>,
        clubConfig: ClubConfig
    ): ShareContentPayload {
        val positions = TeamDrawEngine.playerAllPositions(allPlayers, player.id)
        val rows = positions.map { pos ->
            ShareRowItem("${pos.position}º", pos.category.title, "${pos.value} ${pos.category.shortUnit}")
        }
        val caption = buildString {
            appendLine("⚡ MEU DESEMPENHO • SABADOU FC")
            appendLine("👤 ${player.name} (★ ${String.format(Locale.US, "%.1f", player.stars)})")
            appendLine()
            positions.forEach { pos ->
                appendLine("• ${pos.category.title}: ${pos.value} (${pos.position}º lugar)")
            }
            appendLine()
            append("Bora pra próxima pelada! #SabadouFC")
        }
        return ShareContentPayload(
            category = ShareCategory.MY_STATS,
            badge = "MINHA TEMPORADA",
            title = player.name,
            subtitle = clubConfig.clubName,
            heroPhotoUrl = player.photoUrl,
            customCrestUrl = clubConfig.customCrestUrl,
            statHighlight = "${player.goals}G • ${player.assists}A • ${player.wins}V",
            rows = rows,
            defaultCaption = caption
        )
    }

    fun matchDayTeams(
        matchSummary: MatchSummary,
        teams: List<MatchTeam>,
        players: List<Player>,
        clubConfig: ClubConfig,
        guests: List<GuestParticipant> = emptyList()
    ): ShareContentPayload {
        val byId = players.associateBy { it.id }
        val guestsById = (matchSummary.guestSnapshot + guests).associateBy { it.id }
        val rows = teams.take(5).map { team ->
            val score = "${team.wins}V ${team.draws}E ${team.losses}D"
            val previewNames = team.memberKeys.take(2).mapNotNull { key ->
                when {
                    key.startsWith("P:") -> key.removePrefix("P:").toLongOrNull()?.let {
                        byId[it]?.name?.split(" ")?.firstOrNull()
                    }
                    key.startsWith("G:") -> guestsById[key.removePrefix("G:")]?.name?.split(" ")?.firstOrNull()
                    else -> null
                }
            }.joinToString(", ")
            val detail = if (previewNames.isNotBlank()) "${team.name} ($previewNames...)" else team.name
            ShareRowItem("${team.memberKeys.size} JOG", detail, score)
        }
        val caption = buildString {
            appendLine("⚽ TIMES DA RODADA • SABADOU FC")
            appendLine("📅 ${matchSummary.roundLabel}")
            appendLine()
            teams.forEach { team ->
                appendLine("👕 ${team.name} (${team.wins}V / ${team.draws}E / ${team.losses}D)")
                val names = team.memberKeys.mapNotNull { key ->
                    when {
                        key.startsWith("P:") -> key.removePrefix("P:").toLongOrNull()?.let { byId[it]?.name }
                        key.startsWith("G:") -> {
                            val gName = guestsById[key.removePrefix("G:")]?.name ?: "Convidado"
                            "$gName (Convidado)"
                        }
                        else -> null
                    }
                }
                if (names.isNotEmpty()) {
                    appendLine("   ${names.joinToString(" • ")}")
                }
            }
            appendLine()
            append("Bom jogo a todos! #SabadouFC")
        }
        return ShareContentPayload(
            category = ShareCategory.MATCH_DAY_TEAMS,
            badge = if (matchSummary.finalized) "SÚMULA OFICIAL" else "TIMES SORTEADOS",
            title = matchSummary.roundLabel,
            subtitle = clubConfig.clubName,
            heroPhotoUrl = null,
            customCrestUrl = clubConfig.customCrestUrl,
            statHighlight = "${teams.size} EQUIPES ESCALADAS",
            rows = rows,
            defaultCaption = caption
        )
    }
}
