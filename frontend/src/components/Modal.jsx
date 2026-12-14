import React, { useId, useLayoutEffect, useRef } from 'react';
import { createPortal } from 'react-dom';
import { useI18n } from '../i18n.jsx';

export default function Modal({ title, description, children, onClose, busy = false, wide = false }) {
  const dialog = useRef(null);
  const heading = useRef(null);
  const titleId = useId();
  const descriptionId = useId();
  const { t } = useI18n();

  useLayoutEffect(() => {
    const element = dialog.current;
    const trigger = document.activeElement;
    element.showModal();
    heading.current.focus({ preventScroll: true });
    return () => {
      element.close();
      if (trigger?.isConnected && document.activeElement === document.body) trigger.focus({ preventScroll: true });
    };
  }, []);

  return createPortal(
    <dialog ref={dialog} className={wide ? 'action-dialog action-dialog-wide' : 'action-dialog'}
      aria-labelledby={titleId} aria-describedby={description ? descriptionId : undefined}
      onCancel={(event) => {
        event.preventDefault();
        if (!busy) onClose();
      }}>
      <div className="dialog-header">
        <div>
          <h2 ref={heading} id={titleId} tabIndex={-1}>{title}</h2>
          {description && <p id={descriptionId}>{description}</p>}
        </div>
        <button type="button" className="ghost dialog-close" aria-label={t('Close')} disabled={busy}
          onClick={onClose}>×</button>
      </div>
      <div className="dialog-body">{children}</div>
    </dialog>,
    document.body,
  );
}
