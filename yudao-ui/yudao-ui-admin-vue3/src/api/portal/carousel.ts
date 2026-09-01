import request from '@/config/axios'

export interface CarouselVO {
  id?: number
  type: string
  description?: string
  imageUrl?: string
  linkUrl?: string
  status: number
  sort?: number
  createTime?: Date
}

// 获取轮播图列表
export const getCarouselList = () => {
  return request.get({ url: '/portal/carousel/list' })
}

// 获取轮播图详情
export const getCarousel = (id: number) => {
  return request.get({ url: '/portal/carousel/get', params: { id } })
}

// 创建轮播图
export const createCarousel = (data: CarouselVO) => {
  return request.post({ url: '/portal/carousel/create', data })
}

// 更新轮播图
export const updateCarousel = (data: CarouselVO) => {
  return request.put({ url: '/portal/carousel/update', data })
}

// 删除轮播图
export const deleteCarousel = (id: number) => {
  return request.delete({ url: '/portal/carousel/delete', params: { id } })
}
