import React from 'react';
import { Link, useLocation, useParams, useSearchParams } from 'react-router-dom';
import { useI18n } from '../../i18n.jsx';
import api from '../../api.js';
import { Page } from '../../App.jsx';
import { Card, EmptyState, LoadFeedback, Metric, Msg, Status, Table, timeRange, useAction, useLoad } from '../../components/ui.jsx';

export default function ExamSeats() {
  const { t, dateLabel } = useI18n();
  const { state } = useLocation();
  const [params] = useSearchParams();
  const route = useParams();
  const termId = Number(route.termId);
  const examId = Number(route.examId);
  const validRoute = Number.isSafeInteger(termId) && termId > 0 && Number.isSafeInteger(examId) && examId > 0;
  const exams = useLoad(() => validRoute ? api.get('/api/exams', { params: { termId } }).then((r) => r.data) : [], [termId, validRoute]);
  const exam = exams.data?.find((entry) => entry.id === examId);
  const seatsPath = exam ? '/api/exams/' + exam.id : null;
  const seats = useLoad(() => seatsPath ? api.get(seatsPath + '/seats').then((r) => r.data) : null, [seatsPath]);
  const students = useLoad(() => seatsPath ? api.get('/api/users').then((r) => r.data) : null, [seatsPath]);
  const studentNames = new Map((students.data || []).map((student) => [student.id, student.name]));
  const { msg, run, busy } = useAction();
  const backParams = new URLSearchParams();
  if (validRoute) backParams.set('termId', String(termId));
  if (params.has('q')) backParams.set('q', params.get('q'));
  const backToSchedule = { pathname: '/admin/exams', search: backParams.toString() };

  const allocate = () => run(async () => {
    const response = await api.post(seatsPath + '/allocate-seats');
    await seats.reload();
    return response;
  }, 'Exam seating updated.');
  const feedback = msg || (state?.allocated ? { type: 'success', text: 'Exam seating updated.' } : null);

  return <Page title={exam ? t('Seats · {course}', { course: exam.courseCode }) : t('Exam seat assignments')}
    description={exam && <>{dateLabel(exam.examDate)} · <bdi dir="ltr">{timeRange(exam.startTime, exam.endTime)}</bdi></>}
    actions={<>
      <Link className="btn ghost" to={backToSchedule}>{t('Back to exam schedule')}</Link>
      {exam && <button type="button" disabled={busy} onClick={allocate}>{t('Allocate seats')}</button>}
    </>}>
    <Msg msg={feedback} />
    <LoadFeedback result={exams} />
    {exams.data && !exam && <Card><EmptyState title={t('Exam not found.')} /></Card>}
    {exam && <Card title={t('Exam seat assignments')}>
      <LoadFeedback result={seats} />
      {students.error && <LoadFeedback result={students} />}
      {seats.data && <>
        <div className="grid">
          <Metric label={t('Assigned seats')} value={seats.data.filter((seat) => seat.seatNo != null).length} />
          <Metric label={t('Blocked by unpaid fees')} value={seats.data.filter((seat) => seat.status === 'BLOCKED_UNPAID').length} />
          <Metric label={t('Total students')} value={seats.data.length} />
        </div>
        <Table rows={seats.data} empty={t('No seating records for this exam.')} columns={[
          { label: 'Student', render: (row) => studentNames.get(row.studentId) || t('Student #{id}', { id: row.studentId }) },
          { label: 'Hall', key: 'hallName' }, { label: 'Seat', key: 'seatNo' }, { label: 'Status', render: (row) => <Status value={row.status} /> },
        ]} />
      </>}
    </Card>}
  </Page>;
}
