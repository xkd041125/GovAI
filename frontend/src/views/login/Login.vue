<script setup>
import { reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { useUserStore } from '@/store/modules/user';
import { ElMessage } from 'element-plus';
import { User, Lock } from '@element-plus/icons-vue';

const router = useRouter();
const userStore = useUserStore();

const form = reactive({ username: '', password: '' });
const loading = ref(false);
const formRef = ref(null);

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
};

async function handleLogin() {
  const valid = await formRef.value.validate().catch(() => false);
  if (!valid) return;
  loading.value = true;
  try {
    await userStore.login(form);
    ElMessage.success('欢迎回来');
    const redirect = router.currentRoute.value.query.redirect || '/dashboard';
    router.push(redirect);
  } catch (e) {
    ElMessage.error(e.message || '登录失败');
  } finally {
    loading.value = false;
  }
}
</script>

<template>
  <div class="login-scene">
    <!-- 装饰背景 -->
    <div class="bg-ink"></div>

    <div class="login-container">
      <!-- 左侧品牌面板 -->
      <div class="brand-panel">
        <div class="brand-panel-inner">
          <div class="seal-large">政</div>
          <h1 class="brand-heading">浙江省公务员<br/>智能备考系统</h1>
          <p class="brand-desc">
            基于大语言模型与RAG技术的<br/>
            岗位推荐与智能备考平台
          </p>
        </div>
        <div class="brand-footer">
          <span>Graduation Project · 2026</span>
        </div>
      </div>

      <!-- 右侧登录表单 -->
      <div class="form-panel">
        <div class="form-inner">
          <h2 class="form-title">登录</h2>
          <p class="form-sub">使用您的账号登录系统</p>

          <el-form ref="formRef" :model="form" :rules="rules" @keyup.enter="handleLogin">
            <el-form-item prop="username">
              <el-input
                v-model="form.username"
                placeholder="用户名"
                size="large"
                :prefix-icon="User"
              />
            </el-form-item>
            <el-form-item prop="password">
              <el-input
                v-model="form.password"
                type="password"
                show-password
                placeholder="密码"
                size="large"
                :prefix-icon="Lock"
              />
            </el-form-item>
            <el-form-item>
              <el-button
                type="primary"
                size="large"
                style="width:100%;font-weight:600"
                :loading="loading"
                @click="handleLogin"
              >
                登 录
              </el-button>
            </el-form-item>
          </el-form>

          <div class="form-switch">
            还没有账号？<router-link to="/register" class="link">注册新账号</router-link>
          </div>

          <div class="demo-hint">
            <p>演示账号</p>
            <code>admin / admin123</code><span class="dot">·</span>
            <code>chen / chen123</code>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.login-scene {
  min-height: 100vh;
  display: grid;
  place-items: center;
  position: relative;
  background: var(--ink-900);
  overflow: hidden;
}

/* 水墨晕染背景 */
.bg-ink {
  position: absolute;
  inset: 0;
  background:
    radial-gradient(ellipse 70% 60% at 30% 50%, rgba(196, 77, 52, 0.12) 0%, transparent 60%),
    radial-gradient(ellipse 60% 50% at 75% 45%, rgba(44, 95, 124, 0.08) 0%, transparent 50%);
  pointer-events: none;
}

.login-container {
  position: relative;
  display: flex;
  width: 880px;
  min-height: 520px;
  border-radius: var(--radius-xl);
  overflow: hidden;
  box-shadow: 0 20px 60px rgba(0,0,0,0.3);
}

/* ---- 左侧品牌面板 ---- */
.brand-panel {
  flex: 1;
  background: linear-gradient(135deg, #1a1f2e 0%, #1e2838 100%);
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: 48px 40px;
  position: relative;
}

.brand-panel::before {
  content: '';
  position: absolute;
  inset: 0;
  background:
    repeating-linear-gradient(
      0deg,
      transparent,
      transparent 60px,
      rgba(255,255,255,0.015) 60px,
      rgba(255,255,255,0.015) 61px
    );
  pointer-events: none;
}

.brand-panel-inner {
  position: relative;
}

.seal-large {
  width: 72px;
  height: 72px;
  border: 3px solid var(--cinnabar);
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: var(--cinnabar);
  color: #fff;
  font-family: var(--font-display);
  font-size: 34px;
  font-weight: 900;
  margin-bottom: 28px;
}

.brand-heading {
  font-family: var(--font-display);
  font-size: 30px;
  font-weight: 900;
  color: #fff;
  line-height: 1.35;
  letter-spacing: 0.04em;
  margin-bottom: 16px;
}

.brand-desc {
  font-size: 14px;
  color: rgba(255,255,255,0.45);
  line-height: 1.8;
}

.brand-footer {
  position: absolute;
  bottom: 32px;
  left: 40px;
  font-size: 11px;
  color: rgba(255,255,255,0.2);
  letter-spacing: 0.04em;
}

/* ---- 右侧表单 ---- */
.form-panel {
  flex: 0 0 420px;
  background: var(--paper-white);
  display: flex;
  align-items: center;
  justify-content: center;
}

.form-inner {
  width: 320px;
}

.form-title {
  font-family: var(--font-display);
  font-size: 24px;
  font-weight: 700;
  color: var(--ink-900);
  margin-bottom: 4px;
}

.form-sub {
  font-size: 13px;
  color: var(--ink-300);
  margin-bottom: 32px;
}

.form-switch {
  text-align: center;
  font-size: 13px;
  color: var(--ink-300);
  margin: 20px 0;
}

.link {
  color: var(--cinnabar);
  font-weight: 600;
}

.demo-hint {
  text-align: center;
  padding: 14px;
  background: var(--paper-warm);
  border-radius: var(--radius-md);
  font-size: 12px;
  color: var(--ink-300);
}
.demo-hint p {
  margin-bottom: 4px;
}
.demo-hint code {
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--ink-900);
  background: transparent;
}
.dot {
  margin: 0 6px;
  color: #ccc;
}

@media (max-width: 900px) {
  .login-container {
    flex-direction: column;
    width: 90vw;
  }
  .brand-panel {
    padding: 32px 28px;
  }
  .brand-heading {
    font-size: 24px;
  }
  .form-panel {
    flex: 1;
  }
}
</style>
