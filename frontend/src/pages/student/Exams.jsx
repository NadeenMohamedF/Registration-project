import React from 'react';
import { useI18n } from '../../i18n.jsx';
import { Link } from 'react-router-dom';
import api from '../../api.js';
import { Page } from '../../App.jsx';
import { useTerms, TermPicker } from '../../components/TermPicker.jsx';
import { Badge, Card, DetailsList, EmptyState, LoadFeedback, Msg, Status, timeRange, useLoad } from '../../components/ui.jsx';

export default function Exams() {
  const { t, dateLabel } = useI18n();
  const seats = useLoad(() => api.get('/api/exam-seats/me').then((r) => r.data), []);
  const term = useTerms();
  const rows = (seats.data || []).filter((entry) => !term.termId || entry.exam.termId === term.termId)
    .sort((a, b) => (a.exam.examDate + a.exam.startTime).localeCompare(b.exam.examDate + b.exam.startTime));
  const blocked = rows.some((entry) => entry.status === 'BLOCKED_UNPAID');
  return <Page title={t("My exams")} description={t("Find your exam dates, halls and seat numbers.")} actions={<TermPicker {...term} />}>
    <LoadFeedback result={seats} />
    {blocked && <Msg msg={{ type: 'warn', text: <span>{t("Some seats are blocked by unpaid fees.")} <Link to="/fees">{t("View fees and payments")}</Link>.</span> }} />}
    {!!rows.length && <div className="grid">{rows.map((entry) =>
      <Card key={entry.exam.id} title={entry.exam.courseCode} subtitle={dateLabel(entry.exam.examDate)}
        actions={entry.status === 'BLOCKED_UNPAID' ? <Badge tone="bad">{t("Fees outstanding")}</Badge> : <Status value={entry.status} />}>
        <DetailsList items={[
          ['Time', <bdi dir="ltr">{timeRange(entry.exam.startTime, entry.exam.endTime)}</bdi>], ['Hall', entry.hallName || 'Pending'],
          ['Seat number', entry.seatNo ?? 'Pending'],
        ]} />
      </Card>)}</div>}
    {seats.data && rows.length === 0 && !term.source.loading && <Card><EmptyState title={t("No exam seats for this term")}>
      {t("Your schedule and seat numbers will appear once the university assigns them.")}
    </EmptyState></Card>}
  </Page>;
}
