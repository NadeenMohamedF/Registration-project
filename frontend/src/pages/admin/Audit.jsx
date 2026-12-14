import React, { useState } from 'react';
import { localizeAuditDetail } from '../../locales/serverMessages.js';
import { useI18n } from '../../i18n.jsx';
import api from '../../api.js';
import { Page } from '../../App.jsx';
import { useTerms } from '../../components/TermPicker.jsx';
import { Badge, Card, FilterInput, LoadFeedback, Table, useLoad } from '../../components/ui.jsx';

export default function Audit() {
  const { t, titleCase, dateTime } = useI18n();
  const [studentId, setStudentId] = useState('');
  const [action, setAction] = useState('');
  const [search, setSearch] = useState('');
  const { terms } = useTerms();
  const users = useLoad(() => api.get('/api/users').then((r) => r.data), []);
  const logs = useLoad(() => api.get('/api/audit-logs', { params: { studentId: studentId || undefined } }).then((r) => r.data), [studentId]);
  const displayUser = (id) => id == null ? '—' : users.data?.find((user) => user.id === id)?.name || '#' + id;
  const actions = [...new Set((logs.data || []).map((entry) => entry.action))].sort();
  const rows = (logs.data || []).filter((entry) => (!action || entry.action === action) && [entry.details, String(entry.sectionId ?? ''),
    displayUser(entry.studentId), displayUser(entry.actorId)].some((value) => value?.toLowerCase().includes(search.trim().toLowerCase())));

  return <Page title={t("Registration audit")} description={t("Review registrations, drops, group changes and waitlist promotions.")}>
    <LoadFeedback result={users} />
    <Card title={studentId ? t("Student activity") : t("Recent activity")} subtitle={logs.data && t('{count} events, newest first', { count: rows.length })}
      actions={<button className="ghost small" onClick={logs.reload} disabled={logs.loading}>{t("Refresh")}</button>}>
      <div className="filter-bar">
        <div className="field-label"><label htmlFor="audit-student">{t("Student")}</label><select id="audit-student" value={studentId} onChange={(e) => { setStudentId(e.target.value); setAction(''); }}>
          <option value="">{t("All students")}</option>
          {(users.data || []).filter((user) => user.role === 'STUDENT').map((user) =>
            <option key={user.id} value={user.id}>{[user.name, user.studentCode].filter(Boolean).join(' · ')}</option>)}
        </select></div>
        <div className="field-label"><label htmlFor="audit-action">{t("Action")}</label><select id="audit-action" value={action} onChange={(e) => setAction(e.target.value)}>
          <option value="">{t("All actions")}</option>
          {actions.map((value) => <option key={value} value={value}>{titleCase(value)}</option>)}
        </select></div>
        <FilterInput label={t("Search events")} placeholder={t("Details, actor or section")} value={search} onChange={setSearch} />
      </div>
      <LoadFeedback result={logs} />
      {logs.data && <Table rows={rows} empty={t("No audit events match these filters.")} columns={[
        { label: 'Date', render: (entry) => dateTime(entry.at) }, { label: 'Action', render: (entry) => <Badge>{titleCase(entry.action)}</Badge> },
        { label: 'Student', render: (entry) => displayUser(entry.studentId) }, { label: 'Actor', render: (entry) => displayUser(entry.actorId) },
        { label: 'Section', key: 'sectionId' }, { label: 'Term', render: (entry) => terms.find((term) => term.id === entry.termId)?.name || entry.termId || '—' },
        { label: 'Details', render: (row) => localizeAuditDetail(row.details, t) },
      ]} />}
    </Card>
  </Page>;
}
