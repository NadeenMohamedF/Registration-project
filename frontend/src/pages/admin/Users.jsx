import React, { useState } from 'react';
import { useI18n } from '../../i18n.jsx';
import api from '../../api.js';
import { useAuth } from '../../auth.jsx';
import { Page } from '../../App.jsx';
import Modal from '../../components/Modal.jsx';
import { AutoForm, Card, FilterInput, FormPanel, LoadFeedback, Metric, Msg, Status, Table, useAction, useLoad } from '../../components/ui.jsx';
import { useConfirmation } from '../../components/useConfirmation.jsx';

const isStudent = (values) => values.role === 'STUDENT';

export default function Users() {
  const { t, titleCase, dateTime } = useI18n();
  const { user } = useAuth();
  const actions = useAction();
  const { msg, setMsg, run, busy } = actions;
  const { requestConfirmation, confirmation } = useConfirmation(actions);
  const users = useLoad(() => api.get('/api/users').then((r) => r.data), []);
  const majors = useLoad(() => api.get('/api/majors').then((r) => r.data), []);
  const [query, setQuery] = useState('');
  const [role, setRole] = useState('');
  const [selection, setSelection] = useState(null);
  const selected = users.data?.find((entry) => entry.id === selection?.id);
  const showDetails = (entry, mode) => { setMsg(null); setSelection({ id: entry.id, mode }); };
  const closeDetails = () => { setMsg(null); setSelection(null); };
  const details = useLoad(() => selection ? api.get('/api/users/' + selection.id +
    (selection.mode === 'standing' ? '/academic-info' : '/major-audit')).then((r) => r.data) : null, [selection?.mode, selection?.id]);
  const majorName = (id) => id == null ? '—' : majors.data?.find((major) => major.id === id)?.name || t('Major #{id}', { id });
  const filtered = (users.data || []).filter((entry) => (!role || role === entry.role) &&
    [entry.name, entry.studentCode, entry.email, String(entry.id)].some((value) => value?.toLowerCase().includes(query.trim().toLowerCase())));
  const toggle = (entry) => {
    const updateAccess = async () => {
      const result = await run(() => api.patch('/api/users/' + entry.id + '/active', { active: !entry.active }),
        entry.active ? 'User deactivated.' : 'User activated.');
      if (result) users.reload();
      return result;
    };
    if (entry.active) {
      requestConfirmation({
        title: t('Deactivate'),
        description: t('Deactivate {name}? They will lose access to the portal.', { name: entry.name }),
        danger: true,
        onConfirm: updateAccess,
      });
    } else {
      updateAccess();
    }
  };
  return <Page title={t("Users")} description={t("Find student and administrator accounts, manage access and review academic standing.")}>
    {confirmation}
    {!confirmation && !selected && <Msg msg={msg} />}
    <LoadFeedback result={majors} />
    {users.data && <div className="grid">
      <Metric label={t("Student accounts")} value={users.data.filter(isStudent).length} />
      <Metric label={t("Administrators")} value={users.data.filter((entry) => entry.role === 'ADMIN').length} />
      <Metric label={t("Inactive accounts")} value={users.data.filter((entry) => !entry.active).length} />
    </div>}
    <Card title={t("User directory")} subtitle={users.data && t('{count} of {total} accounts', { count: filtered.length, total: users.data.length })}>
      <FormPanel title={t("Create user")}>
        <AutoForm submitLabel={t("Create user")} disabled={busy} fields={[
          { name: 'name', label: 'Full name', required: true, maxLength: 120 },
          { name: 'email', label: 'Email', type: 'email', required: true },
          { name: 'password', label: 'Password', type: 'password', required: true, minLength: 8, maxLength: 100, autoComplete: 'new-password' },
          { name: 'role', label: 'Role', type: 'select', required: true, options: [{ value: 'STUDENT', label: 'Student' }, { value: 'ADMIN', label: 'Administrator' }] },
          { name: 'studentCode', label: 'Student code', required: true, showWhen: isStudent },
          { name: 'studySystem', label: 'Study system', type: 'select', required: true, showWhen: isStudent, resetField: 'majorId',
            options: [{ value: 'MAINSTREAM', label: 'Mainstream' }, { value: 'CREDIT', label: 'Credit' }] },
          { name: 'admissionYear', label: 'Admission year', type: 'number', min: 2000, max: 2100, required: true, showWhen: isStudent },
          { name: 'majorId', label: 'Major', type: 'select', numeric: true, required: true,
            showWhen: (values) => isStudent(values) && values.studySystem === 'CREDIT',
            options: (majors.data || []).filter((major) => major.studySystem === 'CREDIT')
              .map((major) => ({ value: major.id, label: major.code + ' · ' + major.name })) },
          { name: 'mainstreamMajors', label: 'Mainstream majors', type: 'display',
            showWhen: (values) => isStudent(values) && values.studySystem === 'MAINSTREAM',
            text: majors.data?.filter((major) => major.studySystem === 'MAINSTREAM').map((major) => major.code).join(' · '),
            hint: 'Mainstream students select a major in Level 3.' },
        ]} onSubmit={async (values) => {
          const result = await run(() => api.post('/api/users', values), 'User created.');
          if (result) users.reload();
          return Boolean(result);
        }} />
      </FormPanel>
      <div className="filter-bar">
        <FilterInput label={t("Find an account")} placeholder={t("Name, email or student code")} value={query} onChange={setQuery} />
        <div className="field-label"><label htmlFor="directory-role">{t("Role")}</label><select id="directory-role" value={role} onChange={(e) => setRole(e.target.value)}>
          <option value="">{t("All roles")}</option><option value="STUDENT">{t("Students")}</option><option value="ADMIN">{t("Administrators")}</option>
        </select></div>
      </div>
      <LoadFeedback result={users} />
      {users.data && <Table rows={filtered} empty={t("No accounts match these filters.")} columns={[
        { label: 'Account', render: (entry) => <><strong>{entry.name}</strong><div className="muted"><bdi>{entry.email}</bdi></div>
          <div className="muted">{entry.studentCode || t('ID {id}', { id: entry.id })}</div></> },
        { label: 'Role', render: (entry) => titleCase(entry.role) },
        { label: 'Study system', render: (entry) => entry.studySystem ? titleCase(entry.studySystem) + ' · ' + (entry.admissionYear ?? '—') : '—' },
        { label: 'Major', render: (entry) => majorName(entry.majorId) },
        { label: 'Status', render: (entry) => <Status value={entry.active ? 'ACTIVE' : 'INACTIVE'} /> },
        { label: 'Actions', render: (entry) => <div className="row">
          {entry.id !== user.userId && <button className={entry.active ? 'danger small' : 'ghost small'} disabled={busy} onClick={() => toggle(entry)}>{entry.active ? t("Deactivate") : t("Activate")}</button>}
          {isStudent(entry) && <>
            <button className="ghost small" disabled={busy} onClick={() => showDetails(entry, 'standing')}>{t("Standing")}</button>
            <button className="ghost small" disabled={busy} onClick={() => showDetails(entry, 'audit')}>{t("Major audit")}</button>
          </>}
        </div> },
      ]} />}
    </Card>
    {selected && <Modal title={selected.name} description={selection.mode === 'standing' ? t('Academic standing') : t('Major assignment history')}
      onClose={closeDetails} busy={busy} wide={selection.mode === 'audit'}>
      <Msg msg={msg} />
      <LoadFeedback result={details} />
      {details.data && (selection.mode === 'standing' ? <AutoForm key={selected.id} reset={false} initial={details.data}
        submitLabel={t("Save standing")} disabled={busy} fields={[
          { name: 'level', label: 'Level', type: 'number', min: 1, max: 4, required: true },
          { name: 'gpa', label: 'GPA', type: 'number', min: 0, max: 4, step: '0.01', required: true },
          { name: 'earnedHours', label: 'Earned credits', type: 'number', min: 0, required: true },
          { name: 'academicWarning', label: 'Academic warning', type: 'checkbox' },
        ]} onSubmit={async (values) => {
          const result = await run(() => api.put('/api/users/' + selected.id + '/academic-standing', values), 'Academic standing saved.');
          if (result) setSelection(null);
          return Boolean(result);
        }} /> : <Table rows={details.data} empty={t("No major changes recorded.")} columns={[
          { label: 'Date', render: (entry) => dateTime(entry.changedAt) },
          { label: 'Previous major', render: (entry) => majorName(entry.oldMajorId) },
          { label: 'New major', render: (entry) => majorName(entry.newMajorId) },
          { label: 'Changed by', render: (entry) => users.data.find((actor) => actor.id === entry.changedBy)?.name || entry.changedBy || '—' },
        ]} />)}
    </Modal>}
  </Page>;
}
