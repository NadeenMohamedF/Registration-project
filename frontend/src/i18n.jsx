import React, { createContext, useContext, useEffect, useMemo, useState } from 'react';
import arabic from './locales/ar.json';
import { attachArabicValidation } from './locales/validation.js';

const LanguageContext = createContext(null);
const storageKey = 'portal-language';
const pageTitle = 'Capital University | Course Registration';

function getSavedLanguage() {
  try {
    return localStorage.getItem(storageKey) === 'ar' ? 'ar' : 'en';
  } catch {
    return 'en';
  }
}

export function message(key, values) {
  return { key, values };
}

export function LanguageProvider({ children }) {
  const [language, setLanguage] = useState(getSavedLanguage);
  const dir = language === 'ar' ? 'rtl' : 'ltr';
  const intl = useMemo(() => {
    const locale = language === 'ar' ? 'ar-EG-u-nu-latn' : 'en';
    const date = new Intl.DateTimeFormat(locale, { day: 'numeric', month: 'short', year: 'numeric' });
    const stamp = new Intl.DateTimeFormat(locale, { dateStyle: 'medium', timeStyle: 'short' });
    const decimal = new Intl.NumberFormat(locale, { minimumFractionDigits: 2, maximumFractionDigits: 2 });
    const t = (input, values) => {
      if (input && typeof input === 'object' && typeof input.key === 'string' && !React.isValidElement(input)) {
        return t(input.key, input.values);
      }
      if (typeof input !== 'string') return input;
      const template = language === 'ar' ? (Object.hasOwn(arabic, input) ? arabic[input] : input) : input;
      if (!values) return template;
      return template.replace(/\{(\w+)\}/g, (token, key) => {
        if (values[key] == null) return token;
        const value = typeof values[key] === 'object' ? t(values[key]) : String(values[key]);
        return dir === 'rtl' ? '\u2068' + value + '\u2069' : value;
      });
    };
    const dateLabel = (value) => value
      ? date.format(new Date(value.length === 10 ? value + 'T00:00:00' : value)) : '—';
    const dateTime = (value) => value ? dateLabel(value) + (language === 'ar' ? '، ' : ', ') + value.slice(11, 16) : '—';
    const dateStamp = (value) => value ? stamp.format(new Date(value)) : '—';
    const money = (value) => value == null ? '—' : decimal.format(Number(value));
    const titleCase = (value) => t(String(value ?? '').replaceAll('_', ' ').toLowerCase()
      .replace(/\b\w/g, (letter) => letter.toUpperCase()));
    return { t, money, dateLabel, dateTime, dateStamp, titleCase };
  }, [language, dir]);

  useEffect(() => {
    document.documentElement.lang = language;
    document.documentElement.dir = dir;
    document.title = intl.t(pageTitle);
    try { localStorage.setItem(storageKey, language); } catch { /* Language remains available for this session. */ }
    return attachArabicValidation(language, intl.t);
  }, [language, dir, intl]);

  return <LanguageContext.Provider value={{ language, setLanguage, ...intl }}>{children}</LanguageContext.Provider>;
}

export function useI18n() {
  return useContext(LanguageContext);
}

export function LanguageSwitch() {
  const { language, setLanguage, t } = useI18n();
  const nextLanguage = language === 'ar' ? 'en' : 'ar';
  return <button type="button" className="language-switch ghost small"
    title={t('Change language')} onClick={() => setLanguage(nextLanguage)}>
    <bdi lang={nextLanguage} dir={nextLanguage === 'ar' ? 'rtl' : 'ltr'}>{nextLanguage === 'ar' ? 'العربية' : 'English'}</bdi>
  </button>;
}
