import React from 'react';
import { useI18n } from '../../i18n.jsx';
import { Link } from 'react-router-dom';
import api from '../../api.js';
import { Page } from '../../App.jsx';
import { Card, EmptyState, LoadFeedback, Metric, timeRange, useLoad } from '../../components/ui.jsx';
import { TermPicker, useTerms } from '../../components/TermPicker.jsx';

const DAYS = ['SATURDAY', 'SUNDAY', 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY'];

export default function Timetable() {
  const { t, titleCase } = useI18n();
  const term = useTerms();
  const { termId } = term;
  const timetable = useLoad(() => termId ? api.get('/api/registrations/timetable', { params: { termId } }).then((r) => r.data) : [], [termId]);
  const groups = DAYS.map((day) => [day, (timetable.data || []).filter((entry) => entry.dayOfWeek === day)
    .sort((a, b) => a.startTime.localeCompare(b.startTime))]).filter(([, rows]) => rows.length);
  return <Page title={t("Weekly timetable")} description={t("Check the time, room and instructor for each enrolled class.")} actions={<TermPicker {...term} />}>
    <LoadFeedback result={timetable} />
    {groups.length > 0 && <>
      <div className="grid">
        <Metric label={t("Scheduled classes")} value={timetable.data.length} />
        <Metric label={t("Class days per week")} value={groups.length} />
      </div>
      <div className="tt">{groups.map(([day, rows]) => <section className="day" key={day}>
        <h2>{titleCase(day)}</h2>
        {rows.map((entry) => <article className="slot" key={entry.enrollmentId}>
          <div className="time"><bdi dir="ltr">{timeRange(entry.startTime, entry.endTime)}</bdi></div>
          <strong>{entry.courseCode}</strong><div>{entry.courseName}</div>
          <div className="muted">{t('Group {number}', { number: entry.groupNumber })} · {entry.hall ? <bdi>{entry.hall}</bdi> : t('Room pending')}</div>
          {entry.instructor && <div className="muted">{entry.instructor}</div>}
        </article>)}
      </section>)}</div>
    </>}
    {timetable.data?.length === 0 && !term.source.loading && <Card>
      <EmptyState title={t("No scheduled classes")} action={<Link to="/registration" className="btn ghost">{t("View course registration")}</Link>}>
        {t("Enrolled classes appear here once a section has been scheduled for this term.")}
      </EmptyState>
    </Card>}
  </Page>;
}
