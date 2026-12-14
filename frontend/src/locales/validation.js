function fieldMessage(field, t) {
  const validity = field.validity;
  if (validity.valueMissing) return t(field.tagName === 'SELECT' ? 'Select an option' : 'This field is required.');
  if (validity.typeMismatch && field.type === 'email') return t('Enter a valid email address.');
  if (validity.tooShort) return t('Enter at least {count} characters.', { count: field.minLength });
  if (validity.tooLong) return t('Enter no more than {count} characters.', { count: field.maxLength });
  if (validity.rangeUnderflow) return t('Enter a value of {minimum} or higher.', { minimum: field.min });
  if (validity.rangeOverflow) return t('Enter a value of {maximum} or lower.', { maximum: field.max });
  if (validity.badInput || validity.patternMismatch || validity.stepMismatch || validity.typeMismatch) {
    return t('Enter a value in the requested format.');
  }
  return '';
}

export function attachArabicValidation(language, t) {
  if (language !== 'ar') return undefined;
  const fields = new Set();

  const invalid = ({ target }) => {
    if (typeof target.setCustomValidity !== 'function' || !target.validity) return;
    const feedback = fieldMessage(target, t);
    if (!feedback) return;
    target.setCustomValidity(feedback);
    fields.add(target);
  };
  const clear = ({ target }) => {
    if (fields.delete(target)) target.setCustomValidity('');
  };
  document.addEventListener('invalid', invalid, true);
  document.addEventListener('input', clear, true);
  document.addEventListener('change', clear, true);
  return () => {
    document.removeEventListener('invalid', invalid, true);
    document.removeEventListener('input', clear, true);
    document.removeEventListener('change', clear, true);
    for (const field of fields) field.setCustomValidity('');
  };
}
