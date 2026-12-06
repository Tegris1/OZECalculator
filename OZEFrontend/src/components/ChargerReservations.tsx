import { useCallback, useEffect, useRef, useState } from 'react';
import type { FormEvent } from 'react';
import { cancelReservation, createReservation, fetchChargers, fetchMyReservations, fetchReservations, ReservationError } from '../api/chargerReservations';
import type { ChargerReservation, ReservationErrorCode } from '../api/chargerReservations';
import { chargingDurations } from '../chargingDurations';
import { formatters, messages } from '../i18n';
import type { Language } from '../i18n';
import { DAY_IN_MS, londonDateTimeValue, londonMidnight, parseLondonDateTime } from '../londonTime';
import './ChargerReservations.css';

const DAYS_IN_WEEK = 7;
const HOUR_IN_MS = 3_600_000;

type Feedback = 'created' | 'cancelled' | 'invalidStart' | 'invalidDuration' | 'past' | ReservationErrorCode;
type PendingReservation = { kind: 'booking' } | { kind: 'cancellation'; id: string };
type LoadResult<T> = { status: 'ready'; data: T } | { status: 'error'; code: ReservationErrorCode };
type SessionProps = { language: Language; onSessionExpired: (token: string) => void };

function errorCode(error: unknown): ReservationErrorCode {
  return error instanceof ReservationError ? error.code : 'unavailable';
}

function useReservationData<T>(load: (signal: AbortSignal) => Promise<T>, revision = 0) {
  const [finished, setFinished] = useState<{ revision: number; attempt: number; result: LoadResult<T> } | null>(null);
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    const request = new AbortController();
    load(request.signal).then(
      (data) => {
        if (!request.signal.aborted) setFinished({ revision, attempt, result: { status: 'ready', data } });
      },
      (error: unknown) => {
        if (!request.signal.aborted) setFinished({ revision, attempt, result: { status: 'error', code: errorCode(error) } });
      },
    );
    return () => request.abort();
  }, [load, revision, attempt]);

  const result = finished?.revision === revision && finished.attempt === attempt
    ? finished.result : { status: 'loading' as const };
  return { result, retry: () => setAttempt((count) => count + 1) };
}

function startOfWeek(timestamp: number): number {
  const date = new Date(londonDateTimeValue(timestamp).slice(0, 10));
  const daysSinceMonday = (date.getUTCDay() + 6) % DAYS_IN_WEEK;
  return date.getTime() - daysSinceMonday * DAY_IN_MS;
}

function overlaps(reservation: ChargerReservation, start: number, end: number): boolean {
  return reservation.start < end && reservation.end > start;
}

export default function ChargerReservations({ language, token, onSessionExpired }: SessionProps & { token: string | null }) {
  const [revision, setRevision] = useState(0);
  const [week, setWeek] = useState(() => startOfWeek(Date.now()));
  const [feedback, setFeedback] = useState<Feedback | null>(null);
  const [pending, setPending] = useState<PendingReservation | null>(null);
  const submission = useRef<AbortController | null>(null);
  const { result: catalog, retry: reloadCatalog } = useReservationData(fetchChargers);
  const { result: calendar, retry: reloadCalendar } = useReservationData(fetchReservations, revision);
  const text = messages[language];
  const copy = text.reservations;
  const { calendarDay, clockTime, dateRange, hour } = formatters[language];
  const weekDays = Array.from({ length: DAYS_IN_WEEK }, (_, day) => week + day * DAY_IN_MS);
  const submitting = pending !== null;

  useEffect(() => () => submission.current?.abort(), [token]);

  async function reserve(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!token || submission.current) return;
    const fields = new FormData(event.currentTarget);
    const chargerId = Number(fields.get('charger'));
    const start = parseLondonDateTime(String(fields.get('start')));
    const duration = Number(fields.get('duration'));
    if (start === undefined) {
      setFeedback('invalidStart');
      return;
    }
    if (start < Date.now()) {
      setFeedback('past');
      return;
    }
    if (!chargingDurations.includes(duration)) {
      setFeedback('invalidDuration');
      return;
    }

    const end = start + duration * HOUR_IN_MS;
    const saved = await changeReservation({ kind: 'booking' },
      (accessToken, signal) => createReservation(chargerId, start, end, accessToken, signal));
    if (saved) setWeek(startOfWeek(start));
  }

  function cancel(id: string) {
    void changeReservation({ kind: 'cancellation', id },
      (accessToken, signal) => cancelReservation(id, accessToken, signal));
  }

  async function changeReservation(
    operation: PendingReservation,
    send: (accessToken: string, signal: AbortSignal) => Promise<void>,
  ): Promise<boolean> {
    if (!token || submission.current) return false;
    const request = new AbortController();
    submission.current = request;
    setPending(operation);
    setFeedback(null);
    try {
      await send(token, request.signal);
      if (request.signal.aborted) return false;
      setFeedback(operation.kind === 'booking' ? 'created' : 'cancelled');
      setRevision((value) => value + 1);
      return true;
    } catch (error) {
      if (request.signal.aborted) return false;
      const code = errorCode(error);
      setFeedback(code);
      if (code === 'sessionExpired') onSessionExpired(token);
      if (code === 'conflict') reloadCalendar();
      if (code === 'unknownCharger') reloadCatalog();
      if (code === 'unknownReservation') setRevision((value) => value + 1);
      return false;
    } finally {
      if (submission.current === request) {
        submission.current = null;
        setPending(null);
      }
    }
  }

  return (
    <section id="reservations" className="chart-card reservation-card" aria-labelledby="reservations-heading">
      <header className="card-heading">
        <h2 id="reservations-heading">{copy.heading}</h2>
        <span className="time-zone">{text.londonTime}</span>
      </header>

      <div className="reservation-content">
        <div className="reservation-details">
          <div>
            {catalog.status === 'loading' && <p role="status">{copy.loadingChargers}</p>}
            {catalog.status === 'error' && (
              <>
                <p className="reservation-feedback" role="alert">{copy.catalogError}</p>
                <button type="button" className="refresh-button" onClick={reloadCatalog}>{text.retry}</button>
              </>
            )}
            {catalog.status === 'ready' && (catalog.data.length === 0 ? (
              <p className="reservation-empty">{copy.noChargers}</p>
            ) : (
              <form className="reservation-form" aria-busy={submitting} onSubmit={reserve} onChange={() => setFeedback(null)}>
                <label>
                  {copy.charger}
                  <select name="charger" disabled={submitting}>
                    {catalog.data.map(({ id, name }) => <option key={id} value={id}>{name}</option>)}
                  </select>
                </label>
                <label>
                  {copy.startsAt}
                  <input type="datetime-local" name="start" required disabled={submitting} />
                </label>
                <label>
                  {text.charging.duration}
                  <select name="duration" disabled={submitting}>
                    {chargingDurations.map((duration) => (
                      <option key={duration} value={duration}>{hour.format(duration)}</option>
                    ))}
                  </select>
                </label>
                <button type="submit" className="refresh-button reservation-submit" disabled={!token || submitting}>
                  {pending?.kind === 'booking' ? copy.booking : copy.create}
                </button>
              </form>
            ))}
            {feedback && (
              <p className="reservation-feedback" role={feedback === 'created' || feedback === 'cancelled' ? 'status' : 'alert'}>
                {copy[feedback]}
              </p>
            )}
          </div>

          <section aria-labelledby="reservation-list-heading">
            <h3 id="reservation-list-heading">{copy.list}</h3>
            {token ? (
              <MyReservations key={token} language={language} token={token} revision={revision}
                onSessionExpired={onSessionExpired} pending={pending} onCancel={cancel} />
            ) : <p className="reservation-empty">{copy.signInToReserve}</p>}
          </section>
        </div>

        <section className="reservation-calendar" aria-labelledby="reservation-calendar-heading">
          <div className="reservation-calendar-header">
            <div>
              <h3 id="reservation-calendar-heading">{copy.calendar}</h3>
              <p className="chart-period" aria-live="polite">{dateRange.formatRange(week, weekDays[6])}</p>
            </div>
            <div className="reservation-week-controls">
              <button
                type="button" className="refresh-button"
                onClick={() => setWeek((current) => current - DAYS_IN_WEEK * DAY_IN_MS)}
              >
                {copy.previousWeek}
              </button>
              <button
                type="button" className="refresh-button"
                onClick={() => setWeek((current) => current + DAYS_IN_WEEK * DAY_IN_MS)}
              >
                {copy.nextWeek}
              </button>
              <button type="button" className="refresh-button" onClick={reloadCalendar} disabled={calendar.status === 'loading'}>
                {calendar.status === 'error' ? text.retry : text.refresh}
              </button>
            </div>
          </div>
          {calendar.status === 'loading' && <p role="status">{text.loading}</p>}
          {calendar.status === 'error' && <p className="reservation-feedback" role="alert">{copy.calendarError}</p>}
          <ul className="reservation-week">
            {weekDays.map((day) => {
              const start = londonMidnight(day);
              const end = londonMidnight(day + DAY_IN_MS);
              return (
                <li key={day}>
                  <h4>{calendarDay.format(day)}</h4>
                  {calendar.status === 'ready' && calendar.data.filter((item) => overlaps(item, start, end)).map((item) => (
                    <p className="reservation-event" key={item.id}>
                      <strong>{item.chargerName}</strong>
                      <span>{clockTime.format(Math.max(item.start, start))} – {clockTime.format(Math.min(item.end, end))}</span>
                    </p>
                  ))}
                </li>
              );
            })}
          </ul>
        </section>
      </div>
    </section>
  );
}

function MyReservations({
  language, token, revision, onSessionExpired, pending, onCancel,
}: SessionProps & { token: string; revision: number; pending: PendingReservation | null; onCancel: (id: string) => void }) {
  const load = useCallback((signal: AbortSignal) => fetchMyReservations(token, signal), [token]);
  const { result, retry } = useReservationData(load, revision);
  const text = messages[language];
  const copy = text.reservations;
  const { slot } = formatters[language];

  useEffect(() => {
    if (result.status === 'error' && result.code === 'sessionExpired') onSessionExpired(token);
  }, [result, token, onSessionExpired]);

  if (result.status === 'loading') return <p role="status">{text.loading}</p>;
  if (result.status === 'error') {
    return (
      <>
        <p className="reservation-feedback" role="alert">{copy.myReservationsError}</p>
        <button type="button" className="refresh-button" onClick={retry}>{text.retry}</button>
      </>
    );
  }
  if (result.data.length === 0) return <p className="reservation-empty">{copy.empty}</p>;

  return (
    <ul className="reservation-list">
      {result.data.map(({ id, chargerName, start, end }) => (
        <li key={id}>
          <div>
            <strong>{chargerName}</strong>
            <p>{slot.format(start)} – {slot.format(end)}</p>
          </div>
          <button type="button" className="refresh-button" disabled={pending !== null}
            aria-label={`${copy.cancel} · ${chargerName} · ${slot.format(start)}`}
            onClick={() => onCancel(id)}>
            {pending?.kind === 'cancellation' && pending.id === id ? copy.cancelling : copy.cancel}
          </button>
        </li>
      ))}
    </ul>
  );
}
