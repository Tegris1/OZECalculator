import { useEffect, useState } from 'react';
import { DailyMixError, fetchDailyCleanShare, fetchDailyMix } from '../api/dailyMix';
import type { DailyCleanShare, DailyMix, DailyMixErrorCode } from '../api/dailyMix';
import { formatters, messages } from '../i18n';
import type { Language } from '../i18n';
import { DAY_IN_MS, londonDateTimeValue } from '../londonTime';
import MixChart from './MixChart';
import './GenerationMixSection.css';

type MixRequest =
  | { status: 'loading' }
  | { status: 'ready'; days: DailyMix[] }
  | { status: 'error'; code: DailyMixErrorCode };

export default function GenerationMixSection({ language }: { language: Language }) {
  const [mix, setMix] = useState<MixRequest>({ status: 'loading' });
  const [cleanShares, setCleanShares] = useState<DailyCleanShare[] | null>(null);
  const [requestNumber, setRequestNumber] = useState(0);
  const copy = messages[language];

  useEffect(() => {
    const request = new AbortController();
    const today = Date.parse(londonDateTimeValue(Date.now()).slice(0, 10));
    const dates = [0, 1, 2].map((offset) => new Date(today + offset * DAY_IN_MS).toISOString().slice(0, 10));

    void Promise.all(dates.map((date) => fetchDailyCleanShare(date, request.signal)
      .catch((): DailyCleanShare => ({ date, status: 'unavailable' })))).then((shares) => {
      if (!request.signal.aborted) setCleanShares(shares);
    });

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
    setCleanShares(null);
    setRequestNumber((number) => number + 1);
  }

  const days = mix.status === 'ready' ? mix.days : [];
  const { dateRange, day, percentage } = formatters[language];
  const period = days.length > 0
    ? dateRange.formatRange(Date.parse(days[0].date), Date.parse(days[days.length - 1].date))
    : null;
  const hasSlots = days.some((day) => day.slots.length > 0);
  const cleanestShare = cleanShares?.reduce((highest, share) => (
    share.status === 'ready' ? Math.max(highest, share.percentage) : highest
  ), -Infinity);

  return (
    <section id="generation" className="chart-card" aria-labelledby="chart-heading" aria-busy={mix.status === 'loading'}>
      <div className="card-heading">
        <div>
          <h2 id="chart-heading">{copy.chartHeading}</h2>
          {period && <p className="chart-period">{period}</p>}
        </div>
        <div className="chart-controls">
          <span className="time-zone">{copy.londonTime}</span>
          <button type="button" className="refresh-button" onClick={refresh} disabled={mix.status === 'loading'}>
            {mix.status === 'loading' ? copy.loading : mix.status === 'error' ? copy.retry : copy.refresh}
          </button>
        </div>
      </div>

      <section className="daily-clean-shares" aria-labelledby="daily-clean-heading" aria-busy={cleanShares === null}>
        <h3 id="daily-clean-heading">{copy.dailyClean.heading}</h3>
        {cleanShares === null ? <p role="status">{copy.loading}</p> : (
          <ul>
            {cleanShares.map((share, index) => {
              const isCleanest = share.status === 'ready' && share.percentage === cleanestShare;
              return (
                <li key={share.date} className={isCleanest ? 'daily-cleanest' : undefined}>
                  <div className="daily-clean-date">
                    <strong>{copy.dailyClean.days[index]}</strong>
                    <time dateTime={share.date}>{day.format(Date.parse(share.date))}</time>
                  </div>
                  {share.status === 'ready' ? (
                    <div className="daily-clean-value">
                      <strong>{percentage.format(share.percentage / 100)}</strong>
                      {isCleanest && <span>{copy.dailyClean.cleanest}</span>}
                    </div>
                  ) : <p>{copy.dailyClean[share.status]}</p>}
                </li>
              );
            })}
          </ul>
        )}
      </section>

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
  );
}
