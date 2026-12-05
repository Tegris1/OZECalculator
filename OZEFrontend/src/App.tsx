import './styles/dashboard-card.css';
import { useCallback, useEffect, useRef, useState } from 'react';
import type { AccountSession } from './api/auth';
import windFarm from './assets/wind-farm.jpg';
import AccountAccess from './components/AccountAccess';
import ChargerReservations from './components/ChargerReservations';
import ChargingWindowForm from './components/ChargingWindowForm';
import GenerationMixSection from './components/GenerationMixSection';
import { messages } from './i18n';
import type { Language } from './i18n';
import './pages/DashboardPage.css';

const languageStorageKey = 'oze-language';

function getInitialLanguage(): Language {
  try {
    const savedLanguage = window.localStorage.getItem(languageStorageKey);
    if (savedLanguage === 'en' || savedLanguage === 'pl') return savedLanguage;
  } catch {
    // The browser's preferences still apply when storage is disabled.
  }

  const preferredLanguage = navigator.languages
    .map((locale) => locale.toLowerCase().split('-')[0])
    .find((locale) => locale === 'en' || locale === 'pl');
  return preferredLanguage ?? 'en';
}

export default function App() {
  const [language, setLanguage] = useState(getInitialLanguage);
  const [session, setSession] = useState<AccountSession | null>(null);
  const dashboard = useRef<HTMLElement>(null);
  const copy = messages[language];

  const expireSession = useCallback((token: string) => {
    setSession((current) => current?.token === token ? null : current);
  }, []);

  useEffect(() => {
    document.documentElement.lang = language;
    document.title = `${copy.title} · OZE`;
    const description = document.querySelector<HTMLMetaElement>('meta[name="description"]');
    if (description) description.content = copy.description;
  }, [language, copy]);

  useEffect(() => {
    const element = dashboard.current;
    if (!element) return;

    let frame: number | undefined;
    const updateParallax = () => {
      if (frame !== undefined) return;
      frame = window.requestAnimationFrame(() => {
        const distance = Math.min(element.offsetHeight, Math.max(0, window.scrollY));
        element.style.setProperty('--background-offset', `${distance * 0.24}px`);
        frame = undefined;
      });
    };

    updateParallax();
    window.addEventListener('scroll', updateParallax, { passive: true });
    window.addEventListener('resize', updateParallax);
    return () => {
      window.removeEventListener('scroll', updateParallax);
      window.removeEventListener('resize', updateParallax);
      if (frame !== undefined) window.cancelAnimationFrame(frame);
    };
  }, []);

  function chooseLanguage(nextLanguage: Language) {
    setLanguage(nextLanguage);
    try {
      window.localStorage.setItem(languageStorageKey, nextLanguage);
    } catch {
      // The selected language still applies to the current page.
    }
  }

  return (
    <>
      <header className="site-header">
        <div className="site-header-inner">
          <a className="wordmark" href="#top"><span className="brand-mark" aria-hidden="true"><i /><i /><i /><i /></span>OZE</a>
          <nav className="site-nav" aria-label={copy.dashboardNavigation}>
            <a href="#generation">{copy.chartHeading}</a>
            <a href="#charging">{copy.charging.heading}</a>
            <a href="#reservations">{copy.reservations.heading}</a>
          </nav>
          <div className="header-controls">
            <div className="language-switch" role="group" aria-label={copy.language}>
              <button type="button" lang="en" aria-pressed={language === 'en'} onClick={() => chooseLanguage('en')}>
                English
              </button>
              <button type="button" lang="pl" aria-pressed={language === 'pl'} onClick={() => chooseLanguage('pl')}>
                Polski
              </button>
            </div>
            <AccountAccess language={language} session={session} setSession={setSession} />
          </div>
        </div>
      </header>

      <main className="dashboard" id="top" ref={dashboard}>
        <img className="dashboard-background" src={windFarm} alt="" fetchPriority="high" width={1536} height={1024} />
        <div className="page-shell">
          <GenerationMixSection language={language} />
          <ChargingWindowForm language={language} />
          <ChargerReservations language={language} token={session?.token ?? null} onSessionExpired={expireSession} />
        </div>
      </main>
    </>
  );
}
