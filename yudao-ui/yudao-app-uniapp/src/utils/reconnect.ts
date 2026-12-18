import { ref, onMounted, onBeforeUnmount } from 'vue';
import { accountScope } from './account-scope';
import { checkOnline, syncDeferred, ProbeUnavailable } from './offline';

let foreground = false;
let installed = false;
let running = false;
let pendingWake = false;
let timer: ReturnType<typeof setTimeout> | undefined;
let generation = 0;
const delays = [2, 5, 10, 20, 30];
export const reconnectStatus = ref('');
export const reconnectOwner = ref('');
function clearRetry() {
  if (timer) clearTimeout(timer);
  timer = undefined;
  pendingWake = false;
  reconnectStatus.value = '';
  reconnectOwner.value = '';
}

function schedule(delay: number, step: number, expectedOwner: string) {
  if (timer) clearTimeout(timer);
  timer = setTimeout(() => {
    timer = undefined;
    if (expectedOwner === accountScope()) void attempt(step);
  }, delay);
}

async function attempt(step: number) {
  const owner = accountScope(), run = generation;
  if (!foreground || !owner) return;
  if (running) {
    pendingWake = true;
    return;
  }
  const active = () => foreground && run === generation && owner === accountScope();
  running = true;
  reconnectOwner.value = owner;
  reconnectStatus.value = '正在检查网络和监测服务…';
  try {
    const result = await syncDeferred(owner, active);
    if (active()) reconnectStatus.value = '';
    if (!result.success && !result.failed) return;
    if (owner === accountScope()) uni.$emit('field:synced');
    if (!active()) return;
    uni.showToast({
      title: result.failed ? '有记录未送达，请到同步中心核对' : '已同步 ' + result.success + ' 条，等待审核',
      icon: 'none'
    });
  } catch (error) {
    if (!active()) return;
    // Only retry the read-only availability probe. No creation or upload is
    // replayed by this timer, and every attempt rechecks the stored opt-in.
    if (error instanceof ProbeUnavailable && step < delays.length) {
      const seconds = delays[step];
      reconnectStatus.value = '监测服务暂不可用，' + seconds + ' 秒后再检查（' + (step + 1) + '/' + delays.length + '）';
      schedule(seconds * 1000, step + 1, owner);
    } else {
      reconnectStatus.value = '自动检查已暂停，记录已保留。请检查网络和登录后再试。';
    }
  } finally {
    running = false;
    if (pendingWake) wake();
  }
}

export function wake() {
  clearRetry();
  if (foreground && accountScope()) schedule(500, 0, accountScope());
}
export function startReconnect() {
  if (installed) return;
  installed = true;
  uni.$on('field:reconnect', wake);
  uni.onNetworkStatusChange?.((network) => {
    if (network.isConnected) wake();
    else {
      generation++;
      clearRetry();
    }
  });
  // #ifdef H5
  window.addEventListener('online', wake);
  window.addEventListener('offline', () => { generation++; clearRetry(); });
  document.addEventListener('visibilitychange', () => setForeground(!document.hidden));
  // #endif
}

export function setForeground(visible: boolean) {
  foreground = visible;
  if (visible) wake();
  else {
    generation++;
    clearRetry();
    uni.$emit('field:hide');
  }
}

// Reflect the OS network status. Reachability of the API is checked separately.
export function useNetworkStatus() {
  const connected = ref(false);
  const update = (state: { isConnected: boolean }) => {
    connected.value = state.isConnected;
  };
  // #ifdef H5
  const browser = () => {
    connected.value = navigator.onLine !== false;
  };
  // #endif
  onMounted(() => {
    // #ifdef H5
    browser();
    window.addEventListener('online', browser);
    window.addEventListener('offline', browser);
    // #endif
    // #ifndef H5
    void checkOnline().then((value) => {
      connected.value = value;
    });
    uni.onNetworkStatusChange?.(update);
    // #endif
  });
  onBeforeUnmount(() => {
    // #ifdef H5
    window.removeEventListener('online', browser);
    window.removeEventListener('offline', browser);
    // #endif
    // #ifndef H5
    uni.offNetworkStatusChange?.(update);
    // #endif
  });
  return connected;
}
