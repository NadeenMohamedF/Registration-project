import React, { useState } from 'react';
import { useI18n, message } from '../../i18n.jsx';
import api from '../../api.js';
import { Page } from '../../App.jsx';
import { Card, EmptyState, LoadFeedback, Metric, Msg, Table, Tabs, useAction, useLoad } from '../../components/ui.jsx';
import { useConfirmation } from '../../components/useConfirmation.jsx';
import { TermPicker, useTerms } from '../../components/TermPicker.jsx';

const studentLabel = (student) => [student.name, student.studentCode].filter(Boolean).join(' · ');

export default function Grades() {
  const { t } = useI18n();
  const actions = useAction();
  const { msg, run, busy } = actions;
  const { requestConfirmation, confirmation } = useConfirmation(actions);
  const term = useTerms();
  const { termId } = term;
  const [tab, setTab] = useState('Enter grades');
  const [studentId, setStudentId] = useState('');
  const [typed, setTyped] = useState({});

  const students = useLoad(() => api.get('/api/users').then((r) => r.data.filter((user) => user.role === 'STUDENT')), []);
  const sections = useLoad(() => termId ? api.get('/api/sections', { params: { termId } }).then((r) => r.data) : [], [termId]);
  // Every course a student is enrolled in this term: these are the only grades the admin can enter.
  const enrollments = useLoad(() => termId ? api.get('/api/enrollments', { params: { termId, status: 'ENROLLED' } }).then((r) => r.data) : [], [termId]);
  const transcript = useLoad(() => studentId ? api.get('/api/students/' + studentId + '/transcript').then((r) => r.data) : null, [studentId, termId]);

  const enrolledIds = new Set((enrollments.data || []).map((enrollment) => enrollment.studentId));
  const studentOptions = (students.data || []).filter((student) => enrolledIds.has(student.id));
  const studentCourses = (enrollments.data || []).filter((enrollment) => String(enrollment.studentId) === String(studentId));
  const courseOf = (courseId) => (sections.data || []).find((section) => section.courseId === courseId);

  const termEntry = transcript.data?.terms.find((entry) => entry.termId === termId);
  const published = Boolean(termEntry?.published);
  const savedScore = (courseId) => termEntry?.grades.find((grade) => grade.courseId === courseId)?.score;
  const scoreOf = (courseId) => typed[courseId] ?? savedScore(courseId) ?? '';
  const allFilled = studentCourses.length > 0 && studentCourses.every((enrollment) => scoreOf(enrollment.courseId) !== '');

  const chooseStudent = (id) => { setStudentId(id); setTyped({}); };
  const save = async (event) => {
    event.preventDefault();
    if (!termId || !allFilled) return;
    const entries = studentCourses.map((enrollment) => ({
      studentId: enrollment.studentId, courseId: enrollment.courseId, score: Math.round(Number(scoreOf(enrollment.courseId))),
    }));
    const response = await run(() => api.post('/api/grades/bulk', { termId, entries }), message('{count} grade entries saved.', { count: entries.length }));
    if (response) { setTyped({}); transcript.reload(); }
  };
  const publish = () => requestConfirmation({
    title: t('Publish term grades'),
    description: t('Publish grades for {term}? Results will become visible to students.', { term: term.term?.name }),
    onConfirm: () => run(() => api.post('/api/grade-publications/' + termId),
        message('Grades published for {term}.', { term: term.term?.name })),
  });

  return <Page title={t("Grade management")} description={t("Enter each student's course scores for the term, then publish the results.")}
               actions={<TermPicker {...term} setTermId={(id) => { term.setTermId(id); chooseStudent(''); }} />}>
    {confirmation}
    {!confirmation && <Msg msg={msg} />}
    <Tabs tabs={['Enter grades', 'Publish results']} value={tab} onChange={setTab} />
    {tab === 'Enter grades' && <Card title={t("Enter grades")} subtitle={t("Choose a student, then enter a score for each course the student is enrolled in this term.")}>
      <LoadFeedback result={students} /><LoadFeedback result={sections} /><LoadFeedback result={enrollments} />
      {enrollments.data && !studentOptions.length && <EmptyState title={t("No student is enrolled in this term yet.")}>
        {t("Students must register for courses before grades can be entered.")}</EmptyState>}
      {studentOptions.length > 0 && <div className="filter-bar">
        <div className="field-label"><label htmlFor="grade-student">{t("Student")}</label>
          <select id="grade-student" value={studentId} onChange={(e) => chooseStudent(e.target.value)}>
            <option value="">{t("Select a student")}</option>
            {studentOptions.map((student) => <option key={student.id} value={student.id}>{studentLabel(student)}</option>)}
          </select></div>
      </div>}
      {studentId && <LoadFeedback result={transcript} />}
      {studentId && <form onSubmit={save} className="stack">
        {published && <Msg msg={{ type: 'success', text: t('This term is published. Its grades are final and can no longer be changed.') }} />}
        <Table rows={studentCourses} empty={t("This student has no enrolled courses in this term.")} columns={[
          { label: 'Course', render: (enrollment) => { const course = courseOf(enrollment.courseId);
              return course ? course.courseCode + ' · ' + course.courseName : enrollment.courseId; } },
          { label: 'Credits', key: 'credits' },
          { label: 'Score', render: (enrollment) => <input type="number" min="0" max="100" step="1" aria-label={t("Score (0–100)")}
                                                           value={scoreOf(enrollment.courseId)} disabled={published || busy}
                                                           onChange={(e) => setTyped({ ...typed, [enrollment.courseId]: e.target.value })} required /> },
        ]} />
        {termEntry && <div className="grid">
          <Metric label={t("Term GPA")} value={termEntry.termGpa.toFixed(2)} />
          <Metric label={t("Credits earned")} value={termEntry.termHours} />
          {published && <Metric label={t("Cumulative GPA")} value={transcript.data.cumulativeGpa.toFixed(2)} />}
        </div>}
        {!published && studentCourses.length > 0 && <div className="row">
          <button type="submit" disabled={busy || !termId || !allFilled}>{t("Save grades")}</button>
        </div>}
      </form>}
    </Card>}
    {tab === 'Publish results' && <Card title={term.term?.name || t("Publish results")}
                                        subtitle={t("Publishing makes scores visible and updates GPA, academic level and warning status.")}>
      <LoadFeedback result={enrollments} />
      {enrollments.data && <p>{t('{students} students and {courses} course enrollments in this term. Every enrollment needs a grade before the term can be published.',
          { students: enrolledIds.size, courses: enrollments.data.length })}</p>}
      <button onClick={publish} disabled={busy || !termId}>{t("Publish term grades")}</button>
    </Card>}
  </Page>;
}
