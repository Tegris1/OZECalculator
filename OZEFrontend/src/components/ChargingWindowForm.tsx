import { useEffect, useRef, useState } from 'react';
import type { FormEvent } from 'react';
import { fetchChargingWindow } from '../api/chargingWindow';
import type { ChargingWindowResult } from '../api/chargingWindow';
import { chargingDurations } from '../chargingDurations';
import { formatters, messages } from '../i18n';
import type { Language } from '../i18n';
import './ChargingWindowForm.css';

type Lookup = ChargingWindowResult | { status: 'idle' | 'loading' };

export default function ChargingWindowForm({ language }: { language: Language }) {
  const [hours, setHours] = useState(chargingDurations[0]);
  const [lookup, setLookup] = useState<Lookup>({ status: 'idle' });
  const request = useRef<AbortController | null>(null);
  const copy = messages[language].charging;
  const { hour, percentage, slot } = formatters[language];
  const loading = lookup.status === 'loading';

  useEffect(() => () => request.current?.abort(), []);

  async function search(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (request.current) return;

    const controller = new AbortController();
    request.current = controller;
    setLookup({ status: 'loading' });
    try {
      const result = await fetchChargingWindow(hours, controller.signal);
      if (!controller.signal.aborted) setLookup(result);
    } catch {
      if (!controller.signal.aborted) setLookup({ status: 'unavailable' });
    } finally {
      request.current = null;
    }
  }

  return (
    <section id="charging" className="chart-card charging-card" aria-labelledby="charging-heading">
      <div className="card-heading">
        <div>
          <h2 id="charging-heading">{copy.heading}</h2>
          <p className="chart-period">{copy.horizon}</p>
        </div>
        <span className="time-zone">{messages[language].londonTime}</span>
      </div>

      <div className="charging-body">
        <form className="charging-form" onSubmit={search} aria-busy={loading}>
          <label>
            {copy.duration}
            <select
              value={hours}
              disabled={loading}
              onChange={(event) => {
                setHours(Number(event.target.value));
                setLookup({ status: 'idle' });
              }}
            >
              {chargingDurations.map((duration) => (
                <option key={duration} value={duration}>{hour.format(duration)}</option>
              ))}
            </select>
          </label>
          <button type="submit" className="refresh-button" disabled={loading}>
            {loading ? copy.searching : copy.search}
          </button>
        </form>

        {lookup.status === 'found' && (
          <div className="charging-result" role="status">
            <dl>
              <div><dt>{copy.start}</dt><dd>{slot.format(lookup.window.start)}</dd></div>
              <div><dt>{copy.end}</dt><dd>{slot.format(lookup.window.end)}</dd></div>
              <div><dt>{copy.cleanShare}</dt><dd>{percentage.format(lookup.window.averageCleanPercentage / 100)}</dd></div>
            </dl>
          </div>
        )}
        {lookup.status === 'empty' && <p className="charging-message" role="status">{copy.empty}</p>}
        {(lookup.status === 'unavailable' || lookup.status === 'invalidResponse') && (
          <p className="charging-message chart-error" role="alert">{copy[lookup.status]}</p>
        )}
      </div>
    </section>
  );
}
