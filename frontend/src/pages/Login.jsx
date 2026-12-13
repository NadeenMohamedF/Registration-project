import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import api from '../api.js';
import { useAuth } from '../auth.jsx';
import { LanguageSwitch, useI18n } from '../i18n.jsx';
import { AutoForm, Brand, LoadFeedback, Msg, useLoad } from '../components/ui.jsx';

export default function Login() {
  const { t } = useI18n();
  const { login } = useAuth();
  const navigate = useNavigate();
  const [register, setRegister] = useState(false);
  const [msg, setMsg] = useState(null);
  const majors = useLoad(() => register ? api.get('/api/majors').then((r) => r.data) : [], [register]);
  const onSubmit = async (values) => {
    setMsg(null);
    try {
      if (register) {
        await api.post('/api/auth/register', values);
        setRegister(false);
        setMsg({ type: 'success', text: 'Account created. Sign in with your university email.' });
      } else {
        const { data } = await api.post('/api/auth/login', values);
        login(data);
        navigate(data.role === 'ADMIN' ? '/admin' : '/', { replace: true });
      }
    } catch (error) {
      setMsg({ type: 'error', text: error.portalError || error.friendly || 'Something went wrong. Please try again.' });
      return false;
    }
  };
  const fields = [
    { name: 'email', label: 'University email', type: 'email', required: true, autoComplete: 'username' },
    { name: 'password', label: 'Password', type: 'password', required: true,
      autoComplete: register ? 'new-password' : 'current-password', minLength: register ? 8 : undefined, maxLength: register ? 100 : undefined,
      hint: register ? 'Use at least 8 characters.' : undefined },
  ];
  if (register) fields.push(
    { name: 'name', label: 'Full name', required: true, maxLength: 120, autoComplete: 'name' },
    { name: 'studentCode', label: 'Student code', required: true, maxLength: 30 },
    { name: 'studySystem', label: 'Study system', type: 'select', required: true, resetField: 'majorId',
      options: [{ value: 'MAINSTREAM', label: 'Mainstream' }, { value: 'CREDIT', label: 'Credit' }] },
    { name: 'admissionYear', label: 'Admission year', type: 'number', min: 2000, max: 2100, required: true },
    { name: 'majorId', label: 'Major', type: 'select', required: true, numeric: true,
      showWhen: (values) => values.studySystem === 'CREDIT',
      options: (majors.data || []).filter((major) => major.studySystem === 'CREDIT')
        .map((major) => ({ value: major.id, label: major.name })) },
  );
  return <main className="login-shell">
    <figure className="login-photo">
      <img src="/capital-campus.webp" alt={t("Campus monument with curved stone pillars")} width="1080" height="1326" />
      <figcaption><strong>{t("Capital University campus")}</strong><span>{t("Cairo, Egypt")}</span></figcaption>
    </figure>
    <section className="login-area">
      <div className={'login-card' + (register ? ' is-register' : '')}>
        <div className="login-brand-row"><Brand subtitle={t("Course registration")} /><LanguageSwitch /></div>
        <h1>{register ? t("Create an account") : t("Sign in")}</h1>
        <p>{register ? t("Use your university details to set up your student account.")
          : t("Access your courses, timetable and academic records.")}</p>
        <Msg msg={msg} />
        {register && majors.error && <LoadFeedback result={majors} />}
        <AutoForm key={String(register)} fields={fields} onSubmit={onSubmit}
          submitLabel={register ? t("Create account") : t("Sign in")} reset={false} />
        <div className="login-switch">
          {register ? t("Already have an account?") : t("New student?")}
          {' '}<button type="button" onClick={() => { setRegister(!register); setMsg(null); }}>
            {register ? t("Back to sign in") : t("Create an account")}
          </button>
        </div>
        <footer className="media-credit">
          <a href="https://commons.wikimedia.org/wiki/File:Helwan_University_1.jpg">{t("Campus photo by Hamed.ragab.shoma")}</a>
          <span><a href="https://commons.wikimedia.org/wiki/File:Capital_University_Logo.png">{t("Capital University emblem")}</a>{' · '}
            <a href="https://creativecommons.org/licenses/by-sa/4.0/" lang="en" dir="ltr">CC BY-SA 4.0</a>{' '}{t('(cropped)')}</span>
        </footer>
      </div>
    </section>
  </main>;
}
