import React, { useEffect, useMemo, useState } from 'react';
import {
  Award,
  Download,
  FileText,
  Handshake,
  Home,
  LogOut,
  Menu,
  RefreshCw,
  Scale,
  Settings,
  Shuffle,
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
import { SettingsScreen } from './screens/SettingsScreen';
import { useSabadouStore } from './state/useSabadouStore';
import { DESTINATION_LABELS, type AppDestination } from './types/models';

interface BeforeInstallPromptEvent extends Event {
  prompt: () => Promise<void>;
  userChoice: Promise<{ outcome: 'accepted' | 'dismissed' }>;
}

function iconForDestination(dest: AppDestination) {
  switch (dest) {
    case 'HOME':
      return <Home size={18} />;
    case 'PLAYERS':
      return <Users size={18} />;
    case 'GOALS':
      return <Award size={18} />;
    case 'ASSISTS':
      return <Handshake size={18} />;
    case 'WINS':
      return <Trophy size={18} />;
    case 'LOSSES':
      return <TrendingDown size={18} />;
    case 'DRAWS':
      return <Scale size={18} />;
    case 'DRAW_MATCH':
      return <Shuffle size={18} />;
    case 'MATCH_SUMMARY':
      return <FileText size={18} />;
    case 'DUES':
      return <Wallet size={18} />;
    case 'SETTINGS':
      return <Settings size={18} />;
  }
}

export const App: React.FC = () => {
  const store = useSabadouStore();
  const [drawerOpen, setDrawerOpen] = useState(false);
  const [showLogoutConfirm, setShowLogoutConfirm] = useState(false);
  const [deferredInstallPrompt, setDeferredInstallPrompt] =
    useState<BeforeInstallPromptEvent | null>(null);

  useEffect(() => {
    const handler = (e: Event) => {
      e.preventDefault();
      setDeferredInstallPrompt(e as BeforeInstallPromptEvent);
    };
    window.addEventListener('beforeinstallprompt', handler);
    return () => window.removeEventListener('beforeinstallprompt', handler);
  }, []);

  const triggerPwaInstall = async () => {
    if (!deferredInstallPrompt) return;
    await deferredInstallPrompt.prompt();
    const choice = await deferredInstallPrompt.userChoice;
    if (choice.outcome === 'accepted') {
      store.showToast('Sabadou FC instalado na tela inicial!');
      setDeferredInstallPrompt(null);
    }
  };

  const isDirector = store.session.role === 'DIRECTOR';
  const menuItems = useMemo<AppDestination[]>(() => {
    const list: AppDestination[] = ['HOME'];
    if (isDirector) list.push('PLAYERS');
    list.push(
      'GOALS',
      'ASSISTS',
      'WINS',
      'LOSSES',
      'DRAWS',
      'DRAW_MATCH',
      'MATCH_SUMMARY',
      'DUES',
      'SETTINGS'
    );
    return list;
  }, [isDirector]);

  if (!store.isReady) {
    return (
      <div
        style={{
          minHeight: '100dvh',
          background: 'var(--screen-bg)',
          display: 'flex',
          flexDirection: 'column',
          alignItems: 'center',
          justifyContent: 'center',
          gap: 16,
        }}
      >
        <ClubCrestLogo customCrestUrl={store.clubConfig.customCrestUrl} size={96} />
        <RefreshCw size={28} color="var(--accent-red)" className="spin" />
        <span style={{ fontSize: 13.5, color: 'var(--text-secondary)' }}>
          Conectando ao Sabadou FC...
        </span>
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

  const navigate = (dest: AppDestination) => {
    store.setCurrentDestination(dest);
    setDrawerOpen(false);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const renderSidebarContent = (showCloseBtn: boolean) => (
    <div style={{ display: 'flex', flexDirection: 'column', height: '100%', padding: '16px 12px' }}>
      <div
        style={{
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          padding: '6px 8px 16px',
          borderBottom: '1px solid rgba(255,255,255,0.1)',
          marginBottom: 12,
        }}
      >
        <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
          <ClubCrestLogo customCrestUrl={store.clubConfig.customCrestUrl} size={50} />
          <div>
            <div className="font-display" style={{ fontSize: 24, fontWeight: 700, color: '#FFFFFF', lineHeight: 1 }}>
              SABADOU FC
            </div>
            <div style={{ fontSize: 12, color: '#94A7CE', marginTop: 3 }}>
              {isDirector ? 'Diretoria' : store.loggedInPlayer?.name ?? 'Jogador'}
            </div>
          </div>
        </div>
        {showCloseBtn && (
          <button
            className="icon-btn"
            onClick={() => setDrawerOpen(false)}
            style={{ color: '#FFFFFF' }}
            aria-label="Fechar menu"
          >
            <X size={20} />
          </button>
        )}
      </div>

      <nav style={{ flex: 1, display: 'flex', flexDirection: 'column', gap: 4 }}>
        {menuItems.map((dest) => {
          const active = store.currentDestination === dest;
          const badgeCount =
            dest === 'DUES' && isDirector && store.pendingDuesPlayers.length > 0
              ? store.pendingDuesPlayers.length
              : dest === 'PLAYERS' && isDirector
                ? store.availableSlots.length
                : 0;
          return (
            <button
              key={dest}
              className={`drawer-nav-item ${active ? 'active' : ''}`}
              onClick={() => navigate(dest)}
            >
              {iconForDestination(dest)}
              <span style={{ flex: 1 }}>{DESTINATION_LABELS[dest]}</span>
              {badgeCount > 0 && (
                <span
                  className="badge"
                  style={{
                    background: active ? 'rgba(255,255,255,0.22)' : 'rgba(225,29,46,0.85)',
                    color: '#FFFFFF',
                  }}
                >
                  {badgeCount}
                </span>
              )}
            </button>
          );
        })}
      </nav>

      <div
        style={{
          paddingTop: 12,
          marginTop: 12,
          borderTop: '1px solid rgba(255,255,255,0.1)',
          display: 'flex',
          flexDirection: 'column',
          gap: 6,
        }}
      >
        {deferredInstallPrompt && (
          <button
            className="btn btn-primary btn-sm"
            style={{ width: '100%' }}
            onClick={triggerPwaInstall}
          >
            <Download size={15} /> Instalar App (PWA)
          </button>
        )}
        <button
          className="drawer-nav-item"
          style={{ color: '#FF8A93' }}
          onClick={() => {
            setDrawerOpen(false);
            setShowLogoutConfirm(true);
          }}
        >
          <LogOut size={18} />
          <span>Sair da conta</span>
        </button>
      </div>
    </div>
  );

  return (
    <div className="app-shell">
      {/* Desktop Permanent Sidebar */}
      <aside className="desktop-sidebar">{renderSidebarContent(false)}</aside>

      {/* Mobile Drawer */}
      {drawerOpen && (
        <div className="drawer-overlay" onClick={() => setDrawerOpen(false)}>
          <aside className="drawer-sheet" onClick={(e) => e.stopPropagation()}>
            {renderSidebarContent(true)}
          </aside>
        </div>
      )}

      {/* Main Content Area */}
      <div className="main-column">
        <header className="topbar">
          <div className="topbar-inner">
            <button
              className="icon-btn mobile-menu-btn"
              onClick={() => setDrawerOpen(true)}
              aria-label="Abrir menu"
            >
              <Menu size={22} />
            </button>

            <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
              <ClubCrestLogo customCrestUrl={store.clubConfig.customCrestUrl} size={32} />
              <div style={{ textAlign: 'left' }}>
                <div className="font-display" style={{ fontSize: 22, fontWeight: 700, lineHeight: 1 }}>
                  {DESTINATION_LABELS[store.currentDestination].toUpperCase()}
                </div>
                <div style={{ fontSize: 11, color: '#94A7CE' }}>Sabadou Football Club</div>
              </div>
            </div>

            <div style={{ display: 'flex', alignItems: 'center', gap: 4 }}>
              {deferredInstallPrompt && (
                <button
                  className="icon-btn"
                  onClick={triggerPwaInstall}
                  aria-label="Instalar App"
                  title="Instalar App"
                >
                  <Download size={19} />
                </button>
              )}
              <button
                className="icon-btn"
                onClick={() => store.refreshFromCloud(false)}
                aria-label="Atualizar dados"
                title="Sincronizar com Supabase"
              >
                <RefreshCw size={19} className={store.isSyncing ? 'spin' : ''} />
              </button>
            </div>
          </div>
        </header>

        <main className="page-container">
          {store.syncError && (
            <div
              className="sport-card"
              style={{
                padding: '10px 14px',
                borderColor: 'var(--accent-red)',
                fontSize: 12.5,
                color: '#FF8A93',
              }}
            >
              Aviso de sincronização: {store.syncError}
            </div>
          )}

          {store.currentDestination === 'HOME' && <HomeScreen store={store} />}
          {store.currentDestination === 'PLAYERS' && isDirector && (
            <JogadoresScreen store={store} />
          )}
          {store.currentDestination === 'GOALS' && (
            <RankingsScreen store={store} category="GOALS" />
          )}
          {store.currentDestination === 'ASSISTS' && (
            <RankingsScreen store={store} category="ASSISTS" />
          )}
          {store.currentDestination === 'WINS' && (
            <RankingsScreen store={store} category="WINS" />
          )}
          {store.currentDestination === 'LOSSES' && (
            <RankingsScreen store={store} category="LOSSES" />
          )}
          {store.currentDestination === 'DRAWS' && (
            <RankingsScreen store={store} category="DRAWS" />
          )}
          {store.currentDestination === 'DRAW_MATCH' && <DrawAndMatchScreen store={store} />}
          {store.currentDestination === 'MATCH_SUMMARY' && <MatchSummaryScreen store={store} />}
          {store.currentDestination === 'DUES' && <MensalidadesScreen store={store} />}
          {store.currentDestination === 'SETTINGS' && (
            <SettingsScreen
              store={store}
              canInstallPwa={Boolean(deferredInstallPrompt)}
              onInstallPwa={triggerPwaInstall}
            />
          )}
        </main>
      </div>

      {/* Logout Confirmation */}
      {showLogoutConfirm && (
        <div className="overlay" onClick={() => setShowLogoutConfirm(false)}>
          <div className="modal-card" style={{ maxWidth: 380 }} onClick={(e) => e.stopPropagation()}>
            <h3 className="font-display" style={{ margin: '0 0 8px', fontSize: 24 }}>
              SAIR DA CONTA?
            </h3>
            <p style={{ margin: '0 0 18px', fontSize: 14, color: 'var(--text-secondary)' }}>
              Você voltará para a tela inicial de identificação do Sabadou FC.
            </p>
            <div className="grid-2">
              <button className="btn btn-outline" onClick={() => setShowLogoutConfirm(false)}>
                Cancelar
              </button>
              <button
                className="btn btn-primary"
                onClick={() => {
                  setShowLogoutConfirm(false);
                  store.logout();
                }}
              >
                Sair
              </button>
            </div>
          </div>
        </div>
      )}

      {store.toastMessage && <div className="toast">{store.toastMessage}</div>}
    </div>
  );
};
