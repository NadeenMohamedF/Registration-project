import React, { useState } from 'react';
import { useI18n } from '../i18n.jsx';
import Modal from './Modal.jsx';
import { Msg } from './ui.jsx';

export function useConfirmation({ msg, setMsg, busy }) {
  const { t } = useI18n();
  const [pending, setPending] = useState(null);

  const requestConfirmation = (options) => {
    setMsg(null);
    setPending(options);
  };
  const cancel = () => {
    setMsg(null);
    setPending(null);
  };
  const apply = async () => {
    if (await pending.onConfirm()) setPending(null);
  };

  const confirmation = pending && (
    <Modal title={pending.title} description={pending.description} onClose={cancel} busy={busy}>
      <Msg msg={msg} />
      <div className="row confirmation-actions">
        <button type="button" className="ghost" onClick={cancel} disabled={busy}>{t('Cancel')}</button>
        <button type="button" className={pending.danger ? 'danger' : undefined} onClick={apply} disabled={busy}>
          {busy ? t('Saving…') : pending.title}
        </button>
      </div>
    </Modal>
  );

  return { requestConfirmation, confirmation };
}
