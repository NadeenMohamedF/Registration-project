import React from 'react';
import { useI18n } from '../../i18n.jsx';
import { Link } from 'react-router-dom';
import api from '../../api.js';
import { useAuth } from '../../auth.jsx';
import { Page } from '../../App.jsx';
import { useTerms } from '../../components/TermPicker.jsx';
import { Card, DetailsList, EmptyState, LoadFeedback, Metric, Msg, Status, timeRange, useLoad } from '../../components/ui.jsx';

export default function Dashboard() {
  const { t, titleCase, money, dateTime } = useI18n();
  const { user } = useAuth();
  const { term, termId, source } = useTerms();
  const id = user.userId;
  const info = useLoad(() => api.get('/api/users/' + id + '/academic-info').then((r) => r.data), [id]);
  const balance = useLoad(() => api.get('/api/fees/students/' + id + '/balance').then((r) => r.data), [id]);
  const timetable = useLoad(() => termId ? api.get('/api/registrations/timetable', { params: { termId } }).then((r) => r.data) : [], [termId]);
  const student = info.data;
  const shortcuts = [['/timetable', 'Weekly timetable'], ['/exams', 'Exam seats'], ['/grades', 'Grades and degree progress'], ['/fees', 'Fees and payments']];
  return <Page title={t("Dashboard")}>
    <section className="hero">
      <div>
        <h2>{t('Welcome, {name}', { name: user.name?.trim().split(/\s+/)[0] || t('Student') })}</h2>
        <p>{t("See your academic standing, weekly classes and current term deadlines.")}</p>
        <Link className="btn" to="/registration">{t("Course registration")} <span className="direction-arrow" aria-hidden="true">→</span></Link>
      </div>
      <div className="hero-summary">
        <div className="row"><strong>{term?.name || t("Academic term")}</strong>{term && <Status value={term.status} />}</div>
        {term ? <DetailsList items={[
          ['Registration deadline', dateTime(term.registrationDeadline)], ['Drop deadline', dateTime(term.dropDeadline)],
          ['Group change deadline', dateTime(term.groupChangeDeadline)],
        ]} /> : source.error ? <LoadFeedback result={source} /> : <p>{source.loading ? t("Loading term…") : t("No term available.")}</p>}
      </div>
    </section>
    <LoadFeedback result={info} />
    <LoadFeedback result={balance} />
    {student?.academicWarning && <Msg msg={{ type: 'warn', text: 'Academic warning. You can register for up to four courses while your GPA remains below 2.0.' }} />}
    <div className="grid">
      <Metric label={t("Cumulative GPA")} value={student?.gpa?.toFixed(2)} />
      <Metric label={t("Credits earned")} value={student?.earnedHours} />
      <Metric label={t("Academic level")} value={student?.level} />
      <Metric label={t("Outstanding fees")} value={money(balance.data?.totalOutstanding)} />
    </div>
    <div className="split">
      <Card title={t("Weekly classes")} subtitle={term?.name} actions={<Link to="/timetable">{t("Full timetable")}</Link>}>
        <LoadFeedback result={timetable} />
        {timetable.data?.length > 0 && <ul className="agenda-list">{timetable.data.slice(0, 4).map((entry) =>
          <li key={entry.enrollmentId}>
            <div><small>{titleCase(entry.dayOfWeek)}</small><time dir="ltr">{timeRange(entry.startTime, entry.endTime)}</time></div>
            <div><strong>{entry.courseName || entry.courseCode}</strong><small><bdi>{entry.courseCode}</bdi> · {t('Group {number}', { number: entry.groupNumber })}{entry.hall && <> · <bdi>{entry.hall}</bdi></>}</small></div>
          </li>)}</ul>}
        {timetable.data?.length === 0 && !source.loading && <EmptyState title={t("No classes scheduled for this term.")} />}
      </Card>
      <Card title={t("Quick links")}><ul className="action-links">
        {shortcuts.map(([to, label]) => <li key={to}><Link to={to}><span>{t(label)}</span><span className="direction-arrow" aria-hidden="true">→</span></Link></li>)}
      </ul></Card>
    </div>
  </Page>;
}
