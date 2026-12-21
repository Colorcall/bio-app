/** Mobile view of the existing Bio AI Ask contract. No new server-side conversation type. */
export const questionLimit = 1000
export const historyPageSize = 25
export interface EcoQuestion {
  message: string
  requestId: string // local draft key, never part of the API request
  threadId?: string
  parentId?: string
}
export interface EcoReference {
  title: string
  excerpt: string
}
export interface EcoAnswer {
  threadId: string
  messageId: string
  mode: string
  answer: string
  createdAt: number
  evidence: EcoReference[]
  suggestions: string[]
  status?: string
}
export interface EcoMessage {
  id: string
  role: 'user' | 'assistant'
  content: string
  createdAt: number
  response?: EcoAnswer
}
export interface EcoSummary { id: string; title: string; updatedAt: number }
export interface EcoDetail { id: string; title: string; messages: EcoMessage[] }

export const sampleQuestions = ['白背啄木鸟属于哪科？', '断网后怎么提交？', '芦苇的学名是什么？', '样线调查和样点调查有什么区别？']
// Only text nodes are rendered, never HTML, remote images or links supplied by the model.
export function answerParts(value: string) {
  const formatted = value.replace(/\r\n?/g, '\n').replace(/^#{1,6}\s+(.+)$/gm, '**$1**')
    .replace(/^[ \t]*[-*]\s+/gm, '• ').replace(/!?\[([^\]\n]+)\]\(https?:\/\/[^\n)]+\)/g, '$1')
    .replace(/\n{3,}/g, '\n\n').trim()
  return formatted.split(/(\*\*[^*\n]+\*\*|\*[A-Za-z][A-Za-z. -]*\*)/g).filter(Boolean)
    .map(s => {
      if (s.startsWith('**') && s.endsWith('**') && s.length > 4) return { style: 'emphasis', text: s.slice(2, -2) }
      if (/^\*[A-Za-z][A-Za-z. -]*\*$/.test(s)) return { style: 'latin', text: s.slice(1, -1) }
      return { style: '', text: s }
    })
}
const key = (v: unknown): v is string => typeof v === 'string' && /^[\w-]{1,64}$/.test(v)
const text = (v: unknown): string => typeof v === 'string' ? v.trim() : ''
const when = (v: unknown) => typeof v === 'number' ? v : Date.parse(text(v))
export function engineName(answer?: EcoAnswer) {
  if (answer?.mode === 'system_help') return '生物 AI · 操作帮助'
  if (answer?.mode === 'clarify' || answer?.status === 'needs_clarification') return '生物 AI · 待补充'
  if (answer?.status === 'partial') return '生物 AI · 资料有限'
  return '生物 AI · Ask'
}
export function questionTime(at: number) {
  if (!Number.isFinite(at)) return ''
  const d = new Date(at)
  const pad = (n: number) => n < 10 ? '0' + n : String(n)
  return pad(d.getMonth() + 1) + '月' + pad(d.getDate()) + '日 ' + pad(d.getHours()) + ':' + pad(d.getMinutes())
}
export function makeQuestion(value: string, threadId?: string, parentId?: string): EcoQuestion {
  const message = value.trim()
  if (!message || message.length > questionLimit) throw new Error('请输入 1 到 1000 字的问题。')
  if ((threadId && !key(threadId)) || (parentId && (!threadId || !key(parentId)))) throw new Error('请重新打开历史对话。')
  let requestId = Date.now().toString(16)
  while (requestId.length < 32) requestId += Math.floor(Math.random() * 0x100000000).toString(16).padStart(8, '0')
  return { message, requestId: requestId.slice(0, 32), ...(threadId ? { threadId, parentId } : {}) }
}
export function isQuestion(value: unknown): value is EcoQuestion {
  const q = value as EcoQuestion
  return !!q && !!text(q.message) && q.message.length <= questionLimit && /^[0-9a-f]{32}$/.test(q.requestId) &&
    (q.threadId === undefined ? q.parentId === undefined : key(q.threadId) && (q.parentId === undefined || key(q.parentId)))
}
export function askBody(q: EcoQuestion) {
  if (!isQuestion(q)) throw new Error('请重新输入问题。')
  return {
    message: q.message, ...(q.threadId ? { threadId: q.threadId } : {}),
    mode: 'knowledge_chat', outputGoal: 'answer', includeWiki: true, includeRag: false
  }
}
function references(raw: any): EcoReference[] {
  // Show only display text supplied by Ask. Never open external links or render response HTML.
  const bundle = raw?.evidenceBundle?.sources
  const evidence = Array.isArray(raw?.evidence) && raw.evidence.length ? raw.evidence : bundle
  if (!Array.isArray(evidence)) return []
  const result: EcoReference[] = []
  for (const row of evidence) {
    if (!row || typeof row !== 'object') continue
    const title = [row.title, row.sourceTitle, row.source_title, row.documentName, row.document_name,
      row.pageTitle, row.page_title, row.sourceName, row.source_name, row.name, row.label].map(text).find(Boolean)
    const excerpt = [row.excerpt, row.snippet, row.quote, row.summary, row.content, row.text, row.preview].map(text).find(Boolean)
    if (!title && !excerpt) continue
    result.push({ title: title || '来源 ' + (result.length + 1), excerpt: excerpt || '该来源未提供摘要。' })
  }
  return result
}
export function parseAnswer(raw: any, threadId?: string, createdAt = Date.now()): EcoAnswer {
  if (!key(raw?.threadId) || !key(raw?.messageId) || !text(raw?.answer) || (threadId && threadId !== raw.threadId))
    throw new Error('未收到完整回答，请先查看历史对话。')
  const suggestions: string[] = []
  if (Array.isArray(raw.nextActions)) {
    for (const action of raw.nextActions) {
      if (action?.type !== 'ask_followup') continue
      const q = text(action.payload?.question)
      if (q && q.length <= questionLimit && !suggestions.includes(q)) suggestions.push(q)
    }
  }
  return {
    threadId: raw.threadId, messageId: raw.messageId, mode: text(raw.mode), answer: raw.answer,
    status: text(raw.advanced?.answer_status || raw.advanced?.answerStatus), createdAt, evidence: references(raw),
    suggestions: suggestions.slice(0, 3)
  }
}
export function parseHistory(raw: any): EcoSummary[] {
  if (!Array.isArray(raw) || raw.some(r => !key(r?.id))) throw new Error('历史对话格式异常，请稍后再试。')
  return raw.map(r => ({ id: r.id, title: text(r.title) || '未命名对话', updatedAt: when(r.updatedAt) }))
}
export function parseThread(raw: any, id: string): EcoDetail {
  if (!key(id) || raw?.id !== id || !Array.isArray(raw.messages)) throw new Error('无法读取该对话。')
  const messages: EcoMessage[] = []
  for (const row of raw.messages) {
    if (!key(row?.id) || !['user', 'assistant'].includes(row.role) || !text(row.content)) continue
    const createdAt = when(row.createdAt)
    const response = row.role === 'assistant' ? parseAnswer({
      ...row.response, threadId: id, messageId: key(row.response?.messageId) ? row.response.messageId : row.id,
      mode: row.mode || row.response?.mode, answer: row.content
    }, id, createdAt) : undefined
    // Ask persists each exchange with a different row id from the reply's messageId.
    messages.push({ id: response?.messageId || row.id, content: row.content, role: row.role, createdAt, response })
  }
  return { id, title: text(raw.title), messages }
}
export function answeredPair(q: EcoQuestion, a: EcoAnswer): EcoMessage[] {
  return [
    { id: q.requestId, role: 'user', content: q.message, createdAt: a.createdAt },
    { id: a.messageId, role: 'assistant', content: a.answer, response: a, createdAt: a.createdAt }
  ]
}
