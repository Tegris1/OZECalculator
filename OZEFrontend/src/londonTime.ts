export const LONDON = 'Europe/London';
export const DAY_IN_MS = 86_400_000;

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
