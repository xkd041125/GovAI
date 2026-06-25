<script setup>
import { useRouter } from 'vue-router';
const router = useRouter();
</script>

<template>
  <div class="not-found">
    <div class="nf-code">404</div>
    <h1>页面不存在</h1>
    <p>您访问的页面可能已被移除或地址输入有误</p>
    <el-button type="primary" size="large" @click="router.push('/dashboard')">返回首页</el-button>
  </div>
</template>

<style scoped>
.not-found {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: var(--paper);
  text-align: center;
  gap: 12px;
}
.nf-code {
  font-family: var(--font-display);
  font-size: 96px;
  font-weight: 900;
  color: var(--cinnabar);
  opacity: 0.3;
  line-height: 1;
}
h1 {
  font-family: var(--font-display);
  font-size: 24px;
  color: var(--ink-700);
}
p {
  color: var(--ink-300);
  margin-bottom: 16px;
}
</style>
