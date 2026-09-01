import { Layout } from '@/utils/routerHelper'

const website: AppRouteRecordRaw = {
  path: '/website',
  component: Layout,
  name: 'Website',
  meta: {
    title: '网页管理',
    icon: 'ep:monitor',
    alwaysShow: true
  },
  children: [
    {
      path: 'news',
      component: () => import('@/views/website/news/index.vue'),
      name: 'WebsiteNews',
      meta: {
        title: '新闻管理',
        icon: 'ep:document'
      }
    }
  ]
}

export default website
