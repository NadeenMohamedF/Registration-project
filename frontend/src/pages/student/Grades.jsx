import React, { useState } from 'react';
import { localizeGraduationRequirement } from '../../locales/serverMessages.js';
import { useI18n } from '../../i18n.jsx';
import api from '../../api.js';
import { useAuth } from '../../auth.jsx';
import { Page } from '../../App.jsx';
import { useTerms } from '../../components/TermPicker.jsx';
import { Badge, Card, EmptyState, FilterInput, LoadFeedback, Metric, Msg, Status, Table, Tabs, useLoad } from '../../components/ui.jsx';

export default function Grades() {
  const { t, titleCase } = useI18n();
  const { user } = useAuth();
  const { terms } = useTerms();
  const [search, setSearch] = useState('');
  const [tab, setTab] = useState('Transcript');
  const transcript = useLoad(() => api.get(`/api/students/${user.userId}/transcript`).then((r) => r.data), [user.userId]);
  const p = useLoad(() => api.get(`/api/students/${user.userId}/degree-progress`).then((r) => r.data), [user.userId]);
  const g = useLoad(() => api.get(`/api/students/${user.userId}/graduation-check`).then((r) => r.data), [user.userId]);
  const Bar = ({ value, max }) => <div className="bar" role="progressbar" aria-label={t("Credits earned")} aria-valuemin={0} aria-valuemax={max || 1} aria-valuenow={Math.min(max || 1, value)}><div style={{ width: `${max ? Math.min(100, (value * 100) / max) : 0}%` }} /></div>;

  return (
    <Page title={t("Grades & progress")} description={t("Review published results, degree requirements and graduation readiness.")}>
      <Tabs tabs={['Transcript', 'Degree progress', 'Graduation check']} value={tab} onChange={setTab} />
      {tab === 'Transcript' && (
        <>
          <LoadFeedback result={transcript} />
          <div className="grid">
            <Metric label={t("Cumulative GPA")} value={transcript.data?.cumulativeGpa?.toFixed(2)} />
            <Metric label={t("Earned hours")} value={transcript.data?.earnedHours} />
          </div>
          {transcript.data?.terms.length === 0 && <Card><EmptyState title={t("No published grades yet.")} /></Card>}
          {(transcript.data?.terms || []).map((term) => (
            <Card key={term.termId} title={terms.find((entry) => entry.id === term.termId)?.name || t('Term #{id}', { id: term.termId })}
              subtitle={t('Term GPA {gpa} · {hours} credits earned', { gpa: term.termGpa.toFixed(2), hours: term.termHours })}>
              <Table rows={term.grades} columns={[
                { label: 'Course', render: (r) => r.courseCode || r.courseId },
                { label: 'Credits', key: 'credits' },
                { label: 'Score', key: 'score' },
                { label: 'Letter', render: (r) => <Badge>{r.letter}</Badge> },
                { label: 'Points', key: 'points' },
                { label: 'Attempt', render: (r) => <>{r.attemptNo} {r.repeated && <Badge tone="gray">{t("repeated")}</Badge>}</> },
                { label: 'Result', render: (r) => <Badge tone={r.passed ? 'ok' : 'bad'}>{r.passed ? t("Passed") : t("Failed")}</Badge> },
              ]} />
            </Card>
          ))}
        </>
      )}
      {tab === 'Degree progress' && <LoadFeedback result={p} />}
      {tab === 'Degree progress' && p.data && (
        <>
          <div className="grid" style={{ marginBottom: 16 }}>
            <Metric label={t("Progress")} value={`${p.data.percent}%`} />
            <Metric label={t("Earned hours")} value={p.data.earnedHours} />
            <Metric label={t("Required (compulsory) hours")} value={p.data.requiredHours} />
          </div>
          <Card title={t("By level")}>
            {p.data.levels.map((l) => (
              <div key={l.level} style={{ marginBottom: 10 }}>
                <div className="row" style={{ justifyContent: 'space-between' }}><b>{t('Level {level}', { level: l.level })}</b><span className="muted">{t('{earned} / {required} hours', { earned: l.earnedCredits, required: l.requiredCredits })}</span></div>
                <Bar value={l.earnedCredits} max={l.requiredCredits} />
              </div>
            ))}
          </Card>
          <Card title={t("By category")}>
            <Table rows={p.data.categories.map((c) => ({ ...c, id: c.category }))} columns={[
              { label: 'Category', render: (r) => titleCase(r.category) }, { label: 'Earned', key: 'earnedCredits' },
              { label: 'Compulsory required', key: 'requiredCredits' },
            ]} />
          </Card>
          <Card title={t("All curriculum courses")}>
            <FilterInput label={t("Search curriculum")} placeholder={t("Course code or name")} value={search} onChange={setSearch} />
            <Table rows={p.data.items.filter((entry) => (entry.courseCode + ' ' + entry.courseName).toLowerCase().includes(search.trim().toLowerCase()))}
              empty={t("No matching curriculum courses.")} columns={[
              { label: 'Level', key: 'level' }, { label: 'Course', render: (r) => `${r.courseCode} ${r.courseName}` },
              { label: 'Category', render: (r) => titleCase(r.category) }, { label: 'Type', render: (r) => t(r.compulsory ? 'Compulsory' : 'Elective') },
              { label: 'Credits', key: 'credits' }, { label: 'Status', render: (r) => <Status value={r.status} /> },
            ]} />
          </Card>
        </>
      )}
      {tab === 'Graduation check' && <LoadFeedback result={g} />}
      {tab === 'Graduation check' && g.data && (
        <Card title={t("Graduation readiness")}>
          {g.data.eligible ? <Msg msg={{ type: 'success', text: 'You meet all graduation requirements.' }} /> : (
            <>
              <Msg msg={{ type: 'warn', text: t('Requirements remaining · Current GPA {gpa}', { gpa: Number(g.data.gpa).toFixed(2) }) }} />
              <ul className="requirements">{g.data.missing.map((m, i) => <li key={i}>{localizeGraduationRequirement(m, t)}</li>)}</ul>
            </>
          )}
        </Card>
      )}
    </Page>
  );
}
