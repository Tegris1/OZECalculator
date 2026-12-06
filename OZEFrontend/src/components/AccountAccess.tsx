import { useEffect, useRef, useState } from 'react';
import type { Dispatch, FormEvent, SetStateAction } from 'react';
import { AuthError, fetchAccountProfile, loginAccount, registerAccount } from '../api/auth';
import type { AccountSession, AuthErrorCode } from '../api/auth';
import { messages } from '../i18n';
import type { Language } from '../i18n';
import './AccountAccess.css';

type FormMode = 'login' | 'register';

type Props = {
  language: Language;
  session: AccountSession | null;
  setSession: Dispatch<SetStateAction<AccountSession | null>>;
};

export default function AccountAccess({ language, session, setSession }: Props) {
  const dialog = useRef<HTMLDialogElement>(null);
  const form = useRef<HTMLFormElement>(null);
  const request = useRef<AbortController | null>(null);
  const [mode, setMode] = useState<FormMode>('login');
  const [email, setEmail] = useState('');
  const [pending, setPending] = useState(false);
  const [registered, setRegistered] = useState(false);
  const [error, setError] = useState<AuthErrorCode | 'passwordLength' | null>(null);
  const token = session?.token;
  const expiresAt = session?.expiresAt;
  const copy = messages[language].auth;
  const registering = mode === 'register';

  useEffect(() => () => request.current?.abort(), []);

  useEffect(() => {
    if (expiresAt === undefined) return;
    const expiry = window.setTimeout(() => {
      request.current?.abort();
      setSession((current) => current?.token === token ? null : current);
      setError('sessionExpired');
    }, Math.max(0, expiresAt - Date.now()));
    return () => window.clearTimeout(expiry);
  }, [token, expiresAt, setSession]);

  async function runRequest(work: (signal: AbortSignal) => Promise<void>) {
    if (request.current) return;
    const controller = new AbortController();
    request.current = controller;
    setPending(true);
    setError(null);
    try {
      await work(controller.signal);
    } catch (failure) {
      if (controller.signal.aborted) return;
      const code = failure instanceof AuthError ? failure.code : 'unavailable';
      if (code === 'sessionExpired') setSession((current) => current?.token === token ? null : current);
      setError(code);
    } finally {
      if (request.current === controller) {
        request.current = null;
        setPending(false);
      }
    }
  }

  function openAccount() {
    dialog.current?.showModal();
    if (session) {
      void runRequest(async (signal) => {
        const profile = await fetchAccountProfile(session.token, signal);
        if (!signal.aborted) {
          setSession((current) => current?.token === session.token ? { ...current, profile } : current);
        }
      });
    }
  }

  function closeAccount() {
    request.current?.abort();
    request.current = null;
    form.current?.reset();
    setMode('login');
    setEmail('');
    setPending(false);
    setRegistered(false);
    setError(null);
    dialog.current?.close();
  }

  function changeMode() {
    setMode(registering ? 'login' : 'register');
    setError(null);
    setRegistered(false);
  }

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const fields = new FormData(event.currentTarget);
    const password = String(fields.get('password'));
    if (new TextEncoder().encode(password).length > 72) {
      setError('passwordLength');
      return;
    }
    const credentials = { email: email.trim(), password };
    void runRequest(async (signal) => {
      if (registering) {
        const username = String(fields.get('username')).trim();
        if (!username) throw new AuthError('invalidDetails');
        const profile = await registerAccount({ ...credentials, username }, signal);
        if (signal.aborted) return;
        setEmail(profile.email);
        setMode('login');
        setRegistered(true);
      } else {
        const access = await loginAccount(credentials, signal);
        const profile = await fetchAccountProfile(access.token, signal);
        if (!signal.aborted) {
          setRegistered(false);
          setEmail('');
          setSession({ ...access, profile });
        }
      }
    });
  }

  function signOut() {
    setSession(null);
    closeAccount();
  }

  return (
    <>
      <button className="account-button" type="button" aria-haspopup="dialog" onClick={openAccount}>
        {session ? copy.account : copy.signIn}
      </button>
      <dialog
        className="account-dialog" ref={dialog} aria-labelledby="account-heading"
        onCancel={(event) => {
          event.preventDefault();
          closeAccount();
        }}
      >
        <h2 id="account-heading">{session ? copy.account : registering ? copy.signUp : copy.signIn}</h2>
        {error && <p className="account-error" role="alert">{copy.errors[error]}</p>}
        {session ? (
          <>
            <dl className="account-profile" aria-busy={pending}>
              <div><dt>{copy.username}</dt><dd>{session.profile.username}</dd></div>
              <div><dt>{copy.email}</dt><dd>{session.profile.email}</dd></div>
            </dl>
            <button type="button" className="account-button" onClick={signOut}>{copy.signOut}</button>
          </>
        ) : (
          <>
            {registered && <p className="account-notice" role="status">{copy.registered}</p>}
            <form className="account-form" method="post" ref={form} onSubmit={submit} aria-busy={pending}>
              <fieldset disabled={pending}>
                {registering && (
                  <label>
                    {copy.username}
                    <input name="username" autoComplete="nickname" maxLength={100} required />
                  </label>
                )}
                <label>
                  {copy.email}
                  <input
                    name="email" type="email" autoComplete="username" maxLength={254} required
                    value={email} onChange={(event) => setEmail(event.target.value)}
                  />
                </label>
                <label>
                  {copy.password}
                  <input
                    key={mode} name="password" type="password" required
                    autoComplete={registering ? 'new-password' : 'current-password'}
                    minLength={registering ? 8 : undefined}
                  />
                </label>
                <button type="submit" className="account-button">
                  {pending ? copy.working : registering ? copy.signUp : copy.signIn}
                </button>
              </fieldset>
            </form>
            <button className="account-mode" type="button" onClick={changeMode} disabled={pending}>
              {registering ? copy.backToSignIn : copy.signUp}
            </button>
          </>
        )}
        <button className="account-close" type="button" aria-label={copy.close} onClick={closeAccount}>
          <span aria-hidden="true">×</span>
        </button>
      </dialog>
    </>
  );
}
