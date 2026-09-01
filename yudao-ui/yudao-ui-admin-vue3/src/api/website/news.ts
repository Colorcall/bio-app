import request from '@/config/axios'

export interface NewsVO {
  id: number
  title: string
  summary: string
  content: string
  coverImage: string
  author: string
  publishDate: Date
  status: number
  viewCount: number
  category: string
  tags: string
  sort: number
  createTime: Date
}

// 查询新闻分页
export const getNewsPage = async (params) => {
  return await request.get({ url: `/portal/news/page`, params })
}

// 查询新闻详情
export const getNews = async (id: number) => {
  return await request.get({ url: `/portal/news/get?id=` + id })
}

// 新增新闻
export const createNews = async (data: NewsVO) => {
  return await request.post({ url: `/portal/news/create`, data })
}

// 修改新闻
export const updateNews = async (data: NewsVO) => {
  return await request.put({ url: `/portal/news/update`, data })
}

// 删除新闻
export const deleteNews = async (id: number) => {
  return await request.delete({ url: `/portal/news/delete?id=` + id })
}

// 更新新闻状态
export const updateNewsStatus = async (id: number, status: number) => {
  return await request.put({ url: `/portal/news/update-status?id=${id}&status=${status}` })
}

// 发布新闻
export const publishNews = async (id: number) => {
  return await request.put({ url: `/portal/news/publish?id=` + id })
}
