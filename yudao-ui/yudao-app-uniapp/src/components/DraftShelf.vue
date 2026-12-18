<template>
  <view v-if="warning || candidates.length || entries.length" class="shelf">
    <view v-if="warning" class="problem"
      >{{ warning }}<button size="mini" @click="refresh">重新读取</button></view
    >
    <view v-if="candidates.length" class="block trial-import">
      <text class="head">试采待导入 · {{ candidates.length }}</text>
      <text class="muted">仅导入自己的试采。导入后仍是草稿，未提交审核。</text>
      <view v-for="item in candidates" :key="item.id" class="line">
        <view class="left"
          ><text class="name"
            >{{ item.label }}{{ item.hint && !item.label.includes(item.hint) ? ' · ' + item.hint : '' }}</text
          ><text class="muted">{{ format(item.updated) }}{{ item.missingMedia ? ' · 附件缺失，请核对' : item.hasPhoto ? ' · 有照片' : '' }}</text></view
        >
        <button class="small" :disabled="locked || busy" @click="receive(item)">导入草稿</button>
      </view>
    </view>
    <view v-for="block in blocks" :key="block.title" class="block">
      <text class="head">{{ block.title }} · {{ block.items.length }}</text>
      <text class="muted">{{ block.description }}</text>
      <view v-for="item in block.items" :key="item.id" class="card">
        <text class="name"
          >{{ item.label }}{{ item.hint && !item.label.includes(item.hint) ? ' · ' + item.hint : '' }}</text
        >
        <text v-if="item.awaitingReceipt" class="problem">曾发起提交，请先核对「我的提交」和待同步记录。</text>
        <text class="muted"
          >{{ format(item.updated) }}{{ item.missingMedia ? ' · 附件缺失，请核对' : item.hasPhoto ? ' · 含照片' : ''
          }}{{ item.origin === 'trial' ? ' · 试采导入' : '' }}</text
        >
        <view class="actions">
          <button class="small" :disabled="locked || busy" @click="open(item)">
            {{ item.state === 'attachment' ? '查看资料' : '继续填写' }}
          </button>
          <button class="small del" :disabled="locked || busy || item.awaitingReceipt" @click="discard(item)">
            删除
          </button>
        </view>
        <view v-if="opened?.id === item.id" class="attachment">
          <image
            v-if="opened.note.photo && !opened.missingMedia"
            :src="opened.note.photo"
            mode="aspectFit"
            class="photo"
            @click="preview(opened.note.photo)"
          />
          <text v-if="opened.note.reference" class="muted">{{ opened.note.reference }}</text>
          <text v-if="opened.note.latitude" class="muted"
            >经度 {{ opened.note.longitude }}　纬度 {{ opened.note.latitude
            }} · {{ positionNote(opened.note, opened.note.fixes?.supplement) }}</text
          >
        </view>
      </view>
    </view>
  </view>
</template>
<script setup lang="ts">
import { formatFieldDate } from '@/utils/field-date';
import { positionNote } from '@/utils/field-location';
import { computed, ref, onMounted, onBeforeUnmount, watch } from 'vue';
import {
  DRAFT_EVENT,
  TRIAL_SCOPE,
  draftOwner,
  forgetWork,
  listWork,
  readWork,
  transferWork,
  type Draft,
  type DraftInfo
} from '@/utils/draft-db';
import { useAuthStore } from '@/store/auth';
const props = defineProps<{ locked?: boolean; trial?: boolean }>();
const auth = useAuthStore(),
  trial = !!props.trial;
const owner = () => draftOwner(trial);
const entries = ref<DraftInfo[]>([]),
  candidates = ref<DraftInfo[]>([]),
  busy = ref(false),
  warning = ref(''),
  opened = ref<Draft | null>(null);
const format = (t: number) => formatFieldDate(t);
const blocks = computed(() =>
  [
    {
      title: '未完成草稿',
      description: '填写时自动保存。继续填写并确认保存后才能提交，不参与“同步全部”。',
      items: entries.value.filter((r) => r.state === 'editing')
    },
    {
      title: '已保存的试采',
      description: '登录后可按条导入本人草稿。已保存的试采可继续修改。',
      items: entries.value.filter((r) => r.state === 'ready')
    },
    {
      title: '本机补充资料',
      description: '表单外的附加照片、位置或现场编号已保存在这里，不上传。',
      items: entries.value.filter((r) => r.state === 'attachment')
    }
  ].filter((b) => b.items.length)
);
function confirm(title: string, content: string) {
  return new Promise<boolean>((resolve) =>
    uni.showModal({ title, content, confirmText: '确认', cancelText: '取消', success: (r) => resolve(!!r.confirm), fail: () => resolve(false) })
  );
}
const preview = (url: string) => uni.previewImage({ urls: [url] });
let seq = 0;
async function refresh() {
  const request = ++seq;
  warning.value = '';
  opened.value = null;
  try {
    const scope = owner();
    const rows = await listWork(scope);
    const ready = trial ? [] : (await listWork(TRIAL_SCOPE)).filter((r) => r.state === 'ready');
    if (request === seq && scope === owner()) {
      entries.value = rows;
      candidates.value = ready;
    }
  } catch (e: any) {
    if (request !== seq) return;
    entries.value = [];
    candidates.value = [];
    warning.value = e.message || '未能打开草稿';
  }
}
async function open(item: DraftInfo) {
  try {
    if (owner() !== item.scope) throw Error('账号已切换，请刷新');
    if (item.state === 'attachment') {
      const row = await readWork(item.scope, item.id);
      if (owner() === item.scope) opened.value = opened.value?.id === item.id ? null : row || null;
      return;
    }
    if (!/^\/pages\/(species\/edit|animal\/record|plant\/(site|quadrat|record)|environment\/record)(\?|$)/.test(item.path))
      throw Error('无法打开该草稿');
    uni.navigateTo({
      url:
        item.path +
        (item.path.includes('?') ? '&' : '?') +
        'workId=' +
        encodeURIComponent(item.id) +
        (trial ? '&trial=1' : '')
    });
  } catch (e: any) {
    warning.value = e.message;
  }
}
async function receive(item: DraftInfo) {
  if (trial || busy.value) return;
  busy.value = true;
  try {
    const scope = owner();
    const who =
      (auth.tenantName || '机构 ' + auth.tenantId) +
      ' / ' +
      (auth.userInfo?.username || auth.userInfo?.nickname || auth.userInfo?.id);
    if (
      !(await confirm(
        '确认导入本机试采？',
        '将「' + item.label + '」及所附资料移至 ' + who + ' 的草稿。核对资料后再决定是否提交。'
      ))
    )
      return;
    await transferWork(TRIAL_SCOPE, scope, item, () => {
      try {
        return !trial && scope === owner();
      } catch {
        return false;
      }
    });
    await refresh();
    uni.showToast({ title: '已导入，请继续填写', icon: 'none' });
  } catch (e: any) {
    warning.value = e.message || '导入未完成，原数据仍保留';
  } finally {
    busy.value = false;
  }
}
async function discard(item: DraftInfo) {
  if (busy.value) return;
  busy.value = true;
  try {
    if (!(await confirm('删除本机资料？', '将移除「' + item.label + '」和对应的资料入口，无法恢复。'))) return;
    if (owner() !== item.scope) throw Error('请重新核对账号。');
    if (item.awaitingReceipt) throw Error('请先核对提交状态。');
    await forgetWork(item.scope, item.id, item.updated);
    await refresh();
  } catch (e: any) {
    warning.value = e.message;
  } finally {
    busy.value = false;
  }
}
onMounted(() => {
  void refresh();
  uni.$on(DRAFT_EVENT, refresh);
});
onBeforeUnmount(() => {
  ++seq;
  uni.$off(DRAFT_EVENT, refresh);
});
watch(
  () => [auth.tenantId, auth.userInfo?.id, auth.isLoggedIn],
  () => {
    seq++;
    entries.value = [];
    candidates.value = [];
    opened.value = null;
    if (trial !== auth.isLoggedIn) void refresh();
  }
);
defineExpose({ refresh });
</script>
<style scoped>
.block,
.problem {
  background: white;
  border: 1px solid #dce9df;
  border-radius: 20rpx;
  margin-bottom: 20rpx;
  padding: 24rpx;
}
.head,
.muted,
.name {
  display: block;
  line-height: 1.55;
}
.head {
  font-size: 30rpx;
  font-weight: 700;
  color: #163e30;
}
.muted {
  font-size: 23rpx;
  color: #587167;
  margin-top: 5rpx;
}
.trial-import {
  background: #fffaf0;
  border-color: #efe1c8;
}
.card,
.line {
  margin-top: 20rpx;
  padding-top: 20rpx;
  border-top: 1px solid #e5ece8;
}
.line,
.actions {
  display: flex;
  gap: 16rpx;
  align-items: center;
}
.left {
  flex: 1;
  min-width: 0;
}
.line .small {
  flex-shrink: 0;
  white-space: nowrap;
}
.name,
.muted {
  word-break: break-all;
}
.name {
  font-size: 27rpx;
  color: #1d3a30;
  font-weight: 600;
}
.actions {
  margin-top: 16rpx;
}
.small {
  font-size: 24rpx;
  line-height: 64rpx;
  color: #fff;
  background: #266646;
  border-radius: 12rpx;
  margin: 0;
}
.small:after {
  border: none;
}
.del {
  color: #944036;
  background: #f9f2ef;
}
.problem {
  color: #963d32;
}
.photo {
  width: 100%;
  height: 280rpx;
  margin-top: 20rpx;
  background: #f3f6f4;
  border-radius: 10rpx;
}
</style>
