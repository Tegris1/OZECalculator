import { act, render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { beforeAll, beforeEach, expect, test, vi } from 'vitest';
import App from '../App';
import { server } from '../test/server';

const profile = { username: 'Grid Driver', email: 'driver@example.com' };
const password = 'example-password';
const booking = { id: 'day-21', chargerId: 7, chargerName: 'Riverside charger', startDate: '2026-07-14T23:00:00Z', endDate: '2026-07-15T23:00:00Z' };

beforeAll(() => {
  // jsdom does not implement modal dialogs.
  if (!HTMLDialogElement.prototype.showModal) {
    Object.defineProperty(HTMLDialogElement.prototype, 'showModal', {
      configurable: true,
      value(this: HTMLDialogElement) { this.open = true; },
    });
  }
});

beforeEach(() => {
  vi.spyOn(window.navigator, 'languages', 'get').mockReturnValue(['en-GB']);
  server.use(
    http.get('/api/getMix', () => HttpResponse.json([])),
    http.get('/api/energy/daily-clean-percentage', () => new HttpResponse(null, { status: 204 })),
    http.get('/api/chargers', () => HttpResponse.json([])),
    http.get('/api/chargers/reservations', () => HttpResponse.json([])),
  );
});

function mockAccount(expiresAt: number) {
  const claims = btoa(JSON.stringify({ exp: Math.floor(expiresAt / 1_000) }))
    .replaceAll('+', '-').replaceAll('/', '_').replace(/=+$/, '');
  const token = `eyJhbGciOiJIUzI1NiJ9.${claims}.test-signature`;
  const login = vi.fn<(body: unknown) => void>();
  const getProfile = vi.fn<(authorization: string | null) => void>();
  const listBookings = vi.fn<(authorization: string | null) => void>();

  server.use(
    http.post('/api/auth/login', async ({ request }) => {
      login(await request.json());
      return HttpResponse.json({ token });
    }),
    http.get('/api/auth/me', ({ request }) => {
      const authorization = request.headers.get('authorization');
      getProfile(authorization);
      if (authorization !== `Bearer ${token}`) return new HttpResponse(null, { status: 401 });
      return HttpResponse.json(profile);
    }),
    http.get('/api/chargers/reservations/mine', ({ request }) => {
      const authorization = request.headers.get('authorization');
      listBookings(authorization);
      if (authorization !== `Bearer ${token}`) return new HttpResponse(null, { status: 401 });
      return HttpResponse.json([booking]);
    }),
  );

  return { token, login, getProfile, listBookings };
}

async function signIn(user: ReturnType<typeof userEvent.setup>) {
  render(<App />);
  await user.click(screen.getByRole('button', { name: 'Sign in' }));
  const dialog = within(screen.getByRole('dialog', { name: 'Sign in' }));
  await user.type(dialog.getByLabelText('Email'), profile.email);
  await user.type(dialog.getByLabelText('Password'), password);
  await user.click(dialog.getByRole('button', { name: 'Sign in' }));
  return dialog;
}

test('signs in and loads the profile and reservations using the returned bearer token', async () => {
  const { token, login, getProfile, listBookings } = mockAccount(Date.now() + 60_000);

  const dialog = await signIn(userEvent.setup());

  expect(await dialog.findByText(profile.username)).toBeVisible();
  expect(dialog.getByText(profile.email)).toBeVisible();
  expect(login).toHaveBeenCalledExactlyOnceWith({ email: profile.email, password });
  expect(getProfile).toHaveBeenCalledExactlyOnceWith(`Bearer ${token}`);
  const reservations = within(screen.getByRole('region', { name: 'My reservations' }));
  expect(await reservations.findByText(booking.chargerName)).toBeVisible();
  expect(listBookings).toHaveBeenCalledExactlyOnceWith(`Bearer ${token}`);
});

test('clears the displayed profile and private reservations when the session expires', async () => {
  vi.useFakeTimers({ toFake: ['Date', 'setTimeout', 'clearTimeout'] });
  vi.setSystemTime(new Date('2026-07-14T08:30:00Z'));
  vi.setTimerTickMode('interval', 10);
  const expiresAt = Date.now() + 60_000;
  mockAccount(expiresAt);

  const dialog = await signIn(userEvent.setup());
  expect(await dialog.findByText(profile.username)).toBeVisible();
  expect(dialog.getByText(profile.email)).toBeVisible();
  const reservations = within(screen.getByRole('region', { name: 'My reservations' }));
  expect(await reservations.findByText(booking.chargerName)).toBeVisible();

  vi.setTimerTickMode('manual');
  await act(async () => { await vi.advanceTimersByTimeAsync(expiresAt - Date.now() - 1); });
  expect(dialog.getByText(profile.username)).toBeVisible();
  await act(async () => { await vi.advanceTimersByTimeAsync(1); });

  expect(dialog.queryByText(profile.username)).not.toBeInTheDocument();
  expect(dialog.queryByText(profile.email)).not.toBeInTheDocument();
  expect(dialog.getByRole('alert')).toHaveTextContent('Your session has ended. Sign in again.');
  expect(dialog.getByRole('button', { name: 'Sign in' })).toBeEnabled();
  expect(reservations.queryByText(booking.chargerName)).not.toBeInTheDocument();
  expect(reservations.getByText(/Sign in to book a charger/)).toBeVisible();
});

test('returns to sign-in when the backend rejects the private reservation request', async () => {
  mockAccount(Date.now() + 60_000);
  const reject = vi.fn();
  server.use(http.get('/api/chargers/reservations/mine', () => {
    reject();
    return new HttpResponse(null, { status: 401 });
  }));

  const dialog = await signIn(userEvent.setup());

  await vi.waitFor(() => expect(reject).toHaveBeenCalledOnce());
  expect(await dialog.findByRole('button', { name: 'Sign in' })).toBeEnabled();
  expect(dialog.queryByText(profile.username)).not.toBeInTheDocument();
});
