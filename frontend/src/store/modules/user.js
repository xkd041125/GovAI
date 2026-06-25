import { defineStore } from 'pinia';
import { ref, computed } from 'vue';
import { login as loginApi, register as registerApi } from '@/api/modules/auth';
import { getProfile } from '@/api/modules/user';
import { ElMessage } from 'element-plus';

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '');
  const refreshToken = ref(localStorage.getItem('refreshToken') || '');
  const userInfo = ref(null);

  const isLoggedIn = computed(() => !!token.value);
  const isAdmin = computed(() => userInfo.value?.role === 'ADMIN');
  const username = computed(() => userInfo.value?.username || '');

  async function login(credentials) {
    const res = await loginApi(credentials);
    token.value = res.accessToken;
    refreshToken.value = res.refreshToken;
    userInfo.value = { id: res.userId, username: res.username, role: res.role, realName: res.realName };
    localStorage.setItem('token', res.accessToken);
    localStorage.setItem('refreshToken', res.refreshToken);
    localStorage.setItem('userRole', res.role);
    // 登录响应不含 avatarUrl，需拉取完整资料以展示头像等信息
    fetchUserInfo().catch(() => {});
    return res;
  }

  async function register(data) {
    const res = await registerApi(data);
    token.value = res.accessToken;
    refreshToken.value = res.refreshToken;
    userInfo.value = { id: res.userId, username: res.username, role: res.role, realName: res.realName };
    localStorage.setItem('token', res.accessToken);
    localStorage.setItem('refreshToken', res.refreshToken);
    localStorage.setItem('userRole', res.role);
    // 注册响应不含 avatarUrl，需拉取完整资料以展示头像等信息
    fetchUserInfo().catch(() => {});
    return res;
  }

  async function fetchUserInfo() {
    try {
      const profile = await getProfile();
      userInfo.value = {
        id: profile.id,
        username: profile.username,
        role: profile.role,
        realName: profile.realName,
        avatarUrl: profile.avatarUrl
      };
      localStorage.setItem('userRole', profile.role);
    } catch (e) {
      ElMessage.error('获取用户信息失败，请刷新重试');
      console.error('fetchUserInfo error:', e);
    }
  }

  function logout() {
    token.value = '';
    refreshToken.value = '';
    userInfo.value = null;
    localStorage.clear();
    ElMessage.success('已退出登录');
  }

  return { token, refreshToken, userInfo, isLoggedIn, isAdmin, username, login, register, fetchUserInfo, logout };
});
