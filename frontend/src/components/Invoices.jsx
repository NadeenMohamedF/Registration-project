import React from 'react';
import { useI18n } from '../i18n.jsx';
import { DetailsList, EmptyState, Status, Table } from './ui.jsx';

export default function Invoices({ rows, terms, empty = 'No invoices yet.' }) {
  const { t, titleCase, money } = useI18n();
  if (!rows?.length) return <EmptyState title={t(empty)} />;
  return <div className="stack">
    {rows.map((invoice) => <details className="invoice" key={invoice.id}>
      <summary>
        <span><strong>{terms.find((t) => t.id === invoice.termId)?.name || t('Term #{id}', { id: invoice.termId })}</strong>
          <small>{t('{type} billing', { type: titleCase(invoice.unitType) })}</small></span>
        <span><strong>{t('{amount} due', { amount: money(invoice.outstanding) })}</strong><Status value={invoice.status} /></span>
      </summary>
      <div className="invoice-details">
        <Table rows={invoice.lines.map((line) => ({ ...line, id: line.courseId }))} columns={[
          { label: 'Course', key: 'courseCode' }, { label: 'Units', key: 'units' },
          { label: 'Rate', render: (line) => money(line.unitRate) }, { label: 'Amount', render: (line) => money(line.amount) },
        ]} empty={t("No course charges on this invoice.")} />
        <DetailsList items={[
          ['Study expenses', money(invoice.studyExpenses)], ['Book fee', money(invoice.bookFee)],
          ['Total', money(invoice.total)], ['Paid', money(invoice.paid)], ['Outstanding', money(invoice.outstanding)],
        ]} />
      </div>
    </details>)}
  </div>;
}
