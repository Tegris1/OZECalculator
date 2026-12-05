export type AccountProfile = { username: string; email: string };
export type AccessToken = { token: string; expiresAt: number };
export type AccountSession = AccessToken & { profile: AccountProfile };
type Credentials = { email: string; password: string };
type AuthRoute = 'login' | 'register' | 'me';

export type AuthErrorCode =
  | 'invalidDetails'
  | 'invalidCredentials'
  | 'emailTaken'
  | 'sessionExpired'
  | 'unavailable'
  | 'invalidResponse';

export class AuthError extends Error {
  readonly code: AuthErrorCode;

  constructor(code: AuthErrorCode) {
    super(code);
    this.code = code;
  }
}

async function requestAccount(route: AuthRoute, options: RequestInit): Promise<unknown> {
  const headers = new Headers(options.headers);
  headers.set('Accept', 'application/json');
  const response = await fetch(`/api/auth/${route}`, {
    ...options,
    headers,
    cache: 'no-store',
    credentials: 'omit',
    redirect: 'error',
  });

  if (!response.ok) {
    if (response.status === 400) throw new AuthError('invalidDetails');
    if (route === 'register' && response.status === 409) throw new AuthError('emailTaken');
    if (route === 'login' && response.status === 401) throw new AuthError('invalidCredentials');
    if (route === 'me' && (response.status === 401 || response.status === 403)) {
      throw new AuthError('sessionExpired');
    }
    throw new AuthError('unavailable');
  }
  return response.json().catch(() => { throw new AuthError('invalidResponse'); });
}

function postAccount(route: 'login' | 'register', data: Credentials, signal: AbortSignal) {
  return requestAccount(route, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(data),
    signal,
  });
}

function readProfile(data: unknown): AccountProfile {
  if (typeof data === 'object' && data !== null
    && 'username' in data && typeof data.username === 'string'
    && 'email' in data && typeof data.email === 'string') {
    return { username: data.username, email: data.email };
  }
  throw new AuthError('invalidResponse');
}

export async function registerAccount(data: Credentials & { username: string }, signal: AbortSignal) {
  return readProfile(await postAccount('register', data, signal));
}

export async function loginAccount(data: Credentials, signal: AbortSignal): Promise<AccessToken> {
  const response = await postAccount('login', data, signal);
  if (typeof response !== 'object' || response === null || !('token' in response)
    || typeof response.token !== 'string'
    || !/^[\w-]+\.[\w-]+\.[\w-]+$/.test(response.token)) {
    throw new AuthError('invalidResponse');
  }

  // The expiry drives the UI timer. Spring verifies the token on protected requests.
  let expiresAt: number;
  try {
    const payload = response.token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    const claims = JSON.parse(atob(payload));
    if (!Number.isSafeInteger(claims.exp)) throw new AuthError('invalidResponse');
    expiresAt = claims.exp * 1_000;
  } catch {
    throw new AuthError('invalidResponse');
  }
  if (expiresAt <= Date.now()) throw new AuthError('sessionExpired');
  return { token: response.token, expiresAt };
}

export async function fetchAccountProfile(token: string, signal: AbortSignal) {
  const data = await requestAccount('me', { headers: { Authorization: `Bearer ${token}` }, signal });
  return readProfile(data);
}
