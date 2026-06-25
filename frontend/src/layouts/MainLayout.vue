<script setup>
import { computed, onMounted } from 'vue';
import { useRouter, useRoute } from 'vue-router';
import { useUserStore } from '@/store/modules/user';

const router = useRouter();
const route = useRoute();
const userStore = useUserStore();

// 刷新后恢复用户信息（token还在但内存中的userInfo丢了）
onMounted(async () => {
  if (!userStore.userInfo && userStore.isLoggedIn) {
    await userStore.fetchUserInfo();
  }
});

// 头像完整URL（后端返回 /uploads/... 需拼接 baseUrl）
const avatarFullUrl = computed(() => {
  const url = userStore.userInfo?.avatarUrl;
  if (!url) return '';
  if (url.startsWith('http') || url.startsWith('data:')) return url;
  const apiBase = (import.meta.env.VITE_API_BASE || '/api').replace(/\/api$/, '');
  return apiBase + url;
});

const navItems = [
  { path: '/dashboard',  title: '备考工作台', icon: 'HomeFilled' },
  { path: '/profile',    title: '个人信息',   icon: 'User' },
  { path: '/recommend',  title: '岗位推荐',   icon: 'Aim' },
  { path: '/analysis',   title: '数据分析',   icon: 'TrendCharts' },
  { path: '/chat',       title: '政策问答',   icon: 'ChatLineSquare' },
  { path: '/interview',  title: 'AI 面试',    icon: 'Mic' },
  { path: '/practice',   title: '刷题错题',   icon: 'EditPen' },
  { path: '/study-plan', title: '学习计划',   icon: 'Calendar' },
  { path: '/daily',      title: '每日荐读',   icon: 'Reading' },
];

const adminItems = [
  { path: '/admin',            title: '后台概览', icon: 'DataBoard' },
  { path: '/admin/positions',  title: '岗位管理', icon: 'Briefcase' },
  { path: '/admin/questions',  title: '题库管理', icon: 'Document' },
  { path: '/admin/policies',   title: '文档管理', icon: 'Files' },
  { path: '/admin/users',      title: '用户管理', icon: 'UserFilled' },
];

const currentPath = computed(() => route.path);

function go(path) { router.push(path); }
function handleLogout() { userStore.logout(); router.push('/login'); }
</script>

<template>
  <div class="app-shell">
    <!-- 侧边栏 — 墨色底 -->
    <aside class="sidebar">
      <!-- 品牌区 -->
      <div class="brand" @click="go('/dashboard')">
        <div class="seal-mark">
          <span>政</span>
        </div>
        <div class="brand-text">
          <span class="brand-name">在浙上岸</span>
          <span class="brand-sub">浙江省考智能备考平台</span>
        </div>
      </div>

      <!-- 主导航 -->
      <nav class="nav-section">
        <div class="nav-label">主菜单</div>
        <div
          v-for="item in navItems"
          :key="item.path"
          :class="['nav-item', { active: currentPath === item.path || currentPath.startsWith(item.path + '/') }]"
          @click="go(item.path)"
        >
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.title }}</span>
        </div>
      </nav>

      <!-- 管理导航 -->
      <nav v-if="userStore.isAdmin" class="nav-section">
        <div class="nav-label">管理后台</div>
        <div
          v-for="item in adminItems"
          :key="item.path"
          :class="['nav-item', { active: currentPath === item.path || currentPath.startsWith(item.path + '/') }]"
          @click="go(item.path)"
        >
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.title }}</span>
        </div>
      </nav>

      <!-- 底部用户区 -->
      <div class="sidebar-footer">
        <div class="user-chip">
          <span class="user-avatar">
            <img
              v-if="avatarFullUrl"
              :src="avatarFullUrl"
              alt="头像"
              class="user-avatar-img"
            />
            <template v-else>
              {{ (userStore.userInfo?.realName || userStore.username || '?').charAt(0) }}
            </template>
          </span>
          <span class="user-name">{{ userStore.userInfo?.realName || userStore.username }}</span>
        </div>
        <el-button text class="logout-btn" @click="handleLogout">退出</el-button>
      </div>
    </aside>

    <!-- 主内容区 -->
    <div class="main-area">
      <header class="topbar">
        <div>
          <span class="topbar-eyebrow">Graduation Project &nbsp;·&nbsp; 2026</span>
          <h1 class="topbar-title">在浙上岸 · 浙江省公务员智能备考平台</h1>
        </div>
      </header>
      <main class="content">
        <router-view v-slot="{ Component }">
          <component :is="Component" :key="$route.fullPath" />
        </router-view>
      </main>
    </div>
  </div>
</template>

<style scoped>
/* ---- Shell ---- */
.app-shell {
  display: flex;
  min-height: 100vh;
  background: var(--paper);
}

/* ---- Sidebar ---- */
.sidebar {
  width: 240px;
  flex-shrink: 0;
  background: var(--ink-900);
  display: flex;
  flex-direction: column;
  padding: 0;
  position: sticky;
  top: 0;
  height: 100vh;
  overflow-y: auto;
}

.brand {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 28px 20px 20px;
  cursor: pointer;
}

.seal-mark {
  width: 44px;
  height: 44px;
  border: 2px solid var(--cinnabar);
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: var(--cinnabar);
  color: #fff;
  font-family: var(--font-display);
  font-size: 20px;
  font-weight: 900;
  flex-shrink: 0;
}

.brand-text {
  display: flex;
  flex-direction: column;
}
.brand-name {
  font-size: 17px;
  font-weight: 700;
  color: #fff;
  letter-spacing: 0.04em;
  font-family: var(--font-display);
}
.brand-sub {
  font-size: 11px;
  color: var(--ink-300);
  margin-top: 2px;
}

/* ---- Nav ---- */
.nav-section {
  padding: 8px 12px;
}
.nav-label {
  font-size: 10px;
  text-transform: uppercase;
  letter-spacing: 0.08em;
  color: var(--ink-300);
  padding: 16px 8px 8px;
  font-weight: 600;
}
.nav-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 11px 14px;
  border-radius: var(--radius-md);
  color: var(--ink-100);
  cursor: pointer;
  font-size: 14px;
  transition: all var(--duration-fast) var(--ease-out);
  margin-bottom: 2px;
}
.nav-item:hover {
  background: var(--ink-800);
  color: #fff;
}
.nav-item.active {
  background: var(--ink-700);
  color: #fff;
  font-weight: 600;
  box-shadow: inset 3px 0 0 var(--cinnabar);
}
.nav-item .el-icon {
  font-size: 18px;
  width: 20px;
}

/* ---- Sidebar Footer ---- */
.sidebar-footer {
  margin-top: auto;
  padding: 16px 20px;
  border-top: 1px solid var(--ink-700);
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.user-chip {
  display: flex;
  align-items: center;
  gap: 10px;
}
.user-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: var(--cinnabar);
  color: #fff;
  display: grid;
  place-items: center;
  font-size: 13px;
  font-weight: 700;
  overflow: hidden;
}
.user-avatar-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: 50%;
}
.user-name {
  color: var(--ink-100);
  font-size: 13px;
}
.logout-btn {
  color: var(--ink-300) !important;
  font-size: 12px;
}
.logout-btn:hover {
  color: var(--cinnabar) !important;
}

/* ---- Topbar ---- */
.main-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}
.topbar {
  background: var(--paper-white);
  border-bottom: 1px solid var(--el-border-color);
  padding: 20px 32px;
  flex-shrink: 0;
}
.topbar-eyebrow {
  font-size: 11px;
  color: var(--ink-300);
  text-transform: uppercase;
  letter-spacing: 0.06em;
}
.topbar-title {
  font-size: 20px;
  font-weight: 700;
  color: var(--ink-900);
  margin-top: 4px;
  font-family: var(--font-display);
}

/* ---- Content ---- */
.content {
  flex: 1;
  padding: 28px 32px;
  overflow-y: auto;
}

/* ---- Page Transition ---- */
.page-fade-enter-active,
.page-fade-leave-active {
  transition: opacity var(--duration-normal) var(--ease-out);
}
.page-fade-enter-from,
.page-fade-leave-to {
  opacity: 0;
}
</style>
