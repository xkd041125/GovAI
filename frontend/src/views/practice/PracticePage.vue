<script setup>
import { ref, computed, onMounted } from 'vue';
import { getQuestions, submitAnswer, getStats } from '@/api/modules/practice';
import { getList, redo, remove } from '@/api/modules/wrongQuestion';
import { ElMessage, ElMessageBox } from 'element-plus';

const activeTab = ref('practice');
const loading = ref(false);
const questions = ref([]);
const currentIdx = ref(0);
const selectedAnswer = ref('');
const result = ref(null);
const stats = ref(null);
const wrongList = ref([]);

const currentQuestion = computed(() => questions.value[currentIdx.value]);

onMounted(async () => {
  await loadQuestions();
  await loadStats();
});

async function loadQuestions() {
  loading.value = true;
  try {
    const res = await getQuestions({ type: '', size: 50 });
    questions.value = res.records || [];
    currentIdx.value = 0; selectedAnswer.value = ''; result.value = null;
  } catch (e) { ElMessage.error('加载题目失败'); }
  finally { loading.value = false; }
}

async function loadStats() {
  try { stats.value = await getStats(); } catch (e) { /* */ }
}

async function loadWrong() {
  try {
    const res = await getList({ page: 1, size: 50 });
    wrongList.value = res.records || [];
  } catch (e) { /* */ }
}

async function submitAns(answer) {
  selectedAnswer.value = answer;
  try {
    result.value = await submitAnswer(currentQuestion.value.id, answer);
    ElMessage.success(result.value.message);
    await loadStats();
  } catch (e) { ElMessage.error('提交失败'); }
}

function nextQuestion() {
  currentIdx.value = (currentIdx.value + 1) % questions.value.length;
  selectedAnswer.value = ''; result.value = null;
}

function optionClass(label) {
  if (!result.value) return selectedAnswer.value === label ? 'selected' : '';
  if (label === result.value.answer) return 'correct';
  if (label === selectedAnswer.value && !result.value.correct) return 'wrong';
  return '';
}

async function handleRedo(wrong) {
  try { const res = await redo(wrong.id, ''); ElMessage.info(res.message || '重做结果'); }
  catch (e) { /* */ }
}

async function handleRemove(wrong) {
  try {
    await ElMessageBox.confirm('确定要移除此错题吗？', '确认');
    await remove(wrong.id);
    ElMessage.success('已移除'); await loadWrong();
  } catch (e) { /* */ }
}

async function handleTabChange(tab) {
  if (tab === 'wrong') { await loadWrong(); await loadStats(); }
}
</script>

<template>
  <el-tabs v-model="activeTab" @tab-change="handleTabChange" class="practice-tabs">
    <el-tab-pane label="刷题练习" name="practice">
      <el-row :gutter="20">
        <el-col :span="16">
          <div v-if="currentQuestion" class="panel">
            <div class="panel-head">
              <el-tag type="primary" effect="dark" round>{{ currentQuestion.type }}</el-tag>
              <span class="q-progress">{{ currentIdx + 1 }} / {{ questions.length }}</span>
            </div>
            <div class="panel-body">
              <p class="q-title">{{ currentQuestion.title }}</p>
              <div class="q-options">
                <button
                  v-for="(option, index) in [currentQuestion.optionA, currentQuestion.optionB, currentQuestion.optionC, currentQuestion.optionD].filter(Boolean)"
                  :key="String.fromCharCode(65 + index)"
                  :class="['opt-btn', optionClass(String.fromCharCode(65 + index))]"
                  :disabled="!!result"
                  @click="submitAns(String.fromCharCode(65 + index))"
                >
                  <span class="opt-letter">{{ String.fromCharCode(65 + index) }}</span>
                  <span class="opt-text">{{ option }}</span>
                </button>
              </div>
              <div v-if="result" class="q-result">
                <div :class="['result-banner', result.correct ? 'correct' : 'wrong']">
                  {{ result.correct ? '回答正确' : '回答错误' }}
                </div>
                <div class="result-detail">
                  <p><strong>正确答案：</strong>{{ result.answer }}</p>
                  <p>{{ result.analysis }}</p>
                </div>
              </div>
              <div class="q-actions">
                <el-button :disabled="!result" @click="nextQuestion" size="large" round>下一题 &rarr;</el-button>
              </div>
            </div>
          </div>
        </el-col>
        <el-col :span="8">
          <div v-if="stats" class="panel stats-panel">
            <div class="panel-head"><h2>练习统计</h2></div>
            <div class="panel-body">
              <div class="big-stat">{{ stats.totalQuestions || 0 }}<span>题已答</span></div>
              <div v-if="stats.byType" class="type-list">
                <div v-for="item in stats.byType" :key="item.type" class="type-row">
                  <span>{{ item.type }}</span><span>{{ item.count || 0 }} 题</span>
                </div>
              </div>
            </div>
          </div>
        </el-col>
      </el-row>
    </el-tab-pane>

    <el-tab-pane label="错题本" name="wrong">
      <div class="panel">
        <div class="panel-head"><h2>我的错题</h2></div>
        <div class="panel-body">
          <el-table v-if="wrongList.length" :data="wrongList" stripe>
            <el-table-column label="题型" prop="question.type" width="100" />
            <el-table-column label="题干" min-width="300">
              <template #default="{ row }">
                <span class="ellipsis-cell">{{ row.question?.title || '已删除' }}</span>
              </template>
            </el-table-column>
            <el-table-column label="错误次数" prop="wrongCount" width="100" align="center" />
            <el-table-column label="最近错误" width="160">
              <template #default="{ row }">{{ row.lastWrongTime || '' }}</template>
            </el-table-column>
            <el-table-column label="操作" width="150" align="center">
              <template #default="{ row }">
                <el-button size="small" @click="handleRedo(row)">重做</el-button>
                <el-button size="small" type="danger" plain @click="handleRemove(row)">移除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-else description="暂无错题记录" :image-size="100" />
        </div>
      </div>
    </el-tab-pane>
  </el-tabs>
</template>

<style scoped>
.practice-tabs { max-width: 1100px; }
.panel {
  background: var(--paper-white);
  border: 1px solid var(--el-border-color);
  border-radius: var(--radius-lg);
  overflow: hidden;
}
.panel-head {
  display: flex; align-items: center; justify-content: space-between;
  padding: 20px 24px 0;
  margin-bottom: 4px;
}
.panel-head h2 { font-size: var(--text-lg); font-weight: 700; }
.panel-body { padding: 8px 24px 24px; }
.q-progress { font-size: var(--text-sm); color: var(--ink-300); }

.q-title {
  font-size: var(--text-lg);
  font-weight: 500;
  line-height: 1.75;
  margin-bottom: 20px;
}

/* 选项 */
.q-options { display: grid; gap: 10px; }
.opt-btn {
  display: flex; align-items: center; gap: 14px;
  width: 100%; padding: 14px 18px;
  border: 1px solid var(--el-border-color);
  border-radius: var(--radius-md);
  background: var(--paper-white);
  cursor: pointer; text-align: left;
  font-size: 14px;
  transition: all var(--duration-fast) var(--ease-out);
}
.opt-btn:hover:not(:disabled) { border-color: var(--cinnabar); background: var(--cinnabar-light); }
.opt-btn.selected { border-color: var(--cinnabar); background: var(--cinnabar-light); }
.opt-btn.correct { border-color: var(--bamboo); background: var(--bamboo-light); }
.opt-btn.wrong { border-color: #dc3545; background: #fff5f5; }
.opt-letter {
  width: 28px; height: 28px;
  border-radius: 50%;
  background: var(--paper-warm);
  display: grid; place-items: center;
  font-weight: 700; font-size: 13px;
  flex-shrink: 0;
}
.opt-text { flex: 1; }

/* 结果区 */
.q-result { margin-top: 20px; }
.result-banner {
  padding: 12px 18px;
  border-radius: var(--radius-md);
  font-weight: 700; font-size: 14px;
  margin-bottom: 12px;
}
.result-banner.correct { background: var(--bamboo-light); color: var(--bamboo); }
.result-banner.wrong { background: #fff5f5; color: #dc3545; }
.result-detail {
  padding: 16px;
  background: var(--paper-warm);
  border-radius: var(--radius-md);
  line-height: 1.8;
}

.q-actions { text-align: right; margin-top: 20px; }

/* 统计面板 */
.stats-panel { position: sticky; top: 24px; }
.big-stat {
  text-align: center;
  font-family: var(--font-display);
  font-size: var(--text-3xl);
  font-weight: 900;
  color: var(--mineral);
  margin-bottom: 20px;
}
.big-stat span {
  font-size: var(--text-sm);
  font-weight: 400;
  font-family: var(--font-body);
  color: var(--ink-300);
  margin-left: 6px;
}
.type-row {
  display: flex; justify-content: space-between;
  padding: 8px 0;
  border-bottom: 1px solid var(--el-border-color);
  font-size: 13px; color: var(--ink-300);
}
.ellipsis-cell {
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
  display: block; max-width: 300px;
}
</style>
