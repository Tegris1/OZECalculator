import { useEffect, useState } from 'react';
import { fetchDailyMix } from './dailyMix';
import type { DailyMix } from './dailyMix';
import MixChart from './MixChart';
import './App.css';

type MixRequest =
  | { status: 'loading' }
  | { status: 'ready'; days: DailyMix[] }
  | { status: 'error'; message: string };

const dateRange = new Intl.DateTimeFormat('en-GB', {
  day: 'numeric', month: 'long', year: 'numeric', timeZone: 'UTC',
});

export default function App() {
  const [mix, setMix] = useState<MixRequest>({ status: 'loading' });
  const [requestNumber, setRequestNumber] = useState(0);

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
            message: error instanceof Error && !(error instanceof TypeError)
              ? error.message
              : 'The generation mix is temporarily unavailable. Please try again.',
          });
        }
      });
    return () => request.abort();
  }, [requestNumber]);

  function refresh() {
    setMix({ status: 'loading' });
    setRequestNumber((number) => number + 1);
  }

  const days = mix.status === 'ready' ? mix.days : [];
  const period = days.length > 0
    ? dateRange.formatRange(Date.parse(days[0].date), Date.parse(days[days.length - 1].date))
    : null;
  const hasSlots = days.some((day) => day.slots.length > 0);

  return (
    <>
      <header className="site-header">
        <div className="site-header-inner">
          <div className="wordmark"><span className="brand-mark" aria-hidden="true"><i /><i /><i /><i /></span>OZE</div>
          <span className="grid-region">Great Britain grid</span>
        </div>
      </header>

      <main className="page-shell">
        <div className="page-heading">
          <div>
            <h1>Electricity generation mix</h1>
            <p>Three days of electricity generation, broken down by source every half hour.</p>
          </div>
          <button type="button" className="refresh-button" onClick={refresh} disabled={mix.status === 'loading'}>
            {mix.status === 'loading' ? 'Loading…' : mix.status === 'error' ? 'Try again' : 'Refresh data'}
          </button>
        </div>

        <section className="chart-card" aria-labelledby="chart-heading" aria-busy={mix.status === 'loading'}>
          <div className="card-heading">
            <div>
              <h2 id="chart-heading">Share of generation</h2>
              {period && <p className="chart-period">{period}</p>}
            </div>
            <span className="time-zone">London time</span>
          </div>

          {mix.status === 'loading' && <p className="chart-message" role="status">Loading generation data…</p>}
          {mix.status === 'error' && <p className="chart-message chart-error" role="alert">{mix.message}</p>}
          {mix.status === 'ready' && (
            hasSlots ? <MixChart days={days} /> : <p className="chart-message" role="status">No generation data is available for these days.</p>
          )}

          <footer className="card-footer">
            <span>Data from the <a href="https://carbonintensity.org.uk/">NESO Carbon Intensity API</a></span>
            {hasSlots && <span>Hover, tap, or use arrow keys to inspect a half hour.</span>}
          </footer>
        </section>
      </main>
    </>
  );
}
