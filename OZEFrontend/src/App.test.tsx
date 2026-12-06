import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { beforeEach, expect, test, vi } from 'vitest';
import App from './App';
import { server } from './test/server';

beforeEach(() => {
  vi.spyOn(window.navigator, 'languages', 'get').mockReturnValue(['en-GB']);
  server.use(
    http.get('/api/getMix', () => HttpResponse.json([])),
    http.get('/api/energy/daily-clean-percentage', () => new HttpResponse(null, { status: 204 })),
    http.get('/api/chargers', () => HttpResponse.json([])),
    http.get('/api/chargers/reservations', () => HttpResponse.json([])),
  );
});

test('finds a six-hour charging window within two forecast days while signed out', async () => {
  const search = vi.fn<(query: Record<string, string>, authorization: string | null) => void>();
  server.use(http.get('/api/energy/charging-window', ({ request }) => {
    search(Object.fromEntries(new URL(request.url).searchParams), request.headers.get('authorization'));
    return HttpResponse.json({
      instant: '2026-07-14T08:30:00Z',
      end: '2026-07-14T14:30:00Z',
      averageCleanPercentage: 76.5,
    });
  }));

  const user = userEvent.setup();
  render(<App />);

  expect(screen.getByRole('button', { name: 'Sign in' })).toBeVisible();
  const charging = within(screen.getByRole('region', { name: 'Optimal charging window' }));
  expect(charging.getByText('Search the next two days.')).toBeVisible();
  const duration = charging.getByRole('combobox', { name: 'Charging duration' });
  expect(within(duration).getAllByRole('option').map((option) => option.getAttribute('value')))
    .toEqual(['1', '2', '3', '4', '5', '6']);
  await user.selectOptions(duration, '6');
  await user.click(charging.getByRole('button', { name: 'Find charging window' }));

  const result = await charging.findByRole('status');
  expect(search).toHaveBeenCalledExactlyOnceWith({ hours: '6', days: '2' }, null);
  expect(result).toHaveTextContent(/Start charging\s*14 Jul, 09:30 BST/);
  expect(result).toHaveTextContent(/Finish charging\s*14 Jul, 15:30 BST/);
  expect(result).toHaveTextContent(/Average clean energy share\s*76\.5%/);
});

test('compares three London days and highlights the highest complete share', async () => {
  vi.setSystemTime(new Date('2026-07-14T23:15:00Z'));
  const requestedDates = vi.fn<(date: string | null) => void>();
  const percentages = new Map([['2026-07-15', 48.5], ['2026-07-16', 75]]);
  server.use(http.get('/api/energy/daily-clean-percentage', ({ request }) => {
    const date = new URL(request.url).searchParams.get('date');
    requestedDates(date);
    const cleanPercentage = date === null ? undefined : percentages.get(date);
    return cleanPercentage === undefined
      ? new HttpResponse(null, { status: 204 })
      : HttpResponse.json({ date, cleanPercentage });
  }));
  render(<App />);

  const comparison = within(screen.getByRole('region', { name: 'Daily clean-energy share' }));
  const [today, tomorrow, dayAfter] = await comparison.findAllByRole('listitem');
  expect(today).toHaveTextContent(/Today\s*15 Jul\s*48\.5%/);
  expect(tomorrow).toHaveTextContent(/Tomorrow\s*16 Jul\s*75%\s*Cleanest day/);
  expect(dayAfter).toHaveTextContent(/Day after tomorrow\s*17 Jul\s*Incomplete data/);
  expect(comparison.getAllByText('Cleanest day')).toHaveLength(1);
  expect(requestedDates.mock.calls.flat().sort()).toEqual(['2026-07-15', '2026-07-16', '2026-07-17']);
});

test('loads the generation chart after retrying a failed request', async () => {
  vi.stubGlobal('ResizeObserver', class {
    observe = vi.fn();
    disconnect = vi.fn();
  });
  server.use(
    http.get('/api/getMix', () => new HttpResponse(null, { status: 503 }), { once: true }),
    http.get('/api/getMix', () => HttpResponse.json([{
      date: '2026-07-14',
      slots: [{
        start: '2026-07-14T08:30:00Z',
        end: '2026-07-14T09:00:00Z',
        percentageBySource: { wind: 72, solar: 28 },
      }],
    }])),
  );

  const user = userEvent.setup();
  render(<App />);

  const generation = within(screen.getByRole('region', { name: 'Share of generation' }));
  expect(await generation.findByRole('alert')).toHaveTextContent('temporarily unavailable');
  await user.click(generation.getByRole('button', { name: 'Try again' }));

  const chart = await generation.findByRole('group', { name: /generation share by source/i });
  expect(generation.queryByRole('alert')).not.toBeInTheDocument();
  chart.focus();
  await user.keyboard('{ArrowRight}');
  expect(within(chart).getByRole('status')).toHaveTextContent(/Wind\s*72%/);
});

test('restores Polish when the dashboard mounts again', async () => {
  const user = userEvent.setup();
  const firstVisit = render(<App />);

  expect(screen.getByRole('heading', { name: 'Optimal charging window' })).toBeVisible();
  await user.click(screen.getByRole('button', { name: 'Polski' }));
  expect(screen.getByRole('heading', { name: 'Najlepszy czas ładowania' })).toBeVisible();
  expect(screen.getByText('Wyszukaj w ciągu najbliższych dwóch dni.')).toBeVisible();
  expect(screen.getByRole('heading', { name: 'Dzienny udział czystej energii' })).toBeVisible();

  firstVisit.unmount();
  render(<App />);

  expect(screen.getByRole('heading', { name: 'Najlepszy czas ładowania' })).toBeVisible();
  expect(screen.getByRole('button', { name: 'Zaloguj się' })).toBeVisible();
  expect(screen.getByRole('button', { name: 'Polski' })).toHaveAttribute('aria-pressed', 'true');
  expect(document.documentElement).toHaveAttribute('lang', 'pl');
  expect(await screen.findByText('Brak danych o produkcji energii dla tych dni.')).toBeVisible();
});
