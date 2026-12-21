import { request } from '@/utils/request'
import { askBody, historyPageSize, parseAnswer, parseHistory, parseThread, type EcoQuestion } from './eco-contract'
export * from './eco-contract'

const options = { service: 'ask', silent: true, timeout: 60000 } as const
export const ecoAskApi = {
  async ask(q: EcoQuestion) {
    const data = await request.post('/ask', askBody(q), options)
    return parseAnswer(data, q.threadId)
  },
  async history(offset = 0) {
    const data = await request.get('/ask/threads', { limit: historyPageSize, offset }, options)
    return parseHistory(data)
  },
  async thread(id: string) {
    const data = await request.get('/ask/threads/' + encodeURIComponent(id), undefined, options)
    return parseThread(data, id)
  }
}
