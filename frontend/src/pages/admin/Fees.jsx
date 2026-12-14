import React, { useState } from 'react';
import { useI18n } from '../../i18n.jsx';
import api from '../../api.js';
import { Page } from '../../App.jsx';
import Invoices from '../../components/Invoices.jsx';
import { AutoForm, Card, EmptyState, FormPanel, LoadFeedback, Msg, Table, Tabs, useAction, useLoad } from '../../components/ui.jsx';
import { TermPicker, useTerms } from '../../components/TermPicker.jsx';

export default function Fees() {
  const { t, titleCase, money } = useI18n();
  const { msg, run, busy } = useAction();
  const term = useTerms();
  const [tab, setTab] = useState('Fee policies');
  const [student, setStudent] = useState('');
  const policies = useLoad(() => api.get('/api/fee-policies').then((r) => r.data), []);
  const students = useLoad(() => api.get('/api/users').then((r) => r.data.filter((user) => user.role === 'STUDENT')), []);
  const invoices = useLoad(() => student ? api.get('/api/fees/students/' + student + '/invoices').then((r) => r.data) : [], [student]);
  const sync = async () => {
    const result = await run(() => api.post('/api/registrations/invoices/sync', { studentId: Number(student), termId: term.termId }), 'Invoice synced.');
    if (result) invoices.reload();
  };
  return <Page title={t("Fees & invoices")} description={t("Set fees by study system and admission year, and review student invoices.")}>
    <Msg msg={msg} />
    <Tabs tabs={['Fee policies', 'Student invoices']} value={tab} onChange={setTab} />
    {tab === 'Fee policies' ? <Card title={t("Fee policies")}>
      <FormPanel title={t("Add or update a policy")}>
        <AutoForm submitLabel={t("Save fee policy")} disabled={busy} fields={[
          { name: 'studySystem', label: 'Study system', type: 'select', required: true, options: [{ value: 'MAINSTREAM', label: 'Mainstream' }, { value: 'CREDIT', label: 'Credit' }] },
          { name: 'admissionYear', label: 'Admission year', type: 'number', min: 2000, max: 2100, required: true },
          ...[['unitRate', 'Price per unit'], ['studyExpenses', 'Study expenses'], ['bookFee', 'Book fee']].map(([name, label]) =>
            ({ name, label, type: 'number', step: '0.01', min: 0, required: true })),
        ]} onSubmit={async (values) => {
          const result = await run(() => api.post('/api/fee-policies', values), 'Fee policy saved.');
          if (result) policies.reload();
          return Boolean(result);
        }} />
      </FormPanel>
      <LoadFeedback result={policies} />
      {policies.data && <Table rows={policies.data} empty={t("No fee policies yet.")} columns={[
        { label: 'Study system', render: (p) => titleCase(p.studySystem) }, { label: 'Admission year', key: 'admissionYear' },
        { label: 'Unit type', render: (p) => titleCase(p.unitType) }, { label: 'Price per unit', render: (p) => money(p.unitRate) },
        { label: 'Study expenses', render: (p) => money(p.studyExpenses) }, { label: 'Book fee', render: (p) => money(p.bookFee) },
      ]} />}
    </Card> : <Card title={t("Student invoices")}>
      <LoadFeedback result={students} />
      <div className="filter-bar">
        <div className="field-label"><label htmlFor="invoice-student">{t("Student")}</label><select id="invoice-student" value={student} onChange={(e) => setStudent(e.target.value)}>
          <option value="">{t("Select a student")}</option>
          {(students.data || []).map((entry) => <option key={entry.id} value={entry.id}>{[entry.name, entry.studentCode].filter(Boolean).join(' · ')}</option>)}
        </select></div>
        <TermPicker {...term} />
        <button disabled={!student || !term.termId || busy} onClick={sync}>{t("Sync term invoice")}</button>
      </div>
      {!student ? <EmptyState title={t("Choose a student to see their invoices.")} /> : <>
        <LoadFeedback result={invoices} />
        {invoices.data && <Invoices rows={invoices.data} terms={term.terms} empty={t("No invoices for this student.")} />}
      </>}
    </Card>}
  </Page>;
}
