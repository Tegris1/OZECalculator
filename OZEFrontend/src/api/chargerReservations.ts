export type Charger = { id: number; name: string; timeZone: string };
export type ChargerReservation = { id: string; chargerId: number; chargerName: string; start: number; end: number };

export type ReservationErrorCode =
  | 'sessionExpired' | 'invalidDates' | 'unknownCharger' | 'unknownReservation'
  | 'conflict' | 'unavailable' | 'invalidResponse';

export class ReservationError extends Error {
  readonly code: ReservationErrorCode;

  constructor(code: ReservationErrorCode) {
    super(code);
    this.code = code;
  }
}

const chargersPath = '/api/chargers';
const reservationPath = `${chargersPath}/reservations`;

async function request(path: string, options: RequestInit) {
  const headers = new Headers(options.headers);
  headers.set('Accept', 'application/json');
  const response = await fetch(path, { ...options, headers, cache: 'no-store', credentials: 'omit', redirect: 'error' });
  if (!response.ok) {
    switch (response.status) {
      case 401:
      case 403: throw new ReservationError('sessionExpired');
      case 400: throw new ReservationError('invalidDates');
      case 404: throw new ReservationError(options.method === 'DELETE' ? 'unknownReservation' : 'unknownCharger');
      case 409: throw new ReservationError('conflict');
      default: throw new ReservationError('unavailable');
    }
  }
  return response;
}

async function readList(response: Response): Promise<unknown[]> {
  const data: unknown = await response.json().catch(() => undefined);
  if (!Array.isArray(data)) throw new ReservationError('invalidResponse');
  return data;
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function isId(value: unknown): value is number {
  return typeof value === 'number' && Number.isSafeInteger(value) && value > 0;
}

export async function fetchChargers(signal: AbortSignal): Promise<Charger[]> {
  return (await readList(await request(chargersPath, { signal }))).map((value) => {
    if (!isRecord(value) || !isId(value.id) || typeof value.name !== 'string' || typeof value.timeZone !== 'string') {
      throw new ReservationError('invalidResponse');
    }
    return { id: value.id, name: value.name, timeZone: value.timeZone };
  });
}

async function readReservations(response: Response): Promise<ChargerReservation[]> {
  return (await readList(response)).map((value) => {
    if (!isRecord(value) || typeof value.id !== 'string' || !isId(value.chargerId)
      || typeof value.chargerName !== 'string' || typeof value.startDate !== 'string' || typeof value.endDate !== 'string') {
      throw new ReservationError('invalidResponse');
    }
    const start = Date.parse(value.startDate);
    const end = Date.parse(value.endDate);
    if (!Number.isFinite(start) || !(end > start)) throw new ReservationError('invalidResponse');
    return { id: value.id, chargerId: value.chargerId, chargerName: value.chargerName, start, end };
  });
}

export async function fetchReservations(signal: AbortSignal) {
  return readReservations(await request(reservationPath, { signal }));
}

export async function fetchMyReservations(token: string, signal: AbortSignal) {
  return readReservations(await request(`${reservationPath}/mine`, {
    signal, headers: { Authorization: `Bearer ${token}` },
  }));
}

export async function createReservation(chargerId: number, start: number, end: number, token: string, signal: AbortSignal) {
  const response = await request(`${chargersPath}/${chargerId}/reservations`, {
    method: 'POST',
    headers: { Authorization: `Bearer ${token}`, 'Content-Type': 'application/json' },
    body: JSON.stringify({ startDate: new Date(start).toISOString(), endDate: new Date(end).toISOString() }),
    signal,
  });
  if (response.status !== 201) throw new ReservationError('invalidResponse');
}

export async function cancelReservation(id: string, token: string, signal: AbortSignal) {
  const response = await request(`${reservationPath}/${encodeURIComponent(id)}`, {
    method: 'DELETE', headers: { Authorization: `Bearer ${token}` }, signal,
  });
  if (response.status !== 204) throw new ReservationError('invalidResponse');
}
