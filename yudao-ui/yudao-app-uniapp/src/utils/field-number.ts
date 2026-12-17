// Validate complete entries before creating a review request. Incomplete
// keyboard input is still allowed in an editable draft.
export function fieldNumber(value: unknown, key: string, label: string): number {
  const text = typeof value === 'string' || typeof value === 'number' ? String(value).trim() : '';
  if ((key === 'monitorYear' || key === 'firstFoundYear') && !/^[1-9]\d{3}$/.test(text)) {
    throw new Error(`${label}请填写四位年份`);
  }
  const n = Number(text);
  if (!/^[+-]?(?:\d+\.?\d*|\.\d+)(?:e[+-]?\d+)?$/i.test(text) || !Number.isFinite(n)) {
    throw new Error(`${label}必须填写有效数字`);
  }
  if ((key === 'count' || key.endsWith('Count')) && !Number.isSafeInteger(n)) {
    throw new Error(`${label}请填写整数`);
  }
  return n;
}

export function optionalNumber(value: unknown, key: string, label: string) {
  if (value == null || value === '') return undefined;
  return fieldNumber(value, key, label);
}

export function validateNumbers(
  fields: ReadonlyArray<{ type: string; key: string; label: string }>,
  values: Record<string, unknown>,
  prefix = ''
) {
  for (const field of fields) {
    if (field.type === 'number') optionalNumber(values[field.key], field.key, prefix + field.label);
  }
}
