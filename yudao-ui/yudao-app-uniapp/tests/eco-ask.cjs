'use strict'
// Run with node --test tests/eco-ask.cjs. Exercises the real mobile client without accounts or network.
const { test } = require('node:test')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const path = require('node:path')
const ts = require('typescript')
const src = path.resolve(__dirname, '../src')
const read = name => fs.readFileSync(path.join(src, name), 'utf8')
function load(name, imports = {}, uni = {}, code = read(name + '.ts')) {
  const js = ts.transpileModule(code, {
    compilerOptions: { target: ts.ScriptTarget.ES2020, module: ts.ModuleKind.CommonJS, esModuleInterop: true }
  }).outputText
  const exports = {}
  new Function('exports', 'require', 'uni', js)(exports, key => {
    assert.ok(Object.hasOwn(imports, key), 'Unexpected dependency ' + key)
    return imports[key]
  }, uni)
  return exports
}
const api = load('api/bio/eco-contract')
const tid = '4ad95c52-975a-4613-911b-382d02530cac'
const reply = { threadId: tid, messageId: 'reply-1', mode: 'knowledge_chat', answer: '**禾本科**。',
  nextActions: [{ type: 'generate_html_report', label: '报告' }, { type: 'ask_followup', payload: { question: '学名呢？' } }],
  evidence: [{ title: '芦苇', snippet: '名录资料', url: 'ignored' }] }

test('Ask uses the same approved host and the existing /ai-api/v1 route on native and web', () => {
  const config = (mode, host, h5) => {
    let body = read('config/index.ts').replaceAll('import.meta', 'envHolder')
    if (!h5) body = body.replace(/\/\/ #ifdef H5[\s\S]*?\/\/ #endif/g, '')
    const env = { MODE: mode, VITE_APP_API_BASE_URL: host, VITE_APP_DEV_API_BASE_URL: host }
    return load('config/index', {}, {}, 'const envHolder = ' + JSON.stringify({ env }) + ';\n' + body)
  }
  assert.equal(config('development', '', true).buildAskApiUrl('/ask'), '/ai-api/v1/ask')
  for (const h5 of [true, false]) {
    const impl = config('production', 'https://field.example/', h5)
    assert.equal(impl.buildAskApiUrl('/ask'), 'https://field.example/ai-api/v1/ask')
    assert.equal(impl.buildAdminApiUrl('system'), 'https://field.example/admin-api/system')
    assert.throws(() => config('production', 'http://field.example', h5).buildAskApiUrl('/ask'))
  }
})
test('Ask, history and follow-ups use the signed-in tenant without local draft fields or data actions', async () => {
  const sent = []
  const auth = { token: 'session', tenantId: 7, clearAuth() { throw Error('Must not log out the collector') } }
  const uni = { request(o) {
    sent.push(o)
    const data = [reply, [{ id: tid, title: '芦苇' }], { id: tid, messages: [] }][sent.length - 1]
    o.success(sent.length === 4 ? { statusCode: 401, data: {} } : { statusCode: 200, data: { code: 0, data } })
  }}
  const request = load('utils/request', {
    '@/store/auth': { useAuthStore: () => auth },
    '@/config': { buildAskApiUrl: s => '/ai-api/v1' + s }
  }, uni)
  const { ecoAskApi } = load('api/bio/eco-ask', { '@/utils/request': request, './eco-contract': api })
  const q = api.makeQuestion(' 芦苇属于哪科？ ', tid, 'previous')
  await ecoAskApi.ask(q)
  await ecoAskApi.history(25)
  await ecoAskApi.thread(tid)
  assert.deepEqual(sent.map(o => o.url), ['/ai-api/v1/ask', '/ai-api/v1/ask/threads', '/ai-api/v1/ask/threads/' + tid])
  assert.deepEqual(sent[0].data, { message: '芦苇属于哪科？', threadId: tid, mode: 'knowledge_chat',
    outputGoal: 'answer', includeWiki: true, includeRag: false })
  assert.deepEqual(sent[1].data, { limit: 25, offset: 25 })
  assert.ok(sent.every(o => o.header.Authorization === 'Bearer session' && o.header['tenant-id'] === '7'))
  await assert.rejects(ecoAskApi.ask(q), { code: 401 })
  assert.equal(auth.token, 'session')
})
test('empty, over-limit and invalid thread input never becomes an Ask request', () => {
  for (const value of [' ', '测'.repeat(1001)]) assert.throws(() => api.makeQuestion(value))
  assert.throws(() => api.makeQuestion('追问', '../invalid', 'a'))
  assert.throws(() => api.parseAnswer({ ...reply, answer: '  ' }))
  assert.throws(() => api.parseAnswer(reply, 'wrong'))
  assert.throws(() => api.parseThread({ id: 'other', messages: [] }, tid))
})
test('the stored message id may differ from the response id, with sources and dates intact', () => {
  const message = { id: 'row-id', role: 'assistant', content: reply.answer, response: reply, createdAt: '2026-12-18T12:30:00' }
  const detail = api.parseThread({ id: tid, messages: [message] }, tid)
  const saved = detail.messages[0]
  assert.equal(saved.id, reply.messageId)
  assert.deepEqual(saved.response.evidence, [{ title: '芦苇', excerpt: '名录资料' }])
  assert.deepEqual(saved.response.suggestions, ['学名呢？'])
  assert.equal(api.questionTime(saved.createdAt), '12月18日 12:30')
  const historic = api.parseThread({ id: tid, messages: [{ ...message, response: null }] }, tid)
  assert.equal(historic.messages[0].content, reply.answer)
})
test('markdown is displayed as text spans, with no remote media or executable links', () => {
  const parts = api.answerParts('**科** *Phragmites australis* ![图](https://example.org/image)')
  assert.equal(parts.map(p => p.text).join(''), '科 Phragmites australis 图')
  assert.equal(parts[0].style, 'emphasis')
  assert.equal(parts[2].style, 'latin')
})
function draftStore() {
  const db = new Map(), auth = { tenantId: 1, userInfo: { id: 2 }, token: 'fixture' }
  const scope = load('utils/account-scope', { '@/store/auth': { useAuthStore: () => auth } })
  const uni = { getStorageSync: k => db.get(k), setStorageSync: (k, v) => db.set(k, v), $emit() {}, navigateTo() {} }
  const store = load('utils/eco-drafts', {
    './account-scope': scope, '@/api/bio/eco-contract': api, './eco-guides.json': JSON.parse(read('utils/eco-guides.json'))
  }, uni)
  return { db, auth, store, owner: scope.accountScope() }
}
test('drafts are isolated by account and tenant, and opening a draft is a one-shot action', () => {
  const { store: s, owner, auth } = draftStore()
  const q = api.makeQuestion('断网后怎么提交？')
  s.stashEcoQuestion(owner, q)
  s.openEcoDraft(owner, q.requestId)
  assert.equal(s.consumeEcoNavigation(owner), q.requestId)
  assert.equal(s.consumeEcoNavigation(owner), undefined)
  auth.tenantId = 2
  assert.deepEqual(s.readEcoDrafts(), [])
  assert.throws(() => s.removeEcoDraft(owner, q.requestId))
  auth.tenantId = 1
  auth.userInfo.id = 3
  assert.deepEqual(s.readEcoDrafts(), [])
  auth.userInfo.id = 2
  assert.equal(s.readEcoDrafts()[0].question.message, q.message)
  assert.ok(s.ecoGuides.some(g => g.id === 'sync' && g.text.includes('仅保存到手机')))
})
test('uncertain sends are retained on edit, and corrupt storage is not overwritten', () => {
  const { store: s, owner, db } = draftStore()
  const q = api.makeQuestion('待核对')
  s.stashEcoQuestion(owner, q, true)
  s.stashEcoQuestion(owner, q, false)
  assert.equal(s.readEcoDrafts().length, 1)
  assert.equal(s.readEcoDrafts()[0].attempted, true)
  s.stashEcoQuestion(owner, api.makeQuestion('新提问'), false, q.requestId)
  assert.equal(s.readEcoDrafts().length, 2)
  const k = [...db.keys()][0]
  db.set(k, 'bad storage')
  assert.throws(() => s.stashEcoQuestion(owner, q))
  assert.equal(db.get(k), 'bad storage')
})
