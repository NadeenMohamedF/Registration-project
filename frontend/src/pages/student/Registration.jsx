import React, { useState } from 'react';
import { localizeApiText } from '../../locales/serverMessages.js';
import { useI18n, message } from '../../i18n.jsx';
import { Link } from 'react-router-dom';
import api from '../../api.js';
import { Page } from '../../App.jsx';
import Modal from '../../components/Modal.jsx';
import { useAuth } from '../../auth.jsx';
import { Badge, Card, DetailsList, FilterInput, LoadFeedback, Metric, Msg, Status, Table, Tabs, timeRange, useAction, useLoad } from '../../components/ui.jsx';
import { TermPicker, useTerms } from '../../components/TermPicker.jsx';

export default function Registration() {
  const { t, titleCase, dateTime } = useI18n();
  const sectionTime = (section) => section ? titleCase(section.dayOfWeek) + ' · ' + timeRange(section.startTime, section.endTime) : '—';
  const { user } = useAuth();
  const terms = useTerms();
  const { termId, term } = terms;
  const { msg, setMsg, run, busy } = useAction();
  const [tab, setTab] = useState('Find courses');
  const [search, setSearch] = useState('');
  const [onlyEligible, setOnlyEligible] = useState(false);
  const [change, setChange] = useState(null);
  const load = (path, fallback) => termId ? api.get('/api/registrations/' + path, { params: { termId } }).then((r) => r.data) : fallback;
  const eligible = useLoad(() => load('eligible-sections', []), [termId]);
  const mine = useLoad(() => load('me', []), [termId]);
  const summary = useLoad(() => load('summary', null), [termId]);
  const sections = eligible.data || [];
  const registered = mine.data || [];
  const info = useLoad(() => api.get('/api/users/' + user.userId + '/academic-info').then((r) => r.data), [user.userId]);
  const windows = useLoad(() => termId ? api.get('/api/registration-windows', { params: { termId } }).then((r) => r.data) : [], [termId]);
  const level = info.data?.level;
  const registrationWindow = windows.data?.find((entry) => entry.level === level);
  const registrationClosed = term && term.status !== 'REGISTRATION';
  const stats = summary.data;
  const query = search.trim().toLowerCase();
  const results = sections.filter(({ section, eligible }) => (!onlyEligible || eligible)
    && [section.courseCode, section.courseName, section.instructor, section.hall].some((text) => text?.toLowerCase().includes(query)));
  const updateTerm = (id) => { terms.setTermId(id); setChange(null); setMsg(null); };
  const reload = () => { eligible.reload(); mine.reload(); summary.reload(); };
  const register = async (sectionId) => {
    const response = await run(() => api.post('/api/registrations', { sectionId }), 'Course registered.');
    if (!response) return;
    const result = response.data;
    if (result.status === 'WAITLISTED') setMsg({ type: 'warn', text: message('You joined the waitlist at position {position}.', { position: result.waitlistPosition }) });
    reload();
  };
  const openChange = (entry, type) => { setMsg(null); setChange({ id: entry.id, type, target: '' }); };
  const closeChange = () => { setMsg(null); setChange(null); };
  const commitChange = async (event) => {
    event.preventDefault();
    const { id, target, type } = change;
    const path = '/api/registrations/' + id;
    const result = type === 'drop'
      ? await run(() => api.delete(path), 'Registration removed.')
      : await run(() => api.post(path + '/switch', { targetSectionId: Number(target) }), 'Group changed.');
    if (result) { setChange(null); reload(); }
  };
  const changing = change && registered.find((row) => row.id === change.id);
  const alternatives = changing ? sections.filter(({ section, seatsLeft }) =>
    section.courseId === changing.courseId && section.id !== changing.sectionId && seatsLeft > 0) : [];

  return <Page title={t("Course registration")} description={t("Find sections, check eligibility and manage your enrollment.")}
    actions={<TermPicker {...terms} setTermId={updateTerm} />}>
    {term && <Card title={term.name} actions={<Status value={term.status} />}>
      <div className="deadline-grid"><DetailsList items={[
        ['Register by', dateTime(term.registrationDeadline)], ['Drop by', dateTime(term.dropDeadline)],
        ['Change groups by', dateTime(term.groupChangeDeadline)],
      ]} /></div>
      {registrationWindow && <p className="muted term-window">{t('Level {level} registration window · {opens} to {closes}', { level, opens: dateTime(registrationWindow.opensAt), closes: dateTime(registrationWindow.closesAt) })}</p>}
      {!registrationWindow && windows.data && level && !registrationClosed && <p className="muted term-window">{t('No registration window is scheduled for level {level}.', { level })}</p>}
      {windows.error && <LoadFeedback result={windows} />}
      {info.error && <LoadFeedback result={info} />}
    </Card>}
    <LoadFeedback result={summary} />
    {stats && <div className="grid">
      <Metric label={t("Enrolled courses")} value={stats.enrolledCourses + ' / ' + stats.courseCap} />
      <Metric label={t("Credit hours")} value={stats.enrolledCredits + ' / ' + stats.maxCredits} />
      <Metric label={t("Waitlisted courses")} value={stats.waitlistedCourses} />
      <Metric label={t("Academic standing")} value={stats.academicWarning ? 'Warning' : 'Good standing'} />
    </div>}
    {!changing && <Msg msg={msg} />}
    {registrationClosed && tab === 'Find courses' && <Msg msg={{ type: 'info', text: 'New registrations are closed for this term.' }} />}
    <Tabs tabs={['Find courses', 'My registrations']} value={tab} onChange={(value) => { setTab(value); setChange(null); }} />
    {tab === 'Find courses' ? <Card title={t("Course sections")} subtitle={eligible.data && t('{count} of {total} sections', { count: results.length, total: sections.length })}>
      <LoadFeedback result={eligible} />
      {eligible.data && <>
        <div className="filter-bar">
          <FilterInput label={t("Search sections")} placeholder={t("Course, instructor or hall")} value={search} onChange={setSearch} />
          <label className="checkbox"><input type="checkbox" checked={onlyEligible} onChange={(e) => setOnlyEligible(e.target.checked)} /> {t("Eligible sections only")}</label>
        </div>
        <Table rows={results.map((entry) => ({ ...entry, id: entry.section.id }))}
          empty={sections.length ? t("No sections match these filters.") : t("No sections are available for this term.")}
          columns={[
            { label: 'Course', render: ({ section }) => <><strong>{section.courseCode} · {section.courseName}</strong><div className="muted">{t('{count} credits', { count: section.credits })}</div></> },
            { label: 'Group', render: ({ section }) => section.groupNumber },
            { label: 'Schedule', render: ({ section }) => <>{sectionTime(section)}<div className="muted">{[section.hall, section.instructor].filter(Boolean).join(' · ')}</div></> },
            { label: 'Availability', render: (row) => row.seatsLeft > 0 ? <Badge tone="ok">{t('{count} open', { count: row.seatsLeft })}</Badge> : <Badge tone="warn">{t("Waitlist")}</Badge> },
            { label: 'Action', render: (row) => row.eligible ? <button className="small" disabled={busy || registrationClosed}
              onClick={() => register(row.section.id)}>{row.seatsLeft > 0 ? t("Register") : t("Join waitlist")}</button> : <span className="muted">{localizeApiText(row.reason || 'Unavailable', t)}</span> },
          ]} />
      </>}
    </Card> : <Card title={t("My registrations")} actions={<Link to="/timetable">{t("View timetable")}</Link>}>
      <LoadFeedback result={mine} />
      {changing && <Modal title={change.type === 'drop' ? t('Remove registration') : t('Change group')}
        description={changing.section?.courseCode || t('Section #{id}', { id: changing.sectionId })}
        onClose={closeChange} busy={busy}>
        <Msg msg={msg} />
        <form className="stack" onSubmit={commitChange}>
          {change.type === 'drop' && <p>{t("This will release your seat or waitlist position.")}</p>}
          {change.type === 'switch' && (alternatives.length ? <div className="field-label"><label htmlFor="registration-new-group">{t("New group")}</label>
            <select id="registration-new-group" value={change.target} onChange={(e) => setChange({ ...change, target: e.target.value })} required>
              <option value="">{t("Choose a group")}</option>
              {alternatives.map(({ section, seatsLeft }) => <option key={section.id} value={section.id}>
                {t('Group {number}', { number: section.groupNumber })} · {sectionTime(section)} · {t('{count} open', { count: seatsLeft })}
              </option>)}
            </select></div> : <p>{t("No other groups have open seats.")}</p>)}
          <div className="row">
            <button type="submit" className={change.type === 'drop' ? 'danger' : ''} disabled={busy || (change.type === 'switch' && !change.target)}>
              {change.type === 'drop' ? t("Confirm removal") : t("Confirm group change")}
            </button>
            <button type="button" className="ghost" disabled={busy} onClick={closeChange}>{t("Cancel")}</button>
          </div>
        </form>
      </Modal>}
      {mine.data && <Table rows={registered} empty={t("You have no registrations for this term.")} columns={[
        { label: 'Course', render: (row) => row.section ? <strong>{row.section.courseCode} · {row.section.courseName}</strong> : t('Section #{id}', { id: row.sectionId }) },
        { label: 'Group', render: (row) => row.section?.groupNumber ?? '—' },
        { label: 'Schedule', render: (row) => sectionTime(row.section) },
        { label: 'Status', render: (row) => <><Status value={row.status} />{row.waitlistPosition && <div className="muted">{t('Position {position}', { position: row.waitlistPosition })}</div>}</> },
        { label: 'Actions', render: (row) => ['ENROLLED', 'WAITLISTED'].includes(row.status) ? <div className="row">
          {row.section && row.status === 'ENROLLED' && <button className="ghost small" disabled={busy}
            onClick={() => openChange(row, 'switch')}>{t("Change group")}</button>}
          <button className="danger small" disabled={busy} onClick={() => openChange(row, 'drop')}>
            {row.status === 'WAITLISTED' ? t("Leave waitlist") : t("Drop course")}
          </button>
        </div> : '—' },
      ]} />}
    </Card>}
  </Page>;
}
