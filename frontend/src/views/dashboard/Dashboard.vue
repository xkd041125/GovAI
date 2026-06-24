<script setup>
import { ref, onMounted } from 'vue';
import * as userApi from '@/api/modules/user';
import { useRouter } from 'vue-router';

const router = useRouter();
const loading = ref(true);
const dashboard = ref(null);
const error = ref('');

onMounted(async () => {
  try {
    dashboard.value = await userApi.getDashboard();
  } catch (e) {
    error.value = e.message;
  } finally {
    loading.value = false;
  }
});
</script>

<template>
  <div v-loading="loading" class="dashboard">
    <el-result v-if="error" icon="error" :title="error" />

    <template v-if="dashboard">
      <!-- 四张核心指标卡 -->
      <div class="stat-row">
        <div v-for="(stat, i) in dashboard.stats" :key="stat.label" class="stat-card" :style="{ animationDelay: `${i * 0.08}s` }">
          <div class="stat-label">{{ stat.label }}</div>
          <div class="stat-value">
            <span class="stat-number">{{ stat.value }}</span>
            <span class="stat-unit">{{ stat.unit }}</span>
          </div>
        </div>
      </div>

      <!-- 双栏 -->
      <div class="grid-2col">
        <!-- 今日任务 -->
        <div class="panel">
          <div class="panel-head">
            <h2>今日备考任务</h2>
          </div>
          <div class="panel-body">
            <div v-for="(task, idx) in dashboard.tasks" :key="`task-${idx}`" class="task-item">
              <span class="task-num">{{ idx + 1 }}</span>
              <span>{{ task }}</span>
            </div>
          </div>
        </div>

        <!-- 高匹配岗位 -->
        <div class="panel">
          <div class="panel-head">
            <h2>高匹配岗位</h2>
            <el-button text type="primary" size="small" @click="router.push('/recommend')">查看全部 &rarr;</el-button>
          </div>
          <div class="panel-body">
            <div v-if="dashboard.topPositions?.length">
              <div v-for="item in dashboard.topPositions" :key="item.id" class="posi-row">
                <div class="posi-info">
                  <div class="posi-name">{{ item.name }}</div>
                  <div class="posi-meta">{{ item.department }} · {{ item.city }}</div>
                </div>
                <div class="score-badge">{{ item.score }}<span>分</span></div>
              </div>
            </div>
            <el-empty v-else description="暂无推荐数据" :image-size="80" />
          </div>
        </div>
      </div>
    </template>
  </div>
</template>

<style scoped>
.dashboard {
  max-width: 1100px;
}

/* ---- 指标卡 ---- */
.stat-row {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  margin-bottom: 28px;
}

.stat-card {
  background: var(--paper-white);
  border: 1px solid var(--el-border-color);
  border-radius: var(--radius-lg);
  padding: 24px;
  animation: fadeInUp 0.5s var(--ease-out) both;
}

.stat-label {
  font-size: var(--text-xs);
  color: var(--ink-300);
  letter-spacing: 0.04em;
  margin-bottom: 12px;
}

.stat-value {
  display: flex;
  align-items: baseline;
  gap: 4px;
}

.stat-number {
  font-family: var(--font-display);
  font-size: var(--text-3xl);
  font-weight: 900;
  color: var(--ink-900);
  line-height: 1;
}

.stat-unit {
  font-size: var(--text-sm);
  color: var(--ink-300);
}

/* ---- 面板 ---- */
.grid-2col {
  display: grid;
  grid-template-columns: 1.2fr 0.9fr;
  gap: 20px;
}

.panel {
  background: var(--paper-white);
  border: 1px solid var(--el-border-color);
  border-radius: var(--radius-lg);
  overflow: hidden;
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20px 24px 0;
  margin-bottom: 4px;
}

.panel-head h2 {
  font-size: var(--text-lg);
  font-weight: 700;
}

.panel-body {
  padding: 8px 24px 20px;
}

/* ---- 任务列表 ---- */
.task-item {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 12px 0;
  border-bottom: 1px solid var(--el-border-color);
  font-size: 14px;
}

.task-item:last-child {
  border-bottom: none;
}

.task-num {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background: var(--paper-warm);
  color: var(--cinnabar);
  font-weight: 700;
  font-size: 12px;
  display: grid;
  place-items: center;
  flex-shrink: 0;
}

/* ---- 岗位行 ---- */
.posi-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 0;
  border-bottom: 1px solid var(--el-border-color);
}

.posi-row:last-child {
  border-bottom: none;
}

.posi-name {
  font-weight: 600;
  font-size: 14px;
  margin-bottom: 2px;
}

.posi-meta {
  font-size: 12px;
  color: var(--ink-300);
}

.score-badge {
  width: 52px;
  height: 52px;
  border-radius: 50%;
  border: 2px solid var(--bamboo);
  background: var(--bamboo-light);
  color: var(--bamboo);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  font-family: var(--font-display);
  font-size: 20px;
  font-weight: 900;
  line-height: 1;
  flex-shrink: 0;
}

.score-badge span {
  font-size: 10px;
  font-weight: 400;
  font-family: var(--font-body);
}

@keyframes fadeInUp {
  from { opacity: 0; transform: translateY(12px); }
  to   { opacity: 1; transform: translateY(0); }
}

@media (max-width: 860px) {
  .stat-row {
    grid-template-columns: repeat(2, 1fr);
  }
  .grid-2col {
    grid-template-columns: 1fr;
  }
}
</style>
