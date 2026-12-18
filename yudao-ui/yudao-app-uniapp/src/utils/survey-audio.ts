import { onBeforeUnmount, ref, shallowRef } from 'vue';
import { onHide } from '@dcloudio/uni-app';

type Row = Record<string, any>;
type Session = { started: () => void; finish: (path?: string) => void };
let current: Session | undefined;
let recorder: ReturnType<typeof uni.getRecorderManager> | undefined;

// uni owns one recorder per app. Install one pair of terminal callbacks and
// keep permission, recording and closing state out of the submitted form.
function getRecorder() {
  // #ifndef H5
  if (!recorder && typeof uni.getRecorderManager === 'function') {
    const device = uni.getRecorderManager();
    device.onStop(result => current?.finish(result?.tempFilePath));
    device.onError(() => current?.finish());
    device.onStart(() => current?.started());
    recorder = device;
  }
  // #endif
  return recorder;
}

const warn = (title: string) => uni.showToast({ title, icon: 'none', duration: 2600 });

function requestMicrophone(done: (ok: boolean) => void) {
  // #ifdef APP-PLUS
  if (typeof plus !== 'undefined' && plus.os?.name === 'Android' && typeof plus.android?.requestPermissions === 'function') {
    const permission = 'android.permission.RECORD_AUDIO';
    const api = plus.android;
    if (api.invoke(api.runtimeMainActivity(), 'checkSelfPermission', permission) !== 0) {
      api.requestPermissions([permission], response => done(response.granted?.includes(permission) === true), () => done(false));
      return;
    }
  }
  // #endif
  done(true);
}

export function useSurveyAudio(owns: (row: Row) => boolean) {
  const rowBeingRecorded = shallowRef<Row>();
  const phase = ref<'idle' | 'permission' | 'starting' | 'recording' | 'stopping'>('idle');
  let session: Session | undefined;
  let timer: ReturnType<typeof setTimeout> | undefined;
  let player: ReturnType<typeof uni.createInnerAudioContext> | undefined;
  let disposed = false;

  function clear() {
    if (timer) clearTimeout(timer);
    timer = undefined;
    if (session === current) current = undefined;
    session = undefined;
    rowBeingRecorded.value = undefined;
    phase.value = 'idle';
  }
  function stop() {
    if (!session || phase.value === 'stopping') return;
    if (phase.value === 'permission') return clear();
    phase.value = 'stopping';
    if (timer) clearTimeout(timer);
    const pending = session;
    timer = setTimeout(() => { if (current === pending) pending.finish(); }, 5000);
    try { recorder?.stop(); } catch { pending.finish(); }
  }
  function toggleRecordSub(row: Row, key: string) {
    if (disposed || !owns(row)) return;
    if (rowBeingRecorded.value === row) return stop();
    if (current) return warn('请先停止当前录音');
    try {
      const device = getRecorder();
      if (!device) return warn('当前环境不支持录音功能');
      player?.stop();
      rowBeingRecorded.value = row;
      phase.value = 'permission';
      const action: Session = {
        started() {
          if (phase.value !== 'starting') return;
          if (timer) clearTimeout(timer);
          phase.value = 'recording';
          timer = setTimeout(stop, 62000);
        },
        finish(path) {
          if (action !== current) return;
          clear();
          if (disposed || !owns(row)) return;
          if (path) row[key] = path;
          else warn('未取得录音，请检查麦克风权限后重试');
        }
      };
      session = current = action;
      requestMicrophone(ok => {
        if (action !== current) return;
        if (!ok || disposed || !owns(row)) return action.finish();
        phase.value = 'starting';
        timer = setTimeout(stop, 30000);
        try { device.start({ format: 'mp3', duration: 60000 }); } catch { action.finish(); }
      });
    } catch {
      clear();
      warn('无法启动录音，请检查麦克风权限');
    }
  }
  function recordLabel(row: Row) {
    if (rowBeingRecorded.value !== row) return '录音';
    if (phase.value === 'permission') return '待授权';
    if (phase.value === 'starting') return '启动中';
    if (phase.value === 'stopping') return '保存中';
    return '停止';
  }
  function playAudio(path: string) {
    if (current) return warn('请先停止当前录音');
    try {
      if (!player) {
        player = uni.createInnerAudioContext();
        player.onError(() => warn('录音无法播放，请检查文件'));
      }
      player.src = path;
      player.play();
    } catch { warn('当前环境无法播放录音'); }
  }
  function pause() {
    stop();
    player?.stop();
  }
  function interceptBack() {
    if (!session) return false;
    stop();
    warn('已请求停止录音，请确认保存后再返回');
    return true;
  }
  uni.$on('field:hide', pause);
  onHide(pause);
  onBeforeUnmount(() => {
    disposed = true;
    uni.$off('field:hide', pause);
    pause();
    player?.destroy();
  });
  return { interceptBack, rowBeingRecorded, recordLabel, toggleRecordSub, playAudio };
}
