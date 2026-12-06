import { fireEvent, render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { beforeEach, expect, test, vi } from 'vitest';
import { server } from '../test/server';
import ChargerReservations from './ChargerReservations';

const token = 'reservation-test-token';
const chargers = [
  { id: 7, name: 'Riverside', timeZone: 'Europe/London' },
  { id: 9, name: 'City Centre', timeZone: 'Europe/London' },
];
const booking = {
  id: '21', chargerId: 7, chargerName: 'Riverside',
  startDate: '2026-07-14T21:30:00Z', endDate: '2026-07-15T03:30:00Z',
};

beforeEach(() => {
  vi.setSystemTime(new Date('2026-07-14T08:30:00Z'));
  server.use(
    http.get('/api/chargers', () => HttpResponse.json(chargers)),
    http.get('/api/chargers/reservations', () => HttpResponse.json([])),
    http.get('/api/chargers/reservations/mine', () => HttpResponse.json([])),
  );
});

test('creates a six-hour reservation with the bearer token and refreshes both views', async () => {
  const create = vi.fn<(id: string, authorization: string | null, dates: unknown) => void>();
  let created = false;
  server.use(
    http.post('/api/chargers/:chargerId/reservations', async ({ params, request }) => {
      create(String(params.chargerId), request.headers.get('authorization'), await request.json());
      created = true;
      return HttpResponse.json({
        id: 21, chargerId: booking.chargerId, startDate: booking.startDate, endDate: booking.endDate,
        reservedBy: 'driver@example.com',
      }, { status: 201 });
    }),
    http.get('/api/chargers/reservations', () => HttpResponse.json(created ? [booking] : [])),
    http.get('/api/chargers/reservations/mine', () => HttpResponse.json(created ? [booking] : [])),
  );
  const user = userEvent.setup();
  render(<ChargerReservations language="en" token={token} onSessionExpired={vi.fn()} />);

  const charger = await screen.findByRole('combobox', { name: 'Charger' });
  await user.selectOptions(charger, '7');
  const duration = screen.getByRole('combobox', { name: 'Charging duration' });
  expect(within(duration).getAllByRole('option').map((option) => option.getAttribute('value')))
    .toEqual(['1', '2', '3', '4', '5', '6']);
  await user.selectOptions(duration, '6');
  fireEvent.change(screen.getByLabelText('Start date and time'), { target: { value: '2026-07-14T22:30' } });
  await user.click(screen.getByRole('button', { name: 'Reserve charger' }));

  const list = within(screen.getByRole('region', { name: 'My reservations' }));
  expect(await list.findByRole('listitem')).toHaveTextContent('14 Jul, 22:30 BST – 15 Jul, 04:30 BST');
  expect(create).toHaveBeenCalledExactlyOnceWith('7', `Bearer ${token}`, {
    startDate: '2026-07-14T21:30:00.000Z', endDate: '2026-07-15T03:30:00.000Z',
  });
  const calendar = within(screen.getByRole('region', { name: 'Reservation calendar' }));
  await calendar.findAllByText('Riverside');
  const bookedDays = calendar.getAllByRole('listitem').filter((day) => within(day).queryByText('Riverside'));
  expect(bookedDays).toHaveLength(2);
  expect(bookedDays[0]).toHaveTextContent('22:30 – 00:00');
  expect(bookedDays[1]).toHaveTextContent('00:00 – 04:30');
});

test('cancels a personal reservation and refreshes the list and calendar', async () => {
  const cancel = vi.fn<(id: string, authorization: string | null) => void>();
  let cancelled = false;
  server.use(
    http.delete('/api/chargers/reservations/:id', ({ params, request }) => {
      cancel(String(params.id), request.headers.get('authorization'));
      cancelled = true;
      return new HttpResponse(null, { status: 204 });
    }),
    http.get('/api/chargers/reservations', () => HttpResponse.json(cancelled ? [] : [booking])),
    http.get('/api/chargers/reservations/mine', () => HttpResponse.json(cancelled ? [] : [booking])),
  );
  const user = userEvent.setup();
  render(<ChargerReservations language="en" token={token} onSessionExpired={vi.fn()} />);

  const list = within(screen.getByRole('region', { name: 'My reservations' }));
  const calendar = within(screen.getByRole('region', { name: 'Reservation calendar' }));
  expect(await calendar.findAllByText('Riverside')).toHaveLength(2);
  await user.click(await list.findByRole('button', { name: /Cancel reservation · Riverside/ }));

  expect(cancel).toHaveBeenCalledExactlyOnceWith(booking.id, `Bearer ${token}`);
  expect(await screen.findByText('Reservation cancelled.')).toHaveAttribute('role', 'status');
  expect(await list.findByText('You have no reservations yet.')).toBeVisible();
  expect(calendar.queryByText('Riverside')).not.toBeInTheDocument();
});

test('reports server conflicts and reloads the public calendar', async () => {
  let conflict = false;
  server.use(
    http.get('/api/chargers/reservations', () => HttpResponse.json(conflict ? [booking] : [])),
    http.post('/api/chargers/7/reservations', () => {
      conflict = true;
      return new HttpResponse(null, { status: 409 });
    }),
  );
  const user = userEvent.setup();
  render(<ChargerReservations language="en" token={token} onSessionExpired={vi.fn()} />);
  const start = await screen.findByLabelText('Start date and time');
  fireEvent.change(start, { target: { value: '2026-07-14T23:30' } });
  await user.click(screen.getByRole('button', { name: 'Reserve charger' }));

  expect(await screen.findByRole('alert')).toHaveTextContent('This charger is unavailable during the selected time.');
  expect(screen.getByText('You have no reservations yet.')).toBeVisible();
  const calendar = within(screen.getByRole('region', { name: 'Reservation calendar' }));
  expect(await calendar.findAllByText('Riverside')).toHaveLength(2);
});

test('loads the public calendar without sending a token or fetching private reservations', async () => {
  const getPublic = vi.fn<(authorization: string | null) => void>();
  const getPrivate = vi.fn();
  server.use(
    http.get('/api/chargers/reservations', ({ request }) => {
      getPublic(request.headers.get('authorization'));
      return HttpResponse.json([booking]);
    }),
    http.get('/api/chargers/reservations/mine', () => {
      getPrivate();
      return new HttpResponse(null, { status: 401 });
    }),
  );
  render(<ChargerReservations language="en" token={null} onSessionExpired={vi.fn()} />);

  const calendar = within(screen.getByRole('region', { name: 'Reservation calendar' }));
  expect(await calendar.findAllByText('Riverside')).toHaveLength(2);
  expect(await screen.findByRole('button', { name: 'Reserve charger' })).toBeDisabled();
  expect(getPublic).toHaveBeenCalledExactlyOnceWith(null);
  expect(getPrivate).not.toHaveBeenCalled();
});

test('rejects a start time that has passed in London', async () => {
  const user = userEvent.setup();
  render(<ChargerReservations language="en" token={token} onSessionExpired={vi.fn()} />);

  fireEvent.change(await screen.findByLabelText('Start date and time'), { target: { value: '2026-07-14T09:00' } });
  await user.click(screen.getByRole('button', { name: 'Reserve charger' }));

  expect(screen.getByRole('alert')).toHaveTextContent('Choose a start time in the future.');
  expect(screen.getByText('You have no reservations yet.')).toBeVisible();
});
