import { useEffect, useState } from 'react';
import { DailyMixError, fetchDailyMix } from './api/dailyMix';
import type { DailyMix, DailyMixErrorCode } from './api/dailyMix';
import { formatters, messages } from './i18n';
import type { Language } from './i18n';
import ChargingWindowForm from './ChargingWindowForm';
import MixChart from './MixChart';
import './App.css';

type MixRequest =
  | { status: 'loading' }
  | { status: 'ready'; days: DailyMix[] }
  | { status: 'error'; code: DailyMixErrorCode };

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
  const [mix, setMix] = useState<MixRequest>({ status: 'loading' });
  const [requestNumber, setRequestNumber] = useState(0);
  const copy = messages[language];

  useEffect(() => {
    document.documentElement.lang = language;
    document.title = `${copy.title} · OZE`;
    const description = document.querySelector<HTMLMetaElement>('meta[name="description"]');
    if (description) description.content = copy.description;
  }, [language, copy]);

  useEffect(() => {
    const request = new AbortController();
    fetchDailyMix(request.signal)
      .then((days) => {
        if (!request.signal.aborted) setMix({ status: 'ready', days });
      })
      .catch((error: unknown) => {
        if (!request.signal.aborted) {
          setMix({
            status: 'error',
            code: error instanceof DailyMixError ? error.code : 'unavailable',
          });
        }
      });
    return () => request.abort();
  }, [requestNumber]);

  function chooseLanguage(nextLanguage: Language) {
    setLanguage(nextLanguage);
    try {
      window.localStorage.setItem(languageStorageKey, nextLanguage);
    } catch {
      // The selected language still applies to the current page.
    }
  }

  function refresh() {
    setMix({ status: 'loading' });
    setRequestNumber((number) => number + 1);
  }

  const days = mix.status === 'ready' ? mix.days : [];
  const { dateRange } = formatters[language];
  const period = days.length > 0
    ? dateRange.formatRange(Date.parse(days[0].date), Date.parse(days[days.length - 1].date))
    : null;
  const hasSlots = days.some((day) => day.slots.length > 0);

  return (
    <>
      <header className="site-header">
        <div className="site-header-inner">
          <div className="wordmark"><span className="brand-mark" aria-hidden="true"><i /><i /><i /><i /></span>OZE</div>
          <span className="grid-region">{copy.region}</span>
          <div className="language-switch" role="group" aria-label={copy.language}>
            <button type="button" lang="en" aria-pressed={language === 'en'} onClick={() => chooseLanguage('en')}>
              English
            </button>
            <button type="button" lang="pl" aria-pressed={language === 'pl'} onClick={() => chooseLanguage('pl')}>
              Polski
            </button>
          </div>
        </div>
      </header>

      <main className="page-shell">
        <div className="page-heading">
          <div>
            <h1>{copy.title}</h1>
            <p>{copy.introduction}</p>
          </div>
          <button type="button" className="refresh-button" onClick={refresh} disabled={mix.status === 'loading'}>
            {mix.status === 'loading' ? copy.loading : mix.status === 'error' ? copy.retry : copy.refresh}
          </button>
        </div>

        <section className="chart-card" aria-labelledby="chart-heading" aria-busy={mix.status === 'loading'}>
          <div className="card-heading">
            <div>
              <h2 id="chart-heading">{copy.chartHeading}</h2>
              {period && <p className="chart-period">{period}</p>}
            </div>
            <span className="time-zone">{copy.londonTime}</span>
          </div>

          {mix.status === 'loading' && <p className="chart-message" role="status">{copy.loadingData}</p>}
          {mix.status === 'error' && <p className="chart-message chart-error" role="alert">{copy.errors[mix.code]}</p>}
          {mix.status === 'ready' && (
            hasSlots
              ? <MixChart days={days} language={language} />
              : <p className="chart-message" role="status">{copy.noData}</p>
          )}

          <footer className="card-footer">
            <span>{copy.dataSource} <a href="https://carbonintensity.org.uk/" lang="en">NESO Carbon Intensity API</a></span>
            {hasSlots && <span>{copy.inspect}</span>}
          </footer>
        </section>
        <ChargingWindowForm language={language} />
      </main>
    </>
  );
}
