package com.example.domain

import com.example.data.model.DuesConfig
import com.example.data.model.Player
import java.net.URLEncoder
import java.util.Calendar
import java.util.Locale

data class PlayerDuesStatus(
    val isPaid: Boolean,
    val statusBadge: String,
    val detailSubtitle: String,
    val extraMonthsAhead: Int
)

object DuesEngine {

    const val PLAN_MENSAL = "MENSAL"
    const val PLAN_ADIANTADO = "ADIANTADO"
    const val PLAN_ANUAL = "ANUAL"

    val DEBTOR_BADGE_PRESETS = listOf(
        "💸 Jogou devendo",
        "🚨 Pendente",
        "⚽ Fiado na pelada",
        "⏳ Atrasado",
        "🧾 Aguardando Pix"
    )

    private val MONTH_NAMES_PT = listOf(
        "Janeiro", "Fevereiro", "Março", "Abril", "Maio", "Junho",
        "Julho", "Agosto", "Setembro", "Outubro", "Novembro", "Dezembro"
    )

    private val MONTH_SHORT_PT = listOf(
        "Jan", "Fev", "Mar", "Abr", "Mai", "Jun",
        "Jul", "Ago", "Set", "Out", "Nov", "Dez"
    )

    private val YEAR_MONTH_REGEX = Regex("^(\\d{4})-(0[1-9]|1[0-2])$")

    fun currentYearMonth(calendar: Calendar = Calendar.getInstance()): String {
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1
        return String.format(Locale.US, "%04d-%02d", year, month)
    }

    fun isValidYearMonth(ym: String?): Boolean {
        return !ym.isNullOrBlank() && YEAR_MONTH_REGEX.matches(ym.trim())
    }

    fun parseYearMonth(ym: String): Pair<Int, Int>? {
        val match = YEAR_MONTH_REGEX.matchEntire(ym.trim()) ?: return null
        val year = match.groupValues[1].toIntOrNull() ?: return null
        val month = match.groupValues[2].toIntOrNull() ?: return null
        return year to month
    }

    fun addMonths(yearMonth: String, monthsToAdd: Int): String {
        val (year, month) = parseYearMonth(yearMonth) ?: return yearMonth
        val totalMonths = year * 12 + (month - 1) + monthsToAdd
        val targetYear = Math.floorDiv(totalMonths, 12)
        val targetMonth = Math.floorMod(totalMonths, 12) + 1
        return String.format(Locale.US, "%04d-%02d", targetYear, targetMonth)
    }

    fun monthsBetween(fromYearMonth: String, toYearMonth: String): Int {
        val (fromY, fromM) = parseYearMonth(fromYearMonth) ?: return 0
        val (toY, toM) = parseYearMonth(toYearMonth) ?: return 0
        return (toY - fromY) * 12 + (toM - fromM)
    }

    fun formatMonthFullPtBr(yearMonth: String): String {
        val (year, month) = parseYearMonth(yearMonth) ?: return yearMonth
        return "${MONTH_NAMES_PT[month - 1]}/$year"
    }

    fun formatMonthShortPtBr(yearMonth: String): String {
        val (year, month) = parseYearMonth(yearMonth) ?: return yearMonth
        return "${MONTH_SHORT_PT[month - 1]}/$year"
    }

    /**
     * Automatically evaluates whether a player is paid for [currentYm] by comparing
     * `pago_ate_mes` against [currentYm]. Month rollover is completely automatic.
     */
    fun evaluateStatus(player: Player, currentYm: String = currentYearMonth()): PlayerDuesStatus {
        val paidUntil = player.paidUntilMonth?.trim()?.takeIf { isValidYearMonth(it) }
        if (paidUntil == null) {
            return PlayerDuesStatus(
                isPaid = false,
                statusBadge = "Pendente",
                detailSubtitle = "Em aberto • ${formatMonthShortPtBr(currentYm)}",
                extraMonthsAhead = 0
            )
        }

        val diff = monthsBetween(currentYm, paidUntil)
        if (diff < 0) {
            return PlayerDuesStatus(
                isPaid = false,
                statusBadge = "Pendente",
                detailSubtitle = "Último pago: ${formatMonthShortPtBr(paidUntil)}",
                extraMonthsAhead = 0
            )
        }

        val isAnnual = player.planType.equals(PLAN_ANUAL, ignoreCase = true) || diff >= 11
        val badge = when {
            isAnnual -> "Pago • Anual"
            diff > 0 -> "Pago • +$diff ${if (diff == 1) "mês" else "meses"}"
            else -> "Pago • Mês atual"
        }
        val subtitle = when {
            diff > 0 -> "Quitado até ${formatMonthShortPtBr(paidUntil)}"
            else -> "Quitado • ${formatMonthShortPtBr(currentYm)}"
        }

        return PlayerDuesStatus(
            isPaid = true,
            statusBadge = badge,
            detailSubtitle = subtitle,
            extraMonthsAhead = diff
        )
    }

    fun computePaidUntilForAdvanceMonths(currentYm: String, totalMonths: Int): String {
        val safeMonths = totalMonths.coerceIn(1, 24)
        return addMonths(currentYm, safeMonths - 1)
    }

    fun computePaidUntilForFullYear(currentYm: String): String {
        return addMonths(currentYm, 11)
    }

    fun renderBillingMessage(
        player: Player,
        config: DuesConfig,
        currentYm: String = currentYearMonth(),
        customTemplate: String? = null
    ): String {
        val template = customTemplate?.takeIf { it.isNotBlank() } ?: config.billingMessageTemplate
        val monthLabel = formatMonthFullPtBr(currentYm)
        return template
            .replace("{nome}", player.name, ignoreCase = true)
            .replace("{mes}", monthLabel, ignoreCase = true)
            .replace("{pix}", config.pixKey, ignoreCase = true)
    }

    fun sanitizeWhatsappDigits(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val digits = raw.filter { it.isDigit() }
        if (digits.isEmpty()) return ""
        return when {
            digits.length == 10 || digits.length == 11 -> "55$digits"
            else -> digits
        }
    }

    fun buildWhatsappUrl(rawPhone: String?, message: String): String {
        val encoded = URLEncoder.encode(message, "UTF-8").replace("+", "%20")
        val digits = sanitizeWhatsappDigits(rawPhone)
        return if (digits.isNotEmpty()) {
            "https://wa.me/$digits?text=$encoded"
        } else {
            "https://wa.me/?text=$encoded"
        }
    }

    fun buildEmailSubject(config: DuesConfig, currentYm: String = currentYearMonth()): String {
        return "${config.title.ifBlank { "Mensalidade Sabadou FC" }} • ${formatMonthFullPtBr(currentYm)}"
    }

    fun buildPendingGroupListMessage(
        players: List<Player>,
        config: DuesConfig,
        currentYm: String = currentYearMonth()
    ): String {
        val pending = players
            .filter { !evaluateStatus(it, currentYm).isPaid }
            .sortedBy { it.name.lowercase(Locale.getDefault()) }

        val monthLabel = formatMonthFullPtBr(currentYm)
        if (pending.isEmpty()) {
            return "✅ *${config.title}* ($monthLabel)\n\n" +
                "🎉 Todos os atletas estão em dia com a mensalidade deste mês! Valeu, rapaziada! ⚽🔥"
        }

        val sb = StringBuilder()
        sb.append("⚽ *${config.title.ifBlank { "MENSALIDADE SABADOU FC" }}*\n")
        sb.append("📅 Referência: *$monthLabel*\n")
        sb.append("📋 Pendentes (${pending.size}/${players.size}):\n\n")
        pending.forEachIndexed { idx, player ->
            val badgePart = player.debtorBadge?.takeIf { it.isNotBlank() }?.let { " — $it" } ?: " — ⚠️ Pendente"
            sb.append("${idx + 1}. ${player.name}$badgePart\n")
        }
        sb.append("\n💳 *Chave Pix:* ${config.pixKey}\n")
        if (config.description.isNotBlank()) {
            sb.append("ℹ️ ${config.description}\n")
        }
        sb.append("\nEnviem o comprovante no grupo assim que pagar! 🙌")
        return sb.toString()
    }
}
