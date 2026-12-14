import React, { useCallback, useEffect, useId, useRef, useState } from 'react';
import { useI18n } from '../i18n.jsx';
import { localizeApiText } from '../locales/serverMessages.js';

export function Brand({ subtitle }) {
  const { t } = useI18n();
  return <div className="brand"><span className="brand-mark"><img src="/capital-university-mark.png" alt="" width="32" height="38" /></span>
    <div><strong>{t('Capital University')}</strong><small>{t(subtitle)}</small></div></div>;
}

export function Card({ title, subtitle, children, actions, className = '' }) {
  return <section className={'card ' + className}>
    {(title || actions) && <header className="card-heading">
      <div>{title && <h2>{title}</h2>}{subtitle && <p>{subtitle}</p>}</div>
      {actions && <div className="row">{actions}</div>}
    </header>}
    {children}
  </section>;
}

export const Metric = ({ label, value, badge }) => <div className="metric">
  <div className="label">{label}</div><div className="value">{value ?? '—'}</div>{badge}
</div>;

export const Badge = ({ children, tone }) => <span className={'badge ' + (tone || '')}>{children}</span>;
export const statusTone = (s) =>
  ['ENROLLED', 'PAID', 'PASSED', 'ASSIGNED', 'ALLOCATED', 'PUBLISHED', 'OPEN', 'REGISTRATION', 'RUNNING', 'ACTIVE'].includes(s) ? 'ok'
    : ['FAILED', 'UNPAID', 'BLOCKED_UNPAID', 'UNASSIGNED', 'DROPPED', 'INACTIVE'].includes(s) ? 'bad'
      : ['WAITLISTED', 'PARTIAL', 'CLOSED'].includes(s) ? 'warn' : 'gray';
export function Status({ value }) {
  const { titleCase } = useI18n();
  return <Badge tone={statusTone(value)}>{titleCase(value)}</Badge>;
}
export const timeRange = (start, end) => [start?.slice(0, 5), end?.slice(0, 5)].filter(Boolean).join('–');

export function Msg({ msg }) {
  const { t, language } = useI18n();
  if (!msg) return null;
  const type = msg.type || 'info';
  return <div className={'msg ' + type} role={type === 'error' ? 'alert' : 'status'}>{localizeApiText(msg.text, t, language)}</div>;
}

export function EmptyState({ title, children, action }) {
  return <div className="empty-state"><strong>{title}</strong>{children && <p>{children}</p>}{action}</div>;
}

export function LoadFeedback({ result }) {
  const { t, language } = useI18n();
  if (result.error) return <div className="msg error" role="alert"><span>{localizeApiText(result.error, t, language)}</span>
    {result.reload && <button type="button" className="ghost small" onClick={result.reload}>{t('Retry')}</button>}</div>;
  if (result.loading && !result.data) return <p className="loading" role="status">{t('Loading…')}</p>;
  return null;
}

export function DetailsList({ items }) {
  const { t } = useI18n();
  return <dl className="details-list">{items.map(([label, value]) => <div key={label}><dt>{t(label)}</dt><dd>{value ?? '—'}</dd></div>)}</dl>;
}

export function Table({ columns, rows, empty = 'No records to display.' }) {
  const { t } = useI18n();
  if (!rows?.length) return <EmptyState title={t(empty)} />;
  return <div className="table-wrap"><table>
    <thead><tr>{columns.map((c) => <th scope="col" key={c.key || c.label}>{t(c.label)}</th>)}</tr></thead>
    <tbody>{rows.map((r, i) => <tr key={r.id ?? i}>
      {columns.map((c) => <td key={c.key || c.label} data-label={t(c.label)}><div className="cell-value">{c.render ? c.render(r) : String(r[c.key] ?? '—')}</div></td>)}
    </tr>)}</tbody>
  </table></div>;
}

export function Tabs({ tabs, value, onChange }) {
  const { t } = useI18n();
  return <div className="tabs">{tabs.map((tab) => <button type="button" key={tab} className={tab === value ? 'on' : ''}
    aria-pressed={tab === value} onClick={() => onChange(tab)}>{t(tab)}</button>)}</div>;
}

export function FilterInput({ value, onChange, label = 'Search records', placeholder }) {
  const { t } = useI18n();
  const id = useId();
  return <div className="filter-input"><label htmlFor={id}>{t(label)}</label>
    <input id={id} type="search" value={value} placeholder={t(placeholder)} onChange={(e) => onChange(e.target.value)} /></div>;
}

export function FormPanel({ title, children }) {
  return <details className="form-panel"><summary>{title}</summary><div>{children}</div></details>;
}

export function useLoad(fn, deps = []) {
  const [result, setResult] = useState(null);
  const request = useRef(0);
  const load = useCallback(fn, deps);
  const currentLoad = useRef(load);
  const reload = useCallback(async () => {
    if (currentLoad.current !== load) return;
    const id = ++request.current;
    setResult((previous) => ({
      load, data: previous?.load === load ? previous.data : null, error: null, loading: true,
    }));
    try {
      const data = await load();
      if (id === request.current) setResult({ load, data, error: null, loading: false });
    } catch (e) {
      if (id === request.current) setResult({ load, data: null, error: e.portalError || e.friendly || e.message, loading: false });
    }
  }, [load]);
  useEffect(() => {
    currentLoad.current = load;
    reload();
    return () => {
      currentLoad.current = null;
      request.current++;
    };
  }, [load, reload]);
  if (result?.load !== load) return { data: null, error: null, loading: true, reload };
  return { data: result.data, error: result.error, loading: result.loading, reload };
}

export function useAction() {
  const [msg, setMsg] = useState(null);
  const [busy, setBusy] = useState(false);
  const pending = useRef(false);
  const run = async (fn, okText = 'Changes saved.') => {
    if (pending.current) return undefined;
    pending.current = true;
    setBusy(true);
    setMsg(null);
    try {
      const result = await fn();
      setMsg({ type: 'success', text: okText });
      return result;
    } catch (e) {
      setMsg({ type: 'error', text: e.portalError || e.friendly || e.message });
      return undefined;
    } finally {
      pending.current = false;
      setBusy(false);
    }
  };
  return { msg, setMsg, run, busy };
}

export function AutoForm({ fields, onSubmit, submitLabel = 'Save changes', initial = {}, reset = true, disabled = false }) {
  const { t } = useI18n();
  const [values, setValues] = useState(initial);
  const [busy, setBusy] = useState(false);
  const id = useId();
  const visible = fields.filter((field) => !field.showWhen || field.showWhen(values));
  const set = (key, value, resetField) => setValues((previous) => {
    const next = { ...previous, [key]: value };
    if (resetField) delete next[resetField];
    return next;
  });
  const submit = async (event) => {
    event.preventDefault();
    if (busy || disabled) return;
    const out = {};
    for (const field of visible) {
      if (field.type === 'display') continue;
      const raw = values[field.name];
      if (field.type === 'checkbox') out[field.name] = Boolean(raw);
      else if (raw == null || raw === '') continue;
      else if (field.type === 'number' || field.numeric) out[field.name] = Number(raw);
      else if ((field.type === 'time' && raw.length === 5) || (field.type === 'datetime-local' && raw.length === 16)) out[field.name] = raw + ':00';
      else out[field.name] = raw;
    }
    setBusy(true);
    try {
      const ok = await onSubmit(out);
      if (ok !== false && reset) setValues(initial);
    } finally {
      setBusy(false);
    }
  };
  return <form className="form" onSubmit={submit}>
    {visible.map((field) => {
      const { name, label, type = 'text', options, placeholder, min, max, step, minLength, maxLength, autoComplete, hint } = field;
      const required = typeof field.required === 'function' ? field.required(values) : field.required;
      const fieldId = id + '-' + name;
      const description = hint ? fieldId + '-hint' : undefined;
      const change = (e) => set(name, e.target.value, field.resetField);
      if (type === 'display') return <div key={name}>
        <div className="field-label">{t(label)}</div>
        <div>{field.text}</div>
        {hint && <small className="field-hint">{t(hint)}</small>}
      </div>;
      if (type === 'checkbox') return <label className="checkbox" key={name}>
        <input type="checkbox" checked={Boolean(values[name])} onChange={(e) => set(name, e.target.checked)} />{t(label)}
      </label>;
      return <div key={name}>
        <label htmlFor={fieldId}>{t(label)}</label>
        {type === 'select' ? <select id={fieldId} value={values[name] ?? ''} required={required} onChange={change} aria-describedby={description}>
          <option value="">{t(placeholder || 'Select an option')}</option>
          {(options || []).map((option) => <option key={option.value} value={option.value}>{typeof option.value === 'string' ? t(option.label) : option.label}</option>)}
        </select> : <input id={fieldId} type={type} value={values[name] ?? ''} min={min} max={max} step={step} minLength={minLength}
          autoComplete={autoComplete} maxLength={maxLength} dir={['email', 'tel', 'number', 'date', 'time', 'datetime-local'].includes(type) ? 'ltr' : 'auto'} placeholder={t(placeholder)} required={required} onChange={change} aria-describedby={description} />}
        {hint && <small id={description} className="field-hint">{t(hint)}</small>}
      </div>;
    })}
    <div className="form-submit"><button type="submit" disabled={busy || disabled}>{t(busy ? 'Saving…' : submitLabel)}</button></div>
  </form>;
}
