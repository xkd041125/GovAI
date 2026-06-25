import axios from 'axios';
import { ElMessage } from 'element-plus';
import router from '@/router';

const service = axios.create({
  baseURL: import.meta.env.VITE_API_BASE || '/api',
  timeout: 120000  // 增至120秒，AI调用可能较慢
});

service.interceptors.request.use(
  config => {
    const token = localStorage.getItem('token');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  error => Promise.reject(error)
);

service.interceptors.response.use(
  response => {
    const res = response.data;
    if (res.code !== 200) {
      ElMessage.error(res.message || '请求失败');
      return Promise.reject(new Error(res.message || '请求失败'));
    }
    return res.data;
  },
  async error => {
    if (error.response?.status === 401) {
      const refreshToken = localStorage.getItem('refreshToken');
      if (refreshToken && !error.config._retry) {
        error.config._retry = true;
        try {
          // 使用原始 axios 避免循环依赖（auth 模块依赖 request 实例）
          const res = await axios.post(
            `${import.meta.env.VITE_API_BASE || '/api'}/auth/refresh`,
            { refreshToken }
          );
          if (res.data.code === 200) {
            const data = res.data.data;
            localStorage.setItem('token', data.accessToken);
            localStorage.setItem('refreshToken', data.refreshToken);
            error.config.headers.Authorization = `Bearer ${data.accessToken}`;
            return service(error.config);
          }
        } catch (e) {
          ElMessage.error('登录已过期，请重新登录');
        }
      }
      localStorage.clear();
      router.push('/login');
      return Promise.reject(error);
    }
    ElMessage.error(error.response?.data?.message || error.message || '网络错误');
    return Promise.reject(error);
  }
);

export default service;
