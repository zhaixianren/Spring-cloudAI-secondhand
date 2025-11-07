import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const routes = [
  {
    path: '/',
    name: 'Home',
    component: () => import('@/views/Home.vue'),
    meta: { title: '首页' }
  },
  {
    path: '/goods/:id',
    name: 'GoodsDetail',
    component: () => import('@/views/GoodsDetail.vue'),
    meta: { title: '商品详情' }
  },
  {
    path: '/search',
    name: 'Search',
    component: () => import('@/views/Search.vue'),
    meta: { title: '搜索' }
  },
  {
    path: '/publish',
    name: 'Publish',
    component: () => import('@/views/Publish.vue'),
    meta: { title: '发布商品', requiresAuth: true }
  },
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '登录' }
  },
  {
    path: '/profile',
    name: 'Profile',
    component: () => import('@/views/Profile.vue'),
    meta: { title: '个人中心', requiresAuth: true }
  },
  {
    path: '/admin',
    name: 'Admin',
    component: () => import('@/views/Admin.vue'),
    meta: { title: '管理后台', requiresAuth: true, requiresAdmin: true }
  },
  {
    path: '/shop/:userId',
    name: 'Shop',
    component: () => import('@/views/Shop.vue'),
    meta: { title: '闲人商铺' }
  },
  {
    path: '/chat',
    name: 'Chat',
    component: () => import('@/views/Chat.vue'),
    meta: { title: '消息', requiresAuth: true }
  },
  {
    path: '/chat/:userId',
    name: 'ChatWithUser',
    component: () => import('@/views/Chat.vue'),
    meta: { title: '聊天', requiresAuth: true }
  },
  {
    path: '/order/create',
    name: 'CreateOrder',
    component: () => import('@/views/CreateOrder.vue'),
    meta: { title: '创建订单', requiresAuth: true }
  },
  {
    path: '/order',
    name: 'OrderList',
    component: () => import('@/views/OrderList.vue'),
    meta: { title: '我的订单', requiresAuth: true }
  },
  {
    path: '/order/:orderId',
    name: 'OrderDetail',
    component: () => import('@/views/OrderDetail.vue'),
    meta: { title: '订单详情', requiresAuth: true }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach(async (to, from, next) => {
  const userStore = useUserStore()
  // 每次路由切换时检查session
  await userStore.checkSession()
  
  if (to.meta.requiresAuth && !userStore.isLoggedIn) {
    // 显示登录模态框而不是跳转
    userStore.openLoginModal(to.fullPath)
    next(false) // 阻止导航
  } else if (to.meta.requiresAdmin && Number(userStore.role) !== 1) {
    // 确保role是数字类型进行比较，并显示错误提示
    const { ElMessage } = await import('element-plus')
    ElMessage.error('需要管理员权限')
    next({ name: 'Home' })
  } else {
    next()
  }
})

export default router

