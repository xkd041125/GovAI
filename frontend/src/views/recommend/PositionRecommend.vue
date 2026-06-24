<script setup>
import { ref } from 'vue';
import { recommend } from '@/api/modules/recommendation';
import { useProfileStore } from '@/store/modules/profile';
import { ElMessage } from 'element-plus';

const profileStore = useProfileStore();
const loading = ref(false);
const result = ref(null);

async function runRecommend() {
  loading.value = true;
  try { result.value = await recommend(profileStore.toRequest()); }
  catch (e) { ElMessage.error(e.message || '推荐失败'); result.value = null; }
  finally { loading.value = false; }
}

function riskType(risk) {
  const map = { '较低': 'success', '中等': 'warning', '较高': 'danger', '极高': 'danger' };
  return map[risk] || 'info';
}

function scoreColor(s) {
  if (s >= 80) return 'var(--bamboo)';
  if (s >= 60) return 'var(--mineral)';
  if (s >= 40) return 'var(--gold)';
  return 'var(--cinnabar)';
}
</script>

<template>
  <div class="recommend-page">
    <!-- 画像卡片 -->
    <div class="panel profile-panel">
      <div class="panel-head">
        <h2>个人报考画像</h2>
        <el-button type="primary" :loading="loading" @click="runRecommend">开始推荐</el-button>
      </div>
      <div class="profile-tags">
        <span v-for="item in [
          {l:'专业',v:profileStore.major},{l:'学历',v:profileStore.education},
          {l:'政治面貌',v:profileStore.politicalStatus},{l:'英语',v:profileStore.englishLevel},
          {l:'意向地区',v:profileStore.targetCity}
        ]" :key="item.l" class="p-tag">
          <em>{{ item.l }}</em>{{ item.v }}
        </span>
      </div>
    </div>

    <el-empty v-if="!result && !loading" description='点击 "开始推荐" 查看匹配岗位' :image-size="100" />

    <template v-if="result">
      <el-tabs>
        <el-tab-pane :label="`可报考 (${result.eligible?.length || 0})`">
          <div class="posi-grid">
            <div v-for="item in result.eligible" :key="item.id" class="posi-card">
              <div class="posi-top">
                <div class="posi-info">
                  <h3>{{ item.positionName }}</h3>
                  <p class="posi-dept">{{ item.department }} · {{ item.city }}</p>
                </div>
                <div class="seal-score-sm" :style="{ borderColor: scoreColor(item.score), color: scoreColor(item.score) }">
                  {{ item.score }}
                </div>
              </div>
              <p class="posi-desc" v-if="item.description">{{ item.description }}</p>
              <div class="posi-tags">
                <el-tag size="small">{{ item.educationRequirement }}</el-tag>
                <el-tag size="small" type="info">招 {{ item.recruitNum }} 人</el-tag>
                <el-tag size="small" type="info">报录比 {{ item.ratio }}:1</el-tag>
                <el-tag size="small" :type="riskType(item.risk)">风险 {{ item.risk }}</el-tag>
              </div>
              <ul class="reason-list">
                <li v-for="r in item.reasons" :key="r">{{ r }}</li>
              </ul>
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane v-if="result.ineligible?.length" :label="`不可报考 (${result.ineligible.length})`">
          <div class="posi-grid">
            <div v-for="item in result.ineligible" :key="item.id" class="posi-card muted">
              <div class="posi-top">
                <div>
                  <h3>{{ item.positionName }}</h3>
                  <p class="posi-dept">{{ item.department }} · {{ item.city }}</p>
                </div>
                <div class="seal-score-sm muted-seal">{{ item.score }}</div>
              </div>
              <div class="posi-tags">
                <el-tag v-for="r in item.reasons" :key="r" size="small" type="danger">{{ r }}</el-tag>
              </div>
            </div>
          </div>
        </el-tab-pane>
      </el-tabs>
    </template>
  </div>
</template>

<style scoped>
.recommend-page { max-width: 1100px; }

.panel {
  background: var(--paper-white);
  border: 1px solid var(--el-border-color);
  border-radius: var(--radius-lg);
}
.panel-head {
  display: flex; align-items: center; justify-content: space-between;
  padding: 20px 24px 0; margin-bottom: 4px;
}
.panel-head h2 { font-size: var(--text-lg); font-weight: 700; }

.profile-panel { margin-bottom: 20px; padding-bottom: 20px; }
.profile-tags {
  display: flex; flex-wrap: wrap; gap: 8px;
  padding: 8px 24px 0;
}
.p-tag {
  padding: 6px 14px;
  background: var(--paper-warm);
  border-radius: 999px;
  font-size: 13px;
  color: var(--ink-700);
}
.p-tag em {
  font-style: normal; color: var(--ink-300); margin-right: 6px; font-size: 11px;
}

.posi-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 14px; margin-top: 16px;
}

.posi-card {
  background: var(--paper-white);
  border: 1px solid var(--el-border-color);
  border-radius: var(--radius-lg);
  padding: 20px 24px;
  transition: box-shadow var(--duration-fast) var(--ease-out);
}
.posi-card:hover { box-shadow: var(--shadow-md); }
.posi-card.muted { opacity: 0.65; background: var(--paper-warm); }

.posi-top {
  display: flex; justify-content: space-between;
  align-items: flex-start; gap: 16px;
  margin-bottom: 8px;
}
.posi-top h3 { font-size: 16px; font-weight: 700; }
.posi-dept { font-size: 13px; color: var(--ink-300); margin-top: 2px; }

.seal-score-sm {
  width: 52px; height: 52px;
  border-radius: 50%;
  border: 2px solid var(--bamboo);
  display: grid; place-items: center;
  font-family: var(--font-display);
  font-size: 22px; font-weight: 900;
  flex-shrink: 0;
}
.muted-seal {
  border-color: #ccc; color: #999;
}

.posi-desc {
  font-size: 13px; color: var(--ink-300);
  line-height: 1.6; margin-bottom: 10px;
}
.posi-tags {
  display: flex; flex-wrap: wrap; gap: 6px; margin-bottom: 10px;
}
.reason-list {
  padding-left: 18px;
  font-size: 13px; color: var(--ink-300);
  line-height: 1.8;
}

@media (max-width: 860px) {
  .posi-grid { grid-template-columns: 1fr; }
}
</style>
