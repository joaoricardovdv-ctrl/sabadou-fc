import React, { useEffect, useState } from 'react';
import {
  Award,
  ClipboardList,
  Dice5,
  Download,
  Home,
  LogOut,
  Menu,
  MinusCircle,
  RefreshCw,
  Settings,
  Sparkles,
  Target,
  TrendingDown,
  Trophy,
  Users,
  Wallet,
  X,
} from 'lucide-react';
import { ClubCrestLogo } from './components/ClubComponents';
import { AuthScreen } from './screens/AuthScreen';
import { DrawAndMatchScreen } from './screens/DrawAndMatchScreen';
import { HomeScreen } from './screens/HomeScreen';
import { JogadoresScreen } from './screens/JogadoresScreen';
import { MatchSummaryScreen } from './screens/MatchSummaryScreen';
import { MensalidadesScreen } from './screens/MensalidadesScreen';
import { RankingsScreen } from './screens/RankingsScreen';
import { type BeforeInstallPromptEvent, SettingsScreen } from './screens/SettingsScreen';
import { SharePreviewModal } from './share/SharePreviewModal';
import type { ShareContentPayload } from './share/shareModels';
import { useSabadouStore } from './state/useSabadouStore';
import { DESTINATION_LABELS, type AppDestination } from './types/models';

export const App: React.FC = () => {
  const store = useSabadouStore();
  const [drawerOpen, setDrawerOpen] = useState(false);
  const [sharePayload, setSharePayload] = useState<ShareContentPayload | null>(null);
  const [installPrompt, setInstallPrompt] = useState<BeforeInstallPromptEvent | null>(null);

  useEffect(() => {
    const handler = (e: Event) => {
      e.preventDefault();
      setInstallPrompt(e as BeforeInstallPromptEvent);
    };
    window.addEventListener('beforeinstallprompt', handler);
    return () => window.removeEventListener('beforeinstallprompt', handler);
  }, []);

  const handleTriggerInstall = async () => {
    if (!installPrompt) return;
    await installPrompt.prompt();
    const choice = await installPrompt.userChoice;
    if (choice.outcome === 'accepted') {
      setInstallPrompt(null);
      store.showToast('Sabadou FC instalado na tela inicial!');
    }
  };

  if (!store.isReady) {
    return (
      <div
        style={{
          minHeight: '100dvh',
          display: 'flex',
          flexDirection: 'column',
          alignItems: 'center',
          justifyContent: 'center',
          gap: 14,
          background: '#0B1333',
          color: '#FFFFFF',
        }}
      >
        <ClubCrestLogo size={78} />
        <div className="font-display" style={{ fontSize: 28 }}>
          SABADOU FOOTBALL CLUB
        </div>
        <div style={{ fontSize: 13, color: '#94A7CE' }}>Sincronizando dados do clube...</div>
      </div>
    );
  }

  if (store.session.role === 'NONE') {
    return (
      <>
        <AuthScreen store={store} />
        {store.toastMessage && <div className="toast">{store.toastMessage}</div>}
      </>
    );
  }

  const isDirector = store.session.role === 'DIRECTOR';
  const unlinkedCount = store.players.filter((p) => !p.linkedEmail).length;

  const navItems: Array<{
    dest: AppDestination;
    label: string;
    icon: React.ReactNode;
    directorOnly?: boolean;
    badgeCount?: number;
    redDot?: boolean;
  }> = [
    { dest: 'HOME', label: 'Home & Destaques', icon: <Home size={18} /> },
    { dest: 'DRAW_MATCH', label: 'Sorteio & Enquete', icon: <Dice5 size={18} /> },
    { dest: 'MATCH_SUMMARY', label: 'Súmula da Rodada', icon: <ClipboardList size={18} /> },
    {
      dest: 'DUES',
      label: 'Mensalidades',
      icon: <Wallet size={18} />,
      badgeCount: isDirector ? store.pendingDuesPlayers.length : undefined,
      redDot: !isDirector && store.isLoggedInPlayerDuesPending,
    },
    {
      dest: 'PLAYERS',
      label: 'Elenco / Jogadores',
      icon: <Users size={18} />,
      directorOnly: true,
      badgeCount: unlinkedCount > 0 ? unlinkedCount : undefined,
    },
    { dest: 'GOALS', label: 'Artilharia', icon: <Target size={18} /> },
    { dest: 'ASSISTS', label: 'Assistências', icon: <Sparkles size={18} /> },
    { dest: 'WINS', label: 'Vitórias', icon: <Trophy size={18} /> },
    { dest: 'DRAWS', label: 'Empates', icon: <MinusCircle size={18} /> },
    { dest: 'LOSSES', label: 'Derrotas', icon: <TrendingDown size={18} /> },
    { dest: 'SETTINGS', label: 'Configurações', icon: <Settings size={18} /> },
  ];

  const visibleNav = navItems.filter((item) => !item.directorOnly || isDirector);

  const navigate = (dest: AppDestination) => {
    store.setCurrentDestination(dest);
    setDrawerOpen(false);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const renderSidebarContent = () => (
    <div style={{ display: 'flex', flexDirection: 'column', height: '100%', padding: 14 }}>
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 16 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 10, minWidth: 0 }}>
          <ClubCrestLogo customCrestUrl={store.clubConfig.customCrestUrl} size={44} />
          <div style={{ minWidth: 0 }}>
            <div className="font-display" style={{ fontSize: 21, lineHeight: 1.05, color: '#FFFFFF' }}>
              {store.clubConfig.clubName.toUpperCase()}
            </div>
            <div style={{ fontSize: 11.5, color: '#94A7CE', marginTop: 2 }}>
              {isDirector ? 'Painel da Diretoria' : store.loggedInPlayer?.name ?? 'Jogador'}
            </div>
          </div>
        </div>
        {drawerOpen && (
          <button className="icon-btn" onClick={() => setDrawerOpen(false)} aria-label="Fechar menu">
            <X size={20} color="#FFFFFF" />
          </button>
        )}
      </div>

      <div style={{ display: 'flex', flexDirection: 'column', gap: 4, flex: 1 }}>
        {visibleNav.map((item) => {
          const active = store.currentDestination === item.dest;
          return (
            <button
              key={item.dest}
              className={`drawer-nav-item ${active ? 'active' : ''}`}
              onClick={() => navigate(item.dest)}
            >
              {item.icon}
              <span style={{ flex: 1 }}>{item.label}</span>
              {item.redDot && (
                <span
                  style={{
                    width: 9,
                    height: 9,
                    borderRadius: '50%',
                    background: '#FF4D5E',
                    boxShadow: '0 0 8px rgba(255,77,94,0.9)',
                  }}
                />
              )}
              {item.badgeCount !== undefined && item.badgeCount > 0 && (
                <span
                  style={{
                    background: active ? 'rgba(255,255,255,0.25)' : 'var(--accent-red)',
                    color: '#FFFFFF',
                    fontSize: 11,
                    fontWeight: 800,
                    padding: '2px 7px',
                    borderRadius: 999,
                  }}
                >
                  {item.badgeCount}
                </span>
              )}
            </button>
          );
        })}
      </div>

      <div style={{ paddingTop: 12, borderTop: '1px solid rgba(255,255,255,0.1)', display: 'flex', flexDirection: 'column', gap: 6 }}>
        {installPrompt && (
          <button
            className="btn btn-green btn-sm"
            style={{ width: '100%' }}
            onClick={handleTriggerInstall}
          >
            <Download size={15} /> Instalar App
          </button>
        )}
        <button className="drawer-nav-item" style={{ color: '#FF8A95' }} onClick={store.logout}>
          <LogOut size={18} /> Sair da Conta
        </button>
      </div>
    </div>
  );

  const renderScreen = () => {
    switch (store.currentDestination) {
      case 'HOME':
        return <HomeScreen store={store} onShare={setSharePayload} />;
      case 'PLAYERS':
        return isDirector ? (
          <JogadoresScreen store={store} />
        ) : (
          <HomeScreen store={store} onShare={setSharePayload} />
        );
      case 'GOALS':
        return <RankingsScreen store={store} category="GOALS" onShare={setSharePayload} />;
      case 'ASSISTS':
        return <RankingsScreen store={store} category="ASSISTS" onShare={setSharePayload} />;
      case 'WINS':
        return <RankingsScreen store={store} category="WINS" onShare={setSharePayload} />;
      case 'DRAWS':
        return <RankingsScreen store={store} category="DRAWS" onShare={setSharePayload} />;
      case 'LOSSES':
        return <RankingsScreen store={store} category="LOSSES" onShare={setSharePayload} />;
      case 'DRAW_MATCH':
        return <DrawAndMatchScreen store={store} onShare={setSharePayload} />;
      case 'MATCH_SUMMARY':
        return <MatchSummaryScreen store={store} onShare={setSharePayload} />;
      case 'DUES':
        return <MensalidadesScreen store={store} />;
      case 'SETTINGS':
        return (
          <SettingsScreen
            store={store}
            onShare={setSharePayload}
            installPrompt={installPrompt}
            onTriggerInstall={handleTriggerInstall}
          />
        );
    }
  };

  return (
    <div className="app-shell">
      <aside className="desktop-sidebar">{renderSidebarContent()}</aside>

      {drawerOpen && (
        <div className="drawer-overlay" onClick={() => setDrawerOpen(false)}>
          <div className="drawer-sheet" onClick={(e) => e.stopPropagation()}>
            {renderSidebarContent()}
          </div>
        </div>
      )}

      <div className="main-column">
        <header className="topbar">
          <div className="topbar-inner">
            <div style={{ display: 'flex', alignItems: 'center', gap: 8, minWidth: 0 }}>
              <button
                className="icon-btn mobile-menu-btn"
                onClick={() => setDrawerOpen(true)}
                aria-label="Abrir menu"
                style={{ position: 'relative' }}
              >
                <Menu size={22} color="#FFFFFF" />
                {!isDirector && store.isLoggedInPlayerDuesPending && (
                  <span
                    style={{
                      position: 'absolute',
                      top: 8,
                      right: 8,
                      width: 8,
                      height: 8,
                      borderRadius: '50%',
                      background: '#FF4D5E',
                    }}
                  />
                )}
              </button>
              <ClubCrestLogo customCrestUrl={store.clubConfig.customCrestUrl} size={34} />
              <div style={{ minWidth: 0 }}>
                <div
                  className="font-display"
                  style={{
                    fontSize: 20,
                    lineHeight: 1.05,
                    whiteSpace: 'nowrap',
                    overflow: 'hidden',
                    textOverflow: 'ellipsis',
                  }}
                >
                  {DESTINATION_LABELS[store.currentDestination].toUpperCase()}
                </div>
                <div style={{ fontSize: 11, color: '#94A7CE', display: 'flex', alignItems: 'center', gap: 4 }}>
                  <Award size={11} />
                  {isDirector ? 'Diretoria' : store.loggedInPlayer?.name ?? 'Atleta'}
                </div>
              </div>
            </div>

            <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
              {installPrompt && (
                <button
                  className="btn btn-primary btn-sm"
                  style={{ minHeight: 34, padding: '4px 10px' }}
                  onClick={handleTriggerInstall}
                >
                  <Download size={14} /> Instalar
                </button>
              )}
              <button
                className="icon-btn"
                onClick={() => store.refreshFromCloud(false)}
                aria-label="Sincronizar com Supabase"
                disabled={store.isSyncing}
              >
                <RefreshCw size={18} color="#FFFFFF" className={store.isSyncing ? 'spin' : ''} />
              </button>
            </div>
          </div>
        </header>

        {store.syncError && (
          <div
            style={{
              background: 'rgba(225,29,46,0.2)',
              color: '#FFB4BC',
              fontSize: 12.5,
              textAlign: 'center',
              padding: '8px 14px',
              borderBottom: '1px solid rgba(225,29,46,0.4)',
            }}
          >
            Aviso de conexão: {store.syncError}
          </div>
        )}

        <main className="page-container">{renderScreen()}</main>
      </div>

      <SharePreviewModal
        payload={sharePayload}
        onClose={() => setSharePayload(null)}
        onNotify={store.showToast}
      />

      {store.toastMessage && <div className="toast">{store.toastMessage}</div>}
    </div>
  );
};
export default App;
