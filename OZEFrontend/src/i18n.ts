import type { AuthErrorCode } from './api/auth';
import type { DailyMixErrorCode } from './api/dailyMix';
import { LONDON } from './londonTime';

const english = {
  title: 'Electricity generation mix',
  description: 'Explore three days of electricity generation mix for Great Britain.',
  language: 'Language',
  dashboardNavigation: 'Dashboard sections',
  loading: 'Loading…',
  retry: 'Try again',
  refresh: 'Refresh data',
  chartHeading: 'Share of generation',
  londonTime: 'London time',
  loadingData: 'Loading generation data…',
  noData: 'No generation data is available for these days.',
  dataSource: 'Data from the',
  inspect: 'Hover, tap, or use arrow keys to inspect a half hour.',
  chartLabel: 'Generation share by source. Use the left and right arrow keys to inspect each half hour.',
  legendLabel: 'Generation sources',
  gaps: 'Blank sections indicate unavailable data.',
  auth: {
    signIn: 'Sign in',
    signUp: 'Create account',
    backToSignIn: 'Already have an account? Sign in',
    account: 'My account',
    signOut: 'Sign out',
    close: 'Close account dialog',
    username: 'Username',
    email: 'Email',
    password: 'Password',
    working: 'Please wait…',
    registered: 'Your account is ready. Sign in to continue.',
    errors: {
      invalidDetails: 'Check the account details and try again.',
      invalidCredentials: 'The email or password is incorrect.',
      emailTaken: 'This email is already registered.',
      sessionExpired: 'Your session has ended. Sign in again.',
      unavailable: 'Account services are temporarily unavailable. Try again.',
      invalidResponse: 'The server returned an unexpected account response.',
      passwordLength: 'Enter a password that uses at most 72 UTF-8 bytes.',
    } satisfies Record<AuthErrorCode | 'passwordLength', string>,
  },
  charging: {
    heading: 'Optimal charging window',
    horizon: 'Search the next three days.',
    duration: 'Charging duration',
    search: 'Find charging window',
    searching: 'Searching…',
    start: 'Start charging',
    end: 'Finish charging',
    cleanShare: 'Average clean energy share',
    empty: 'No continuous charging window of this length is available in the next three days.',
    unavailable: 'The charging window could not be calculated. Please try again.',
    invalidResponse: 'The backend returned an unexpected charging window.',
  },
  errors: {
    accessDenied: 'The backend denied access to the generation mix.',
    unavailable: 'The generation mix is temporarily unavailable. Please try again.',
    invalidResponse: 'The backend returned an unexpected generation mix.',
  } satisfies Record<DailyMixErrorCode, string>,
  sources: {
    coal: 'Coal',
    oil: 'Oil',
    gas: 'Gas',
    nuclear: 'Nuclear',
    imports: 'Imports',
    hydro: 'Hydropower',
    wind: 'Wind',
    solar: 'Solar',
    biomass: 'Biomass',
    other: 'Other',
  },
};

const polish: typeof english = {
  title: 'Miks produkcji energii elektrycznej',
  description: 'Sprawdź, z jakich źródeł pochodzi energia elektryczna w Wielkiej Brytanii w ciągu trzech dni.',
  language: 'Język',
  dashboardNavigation: 'Sekcje panelu',
  loading: 'Wczytywanie…',
  retry: 'Spróbuj ponownie',
  refresh: 'Odśwież dane',
  chartHeading: 'Udział w produkcji',
  londonTime: 'Czas londyński',
  loadingData: 'Wczytywanie danych o produkcji energii…',
  noData: 'Brak danych o produkcji energii dla tych dni.',
  dataSource: 'Dane z',
  inspect: 'Najedź kursorem, dotknij wykresu lub użyj klawiszy strzałek, aby sprawdzić dane dla danego półgodzinnego przedziału.',
  chartLabel: 'Udział poszczególnych źródeł w produkcji energii. Użyj strzałek w lewo i w prawo, aby przeglądać dane co pół godziny.',
  legendLabel: 'Źródła energii',
  gaps: 'Puste miejsca oznaczają brak danych.',
  auth: {
    signIn: 'Zaloguj się',
    signUp: 'Załóż konto',
    backToSignIn: 'Masz już konto? Zaloguj się',
    account: 'Moje konto',
    signOut: 'Wyloguj się',
    close: 'Zamknij okno konta',
    username: 'Nazwa użytkownika',
    email: 'Adres e-mail',
    password: 'Hasło',
    working: 'Proszę czekać…',
    registered: 'Konto jest gotowe. Zaloguj się, aby kontynuować.',
    errors: {
      invalidDetails: 'Sprawdź dane konta i spróbuj ponownie.',
      invalidCredentials: 'Adres e-mail lub hasło są nieprawidłowe.',
      emailTaken: 'Ten adres e-mail jest już zarejestrowany.',
      sessionExpired: 'Sesja wygasła. Zaloguj się ponownie.',
      unavailable: 'Obsługa kont jest chwilowo niedostępna. Spróbuj ponownie.',
      invalidResponse: 'Serwer zwrócił dane konta w nieoczekiwanym formacie.',
      passwordLength: 'Wpisz hasło o długości do 72 bajtów w kodowaniu UTF-8.',
    },
  },
  charging: {
    heading: 'Najlepszy czas ładowania',
    horizon: 'Wyszukaj w ciągu najbliższych trzech dni.',
    duration: 'Czas ładowania',
    search: 'Znajdź termin ładowania',
    searching: 'Wyszukiwanie…',
    start: 'Początek ładowania',
    end: 'Koniec ładowania',
    cleanShare: 'Średni udział czystej energii',
    empty: 'W ciągu najbliższych trzech dni nie ma ciągłego okresu ładowania o tej długości.',
    unavailable: 'Nie udało się wyznaczyć terminu ładowania. Spróbuj ponownie.',
    invalidResponse: 'Serwer zwrócił termin ładowania w nieoczekiwanym formacie.',
  },
  errors: {
    accessDenied: 'Serwer odmówił dostępu do danych o produkcji energii.',
    unavailable: 'Dane o produkcji energii są chwilowo niedostępne. Spróbuj ponownie.',
    invalidResponse: 'Serwer zwrócił dane o produkcji energii w nieoczekiwanym formacie.',
  },
  sources: {
    coal: 'Węgiel',
    oil: 'Ropa naftowa',
    gas: 'Gaz',
    nuclear: 'Energia jądrowa',
    imports: 'Import',
    hydro: 'Energia wodna',
    wind: 'Wiatr',
    solar: 'Energia słoneczna',
    biomass: 'Biomasa',
    other: 'Inne',
  },
};

export const messages = { en: english, pl: polish };
export type Language = keyof typeof messages;

function createFormatters(locale: string) {
  return {
    dateRange: new Intl.DateTimeFormat(locale, {
      day: 'numeric', month: 'long', year: 'numeric', timeZone: 'UTC',
    }),
    day: new Intl.DateTimeFormat(locale, {
      day: 'numeric', month: 'short', timeZone: 'UTC',
    }),
    slot: new Intl.DateTimeFormat(locale, {
      day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit', timeZone: LONDON, timeZoneName: 'short',
    }),
    percentage: new Intl.NumberFormat(locale, { style: 'percent', maximumFractionDigits: 1 }),
    hour: new Intl.NumberFormat(locale, { style: 'unit', unit: 'hour', unitDisplay: 'long' }),
  };
}

export const formatters = {
  en: createFormatters('en-GB'),
  pl: createFormatters('pl-PL'),
};
