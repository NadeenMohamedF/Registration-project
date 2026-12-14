import React from 'react';
import { localizePaymentAllocation } from '../../locales/serverMessages.js';
import { useI18n } from '../../i18n.jsx';
import api from '../../api.js';
import { useAuth } from '../../auth.jsx';
import { Page } from '../../App.jsx';
import { useTerms } from '../../components/TermPicker.jsx';
import Invoices from '../../components/Invoices.jsx';
import { AutoForm, Card, LoadFeedback, Metric, Msg, Table, useAction, useLoad } from '../../components/ui.jsx';

export default function Fees() {
  const { t, money, dateStamp, language } = useI18n();
  const { user } = useAuth();
  const { terms } = useTerms();
  const { msg, run, busy } = useAction();
  const url = '/api/fees/students/' + user.userId;
  const invoices = useLoad(() => api.get(url + '/invoices').then((r) => r.data), [url]);
  const balance = useLoad(() => api.get(url + '/balance').then((r) => r.data), [url]);
  const payments = useLoad(() => api.get(url + '/payments').then((r) => r.data), [url]);
  const pay = async (values) => {
    const result = await run(() => api.post('/api/fees/payments', values), 'Payment recorded.');
    if (result) { invoices.reload(); balance.reload(); payments.reload(); }
    return Boolean(result);
  };
  return <Page title={t("Fees & payments")} description={t("Check what you owe, review invoice charges and see past payments.")}>
    <LoadFeedback result={balance} />
    <div className="grid">
      <Metric label={t("Outstanding balance")} value={money(balance.data?.totalOutstanding)} />
      <Metric label={t("Account credit")} value={money(balance.data?.credit)} />
    </div>
    <Msg msg={msg} />
    <div className="split">
      <Card title={t("Invoices")} subtitle={t("Expand an invoice to see course charges and fees.")}>
        <LoadFeedback result={invoices} />
        {invoices.data && <Invoices rows={invoices.data} terms={terms} />}
      </Card>
      <Card title={t("Make a payment")} subtitle={t("Simulated payments apply to the oldest unpaid invoice first.")}>
        <AutoForm fields={[{ name: 'amount', label: 'Payment amount', type: 'number', step: '0.01', min: '0.01', required: true }]}
          submitLabel={t("Record simulated payment")} onSubmit={pay} disabled={busy} />
      </Card>
    </div>
    <Card title={t("Payment history")}>
      <LoadFeedback result={payments} />
      {payments.data && <Table rows={payments.data} empty={t("No payments recorded.")} columns={[
        { label: 'Date', render: (r) => dateStamp(r.paidAt) },
        { label: 'Amount', render: (r) => money(r.amount) }, { label: 'Applied to', render: (entry) => localizePaymentAllocation(entry.allocation, t, language) },
      ]} />}
    </Card>
  </Page>;
}
