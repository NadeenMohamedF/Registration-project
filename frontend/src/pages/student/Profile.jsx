import React from 'react';
import { useI18n } from '../../i18n.jsx';
import api from '../../api.js';
import { Page } from '../../App.jsx';
import { useAuth } from '../../auth.jsx';
import { AutoForm, Card, DetailsList, LoadFeedback, Msg, useAction, useLoad } from '../../components/ui.jsx';

export default function Profile() {
  const { t, titleCase } = useI18n();
  const { user } = useAuth();
  const info = useLoad(() => api.get('/api/users/' + user.userId + '/academic-info').then((r) => r.data), [user.userId]);
  const { msg, run } = useAction();
  const profile = useLoad(() => api.get('/api/users/me').then((r) => r.data), []);
  const student = profile.data;
  const majorId = student?.majorId;
  const major = useLoad(() => majorId ? api.get('/api/majors/' + majorId).then((r) => r.data) : null, [majorId]);
  return <Page title={t("My profile")} description={t("Review your student record and keep your contact information current.")}>
    <LoadFeedback result={profile} />
    <Msg msg={msg} />
    {student && <div className="split">
      <Card title={student.name} subtitle={<bdi>{student.email}</bdi>}>
        <DetailsList items={[
          ['Student code', student.studentCode], ['Study system', titleCase(student.studySystem)],
          ['Admission year', student.admissionYear], ['Major', majorId ? major.data?.name : t('Pending assignment')],
          ['Academic level', info.data?.level], ['Credits earned', info.data?.earnedHours],
        ]} />
        <LoadFeedback result={info} />
        {major.error && <LoadFeedback result={major} />}
      </Card>
      <Card title={t("Contact details")}>
        <AutoForm key={JSON.stringify([student.phone, student.address])} reset={false}
          initial={{ phone: student.phone || '', address: student.address || '' }}
          fields={[{ name: 'phone', label: 'Phone', type: 'tel', maxLength: 30, autoComplete: 'tel' },
            { name: 'address', label: 'Address', maxLength: 255, autoComplete: 'street-address' }]}
          onSubmit={async (values) => {
            const result = await run(() => api.put('/api/users/me', { phone: values.phone?.trim() || null, address: values.address?.trim() || null }), 'Contact details saved.');
            if (result) profile.reload();
            return Boolean(result);
          }} />
      </Card>
    </div>}
  </Page>;
}
