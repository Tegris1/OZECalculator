import { useEffect, useState } from 'react';
import { DailyMixError, fetchDailyMix } from '../api/dailyMix';
import type { DailyMix, DailyMixErrorCode } from '../api/dailyMix';
import { formatters, messages } from '../i18n';
import type { Language } from '../i18n';
import MixChart from './MixChart';

type MixRequest =
  | { status: 'loading' }
  | { status: 'ready'; days: DailyMix[] }
  | { status: 'error'; code: DailyMixErrorCode };

export default function GenerationMixSection({ language }: { language: Language }) {
  const [mix, setMix] = useState<MixRequest>({ status: 'loading' });
  const [requestNumber, setRequestNumber] = useState(0);
  const copy = messages[language];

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
    </>
  );
}
