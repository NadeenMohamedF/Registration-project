const messages = [
  [/^Registration is not open for term (.+)$/, 'Registration is not open for term {term}', ['term']],
  [/^The registration window for level (\d+) is not open now$/, 'The registration window for level {level} is not open now.', ['level']],
  [/^Prerequisites not passed \(course ids\): (.+)$/, 'Prerequisites not passed (course ids): {courses}', ['courses']],
  [/^You have a previous unpaid balance of ([\d.]+); pay it first$/, 'Please pay the previous balance of {amount} first.', ['amount']],
  [/^Course limit per term is (\d+)$/, 'Course limit per term is {count}', ['count']],
  [/^Credit-hour limit per term is (\d+)$/, 'Credit-hour limit per term is {count}', ['count']],
  [/^Academic warning \(GPA below 2\.0\): you may register at most (\d+) courses$/, 'Academic warning: you may register at most {count} courses.', ['count']],
  [/^Time clash with (.+) \(([A-Z]+) ([\d:]+)-([\d:]+)\)$/, 'Time clash with {course} ({day} {start}–{end})', ['course', 'day', 'start', 'end']],
  [/^Major (\d+) does not exist$/, 'Major {id} does not exist', ['id']],
  [/^Request failed \((\d+)\)$/, 'Request failed ({status})', ['status']],
];

const requirements = [
  [/^Compulsory course not passed: (.+)$/, 'Compulsory course not passed: {course}', ['course']],
  [/^Cumulative GPA ([\d.]+) is below 2\.0$/, 'Cumulative GPA {gpa} is below 2.0', ['gpa']],
];

const paymentParts = [
  [/^invoice (\d+): ([\d.]+)$/, 'invoice {id}: {amount}', ['id', 'amount']],
  [/^credit: ([\d.]+)$/, 'credit: {amount}', ['amount']],
];

const auditParts = [
  [/^from section (\d+) to (\d+)$/, 'from section {from} to {to}', ['from', 'to']],
  [/^position (\d+)$/, 'position {number}', ['number']],
];

const fallbacks = {
  400: 'Please review the form and try again.',
  401: 'Authentication required',
  403: 'Access denied',
  404: 'The requested record could not be found.',
  409: 'The request conflicts with the current record or its rules.',
};

function translateText(value, t, patterns) {
  if (typeof value !== 'string') return t(value);
  const translated = t(value);
  if (translated !== value) return translated;

  for (const [pattern, key, fields] of patterns) {
    const match = pattern.exec(value);
    if (!match) continue;
    const params = Object.fromEntries(fields.map((field, index) => {
      const part = match[index + 1];
      return [field, field === 'category' || field === 'day'
        ? t(part.toLowerCase().replace(/\b\w/g, (letter) => letter.toUpperCase()))
        : part];
    }));
    return t(key, params);
  }
  return value;
}

export function localizeApiText(input, t, language) {
  if (!input || typeof input !== 'object' || !Object.hasOwn(input, 'serverMessage')) return translateText(input, t, messages);
  const { serverMessage, status } = input;
  if (language !== 'ar') return serverMessage;

  const translated = translateText(serverMessage, t, messages);
  if (translated !== serverMessage) return translated;
  if (status >= 500) return t('The service is temporarily unavailable. Please try again.');
  return t(fallbacks[status] || 'Request failed ({status})', { status });
}

export function localizeGraduationRequirement(value, t) {
  return translateText(value, t, requirements);
}

export function localizePaymentAllocation(value, t, language) {
  if (!value) return '—';
  if (language !== 'ar') return value;
  return value.split(';').map((part) => part.trim()).filter(Boolean)
    .map((part) => translateText(part, t, paymentParts)).join('؛ ');
}

export function localizeAuditDetail(value, t) {
  return value ? translateText(value, t, auditParts) : '—';
}
