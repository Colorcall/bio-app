/** Foreground Android only. Read the measurement time from Location rather
 * than using the JS callback time. Never enable services or accept a pre-request fix. */
export function androidLocationBridge() {
  // #ifdef APP-PLUS
  if (typeof plus !== 'undefined' && plus.os?.name === 'Android' && typeof plus.android?.invoke === 'function') return plus.android as any;
  // #endif
  return undefined;
}

const fine = 'android.permission.ACCESS_FINE_LOCATION';
const coarse = 'android.permission.ACCESS_COARSE_LOCATION';

export function needsLocationPermission(api: any) {
  const activity = api.runtimeMainActivity();
  return [coarse, fine].every(permission => api.invoke(activity, 'checkSelfPermission', permission) !== 0);
}

export function requestLocationPermission(api: any, done: (approved: boolean) => void) {
  api.requestPermissions([coarse, fine], (result: { granted?: string[] }) => {
    done(!!result.granted?.some(p => p === coarse || p === fine));
  }, () => done(false));
}

// A JS proxy may not compare equal to itself in Android's listener registry.
// Use cancellable one-shot requests, never a long-running location subscription.
export function watchAndroidLocation(api: any, receive: (value: any) => void) {
  const activity = api.runtimeMainActivity();
  const manager = api.invoke(activity, 'getSystemService', 'location');
  const modern = Number(api.getAttribute('android.os.Build$VERSION', 'SDK_INT')) >= 30;
  const executor = modern ? api.invoke(activity, 'getMainExecutor') :
    api.invoke('androidx.core.content.ContextCompat', 'getMainExecutor', activity);
  if (!manager || !executor) throw new Error('系统定位组件不可用');
  const requests = new Set<any>();
  const timers = new Set<ReturnType<typeof setTimeout>>();
  let active = true;
  let wakeId: number | undefined;
  // Some Android providers return the same cached "current" fix forever
  // when its elapsed clock is ahead of the device's uptime. Ask the system
  // for live updates, but read only timestamped Location objects above the bridge.
  function wakeProvider() {
    if (wakeId != null || !active) return;
    // #ifdef APP-PLUS
    if (typeof plus !== 'undefined' && plus.geolocation?.watchPosition) {
      try {
        wakeId = plus.geolocation.watchPosition(() => {}, () => {}, {
          provider: 'system', enableHighAccuracy: true, maximumAge: 1000, timeout: 90000
        });
      } catch { /* Continue polling the native provider. */ }
    }
    // #endif
  }
  function fetch(provider: string) {
    if (!active) return;
    let signal: any;
    try {
      if (!api.invoke(manager, 'isProviderEnabled', provider)) return;
      signal = api.newObject(modern ? 'android.os.CancellationSignal' : 'androidx.core.os.CancellationSignal');
      if (!signal) return;
      const callback = api.implements(modern ? 'java.util.function.Consumer' : 'androidx.core.util.Consumer', {
        accept(location: any) {
          if (!active || !requests.delete(signal)) return;
          if (location) {
            try {
              const read = (method: string) => api.invoke(location, method);
              const age = (Number(api.invoke('android.os.SystemClock', 'elapsedRealtimeNanos')) -
                Number(read('getElapsedRealtimeNanos'))) / 1e6;
              const clockUncertain = !Number.isFinite(age) || age < 0;
              if (clockUncertain && provider === 'gps') wakeProvider();
              if (clockUncertain || age <= 15000) {
                const source = read('getProvider');
                receive({
                  longitude: read('getLongitude'), latitude: read('getLatitude'),
                  accuracy: read('hasAccuracy') ? read('getAccuracy') : undefined,
                  altitude: read('hasAltitude') ? read('getAltitude') : undefined,
                  timestamp: Number(read('getTime')), clockUncertain,
                  source: source === 'gps' ? '卫星定位' : source === 'network' ? '网络定位' : '系统融合定位'
                });
              }
            } catch { /* Invalid measurements are skipped. */ }
          }
          // Android may immediately return a cached position. The caller
          // checks its actual timestamp and stops all requests on acceptance.
          if (active) {
            const timer = setTimeout(() => {
              timers.delete(timer);
              fetch(provider);
            }, 1500);
            timers.add(timer);
          }
        }
      });
      requests.add(signal);
      if (modern) api.invoke(manager, 'getCurrentLocation', provider, signal, executor, callback);
      else api.invoke('androidx.core.location.LocationManagerCompat', 'getCurrentLocation',
        manager, provider, signal, executor, callback);
    } catch {
      requests.delete(signal);
    }
  }
  for (const provider of ['gps', 'network', 'fused']) fetch(provider);
  return {
    subscribed: requests.size + timers.size > 0,
    stop() {
      active = false;
      // #ifdef APP-PLUS
      if (wakeId != null) {
        try { plus.geolocation.clearWatch(wakeId); } catch { /* Already finished. */ }
        wakeId = undefined;
      }
      // #endif
      timers.forEach(timer => clearTimeout(timer));
      timers.clear();
      for (const signal of requests) {
        try { api.invoke(signal, 'cancel'); } catch { /* Already finished. */ }
      }
      requests.clear();
    }
  };
}
