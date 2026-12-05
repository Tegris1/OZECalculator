export const LONDON = 'Europe/London';
export const DAY_IN_MS = 86_400_000;

const londonOffset = new Intl.DateTimeFormat('en-GB', {
  timeZone: LONDON,
  timeZoneName: 'longOffset',
});

const londonDateTime = new Intl.DateTimeFormat('en-GB', {
  timeZone: LONDON, year: 'numeric', month: '2-digit', day: '2-digit',
  hour: '2-digit', minute: '2-digit', hourCycle: 'h23',
});

export function londonMidnight(utcDate: number): number {
  // London changes its clocks after midnight, so the offset here is the midnight offset.
  const offset = londonOffset.formatToParts(utcDate).find((part) => part.type === 'timeZoneName');
  const [, sign, hours, minutes] = /GMT([+-])(\d{2}):(\d{2})/.exec(offset?.value ?? '') ?? [];
  const offsetMinutes = sign ? (sign === '+' ? 1 : -1) * (Number(hours) * 60 + Number(minutes)) : 0;
  return utcDate - offsetMinutes * 60_000;
}

export function londonDateTimeValue(timestamp: number): string {
  const fields = Object.fromEntries(londonDateTime.formatToParts(timestamp).map(({ type, value }) => [type, value]));
  return `${fields.year}-${fields.month}-${fields.day}T${fields.hour}:${fields.minute}`;
}

export function parseLondonDateTime(value: string): number | undefined {
  const utcDate = Date.parse(value.slice(0, 10));
  const timeOfDay = Date.parse(`${value}Z`) - utcDate;
  if (!Number.isFinite(timeOfDay)) return undefined;

  // Try both midnight offsets on clock-change days. A repeated time uses its first occurrence.
  const first = londonMidnight(utcDate) + timeOfDay;
  const second = londonMidnight(utcDate + DAY_IN_MS) - DAY_IN_MS + timeOfDay;
  return [first, second].find((timestamp) => londonDateTimeValue(timestamp) === value);
}
