import { act, render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { http, HttpResponse } from 'msw';
import { beforeAll, expect, test, vi } from 'vitest';
import { server } from '../test/server';
import AccountAccess from './AccountAccess';

const profile = { username: 'Grid Driver', email: 'driver@example.com' };
const password = 'example-password';

beforeAll(() => {
  // jsdom does not implement modal dialogs.
  if (!HTMLDialogElement.prototype.showModal) {
    Object.defineProperty(HTMLDialogElement.prototype, 'showModal', {
      configurable: true,
      value(this: HTMLDialogElement) { this.open = true; },
    });
  }
});

function mockAccount(expiresAt: number) {
  const claims = btoa(JSON.stringify({ exp: Math.floor(expiresAt / 1_000) }))
    .replaceAll('+', '-').replaceAll('/', '_').replace(/=+$/, '');
  const token = `eyJhbGciOiJIUzI1NiJ9.${claims}.test-signature`;
  const login = vi.fn<(body: unknown) => void>();
  const getProfile = vi.fn<(authorization: string | null) => void>();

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
  );

  return { token, login, getProfile };
}

async function signIn(user: ReturnType<typeof userEvent.setup>) {
  render(<AccountAccess language="en" />);
  await user.click(screen.getByRole('button', { name: 'Sign in' }));
  const dialog = within(screen.getByRole('dialog', { name: 'Sign in' }));
  await user.type(dialog.getByLabelText('Email'), profile.email);
  await user.type(dialog.getByLabelText('Password'), password);
  await user.click(dialog.getByRole('button', { name: 'Sign in' }));
  return dialog;
}

test('signs in and loads the profile using the returned bearer token', async () => {
  const { token, login, getProfile } = mockAccount(Date.now() + 60_000);

  const dialog = await signIn(userEvent.setup());

  expect(await dialog.findByText(profile.username)).toBeVisible();
  expect(dialog.getByText(profile.email)).toBeVisible();
  expect(login).toHaveBeenCalledExactlyOnceWith({ email: profile.email, password });
  expect(getProfile).toHaveBeenCalledExactlyOnceWith(`Bearer ${token}`);
});

test('clears the displayed profile when the session expires', async () => {
  vi.useFakeTimers({ toFake: ['Date', 'setTimeout', 'clearTimeout'] });
  vi.setSystemTime(new Date('2026-07-14T08:30:00Z'));
  vi.setTimerTickMode('interval', 10);
  const expiresAt = Date.now() + 60_000;
  mockAccount(expiresAt);

  const dialog = await signIn(userEvent.setup());
  expect(await dialog.findByText(profile.username)).toBeVisible();
  expect(dialog.getByText(profile.email)).toBeVisible();

  vi.setTimerTickMode('manual');
  await act(async () => { await vi.advanceTimersByTimeAsync(expiresAt - Date.now() - 1); });
  expect(dialog.getByText(profile.username)).toBeVisible();
  await act(async () => { await vi.advanceTimersByTimeAsync(1); });

  expect(dialog.queryByText(profile.username)).not.toBeInTheDocument();
  expect(dialog.queryByText(profile.email)).not.toBeInTheDocument();
  expect(dialog.getByRole('alert')).toHaveTextContent('Your session has ended. Sign in again.');
  expect(dialog.getByRole('button', { name: 'Sign in' })).toBeEnabled();
});
