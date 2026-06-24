<script setup>
import { ref } from 'vue';
import { getQuestion, evaluate, followup } from '@/api/modules/interview';
import { ElMessage } from 'element-plus';
import { TrophyBase, EditPen, MagicStick, ChatLineSquare } from '@element-plus/icons-vue';

// 步骤: 1=选题, 2=答题, 3=首轮评分, 4=追问答题, 5=最终报告
const step = ref(1);
const positionCategory = ref('综合管理');
const question = ref('');
const tips = ref([]);
const answer = ref('');
const loading = ref(false);
const result = ref(null);           // 首轮评分结果
const followupAnswer = ref('');
const finalResult = ref(null);       // 追问评分结果

async function generateQuestion() {
  loading.value = true;
  try {
    const res = await getQuestion(positionCategory.value);
    question.value = res.question;
    tips.value = res.tips || [];
    step.value = 2;
    answer.value = '';
    followupAnswer.value = '';
    result.value = null;
    finalResult.value = null;
  } catch (e) { ElMessage.error('生成题目失败'); }
  finally { loading.value = false; }
}

// 提交首轮回答 → 评分
async function submitEvaluate() {
  if (!answer.value.trim()) { ElMessage.warning('请输入回答'); return; }
  loading.value = true;
  try {
    result.value = await evaluate({
      question: question.value,
      answer: answer.value,
      positionCategory: positionCategory.value
    });
    step.value = 3;
  } catch (e) { ElMessage.error('评分失败'); }
  finally { loading.value = false; }
}

// 提交追问回答 → 二次评分 + 综合报告
async function submitFollowup() {
  if (!followupAnswer.value.trim()) { ElMessage.warning('请输入追问回答'); return; }
  loading.value = true;
  try {
    finalResult.value = await evaluate({
      question: result.value.followUp,
      answer: followupAnswer.value,
      positionCategory: positionCategory.value
    });
    step.value = 5;
  } catch (e) { ElMessage.error('追问评分失败'); }
  finally { loading.value = false; }
}

// 跳过追问 → 直接看最终报告
function skipFollowup() {
  step.value = 5;
}

function reset() {
  step.value = 1;
  question.value = '';
  answer.value = '';
  result.value = null;
  followupAnswer.value = '';
  finalResult.value = null;
  tips.value = [];
}

function dimColor(val) {
  if (val >= 85) return 'var(--bamboo)';
  if (val >= 70) return 'var(--mineral)';
  if (val >= 55) return 'var(--gold)';
  return 'var(--cinnabar)';
}

// 计算综合评分（首轮60% + 追问40%）
function compositeScore() {
  if (!result.value) return 0;
  const first = result.value.score || 0;
  if (!finalResult.value) return first;
  const follow = finalResult.value.score || 0;
  return Math.round(first * 0.6 + follow * 0.4);
}
</script>

<template>
  <div class="interview" :class="`step-${step}`">
    <!-- Step 1: 准备 -->
    <div v-if="step === 1" class="panel step-card">
      <div class="step-icon"><el-icon :size="32"><TrophyBase /></el-icon></div>
      <h2>AI 结构化面试</h2>
      <p class="step-desc">选择岗位类别，AI 为您生成针对性面试题</p>
      <div class="step-ctrl">
        <el-select v-model="positionCategory" size="large" style="width:260px">
          <el-option v-for="c in ['综合管理','行政执法','公安技术','财政税务','基层治理']" :key="c" :label="c" :value="c" />
        </el-select>
        <el-button type="primary" size="large" :loading="loading" @click="generateQuestion" :icon="MagicStick">
          生成面试题
        </el-button>
      </div>
    </div>

    <!-- Step 2: 答题 -->
    <div v-if="step === 2" class="panel">
      <div class="panel-head">
        <el-tag type="primary" effect="dark" round>{{ positionCategory }}</el-tag>
        <el-button text @click="reset">换一道题</el-button>
      </div>
      <div class="panel-body">
        <div v-if="tips.length" class="tips-bar">
          <el-icon><EditPen /></el-icon>
          {{ tips.join('；') }}
        </div>
        <div class="q-box">{{ question }}</div>
        <el-input v-model="answer" type="textarea" :rows="8" maxlength="10000" show-word-limit placeholder="请输入您的回答..." resize="vertical" />
        <div class="action-row">
          <el-button type="primary" size="large" :loading="loading" @click="submitEvaluate" :icon="MagicStick">
            提交评分
          </el-button>
        </div>
      </div>
    </div>

    <!-- Step 3: 首轮评分报告 -->
    <div v-if="step === 3 && result" class="report">
      <div class="panel score-hero">
        <div class="hero-score">
          <div class="seal-score">{{ result.score }}</div>
          <span class="seal-label">首轮评分</span>
        </div>
        <div class="hero-text">
          <h2>面试评分报告</h2>
          <p>{{ result.report }}</p>
        </div>
      </div>

      <div class="dim-grid">
        <div v-for="(value, key) in result.dimensions" :key="key" class="dim-card">
          <div class="dim-bar-bg">
            <div class="dim-bar-fill" :style="{ width: value + '%', background: dimColor(value) }"></div>
          </div>
          <div class="dim-info">
            <span class="dim-name">{{ key }}</span>
            <span class="dim-val" :style="{ color: dimColor(value) }">{{ value }}</span>
          </div>
        </div>
      </div>

      <!-- 追问区 -->
      <div v-if="result.followUp" class="panel followup-card">
        <span class="followup-label">追问</span>
        <p>{{ result.followUp }}</p>
      </div>

      <div class="followup-actions">
        <el-button size="large" @click="reset">重新开始</el-button>
        <el-button size="large" type="warning" @click="skipFollowup">跳过追问，查看报告</el-button>
        <el-button size="large" type="primary" @click="step = 4" :icon="ChatLineSquare">
          回答追问
        </el-button>
      </div>
    </div>

    <!-- Step 4: 追问答题 -->
    <div v-if="step === 4" class="panel">
      <div class="panel-head">
        <el-tag type="warning" effect="dark" round>追问环节</el-tag>
        <el-button text @click="skipFollowup">跳过</el-button>
      </div>
      <div class="panel-body">
        <div class="q-box followup-q">{{ result?.followUp }}</div>
        <el-input v-model="followupAnswer" type="textarea" :rows="6" placeholder="请输入您的追问回答..." resize="vertical" />
        <div class="action-row">
          <el-button size="large" @click="step = 3">返回上一步</el-button>
          <el-button type="primary" size="large" :loading="loading" @click="submitFollowup" :icon="MagicStick">
            提交追问评分
          </el-button>
        </div>
      </div>
    </div>

    <!-- Step 5: 最终综合报告 -->
    <div v-if="step === 5" class="report">
      <!-- 综合评分环 -->
      <div class="panel score-hero final-hero">
        <div class="hero-score">
          <div class="seal-score final-seal">{{ compositeScore() }}</div>
          <span class="seal-label">综合评分</span>
        </div>
        <div class="hero-text">
          <h2>综合面试报告</h2>
          <p>
            评分构成：首轮回答占60%，追问表现占40%。
            <template v-if="finalResult">
              追问考察了应变深度，<strong>{{ finalResult.report }}</strong>
            </template>
          </p>
        </div>
      </div>

      <!-- 两轮对比 -->
      <div v-if="finalResult" class="compare-section">
        <h3>两轮表现对比</h3>
        <div class="compare-grid">
          <div v-for="(value, key) in result?.dimensions || {}" :key="key" class="dim-card">
            <div class="dim-info">
              <span class="dim-name">{{ key }}</span>
              <span class="dim-compare">
                <span :style="{ color: dimColor(value) }">{{ value }}</span>
                <span style="color:#607084"> → </span>
                <span :style="{ color: dimColor(finalResult?.dimensions?.[key] || 0) }">
                  {{ finalResult?.dimensions?.[key] ?? '-' }}
                </span>
              </span>
            </div>
            <div class="dim-bar-bg">
              <div class="dim-bar-fill dim-bar-first" :style="{ width: value + '%' }"></div>
              <div v-if="finalResult?.dimensions?.[key] !== undefined"
                   class="dim-bar-fill dim-bar-second"
                   :style="{ width: finalResult.dimensions[key] + '%', background: dimColor(finalResult.dimensions[key]) }">
              </div>
            </div>
          </div>
        </div>
      </div>

      <el-button @click="reset" size="large" round style="margin-top:24px">重新开始</el-button>
    </div>
  </div>
</template>

<style scoped>
.interview { max-width: 780px; margin: 0 auto; }

.panel {
  background: var(--paper-white);
  border: 1px solid var(--el-border-color);
  border-radius: var(--radius-lg);
}
.panel-head {
  display: flex; align-items: center; justify-content: space-between;
  padding: 20px 28px 0;
}
.panel-body { padding: 16px 28px 28px; }

/* Step 1 */
.step-card {
  text-align: center; padding: 60px 40px;
}
.step-icon {
  width: 72px; height: 72px;
  margin: 0 auto 20px;
  border-radius: 50%;
  background: var(--cinnabar-light);
  color: var(--cinnabar);
  display: grid; place-items: center;
}
.step-card h2 {
  font-family: var(--font-display);
  font-size: var(--text-xl); margin-bottom: 8px;
}
.step-desc { color: var(--ink-300); margin-bottom: 28px; }
.step-ctrl { display: flex; gap: 12px; justify-content: center; }

/* Step 2 */
.tips-bar {
  padding: 12px 16px;
  background: var(--mineral-light);
  border-radius: var(--radius-md);
  font-size: 13px; color: var(--mineral);
  display: flex; align-items: center; gap: 8px;
  margin-bottom: 16px;
}
.q-box {
  padding: 20px;
  background: var(--paper-warm);
  border-radius: var(--radius-md);
  font-size: var(--text-lg);
  font-weight: 600;
  line-height: 1.7;
  margin-bottom: 16px;
  font-family: var(--font-display);
}
.followup-q {
  border-left: 3px solid var(--gold);
}
.action-row { display: flex; gap: 12px; justify-content: flex-end; margin-top: 16px; }

/* Step 3 & 5 */
.report { display: grid; gap: 16px; }
.score-hero {
  display: flex; align-items: center; gap: 28px;
  padding: 32px 28px;
}
.final-hero {
  background: linear-gradient(135deg, var(--paper-white) 0%, var(--mineral-light) 100%);
}
.hero-score { text-align: center; flex-shrink: 0; }
.seal-score {
  width: 88px; height: 88px;
  border-radius: 50%;
  border: 3px solid var(--cinnabar);
  background: var(--cinnabar-light);
  color: var(--cinnabar);
  display: grid; place-items: center;
  font-family: var(--font-display);
  font-size: 34px; font-weight: 900;
}
.final-seal {
  border-color: var(--mineral);
  background: var(--mineral-light);
  color: var(--mineral);
  width: 100px; height: 100px;
  font-size: 38px;
}
.seal-label {
  display: block; margin-top: 8px;
  font-size: 12px; color: var(--ink-300);
}
.hero-text h2 {
  font-family: var(--font-display);
  font-size: var(--text-xl); margin-bottom: 8px;
}
.hero-text p { color: var(--ink-300); line-height: 1.7; }

.dim-grid { display: grid; gap: 12px; }
.dim-card {
  background: var(--paper-white);
  border: 1px solid var(--el-border-color);
  border-radius: var(--radius-md);
  padding: 16px 20px;
}
.dim-bar-bg {
  height: 6px; border-radius: 999px;
  background: var(--paper-warm);
  overflow: hidden; margin-bottom: 10px;
  position: relative;
}
.dim-bar-fill {
  height: 100%; border-radius: 999px;
  transition: width 0.6s var(--ease-out);
  position: absolute; left: 0; top: 0;
  opacity: 0.5;
}
.dim-bar-second {
  opacity: 1;
}
.dim-info {
  display: flex; justify-content: space-between;
  font-size: 14px;
}
.dim-val { font-weight: 700; font-family: var(--font-display); font-size: 18px; }
.dim-compare { font-family: var(--font-display); font-weight: 700; font-size: 15px; }

.followup-card {
  padding: 20px 28px;
  border-left: 3px solid var(--gold);
}
.followup-label {
  font-size: 11px; text-transform: uppercase; letter-spacing: 0.06em;
  color: var(--gold); font-weight: 700;
  display: block; margin-bottom: 6px;
}
.followup-card p { color: var(--ink-700); line-height: 1.7; font-size: 16px; }

.followup-actions {
  display: flex; gap: 12px; justify-content: center;
  padding: 8px 0;
}

.compare-section {
  margin-top: 8px;
}
.compare-section h3 {
  font-family: var(--font-display);
  font-size: 18px;
  margin-bottom: 12px;
  color: var(--ink-700);
}
.compare-grid {
  display: grid; gap: 12px;
}
</style>
