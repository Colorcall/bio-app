import { accountScope, assertAccountScope } from './account-scope'
import { isQuestion, type EcoQuestion } from '@/api/bio/eco-contract'
import guideBook from './eco-guides.json'

export const ecoGuides = guideBook
export interface EcoDraft {
  question: EcoQuestion
  savedAt: number
  attempted: boolean
}
const storage = (scope: string) => 'eco_ask_drafts_v1:' + scope

export function readEcoDrafts(scope = accountScope()): EcoDraft[] {
  if (!scope) return []
  assertAccountScope(scope)
  try {
    const raw = uni.getStorageSync(storage(scope))
    if (!raw) return []
    const rows = typeof raw === 'string' ? JSON.parse(raw) : raw
    if (Array.isArray(rows) && rows.every(d => d && isQuestion(d.question) &&
        typeof d.savedAt === 'number' && typeof d.attempted === 'boolean')) return rows
  } catch { /* refuse to overwrite existing unreadable drafts */ }
  throw new Error('暂存问题读取失败，原有内容已保留，请检查设备存储。')
}

function write(scope: string, rows: EcoDraft[]) {
  assertAccountScope(scope)
  try {
    const encoded = JSON.stringify(rows)
    uni.setStorageSync(storage(scope), encoded)
    if (uni.getStorageSync(storage(scope)) !== encoded) throw new Error()
  } catch { throw new Error('未能保存问题，请检查设备存储空间。') }
  uni.$emit('eco:drafts')
}
export function stashEcoQuestion(scope: string, question: EcoQuestion, attempted = false, replaceId?: string) {
  if (!isQuestion(question)) throw new Error('问题格式有误，请重新输入。')
  const current = readEcoDrafts(scope)
  const old = current.find(d => d.question.requestId === question.requestId)
  const rows = current.filter(d => d.question.requestId !== question.requestId &&
    (d.question.requestId !== replaceId || d.attempted))
  if (rows.length >= 50) throw new Error('已暂存 50 条问题，请先处理已有问题。')
  write(scope, [{ question, attempted: attempted || !!old?.attempted, savedAt: Date.now() }, ...rows])
}
export function removeEcoDraft(scope: string, id: string) {
  const current = readEcoDrafts(scope)
  const rows = current.filter(row => row.question.requestId !== id)
  if (current.length !== rows.length) write(scope, rows)
}

// Only a tap on the current homepage can trigger an initial POST. A restored URL never resends drafts.
let navigation: { owner: string; id: string } | undefined
export function openEcoDraft(owner: string, id: string) {
  assertAccountScope(owner)
  navigation = { owner, id }
  uni.navigateTo({
    url: '/pages/eco-ask/index',
    fail: () => {
      navigation = undefined
      uni.showToast({ title: '问题已暂存，请重新打开生态问答', icon: 'none' })
    }
  })
}
export function consumeEcoNavigation(owner: string) {
  const pending = navigation
  navigation = undefined
  return pending?.owner === owner ? pending.id : undefined
}
