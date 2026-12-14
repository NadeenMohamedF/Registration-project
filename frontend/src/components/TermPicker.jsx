import React, { useId, useState } from 'react';
import { useI18n } from '../i18n.jsx';
import api from '../api.js';
import { LoadFeedback, useLoad } from './ui.jsx';

export function useTerms() {
  const source = useLoad(() => api.get('/api/terms').then((r) => r.data), []);
  const [updated, setUpdated] = useState([]);
  const [selectedId, setTermId] = useState(null);
  const terms = (source.data || []).map((term) => updated.find((entry) => entry.id === term.id) || term)
    .concat(updated.filter((entry) => !source.data?.some((term) => term.id === entry.id)));
  const current = ['REGISTRATION', 'RUNNING', 'EXAMS'].map((status) => terms.find((term) => term.status === status))
    .find(Boolean) || terms.at(-1);
  const termId = selectedId ?? current?.id ?? null;
  const saveTerm = (term) => {
    setUpdated((previous) => [...previous.filter((entry) => entry.id !== term.id), term]);
    setTermId(term.id);
  };
  return { terms, termId, setTermId, saveTerm, term: terms.find((term) => term.id === termId), source };
}

export function TermPicker({ terms, termId, setTermId, source }) {
  const { t, titleCase } = useI18n();
  const id = useId();
  return <div className="term-picker">
    <label htmlFor={id}>{t("Academic term")}</label>
    <select id={id} value={termId ?? ''} disabled={!terms.length} onChange={(e) => setTermId(Number(e.target.value))}>
      {!terms.length && <option value="">{source?.loading ? t("Loading terms…") : t("No terms available")}</option>}
      {terms.map((term) => <option key={term.id} value={term.id}>{term.name} · {titleCase(term.status)}</option>)}
    </select>
    {source?.error && <LoadFeedback result={source} />}
  </div>;
}
