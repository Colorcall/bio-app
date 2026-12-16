import { ref, onMounted, onBeforeUnmount } from 'vue';
import { accountScope } from './account-scope';
import { checkOnline, syncDeferred } from './offline';

let foreground = false;
let installed = false;
let running = false;
let timer: ReturnType<typeof setTimeout> | undefined;
let generation = 0;

async function attempt() {
  const owner = accountScope(),
    run = generation;
  if (!foreground || !owner || running) return;
  const active = () => foreground && run === generation && owner === accountScope();
  running = true;
  try {
    const result = await syncDeferred(owner, active);
    if (!result.success && !result.failed) return;
    if (owner === accountScope()) uni.$emit('field:synced');
    if (!active()) return;
    uni.showToast({
      title: result.failed ? '有记录未送达，请到同步中心核对' : '已同步 ' + result.success + ' 条，等待审核',
      icon: 'none'
    });
  } catch {
    // Never consume approval on a failed reachability check.
  } finally {
    running = false;
  }
}

function wake() {
  if (timer) clearTimeout(timer);
  if (foreground)
    timer = setTimeout(() => {
      void attempt();
    }, 500);
}

export function startReconnect() {
  if (installed) return;
  installed = true;
  uni.$on('field:reconnect', wake);
  uni.onNetworkStatusChange?.((network) => {
    if (network.isConnected) wake();
  });
  // #ifdef H5
  window.addEventListener('online', wake);
  document.addEventListener('visibilitychange', () => setForeground(!document.hidden));
  // #endif
}

export function setForeground(visible: boolean) {
  if (!visible) {
    generation++;
    if (timer) clearTimeout(timer);
    uni.$emit('field:hide');
  }
  foreground = visible;
  if (visible) wake();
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
