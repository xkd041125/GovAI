import { createRouter, createWebHistory } from 'vue-router';
import { ElMessage } from 'element-plus';

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/Login.vue'),
    meta: { requiresAuth: false, layout: 'blank', title: '登录' }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/login/Register.vue'),
    meta: { requiresAuth: false, layout: 'blank', title: '注册' }
  },
  {
    path: '/',
    component: () => import('@/layouts/MainLayout.vue'),
    meta: { requiresAuth: true },
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/Dashboard.vue'),
        meta: { title: '备考工作台', icon: 'Odometer' }
      },
      {
        path: 'profile',
        name: 'ProfileEdit',
        component: () => import('@/views/profile/ProfileEdit.vue'),
        meta: { title: '个人画像', icon: 'User' }
      },
      {
        path: 'recommend',
        name: 'PositionRecommend',
        component: () => import('@/views/recommend/PositionRecommend.vue'),
        meta: { title: '岗位推荐', icon: 'TrophyBase' }
      },
      {
        path: 'recommend/:id',
        name: 'PositionDetail',
        component: () => import('@/views/recommend/PositionDetail.vue'),
        meta: { title: '岗位详情', hidden: true }
      },
      {
        path: 'analysis',
        name: 'DataAnalysis',
        component: () => import('@/views/analysis/DataAnalysis.vue'),
        meta: { title: '数据分析', icon: 'DataAnalysis' }
      },
      {
        path: 'chat',
        name: 'PolicyChat',
        component: () => import('@/views/chat/PolicyChat.vue'),
        meta: { title: 'AI助手', icon: 'ChatDotSquare' }
      },
      {
        path: 'interview',
        name: 'InterviewPage',
        component: () => import('@/views/interview/InterviewPage.vue'),
        meta: { title: 'AI面试', icon: 'Microphone' }
      },
      {
        path: 'practice',
        name: 'PracticePage',
        component: () => import('@/views/practice/PracticePage.vue'),
        meta: { title: '刷题错题', icon: 'Notebook' }
      },
      {
        path: 'study-plan',
        name: 'StudyPlan',
        component: () => import('@/views/plan/StudyPlan.vue'),
        meta: { title: '学习计划', icon: 'Calendar' }
      },
      {
        path: 'daily',
        name: 'DailyRecommend',
        component: () => import('@/views/daily/DailyRecommend.vue'),
        meta: { title: '每日荐读', icon: 'Reading' }
      },
      {
        path: 'admin',
        name: 'AdminDashboard',
        component: () => import('@/views/admin/AdminDashboard.vue'),
        meta: { title: '管理后台', icon: 'Setting', role: 'ADMIN' }
      },
      {
        path: 'admin/positions',
        name: 'PositionManage',
        component: () => import('@/views/admin/PositionManage.vue'),
        meta: { title: '岗位管理', role: 'ADMIN' }
      },
      {
        path: 'admin/questions',
        name: 'QuestionManage',
        component: () => import('@/views/admin/QuestionManage.vue'),
        meta: { title: '题库管理', role: 'ADMIN' }
      },
      {
        path: 'admin/policies',
        name: 'PolicyManage',
        component: () => import('@/views/admin/PolicyManage.vue'),
        meta: { title: '文档管理', role: 'ADMIN' }
      },
      {
        path: 'admin/users',
        name: 'UserManage',
        component: () => import('@/views/admin/UserManage.vue'),
        meta: { title: '用户管理', role: 'ADMIN' }
      }
    ]
  },
  // 404 兜底路由
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: () => import('@/views/NotFound.vue'),
    meta: { requiresAuth: false, layout: 'blank', title: '页面不存在' }
  }
];

const router = createRouter({
  history: createWebHistory(),
  routes
});

router.beforeEach((to, from, next) => {
  // 延迟加载 store 避免循环依赖
  const token = localStorage.getItem('token');
  const userRole = localStorage.getItem('userRole');

  if (to.meta.requiresAuth !== false && !token) {
    ElMessage.warning('请先登录');
    return next({ path: '/login', query: { redirect: to.fullPath } });
  }

  if (to.meta.role === 'ADMIN' && userRole !== 'ADMIN') {
    ElMessage.error('无权限访问管理后台');
    return next({ path: '/dashboard' });
  }

  if ((to.path === '/login' || to.path === '/register') && token) {
    return next({ path: '/dashboard' });
  }

  next();
});

router.afterEach((to) => {
  document.title = to.meta.title ? `${to.meta.title} - 在浙上岸` : '在浙上岸 · 浙江省公务员智能备考平台';
});

export default router;
