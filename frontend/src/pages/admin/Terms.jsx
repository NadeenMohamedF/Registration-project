import React, { useState } from 'react';
import { useI18n, message } from '../../i18n.jsx';
import api from '../../api.js';
import { Page } from '../../App.jsx';
import Modal from '../../components/Modal.jsx';
import { AutoForm, Card, FilterInput, FormPanel, LoadFeedback, Msg, Status, Table, Tabs, timeRange, useAction, useLoad } from '../../components/ui.jsx';
import { useConfirmation } from '../../components/useConfirmation.jsx';
import { TermPicker, useTerms } from '../../components/TermPicker.jsx';

const stages = ['PLANNED', 'REGISTRATION', 'RUNNING', 'EXAMS', 'CLOSED'];
const weekdays = ['SATURDAY', 'SUNDAY', 'MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY'];
const termFields = [
  { name: 'name', label: 'Term name', required: true, maxLength: 60 },
  { name: 'startDate', label: 'Start date', type: 'date', required: true },
  { name: 'endDate', label: 'End date', type: 'date', required: true },
  ...[['registrationDeadline', 'Registration deadline'], ['dropDeadline', 'Drop deadline'], ['groupChangeDeadline', 'Group change deadline']]
    .map(([name, label]) => ({ name, label, type: 'datetime-local', required: true })),
];

export default function Terms() {
  const { t, titleCase, dateLabel, dateTime } = useI18n();
  const [tab, setTab] = useState('Terms');
  const [edit, setEdit] = useState(null);
  const [query, setQuery] = useState('');
  const actions = useAction();
  const { msg, setMsg, run, busy } = actions;
  const { requestConfirmation, confirmation } = useConfirmation(actions);
  const term = useTerms();
  const { termId, saveTerm } = term;
  const courses = useLoad(() => api.get('/api/courses').then((r) => r.data), []);
  const sections = useLoad(() => termId ? api.get('/api/sections', { params: { termId } }).then((r) => r.data) : [], [termId]);
  const windows = useLoad(() => termId ? api.get('/api/registration-windows', { params: { termId } }).then((r) => r.data) : [], [termId]);
  const sectionFields = [
    { name: 'courseId', label: 'Course', type: 'select', numeric: true, required: true,
      options: (courses.data || []).filter((course) => course.active || course.id === edit?.courseId).map((course) => ({ value: course.id, label: course.code + ' · ' + course.name })) },
    { name: 'groupNumber', label: 'Group number', type: 'number', min: 1, required: true },
    { name: 'dayOfWeek', label: 'Day', type: 'select', required: true, options: weekdays.map((value) => ({ value, label: titleCase(value) })) },
    { name: 'startTime', label: 'Start time', type: 'time', required: true },
    { name: 'endTime', label: 'End time', type: 'time', required: true },
    { name: 'hall', label: 'Hall', required: true }, { name: 'instructor', label: 'Instructor', required: true },
    { name: 'capacity', label: 'Capacity', type: 'number', min: 1, required: true },
  ];
  const filtered = sections.data?.filter((section) => [section.courseCode, section.courseName, section.hall, section.instructor]
    .some((value) => value?.toLowerCase().includes(query.trim().toLowerCase())));
  const showEditor = (row) => { setMsg(null); setEdit(row); };
  const closeEditor = () => { setMsg(null); setEdit(null); };
  const saveAcademicTerm = async (values, id) => {
    const response = await run(() => id ? api.put('/api/terms/' + id, values) : api.post('/api/terms', values), id ? 'Term updated.' : 'Term created.');
    if (response) { saveTerm(response.data); setEdit(null); }
    return Boolean(response);
  };
  const saveSection = async (values, id) => {
    const payload = { ...values, termId };
    const response = await run(() => id ? api.put('/api/sections/' + id, payload) : api.post('/api/sections', payload), id ? 'Section updated.' : 'Section added.');
    if (response) { sections.reload(); setEdit(null); }
    return Boolean(response);
  };
  const remove = (url, label, source) => requestConfirmation({
    title: t('Delete'),
    description: t('Delete {name}?', { name: label }),
    danger: true,
    onConfirm: async () => {
      const result = await run(() => api.delete(url), 'Record deleted.');
      if (result) source.reload();
      return result;
    },
  });
  const advance = (row, next) => requestConfirmation({
    title: t('Move to {status}', { status: titleCase(next) }),
    description: t('Move {name} to {status}?', { name: row.name, status: titleCase(next) }),
    onConfirm: async () => {
      const result = await run(() => api.patch('/api/terms/' + row.id + '/status', { status: next }),
        message('Term moved to {status}.', { status: message(next[0] + next.slice(1).toLowerCase()) }));
      if (result) saveTerm(result.data);
      return result;
    },
  });

  return <Page title={t("Terms & sections")} description={t("Set term deadlines, schedule teaching groups and open registration by academic level.")}
    actions={tab !== 'Terms' && <TermPicker {...term} setTermId={(id) => { term.setTermId(id); setEdit(null); }} />}>
    {confirmation}
    {!confirmation && !edit && <Msg msg={msg} />}
    <Tabs tabs={['Terms', 'Sections', 'Registration windows']} value={tab} onChange={(value) => { setTab(value); setEdit(null); }} />
    {tab === 'Terms' && <Card title={t("Academic terms")}>
      <FormPanel title={t("Create term")}><AutoForm fields={termFields} onSubmit={saveAcademicTerm} disabled={busy} submitLabel={t("Create term")} /></FormPanel>
      {edit && <Modal title={t('Edit {name}', { name: edit.name })} onClose={closeEditor} busy={busy} wide>
        <Msg msg={msg} />
        <AutoForm fields={termFields} initial={edit} onSubmit={(values) => saveAcademicTerm(values, edit.id)} disabled={busy} />
      </Modal>}
      <LoadFeedback result={term.source} />
      {term.source.data && <Table rows={term.terms} empty={t("No academic terms yet.")} columns={[
        { label: 'Term', render: (row) => <><strong>{row.name}</strong><div className="muted">{dateLabel(row.startDate)} – {dateLabel(row.endDate)}</div></> },
        { label: 'Status', render: (row) => <Status value={row.status} /> },
        { label: 'Registration deadline', render: (row) => dateTime(row.registrationDeadline) },
        { label: 'Drop deadline', render: (row) => dateTime(row.dropDeadline) },
        { label: 'Group change deadline', render: (row) => dateTime(row.groupChangeDeadline) },
        { label: 'Actions', render: (row) => {
          const next = stages[stages.indexOf(row.status) + 1];
          return <div className="row">
            <button className="ghost small" disabled={busy} onClick={() => showEditor(row)}>{t("Edit")}</button>
            {next && <button className="small" disabled={busy} onClick={() => advance(row, next)}>{t('Move to {status}', { status: titleCase(next) })}</button>}
          </div>;
        } },
      ]} />}
    </Card>}
    {tab === 'Sections' && <Card title={t("Teaching sections")} subtitle={term.term?.name}>
      <LoadFeedback result={courses} />
      <FormPanel title={t("Add section")}><AutoForm fields={sectionFields} onSubmit={saveSection} disabled={busy || !termId} submitLabel={t("Add section")} /></FormPanel>
      {edit && <Modal title={t('Edit {course} · Group {number}', { course: edit.courseCode, number: edit.groupNumber })}
        onClose={closeEditor} busy={busy} wide>
        <Msg msg={msg} />
        <AutoForm fields={sectionFields} initial={edit} onSubmit={(values) => saveSection(values, edit.id)} disabled={busy || !termId} />
      </Modal>}
      <FilterInput label={t("Search sections")} placeholder={t("Course, hall or instructor")} value={query} onChange={setQuery} />
      <LoadFeedback result={sections} />
      {filtered && <Table rows={filtered} empty={t("No sections match this selection.")} columns={[
        { label: 'Course', render: (row) => <><strong>{row.courseCode} · {row.courseName}</strong><div className="muted">{t('Group {number}', { number: row.groupNumber })}</div></> },
        { label: 'Schedule', render: (row) => titleCase(row.dayOfWeek) + ' · ' + timeRange(row.startTime, row.endTime) },
        { label: 'Hall', key: 'hall' }, { label: 'Instructor', key: 'instructor' }, { label: 'Capacity', key: 'capacity' },
        { label: 'Actions', render: (row) => <div className="row">
          <button className="ghost small" disabled={busy} onClick={() => showEditor(row)}>{t("Edit")}</button>
          <button className="danger small" disabled={busy} onClick={() => remove('/api/sections/' + row.id, t('{course} group {number}', { course: row.courseCode, number: row.groupNumber }), sections)}>{t("Delete")}</button>
        </div> },
      ]} />}
    </Card>}
    {tab === 'Registration windows' && <Card title={t("Level registration windows")} subtitle={term.term?.name}>
      <FormPanel title={t("Add registration window")}><AutoForm submitLabel={t("Add window")} disabled={busy || !termId} fields={[
        { name: 'level', label: 'Academic level', type: 'number', min: 1, max: 4, required: true },
        { name: 'opensAt', label: 'Opens at', type: 'datetime-local', required: true }, { name: 'closesAt', label: 'Closes at', type: 'datetime-local', required: true },
      ]} onSubmit={async (values) => {
        const result = await run(() => api.post('/api/registration-windows', { ...values, termId }), 'Registration window added.');
        if (result) windows.reload();
        return Boolean(result);
      }} /></FormPanel>
      <LoadFeedback result={windows} />
      {windows.data && <Table rows={windows.data} empty={t("No registration windows for this term.")} columns={[
        { label: 'Level', key: 'level' }, { label: 'Opens', render: (row) => dateTime(row.opensAt) }, { label: 'Closes', render: (row) => dateTime(row.closesAt) },
        { label: 'Action', render: (row) => <button className="danger small" disabled={busy} onClick={() => remove('/api/registration-windows/' + row.id, t('Level {level} registration window', { level: row.level }), windows)}>{t("Delete")}</button> },
      ]} />}
    </Card>}
  </Page>;
}
