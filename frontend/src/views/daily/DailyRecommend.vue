<script setup>
import { ref, onMounted } from 'vue';
import { getDailyRecommend } from '@/api/modules/daily';
import { ElMessage } from 'element-plus';
import { MagicStick, Reading, View, Collection, Link } from '@element-plus/icons-vue';

const loading = ref(true);
const data = ref(null);
const error = ref('');

const categoryColors = {
  '时政': '#c44d34',
  '经济': '#2563eb',
  '科技': '#8b5cf6',
  '文化': '#39b38f',
  '社会': '#f59e0b',
  '生态': '#059669'
};

onMounted(async () => {
  try {
    data.value = await getDailyRecommend();
  } catch (e) {
    error.value = e.message || '加载失败，请稍后重试';
    ElMessage.error('加载每日推荐失败');
  } finally {
    loading.value = false;
  }
});
</script>

<template>
  <div v-loading="loading" class="daily-page">
    <!-- 错误 -->
    <el-result v-if="error" icon="error" :title="error" />

    <template v-if="data">
      <!-- 页头 -->
      <div class="daily-header">
        <div class="header-left">
          <el-icon :size="24"><Reading /></el-icon>
          <h1>每日荐读</h1>
          <span class="header-date">{{ data.date }}</span>
        </div>
        <p class="header-sub">一日一成语，家事国事天下事</p>
      </div>

      <div class="daily-grid">
        <!-- 成语卡片 -->
        <div v-if="data.idiom" class="idiom-card">
          <div class="card-label">
            <el-icon><Collection /></el-icon> 每日成语
          </div>
          <div class="idiom-main">
            <div class="idiom-left">
              <div class="idiom-word">{{ data.idiom.word }}</div>
              <div class="idiom-pinyin">{{ data.idiom.pinyin }}</div>
              <div class="idiom-seal">典</div>
            </div>
            <div class="idiom-details">
              <div class="detail-item">
                <span class="detail-label">出处</span>
                <span class="detail-text">{{ data.idiom.source }}</span>
              </div>
              <div class="detail-item">
                <span class="detail-label">释义</span>
                <span class="detail-text">{{ data.idiom.meaning }}</span>
              </div>
              <div class="detail-item example">
                <span class="detail-label">例句</span>
                <span class="detail-text">"{{ data.idiom.example }}"</span>
              </div>
            </div>
          </div>
        </div>

        <!-- 热点区 -->
        <div class="hot-section">
          <div class="card-label">
            <el-icon><View /></el-icon> 时事热点
          </div>

          <div v-if="data.hotTopics?.length" class="topic-list">
            <div v-for="(topic, idx) in data.hotTopics" :key="idx" class="topic-card">
              <div class="topic-num">{{ idx + 1 }}</div>
              <div class="topic-body">
                <div class="topic-header">
                  <h3>
                    <a
                      v-if="topic.url"
                      :href="topic.url"
                      target="_blank"
                      rel="noopener noreferrer"
                      class="topic-link"
                      :title="'查看原文：' + topic.title"
                    >
                      {{ topic.title }}
                      <el-icon :size="13"><Link /></el-icon>
                    </a>
                    <span v-else>{{ topic.title }}</span>
                  </h3>
                  <div class="topic-meta">
                    <span v-if="topic.hot" class="topic-hot">🔥 {{ topic.hot }}</span>
                    <el-tag
                      size="small"
                      :color="categoryColors[topic.category] || '#607084'"
                      effect="dark"
                      round
                    >
                      {{ topic.category }}
                    </el-tag>
                  </div>
                </div>
                <p class="topic-summary">{{ topic.summary }}</p>
              </div>
            </div>
          </div>
          <el-empty v-else description="暂无热点" :image-size="60" />
        </div>
      </div>

      <!-- 底部提示 -->
      <div class="daily-footer">
        <el-icon><MagicStick /></el-icon>
        <span>内容由 AI 生成，每日凌晨自动更新</span>
      </div>
    </template>
  </div>
</template>

<style scoped>
.daily-page {
  max-width: 960px;
  margin: 0 auto;
}

/* ---- 页头 ---- */
.daily-header {
  text-align: center;
  padding: 16px 0 28px;
}
.header-left {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  color: var(--cinnabar);
}
.header-left h1 {
  font-family: var(--font-display);
  font-size: 28px;
  font-weight: 900;
  color: var(--ink-900);
}
.header-date {
  font-family: var(--font-mono);
  font-size: 13px;
  color: var(--ink-300);
  background: var(--paper-warm);
  padding: 2px 12px;
  border-radius: 999px;
}
.header-sub {
  margin-top: 6px;
  font-size: 13px;
  color: var(--ink-300);
  letter-spacing: 0.04em;
}

/* ---- 上下结构 ---- */
.daily-grid {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.card-label {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  font-weight: 700;
  text-transform: uppercase;
  letter-spacing: 0.06em;
  color: var(--ink-300);
  margin-bottom: 16px;
}

/* ---- 成语卡片 ---- */
.idiom-card {
  background: var(--paper-white);
  border: 1px solid var(--el-border-color);
  border-radius: var(--radius-lg);
  padding: 28px 28px 24px;
  position: relative;
  overflow: hidden;
}
.idiom-main {
  display: flex;
  gap: 32px;
  align-items: flex-start;
}
.idiom-left {
  flex-shrink: 0;
  width: 200px;
  text-align: center;
  padding: 16px 0;
  border-right: 1px dashed var(--el-border-color);
  position: relative;
}
.idiom-word {
  font-family: var(--font-display);
  font-size: 44px;
  font-weight: 900;
  color: var(--ink-900);
  letter-spacing: 0.08em;
  line-height: 1.1;
}
.idiom-pinyin {
  font-size: 13px;
  color: var(--ink-300);
  margin-top: 6px;
  font-family: var(--font-mono);
}

/* 印章装饰 */
.idiom-seal {
  position: absolute;
  top: 8px;
  right: 8px;
  width: 40px;
  height: 40px;
  border: 2px solid var(--cinnabar);
  border-radius: 50%;
  display: grid;
  place-items: center;
  color: var(--cinnabar);
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 900;
  opacity: 0.3;
  transform: rotate(15deg);
}

.idiom-details {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.detail-item {
  padding: 12px 14px;
  background: var(--paper-warm);
  border-radius: var(--radius-md);
  border-left: 3px solid var(--cinnabar);
}
.detail-item.example {
  border-left-color: var(--bamboo);
}
.detail-label {
  font-size: 11px;
  font-weight: 700;
  color: var(--ink-300);
  text-transform: uppercase;
  letter-spacing: 0.04em;
  display: block;
  margin-bottom: 4px;
}
.detail-text {
  font-size: 14px;
  color: var(--ink-700);
  line-height: 1.75;
}

/* ---- 热点区 ---- */
.hot-section {
  background: var(--paper-white);
  border: 1px solid var(--el-border-color);
  border-radius: var(--radius-lg);
  padding: 28px;
}
.topic-list {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 16px;
}
.topic-card {
  display: flex;
  gap: 14px;
  padding: 16px;
  background: var(--paper-warm);
  border-radius: var(--radius-md);
  transition: box-shadow 0.2s;
}
.topic-card:hover {
  box-shadow: var(--shadow-sm);
}
.topic-num {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: var(--cinnabar);
  color: #fff;
  display: grid;
  place-items: center;
  font-weight: 700;
  font-size: 14px;
  flex-shrink: 0;
}
.topic-body {
  flex: 1;
  min-width: 0;
}
.topic-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 6px;
}
.topic-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}
.topic-hot {
  font-size: 11px;
  color: var(--ink-300);
  font-family: var(--font-mono);
  white-space: nowrap;
}
.topic-header h3 {
  font-size: 15px;
  font-weight: 700;
  color: var(--ink-900);
  line-height: 1.4;
}
.topic-link {
  color: var(--ink-900);
  text-decoration: none;
  display: inline-flex;
  align-items: center;
  gap: 4px;
  transition: color 0.2s;
}
.topic-link:hover {
  color: var(--cinnabar);
}
.topic-link .el-icon {
  opacity: 0;
  transition: opacity 0.2s;
  flex-shrink: 0;
}
.topic-link:hover .el-icon {
  opacity: 1;
}
.topic-summary {
  font-size: 13px;
  color: var(--ink-300);
  line-height: 1.7;
}

/* ---- 底部 ---- */
.daily-footer {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  margin-top: 28px;
  padding: 12px;
  font-size: 12px;
  color: var(--ink-300);
}

/* 响应式 */
@media (max-width: 768px) {
  .idiom-main {
    flex-direction: column;
    gap: 16px;
  }
  .idiom-left {
    width: 100%;
    border-right: none;
    border-bottom: 1px dashed var(--el-border-color);
    padding-bottom: 16px;
  }
  .idiom-word {
    font-size: 36px;
  }
  .topic-list {
    grid-template-columns: 1fr;
  }
}
</style>
