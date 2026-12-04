import { useEffect, useState } from 'react';
import ChargingWindowForm from './components/ChargingWindowForm';
import GenerationMixSection from './components/GenerationMixSection';
import { messages } from './i18n';
import type { Language } from './i18n';
import './App.css';

const languageStorageKey = 'oze-language';

function getInitialLanguage(): Language {
  try {
    const savedLanguage = window.localStorage.getItem(languageStorageKey);
    if (savedLanguage === 'en' || savedLanguage === 'pl') return savedLanguage;
  } catch {
    // The browser's preferences still apply when storage is disabled.
  }

  const preferredLanguage = navigator.languages
    .map((locale) => locale.toLowerCase().split('-')[0])
    .find((locale) => locale === 'en' || locale === 'pl');
  return preferredLanguage ?? 'en';
}

export default function App() {
  const [language, setLanguage] = useState(getInitialLanguage);
  const copy = messages[language];

  useEffect(() => {
    document.documentElement.lang = language;
    document.title = `${copy.title} · OZE`;
    const description = document.querySelector<HTMLMetaElement>('meta[name="description"]');
    if (description) description.content = copy.description;
  }, [language, copy]);

  function chooseLanguage(nextLanguage: Language) {
    setLanguage(nextLanguage);
    try {
      window.localStorage.setItem(languageStorageKey, nextLanguage);
    } catch {
      // The selected language still applies to the current page.
    }
  }

  return (
    <>
      <header className="site-header">
        <div className="site-header-inner">
          <div className="wordmark"><span className="brand-mark" aria-hidden="true"><i /><i /><i /><i /></span>OZE</div>
          <span className="grid-region">{copy.region}</span>
          <div className="language-switch" role="group" aria-label={copy.language}>
            <button type="button" lang="en" aria-pressed={language === 'en'} onClick={() => chooseLanguage('en')}>
              English
            </button>
            <button type="button" lang="pl" aria-pressed={language === 'pl'} onClick={() => chooseLanguage('pl')}>
              Polski
            </button>
          </div>
        </div>
      </header>

      <main className="page-shell">
        <GenerationMixSection language={language} />
        <ChargingWindowForm language={language} />
      </main>
    </>
  );
}
