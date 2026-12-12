import type { DuesConfig, Player } from '../types/models';

export interface PlayerDuesStatus {
  isPaid: boolean;
  statusBadge: string;
  detailSubtitle: string;
  extraMonthsAhead: number;
}

const MONTH_NAMES_PT = [
  'Janeiro',
  'Fevereiro',
  'Março',
  'Abril',
  'Maio',
  'Junho',
  'Julho',
  'Agosto',
  'Setembro',
  'Outubro',
  'Novembro',
  'Dezembro',
];

const MONTH_SHORT_PT = [
  'Jan',
  'Fev',
  'Mar',
  'Abr',
  'Mai',
  'Jun',
  'Jul',
  'Ago',
  'Set',
  'Out',
  'Nov',
  'Dez',
];

const YM_REGEX = /^(\d{4})-(0[1-9]|1[0-2])$/;

export const DuesEngine = {
  PLAN_MENSAL: 'MENSAL',
  PLAN_ADIANTADO: 'ADIANTADO',
  PLAN_ANUAL: 'ANUAL',

  DEBTOR_BADGE_PRESETS: [
    '💸 Jogou devendo',
    '🚨 Pendente',
    '⚽ Fiado na pelada',
    '⏳ Atrasado',
    '🧾 Aguardando Pix',
  ],

  currentYearMonth(date: Date = new Date()): string {
    const y = date.getFullYear();
    const m = String(date.getMonth() + 1).padStart(2, '0');
    return `${y}-${m}`;
  },

  isValidYearMonth(ym: string | null | undefined): boolean {
    return Boolean(ym && YM_REGEX.test(ym.trim()));
  },

  parseYearMonth(ym: string): [number, number] | null {
    const match = YM_REGEX.exec(ym.trim());
    if (!match) return null;
    return [Number(match[1]), Number(match[2])];
  },

  addMonths(yearMonth: string, monthsToAdd: number): string {
    const parsed = this.parseYearMonth(yearMonth);
    if (!parsed) return yearMonth;
    const [year, month] = parsed;
    const total = year * 12 + (month - 1) + monthsToAdd;
    const targetYear = Math.floor(total / 12);
    const targetMonth = (((total % 12) + 12) % 12) + 1;
    return `${String(targetYear).padStart(4, '0')}-${String(targetMonth).padStart(2, '0')}`;
  },

  monthsBetween(fromYm: string, toYm: string): number {
    const from = this.parseYearMonth(fromYm);
    const to = this.parseYearMonth(toYm);
    if (!from || !to) return 0;
    return (to[0] - from[0]) * 12 + (to[1] - from[1]);
  },

  formatMonthFullPtBr(ym: string): string {
    const parsed = this.parseYearMonth(ym);
    if (!parsed) return ym;
    return `${MONTH_NAMES_PT[parsed[1] - 1]}/${parsed[0]}`;
  },

  formatMonthShortPtBr(ym: string): string {
    const parsed = this.parseYearMonth(ym);
    if (!parsed) return ym;
    return `${MONTH_SHORT_PT[parsed[1] - 1]}/${parsed[0]}`;
  },

  evaluateStatus(player: Player, currentYm: string = this.currentYearMonth()): PlayerDuesStatus {
    const paidUntil =
      player.paidUntilMonth && this.isValidYearMonth(player.paidUntilMonth)
        ? player.paidUntilMonth.trim()
        : null;

    if (!paidUntil) {
      return {
        isPaid: false,
        statusBadge: 'Pendente',
        detailSubtitle: `Em aberto • ${this.formatMonthShortPtBr(currentYm)}`,
        extraMonthsAhead: 0,
      };
    }

    const diff = this.monthsBetween(currentYm, paidUntil);
    if (diff < 0) {
      return {
        isPaid: false,
        statusBadge: 'Pendente',
        detailSubtitle: `Último pago: ${this.formatMonthShortPtBr(paidUntil)}`,
        extraMonthsAhead: 0,
      };
    }

    const isAnnual = player.planType.toUpperCase() === this.PLAN_ANUAL || diff >= 11;
    const statusBadge = isAnnual
      ? 'Pago • Anual'
      : diff > 0
        ? `Pago • +${diff} ${diff === 1 ? 'mês' : 'meses'}`
        : 'Pago • Mês atual';
    const detailSubtitle =
      diff > 0
        ? `Quitado até ${this.formatMonthShortPtBr(paidUntil)}`
        : `Quitado • ${this.formatMonthShortPtBr(currentYm)}`;

    return {
      isPaid: true,
      statusBadge,
      detailSubtitle,
      extraMonthsAhead: diff,
    };
  },

  computePaidUntilForAdvanceMonths(currentYm: string, totalMonths: number): string {
    const safe = Math.min(24, Math.max(1, totalMonths));
    return this.addMonths(currentYm, safe - 1);
  },

  computePaidUntilForFullYear(currentYm: string): string {
    return this.addMonths(currentYm, 11);
  },

  renderBillingMessage(
    player: Player,
    config: DuesConfig,
    currentYm: string = this.currentYearMonth(),
    customTemplate?: string
  ): string {
    const template =
      customTemplate && customTemplate.trim().length > 0
        ? customTemplate
        : config.billingMessageTemplate;
    const monthLabel = this.formatMonthFullPtBr(currentYm);
    return template
      .replace(/\{nome\}/gi, player.name)
      .replace(/\{mes\}/gi, monthLabel)
      .replace(/\{pix\}/gi, config.pixKey);
  },

  sanitizeWhatsappDigits(raw: string | null | undefined): string {
    if (!raw) return '';
    const digits = raw.replace(/\D/g, '');
    if (!digits) return '';
    if (digits.length === 10 || digits.length === 11) return `55${digits}`;
    return digits;
  },

  buildWhatsappUrl(rawPhone: string | null | undefined, message: string): string {
    const encoded = encodeURIComponent(message);
    const digits = this.sanitizeWhatsappDigits(rawPhone);
    return digits ? `https://wa.me/${digits}?text=${encoded}` : `https://wa.me/?text=${encoded}`;
  },

  buildEmailUrl(email: string, config: DuesConfig, message: string, currentYm: string): string {
    const subject = `${config.title || 'Mensalidade Sabadou FC'} • ${this.formatMonthFullPtBr(currentYm)}`;
    return `mailto:${encodeURIComponent(email)}?subject=${encodeURIComponent(subject)}&body=${encodeURIComponent(message)}`;
  },

  buildPendingGroupListMessage(
    players: Player[],
    config: DuesConfig,
    currentYm: string = this.currentYearMonth()
  ): string {
    const pending = players
      .filter((p) => !this.evaluateStatus(p, currentYm).isPaid)
      .sort((a, b) => a.name.toLowerCase().localeCompare(b.name.toLowerCase(), 'pt-BR'));

    const monthLabel = this.formatMonthFullPtBr(currentYm);
    if (pending.length === 0) {
      return `✅ *${config.title}* (${monthLabel})\n\n🎉 Todos os atletas estão em dia com a mensalidade deste mês! Valeu, rapaziada! ⚽🔥`;
    }

    const lines: string[] = [
      `⚽ *${config.title || 'MENSALIDADE SABADOU FC'}*`,
      `📅 Referência: *${monthLabel}*`,
      `📋 Pendentes (${pending.length}/${players.length}):`,
      '',
    ];
    pending.forEach((p, idx) => {
      const badge = p.debtorBadge && p.debtorBadge.trim() ? ` — ${p.debtorBadge.trim()}` : ' — ⚠️ Pendente';
      lines.push(`${idx + 1}. ${p.name}${badge}`);
    });
    lines.push('');
    lines.push(`💳 *Chave Pix:* ${config.pixKey}`);
    if (config.description.trim()) {
      lines.push(`ℹ️ ${config.description.trim()}`);
    }
    lines.push('');
    lines.push('Enviem o comprovante no grupo assim que pagar! 🙌');
    return lines.join('\n');
  },
};
