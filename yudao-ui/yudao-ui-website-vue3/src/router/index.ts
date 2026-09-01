import { createRouter, createWebHistory, RouteRecordRaw } from 'vue-router'

const routes: RouteRecordRaw[] = [
  { path: '/', name: 'Home', component: () => import('../views/HomePage.vue') },
  { path: '/species', name: 'Species', component: () => import('../views/SpeciesList.vue') },
  { path: '/species/detail/:type/:id', name: 'SpeciesDetail', component: () => import('../views/species/SpeciesDetail.vue') },
  { path: '/news', name: 'News', component: () => import('../views/NewsList.vue') },
  {
    path: '/auth',
    name: 'Auth',
    component: () => import('../views/auth/AuthLayout.vue'),
    children: [
      { path: 'login', name: 'Login', component: () => import('../views/auth/LoginPage.vue') },
      { path: 'register', name: 'Register', component: () => import('../views/auth/RegisterPage.vue') },
      { path: 'reset', name: 'ResetPassword', component: () => import('../views/auth/ResetPassword.vue') }
    ]
  },
  {
    path: '/user',
    name: 'User',
    component: () => import('../views/user/UserLayout.vue'),
    children: [
      { path: '', name: 'UserDashboard', component: () => import('../views/user/UserCenter.vue') },
      { path: 'profile', name: 'UserProfile', component: () => import('../views/user/ProfilePage.vue') }
    ]
  },
  {
    path: '/quiz',
    name: 'Quiz',
    component: () => import('../views/quiz/QuizLayout.vue'),
    children: [
      { path: '', name: 'QuizList', component: () => import('../views/quiz/QuizList.vue') },
      { path: ':id', name: 'QuizDetail', component: () => import('../views/quiz/QuizDetail.vue') }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() {
    return { top: 0 }
  }
})

export default router
