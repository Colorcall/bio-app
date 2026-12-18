import { onBeforeUnmount, ref } from 'vue';
import { onHide, onShow } from '@dcloudio/uni-app';
import { androidLocationBridge, needsLocationPermission, requestLocationPermission, watchAndroidLocation } from './android-location';
import { formatFieldDate } from './field-date';
import { position, surveyPositions } from './survey-location';

export interface FieldFix {
  longitude: number;
  latitude: number;
  altitude?: number;
  accuracy?: number;
  timestamp?: number;
  source?: string;
  confirmed?: boolean;
  clockUncertain?: boolean;
}

export function validFieldFix(value: any, start: number, now = Date.now()): FieldFix {
  const point = position(value.longitude, value.latitude);
  if (!point) throw new Error('定位坐标无效，已保留原值');
  const raw = value.timestamp;
  const stamp = raw == null ? undefined : Number(raw);
  if (stamp !== undefined && (!Number.isFinite(stamp) || stamp < start || stamp > now || now - stamp > 15000)) {
    throw new Error('未取得本次的新位置，已保留原值');
  }
  if (value.accuracy != null && (!Number.isFinite(value.accuracy) || value.accuracy <= 0)) {
    throw new Error('定位精度无效，已保留原值');
  }
  return {
    longitude: point.lng,
    latitude: point.lat,
    timestamp: stamp,
    source: value.source,
    clockUncertain: value.clockUncertain === true,
    accuracy: value.accuracy,
    altitude: Number.isFinite(value.altitude) ? value.altitude : undefined
  };
}

export type FixSlot = 'supplement' | 'point' | 'start' | 'end';
export type FieldFixes = Partial<Record<FixSlot, FieldFix>>;

function accuracyText(fix: FieldFix) {
  return fix.accuracy ? '约 ' + Math.ceil(fix.accuracy) + ' 米' : '精度未知';
}
function measurementText(fix: FieldFix) {
  if (!fix.timestamp) return '时间未知，可能为历史位置';
  return (fix.clockUncertain ? '设备计时异常，记录时间 ' : '') + formatFieldDate(fix.timestamp) + ':' + String(new Date(fix.timestamp).getSeconds()).padStart(2, '0');
}
export function formatFix(fix: FieldFix) {
  return [fix.source || '设备定位', measurementText(fix), accuracyText(fix),
    fix.confirmed ? '人工核对' : ''].filter(Boolean).join(' · ');
}
type Prior = { latitude?: unknown; longitude?: unknown; lat?: unknown; lng?: unknown } | null;
function asPoint(prior?: Prior) {
  return prior ? position(prior.longitude ?? prior.lng, prior.latitude ?? prior.lat) : null;
}
export function positionNote(prior?: Prior, fix?: FieldFix) {
  const point = asPoint(prior);
  if (!point) return '';
  if (!fix || point.lng.toFixed(6) !== fix.longitude.toFixed(6) ||
    point.lat.toFixed(6) !== fix.latitude.toFixed(6)) return '已有坐标 · 无匹配的采样信息，请核对';
  return formatFix(fix);
}
export function reviewPosition<T extends Record<string, any>>(payload: T, kind: string, fixes?: FieldFixes) {
  const result = { ...payload };
  delete result.fieldLocationProof;
  const proof: string[] = [];
  for (const point of surveyPositions(kind, payload)) {
    const slot = point.label.includes('起点') ? 'start' : point.label.includes('终点') ? 'end' : 'point';
    const fix = fixes?.[slot];
    if (fix && positionNote(point, fix) === formatFix(fix)) proof.push(point.label + ' · ' + formatFix(fix));
  }
  return proof.length ? { ...result, fieldLocationProof: proof.join(' / ') } : result;
}

export function candidateDetails(fix: FieldFix, previous?: Prior, type: 'wgs84' | 'gcj02' = 'wgs84') {
  const lines = [
    fix.timestamp && !fix.clockUncertain ? '精度有限，请核对后再填入。' : '无法确认是新位置，仅供参考。',
    '经度 ' + fix.longitude.toFixed(6) + '，纬度 ' + fix.latitude.toFixed(6),
    type.toUpperCase() + ' · ' + (fix.source || '设备定位') + ' · ' + accuracyText(fix), measurementText(fix)
  ];
  const last = asPoint(previous);
  if (last) {
    const rad = Math.PI / 180, d = Math.sin((fix.latitude - last.lat) * rad / 2) ** 2 +
      Math.cos(fix.latitude * rad) * Math.cos(last.lat * rad) * Math.sin((fix.longitude - last.lng) * rad / 2) ** 2;
    lines.push('与原坐标相距约 ' + Math.round(12742000 * Math.asin(Math.sqrt(Math.min(1, d)))) + ' 米');
  }
  return lines.join('\n');
}

// Only positions with a recent measurement and known precision may be filled automatically.
export function useFieldLocation() {
  const locating = ref(false);
  const status = ref('');
  let request = 0, hidden = false, granting = false;
  let timer: ReturnType<typeof setTimeout> | undefined;
  let watcher: ReturnType<typeof watchAndroidLocation> | undefined;
  let resume: (() => void) | undefined;
  function stopMeasuring() {
    if (timer) clearTimeout(timer);
    timer = undefined;
    watcher?.stop();
    watcher = undefined;
  }
  function cancel() {
    ++request;
    granting = false;
    resume = undefined;
    stopMeasuring();
    if (locating.value) status.value = '已取消定位，原值不变';
    locating.value = false;
  }
  function locate(apply: (fix: FieldFix) => void, previous?: Prior, type: 'wgs84' | 'gcj02' = 'wgs84') {
    if (locating.value) return cancel();
    const id = ++request;
    let start = 0, confirming = false;
    locating.value = true;
    status.value = '正在获取本次位置，可取消';
    function fail(text = '定位失败，请检查定位权限或移至开阔处后重试') {
      if (id !== request) return;
      cancel();
      status.value = text;
      uni.showToast({ title: text, icon: 'none', duration: 3200 });
    }
    async function accept(value: any, continuous = false) {
      if (id !== request || confirming || hidden) return;
      let fix: FieldFix;
      try {
        fix = validFieldFix(value, start);
      } catch (e: any) {
        if (continuous) status.value = '等待新的有效位置，原值不变';
        else fail(e.message);
        return;
      }
      try {
        if (!fix.timestamp || fix.clockUncertain || !fix.accuracy || fix.accuracy > 25) {
          confirming = true;
          stopMeasuring();
          const approved = await new Promise<boolean>((resolve) =>
            uni.showModal({
              title: '请核对位置',
              content: candidateDetails(fix, previous, type),
              confirmText: fix.timestamp && !fix.clockUncertain ? '已核对' : '参考填入',
              cancelText: '保留原值',
              success: (res) => resolve(!!res.confirm),
              fail: () => resolve(false)
            })
          );
          if (id !== request || hidden) return;
          if (!approved) return cancel();
          if (fix.timestamp) validFieldFix(value, start);
          fix.confirmed = true;
        }
        if (id !== request || hidden) return;
        apply(fix);
        cancel();
        status.value = formatFix(fix);
        uni.showToast({ title: (fix.clockUncertain ? '已人工核对参考位置' : fix.timestamp ? '本次测量' : '已核对，采样时间未知') + ' · ' + accuracyText(fix), icon: 'none' });
      } catch (e: any) {
        fail(e.message);
      }
    }
    const bridge = type === 'wgs84' && androidLocationBridge();
    function measure() {
      if (id !== request) return;
      if (hidden) {
        resume = measure;
        return;
      }
      granting = false;
      resume = undefined;
      start = Date.now();
      status.value = '正在获取本次位置，可取消';
      timer = setTimeout(() => fail('定位超时，原值不变，可以先保存草稿'), 90000);
      if (bridge) {
        try {
          const live = watchAndroidLocation(bridge, value => void accept(value, true));
          if (live.subscribed && id === request && !confirming) {
            watcher = live;
            return;
          }
          live.stop();
        } catch { /* Some runtimes do not support the Android bridge. */ }
      }
      if (id !== request || confirming) return;
      try {
        // #ifdef H5
        if (typeof navigator !== 'undefined' && navigator.geolocation) {
          navigator.geolocation.getCurrentPosition(
            (result) => {
              const { longitude, latitude, accuracy, altitude } = result.coords;
              void accept({ longitude, latitude, accuracy, altitude, timestamp: result.timestamp, source: '浏览器定位' });
            },
            () => fail(),
            { enableHighAccuracy: true, maximumAge: 0, timeout: 90000 }
          );
          return;
        }
        // #endif
        uni.getLocation({
          type,
          isHighAccuracy: true,
          highAccuracyExpireTime: 90000,
          success: value => accept({ ...value, source: '系统定位' }),
          fail: () => fail()
        });
      } catch {
        fail();
      }
    }
    try {
      if (bridge && needsLocationPermission(bridge)) {
        granting = true;
        status.value = '请允许在使用期间定位，授权后将继续';
        requestLocationPermission(bridge, approved => {
          if (id !== request) return;
          if (approved) measure();
          else fail('未获定位权限，允许后请点重新定位');
        });
        return;
      }
    } catch { /* Fall back to the platform permission flow. */ }
    measure();
  }
  onShow(() => {
    hidden = false;
    resume?.();
  });
  onHide(() => {
    hidden = true;
    if (granting || !locating.value) return;
    cancel();
    status.value = '已暂停，返回后请重新定位';
  });
  onBeforeUnmount(cancel);
  return { locating, status, locate, cancel };
}
