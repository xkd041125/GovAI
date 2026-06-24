<script setup>
import { reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { useUserStore } from '@/store/modules/user';
import { ElMessage } from 'element-plus';

const router = useRouter();
const userStore = useUserStore();

const form = reactive({
  username: '', password: '', confirmPassword: '', phone: '', realName: ''
});
const loading = ref(false);
const formRef = ref(null);

const validatePass = (rule, value, callback) => {
  if (value !== form.password) {
    callback(new Error('两次密码不一致'));
  } else {
    callback();
  }
};

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }, { min: 3, max: 50, message: '3-50个字符', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }, { min: 6, message: '至少6个字符', trigger: 'blur' }],
  confirmPassword: [{ required: true, message: '请确认密码', trigger: 'blur' }, { validator: validatePass, trigger: 'blur' }]
};

async function handleRegister() {
  const valid = await formRef.value.validate().catch(() => false);
  if (!valid) return;
  loading.value = true;
  try {
    await userStore.register({
      username: form.username,
      password: form.password,
      phone: form.phone,
      realName: form.realName
    });
    ElMessage.success('注册成功');
    router.push('/dashboard');
  } catch (e) {
    ElMessage.error(e.message || '注册失败');
  } finally {
    loading.value = false;
  }
}
</script>

<template>
  <div class="login-scene">
    <div class="bg-ink"></div>
    <div class="login-container">
      <div class="brand-panel">
        <div class="brand-panel-inner">
          <div class="seal-large">政</div>
          <h1 class="brand-heading">加入我们</h1>
          <p class="brand-desc">
            创建账号，开启您的<br/>浙江省考智能备考之旅
          </p>
        </div>
        <div class="brand-footer">
          <span>Graduation Project · 2026</span>
        </div>
      </div>

      <div class="form-panel">
        <div class="form-inner">
          <h2 class="form-title">注册</h2>
          <p class="form-sub">填写信息创建新账号</p>

          <el-form ref="formRef" :model="form" :rules="rules">
            <el-form-item prop="username">
              <el-input v-model="form.username" placeholder="用户名（3-50个字符）" size="large" autocomplete="username" maxlength="50" />
            </el-form-item>
            <el-form-item prop="password">
              <el-input v-model="form.password" type="password" show-password placeholder="密码（至少6个字符）" size="large" />
            </el-form-item>
            <el-form-item prop="confirmPassword">
              <el-input v-model="form.confirmPassword" type="password" show-password placeholder="确认密码" size="large" />
            </el-form-item>
            <el-form-item prop="realName">
              <el-input v-model="form.realName" placeholder="真实姓名（选填）" size="large" autocomplete="name" maxlength="50" />
            </el-form-item>
            <el-form-item prop="phone">
              <el-input v-model="form.phone" placeholder="手机号（选填）" size="large" autocomplete="tel" maxlength="20" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" size="large" style="width:100%;font-weight:600" :loading="loading" @click="handleRegister">
                注 册
              </el-button>
            </el-form-item>
          </el-form>

          <div class="form-switch">
            已有账号？<router-link to="/login" class="link">去登录</router-link>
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
.bg-ink {
  position: absolute;
  inset: 0;
  background:
    radial-gradient(ellipse 70% 60% at 30% 50%, rgba(196, 77, 52, 0.12) 0%, transparent 60%),
    radial-gradient(ellipse 60% 50% at 75% 45%, rgba(74, 140, 111, 0.08) 0%, transparent 50%);
  pointer-events: none;
}
.login-container {
  position: relative;
  display: flex;
  width: 880px;
  min-height: 580px;
  border-radius: var(--radius-xl);
  overflow: hidden;
  box-shadow: 0 20px 60px rgba(0,0,0,0.3);
}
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
  background: repeating-linear-gradient(0deg, transparent, transparent 60px, rgba(255,255,255,0.015) 60px, rgba(255,255,255,0.015) 61px);
  pointer-events: none;
}
.brand-panel-inner { position: relative; }
.seal-large {
  width: 72px; height: 72px;
  border: 3px solid var(--bamboo);
  border-radius: 50%;
  display: grid; place-items: center;
  background: var(--bamboo);
  color: #fff;
  font-family: var(--font-display);
  font-size: 34px; font-weight: 900;
  margin-bottom: 28px;
}
.brand-heading {
  font-family: var(--font-display);
  font-size: 30px; font-weight: 900;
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
  position: absolute; bottom: 32px; left: 40px;
  font-size: 11px;
  color: rgba(255,255,255,0.2);
  letter-spacing: 0.04em;
}
.form-panel {
  flex: 0 0 420px;
  background: var(--paper-white);
  display: flex; align-items: center; justify-content: center;
}
.form-inner { width: 320px; }
.form-title {
  font-family: var(--font-display);
  font-size: 24px; font-weight: 700;
  color: var(--ink-900);
  margin-bottom: 4px;
}
.form-sub {
  font-size: 13px;
  color: var(--ink-300);
  margin-bottom: 28px;
}
.form-switch {
  text-align: center;
  font-size: 13px;
  color: var(--ink-300);
  margin-top: 20px;
}
.link { color: var(--cinnabar); font-weight: 600; }
@media (max-width: 900px) {
  .login-container { flex-direction: column; width: 90vw; }
  .brand-panel { padding: 32px 28px; }
  .brand-heading { font-size: 24px; }
  .form-panel { flex: 1; }
}
</style>
