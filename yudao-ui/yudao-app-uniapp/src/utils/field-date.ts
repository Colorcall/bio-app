/** Keep server calendar strings intact; render epoch values in the device's local time. */
export function formatFieldDate(value: unknown, dateOnly = false): string {
  if (value === null || value === undefined || value === '') return '';
  const raw = String(value);
  if (/^\d{10}$|^\d{13}$/.test(raw)) {
    const date = new Date(Number(raw) * (raw.length === 10 ? 1000 : 1));
    if (Number.isNaN(date.getTime())) return '';
    const pad = (part: number) => String(part).padStart(2, '0');
    const day = `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
    return dateOnly ? day : `${day} ${pad(date.getHours())}:${pad(date.getMinutes())}`;
  }
  return raw.replace('T', ' ').slice(0, dateOnly ? 10 : 16);
}

export function formatFieldTime(value: number) {
  const date = new Date(value);
  return [date.getHours(), date.getMinutes(), date.getSeconds()].map(n => String(n).padStart(2, '0')).join(':');
}
