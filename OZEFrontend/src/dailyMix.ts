export type GenerationSlot = {
  start: string;
  end: string;
  percentageBySource: Record<string, number>;
};

export type DailyMix = {
  date: string;
  slots: GenerationSlot[];
};

export type DailyMixErrorCode = 'accessDenied' | 'unavailable' | 'invalidResponse';

export class DailyMixError extends Error {
  readonly code: DailyMixErrorCode;

  constructor(code: DailyMixErrorCode) {
    super(code);
    this.code = code;
  }
}

export const LONDON = 'Europe/London';
export const DAY_IN_MS = 86_400_000;

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null && !Array.isArray(value);
}

function isGenerationSlot(value: unknown): value is GenerationSlot {
  if (!isRecord(value) || typeof value.start !== 'string' || typeof value.end !== 'string') {
    return false;
  }

  const start = Date.parse(value.start);
  const end = Date.parse(value.end);
  return Number.isFinite(start) && end > start
    && isRecord(value.percentageBySource)
    && Object.values(value.percentageBySource).every(
      (percentage) => typeof percentage === 'number' && Number.isFinite(percentage) && percentage >= 0,
    );
}

function isDailyMix(value: unknown): value is DailyMix {
  return isRecord(value) && typeof value.date === 'string'
    && /^\d{4}-\d{2}-\d{2}$/.test(value.date) && Number.isFinite(Date.parse(value.date))
    && Array.isArray(value.slots) && value.slots.every(isGenerationSlot);
}

export async function fetchDailyMix(signal: AbortSignal): Promise<DailyMix[]> {
  const response = await fetch('/api/getMix', {
    headers: { Accept: 'application/json' },
    signal,
  });

  if (!response.ok) {
    if (response.status === 401 || response.status === 403) {
      throw new DailyMixError('accessDenied');
    }
    throw new DailyMixError('unavailable');
  }

  const data: unknown = await response.json().catch(() => undefined);
  if (!Array.isArray(data) || !data.every(isDailyMix)) {
    throw new DailyMixError('invalidResponse');
  }
  return data;
}

const londonOffset = new Intl.DateTimeFormat('en-GB', {
  timeZone: LONDON,
  timeZoneName: 'longOffset',
});

export function londonMidnight(utcDate: number): number {
  // London changes its clocks after midnight, so the offset here is the midnight offset.
  const offset = londonOffset.formatToParts(utcDate).find((part) => part.type === 'timeZoneName');
  const [, sign, hours, minutes] = /GMT([+-])(\d{2}):(\d{2})/.exec(offset?.value ?? '') ?? [];
  const offsetMinutes = sign ? (sign === '+' ? 1 : -1) * (Number(hours) * 60 + Number(minutes)) : 0;
  return utcDate - offsetMinutes * 60_000;
}
