type ChargingWindow = {
  start: number;
  end: number;
  averageCleanPercentage: number;
};

export type ChargingWindowResult =
  | { status: 'found'; window: ChargingWindow }
  | { status: 'empty' | 'unavailable' | 'invalidResponse' };

export async function fetchChargingWindow(hours: number, signal: AbortSignal): Promise<ChargingWindowResult> {
  const search = new URLSearchParams({ hours: String(hours), days: '2' });
  const response = await fetch(`/api/energy/charging-window?${search}`, {
    headers: { Accept: 'application/json' },
    signal,
    cache: 'no-store',
    credentials: 'omit',
  });

  if (response.status === 204) return { status: 'empty' };
  if (!response.ok) return { status: 'unavailable' };

  const data: unknown = await response.json().catch(() => undefined);
  if (typeof data !== 'object' || data === null
    || !('instant' in data) || typeof data.instant !== 'string'
    || !('end' in data) || typeof data.end !== 'string'
    || !('averageCleanPercentage' in data) || typeof data.averageCleanPercentage !== 'number'
    || !Number.isFinite(data.averageCleanPercentage) || data.averageCleanPercentage < 0) {
    return { status: 'invalidResponse' };
  }

  const start = Date.parse(data.instant);
  const end = Date.parse(data.end);
  if (!Number.isFinite(start) || !(end > start)) return { status: 'invalidResponse' };

  return { status: 'found', window: { start, end, averageCleanPercentage: data.averageCleanPercentage } };
}
