import React, { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { useI18n } from '../../i18n.jsx';
import api from '../../api.js';
import { Page } from '../../App.jsx';
import { Badge, Card, EmptyState, FilterInput, LoadFeedback, Metric, Msg, Status, Table, useAction, useLoad } from '../../components/ui.jsx';
import { useConfirmation } from '../../components/useConfirmation.jsx';

export default function RoundAllocation() {
  const { t } = useI18n();
  const roundId = Number(useParams().roundId);
  const path = Number.isSafeInteger(roundId) && roundId > 0 ? '/api/branching-rounds/' + roundId : null;
  const round = useLoad(() => path ? api.get(path).then((r) => r.data) : null, [path]);
  const selected = round.data;
  const status = selected?.status;
  const preview = useLoad(() => status && status !== 'OPEN' ? api.get(path + '/preview').then((r) => r.data) : null, [path, status]);
  const [search, setSearch] = useState('');
  const [unassigned, setUnassigned] = useState(false);
  const actions = useAction();
  const { msg, run, busy } = actions;
  const { requestConfirmation, confirmation } = useConfirmation(actions);
  const title = t(status === 'PUBLISHED' ? 'Published allocations' : 'Allocation preview');
  const rows = preview.data?.rows.filter((row) => (!unassigned || !row.majorId) &&
    (row.studentName + ' ' + row.studentId).toLowerCase().includes(search.trim().toLowerCase()));

  const changeRound = (action, success, title, description) => requestConfirmation({
    title,
    description,
    onConfirm: () => run(async () => {
      const result = await api.post(path + '/' + action);
      await round.reload();
      return result;
    }, success),
  });
  const assign = (studentId, majorId) => run(async () => {
    const result = await api.put(path + '/allocations/' + studentId, { majorId });
    await preview.reload();
    return result;
  }, 'Manual assignment saved.');

  return <Page title={selected?.name || title} description={selected && title}
    actions={<>
      <Link className="btn ghost" to="/admin/branching">{t('Back to major selection rounds')}</Link>
      {status === 'OPEN' && <button type="button" disabled={busy}
        onClick={() => changeRound('close', 'Round closed.', t('Close round'),
          t('Close {name}? Students will no longer be able to submit preferences.', { name: selected.name }))}>{t('Close round')}</button>}
      {status === 'CLOSED' && preview.data && <button type="button" disabled={busy}
        onClick={() => changeRound('publish', 'Major assignments published.', t('Publish assignments'),
          t('Publish assignments for {name}? The allocated majors will be recorded on student profiles.', { name: selected.name }))}>{t('Publish assignments')}</button>}
    </>}>
    {confirmation}
    {!confirmation && <Msg msg={msg} />}
    <LoadFeedback result={round} />
    {!path && <Card><EmptyState title={t('Major selection round not found.')} /></Card>}
    {selected && <Card title={title} actions={<Status value={status} />}>
      {status === 'OPEN' ? <EmptyState title={t('Close the round to review its allocations.')} /> : <LoadFeedback result={preview} />}
      {preview.data && <>
        <div className="grid">
          <Metric label={t('Allocation rows')} value={preview.data.rows.length} />
          <Metric label={t('Unassigned students')} value={preview.data.unassigned} />
        </div>
        <div className="filter-bar">
          <FilterInput label={t('Find a student')} placeholder={t('Name or student ID')} value={search} onChange={setSearch} />
          <label className="checkbox"><input type="checkbox" checked={unassigned} onChange={(e) => setUnassigned(e.target.checked)} /> {t('Unassigned only')}</label>
        </div>
        <Table rows={rows} empty={t('No allocations match these filters.')} columns={[
          { label: 'Student', render: (row) => <><strong>{row.studentName}</strong><div className="muted">#{row.studentId}</div></> },
          { label: 'GPA', render: (row) => Number(row.gpa).toFixed(2) }, { label: 'Credits earned', key: 'earnedHours' },
          { label: 'Major', render: (row) => selected.majors.find((major) => major.majorId === row.majorId)?.majorName || '—' },
          { label: 'Status', render: (row) => <div className="row"><Status value={row.status} />{row.manual && <Badge>{t('Manual')}</Badge>}</div> },
          { label: 'Action', render: (row) => {
            const available = selected.majors.filter((major) => row.gpa >= major.minGpa);
            if (row.majorId || status !== 'CLOSED' || !available.length) return '—';
            return <select value="" disabled={busy} aria-label={t('Assign a major to {name}', { name: row.studentName })}
              onChange={(event) => { if (event.target.value) assign(row.studentId, Number(event.target.value)); }}>
              <option value="">{t('Assign major')}</option>
              {available.map((major) => <option key={major.majorId} value={major.majorId}>{major.majorName}</option>)}
            </select>;
          } },
        ]} />
      </>}
    </Card>}
  </Page>;
}
