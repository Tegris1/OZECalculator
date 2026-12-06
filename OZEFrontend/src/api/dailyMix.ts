export type GenerationSlot = {
  start: string;
  end: string;
  percentageBySource: Record<string, number>;
};

export type DailyMix = {
  date: string;
  slots: GenerationSlot[];
};

export type DailyCleanShare =
  | { date: string; status: 'ready'; percentage: number }
  | { date: string; status: 'incomplete' | 'unavailable' };

export type DailyMixErrorCode = 'accessDenied' | 'unavailable' | 'invalidResponse';

export class DailyMixError extends Error {
  readonly code: DailyMixErrorCode;

  constructor(code: DailyMixErrorCode) {
    super(code);
    this.code = code;
  }
}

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

export async function fetchDailyCleanShare(date: string, signal: AbortSignal): Promise<DailyCleanShare> {
  const query = new URLSearchParams({ date });
  const response = await fetch(`/api/energy/daily-clean-percentage?${query}`, {
    headers: { Accept: 'application/json' },
    cache: 'no-store',
    signal,
  });
  if (response.status === 204) return { date, status: 'incomplete' };
  if (!response.ok) return { date, status: 'unavailable' };

  const data: unknown = await response.json().catch(() => undefined);
  if (!isRecord(data) || data.date !== date || typeof data.cleanPercentage !== 'number'
    || !Number.isFinite(data.cleanPercentage) || data.cleanPercentage < 0) {
    return { date, status: 'unavailable' };
  }
  return { date, status: 'ready', percentage: data.cleanPercentage };
}
