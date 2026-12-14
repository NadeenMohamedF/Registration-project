import React, { useState } from 'react';
import { useI18n } from '../../i18n.jsx';
import api from '../../api.js';
import { Page } from '../../App.jsx';
import Modal from '../../components/Modal.jsx';
import { AutoForm, Card, EmptyState, FilterInput, FormPanel, LoadFeedback, Msg, Status, Table, Tabs, useAction, useLoad } from '../../components/ui.jsx';
import { useConfirmation } from '../../components/useConfirmation.jsx';

const tabs = ['Courses', 'Majors', 'Study systems', 'Curriculum'];
const categories = ['UNIVERSITY', 'FACULTY', 'MAJOR', 'ELECTIVE'];
const options = (records) => records.map((record) => ({ value: record.id, label: [record.code, record.name].filter(Boolean).join(' · ') }));

export default function Catalog() {
  const { t, titleCase } = useI18n();
  const [tab, setTab] = useState('Courses');
  const [query, setQuery] = useState('');
  const [editor, setEditor] = useState(null);
  const [prerequisiteIds, setPrerequisiteIds] = useState([]);
  const actions = useAction();
  const { msg, setMsg, run, busy } = actions;
  const { requestConfirmation, confirmation } = useConfirmation(actions);
  const courses = useLoad(() => api.get('/api/courses').then((r) => r.data), []);
  const majors = useLoad(() => api.get('/api/majors').then((r) => r.data), []);
  const systems = useLoad(() => api.get('/api/study-systems').then((r) => r.data), []);
  const curriculum = useLoad(() => api.get('/api/curriculum', { params: { allMajors: true } }).then((r) => r.data), []);
  const edges = useLoad(() => api.get('/api/prerequisites').then((r) => r.data), []);
  const majorField = { name: 'majorId', label: 'Major (optional)', type: 'select', numeric: true, options: options((majors.data || []).filter((major) => major.active)) };
  const categoryField = { name: 'category', label: 'Category', type: 'select', required: true, options: categories.map((value) => ({ value, label: titleCase(value) })) };
  const majorName = (id) => id ? majors.data?.find((m) => m.id === id)?.name || t('Major #{id}', { id }) : t('All majors');
  const matches = (...values) => values.join(' ').toLowerCase().includes(query.trim().toLowerCase());
  const isCourse = tab === 'Courses';
  const isCatalog = isCourse || tab === 'Majors';
  const catalog = isCourse ? courses : majors;
  const kind = isCourse ? 'course' : 'major';
  const url = '/api/' + kind + 's';
  const fields = [
    { name: 'code', label: 'Code', maxLength: 20, required: true },
    { name: 'name', label: 'Name', maxLength: isCourse ? 150 : 120, required: true },
    ...(isCourse ? [{ name: 'credits', label: 'Credits', type: 'number', min: 0, max: 6, required: true }] : []),
  ];
  const mutate = async (request, success, source, close = false) => {
    const result = await run(request, success);
    if (result) { source.reload(); if (close) setEditor(null); }
    return Boolean(result);
  };
  const showEditor = (row, mode) => { setMsg(null); setEditor({ mode, row }); };
  const closeEditor = () => { setMsg(null); setEditor(null); };
  const remove = (path, source, title, description) => requestConfirmation({
    title,
    description,
    danger: true,
    onConfirm: () => mutate(() => api.delete(path), 'Record updated.', source),
  });

  return <Page title={t("Catalog & curriculum")} description={t("Maintain the courses, majors and requirements students use to plan their degrees.")}>
    {confirmation}
    {!confirmation && !editor && <Msg msg={msg} />}
    <Tabs tabs={tabs} value={tab} onChange={(value) => { setTab(value); setQuery(''); setEditor(null); }} />
    {isCatalog && <Card title={t(tab)}>
      <FormPanel title={t(isCourse ? 'Add course' : 'Add major')}><AutoForm fields={fields} disabled={busy} submitLabel={isCourse ? t("Add course") : t("Add major")}
        onSubmit={(values) => mutate(() => api.post(url, values), isCourse ? 'Course added.' : 'Major added.', catalog)} /></FormPanel>
      {editor?.mode === 'edit' && <Modal title={t('Edit {name}', { name: editor.row.code })} description={editor.row.name}
        onClose={closeEditor} busy={busy}>
        <Msg msg={msg} />
        <AutoForm key={editor.row.id} fields={fields} initial={editor.row} disabled={busy}
          onSubmit={(values) => mutate(() => api.put(url + '/' + editor.row.id, values), isCourse ? 'Course updated.' : 'Major updated.', catalog, true)} />
      </Modal>}
      {editor?.mode === 'prerequisites' && <Modal title={t('Prerequisites for {course}', { course: editor.row.code })}
        onClose={closeEditor} busy={busy} wide>
        <Msg msg={msg} />
        <p className="muted">{t("Select courses students must pass first. Clear all selections to remove the prerequisite rules.")}</p>
        <div className="check-grid">{(courses.data || []).filter((entry) => entry.id !== editor.row.id).map((entry) =>
          <label className="checkbox" key={entry.id}>
            <input type="checkbox" checked={prerequisiteIds.includes(entry.id)} onChange={(e) => setPrerequisiteIds(e.target.checked
              ? [...prerequisiteIds, entry.id] : prerequisiteIds.filter((id) => id !== entry.id))} />{entry.code} · {entry.name}
          </label>)}</div>
        <button disabled={busy} onClick={() => mutate(() => api.put('/api/courses/' + editor.row.id + '/prerequisites', { prerequisiteIds }),
          'Prerequisites saved.', edges, true)}>{t("Save prerequisites")}</button>
      </Modal>}
      <LoadFeedback result={catalog} />
      {isCourse && edges.error && <LoadFeedback result={edges} />}
      <FilterInput label={isCourse ? t("Search courses") : t("Search majors")} placeholder={t("Code or name")} value={query} onChange={setQuery} />
      {catalog.data && <Table rows={catalog.data.filter((row) => matches(row.code, row.name))} empty={isCourse ? t("No courses match your search.") : t("No majors match your search.")} columns={[
        { label: 'Code', key: 'code' }, { label: 'Name', key: 'name' }, ...(isCourse ? [{ label: 'Credits', key: 'credits' }] : []),
        { label: 'Status', render: (row) => <Status value={row.active ? 'ACTIVE' : 'INACTIVE'} /> },
        { label: 'Actions', render: (row) => <div className="row">
          <button className="ghost small" disabled={busy} onClick={() => showEditor(row, 'edit')}>{t("Edit")}</button>
          {isCourse && <button className="ghost small" disabled={busy || !edges.data} onClick={() => {
            setPrerequisiteIds(edges.data.filter((edge) => edge.courseId === row.id).map((edge) => edge.prerequisiteId));
            showEditor(row, 'prerequisites');
          }}>{t("Prerequisites")}</button>}
          {row.active && <button className="danger small" disabled={busy}
            onClick={() => remove(url + '/' + row.id, catalog, t('Deactivate'), t('Deactivate {name}?', { name: row.code }))}>{t("Deactivate")}</button>}
        </div> },
      ]} />}
    </Card>}
    {tab === 'Study systems' && <Card title={t("Specialization by study system")} subtitle={t("Set the academic level at which students begin specialization.")}>
      <LoadFeedback result={systems} />
      {systems.data?.length === 0 && <EmptyState title={t("No study systems configured.")} />}
      {systems.data?.map((system) => <div className="change-panel" key={system.id}>
        <h3>{titleCase(system.code)}</h3>
        <AutoForm key={system.specializationLevel} fields={[{ name: 'specializationLevel', label: 'Specialization level', type: 'number', min: 1, max: 4, required: true }]}
          initial={system} reset={false} disabled={busy} onSubmit={(values) => mutate(() => api.put('/api/study-systems/' + system.id, values), 'Study system updated.', systems)} />
      </div>)}
    </Card>}
    {tab === 'Curriculum' && <Card title={t("Curriculum courses")}>
      <FormPanel title={t("Add curriculum item")}><AutoForm submitLabel={t("Add curriculum item")} disabled={busy} fields={[
        { name: 'courseId', label: 'Course', type: 'select', numeric: true, required: true, options: options((courses.data || []).filter((course) => course.active)) },
        { name: 'level', label: 'Academic level', type: 'number', min: 1, max: 4, required: true }, categoryField, majorField,
        { name: 'compulsory', label: 'Compulsory course', type: 'checkbox' },
      ]} onSubmit={(values) => mutate(() => api.post('/api/curriculum-items', values), 'Curriculum item added.', curriculum)} /></FormPanel>
      <FilterInput label={t("Search curriculum")} placeholder={t("Course code, name or major")} value={query} onChange={setQuery} />
      <LoadFeedback result={curriculum} />
      {curriculum.data && <Table rows={curriculum.data.filter((row) => matches(row.courseCode, row.courseName, majorName(row.majorId)))}
        empty={t("No curriculum items match your search.")} columns={[
          { label: 'Course', render: (row) => <><strong>{row.courseCode} · {row.courseName}</strong><div className="muted">{t('{count} credits', { count: row.credits })} · {t(row.compulsory ? 'Compulsory' : 'Elective')}</div></> },
          { label: 'Level', key: 'level' }, { label: 'Category', render: (row) => titleCase(row.category) },
          { label: 'Major', render: (row) => majorName(row.majorId) },
          { label: 'Action', render: (row) => <button className="danger small" disabled={busy}
            onClick={() => remove('/api/curriculum-items/' + row.id, curriculum, t('Remove'), t('Remove {course} from the curriculum?', { course: row.courseCode }))}>{t("Remove")}</button> },
        ]} />}
    </Card>}
  </Page>;
}
