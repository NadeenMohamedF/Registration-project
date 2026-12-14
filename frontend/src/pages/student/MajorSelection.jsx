import React, { useState } from 'react';
import { useI18n } from '../../i18n.jsx';
import api from '../../api.js';
import { useAuth } from '../../auth.jsx';
import { Page } from '../../App.jsx';
import { Badge, Card, DetailsList, EmptyState, LoadFeedback, Msg, Status, useAction, useLoad } from '../../components/ui.jsx';

export default function MajorSelection() {
  const { t } = useI18n();
  const { user } = useAuth();
  const info = useLoad(() => api.get('/api/users/' + user.userId + '/academic-info').then((r) => r.data), [user.userId]);
  const systems = useLoad(() => api.get('/api/study-systems').then((r) => r.data), []);
  const student = info.data;
  const mainstream = student?.studySystem === 'MAINSTREAM';
  const majorId = student?.majorId;
  const major = useLoad(() => majorId ? api.get('/api/majors/' + majorId).then((r) => r.data) : null, [majorId]);
  const rounds = useLoad(() => mainstream ? api.get('/api/branching-rounds').then((r) => r.data) : [], [mainstream]);
  const open = rounds.data?.find((round) => round.status === 'OPEN');
  const recent = [...(rounds.data || [])].sort((a, b) => b.id - a.id)[0];
  const level = systems.data?.find((system) => system.code === 'MAINSTREAM')?.specializationLevel;
  const canRank = Boolean(open && mainstream && !majorId && level != null && student.level >= level);
  return <Page title={t("Major selection")} description={t("Review your eligibility, rank your preferences and check your assignment.")}>
    <LoadFeedback result={info} />
    {student && <Card title={t("Your academic record")} actions={majorId && <Badge tone="ok">{t("Major assigned")}</Badge>}>
      <DetailsList items={[
        ['Study system', t(mainstream ? 'Mainstream' : 'Credit')], ['Academic level', student.level],
        ['Cumulative GPA', student.gpa?.toFixed(2)], ['Current major', majorId ? major.data?.name || t('Major #{id}', { id: majorId }) : t('Awaiting assignment')],
      ]} />
      {major.error && <LoadFeedback result={major} />}
    </Card>}
    {student && !mainstream && <Card><EmptyState title={t("Credit students select their major at admission.")} /></Card>}
    {mainstream && !majorId && <LoadFeedback result={systems} />}
    {mainstream && <LoadFeedback result={rounds} />}
    {mainstream && !majorId && level != null && student.level < level && <Msg msg={{ type: 'info', text: t('Major selection begins at level {level}.', { level }) }} />}
    {mainstream && rounds.data && recent && !canRank && <Card title={recent.name} actions={<Status value={recent.status} />}>
      {recent.status === 'PUBLISHED' ? <PublishedResult roundId={recent.id} /> :
        <p>{recent.status === 'CLOSED' ? t("The round has closed. Results will appear after publication.")
          : majorId ? t("Your major is already assigned.") : t("Students can submit preferences once they meet the specialization requirement.")}</p>}
    </Card>}
    {mainstream && rounds.data?.length === 0 && <Card><EmptyState title={t("No major selection rounds have been announced.")} /></Card>}
    {canRank && <RankPreferences key={open.id} round={open} gpa={student.gpa} />}
  </Page>;
}

function PublishedResult({ roundId }) {
  const { t } = useI18n();
  const result = useLoad(() => api.get('/api/branching-rounds/' + roundId + '/result/me').then((r) => r.data)
    .catch((e) => { if (e.response?.status === 404) return { absent: true }; throw e; }), [roundId]);
  return <>
    <LoadFeedback result={result} />
    {result.data?.majorName && <Msg msg={{ type: 'success', text: t('Assigned major · {major}', { major: result.data.majorName }) }} />}
    {result.data?.absent && <p>{t("No assignment was recorded for you in this round.")}</p>}
  </>;
}

function RankPreferences({ round, gpa }) {
  const { t } = useI18n();
  const saved = useLoad(() => api.get('/api/branching-rounds/' + round.id + '/preferences/me').then((r) => r.data.majorIds)
    .catch((error) => { if (error.response?.status === 404) return []; throw error; }), [round.id]);
  const [draft, setDraft] = useState(null);
  const { msg, run, busy } = useAction();
  const ranking = draft ?? saved.data ?? [];
  const move = (index, offset) => {
    const next = [...ranking];
    [next[index], next[index + offset]] = [next[index + offset], next[index]];
    setDraft(next);
  };
  return <div className="split">
    <Card title={round.name} subtitle={t("Add the majors you would accept to your ranked list.")} actions={<Status value={round.status} />}>
      <LoadFeedback result={saved} />
      <ul className="ranking">{round.majors.map((major) => {
        const chosen = ranking.includes(major.majorId);
        const eligible = gpa >= major.minGpa;
        return <li key={major.majorId}>
          <div><strong>{major.majorName}</strong><div className="muted">{t('Minimum GPA {gpa}', { gpa: major.minGpa })} · {major.capacity == null ? t('No seat limit') : t('{count} seats', { count: major.capacity })}</div></div>
          <button className="ghost small" disabled={!saved.data || !eligible || chosen || busy}
            onClick={() => setDraft([...ranking, major.majorId])}>{chosen ? t("Added") : eligible ? t("Add") : t("GPA below minimum")}</button>
        </li>;
      })}</ul>
    </Card>
    <Card title={t("My ranked choices")} subtitle={t("Place your first choice at the top.")}>
      <Msg msg={msg} />
      {ranking.length === 0 && saved.data && <EmptyState title={t("Your list is empty.")} />}
      <ol className="ranking">{ranking.map((id, index) => {
        const label = round.majors.find((major) => major.majorId === id)?.majorName || t('Major #{id}', { id });
        return <li key={id}>
          <div className="row"><Badge>{index + 1}</Badge><strong>{label}</strong></div>
          <div className="row">
            <button className="ghost small" aria-label={t('Move {name} up', { name: label })} disabled={index === 0 || busy} onClick={() => move(index, -1)}>↑</button>
            <button className="ghost small" aria-label={t('Move {name} down', { name: label })} disabled={index === ranking.length - 1 || busy} onClick={() => move(index, 1)}>↓</button>
            <button className="danger small" aria-label={t('Remove {name}', { name: label })} disabled={busy} onClick={() => setDraft(ranking.filter((entry) => entry !== id))}>{t("Remove")}</button>
          </div>
        </li>;
      })}</ol>
      <button disabled={!draft || !ranking.length || busy} onClick={async () => {
        const result = await run(() => api.put('/api/branching-rounds/' + round.id + '/preferences', { majorIds: ranking }), 'Preferences saved.');
        if (result) { await saved.reload(); setDraft(null); }
      }}>{t("Save preferences")}</button>
    </Card>
  </div>;
}
