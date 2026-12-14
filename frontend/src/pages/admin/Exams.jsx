import React, { useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { useI18n } from '../../i18n.jsx';
import api from '../../api.js';
import { Page } from '../../App.jsx';
import { AutoForm, Card, FilterInput, FormPanel, LoadFeedback, Msg, Table, Tabs, timeRange, useAction, useLoad } from '../../components/ui.jsx';
import { TermPicker, useTerms } from '../../components/TermPicker.jsx';

export default function Exams() {
  const { t, dateLabel } = useI18n();
  const { msg, run, busy } = useAction();
  const navigate = useNavigate();
  const [params, setParams] = useSearchParams();
  const term = useTerms();
  const currentTerm = term.terms.find((entry) => entry.id === Number(params.get('termId'))) || term.term;
  const termId = currentTerm?.id ?? null;
  const [tab, setTab] = useState('Exam schedule');
  const query = params.get('q') || '';
  const setFilter = (key, value) => setParams((previous) => {
    const next = new URLSearchParams(previous);
    if (value) next.set(key, String(value));
    else next.delete(key);
    return next;
  }, { replace: true });
  const seatPage = (exam) => ({
    pathname: '/admin/exams/' + termId + '/' + exam.id + '/seats',
    search: query ? '?' + new URLSearchParams({ q: query }) : '',
  });
  const courses = useLoad(() => api.get('/api/courses').then((r) => r.data), []);
  const halls = useLoad(() => api.get('/api/exam-halls').then((r) => r.data), []);
  const exams = useLoad(() => termId ? api.get('/api/exams', { params: { termId } }).then((r) => r.data) : [], [termId]);
  const courseOptions = (courses.data || []).map((course) => ({ value: course.id, label: course.code + ' · ' + course.name }));
  const rows = exams.data?.filter((row) => row.courseCode?.toLowerCase().includes(query.trim().toLowerCase()))
    .sort((a, b) => (a.examDate + a.startTime).localeCompare(b.examDate + b.startTime));
  const add = async (path, payload, success, source) => {
    const response = await run(() => api.post(path, payload), success);
    if (response) source.reload();
    return Boolean(response);
  };
  const allocate = async (exam) => {
    const response = await run(() => api.post('/api/exams/' + exam.id + '/allocate-seats'), 'Exam seating updated.');
    if (response) navigate(seatPage(exam), { state: { allocated: true } });
  };

  return <Page title={t("Exams & seating")} description={t("Schedule exams, manage hall capacity and check seat assignments.")}
    actions={tab === 'Exam schedule' && <TermPicker {...term} termId={termId} setTermId={(id) => setFilter('termId', id)} />}>
    <Msg msg={msg} />
    <Tabs tabs={['Exam schedule', 'Exam halls']} value={tab} onChange={setTab} />
    {tab === 'Exam schedule' && <>
      <Card title={t("Term exams")} subtitle={currentTerm?.name}>
        <FormPanel title={t("Schedule exam")}>
          <LoadFeedback result={courses} />
          <AutoForm submitLabel={t("Schedule exam")} disabled={busy || !termId || !courseOptions.length} fields={[
            { name: 'courseId', label: 'Course', type: 'select', numeric: true, required: true, options: courseOptions },
            { name: 'examDate', label: 'Exam date', type: 'date', required: true },
            { name: 'startTime', label: 'Start time', type: 'time', required: true }, { name: 'endTime', label: 'End time', type: 'time', required: true },
          ]} onSubmit={(values) => add('/api/exams', { ...values, termId }, 'Exam scheduled.', exams)} />
        </FormPanel>
        <FilterInput label={t("Search exams")} placeholder={t("Course code")} value={query} onChange={(value) => setFilter('q', value)} />
        <LoadFeedback result={exams} />
        {rows && <Table rows={rows} empty={t("No exams match this selection.")} columns={[
          { label: 'Course', key: 'courseCode' }, { label: 'Exam date', render: (row) => dateLabel(row.examDate) },
          { label: 'Time', render: (row) => <bdi dir="ltr">{timeRange(row.startTime, row.endTime)}</bdi> },
          { label: 'Actions', render: (row) => <div className="row">
            <button className="small" disabled={busy} onClick={() => allocate(row)}>{t("Allocate seats")}</button>
            <Link className="btn ghost small" to={seatPage(row)}>{t('View seats')}</Link>
          </div> },
        ]} />}
      </Card>
    </>}
    {tab === 'Exam halls' && <Card title={t("Exam halls")} subtitle={halls.data && t('{count} total seats', { count: halls.data.reduce((total, hall) => total + hall.capacity, 0) })}>
      <FormPanel title={t("Add exam hall")}><AutoForm submitLabel={t("Add hall")} disabled={busy} fields={[
        { name: 'name', label: 'Hall name', required: true }, { name: 'capacity', label: 'Seat capacity', type: 'number', min: 1, required: true },
      ]} onSubmit={(values) => add('/api/exam-halls', values, 'Exam hall added.', halls)} /></FormPanel>
      <LoadFeedback result={halls} />
      {halls.data && <Table rows={halls.data} empty={t("No exam halls configured.")} columns={[
        { label: 'Hall', key: 'name' }, { label: 'Seat capacity', key: 'capacity' },
      ]} />}
    </Card>}
  </Page>;
}
