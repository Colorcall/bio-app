import { onBeforeUnmount, ref } from 'vue';
import { onHide } from '@dcloudio/uni-app';
import { position } from './survey-location';

export interface FieldFix {
  longitude: number;
  latitude: number;
  altitude?: number;
  accuracy?: number;
  timestamp?: number;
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
    accuracy: value.accuracy,
    altitude: Number.isFinite(value.altitude) ? value.altitude : undefined
  };
}

// A callback without the original measurement time cannot prove a fresh fix.
export function useFieldLocation() {
  const locating = ref(false);
  const status = ref('');
  let request = 0,
    timer: ReturnType<typeof setTimeout> | undefined;
  function cancel() {
    ++request;
    if (timer) clearTimeout(timer);
    if (locating.value) status.value = '已取消定位，原值不变';
    locating.value = false;
  }
  function locate(apply: (fix: FieldFix) => void) {
    if (locating.value) {
      cancel();
      return;
    }
    const id = ++request,
      start = Date.now();
    locating.value = true;
    status.value = '正在获取本次位置，可取消';
    function fail(text = '定位失败，请检查定位权限或移至开阔处') {
      if (id !== request) return;
      cancel();
      status.value = text;
      uni.showToast({ title: text, icon: 'none', duration: 3200 });
    }
    async function accept(value: any) {
      if (id !== request) return;
      try {
        const fix = validFieldFix(value, start);
        const distance = fix.accuracy ? '约 ' + Math.ceil(fix.accuracy) + ' 米' : '精度未知';
        if (!fix.timestamp || !fix.accuracy || fix.accuracy > 25) {
          const prompt = fix.timestamp ? '本次定位精度有限' : '设备未提供采样时间，可能是历史坐标';
          const approved = await new Promise<boolean>((resolve) =>
            uni.showModal({
              title: '请核对位置',
              content: prompt + '，' + distance + '。请确认与当前采集点相符后再填入。',
              confirmText: '已核对',
              cancelText: '保留原值',
              success: (res) => resolve(!!res.confirm),
              fail: () => resolve(false)
            })
          );
          if (id !== request) return;
          if (!approved) {
            cancel();
            return;
          }
          if (fix.timestamp) validFieldFix(value, start);
        }
        if (id !== request) return;
        apply(fix);
        cancel();
        status.value = (fix.timestamp ? '本次测量' : '手动确认 · 采样时间未知') + ' · ' + distance;
        uni.showToast({ title: status.value, icon: 'none' });
      } catch (e: any) {
        fail(e.message);
      }
    }
    timer = setTimeout(() => fail('定位超时，可以先保存草稿'), 90000);
    try {
      // #ifdef H5
      if (typeof navigator !== 'undefined' && navigator.geolocation) {
        navigator.geolocation.getCurrentPosition(
          (result) => {
            const { longitude, latitude, accuracy, altitude } = result.coords;
            void accept({ longitude, latitude, accuracy, altitude, timestamp: result.timestamp });
          },
          () => fail(),
          { enableHighAccuracy: true, maximumAge: 0, timeout: 90000 }
        );
        return;
      }
      // #endif
      uni.getLocation({
        type: 'wgs84',
        isHighAccuracy: true,
        highAccuracyExpireTime: 90000,
        success: accept,
        fail: () => fail()
      });
    } catch {
      fail();
    }
  }
  onHide(cancel);
  onBeforeUnmount(cancel);
  return { locating, status, locate, cancel };
}
