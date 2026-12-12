import React from 'react';
import { ClipboardList, Clock } from 'lucide-react';
import { SectionHeader } from '../components/ClubComponents';
import type { ShareContentPayload } from '../share/shareModels';
import type { SabadouStore } from '../state/useSabadouStore';
import { StageFourMatchDayAndSummary } from './DrawAndMatchScreen';

interface MatchSummaryScreenProps {
  store: SabadouStore;
  onShare: (payload: ShareContentPayload) => void;
}

export const MatchSummaryScreen: React.FC<MatchSummaryScreenProps> = ({ store, onShare }) => {
  const isDirector = store.session.role === 'DIRECTOR';
  const hasTeams = store.teams.length > 0;
  const isPublishedMatchDay = store.drawState.stage === 'MATCH_DAY_PUBLISHED';

  if (isDirector) {
    return (
      <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
        <SectionHeader
          title="SÚMULA DA RODADA"
          subtitle="Registre resultados, gols e assistências da semana"
        />

        {hasTeams && (isPublishedMatchDay || store.matchSummary.finalized) ? (
          <StageFourMatchDayAndSummary store={store} onShare={onShare} mode="SUMMARY" />
        ) : (
          <div className="sport-card" style={{ padding: 24, textAlign: 'center' }}>
            <ClipboardList size={42} color="var(--text-secondary)" />
            <h3 className="font-display" style={{ margin: '10px 0 6px', fontSize: 24 }}>
              NENHUM TIME PUBLICADO PARA SÚMULA
            </h3>
            <p style={{ margin: '0 0 16px', fontSize: 13.5, color: 'var(--text-secondary)' }}>
              Abra a enquete, realize o sorteio equilibrado e publique os times na aba Sorteio para liberar o lançamento da súmula.
            </p>
            <button
              className="btn btn-primary"
              onClick={() => store.setCurrentDestination('DRAW_MATCH')}
            >
              Ir para o Sorteio
            </button>
          </div>
        )}
      </div>
    );
  }

  // Player view: 100% read-only; shows only when finalized
  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <SectionHeader
        title="SÚMULA OFICIAL"
        subtitle={store.matchSummary.roundLabel}
      />

      {store.matchSummary.finalized && store.matchSummary.teams.length > 0 ? (
        <StageFourMatchDayAndSummary store={store} onShare={onShare} mode="SUMMARY" />
      ) : (
        <div className="sport-card" style={{ padding: 26, textAlign: 'center' }}>
          <Clock size={44} color="var(--star-gold)" />
          <h3 className="font-display" style={{ margin: '12px 0 6px', fontSize: 25 }}>
            SÚMULA AGUARDANDO PUBLICAÇÃO
          </h3>
          <p style={{ margin: 0, fontSize: 14, color: 'var(--text-secondary)', lineHeight: 1.5 }}>
            Súmula da rodada aguardando publicação da diretoria. Assim que os resultados, gols e assistências forem encerrados, tudo aparecerá aqui!
          </p>
        </div>
      )}
    </div>
  );
};
