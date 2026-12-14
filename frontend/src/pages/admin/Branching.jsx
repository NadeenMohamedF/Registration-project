import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { useI18n } from '../../i18n.jsx';
import api from '../../api.js';
import { Page } from '../../App.jsx';
import { Card, FormPanel, LoadFeedback, Msg, Status, Table, useAction, useLoad } from '../../components/ui.jsx';
import { useConfirmation } from '../../components/useConfirmation.jsx';

export default function Branching() {
  const { t, dateTime } = useI18n();
  const actions = useAction();
  const { msg, run, busy } = actions;
  const { requestConfirmation, confirmation } = useConfirmation(actions);
  const rounds = useLoad(() => api.get('/api/branching-rounds').then((r) => r.data), []);
  const majors = useLoad(() => api.get('/api/majors').then((r) => r.data.filter((major) => major.studySystem === 'MAINSTREAM')), []);
  const [name, setName] = useState('');
  const [settings, setSettings] = useState({});
  const picked = (majors.data || []).filter((major) => settings[major.id]?.enabled);
  const update = (id, key, value) => setSettings((previous) => ({ ...previous, [id]: { ...previous[id], [key]: value } }));
  const create = async (event) => {
    event.preventDefault();
    if (!name.trim() || !picked.length) return;
    const payload = { name: name.trim(), majors: picked.map(({ id }) => ({
      majorId: id, minGpa: Number(settings[id].minGpa || 0), capacity: settings[id].capacity ? Number(settings[id].capacity) : null,
    })) };
    const result = await run(() => api.post('/api/branching-rounds', payload), 'Major selection round opened.');
    if (result) { setName(''); setSettings({}); rounds.reload(); }
  };
  const closeRound = (round) => requestConfirmation({
    title: t('Close round'),
    description: t('Close {name}? Students will no longer be able to submit preferences.', { name: round.name }),
    onConfirm: async () => {
      const result = await run(() => api.post('/api/branching-rounds/' + round.id + '/close'), 'Round closed.');
      if (result) rounds.reload();
      return result;
    },
  });

  return <Page title={t("Major selection rounds")} description={t("Set GPA requirements and seats, review allocations and publish major assignments.")}>
    {confirmation}
    {!confirmation && <Msg msg={msg} />}
    <Card title={t("Selection rounds")}>
      <FormPanel title={t("Open a major selection round")}>
        <LoadFeedback result={majors} />
        <form className="stack" onSubmit={create}>
          <label className="field-label">{t("Round name")}<input value={name} onChange={(e) => setName(e.target.value)} required /></label>
          <div className="stack">{majors.data?.map((major) => <fieldset key={major.id} className="score-row">
            <legend>{major.code} · {major.name}</legend>
            <label className="checkbox"><input type="checkbox" checked={Boolean(settings[major.id]?.enabled)}
              onChange={(e) => update(major.id, 'enabled', e.target.checked)} /> {t("Include in round")}</label>
            {settings[major.id]?.enabled && <>
              <label className="field-label">{t("Minimum GPA")}<input type="number" min="0" max="4" step=".01"
                value={settings[major.id]?.minGpa ?? ''} onChange={(e) => update(major.id, 'minGpa', e.target.value)} placeholder="0.00" /></label>
              <label className="field-label">{t("Seat limit")}<input type="number" min="1" value={settings[major.id]?.capacity ?? ''}
                onChange={(e) => update(major.id, 'capacity', e.target.value)} placeholder={t("Unlimited")} /></label>
            </>}
          </fieldset>)}</div>
          <div><button type="submit" disabled={busy || !name.trim() || !picked.length}>{t("Open round")}</button></div>
        </form>
      </FormPanel>
      <LoadFeedback result={rounds} />
      {rounds.data && <Table rows={[...rounds.data].sort((a, b) => b.id - a.id)} empty={t("No major selection rounds yet.")} columns={[
        { label: 'Round', render: (row) => <><strong>{row.name}</strong><div className="muted">{dateTime(row.createdAt)}</div></> },
        { label: 'Status', render: (row) => <Status value={row.status} /> },
        { label: 'Major options', render: (row) => row.majors.map((major) => <div key={major.majorId}>{major.majorName}
          <span className="muted"> · {t('GPA {gpa}', { gpa: major.minGpa })} · {major.capacity == null ? t('Unlimited') : t('{count} seats', { count: major.capacity })}</span></div>) },
        { label: 'Actions', render: (row) => <div className="row">
          <Link className="btn ghost small" to={'/admin/branching/' + row.id + '/allocation'}>
            {row.status === 'PUBLISHED' ? t('View results') : t('Review allocation')}
          </Link>
          {row.status === 'OPEN' && <button className="ghost small" disabled={busy} onClick={() => closeRound(row)}>{t('Close round')}</button>}
        </div> },
      ]} />}
    </Card>
  </Page>;
}
