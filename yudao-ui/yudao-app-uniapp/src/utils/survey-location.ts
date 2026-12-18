/** Coordinates are always longitude, latitude. Never guess reversed or missing values. */
export interface SurveyPosition { lng: number; lat: number; label: string }
export function coordinate(value: unknown, limit: number): number | null {
  if (value === '' || value === null || value === undefined || typeof value === 'boolean') return null;
  if (typeof value !== 'number' && typeof value !== 'string') return null;
  if (typeof value === 'string' && !value.trim()) return null;
  const number = Number(value);
  return Number.isFinite(number) && Math.abs(number) <= limit ? number : null;
}
export function position(lng: unknown, lat: unknown, label = '记录位置'): SurveyPosition | null {
  const x = coordinate(lng, 180), y = coordinate(lat, 90);
  return x === null || y === null ? null : { lng: x, lat: y, label };
}
export function parseCoordinatePair(value: unknown, label: string): SurveyPosition | null {
  if (typeof value !== 'string') return null;
  const parts = value.trim().replace(/^[（(\[]|[）)\]]$/g, '').split(/[,，;；\s]+/);
  return parts.length === 2 ? position(parts[0], parts[1], label) : null;
}
export function surveyPositions(kind: string, record: any): SurveyPosition[] {
  if (!record) return [];
  let points: Array<SurveyPosition | null>;
  if (kind === 'mammal') points = [
    parseCoordinatePair(record.longitudeLatitudeStartingPointSpline, '样线起点'),
    parseCoordinatePair(record.longitudeLatitudeSampleLineStop, '样线终点')
  ];
  else if (kind === 'bird') {
    const direct = position(record.longitude, record.latitude);
    points = direct ? [direct] : [position(record.startLongitude, record.startLatitude, '调查起点'), position(record.endLongitude, record.endLatitude, '调查终点')];
  }
  else if (kind === 'fish') points = [position(record.gpsLon, record.gpsLat)];
  else if (kind === 'amphibian' || kind === 'reptile') points = [
    position(record.gpsStartLon, record.gpsStartLat, '调查起点'), position(record.gpsEndLon, record.gpsEndLat, '调查终点')
  ];
  else points = [position(record.longitude, record.latitude, kind === 'plant' ? '监测记录坐标' : '记录位置')];
  return points.filter((point): point is SurveyPosition => !!point);
}
export function applyAnimalPosition(record: any, kind: string, lng: unknown, lat: unknown, end = false): void {
  const point = position(lng, lat);
  if (!point) throw new Error('设备返回的位置无效，请重新定位或人工填写。');
  const x = point.lng.toFixed(6), y = point.lat.toFixed(6);
  if (kind === 'mammal') record[end ? 'longitudeLatitudeSampleLineStop' : 'longitudeLatitudeStartingPointSpline'] = `${x},${y}`;
  else if (kind === 'fish') { record.gpsLon = x; record.gpsLat = y; }
  else if (kind === 'amphibian' || kind === 'reptile') {
    record[end ? 'gpsEndLon' : 'gpsStartLon'] = x; record[end ? 'gpsEndLat' : 'gpsStartLat'] = y;
  } else { record.longitude = x; record.latitude = y; }
}
