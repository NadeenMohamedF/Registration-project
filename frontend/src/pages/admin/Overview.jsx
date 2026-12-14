import React from 'react';
import { useI18n } from '../../i18n.jsx';
import { Link } from 'react-router-dom';
import api from '../../api.js';
import { Page } from '../../App.jsx';
import { useTerms } from '../../components/TermPicker.jsx';
import { Card, DetailsList, EmptyState, LoadFeedback, Metric, Status, useLoad } from '../../components/ui.jsx';

const tasks = [
  ['/admin/users', 'Manage users'], ['/admin/catalog', 'Review catalog and curriculum'], ['/admin/exams', 'Schedule exams and allocate seats'],
  ['/admin/branching', 'Manage major selection'], ['/admin/grades', 'Enter and publish grades'], ['/admin/fees', 'Manage fee policies'],
];

export default function Overview() {
  const { t, dateLabel, dateTime } = useI18n();
  const { terms, term, source } = useTerms();
  const users = useLoad(() => api.get('/api/users').then((r) => r.data), []);
  const courses = useLoad(() => api.get('/api/courses').then((r) => r.data), []);
  return <Page title={t("Administration")} description={t("Review the current term and open the tools you need to manage it.")}>
    <div className="grid">
      <Metric label={t("Active students")} value={users.data?.filter((user) => user.role === 'STUDENT' && user.active).length} />
      <Metric label={t("Active courses")} value={courses.data?.filter((course) => course.active).length} />
      <Metric label={t("Academic terms")} value={source.data && terms.length} />
    </div>
    <LoadFeedback result={users} /><LoadFeedback result={courses} />
    <div className="split">
      <Card title={term?.name || t("Academic term")} actions={term && <Status value={term.status} />}>
        <LoadFeedback result={source} />
        {term ? <DetailsList items={[
          ['Term dates', dateLabel(term.startDate) + ' – ' + dateLabel(term.endDate)],
          ['Registration deadline', dateTime(term.registrationDeadline)], ['Drop deadline', dateTime(term.dropDeadline)],
          ['Group change deadline', dateTime(term.groupChangeDeadline)],
        ]} /> : source.data && <EmptyState title={t("No academic terms yet.")} />}
        <Link className="btn ghost" to="/admin/terms">{t("Manage terms and sections")}</Link>
      </Card>
      <Card title={t("Management tools")}>
        <ul className="action-links">{tasks.map(([url, label]) => <li key={url}><Link to={url}><span>{t(label)}</span><span className="direction-arrow" aria-hidden="true">→</span></Link></li>)}</ul>
      </Card>
    </div>
  </Page>;
}
